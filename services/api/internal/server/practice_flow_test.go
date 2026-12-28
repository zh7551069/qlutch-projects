package server

import (
	"bytes"
	"context"
	"encoding/json"
	"io"
	"net/http"
	"strings"
	"sync"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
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
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)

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
	// 第一题用了提示，连对从 0 重计，后两题无辅助，收尾 combo 为 2，还没到 3 连。
	if !judged.Correct || judged.Combo != 2 || judged.ComboHit || judged.Delta <= 0 || judged.Coins < 0 || judged.Status != "completed" || judged.Result == nil || judged.Result.Crystal != "mastered" {
		t.Fatalf("final = %+v body=%s", judged, lastAnswer)
	}

	for i, title := range []string{"量子叠加", "测不准", "隧穿", "自旋"} {
		opened := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-`+title+`"}`, "start-next-"+string(rune('a'+i)), access)
		if opened.StatusCode != http.StatusCreated {
			t.Fatalf("start %s = %d %s", title, opened.StatusCode, opened.Body)
		}
		finishSession(t, h, access, decodeSession(t, opened.Body.Bytes()))
	}
	openedAgain := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-纠缠"}`, "start-quota", access)
	if openedAgain.StatusCode != http.StatusCreated || strings.Contains(openedAgain.Body.String(), "PRACTICE_QUOTA_EXHAUSTED") {
		t.Fatalf("sixth start = %d %s", openedAgain.StatusCode, openedAgain.Body)
	}
	if decodeSession(t, openedAgain.Body.Bytes()).PracticeRemaining != 5 {
		t.Fatalf("start still charges practice count: %s", openedAgain.Body)
	}
}

func TestFreeStartAfterFiveSessionsKeepsSolutionDailyLimit(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800091041")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	points := []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
	}
	for i, title := range []string{"甲", "乙"} {
		points = append(points, knowledge.SeedNode{ID: "pt-" + title, ParentID: "ch", Kind: "point", Title: title, Position: i + 2, Crystal: "unlearned"})
	}
	if err := h.know.TestingSeedMap(context.Background(), packID, points); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-sol", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)
	first := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-甲"}`, "start-sol-1", access)
	if first.StatusCode != http.StatusCreated {
		t.Fatalf("start 1 = %d %s", first.StatusCode, first.Body)
	}
	session := decodeSession(t, first.Body.Bytes())
	for i, card := range session.Cards {
		got := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/solutions", `{"card_id":"`+card.ID+`"}`, "sol-"+card.ID, access)
		if got.StatusCode != http.StatusOK {
			t.Fatalf("solution %d = %d %s", i, got.StatusCode, got.Body)
		}
	}
	finishSession(t, h, access, session)
	second := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-乙"}`, "start-sol-2", access)
	if second.StatusCode != http.StatusCreated {
		t.Fatalf("start 2 = %d %s", second.StatusCode, second.Body)
	}
	next := decodeSession(t, second.Body.Bytes())
	if len(next.Cards) < 3 {
		t.Fatalf("cards = %d", len(next.Cards))
	}
	for i := 0; i < 2; i++ {
		card := next.Cards[i]
		got := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+next.ID+"/solutions", `{"card_id":"`+card.ID+`"}`, "sol-b-"+card.ID, access)
		if got.StatusCode != http.StatusOK {
			t.Fatalf("solution extra %d = %d %s", i, got.StatusCode, got.Body)
		}
	}
	blocked := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+next.ID+"/solutions", `{"card_id":"`+next.Cards[2].ID+`"}`, "sol-block", access)
	if blocked.StatusCode != http.StatusTooManyRequests || !strings.Contains(blocked.Body.String(), "PRACTICE_SOLUTION_EXHAUSTED") {
		t.Fatalf("solution limit = %d %s", blocked.StatusCode, blocked.Body)
	}
	finishSession(t, h, access, next)
	// 解答额度用尽后，新的练习开局仍然可以。这个包只有两个知识点，开局次数本身不再封顶。
	if next.PracticeRemaining != 5 {
		t.Fatalf("two starts charged the daily practice count: %d", next.PracticeRemaining)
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
	waitPracticeGeneration(t, h, access, gen)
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
	ElapsedMs         int64              `json:"elapsed_ms"`
	PracticeRemaining int                `json:"practice_remaining_today"`
	HintRemaining     int                `json:"hint_remaining_today"`
	HintInventory     int                `json:"hint_inventory"`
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

func TestPracticeBlueHeartContinuationTiming(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800091011")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "蓝心接续", Position: 2, Crystal: "unlearned"},
	}); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{"node_id":"pt"}`, "gen-blue", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)
	if err := h.know.TestingSeedEconomyWallet(context.Background(), userID, 1, 2); err != nil {
		t.Fatal(err)
	}
	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-blue", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	if session.Focus != 1 {
		t.Fatalf("want focus 1 got %+v body=%s", session, started.Body)
	}

	card1 := session.Cards[0]
	wrong1 := wrongOptionID(card1)
	ans1 := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers",
		`{"card_id":"`+card1.ID+`","option_id":"`+wrong1+`","action":"judge"}`, "blue-wrong-1", access)
	if ans1.StatusCode != http.StatusOK {
		t.Fatalf("wrong1 = %d %s", ans1.StatusCode, ans1.Body)
	}
	body1 := ans1.Body.String()
	if !strings.Contains(body1, `"focus_remaining":0`) || !strings.Contains(body1, `"blue_heart_inventory":2`) || !strings.Contains(body1, `"session_status":"in_progress"`) {
		t.Fatalf("focus->0 must keep blue and in_progress: %s", body1)
	}

	adv := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers",
		`{"card_id":"`+card1.ID+`","action":"advance"}`, "blue-adv-1", access)
	if adv.StatusCode != http.StatusOK {
		t.Fatalf("advance = %d %s", adv.StatusCode, adv.Body)
	}
	live := decodeSession(t, h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access).Body.Bytes())
	card2 := cardByID(live, live.Current)
	if card2.ID == "" {
		card2 = live.Cards[0]
	}
	wrong2 := wrongOptionID(card2)
	ans2 := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers",
		`{"card_id":"`+card2.ID+`","option_id":"`+wrong2+`","action":"judge"}`, "blue-wrong-2", access)
	if ans2.StatusCode != http.StatusOK {
		t.Fatalf("wrong2 = %d %s", ans2.StatusCode, ans2.Body)
	}
	body2 := ans2.Body.String()
	if !strings.Contains(body2, `"focus_remaining":0`) || !strings.Contains(body2, `"blue_heart_inventory":1`) || !strings.Contains(body2, `"session_status":"in_progress"`) {
		t.Fatalf("next wrong at focus 0 must consume 1 blue: %s", body2)
	}
}

func TestPracticePostExhaustBlueHeartDoesNotRescue(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800091012")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "事后蓝心", Position: 2, Crystal: "unlearned"},
	}); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{"node_id":"pt"}`, "gen-post-blue", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)
	if err := h.know.TestingSeedEconomyWallet(context.Background(), userID, 1, 0); err != nil {
		t.Fatal(err)
	}
	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-post-blue", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	card := session.Cards[0]
	wrong := wrongOptionID(card)
	ans1 := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers",
		`{"card_id":"`+card.ID+`","option_id":"`+wrong+`","action":"judge"}`, "post-blue-wrong-1", access)
	if ans1.StatusCode != http.StatusOK || !strings.Contains(ans1.Body.String(), `"session_status":"focus_exhausted"`) {
		t.Fatalf("expect focus_exhausted after last focus: %d %s", ans1.StatusCode, ans1.Body)
	}

	// 商店桩不能发蓝心；测试直接种入「事后获得」的蓝心，验证服务端判定。
	if err := h.know.TestingSeedEconomyWallet(context.Background(), userID, 0, 3); err != nil {
		t.Fatal(err)
	}
	blocked := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers",
		`{"card_id":"`+card.ID+`","option_id":"`+wrong+`","action":"judge"}`, "post-blue-blocked", access)
	if blocked.StatusCode != http.StatusForbidden || !strings.Contains(blocked.Body.String(), "PRACTICE_FOCUS_COOLDOWN") {
		t.Fatalf("post-exhaust blue must not rescue: %d %s", blocked.StatusCode, blocked.Body)
	}
}

