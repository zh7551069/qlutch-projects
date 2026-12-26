package knowledge

import (
	"context"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func TestLearnerHomePacksUseStoredMapsAndSkipUnpracticedPacks(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(knowledgeOptions(ident))
	if err != nil {
		t.Fatal(err)
	}
	practiced, err := know.CreateOwnedPack(ctx, "usr_home")
	if err != nil {
		t.Fatal(err)
	}
	fresh, err := know.CreateOwnedPack(ctx, "usr_home")
	if err != nil {
		t.Fatal(err)
	}
	if err := know.TestingSeedMap(ctx, practiced, []SeedNode{
		{ID: "cat", Kind: "catalog", Title: "量子力学入门", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "力学", Position: 1},
		{ID: "pt-a", ParentID: "ch", Kind: "point", Title: "已掌握", Position: 2, Crystal: crystalMastered},
		{ID: "pt-b", ParentID: "ch", Kind: "point", Title: "进行中", Position: 3, Crystal: crystalHalfCleared},
		{ID: "pt-c", ParentID: "ch", Kind: "point", Title: "未学", Position: 4, Crystal: crystalUnlearned},
	}); err != nil {
		t.Fatal(err)
	}
	if err := know.TestingSeedMap(ctx, fresh, []SeedNode{
		{ID: "cat-2", Kind: "catalog", Title: "刚导入", Position: 0},
		{ID: "ch-2", ParentID: "cat-2", Kind: "chapter", Title: "第一章", Position: 1},
		{ID: "pt-2", ParentID: "ch-2", Kind: "point", Title: "未学点", Position: 2, Crystal: crystalUnlearned},
	}); err != nil {
		t.Fatal(err)
	}

	packs, continues, err := know.LearnerHomePacks(ctx, "usr_home")
	if err != nil {
		t.Fatal(err)
	}
	if len(packs) != 2 {
		t.Fatalf("packs = %+v", packs)
	}
	byID := map[string]HomePack{}
	for _, pack := range packs {
		byID[pack.ID] = pack
	}
	got := byID[practiced]
	if got.Title != "量子力学入门" || !got.MapReady || got.ExamPointCount != 3 {
		t.Fatalf("practiced pack = %+v", got)
	}
	freshPack := byID[fresh]
	if freshPack.Title != "刚导入" || !freshPack.MapReady || freshPack.ExamPointCount != 1 {
		t.Fatalf("fresh pack = %+v", freshPack)
	}
	if len(continues) != 1 {
		t.Fatalf("continues = %+v", continues)
	}
	row := continues[0]
	if row.PackID != practiced || row.Progress != 50 || row.Crystal != crystalHalfCleared || row.Kind != homeContinueKindPack || row.Activity != "刷题卡练习" || row.ResumeID != "" {
		t.Fatalf("continue = %+v", row)
	}
	emptyPacks, emptyContinue, err := know.LearnerHomePacks(ctx, "usr_other")
	if err != nil || len(emptyPacks) != 0 || len(emptyContinue) != 0 {
		t.Fatalf("other = %v %+v %+v", err, emptyPacks, emptyContinue)
	}
}

func TestLearnerHomePacksProgressIsWholeMapAndSessionOnlyResumes(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(knowledgeOptions(ident))
	if err != nil {
		t.Fatal(err)
	}
	packID, err := know.CreateOwnedPack(ctx, "usr_session")
	if err != nil {
		t.Fatal(err)
	}
	if err := know.TestingSeedMap(ctx, packID, []SeedNode{
		{ID: "cat", Kind: "catalog", Title: "英语词汇", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "词汇", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "词", Position: 2, Crystal: crystalDusty},
	}); err != nil {
		t.Fatal(err)
	}
	mem := know.store.(*memoryStore)
	mem.mu.Lock()
	// 口径：进度环只反映知识地图整体（各考点 crystal 权重平均）。dusty 单点 = 25。
	// 进行中会话的答题进度（3/4 = 75%）不再抬高整包百分比，只提供继续学断点。
	mem.psessions["ses_1"] = &practiceSession{
		ID:      "ses_1",
		UserID:  "usr_session",
		PackID:  packID,
		Status:  "in_progress",
		Cards:   []practiceCard{{ID: "c1"}, {ID: "c2"}, {ID: "c3"}, {ID: "c4"}},
		Answers: []practiceAnswer{{CardID: "c1", Correct: true}, {CardID: "c2", Correct: true}, {CardID: "c3", Correct: true}, {CardID: "c4"}},
		Crystal: crystalHalfCleared,
	}
	mem.mu.Unlock()

	_, continues, err := know.LearnerHomePacks(ctx, "usr_session")
	if err != nil {
		t.Fatal(err)
	}
	if len(continues) != 1 || continues[0].Progress != 25 || continues[0].ResumeID != "ses_1" || continues[0].Crystal != crystalHalfCleared {
		t.Fatalf("continues = %+v", continues)
	}
}

func knowledgeOptions(ident *identity.Service) Options {
	return Options{Identity: ident}
}


func TestLearnerHomeContinuesMergeCoursesSortAndLimit(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(knowledgeOptions(ident))
	if err != nil {
		t.Fatal(err)
	}
	packID, err := know.CreateOwnedPack(ctx, "usr_merge")
	if err != nil {
		t.Fatal(err)
	}
	if err := know.TestingSeedMap(ctx, packID, []SeedNode{
		{ID: "cat", Kind: "catalog", Title: "包A", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "点", Position: 2, Crystal: crystalMastered},
	}); err != nil {
		t.Fatal(err)
	}
	mem := know.store.(*memoryStore)
	mem.mu.Lock()
	pack := mem.packs[packID]
	pack.CreatedAt = pack.CreatedAt.Add(-time.Hour)
	now := time.Now().UTC()
	content := []byte("{\"steps\":[{\"index\":0,\"title\":\"s\",\"explain\":{},\"questions\":[{\"id\":\"q1\"}],\"followups\":{}}]}")
	mem.stepCourses = map[string]stepCourseRow{
		"usr_merge|" + packID + "|": {
			ID:                 "course_zero",
			UserID:             "usr_merge",
			PackID:             packID,
			NodeID:             "",
			CourseTitle:        "零进度课",
			ContentJSON:        content,
			ProgressJSON:       []byte("{}"),
			DeletedStepIndexes: []byte("[]"),
			CreatedAt:          now,
			UpdatedAt:          now,
		},
		"usr_merge|" + packID + "|gone": {
			ID:          "course_deleted",
			UserID:      "usr_merge",
			PackID:      packID,
			NodeID:      "gone",
			CourseTitle: "已删",
			ContentJSON: []byte("{}"),
			DeletedAt:   &now,
			CreatedAt:   now.Add(time.Minute),
			UpdatedAt:   now,
		},
	}
	mem.mu.Unlock()

	_, continues, err := know.LearnerHomePacks(ctx, "usr_merge")
	if err != nil {
		t.Fatal(err)
	}
	if len(continues) != 2 {
		t.Fatalf("continues = %+v", continues)
	}
	if continues[0].Kind != homeContinueKindCourse || continues[0].CourseID != "course_zero" || continues[0].Progress != 0 || continues[0].Activity != "分步课程学习" {
		t.Fatalf("first = %+v", continues[0])
	}
	if continues[1].Kind != homeContinueKindPack || continues[1].PackID != packID || continues[1].Activity != "刷题卡练习" {
		t.Fatalf("second = %+v", continues[1])
	}
}

func TestStepCourseProgressPercentFloors(t *testing.T) {
	content := []byte("{\"steps\":[{\"index\":0,\"title\":\"s\",\"explain\":{},\"questions\":[{\"id\":\"q1\"},{\"id\":\"q2\"}],\"followups\":{}}]}")
	progress := []byte("{\"learned_explains\":[\"step:0\"],\"practiced_questions\":[\"step:0:q:0\"]}")
	deleted := []byte("[]")
	got := stepCourseProgressPercent(content, progress, deleted)
	if got != 66 {
		t.Fatalf("got %d", got)
	}
}
