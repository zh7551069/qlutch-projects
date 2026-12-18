package knowledge

import "testing"

func TestComboMultiplied(t *testing.T) {
	cases := []struct {
		base, combo, want int
	}{
		{10, 1, 10}, {10, 2, 15}, {10, 3, 20}, {10, 4, 10},
		{1, 1, 1}, {1, 2, 2}, {1, 3, 2}, {1, 4, 1},
		{0, 2, 0}, {0, 3, 0},
	}
	for _, c := range cases {
		if got := comboMultiplied(c.base, c.combo); got != c.want {
			t.Errorf("comboMultiplied(%d, %d) = %d, want %d", c.base, c.combo, got, c.want)
		}
	}
}
