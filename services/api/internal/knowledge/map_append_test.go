package knowledge

import (
	"context"
	"testing"
)

func TestPlaceAppendKeepsOldNodesAndShiftsNewSegment(t *testing.T) {
	existing := []mapNode{
		{ID: "cat-old", Kind: "catalog", Title: "旧目录", Position: 0},
		{ID: "ch-old", ParentID: "cat-old", Kind: "chapter", Title: "旧章", Position: 4},
		{ID: "pt-old", ParentID: "ch-old", Kind: "point", Title: "同名点", Position: 9, CrystalState: crystalDusty},
	}
	incoming := []mapNode{
		{ID: "cat-new", Kind: "catalog", Title: "新目录", Position: 0},
		{ID: "ch-new", ParentID: "cat-new", Kind: "chapter", Title: "新章", Position: 1},
		{ID: "pt-new", ParentID: "ch-new", Kind: "point", Title: "同名点", Position: 2},
	}
	placed, err := placeAppend(existing, incoming)
	if err != nil {
		t.Fatal(err)
	}
	if len(placed) != 3 {
		t.Fatalf("placed = %d", len(placed))
	}
	for i, node := range existing {
		got := []mapNode{
			{ID: "cat-old", Kind: "catalog", Title: "旧目录", Position: 0},
			{ID: "ch-old", ParentID: "cat-old", Kind: "chapter", Title: "旧章", Position: 4},
			{ID: "pt-old", ParentID: "ch-old", Kind: "point", Title: "同名点", Position: 9, CrystalState: crystalDusty},
		}[i]
		if node != got {
			t.Fatalf("existing mutated: %+v", node)
		}
	}
	if placed[0].Position != 10 || placed[1].Position != 11 || placed[2].Position != 12 {
		t.Fatalf("positions = %d %d %d", placed[0].Position, placed[1].Position, placed[2].Position)
	}
	if placed[2].ID == "pt-old" || placed[2].Title != "同名点" {
		t.Fatalf("same title was merged: %+v", placed[2])
	}
	if placed[0].ParentID != "" || placed[1].ParentID != "cat-new" || placed[2].ParentID != "ch-new" {
		t.Fatalf("parents = %+v", placed)
	}
}

func TestPlaceAppendRejectsParentOnOldNode(t *testing.T) {
	existing := []mapNode{{ID: "ch-old", Kind: "chapter", Title: "旧章", Position: 3}}
	incoming := []mapNode{
		{ID: "cat-new", Kind: "catalog", Title: "新目录", Position: 0},
		{ID: "ch-new", ParentID: "ch-old", Kind: "chapter", Title: "挂旧目录", Position: 1},
		{ID: "pt-new", ParentID: "ch-new", Kind: "point", Title: "点", Position: 2},
	}
	if _, err := placeAppend(existing, incoming); err == nil {
		t.Fatal("new chapter hung on an old node")
	}
}

func TestCurrentPointUsesPositionThenNodeID(t *testing.T) {
	nodes := []mapNode{
		{ID: "b", Kind: "point", Position: 2, CrystalState: crystalUnlearned},
		{ID: "a", Kind: "point", Position: 2, CrystalState: crystalMastered},
		{ID: "early", Kind: "point", Position: 1, CrystalState: crystalMastered},
		{ID: "cat", Kind: "catalog", Position: 0, Title: "目录"},
	}
	if got := currentPointID(nodes); got != "b" {
		t.Fatalf("current = %s", got)
	}
	all := []mapNode{
		{ID: "m1", Kind: "point", Position: 1, CrystalState: crystalMastered},
		{ID: "m2", Kind: "point", Position: 4, CrystalState: crystalMastered},
	}
	if got := currentPointID(all); got != "" {
		t.Fatalf("mastered pack current = %s", got)
	}
}