func TestPracticeCheckInOnlyOnFirstCorrectNotComplete(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800091013")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "打卡", Position: 2, Crystal: "unlearned"},
	}); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{"node_id":"pt"}`, "gen-checkin", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)
	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-checkin", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	first := judgeCorrect(t, h, access, session.ID, session.Cards[0])
	if strings.Contains(string(first), `"check_in":true`) {
		t.Fatalf("one correct answer is not a streak day yet: %s", first)
	}
	var last []byte
	for i := 0; i < session.Total; i++ {
		live := decodeSession(t, h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access).Body.Bytes())
		if strings.Contains(h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access).Body.String(), `"status":"completed"`) {
			break
		}
		card := cardByID(live, live.Current)
		if card.ID == "" {
			for _, c := range live.Cards {
				if !c.Passed {
					card = c
					break
				}
			}
		}
		if card.ID == "" {
			break
		}
		last = judgeCorrect(t, h, access, session.ID, card)
	}
	if last == nil {
		last = first
	}
	if !strings.Contains(string(last), `"session_status":"completed"`) && !strings.Contains(string(last), `"status":"completed"`) {
		// result nested
		res := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID+"/result", "", "", access)
		if res.StatusCode != http.StatusOK {
			t.Fatalf("result = %d %s", res.StatusCode, res.Body)
		}
		if !strings.Contains(res.Body.String(), `"check_in_feedback":true`) {
			t.Fatalf("completed result should keep check_in_feedback from first correct: %s", res.Body)
		}
		return
	}
	res := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID+"/result", "", "", access)
	if res.StatusCode != http.StatusOK || !strings.Contains(res.Body.String(), `"check_in_feedback":true`) {
		t.Fatalf("result check_in_feedback = %d %s", res.StatusCode, res.Body)
	}
}

func wrongOptionID(card practiceCardSnap) string {
	switch card.Type {
	case "true_false":
		if len(card.Options) >= 2 {
			// seed cards: even index opt_right correct; pick the other
			for _, opt := range card.Options {
				if opt.ID != correctOptionID(card, 0) {
					return opt.ID
				}
			}
		}
		return "opt_wrong"
	case "multiple_choice":
		return "b"
	default:
		return "b"
	}
}

// 专注 1 + 蓝心 1：连续答错直到蓝心用尽后，再一次本应扣专注的答错。
// 契约 §7.2：此时返回 PRACTICE_FOCUS_COOLDOWN（403）；§5.5 / §7.1：会话须落为 focus_exhausted；
// 该次答错仍按答错结算（0 XP / 0 金币、再入队、stay_on_card），结算须落库。
func TestPracticeBlueExhaustedThenWrongPersistsFocusExhausted(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800091014")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "蓝心用尽", Position: 2, Crystal: "unlearned"},
	}); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{"node_id":"pt"}`, "gen-blue-exhaust", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)
	if err := h.know.TestingSeedEconomyWallet(context.Background(), userID, 1, 1); err != nil {
		t.Fatal(err)
	}
	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-blue-exhaust", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	if session.Focus != 1 {
		t.Fatalf("want focus 1 got %+v body=%s", session, started.Body)
	}
	sid := session.ID

	current := func() practiceCardSnap {
		live := decodeSession(t, h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+sid, "", "", access).Body.Bytes())
		card := cardByID(live, live.Current)
		if card.ID == "" {
			card = live.Cards[0]
		}
		return card
	}
	judgeWrong := func(card practiceCardSnap, key string) rawResponse {
		return h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+sid+"/answers",
			`{"card_id":"`+card.ID+`","option_id":"`+wrongOptionID(card)+`","action":"judge"}`, key, access)
	}
	advance := func(card practiceCardSnap, key string) rawResponse {
		return h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+sid+"/answers",
			`{"card_id":"`+card.ID+`","action":"advance"}`, key, access)
	}

	c1 := session.Cards[0]
	a1 := judgeWrong(c1, "bx-wrong-1")
	if a1.StatusCode != http.StatusOK || !strings.Contains(a1.Body.String(), `"focus_remaining":0`) ||
		!strings.Contains(a1.Body.String(), `"blue_heart_inventory":1`) || !strings.Contains(a1.Body.String(), `"session_status":"in_progress"`) {
		t.Fatalf("wrong1 = %d %s", a1.StatusCode, a1.Body)
	}
	if adv := advance(c1, "bx-adv-1"); adv.StatusCode != http.StatusOK {
		t.Fatalf("adv1 = %d %s", adv.StatusCode, adv.Body)
	}

	c2 := current()
	a2 := judgeWrong(c2, "bx-wrong-2")
	if a2.StatusCode != http.StatusOK || !strings.Contains(a2.Body.String(), `"focus_remaining":0`) ||
		!strings.Contains(a2.Body.String(), `"blue_heart_inventory":0`) || !strings.Contains(a2.Body.String(), `"session_status":"in_progress"`) {
		t.Fatalf("wrong2 (blue continuation) = %d %s", a2.StatusCode, a2.Body)
	}
	if adv := advance(c2, "bx-adv-2"); adv.StatusCode != http.StatusOK {
		t.Fatalf("adv2 = %d %s", adv.StatusCode, adv.Body)
	}

	c3 := current()
	a3 := judgeWrong(c3, "bx-wrong-3")
	if a3.StatusCode != http.StatusForbidden || !strings.Contains(a3.Body.String(), "PRACTICE_FOCUS_COOLDOWN") {
		t.Fatalf("wrong3 after blue exhausted must be 403 PRACTICE_FOCUS_COOLDOWN: %d %s", a3.StatusCode, a3.Body)
	}

	live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+sid, "", "", access)
	if live.StatusCode != http.StatusOK || !strings.Contains(live.Body.String(), `"status":"focus_exhausted"`) {
		t.Fatalf("session after wrong3 must be focus_exhausted: %d %s", live.StatusCode, live.Body)
	}
	var snap struct {
		Cards []struct {
			ID       string   `json:"card_id"`
			Ever     bool     `json:"ever_wrong_in_session"`
			Selected []string `json:"selected_option_ids"`
		} `json:"cards"`
		Combo int `json:"combo"`
	}
	if err := json.Unmarshal(live.Body.Bytes(), &snap); err != nil {
		t.Fatal(err)
	}
	settled := false
	for _, c := range snap.Cards {
		if c.ID == c3.ID && c.Ever && len(c.Selected) > 0 {
			settled = true
		}
	}
	if !settled {
		t.Fatalf("wrong3 must be settled as a wrong answer on card %s: %s", c3.ID, live.Body)
	}

	// 会话已 focus_exhausted：后续作答 / advance 均返回 PRACTICE_FOCUS_COOLDOWN。
	again := judgeWrong(c3, "bx-wrong-4")
	if again.StatusCode != http.StatusForbidden || !strings.Contains(again.Body.String(), "PRACTICE_FOCUS_COOLDOWN") {
		t.Fatalf("judge on exhausted session = %d %s", again.StatusCode, again.Body)
	}
	advAfter := advance(c3, "bx-adv-3")
	if advAfter.StatusCode != http.StatusForbidden || !strings.Contains(advAfter.Body.String(), "PRACTICE_FOCUS_COOLDOWN") {
		t.Fatalf("advance on exhausted session = %d %s", advAfter.StatusCode, advAfter.Body)
	}
}

