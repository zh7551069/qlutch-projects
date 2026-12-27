package knowledge

import (
	"encoding/json"
	"fmt"
	"strings"
	"time"
)

const (
	// practiceDailyLimit 是免费解答的当日上限（PRACTICE_SOLUTION_EXHAUSTED）。
	// 开局不占用、也不累加这项。提示另用 hintDailyCapDefault。
	practiceDailyLimit       = 5
	hintDailyCapDefault      = 5
	focusDailyDefault        = 10
	focusSignupDayDefault    = 15
	focusRegenSecondsDefault = 600
	xpFirstCorrectDefault    = 10
	xpRetryCorrectDefault    = 10
	coinsFirstCorrectDefault = 1
	yellowHeartMaxDefault    = 3
	hintSessionFreeDefault   = 0
	practiceModeLabel        = "强化记忆"
	// practiceForegroundBatch is how many knowledge points the foreground
	// practice-card generation request waits for. Remaining points continue
	// silently in a background job without the 10-minute limit.
	practiceForegroundBatch = 3
	// Active answering time only. A gap longer than this is time away from the
	// round, not time spent on the question, and is not added to elapsed_ms.
	practiceActiveGap  = 30 * time.Minute
	rulesetVersion     = "quiz-rebuild-v1"
	opPracticeGen      = "practice_gen"
	opPracticeStart    = "practice_start"
	opPracticeAnswer   = "practice_answer"
	opPracticeHint     = "practice_hint"
	opPracticeSolution = "practice_solution"
	opPracticeFollowup = "practice_followup"
)

// Deprecated constants kept only as comments in older docs:
// practiceFocusStart=15 and practiceFocusCooldown=30m are removed.

type practiceOption struct {
	ID   string `json:"option_id"`
	Text string `json:"text"`
}

type practiceCard struct {
	ID          string           `json:"card_id"`
	PackID      string           `json:"pack_id"`
	NodeID      string           `json:"node_id"`
	Position    int              `json:"position"`
	Type        string           `json:"card_type"`
	TypeLabel   string           `json:"type_label"`
	Stem        string           `json:"stem"`
	Options     []practiceOption `json:"options"`
	CorrectIDs  []string         `json:"correct_option_ids"`
	Explanation string           `json:"explanation,omitempty"`
	Title       string           `json:"title,omitempty"`
}

type practiceNodeCount struct {
	NodeID            string `json:"node_id"`
	ExamPointCount    int    `json:"exam_point_count"`
	PracticeCardCount int    `json:"practice_card_count"`
}

type practiceGenJob struct {
	ID              string              `json:"job_id"`
	PackID          string              `json:"pack_id"`
	UserID          string              `json:"user_id"`
	Status          string              `json:"status"`
	NodeFilter      string              `json:"node_filter"`
	Counts          []practiceNodeCount `json:"node_counts"`
	FailureCode     string              `json:"failure_code"`
	FailureMessage  string              `json:"failure_message"`
	ProgressMessage string              `json:"progress_message"`
	TargetCards     int                 `json:"-"`
	// Background jobs continue after the foreground batch (the first 3 points)
	// with no 10-minute deadline. They never block a new foreground request.
	Background bool      `json:"-"`
	CreatedAt  time.Time `json:"created_at"`
}

type practiceVerdict struct {
	OptionID  string `json:"option_id"`
	Selected  bool   `json:"selected"`
	IsCorrect bool   `json:"is_correct"`
}

type practiceAnswer struct {
	CardID     string            `json:"card_id"`
	Selected   []string          `json:"selected_option_ids"`
	Correct    bool              `json:"correct"`
	CorrectIDs []string          `json:"correct_option_ids"`
	Verdicts   []practiceVerdict `json:"option_verdicts"`
}

