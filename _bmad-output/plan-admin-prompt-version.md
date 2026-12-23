---
title: 'Admin prompt templates editable with version rollback'
type: feature
ticket: ''
created: '2026-12-23'
status: built
baseline_revision: '6fa9afe2c2dc2c7fa7eb357cc4de86fcd473d08c'
route: oneshot
route_source: pinned
risk: medium
review: none
review_source: pinned
lenses_ran: []
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 后管 A35 提示词页读不到服务端（`appEnv().apiBase` 取错）、列表文字近白看不见，且没有版本历史；库里旧种子还可能在生成时被代码默认值悄悄替换，辉无法在后管手动维护并回滚。

**Approach:** 修好后管读写服务端与自然语义标题；增加版本表与保存/回滚接口；用 `body_source` 区分未人工维护与已保存，未保存前仍走 Effective* 默认提示词，保存后生成必须用后管正文。

</frozen-after-approval>

## Implementation Notes

oneshot：单目标跨后管 UI + knowledge API + schema。基线 origin/main `6fa9afe2`。不部署、不改内测库、不合 main。

Code map (condensed):
- `apps/admin/src/pages/A35PromptTemplates.tsx` — 改用 `apiBase()`；可改标题；历史版本列表/查看/回滚；自然语义标题与未使用标记
- `apps/admin/src/env.ts` — 已有 `apiBase()`
- `apps/admin/src/styles.css` — A35 列表按钮深色字
- `services/api/internal/knowledge/schema.sql` + `store_postgres.go` migrate — `prompt_template_versions` 表；`prompt_templates.body_source`
- `services/api/internal/knowledge/prompt_store.go` / `prompt_admin.go` — 列表返回生效正文；保存记版本；回滚记新版本；标题自然语义同步
- `services/airuntime/prompt_defaults.go` — Effective* 仅对非 managed 正文；FindPromptBody 路径按 source 分支
- 鉴权：现有 `/v1/admin/prompt-templates*` 无登录门禁，本次不扩权、不重做鉴权

## Verification

**Commands:**
- `cd services/airuntime && go test ./... -count=1` -- prompt defaults / effective 行为绿
- `cd services/api && go test ./internal/knowledge/ -count=1` -- prompt admin / version 绿
- `cd apps/admin && pnpm typecheck && pnpm build` -- 后管编译过

**Manual checks (if no CLI):**
- 不跑界面自测截图；不做内测迁移/部署

