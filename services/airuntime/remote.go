package airuntime

import (
	"bytes"
	"context"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"strconv"
	"strings"
)

const (
	chatCompletionsPath      = "/compatible-mode/v1/chat/completions"
	multimodalGenerationPath = "/api/v1/services/aigc/multimodal-generation/generation"
	// deepSeekChatPath is OpenAI-compatible chat completions, used when the
	// provider is switched to DeepSeek via QLUTCH_LLM_DEEPSEEK_*.
	deepSeekChatPath = "/chat/completions"
	maxResponseBytes = 1 << 20
)

var (
	errCall       = errors.New("provider call failed")
	errParse      = errors.New("provider response unusable")
	errShortAudio = errors.New("short audio limit")
)

// IsUnusableResponse reports whether the provider returned text that could not
// be turned into usable questions or a map. Practice generation retries or
// skips these without failing the whole job.
func IsUnusableResponse(err error) bool {
	return errors.Is(err, errParse)
}

type modelPair struct {
	primary  string
	fallback string
}

// httpProvider is the single adapter installed for S01 and S02.
// It does not change a job, write a map, or record a price.
type httpProvider struct {
	baseURL string
	key     string
	ocr     modelPair
	asr     modelPair
	text    modelPair
	http    *http.Client
	// chatPath overrides chatCompletionsPath for OpenAI-compatible providers
	// (DeepSeek uses /chat/completions).
	chatPath string
	// asrDelegate transcribes audio for a chat-only provider that has no ASR
	// model of its own (DeepSeek); nil means use this provider's own ASR pair.
	asrDelegate *httpProvider
}

func (p *httpProvider) Complete(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	if err := ctx.Err(); err != nil {
		return ProviderResponse{}, err
	}
	if p == nil {
		return ProviderResponse{}, errCall
	}
	switch {
	case req.SceneCode == SceneS02 || req.Subclass == SubclassPrefetch:
		return p.completeS02(ctx, req)
	case req.SceneCode == SceneS01 && len(req.Materials) > 0:
		return p.completeMapMaterials(ctx, req)
	case req.Subclass == SubclassASR:
		return p.completeASR(ctx, req)
	case req.Subclass == SubclassOCR:
		return p.completeOCR(ctx, req)
	case req.Subclass == SubclassText:
		return p.completeText(ctx, req, string(req.Fragment))
	case req.Subclass == SubclassTitle:
		return p.completeTitle(ctx, req)
	case req.Subclass == SubclassChat:
		return p.completeChatPlain(ctx, req)
	case req.SceneCode == SceneS03 || req.Subclass == SubclassStepCourse:
		return p.completeS03Course(ctx, req)
	case req.SceneCode == SceneS04 || req.Subclass == SubclassStepAsk:
		return p.completeS04Ask(ctx, req)
	default:
		return ProviderResponse{}, ErrSubclassRequired
	}
}

func (p *httpProvider) completeText(ctx context.Context, req ProviderRequest, user string) (ProviderResponse, error) {
	text, tokens, err := p.completeChat(ctx, p.text, []chatMessage{{Role: "system", Content: composeSystemPrompt(req.TemplateVersion, req.LearningMode, req.ExtraInstruction)}, {Role: "user", Content: user}})
	if err != nil {
		return ProviderResponse{}, err
	}
	tree, ok := parseMap(text)
	if !ok {
		return ProviderResponse{}, errParse
	}
	return ProviderResponse{Tokens: tokens, Map: tree}, nil
}

// chatImageURL returns the signed URL when the caller supplied one, otherwise
// it base64-encodes the image bytes into a data URL. Sending the URL lets the
// model provider fetch the object from object storage directly.
func chatImageURL(body []byte, signedURL string) string {
	if u := strings.TrimSpace(signedURL); u != "" {
		return u
	}
	return "data:" + imageMIME(body) + ";base64," + base64.StdEncoding.EncodeToString(body)
}