func TestCommitMapReadyAppendsWithoutReplacing(t *testing.T) {
	ctx := context.Background()
	store := newMemoryStore()
	if err := store.InsertPack(ctx, pack{ID: "pack-1", UserID: "user-1"}); err != nil {
		t.Fatal(err)
	}
	if err := store.InsertMaterial(ctx, material{ID: "mat-1", PackID: "pack-1", UserID: "user-1", Source: "file", ContentType: "text/plain", ByteSize: 4, ObjectKey: "obj"}); err != nil {
		t.Fatal(err)
	}
	store.maps["pack-1"] = []mapNode{
		{ID: "cat-old", PackID: "pack-1", JobID: "job-old", Kind: "catalog", Title: "旧目录", Position: 0},
		{ID: "ch-old", PackID: "pack-1", JobID: "job-old", ParentID: "cat-old", Kind: "chapter", Title: "旧章", Position: 1},
		{ID: "pt-master", PackID: "pack-1", JobID: "job-old", ParentID: "ch-old", Kind: "point", Title: "已掌握", Position: 2, CrystalState: crystalMastered},
		{ID: "pt-dust", PackID: "pack-1", JobID: "job-old", ParentID: "ch-old", Kind: "point", Title: "同名点", Position: 5, CrystalState: crystalDusty, PracticeCardCount: 3},
		{ID: "pt-half", PackID: "pack-1", JobID: "job-old", ParentID: "ch-old", Kind: "point", Title: "擦到一半", Position: 6, CrystalState: crystalHalfCleared},
		{ID: "pt-newish", PackID: "pack-1", JobID: "job-old", ParentID: "ch-old", Kind: "point", Title: "未学", Position: 8, CrystalState: crystalUnlearned},
	}
	before, err := store.MapNodes(ctx, "pack-1")
	if err != nil {
		t.Fatal(err)
	}
	if err := store.AcceptJob(ctx, job{ID: "job-new", PackID: "pack-1", MaterialID: "mat-1", UserID: "user-1", Source: "file", Status: statusAccepted}); err != nil {
		t.Fatal(err)
	}
	if _, _, err := store.ClaimJob(ctx, "job-new"); err != nil {
		t.Fatal(err)
	}
	incoming := []mapNode{
		{ID: "cat-new", PackID: "pack-1", JobID: "job-new", Kind: "catalog", Title: "新目录", Position: 0},
		{ID: "ch-new", PackID: "pack-1", JobID: "job-new", ParentID: "cat-new", Kind: "chapter", Title: "新章", Position: 1},
		{ID: "pt-dup", PackID: "pack-1", JobID: "job-new", ParentID: "ch-new", Kind: "point", Title: "同名点", Position: 2},
	}
	if err := store.CommitMapReady(ctx, "job-new", "user-1", incoming); err != nil {
		t.Fatal(err)
	}
	after, err := store.MapNodes(ctx, "pack-1")
	if err != nil {
		t.Fatal(err)
	}
	if len(after) != len(before)+3 {
		t.Fatalf("len = %d want %d", len(after), len(before)+3)
	}
	byID := map[string]mapNode{}
	for _, node := range after {
		byID[node.ID] = node
	}
	for _, old := range before {
		got, ok := byID[old.ID]
		if !ok {
			t.Fatalf("missing %s", old.ID)
		}
		if got.ID != old.ID || got.Kind != old.Kind || got.Title != old.Title || got.ParentID != old.ParentID || got.Position != old.Position || got.CrystalState != old.CrystalState || got.PracticeCardCount != old.PracticeCardCount {
			t.Fatalf("old node changed\n before %+v\n after %+v", old, got)
		}
	}
	dup := byID["pt-dup"]
	if dup.Title != "同名点" || dup.ID == "pt-dust" || dup.Position <= 8 || dup.CrystalState != crystalUnlearned {
		t.Fatalf("new point = %+v", dup)
	}
	if byID["ch-new"].ParentID != "cat-new" || byID["cat-new"].ParentID != "" {
		t.Fatalf("new parents catalog=%+v chapter=%+v", byID["cat-new"], byID["ch-new"])
	}
	for _, id := range []string{"cat-new", "ch-new", "pt-dup"} {
		if byID[id].Position <= 8 {
			t.Fatalf("%s position %d", id, byID[id].Position)
		}
		if byID[id].ParentID != "" {
			if _, old := map[string]struct{}{"cat-old": {}, "ch-old": {}, "pt-master": {}, "pt-dust": {}, "pt-half": {}, "pt-newish": {}}[byID[id].ParentID]; old {
				t.Fatalf("%s parent points at an old node", id)
			}
		}
	}
	if currentPointID(after) != "pt-dust" {
		t.Fatalf("current = %s", currentPointID(after))
	}
	jobRow, err := store.FindJob(ctx, "job-new")
	if err != nil || jobRow.Status != statusMapReady {
		t.Fatalf("job = %+v %v", jobRow, err)
	}
}

