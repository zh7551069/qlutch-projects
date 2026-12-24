package airuntime

import (
	"context"
	"strings"
	"unicode/utf8"
)

// S01Input is one map attempt. Body is split inside the runtime and is not stored.
type S01Input struct {
	LearningMode string
	ContentType  string
	Body         []byte
	// URL is an optional direct image URL (signed object-storage GET). When set
	// for an image, the provider sends the URL to the model instead of
	// base64-encoding Body. Body may still be set for fingerprint/cache.
	URL    string
	PackID string
	JobID  string
	// Materials, when non-empty, carries every material of the pack in upload
	// order. RunS01 sends them in one call so the model can review all photos
	// and outline chapters/sections that span several images before mining.
	Materials []S02Material
}

// S01Output is an enterable map. CacheHit means the provider was not called again.
type S01Output struct {
	Map      MapTree
	CacheHit bool
}

// NodeRef is a map point selected for a small prefetch. Title is not the textbook.
type NodeRef struct {
	ID            string
	Title         string
	ParentTitle   string
	SiblingTitles []string
}

// S02Material is one pack material excerpt or original bytes for a question call.
type S02Material struct {
	ContentType string
	Body        []byte
	// URL is an optional direct image URL (signed object-storage GET); the
	// provider sends it to the model instead of base64-encoding Body.
	URL string
}

// S02Input asks for a small batch on the current node and the next one.
// Practice generation sets Practice and supplies the pack materials.
type S02Input struct {
	LearningMode  string
	Nodes         []NodeRef
	PackID        string
	JobID         string
	Materials     []S02Material
	Practice      bool
	QuestionLimit int
}

// S02Output is the truncated prefetch. It does not change the import job.
type S02Output struct {
	Questions  []Question
	SkipReason string
	RawText    string
}

// RunS01 runs one S01 attempt through Call unless the same material and
// template version are already cached. Success and failure both append a row.
func (r *Runtime) RunS01(ctx context.Context, in S01Input) (S01Output, error) {
	if err := ctx.Err(); err != nil {
		return S01Output{}, err
	}
	if len(in.Materials) > 0 {
		return r.runS01Materials(ctx, in)
	}
	subclass, tier, media, ok := route(in.ContentType)
	if !ok {
		return S01Output{}, ErrSubclassRequired
	}
	index, err := r.nextIndex(ctx, in.JobID, SceneS01)
	if err != nil {
		return S01Output{}, err
	}
	base := r.s01Base(in, subclass, tier, media, index)
	version := r.template(SceneS01)
	base.TemplateVersion = version
	if version == "" {
		return S01Output{}, r.failAttempt(ctx, base, ErrNoTemplate)
	}
	if r.isStopped(SceneS01) {
		return S01Output{}, r.failAttempt(ctx, base, ErrSceneStopped)
	}
	if tree, hit := r.cached(fingerprint(in.Body), version); hit {
		base.Success = true
		base.CacheHit = true
		base.Tokens = 0
		base.MetricValue = 0
		if err := r.append(ctx, base); err != nil {
			return S01Output{}, err
		}
		return S01Output{Map: tree, CacheHit: true}, nil
	}
	imageURL := strings.TrimSpace(in.URL)
	urlImage := imageURL != "" && media == mediaImage
	var parts [][]byte
	if urlImage {
		// The model fetches the signed URL itself; Body stays for fingerprint/cache.
		parts = [][]byte{[]byte(imageURL)}
	} else {
		parts = split(media, in.Body)
		if len(parts) == 0 || !fragmentsStayApart(in.Body, parts) {
			return S01Output{}, r.failAttempt(ctx, base, ErrFragmentBoundary)
		}
	}
	var tokens int
	var merged MapTree
	for _, part := range parts {
		entry := LedgerEntry{
			SceneCode:       SceneS01,
			Subclass:        subclass,
			Tier:            tier,
			TemplateVersion: version,
			Media:           media,
			Fragments:       [][]byte{part},
			LearningMode:    in.LearningMode,
		}
		if urlImage {
			entry.FragmentURLs = []string{imageURL}
		}
		res, callErr := r.Call(ctx, entry)
		if callErr != nil {
			return S01Output{}, r.failAttempt(ctx, base, callErr)
		}
		tokens += res.Tokens
		merged = mergeTree(merged, res.Map)
	}
	base.MetricValue = metricValue(media, in.Body, len(parts))
	if !mapEnterable(merged) || leaksSource(merged, parts) {
		base.Tokens = tokens
		return S01Output{}, r.failAttempt(ctx, base, ErrNotEnterable)
	}
	base.Success = true
	base.Tokens = tokens
	if err := r.append(ctx, base); err != nil {
		return S01Output{}, err
	}
	r.remember(fingerprint(in.Body), version, merged)
	return S01Output{Map: merged}, nil
}

