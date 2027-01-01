package pdftext

import (
	"os"
	"strings"
	"testing"
)

func TestExtractReadableTextSample(t *testing.T) {
	const sample = "/Users/zenghui/Desktop/初稿.pdf"
	b, err := os.ReadFile(sample)
	if err != nil {
		t.Skip("sample PDF not available:", err)
	}
	text := ExtractReadableText(b)
	if !strings.Contains(text, "让 AI") && !strings.Contains(text, "企业") {
		t.Fatalf("missing expected chinese, chars=%d sample=%q", len([]rune(text)), first(text, 200))
	}
	t.Logf("chars=%d head=%q", len([]rune(text)), first(text, 120))
}

func TestExtractReadableTextRejectsNonPDF(t *testing.T) {
	if got := ExtractReadableText([]byte("not a pdf")); got != "" {
		t.Fatalf("expected empty, got %q", got)
	}
	if got := ExtractReadableText(nil); got != "" {
		t.Fatalf("expected empty for nil, got %q", got)
	}
}

func first(s string, n int) string {
	rs := []rune(s)
	if len(rs) > n {
		return string(rs[:n])
	}
	return s
}