func (p *httpProvider) completeOCR(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	if len(req.Fragment) == 0 && strings.TrimSpace(req.FragmentURL) == "" {
		return ProviderResponse{}, errCall
	}
	dataURL := chatImageURL(req.Fragment, req.FragmentURL)
	messages := []chatMessage{
		{Role: "system", Content: composeSystemPrompt(req.TemplateVersion, req.LearningMode, req.ExtraInstruction)},
		{Role: "user", Content: []imagePart{{
			Type:     "image_url",
			ImageURL: imageURL{URL: dataURL},
		}}},
	}
	text, tokens, err := p.completeChat(ctx, p.ocr, messages)
	if err != nil {
		return ProviderResponse{}, err
	}
	tree, ok := parseMap(text)
	if !ok {
		return ProviderResponse{}, errParse
	}
	return ProviderResponse{Tokens: tokens, Map: tree}, nil
}

func (p *httpProvider) completeASR(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	if len(req.Fragment) == 0 {
		return ProviderResponse{}, errCall
	}
	if exceedsShortAudioLimit(req.Fragment) {
		return ProviderResponse{}, errShortAudio
	}
	text, tokens, err := p.completeMultimodal(ctx, p.asr, req.Fragment)
	if err != nil {
		return ProviderResponse{}, err
	}
	if tree, ok := parseMap(text); ok {
		return ProviderResponse{Tokens: tokens, Map: tree}, nil
	}
	if strings.TrimSpace(text) == "" {
		return ProviderResponse{}, errParse
	}
	structured, extra, err := p.completeChat(ctx, p.text, []chatMessage{{Role: "system", Content: composeSystemPrompt(req.TemplateVersion, req.LearningMode, req.ExtraInstruction)}, {Role: "user", Content: text}})
	if err != nil {
		return ProviderResponse{}, err
	}
	tree, ok := parseMap(structured)
	if !ok {
		return ProviderResponse{}, errParse
	}
	return ProviderResponse{Tokens: tokens + extra, Map: tree}, nil
}

// completeMapMaterials runs the S01 map prompt over every material of a pack
// in one request. All photos are attached together so the model can review
// them first and outline chapters/sections that span several images.
func (p *httpProvider) completeMapMaterials(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	var textParts []string
	var imageParts []any
	tokens := 0
	for _, material := range req.Materials {
		kind := mediaKind(material.ContentType)
		switch kind {
		case mediaImage:
			if len(material.Body) == 0 && strings.TrimSpace(material.URL) == "" {
				continue
			}
			imageParts = append(imageParts, imagePart{Type: "image_url", ImageURL: imageURL{URL: chatImageURL(material.Body, material.URL)}})
		case mediaAudio:
			if len(material.Body) == 0 {
				continue
			}
			if exceedsShortAudioLimit(material.Body) {
				return ProviderResponse{}, errShortAudio
			}
			transcript, asrTokens, err := p.transcribeAudio(ctx, material.Body)
			if err != nil {
				return ProviderResponse{}, err
			}
			tokens += asrTokens
			if strings.TrimSpace(transcript) != "" {
				textParts = append(textParts, transcript)
			}
		default:
			if len(material.Body) > 0 {
				textParts = append(textParts, string(material.Body))
			}
		}
	}
	combined := strings.Join(textParts, "\n")
	if len(imageParts) == 0 && combined == "" {
		return ProviderResponse{}, errCall
	}
	user := "以下按上传顺序给出全部材料。先通览全部材料，识别内容大纲章节，再按大纲输出知识地图 JSON。"
	if len(imageParts) > 0 {
		user += "\n图片材料见下方附图，共 " + strconv.Itoa(len(imageParts)) + " 张，按上传顺序排列。"
	}
	if combined != "" {
		user += "\n文字材料：\n" + combined
	}
	system := composeSystemPrompt(req.TemplateVersion, req.LearningMode, req.ExtraInstruction)
	models := p.text
	var messages []chatMessage
	if len(imageParts) > 0 {
		content := []any{map[string]string{"type": "text", "text": user}}
		content = append(content, imageParts...)
		messages = []chatMessage{
			{Role: "system", Content: system},
			{Role: "user", Content: content},
		}
		models = p.ocr
	} else {
		messages = []chatMessage{
			{Role: "system", Content: system},
			{Role: "user", Content: user},
		}
	}
	text, chatTokens, err := p.completeChat(ctx, models, messages)
	if err != nil {
		return ProviderResponse{}, err
	}
	tree, ok := parseMap(text)
	if !ok {
		return ProviderResponse{}, errParse
	}
	return ProviderResponse{Tokens: tokens + chatTokens, Map: tree}, nil
}

