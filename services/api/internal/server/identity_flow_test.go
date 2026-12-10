package server

import (
	"bytes"
	"context"
	"encoding/json"
	"io"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

const testCode = "246810"
const testCaptcha = "7K3M"

func TestIdentityRegisterLoginOnboardingAndProfile(t *testing.T) {
	h := newIdentity(t)
	phone := "13800010001"
	sent := h.send(t, "reg-1", "+86", phone, "register", nil)
	if sent.StatusCode != http.StatusOK || sent.Body.Retry_after_seconds != int64(identity.DefaultSendCooldown/time.Second) {
		t.Fatalf("send = %+v raw %s", sent, sent.Raw)
	}
	hint := ""
	if sent.Body.Destination_hint != nil {
		hint = *sent.Body.Destination_hint
	}
	if strings.Contains(hint, phone) || strings.Contains(string(sent.Raw), testCode) {
		t.Fatalf("send leaked phone or code: %s", sent.Raw)
	}
	if len(h.sender.Codes()) != 1 || h.sender.Codes()[0] != testCode {
		t.Fatalf("codes = %#v", h.sender.Codes())
	}

	created := h.verify(t, "+86", phone, "register", testCode, localePtr(qlutchapi.LocaleZhHant))
	if created.StatusCode != http.StatusOK || !created.Body.Account.Is_new_user || created.Body.Next_step != qlutchapi.NextStepNEEDONBOARDING {
		t.Fatalf("verify = %+v raw %s", created.StatusCode, created.Raw)
	}
	if created.Body.Profile.Locale != qlutchapi.LocaleZhHant || created.Body.Profile.Region_code != qlutchapi.RegionCodeValue86 {
		t.Fatalf("profile = %+v", created.Body.Profile)
	}
	if created.Body.Expires_in != int64(identity.DefaultAccessTTL/time.Second) || created.Body.Access_token == "" || created.Body.Refresh_token == "" {
		t.Fatalf("session = %+v", created.Body)
	}
	access := created.Body.Access_token

	again := h.send(t, "reg-2", "+86", phone, "register", nil)
	if code := mustCode(t, again.StatusCode, again.Raw, again.RequestID); code != "AUTH_ACCOUNT_EXISTS" || again.StatusCode != http.StatusConflict {
		t.Fatalf("exists = %d %s", again.StatusCode, code)
	}
	if len(h.sender.Codes()) != 1 {
		t.Fatal("account exists must not send sms")
	}

	missing := h.send(t, "login-missing", "+86", "13800019999", "login", nil)
	if code := mustCode(t, missing.StatusCode, missing.Raw, missing.RequestID); code != "AUTH_ACCOUNT_NOT_FOUND" || missing.StatusCode != http.StatusNotFound {
		t.Fatalf("missing = %d %s", missing.StatusCode, code)
	}

	state := h.onboarding(t, access)
	if state.Body.Current_step_id == nil || *state.Body.Current_step_id != "nickname" || state.Body.Current_index != 1 || state.Body.Completed {
		t.Fatalf("start = %+v", state.Body)
	}
	if code := h.putStep(t, access, "exam_track", "", "language"); code != "VALIDATION_STEP_OUT_OF_ORDER" {
		t.Fatalf("skip = %s", code)
	}
	if code := h.putStep(t, access, "nickname", "  ", ""); code != "VALIDATION_NICKNAME" {
		t.Fatalf("blank nickname = %s", code)
	}
	if code := h.putStep(t, access, "nickname", strings.Repeat("明", identity.DefaultNicknameMaxRunes+1), ""); code != "VALIDATION_NICKNAME" {
		t.Fatalf("long nickname = %s", code)
	}
	named := h.putOK(t, access, "nickname", "小明", "")
	if named.Body.Current_step_id == nil || *named.Body.Current_step_id != "avatar" || named.Body.Current_index != 2 || named.Body.Completed || named.Body.Next_step != qlutchapi.NextStepNEEDONBOARDING {
		t.Fatalf("after nickname = %+v", named.Body)
	}
	if code := h.putStep(t, access, "nope", "", "x"); code != "VALIDATION_INVALID_STEP" {
		t.Fatalf("unknown step = %s", code)
	}
	empty := ""
	emptyAnswer, err := h.client.PutIdentityOnboarding(context.Background(), qlutchapi.OnboardingWriteRequest{
		Step_id: qlutchapi.StepIdAvatar,
		Answer:  &empty,
	}, qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	if code := mustCode(t, emptyAnswer.StatusCode, emptyAnswer.Raw, emptyAnswer.RequestID); code != "VALIDATION_INVALID_STEP_ANSWER" {
		t.Fatalf("empty answer = %s", code)
	}
	displayName := "熊猫"
	badAvatar, err := h.client.PutIdentityOnboarding(context.Background(), qlutchapi.OnboardingWriteRequest{
		Step_id: qlutchapi.StepIdAvatar,
		Answer:  &displayName,
	}, qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	if code := mustCode(t, badAvatar.StatusCode, badAvatar.Raw, badAvatar.RequestID); code != "VALIDATION_INVALID_STEP_ANSWER" {
		t.Fatalf("display name = %s", code)
	}
	if code := h.putStep(t, access, "avatar", "", ""); code != "VALIDATION_INVALID_STEP_ANSWER" {
		t.Fatalf("missing avatar answer = %s", code)
	}
	wrongCase := "Panda"
	cased, err := h.client.PutIdentityOnboarding(context.Background(), qlutchapi.OnboardingWriteRequest{
		Step_id: qlutchapi.StepIdAvatar,
		Answer:  &wrongCase,
	}, qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	if code := mustCode(t, cased.StatusCode, cased.Raw, cased.RequestID); code != "VALIDATION_INVALID_STEP_ANSWER" {
		t.Fatalf("avatar case = %s", code)
	}
	if code := h.putStep(t, access, "age", "", "18-24"); code != "VALIDATION_STEP_OUT_OF_ORDER" {
		t.Fatalf("skip avatar = %s", code)
	}
	if code := h.putStep(t, access, "identity", "", "candidate"); code != "VALIDATION_STEP_OUT_OF_ORDER" {
		t.Fatalf("skip after nickname = %s", code)
	}
	h.putOK(t, access, "avatar", "", "panda")
	h.putOK(t, access, "age", "", "18-24")
	resumed := h.onboarding(t, access)
	if resumed.Body.Current_step_id == nil || *resumed.Body.Current_step_id != "study_or_work" || resumed.Body.Current_index != 4 || resumed.Body.Completed {
		t.Fatalf("resume = %+v", resumed.Body)
	}
	rewritten := h.putOK(t, access, "nickname", "小红", "")
	if rewritten.Body.Nickname == nil || *rewritten.Body.Nickname != "小红" || *rewritten.Body.Current_step_id != "study_or_work" {
		t.Fatalf("rewrite = %+v", rewritten.Body)
	}
	for _, step := range []struct{ id, answer string }{
		{"study_or_work", "student"},
		{"identity", "candidate"},
		{"how_to_address", "friend"},
		{"exam_track", "language"},
		{"daily_time", "half-hour"},
	} {
		h.putOK(t, access, step.id, "", step.answer)
	}
	done := h.onboarding(t, access)
	if !done.Body.Completed || done.Body.Current_step_id != nil || done.Body.Current_index != 8 || len(done.Body.Steps) != 8 || done.Body.Next_step != qlutchapi.NextStepNEEDFIRSTPACK || !done.Body.Account.Onboarding_completed {
		t.Fatalf("done = %+v", done.Body)
	}
	if done.Body.Steps[1].Step_id != qlutchapi.StepIdAvatar || done.Body.Steps[1].Answer == nil || *done.Body.Steps[1].Answer != "panda" {
		t.Fatalf("avatar = %+v", done.Body.Steps[1])
	}
	if done.Body.Account.Is_new_user {
		t.Fatal("onboarding account must not reuse is_new_user")
	}

	profile := h.profile(t, access)
	if profile.Body.Locale != qlutchapi.LocaleZhHant || profile.Body.Region_code != "+86" {
		t.Fatalf("profile = %+v", profile.Body)
	}
	updated := h.putProfile(t, access, nil, regionPtr(qlutchapi.RegionCodeValue852))
	if updated.StatusCode != http.StatusOK || updated.Body.Region_code != "+852" || updated.Body.Locale != qlutchapi.LocaleZhHant {
		t.Fatalf("region pref = %+v raw %s", updated.Body, updated.Raw)
	}
	wrongRegion := h.send(t, "login-other-region", "+852", phone, "login", nil)
	if code := mustCode(t, wrongRegion.StatusCode, wrongRegion.Raw, wrongRegion.RequestID); code != "AUTH_ACCOUNT_NOT_FOUND" || wrongRegion.StatusCode != http.StatusNotFound {
		t.Fatalf("bound phone = %d %s", wrongRegion.StatusCode, code)
	}
	if len(h.sender.Codes()) != 1 {
		t.Fatal("wrong region must not send sms")
	}

	h.clock.Advance(identity.DefaultSendCooldown)
	loginSend := h.send(t, "login-1", "+86", phone, "login", nil)
	if loginSend.StatusCode != http.StatusOK {
		t.Fatalf("login send = %d %s", loginSend.StatusCode, loginSend.Raw)
	}
	logged := h.verify(t, "+86", phone, "login", testCode, nil)
	if logged.Body.Account.Is_new_user || logged.Body.Next_step != qlutchapi.NextStepNEEDFIRSTPACK || logged.Body.Profile.Region_code != "+86" {
		t.Fatalf("login = %+v", logged.Body)
	}
	if !h.svc.TestingSetFirstPack(context.Background(), logged.Body.Account.User_id, true) {
		t.Fatal("missing user")
	}
	home := h.refresh(t, logged.Body.Refresh_token, "")
	if home.Body.Next_step != qlutchapi.NextStepREADYHOME || home.Body.Account.Has_first_pack != true || home.Body.Account.Is_new_user {
		t.Fatalf("home = %+v", home.Body)
	}
}

func TestOnboardingKeepsFinishedSevenAndResumesAtAvatar(t *testing.T) {
	h := newIdentity(t)
	if h.send(t, "gf-reg", "+86", "13800010021", "register", nil).StatusCode != http.StatusOK {
		t.Fatal("grandfather send")
	}
	grandfather := h.verify(t, "+86", "13800010021", "register", testCode, nil)
	if grandfather.StatusCode != http.StatusOK {
		t.Fatalf("grandfather verify = %d %s", grandfather.StatusCode, grandfather.Raw)
	}
	access := grandfather.Body.Access_token
	userID := grandfather.Body.Account.User_id
	legacy := []struct{ id, answer string }{
		{"nickname", "老周"},
		{"age", "18-24"},
		{"study_or_work", "student"},
		{"identity", "candidate"},
		{"how_to_address", "friend"},
		{"exam_track", "language"},
		{"daily_time", "half-hour"},
	}
	for _, step := range legacy {
		if !h.svc.TestingSaveAnswer(context.Background(), userID, step.id, step.answer) {
			t.Fatalf("seed %s", step.id)
		}
	}
	state := h.onboarding(t, access)
	if !state.Body.Completed || state.Body.Current_step_id != nil || state.Body.Current_index != 8 || state.Body.Next_step != qlutchapi.NextStepNEEDFIRSTPACK || !state.Body.Account.Onboarding_completed {
		t.Fatalf("grandfather = %+v", state.Body)
	}
	if len(state.Body.Steps) != 8 || state.Body.Steps[1].Step_id != qlutchapi.StepIdAvatar || state.Body.Steps[1].Status != qlutchapi.OnboardingStepStateStatusPending || state.Body.Steps[1].Answer != nil {
		t.Fatalf("grandfather avatar = %+v", state.Body.Steps)
	}
	if code := h.putStep(t, access, "avatar", "", "panda"); code != "VALIDATION_STEP_OUT_OF_ORDER" {
		t.Fatalf("grandfather avatar write = %s", code)
	}
	kept := h.putOK(t, access, "nickname", "老周改", "")
	if !kept.Body.Completed || kept.Body.Next_step != qlutchapi.NextStepNEEDFIRSTPACK || kept.Body.Current_step_id != nil || kept.Body.Steps[1].Answer != nil {
		t.Fatalf("rewrite pulled grandfather back = %+v", kept.Body)
	}
	if !h.svc.TestingSetFirstPack(context.Background(), userID, true) {
		t.Fatal("missing grandfather")
	}
	home := h.onboarding(t, access)
	if !home.Body.Completed || home.Body.Next_step != qlutchapi.NextStepREADYHOME || home.Body.Current_step_id != nil {
		t.Fatalf("grandfather home = %+v", home.Body)
	}

	if h.send(t, "partial-reg", "+86", "13800010022", "register", nil).StatusCode != http.StatusOK {
		t.Fatal("partial send")
	}
	partial := h.verify(t, "+86", "13800010022", "register", testCode, nil)
	if partial.StatusCode != http.StatusOK {
		t.Fatalf("partial verify = %d %s", partial.StatusCode, partial.Raw)
	}
	partialAccess := partial.Body.Access_token
	partialID := partial.Body.Account.User_id
	for _, step := range []struct{ id, answer string }{
		{"nickname", "小周"},
		{"age", "18-24"},
	} {
		if !h.svc.TestingSaveAnswer(context.Background(), partialID, step.id, step.answer) {
			t.Fatalf("seed partial %s", step.id)
		}
	}
	if !h.svc.TestingSetFirstPack(context.Background(), partialID, true) {
		t.Fatal("missing partial")
	}
	mid := h.onboarding(t, partialAccess)
	if mid.Body.Completed || mid.Body.Next_step != qlutchapi.NextStepNEEDONBOARDING || mid.Body.Account.Onboarding_completed || mid.Body.Current_step_id == nil || *mid.Body.Current_step_id != "avatar" || mid.Body.Current_index != 2 {
		t.Fatalf("partial = %+v", mid.Body)
	}
	if mid.Body.Steps[2].Answer == nil || *mid.Body.Steps[2].Answer != "18-24" || mid.Body.Steps[1].Answer != nil {
		t.Fatalf("partial answers = %+v", mid.Body.Steps)
	}
	if code := h.putStep(t, partialAccess, "study_or_work", "", "student"); code != "VALIDATION_STEP_OUT_OF_ORDER" {
		t.Fatalf("skip pending avatar = %s", code)
	}
	after := h.putOK(t, partialAccess, "avatar", "", "lion")
	if after.Body.Completed || after.Body.Next_step != qlutchapi.NextStepNEEDONBOARDING || after.Body.Current_step_id == nil || *after.Body.Current_step_id != "study_or_work" || after.Body.Current_index != 4 {
		t.Fatalf("after avatar = %+v", after.Body)
	}
	if after.Body.Steps[2].Answer == nil || *after.Body.Steps[2].Answer != "18-24" || after.Body.Steps[1].Answer == nil || *after.Body.Steps[1].Answer != "lion" {
		t.Fatalf("kept six = %+v", after.Body.Steps)
	}
}

func TestIdentityIdempotentSend(t *testing.T) {
	h := newIdentity(t)
	phone := "13800010002"
	captchaID := h.issueCaptcha(t, "+86", phone, "register", "")
	body := map[string]string{
		"region_code":    "+86",
		"phone_national": phone,
		"purpose":        "register",
		"captcha_id":     captchaID,
		"captcha_answer": testCaptcha,
	}
	first := h.post(t, "/v1/identity/otp/send", body, map[string]string{"Idempotency-Key": "same"})
	if first.Code != http.StatusOK {
		t.Fatalf("first = %d %s", first.Code, first.Body.String())
	}
	replay := h.post(t, "/v1/identity/otp/send", body, map[string]string{"Idempotency-Key": "same"})
	if replay.Code != http.StatusOK || replay.Body.String() != first.Body.String() || len(h.sender.Codes()) != 1 {
		t.Fatalf("replay = %d %s codes %d", replay.Code, replay.Body.String(), len(h.sender.Codes()))
	}
	other := h.post(t, "/v1/identity/otp/send", map[string]string{"region_code": "+86", "phone_national": "13800010003", "purpose": "register"}, map[string]string{"Idempotency-Key": "same"})
	if other.Code != http.StatusConflict || mustCode(t, other.Code, other.Body.Bytes(), other.Header().Get("X-Request-Id")) != "IDEMPOTENCY_KEY_MISMATCH" {
		t.Fatalf("mismatch = %d %s", other.Code, other.Body.String())
	}
	if len(h.sender.Codes()) != 1 {
		t.Fatal("mismatch executed")
	}
	missing := h.post(t, "/v1/identity/otp/send", body, nil)
	if missing.Code != http.StatusBadRequest || mustCode(t, missing.Code, missing.Body.Bytes(), missing.Header().Get("X-Request-Id")) != "VALIDATION_MISSING_FIELD" {
		t.Fatalf("missing key = %d %s", missing.Code, missing.Body.String())
	}
}

func TestIdentityRevokeRefreshAndRealm(t *testing.T) {
	h := newIdentity(t)
	phone := "13800010004"
	if h.send(t, "r1", "+86", phone, "register", nil).StatusCode != http.StatusOK {
		t.Fatal("send")
	}
	session := h.verify(t, "+86", phone, "register", testCode, nil)
	access, refresh := session.Body.Access_token, session.Body.Refresh_token

	h.clock.Advance(identity.DefaultAccessTTL + time.Second)
	stale := h.refresh(t, refresh, access)
	if stale.StatusCode != http.StatusOK || stale.Body.Access_token == access || stale.Body.Refresh_token == refresh {
		t.Fatalf("refresh with expired access = %d %s", stale.StatusCode, stale.Raw)
	}
	if code := h.onboardingCode(t, access); code != "AUTH_EXPIRED" {
		t.Fatalf("old access = %s", code)
	}
	if code := h.refreshCode(t, refresh); code != "AUTH_EXPIRED" {
		t.Fatalf("old refresh = %s", code)
	}
	if h.onboarding(t, stale.Body.Access_token).StatusCode != http.StatusOK {
		t.Fatal("new access")
	}

	revoked := h.revoke(t, stale.Body.Access_token, stale.Body.Refresh_token)
	if revoked.StatusCode != http.StatusNoContent || len(revoked.Raw) != 0 || revoked.RequestID == "" {
		t.Fatalf("revoke = %d %q id %q", revoked.StatusCode, revoked.Raw, revoked.RequestID)
	}
	if code := h.onboardingCode(t, stale.Body.Access_token); code != "AUTH_EXPIRED" {
		t.Fatalf("revoked access = %s", code)
	}
	if code := h.refreshCode(t, stale.Body.Refresh_token); code != "AUTH_EXPIRED" {
		t.Fatalf("revoked refresh = %s", code)
	}
	again := h.revoke(t, "not-a-token", "")
	if again.StatusCode != http.StatusNoContent {
		t.Fatalf("repeat revoke = %d %s", again.StatusCode, again.Raw)
	}
	naked := h.revoke(t, "", "")
	if naked.StatusCode != http.StatusUnauthorized || mustCode(t, naked.StatusCode, naked.Raw, naked.RequestID) != "AUTH_REQUIRED" {
		t.Fatalf("naked = %d %s", naked.StatusCode, naked.Raw)
	}
	realm := h.onboardingCode(t, "qlu_i_internal")
	if realm != "AUTH_WRONG_REALM" {
		t.Fatalf("realm = %s", realm)
	}
	realmSend := h.clientSend(t, "realm", "+86", "13800010005", "register", "qlu_i_internal", nil)
	if realmSend.StatusCode != http.StatusForbidden || mustCode(t, realmSend.StatusCode, realmSend.Raw, realmSend.RequestID) != "AUTH_WRONG_REALM" {
		t.Fatalf("realm send = %d %s", realmSend.StatusCode, realmSend.Raw)
	}
	if len(h.sender.Codes()) != 1 {
		t.Fatal("wrong realm sent sms")
	}
}

func TestIdentityRateLimit(t *testing.T) {
	h := newIdentity(t)
	phone := "13800010006"
	if h.send(t, "c1", "+86", phone, "register", nil).StatusCode != http.StatusOK {
		t.Fatal("first")
	}
	limited := h.send(t, "c2", "+86", phone, "register", nil)
	if limited.StatusCode != http.StatusTooManyRequests || mustCode(t, limited.StatusCode, limited.Raw, limited.RequestID) != "RATE_LIMITED" {
		t.Fatalf("cooldown = %d %s", limited.StatusCode, limited.Raw)
	}
	wait := retryAfter(t, limited.Raw)
	if wait < 1 || wait > int(identity.DefaultSendCooldown/time.Second) {
		t.Fatalf("retry = %d", wait)
	}
	if len(h.sender.Codes()) != 1 {
		t.Fatal("limited send dispatched sms")
	}
	for i := 1; i < identity.DefaultSendBudget; i++ {
		h.clock.Advance(identity.DefaultSendCooldown)
		key := "budget-" + string(rune('a'+i))
		if res := h.send(t, key, "+86", phone, "register", nil); res.StatusCode != http.StatusOK {
			t.Fatalf("send %d = %d %s", i, res.StatusCode, res.Raw)
		}
	}
	h.clock.Advance(identity.DefaultSendCooldown)
	blocked := h.send(t, "budget-over", "+86", phone, "register", nil)
	if blocked.StatusCode != http.StatusTooManyRequests || retryAfter(t, blocked.Raw) < 1 {
		t.Fatalf("budget = %d %s", blocked.StatusCode, blocked.Raw)
	}

	verifyPhone := "13800010007"
	h.clock.Advance(identity.DefaultSendWindow)
	if h.send(t, "vsend", "+86", verifyPhone, "register", nil).StatusCode != http.StatusOK {
		t.Fatal("verify setup")
	}
	var last int
	for i := 0; i < identity.DefaultOTPMaxAttempts-1; i++ {
		res := h.verify(t, "+86", verifyPhone, "register", "000000", nil)
		last = res.StatusCode
		if code := mustCode(t, res.StatusCode, res.Raw, res.RequestID); code != "AUTH_OTP_INVALID" {
			t.Fatalf("attempt %d = %s", i, code)
		}
	}
	maxed := h.verify(t, "+86", verifyPhone, "register", "000000", nil)
	if maxed.StatusCode != http.StatusForbidden || mustCode(t, maxed.StatusCode, maxed.Raw, maxed.RequestID) != "AUTH_OTP_MAX_ATTEMPTS" {
		t.Fatalf("max = %d %s", maxed.StatusCode, maxed.Raw)
	}
	h.clock.Advance(identity.DefaultSendCooldown)
	if h.send(t, "vsend-2", "+86", verifyPhone, "register", nil).StatusCode != http.StatusOK {
		t.Fatal("resend")
	}
	for i := 0; i < identity.DefaultOTPMaxAttempts; i++ {
		_ = h.verify(t, "+86", verifyPhone, "register", "000000", nil)
	}
	over := h.verify(t, "+86", verifyPhone, "register", testCode, nil)
	if over.StatusCode != http.StatusTooManyRequests || mustCode(t, over.StatusCode, over.Raw, over.RequestID) != "RATE_LIMITED" {
		t.Fatalf("verify limit = %d %s (last invalid %d)", over.StatusCode, over.Raw, last)
	}
}

func TestIdentityOTPExpiryAndValidationCodes(t *testing.T) {
	h := newIdentity(t)
	phone := "13800010008"
	if h.send(t, "e1", "+86", phone, "register", nil).StatusCode != http.StatusOK {
		t.Fatal("send")
	}
	badFormat := h.verify(t, "+86", phone, "register", "12345", nil)
	if badFormat.StatusCode != http.StatusBadRequest || mustCode(t, badFormat.StatusCode, badFormat.Raw, badFormat.RequestID) != "VALIDATION_INVALID_OTP_FORMAT" {
		t.Fatalf("format = %d %s", badFormat.StatusCode, badFormat.Raw)
	}
	wrong := h.verify(t, "+86", phone, "register", "000000", nil)
	if wrong.StatusCode != http.StatusUnauthorized || mustCode(t, wrong.StatusCode, wrong.Raw, wrong.RequestID) != "AUTH_OTP_INVALID" {
		t.Fatalf("wrong = %d %s", wrong.StatusCode, wrong.Raw)
	}
	if strings.Contains(string(wrong.Raw), "000000") || strings.Contains(string(wrong.Raw), testCode) {
		t.Fatal("verify error echoed a code")
	}
	h.clock.Advance(identity.DefaultOTPTTL + time.Second)
	expired := h.verify(t, "+86", phone, "register", testCode, nil)
	if expired.StatusCode != http.StatusUnauthorized || mustCode(t, expired.StatusCode, expired.Raw, expired.RequestID) != "AUTH_OTP_EXPIRED" {
		t.Fatalf("expired = %d %s", expired.StatusCode, expired.Raw)
	}

	cases := []struct {
		body string
		code string
	}{
		{`{"phone_national":"13800010008","purpose":"register"}`, "VALIDATION_MISSING_FIELD"},
		{`{"region_code":"+1","phone_national":"13800010008","purpose":"register"}`, "VALIDATION_UNSUPPORTED_REGION"},
		{`{"region_code":"+86","phone_national":"138-000","purpose":"register"}`, "VALIDATION_INVALID_PHONE"},
		{`{"region_code":"+86","phone_national":"13800010008","purpose":"signup"}`, "VALIDATION_INVALID_PURPOSE"},
		{`{"region_code":"+86","phone_national":"13800010008","purpose":"register","locale":"en"}`, "VALIDATION_UNSUPPORTED_LOCALE"},
	}
	for _, tc := range cases {
		rec := h.postRaw(t, "/v1/identity/otp/send", tc.body, map[string]string{"Idempotency-Key": "val-" + tc.code})
		if rec.Code != http.StatusBadRequest || mustCode(t, rec.Code, rec.Body.Bytes(), rec.Header().Get("X-Request-Id")) != tc.code {
			t.Fatalf("%s: %d %s", tc.code, rec.Code, rec.Body.String())
		}
	}
	if h.onboardingCode(t, "") != "AUTH_REQUIRED" {
		t.Fatal("expected auth required")
	}
	hong := h.send(t, "hk", "+852", "51230001", "register", localePtr(qlutchapi.LocaleZhHans))
	if hong.StatusCode != http.StatusOK {
		t.Fatalf("hong kong = %d %s", hong.StatusCode, hong.Raw)
	}
}

func TestIdentityCodeIsNotLogged(t *testing.T) {
	var buf bytes.Buffer
	prev := slog.Default()
	slog.SetDefault(slog.New(slog.NewTextHandler(&buf, nil)))
	t.Cleanup(func() { slog.SetDefault(prev) })

	h := newIdentity(t)
	res := h.send(t, "log-1", "+86", "13800010009", "register", nil)
	if res.StatusCode != http.StatusOK {
		t.Fatal(res.Raw)
	}
	bad := h.verify(t, "+86", "13800010009", "register", "000000", nil)
	if bad.StatusCode != http.StatusUnauthorized {
		t.Fatal(bad.Raw)
	}
	logged := buf.String()
	if strings.Contains(logged, testCode) || strings.Contains(logged, "000000") || strings.Contains(logged, "13800010009") {
		t.Fatalf("log leaked secret material: %s", logged)
	}
}

func TestIdentityNoSocialLogin(t *testing.T) {
	h := newIdentity(t)
	for _, path := range []string{"/v1/identity/oauth/wechat", "/v1/identity/oauth/alipay"} {
		rec := h.postRaw(t, path, `{}`, nil)
		if rec.Code != http.StatusNotFound || strings.Contains(rec.Body.String(), "access_token") {
			t.Fatalf("%s = %d %s", path, rec.Code, rec.Body.String())
		}
		if rec.Header().Get("X-Request-Id") == "" {
			t.Fatal("missing request id")
		}
	}
}

func TestIdentitySenderFailureDoesNotStick(t *testing.T) {
	sender := &flapSender{}
	h := newIdentityWith(t, identity.Options{Sender: sender, Code: fixedCode})
	sender.fail = true
	first := h.send(t, "retry", "+86", "13800010010", "register", nil)
	if first.StatusCode != http.StatusInternalServerError || mustCode(t, first.StatusCode, first.Raw, first.RequestID) != "INTERNAL" {
		t.Fatalf("fail = %d %s", first.StatusCode, first.Raw)
	}
	sender.fail = false
	second := h.send(t, "retry", "+86", "13800010010", "register", nil)
	if second.StatusCode != http.StatusOK || len(sender.codes) != 1 {
		t.Fatalf("retry = %d codes %d", second.StatusCode, len(sender.codes))
	}
}

type flapSender struct {
	fail  bool
	codes []string
}

func (f *flapSender) Send(_ context.Context, message identity.SMS) error {
	if f.fail {
		return io.EOF
	}
	f.codes = append(f.codes, message.Code)
	return nil
}

type identityHarness struct {
	svc    *identity.Service
	api    *Server
	sender *identity.CaptureSender
	clock  *identity.ManualClock
	client *qlutchapi.Client
}

func newIdentity(t *testing.T) *identityHarness {
	t.Helper()
	sender := &identity.CaptureSender{}
	return newIdentityWith(t, identity.Options{Sender: sender, Code: fixedCode})
}

func newIdentityWith(t *testing.T, opts identity.Options) *identityHarness {
	t.Helper()
	clock := identity.NewManualClock(time.Date(2026, 11, 25, 12, 0, 0, 0, time.UTC))
	opts.Clock = clock
	if opts.Code == nil {
		opts.Code = fixedCode
	}
	if opts.CaptchaCode == nil {
		opts.CaptchaCode = fixedCaptcha
	}
	svc, err := identity.New(opts)
	if err != nil {
		t.Fatal(err)
	}
	public := New(nil, svc)
	public.Home().SetClock(clock.Now)
	httpSrv := httptest.NewServer(public.Handler(nil))
	t.Cleanup(httpSrv.Close)
	sender, _ := opts.Sender.(*identity.CaptureSender)
	return &identityHarness{
		svc:    svc,
		api:    public,
		sender: sender,
		clock:  clock,
		client: &qlutchapi.Client{BaseURL: httpSrv.URL, HTTP: httpSrv.Client()},
	}
}

func fixedCode() (string, error) { return testCode, nil }

func fixedCaptcha() (string, error) { return testCaptcha, nil }

func (h *identityHarness) issueCaptcha(t *testing.T, region, phone, purpose, previous string) string {
	t.Helper()
	var previousID *string
	if previous != "" {
		previousID = &previous
	}
	res, err := h.client.CreateIdentityCaptcha(context.Background(), qlutchapi.CaptchaChallengeRequest{
		Region_code:         qlutchapi.RegionCode(region),
		Phone_national:      phone,
		Purpose:             qlutchapi.OtpPurpose(purpose),
		Previous_captcha_id: previousID,
	}, qlutchapi.CallMeta{})
	if err != nil || res.StatusCode != http.StatusOK || res.Body.Captcha_id == "" || res.Body.Image_base64 == "" {
		t.Fatalf("challenge = %v %d %s", err, res.StatusCode, res.Raw)
	}
	if strings.Contains(res.Body.Captcha_id, testCaptcha) {
		t.Fatal("challenge id leaked the answer")
	}
	return res.Body.Captcha_id
}

func sendWithCaptcha(t *testing.T, baseURL, key, region, phone, purpose string) (int, []byte) {
	t.Helper()
	challenge, err := json.Marshal(map[string]string{
		"region_code":    region,
		"phone_national": phone,
		"purpose":        purpose,
	})
	if err != nil {
		t.Fatal(err)
	}
	status, raw := postJSON(t, strings.TrimRight(baseURL, "/")+"/v1/identity/captcha/challenge", nil, string(challenge))
	if status != http.StatusOK {
		t.Fatalf("challenge = %d %s", status, raw)
	}
	var view struct {
		ID    string `json:"captcha_id"`
		Image string `json:"image_base64"`
	}
	if json.Unmarshal(raw, &view) != nil || view.ID == "" || view.Image == "" {
		t.Fatalf("challenge body %s", raw)
	}
	payload, err := json.Marshal(map[string]string{
		"region_code":    region,
		"phone_national": phone,
		"purpose":        purpose,
		"captcha_id":     view.ID,
		"captcha_answer": testCaptcha,
	})
	if err != nil {
		t.Fatal(err)
	}
	return postJSON(t, strings.TrimRight(baseURL, "/")+"/v1/identity/otp/send", map[string]string{
		"Idempotency-Key": key,
	}, string(payload))
}

func (h *identityHarness) send(t *testing.T, key, region, phone, purpose string, locale *qlutchapi.Locale) qlutchapi.APIResponse[qlutchapi.OtpSendResponse] {
	t.Helper()
	return h.clientSend(t, key, region, phone, purpose, "", locale)
}

func (h *identityHarness) clientSend(t *testing.T, key, region, phone, purpose, bearer string, locale *qlutchapi.Locale) qlutchapi.APIResponse[qlutchapi.OtpSendResponse] {
	t.Helper()
	captchaID := h.issueCaptcha(t, region, phone, purpose, "")
	res, err := h.client.SendIdentityOtp(context.Background(), key, qlutchapi.OtpSendRequest{
		Region_code:    qlutchapi.RegionCode(region),
		Phone_national: phone,
		Purpose:        qlutchapi.OtpPurpose(purpose),
		Locale:         locale,
		Captcha_id:     captchaID,
		Captcha_answer: testCaptcha,
	}, qlutchapi.CallMeta{Bearer: bearer})
	if err != nil {
		t.Fatal(err)
	}
	if res.RequestID == "" {
		t.Fatal("missing request id")
	}
	return res
}

func (h *identityHarness) verify(t *testing.T, region, phone, purpose, code string, locale *qlutchapi.Locale) qlutchapi.APIResponse[qlutchapi.SessionResponse] {
	t.Helper()
	res, err := h.client.VerifyIdentityOtp(context.Background(), qlutchapi.OtpVerifyRequest{
		Region_code:    qlutchapi.RegionCode(region),
		Phone_national: phone,
		Purpose:        qlutchapi.OtpPurpose(purpose),
		Code:           code,
		Locale:         locale,
	}, qlutchapi.CallMeta{})
	if err != nil {
		t.Fatal(err)
	}
	if res.RequestID == "" {
		t.Fatal("missing request id")
	}
	return res
}

func (h *identityHarness) refresh(t *testing.T, token, bearer string) qlutchapi.APIResponse[qlutchapi.SessionResponse] {
	t.Helper()
	res, err := h.client.RefreshIdentitySession(context.Background(), qlutchapi.SessionRefreshRequest{Refresh_token: token}, qlutchapi.CallMeta{Bearer: bearer})
	if err != nil {
		t.Fatal(err)
	}
	return res
}

func (h *identityHarness) refreshCode(t *testing.T, token string) string {
	t.Helper()
	res := h.refresh(t, token, "")
	return mustCode(t, res.StatusCode, res.Raw, res.RequestID)
}

func (h *identityHarness) revoke(t *testing.T, access, refresh string) qlutchapi.APIResponse[qlutchapi.Empty] {
	t.Helper()
	var body *qlutchapi.SessionRevokeRequest
	if refresh != "" {
		body = &qlutchapi.SessionRevokeRequest{Refresh_token: &refresh}
	}
	res, err := h.client.RevokeIdentitySession(context.Background(), body, qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	return res
}

func (h *identityHarness) onboarding(t *testing.T, access string) qlutchapi.APIResponse[qlutchapi.OnboardingState] {
	t.Helper()
	res, err := h.client.GetIdentityOnboarding(context.Background(), qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	if res.StatusCode != http.StatusOK {
		t.Fatalf("onboarding %d %s", res.StatusCode, res.Raw)
	}
	return res
}

func (h *identityHarness) onboardingCode(t *testing.T, access string) string {
	t.Helper()
	res, err := h.client.GetIdentityOnboarding(context.Background(), qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	return mustCode(t, res.StatusCode, res.Raw, res.RequestID)
}

func (h *identityHarness) putOK(t *testing.T, access, step, nickname, answer string) qlutchapi.APIResponse[qlutchapi.OnboardingState] {
	t.Helper()
	res := h.put(t, access, step, nickname, answer)
	if res.StatusCode != http.StatusOK {
		t.Fatalf("put %s = %d %s", step, res.StatusCode, res.Raw)
	}
	return res
}

func (h *identityHarness) putStep(t *testing.T, access, step, nickname, answer string) string {
	t.Helper()
	res := h.put(t, access, step, nickname, answer)
	return mustCode(t, res.StatusCode, res.Raw, res.RequestID)
}

func (h *identityHarness) put(t *testing.T, access, step, nickname, answer string) qlutchapi.APIResponse[qlutchapi.OnboardingState] {
	t.Helper()
	body := qlutchapi.OnboardingWriteRequest{Step_id: qlutchapi.StepId(step)}
	if nickname != "" {
		body.Nickname = &nickname
	}
	if answer != "" {
		body.Answer = &answer
	}
	res, err := h.client.PutIdentityOnboarding(context.Background(), body, qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	return res
}

func (h *identityHarness) profile(t *testing.T, access string) qlutchapi.APIResponse[qlutchapi.IdentityProfile] {
	t.Helper()
	res, err := h.client.GetIdentityProfile(context.Background(), qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	return res
}

func (h *identityHarness) putProfile(t *testing.T, access string, locale *qlutchapi.Locale, region *qlutchapi.RegionCode) qlutchapi.APIResponse[qlutchapi.IdentityProfile] {
	t.Helper()
	res, err := h.client.PutIdentityProfile(context.Background(), qlutchapi.IdentityProfileUpdate{Locale: locale, Region_code: region}, qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	return res
}

func (h *identityHarness) post(t *testing.T, path string, body any, headers map[string]string) *httptest.ResponseRecorder {
	t.Helper()
	raw, err := json.Marshal(body)
	if err != nil {
		t.Fatal(err)
	}
	return h.postRaw(t, path, string(raw), headers)
}

func (h *identityHarness) postRaw(t *testing.T, path, body string, headers map[string]string) *httptest.ResponseRecorder {
	t.Helper()
	req, err := http.NewRequest(http.MethodPost, h.client.BaseURL+path, strings.NewReader(body))
	if err != nil {
		t.Fatal(err)
	}
	for key, value := range headers {
		req.Header.Set(key, value)
	}
	rec := httptest.NewRecorder()
	resp, err := h.client.HTTP.Do(req)
	if err != nil {
		t.Fatal(err)
	}
	defer func() { _ = resp.Body.Close() }()
	payload, err := io.ReadAll(resp.Body)
	if err != nil {
		t.Fatal(err)
	}
	rec.Code = resp.StatusCode
	rec.Body = bytes.NewBuffer(payload)
	rec.Header().Set("X-Request-Id", resp.Header.Get("X-Request-Id"))
	return rec
}

func localePtr(value qlutchapi.Locale) *qlutchapi.Locale { return &value }

func regionPtr(value qlutchapi.RegionCode) *qlutchapi.RegionCode { return &value }

func mustCode(t *testing.T, status int, raw []byte, requestID string) string {
	t.Helper()
	var env qlutchapi.ErrorBody
	if err := json.Unmarshal(raw, &env); err != nil {
		t.Fatalf("status %d body %s: %v", status, raw, err)
	}
	if env.Error.Code == "" || env.Error.Message == "" || env.Request_id == "" || env.Request_id != requestID {
		t.Fatalf("envelope = %+v header %s", env, requestID)
	}
	if strings.Contains(env.Error.Message, testCode) {
		t.Fatalf("message leaked code: %s", env.Error.Message)
	}
	return env.Error.Code
}

func retryAfter(t *testing.T, raw []byte) int {
	t.Helper()
	var env qlutchapi.ErrorBody
	if err := json.Unmarshal(raw, &env); err != nil {
		t.Fatal(err)
	}
	var details struct {
		Retry int `json:"retry_after_seconds"`
	}
	if err := json.Unmarshal(env.Error.Details, &details); err != nil {
		t.Fatal(err)
	}
	return details.Retry
}
