package knowledge

import (
	"context"
	"encoding/json"
	"net/http"
	"strconv"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

type answerBodyV2 struct {
	CardID            string   `json:"card_id"`
	Action            string   `json:"action"`
	OptionID          string   `json:"option_id"`
	SelectedOptionIDs []string `json:"selected_option_ids"`
}

func decodeAnswerBody(raw []byte) (answerBodyV2, *Error) {
	var probe map[string]json.RawMessage
	if err := json.Unmarshal(raw, &probe); err != nil {
		return answerBodyV2{}, codeErr("VALIDATION_MISSING_FIELD")
	}
	if _, ok := probe["selected_option_ids"]; ok {
		return answerBodyV2{}, codeErr("VALIDATION_ERROR")
	}
	var body answerBodyV2
	if decErr := decodeObject(raw, &body); decErr != nil {
		return answerBodyV2{}, decErr
	}
	if body.CardID == "" || body.Action == "" {
		return answerBodyV2{}, codeErr("VALIDATION_MISSING_FIELD")
	}
	return body, nil
}

func (s *Service) submitPracticeAnswerV2(ctx context.Context, accessToken, idemKey, sessionID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("IDEMPOTENCY_KEY_REQUIRED")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	body, bodyErr := decodeAnswerBody(raw)
	if bodyErr != nil {
		return Result{Err: bodyErr}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if replay, ok := s.replayPractice(ctx, account.UserID, opPracticeAnswer, idemKey, hash); ok {
		return replay
	}
	session, ownErr := s.ownedSession(ctx, account, sessionID)
	if ownErr != nil {
		return Result{Err: ownErr}
	}
	session.ensureRuntime()
	if session.Status == "completed" {
		return Result{Err: codeErr("PRACTICE_SESSION_NOT_ACTIVE")}
	}
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, account.UserID, day, account)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	session.Focus = wallet.Focus
	session.FocusCap = wallet.FocusCap
	session.BlueHearts = wallet.BlueHearts
	session.HintInventory = wallet.HintInventory

	if session.Status == "focus_exhausted" {
		s.regenFocus(wallet, day)
		session.Focus = wallet.Focus
		// 事后获得的蓝心不能接续当前耗尽场次；须等专注自然回满（或仍有黄心护盾）。
		if wallet.Focus > 0 || session.YellowHearts > 0 {
			session.Status = "in_progress"
			if wallet.Focus > 0 {
				// 专注回满后进入新周期，后续耗尽时再按当时持有的蓝心判定接续资格。
				session.BlueContinuation = false
			}
		} else {
			return Result{Err: codeErr("PRACTICE_FOCUS_COOLDOWN")}
		}
	}

	s.touchElapsed(session)
	current, ok := session.currentCard()
	if !ok || current.ID != body.CardID {
		return Result{Err: codeErr("PRACTICE_CARD_NOT_CURRENT")}
	}
	rt := session.runtime(current.ID)

	var result Result
	switch body.Action {
	case "next", "submit":
		return Result{Err: codeErr("PRACTICE_ACTION_MISMATCH")}
	case "judge":
		result = s.handleJudge(ctx, account, session, wallet, current, rt, body, day)
	case "reveal":
		result = s.handleReveal(ctx, account, session, wallet, current, rt, body, day)
	case "advance":
		result = s.handleAdvance(ctx, account, session, wallet, current, rt, body, day)
	default:
		return Result{Err: codeErr("PRACTICE_ACTION_MISMATCH")}
	}
	if result.Err != nil {
		return result
	}
	return s.rememberPractice(ctx, account.UserID, opPracticeAnswer, idemKey, hash, result)
}

func (s *Service) handleJudge(ctx context.Context, account identity.AccountSnapshot, session *practiceSession, wallet *economyWallet, card practiceCard, rt *cardRuntime, body answerBodyV2, day string) Result {
	if rt.Stay && (card.Type != "multiple_choice" || rt.Revealed) {
		// 多选错选后的本次停留里，再点其他选项仍要回该项对错，且不重复扣心。
		// 单选、判断、以及已经 reveal 的题，停留中不能再 judge。
		return Result{Err: codeErr("PRACTICE_ACTION_MISMATCH")}
	}
	if rt.Passed {
		return Result{Err: codeErr("PRACTICE_CARD_NOT_CURRENT")}
	}
	if body.OptionID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	known := false
	for _, opt := range card.Options {
		if opt.ID == body.OptionID {
			known = true
			break
		}
	}
	if !known {
		return Result{Err: codeErr("PRACTICE_OPTION_INVALID")}
	}
	for _, id := range rt.Selected {
		if id == body.OptionID {
			return Result{Err: codeErr("PRACTICE_ACTION_MISMATCH")}
		}
	}

	correctOption := optionIsCorrect(card, body.OptionID)
	verdict := practiceVerdict{OptionID: body.OptionID, Selected: true, IsCorrect: correctOption}
	rt.Verdicts = append(rt.Verdicts, verdict)
	rt.Selected = append(rt.Selected, body.OptionID)

	xpDelta, coinsDelta := 0, 0
	requeued := false
	cardComplete := false
	stay := false
	autoAdvance := false
	correctEvent := false
	comboHit3 := false
	yellowDrop := false
	ledgerSummaries := []map[string]any{}
	exhaustedCooldown := false

	if card.Type == "multiple_choice" {
		if !correctOption {
			stay = true
			rt.Stay = true
			rt.EverWrong = true
			if !rt.WrongSettled {
				rt.WrongSettled = true
				rt.Requeued = true
				requeued = true
				session.Combo = 0
				if heartErr := s.consumeHeart(ctx, session, wallet, card.ID); heartErr != nil {
					if heartErr.Code != "PRACTICE_FOCUS_COOLDOWN" {
						return Result{Err: heartErr}
					}
					// 契约 §7.2：蓝心用尽后的本应扣专注答错返回 403；但该次答错结算与 focus_exhausted 须落库。
					exhaustedCooldown = true
				}
			}
		} else {
			selectedCorrect := 0
			for _, id := range rt.Selected {
				if optionIsCorrect(card, id) {
					selectedCorrect++
				}
			}
			if selectedCorrect >= len(card.CorrectIDs) && !rt.WrongSettled {
				cardComplete = true
				correctEvent = true
			} else if rt.WrongSettled || rt.Stay {
				stay = true
			}
		}
	} else {
		cardComplete = true
		if correctOption {
			correctEvent = true
		} else {
			stay = true
			rt.Stay = true
			rt.EverWrong = true
			rt.WrongSettled = true
			rt.Requeued = true
			requeued = true
			session.Combo = 0
			if heartErr := s.consumeHeart(ctx, session, wallet, card.ID); heartErr != nil {
				if heartErr.Code != "PRACTICE_FOCUS_COOLDOWN" {
					return Result{Err: heartErr}
				}
				// 契约 §7.2：蓝心用尽后的本应扣专注答错返回 403；但该次答错结算与 focus_exhausted 须落库。
				exhaustedCooldown = true
			}
		}
	}

	if correctEvent {
		isRetry := rt.EverWrong || rt.Revealed
		// 变更条 v0.1.2：无辅助才计入连对。用了提示就断，不把这一题算进阶梯。
		if rt.HintUsed > 0 {
			session.Combo = 0
		} else {
			session.Combo++
			if session.Combo > session.MaxCombo {
				session.MaxCombo = session.Combo
			}
			if session.Combo == 3 {
				comboHit3 = true
			}
		}
		xp := xpFirstCorrectDefault
		source := "quiz.first_correct_xp"
		if isRetry {
			xp = xpRetryCorrectDefault
			source = "quiz.retry_correct_xp"
		}
		if rt.HintUsed == 0 {
			xp = comboMultiplied(xp, session.Combo)
		}
		xpDelta = xp
		session.XPEarned += xp
		if err := s.applyLedger(ctx, wallet, ledgerEntry{
			UserID: wallet.UserID, Asset: "xp", Delta: xp, Source: source,
			DedupeKey: session.ID + ":" + card.ID + ":xp", RefType: "practice_card", RefID: card.ID,
		}); err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		ledgerSummaries = append(ledgerSummaries, map[string]any{"source": source, "asset": "xp", "delta": xp})
		if !isRetry {
			coinsDelta = coinsFirstCorrectDefault
			session.CoinsEarned += coinsDelta
			if err := s.applyLedger(ctx, wallet, ledgerEntry{
				UserID: wallet.UserID, Asset: "coins", Delta: coinsDelta, Source: "quiz.first_correct_coins",
				DedupeKey: session.ID + ":" + card.ID + ":first_correct_coins", RefType: "practice_card", RefID: card.ID,
			}); err != nil {
				return Result{Err: codeErr("INTERNAL")}
			}
			ledgerSummaries = append(ledgerSummaries, map[string]any{"source": "quiz.first_correct_coins", "asset": "coins", "delta": coinsDelta})
		}
		if s.maybeDropYellow(session, wallet) {
			yellowDrop = true
			if err := s.applyLedger(ctx, wallet, ledgerEntry{
				UserID: wallet.UserID, Asset: "yellow_heart", Delta: 1, Source: "quiz.yellow_drop",
				DedupeKey: session.ID + ":" + card.ID + ":yellow_drop", RefType: "practice_card", RefID: card.ID,
			}); err != nil {
				return Result{Err: codeErr("INTERNAL")}
			}
		}
		rt.Passed = true
		rt.Stay = false
		session.ProgressNum = session.passedCount()
		session.popCurrentIf(card.ID)
		autoAdvance = true
		session.Answers = append(session.Answers, practiceAnswer{
			CardID: card.ID, Selected: append([]string(nil), rt.Selected...), Correct: true,
			CorrectIDs: append([]string(nil), card.CorrectIDs...), Verdicts: append([]practiceVerdict(nil), rt.Verdicts...),
		})
	} else if stay {
		session.Answers = append(session.Answers, practiceAnswer{
			CardID: card.ID, Selected: append([]string(nil), rt.Selected...), Correct: false,
			CorrectIDs: append([]string(nil), card.CorrectIDs...), Verdicts: append([]practiceVerdict(nil), rt.Verdicts...),
		})
	}

	checkInJustNow := false
	if wallet.FirstAnswerDay == "" {
		wallet.FirstAnswerDay = day
	}
	// 连胜按当日答对题量。达到 basic（2 题）才记连胜一天，不再把第一次答对当成打卡。
	if correctEvent && noteQuestionForStreak(wallet, day) {
		session.CheckIn = true
		checkInJustNow = true
	}

	s.syncSessionEconomy(session, wallet)
	completed := s.maybeCompleteSession(session)
	view := s.answerViewV2(account, session, wallet, card, body.Action, correctEvent, cardComplete, stay, autoAdvance, requeued, xpDelta, coinsDelta, comboHit3, yellowDrop, checkInJustNow, rt, ledgerSummaries)
	result := s.marshal(http.StatusOK, view)
	if result.Err != nil {
		return result
	}
	idem := s.practiceIdem(account.UserID, opPracticeAnswer, "", [32]byte{}, result)
	_ = idem
	if err := s.persistAnswer(ctx, session, wallet, day, result, account.UserID, body); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	_ = completed
	if exhaustedCooldown {
		// 结算已落库后再返回 403；该错误不写入幂等回放，重试会因会话已 focus_exhausted 再次得到同一错误码。
		return Result{Err: codeErr("PRACTICE_FOCUS_COOLDOWN")}
	}
	return result
}

func (s *Service) handleReveal(ctx context.Context, account identity.AccountSnapshot, session *practiceSession, wallet *economyWallet, card practiceCard, rt *cardRuntime, body answerBodyV2, day string) Result {
	if rt.Passed {
		return Result{Err: codeErr("PRACTICE_ACTION_MISMATCH")}
	}
	if rt.Revealed {
		s.syncSessionEconomy(session, wallet)
		view := s.answerViewV2(account, session, wallet, card, "reveal", false, false, true, false, rt.Requeued, 0, 0, false, false, false, rt, nil)
		result := s.marshal(http.StatusOK, view)
		return result
	}
	rt.Revealed = true
	rt.EverWrong = true
	rt.Stay = true
	rt.Requeued = true
	session.Combo = 0
	verdicts := make([]practiceVerdict, 0, len(card.Options))
	for _, opt := range card.Options {
		verdicts = append(verdicts, practiceVerdict{OptionID: opt.ID, Selected: false, IsCorrect: optionIsCorrect(card, opt.ID)})
	}
	rt.Verdicts = verdicts
	session.Answers = append(session.Answers, practiceAnswer{
		CardID: card.ID, Selected: nil, Correct: false,
		CorrectIDs: append([]string(nil), card.CorrectIDs...), Verdicts: verdicts,
	})
	s.syncSessionEconomy(session, wallet)
	view := s.answerViewV2(account, session, wallet, card, "reveal", false, false, true, false, true, 0, 0, false, false, false, rt, nil)
	result := s.marshal(http.StatusOK, view)
	if result.Err != nil {
		return result
	}
	if err := s.persistAnswer(ctx, session, wallet, day, result, account.UserID, body); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) handleAdvance(ctx context.Context, account identity.AccountSnapshot, session *practiceSession, wallet *economyWallet, card practiceCard, rt *cardRuntime, body answerBodyV2, day string) Result {
	if !rt.Stay && !rt.Revealed {
		return Result{Err: codeErr("PRACTICE_ACTION_MISMATCH")}
	}
	if rt.Passed {
		return Result{Err: codeErr("PRACTICE_ACTION_MISMATCH")}
	}
	session.requeueCurrent(card.ID)
	s.syncSessionEconomy(session, wallet)
	completed := s.maybeCompleteSession(session)
	view := s.answerViewV2(account, session, wallet, card, "advance", false, false, false, true, true, 0, 0, false, false, false, rt, nil)
	if completed {
		resultBody := s.resultViewV2(account, session, wallet)
		view["result"] = resultBody
		view["session_status"] = "completed"
	}
	result := s.marshal(http.StatusOK, view)
	if result.Err != nil {
		return result
	}
	if err := s.persistAnswer(ctx, session, wallet, day, result, account.UserID, body); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) consumeHeart(ctx context.Context, session *practiceSession, wallet *economyWallet, cardID string) *Error {
	attempt := len(session.Answers) + 1
	if session.YellowHearts > 0 {
		session.YellowHearts--
		if err := s.applyLedger(ctx, wallet, ledgerEntry{
			UserID: wallet.UserID, Asset: "yellow_heart", Delta: -1, Source: "quiz.wrong_focus",
			DedupeKey: session.ID + ":" + cardID + ":" + itoa(attempt) + ":wrong_heart",
			RefType:   "practice_card", RefID: cardID,
		}); err != nil {
			return codeErr("INTERNAL")
		}
		return nil
	}
	if wallet.Focus > 0 {
		if err := s.applyLedger(ctx, wallet, ledgerEntry{
			UserID: wallet.UserID, Asset: "focus", Delta: -1, Source: "quiz.wrong_focus",
			DedupeKey: session.ID + ":" + cardID + ":" + itoa(attempt) + ":wrong_heart",
			RefType:   "practice_card", RefID: cardID,
		}); err != nil {
			return codeErr("INTERNAL")
		}
		session.Focus = wallet.Focus
		if wallet.Focus == 0 {
			wallet.FocusUpdatedAt = s.now()
			// 专注刚变为 0：若当时已持有蓝心，只标记接续，本拍不消耗蓝心。
			return s.markBlueContinuationOrExhaust(session, wallet)
		}
		return nil
	}
	// focus 已为 0：下一次应扣专注的答错才消耗蓝心（须为本耗尽周期开始前持有的接续资格）。
	if session.BlueContinuation && wallet.BlueHearts > 0 {
		if err := s.applyLedger(ctx, wallet, ledgerEntry{
			UserID: wallet.UserID, Asset: "blue_heart", Delta: -1, Source: "quiz.blue_consume",
			DedupeKey: session.ID + ":" + cardID + ":" + itoa(attempt) + ":blue",
			RefType:   "practice_card", RefID: cardID,
		}); err != nil {
			return codeErr("INTERNAL")
		}
		session.BlueHearts = wallet.BlueHearts
		session.Status = "in_progress"
		session.Focus = 0
		if wallet.BlueHearts == 0 {
			session.BlueContinuation = false
			s.endBluePause(wallet, s.practiceDay())
		}
		return nil
	}
	session.BlueContinuation = false
	session.Status = "focus_exhausted"
	session.Focus = 0
	return codeErr("PRACTICE_FOCUS_COOLDOWN")
}

func (s *Service) markBlueContinuationOrExhaust(session *practiceSession, wallet *economyWallet) *Error {
	session.Focus = 0
	wallet.Focus = 0
	if wallet.BlueHearts > 0 {
		session.BlueContinuation = true
		wallet.BlueRegenPaused = true
		session.BlueHearts = wallet.BlueHearts
		session.Status = "in_progress"
		return nil
	}
	session.BlueContinuation = false
	wallet.BlueRegenPaused = false
	session.Status = "focus_exhausted"
	return nil
}

func (s *Service) maybeDropYellow(session *practiceSession, wallet *economyWallet) bool {
	if session.YellowDropped >= yellowHeartMaxDefault || session.YellowHearts >= yellowHeartMaxDefault {
		return false
	}
	if wallet.BlueHearts > 0 {
		return false
	}
	if session.Focus < 1 || session.Focus > 5 {
		return false
	}
	// deterministic drop using formula 1/(focus+1) approximated by focus==1 always, else every (focus+1)th correct
	if session.ProgressNum%(session.Focus+1) != 0 {
		return false
	}
	session.YellowHearts++
	session.YellowDropped++
	return true
}

func (s *Service) maybeCompleteSession(session *practiceSession) bool {
	if session.passedCount() < len(session.Cards) {
		return false
	}
	session.Status = "completed"
	session.Queue = nil
	crystal := crystalHalfCleared
	wrong := 0
	for _, card := range session.Cards {
		if session.runtime(card.ID).EverWrong {
			wrong++
		}
	}
	if wrong == 0 {
		crystal = crystalMastered
	}
	session.Crystal = crystal
	return true
}

func (s *Service) syncSessionEconomy(session *practiceSession, wallet *economyWallet) {
	session.Focus = wallet.Focus
	session.FocusCap = wallet.FocusCap
	session.BlueHearts = wallet.BlueHearts
	session.HintInventory = wallet.HintInventory
	session.ProgressNum = session.passedCount()
	session.ProgressDen = len(session.Cards)
}

func (s *Service) persistAnswer(ctx context.Context, session *practiceSession, wallet *economyWallet, day string, result Result, userID string, body answerBodyV2) error {
	_ = body
	_ = userID
	_ = result
	return s.commitEconomy(ctx, wallet, session, day, practiceDailyLimit, practiceQuota{}, nil, session.Crystal, nil)
}

func (s *Service) answerViewV2(account identity.AccountSnapshot, session *practiceSession, wallet *economyWallet, card practiceCard, action string, correct, cardComplete, stay, autoAdvance, requeued bool, xpDelta, coinsDelta int, comboHit3, yellowDrop, checkInJustNow bool, rt *cardRuntime, ledgers []map[string]any) map[string]any {
	hintLeft := hintDailyCapDefault
	if quota, qerr := s.store.PracticeQuota(context.Background(), account.UserID, s.practiceDay()); qerr == nil {
		hintLeft = hintRemaining(quota.Hint)
	}
	verdicts := make([]verdictView, 0, len(rt.Verdicts))
	for _, v := range rt.Verdicts {
		verdicts = append(verdicts, verdictView(v))
	}
	correctIDs := []string{}
	if action == "reveal" || cardComplete || rt.Revealed {
		correctIDs = append([]string(nil), card.CorrectIDs...)
	}
	nextID := ""
	if next, ok := session.currentCard(); ok {
		nextID = next.ID
	}
	out := map[string]any{
		"session_id":                   session.ID,
		"card_id":                      card.ID,
		"action":                       action,
		"correct":                      correct,
		"card_complete":                cardComplete,
		"stay_on_card":                 stay,
		"auto_advance":                 autoAdvance,
		"requeued":                     requeued,
		"option_verdicts":              verdicts,
		"correct_option_ids":           correctIDs,
		"selected_option_ids":          append([]string(nil), rt.Selected...),
		"focus_remaining":              session.Focus,
		"focus_daily_cap":              session.FocusCap,
		"focus_next_regen_at":          s.focusNextRegenAt(wallet),
		"yellow_heart_count":           session.YellowHearts,
		"blue_heart_inventory":         session.BlueHearts,
		"hint_inventory":               session.HintInventory,
		"hint_remaining_today":         hintLeft,
		"session_free_hints_remaining": session.SessionFreeHints,
		"combo":                        session.Combo,
		"max_combo":                    session.MaxCombo,
		"combo_hit_3":                  comboHit3,
		"xp_total":                     wallet.XPTotal,
		"experience":                   wallet.XPTotal,
		"experience_delta":             xpDelta,
		"coins_delta":                  coinsDelta,
		"answered_count":               session.ProgressNum,
		"total_count":                  session.ProgressDen,
		"progress_numerator":           session.ProgressNum,
		"progress_denominator":         session.ProgressDen,
		"session_status":               session.Status,
		"elapsed_ms":                   session.ElapsedMs,
		"current_card_id":              nextID,
		"wallet":                       map[string]any{"coins": wallet.Coins, "xp_total": wallet.XPTotal},
		"account":                      accountOf(account),
		"next_step":                    account.NextStep,
		"is_last":                      session.ProgressNum >= session.ProgressDen && session.Status == "completed",
		"rewards_flags": map[string]any{
			"check_in":       checkInJustNow,
			"yellow_dropped": yellowDrop,
			"combo_hit_3":    comboHit3,
		},
	}
	if checkInJustNow || comboTierHit(session.Combo) {
		out["streak_day_count"] = streakDayCountForAnswerResponse(wallet, s.practiceDay())
	}
	if ledgers != nil {
		out["ledger_entries"] = ledgers
	}
	if session.Status == "completed" {
		result := s.resultViewV2(account, session, wallet)
		out["result"] = result
	}
	return out
}

func (s *Service) resultViewV2(account identity.AccountSnapshot, session *practiceSession, wallet *economyWallet) resultViewBody {
	correct := session.passedCount()
	total := len(session.Cards)
	crystal := session.Crystal
	if crystal == "" {
		crystal = crystalHalfCleared
	}
	return resultViewBody{
		SessionID: session.ID, PackID: session.PackID, NodeID: session.NodeID,
		Correct: correct, Wrong: total - correct, Total: total, ElapsedMs: session.ElapsedMs,
		CoinsEarned: session.CoinsEarned, Experience: wallet.XPTotal, MaxCombo: session.MaxCombo,
		Crystal: crystal, CheckIn: session.CheckIn, Account: accountOf(account), NextStep: account.NextStep,
	}
}

func itoa(v int) string {
	return strconv.Itoa(v)
}

// comboTierHit is true on the answer that first reaches a ladder step.
func comboTierHit(combo int) bool {
	switch combo {
	case 3, 5, 10, 15, 20, 25, 30, 35:
		return true
	default:
		return false
	}
}

// comboMultiplied scales XP by the research ladder. Coins are not passed through here.
// 3→1.5x, 5→2x, 10→2.5x, 15→3x, 20→3.5x, 25→4x, 30→4.5x, 35+→5x. Half-up rounding.
func comboMultiplied(base, combo int) int {
	numer, denom := 1, 1
	switch {
	case combo >= 35:
		numer = 5
	case combo >= 30:
		numer, denom = 9, 2
	case combo >= 25:
		numer = 4
	case combo >= 20:
		numer, denom = 7, 2
	case combo >= 15:
		numer = 3
	case combo >= 10:
		numer, denom = 5, 2
	case combo >= 5:
		numer = 2
	case combo >= 3:
		numer, denom = 3, 2
	}
	if denom == 1 {
		return base * numer
	}
	return (base*numer + denom/2) / denom
}
