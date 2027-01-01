package pdftext

import (
	"bytes"
	"compress/zlib"
	"encoding/hex"
	"io"
	"regexp"
	"strconv"
	"strings"
	"unicode/utf16"
)

// ExtractReadableText pulls Unicode text from a PDF by inflating FlateDecode
// streams, reading each font's own ToUnicode CMap, and decoding Tj/TJ strings
// with the current font mapping. Different fonts never share one map.
func ExtractReadableText(pdf []byte) string {
	if len(pdf) < 5 || !bytes.HasPrefix(pdf, []byte("%PDF")) {
		return ""
	}
	objs := parseObjects(pdf)
	toUnicodeByObj := map[int]map[string]string{}
	for num, body := range objs {
		if bytes.Contains(body, []byte("beginbfchar")) || bytes.Contains(body, []byte("beginbfrange")) {
			if m := parseToUnicode(body); len(m) > 0 {
				toUnicodeByObj[num] = m
			}
		}
	}
	fontToUnicode := map[int]map[string]string{}
	for num, body := range objs {
		if !bytes.Contains(body, []byte("/Font")) {
			continue
		}
		if ref := findToUnicodeRef(body); ref > 0 {
			if m := toUnicodeByObj[ref]; len(m) > 0 {
				fontToUnicode[num] = m
			}
		}
	}
	var out strings.Builder
	for _, body := range objs {
		if !isPageDict(body) {
			continue
		}
		fontNames := parseFontResources(body, objs)
		nameMaps := map[string]map[string]string{}
		for name, fnum := range fontNames {
			nameMaps[name] = fontToUnicode[fnum]
		}
		var content []byte
		for _, ref := range findContentRefs(body) {
			if stream, ok := objs[ref]; ok {
				content = append(content, stream...)
				content = append(content, 10)
			}
		}
		if len(content) == 0 {
			continue
		}
		out.WriteString(decodeContentStream(content, nameMaps))
		out.WriteByte(10)
	}
	return strings.TrimSpace(collapseSpace(out.String()))
}

func isPageDict(body []byte) bool {
	if bytes.Contains(body, []byte("/Type /Pages")) || bytes.Contains(body, []byte("/Type/Pages")) {
		return false
	}
	if bytes.Contains(body, []byte("/Type /Page")) || bytes.Contains(body, []byte("/Type/Page")) {
		return true
	}
	return bytes.Contains(body, []byte("/Parent")) && bytes.Contains(body, []byte("/Contents")) &&
		bytes.Contains(body, []byte("/MediaBox"))
}

func parseObjects(pdf []byte) map[int][]byte {
	out := map[int][]byte{}
	re := regexp.MustCompile(`(\d+)\s+\d+\s+obj`)
	idxs := re.FindAllSubmatchIndex(pdf, -1)
	for i, loc := range idxs {
		num, _ := strconv.Atoi(string(pdf[loc[2]:loc[3]]))
		start := loc[1]
		end := len(pdf)
		if i+1 < len(idxs) {
			end = idxs[i+1][0]
		}
		chunk := pdf[start:end]
		if ei := bytes.Index(chunk, []byte("endobj")); ei >= 0 {
			chunk = chunk[:ei]
		}
		body := chunk
		if bytes.Contains(chunk, []byte("stream")) {
			if decoded := decodeStream(chunk); decoded != nil {
				body = decoded
			}
		}
		out[num] = body
	}
	return out
}

func decodeStream(obj []byte) []byte {
	si := bytes.Index(obj, []byte("stream"))
	if si < 0 {
		return nil
	}
	rest := obj[si+6:]
	if len(rest) > 0 && rest[0] == 13 {
		rest = rest[1:]
	}
	if len(rest) > 0 && rest[0] == 10 {
		rest = rest[1:]
	}
	ei := bytes.LastIndex(rest, []byte("endstream"))
	if ei < 0 {
		return nil
	}
	data := rest[:ei]
	if len(data) > 0 && data[len(data)-1] == 10 {
		data = data[:len(data)-1]
	}
	if len(data) > 0 && data[len(data)-1] == 13 {
		data = data[:len(data)-1]
	}
	dict := obj[:si]
	if !bytes.Contains(dict, []byte("/FlateDecode")) && !bytes.Contains(dict, []byte("/Fl")) {
		return append([]byte(nil), data...)
	}
	r, err := zlib.NewReader(bytes.NewReader(data))
	if err != nil {
		return nil
	}
	defer r.Close()
	out, err := io.ReadAll(r)
	if err != nil {
		return nil
	}
	return out
}