func TestCommitMapReadyFirstWriteStillReplacesEmptyMap(t *testing.T) {
	ctx := context.Background()
	store := newMemoryStore()
	if err := store.InsertPack(ctx, pack{ID: "pack-1", UserID: "user-1"}); err != nil {
		t.Fatal(err)
	}
	if err := store.InsertMaterial(ctx, material{ID: "mat-1", PackID: "pack-1", UserID: "user-1", Source: "paste_note", ContentType: "text/plain", ByteSize: 2, ObjectKey: "obj"}); err != nil {
		t.Fatal(err)
	}
	if err := store.AcceptJob(ctx, job{ID: "job-1", PackID: "pack-1", MaterialID: "mat-1", UserID: "user-1", Source: "paste_note", Status: statusAccepted}); err != nil {
		t.Fatal(err)
	}
	if _, _, err := store.ClaimJob(ctx, "job-1"); err != nil {
		t.Fatal(err)
	}
	incoming := []mapNode{
		{ID: "cat", PackID: "pack-1", JobID: "job-1", Kind: "catalog", Title: "目录", Position: 0},
		{ID: "ch", PackID: "pack-1", JobID: "job-1", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "pt", PackID: "pack-1", JobID: "job-1", ParentID: "ch", Kind: "point", Title: "点", Position: 2},
	}
	if err := store.CommitMapReady(ctx, "job-1", "user-1", incoming); err != nil {
		t.Fatal(err)
	}
	got, err := store.MapNodes(ctx, "pack-1")
	if err != nil {
		t.Fatal(err)
	}
	if len(got) != 3 || got[0].Position != 0 || got[2].Position != 2 || got[2].CrystalState != crystalUnlearned {
		t.Fatalf("first map = %+v", got)
	}
}

func TestCommitMapReadyAppendDoesNotHangNewPointOnOldChapter(t *testing.T) {
	ctx := context.Background()
	store := newMemoryStore()
	if err := store.InsertPack(ctx, pack{ID: "pack-1", UserID: "user-1"}); err != nil {
		t.Fatal(err)
	}
	if err := store.InsertMaterial(ctx, material{ID: "mat-1", PackID: "pack-1", UserID: "user-1", Source: "file", ContentType: "text/plain", ByteSize: 2, ObjectKey: "obj"}); err != nil {
		t.Fatal(err)
	}
	store.maps["pack-1"] = []mapNode{
		{ID: "cat-old", Kind: "catalog", Title: "旧", Position: 0},
		{ID: "ch-old", ParentID: "cat-old", Kind: "chapter", Title: "旧章", Position: 1},
		{ID: "pt-old", ParentID: "ch-old", Kind: "point", Title: "旧点", Position: 2, CrystalState: crystalHalfCleared},
	}
	if err := store.AcceptJob(ctx, job{ID: "job-new", PackID: "pack-1", MaterialID: "mat-1", UserID: "user-1", Source: "file", Status: statusAccepted}); err != nil {
		t.Fatal(err)
	}
	if _, _, err := store.ClaimJob(ctx, "job-new"); err != nil {
		t.Fatal(err)
	}
	incoming := []mapNode{
		{ID: "cat-new", Kind: "catalog", Title: "新", Position: 0},
		{ID: "ch-new", ParentID: "cat-new", Kind: "chapter", Title: "新章", Position: 1},
		{ID: "pt-new", ParentID: "ch-new", Kind: "point", Title: "新点", Position: 2},
		{ID: "pt-hung", ParentID: "ch-old", Kind: "point", Title: "挂旧点", Position: 3},
	}
	if err := store.CommitMapReady(ctx, "job-new", "user-1", incoming); err == nil {
		t.Fatal("append accepted a parent on an old node")
	}
	after, err := store.MapNodes(ctx, "pack-1")
	if err != nil {
		t.Fatal(err)
	}
	if len(after) != 3 || after[2].CrystalState != crystalHalfCleared || after[2].Position != 2 {
		t.Fatalf("snapshot changed: %+v", after)
	}
}

func TestCurrentMovesOnlyWhenEveryOldPointIsMastered(t *testing.T) {
	old := []mapNode{
		{ID: "pt-a", Kind: "point", Position: 1, CrystalState: crystalMastered},
		{ID: "pt-b", Kind: "point", Position: 2, CrystalState: crystalMastered},
	}
	added := []mapNode{
		{ID: "pt-c", Kind: "point", Position: 10, CrystalState: crystalUnlearned},
		{ID: "pt-d", Kind: "point", Position: 11, CrystalState: crystalDusty},
	}
	all := append(append([]mapNode{}, old...), added...)
	if got := currentPointID(all); got != "pt-c" {
		t.Fatalf("current = %s", got)
	}
}