// runS01Materials reviews every material of the pack in one S01 call. The map
// prompt asks the model to outline chapters/sections across all photos first
// (multi-photo chapters stay one node) and then return the section-level map.
func (r *Runtime) runS01Materials(ctx context.Context, in S01Input) (S01Output, error) {
	subclass, tier, media, ok := routeMaterials(in.Materials)
	if !ok {
		return S01Output{}, ErrSubclassRequired
	}
	index, err := r.nextIndex(ctx, in.JobID, SceneS01)
	if err != nil {
		return S01Output{}, err
	}
	fp := fingerprintMaterials(in.Materials)
	base := Entry{
		SceneCode:   SceneS01,
		Subclass:    subclass,
		Tier:        tier,
		RetryIndex:  index,
		PackID:      in.PackID,
		JobID:       in.JobID,
		Caller:      CallerLearner,
		Fingerprint: fp,
		MetricKind:  metricKind(media),
	}
	version := r.template(SceneS01)
	base.TemplateVersion = version
	if version == "" {
		return S01Output{}, r.failAttempt(ctx, base, ErrNoTemplate)
	}
	if r.isStopped(SceneS01) {
		return S01Output{}, r.failAttempt(ctx, base, ErrSceneStopped)
	}
	if tree, hit := r.cached(fp, version); hit {
		base.Success = true
		base.CacheHit = true
		base.Tokens = 0
		base.MetricValue = 0
		if err := r.append(ctx, base); err != nil {
			return S01Output{}, err
		}
		return S01Output{Map: tree, CacheHit: true}, nil
	}
	entry := LedgerEntry{
		SceneCode:       SceneS01,
		Subclass:        subclass,
		Tier:            tier,
		TemplateVersion: version,
		Media:           media,
		LearningMode:    in.LearningMode,
	}
	var bodies [][]byte
	metric := 0
	for _, material := range in.Materials {
		ct := strings.TrimSpace(material.ContentType)
		if ct == "" {
			ct = "text/plain"
		}
		body := append([]byte(nil), material.Body...)
		url := strings.TrimSpace(material.URL)
		if len(body) == 0 && url == "" {
			continue
		}
		entry.Fragments = append(entry.Fragments, body)
		entry.FragmentMedia = append(entry.FragmentMedia, ct)
		entry.FragmentURLs = append(entry.FragmentURLs, url)
		if len(body) > 0 {
			bodies = append(bodies, body)
		}
		if _, _, partMedia, good := route(ct); good {
			metric += metricValue(partMedia, body, len(split(partMedia, body)))
		} else {
			metric++
		}
	}
	if len(entry.Fragments) == 0 {
		return S01Output{}, r.failAttempt(ctx, base, ErrFragmentBoundary)
	}
	res, callErr := r.Call(ctx, entry)
	if callErr != nil {
		return S01Output{}, r.failAttempt(ctx, base, callErr)
	}
	base.MetricValue = metric
	if !mapEnterable(res.Map) || leaksSource(res.Map, bodies) {
		base.Tokens = res.Tokens
		return S01Output{}, r.failAttempt(ctx, base, ErrNotEnterable)
	}
	base.Success = true
	base.Tokens = res.Tokens
	if err := r.append(ctx, base); err != nil {
		return S01Output{}, err
	}
	r.remember(fp, version, res.Map)
	return S01Output{Map: res.Map}, nil
}

