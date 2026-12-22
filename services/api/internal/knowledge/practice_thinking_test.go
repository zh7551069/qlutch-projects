package knowledge

import (
	"context"
	"testing"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func TestPracticeGenerationViewReportsCurrentPoint(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	packID, err := know.CreateOwnedPack(ctx, "usr_thinking")
	if err != nil {
		t.Fatal(err)
	}
	if err := know.TestingSeedMap(ctx, packID, []SeedNode{
		{ID: "cat", Kind: "catalog", Title: "目录", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
		{ID: "p1", ParentID: "ch", Kind: "point", Title: "知识点一", Position: 2},
		{ID: "p2", ParentID: "ch", Kind: "point", Title: "知识点二", Position: 3},
		{ID: "p3", ParentID: "ch", Kind: "point", Title: "知识点三", Position: 4},
	}); err != nil {
		t.Fatal(err)
	}
	account := identity.AccountSnapshot{UserID: "usr_thinking"}
	job := practiceGenJob{ID: "pgn_thinking", PackID: packID, UserID: "usr_thinking", Status: "running"}
	know.setPracticeGeneratingNode(packID, "p2")
	view := know.practiceGenerationView(ctx, job, account)
	if view.CurrentNodeID != "p2" || view.CurrentNodeTitle != "知识点二" || view.NodeIndex != 2 || view.NodeTotal != 3 {
		t.Fatalf("running view = %+v", view)
	}
	job.Status = "succeeded"
	done := know.practiceGenerationView(ctx, job, account)
	if done.CurrentNodeID != "" || done.CurrentNodeTitle != "" || done.NodeIndex != 0 || done.NodeTotal != 3 {
		t.Fatalf("finished view = %+v", done)
	}
}

func TestDisablePracticeWatchdogSkipsWatchdog(t *testing.T) {
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	worker, err := New(Options{Identity: ident, DisablePracticeWatchdog: true})
	if err != nil {
		t.Fatal(err)
	}
	if worker.practiceWatchdog {
		t.Fatal("worker-side knowledge service must not start the practice watchdog")
	}
	api, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	if !api.practiceWatchdog {
		t.Fatal("default knowledge service should keep the practice watchdog")
	}
}