func TestPracticeCheckInStreakDayCount(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800092001")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	points := []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "连续打卡", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "第一章", Position: 1},
		{ID: "pt-a", ParentID: "ch", Kind: "point", Title: "打卡点", Position: 2, Crystal: "unlearned"},
	}
	if err := h.know.TestingSeedMap(context.Background(), packID, points); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-streak", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)

	// harness clock is fixed at 2026-11-26 UTC (see newKnowledgeWith).
	day := "2026-11-26"
	yesterday := "2026-11-25"

	t.Run("legacy_zero_yesterday_becomes_2", func(t *testing.T) {
		if err := h.know.TestingSeedCheckInState(context.Background(), userID, yesterday, 0); err != nil {
			t.Fatal(err)
		}
		started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-a"}`, "start-legacy", access)
		if started.StatusCode != http.StatusCreated {
			t.Fatalf("start = %d %s", started.StatusCode, started.Body)
		}
		session := decodeSession(t, started.Body.Bytes())
		if session.Total < 3 {
			t.Fatalf("need 3 cards: %s", started.Body)
		}
		body := judgeCorrect(t, h, access, session.ID, session.Cards[0])
		if strings.Contains(string(body), `"check_in":true`) {
			t.Fatalf("first correct is not yet a streak day: %s", body)
		}
		live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access)
		cur := decodeSession(t, live.Body.Bytes())
		card2 := cardByID(cur, cur.Current)
		if card2.ID == "" {
			for _, c := range cur.Cards {
				if !c.Passed {
					card2 = c
					break
				}
			}
		}
		body2 := judgeCorrect(t, h, access, session.ID, card2)
		if !strings.Contains(string(body2), `"check_in":true`) || !strings.Contains(string(body2), `"streak_day_count":2`) {
			t.Fatalf("second correct earns streak 2: %s", body2)
		}
		live3 := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access)
		cur3 := decodeSession(t, live3.Body.Bytes())
		card3 := cardByID(cur3, cur3.Current)
		if card3.ID == "" {
			for _, c := range cur3.Cards {
				if !c.Passed {
					card3 = c
					break
				}
			}
		}
		body3 := judgeCorrect(t, h, access, session.ID, card3)
		if strings.Contains(string(body3), `"check_in":true`) {
			t.Fatalf("same-day should not re-flag check_in: %s", body3)
		}
	})

	t.Run("fresh_first_day_is_1", func(t *testing.T) {
		access2, _, _ := h.register(t, "13800092002")
		h.onboard(t, access2)
		pack2 := h.createPack(t, access2).Body.Pack_id
		if err := h.know.TestingSeedMap(context.Background(), pack2, points); err != nil {
			t.Fatal(err)
		}
		gen2 := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+pack2+"/practice-card-generations", `{}`, "gen-fresh", access2)
		if gen2.StatusCode != http.StatusAccepted {
			t.Fatalf("gen = %d %s", gen2.StatusCode, gen2.Body)
		}
		waitPracticeGeneration(t, h, access2, gen2)
		started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+pack2+"/practice-sessions", `{"node_id":"pt-a"}`, "start-fresh", access2)
		session := decodeSession(t, started.Body.Bytes())
		first := judgeCorrect(t, h, access2, session.ID, session.Cards[0])
		if strings.Contains(string(first), `"streak_day_count"`) {
			t.Fatalf("first correct does not open a streak day: %s", first)
		}
		live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access2)
		cur := decodeSession(t, live.Body.Bytes())
		card2 := cardByID(cur, cur.Current)
		if card2.ID == "" {
			for _, c := range cur.Cards {
				if !c.Passed {
					card2 = c
					break
				}
			}
		}
		body := judgeCorrect(t, h, access2, session.ID, card2)
		if !strings.Contains(string(body), `"streak_day_count":1`) {
			t.Fatalf("expected streak 1: %s", body)
		}
	})

	t.Run("combo_without_checkin_returns_saved_streak", func(t *testing.T) {
		access3, _, user3 := h.register(t, "13800092003")
		h.onboard(t, access3)
		pack3 := h.createPack(t, access3).Body.Pack_id
		if err := h.know.TestingSeedMap(context.Background(), pack3, points); err != nil {
			t.Fatal(err)
		}
		gen3 := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+pack3+"/practice-card-generations", `{}`, "gen-combo", access3)
		if gen3.StatusCode != http.StatusAccepted {
			t.Fatalf("gen = %d %s", gen3.StatusCode, gen3.Body)
		}
		waitPracticeGeneration(t, h, access3, gen3)
		if err := h.know.TestingSeedCheckInState(context.Background(), user3, day, 4); err != nil {
			t.Fatal(err)
		}
		started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+pack3+"/practice-sessions", `{"node_id":"pt-a"}`, "start-combo", access3)
		session := decodeSession(t, started.Body.Bytes())
		var last []byte
		for i := 0; i < session.Total; i++ {
			live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access3)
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
			last = judgeCorrect(t, h, access3, session.ID, card)
		}
		if !strings.Contains(string(last), `"combo_hit_3":true`) {
			t.Fatalf("expected combo_hit_3: %s", last)
		}
		if strings.Contains(string(last), `"check_in":true`) {
			t.Fatalf("check_in should be false when already checked in: %s", last)
		}
		if !strings.Contains(string(last), `"streak_day_count":4`) {
			t.Fatalf("expected saved streak 4 unchanged: %s", last)
		}
	})

	t.Run("zero_saved_but_today_checked_in_returns_1", func(t *testing.T) {
		access4, _, user4 := h.register(t, "13800092004")
		h.onboard(t, access4)
		pack4 := h.createPack(t, access4).Body.Pack_id
		if err := h.know.TestingSeedMap(context.Background(), pack4, points); err != nil {
			t.Fatal(err)
		}
		gen4 := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+pack4+"/practice-card-generations", `{}`, "gen-zero", access4)
		if gen4.StatusCode != http.StatusAccepted {
			t.Fatalf("gen = %d %s", gen4.StatusCode, gen4.Body)
		}
		waitPracticeGeneration(t, h, access4, gen4)
		if err := h.know.TestingSeedCheckInState(context.Background(), user4, day, 0); err != nil {
			t.Fatal(err)
		}
		started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+pack4+"/practice-sessions", `{"node_id":"pt-a"}`, "start-zero", access4)
		session := decodeSession(t, started.Body.Bytes())
		var last []byte
		for i := 0; i < session.Total; i++ {
			live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access4)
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
			last = judgeCorrect(t, h, access4, session.ID, card)
		}
		if !strings.Contains(string(last), `"combo_hit_3":true`) {
			t.Fatalf("expected combo: %s", last)
		}
		if !strings.Contains(string(last), `"streak_day_count":1`) {
			t.Fatalf("expected streak 1 for zero+today: %s", last)
		}
	})
}