// FailS01 records an S01 attempt that stopped before a provider call.
// It does not invent OCR or ASR when the route is text.
func (r *Runtime) FailS01(ctx context.Context, in S01Input) error {
	if err := ctx.Err(); err != nil {
		return err
	}
	subclass, tier, media, ok := route(in.ContentType)
	if !ok {
		return ErrSubclassRequired
	}
	index, err := r.nextIndex(ctx, in.JobID, SceneS01)
	if err != nil {
		return err
	}
	base := r.s01Base(in, subclass, tier, media, index)
	base.TemplateVersion = r.template(SceneS01)
	base.Success = false
	return r.append(ctx, base)
}

// RunS02 prefetches a small batch after the caller has committed map_ready.
// More nodes than the current and next one are refused. The cap is not a
// locked product number. One hundred is not the batch size.
func (r *Runtime) RunS02(ctx context.Context, in S02Input) (S02Output, error) {
	if err := ctx.Err(); err != nil {
		return S02Output{}, err
	}
	if len(in.Nodes) == 0 {
		return S02Output{}, nil
	}
	index, err := r.nextIndex(ctx, in.JobID, SceneS02)
	if err != nil {
		return S02Output{}, err
	}
	base := Entry{
		SceneCode:       SceneS02,
		Subclass:        SubclassPrefetch,
		Tier:            TierLight,
		RetryIndex:      index,
		PackID:          in.PackID,
		JobID:           in.JobID,
		Caller:          CallerLearner,
		TemplateVersion: r.template(SceneS02),
		MetricKind:      metricFragments,
	}
	limit := prefetchPerNode
	nodeCap := prefetchNodes
	modelDecides := false
	if in.Practice {
		nodeCap = practiceNodes
		if in.QuestionLimit > 0 {
			limit = in.QuestionLimit
		} else {
			// 0 => model decides how many cards this knowledge point needs.
			limit = 0
			modelDecides = true
		}
	}
	if len(in.Nodes) > nodeCap || base.TemplateVersion == "" || r.isStopped(SceneS02) {
		base.MetricValue = len(in.Nodes)
		return S02Output{}, r.failAttempt(ctx, base, ErrFragmentBoundary)
	}
	var tokens int
	var questions []Question
	var lastSkip string
	var lastRaw string
	for _, node := range in.Nodes {
		entry := LedgerEntry{
			SceneCode:       SceneS02,
			Subclass:        SubclassPrefetch,
			Tier:            TierLight,
			TemplateVersion: base.TemplateVersion,
			NodeTitle:       node.Title,
			ParentTitle:     node.ParentTitle,
			SiblingTitles:   append([]string(nil), node.SiblingTitles...),
			QuestionLimit:   limit,
			LearningMode:    in.LearningMode,
		}
		if in.Practice && len(in.Materials) > 0 {
			for _, material := range in.Materials {
				materialURL := strings.TrimSpace(material.URL)
				if len(material.Body) == 0 && materialURL == "" {
					continue
				}
				ct := material.ContentType
				if ct == "" {
					ct = "text/plain"
				}
				entry.Fragments = append(entry.Fragments, material.Body)
				entry.FragmentMedia = append(entry.FragmentMedia, ct)
				entry.FragmentURLs = append(entry.FragmentURLs, materialURL)
			}
			if len(entry.FragmentMedia) > 0 {
				entry.Media = entry.FragmentMedia[0]
			}
		} else {
			material := pickMaterial(node.Title, in.Materials)
			entry.Media = material.ContentType
			materialURL := strings.TrimSpace(material.URL)
			if len(material.Body) > 0 || materialURL != "" {
				entry.Fragments = [][]byte{material.Body}
				entry.FragmentURLs = []string{materialURL}
			}
		}
		res, callErr := r.Call(ctx, entry)
		if callErr != nil {
			base.Tokens = 0
			base.MetricValue = len(in.Nodes)
			return S02Output{}, r.failAttempt(ctx, base, callErr)
		}
		tokens += res.Tokens
		lastSkip = res.SkipReason
		lastRaw = res.RawText
		kept := 0
		for _, question := range res.Questions {
			if !modelDecides && kept >= limit {
				break
			}
			if in.Practice {
				// Keep original stem so the knowledge layer can log too_long vs invalid.
				stem := strings.TrimSpace(question.Stem)
				if stem == "" {
					continue
				}
				item := question
				item.NodeID = node.ID
				item.Stem = stem
				questions = append(questions, item)
				kept++
				continue
			}
			stem := trimStem(question.Stem)
			if stem == "" {
				continue
			}
			questions = append(questions, Question{NodeID: node.ID, Stem: stem})
			kept++
		}
	}
	base.Success = true
	base.Tokens = tokens
	base.MetricValue = len(in.Nodes)
	if err := r.append(ctx, base); err != nil {
		return S02Output{}, err
	}
	return S02Output{Questions: questions, SkipReason: lastSkip, RawText: lastRaw}, nil
}

