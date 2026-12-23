package knowledge

// Catch-of-the-day (今日蛋) appearance rules from the confirmed product prompt.
// Hatch/monster delivery beyond appearance is tracked on the wallet so a later
// round can accumulate; shop-bought eggs are out of scope.

const (
	catchEggStateNone    = ""
	catchEggStateHolding = "holding"
)

// noteAnsweredForCatch counts one answered question toward today's egg
// (correct, wrong, or reveal). Returns true when an egg should appear now.
func noteAnsweredForCatch(wallet *economyWallet, day string, sessionID string) bool {
	if wallet == nil {
		return false
	}
	// Unhatched egg blocks a new quiz egg.
	if wallet.CatchEggState == catchEggStateHolding {
		return false
	}
	// Already granted a quiz egg today.
	if wallet.CatchEggGrantedDay == day {
		return false
	}
	// Progress is per calendar day; crossing midnight resets toward-egg count.
	if wallet.CatchProgressDay != day {
		wallet.CatchProgressDay = day
		wallet.CatchQuestionsTowardEgg = 0
	}
	wallet.CatchQuestionsTowardEgg++

	need := 1
	if wallet.CatchEverGranted {
		need = practiceRewardConfig().EggQuestionsAfterFirst
	}
	if wallet.CatchQuestionsTowardEgg < need {
		return false
	}

	wallet.CatchEggState = catchEggStateHolding
	wallet.CatchEggGrantedDay = day
	wallet.CatchEverGranted = true
	wallet.CatchEggRarity = "common"
	wallet.CatchEggProgress = 0
	wallet.CatchEggNeed = 10
	wallet.CatchHatchSkipSession = sessionID
	wallet.CatchQuestionsTowardEgg = 0
	return true
}

// noteHatchProgress adds one answered question toward hatching when holding an egg.
// The session that granted the egg does not accumulate.
func noteHatchProgress(wallet *economyWallet, sessionID string) {
	if wallet == nil || wallet.CatchEggState != catchEggStateHolding {
		return
	}
	if wallet.CatchHatchSkipSession != "" && wallet.CatchHatchSkipSession == sessionID {
		return
	}
	// After leaving the grant session, clear the skip marker so later sessions count.
	if wallet.CatchHatchSkipSession != "" && wallet.CatchHatchSkipSession != sessionID {
		wallet.CatchHatchSkipSession = ""
	}
	wallet.CatchEggProgress++
}
