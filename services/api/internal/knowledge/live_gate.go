package knowledge

import (
	"context"
	"errors"
	"strconv"
	"strings"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// LiveFirstOwnedPack reports whether the learner owns at least one pack for Live entry.
func (s *Service) LiveFirstOwnedPackID(ctx context.Context, userID string) (string, error) {
	if s == nil || userID == "" {
		return "", nil
	}
	rows, err := s.store.ListPacks(ctx, userID)
	if err != nil {
		return "", err
	}
	if len(rows) == 0 {
		return "", nil
	}
	return rows[0].ID, nil
}

func (s *Service) LiveFirstOwnedPack(ctx context.Context, userID string) (bool, string, int, error) {
	if s == nil || userID == "" {
		return false, "", 0, nil
	}
	rows, err := s.store.ListPacks(ctx, userID)
	if err != nil {
		return false, "", 0, err
	}
	if len(rows) == 0 {
		return false, "", 0, nil
	}
	src, err := s.OwnedCatalogSource(ctx, userID, rows[0].ID)
	if err != nil {
		return true, rows[0].Title, 0, nil
	}
	return true, src.Title, src.CardCount, nil
}

// LiveOwnedPackMeta returns title/card count for an owned pack, or LIVE_NO_PACK.
func (s *Service) LiveOwnedPackMeta(ctx context.Context, userID, packID string) (string, int, error) {
	if s == nil || userID == "" || packID == "" {
		return "", 0, errors.New("LIVE_NO_PACK")
	}
	src, err := s.OwnedCatalogSource(ctx, userID, packID)
	if err != nil || src.PackID == "" {
		return "", 0, errors.New("LIVE_NO_PACK")
	}
	return src.Title, src.CardCount, nil
}

// AwardLiveRaceXP credits durable wallet XP for a finished Live race (P43).
// Aborted races must not call this. Each round in a room has its own dedupe key,
// so retries of one round are safe while later rounds still receive their XP.
func (s *Service) AwardLiveRaceXP(ctx context.Context, userID string, amount int, roomID string, round int) error {
	if round < 1 {
		return errors.New("live XP round must be positive")
	}
	if s == nil || userID == "" || roomID == "" || amount <= 0 {
		return nil
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, userID, day, identity.AccountSnapshot{})
	if err != nil {
		return err
	}
	source := "live.race_finish_xp"
	dedupe := "live:" + roomID + ":round:" + strconv.Itoa(round) + ":" + userID + ":xp"
	if pendingLedger(wallet, source, dedupe) {
		return nil
	}
	existing, err := s.store.FindLedgerByDedupe(ctx, userID, source, dedupe)
	if err != nil {
		return err
	}
	if existing != nil {
		return nil
	}
	if err := s.applyLedger(ctx, wallet, ledgerEntry{
		UserID: userID, Asset: "xp", Delta: amount, Source: source, DedupeKey: dedupe,
		RefType: "live_room", RefID: roomID,
	}); err != nil {
		return err
	}
	return s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil)
}


// LiveCardDTO is a multiple-choice card projected for Live races.
type LiveCardDTO struct {
	ID      string
	Stem    string
	Options []string
	Answer  int
}

// LivePackCards returns owned practice cards for a Live race. Empty packID uses the first owned pack.
func (s *Service) LivePackCards(ctx context.Context, userID, packID string) ([]LiveCardDTO, error) {
	if s == nil || userID == "" {
		return nil, errors.New("LIVE_NO_PACK")
	}
	if packID == "" {
		rows, err := s.store.ListPacks(ctx, userID)
		if err != nil {
			return nil, err
		}
		if len(rows) == 0 {
			return nil, errors.New("LIVE_NO_PACK")
		}
		packID = rows[0].ID
	} else if _, _, err := s.LiveOwnedPackMeta(ctx, userID, packID); err != nil {
		return nil, err
	}
	rows, err := s.store.ListPracticeCards(ctx, packID, "")
	if err != nil {
		return nil, err
	}
	out := make([]LiveCardDTO, 0, len(rows))
	for _, card := range rows {
		dto, ok := liveCardFromPractice(card)
		if ok {
			out = append(out, dto)
		}
	}
	if len(out) == 0 {
		return nil, errors.New("LIVE_NO_CARDS")
	}
	return out, nil
}

// LiveTopicCards generates Live race questions about the entered any-topic string
// through the existing practice S02 generation path (airuntime). Template fillers
// are not used. Generation failure returns LIVE_TOPIC_GEN_FAILED.
func (s *Service) LiveTopicCards(ctx context.Context, _ string, topic string, count int) ([]LiveCardDTO, error) {
	topic = strings.TrimSpace(topic)
	if topic == "" {
		return nil, errors.New("LIVE_NO_CARDS")
	}
	if count < 5 {
		count = 5
	}
	if count > 20 {
		count = 20
	}
	if s == nil || s.runtime == nil {
		return nil, errors.New("LIVE_TOPIC_GEN_FAILED")
	}
	body := []byte("主题：" + topic + "\n\n请严格围绕上述主题本身出题，考察对该主题概念、事实、关系与应用的理解。" +
		"题干与选项必须具体指向该主题内容，禁止出空泛的学习方法/复述技巧类题目。")
	jobID := "live_topic_" + strconv.Itoa(len(topic)*1009+count)
	out, err := s.runtime.RunS02(ctx, airuntime.S02Input{
		Nodes: []airuntime.NodeRef{{
			ID:    "live_topic",
			Title: topic,
		}},
		PackID:        "live_topic",
		JobID:         jobID,
		LearningMode:  "exam",
		Materials:     []airuntime.S02Material{{ContentType: "text/plain", Body: body}},
		Practice:      true,
		QuestionLimit: count,
	})
	if err != nil {
		return nil, errors.New("LIVE_TOPIC_GEN_FAILED")
	}
	cards := make([]LiveCardDTO, 0, len(out.Questions))
	seen := map[string]bool{}
	for _, q := range out.Questions {
		pc, ok := practiceCardFromQuestion("live_topic", "live_topic", len(cards), q)
		if !ok {
			continue
		}
		dto, ok := liveCardFromPractice(pc)
		if !ok {
			continue
		}
		key := strings.TrimSpace(dto.Stem)
		if key == "" || seen[key] {
			continue
		}
		seen[key] = true
		cards = append(cards, dto)
		if len(cards) >= count {
			break
		}
	}
	if len(cards) == 0 {
		return nil, errors.New("LIVE_TOPIC_GEN_FAILED")
	}
	return cards, nil
}

func liveCardFromPractice(card practiceCard) (LiveCardDTO, bool) {
	stem := strings.TrimSpace(card.Stem)
	if stem == "" || len(card.Options) < 2 {
		return LiveCardDTO{}, false
	}
	if card.Type != "" && card.Type != "single_choice" && card.Type != "true_false" {
		return LiveCardDTO{}, false
	}
	opts := make([]string, 0, len(card.Options))
	indexOf := map[string]int{}
	for i, o := range card.Options {
		text := strings.TrimSpace(o.Text)
		if text == "" {
			return LiveCardDTO{}, false
		}
		opts = append(opts, text)
		indexOf[o.ID] = i
	}
	if len(card.CorrectIDs) == 0 {
		return LiveCardDTO{}, false
	}
	ans, ok := indexOf[card.CorrectIDs[0]]
	if !ok {
		return LiveCardDTO{}, false
	}
	return LiveCardDTO{ID: card.ID, Stem: stem, Options: opts, Answer: ans}, true
}