func (r *Runtime) s01Base(in S01Input, subclass, tier, media string, index int) Entry {
	return Entry{
		SceneCode:   SceneS01,
		Subclass:    subclass,
		Tier:        tier,
		RetryIndex:  index,
		PackID:      in.PackID,
		JobID:       in.JobID,
		Caller:      CallerLearner,
		Fingerprint: fingerprint(in.Body),
		MetricKind:  metricKind(media),
	}
}

func (r *Runtime) failAttempt(ctx context.Context, entry Entry, cause error) error {
	entry.Success = false
	entry.CacheHit = false
	if err := r.append(ctx, entry); err != nil {
		return err
	}
	if cause == nil {
		return ErrNotEnterable
	}
	return cause
}

func metricValue(media string, body []byte, parts int) int {
	switch media {
	case mediaImage:
		return 1
	case mediaAudio:
		return len(body)
	default:
		return parts
	}
}

func (r *Runtime) cached(fp, version string) (MapTree, bool) {
	if fp == "" || version == "" {
		return MapTree{}, false
	}
	r.mu.Lock()
	defer r.mu.Unlock()
	tree, ok := r.reuse[fp+"\n"+version]
	return tree, ok
}

func (r *Runtime) remember(fp, version string, tree MapTree) {
	if fp == "" || version == "" {
		return
	}
	r.mu.Lock()
	r.reuse[fp+"\n"+version] = tree
	r.mu.Unlock()
}

func trimStem(stem string) string {
	if stem == "" || utf8.RuneCountInString(stem) > maxTitleRunes {
		return ""
	}
	for _, r := range stem {
		if r == '\n' || r == '\r' {
			return ""
		}
	}
	return stem
}

func trimPracticeStem(stem string) string {
	stem = trimStem(stem)
	if stem == "" || utf8.RuneCountInString(stem) > maxPracticeStem {
		return ""
	}
	return stem
}

func pickMaterial(title string, materials []S02Material) S02Material {
	if len(materials) == 0 {
		return S02Material{}
	}
	title = strings.TrimSpace(title)
	if title != "" {
		for _, item := range materials {
			if item.ContentType == "text/plain" && strings.Contains(string(item.Body), title) {
				return item
			}
		}
	}
	for _, item := range materials {
		if len(item.Body) > 0 || strings.TrimSpace(item.URL) != "" {
			return item
		}
	}
	return S02Material{}
}

