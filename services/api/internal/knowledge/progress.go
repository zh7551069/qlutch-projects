package knowledge

// nodeProgressPercent is KnowledgeMapNode.progress_percent for one map row.
// The denominator is the current practice-card rows for that point, not the
// denormalized node counter and not crystalWeight. Sessions passed in are
// already this user and pack. An open session (in_progress or
// focus_exhausted) is the only ledger that counts; a later redo does not
// add its correct cards to an older completed session.
//
// The session payload has started_at and no completion or update time, so
// the latest completed session is the one with the greatest session_id.
func nodeProgressPercent(kind, crystal string, cardIDs []string, sessions []practiceSession) (int, *int) {
	if kind != "point" {
		return 0, nil
	}
	ids := uniqueCardIDs(cardIDs)
	total := len(ids)
	if total == 0 {
		return 0, nil
	}
	session := selectProgressSession(sessions)
	if session == nil {
		switch crystal {
		case crystalMastered:
			return total, progressInt(100)
		case crystalDusty, crystalHalfCleared:
			return total, nil
		default:
			return total, progressInt(0)
		}
	}
	correct := progressCorrectCount(ids, session.Answers)
	return total, progressInt(progressFloor(correct, total))
}

func uniqueCardIDs(cardIDs []string) []string {
	seen := make(map[string]bool, len(cardIDs))
	out := make([]string, 0, len(cardIDs))
	for _, id := range cardIDs {
		if id == "" || seen[id] {
			continue
		}
		seen[id] = true
		out = append(out, id)
	}
	return out
}

func progressInt(value int) *int {
	copied := value
	return &copied
}

func progressFloor(correct, total int) int {
	if total <= 0 || correct <= 0 {
		return 0
	}
	value := correct * 100 / total
	if value > 100 {
		return 100
	}
	return value
}

func selectProgressSession(sessions []practiceSession) *practiceSession {
	openIdx := -1
	doneIdx := -1
	for i := range sessions {
		switch sessions[i].Status {
		case "in_progress", "focus_exhausted":
			if openIdx < 0 || sessions[i].ID > sessions[openIdx].ID {
				openIdx = i
			}
		case "completed":
			if doneIdx < 0 || sessions[i].ID > sessions[doneIdx].ID {
				doneIdx = i
			}
		}
	}
	if openIdx >= 0 {
		return &sessions[openIdx]
	}
	if doneIdx >= 0 {
		return &sessions[doneIdx]
	}
	return nil
}

func progressCorrectCount(cardIDs []string, answers []practiceAnswer) int {
	correct := make(map[string]bool, len(answers))
	for _, answer := range answers {
		if answer.Correct {
			correct[answer.CardID] = true
		}
	}
	count := 0
	for _, id := range cardIDs {
		if correct[id] {
			count++
		}
	}
	return count
}
