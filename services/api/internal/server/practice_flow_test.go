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
	again := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", `{}`, "gen-2", access)
	if again.StatusCode != http.StatusOK || strings.Contains(again.Body.String(), "stem") {
		t.Fatalf("gen replay = %d %s", again.StatusCode, again.Body)
	}
	mapped := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/map", "", "", access)
	var mapBody struct {
		Nodes []struct {
			ID       string `json:"node_id"`
			Kind     string `json:"kind"`
			Cards    *int   `json:"practice_card_count"`
			Progress *int   `json:"progress_percent"`
		} `json:"nodes"`
	}
	if err := json.Unmarshal(mapped.Body.Bytes(), &mapBody); err != nil {
		t.Fatal(err)
	}
	for _, node := range mapBody.Nodes {
		if node.Kind != "point" {
			if node.Progress != nil {
				t.Fatalf("structure progress = %+v", node)
			}
			continue
		}
		if node.Cards == nil || *node.Cards != 3 || node.Progress == nil || *node.Progress != 0 {
			t.Fatalf("count = %+v", node)
		}
	}
	listed := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/practice-cards?node_id=pt-波粒二象性", "", "", access)
	if listed.StatusCode != http.StatusOK || strings.Contains(listed.Body.String(), "stem") || strings.Contains(listed.Body.String(), "correct_option") || strings.Count(listed.Body.String(), `"card_id"`) != 3 {
		t.Fatalf("list = %d %s", listed.StatusCode, listed.Body)
	}

	wrongNode := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-量子叠加"}`, "start-wrong", access)
	if wrongNode.StatusCode != http.StatusConflict || !strings.Contains(wrongNode.Body.String(), "PRACTICE_NODE_NOT_CURRENT") {
		t.Fatalf("wrong node = %d %s", wrongNode.StatusCode, wrongNode.Body)
	}
	hidden := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-波粒二象性"}`, "start-other", other)
	if hidden.StatusCode != http.StatusNotFound {
		t.Fatalf("other = %d %s", hidden.StatusCode, hidden.Body)
	}

	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-波粒二象性"}`, "start-1", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	if session.Focus != 15 || session.Experience != 0 || session.PracticeRemaining != 4 || session.Mode != "强化记忆" || session.Total != 3 || strings.Contains(started.Body.String(), "correct_option_ids") || strings.Contains(started.Body.String(), "next_review") {
		t.Fatalf("session = %s", started.Body)
	}
	resumed := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-波粒二象性"}`, "start-2", access)
	if resumed.StatusCode != http.StatusOK || !strings.Contains(resumed.Body.String(), `"practice_remaining_today":4`) {
		t.Fatalf("resume = %d %s", resumed.StatusCode, resumed.Body)
	}
	conflict := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-量子叠加"}`, "start-other-node", access)
	if conflict.StatusCode != http.StatusConflict || !strings.Contains(conflict.Body.String(), "CONFLICT") {
		t.Fatalf("other node while open = %d %s", conflict.StatusCode, conflict.Body)
	}

	card := session.Cards[0]
	if card.TypeLabel == "" || (card.Type == "multiple_choice" && card.TypeLabel != "多选题") {
		t.Fatalf("card = %+v", card)
	}
	hint := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/hints", `{"card_id":"`+card.ID+`"}`, "hint-1", access)
	if hint.StatusCode != http.StatusOK || strings.Contains(hint.Body.String(), "正确答案是") || !strings.Contains(hint.Body.String(), `"hint_remaining_today":4`) {
		t.Fatalf("hint = %d %s", hint.StatusCode, hint.Body)
	}
	hintAgain := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/hints", `{"card_id":"`+card.ID+`"}`, "hint-2", access)
	if hintAgain.StatusCode != http.StatusOK || !strings.Contains(hintAgain.Body.String(), `"hint_remaining_today":4`) {
		t.Fatalf("hint again = %d %s", hintAgain.StatusCode, hintAgain.Body)
	}
	solution := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/solutions", `{"card_id":"`+card.ID+`"}`, "sol-1", access)
	if solution.StatusCode != http.StatusOK || !strings.Contains(solution.Body.String(), `"attribution":"Qlutch"`) || !strings.Contains(solution.Body.String(), `"solution_remaining_today":4`) {
		t.Fatalf("solution = %d %s", solution.StatusCode, solution.Body)
	}
	follow := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/solution-followups", `{"card_id":"`+card.ID+`","question":"再讲直白一点"}`, "ask-1", access)
	if follow.StatusCode != http.StatusOK || !strings.Contains(follow.Body.String(), `"solution_remaining_today":4`) || !strings.Contains(follow.Body.String(), "小松鼠") {
		t.Fatalf("follow = %d %s", follow.StatusCode, follow.Body)
	}
	skip := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/focus-skips", `{"method":"coins"}`, "", access)
	if skip.StatusCode != http.StatusForbidden || !strings.Contains(skip.Body.String(), "FEATURE_NOT_STARTED") || !strings.Contains(skip.Body.String(), "功能待开始") {
		t.Fatalf("skip = %d %s", skip.StatusCode, skip.Body)
	}

	var lastAnswer []byte
	for i, item := range session.Cards {
		action := "next"
		if item.IsLast {
			action = "submit"
		}
		body := `{"card_id":"` + item.ID + `","selected_option_ids":` + correctSelected(item, i) + `,"action":"` + action + `"}`
		answered := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", body, "ans-"+item.ID, access)
		if answered.StatusCode != http.StatusOK || strings.Contains(answered.Body.String(), "next_review") || strings.Contains(answered.Body.String(), "明天") {
			t.Fatalf("answer %d = %d %s", i, answered.StatusCode, answered.Body)
		}
		replay := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", body, "ans-"+item.ID, access)
		if replay.Body.String() != answered.Body.String() {
			t.Fatalf("replay changed judgment")
		}
		lastAnswer = answered.Body.Bytes()
	}
	var judged struct {
		Correct    bool   `json:"correct"`
		Combo      int    `json:"combo"`
		ComboHit   bool   `json:"combo_hit_3"`
		Experience int    `json:"experience"`
		Delta      int    `json:"experience_delta"`
		Coins      int    `json:"coins_delta"`
		Status     string `json:"session_status"`
		Result     *struct {
			Experience int    `json:"experience"`
			Crystal    string `json:"crystal_state"`
			Correct    int    `json:"correct_count"`
			Wrong      int    `json:"wrong_count"`
			Total      int    `json:"total_count"`
			CheckIn    bool   `json:"check_in_feedback"`
		} `json:"result"`
	}
	if err := json.Unmarshal(lastAnswer, &judged); err != nil {
		t.Fatal(err)
	}
	if !judged.Correct || judged.Combo != 3 || !judged.ComboHit || judged.Experience != 0 || judged.Delta != 0 || judged.Coins != 0 || judged.Status != "completed" || judged.Result == nil || judged.Result.Experience != 0 || judged.Result.Crystal != "mastered" || judged.Result.Correct+judged.Result.Wrong != judged.Result.Total || !judged.Result.CheckIn {
		t.Fatalf("final = %+v", judged)
	}
	early := h.raw(t, http.MethodGet, "/v1/knowledge/practice-sessions/"+session.ID+"/result", "", "", access)
	if early.StatusCode != http.StatusOK || strings.Contains(early.Body.String(), "你必须再做") || strings.Contains(early.Body.String(), "next_review") {
		t.Fatalf("result = %d %s", early.StatusCode, early.Body)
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
	still := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/practice-sessions/active", "", "", access)
	if !strings.Contains(still.Body.String(), `"session":null`) {
		t.Fatalf("quota created a session %s", still.Body)
	}
}

