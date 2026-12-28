package server

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"
	"testing"
	"time"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"

	"github.com/zh7551069/qlutch-projects/services/api/internal/home"
	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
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
		{"avatar", "panda"},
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
	// 1280 is the Bridge coin sample only when it is a JSON number. User ids
	// and timestamps are opaque strings, and those digits show up there by chance.
	if strings.Contains(raw, "还可练 3") || strings.Contains(raw, access) || jsonHasInt(t, got.Raw, 1280) {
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
	if keys := objectKeys(t, got.Raw, "online_challenges"); len(keys) != 1 || keys[0] != "items" {
		t.Fatalf("online_challenges keys = %v", keys)
	}
	if keys := objectKeys(t, got.Raw, "friend_pk"); len(keys) != 1 || keys[0] != "items" {
		t.Fatalf("friend_pk keys = %v", keys)
	}
}

func TestHomeBridgeSampleIgnoresOpaqueDigits(t *testing.T) {
	opaque := []byte(`{"server_time":"2026-11-25T12:00:00.1280456Z","wallet":{"coins":0},"social":{"friend_count":12800},"account":{"user_id":"usr_9d001c4a4647942683c6f1a390d61280"},"online_challenges":{"items":[]}}`)
	if jsonHasInt(t, opaque, 1280) {
		t.Fatal("digits inside a user id or timestamp are not the bridge coin sample")
	}
	sample := []byte(`{"wallet":{"coins":1280},"online_challenges":{"items":[{"remaining_seconds":0}]}}`)
	if !jsonHasInt(t, sample, 1280) {
		t.Fatal("numeric bridge sample was not detected")
	}
}

func TestHomeInviteClockStartsOnFirstReadAndServerRelaysAfterTimeout(t *testing.T) {
	h := newIdentity(t)
	userA, accessA := h.readyHomeUser(t, "13800010941", "甲")
	userB, accessB := h.readyHomeUser(t, "13800010942", "乙")
	if err := h.api.Home().TestingSeedInvite(home.InviteOffer{
		ChallengeID:   "chg_pyramid",
		InitiatorID:   "usr_anan",
		InitiatorName: "阿南",
		PackID:        "pack_pyramid",
		Title:         "金字塔原理",
		RelayOrder:    []string{userA, userB},
	}); err != nil {
		t.Fatal(err)
	}

	first := h.homeOK(t, accessA)
	if len(first.Body.Online_challenges.Items) != 1 {
		t.Fatalf("first items = %+v", first.Body.Online_challenges.Items)
	}
	card := first.Body.Online_challenges.Items[0]
	if card.Remaining_seconds != 10 || card.Title != "金字塔原理" || card.Initiator.Display_name != "阿南" {
		t.Fatalf("card = %+v", card)
	}
	presented := mustTime(t, card.Presented_at)
	expires := mustTime(t, card.Expires_at)
	serverNow := mustTime(t, first.Body.Server_time)
	if !presented.Equal(serverNow) || !expires.Equal(presented.Add(10*time.Second)) {
		t.Fatalf("window presented %s expires %s server %s", card.Presented_at, card.Expires_at, first.Body.Server_time)
	}
	if card.Remaining_seconds != int64(expires.Sub(serverNow)/time.Second) {
		t.Fatalf("remaining does not match server_time")
	}
	assertSectionItemsOnly(t, first.Raw, "online_challenges")
	assertSectionItemsOnly(t, first.Raw, "friend_pk")
	if strings.Contains(string(sectionRaw(t, first.Raw, "friend_pk")), "remaining_seconds") || strings.Contains(first.Body.Server_time, "1280") {
		t.Fatal("friend pk picked up a countdown, or the snapshot used a bridge number")
	}
	if strings.Contains(string(first.Raw), "线上挑战") || strings.Contains(string(first.Raw), "empty_title") || strings.Contains(string(first.Raw), "empty_copy") {
		t.Fatal("server sent an online-challenge empty-state field")
	}
	if len(h.api.Home().TestingRelays()) != 0 {
		t.Fatal("relay recorded on the opening read")
	}

	h.clock.Advance(2500 * time.Millisecond)
	mid := h.homeOK(t, accessA)
	midCard := mid.Body.Online_challenges.Items
	if len(midCard) != 1 || midCard[0].Remaining_seconds != 7 || midCard[0].Presented_at != card.Presented_at || midCard[0].Expires_at != card.Expires_at {
		t.Fatalf("mid = %+v server %s", midCard, mid.Body.Server_time)
	}
	midNow := mustTime(t, mid.Body.Server_time)
	if midCard[0].Remaining_seconds != int64(mustTime(t, midCard[0].Expires_at).Sub(midNow)/time.Second) {
		t.Fatal("mid remaining is not floored against server_time")
	}

	h.clock.Advance(7500 * time.Millisecond)
	gone := h.homeOK(t, accessA)
	if len(gone.Body.Online_challenges.Items) != 0 {
		t.Fatalf("expired card still listed: %+v", gone.Body.Online_challenges.Items)
	}
	assertSectionItemsOnly(t, gone.Raw, "online_challenges")
	relays := h.api.Home().TestingRelays()
	if len(relays) != 1 || relays[0].FromUserID != userA || relays[0].ToUserID != userB || relays[0].ChallengeID != "chg_pyramid" {
		t.Fatalf("relays = %+v", relays)
	}

	// Three more seconds pass before the next learner reads. Their window is a new 10 seconds.
	h.clock.Advance(3 * time.Second)
	forwarded := h.homeOK(t, accessB)
	if len(forwarded.Body.Online_challenges.Items) != 1 {
		t.Fatalf("forwarded = %+v", forwarded.Body.Online_challenges.Items)
	}
	forwardedCard := forwarded.Body.Online_challenges.Items[0]
	forwardedAt := mustTime(t, forwardedCard.Presented_at)
	forwardedNow := mustTime(t, forwarded.Body.Server_time)
	if forwardedCard.Remaining_seconds != 10 || !forwardedAt.Equal(forwardedNow) || forwardedCard.Presented_at == card.Presented_at {
		t.Fatalf("forwarded card = %+v server %s", forwardedCard, forwarded.Body.Server_time)
	}
	if !mustTime(t, forwardedCard.Expires_at).Equal(forwardedAt.Add(10 * time.Second)) {
		t.Fatalf("forwarded expires = %s", forwardedCard.Expires_at)
	}
	quiet := h.homeOK(t, accessA)
	if len(quiet.Body.Online_challenges.Items) != 0 {
		t.Fatalf("original viewer drew the relayed card: %+v", quiet.Body.Online_challenges.Items)
	}
	if len(h.api.Home().TestingRelays()) != 1 {
		t.Fatal("timeout relay ran more than once")
	}
	if quiet.Body.Wallet.Coins != 0 || len(quiet.Body.Friend_pk.Items) != 0 {
		t.Fatal("invite relay changed the empty wallet or friend pk list")
	}
}

