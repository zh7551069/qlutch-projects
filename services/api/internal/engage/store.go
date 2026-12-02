package engage

import (
	"context"
	"time"
)

type profile struct {
	PackID   string
	UserID   string
	Title    string
	Color    string
	Archived bool
	MovedTo  string
}

type directoryPack struct {
	PackID    string
	Title     string
	Color     string
	CardCount int
	Badges    []string
	LevelID   string
	SubjectID string
	SchoolID  string
}

type studyGroup struct {
	ID               string
	UserID           string
	Name             string
	Private          bool
	MembersCanInvite bool
	MembersCanSpeak  bool
}

type conversation struct {
	ID        string
	UserID    string
	Title     string
	Preview   string
	UpdatedAt time.Time
}

type message struct {
	ID             string
	ConversationID string
	Kind           string
	Body           string
	SenderID       string
	SentAt         time.Time
}

type packShare struct {
	ID         string
	UserID     string
	PackID     string
	Permission string
}

type chatPackShare struct {
	ID             string
	ConversationID string
	PackID         string
	Permission     string
}

type socialInvite struct {
	ID      string
	UserID  string
	Invitee string
}

type greeting struct {
	ID     string
	UserID string
	PeerID string
}

type quiz struct {
	ID             string
	ConversationID string
	Scope          string
	PackID         string
	Topic          string
}

type attachment struct {
	ID             string
	ConversationID string
	UserID         string
	Kind           string
	ContentType    string
	ByteSize       int64
	Filename       string
	ObjectKey      string
}

type dailyQuiz struct {
	ConversationID string
	Enabled        bool
	PackID         string
}

type gift struct {
	ID             string
	ConversationID string
	Kind           string
	Quantity       int64
	CoinsSpent     int64
}

type inviteLink struct {
	UserID    string
	URL       string
	QRPayload string
}

type idemRow struct {
	Hash    [32]byte
	Status  int
	Body    []byte
	ErrCode string
	Expires time.Time
}

// Store keeps catalog profiles and chat submissions. Pack bytes stay on the knowledge blob store.
type Store interface {
	SaveProfile(ctx context.Context, item profile) error
	Profile(ctx context.Context, packID string) (*profile, error)

	SaveDirectory(ctx context.Context, official bool, item directoryPack) error
	ListDirectory(ctx context.Context, official bool) ([]directoryPack, error)

	SaveGroup(ctx context.Context, item studyGroup) error
	SaveConversation(ctx context.Context, item conversation) error
	Conversations(ctx context.Context, userID string) ([]conversation, error)
	Conversation(ctx context.Context, id string) (*conversation, error)

	SaveMessage(ctx context.Context, item message) error
	Messages(ctx context.Context, conversationID string) ([]message, error)

	SavePackShare(ctx context.Context, item packShare) error
	SaveChatPackShare(ctx context.Context, item chatPackShare) error
	SaveInvite(ctx context.Context, item socialInvite) error
	SaveGreeting(ctx context.Context, item greeting) error
	SaveQuiz(ctx context.Context, item quiz) error
	SaveAttachment(ctx context.Context, item attachment) error
	Attachment(ctx context.Context, id string) (*attachment, error)
	SaveDaily(ctx context.Context, item dailyQuiz) error
	SaveGift(ctx context.Context, item gift) error
	InviteLink(ctx context.Context, userID string) (*inviteLink, error)
	SaveInviteLink(ctx context.Context, item inviteLink) error

	SaveIdempotency(ctx context.Context, userID, op, key string, row idemRow) error
	FindIdempotency(ctx context.Context, userID, op, key string, now time.Time) (*idemRow, error)
}
