package home

import (
	"context"
	"errors"
	"time"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// Service reads the home aggregate. Wallet, practice quota, friends,
// continue-cards, and conversations have no product ledger here, so a ready
// learner gets zeros and empty lists for those sections. Those zeros are
// server values, not the Bridge sample 1280 / 还可练 3.
//
// Online challenges use an in-process invite ledger. A card's 10 second window
// starts the first time a successful read includes it. A later read returns
// remaining_seconds from this server clock and, once that value is zero, drops
// the card and records a timeout relay. The ledger stays empty until a test
// seeds an offer: there is still no production write that creates cards.
// Knowledge-pack list GET is package 5 and is not added.
type Service struct {
	ident  *identity.Service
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
	return qlutchapi.HomeSnapshot{
		Server_time: now.Format(time.RFC3339Nano),
		Wallet:      qlutchapi.WalletSummary{Coins: 0},
		Practice:    qlutchapi.PracticeSummary{Remaining_today: 0},
		Social:      qlutchapi.SocialSummary{Friend_count: 0},
		Study_continue: qlutchapi.ItemListStudyContinue{
			Items: []qlutchapi.StudyContinueItem{},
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
			Items: []qlutchapi.KnowledgePackSummary{},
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
