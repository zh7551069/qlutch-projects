package live

import (
	"context"
	"encoding/json"
	"strings"
)

func (s *Service) PostMessage(ctx context.Context, token, roomID string, raw []byte) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil { return Result{Err: aerr} }
	var body struct { Text string "json:\"text\"" }
	_ = json.Unmarshal(raw, &body)
	body.Text = strings.TrimSpace(body.Text)
	if body.Text == "" { return Result{Err: codeErr("VALIDATION_MISSING_FIELD")} }
	if len([]rune(body.Text)) > 500 { rr := []rune(body.Text); body.Text = string(rr[:500]) }
	s.mu.Lock(); defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil { return Result{Err: codeErr("NOT_FOUND")} }
	pl := r.players[account.UserID]
	if pl == nil || !pl.Online { return Result{Err: codeErr("CONFLICT")} }
	msg := ChatMessage{ID: newID("m_"), UserID: account.UserID, Name: pl.Name, Kind: "text", Text: body.Text, AtMS: s.now().UnixMilli()}
	r.messages = append(r.messages, msg)
	if len(r.messages) > 200 { r.messages = r.messages[len(r.messages)-200:] }
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}

func (s *Service) PostReaction(ctx context.Context, token, roomID string, raw []byte) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil { return Result{Err: aerr} }
	var body struct { Emoji string "json:\"emoji\"" }
	_ = json.Unmarshal(raw, &body)
	body.Emoji = strings.TrimSpace(body.Emoji)
	if body.Emoji == "" { return Result{Err: codeErr("VALIDATION_MISSING_FIELD")} }
	s.mu.Lock(); defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil { return Result{Err: codeErr("NOT_FOUND")} }
	pl := r.players[account.UserID]
	if pl == nil || !pl.Online { return Result{Err: codeErr("CONFLICT")} }
	ev := ReactionEvent{ID: newID("rx_"), UserID: account.UserID, Name: pl.Name, Emoji: body.Emoji, AtMS: s.now().UnixMilli()}
	r.reactions = append(r.reactions, ev)
	if len(r.reactions) > 100 { r.reactions = r.reactions[len(r.reactions)-100:] }
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}