func (p *httpProvider) completeS02(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	if len(req.Materials) > 0 {
		return p.completeS02Materials(ctx, req)
	}
	user := s02UserText(req)
	messages := questionMessages(req.TemplateVersion, req.QuestionLimit, req.LearningMode, user, req.ExtraInstruction)
	models := p.text
	if mediaKind(req.Media) == mediaImage && (len(req.Fragment) > 0 || strings.TrimSpace(req.FragmentURL) != "") {
		dataURL := chatImageURL(req.Fragment, req.FragmentURL)
		messages = []chatMessage{
			{Role: "system", Content: questionInstruction(req.TemplateVersion, req.QuestionLimit, req.LearningMode, req.ExtraInstruction)},
			{Role: "user", Content: []any{
				map[string]string{"type": "text", "text": user},
				imagePart{Type: "image_url", ImageURL: imageURL{URL: dataURL}},
			}},
		}
		models = p.ocr
	}
	if mediaKind(req.Media) == mediaAudio && len(req.Fragment) > 0 {
		if exceedsShortAudioLimit(req.Fragment) {
			return ProviderResponse{}, errShortAudio
		}
		transcript, asrTokens, err := p.transcribeAudio(ctx, req.Fragment)
		if err != nil {
			return ProviderResponse{}, err
		}
		user = s02UserText(ProviderRequest{NodeTitle: req.NodeTitle, ParentTitle: req.ParentTitle, SiblingTitles: req.SiblingTitles, QuestionLimit: req.QuestionLimit, LearningMode: req.LearningMode, Fragment: []byte(transcript), Media: "text/plain"})
		text, tokens, err := p.completeChat(ctx, p.text, questionMessages(req.TemplateVersion, req.QuestionLimit, req.LearningMode, user, req.ExtraInstruction))
		if err != nil {
			return ProviderResponse{}, err
		}
		questions, skipReason, qErr := parseQuestionsDetailed(text)
		if qErr != nil {
			return ProviderResponse{}, withProviderDetail(errParse, "questions unusable: "+qErr.Error()+"; "+clipDetailEnds(text))
		}
		return ProviderResponse{Tokens: asrTokens + tokens, Questions: questions, SkipReason: skipReason, RawText: clipDetailEnds(text)}, nil
	}
	text, tokens, err := p.completeChat(ctx, models, messages)
	if err != nil {
		return ProviderResponse{}, err
	}
	questions, skipReason, qErr := parseQuestionsDetailed(text)
	if qErr != nil {
		return ProviderResponse{}, withProviderDetail(errParse, "questions unusable: "+qErr.Error()+"; "+clipDetailEnds(text))
	}
	return ProviderResponse{Tokens: tokens, Questions: questions, SkipReason: skipReason, RawText: clipDetailEnds(text)}, nil
}