func findToUnicodeRef(fontDict []byte) int {
	re := regexp.MustCompile(`/ToUnicode\s+(\d+)\s+\d+\s+R`)
	m := re.FindSubmatch(fontDict)
	if m == nil {
		return 0
	}
	n, _ := strconv.Atoi(string(m[1]))
	return n
}

func parseFontResources(pageDict []byte, objs map[int][]byte) map[string]int {
	out := map[string]int{}
	reBlock := regexp.MustCompile(`/Font\s*<<([^>]*)>>`)
	if m := reBlock.FindSubmatch(pageDict); m != nil {
		re := regexp.MustCompile(`/([A-Za-z0-9]+)\s+(\d+)\s+\d+\s+R`)
		for _, mm := range re.FindAllSubmatch(m[1], -1) {
			n, _ := strconv.Atoi(string(mm[2]))
			out[string(mm[1])] = n
		}
		return out
	}
	reRef := regexp.MustCompile(`/Font\s+(\d+)\s+\d+\s+R`)
	if m := reRef.FindSubmatch(pageDict); m != nil {
		n, _ := strconv.Atoi(string(m[1]))
		if body, ok := objs[n]; ok {
			re := regexp.MustCompile(`/([A-Za-z0-9]+)\s+(\d+)\s+\d+\s+R`)
			for _, mm := range re.FindAllSubmatch(body, -1) {
				fn, _ := strconv.Atoi(string(mm[2]))
				out[string(mm[1])] = fn
			}
		}
	}
	reRes := regexp.MustCompile(`/Resources\s+(\d+)\s+\d+\s+R`)
	if len(out) == 0 {
		if m := reRes.FindSubmatch(pageDict); m != nil {
			n, _ := strconv.Atoi(string(m[1]))
			res := objs[n]
			if mm := reBlock.FindSubmatch(res); mm != nil {
				re := regexp.MustCompile(`/([A-Za-z0-9]+)\s+(\d+)\s+\d+\s+R`)
				for _, x := range re.FindAllSubmatch(mm[1], -1) {
					fn, _ := strconv.Atoi(string(x[2]))
					out[string(x[1])] = fn
				}
			} else if m2 := reRef.FindSubmatch(res); m2 != nil {
				n2, _ := strconv.Atoi(string(m2[1]))
				body := objs[n2]
				re := regexp.MustCompile(`/([A-Za-z0-9]+)\s+(\d+)\s+\d+\s+R`)
				for _, x := range re.FindAllSubmatch(body, -1) {
					fn, _ := strconv.Atoi(string(x[2]))
					out[string(x[1])] = fn
				}
			}
		}
	}
	return out
}

func findContentRefs(pageDict []byte) []int {
	var refs []int
	reArr := regexp.MustCompile(`/Contents\s*\[([^\]]*)\]`)
	if m := reArr.FindSubmatch(pageDict); m != nil {
		re := regexp.MustCompile(`(\d+)\s+\d+\s+R`)
		for _, mm := range re.FindAllSubmatch(m[1], -1) {
			n, _ := strconv.Atoi(string(mm[1]))
			refs = append(refs, n)
		}
		return refs
	}
	reOne := regexp.MustCompile(`/Contents\s+(\d+)\s+\d+\s+R`)
	if m := reOne.FindSubmatch(pageDict); m != nil {
		n, _ := strconv.Atoi(string(m[1]))
		refs = append(refs, n)
	}
	return refs
}
func parseToUnicode(cmap []byte) map[string]string {
	out := map[string]string{}
	reChar := regexp.MustCompile(`(?s)beginbfchar(.*?)endbfchar`)
	reRange := regexp.MustCompile(`(?s)beginbfrange(.*?)endbfrange`)
	rePair := regexp.MustCompile(`<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>`)
	reRange3 := regexp.MustCompile(`<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>`)
	reRangeA := regexp.MustCompile(`<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>\s*\[([^\]]*)\]`)
	reDest := regexp.MustCompile(`<([0-9A-Fa-f]+)>`)
	for _, block := range reChar.FindAllSubmatch(cmap, -1) {
		for _, pair := range rePair.FindAllSubmatch(block[1], -1) {
			out[strings.ToUpper(string(pair[1]))] = hexToString(string(pair[2]))
		}
	}
	for _, block := range reRange.FindAllSubmatch(cmap, -1) {
		body := block[1]
		for _, m := range reRangeA.FindAllSubmatch(body, -1) {
			start := hexToInt(string(m[1]))
			end := hexToInt(string(m[2]))
			dests := reDest.FindAllSubmatch(m[3], -1)
			for i := 0; start+i <= end && i < len(dests); i++ {
				code := fmtHex(start+i, len(m[1]))
				out[code] = hexToString(string(dests[i][1]))
			}
		}
		stripped := reRangeA.ReplaceAll(body, nil)
		for _, m := range reRange3.FindAllSubmatch(stripped, -1) {
			start := hexToInt(string(m[1]))
			end := hexToInt(string(m[2]))
			dest := hexToInt(string(m[3]))
			width := len(m[1])
			dwidth := len(m[3])
			for i := 0; start+i <= end; i++ {
				code := fmtHex(start+i, width)
				out[code] = hexToString(fmtHex(dest+i, dwidth))
			}
		}
	}
	return out
}

