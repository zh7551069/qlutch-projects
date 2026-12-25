package knowledge

import (
	"context"
	"encoding/json"
	"net/http"
	"regexp"
	"strings"
	"time"
)

var practiceDayPattern = regexp.MustCompile(`^[0-9]{4}-[0-9]{2}-[0-9]{2}$`)

// recordStreakDayTextShownDay keeps the later UTC practice day.
// A late confirmation for an earlier appearance day does not move the stored day backward.
func recordStreakDayTextShownDay(stored, incoming string) string {
	if stored > incoming {
		return stored
	}
	return incoming
}

func streakDayTextShown(wallet *economyWallet, day string) bool {
	if wallet == nil || day == "" {
		return false
	}
	return wallet.StreakDayTextShownDay == day
}

// ConfirmRewardDayTextShown records that a chick/whale day-count card actually appeared
// on practiceDay. The day comes from the client (appearance day), not the arrival-time practice day.
func (s *Service) ConfirmRewardDayTextShown(ctx context.Context, accessToken string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	var body struct {
		PracticeDay string `json:"practice_day"`
	}
	if err := json.Unmarshal(raw, &body); err != nil {
		return Result{Err: codeErr("INVALID_ARGUMENT")}
	}
	day := strings.TrimSpace(body.PracticeDay)
	if !practiceDayPattern.MatchString(day) {
		return Result{Err: codeErr("INVALID_ARGUMENT")}
	}
	if _, err := time.ParseInLocation("2006-01-02", day, time.UTC); err != nil {
		return Result{Err: codeErr("INVALID_ARGUMENT")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	today := s.practiceDay()
	wallet, err := s.loadWallet(ctx, account.UserID, today, account)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	// Reject a future day so a skewed client cannot mark tomorrow early.
	if day > today {
		return Result{Err: codeErr("INVALID_ARGUMENT")}
	}
	if wallet.StreakDayTextShownDay == day {
		return s.marshal(http.StatusOK, map[string]any{
			"ok":                    true,
			"practice_day":          day,
			"streak_day_text_shown": true,
		})
	}
	// A delayed confirmation for an earlier appearance day must not move a newer
	// stored day backward. Still succeed so the client can clear its pending copy.
	next := recordStreakDayTextShownDay(wallet.StreakDayTextShownDay, day)
	if next == wallet.StreakDayTextShownDay && wallet.StreakDayTextShownDay != day {
		return s.marshal(http.StatusOK, map[string]any{
			"ok":                    true,
			"practice_day":          day,
			"streak_day_text_shown": streakDayTextShown(wallet, day),
		})
	}
	wallet.StreakDayTextShownDay = next
	if err := s.store.SaveEconomyWallet(ctx, *wallet); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{
		"ok":                    true,
		"practice_day":          day,
		"streak_day_text_shown": true,
	})
}
