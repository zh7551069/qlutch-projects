package knowledge

import "testing"

func TestNodeProgressPercent(t *testing.T) {
	cards := []string{"a", "b", "c", "d"}
	allCorrect := []practiceAnswer{
		ans("a", true), ans("b", true), ans("c", true), ans("d", true),
	}

	t.Run("only the latest completed session counts", func(t *testing.T) {
		open := sess("ses_b", "in_progress", ans("a", true))
		done := sess("ses_z", "completed", allCorrect...)
		count, got := nodeProgressPercent("point", crystalMastered, cards, []practiceSession{done, open})
		assertProgress(t, count, got, 4, 100)

		exhausted := sess("ses_c", "focus_exhausted", ans("a", true), ans("b", true))
		_, got = nodeProgressPercent("point", crystalHalfCleared, cards, []practiceSession{done, exhausted})
		assertProgress(t, 4, got, 4, 100)

		older := sess("ses_m", "completed", allCorrect...)
		newer := sess("ses_z", "completed", ans("a", true))
		_, got = nodeProgressPercent("point", crystalHalfCleared, cards, []practiceSession{older, newer})
		assertProgress(t, 4, got, 4, 25)
	})

	t.Run("open sessions never count: fall back to crystal", func(t *testing.T) {
		done := sess("ses_z", "completed", allCorrect...)
		redo := sess("ses_0", "in_progress", ans("a", true))
		_, got := nodeProgressPercent("point", crystalMastered, cards, []practiceSession{done, redo})
		assertProgress(t, 4, got, 4, 100)

		highOpen := sess("ses_9", "in_progress", ans("a", true), ans("b", true), ans("c", true), ans("d", true))
		_, got = nodeProgressPercent("point", crystalUnlearned, cards, []practiceSession{highOpen})
		assertProgress(t, 4, got, 4, 0)

		_, got = nodeProgressPercent("point", crystalHalfCleared, cards, []practiceSession{highOpen})
		assertProgress(t, 4, got, 4, -1)
	})

	t.Run("numerator is first-try correct, same as the result page ring", func(t *testing.T) {
		// a、d 第一次作答就答对；b 先答错再答对；c 看答案后答对。
		// 完成页环按 coins_earned ÷ total_count = 2/4 = 50%；
		// 节点环不能再算成「题卡完成占比」(3/4 = 75% 或按答对卡数 100%)。
		session := sess("ses_1", "completed",
			ans("a", true),
			ans("b", false), ans("b", true),
			ans("c", false), ans("c", true),
			ans("d", true),
		)
		_, got := nodeProgressPercent("point", crystalHalfCleared, cards, []practiceSession{session})
		assertProgress(t, 4, got, 4, 50)
	})

	t.Run("completed numerator ignores old cards misses and wrong answers", func(t *testing.T) {
		session := sess("ses_1", "completed",
			ans("a", true),
			ans("b", false),
			ans("retired", true),
		)
		_, got := nodeProgressPercent("point", crystalHalfCleared, cards, []practiceSession{session})
		assertProgress(t, 4, got, 4, 25)

		empty := sess("ses_1", "completed")
		_, got = nodeProgressPercent("point", crystalUnlearned, cards, []practiceSession{empty})
		assertProgress(t, 4, got, 4, 0)
	})

	t.Run("floor division", func(t *testing.T) {
		three := []string{"a", "b", "c"}
		one := sess("ses_1", "completed", ans("a", true))
		_, got := nodeProgressPercent("point", crystalHalfCleared, three, []practiceSession{one})
		assertProgress(t, 3, got, 3, 33)
		two := sess("ses_1", "completed", ans("a", true), ans("b", true))
		_, got = nodeProgressPercent("point", crystalHalfCleared, three, []practiceSession{two})
		assertProgress(t, 3, got, 3, 66)
		if progressFloor(5, 4) != 100 || progressFloor(1, 3) != 33 || progressFloor(0, 4) != 0 || progressFloor(2, 0) != 0 {
			t.Fatalf("floor clamp failed")
		}
	})

	t.Run("null rules and mastered without a session", func(t *testing.T) {
		_, got := nodeProgressPercent("chapter", crystalMastered, cards, nil)
		assertProgress(t, 0, got, 0, -1)
		_, got = nodeProgressPercent("catalog", crystalUnlearned, cards, nil)
		assertProgress(t, 0, got, 0, -1)

		count, got := nodeProgressPercent("point", crystalMastered, nil, nil)
		assertProgress(t, count, got, 0, -1)
		count, got = nodeProgressPercent("point", crystalMastered, []string{}, []practiceSession{sess("ses_1", "completed", allCorrect...)})
		assertProgress(t, count, got, 0, -1)

		count, got = nodeProgressPercent("point", crystalDusty, cards, nil)
		assertProgress(t, count, got, 4, -1)
		count, got = nodeProgressPercent("point", crystalHalfCleared, cards, nil)
		assertProgress(t, count, got, 4, -1)

		count, got = nodeProgressPercent("point", crystalMastered, cards, nil)
		assertProgress(t, count, got, 4, 100)
		count, got = nodeProgressPercent("point", crystalMastered, cards, []practiceSession{sess("ses_done", "completed", allCorrect...)})
		assertProgress(t, count, got, 4, 100)
		count, got = nodeProgressPercent("point", crystalUnlearned, cards, nil)
		assertProgress(t, count, got, 4, 0)
		count, got = nodeProgressPercent("point", "", cards, nil)
		assertProgress(t, count, got, 4, 0)
	})

	t.Run("does not substitute crystal weight", func(t *testing.T) {
		_, dusty := nodeProgressPercent("point", crystalDusty, cards, nil)
		_, half := nodeProgressPercent("point", crystalHalfCleared, cards, nil)
		if dusty != nil || half != nil {
			t.Fatalf("crystal weight leaked dusty=%v half=%v", dusty, half)
		}
		session := sess("ses_1", "completed", ans("a", true), ans("b", true))
		_, got := nodeProgressPercent("point", crystalDusty, cards, []practiceSession{session})
		assertProgress(t, 4, got, 4, 50)
	})
}

func sess(id, status string, answers ...practiceAnswer) practiceSession {
	return practiceSession{ID: id, Status: status, Answers: answers}
}

func ans(id string, correct bool) practiceAnswer {
	return practiceAnswer{CardID: id, Correct: correct}
}

func assertProgress(t *testing.T, count int, got *int, wantCount, want int) {
	t.Helper()
	if count != wantCount {
		t.Fatalf("count = %d, want %d", count, wantCount)
	}
	if want < 0 {
		if got != nil {
			t.Fatalf("progress = %d, want null", *got)
		}
		return
	}
	if got == nil || *got != want {
		if got == nil {
			t.Fatalf("progress = null, want %d", want)
		}
		t.Fatalf("progress = %d, want %d", *got, want)
	}
}
