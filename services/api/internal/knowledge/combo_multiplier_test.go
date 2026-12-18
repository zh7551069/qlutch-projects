package knowledge

import "testing"

func TestComboMultiplied(t *testing.T) {
	cases := []struct {
		base, combo, want int
	}{
		{10, 1, 10}, {10, 2, 10}, {10, 3, 15}, {10, 4, 15},
		{10, 5, 20}, {10, 10, 25}, {10, 15, 30}, {10, 20, 35},
		{10, 25, 40}, {10, 30, 45}, {10, 35, 50}, {10, 40, 50},
		{1, 3, 2}, {1, 10, 3}, {1, 20, 4}, {1, 30, 5},
		{0, 3, 0}, {0, 35, 0},
	}
	for _, c := range cases {
		if got := comboMultiplied(c.base, c.combo); got != c.want {
			t.Errorf("comboMultiplied(%d, %d) = %d, want %d", c.base, c.combo, got, c.want)
		}
	}
}
