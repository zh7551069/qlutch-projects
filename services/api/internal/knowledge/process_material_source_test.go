package knowledge

import (
	"context"
	"strings"
	"testing"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func TestAssignMaterialSourcesTagsNodes(t *testing.T) {
	nodes := []mapNode{
		{ID: "c1", Kind: "catalog", Title: "传统工作负载"},
		{ID: "p1", Kind: "point", Title: "访问目标可预期"},
		{ID: "p2", Kind: "point", Title: "未归属的点"},
	}
	source := map[string]string{"传统工作负载": "mat_1", "访问目标可预期": "mat_1"}
	assignMaterialSources(nodes, source)
	if nodes[0].MaterialID != "mat_1" || nodes[1].MaterialID != "mat_1" || nodes[2].MaterialID != "" {
		t.Fatalf("material ids = %+v", nodes)
	}
	tree := airuntime.MapTree{Catalogs: []airuntime.Catalog{{
		Title:    "目录",
		Chapters: []airuntime.Chapter{{Title: "章节", Points: []airuntime.Point{{Title: "考点"}}}},
	}}}
	titles := mapTreeTitles(tree)
	if strings.Join(titles, ",") != "目录,章节,考点" {
		t.Fatalf("titles = %v", titles)
	}
}

func TestPracticeMaterialsForNodeFiltersAndSignsImages(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	packID, err := know.CreateOwnedPack(ctx, "usr_mat_node")
	if err != nil {
		t.Fatal(err)
	}
	blobs := know.blobs.(*MemoryBlobs)
	materials := []material{
		{ID: "mat_a", PackID: packID, UserID: "usr_mat_node", Source: "paste_note", ContentType: "text/plain", ByteSize: 12, ObjectKey: "k/a.txt"},
		{ID: "mat_b", PackID: packID, UserID: "usr_mat_node", Source: "paste_note", ContentType: "text/plain", ByteSize: 12, ObjectKey: "k/b.txt"},
		{ID: "mat_img", PackID: packID, UserID: "usr_mat_node", Source: "camera", ContentType: "image/jpeg", ByteSize: 3, ObjectKey: "k/c.jpg"},
	}
	blobs.Put("k/a.txt", []byte("材料A内容"))
	blobs.Put("k/b.txt", []byte("材料B内容"))
	blobs.Put("k/c.jpg", []byte{0xFF, 0xD8, 0xFF})
	for _, m := range materials {
		if err := know.store.InsertMaterial(ctx, m); err != nil {
			t.Fatal(err)
		}
	}

	one, err := know.practiceMaterialsForNode(ctx, packID, "mat_a")
	if err != nil || len(one) != 1 || string(one[0].Body) != "材料A内容" {
		t.Fatalf("filtered = %+v err=%v", one, err)
	}

	all, err := know.practiceMaterialsForNode(ctx, packID, "")
	if err != nil || len(all) != 3 {
		t.Fatalf("all = %d err=%v", len(all), err)
	}
	imageSigned := false
	for _, m := range all {
		if m.ContentType == "image/jpeg" {
			if m.URL == "" || !strings.HasPrefix(m.URL, "http://127.0.0.1/read/") || len(m.Body) != 0 {
				t.Fatalf("image material must be a signed URL only: %+v", m)
			}
			imageSigned = true
		}
	}
	if !imageSigned {
		t.Fatal("image material missing")
	}
}