type cardRuntime struct {
	Passed        bool              `json:"passed"`
	Revealed      bool              `json:"revealed"`
	EverWrong     bool              `json:"ever_wrong"`
	HintUsed      int               `json:"hint_used"`
	Stay          bool              `json:"stay"`
	WrongSettled  bool              `json:"wrong_settled"`
	Requeued      bool              `json:"requeued"`
	CountedForDay bool              `json:"counted_for_day,omitempty"`
	Selected      []string          `json:"selected"`
	Verdicts      []practiceVerdict `json:"verdicts"`
	Eliminated    []string          `json:"eliminated_option_ids,omitempty"`
}

type practiceSession struct {
	ID               string                  `json:"session_id"`
	UserID           string                  `json:"user_id"`
	PackID           string                  `json:"pack_id"`
	NodeID           string                  `json:"node_id"`
	Status           string                  `json:"status"`
	Focus            int                     `json:"focus_remaining"`
	FocusCap         int                     `json:"focus_daily_cap"`
	Combo            int                     `json:"combo"`
	MaxCombo         int                     `json:"max_combo"`
	ElapsedMs        int64                   `json:"elapsed_ms"`
	StartedAt        time.Time               `json:"started_at"`
	LastActiveAt     time.Time               `json:"last_active_at,omitempty"`
	Cards            []practiceCard          `json:"cards"`
	Answers          []practiceAnswer        `json:"answers"`
	Hints            map[string]string       `json:"hints"`
	Solutions        map[string]string       `json:"solutions"`
	CooldownEnds     *time.Time              `json:"cooldown_ends,omitempty"`
	CoinsEarned      int                     `json:"coins_earned"`
	XPEarned         int                     `json:"xp_earned"`
	CheckIn          bool                    `json:"check_in"`
	Crystal          string                  `json:"crystal_state,omitempty"`
	Queue            []string                `json:"queue"`
	CardState        map[string]*cardRuntime `json:"card_state"`
	YellowHearts     int                     `json:"yellow_heart_count"`
	YellowDropped    int                     `json:"yellow_heart_dropped"`
	BlueHearts       int                     `json:"blue_heart_inventory"`
	HintInventory    int                     `json:"hint_inventory"`
	SessionFreeHints int                     `json:"session_free_hints_remaining"`
	RulesetVersion   string                  `json:"ruleset_version"`
	ProgressNum      int                     `json:"progress_numerator"`
	ProgressDen      int                     `json:"progress_denominator"`
	BlueContinuation bool                    `json:"blue_continuation"`
}

type practiceQuota struct {
	Practice int
	Hint     int
	Solution int
}

type practiceIdem struct {
	Hash    [32]byte
	Status  int
	Body    []byte
	Expires time.Time
	UserID  string
	Op      string
	Key     string
}

// streakDayRecord is one UTC practice day's streak state in the wallet JSON.
type streakDayRecord struct {
	Questions int    `json:"questions"`
	Tier      string `json:"tier,omitempty"`
	Kind      string `json:"kind"` // streak | freeze | repair | none
}

