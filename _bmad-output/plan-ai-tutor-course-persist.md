---
title: '分步课程生成落库与知识地图 AI私教入口'
type: feature
ticket: ''
created: '2026-12-24'
status: built
baseline_revision: '18c1328df17440896e5c3ca305f86c9a96910ece'
route: oneshot
route_source: pinned
risk: medium
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - ../Users/zenghui/Documents/code/qlutch/v1.0.0/产品/实施说明 · 分步课程生成落库与知识地图 AI私教入口（v1.0.0 · 2026-12-24）.md
  - ../Users/zenghui/Documents/code/qlutch/v1.0.0/产品/生成提示词 · 分步课程（草稿 v0.1.1 · 2026-12-24 · 待辉确认）.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 分步课程仍是 App 写死样例；后管 S03/S04 仍是占位；知识地图选「AI私教」仍提示功能待开发。需要按草稿 v0.1.1 生成整节课程并落库，再次进入读库；知识点 AI私教进入该节点课程，与聊天页知识包课程互不覆盖。

**Approach:** 后管 S03/S04 接入提示词 A/B（代码默认 + Effective 回退）；新增 step-course 落库表与 ensure/ask API；两端 CourseLogic 改为消费生成内容并按步推进；PackPage/弹层D 的 Tutor 开始改为打开该知识点课程。

## Boundaries & Constraints

**Always:**
- 基线 origin/main 18c1328d；新 worktree/分支；不合不推不部署不打包。
- 不改 S01/S02、不改 learning_mode「逐步讲解（暂未开放）」。
- hard 一律当 false；答对 +10 XP；答错扣 1 心；未定义按钮保留 noop。
- 不写正在运行的库；仅代码种子/迁移。
- deliver-v9 视觉保留；Android+iOS only。

**Never:**
- 不改主工作树；不界面自测/截图；不删知识包；不发明未定义行为。

</frozen-after-approval>

## Code Map

- `services/airuntime/prompt_defaults.go` / `runtime.go` — DefaultS03/S04、Effective*、SceneS03/S04。
- `services/airuntime/scene.go` / `remote.go` — RunS03 课程生成、S04 追问（材料+prompt）。
- `services/api/internal/knowledge/prompt_titles.go` / `prompt_admin.go` — S03/S04 显示名与种子正文；usage=active。
- `services/api/internal/knowledge/schema.sql` + store — `knowledge_step_courses`（user_id+pack_id+node_id 唯一；node_id 空串=聊天页包级）。
- `services/api/internal/knowledge/step_course*.go` / `http.go` — EnsureStepCourse、AskStepCourse、路由。
- `apps/android/.../chat/course/CourseLogic.kt` + `CourseUi.kt` + AiChat 入口 — 接 API、按步推进、hint/追问。
- `apps/ios/Qlutch/Chat/Course/*` + AiChatView — 对等。
- `apps/android/.../home/PackPage.kt` + `apps/ios/.../PackPage.swift` — LearnMode.Tutor 开始打开节点课程。
- 单元测：prompt titles、course parse/self-check、CourseLogic 步进、Tutor 入口分支。

## Tasks & Acceptance

**Execution:**
- [ ] 后管 S03/S04 标题与默认正文（提示词 A/B）+ Effective 占位回退
- [ ] 落库表 + Ensure/Get/Ask API（包级 vs 节点级）
- [ ] airuntime 生成/追问调用与输出自检
- [ ] Android/iOS CourseLogic 消费落库内容并按步推进（含 hint、追问 B）
- [ ] 知识地图 AI私教入口接线
- [ ] 编译与单元测试

**Acceptance Criteria:**
- AC1: 后管可见「AI 生成分步课程」「分步课程内追问」，可编辑留版本；S02 不变
- AC2–8: 聊天页分步课程生成落库、再进不重生成、按步推进、判分/提示/追问
- AC9–12: 地图 AI私教进节点课程、再进读库、记忆模式仍刷题、与包级课程互不覆盖

## Implementation Notes

Oneshot：产品实施说明与提示词草稿已收口，跨层同目标，按上列任务一次做完。

## Plan Change Log

- 2026-12-24：新建 in-progress oneshot 计划。