func (p *httpProvider) completeS02Materials(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	var textParts []string
	var imageParts []any
	tokens := 0
	for _, material := range req.Materials {
		kind := mediaKind(material.ContentType)
		switch kind {
		case mediaImage:
			if len(material.Body) == 0 && strings.TrimSpace(material.URL) == "" {
				continue
			}
			dataURL := chatImageURL(material.Body, material.URL)
			imageParts = append(imageParts, imagePart{Type: "image_url", ImageURL: imageURL{URL: dataURL}})
		case mediaAudio:
			if len(material.Body) == 0 {
				continue
			}
			if exceedsShortAudioLimit(material.Body) {
				return ProviderResponse{}, errShortAudio
			}
			transcript, asrTokens, err := p.transcribeAudio(ctx, material.Body)
			if err != nil {
				return ProviderResponse{}, err
			}
			tokens += asrTokens
			if strings.TrimSpace(transcript) != "" {
				textParts = append(textParts, transcript)
			}
		default:
			if len(material.Body) > 0 {
				textParts = append(textParts, string(material.Body))
			}
		}
	}
	combined := strings.Join(textParts, "\n")
	userReq := ProviderRequest{
		NodeTitle:     req.NodeTitle,
		ParentTitle:   req.ParentTitle,
		SiblingTitles: req.SiblingTitles,
		QuestionLimit: req.QuestionLimit,
		LearningMode:  req.LearningMode,
		Media:         "text/plain",
		Fragment:      []byte(combined),
	}
	if len(imageParts) > 0 {
		userReq.Media = "image/jpeg"
		userReq.Fragment = []byte("x")
	}
	user := s02UserText(userReq)
	if len(imageParts) > 0 && combined != "" {
		user += "\n补充文字材料：\n" + combined
	}
	if len(imageParts) > 0 {
		content := []any{map[string]string{"type": "text", "text": user}}
		content = append(content, imageParts...)
		messages := []chatMessage{
			{Role: "system", Content: questionInstruction(req.TemplateVersion, req.QuestionLimit, req.LearningMode, req.ExtraInstruction)},
			{Role: "user", Content: content},
		}
		text, chatTokens, err := p.completeChat(ctx, p.ocr, messages)
		if err != nil {
			return ProviderResponse{}, err
		}
		questions, skipReason, qErr := parseQuestionsDetailed(text)
		if qErr != nil {
			return ProviderResponse{}, withProviderDetail(errParse, "questions unusable: "+qErr.Error()+"; "+clipDetailEnds(text))
		}
		return ProviderResponse{Tokens: tokens + chatTokens, Questions: questions, SkipReason: skipReason, RawText: clipDetailEnds(text)}, nil
	}
	text, chatTokens, err := p.completeChat(ctx, p.text, questionMessages(req.TemplateVersion, req.QuestionLimit, req.LearningMode, user, req.ExtraInstruction))
	if err != nil {
		return ProviderResponse{}, err
	}
	questions, skipReason, qErr := parseQuestionsDetailed(text)
	if qErr != nil {
		return ProviderResponse{}, withProviderDetail(errParse, "questions unusable: "+qErr.Error()+"; "+clipDetailEnds(text))
	}
	return ProviderResponse{Tokens: tokens + chatTokens, Questions: questions, SkipReason: skipReason, RawText: clipDetailEnds(text)}, nil
}

func s02UserText(req ProviderRequest) string {
	var b strings.Builder
	b.WriteString("知识点：")
	b.WriteString(req.NodeTitle)
	if strings.TrimSpace(req.ParentTitle) != "" {
		b.WriteString("\n上级节点：")
		b.WriteString(strings.TrimSpace(req.ParentTitle))
	}
	if len(req.SiblingTitles) > 0 {
		b.WriteString("\n兄弟节点：")
		b.WriteString(strings.Join(req.SiblingTitles, "、"))
	}
	if req.QuestionLimit > 0 {
		b.WriteString("\n整包剩余上限：")
		b.WriteString(strconv.Itoa(req.QuestionLimit))
		b.WriteString("（整个知识包的上限，不是本知识点的配额）")
	} else {
		b.WriteString("\n题量：由模型根据材料中该知识点的可考内容自行决定（不遗漏、不灌水、不超材料）。")
	}
	if len(req.Fragment) == 0 && strings.TrimSpace(req.FragmentURL) == "" {
		return b.String()
	}
	if mediaKind(req.Media) == mediaImage {
		b.WriteString("\n材料内容：见附图。请根据图片中与该知识点对应的内容出题。")
		return b.String()
	}
	b.WriteString("\n材料内容：\n")
	b.Write(req.Fragment)
	return b.String()
}

func mediaKind(contentType string) string {
	_, _, media, ok := route(contentType)
	if !ok {
		if strings.HasPrefix(contentType, "image/") {
			return mediaImage
		}
		if strings.HasPrefix(contentType, "audio/") {
			return mediaAudio
		}
		return mediaText
	}
	return media
}

func (p *httpProvider) chatEndpointPath() string {
	if p.chatPath != "" {
		return p.chatPath
	}
	return chatCompletionsPath
}

// transcribeAudio uses the ASR-capable delegate when this provider is a
// chat-only provider (e.g. DeepSeek) and falls back to its own ASR model.
func (p *httpProvider) transcribeAudio(ctx context.Context, body []byte) (string, int, error) {
	if p.asrDelegate != nil {
		return p.asrDelegate.transcribeAudio(ctx, body)
	}
	return p.completeMultimodal(ctx, p.asr, body)
}

