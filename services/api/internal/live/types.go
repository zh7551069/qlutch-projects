package live

import "time"

type Phase string

const (
	PhaseLobby       Phase = "lobby"
	PhaseQuestion    Phase = "question"
	PhaseReveal      Phase = "reveal"
	PhaseLeaderboard Phase = "leaderboard"
	PhasePowerUp     Phase = "power_up"
	PhaseBet         Phase = "bet"
	PhaseProgress    Phase = "team_progress"
	PhaseResults     Phase = "results"
	PhaseAborted     Phase = "aborted"
)

type PowerUpKind string

const (
	PowerFiftyFifty   PowerUpKind = "fifty_fifty"
	PowerMovingTarget PowerUpKind = "moving_target"
)

type Player struct {
	UserID   string "json:\"user_id\""
	Name     string "json:\"name\""
	Avatar   string "json:\"avatar,omitempty\""
	Online   bool   "json:\"online\""
	IsHost   bool   "json:\"is_host\""
	JoinedAt int64  "json:\"joined_at_ms\""
	RaceXP   int    "json:\"race_xp\""
	Choice   *int   "json:\"choice,omitempty\""
	Correct  *bool  "json:\"correct,omitempty\""
	QTimeMs  int64  "json:\"question_time_ms,omitempty\""
}

type Question struct {
	Index   int
	Stem    string
	Options []string
	Answer  int
	CardID  string
}

type Bet struct {
	Amount   int    "json:\"amount\""
	Correct  *bool  "json:\"predict_correct,omitempty\""
	TargetID string "json:\"target_user_id,omitempty\""
}

type RoomConfig struct {
	PackID            string "json:\"pack_id,omitempty\""
	PackTitle         string "json:\"pack_title\""
	QuestionCount     int    "json:\"question_count\""
	SkipInterruptions bool   "json:\"skip_interruptions\""
	AnyTopic          string "json:\"any_topic,omitempty\""
	PackCardTotal     int    "json:\"pack_card_total,omitempty\""
}

type PublicQuestion struct {
	Index   int      "json:\"index\""
	Stem    string   "json:\"stem\""
	Options []string "json:\"options\""
}

type LeaderRow struct {
	Rank   int    "json:\"rank\""
	UserID string "json:\"user_id\""
	Name   string "json:\"name\""
	RaceXP int    "json:\"race_xp\""
}

type PowerUpView struct {
	DeadlineMS int64                  "json:\"deadline_ms\""
	Selected   map[string]PowerUpKind "json:\"selected,omitempty\""
}

type BetView struct {
	DeadlineMS    int64          "json:\"deadline_ms\""
	DefaultAmount int            "json:\"default_amount\""
	MinAmount     int            "json:\"min_amount\""
	MaxAmount     int            "json:\"max_amount\""
	Step          int            "json:\"step\""
	TargetUserID  string         "json:\"target_user_id\""
	TargetName    string         "json:\"target_name\""
	TargetRank    int            "json:\"target_rank\""
	Selected      map[string]Bet "json:\"selected,omitempty\""
}

type TeamProgress struct {
	Percent       int  "json:\"percent\""
	Remaining     int  "json:\"remaining_questions,omitempty\""
	ShowRemaining bool "json:\"show_remaining\""
}

type AnswerReview struct {
	Index        int      "json:\"index\""
	Stem         string   "json:\"stem\""
	Options      []string "json:\"options\""
	YourChoice   *int     "json:\"your_choice\""
	CorrectIndex int      "json:\"correct_index\""
	Correct      bool     "json:\"correct\""
	XP           int      "json:\"xp\""
	TimeMs       int64    "json:\"time_ms\""
}

type ResultsView struct {
	Rows         []LeaderRow    "json:\"rows\""
	YourAnswers  []AnswerReview "json:\"your_answers\""
	CorrectCount int            "json:\"correct_count\""
	WrongCount   int            "json:\"wrong_count\""
}

type LeaveNotice struct {
	Name string "json:\"name\""
	AtMS int64  "json:\"at_ms\""
	Text string "json:\"text\""
}