func TestPracticeElapsedDoesNotCountTimeAway(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800091021")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "计时", Position: 2, Crystal: "unlearned"},
	}); err != nil {
		t.Fatal(err)
	}
	base := time.Date(2026, 12, 1, 8, 0, 0, 0, time.UTC)
	h.know.TestingSetClock(func() time.Time { return base })
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{"node_id":"pt"}`, "gen-elapsed", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)
	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-elapsed", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	h.know.TestingSetClock(func() time.Time { return base.Add(6 * 24 * time.Hour) })
	resumed := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "resume-elapsed", access)
	if resumed.StatusCode != http.StatusOK {
		t.Fatalf("resume = %d %s", resumed.StatusCode, resumed.Body)
	}
	session := decodeSession(t, resumed.Body.Bytes())
	if session.ElapsedMs > 2*60*1000 {
		t.Fatalf("elapsed includes time away: %d", session.ElapsedMs)
	}
}

func TestMultipleChoiceStayStillShowsTheNextOption(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800091022")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "多选停留", Position: 2, Crystal: "unlearned"},
	}); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{"node_id":"pt"}`, "gen-multi", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)
	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-multi", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	judgeCorrect(t, h, access, session.ID, cardByID(session, session.Current))
	live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access)
	cur := decodeSession(t, live.Body.Bytes())
	card := cardByID(cur, cur.Current)
	if card.Type != "multiple_choice" {
		t.Fatalf("current = %s", card.Type)
	}
	first := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers",
		`{"card_id":"`+card.ID+`","option_id":"b","action":"judge"}`, "multi-b", access)
	if first.StatusCode != http.StatusOK || !strings.Contains(first.Body.String(), `"stay_on_card":true`) {
		t.Fatalf("first wrong = %d %s", first.StatusCode, first.Body)
	}
	second := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers",
		`{"card_id":"`+card.ID+`","option_id":"d","action":"judge"}`, "multi-d", access)
	if second.StatusCode != http.StatusOK || strings.Contains(second.Body.String(), "PRACTICE_ACTION_MISMATCH") {
		t.Fatalf("next option = %d %s", second.StatusCode, second.Body)
	}
	if !strings.Contains(second.Body.String(), `"option_id":"d"`) || !strings.Contains(second.Body.String(), `"is_correct":false`) {
		t.Fatalf("missing verdict: %s", second.Body)
	}
	if !strings.Contains(second.Body.String(), `"stay_on_card":true`) {
		t.Fatalf("stay dropped: %s", second.Body)
	}
}

