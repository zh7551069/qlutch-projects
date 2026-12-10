package identity

import (
	"bytes"
	"context"
	"crypto/hmac"
	"crypto/rand"
	"crypto/sha256"
	"encoding/base64"
	"encoding/json"
	"errors"
	"image"
	"image/color"
	"image/png"
	"strconv"
	"strings"
	"time"
)

const captchaAlphabet = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
const captchaLength = 4

const captchaImageWidth = 168
const captchaImageHeight = 52

// Glyphs are 5 by 7. Bit 4 is the left column.
var captchaGlyphs = map[byte][7]byte{
	'2': {0x1E, 0x01, 0x01, 0x0E, 0x10, 0x10, 0x1F},
	'3': {0x1E, 0x01, 0x01, 0x0E, 0x01, 0x01, 0x1E},
	'4': {0x11, 0x11, 0x11, 0x1F, 0x01, 0x01, 0x01},
	'5': {0x1F, 0x10, 0x10, 0x1E, 0x01, 0x01, 0x1E},
	'6': {0x0E, 0x10, 0x10, 0x1E, 0x11, 0x11, 0x0E},
	'7': {0x1F, 0x01, 0x02, 0x04, 0x08, 0x08, 0x08},
	'8': {0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E},
	'9': {0x0E, 0x11, 0x11, 0x0F, 0x01, 0x01, 0x0E},
	'A': {0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11},
	'B': {0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E},
	'C': {0x0F, 0x10, 0x10, 0x10, 0x10, 0x10, 0x0F},
	'D': {0x1E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x1E},
	'E': {0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F},
	'F': {0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x10},
	'G': {0x0F, 0x10, 0x10, 0x17, 0x11, 0x11, 0x0F},
	'H': {0x11, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11},
	'J': {0x07, 0x01, 0x01, 0x01, 0x11, 0x11, 0x0E},
	'K': {0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11},
	'M': {0x11, 0x1B, 0x15, 0x15, 0x11, 0x11, 0x11},
	'N': {0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11},
	'P': {0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10},
	'Q': {0x0E, 0x11, 0x11, 0x11, 0x15, 0x12, 0x0D},
	'R': {0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11},
	'S': {0x0F, 0x10, 0x10, 0x0E, 0x01, 0x01, 0x1E},
	'T': {0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04},
	'U': {0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E},
	'V': {0x11, 0x11, 0x11, 0x11, 0x11, 0x0A, 0x04},
	'W': {0x11, 0x11, 0x11, 0x15, 0x15, 0x15, 0x0A},
	'X': {0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11},
	'Y': {0x11, 0x11, 0x0A, 0x04, 0x04, 0x04, 0x04},
	'Z': {0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F},
}

type captchaRecord struct {
	Hash     []byte
	Expires  time.Time
	Attempts int
}

type captchaChallengeBody struct {
	Region   string  `json:"region_code"`
	Phone    string  `json:"phone_national"`
	Purpose  string  `json:"purpose"`
	Previous *string `json:"previous_captcha_id"`
}

// ParseCaptchaTTL reads QLUTCH_CAPTCHA_TTL. An empty value keeps the default.
// A set value must be a positive Go duration such as 3m or 180s.
func ParseCaptchaTTL(raw string) (time.Duration, error) {
	raw = strings.TrimSpace(raw)
	if raw == "" {
		return DefaultCaptchaTTL, nil
	}
	d, err := time.ParseDuration(raw)
	if err != nil || d <= 0 {
		return 0, errors.New("QLUTCH_CAPTCHA_TTL must be a positive duration such as 3m")
	}
	return d, nil
}

// ParseCaptchaAttempts reads QLUTCH_CAPTCHA_MAX_ATTEMPTS. An empty value keeps
// the default. A set value must be a positive integer.
func ParseCaptchaAttempts(raw string) (int, error) {
	raw = strings.TrimSpace(raw)
	if raw == "" {
		return DefaultCaptchaMaxAttempts, nil
	}
	n, err := strconv.Atoi(raw)
	if err != nil || n <= 0 {
		return 0, errors.New("QLUTCH_CAPTCHA_MAX_ATTEMPTS must be a positive integer")
	}
	return n, nil
}

// Challenge issues a graphic-code image. The answer is not in the response.
// previous_captcha_id, when set, retires that challenge immediately.
func (s *Service) Challenge(_ context.Context, raw []byte) Result {
	var body captchaChallengeBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if fieldErr := validateContact(body.Region, body.Phone, body.Purpose, nil); fieldErr != nil {
		return Result{Err: fieldErr}
	}
	code, err := s.captchaCode()
	if err != nil || !validCaptchaCode(code) {
		return Result{Err: codeErr("INTERNAL")}
	}
	pngBytes, err := renderCaptchaPNG(code)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	s.sweepCaptcha()
	if body.Previous != nil {
		if prev := strings.TrimSpace(*body.Previous); prev != "" {
			delete(s.captchas, prev)
		}
	}
	id := newID("cap_")
	now := s.clock.Now()
	s.captchas[id] = &captchaRecord{
		Hash:    s.hashCaptcha(id, normalizeCaptcha(code)),
		Expires: now.Add(s.cfg.captchaTTL),
	}
	payload, mErr := json.Marshal(captchaView{
		CaptchaID: id,
		Image:     base64.StdEncoding.EncodeToString(pngBytes),
		ExpiresIn: int64(s.cfg.captchaTTL / time.Second),
	})
	if mErr != nil {
		delete(s.captchas, id)
		return Result{Err: codeErr("INTERNAL")}
	}
	return Result{Status: 200, Body: payload}
}