func TestPracticeFocusCooldownIsThirtyMinutes(t *testing.T) {
	h := newKnowledge(t)
	access, _, _ := h.register(t, "13800091003")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	title := "一、二、三、四、五、六、七、八、九、十、十一、十二、十三、十四、十五、十六"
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
	now := time.Date(2026, 11, 26, 1, 0, 0, 0, time.UTC)
	h.know.TestingSetClock(func() time.Time { return now })
	started := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-long", access)
	if started.StatusCode != http.StatusCreated {
		t.Fatalf("start = %d %s", started.StatusCode, started.Body)
	}
	session := decodeSession(t, started.Body.Bytes())
	if session.Total != 16 || session.Focus != 15 {
		t.Fatalf("long session = %+v", session)
	}
	for i, card := range session.Cards[:15] {
		picked := `["b"]`
		if card.Type == "true_false" {
			picked = `["opt_wrong"]`
			if i%2 == 1 {
				picked = `["opt_right"]`
			}
		}
		body := `{"card_id":"` + card.ID + `","selected_option_ids":` + picked + `,"action":"next"}`
		answered := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", body, "cool-"+card.ID, access)
		if answered.StatusCode != http.StatusOK || !strings.Contains(answered.Body.String(), `"coins_delta":0`) || !strings.Contains(answered.Body.String(), `"experience":0`) {
			t.Fatalf("wrong %d = %d %s", i, answered.StatusCode, answered.Body)
		}
		if i == 14 && (!strings.Contains(answered.Body.String(), `"focus_remaining":0`) || !strings.Contains(answered.Body.String(), `"session_status":"focus_exhausted"`) || strings.Contains(answered.Body.String(), `"result"`)) {
			t.Fatalf("exhaust = %s", answered.Body)
		}
	}
	blocked := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", `{"card_id":"`+session.Cards[15].ID+`","selected_option_ids":["a"],"action":"submit"}`, "cool-last", access)
	if blocked.StatusCode != http.StatusConflict || !strings.Contains(blocked.Body.String(), "PRACTICE_FOCUS_COOLDOWN") {
		t.Fatalf("cooldown = %d %s", blocked.StatusCode, blocked.Body)
	}
	fresh := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt"}`, "start-during-cool", access)
	if fresh.StatusCode != http.StatusOK || !strings.Contains(fresh.Body.String(), session.ID) || !strings.Contains(fresh.Body.String(), `"practice_remaining_today":4`) {
		t.Fatalf("resume during cool = %d %s", fresh.StatusCode, fresh.Body)
	}
	now = now.Add(31 * time.Minute)
	done := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", `{"card_id":"`+session.Cards[15].ID+`","selected_option_ids":["a"],"action":"submit"}`, "cool-last-2", access)
	if done.StatusCode != http.StatusOK || !strings.Contains(done.Body.String(), `"session_status":"completed"`) {
		t.Fatalf("after cooldown = %d %s", done.StatusCode, done.Body)
	}
}

