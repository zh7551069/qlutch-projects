package server

import (
	"bytes"
	"encoding/json"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func TestStagingFixtureAcceptedForRegisterAndLogin(t *testing.T) {
	srv, logBuf, clock := fixtureServer(t, "staging")
	phone := "13800018101"
	sendStatus, sendBody := postJSON(t, srv.URL+"/v1/identity/otp/send", map[string]string{
		"Idempotency-Key": "fixture-register-send",
	}, contactBody(t, "+86", phone, "register"))
	if sendStatus != http.StatusOK {
		t.Fatalf("register send status = %d", sendStatus)
	}
	assertNoSecret(t, "register send", sendBody)

	status, body := postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", phone, "register", identity.StagingFixtureCode()))
	if status != http.StatusOK {
		t.Fatal("staging fixture was not accepted for register")
	}
	assertNoSecret(t, "register verify", body)
	access, isNew, next := sessionFields(t, body)
	if access == "" || !isNew || next == "" {
		t.Fatal("register fixture did not enter the session flow")
	}

	clock.Advance(identity.DefaultSendCooldown)
	loginSend, loginSendBody := postJSON(t, srv.URL+"/v1/identity/otp/send", map[string]string{
		"Idempotency-Key": "fixture-login-send",
	}, contactBody(t, "+86", phone, "login"))
	if loginSend != http.StatusOK {
		t.Fatalf("login send status = %d", loginSend)
	}
	assertNoSecret(t, "login send", loginSendBody)
	loginStatus, loginBody := postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", phone, "login", identity.StagingFixtureCode()))
	if loginStatus != http.StatusOK {
		t.Fatal("staging fixture was not accepted for login")
	}
	assertNoSecret(t, "login verify", loginBody)
	loginAccess, loginNew, loginNext := sessionFields(t, loginBody)
	if loginAccess == "" || loginNew || loginNext == "" {
		t.Fatal("login fixture did not enter the session flow")
	}

	issuedPhone := "13800018102"
	if st, raw := postJSON(t, srv.URL+"/v1/identity/otp/send", map[string]string{
		"Idempotency-Key": "fixture-issued-send",
	}, contactBody(t, "+86", issuedPhone, "register")); st != http.StatusOK {
		t.Fatalf("issued send status = %d", st)
	} else {
		assertNoSecret(t, "issued send", raw)
	}
	issuedStatus, issuedBody := postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", issuedPhone, "register", testCode))
	if issuedStatus != http.StatusOK {
		t.Fatal("staging rejected the issued code")
	}
	assertNoSecret(t, "issued verify", issuedBody)
	assertNoSecret(t, "staging log", logBuf.Bytes())
}

func TestStagingFixtureRejectsOtherCode(t *testing.T) {
	other := "000000"
	if other == identity.StagingFixtureCode() || other == testCode {
		t.Fatal("other code collided with a known code")
	}
	srv, logBuf, _ := fixtureServer(t, "staging")
	phone := "13800018103"
	if st, raw := postJSON(t, srv.URL+"/v1/identity/otp/send", map[string]string{
		"Idempotency-Key": "fixture-other-send",
	}, contactBody(t, "+86", phone, "register")); st != http.StatusOK {
		t.Fatalf("send status = %d", st)
	} else {
		assertNoSecret(t, "other send", raw)
	}
	status, body := postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", phone, "register", other))
	code, message := fixtureEnvelope(t, status, body)
	if status != http.StatusUnauthorized || code != "AUTH_OTP_INVALID" || message != "验证码不正确" {
		t.Fatalf("other code status = %d code = %s", status, code)
	}
	assertNoSecret(t, "other verify", body)
	assertNoSecret(t, "other log", logBuf.Bytes())
}

func TestStagingFixtureStaysBehindExpiryAndAttemptGates(t *testing.T) {
	srv, logBuf, clock := fixtureServer(t, "staging")
	missingStatus, missingBody := postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", "13800018104", "register", identity.StagingFixtureCode()))
	missingCode, _ := fixtureEnvelope(t, missingStatus, missingBody)
	if missingStatus != http.StatusUnauthorized || missingCode != "AUTH_OTP_EXPIRED" {
		t.Fatalf("missing challenge status = %d code = %s", missingStatus, missingCode)
	}

	expiredPhone := "13800018105"
	if st, _ := postJSON(t, srv.URL+"/v1/identity/otp/send", map[string]string{
		"Idempotency-Key": "fixture-expired-send",
	}, contactBody(t, "+86", expiredPhone, "register")); st != http.StatusOK {
		t.Fatalf("expired send status = %d", st)
	}
	clock.Advance(identity.DefaultOTPTTL + time.Second)
	expiredStatus, expiredBody := postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", expiredPhone, "register", identity.StagingFixtureCode()))
	expiredCode, _ := fixtureEnvelope(t, expiredStatus, expiredBody)
	if expiredStatus != http.StatusUnauthorized || expiredCode != "AUTH_OTP_EXPIRED" {
		t.Fatalf("expired challenge status = %d code = %s", expiredStatus, expiredCode)
	}

	clock.Advance(identity.DefaultSendCooldown)
	lockedPhone := "13800018106"
	if st, _ := postJSON(t, srv.URL+"/v1/identity/otp/send", map[string]string{
		"Idempotency-Key": "fixture-locked-send",
	}, contactBody(t, "+86", lockedPhone, "register")); st != http.StatusOK {
		t.Fatalf("locked send status = %d", st)
	}
	for i := 0; i < identity.DefaultOTPMaxAttempts; i++ {
		_, _ = postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", lockedPhone, "register", "000000"))
	}
	lockedStatus, lockedBody := postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", lockedPhone, "register", identity.StagingFixtureCode()))
	lockedCode, _ := fixtureEnvelope(t, lockedStatus, lockedBody)
	if lockedStatus != http.StatusForbidden || lockedCode != "AUTH_OTP_MAX_ATTEMPTS" {
		t.Fatalf("locked challenge status = %d code = %s", lockedStatus, lockedCode)
	}
	assertNoSecret(t, "gate log", logBuf.Bytes())
}

func TestNonStagingRejectsFixtureCode(t *testing.T) {
	if !identity.StagingEnv("staging") || !identity.StagingEnv(" staging ") {
		t.Fatal("staging name was not recognized")
	}
	for _, envName := range []string{"production", "local", "", "prod", "STAGING"} {
		if identity.StagingEnv(envName) {
			t.Fatalf("environment %q was treated as staging", envName)
		}
		srv, logBuf, _ := fixtureServer(t, envName)
		phone := "13800018107"
		if st, raw := postJSON(t, srv.URL+"/v1/identity/otp/send", map[string]string{
			"Idempotency-Key": "fixture-closed-send",
		}, contactBody(t, "+86", phone, "register")); st != http.StatusOK {
			t.Fatalf("%s send status = %d", envName, st)
		} else {
			assertNoSecret(t, envName+" send", raw)
		}
		status, body := postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", phone, "register", identity.StagingFixtureCode()))
		code, message := fixtureEnvelope(t, status, body)
		if status != http.StatusUnauthorized || code != "AUTH_OTP_INVALID" || message != "验证码不正确" {
			t.Fatalf("%s fixture status = %d code = %s", envName, status, code)
		}
		assertNoSecret(t, envName+" fixture response", body)
		issuedStatus, issuedBody := postJSON(t, srv.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", phone, "register", testCode))
		if issuedStatus != http.StatusOK {
			t.Fatalf("%s rejected the issued code", envName)
		}
		assertNoSecret(t, envName+" issued response", issuedBody)
		assertNoSecret(t, envName+" log", logBuf.Bytes())
	}

	trimmed, trimLog, _ := fixtureServer(t, " staging ")
	if st, _ := postJSON(t, trimmed.URL+"/v1/identity/otp/send", map[string]string{
		"Idempotency-Key": "fixture-trim-send",
	}, contactBody(t, "+86", "13800018108", "register")); st != http.StatusOK {
		t.Fatalf("trimmed send status = %d", st)
	}
	trimStatus, trimBody := postJSON(t, trimmed.URL+"/v1/identity/otp/verify", nil, verifyBody(t, "+86", "13800018108", "register", identity.StagingFixtureCode()))
	if trimStatus != http.StatusOK {
		t.Fatal("trimmed staging name rejected the fixture")
	}
	assertNoSecret(t, "trimmed verify", trimBody)
	assertNoSecret(t, "trimmed log", trimLog.Bytes())
}

func TestFixtureCodeStaysOffClientContractAndProcessLogs(t *testing.T) {
	fixture := identity.StagingFixtureCode()
	mainText := string(readRepoFile(t, "../../cmd/api/main.go"))
	if !strings.Contains(mainText, "AcceptStagingFixture: staging") || !strings.Contains(mainText, "staging := identity.StagingEnv(cfg.EnvName)") {
		t.Fatal("api main does not gate the fixture on the staging environment")
	}
	if strings.Contains(mainText, fixture) {
		t.Fatal("api main contains the staging fixture")
	}
	roots := []string{
		"../../../../apps/android/app/src/main",
		"../../../../apps/ios/Qlutch",
		"../../../../apps/harmony",
		"../../../../packages/contracts/openapi.yaml",
		"../../../../packages/contracts/gen",
	}
	for _, rel := range roots {
		root := repoPath(t, rel)
		info, err := os.Stat(root)
		if err != nil {
			t.Fatal(err)
		}
		if !info.IsDir() {
			if strings.Contains(string(mustRead(t, root)), fixture) {
				t.Fatalf("%s contains the staging fixture", rel)
			}
			continue
		}
		err = filepath.WalkDir(root, func(path string, entry os.DirEntry, walkErr error) error {
			if walkErr != nil {
				return walkErr
			}
			if entry.IsDir() || skipFixtureBinary(path) {
				return nil
			}
			body, readErr := os.ReadFile(path)
			if readErr != nil {
				return readErr
			}
			if strings.Contains(string(body), fixture) {
				t.Errorf("%s contains the staging fixture", path)
			}
			return nil
		})
		if err != nil {
			t.Fatal(err)
		}
	}
}

// skipFixtureBinary keeps the fixture gate on source and generated text.
// Font and image bytes are not a written secret. The baseline Noto file
// already contains the digit sequence inside its binary tables.
func skipFixtureBinary(path string) bool {
	switch strings.ToLower(filepath.Ext(path)) {
	case ".ttf", ".otf", ".png", ".jpg", ".jpeg", ".webp", ".gif", ".pdf", ".mp3", ".mp4", ".wav", ".woff", ".woff2":
		return true
	default:
		return false
	}
}

func fixtureServer(t *testing.T, envName string) (*httptest.Server, *bytes.Buffer, *identity.ManualClock) {
	t.Helper()
	var buf bytes.Buffer
	prev := slog.Default()
	slog.SetDefault(slog.New(slog.NewTextHandler(&buf, nil)))
	t.Cleanup(func() { slog.SetDefault(prev) })
	clock := identity.NewManualClock(time.Date(2026, 11, 26, 9, 0, 0, 0, time.UTC))
	svc, err := identity.New(identity.Options{
		Sender:               &identity.CaptureSender{},
		Code:                 fixedCode,
		Clock:                clock,
		AcceptStagingFixture: identity.StagingEnv(envName),
	})
	if err != nil {
		t.Fatal(err)
	}
	public := New(nil, svc)
	srv := httptest.NewServer(public.Handler(nil))
	t.Cleanup(srv.Close)
	return srv, &buf, clock
}

func contactBody(t *testing.T, region, phone, purpose string) string {
	t.Helper()
	raw, err := json.Marshal(map[string]string{
		"region_code":    region,
		"phone_national": phone,
		"purpose":        purpose,
	})
	if err != nil {
		t.Fatal(err)
	}
	return string(raw)
}

func verifyBody(t *testing.T, region, phone, purpose, code string) string {
	t.Helper()
	raw, err := json.Marshal(map[string]string{
		"region_code":    region,
		"phone_national": phone,
		"purpose":        purpose,
		"code":           code,
	})
	if err != nil {
		t.Fatal(err)
	}
	return string(raw)
}

func sessionFields(t *testing.T, body []byte) (string, bool, string) {
	t.Helper()
	assertNoSecret(t, "session", body)
	var session struct {
		AccessToken string `json:"access_token"`
		NextStep    string `json:"next_step"`
		Account     struct {
			IsNew bool `json:"is_new_user"`
		} `json:"account"`
	}
	if json.Unmarshal(body, &session) != nil {
		t.Fatal("session body")
	}
	return session.AccessToken, session.Account.IsNew, session.NextStep
}

func fixtureEnvelope(t *testing.T, status int, raw []byte) (string, string) {
	t.Helper()
	assertNoSecret(t, "error", raw)
	var env struct {
		Error struct {
			Code    string `json:"code"`
			Message string `json:"message"`
		} `json:"error"`
	}
	if json.Unmarshal(raw, &env) != nil || env.Error.Code == "" {
		t.Fatalf("status %d error envelope", status)
	}
	return env.Error.Code, env.Error.Message
}

func assertNoSecret(t *testing.T, label string, body []byte) {
	t.Helper()
	text := string(body)
	if strings.Contains(text, identity.StagingFixtureCode()) || strings.Contains(text, testCode) {
		t.Fatalf("%s contained a code", label)
	}
}

func readRepoFile(t *testing.T, rel string) []byte {
	t.Helper()
	return mustRead(t, repoPath(t, rel))
}

func repoPath(t *testing.T, rel string) string {
	t.Helper()
	abs, err := filepath.Abs(rel)
	if err != nil {
		t.Fatal(err)
	}
	return abs
}

func mustRead(t *testing.T, path string) []byte {
	t.Helper()
	body, err := os.ReadFile(path)
	if err != nil {
		t.Fatal(err)
	}
	return body
}
