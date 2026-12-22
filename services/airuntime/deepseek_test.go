package airuntime

import (
	"context"
	"net/http"
	"strings"
	"testing"
)

func TestDeepSeekEnvRoutesChatToDeepSeekAndASRToLegacy(t *testing.T) {
	rt := New()
	installFrom(rt, func(key string) string {
		switch key {
		case envAPIKey:
			return "legacy-key"
		case envBaseURL:
			return "http://127.0.0.1:9"
		case envDeepSeekKey:
			return "ds-key"
		case envDeepSeekBase:
			return "http://127.0.0.1:8"
		default:
			return ""
		}
	})
	hp, ok := rt.currentProvider().(*hybridProvider)
	if !ok {
		t.Fatalf("provider type %T, want hybrid", rt.currentProvider())
	}
	main, ok := hp.main.(*httpProvider)
	if !ok || main.baseURL != "http://127.0.0.1:8" || main.key != "ds-key" || main.chatPath != deepSeekChatPath {
		t.Fatalf("main provider = %+v", hp.main)
	}
	if main.ocr.primary != "deepseek-flash" || main.text.primary != "deepseek-flash" {
		t.Fatalf("deepseek models ocr=%s text=%s", main.ocr.primary, main.text.primary)
	}
	legacy, ok := hp.asr.(*httpProvider)
	if !ok || legacy.baseURL != "http://127.0.0.1:9" || legacy.key != "legacy-key" {
		t.Fatalf("asr provider = %+v", hp.asr)
	}
	if legacy.asr.primary != defaultASRPrimary || legacy.ocr.primary != defaultOCRPrimary {
		t.Fatalf("legacy provider models changed: %+v", legacy)
	}
	if main.asrDelegate != legacy {
		t.Fatal("deepseek provider has no asr delegate")
	}
}

func TestDeepSeekModelOverride(t *testing.T) {
	rt := New()
	installFrom(rt, func(key string) string {
		switch key {
		case envDeepSeekKey:
			return "ds-key"
		case envDeepSeekBase:
			return "http://127.0.0.1:8"
		case envDeepSeekModel:
			return "deepseek-v4-pro"
		default:
			return ""
		}
	})
	ds, ok := rt.currentProvider().(*httpProvider)
	if !ok {
		t.Fatalf("provider type %T", rt.currentProvider())
	}
	if ds.ocr.primary != "deepseek-v4-pro" || ds.text.primary != "deepseek-v4-pro" {
		t.Fatalf("models ocr=%s text=%s", ds.ocr.primary, ds.text.primary)
	}
}

func TestDeepSeekWithoutLegacyInstallsDirectly(t *testing.T) {
	rt := New()
	installFrom(rt, func(key string) string {
		switch key {
		case envDeepSeekKey:
			return "ds-key"
		case envDeepSeekBase:
			return "http://127.0.0.1:8"
		default:
			return ""
		}
	})
	ds, ok := rt.currentProvider().(*httpProvider)
	if !ok || ds.baseURL != "http://127.0.0.1:8" || ds.chatPath != deepSeekChatPath {
		t.Fatalf("provider = %+v", rt.currentProvider())
	}
}

func TestDeepSeekWithoutBaseKeepsLegacyProvider(t *testing.T) {
	rt := New()
	installFrom(rt, func(key string) string {
		switch key {
		case envAPIKey:
			return "legacy-key"
		case envBaseURL:
			return "http://127.0.0.1:9"
		case envDeepSeekKey:
			return "ds-key"
		default:
			return ""
		}
	})
	legacy, ok := rt.currentProvider().(*httpProvider)
	if !ok || legacy.baseURL != "http://127.0.0.1:9" {
		t.Fatalf("provider = %+v", rt.currentProvider())
	}
}

type stubRouteProvider struct {
	name  string
	calls *[]string
}

func (p *stubRouteProvider) Complete(_ context.Context, req ProviderRequest) (ProviderResponse, error) {
	*p.calls = append(*p.calls, p.name+":"+req.Subclass)
	return ProviderResponse{Text: p.name}, nil
}

func TestHybridProviderRoutesAudioToASR(t *testing.T) {
	var calls []string
	hp := &hybridProvider{main: &stubRouteProvider{name: "main", calls: &calls}, asr: &stubRouteProvider{name: "asr", calls: &calls}}
	if _, err := hp.Complete(context.Background(), ProviderRequest{Subclass: SubclassASR}); err != nil {
		t.Fatal(err)
	}
	if _, err := hp.Complete(context.Background(), ProviderRequest{Subclass: SubclassText}); err != nil {
		t.Fatal(err)
	}
	if _, err := hp.Complete(context.Background(), ProviderRequest{Subclass: SubclassOCR}); err != nil {
		t.Fatal(err)
	}
	want := []string{"asr:" + SubclassASR, "main:" + SubclassText, "main:" + SubclassOCR}
	if strings.Join(calls, ",") != strings.Join(want, ",") {
		t.Fatalf("calls = %v, want %v", calls, want)
	}
}

func TestDeepSeekTextCallUsesOpenAIChatPathAndModel(t *testing.T) {
	fake := &fakeVendor{handler: func(path string, body []byte, model string) (int, any) {
		if path != "/chat/completions" {
			return http.StatusNotFound, map[string]any{}
		}
		if model != "deepseek-flash" {
			return http.StatusBadRequest, map[string]any{}
		}
		return http.StatusOK, chatResult(sampleMapJSON(), 7, 0, 0)
	}}
	srv := fake.server(t)
	rt := New()
	rt.SetRecorder(NewMemoryRecorder())
	installFrom(rt, func(key string) string {
		switch key {
		case envDeepSeekKey:
			return "ds-key"
		case envDeepSeekBase:
			return srv.URL
		default:
			return ""
		}
	})
	out, err := rt.RunS01(context.Background(), S01Input{ContentType: "text/plain", Body: []byte("一段材料"), PackID: "p", JobID: "job-ds"})
	if err != nil || !mapEnterable(out.Map) {
		t.Fatalf("s01 = %+v err=%v", out, err)
	}
	calls := fake.snapshot()
	if len(calls) != 1 || calls[0].path != "/chat/completions" || calls[0].model != "deepseek-flash" || calls[0].auth != "Bearer ds-key" {
		t.Fatalf("calls = %+v", calls)
	}
}
