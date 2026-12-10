package identity

import (
	"bytes"
	"context"
	"encoding/base64"
	"encoding/json"
	"image/png"
	"strings"
	"testing"
	"time"
)

func TestCaptchaAlphabetDropsConfusableCharacters(t *testing.T) {
	for _, banned := range []byte{'0', 'O', 'I', 'L', '1'} {
		if strings.IndexByte(captchaAlphabet, banned) >= 0 {
			t.Fatalf("alphabet contains %q", banned)
		}
	}
	if len(captchaAlphabet) < 20 {
		t.Fatal("alphabet collapsed")
	}
	for i := 0; i < 40; i++ {
		code, err := randomCaptcha()
		if err != nil {
			t.Fatal(err)
		}
		if !validCaptchaCode(code) {
			t.Fatalf("code %q", code)
		}
	}
}

func TestCaptchaChallengeOmitsTheAnswer(t *testing.T) {
	svc, sender := newCaptchaService(t, "7K3M", DefaultCaptchaTTL, DefaultCaptchaMaxAttempts)
	view := issueCaptcha(t, svc, "+86", "13800010001", "register", "")
	if view.CaptchaID == "" || view.ExpiresIn != int64(DefaultCaptchaTTL/time.Second) {
		t.Fatalf("view = %+v", view)
	}
	raw, err := base64.StdEncoding.DecodeString(view.Image)
	if err != nil {
		t.Fatal(err)
	}
	img, err := png.Decode(bytes.NewReader(raw))
	if err != nil {
		t.Fatal(err)
	}
	if img.Bounds().Dx() != captchaImageWidth || img.Bounds().Dy() != captchaImageHeight {
		t.Fatalf("image = %v", img.Bounds())
	}
	encoded, err := json.Marshal(view)
	if err != nil {
		t.Fatal(err)
	}
	var fields map[string]any
	if err := json.Unmarshal(encoded, &fields); err != nil {
		t.Fatal(err)
	}
	if _, ok := fields["captcha_answer"]; ok {
		t.Fatal("answer field was returned")
	}
	if fields["captcha_id"] == "7K3M" {
		t.Fatal("id is the answer")
	}
	if len(sender.Codes()) != 0 {
		t.Fatal("challenge sent sms")
	}
}

func TestCaptchaGatesSMSAndDoesNotRememberFailure(t *testing.T) {
	svc, sender := newCaptchaService(t, "7K3M", DefaultCaptchaTTL, 3)
	phone := "13800010021"
	view := issueCaptcha(t, svc, "+86", phone, "register", "")

	wrong := sendCaptcha(t, svc, "same-key", phone, view.CaptchaID, "7k3n")
	if wrong.Err == nil || wrong.Err.Code != "AUTH_CAPTCHA_INVALID" || wrong.Err.Code == "" {
		t.Fatalf("wrong = %+v", wrong.Err)
	}
	if len(sender.Codes()) != 0 {
		t.Fatal("wrong answer sent sms")
	}

	again := sendCaptcha(t, svc, "same-key", phone, view.CaptchaID, "wrong")
	if again.Err == nil || again.Err.Code != "AUTH_CAPTCHA_INVALID" {
		t.Fatalf("repeat was remembered: %+v", again.Err)
	}

	ok := sendCaptcha(t, svc, "same-key", phone, view.CaptchaID, "7k3m")
	if ok.Err != nil || ok.Status != 200 || len(sender.Codes()) != 1 {
		t.Fatalf("corrected = status %d err %+v codes %d", ok.Status, ok.Err, len(sender.Codes()))
	}

	replay := sendCaptcha(t, svc, "same-key", phone, view.CaptchaID, "7k3m")
	if replay.Err != nil || replay.Status != 200 || len(sender.Codes()) != 1 {
		t.Fatalf("success replay = status %d err %+v codes %d", replay.Status, replay.Err, len(sender.Codes()))
	}
}

func TestCaptchaFailureDoesNotStartSendCooldown(t *testing.T) {
	svc, sender := newCaptchaService(t, "7K3M", DefaultCaptchaTTL, DefaultCaptchaMaxAttempts)
	phone := "13800010022"
	first := issueCaptcha(t, svc, "+86", phone, "register", "")
	bad := sendCaptcha(t, svc, "cool-1", phone, first.CaptchaID, "AAAA")
	if bad.Err == nil || bad.Err.Code != "AUTH_CAPTCHA_INVALID" {
		t.Fatalf("bad = %+v", bad.Err)
	}
	second := issueCaptcha(t, svc, "+86", phone, "register", first.CaptchaID)
	good := sendCaptcha(t, svc, "cool-2", phone, second.CaptchaID, "7K3M")
	if good.Err != nil || good.Status != 200 || len(sender.Codes()) != 1 {
		t.Fatalf("follow-up = status %d err %+v codes %d", good.Status, good.Err, len(sender.Codes()))
	}
	stale := sendCaptcha(t, svc, "cool-3", phone, first.CaptchaID, "7K3M")
	if stale.Err == nil || stale.Err.Code != "AUTH_CAPTCHA_EXPIRED" || len(sender.Codes()) != 1 {
		t.Fatalf("old id = %+v codes %d", stale.Err, len(sender.Codes()))
	}
}

