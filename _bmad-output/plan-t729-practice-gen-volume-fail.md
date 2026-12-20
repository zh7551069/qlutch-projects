---
title: 't729 practice gen volume and failure UX'
type: bugfix
ticket: ''
created: '2026-12-20'
status: built
baseline_revision: '5b41603e9741aca95db9cead74a6b86abb789533'
route: oneshot
route_source: pinned
risk: medium
review: quick
review_source: pinned
lenses_ran: []
review_loop_iteration: 0
context:
  - services/api/internal/knowledge/practice_generate.go
  - services/api/internal/knowledge/practice.go
  - services/api/internal/knowledge/process.go
  - services/airuntime/prompt_defaults.go
  - services/airuntime/remote.go
  - services/airuntime/scene.go
  - apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatLogic.kt
  - apps/ios/Qlutch/Chat/AiChatLogic.swift
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Architecture-diagram materials explode into many box-label knowledge points; each point is generated once per image, so card volume balloons. A single unusable question JSON fails the whole job and shows the retry card. Failure logs keep only the first 300 characters, so the JSON defect stays unknown.

**Approach:** After map merge, dedupe identical points and fold diagram box labels into parent points. Generate each knowledge point once with all relevant materials together. Ask each examinable point once and dedupe stems before save. On parse failure, retry once then skip with a failed count; only blocking errors fail the job. While generation continues, show partial-failure progress text; show the retry card only when the job is interrupted.

## Boundaries & Constraints

- Always: Do not restore at-most-3 cards per point. target_cards remains a pack-wide ceiling. Model decides count from material complexity and density without omitting or inventing beyond the material.
- Always: Do not delete staging packs/data. Local commit only. No push, merge, deploy, or device packaging.
- Always: Test pause — no simulator/device UI self-tests. Compile and unit tests required.
- Never: Do not write API addresses or version numbers back into the repo. Do not commit local gradle bumps. Do not touch dirty main-checkout designer icons or the Gizmo research markdown.

</frozen-after-approval>

## Code Map

- services/api/internal/knowledge/process.go — normalize after mergeLearningMaps: dedupe point titles; fold box labels into parent points.
- services/api/internal/knowledge/practice_generate.go — one RunS02 per point with all materials; stem dedupe; parse-fail retry/skip signals.
- services/api/internal/knowledge/practice.go — accumulate failed batches and continue; failed_retryable only on blocking errors; progress_message adds failed=n.
- services/airuntime/scene.go, runtime.go, remote.go — practice S02 multi-material call; richer questions-unusable logging; export parse-failure detection.
- services/airuntime/prompt_defaults.go — same examinable point asked once across card types.
- apps/android/.../AiChatLogic.kt + AiChatActivity.kt — parse failed=; show partial failure copy; retry card only on failed* status.
- apps/ios/Qlutch/Chat/AiChatLogic.swift + AiChatView.swift — same.
- Include org.json.JSONObject qualification if Android compile needs the t722 fix.

## Tasks

- [x] 1. Map merge normalize + unit tests
- [x] 2. One S02 call per point with all materials + unit tests
- [x] 3. S02 prompt one-point-once + stem dedupe before save
- [x] 4. Parse-fail log/retry/skip/continue; blocking-only job failure
- [x] 5. Client progress failed= and copy; retry card only when interrupted
- [x] 6. Compile/unit tests; local commit; plan status built

## Acceptance Criteria

- WHEN merged maps contain identical point titles THEN the enterable point title set keeps the first and drops later duplicates
- WHEN a chapter has short diagram box labels that are only parts of a parent module THEN those labels are not separate practice targets, and materials remain available for the parent point
- WHEN one knowledge point has multiple image materials THEN practice generation issues one S02 call with those materials together
- WHEN the model would rewrite one examinable point into multiple card types THEN the prompt forbids that, and identical stems are deduped before save
- WHEN one batch question JSON cannot be parsed THEN that batch is retried once; on second failure it is skipped, failed count increases, later points continue, and the job does not become failed_retryable for that reason alone
- WHEN materials are unreadable, the model service is unavailable, save fails, or the process panics THEN the job becomes failed_retryable and clients show the retry card
- WHEN generation continues with failed>0 THEN progress shows the partial-failure copy and not the retry card
- WHEN parse failure is logged THEN the log includes the parse reason and the end of the model response without secrets

## Verification

- go test ./services/airuntime/ ./services/api/internal/knowledge/ -count=1
- Android AiChatLogicTest
- iOS AiChatLogic checks if present

## Implementation Notes

- Worktree: /Users/zenghui/Documents/code/qlutch-worktrees/practice-gen-t729 on branch cursor/practice-gen-volume-fail-t729 from 5b41603e.
- Map merge now normalizes catalogs/chapters, dedupes point titles, and folds short diagram box labels into a parent point in the same chapter.
- Practice S02 now accepts all materials in one Call via FragmentMedia; generatePracticeCards no longer loops per image batch.
- Unusable question JSON retries once then skips the point with failed batch count; only blocking errors mark failed_retryable.
- progress_message adds failed=n; Android/iOS show 「已生成xx张卡，失败n张」 while continuing; retry card still only on failed* status.
- Included org.json.JSONObject qualification in AiChatActivity.kt so Android unit tests compile on this main baseline.
- Verification: go test airuntime + knowledge OK; Android AiChatLogicTest OK. No device/simulator UI self-test per pause.

## Plan Change Log

- 2026-12-20 Asia/Shanghai: implemented t729 volume/fail UX fixes; status built.