func (p *httpProvider) completeChat(ctx context.Context, models modelPair, messages []chatMessage) (string, int, error) {
	status, raw, err := p.postModels(ctx, p.chatEndpointPath(), models, func(model string) any {
		return chatPayload{Model: model, Messages: messages}
	})
	if err != nil {
		return "", 0, err
	}
	if status < 200 || status >= 300 {
		return "", 0, withProviderDetail(errCall, providerStatusDetail(status, raw))
	}
	return parseChat(raw)
}

func (p *httpProvider) completeMultimodal(ctx context.Context, models modelPair, fragment []byte) (string, int, error) {
	dataURL := "data:" + audioMIME(fragment) + ";base64," + base64.StdEncoding.EncodeToString(fragment)
	status, raw, err := p.postModels(ctx, multimodalGenerationPath, models, func(model string) any {
		return mmPayload{
			Model: model,
			Input: mmInput{Messages: []mmMessage{{
				Role:    "user",
				Content: []mmPart{{Audio: dataURL}},
			}}},
		}
	})
	if err != nil {
		return "", 0, err
	}
	if status < 200 || status >= 300 {
		return "", 0, withProviderDetail(errCall, providerStatusDetail(status, raw))
	}
	return parseMultimodal(raw)
}

func (p *httpProvider) postModels(ctx context.Context, path string, models modelPair, payload func(string) any) (int, []byte, error) {
	status, raw, err := p.post(ctx, path, payload(models.primary))
	if err != nil || !responseUnavailable(status, raw) {
		return status, raw, err
	}
	if models.fallback == "" || models.fallback == models.primary {
		return status, raw, nil
	}
	return p.post(ctx, path, payload(models.fallback))
}

func (p *httpProvider) post(ctx context.Context, path string, payload any) (int, []byte, error) {
	body, err := json.Marshal(payload)
	if err != nil {
		return 0, nil, withProviderDetail(errCall, "marshal request: "+err.Error())
	}
	endpoint, err := p.endpoint(path)
	if err != nil {
		return 0, nil, withProviderDetail(errCall, "endpoint: "+err.Error())
	}
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, endpoint, bytes.NewReader(body))
	if err != nil {
		return 0, nil, withProviderDetail(errCall, "build request: "+err.Error())
	}
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Accept", "application/json")
	req.Header.Set("Authorization", "Bearer "+p.key)
	client := p.http
	if client == nil {
		client = &http.Client{CheckRedirect: refuseRedirect}
	}
	resp, err := client.Do(req)
	if err != nil {
		if ctx.Err() != nil {
			return 0, nil, ctx.Err()
		}
		return 0, nil, withProviderDetail(errCall, "request failed: "+err.Error())
	}
	defer func() { _ = resp.Body.Close() }()
	raw, err := io.ReadAll(io.LimitReader(resp.Body, maxResponseBytes))
	if err != nil {
		return 0, nil, withProviderDetail(errCall, "read response: "+err.Error())
	}
	return resp.StatusCode, raw, nil
}

func (p *httpProvider) endpoint(path string) (string, error) {
	parsed, err := url.Parse(p.baseURL)
	if err != nil || (parsed.Scheme != "http" && parsed.Scheme != "https") || parsed.Host == "" {
		return "", errCall
	}
	parsed.User = nil
	parsed.RawQuery = ""
	parsed.Fragment = ""
	parsed.Path = strings.TrimRight(parsed.Path, "/") + path
	return parsed.String(), nil
}

func mapMessages(version, user string) []chatMessage {
	return []chatMessage{
		{Role: "system", Content: mapInstruction(version)},
		{Role: "user", Content: user},
	}
}

func questionMessages(version string, limit int, learningMode, user string, extraInstruction ...string) []chatMessage {
	return []chatMessage{
		{Role: "system", Content: questionInstruction(version, limit, learningMode, extraInstruction...)},
		{Role: "user", Content: user},
	}
}

func mapInstruction(version string) string {
	shape := "对象形状：{\"catalogs\":[{\"title\":\"\",\"chapters\":[{\"title\":\"\",\"points\":[{\"title\":\"\"}]}]}]}。"
	if body, ok := lookupScenePrompt(SceneS01); ok {
		// lookup already resolves legacy→EffectiveS01 and managed as-is
		effective := body
		if strings.Contains(effective, "catalogs") {
			return effective
		}
		return strings.TrimSpace(effective) + " " + shape + "标题保持简短。"
	}
	return DefaultS01Prompt + "\n模板版本 " + version
}

