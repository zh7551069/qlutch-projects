package airuntime

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"
	"testing"
)

func TestS01MultiMaterialsGoesOutAsOneOutlineRequest(t *testing.T) {
	calls := 0
	fake := &fakeVendor{handler: func(path string, body []byte, model string) (int, any) {
		calls++
		if !strings.Contains(path, "chat/completions") {
			return http.StatusBadRequest, map[string]any{}
		}
		raw := string(body)
		if strings.Count(raw, "https://oss.example.test/shot-") != 2 {
			return http.StatusBadRequest, map[string]any{"error": map[string]string{"message": "expected two image urls"}}
		}
		if strings.Contains(raw, "data:image") {
			return http.StatusBadRequest, map[string]any{"error": map[string]string{"message": "base64 was sent"}}
		}
		var payload struct {
			Messages []struct {
				Content json.RawMessage `json:"content"`
			} `json:"messages"`
		}
		if err := json.Unmarshal(body, &payload); err != nil || len(payload.Messages) != 2 {
			return http.StatusBadRequest, map[string]any{"error": map[string]string{"message": "bad messages"}}
		}
		if !strings.Contains(string(payload.Messages[0].Content), "先通览全部材料") {
			return http.StatusBadRequest, map[string]any{"error": map[string]string{"message": "outline prompt missing"}}
		}
		return http.StatusOK, chatResult(sampleMapJSON(), 9, 0, 0)
	}}
	srv := fake.server(t)
	rt, rec := installedRuntime(t, srv.URL, "test-key", "")
	out, err := rt.RunS01(context.Background(), S01Input{
		ContentType: "image/jpeg",
		Body:        []byte{0xff, 0xd8, 0xff, 0x01},
		PackID:      "pack_multi",
		JobID:       "job_multi",
		Materials: []S02Material{
			{ContentType: "image/jpeg", Body: []byte{0xff, 0xd8, 0xff, 0x01}, URL: "https://oss.example.test/shot-0.jpg"},
			{ContentType: "image/jpeg", Body: []byte{0xff, 0xd8, 0xff, 0x02}, URL: "https://oss.example.test/shot-1.jpg"},
		},
	})
	if err != nil || !mapEnterable(out.Map) {
		t.Fatalf("out=%+v err=%v", out, err)
	}
	if calls != 1 {
		t.Fatalf("provider calls = %d, want 1", calls)
	}
	rows, err := rec.List(context.Background(), Query{SceneCode: SceneS01})
	if err != nil || len(rows) != 1 || rows[0].Subclass != SubclassOCR || rows[0].Tier != TierRecognize || rows[0].MetricValue != 2 || rows[0].Tokens != 9 || rows[0].Fingerprint == "" {
		t.Fatalf("rows = %+v err=%v", rows, err)
	}
	// 同样材料再跑一次命中缓存，不再调模型。
	again, err := rt.RunS01(context.Background(), S01Input{
		ContentType: "image/jpeg",
		PackID:      "pack_multi",
		JobID:       "job_multi",
		Materials: []S02Material{
			{ContentType: "image/jpeg", Body: []byte{0xff, 0xd8, 0xff, 0x01}, URL: "https://oss.example.test/shot-0.jpg"},
			{ContentType: "image/jpeg", Body: []byte{0xff, 0xd8, 0xff, 0x02}, URL: "https://oss.example.test/shot-1.jpg"},
		},
	})
	if err != nil || !again.CacheHit || calls != 1 {
		t.Fatalf("cache out=%+v err=%v calls=%d", again, err, calls)
	}
}
