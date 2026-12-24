package knowledge

import (
	"context"
	"encoding/json"
	"net/http"
	"strconv"
	"strings"
)

const practiceRewardEggQuestionsKey = "egg_questions_after_first"

type practiceRewardSettingsStore interface {
	GetPracticeRewardSetting(ctx context.Context, key string) ([]byte, bool, error)
	UpsertPracticeRewardSetting(ctx context.Context, key string, value []byte) error
}

// MountPracticeRewardAdmin registers admin read/write for quiz reward numbers.
func MountPracticeRewardAdmin(mux *http.ServeMux, store practiceRewardSettingsStore) {
	if mux == nil || store == nil {
		return
	}
	mux.HandleFunc("GET /v1/admin/practice-reward-config", func(w http.ResponseWriter, r *http.Request) {
		cfg := practiceRewardConfig()
		raw, _ := json.Marshal(map[string]any{
			"egg_questions_after_first": cfg.EggQuestionsAfterFirst,
		})
		writeJSON(w, http.StatusOK, raw)
	})
	mux.HandleFunc("PUT /v1/admin/practice-reward-config", func(w http.ResponseWriter, r *http.Request) {
		var body struct {
			EggQuestionsAfterFirst *int `json:"egg_questions_after_first"`
		}
		if err := json.NewDecoder(r.Body).Decode(&body); err != nil {
			writeJSON(w, http.StatusBadRequest, []byte(`{"error":{"code":"VALIDATION"}}`))
			return
		}
		if body.EggQuestionsAfterFirst == nil || *body.EggQuestionsAfterFirst < 1 {
			writeJSON(w, http.StatusBadRequest, []byte(`{"error":{"code":"VALIDATION"}}`))
			return
		}
		val, _ := json.Marshal(map[string]any{"value": *body.EggQuestionsAfterFirst})
		if err := store.UpsertPracticeRewardSetting(r.Context(), practiceRewardEggQuestionsKey, val); err != nil {
			writeJSON(w, http.StatusInternalServerError, []byte(`{"error":{"code":"INTERNAL"}}`))
			return
		}
		cfg := practiceRewardConfig()
		cfg.EggQuestionsAfterFirst = *body.EggQuestionsAfterFirst
		SetPracticeRewardConfig(cfg)
		raw, _ := json.Marshal(map[string]any{
			"egg_questions_after_first": cfg.EggQuestionsAfterFirst,
		})
		writeJSON(w, http.StatusOK, raw)
	})
}

// LoadPracticeRewardConfigFromStore overlays DB settings onto the in-process config.
func LoadPracticeRewardConfigFromStore(ctx context.Context, store practiceRewardSettingsStore) {
	if store == nil {
		return
	}
	raw, ok, err := store.GetPracticeRewardSetting(ctx, practiceRewardEggQuestionsKey)
	if err != nil || !ok || len(raw) == 0 {
		return
	}
	var payload struct {
		Value int `json:"value"`
	}
	if err := json.Unmarshal(raw, &payload); err != nil || payload.Value < 1 {
		n, perr := strconv.Atoi(strings.TrimSpace(string(raw)))
		if perr != nil || n < 1 {
			return
		}
		payload.Value = n
	}
	cfg := practiceRewardConfig()
	cfg.EggQuestionsAfterFirst = payload.Value
	SetPracticeRewardConfig(cfg)
}