type economyWallet struct {
	UserID             string    `json:"user_id"`
	XPTotal            int       `json:"xp_total"`
	Coins              int       `json:"coins"`
	Focus              int       `json:"focus_remaining"`
	FocusCap           int       `json:"focus_daily_cap"`
	FocusDay           string    `json:"focus_day"`
	FocusUpdatedAt     time.Time `json:"focus_updated_at"`
	BlueHearts         int       `json:"blue_heart_inventory"`
	HintInventory      int       `json:"hint_inventory"`
	FirstAnswerDay     string    `json:"first_answer_day,omitempty"`
	CheckInRewardDay   string    `json:"check_in_reward_day,omitempty"`
	CheckInStreakCount int       `json:"check_in_streak_count,omitempty"`
	// StreakDayTextShownDay is the UTC practice day when a chick/whale day-count card was confirmed as shown.
	StreakDayTextShownDay string `json:"streak_day_text_shown_day,omitempty"`
	SignupDay          string    `json:"signup_day,omitempty"`
	// Version is compared on write so a stale snapshot cannot overwrite a newer wallet.
	Version int `json:"version"`
	// BlueRegenPaused is set when Super Hearts take over at focus 0. Natural regen waits until they are gone.
	BlueRegenPaused bool `json:"blue_regen_paused,omitempty"`
	// QuestionsToday counts answered questions (correct, wrong, reveal) on QuestionsDay.
	// A streak day starts at the basic tier (2).
	QuestionsDay   string `json:"questions_day,omitempty"`
	QuestionsToday int    `json:"questions_today,omitempty"`
	StreakTier     string `json:"streak_tier,omitempty"`
	// DailyStreak maps UTC practice day (YYYY-MM-DD) to that day's streak record.
	// Only days after this feature ships are recorded; older days stay absent.
	DailyStreak map[string]streakDayRecord `json:"daily_streak,omitempty"`
	// FreezeInventory is auto-granted once when a streak first starts, and again when
	// a broken streak restarts. More freezes come from the shop (out of scope).
	FreezeInventory int `json:"freeze_inventory,omitempty"`
	// RepairInventory is shop-only; stays 0 until shop ships.
	RepairInventory int `json:"repair_inventory,omitempty"`
	EverStartedStreak bool `json:"ever_started_streak,omitempty"`
	// StreakBrokenPending is set when a miss with no freeze breaks the streak.
	// Cleared when the account restarts a streak day. Used to grant the restart freeze.
	StreakBrokenPending bool `json:"streak_broken_pending,omitempty"`
	// StreakSettledThrough is the last UTC day settleMissedStreakDays has processed (inclusive).
	StreakSettledThrough string `json:"streak_settled_through,omitempty"`
	// PendingUpgradeTier / RoundID: highest tier crossed in the current round, for the reminder page.
	PendingUpgradeTier    string `json:"pending_upgrade_tier,omitempty"`
	PendingUpgradeRoundID string `json:"pending_upgrade_round_id,omitempty"`
	// Catch-of-the-day (今日蛋) quiz drop state. Shop eggs are out of scope.
	CatchEggState           string `json:"catch_egg_state,omitempty"`
	CatchEggRarity          string `json:"catch_egg_rarity,omitempty"`
	CatchEggProgress        int    `json:"catch_egg_progress,omitempty"`
	CatchEggNeed            int    `json:"catch_egg_need,omitempty"`
	CatchEggGrantedDay      string `json:"catch_egg_granted_day,omitempty"`
	CatchProgressDay        string `json:"catch_progress_day,omitempty"`
	CatchQuestionsTowardEgg int    `json:"catch_questions_toward_egg,omitempty"`
	CatchEverGranted        bool   `json:"catch_ever_granted,omitempty"`
	CatchHatchSkipSession   string `json:"catch_hatch_skip_session,omitempty"`
	// Monster dex (egg hatch). JSON-payload wallet; no schema migration.
	Monsters      []ownedMonster `json:"monsters,omitempty"`
	Equipped      []int          `json:"equipped,omitempty"`
	EquipSlots    int            `json:"equip_slots,omitempty"`
	FeedInventory int            `json:"feed_inventory,omitempty"`
	// 商城（本切片新增）。钱包是 JSON，不需要迁移。
	ShopChests        []shopChest                `json:"shop_chests,omitempty"`
	DarkModePurchased bool                       `json:"dark_mode_purchased,omitempty"`
	DarkModeEnabled   bool                       `json:"dark_mode_enabled,omitempty"`
	ShopEggCommon     int                        `json:"shop_egg_common,omitempty"`
	ShopEggRare       int                        `json:"shop_egg_rare,omitempty"`
	EssenceCommon     int                        `json:"essence_common,omitempty"`
	EssenceRare       int                        `json:"essence_rare,omitempty"`
	EssenceLegendary  int                        `json:"essence_legendary,omitempty"`
	ShopQuestDay      string                     `json:"shop_quest_day,omitempty"`
	ShopQuests        map[string]shopQuestState  `json:"shop_quests,omitempty"`
	ShopFollows       []string                   `json:"shop_follows,omitempty"`
	ShopShares        int                        `json:"shop_shares,omitempty"`
	ShopIdem          map[string]json.RawMessage `json:"shop_idem,omitempty"`
	// Pending holds ledger rows until CommitEconomy writes them with the wallet.
	Pending []ledgerEntry `json:"-"`
}

