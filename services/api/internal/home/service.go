package home

import (
	"context"
	"time"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// Service reads the home aggregate. Wallet, practice quota, friends, invites,
// continue-cards, and conversations have no ledger in this package, so a ready
// learner gets zeros and empty lists. Those zeros are server values, not the
// Bridge sample 1280 / 还可练 3. Invite timeout relay is package 4 and is not
// implemented here. Knowledge-pack list GET is package 5 and is not added.
type Service struct {
	ident *identity.Service
	now   func() time.Time
}

// New builds the home reader. now may be nil.
func New(ident *identity.Service, now func() time.Time) *Service {
	if now == nil {
		now = time.Now
	}
	return &Service{ident: ident, now: now}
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
	return qlutchapi.HomeSnapshot{
		Server_time: clock().UTC().Format(time.RFC3339),
		Wallet:      qlutchapi.WalletSummary{Coins: 0},
		Practice:    qlutchapi.PracticeSummary{Remaining_today: 0},
		Social:      qlutchapi.SocialSummary{Friend_count: 0},
		Study_continue: qlutchapi.ItemListStudyContinue{
			Items: []qlutchapi.StudyContinueItem{},
		},
		Online_challenges: qlutchapi.ItemListOnlineChallenges{
			Items: []qlutchapi.OnlineChallengeItem{},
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