func TestPracticeComboMultiplierAwardsXPAndCoins(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800093001")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	points := []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "连对倍率", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "第一章", Position: 1},
		{ID: "pt-a", ParentID: "ch", Kind: "point", Title: "连对点", Position: 2, Crystal: "unlearned"},
	}
	if err := h.know.TestingSeedMap(context.Background(), packID, points); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-mult", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)
	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-a"}`, "start-mult", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	if session.Total < 3 {
		t.Fatalf("need at least 3 cards: %s", started.Body)
	}
	// 基础首答 10 经验 + 1 金币。2 连不放大；3 连经验 ×1.5 → 15，金币仍为 1。
	want := map[int][2]int{1: {10, 1}, 2: {10, 1}, 3: {15, 1}}
	for i := 0; i < 3; i++ {
		live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access)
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
		body := judgeCorrect(t, h, access, session.ID, card)
		var got struct {
			Correct bool `json:"correct"`
			Combo   int  `json:"combo"`
			XP      int  `json:"experience_delta"`
			Coins   int  `json:"coins_delta"`
			Ledger  []struct {
				Asset string `json:"asset"`
				Delta int    `json:"delta"`
			} `json:"ledger_entries"`
		}
		if err := json.Unmarshal(body, &got); err != nil {
			t.Fatal(err)
		}
		w, ok := want[i+1]
		if !ok {
			break
		}
		if !got.Correct || got.Combo != i+1 || got.XP != w[0] || got.Coins != w[1] {
			t.Fatalf("answer %d = %s", i+1, body)
		}
		for _, e := range got.Ledger {
			if (e.Asset == "xp" && e.Delta != w[0]) || (e.Asset == "coins" && e.Delta != w[1]) {
				t.Fatalf("answer %d ledger mismatch: %s", i+1, body)
			}
		}
	}
}