func fmtHex(n, width int) string {
	s := strings.ToUpper(strconv.FormatInt(int64(n), 16))
	for len(s) < width {
		s = "0" + s
	}
	if len(s) > width && width > 0 {
		s = s[len(s)-width:]
	}
	return s
}

func hexToInt(s string) int {
	n, _ := strconv.ParseInt(s, 16, 64)
	return int(n)
}

func hexToString(h string) string {
	b, err := hex.DecodeString(h)
	if err != nil || len(b) == 0 {
		return ""
	}
	if len(b)%2 == 1 {
		b = append([]byte{0}, b...)
	}
	u := make([]uint16, 0, len(b)/2)
	for i := 0; i+1 < len(b); i += 2 {
		u = append(u, uint16(b[i])<<8|uint16(b[i+1]))
	}
	return string(utf16.Decode(u))
}

func decodeContentStream(content []byte, fonts map[string]map[string]string) string {
	var out strings.Builder
	var current map[string]string
	codeWidth := 2
	tokens := tokenizePDF(content)
	for i := 0; i < len(tokens); i++ {
		tok := tokens[i]
		if tok == "Tf" && i >= 2 {
			name := tokens[i-2]
			if strings.HasPrefix(name, "/") {
				name = name[1:]
			}
			current = fonts[name]
			codeWidth = 2
			if current != nil {
				for k := range current {
					codeWidth = len(k) / 2
					if codeWidth < 1 {
						codeWidth = 1
					}
					break
				}
			}
			continue
		}
		if tok == "Tj" && i >= 1 {
			out.WriteString(decodePDFString(tokens[i-1], current, codeWidth))
			continue
		}
		if tok == "TJ" && i >= 1 {
			out.WriteString(decodeTJArray(tokens[i-1], current, codeWidth))
			continue
		}
		if tok == "'" && i >= 1 {
			out.WriteByte(10)
			out.WriteString(decodePDFString(tokens[i-1], current, codeWidth))
			continue
		}
	}
	return out.String()
}
func tokenizePDF(content []byte) []string {
	var toks []string
	i := 0
	for i < len(content) {
		c := content[i]
		if c == ' ' || c == 9 || c == 13 || c == 10 { i++; continue }
		if c == '(' {
			j := i + 1; depth := 1
			for j < len(content) && depth > 0 {
				if content[j] == 92 { j += 2; continue }
				if content[j] == '(' { depth++ } else if content[j] == ')' { depth-- }
				j++
			}
			toks = append(toks, string(content[i:j])); i = j; continue
		}
		if c == '<' {
			if i+1 < len(content) && content[i+1] == '<' {
				j := i + 2
				for j+1 < len(content) && !(content[j] == '>' && content[j+1] == '>') { j++ }
				j += 2; toks = append(toks, string(content[i:j])); i = j; continue
			}
			j := i + 1
			for j < len(content) && content[j] != '>' { j++ }
			if j < len(content) { j++ }
			toks = append(toks, string(content[i:j])); i = j; continue
		}
		if c == '[' {
			j := i + 1; depth := 1
			for j < len(content) && depth > 0 {
				if content[j] == '(' {
					j++
					for j < len(content) {
						if content[j] == 92 { j += 2; continue }
						if content[j] == ')' { j++; break }
						j++
					}
					continue
				}
				if content[j] == '[' { depth++ } else if content[j] == ']' { depth-- }
				j++
			}
			toks = append(toks, string(content[i:j])); i = j; continue
		}
		if c == '/' {
			j := i + 1
			for j < len(content) {
				cj := content[j]
				if cj == ' ' || cj == 9 || cj == 13 || cj == 10 || cj == '(' || cj == ')' || cj == '<' || cj == '>' || cj == '[' || cj == ']' || cj == '/' { break }
				j++
			}
			toks = append(toks, string(content[i:j])); i = j; continue
		}
		j := i
		for j < len(content) {
			cj := content[j]
			if cj == ' ' || cj == 9 || cj == 13 || cj == 10 || cj == '(' || cj == ')' || cj == '<' || cj == '>' || cj == '[' || cj == ']' || cj == '/' { break }
			j++
		}
		if j > i { toks = append(toks, string(content[i:j])); i = j; continue }
		i++
	}
	return toks
}
func decodeTJArray(arr string, mapping map[string]string, codeWidth int) string {
	if len(arr) < 2 || arr[0] != '[' { return "" }
	inner := arr[1:]
	if strings.HasSuffix(inner, "]") { inner = inner[:len(inner)-1] }
	var out strings.Builder
	i := 0
	b := []byte(inner)
	for i < len(b) {
		if b[i] == ' ' || b[i] == 9 || b[i] == 10 || b[i] == 13 { i++; continue }
		if b[i] == '(' {
			j := i; depth := 0
			for j < len(b) {
				if b[j] == 92 { j += 2; continue }
				if b[j] == '(' { depth++ }
				if b[j] == ')' { depth--; j++;
					if depth == 0 { break }
					continue
				}
				j++
			}
			out.WriteString(decodePDFString(string(b[i:j]), mapping, codeWidth))
			i = j; continue
		}
		if b[i] == '<' {
			j := i + 1
			for j < len(b) && b[j] != '>' { j++ }
			if j < len(b) { j++ }
			out.WriteString(decodePDFString(string(b[i:j]), mapping, codeWidth))
			i = j; continue
		}
		j := i
		if b[j] == '+' || b[j] == '-' { j++ }
		for j < len(b) && ((b[j] >= '0' && b[j] <= '9') || b[j] == '.') { j++ }
		if j > i { i = j; continue }
		i++
	}
	return out.String()
}

