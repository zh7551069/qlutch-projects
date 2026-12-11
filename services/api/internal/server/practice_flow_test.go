package server

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
)

func TestPracticeFlowChargesOnceAndFinishesThePoint(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800091001")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	other, _, _ := h.register(t, "13800091002")
	h.onboard(t, other)

	unready := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-unready", access)
	if unready.StatusCode != http.StatusConflict || !strings.Contains(unready.Body.String(), "PRACTICE_MAP_NOT_READY") {
		t.Fatalf("unready = %d %s", unready.StatusCode, unready.Body)
	}

	points := []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "量子力学入门", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "第二章", Position: 1},
	}
	for i, title := range []string{"波粒二象性", "量子叠加", "测不准", "隧穿", "自旋", "纠缠"} {
		points = append(points, knowledge.SeedNode{ID: "pt-" + title, ParentID: "ch", Kind: "point", Title: title, Position: i + 2, Crystal: "unlearned"})
	}
	if err := h.know.TestingSeedMap(context.Background(), packID, points); err != nil {
		t.Fatal(err)
	}

	active := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/practice-sessions/active", "", "", access)
	if active.StatusCode != http.StatusOK || !strings.Contains(active.Body.String(), `"session":null`) {
		t.Fatalf("active empty = %d %s", active.StatusCode, active.Body)
	}

	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-1", access)
	if gen.StatusCode != http.StatusAccepted || !strings.Contains(gen.Body.String(), `"status":"succeeded"`) {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}

	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-波粒二象性"}`, "start-1", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	if session.Focus != 15 || session.Total != 3 || session.Mode != "强化记忆" {
		t.Fatalf("session = %s", started.Body)
	}

	// old actions rejected
	legacy := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", `{"card_id":"`+session.Cards[0].ID+`","selected_option_ids":["a"],"action":"next"}`, "legacy-1", access)
	if legacy.StatusCode != http.StatusBadRequest || !strings.Contains(legacy.Body.String(), "VALIDATION_ERROR") {
		t.Fatalf("legacy selected = %d %s", legacy.StatusCode, legacy.Body)
	}
	legacy2 := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", `{"card_id":"`+session.Cards[0].ID+`","option_id":"a","action":"next"}`, "legacy-2", access)
	if legacy2.StatusCode != http.StatusBadRequest || !strings.Contains(legacy2.Body.String(), "PRACTICE_ACTION_MISMATCH") {
		t.Fatalf("legacy next = %d %s", legacy2.StatusCode, legacy2.Body)
	}

	hint := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/hints", `{"card_id":"`+session.Cards[0].ID+`"}`, "hint-1", access)
	if hint.StatusCode != http.StatusOK || !strings.Contains(hint.Body.String(), `"hint_remaining_today":4`) {
		t.Fatalf("hint = %d %s", hint.StatusCode, hint.Body)
	}
	skip := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/focus-skips", `{"method":"coins"}`, "", access)
	if skip.StatusCode != http.StatusForbidden || !strings.Contains(skip.Body.String(), "FEATURE_NOT_STARTED") {
		t.Fatalf("skip = %d %s", skip.StatusCode, skip.Body)
	}
	shop := h.raw(t, http.MethodPost, "/v1/economy/shop/hint-packs", `{"sku":"small"}`, "", access)
	if shop.StatusCode != http.StatusForbidden || !strings.Contains(shop.Body.String(), "FEATURE_NOT_STARTED") {
		t.Fatalf("shop = %d %s", shop.StatusCode, shop.Body)
	}

	var lastAnswer []byte
	for i := 0; i < session.Total; i++ {
		live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access)
		cur := decodeSession(t, live.Body.Bytes())
		card := cardByID(cur, cur.Current)
		if card.ID == "" {
			card = cur.Cards[0]
			for _, c := range cur.Cards {
				if !c.Passed {
					card = c
					break
				}
			}
		}
		lastAnswer = judgeCorrect(t, h, access, session.ID, card)
	}
	var judged struct {
		Correct  bool   `json:"correct"`
		Combo    int    `json:"combo"`
		ComboHit bool   `json:"combo_hit_3"`
		Delta    int    `json:"experience_delta"`
		Coins    int    `json:"coins_delta"`
		Status   string `json:"session_status"`
		XPTotal  int    `json:"xp_total"`
		Result   *struct {
			Crystal string `json:"crystal_state"`
			Correct int    `json:"correct_count"`
			Total   int    `json:"total_count"`
		} `json:"result"`
	}
	if err := json.Unmarshal(lastAnswer, &judged); err != nil {
		t.Fatal(err)
	}
	if !judged.Correct || judged.Combo != 3 || !judged.ComboHit || judged.Delta <= 0 || judged.Coins < 0 || judged.Status != "completed" || judged.Result == nil || judged.Result.Crystal != "mastered" {
		t.Fatalf("final = %+v body=%s", judged, lastAnswer)
	}

	for i, title := range []string{"量子叠加", "测不准", "隧穿", "自旋"} {
		opened := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-`+title+`"}`, "start-next-"+string(rune('a'+i)), access)
		if opened.StatusCode != http.StatusCreated {
			t.Fatalf("start %s = %d %s", title, opened.StatusCode, opened.Body)
		}
		finishSession(t, h, access, decodeSession(t, opened.Body.Bytes()))
	}
	blocked := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-纠缠"}`, "start-quota", access)
	if blocked.StatusCode != http.StatusConflict || !strings.Contains(blocked.Body.String(), "PRACTICE_QUOTA_EXHAUSTED") {
		t.Fatalf("quota = %d %s", blocked.StatusCode, blocked.Body)
	}
}