func waitPracticeGeneration(t *testing.T, h *knowledgeHarness, access string, gen rawResponse) {
	t.Helper()
	if gen.StatusCode != http.StatusOK && gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	var body struct {
		JobID  string `json:"job_id"`
		Status string `json:"status"`
	}
	if err := json.Unmarshal(gen.Body.Bytes(), &body); err != nil || body.JobID == "" {
		t.Fatalf("gen body = %s", gen.Body)
	}
	if body.Status == "succeeded" {
		return
	}
	deadline := time.Now().Add(5 * time.Second)
	for time.Now().Before(deadline) {
		got := h.raw(t, http.MethodGet, "/v1/knowledge/practice-card-generation-jobs/"+body.JobID, "", "", access)
		if got.StatusCode != http.StatusOK {
			t.Fatalf("job = %d %s", got.StatusCode, got.Body)
		}
		var job struct {
			Status string `json:"status"`
		}
		if err := json.Unmarshal(got.Body.Bytes(), &job); err != nil {
			t.Fatal(err)
		}
		if job.Status == "succeeded" {
			return
		}
		if strings.Contains(job.Status, "failed") {
			t.Fatalf("generation failed: %s", got.Body)
		}
		time.Sleep(20 * time.Millisecond)
	}
	t.Fatalf("generation %s did not succeed", body.JobID)
}

type gatedPracticeProvider struct {
	mu      sync.Mutex
	calls   int
	started chan struct{}
	release chan struct{}
	holdAt  int
}

func (p *gatedPracticeProvider) Complete(ctx context.Context, req airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	if req.SceneCode != airuntime.SceneS02 {
		return practiceCardProvider{}.Complete(ctx, req)
	}
	p.mu.Lock()
	p.calls++
	call := p.calls
	p.mu.Unlock()
	if p.holdAt == 0 || call == p.holdAt {
		select {
		case <-p.started:
		default:
			close(p.started)
		}
		select {
		case <-p.release:
		case <-ctx.Done():
			return airuntime.ProviderResponse{}, ctx.Err()
		}
	}
	return practiceCardProvider{}.Complete(ctx, req)
}

func installGatedRuntime(h *knowledgeHarness, holdAt int) *gatedPracticeProvider {
	provider := &gatedPracticeProvider{
		started: make(chan struct{}),
		release: make(chan struct{}),
		holdAt:  holdAt,
	}
	rt := airuntime.New()
	rt.SetRecorder(airuntime.NewMemoryRecorder())
	rt.SetProvider(provider)
	h.know.SetRuntime(rt)
	return provider
}

func TestPracticeGenerationProgressComesFromSavedCards(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800093001")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt-a", ParentID: "ch", Kind: "point", Title: "甲", Position: 2, Crystal: "unlearned"},
		{ID: "pt-b", ParentID: "ch", Kind: "point", Title: "乙", Position: 3, Crystal: "unlearned"},
	}); err != nil {
		t.Fatal(err)
	}
	gate := installGatedRuntime(h, 2)
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-progress", access)
	if gen.StatusCode != http.StatusAccepted || !strings.Contains(gen.Body.String(), `"status":"running"`) {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	var accepted struct {
		JobID string `json:"job_id"`
	}
	if err := json.Unmarshal(gen.Body.Bytes(), &accepted); err != nil {
		t.Fatal(err)
	}
	deadline := time.Now().Add(3 * time.Second)
	var mid rawResponse
	for time.Now().Before(deadline) {
		select {
		case <-gate.started:
		default:
			time.Sleep(20 * time.Millisecond)
			continue
		}
		mid = h.raw(t, http.MethodGet, "/v1/knowledge/practice-card-generation-jobs/"+accepted.JobID, "", "", access)
		if strings.Contains(mid.Body.String(), `"cards=3|`) {
			break
		}
		time.Sleep(20 * time.Millisecond)
	}
	if mid.StatusCode != http.StatusOK || !strings.Contains(mid.Body.String(), `"status":"running"`) || !strings.Contains(mid.Body.String(), "cards=3|latest=") {
		t.Fatalf("progress = %d %s", mid.StatusCode, mid.Body)
	}
	if strings.Contains(mid.Body.String(), "complete=1") {
		t.Fatalf("practice progress used import complete flag: %s", mid.Body)
	}
	conflict := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-progress-other", access)
	if conflict.StatusCode != http.StatusConflict || !strings.Contains(conflict.Body.String(), accepted.JobID) {
		t.Fatalf("conflict = %d %s", conflict.StatusCode, conflict.Body)
	}
	close(gate.release)
	waitPracticeGeneration(t, h, access, gen)
	done := h.raw(t, http.MethodGet, "/v1/knowledge/practice-card-generation-jobs/"+accepted.JobID, "", "", access)
	if !strings.Contains(done.Body.String(), `"status":"succeeded"`) || !strings.Contains(done.Body.String(), "cards=6|latest=") {
		t.Fatalf("done = %s", done.Body)
	}
	replay := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-progress", access)
	if replay.StatusCode != http.StatusOK && replay.StatusCode != http.StatusAccepted {
		t.Fatalf("replay = %d %s", replay.StatusCode, replay.Body)
	}
	if !strings.Contains(replay.Body.String(), `"status":"succeeded"`) {
		t.Fatalf("replay stayed stale: %s", replay.Body)
	}
}

