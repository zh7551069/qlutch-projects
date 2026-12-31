package live

import (
	"context"
	"math/rand"
	"strings"
)

// LiveCard is one multiple-choice card ready for a Live race.
type LiveCard struct {
	ID      string
	Stem    string
	Options []string
	Answer  int
}

func (s *Service) loadQuestions(ctx context.Context, userID string, cfg RoomConfig) ([]Question, *Error) {
	n := clampQuestions(cfg.QuestionCount)
	if s.know == nil {
		return nil, codeErr("INTERNAL")
	}
	var cards []LiveCard
	var err error
	if strings.TrimSpace(cfg.AnyTopic) != "" {
		cards, err = s.know.LiveTopicCards(ctx, userID, cfg.AnyTopic, n)
	} else {
		cards, err = s.know.LivePackCards(ctx, userID, cfg.PackID)
	}
	if err != nil {
		msg := err.Error()
		if msg == "LIVE_NO_PACK" || msg == "LIVE_NO_CARDS" || msg == "LIVE_TOPIC_GEN_FAILED" {
			return nil, codeErr(msg)
		}
		return nil, codeErr("INTERNAL")
	}
	out := cardsToQuestions(cards, n)
	if len(out) == 0 {
		return nil, codeErr("LIVE_NO_CARDS")
	}
	for _, q := range out {
		if isPlaceholderQuestion(q) {
			return nil, codeErr("LIVE_NO_CARDS")
		}
	}
	return out, nil
}

func cardsToQuestions(cards []LiveCard, want int) []Question {
	if want <= 0 {
		want = 10
	}
	cp := append([]LiveCard(nil), cards...)
	rand.Shuffle(len(cp), func(i, j int) { cp[i], cp[j] = cp[j], cp[i] })
	if len(cp) > want {
		cp = cp[:want]
	}
	out := make([]Question, 0, len(cp))
	for i, c := range cp {
		opts := append([]string{}, c.Options...)
		ans := c.Answer
		if ans < 0 || ans >= len(opts) || len(opts) < 2 {
			continue
		}
		stem := strings.TrimSpace(c.Stem)
		if stem == "" {
			continue
		}
		id := c.ID
		if id == "" {
			id = "live_card_" + itoa(i+1)
		}
		out = append(out, Question{Index: i, Stem: stem, Options: opts, Answer: ans, CardID: id})
	}
	return out
}

func isPlaceholderQuestion(q Question) bool {
	if strings.Contains(q.Stem, " · 第 ") && strings.HasSuffix(q.Stem, " 题") {
		return true
	}
	if len(q.Options) == 4 {
		placeholder := 0
		for _, o := range q.Options {
			switch o {
			case "选项 A", "选项 B", "选项 C", "选项 D":
				placeholder++
			}
		}
		if placeholder == 4 {
			return true
		}
	}
	return false
}