func TestHomeListsOwnedPacksAndContinueProgress(t *testing.T) {
	h := newIdentity(t)
	userID, access := h.readyHomeUser(t, "13800010951", "小树")
	know := h.api.Knowledge()
	practiced, err := know.CreateOwnedPack(context.Background(), userID)
	if err != nil {
		t.Fatal(err)
	}
	fresh, err := know.CreateOwnedPack(context.Background(), userID)
	if err != nil {
		t.Fatal(err)
	}
	if err := know.TestingSeedMap(context.Background(), practiced, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "量子力学入门", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "力学", Position: 1},
		{ID: "pt-a", ParentID: "ch", Kind: "point", Title: "已掌握", Position: 2, Crystal: "mastered"},
		{ID: "pt-b", ParentID: "ch", Kind: "point", Title: "进行中", Position: 3, Crystal: "half_cleared"},
	}); err != nil {
		t.Fatal(err)
	}
	if _, err := know.CreateOwnedPack(context.Background(), userID); err != nil {
		t.Fatal(err)
	}

	got := h.homeOK(t, access)
	if len(got.Body.Knowledge_packs.Items) != 3 {
		t.Fatalf("packs = %+v", got.Body.Knowledge_packs.Items)
	}
	var seen bool
	for _, pack := range got.Body.Knowledge_packs.Items {
		if pack.Pack_id == practiced {
			seen = pack.Title == "量子力学入门" && pack.Map_ready && pack.Exam_point_count == 2
		}
		if pack.Pack_id == fresh && (pack.Map_ready || pack.Exam_point_count != 0) {
			t.Fatalf("empty pack looked ready: %+v", pack)
		}
	}
	if !seen {
		t.Fatalf("practiced pack missing: %+v", got.Body.Knowledge_packs.Items)
	}
	if len(got.Body.Study_continue.Items) != 1 {
		t.Fatalf("continue = %+v", got.Body.Study_continue.Items)
	}
	card := got.Body.Study_continue.Items[0]
	if card.Pack_id != practiced || card.Progress_percent != 75 || card.Activity_label == nil || *card.Activity_label != "刷题卡练习" {
		t.Fatalf("continue card = %+v", card)
	}
	if card.Crystal_state == nil || *card.Crystal_state != qlutchapi.CrystalStateHalfCleared {
		t.Fatalf("crystal = %+v", card.Crystal_state)
	}
	if strings.Contains(string(got.Raw), "星河大学") {
		t.Fatal("home snapshot invented a school")
	}
}