func TestPracticeGenerationContinuesAfterClientCancel(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800093002")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "断开", Position: 2, Crystal: "unlearned"},
	}); err != nil {
		t.Fatal(err)
	}
	gate := installGatedRuntime(h, 1)
	ctx, cancel := context.WithCancel(context.Background())
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, h.base+"/v1/knowledge/packs/"+packID+"/practice-card-generations", strings.NewReader(`{}`))
	if err != nil {
		t.Fatal(err)
	}
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Idempotency-Key", "gen-cancel")
	req.Header.Set("Authorization", "Bearer "+access)
	done := make(chan rawResponse, 1)
	go func() {
		res, doErr := h.http.Do(req)
		if doErr != nil {
			done <- rawResponse{StatusCode: 0, Body: bytes.NewBufferString(doErr.Error())}
			return
		}
		defer func() { _ = res.Body.Close() }()
		payload, _ := io.ReadAll(res.Body)
		done <- rawResponse{StatusCode: res.StatusCode, Header: res.Header, Body: bytes.NewBuffer(payload)}
	}()
	select {
	case <-gate.started:
	case <-time.After(3 * time.Second):
		t.Fatal("generation did not start")
	}
	cancel()
	close(gate.release)
	var posted rawResponse
	select {
	case posted = <-done:
	case <-time.After(3 * time.Second):
		t.Fatal("post did not finish")
	}
	if posted.StatusCode != http.StatusAccepted && posted.StatusCode != 0 {
		t.Fatalf("post = %d %s", posted.StatusCode, posted.Body)
	}
	var jobID string
	if posted.StatusCode == http.StatusAccepted {
		var body struct {
			JobID string `json:"job_id"`
		}
		if err := json.Unmarshal(posted.Body.Bytes(), &body); err != nil {
			t.Fatal(err)
		}
		jobID = body.JobID
	}
	deadline := time.Now().Add(5 * time.Second)
	for time.Now().Before(deadline) {
		if jobID == "" {
			active := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-cancel-replay", access)
			if active.StatusCode == http.StatusConflict {
				time.Sleep(20 * time.Millisecond)
				continue
			}
			if active.StatusCode == http.StatusOK || active.StatusCode == http.StatusAccepted {
				var body struct {
					JobID  string `json:"job_id"`
					Status string `json:"status"`
				}
				_ = json.Unmarshal(active.Body.Bytes(), &body)
				jobID = body.JobID
				if body.Status == "succeeded" {
					started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-cancel", access)
					if started.StatusCode != http.StatusCreated {
						t.Fatalf("start after cancel = %d %s", started.StatusCode, started.Body)
					}
					return
				}
			}
			time.Sleep(20 * time.Millisecond)
			continue
		}
		got := h.raw(t, http.MethodGet, "/v1/knowledge/practice-card-generation-jobs/"+jobID, "", "", access)
		if strings.Contains(got.Body.String(), `"status":"succeeded"`) {
			started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-cancel", access)
			if started.StatusCode != http.StatusCreated {
				t.Fatalf("start after cancel = %d %s", started.StatusCode, started.Body)
			}
			return
		}
		if strings.Contains(got.Body.String(), "failed") {
			t.Fatalf("generation failed after cancel: %s", got.Body)
		}
		time.Sleep(20 * time.Millisecond)
	}
	t.Fatal("generation did not persist after client cancel")
}

