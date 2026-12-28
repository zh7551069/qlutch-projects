package home

import (
	"context"
	"errors"
	"time"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
)

// Service reads the home aggregate. Practice quota, friends, and
// conversations have no product ledger here, so a ready learner gets
// zeros and empty lists for those sections. Wallet coins come from the
// economy wallet when knowledge is attached. Those values are server
// values, not the Bridge sample 1280 / 还可练 3.
//
// Online challenges use an in-process invite ledger. A card's 10 second window
// starts the first time a successful read includes it. A later read returns
// remaining_seconds from this server clock and, once that value is zero, drops
// the card and records a timeout relay. The ledger stays empty until a test
// seeds an offer: there is still no production write that creates cards.
//
// knowledge_packs and study_continue come from the learner's stored packs.
// A pack with no practice progress is listed, but it is not a continue card.
type Service struct {
	ident  *identity.Service
	know   *knowledge.Service
	now    func() time.Time
	ledger *ledger
}

// New builds the home reader. now may be nil.
func New(ident *identity.Service, now func() time.Time) *Service {
	if now == nil {
		now = time.Now
	}
	return &Service{ident: ident, now: now, ledger: newLedger()}
}

// UseKnowledge attaches the pack reader used for knowledge_packs and
// study_continue. Nil leaves both lists empty.
func (s *Service) UseKnowledge(know *knowledge.Service) {
	if s == nil {
		return
	}
	s.know = know
}

// SetClock replaces the clock used for server_time and invite windows.
func (s *Service) SetClock(now func() time.Time) {
	if s == nil || now == nil {
		return
	}
	s.now = now
}

// TestingSeedInvite adds one fixture offer. It is not an HTTP endpoint.
func (s *Service) TestingSeedInvite(offer InviteOffer) error {
	if s == nil || s.ledger == nil {
		return errors.New("invite offer incomplete")
	}
	return s.ledger.seed(offer)
}

// TestingRelays returns timeout handoffs the server has already recorded.
func (s *Service) TestingRelays() []InviteRelay {
	if s == nil || s.ledger == nil {
		return nil
	}
	return s.ledger.snapshotRelays()
}

// Read returns one home snapshot for a learner access token.
func (s *Service) Read(ctx context.Context, accessToken string) (qlutchapi.HomeSnapshot, *Error) {
	if s == nil || s.ident == nil {
		return qlutchapi.HomeSnapshot{}, codeErr("INTERNAL")
	}
	account, err := s.ident.AccountFromAccess(ctx, accessToken)
	if err != nil {
		mapped := &Error{Code: err.Code, Message: err.Message, Details: err.Details}
		if mapped.Message == "" {
			mapped.Message = messages[err.Code]
		}
		if mapped.Message == "" {
			mapped.Message = messages["INTERNAL"]
			mapped.Code = "INTERNAL"
		}
		return qlutchapi.HomeSnapshot{}, mapped
	}
	if account.NextStep != string(qlutchapi.NextStepREADYHOME) {
		return qlutchapi.HomeSnapshot{}, &Error{
			Code:    "CONFLICT",
			Message: messages["CONFLICT"],
			Details: map[string]any{"next_step": account.NextStep},
		}
	}
	clock := s.now
	if clock == nil {
		clock = time.Now
	}
	now := clock().UTC()
	challenges := []qlutchapi.OnlineChallengeItem{}
	if s.ledger != nil {
		challenges = s.ledger.present(account.UserID, now)
	}
	packItems := []qlutchapi.KnowledgePackSummary{}
	continueItems := []qlutchapi.StudyContinueItem{}
	coins := int64(0)
	if s.know != nil {
		packs, continues, err := s.know.LearnerHomePacks(ctx, account.UserID)
		if err != nil {
			return qlutchapi.HomeSnapshot{}, codeErr("INTERNAL")
		}
		packItems = homePacks(packs)
		continueItems = homeContinues(continues)
		walletCoins, err := s.know.LearnerWalletCoins(ctx, account.UserID)
		if err != nil {
			return qlutchapi.HomeSnapshot{}, codeErr("INTERNAL")
		}
		coins = int64(walletCoins)
	}
	return qlutchapi.HomeSnapshot{
		Server_time: now.Format(time.RFC3339Nano),
		Wallet:      qlutchapi.WalletSummary{Coins: coins},
		Practice:    qlutchapi.PracticeSummary{Remaining_today: 0},
		Social:      qlutchapi.SocialSummary{Friend_count: 0},
		Study_continue: qlutchapi.ItemListStudyContinue{
			Items: continueItems,
		},
		Online_challenges: qlutchapi.ItemListOnlineChallenges{
			Items: challenges,
		},
		Friend_pk: qlutchapi.ItemListFriendPk{
			Items: []qlutchapi.FriendPkItem{},
		},
		Friends_recent: qlutchapi.ItemListFriendsRecent{
			Items: []qlutchapi.FriendsRecentItem{},
		},
		Conversations: qlutchapi.ItemListConversations{
			Items: []qlutchapi.ConversationItem{},
		},
		Knowledge_packs: qlutchapi.ItemListKnowledgePacks{
			Items: packItems,
		},
		Account: qlutchapi.AccountSummary{
			User_id:              account.UserID,
			Is_new_user:          account.IsNewUser,
			Onboarding_completed: account.OnboardingCompleted,
			Has_first_pack:       account.HasFirstPack,
		},
		Next_step: qlutchapi.NextStepREADYHOME,
	}, nil
}

func homePacks(rows []knowledge.HomePack) []qlutchapi.KnowledgePackSummary {
	out := make([]qlutchapi.KnowledgePackSummary, 0, len(rows))
	for _, row := range rows {
		count := row.ExamPointCount
		if count < 0 {
			count = 0
		}
		out = append(out, qlutchapi.KnowledgePackSummary{
			Pack_id:          row.ID,
			Title:            row.Title,
			Exam_point_count: int64(count),
			Map_ready:        row.MapReady,
		})
	}
	return out
}

func homeContinues(rows []knowledge.HomeContinue) []qlutchapi.StudyContinueItem {
	out := make([]qlutchapi.StudyContinueItem, 0, len(rows))
	for _, row := range rows {
		percent := row.Progress
		if percent < 0 {
			percent = 0
		}
		if percent > 100 {
			percent = 100
		}
		kind := row.Kind
		if kind != "course" {
			kind = "pack"
		}
		item := qlutchapi.StudyContinueItem{
			Pack_id:          row.PackID,
			Title:            row.Title,
			Progress_percent: int64(percent),
			Item_kind:        kind,
		}
		if row.Activity != "" {
			label := row.Activity
			item.Activity_label = &label
		}
		if state := crystalState(row.Crystal); state != nil {
			item.Crystal_state = state
		}
		if row.ResumeID != "" {
			resume := row.ResumeID
			item.Resume_id = &resume
		}
		if row.CourseID != "" {
			course := row.CourseID
			item.Course_id = &course
		}
		if row.NodeID != "" {
			node := row.NodeID
			item.Node_id = &node
		}
		out = append(out, item)
	}
	return out
}

func crystalState(value string) *qlutchapi.CrystalState {
	switch qlutchapi.CrystalState(value) {
	case qlutchapi.CrystalStateUnlearned, qlutchapi.CrystalStateDusty, qlutchapi.CrystalStateHalfCleared, qlutchapi.CrystalStateMastered:
		state := qlutchapi.CrystalState(value)
		return &state
	default:
		return nil
	}
}
