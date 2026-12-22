package airuntime

import (
	"net/http"
	"net/url"
	"os"
	"strings"
)

const (
	envAPIKey      = "QLUTCH_LLM_API_KEY"
	envFallbackKey = "ALIYUN_MODEL_API_KEY"
	envBaseURL     = "QLUTCH_LLM_BASE_URL"
	envModelOCR    = "QLUTCH_LLM_MODEL_S01_OCR"
	envModelASR    = "QLUTCH_LLM_MODEL_S01_ASR"
	envModelText   = "QLUTCH_LLM_MODEL_S01_TEXT"

	// DeepSeek switch. When QLUTCH_LLM_DEEPSEEK_API_KEY and
	// QLUTCH_LLM_DEEPSEEK_BASE_URL are both set, S01 text/image map mining,
	// S02 card generation, pack title and chat go to DeepSeek. Audio (ASR)
	// stays on the QLUTCH_LLM_* provider because DeepSeek has no audio model.
	envDeepSeekKey   = "QLUTCH_LLM_DEEPSEEK_API_KEY"
	envDeepSeekBase  = "QLUTCH_LLM_DEEPSEEK_BASE_URL"
	envDeepSeekModel = "QLUTCH_LLM_DEEPSEEK_MODEL"
)

// Configuration defaults used only when the matching model variable is empty.
// A configured value replaces that primary. The alternate is used only when
// the primary is unavailable. These values do not select a tier.
var (
	// qwen3-vl-plus 是通用视觉理解模型：实测能按图里的层级/分组框/连线输出嵌套地图
	// （OCR 专用模型会把架构图拍平成孤立标题或嵌套错位，见 2026-12-22 对比）。
	defaultOCRPrimary   = "qwen3-vl-plus"
	defaultOCRFallback  = "qwen3.8-flash"
	defaultASRPrimary   = "qwen-audio-3.1-asr-flash"
	defaultASRFallback  = "qwen-audio-3.0-asr-flash"
	defaultTextPrimary  = "qwen3.8-flash"
	defaultTextFallback = "qwen3.7-plus"

	defaultDeepSeekModel = "deepseek-flash"
)

// InstallFromEnv installs the provider chain from the process environment.
// Without DeepSeek it installs the QLUTCH_LLM_* provider when both key and base
// URL exist. With DeepSeek key and base URL, chat/text/image work uses
// DeepSeek and audio keeps using the QLUTCH_LLM_* provider when configured.
func InstallFromEnv(rt *Runtime) {
	installFrom(rt, os.Getenv)
}

func installFrom(rt *Runtime, getenv func(string) string) {
	if rt == nil || getenv == nil {
		return
	}
	legacy := legacyProviderFrom(getenv)
	dsKey := strings.TrimSpace(getenv(envDeepSeekKey))
	dsBase := strings.TrimSpace(getenv(envDeepSeekBase))
	if dsKey != "" && usableRoot(dsBase) {
		ds := &httpProvider{
			baseURL:  dsBase,
			key:      dsKey,
			ocr:      modelPair{primary: modelOr(getenv, envDeepSeekModel, defaultDeepSeekModel)},
			text:     modelPair{primary: modelOr(getenv, envDeepSeekModel, defaultDeepSeekModel)},
			chatPath: deepSeekChatPath,
			http:     &http.Client{CheckRedirect: refuseRedirect},
		}
		if legacy != nil {
			ds.asrDelegate = legacy
			rt.SetProvider(&hybridProvider{main: ds, asr: legacy})
			return
		}
		rt.SetProvider(ds)
		return
	}
	if legacy != nil {
		rt.SetProvider(legacy)
	}
}

// legacyProviderFrom builds the QLUTCH_LLM_* provider (Aliyun-compatible
// endpoint) or returns nil when its key or base URL is missing.
func legacyProviderFrom(getenv func(string) string) *httpProvider {
	key := strings.TrimSpace(getenv(envAPIKey))
	if key == "" {
		key = strings.TrimSpace(getenv(envFallbackKey))
	}
	root := strings.TrimSpace(getenv(envBaseURL))
	if key == "" || !usableRoot(root) {
		return nil
	}
	return &httpProvider{
		baseURL: root,
		key:     key,
		ocr: modelPair{
			primary:  modelOr(getenv, envModelOCR, defaultOCRPrimary),
			fallback: defaultOCRFallback,
		},
		asr: modelPair{
			primary:  modelOr(getenv, envModelASR, defaultASRPrimary),
			fallback: defaultASRFallback,
		},
		text: modelPair{
			primary:  modelOr(getenv, envModelText, defaultTextPrimary),
			fallback: defaultTextFallback,
		},
		http: &http.Client{CheckRedirect: refuseRedirect},
	}
}

func modelOr(getenv func(string) string, key, primary string) string {
	if value := strings.TrimSpace(getenv(key)); value != "" {
		return value
	}
	return primary
}

func usableRoot(raw string) bool {
	parsed, err := url.Parse(raw)
	if err != nil {
		return false
	}
	if parsed.Scheme != "http" && parsed.Scheme != "https" {
		return false
	}
	return parsed.Host != ""
}

func refuseRedirect(*http.Request, []*http.Request) error {
	return http.ErrUseLastResponse
}
