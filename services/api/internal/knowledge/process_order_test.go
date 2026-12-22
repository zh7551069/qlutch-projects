package knowledge

import (
	"testing"
	"time"
)

func TestOrderMaterialsForMapOldestFirst(t *testing.T) {
	base := time.Date(2026, 12, 22, 11, 44, 30, 0, time.UTC)
	// ListMaterials 返回新→旧；合并地图要按材料上传先后（旧→新）。
	materials := []material{
		{ID: "mat_d", CreatedAt: base.Add(4 * time.Millisecond)},
		{ID: "mat_b", CreatedAt: base},
		{ID: "mat_c", CreatedAt: base.Add(2 * time.Millisecond)},
		{ID: "mat_a", CreatedAt: base},
	}
	got := orderMaterialsForMap(materials)
	want := []string{"mat_a", "mat_b", "mat_c", "mat_d"}
	if len(got) != len(want) {
		t.Fatalf("len = %d", len(got))
	}
	for i, id := range want {
		if got[i].ID != id {
			t.Fatalf("order[%d] = %s, want %s (got %+v)", i, got[i].ID, id, got)
		}
	}
	// 输入切片不被修改。
	if materials[0].ID != "mat_d" {
		t.Fatalf("input slice mutated: %+v", materials)
	}
}
