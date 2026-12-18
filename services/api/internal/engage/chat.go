package engage

import (
	"context"
	"errors"
	"net/http"
	"sort"
	"strings"
	"time"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"

	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
)

func (s *Service) ListChats(ctx context.Context, accessToken string, limit int, cursor string) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	rows, err := s.store.Conversations(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	sort.Slice(rows, func(i, j int) bool {
		if rows[i].UpdatedAt.Equal(rows[j].UpdatedAt) {
			return rows[i].ID > rows[j].ID
		}
		return rows[i].UpdatedAt.After(rows[j].UpdatedAt)
	})
	items := make([]qlutchapi.ChatSummary, 0, len(rows))
	for _, row := range rows {
		items = append(items, qlutchapi.ChatSummary{
			Conversation_id: row.ID,
			Title:           row.Title,
			Preview:         row.Preview,
			Updated_at:      row.UpdatedAt.Format(time.RFC3339),
		})
	}
	page, next, bad := pageIDs(items, limit, cursor, func(item qlutchapi.ChatSummary) string { return item.Conversation_id })
	if bad {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if page == nil {
		page = []qlutchapi.ChatSummary{}
	}
	return s.marshal(http.StatusOK, qlutchapi.ChatList{Items: page, Next_cursor: next})
}

func (s *Service) ListMessages(ctx context.Context, accessToken, conversationID string, limit int, cursor string) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownChat(ctx, account.UserID, conversationID); err != nil {
		return Result{Err: err}
	}
	rows, err := s.store.Messages(ctx, conversationID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	sort.Slice(rows, func(i, j int) bool {
		if rows[i].SentAt.Equal(rows[j].SentAt) {
			return rows[i].ID < rows[j].ID
		}
		return rows[i].SentAt.Before(rows[j].SentAt)
	})
	items := make([]qlutchapi.ChatMessage, 0, len(rows))
	for _, row := range rows {
		items = append(items, messageView(row))
	}
	page, next, bad := pageIDs(items, limit, cursor, func(item qlutchapi.ChatMessage) string { return item.Message_id })
	if bad {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if page == nil {
		page = []qlutchapi.ChatMessage{}
	}
	return s.marshal(http.StatusOK, qlutchapi.ChatMessageList{Items: page, Next_cursor: next})
}

type messageBody struct {
	Kind string `json:"kind"`
	Body string `json:"body"`
}

func (s *Service) SendMessage(ctx context.Context, accessToken, key, conversationID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "chat-message", key, raw)
	if done {
		return replay
	}
	var body messageBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "chat-message", key, hash, Result{Err: err})
	}
	body.Body = strings.TrimSpace(body.Body)
	if body.Body == "" || (body.Kind != string(qlutchapi.ChatMessageKindText) && body.Kind != string(qlutchapi.ChatMessageKindFormula)) {
		return s.remember(ctx, account.UserID, "chat-message", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	chat, err := s.ownChat(ctx, account.UserID, conversationID)
	if err != nil {
		return s.remember(ctx, account.UserID, "chat-message", key, hash, Result{Err: err})
	}
	now := s.clock()
	item := message{
		ID: newID("msg_"), ConversationID: conversationID, Kind: body.Kind, Body: body.Body,
		SenderID: account.UserID, SentAt: now,
	}
	if saveErr := s.store.SaveMessage(ctx, item); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	chat.Preview = body.Body
	chat.UpdatedAt = now
	if saveErr := s.store.SaveConversation(ctx, *chat); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.remember(ctx, account.UserID, "chat-message", key, hash, s.marshal(http.StatusCreated, messageView(item)))
}

type quizBody struct {
	Scope  string  `json:"scope"`
	PackID *string `json:"pack_id"`
	Topic  *string `json:"topic"`
}

func (s *Service) CreateQuiz(ctx context.Context, accessToken, key, conversationID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "chat-quiz", key, raw)
	if done {
		return replay
	}
	var body quizBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "chat-quiz", key, hash, Result{Err: err})
	}
	if _, err := s.ownChat(ctx, account.UserID, conversationID); err != nil {
		return s.remember(ctx, account.UserID, "chat-quiz", key, hash, Result{Err: err})
	}
	view := qlutchapi.ChatQuiz{
		Quiz_id: newID("quiz_"), Conversation_id: conversationID, Scope: qlutchapi.ChatQuizScope(body.Scope),
	}
	switch body.Scope {
	case string(qlutchapi.ChatQuizScopePack):
		if body.PackID == nil || *body.PackID == "" {
			return s.remember(ctx, account.UserID, "chat-quiz", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		}
		if _, err := s.owned(ctx, account.UserID, *body.PackID); err != nil {
			return s.remember(ctx, account.UserID, "chat-quiz", key, hash, Result{Err: err})
		}
		view.Pack_id = body.PackID
	case string(qlutchapi.ChatQuizScopeTopic):
		if body.Topic == nil || strings.TrimSpace(*body.Topic) == "" {
			return s.remember(ctx, account.UserID, "chat-quiz", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		}
		topic := strings.TrimSpace(*body.Topic)
		view.Topic = &topic
	default:
		return s.remember(ctx, account.UserID, "chat-quiz", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if err := s.store.SaveQuiz(ctx, quiz{
		ID: view.Quiz_id, ConversationID: conversationID, Scope: body.Scope,
		PackID: deref(view.Pack_id), Topic: deref(view.Topic),
	}); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.remember(ctx, account.UserID, "chat-quiz", key, hash, s.marshal(http.StatusCreated, view))
}

type chatShareBody struct {
	PackID     string `json:"pack_id"`
	Permission string `json:"permission"`
}

func (s *Service) SharePackInChat(ctx context.Context, accessToken, key, conversationID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "chat-pack-share", key, raw)
	if done {
		return replay
	}
	var body chatShareBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "chat-pack-share", key, hash, Result{Err: err})
	}
	if body.Permission != string(qlutchapi.PackPermissionView) && body.Permission != string(qlutchapi.PackPermissionEdit) {
		return s.remember(ctx, account.UserID, "chat-pack-share", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if _, err := s.ownChat(ctx, account.UserID, conversationID); err != nil {
		return s.remember(ctx, account.UserID, "chat-pack-share", key, hash, Result{Err: err})
	}
	if _, err := s.owned(ctx, account.UserID, body.PackID); err != nil {
		return s.remember(ctx, account.UserID, "chat-pack-share", key, hash, Result{Err: err})
	}
	id := newID("cshare_")
	if err := s.store.SaveChatPackShare(ctx, chatPackShare{
		ID: id, ConversationID: conversationID, PackID: body.PackID, Permission: body.Permission,
	}); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.remember(ctx, account.UserID, "chat-pack-share", key, hash, s.marshal(http.StatusCreated, qlutchapi.ChatPackShare{
		Share_id: id, Conversation_id: conversationID, Pack_id: body.PackID, Permission: qlutchapi.PackPermission(body.Permission),
	}))
}

type uploadBody struct {
	Kind        string  `json:"kind"`
	ContentType string  `json:"content_type"`
	ByteSize    int64   `json:"byte_size"`
	Filename    *string `json:"filename"`
}

func (s *Service) AttachmentUpload(ctx context.Context, accessToken, key, conversationID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "chat-upload", key, raw)
	if done {
		return replay
	}
	var body uploadBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "chat-upload", key, hash, Result{Err: err})
	}
	if err := mediaError(body.Kind, body.ContentType, body.ByteSize); err != nil {
		return s.remember(ctx, account.UserID, "chat-upload", key, hash, Result{Err: err})
	}
	if body.Filename != nil && !validFilename(*body.Filename) {
		return s.remember(ctx, account.UserID, "chat-upload", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if _, err := s.ownChat(ctx, account.UserID, conversationID); err != nil {
		return s.remember(ctx, account.UserID, "chat-upload", key, hash, Result{Err: err})
	}
	id := newID("att_")
	objectKey := "chat/" + id
	uploadURL, headers, expires, err := s.blobs.PresignPut(ctx, objectKey, body.ContentType)
	if err != nil || uploadURL == "" || expires < 1 {
		return Result{Err: codeErr("INTERNAL")}
	}
	filename := ""
	if body.Filename != nil {
		filename = *body.Filename
	}
	if saveErr := s.store.SaveAttachment(ctx, attachment{
		ID: id, ConversationID: conversationID, UserID: account.UserID, Kind: body.Kind,
		ContentType: body.ContentType, ByteSize: body.ByteSize, Filename: filename, ObjectKey: objectKey,
	}); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if headers == nil {
		headers = map[string]string{}
	}
	return s.remember(ctx, account.UserID, "chat-upload", key, hash, s.marshal(http.StatusCreated, qlutchapi.ChatAttachmentUpload{
		Attachment_id: id, Upload_url: uploadURL, Upload_method: "PUT", Upload_headers: headers, Expires_in: expires,
	}))
}

type attachBody struct {
	AttachmentID string `json:"attachment_id"`
}

func (s *Service) Attach(ctx context.Context, accessToken, key, conversationID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "chat-attach", key, raw)
	if done {
		return replay
	}
	var body attachBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "chat-attach", key, hash, Result{Err: err})
	}
	if body.AttachmentID == "" {
		return s.remember(ctx, account.UserID, "chat-attach", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if _, err := s.ownChat(ctx, account.UserID, conversationID); err != nil {
		return s.remember(ctx, account.UserID, "chat-attach", key, hash, Result{Err: err})
	}
	item, err := s.store.Attachment(ctx, body.AttachmentID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if item == nil || item.UserID != account.UserID || item.ConversationID != conversationID {
		return s.remember(ctx, account.UserID, "chat-attach", key, hash, Result{Err: codeErr("NOT_FOUND")})
	}
	size, found, statErr := s.blobs.Stat(ctx, item.ObjectKey)
	if statErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if !found || size < 1 {
		return s.remember(ctx, account.UserID, "chat-attach", key, hash, Result{Err: codeErr("VALIDATION_MATERIAL_NOT_UPLOADED")})
	}
	return s.remember(ctx, account.UserID, "chat-attach", key, hash, s.marshal(http.StatusCreated, qlutchapi.ChatAttachmentAttached{}))
}

type dailyBody struct {
	Enabled *bool   `json:"enabled"`
	PackID  *string `json:"pack_id"`
}

func (s *Service) DailyQuiz(ctx context.Context, accessToken, key, conversationID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "chat-daily", key, raw)
	if done {
		return replay
	}
	var body dailyBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "chat-daily", key, hash, Result{Err: err})
	}
	if body.Enabled == nil {
		return s.remember(ctx, account.UserID, "chat-daily", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if _, err := s.ownChat(ctx, account.UserID, conversationID); err != nil {
		return s.remember(ctx, account.UserID, "chat-daily", key, hash, Result{Err: err})
	}
	packID := ""
	if body.PackID != nil {
		packID = *body.PackID
		if packID == "" {
			return s.remember(ctx, account.UserID, "chat-daily", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		}
		if _, err := s.owned(ctx, account.UserID, packID); err != nil {
			return s.remember(ctx, account.UserID, "chat-daily", key, hash, Result{Err: err})
		}
	}
	if err := s.store.SaveDaily(ctx, dailyQuiz{ConversationID: conversationID, Enabled: *body.Enabled, PackID: packID}); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	view := qlutchapi.ChatDailyQuiz{Conversation_id: conversationID, Enabled: *body.Enabled}
	if packID != "" {
		view.Pack_id = &packID
	}
	return s.remember(ctx, account.UserID, "chat-daily", key, hash, s.marshal(http.StatusOK, view))
}

type giftBody struct {
	Kind     string `json:"kind"`
	Quantity int64  `json:"quantity"`
}

func (s *Service) Gift(ctx context.Context, accessToken, key, conversationID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "chat-gift", key, raw)
	if done {
		return replay
	}
	var body giftBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "chat-gift", key, hash, Result{Err: err})
	}
	if body.Kind != string(qlutchapi.ChatGiftKindSuperHeart) || body.Quantity < 1 {
		return s.remember(ctx, account.UserID, "chat-gift", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if _, err := s.ownChat(ctx, account.UserID, conversationID); err != nil {
		return s.remember(ctx, account.UserID, "chat-gift", key, hash, Result{Err: err})
	}
	unit := s.giftUnit
	spent := unit * body.Quantity
	if unit > 0 && spent/unit != body.Quantity {
		return s.remember(ctx, account.UserID, "chat-gift", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if spent > 0 {
		if spent > int64(int(^uint(0)>>1)) {
			return s.remember(ctx, account.UserID, "chat-gift", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		}
		if _, err := s.know.SpendEconomyCoins(ctx, account.UserID, int(spent), "chat.gift", "chat-gift:"+key); err != nil {
			if errors.Is(err, knowledge.ErrInsufficientCoins) {
				return s.remember(ctx, account.UserID, "chat-gift", key, hash, Result{Err: codeErr("WALLET_INSUFFICIENT_COINS")})
			}
			return Result{Err: codeErr("INTERNAL")}
		}
	}
	id := newID("gift_")
	if err := s.store.SaveGift(ctx, gift{
		ID: id, ConversationID: conversationID, Kind: body.Kind, Quantity: body.Quantity, CoinsSpent: spent,
	}); err != nil {
		if spent > 0 {
			if _, refundErr := s.know.GrantEconomyCoins(ctx, account.UserID, int(spent), "chat.gift_refund", "chat-gift:"+key+":refund"); refundErr != nil {
				return Result{Err: codeErr("INTERNAL")}
			}
		}
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.remember(ctx, account.UserID, "chat-gift", key, hash, s.marshal(http.StatusCreated, qlutchapi.ChatGift{
		Gift_id: id, Kind: qlutchapi.ChatGiftKindSuperHeart, Quantity: body.Quantity, Coins_spent: spent,
	}))
}

func (s *Service) ownChat(ctx context.Context, userID, conversationID string) (*conversation, *Error) {
	if conversationID == "" {
		return nil, codeErr("NOT_FOUND")
	}
	item, err := s.store.Conversation(ctx, conversationID)
	if err != nil {
		return nil, codeErr("INTERNAL")
	}
	if item == nil || item.UserID != userID {
		return nil, codeErr("NOT_FOUND")
	}
	return item, nil
}

func messageView(item message) qlutchapi.ChatMessage {
	return qlutchapi.ChatMessage{
		Message_id: item.ID, Conversation_id: item.ConversationID, Kind: qlutchapi.ChatMessageKind(item.Kind),
		Body: item.Body, Sent_at: item.SentAt.Format(time.RFC3339), Sender_account_id: item.SenderID,
	}
}

func deref(value *string) string {
	if value == nil {
		return ""
	}
	return *value
}

func mediaError(kind, contentType string, size int64) *Error {
	if size < 1 {
		return codeErr("VALIDATION_MISSING_FIELD")
	}
	if size > maxFileBytes {
		return codeErr("VALIDATION_MEDIA_TOO_LARGE")
	}
	allowed := fileTypes
	if kind == string(qlutchapi.ChatAttachmentKindImage) {
		allowed = imageTypes
	} else if kind != string(qlutchapi.ChatAttachmentKindFile) {
		return codeErr("VALIDATION_MISSING_FIELD")
	}
	if _, ok := allowed[contentType]; !ok {
		return codeErr("VALIDATION_UNSUPPORTED_MEDIA")
	}
	return nil
}

func validFilename(name string) bool {
	if name == "" || len([]rune(name)) > 255 {
		return false
	}
	if strings.ContainsAny(name, `/\\`) || strings.Contains(name, "..") {
		return false
	}
	for _, r := range name {
		if r < 0x20 || r == 0x7f {
			return false
		}
	}
	return true
}

var imageTypes = map[string]struct{}{
	"image/jpeg": {}, "image/png": {}, "image/webp": {}, "image/heic": {}, "image/heif": {},
}

var fileTypes = map[string]struct{}{
	"application/pdf":    {},
	"text/plain":         {},
	"application/msword": {},
	"application/vnd.openxmlformats-officedocument.wordprocessingml.document":   {},
	"application/vnd.ms-powerpoint":                                             {},
	"application/vnd.openxmlformats-officedocument.presentationml.presentation": {},
	"image/jpeg": {}, "image/png": {}, "image/webp": {}, "image/heic": {}, "image/heif": {},
}