func TestPracticeFocusRegenAndWrongHeart(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800091003")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	title := "一、二、三"
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: title, Position: 2, Crystal: "unlearned"},
	}); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{"node_id":"pt"}`, "gen-long", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	now := time.Date(2026, 12, 12, 1, 0, 0, 0, time.UTC)
	h.know.TestingSetClock(func() time.Time { return now })
	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-long", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	if session.Focus != 15 {
		t.Fatalf("focus start = %+v", session)
	}
	card := session.Cards[0]
	wrongOpt := "b"
	if card.Type == "true_false" {
		wrongOpt = "opt_wrong"
		if indexOfCard(session, card.ID)%2 == 1 {
			wrongOpt = "opt_right"
		}
	}
	body := `{"card_id":"` + card.ID + `","option_id":"` + wrongOpt + `","action":"judge"}`
	answered := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", body, "wrong-1", access)
	if answered.StatusCode != http.StatusOK || !strings.Contains(answered.Body.String(), `"focus_remaining":14`) || !strings.Contains(answered.Body.String(), `"stay_on_card":true`) {
		t.Fatalf("wrong = %d %s", answered.StatusCode, answered.Body)
	}
	adv := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", `{"card_id":"`+card.ID+`","action":"advance"}`, "adv-1", access)
	if adv.StatusCode != http.StatusOK {
		t.Fatalf("advance = %d %s", adv.StatusCode, adv.Body)
	}
	revealCard := decodeSession(t, h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access).Body.Bytes())
	cur := cardByID(revealCard, revealCard.Current)
	if cur.ID == "" {
		cur = revealCard.Cards[0]
	}
	revealed := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", `{"card_id":"`+cur.ID+`","action":"reveal"}`, "reveal-1", access)
	if revealed.StatusCode != http.StatusOK || !strings.Contains(revealed.Body.String(), `"focus_remaining":14`) || !strings.Contains(revealed.Body.String(), `"stay_on_card":true`) {
		t.Fatalf("reveal = %d %s", revealed.StatusCode, revealed.Body)
	}
}

type practiceCardSnap struct {
	ID        string `json:"card_id"`
	Type      string `json:"type"`
	TypeLabel string `json:"type_label"`
	IsLast    bool   `json:"is_last"`
	Passed    bool   `json:"passed_in_session"`
	Options   []struct {
		ID string `json:"option_id"`
	} `json:"options"`
}

type practiceSessionSnap struct {
	ID                string             `json:"session_id"`
	Mode              string             `json:"mode_label"`
	Focus             int                `json:"focus_remaining"`
	Experience        int                `json:"experience"`
	PracticeRemaining int                `json:"practice_remaining_today"`
	Total             int                `json:"total_count"`
	Current           string             `json:"current_card_id"`
	Cards             []practiceCardSnap `json:"cards"`
}

func decodeSession(t *testing.T, raw []byte) practiceSessionSnap {
	t.Helper()
	var session practiceSessionSnap
	if err := json.Unmarshal(raw, &session); err != nil {
		t.Fatal(err)
	}
	return session
}

func cardByID(session practiceSessionSnap, id string) practiceCardSnap {
	for _, card := range session.Cards {
		if card.ID == id {
			return card
		}
	}
	return practiceCardSnap{}
}

func correctOptionID(card practiceCardSnap, index int) string {
	switch card.Type {
	case "multiple_choice":
		return "a"
	case "true_false":
		if index%2 == 0 {
			return "opt_right"
		}
		return "opt_wrong"
	default:
		return "a"
	}
}

func judgeCorrect(t *testing.T, h *knowledgeHarness, access, sessionID string, card practiceCardSnap) []byte {
	t.Helper()
	idx := 0
	if card.Type == "true_false" {
		// rely on stem parity via option text is hard; try both known correct ids via option_verdicts
	}
	opt := correctOptionID(card, idx)
	if card.Type == "multiple_choice" {
		// judge a then c
		for _, id := range []string{"a", "c"} {
			body := `{"card_id":"` + card.ID + `","option_id":"` + id + `","action":"judge"}`
			answered := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+sessionID+"/answers", body, "ans-"+card.ID+"-"+id, access)
			if answered.StatusCode != http.StatusOK {
				t.Fatalf("judge multi %s = %d %s", id, answered.StatusCode, answered.Body)
			}
			if id == "c" {
				return answered.Body.Bytes()
			}
		}
	}
	body := `{"card_id":"` + card.ID + `","option_id":"` + opt + `","action":"judge"}`
	answered := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+sessionID+"/answers", body, "ans-"+card.ID, access)
	if answered.StatusCode != http.StatusOK {
		t.Fatalf("judge %s = %d %s", card.ID, answered.StatusCode, answered.Body)
	}
	return answered.Body.Bytes()
}

func finishSession(t *testing.T, h *knowledgeHarness, access string, session practiceSessionSnap) {
	t.Helper()
	for i := 0; i < 40; i++ {
		live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access)
		if strings.Contains(live.Body.String(), `"status":"completed"`) {
			return
		}
		cur := decodeSession(t, live.Body.Bytes())
		card := cardByID(cur, cur.Current)
		if card.ID == "" {
			for _, c := range cur.Cards {
				if !c.Passed {
					card = c
					break
				}
			}
		}
		if card.ID == "" {
			return
		}
		judgeCorrect(t, h, access, session.ID, card)
	}
	t.Fatalf("session did not complete")
}

func indexOfCard(session practiceSessionSnap, id string) int {
	for i, card := range session.Cards {
		if card.ID == id {
			return i
		}
	}
	return 0
}
