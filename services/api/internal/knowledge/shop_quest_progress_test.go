package knowledge

import "testing"

func TestExtraDailyQuestTitlesFollowReferenceCards(t *testing.T) {
	want := map[string]string{
		"share_deck":  "Share decks with 3 people",
		"quiz_10":     "Answer 10 questions",
		"study_today": "Get a 10-day streak",
	}
	for _, def := range defaultShopQuests() {
		if title, ok := want[def.ID]; ok && def.Title != title {
			t.Fatalf("%s title = %q, want %q", def.ID, def.Title, title)
		}
	}
}

func TestStudyTodayProgressUsesStreakDays(t *testing.T) {
	def := shopQuestDef{ID: "study_today", Target: 10}
	day := "2026-12-27"
	studiedToday := &economyWallet{
		CheckInStreakCount: 5,
		DailyStreak:        map[string]streakDayRecord{day: {Kind: streakKindStreak}},
	}
	if got := shopQuestProgress(studiedToday, def, day); got != 5 {
		t.Fatalf("studied today with streak 5: progress = %d, want 5", got)
	}
	notToday := &economyWallet{CheckInStreakCount: 5}
	if got := shopQuestProgress(notToday, def, day); got != 5 {
		t.Fatalf("streak 5 without today's record: progress = %d, want 5", got)
	}
	done := &economyWallet{CheckInStreakCount: 12}
	quests := (&Service{}).shopQuests(done, shopConfig{Quests: []shopQuestDef{def}}, day)
	if quests[0]["progress"] != 10 || quests[0]["status"] != "claimable" {
		t.Fatalf("streak 12: %+v", quests[0])
	}
}
