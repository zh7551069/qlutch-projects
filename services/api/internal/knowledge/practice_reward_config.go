package knowledge

import (
	"os"
	"strconv"
	"strings"
	"sync"
)

// PracticeRewardConfig holds quiz reward numbers that must stay configurable
// (research values are current defaults, not hard product promises).
type PracticeRewardConfig struct {
	XPFirstCorrect    int
	XPRetryCorrect    int
	CoinsFirstCorrect int
	YellowHeartMax    int
	// EggQuestionsAfterFirst is the daily answered-question threshold for
	// catch-of-the-day after the account's first egg (admin/env configurable).
	EggQuestionsAfterFirst int
	// ComboLadder is ascending breakpoints: Combo -> XP multiplier as numer/denom.
	ComboLadder []ComboTier
}

// ComboTier is one unaided combo XP multiplier step.
type ComboTier struct {
	Combo  int
	Numer  int
	Denom  int
	Label  string
}

func defaultPracticeRewardConfig() PracticeRewardConfig {
	return PracticeRewardConfig{
		XPFirstCorrect:         10,
		XPRetryCorrect:         10,
		CoinsFirstCorrect:      1,
		YellowHeartMax:         3,
		EggQuestionsAfterFirst: 5,
		ComboLadder: []ComboTier{
			{Combo: 3, Numer: 3, Denom: 2, Label: "1.5x"},
			{Combo: 5, Numer: 2, Denom: 1, Label: "2x"},
			{Combo: 10, Numer: 5, Denom: 2, Label: "2.5x"},
			{Combo: 15, Numer: 3, Denom: 1, Label: "3x"},
			{Combo: 20, Numer: 7, Denom: 2, Label: "3.5x"},
			{Combo: 25, Numer: 4, Denom: 1, Label: "4x"},
			{Combo: 30, Numer: 9, Denom: 2, Label: "4.5x"},
			{Combo: 35, Numer: 5, Denom: 1, Label: "5x"},
		},
	}
}

var (
	rewardCfgMu sync.RWMutex
	rewardCfg   = defaultPracticeRewardConfig()
)

func practiceRewardConfig() PracticeRewardConfig {
	rewardCfgMu.RLock()
	defer rewardCfgMu.RUnlock()
	return rewardCfg
}

// SetPracticeRewardConfig replaces the in-process reward config (tests / admin).
func SetPracticeRewardConfig(cfg PracticeRewardConfig) {
	if cfg.XPFirstCorrect <= 0 {
		cfg.XPFirstCorrect = 10
	}
	if cfg.XPRetryCorrect <= 0 {
		cfg.XPRetryCorrect = 10
	}
	if cfg.CoinsFirstCorrect <= 0 {
		cfg.CoinsFirstCorrect = 1
	}
	if cfg.YellowHeartMax <= 0 {
		cfg.YellowHeartMax = 3
	}
	if cfg.EggQuestionsAfterFirst <= 0 {
		cfg.EggQuestionsAfterFirst = 5
	}
	if len(cfg.ComboLadder) == 0 {
		cfg.ComboLadder = defaultPracticeRewardConfig().ComboLadder
	}
	rewardCfgMu.Lock()
	rewardCfg = cfg
	rewardCfgMu.Unlock()
}

// LoadPracticeRewardConfigFromEnv overlays env overrides onto defaults.
// QLUTCH_PRACTICE_EGG_QUESTIONS controls the post-first-egg daily threshold (后管/运维可改).
func LoadPracticeRewardConfigFromEnv() {
	cfg := defaultPracticeRewardConfig()
	if v := envInt("QLUTCH_PRACTICE_XP_FIRST", 0); v > 0 {
		cfg.XPFirstCorrect = v
	}
	if v := envInt("QLUTCH_PRACTICE_XP_RETRY", 0); v > 0 {
		cfg.XPRetryCorrect = v
	}
	if v := envInt("QLUTCH_PRACTICE_COINS_FIRST", 0); v > 0 {
		cfg.CoinsFirstCorrect = v
	}
	if v := envInt("QLUTCH_PRACTICE_YELLOW_MAX", 0); v > 0 {
		cfg.YellowHeartMax = v
	}
	if v := envInt("QLUTCH_PRACTICE_EGG_QUESTIONS", 0); v > 0 {
		cfg.EggQuestionsAfterFirst = v
	}
	SetPracticeRewardConfig(cfg)
}

func envInt(key string, fallback int) int {
	raw := strings.TrimSpace(os.Getenv(key))
	if raw == "" {
		return fallback
	}
	n, err := strconv.Atoi(raw)
	if err != nil {
		return fallback
	}
	return n
}

func comboTierHit(combo int) bool {
	for _, t := range practiceRewardConfig().ComboLadder {
		if t.Combo == combo {
			return true
		}
	}
	return false
}

func comboMultiplierLabel(combo int) string {
	cfg := practiceRewardConfig()
	var label string
	for _, t := range cfg.ComboLadder {
		if combo >= t.Combo {
			label = t.Label
		}
	}
	return label
}

// comboMultiplied scales XP by the configured ladder. Coins are never passed through here.
func comboMultiplied(base, combo int) int {
	cfg := practiceRewardConfig()
	numer, denom := 1, 1
	for _, t := range cfg.ComboLadder {
		if combo >= t.Combo {
			numer, denom = t.Numer, t.Denom
		}
	}
	if denom <= 1 {
		return base * numer
	}
	return (base*numer + denom/2) / denom
}