func TestStartAnotherPackClosesTheOldSession(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800091081")
	h.onboard(t, access)
	seed := func(packID string, titles []string) {
		points := []knowledge.SeedNode{
			{ID: "cat-" + packID, Kind: "catalog", Title: "包", Position: 0},
			{ID: "ch-" + packID, ParentID: "cat-" + packID, Kind: "chapter", Title: "章", Position: 1},
		}
		for i, title := range titles {
			points = append(points, knowledge.SeedNode{ID: "pt-" + packID + "-" + title, ParentID: "ch-" + packID, Kind: "point", Title: title, Position: i + 2, Crystal: "unlearned"})
		}
		if err := h.know.TestingSeedMap(context.Background(), packID, points); err != nil {
			t.Fatal(err)
		}
		gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-close-"+packID, access)
		if gen.StatusCode != http.StatusAccepted {
			t.Fatalf("gen %s = %d %s", packID, gen.StatusCode, gen.Body)
		}
		waitPracticeGeneration(t, h, access, gen)
	}
	packA := h.createPack(t, access).Body.Pack_id
	packB := h.createPack(t, access).Body.Pack_id
	seed(packA, []string{"甲"})
	seed(packB, []string{"乙"})

	first := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packA+"/practice-sessions", `{"node_id":"pt-`+packA+`-甲"}`, "start-close-1", access)
	if first.StatusCode != http.StatusCreated {
		t.Fatalf("start 甲 = %d %s", first.StatusCode, first.Body)
	}
	firstSession := decodeSession(t, first.Body.Bytes())

	// 不收卷甲组直接去做另一个知识包：旧会话自动收卷并新开，而不是 409「还有一组练习没做完」。
	second := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packB+"/practice-sessions", `{"node_id":"pt-`+packB+`-乙"}`, "start-close-2", access)
	if second.StatusCode != http.StatusCreated {
		t.Fatalf("start 乙 = %d %s", second.StatusCode, second.Body)
	}
	secondSession := decodeSession(t, second.Body.Bytes())
	if secondSession.ID == firstSession.ID {
		t.Fatalf("second start resumed the old session: %s", second.Body)
	}

	closed := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+firstSession.ID, "", "", access)
	if closed.StatusCode != http.StatusOK || !strings.Contains(closed.Body.String(), `"status":"completed"`) {
		t.Fatalf("old session = %d %s", closed.StatusCode, closed.Body)
	}

	// 同一知识点仍返回原会话（200），不新开、不扣额。
	resumed := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packB+"/practice-sessions", `{"node_id":"pt-`+packB+`-乙"}`, "start-close-3", access)
	if resumed.StatusCode != http.StatusOK {
		t.Fatalf("resume 乙 = %d %s", resumed.StatusCode, resumed.Body)
	}
	if decodeSession(t, resumed.Body.Bytes()).ID != secondSession.ID {
		t.Fatalf("resume returned another session: %s", resumed.Body)
	}
}

func TestReenteringInProgressPointRestartsFromFirstCard(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800091082")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	points := []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt-甲", ParentID: "ch", Kind: "point", Title: "甲", Position: 2, Crystal: "unlearned"},
	}
	if err := h.know.TestingSeedMap(context.Background(), packID, points); err != nil {
		t.Fatal(err)
	}
	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-restart", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body)
	}
	waitPracticeGeneration(t, h, access, gen)

	first := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-甲"}`, "start-restart-1", access)
	if first.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", first.StatusCode, first.Body)
	}
	session := decodeSession(t, first.Body.Bytes())
	if len(session.Cards) < 2 {
		t.Fatalf("cards = %d", len(session.Cards))
	}

	// 答对第一张后中途退出（不收卷）。progress_percent 是 omitempty：
	// 未收卷时详情页不应出现非零进度。
	card := session.Cards[0]
	correct := correctOptionID(card, 0)
	answered := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers",
		`{"card_id":"`+card.ID+`","option_id":"`+correct+`","action":"judge"}`, "ans-restart-1", access)
	if answered.StatusCode != http.StatusOK {
		t.Fatalf("judge = %d %s", answered.StatusCode, answered.Body)
	}
	afterJudge := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/map", "", "", access)
	if afterJudge.StatusCode != http.StatusOK {
		t.Fatalf("map after partial round = %d %s", afterJudge.StatusCode, afterJudge.Body)
	}
	if got := mapPointProgress(t, afterJudge.Body.Bytes(), "pt-甲"); got != 0 {
		t.Fatalf("map progress after partial round = %d, want 0", got)
	}

	// 重进同一知识点：整组重开，从第一张卡重新开始，已答进度清空，不扣额度。
	restart := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-甲"}`, "start-restart-2", access)
	if restart.StatusCode != http.StatusOK {
		t.Fatalf("restart = %d %s", restart.StatusCode, restart.Body)
	}
	reopened := decodeSession(t, restart.Body.Bytes())
	if reopened.ID != session.ID {
		t.Fatalf("restart returned another session: %s", restart.Body)
	}
	if reopened.Current != session.Cards[0].ID {
		t.Fatalf("restart current = %s, want first card %s", reopened.Current, session.Cards[0].ID)
	}
	live := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID, "", "", access)
	if strings.Contains(live.Body.String(), `"answered_count":1`) || strings.Contains(live.Body.String(), `"answers":[{`) {
		t.Fatalf("restart did not clear answers: %s", live.Body)
	}

	// 重开后完整收卷：完成页出现，进度环更新为 100%。
	finishSession(t, h, access, reopened)
	final := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/map", "", "", access)
	if final.StatusCode != http.StatusOK {
		t.Fatalf("map after completion = %d %s", final.StatusCode, final.Body)
	}
	if got := mapPointProgress(t, final.Body.Bytes(), "pt-甲"); got != 100 {
		t.Fatalf("map progress after completion = %d, want 100", got)
	}
}

func mapPointProgress(t *testing.T, body []byte, nodeID string) int {
	t.Helper()
	var view struct {
		Nodes []struct {
			NodeID   string `json:"node_id"`
			Progress *int   `json:"progress_percent"`
		} `json:"nodes"`
	}
	if err := json.Unmarshal(body, &view); err != nil {
		t.Fatal(err)
	}
	for _, node := range view.Nodes {
		if node.NodeID == nodeID {
			if node.Progress == nil {
				return -1
			}
			return *node.Progress
		}
	}
	t.Fatalf("node %s missing from map", nodeID)
	return -1
}
