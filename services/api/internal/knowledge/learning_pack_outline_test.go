package knowledge

import (
	"context"
	"strings"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

type outlineCaptureProvider struct {
	calls []airuntime.ProviderRequest
}

func (p *outlineCaptureProvider) Complete(_ context.Context, req airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	p.calls = append(p.calls, req)
	if req.SceneCode == airuntime.SceneS01 {
		return airuntime.ProviderResponse{Tokens: 7, Map: airuntime.MapTree{Catalogs: []airuntime.Catalog{{
			Title: "蚂蚁AI全链路研发",
			Chapters: []airuntime.Chapter{{
				Title: "蚂蚁SDD——OpenSpec-dima",
				Points: []airuntime.Point{
					{Title: "OpenSpec 原生方式（问题）"},
					{Title: "OpenSpec-Dima 方式（方案）"},
				},
			}},
		}}}}, nil
	}
	return airuntime.ProviderResponse{}, nil
}

func TestRunS01LearningPackReviewsAllPhotosInOneOutlineCall(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	provider := &outlineCaptureProvider{}
	rt := airuntime.New()
	rt.SetRecorder(airuntime.NewMemoryRecorder())
	rt.SetProvider(provider)
	know.SetRuntime(rt)

	packID, err := know.CreateOwnedPack(ctx, "usr_outline_pack")
	if err != nil {
		t.Fatal(err)
	}
	blobs := know.blobs.(*MemoryBlobs)
	base := time.Date(2026, 12, 22, 16, 23, 7, 0, time.UTC)
	m1 := material{ID: "mat_shot_1", PackID: packID, UserID: "usr_outline_pack", Source: "camera", ContentType: "image/jpeg", ByteSize: 4, ObjectKey: "k/shot1.jpg", CreatedAt: base}
	m2 := material{ID: "mat_shot_2", PackID: packID, UserID: "usr_outline_pack", Source: "camera", ContentType: "image/jpeg", ByteSize: 4, ObjectKey: "k/shot2.jpg", CreatedAt: base.Add(time.Second)}
	blobs.Put(m1.ObjectKey, []byte{0xff, 0xd8, 0xff, 0x01})
	blobs.Put(m2.ObjectKey, []byte{0xff, 0xd8, 0xff, 0x02})
	// 插入顺序反着来，验证一次 S01 调用里仍按上传先后排列材料。
	for _, m := range []material{m2, m1} {
		if err := know.store.InsertMaterial(ctx, m); err != nil {
			t.Fatal(err)
		}
	}
	item := &job{ID: "job_outline", PackID: packID, MaterialID: m1.ID, UserID: "usr_outline_pack", Source: "camera", Status: statusAccepted, LearningMode: "memory"}
	out, source, err := know.runS01LearningPack(ctx, item, &m1, []byte{0xff, 0xd8, 0xff, 0x01}, "memory")
	if err != nil {
		t.Fatal(err)
	}
	if len(provider.calls) != 1 {
		t.Fatalf("s01 calls = %d, want one outline pass over all photos", len(provider.calls))
	}
	call := provider.calls[0]
	if call.SceneCode != airuntime.SceneS01 || call.Subclass != airuntime.SubclassOCR || len(call.Materials) != 2 {
		t.Fatalf("call = %+v", call)
	}
	if call.Materials[0].URL != "http://127.0.0.1/read/k/shot1.jpg" || call.Materials[1].URL != "http://127.0.0.1/read/k/shot2.jpg" {
		t.Fatalf("materials must be in upload order: %+v", call.Materials)
	}
	if source == nil || len(source) != 0 {
		t.Fatalf("multi-photo outline nodes must not pin one material: %v", source)
	}
	nodes := pruneMapNodes(flattenMap(out.Map, item))
	assignMaterialSources(nodes, source)
	var titles []string
	for _, n := range nodes {
		if n.Kind != "point" {
			continue
		}
		titles = append(titles, n.Title)
		if n.MaterialID != "" {
			t.Fatalf("point material id = %q, want empty so S02 reads the whole pack", n.MaterialID)
		}
	}
	if strings.Join(titles, "、") != "OpenSpec 原生方式（问题）、OpenSpec-Dima 方式（方案）" {
		t.Fatalf("point titles = %v", titles)
	}
}

func TestPracticeMaterialsForNodeAllUsesUploadOrder(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	packID, err := know.CreateOwnedPack(ctx, "usr_mat_order")
	if err != nil {
		t.Fatal(err)
	}
	blobs := know.blobs.(*MemoryBlobs)
	base := time.Date(2026, 12, 22, 16, 23, 7, 0, time.UTC)
	m1 := material{ID: "mat_first", PackID: packID, UserID: "usr_mat_order", Source: "camera", ContentType: "text/plain", ByteSize: 3, ObjectKey: "k/1.txt", CreatedAt: base}
	m2 := material{ID: "mat_second", PackID: packID, UserID: "usr_mat_order", Source: "camera", ContentType: "text/plain", ByteSize: 3, ObjectKey: "k/2.txt", CreatedAt: base.Add(time.Second)}
	blobs.Put(m1.ObjectKey, []byte("第一张"))
	blobs.Put(m2.ObjectKey, []byte("第二张"))
	for _, m := range []material{m2, m1} {
		if err := know.store.InsertMaterial(ctx, m); err != nil {
			t.Fatal(err)
		}
	}
	all, err := know.practiceMaterialsForNode(ctx, packID, "")
	if err != nil || len(all) != 2 {
		t.Fatalf("all = %d err=%v", len(all), err)
	}
	if string(all[0].Body) != "第一张" || string(all[1].Body) != "第二张" {
		t.Fatalf("materials not in upload order: %q, %q", all[0].Body, all[1].Body)
	}
}
