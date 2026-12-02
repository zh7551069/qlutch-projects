package engage

import (
	"context"
	"sort"
	"sync"
	"time"
)

type memoryStore struct {
	mu         sync.Mutex
	profiles   map[string]profile
	public     map[string]directoryPack
	official   map[string]directoryPack
	groups     map[string]studyGroup
	chats      map[string]conversation
	messages   map[string][]message
	shares     map[string]packShare
	chatShares map[string]chatPackShare
	invites    map[string]socialInvite
	greetings  map[string]greeting
	quizzes    map[string]quiz
	files      map[string]attachment
	daily      map[string]dailyQuiz
	gifts      map[string]gift
	links      map[string]inviteLink
	idem       map[string]idemRow
}

func newMemoryStore() *memoryStore {
	return &memoryStore{
		profiles:   map[string]profile{},
		public:     map[string]directoryPack{},
		official:   map[string]directoryPack{},
		groups:     map[string]studyGroup{},
		chats:      map[string]conversation{},
		messages:   map[string][]message{},
		shares:     map[string]packShare{},
		chatShares: map[string]chatPackShare{},
		invites:    map[string]socialInvite{},
		greetings:  map[string]greeting{},
		quizzes:    map[string]quiz{},
		files:      map[string]attachment{},
		daily:      map[string]dailyQuiz{},
		gifts:      map[string]gift{},
		links:      map[string]inviteLink{},
		idem:       map[string]idemRow{},
	}
}

func (m *memoryStore) SaveProfile(_ context.Context, item profile) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.profiles[item.PackID] = item
	return nil
}

func (m *memoryStore) Profile(_ context.Context, packID string) (*profile, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	item, ok := m.profiles[packID]
	if !ok {
		return nil, nil
	}
	return &item, nil
}

func (m *memoryStore) SaveDirectory(_ context.Context, official bool, item directoryPack) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if official {
		m.official[item.PackID] = item
		return nil
	}
	m.public[item.PackID] = item
	return nil
}

func (m *memoryStore) ListDirectory(_ context.Context, official bool) ([]directoryPack, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	src := m.public
	if official {
		src = m.official
	}
	out := make([]directoryPack, 0, len(src))
	for _, item := range src {
		out = append(out, item)
	}
	sort.Slice(out, func(i, j int) bool { return out[i].PackID < out[j].PackID })
	return out, nil
}

func (m *memoryStore) SaveGroup(_ context.Context, item studyGroup) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.groups[item.ID] = item
	return nil
}

func (m *memoryStore) SaveConversation(_ context.Context, item conversation) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.chats[item.ID] = item
	return nil
}

func (m *memoryStore) Conversations(_ context.Context, userID string) ([]conversation, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	out := make([]conversation, 0)
	for _, item := range m.chats {
		if item.UserID == userID {
			out = append(out, item)
		}
	}
	sort.Slice(out, func(i, j int) bool {
		if out[i].UpdatedAt.Equal(out[j].UpdatedAt) {
			return out[i].ID > out[j].ID
		}
		return out[i].UpdatedAt.After(out[j].UpdatedAt)
	})
	return out, nil
}

func (m *memoryStore) Conversation(_ context.Context, id string) (*conversation, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	item, ok := m.chats[id]
	if !ok {
		return nil, nil
	}
	return &item, nil
}

func (m *memoryStore) SaveMessage(_ context.Context, item message) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.messages[item.ConversationID] = append(m.messages[item.ConversationID], item)
	return nil
}

func (m *memoryStore) Messages(_ context.Context, conversationID string) ([]message, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	src := m.messages[conversationID]
	out := append([]message(nil), src...)
	sort.Slice(out, func(i, j int) bool {
		if out[i].SentAt.Equal(out[j].SentAt) {
			return out[i].ID < out[j].ID
		}
		return out[i].SentAt.Before(out[j].SentAt)
	})
	return out, nil
}

func (m *memoryStore) SavePackShare(_ context.Context, item packShare) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.shares[item.ID] = item
	return nil
}

func (m *memoryStore) SaveChatPackShare(_ context.Context, item chatPackShare) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.chatShares[item.ID] = item
	return nil
}

func (m *memoryStore) SaveInvite(_ context.Context, item socialInvite) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.invites[item.ID] = item
	return nil
}

func (m *memoryStore) SaveGreeting(_ context.Context, item greeting) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.greetings[item.ID] = item
	return nil
}

func (m *memoryStore) SaveQuiz(_ context.Context, item quiz) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.quizzes[item.ID] = item
	return nil
}

func (m *memoryStore) SaveAttachment(_ context.Context, item attachment) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.files[item.ID] = item
	return nil
}

func (m *memoryStore) Attachment(_ context.Context, id string) (*attachment, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	item, ok := m.files[id]
	if !ok {
		return nil, nil
	}
	return &item, nil
}

func (m *memoryStore) SaveDaily(_ context.Context, item dailyQuiz) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.daily[item.ConversationID] = item
	return nil
}

func (m *memoryStore) SaveGift(_ context.Context, item gift) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.gifts[item.ID] = item
	return nil
}

func (m *memoryStore) InviteLink(_ context.Context, userID string) (*inviteLink, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	item, ok := m.links[userID]
	if !ok {
		return nil, nil
	}
	return &item, nil
}

func (m *memoryStore) SaveInviteLink(_ context.Context, item inviteLink) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.links[item.UserID] = item
	return nil
}

func (m *memoryStore) SaveIdempotency(_ context.Context, userID, op, key string, row idemRow) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.idem[userID+"\n"+op+"\n"+key] = row
	return nil
}

func (m *memoryStore) FindIdempotency(_ context.Context, userID, op, key string, now time.Time) (*idemRow, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	row, ok := m.idem[userID+"\n"+op+"\n"+key]
	if !ok || !row.Expires.After(now) {
		return nil, nil
	}
	return &row, nil
}