// consumeCaptcha checks and, on a correct answer, retires the challenge.
// The caller holds s.mu. Failures are not idempotent.
func (s *Service) consumeCaptcha(id, answer string) *Error {
	id = strings.TrimSpace(id)
	answer = strings.TrimSpace(answer)
	if id == "" || answer == "" {
		return codeErr("VALIDATION_CAPTCHA_REQUIRED")
	}
	record := s.captchas[id]
	now := s.clock.Now()
	if record == nil || !now.Before(record.Expires) {
		delete(s.captchas, id)
		return codeErr("AUTH_CAPTCHA_EXPIRED")
	}
	if record.Attempts >= s.cfg.captchaMaxAttempts {
		return codeErr("AUTH_CAPTCHA_MAX_ATTEMPTS")
	}
	if !hmac.Equal(record.Hash, s.hashCaptcha(id, normalizeCaptcha(answer))) {
		record.Attempts++
		if record.Attempts >= s.cfg.captchaMaxAttempts {
			return codeErr("AUTH_CAPTCHA_MAX_ATTEMPTS")
		}
		return codeErr("AUTH_CAPTCHA_INVALID")
	}
	delete(s.captchas, id)
	return nil
}

func (s *Service) hashCaptcha(id, normalized string) []byte {
	mac := hmac.New(sha256.New, s.pepper)
	_, _ = mac.Write([]byte("captcha"))
	_, _ = mac.Write([]byte{0})
	_, _ = mac.Write([]byte(id))
	_, _ = mac.Write([]byte{0})
	_, _ = mac.Write([]byte(normalized))
	return mac.Sum(nil)
}

func (s *Service) sweepCaptcha() {
	if len(s.captchas) < 256 {
		return
	}
	now := s.clock.Now()
	for id, record := range s.captchas {
		if !now.Before(record.Expires) {
			delete(s.captchas, id)
		}
	}
}

func randomCaptcha() (string, error) {
	buf := make([]byte, captchaLength)
	if _, err := rand.Read(buf); err != nil {
		return "", err
	}
	out := make([]byte, captchaLength)
	for i, b := range buf {
		out[i] = captchaAlphabet[int(b)%len(captchaAlphabet)]
	}
	return string(out), nil
}

func validCaptchaCode(code string) bool {
	if len(code) != captchaLength {
		return false
	}
	for i := 0; i < len(code); i++ {
		if strings.IndexByte(captchaAlphabet, code[i]) < 0 {
			return false
		}
	}
	return true
}

func normalizeCaptcha(answer string) string {
	return strings.ToUpper(strings.TrimSpace(answer))
}

func renderCaptchaPNG(text string) ([]byte, error) {
	img := image.NewRGBA(image.Rect(0, 0, captchaImageWidth, captchaImageHeight))
	paper := color.RGBA{0xF7, 0xF8, 0xFA, 0xFF}
	ink := color.RGBA{0x0F, 0x17, 0x2A, 0xFF}
	noise := color.RGBA{0xC5, 0xD0, 0xDC, 0xFF}
	for y := 0; y < captchaImageHeight; y++ {
		for x := 0; x < captchaImageWidth; x++ {
			img.SetRGBA(x, y, paper)
		}
	}
	jitter := make([]byte, 16)
	if _, err := rand.Read(jitter); err != nil {
		return nil, err
	}
	for i := 0; i < 4; i++ {
		y := int(jitter[i]) % captchaImageHeight
		for x := 0; x < captchaImageWidth; x++ {
			img.SetRGBA(x, y, noise)
		}
	}
	const scale = 5
	const gap = 8
	glyphW := 5 * scale
	total := captchaLength*glyphW + (captchaLength-1)*gap
	originX := (captchaImageWidth - total) / 2
	originY := (captchaImageHeight - 7*scale) / 2
	for i := 0; i < len(text); i++ {
		glyph, ok := captchaGlyphs[text[i]]
		if !ok {
			return nil, errors.New("captcha glyph")
		}
		dx := int(jitter[4+i]%5) - 2
		dy := int(jitter[8+i]%5) - 2
		drawGlyph(img, glyph, originX+i*(glyphW+gap)+dx, originY+dy, scale, ink)
	}
	var buf bytes.Buffer
	if err := png.Encode(&buf, img); err != nil {
		return nil, err
	}
	return buf.Bytes(), nil
}

func drawGlyph(img *image.RGBA, glyph [7]byte, x, y, scale int, ink color.RGBA) {
	for row := 0; row < 7; row++ {
		bits := glyph[row]
		for col := 0; col < 5; col++ {
			if bits&(1<<uint(4-col)) == 0 {
				continue
			}
			for py := 0; py < scale; py++ {
				for px := 0; px < scale; px++ {
					img.SetRGBA(x+col*scale+px, y+row*scale+py, ink)
				}
			}
		}
	}
}