func TestHomeWalletCoinsMatchEconomy(t *testing.T) {
	h := newIdentity(t)
	userID, access := h.readyHomeUser(t, "13800010961", "钱包")
	know := h.api.Knowledge()
	if err := know.TestingSetEconomyCoins(context.Background(), userID, 321); err != nil {
		t.Fatal(err)
	}
	got, err := h.client.GetHome(context.Background(), qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	if got.StatusCode != http.StatusOK {
		t.Fatalf("home = %d", got.StatusCode)
	}
	if got.Body.Wallet.Coins != 321 {
		t.Fatalf("wallet coins = %d", got.Body.Wallet.Coins)
	}
}

func (h *identityHarness) readyHomeUser(t *testing.T, phone, nickname string) (string, string) {
	t.Helper()
	sent := h.send(t, "home-"+phone, "+86", phone, "register", nil)
	if sent.StatusCode != http.StatusOK {
		t.Fatalf("send %s = %d %s", phone, sent.StatusCode, sent.Raw)
	}
	created := h.verify(t, "+86", phone, "register", testCode, nil)
	if created.StatusCode != http.StatusOK || created.Body.Access_token == "" {
		t.Fatalf("verify %s = %d %s", phone, created.StatusCode, created.Raw)
	}
	access := created.Body.Access_token
	userID := created.Body.Account.User_id
	h.putOK(t, access, "nickname", nickname, "")
	for _, step := range []struct{ id, answer string }{
		{"avatar", "panda"},
		{"age", "18-24"},
		{"study_or_work", "student"},
		{"identity", "candidate"},
		{"how_to_address", "friend"},
		{"exam_track", "language"},
		{"daily_time", "half-hour"},
	} {
		h.putOK(t, access, step.id, "", step.answer)
	}
	if !h.svc.TestingSetFirstPack(context.Background(), userID, true) {
		t.Fatal("missing user")
	}
	return userID, access
}

func (h *identityHarness) homeOK(t *testing.T, access string) qlutchapi.APIResponse[qlutchapi.HomeSnapshot] {
	t.Helper()
	got, err := h.client.GetHome(context.Background(), qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	if got.StatusCode != http.StatusOK {
		t.Fatalf("home = %d %s", got.StatusCode, got.Raw)
	}
	return got
}

func mustTime(t *testing.T, value string) time.Time {
	t.Helper()
	parsed, err := time.Parse(time.RFC3339Nano, value)
	if err != nil {
		t.Fatalf("time %s: %v", value, err)
	}
	return parsed
}

func assertSectionItemsOnly(t *testing.T, raw []byte, section string) {
	t.Helper()
	keys := objectKeys(t, raw, section)
	if len(keys) != 1 || keys[0] != "items" {
		t.Fatalf("%s keys = %v", section, keys)
	}
}

func sectionRaw(t *testing.T, raw []byte, section string) json.RawMessage {
	t.Helper()
	var root map[string]json.RawMessage
	if err := json.Unmarshal(raw, &root); err != nil {
		t.Fatal(err)
	}
	payload, ok := root[section]
	if !ok {
		t.Fatalf("missing %s", section)
	}
	return payload
}

func jsonHasInt(t *testing.T, raw []byte, want int64) bool {
	t.Helper()
	var node any
	if err := json.Unmarshal(raw, &node); err != nil {
		t.Fatal(err)
	}
	found := false
	var walk func(any)
	walk = func(v any) {
		switch n := v.(type) {
		case float64:
			if n == float64(want) {
				found = true
			}
		case map[string]any:
			for _, child := range n {
				walk(child)
			}
		case []any:
			for _, child := range n {
				walk(child)
			}
		}
	}
	walk(node)
	return found
}

func objectKeys(t *testing.T, raw []byte, section string) []string {
	t.Helper()
	var object map[string]json.RawMessage
	if err := json.Unmarshal(sectionRaw(t, raw, section), &object); err != nil {
		t.Fatal(err)
	}
	keys := make([]string, 0, len(object))
	for key := range object {
		keys = append(keys, key)
	}
	return keys
}
