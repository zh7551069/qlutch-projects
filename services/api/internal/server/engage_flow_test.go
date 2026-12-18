package server

import (
	"context"
	"net/http"
	"strings"
	"testing"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"

	"github.com/zh7551069/qlutch-projects/services/api/internal/engage"
	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
)

func TestEngageCatalogPackWritesAndChat(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800091101")
	h.onboard(t, access)
	if !h.ident.TestingSetFirstPack(context.Background(), userID, true) {
		t.Fatal("missing user")
	}
	meta := qlutchapi.CallMeta{Bearer: access}

	named := h.raw(t, http.MethodPost, "/v1/knowledge/packs", `{"title":"金字塔原理","color":"#7ED957"}`, "", access)
	if named.StatusCode != http.StatusBadRequest || !strings.Contains(named.Body.String(), "VALIDATION_MISSING_FIELD") {
		t.Fatalf("named empty-pack post = %d %s", named.StatusCode, named.Body.String())
	}

	empty, err := h.client.ListMyKnowledgeCatalog(context.Background(), nil, nil, meta)
	if err != nil || empty.StatusCode != http.StatusOK || len(empty.Body.Items) != 0 || strings.Contains(string(empty.Raw), "金字塔原理") {
		t.Fatalf("empty catalog = %v %d %s", err, empty.StatusCode, empty.Raw)
	}

	created := h.createPack(t, access)
	if created.StatusCode != http.StatusCreated {
		t.Fatalf("pack = %d", created.StatusCode)
	}
	packID := created.Body.Pack_id
	listed, err := h.client.ListMyKnowledgeCatalog(context.Background(), nil, nil, meta)
	if err != nil || listed.StatusCode != http.StatusOK || len(listed.Body.Items) != 1 {
		t.Fatalf("mine = %v %d %s", err, listed.StatusCode, listed.Raw)
	}
	row := listed.Body.Items[0]
	if row.Pack_id != packID || row.Card_count != 0 || row.Exam_point_count != 0 || !engage.IsPackAccent(row.Color) || row.Pack_id == "" {
		t.Fatalf("row = %+v", row)
	}
	reopened, err := h.client.ListMyKnowledgeCatalog(context.Background(), nil, nil, meta)
	if err != nil || reopened.StatusCode != http.StatusOK || len(reopened.Body.Items) != 1 || reopened.Body.Items[0].Color != row.Color {
		t.Fatalf("reopen color = %v %d %+v", err, reopened.StatusCode, reopened.Body.Items)
	}
	bare, err := h.know.CreateOwnedPack(context.Background(), userID)
	if err != nil || bare == "" {
		t.Fatalf("bare pack = %s %v", bare, err)
	}
	withBare, err := h.client.ListMyKnowledgeCatalog(context.Background(), nil, nil, meta)
	if err != nil || withBare.StatusCode != http.StatusOK || len(withBare.Body.Items) != 2 {
		t.Fatalf("bare catalog = %v %d %+v", err, withBare.StatusCode, withBare.Body.Items)
	}
	for _, item := range withBare.Body.Items {
		if item.Pack_id == bare && item.Color != "#6C5CE7" {
			t.Fatalf("uncolored pack = %+v", item)
		}
		if item.Pack_id == packID && item.Color != row.Color {
			t.Fatalf("created color changed = %+v", item)
		}
	}
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "第1章 绪论", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "p1", ParentID: "ch", Kind: "point", Title: "点1", Position: 2},
		{ID: "p2", ParentID: "ch", Kind: "point", Title: "点2", Position: 3, PracticeCardCount: 0},
	}); err != nil {
		t.Fatal(err)
	}
	counted, err := h.client.ListMyKnowledgeCatalog(context.Background(), nil, nil, meta)
	if err != nil || counted.StatusCode != http.StatusOK {
		t.Fatalf("counted catalog = %v %d %s", err, counted.StatusCode, counted.Raw)
	}
	var countedRow qlutchapi.CatalogPack
	foundCounted := false
	for _, item := range counted.Body.Items {
		if item.Pack_id == packID {
			countedRow = item
			foundCounted = true
		}
	}
	if !foundCounted || countedRow.Exam_point_count != 2 || countedRow.Card_count != 0 || countedRow.Title != "第1章 绪论" || countedRow.Color != row.Color {
		t.Fatalf("exam points = %+v", counted.Body.Items)
	}

	updated, err := h.client.UpdateKnowledgePack(context.Background(), packID, "edit-1", qlutchapi.KnowledgePackUpdateRequest{
		Title: "金字塔原理", Color: "#7ED957",
	}, meta)
	if err != nil || updated.StatusCode != http.StatusOK || updated.Body.Title != "金字塔原理" || updated.Body.Color != "#7ED957" || updated.Body.Card_count != 0 {
		t.Fatalf("update = %v %d %+v", err, updated.StatusCode, updated.Body)
	}
	badColor, err := h.client.UpdateKnowledgePack(context.Background(), packID, "edit-bad", qlutchapi.KnowledgePackUpdateRequest{
		Title: "金字塔原理", Color: "green",
	}, meta)
	if err != nil || badColor.StatusCode != http.StatusBadRequest {
		t.Fatalf("color = %v %d", err, badColor.StatusCode)
	}

	otherAccess, _, _ := h.register(t, "13800091102")
	hidden, err := h.client.UpdateKnowledgePack(context.Background(), packID, "edit-other", qlutchapi.KnowledgePackUpdateRequest{
		Title: "别人的", Color: "#7ED957",
	}, qlutchapi.CallMeta{Bearer: otherAccess})
	if err != nil || hidden.StatusCode != http.StatusNotFound || !strings.Contains(string(hidden.Raw), "NOT_FOUND") {
		t.Fatalf("other = %v %d %s", err, hidden.StatusCode, hidden.Raw)
	}

	shared, err := h.client.CreateKnowledgePackShare(context.Background(), packID, "share-1", qlutchapi.KnowledgePackShareRequest{
		Permission: qlutchapi.PackPermissionView,
	}, meta)
	if err != nil || shared.StatusCode != http.StatusCreated || shared.Body.Permission != qlutchapi.PackPermissionView || shared.Body.Pack_id != packID {
		t.Fatalf("share = %v %d %+v", err, shared.StatusCode, shared.Body)
	}
	again, err := h.client.CreateKnowledgePackShare(context.Background(), packID, "share-1", qlutchapi.KnowledgePackShareRequest{
		Permission: qlutchapi.PackPermissionView,
	}, meta)
	if err != nil || again.StatusCode != http.StatusCreated || again.Body.Share_id != shared.Body.Share_id {
		t.Fatalf("share replay = %v %+v", err, again.Body)
	}

	target := h.createPack(t, access)
	moved, err := h.client.MoveKnowledgePack(context.Background(), packID, "move-1", qlutchapi.KnowledgePackMoveRequest{
		Target_pack_id: target.Body.Pack_id,
	}, meta)
	if err != nil || moved.StatusCode != http.StatusOK || moved.Body.Target_pack_id != target.Body.Pack_id {
		t.Fatalf("move = %v %d %+v", err, moved.StatusCode, moved.Body)
	}
	missingMove, err := h.client.MoveKnowledgePack(context.Background(), packID, "move-missing", qlutchapi.KnowledgePackMoveRequest{
		Target_pack_id: "pack_missing",
	}, meta)
	if err != nil || missingMove.StatusCode != http.StatusNotFound {
		t.Fatalf("missing move = %v %d", err, missingMove.StatusCode)
	}

	copied, err := h.client.CopyKnowledgePack(context.Background(), packID, "copy-1", meta)
	if err != nil || copied.StatusCode != http.StatusCreated || copied.Body.Title != "「金字塔原理」副本" || copied.Body.Pack_id == packID || copied.Body.Card_count != 0 {
		t.Fatalf("copy = %v %d %+v", err, copied.StatusCode, copied.Body)
	}
	mine, err := h.client.ListMyKnowledgeCatalog(context.Background(), nil, nil, meta)
	if err != nil || len(mine.Body.Items) != 4 {
		t.Fatalf("after copy = %v %+v", err, mine.Body.Items)
	}

	archived, err := h.client.ArchiveKnowledgePack(context.Background(), packID, "archive-1", meta)
	if err != nil || archived.StatusCode != http.StatusOK || !archived.Body.Archived || archived.Body.Pack_id != packID {
		t.Fatalf("archive = %v %d %+v", err, archived.StatusCode, archived.Body)
	}
	after, err := h.client.ListMyKnowledgeCatalog(context.Background(), nil, nil, meta)
	if err != nil {
		t.Fatal(err)
	}
	for _, item := range after.Body.Items {
		if item.Pack_id == packID {
			t.Fatalf("archived pack still listed: %+v", after.Body.Items)
		}
	}

	filters, err := h.client.ListKnowledgeCatalogFilters(context.Background(), meta)
	if err != nil || filters.StatusCode != http.StatusOK || len(filters.Body.Schools) != 6 {
		t.Fatalf("filters = %v %d %+v", err, filters.StatusCode, filters.Body.Schools)
	}
	var hku, ymca bool
	for _, school := range filters.Body.Schools {
		if school.Name == "The University of Hong Kong (HKU)" {
			hku = school.Street == nil && school.Classmate_count != nil && *school.Classmate_count == 542
		}
		if school.Name == "YMCA of Hong Kong Christian College" {
			ymca = school.Street != nil && *school.Street == "Chung Yat Street" && school.Classmate_count == nil
		}
	}
	if !hku || !ymca {
		t.Fatalf("schools = %+v", filters.Body.Schools)
	}
	if err := h.srv.Engage().TestingSeedDirectory(false, engageDirectory("pub_bio", "biology")); err != nil {
		t.Fatal(err)
	}
	if err := h.srv.Engage().TestingSeedDirectory(true, engageDirectory("off_bio", "biology")); err != nil {
		t.Fatal(err)
	}
	subject := "biology"
	public, err := h.client.ListPublicKnowledgeCatalog(context.Background(), nil, nil, nil, &subject, nil, meta)
	if err != nil || public.StatusCode != http.StatusOK || len(public.Body.Items) != 1 || public.Body.Items[0].Card_count != 4 || public.Body.Items[0].Exam_point_count != 0 {
		t.Fatalf("public = %v %d %+v", err, public.StatusCode, public.Body.Items)
	}
	otherSubject := "chemistry"
	none, err := h.client.ListPublicKnowledgeCatalog(context.Background(), nil, nil, nil, &otherSubject, nil, meta)
	if err != nil || none.StatusCode != http.StatusOK || len(none.Body.Items) != 0 {
		t.Fatalf("filtered public = %v %+v", err, none.Body.Items)
	}
	official, err := h.client.ListOfficialKnowledgeCatalog(context.Background(), nil, nil, meta)
	if err != nil || len(official.Body.Items) != 1 || official.Body.Items[0].Pack_id != "off_bio" {
		t.Fatalf("official = %v %+v", err, official.Body.Items)
	}

	group, err := h.client.CreateStudyGroup(context.Background(), "group-1", qlutchapi.StudyGroupCreateRequest{
		Private: true, Members_can_invite: true, Members_can_speak: false,
	}, meta)
	if err != nil || group.StatusCode != http.StatusCreated || group.Body.Study_group_id == "" || !group.Body.Private || group.Body.Members_can_speak {
		t.Fatalf("group = %v %d %+v", err, group.StatusCode, group.Body)
	}
	chats, err := h.client.ListChats(context.Background(), nil, nil, meta)
	if err != nil || len(chats.Body.Items) != 1 || chats.Body.Items[0].Title != "学习组" {
		t.Fatalf("chats = %v %+v", err, chats.Body.Items)
	}
	conversationID := chats.Body.Items[0].Conversation_id
	sent, err := h.client.CreateChatMessage(context.Background(), conversationID, "msg-1", qlutchapi.ChatMessageCreateRequest{
		Kind: qlutchapi.ChatMessageKindText, Body: "在忙啥呢",
	}, meta)
	if err != nil || sent.StatusCode != http.StatusCreated || sent.Body.Body != "在忙啥呢" || sent.Body.Sender_account_id != userID {
		t.Fatalf("send = %v %d %+v", err, sent.StatusCode, sent.Body)
	}
	retried, err := h.client.CreateChatMessage(context.Background(), conversationID, "msg-1", qlutchapi.ChatMessageCreateRequest{
		Kind: qlutchapi.ChatMessageKindText, Body: "在忙啥呢",
	}, meta)
	if err != nil || retried.Body.Message_id != sent.Body.Message_id {
		t.Fatalf("retry = %v %+v", err, retried.Body)
	}
	history, err := h.client.ListChatMessages(context.Background(), conversationID, nil, nil, meta)
	if err != nil || len(history.Body.Items) != 1 || history.Body.Items[0].Message_id != sent.Body.Message_id {
		t.Fatalf("history = %v %+v", err, history.Body.Items)
	}
	formula, err := h.client.CreateChatMessage(context.Background(), conversationID, "msg-formula", qlutchapi.ChatMessageCreateRequest{
		Kind: qlutchapi.ChatMessageKindFormula, Body: "a^2+b^2",
	}, meta)
	if err != nil || formula.StatusCode != http.StatusCreated || formula.Body.Kind != qlutchapi.ChatMessageKindFormula {
		t.Fatalf("formula = %v %d %+v", err, formula.StatusCode, formula.Body)
	}

	quiz, err := h.client.CreateChatQuiz(context.Background(), conversationID, "quiz-1", qlutchapi.ChatQuizCreateRequest{
		Scope: qlutchapi.ChatQuizScopePack, Pack_id: &target.Body.Pack_id,
	}, meta)
	if err != nil || quiz.StatusCode != http.StatusCreated || quiz.Body.Scope != qlutchapi.ChatQuizScopePack {
		t.Fatalf("quiz = %v %d %+v", err, quiz.StatusCode, quiz.Body)
	}
	cards, err := h.client.ListKnowledgePackPracticeCards(context.Background(), target.Body.Pack_id, nil, nil, nil, meta)
	if err != nil || cards.StatusCode != http.StatusOK || len(cards.Body.Items) != 0 {
		t.Fatalf("practice cards changed = %v %d %+v", err, cards.StatusCode, cards.Body.Items)
	}

	link, err := h.client.GetSocialInviteLink(context.Background(), meta)
	if err != nil || link.StatusCode != http.StatusOK || link.Body.Url == "" || link.Body.Qr_payload != link.Body.Url {
		t.Fatalf("link = %v %+v", err, link.Body)
	}
	missingInvite, err := h.client.CreateSocialInvite(context.Background(), "invite-missing", qlutchapi.SocialInviteRequest{
		Invitee_account_id: "usr_not_a_person",
	}, meta)
	if err != nil || missingInvite.StatusCode != http.StatusNotFound {
		t.Fatalf("invite = %v %d %s", err, missingInvite.StatusCode, missingInvite.Raw)
	}
	_, _, peer := h.register(t, "13800091103")
	greeted, err := h.client.CreateSocialGreeting(context.Background(), "greet-1", qlutchapi.SocialGreetingRequest{
		Peer_account_id: peer,
	}, meta)
	if err != nil || greeted.StatusCode != http.StatusCreated || greeted.Body.Peer_account_id != peer {
		t.Fatalf("greet = %v %d %+v", err, greeted.StatusCode, greeted.Body)
	}

	upload, err := h.client.CreateChatAttachmentUploadUrl(context.Background(), conversationID, "up-1", qlutchapi.ChatAttachmentUploadRequest{
		Kind: qlutchapi.ChatAttachmentKindFile, Content_type: "text/plain", Byte_size: 4,
	}, meta)
	if err != nil || upload.StatusCode != http.StatusCreated || upload.Body.Upload_method != "PUT" {
		t.Fatalf("upload = %v %d %+v", err, upload.StatusCode, upload.Body)
	}
	earlyAttach, err := h.client.CreateChatAttachment(context.Background(), conversationID, "att-early", qlutchapi.ChatAttachmentCreateRequest{
		Attachment_id: upload.Body.Attachment_id,
	}, meta)
	if err != nil || earlyAttach.StatusCode != http.StatusBadRequest || !strings.Contains(string(earlyAttach.Raw), "VALIDATION_MATERIAL_NOT_UPLOADED") {
		t.Fatalf("early attach = %v %d %s", err, earlyAttach.StatusCode, earlyAttach.Raw)
	}
	h.blobs.Complete(upload.Body.Upload_url, 4)
	attached, err := h.client.CreateChatAttachment(context.Background(), conversationID, "att-1", qlutchapi.ChatAttachmentCreateRequest{
		Attachment_id: upload.Body.Attachment_id,
	}, meta)
	if err != nil || attached.StatusCode != http.StatusCreated {
		t.Fatalf("attach = %v %d %s", err, attached.StatusCode, attached.Raw)
	}

	daily, err := h.client.UpsertChatDailyQuiz(context.Background(), conversationID, "daily-1", qlutchapi.ChatDailyQuizRequest{
		Enabled: true, Pack_id: &target.Body.Pack_id,
	}, meta)
	if err != nil || daily.StatusCode != http.StatusOK || !daily.Body.Enabled || daily.Body.Pack_id == nil || *daily.Body.Pack_id != target.Body.Pack_id {
		t.Fatalf("daily = %v %d %+v", err, daily.StatusCode, daily.Body)
	}

	gift, err := h.client.CreateChatGift(context.Background(), conversationID, "gift-1", qlutchapi.ChatGiftCreateRequest{
		Kind: qlutchapi.ChatGiftKindSuperHeart, Quantity: 5,
	}, meta)
	if err != nil || gift.StatusCode != http.StatusCreated || gift.Body.Coins_spent != 0 || gift.Body.Quantity != 5 {
		t.Fatalf("gift = %v %d %+v", err, gift.StatusCode, gift.Body)
	}
	homeSnap, err := h.client.GetHome(context.Background(), meta)
	if err != nil || homeSnap.Body.Wallet.Coins != 0 {
		t.Fatalf("coins = %v %+v", err, homeSnap.Body.Wallet)
	}
	h.srv.Engage().TestingSetGiftUnit(1)
	short, err := h.client.CreateChatGift(context.Background(), conversationID, "gift-short", qlutchapi.ChatGiftCreateRequest{
		Kind: qlutchapi.ChatGiftKindSuperHeart, Quantity: 2,
	}, meta)
	if err != nil || short.StatusCode != http.StatusConflict || !strings.Contains(string(short.Raw), "WALLET_INSUFFICIENT_COINS") {
		t.Fatalf("short = %v %d %s", err, short.StatusCode, short.Raw)
	}
	if err := h.know.TestingSetEconomyCoins(context.Background(), userID, 10); err != nil {
		t.Fatal(err)
	}
	paid, err := h.client.CreateChatGift(context.Background(), conversationID, "gift-paid", qlutchapi.ChatGiftCreateRequest{
		Kind: qlutchapi.ChatGiftKindSuperHeart, Quantity: 2,
	}, meta)
	if err != nil || paid.StatusCode != http.StatusCreated || paid.Body.Coins_spent != 2 {
		t.Fatalf("paid = %v %d %+v", err, paid.StatusCode, paid.Body)
	}
	wallet := h.raw(t, http.MethodGet, "/v1/economy/wallet", "", "", access)
	if wallet.StatusCode != http.StatusOK || !strings.Contains(wallet.Body.String(), `"coins":8`) {
		t.Fatalf("economy wallet = %d %s", wallet.StatusCode, wallet.Body)
	}
	homeAfter, err := h.client.GetHome(context.Background(), meta)
	if err != nil || homeAfter.Body.Wallet.Coins != 0 {
		t.Fatalf("home aggregate stays separate: %v %+v", err, homeAfter.Body.Wallet)
	}
}

func engageDirectory(id, subject string) engage.DirectorySeed {
	return engage.DirectorySeed{
		PackID: id, Title: id, Color: "#3CB44B", CardCount: 4,
		Badges: []string{"生物"}, SubjectID: subject,
	}
}
