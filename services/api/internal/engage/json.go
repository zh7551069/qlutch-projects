package engage

import (
	"crypto/rand"
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"errors"
	"io"
	"regexp"
	"strings"
)

const (
	defaultColor = "#6C5CE7"
	maxBodyBytes = 1 << 16
	maxKeyLen    = 200
	maxFileBytes = 32 << 20
)

var colorPattern = regexp.MustCompile(`^#[0-9A-Fa-f]{6}$`)

func decodeObject(raw []byte, dest any) *Error {
	if len(raw) > maxBodyBytes {
		return codeErr("VALIDATION_MISSING_FIELD")
	}
	dec := json.NewDecoder(strings.NewReader(string(raw)))
	dec.DisallowUnknownFields()
	if err := dec.Decode(dest); err != nil {
		return codeErr("VALIDATION_MISSING_FIELD")
	}
	if err := dec.Decode(&struct{}{}); !errors.Is(err, io.EOF) {
		return codeErr("VALIDATION_MISSING_FIELD")
	}
	return nil
}

func canonicalJSON(raw []byte) ([]byte, error) {
	trimmed := strings.TrimSpace(string(raw))
	if trimmed == "" || len(raw) > maxBodyBytes {
		return nil, errors.New("body")
	}
	dec := json.NewDecoder(strings.NewReader(trimmed))
	dec.UseNumber()
	var value any
	if err := dec.Decode(&value); err != nil {
		return nil, err
	}
	if err := dec.Decode(&struct{}{}); !errors.Is(err, io.EOF) {
		return nil, err
	}
	if _, ok := value.(map[string]any); !ok {
		return nil, errors.New("object")
	}
	return json.Marshal(value)
}

func bodyHash(canon []byte) [32]byte {
	return sha256.Sum256(canon)
}

func optionalObject(raw []byte) []byte {
	if strings.TrimSpace(string(raw)) == "" {
		return []byte("{}")
	}
	return raw
}

func validKey(key string) bool {
	if key == "" || len(key) > maxKeyLen {
		return false
	}
	for _, r := range key {
		if r < 0x21 || r > 0x7e {
			return false
		}
	}
	return true
}

func validColor(value string) bool {
	return colorPattern.MatchString(value)
}

func newID(prefix string) string {
	buf := make([]byte, 16)
	if _, err := rand.Read(buf); err != nil {
		return prefix + "unknown"
	}
	return prefix + hex.EncodeToString(buf)
}

func copyTitle(title string) string {
	return "「" + title + "」副本"
}
