package knowledge

import "sort"

const (
	crystalUnlearned   = "unlearned"
	crystalDusty       = "dusty"
	crystalHalfCleared = "half_cleared"
	crystalMastered    = "mastered"
)

// placeAppend shifts a newly flattened segment so every new position is
// strictly greater than the largest position already stored for the pack.
//
// The shift is conservative and is not a locked product formula: each new
// position becomes (max existing position + 1) + the position flattenMap
// already assigned inside the segment. flattenMap numbers a segment from 0
// in catalog → chapter → point order, so the added segment keeps that
// relative order and a step of 1. Existing nodes are not part of the
// returned slice and must not be rewritten by the caller.
//
// A new parent_id must be empty or name a node in this same segment. It
// must not name a node that already existed.
func placeAppend(existing, incoming []mapNode) ([]mapNode, error) {
	if len(incoming) == 0 {
		return nil, errConflict
	}
	if len(existing) == 0 {
		return cloneNodes(incoming), nil
	}
	maxPos := existing[0].Position
	oldIDs := make(map[string]struct{}, len(existing))
	for _, node := range existing {
		if node.Position > maxPos {
			maxPos = node.Position
		}
		oldIDs[node.ID] = struct{}{}
	}
	newIDs := make(map[string]struct{}, len(incoming))
	for _, node := range incoming {
		if node.ID == "" {
			return nil, errConflict
		}
		if _, old := oldIDs[node.ID]; old {
			return nil, errConflict
		}
		if _, dup := newIDs[node.ID]; dup {
			return nil, errConflict
		}
		newIDs[node.ID] = struct{}{}
	}
	out := cloneNodes(incoming)
	base := maxPos + 1
	for i := range out {
		shifted := base + out[i].Position
		if shifted <= maxPos {
			return nil, errConflict
		}
		out[i].Position = shifted
		if out[i].ParentID == "" {
			continue
		}
		if _, ok := newIDs[out[i].ParentID]; !ok {
			return nil, errConflict
		}
		if _, old := oldIDs[out[i].ParentID]; old {
			return nil, errConflict
		}
	}
	return out, nil
}

func applyNewCrystal(node *mapNode) {
	if node.Kind != "point" {
		node.CrystalState = ""
		node.PracticeCardCount = 0
		return
	}
	if node.CrystalState == "" {
		node.CrystalState = crystalUnlearned
	}
	if node.PracticeCardCount < 0 {
		node.PracticeCardCount = 0
	}
}

func crystalOrUnlearned(node mapNode) string {
	if node.Kind != "point" {
		return ""
	}
	if node.CrystalState == "" {
		return crystalUnlearned
	}
	return node.CrystalState
}

// currentPointID is the server-only current-conquered rule: among points,
// sort by position ascending then node_id ascending, and take the first
// crystal_state that is not mastered. Empty crystal is unlearned.
func currentPointID(nodes []mapNode) string {
	points := make([]mapNode, 0, len(nodes))
	for _, node := range nodes {
		if node.Kind == "point" {
			points = append(points, node)
		}
	}
	sort.Slice(points, func(i, j int) bool {
		if points[i].Position == points[j].Position {
			return points[i].ID < points[j].ID
		}
		return points[i].Position < points[j].Position
	})
	for _, point := range points {
		if crystalOrUnlearned(point) != crystalMastered {
			return point.ID
		}
	}
	return ""
}

func sortMapNodes(nodes []mapNode) {
	sort.Slice(nodes, func(i, j int) bool {
		if nodes[i].Position == nodes[j].Position {
			return nodes[i].ID < nodes[j].ID
		}
		return nodes[i].Position < nodes[j].Position
	})
}