func questionInstruction(version string, limit int, learningMode string, extraInstruction ...string) string {
	body := DefaultS02Prompt
	if stored, ok := lookupScenePrompt(SceneS02); ok {
		// lookup already resolves legacy→EffectiveS02 and managed as-is
		body = stored
	}
	_ = version
	var out string
	if limit > 0 {
		out = body + "\n题量：人手设置的整包出题数量上限还剩 " + strconv.Itoa(limit) + " 张（这是整个知识包的上限，不是本知识点的配额）。本知识点按自身复杂程度与材料密度出题，覆盖该知识点的可考要点，同时给其他知识点留出题量；本知识点的题数不要超过这个整包上限；不要为凑满上限而灌水。"
	} else {
		out = body + "\n题量：由你根据该知识点在材料中的可考内容自行决定。覆盖材料里与该知识点相关的要点，不要遗漏，不要为凑数灌水，不要超出材料。"
	}
	if extra, ok := lookupLearningPrompt(learningMode); ok {
		out += "\n\n学习方式要求：\n" + extra
	}
	if len(extraInstruction) > 0 && extraInstruction[0] != "" {
		out += "\n\n导入设置：\n" + extraInstruction[0]
	}
	return out
}

type chatPayload struct {
	Model    string        `json:"model"`
	Messages []chatMessage `json:"messages"`
}

type chatMessage struct {
	Role    string `json:"role"`
	Content any    `json:"content"`
}

type imagePart struct {
	Type     string   `json:"type"`
	ImageURL imageURL `json:"image_url"`
}

type imageURL struct {
	URL string `json:"url"`
}

type mmPayload struct {
	Model string  `json:"model"`
	Input mmInput `json:"input"`
}

type mmInput struct {
	Messages []mmMessage `json:"messages"`
}

type mmMessage struct {
	Role    string   `json:"role"`
	Content []mmPart `json:"content"`
}

type mmPart struct {
	Audio string `json:"audio,omitempty"`
}

func responseUnavailable(status int, raw []byte) bool {
	if status == http.StatusNotFound {
		return true
	}
	var probe struct {
		Code    string `json:"code"`
		Message string `json:"message"`
		Error   *struct {
			Code    string `json:"code"`
			Message string `json:"message"`
		} `json:"error"`
	}
	if err := json.Unmarshal(raw, &probe); err != nil {
		return false
	}
	code := probe.Code
	message := probe.Message
	if probe.Error != nil {
		if probe.Error.Code != "" {
			code = probe.Error.Code
		}
		if probe.Error.Message != "" {
			message = probe.Error.Message
		}
	}
	return modelUnavailable(code, message)
}

func modelUnavailable(code, message string) bool {
	switch strings.ToLower(strings.TrimSpace(code)) {
	case "model_not_found", "modelnotfound", "model.notfound", "invalid_model", "invalidmodel", "model_not_exist", "modelnotexist":
		return true
	}
	text := strings.ToLower(message)
	if strings.Contains(text, "model not found") || strings.Contains(text, "model does not exist") || strings.Contains(text, "model not exist") || strings.Contains(text, "no such model") || strings.Contains(text, "unsupported model") {
		return true
	}
	return strings.Contains(message, "模型不存在") || strings.Contains(message, "模型未开通") || strings.Contains(message, "模型不可用")
}

var globalPromptLookup func(scene string) (string, bool)
var currentLearningLookup func(mode string) (string, bool)

func SetGlobalPromptLookup(fn func(scene string) (string, bool)) {
	globalPromptLookup = fn
}

func SetLearningPromptLookup(fn func(mode string) (string, bool)) {
	currentLearningLookup = fn
}

func lookupScenePrompt(scene string) (string, bool) {
	if globalPromptLookup == nil {
		return "", false
	}
	return globalPromptLookup(scene)
}

func lookupLearningPrompt(mode string) (string, bool) {
	if currentLearningLookup == nil || mode == "" {
		return "", false
	}
	return currentLearningLookup(mode)
}