type ledgerEntry struct {
	EntryID      string    `json:"entry_id"`
	UserID       string    `json:"user_id"`
	Asset        string    `json:"asset"`
	Delta        int       `json:"delta"`
	BalanceAfter int       `json:"balance_after"`
	Source       string    `json:"source"`
	DedupeKey    string    `json:"dedupe_key"`
	RefType      string    `json:"ref_type,omitempty"`
	RefID        string    `json:"ref_id,omitempty"`
	CreatedAt    time.Time `json:"created_at"`
}

func examClauses(title string) []string {
	parts := strings.FieldsFunc(title, func(r rune) bool {
		switch r {
		case '、', '，', ',', '；', ';', '／', '/':
			return true
		default:
			return false
		}
	})
	out := make([]string, 0, len(parts))
	for _, part := range parts {
		part = strings.TrimSpace(part)
		if part != "" {
			out = append(out, part)
		}
	}
	base := strings.TrimSpace(title)
	if len(out) == 0 && base != "" {
		out = append(out, base)
	}
	if base == "" && len(out) > 0 {
		base = out[0]
	}
	for len(out) < 3 && base != "" {
		out = append(out, base)
	}
	return out
}

func buildPracticeCards(packID, nodeID, title string) []practiceCard {
	clauses := examClauses(title)
	cards := make([]practiceCard, 0, len(clauses))
	kinds := []string{"single_choice", "multiple_choice", "true_false"}
	for i, clause := range clauses {
		cards = append(cards, buildPracticeCard(packID, nodeID, title, clause, i, kinds[i%3]))
	}
	return cards
}

func buildPracticeCard(packID, nodeID, title, clause string, index int, kind string) practiceCard {
	card := practiceCard{
		ID:       newID("card_"),
		PackID:   packID,
		NodeID:   nodeID,
		Position: index,
		Type:     kind,
		Title:    fmt.Sprintf("考点%d", index+1),
	}
	switch kind {
	case "multiple_choice":
		card.TypeLabel = "多选题"
		card.Stem = fmt.Sprintf("多选题：关于「%s」的「%s」，哪些说法站得住？", title, clause)
		card.Options = []practiceOption{
			{ID: "a", Text: fmt.Sprintf("「%s」属于「%s」要记住的范围", clause, title)},
			{ID: "b", Text: fmt.Sprintf("「%s」可以整段忽略", clause)},
			{ID: "c", Text: fmt.Sprintf("考查「%s」时要看清「%s」", title, clause)},
			{ID: "d", Text: fmt.Sprintf("「%s」和本知识点相反", clause)},
		}
		card.CorrectIDs = []string{"a", "c"}
	case "true_false":
		card.TypeLabel = "判断题"
		card.Options = []practiceOption{{ID: "opt_right", Text: "正确"}, {ID: "opt_wrong", Text: "错误"}}
		if index%2 == 0 {
			card.Stem = fmt.Sprintf("「%s」是「%s」里需要掌握的内容。", clause, title)
			card.CorrectIDs = []string{"opt_right"}
		} else {
			card.Stem = fmt.Sprintf("「%s」和「%s」毫无关系。", clause, title)
			card.CorrectIDs = []string{"opt_wrong"}
		}
	default:
		card.Type = "single_choice"
		card.TypeLabel = "单选题"
		card.Stem = fmt.Sprintf("关于「%s」，哪一项是在考查「%s」？", title, clause)
		card.Options = []practiceOption{
			{ID: "a", Text: fmt.Sprintf("要掌握「%s」里的「%s」", title, clause)},
			{ID: "b", Text: fmt.Sprintf("「%s」和「%s」无关", title, clause)},
			{ID: "c", Text: fmt.Sprintf("可以跳过「%s」", clause)},
			{ID: "d", Text: fmt.Sprintf("「%s」不是这个知识点的内容", clause)},
		}
		card.CorrectIDs = []string{"a"}
	}
	for i := range card.Options {
		card.Options[i].Text = displayOptionText(card.Options[i].Text, title)
	}
	card.Stem = displayStemText(card.Stem, title)
	return card
}