func decodePDFString(tok string, mapping map[string]string, codeWidth int) string {
	if len(tok) >= 2 && tok[0] == '<' && tok[len(tok)-1] == '>' {
		h := strings.ToUpper(tok[1:len(tok)-1])
		if mapping == nil { return "" }
		var out strings.Builder
		for i := 0; i+codeWidth*2 <= len(h); i += codeWidth * 2 {
			code := h[i : i+codeWidth*2]
			if u, ok := mapping[code]; ok { out.WriteString(u) }
		}
		return out.String()
	}
	if len(tok) >= 2 && tok[0] == '(' && tok[len(tok)-1] == ')' {
		raw := unescapePDFString(tok[1:len(tok)-1])
		if mapping == nil {
			if isMostlyPrintable(raw) { return raw }
			return ""
		}
		var out strings.Builder
		for i := 0; i+codeWidth <= len(raw); i += codeWidth {
			code := strings.ToUpper(hex.EncodeToString([]byte(raw[i:i+codeWidth])))
			if u, ok := mapping[code]; ok { out.WriteString(u) }
		}
		return out.String()
	}
	return ""
}

func unescapePDFString(s string) string {
	var b strings.Builder
	for i := 0; i < len(s); i++ {
		if s[i] != 92 { b.WriteByte(s[i]); continue }
		if i+1 >= len(s) { break }
		switch s[i+1] {
		case 'n': b.WriteByte(10); i++
		case 'r': b.WriteByte(13); i++
		case 't': b.WriteByte(9); i++
		case 'b': b.WriteByte(8); i++
		case 'f': b.WriteByte(12); i++
		case 92, '(', ')': b.WriteByte(s[i+1]); i++
		case '0', '1', '2', '3', '4', '5', '6', '7':
			j := i + 1
			for k := 0; k < 3 && j < len(s) && s[j] >= '0' && s[j] <= '7'; k++ { j++ }
			n, _ := strconv.ParseInt(s[i+1:j], 8, 0)
			b.WriteByte(byte(n)); i = j - 1
		default: b.WriteByte(s[i+1]); i++
		}
	}
	return b.String()
}

func isMostlyPrintable(s string) bool {
	if s == "" { return false }
	ok := 0
	for i := 0; i < len(s); i++ {
		c := s[i]
		if c == 10 || c == 13 || c == 9 || (c >= 32 && c < 127) { ok++ }
	}
	return ok*100/len(s) >= 80
}

func collapseSpace(s string) string {
	re := regexp.MustCompile(`[ \t\x{00a0}]+`)
	s = re.ReplaceAllString(s, " ")
	re2 := regexp.MustCompile(`\n{3,}`)
	return strings.TrimSpace(re2.ReplaceAllString(s, "\n\n"))
}