func composeSystemPrompt(version, learningMode string, extraInstruction ...string) string {
	base := mapInstruction(version)
	if extra, ok := lookupLearningPrompt(learningMode); ok {
		base = base + "\n\n学习方式要求：\n" + extra
	}
	if len(extraInstruction) > 0 && extraInstruction[0] != "" {
		base = base + "\n\n导入设置：\n" + extraInstruction[0]
	}
	return base
}

func (p *httpProvider) completeTitle(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	if len(req.Fragment) == 0 {
		return ProviderResponse{}, errCall
	}
	system := "你是学习助手。根据教材照片内容，总结一个简短的知识包名称。只输出名称本身，不要标点解释，不超过20个字。"
	if req.TemplateVersion != "" {
		system = req.TemplateVersion
	}
	dataURL := "data:" + imageMIME(req.Fragment) + ";base64," + base64.StdEncoding.EncodeToString(req.Fragment)
	messages := []chatMessage{
		{Role: "system", Content: system},
		{Role: "user", Content: []imagePart{{
			Type:     "image_url",
			ImageURL: imageURL{URL: dataURL},
		}}},
	}
	text, tokens, err := p.completeChat(ctx, p.ocr, messages)
	if err != nil {
		return ProviderResponse{}, err
	}
	title := strings.TrimSpace(text)
	title = strings.Trim(title, "\"'")
	if title == "" {
		return ProviderResponse{}, errParse
	}
	runes := []rune(title)
	if len(runes) > 20 {
		title = string(runes[:20])
	}
	return ProviderResponse{Tokens: tokens, Text: title}, nil
}

func (p *httpProvider) completeChatPlain(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	user := strings.TrimSpace(string(req.Fragment))
	if user == "" {
		return ProviderResponse{}, errCall
	}
	system := "你是 Qlutch AI 学习助手。用简洁中文回答学习者关于想学内容的问题，给出可行的学习建议。不要输出 JSON。"
	if req.TemplateVersion != "" {
		system = req.TemplateVersion
	}
	text, tokens, err := p.completeChat(ctx, p.text, []chatMessage{{Role: "system", Content: system}, {Role: "user", Content: user}})
	if err != nil {
		return ProviderResponse{}, err
	}
	text = strings.TrimSpace(text)
	if text == "" {
		return ProviderResponse{}, errParse
	}
	return ProviderResponse{Tokens: tokens, Text: text}, nil
}

type detailedError struct {
	sentinel error
	detail   string
}

func (e detailedError) Error() string {
	if e.detail == "" {
		return e.sentinel.Error()
	}
	return e.sentinel.Error() + ": " + e.detail
}

func (e detailedError) Unwrap() error { return e.sentinel }

func withProviderDetail(sentinel error, detail string) error {
	detail = strings.TrimSpace(detail)
	if detail == "" {
		return sentinel
	}
	// Prefer ends-preserving clip so parse failures keep the response tail.
	return detailedError{sentinel: sentinel, detail: clipDetailEnds(detail)}
}

func clipDetail(text string) string {
	text = strings.Join(strings.Fields(text), " ")
	runes := []rune(text)
	if len(runes) > 300 {
		return string(runes[:300]) + "…"
	}
	return text
}

// clipDetailEnds keeps a short head and the response tail so truncated or
// trailing JSON damage is visible without logging secrets or huge payloads.
func clipDetailEnds(text string) string {
	text = strings.Join(strings.Fields(text), " ")
	runes := []rune(text)
	if len(runes) <= 480 {
		return text
	}
	head := string(runes[:180])
	tail := string(runes[len(runes)-180:])
	return head + " … " + tail
}

func providerStatusDetail(status int, raw []byte) string {
	detail := fmt.Sprintf("status %d", status)
	if extra := providerBodyDetail(raw); extra != "" {
		detail += " " + extra
	}
	return detail
}

func providerBodyDetail(raw []byte) string {
	var body struct {
		Code  string `json:"code"`
		Error *struct {
			Code string `json:"code"`
			Type string `json:"type"`
		} `json:"error"`
	}
	if err := json.Unmarshal(raw, &body); err != nil {
		return ""
	}
	parts := []string{}
	if body.Error != nil {
		if body.Error.Code != "" {
			parts = append(parts, "code "+body.Error.Code)
		}
		if body.Error.Type != "" && body.Error.Type != body.Error.Code {
			parts = append(parts, "type "+body.Error.Type)
		}
	}
	if body.Code != "" {
		parts = append(parts, "code "+body.Code)
	}
	return strings.Join(parts, " ")
}