// displayStemText 去掉题干里重复的同一知识点名。clause 与 title 不同时原句留下。
func displayStemText(stem, title string) string {
	raw := strings.TrimSpace(stem)
	title = strings.TrimSpace(title)
	if title == "" {
		return raw
	}
	quoted := "「" + title + "」"
	switch raw {
	case "多选题：关于" + quoted + "的" + quoted + "，哪些说法站得住？":
		return "多选题：关于" + quoted + "，哪些说法站得住？"
	case "关于" + quoted + "，哪一项是在考查" + quoted + "？":
		return "关于" + quoted + "，哪一项是在考查这个知识点？"
	case quoted + "是" + quoted + "里需要掌握的内容。":
		return quoted + "是需要掌握的内容。"
	case quoted + "和" + quoted + "毫无关系。":
		return quoted + "和本知识点毫无关系。"
	default:
		return raw
	}
}

// displayOptionText 去掉选项里重复的知识点名和包着它的引号。判断题的「正确」「错误」不动。
func displayOptionText(text, title string) string {
	raw := strings.TrimSpace(text)
	if raw == "正确" || raw == "错误" {
		return raw
	}
	title = strings.TrimSpace(title)
	if title == "" || !strings.Contains(raw, title) {
		return raw
	}
	next := raw
	for _, pair := range [][2]string{{"「", "」"}, {"“", "”"}, {"\"", "\""}, {"'", "'"}} {
		next = strings.ReplaceAll(next, pair[0]+title+pair[1], "")
	}
	next = strings.ReplaceAll(next, title, "")
	for _, empty := range []string{"「」", "“”", "\"\"", "''"} {
		next = strings.ReplaceAll(next, empty, "")
	}
	next = strings.Join(strings.Fields(next), "")
	next = strings.Trim(next, " 、，,；;：:·")
	if next == "" {
		return raw
	}
	switch next {
	case "要掌握里的":
		return "要掌握的内容"
	case "和无关":
		return "和本知识点无关"
	default:
		return next
	}
}

func practiceHintText(card practiceCard) string {
	text := "先回到这个知识点本身，看选项有没有把范围说窄、说反，或扯到无关的内容。提示只帮你缩小范围。"
	if card.Type == "true_false" {
		text = "先判断这句话和知识点是否一致，再在「正确」和「错误」里选。提示不会替你宣布结果。"
	}
	for _, opt := range card.Options {
		if text == opt.Text {
			text += "请自己判断。"
		}
	}
	text = strings.ReplaceAll(text, "正确答案是", "提示")
	return text
}

func practiceSolutionText(card practiceCard) string {
	if text := strings.TrimSpace(card.Explanation); text != "" {
		return text
	}
	correct := map[string]bool{}
	for _, id := range card.CorrectIDs {
		correct[id] = true
	}
	parts := make([]string, 0, len(card.CorrectIDs))
	for _, opt := range card.Options {
		if correct[opt.ID] {
			parts = append(parts, opt.Text)
		}
	}
	return "小松鼠把这题摊开：" + strings.Join(parts, "；") + "。其余说法把范围说窄、说反，或和这个知识点无关。"
}

