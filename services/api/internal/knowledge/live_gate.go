package knowledge

import (
	"context"
	"errors"
	"strconv"
	"strings"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// LiveFirstOwnedPack reports whether the learner owns at least one pack for Live entry.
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

// LiveTopicCards builds Live questions from an entered any-topic string.
func (s *Service) LiveTopicCards(_ context.Context, _ string, topic string, count int) ([]LiveCardDTO, error) {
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
	return synthesizeTopicCards(topic, count), nil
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

func synthesizeTopicCards(topic string, count int) []LiveCardDTO {
	stems := []string{
		"关于「" + topic + "」，下列哪一项说法最准确？",
		"在「" + topic + "」的实践里，优先应该关注什么？",
		"学习「" + topic + "」时，哪一个步骤通常最先做？",
		"如果要把「" + topic + "」讲给同伴，下列哪句最合适？",
		"「" + topic + "」和其他相近主题相比，更突出的一点是？",
		"应用「" + topic + "」时，下列哪种做法更稳妥？",
		"回顾「" + topic + "」，哪一项最能概括其核心？",
		"遇到与「" + topic + "」相关的选择题，应先排除什么？",
		"「" + topic + "」里，正确理解通常依赖哪一点？",
		"把「" + topic + "」落到行动，第一步更接近哪项？",
		"检验自己是否掌握「" + topic + "」，最好看哪项？",
		"「" + topic + "」常见误区是下列哪一项？",
		"与「" + topic + "」相关的判断里，哪句更站得住？",
		"准备「" + topic + "」相关讨论时，材料重点应是？",
		"「" + topic + "」若只记一点，应优先记住哪项？",
		"从「" + topic + "」推导结论时，哪条路径更合理？",
		"「" + topic + "」与真实场景连接时，关键是？",
		"巩固「" + topic + "」时，下列练习方式更好？",
		"解释「" + topic + "」时，应避免下列哪项？",
		"「" + topic + "」的边界，更接近下列哪句？",
	}
	corrects := []string{
		"抓住「" + topic + "」的定义与适用边界",
		"先弄清「" + topic + "」要解决的问题",
		"用自己的话复述「" + topic + "」的要点",
		"对照例子检查「" + topic + "」是否说得通",
		"把「" + topic + "」拆成可验证的小步骤",
	}
	wrongs := []string{
		"只背「" + topic + "」的名词，不看使用条件",
		"把「" + topic + "」和无关主题强行混为一谈",
		"跳过基础，直接套用未经验证的结论",
		"用单一例子代替对「" + topic + "」的完整理解",
		"忽略反馈，反复重复同一错误做法",
	}
	out := make([]LiveCardDTO, 0, count)
	for i := 0; i < count; i++ {
		stem := stems[i%len(stems)]
		ansText := corrects[i%len(corrects)]
		opts := []string{
			ansText,
			wrongs[i%len(wrongs)],
			wrongs[(i+1)%len(wrongs)],
			wrongs[(i+2)%len(wrongs)],
		}
		rot := i % 4
		rotated := make([]string, 4)
		for j := 0; j < 4; j++ {
			rotated[j] = opts[(j+rot)%4]
		}
		ans := 0
		for j, o := range rotated {
			if o == ansText {
				ans = j
				break
			}
		}
		out = append(out, LiveCardDTO{
			ID: "topic_" + strconv.Itoa(i+1), Stem: stem, Options: rotated, Answer: ans,
		})
	}
	return out
}