func (p *httpProvider) completeS03Course(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	system := strings.TrimSpace(req.TemplateVersion)
	if system == "" {
		if stored, ok := lookupScenePrompt(SceneS03); ok {
			system = EffectiveS03Prompt(stored)
		} else {
			system = DefaultS03Prompt
		}
	}
	user := strings.TrimSpace(string(req.Fragment))
	if user == "" {
		return ProviderResponse{}, errCall
	}
	var imageParts []any
	tokens := 0
	for _, material := range req.Materials {
		switch mediaKind(material.ContentType) {
		case mediaImage:
			if len(material.Body) == 0 && strings.TrimSpace(material.URL) == "" {
				continue
			}
			imageParts = append(imageParts, imagePart{Type: "image_url", ImageURL: imageURL{URL: chatImageURL(material.Body, material.URL)}})
		case mediaAudio:
			if len(material.Body) == 0 {
				continue
			}
			if exceedsShortAudioLimit(material.Body) {
				return ProviderResponse{}, errShortAudio
			}
			transcript, asrTokens, err := p.transcribeAudio(ctx, material.Body)
			if err != nil {
				return ProviderResponse{}, err
			}
			tokens += asrTokens
			if strings.TrimSpace(transcript) != "" {
				user += "\n音频转写：\n" + transcript
			}
		}
	}
	models := p.text
	var messages []chatMessage
	if len(imageParts) > 0 {
		content := []any{map[string]string{"type": "text", "text": user}}
		content = append(content, imageParts...)
		messages = []chatMessage{
			{Role: "system", Content: system},
			{Role: "user", Content: content},
		}
		models = p.ocr
	} else {
		messages = []chatMessage{
			{Role: "system", Content: system},
			{Role: "user", Content: user},
		}
	}
	text, chatTokens, err := p.completeChat(ctx, models, messages)
	if err != nil {
		return ProviderResponse{}, err
	}
	return ProviderResponse{Tokens: tokens + chatTokens, RawText: text, Text: text}, nil
}

func (p *httpProvider) completeS04Ask(ctx context.Context, req ProviderRequest) (ProviderResponse, error) {
	system := strings.TrimSpace(req.TemplateVersion)
	if system == "" {
		if stored, ok := lookupScenePrompt(SceneS04); ok {
			system = EffectiveS04Prompt(stored)
		} else {
			system = DefaultS04Prompt
		}
	}
	user := strings.TrimSpace(string(req.Fragment))
	if user == "" {
		return ProviderResponse{}, errCall
	}
	var imageParts []any
	tokens := 0
	for _, material := range req.Materials {
		switch mediaKind(material.ContentType) {
		case mediaImage:
			if len(material.Body) == 0 && strings.TrimSpace(material.URL) == "" {
				continue
			}
			imageParts = append(imageParts, imagePart{Type: "image_url", ImageURL: imageURL{URL: chatImageURL(material.Body, material.URL)}})
		case mediaAudio:
			if len(material.Body) == 0 || exceedsShortAudioLimit(material.Body) {
				continue
			}
			transcript, asrTokens, err := p.transcribeAudio(ctx, material.Body)
			if err != nil {
				continue
			}
			tokens += asrTokens
			if strings.TrimSpace(transcript) != "" {
				user += "\n音频转写：\n" + transcript
			}
		}
	}
	models := p.text
	var messages []chatMessage
	if len(imageParts) > 0 {
		content := []any{map[string]string{"type": "text", "text": user}}
		content = append(content, imageParts...)
		messages = []chatMessage{
			{Role: "system", Content: system},
			{Role: "user", Content: content},
		}
		models = p.ocr
	} else {
		messages = []chatMessage{
			{Role: "system", Content: system},
			{Role: "user", Content: user},
		}
	}
	text, chatTokens, err := p.completeChat(ctx, models, messages)
	if err != nil {
		return ProviderResponse{}, err
	}
	return ProviderResponse{Tokens: tokens + chatTokens, RawText: text, Text: text}, nil
}