func practiceFollowupText(previous, question string) string {
	return previous + "\n\n追问：" + question + "\n小松鼠：还是抓住同一处，用更直白的话说，上面要记的内容不变。"
}

func optionIsCorrect(card practiceCard, optionID string) bool {
	for _, id := range card.CorrectIDs {
		if id == optionID {
			return true
		}
	}
	return false
}

func (s *practiceSession) ensureRuntime() {
	if s.CardState == nil {
		s.CardState = map[string]*cardRuntime{}
	}
	if s.Hints == nil {
		s.Hints = map[string]string{}
	}
	if s.Solutions == nil {
		s.Solutions = map[string]string{}
	}
	if s.Queue == nil {
		s.Queue = make([]string, 0, len(s.Cards))
		for _, card := range s.Cards {
			s.Queue = append(s.Queue, card.ID)
			if s.CardState[card.ID] == nil {
				s.CardState[card.ID] = &cardRuntime{}
			}
		}
	}
	if s.ProgressDen == 0 {
		s.ProgressDen = len(s.Cards)
	}
	if s.RulesetVersion == "" {
		s.RulesetVersion = rulesetVersion
	}
}

func (s *practiceSession) runtime(cardID string) *cardRuntime {
	s.ensureRuntime()
	rt := s.CardState[cardID]
	if rt == nil {
		rt = &cardRuntime{}
		s.CardState[cardID] = rt
	}
	return rt
}

func (s *practiceSession) currentCard() (practiceCard, bool) {
	s.ensureRuntime()
	for _, id := range s.Queue {
		rt := s.runtime(id)
		if rt.Passed {
			continue
		}
		card, ok := s.cardByID(id)
		if ok {
			return card, true
		}
	}
	if len(s.Cards) == 0 {
		return practiceCard{}, false
	}
	return s.Cards[len(s.Cards)-1], false
}

func (s *practiceSession) cardByID(id string) (practiceCard, bool) {
	for _, card := range s.Cards {
		if card.ID == id {
			return card, true
		}
	}
	return practiceCard{}, false
}

func (s *practiceSession) passedCount() int {
	s.ensureRuntime()
	n := 0
	for _, card := range s.Cards {
		if s.runtime(card.ID).Passed {
			n++
		}
	}
	return n
}

func (s *practiceSession) requeueCurrent(cardID string) {
	s.ensureRuntime()
	if len(s.Queue) == 0 || s.Queue[0] != cardID {
		return
	}
	s.Queue = append(s.Queue[1:], cardID)
	rt := s.runtime(cardID)
	rt.Stay = false
	rt.WrongSettled = false
	rt.Requeued = true
	rt.Selected = nil
	rt.Verdicts = nil
}

func (s *practiceSession) popCurrentIf(cardID string) {
	s.ensureRuntime()
	if len(s.Queue) > 0 && s.Queue[0] == cardID {
		s.Queue = s.Queue[1:]
	}
}

func clonePracticeSession(in *practiceSession) *practiceSession {
	if in == nil {
		return nil
	}
	raw, err := json.Marshal(in)
	if err != nil {
		return nil
	}
	var out practiceSession
	if json.Unmarshal(raw, &out) != nil {
		return nil
	}
	out.ensureRuntime()
	return &out
}

func clonePracticeCards(in []practiceCard) []practiceCard {
	if in == nil {
		return []practiceCard{}
	}
	raw, err := json.Marshal(in)
	if err != nil {
		return []practiceCard{}
	}
	var out []practiceCard
	if json.Unmarshal(raw, &out) != nil || out == nil {
		return []practiceCard{}
	}
	return out
}

func practiceRemaining(used int) int {
	left := practiceDailyLimit - used
	if left < 0 {
		return 0
	}
	return left
}

func hintRemaining(used int) int {
	left := hintDailyCapDefault - used
	if left < 0 {
		return 0
	}
	return left
}