func TestCaptchaExpiryAndAttemptCap(t *testing.T) {
	clock := NewManualClock(time.Date(2026, 12, 10, 8, 0, 0, 0, time.UTC))
	sender := &CaptureSender{}
	svc, err := New(Options{
		Sender:             sender,
		Clock:              clock,
		Code:               func() (string, error) { return "246810", nil },
		CaptchaCode:        func() (string, error) { return "7K3M", nil },
		CaptchaTTL:         2 * time.Minute,
		CaptchaMaxAttempts: 2,
	})
	if err != nil {
		t.Fatal(err)
	}
	phone := "13800010023"
	expired := issueCaptcha(t, svc, "+86", phone, "register", "")
	clock.Advance(2*time.Minute + time.Second)
	late := sendCaptcha(t, svc, "exp", phone, expired.CaptchaID, "7K3M")
	if late.Err == nil || late.Err.Code != "AUTH_CAPTCHA_EXPIRED" || len(sender.Codes()) != 0 {
		t.Fatalf("expired = %+v", late.Err)
	}

	live := issueCaptcha(t, svc, "+86", phone, "register", "")
	one := sendCaptcha(t, svc, "a1", phone, live.CaptchaID, "nope")
	if one.Err == nil || one.Err.Code != "AUTH_CAPTCHA_INVALID" {
		t.Fatalf("first = %+v", one.Err)
	}
	two := sendCaptcha(t, svc, "a2", phone, live.CaptchaID, "nope")
	if two.Err == nil || two.Err.Code != "AUTH_CAPTCHA_MAX_ATTEMPTS" {
		t.Fatalf("second = %+v", two.Err)
	}
	three := sendCaptcha(t, svc, "a3", phone, live.CaptchaID, "7K3M")
	if three.Err == nil || three.Err.Code != "AUTH_CAPTCHA_MAX_ATTEMPTS" || len(sender.Codes()) != 0 {
		t.Fatalf("capped correct answer = %+v codes %d", three.Err, len(sender.Codes()))
	}
}

func TestCaptchaRequiredBeforeSMS(t *testing.T) {
	svc, sender := newCaptchaService(t, "7K3M", DefaultCaptchaTTL, DefaultCaptchaMaxAttempts)
	missing := sendCaptcha(t, svc, "req", "13800010024", "", "")
	if missing.Err == nil || missing.Err.Code != "VALIDATION_CAPTCHA_REQUIRED" || len(sender.Codes()) != 0 {
		t.Fatalf("missing = %+v codes %d", missing.Err, len(sender.Codes()))
	}
}

func TestParseCaptchaConfig(t *testing.T) {
	ttl, err := ParseCaptchaTTL("")
	if err != nil || ttl != DefaultCaptchaTTL {
		t.Fatalf("default ttl %s %v", ttl, err)
	}
	ttl, err = ParseCaptchaTTL("90s")
	if err != nil || ttl != 90*time.Second {
		t.Fatalf("ttl %s %v", ttl, err)
	}
	if _, err = ParseCaptchaTTL("0s"); err == nil {
		t.Fatal("zero ttl accepted")
	}
	n, err := ParseCaptchaAttempts(" 4 ")
	if err != nil || n != 4 {
		t.Fatalf("attempts %d %v", n, err)
	}
	if _, err = ParseCaptchaAttempts("0"); err == nil {
		t.Fatal("zero attempts accepted")
	}
}

func newCaptchaService(t *testing.T, answer string, ttl time.Duration, attempts int) (*Service, *CaptureSender) {
	t.Helper()
	sender := &CaptureSender{}
	svc, err := New(Options{
		Sender: sender,
		Clock:  NewManualClock(time.Date(2026, 12, 10, 8, 0, 0, 0, time.UTC)),
		Code:   func() (string, error) { return "246810", nil },
		CaptchaCode: func() (string, error) {
			return answer, nil
		},
		CaptchaTTL:         ttl,
		CaptchaMaxAttempts: attempts,
	})
	if err != nil {
		t.Fatal(err)
	}
	return svc, sender
}

func issueCaptcha(t *testing.T, svc *Service, region, phone, purpose, previous string) captchaView {
	t.Helper()
	body := map[string]string{
		"region_code":    region,
		"phone_national": phone,
		"purpose":        purpose,
	}
	if previous != "" {
		body["previous_captcha_id"] = previous
	}
	raw, err := json.Marshal(body)
	if err != nil {
		t.Fatal(err)
	}
	result := svc.Challenge(context.Background(), raw)
	if result.Err != nil || result.Status != 200 {
		t.Fatalf("challenge = %+v", result.Err)
	}
	var view captchaView
	if err := json.Unmarshal(result.Body, &view); err != nil {
		t.Fatal(err)
	}
	return view
}

func sendCaptcha(t *testing.T, svc *Service, key, phone, id, answer string) Result {
	t.Helper()
	raw, err := json.Marshal(map[string]string{
		"region_code":    "+86",
		"phone_national": phone,
		"purpose":        "register",
		"captcha_id":     id,
		"captcha_answer": answer,
	})
	if err != nil {
		t.Fatal(err)
	}
	return svc.Send(context.Background(), key, raw, "127.0.0.1:1")
}