type practiceCardSnap struct {
	ID        string `json:"card_id"`
	Type      string `json:"type"`
	TypeLabel string `json:"type_label"`
	IsLast    bool   `json:"is_last"`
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

func correctSelected(card practiceCardSnap, index int) string {
	switch card.Type {
	case "multiple_choice":
		return `["a","c"]`
	case "true_false":
		if index%2 == 0 {
			return `["opt_right"]`
		}
		return `["opt_wrong"]`
	default:
		return `["a"]`
	}
}

func finishSession(t *testing.T, h *knowledgeHarness, access string, session practiceSessionSnap) {
	t.Helper()
	for _, card := range session.Cards {
		if card.IsLast && len(session.Cards) > 0 && card.ID == session.Cards[0].ID && len(session.Cards) != 1 {
			continue
		}
		action := "next"
		if card.IsLast {
			action = "submit"
		}
		selected := correctSelected(card, indexOfCard(session, card.ID))
		body := `{"card_id":"` + card.ID + `","selected_option_ids":` + selected + `,"action":"` + action + `"}`
		answered := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+session.ID+"/answers", body, "finish-"+card.ID, access)
		if answered.StatusCode != http.StatusOK {
			// A card may already be answered. Skip those.
			if strings.Contains(answered.Body.String(), "PRACTICE_CARD_NOT_CURRENT") {
				continue
			}
			t.Fatalf("finish %s = %d %s", card.ID, answered.StatusCode, answered.Body)
		}
	}
}

func indexOfCard(session practiceSessionSnap, id string) int {
	for i, card := range session.Cards {
		if card.ID == id {
			return i
		}
	}
	return 0
}
