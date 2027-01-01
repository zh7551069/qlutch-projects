package pdftext

import (
	"os"
	"strings"
	"testing"
)

func TestExtractReadableTextSample(t *testing.T) {
	b, err := os.ReadFile("/Users/zenghui/Desktop/初稿.pdf")
	if err != nil {
		t.Fatal(err)
	}
	text := ExtractReadableText(b)
	if !strings.Contains(text, "让 AI") && !strings.Contains(text, "企业") {
		t.Fatalf("missing expected chinese, chars=%d sample=%q", len([]rune(text)), first(text, 200))
	}
	t.Logf("chars=%d head=%q", len([]rune(text)), first(text, 120))
}

func first(s string, n int) string {
	rs := []rune(s)
	if len(rs) > n {
		return string(rs[:n])
	}
	return s
}