// SummarizePackTitle asks the provider for a short pack name from one material.
// It does not commit a knowledge map or import job.
func (r *Runtime) SummarizePackTitle(ctx context.Context, contentType string, body []byte) (string, error) {
	if err := ctx.Err(); err != nil {
		return "", err
	}
	provider := r.currentProvider()
	if r == nil || provider == nil {
		return "", ErrSubclassRequired
	}
	res, err := provider.Complete(ctx, ProviderRequest{
		SceneCode: "TITLE",
		Subclass:  SubclassTitle,
		Tier:      TierRecognize,
		Fragment:  body,
		Media:     contentType,
	})
	if err != nil {
		return "", err
	}
	return res.Text, nil
}

// ChatReply returns a plain-text assistant reply for the AI chat composer.
func (r *Runtime) ChatReply(ctx context.Context, message string) (string, error) {
	if err := ctx.Err(); err != nil {
		return "", err
	}
	provider := r.currentProvider()
	if r == nil || provider == nil {
		return "", ErrSubclassRequired
	}
	res, err := provider.Complete(ctx, ProviderRequest{
		SceneCode: "CHAT",
		Subclass:  SubclassChat,
		Tier:      TierLight,
		Fragment:  []byte(message),
	})
	if err != nil {
		return "", err
	}
	return res.Text, nil
}

// S03CourseInput asks the model for a full step-course JSON.
type S03CourseInput struct {
	PackID       string
	NodeTitle    string
	MaterialName string
	UserText     string
	// Materials are the pack's imported materials; images are sent to the
	// model as signed URLs or bytes, text materials also appear in UserText.
	Materials []S02Material
}

// AskS04Input asks the model for a follow-up reply JSON inside a course step.
type AskS04Input struct {
	UserText string
	// Materials are the pack's imported materials; images are attached to the
	// model request as signed URLs or bytes.
	Materials []S02Material
}

// RunS03Course calls the provider with the S03 system prompt and the caller-built user text.
func (r *Runtime) RunS03Course(ctx context.Context, in S03CourseInput) (string, error) {
	if err := ctx.Err(); err != nil {
		return "", err
	}
	provider := r.currentProvider()
	if r == nil || provider == nil {
		return "", ErrSubclassRequired
	}
	template := DefaultS03Prompt
	if stored, ok := lookupScenePrompt(SceneS03); ok {
		template = EffectiveS03Prompt(stored)
	} else if r.prompts != nil {
		if v := strings.TrimSpace(r.template(SceneS03)); v != "" {
			template = EffectiveS03Prompt(v)
		}
	}
	res, err := provider.Complete(ctx, ProviderRequest{
		SceneCode:       SceneS03,
		Subclass:        SubclassStepCourse,
		Tier:            TierLight,
		TemplateVersion: template,
		Fragment:        []byte(in.UserText),
		NodeTitle:       in.NodeTitle,
		Materials:       in.Materials,
	})
	if err != nil {
		return "", err
	}
	out := strings.TrimSpace(res.RawText)
	if out == "" {
		out = strings.TrimSpace(res.Text)
	}
	return out, nil
}

// AskS04Followup calls the provider with the S04 system prompt.
func (r *Runtime) AskS04Followup(ctx context.Context, in AskS04Input) (string, error) {
	if err := ctx.Err(); err != nil {
		return "", err
	}
	provider := r.currentProvider()
	if r == nil || provider == nil {
		return "", ErrSubclassRequired
	}
	template := DefaultS04Prompt
	if stored, ok := lookupScenePrompt(SceneS04); ok {
		template = EffectiveS04Prompt(stored)
	} else if r.prompts != nil {
		if v := strings.TrimSpace(r.template(SceneS04)); v != "" {
			template = EffectiveS04Prompt(v)
		}
	}
	res, err := provider.Complete(ctx, ProviderRequest{
		SceneCode:       SceneS04,
		Subclass:        SubclassStepAsk,
		Tier:            TierLight,
		TemplateVersion: template,
		Fragment:        []byte(in.UserText),
		Materials:       in.Materials,
	})
	if err != nil {
		return "", err
	}
	out := strings.TrimSpace(res.RawText)
	if out == "" {
		out = strings.TrimSpace(res.Text)
	}
	return out, nil
}
