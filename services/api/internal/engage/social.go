package engage

import (
	"context"
	"net/http"
	"strings"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"
)

type groupBody struct {
	Name             *string `json:"name"`
	Private          *bool   `json:"private"`
	MembersCanInvite *bool   `json:"members_can_invite"`
	MembersCanSpeak  *bool   `json:"members_can_speak"`
}

func (s *Service) CreateGroup(ctx context.Context, accessToken, key string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "study-group", key, raw)
	if done {
		return replay
	}
	var body groupBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "study-group", key, hash, Result{Err: err})
	}
	if body.Private == nil || body.MembersCanInvite == nil || body.MembersCanSpeak == nil {
		return s.remember(ctx, account.UserID, "study-group", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	name := ""
	if body.Name != nil {
		name = strings.TrimSpace(*body.Name)
	}
	groupID := newID("grp_")
	item := studyGroup{
		ID: groupID, UserID: account.UserID, Name: name,
		Private: *body.Private, MembersCanInvite: *body.MembersCanInvite, MembersCanSpeak: *body.MembersCanSpeak,
	}
	if err := s.store.SaveGroup(ctx, item); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	title := name
	if title == "" {
		title = "学习组"
	}
	now := s.clock()
	if err := s.store.SaveConversation(ctx, conversation{
		ID: newID("cnv_"), UserID: account.UserID, Title: title, Preview: "", UpdatedAt: now,
	}); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	view := qlutchapi.StudyGroup{
		Study_group_id: groupID, Private: item.Private,
		Members_can_invite: item.MembersCanInvite, Members_can_speak: item.MembersCanSpeak,
	}
	if name != "" {
		view.Name = &name
	}
	return s.remember(ctx, account.UserID, "study-group", key, hash, s.marshal(http.StatusCreated, view))
}

func (s *Service) InviteLink(ctx context.Context, accessToken string) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	existing, err := s.store.InviteLink(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if existing == nil {
		url := "https://qlutch.strict-rabbit.com/invite/" + newID("inv_")
		existing = &inviteLink{UserID: account.UserID, URL: url, QRPayload: url}
		if saveErr := s.store.SaveInviteLink(ctx, *existing); saveErr != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
	}
	return s.marshal(http.StatusOK, qlutchapi.SocialInviteLink{Url: existing.URL, Qr_payload: existing.QRPayload})
}

type inviteBody struct {
	Invitee string `json:"invitee_account_id"`
}

func (s *Service) Invite(ctx context.Context, accessToken, key string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "invite", key, raw)
	if done {
		return replay
	}
	var body inviteBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "invite", key, hash, Result{Err: err})
	}
	if body.Invitee == "" {
		return s.remember(ctx, account.UserID, "invite", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if body.Invitee == account.UserID {
		return s.remember(ctx, account.UserID, "invite", key, hash, Result{Err: codeErr("CONFLICT")})
	}
	exists, err := s.identity.AccountExists(ctx, body.Invitee)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if !exists {
		return s.remember(ctx, account.UserID, "invite", key, hash, Result{Err: codeErr("NOT_FOUND")})
	}
	id := newID("ivt_")
	if saveErr := s.store.SaveInvite(ctx, socialInvite{ID: id, UserID: account.UserID, Invitee: body.Invitee}); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.remember(ctx, account.UserID, "invite", key, hash, s.marshal(http.StatusCreated, qlutchapi.SocialInvite{Invite_id: id}))
}

type greetingBody struct {
	Peer string `json:"peer_account_id"`
}

func (s *Service) Greet(ctx context.Context, accessToken, key string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "greeting", key, raw)
	if done {
		return replay
	}
	var body greetingBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "greeting", key, hash, Result{Err: err})
	}
	if body.Peer == "" {
		return s.remember(ctx, account.UserID, "greeting", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if body.Peer == account.UserID {
		return s.remember(ctx, account.UserID, "greeting", key, hash, Result{Err: codeErr("CONFLICT")})
	}
	exists, err := s.identity.AccountExists(ctx, body.Peer)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if !exists {
		return s.remember(ctx, account.UserID, "greeting", key, hash, Result{Err: codeErr("NOT_FOUND")})
	}
	id := newID("grt_")
	if saveErr := s.store.SaveGreeting(ctx, greeting{ID: id, UserID: account.UserID, PeerID: body.Peer}); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.remember(ctx, account.UserID, "greeting", key, hash, s.marshal(http.StatusCreated, qlutchapi.SocialGreeting{
		Greeting_id: id, Peer_account_id: body.Peer,
	}))
}
