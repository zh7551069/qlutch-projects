package knowledge

import "crypto/rand"

// Same five solids as engage.packAccentPalette (plan: reuse palette, no engage import cycle).
var courseAccentPalette = []string{
	"#6C5CE7",
	"#FF6B4A",
	"#00BFA6",
	"#FFC93C",
	"#8B5CF6",
}

func isCourseAccent(color string) bool {
	for _, item := range courseAccentPalette {
		if item == color {
			return true
		}
	}
	return false
}

func pickCourseAccent() (string, error) {
	var buf [1]byte
	if _, err := rand.Read(buf[:]); err != nil {
		return "", err
	}
	return courseAccentPalette[int(buf[0])%len(courseAccentPalette)], nil
}