type AnswerMarker struct {
	UserID string "json:\"user_id\""
	Name   string "json:\"name\""
	Avatar string "json:\"avatar,omitempty\""
	TimeMs  int64  "json:\"time_ms\""
}

type RoomView struct {
	RoomID        string          "json:\"room_id\""
	Code          string          "json:\"code\""
	Phase         Phase           "json:\"phase\""
	Config        RoomConfig      "json:\"config\""
	Players       []Player        "json:\"players\""
	HostUserID    string          "json:\"host_user_id\""
	QuestionIndex int             "json:\"question_index\""
	QuestionTotal int             "json:\"question_total\""
	Question      *PublicQuestion "json:\"question,omitempty\""
	DeadlineMS    int64           "json:\"deadline_ms,omitempty\""
	Leaderboard   []LeaderRow     "json:\"leaderboard,omitempty\""
	PowerUp       *PowerUpView    "json:\"power_up,omitempty\""
	Bet           *BetView        "json:\"bet,omitempty\""
	Progress      *TeamProgress   "json:\"team_progress,omitempty\""
	Results       *ResultsView    "json:\"results,omitempty\""
	LeaveNotices  []LeaveNotice   "json:\"leave_notices,omitempty\""
	ServerTimeMS  int64           "json:\"server_time_ms\""
	InviteURL     string          "json:\"invite_url,omitempty\""
	GreyedOptions []int           "json:\"greyed_options,omitempty\""
	AnswerMarkers []AnswerMarker           "json:\"answer_markers,omitempty\""
	ShuffleSeed   int64           "json:\"shuffle_seed,omitempty\""
	ViewerUserID  string          "json:\"viewer_user_id,omitempty\""
	QuestionXP    int             "json:\"question_xp,omitempty\""
	CanAdvance   bool            "json:\"can_advance,omitempty\""
	EventSeq      int64           "json:\"event_seq\""
	RevealAnswer  *int            "json:\"reveal_answer,omitempty\""
	AbortMessage  string          "json:\"abort_message,omitempty\""
	Messages      []ChatMessage   "json:\"messages,omitempty\""
	Reactions     []ReactionEvent "json:\"reactions,omitempty\""
}

type ChatMessage struct {
	ID string "json:\"id\""
	UserID string "json:\"user_id\""
	Name string "json:\"name\""
	Kind string "json:\"kind\""
	Text string "json:\"text\""
	AtMS int64 "json:\"at_ms\""
}

type ReactionEvent struct {
	ID string "json:\"id\""
	UserID string "json:\"user_id\""
	Name string "json:\"name\""
	Emoji string "json:\"emoji\""
	AtMS int64 "json:\"at_ms\""
}

type viewerRace struct {
	QIndex   int
	Stage    Phase
	Deadline time.Time
	QStarted time.Time
}

type room struct {
	id             string
	code           string
	cfg            RoomConfig
	host           string
	phase          Phase
	players        map[string]*Player
	joinOrder      []string
	questions      []Question
	qIndex         int
	deadline       time.Time
	questionStarted time.Time
	answers        map[string]int
	answerAt       map[string]time.Time
	powerSelected  map[string]PowerUpKind
	activePower    map[string]PowerUpKind
	powerTarget    map[string]string
	betSelected    map[string]Bet
	leave          []LeaveNotice
	seq            int64
	created        time.Time
	raceXPSettled  bool
	round          int
	aborted        bool
	correctCardIDs map[string]struct{}
	qXP            map[int]map[string]int
	reviews        map[string][]AnswerReview
	messages       []ChatMessage
	reactions      []ReactionEvent
	interstitialStep map[string]int
	viewers          map[string]*viewerRace
	answersByQ       map[int]map[string]int
	answerAtByQ      map[int]map[string]time.Time
	powerAtQ         map[string]int
	xpSettledUsers   map[string]bool
}

type Event struct {
	Seq  int64     "json:\"seq\""
	Type string    "json:\"type\""
	Room *RoomView "json:\"room,omitempty\""
}
