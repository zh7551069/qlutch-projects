package server

import (
	"context"
	"net/http"
	"strings"
	"testing"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"
)

func TestHomeAggregateRead(t *testing.T) {
	h := newIdentity(t)
	phone := "13800010931"
	sent := h.send(t, "home-reg", "+86", phone, "register", nil)
	if sent.StatusCode != http.StatusOK {
		t.Fatalf("send = %d", sent.StatusCode)
	}
	created := h.verify(t, "+86", phone, "register", testCode, nil)
	if created.StatusCode != http.StatusOK || created.Body.Access_token == "" {
		t.Fatalf("verify = %d", created.StatusCode)
	}
	access := created.Body.Access_token

	missing, err := h.client.GetHome(context.Background(), qlutchapi.CallMeta{})
	if err != nil || missing.StatusCode != http.StatusUnauthorized || !strings.Contains(string(missing.Raw), "AUTH_REQUIRED") {
		t.Fatalf("missing auth = %d err %v", missing.StatusCode, err)
	}
	wrong, err := h.client.GetHome(context.Background(), qlutchapi.CallMeta{Bearer: "qlu_i_not-a-learner"})
	if err != nil || wrong.StatusCode != http.StatusForbidden || !strings.Contains(string(wrong.Raw), "AUTH_WRONG_REALM") {
		t.Fatalf("wrong realm = %d err %v", wrong.StatusCode, err)
	}

	early, err := h.client.GetHome(context.Background(), qlutchapi.CallMeta{Bearer: access})
	if err != nil || early.StatusCode != http.StatusConflict || !strings.Contains(string(early.Raw), "CONFLICT") || !strings.Contains(string(early.Raw), "NEED_ONBOARDING") {
		t.Fatalf("before onboarding = %d err %v", early.StatusCode, err)
	}

	h.putOK(t, access, "nickname", "小树", "")
	for _, step := range []struct{ id, answer string }{
		{"age", "18-24"},
		{"study_or_work", "student"},
		{"identity", "candidate"},
		{"how_to_address", "friend"},
		{"exam_track", "language"},
		{"daily_time", "half-hour"},
	} {
		h.putOK(t, access, step.id, "", step.answer)
	}
	mid, err := h.client.GetHome(context.Background(), qlutchapi.CallMeta{Bearer: access})
	if err != nil || mid.StatusCode != http.StatusConflict || !strings.Contains(string(mid.Raw), "NEED_FIRST_PACK") {
		t.Fatalf("before first pack = %d err %v", mid.StatusCode, err)
	}
	if !h.svc.TestingSetFirstPack(context.Background(), created.Body.Account.User_id, true) {
		t.Fatal("missing user")
	}

	got, err := h.client.GetHome(context.Background(), qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	if got.StatusCode != http.StatusOK || got.RequestID == "" {
		t.Fatalf("home = %d", got.StatusCode)
	}
	body := got.Body
	if body.Next_step != qlutchapi.NextStepREADYHOME || !body.Account.Has_first_pack || !body.Account.Onboarding_completed {
		t.Fatalf("account step mismatch")
	}
	if body.Wallet.Coins != 0 || body.Practice.Remaining_today != 0 || body.Social.Friend_count != 0 {
		t.Fatalf("counts = %d %d %d", body.Wallet.Coins, body.Practice.Remaining_today, body.Social.Friend_count)
	}
	raw := string(got.Raw)
	if strings.Contains(raw, "1280") || strings.Contains(raw, "还可练 3") || strings.Contains(raw, access) {
		t.Fatal("snapshot used bridge sample numbers or echoed the access token")
	}
	if strings.Count(raw, `"items":[]`) != 6 {
		t.Fatalf("empty lists = %s", raw)
	}
	if body.Server_time == "" || !strings.Contains(body.Server_time, "T") {
		t.Fatalf("server_time = %q", body.Server_time)
	}
	for _, banned := range []string{"week_xp", "exam_countdown", "greeting", "plaza"} {
		if strings.Contains(raw, banned) {
			t.Fatalf("unexpected field %s", banned)
		}
	}
}
