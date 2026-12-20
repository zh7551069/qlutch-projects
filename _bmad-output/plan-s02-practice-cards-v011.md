---
title: '刷题题卡接入 S02 优化提示词 v0.1.1'
type: feature
ticket: ''
created: '2026-12-20'
status: built
baseline_revision: '66c9a65ada53d3540f956401d168275d0e4a4235'
route: full
route_source: auto
risk: high
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - _bmad-output/arch-spine-social-currency/arch-spine-social-currency.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** App 刷题题卡由固定句式拼接，不调用模型，也不使用已确认的题卡生成提示词 v0.1.1。S02 只根据节点标题出题干，S01 也没有排除文件名、Markdown 小标题和占位符。

**Approach:** 刷题生成改为经 airuntime 的 S02 调用模型，传入知识点与对应材料，按 v0.1.1 保存题型、选项、答案和解析；S01 提示词追加已确认的地图约束。数据库里已有的旧提示词不在本次改写。

## Boundaries & Constraints

**Always:**
- 模型调用只走 `Call`、`RunS01` 或 `RunS02`。
- 题干不写题型字样；题型只放在 `card_type`。
- 文件名、小标题、占位符或材料无依据时不出题。
- 保留 `knowledge_practice_cards` 已有字段；缺解析字段时做兼容迁移。
- 不改内测或生产库中的提示词数据和题卡数据；不合 main、不部署。

**Never:**
- 不改 Android/iOS 界面，除非现有答题页无法显示选项或答案。
- 不把固定句式 `buildPracticeCards` 继续作为生产生成路径。
- 不手改生成客户端。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| REQ-01 | HAPPY_PATH | 节点尚无题卡，包内有材料 | 调用 S02，保存题型、选项、正确答案、解析 | No error expected |
| REQ-02 | SKIP_NODE | 模型判定文件名/小标题/占位符/无依据 | 该节点 0 张题卡 | 不编造套话题 |
| REQ-03 | OLD_DB_PROMPT | `prompt_templates` 仍是旧 S02 种子 | 生成调用使用 v0.1.1 默认稿 | 不写数据库 |
| REQ-04 | NO_PROVIDER | 运行时未配置提供方 | 生成失败，不回退固定句式 | 返回错误 |

</frozen-after-approval>

## Code Map

- `services/api/internal/knowledge/practice.go` `CreatePracticeGeneration` -- 当前调用 `buildPracticeCards`
- `services/api/internal/knowledge/practice_model.go` -- 固定句式与 `practiceSolutionText`
- `services/api/internal/knowledge/schema.sql` / `practice_pg.go` / `practice_mem.go` -- 题卡已有 options 与 correct_option_ids，无 explanation
- `services/airuntime/scene.go` `RunS02` / `runtime.go` `Call` / `remote.go` `completeS02` -- S02 目前拒收材料，只解析 stem
- `services/airuntime/parse.go` `parseQuestions` -- 只读 stem
- `services/api/internal/knowledge/prompt_admin.go` -- 种子提示词；表非空时不覆盖
- `services/airuntime/remote.go` `mapInstruction` / `questionInstruction` -- 运行时读库，缺省回退旧稿
- `services/api/internal/knowledge/process.go` `runPrefetch` -- 导入后 S02 预生成
- `services/api/internal/server/practice_flow_test.go` -- 依赖每节点 3 张卡及固定正确项

## Tasks & Acceptance

**Execution:**
- [ ] `services/airuntime/` -- S02 接收一份材料，解析完整题卡，默认提示词改为 v0.1.1 -- 生成调用真正用到优化稿
- [ ] `services/api/internal/knowledge/practice.go` -- 刷题生成改走 RunS02，读取包材料 -- 替换固定句式
- [ ] `services/api/internal/knowledge/schema.sql` 与 store -- 增加 explanation 兼容列 -- 保存解析
- [ ] `services/api/internal/knowledge/prompt_admin.go` 与 S01 组装 -- 接入 S01 补充约束 -- 上游地图不再产出文件名类知识点
- [ ] 测试 -- 假提供方保持现有答题流，并覆盖材料入参、跳过出题、解析落库 -- 已有测试与新行为都能跑

**Acceptance Criteria:**
- WHEN 节点还没有题卡, the system shall 用 S02 和材料内容生成题卡并保存选项、答案、解析
- WHEN 模型返回空 questions, the system shall 不为该节点写入套话题卡
- WHEN 库中仍是旧 S02 种子, the system shall 仍把 v0.1.1 用于生成调用

## Implementation Notes
- 刷题生成改为按节点调用 RunS02，文本材料合并后送入，图片/音频按份补足题量。
- 旧 S02 种子在读取时替换为 v0.1.1，不写 prompt_templates。
- S01 读取时若缺少补充约束则追加。
- 题卡表增加 explanation，解答接口优先返回该字段。
- API 进程补上 usage ledger，否则 RunS02 无法记账。
- 预生成失败不再把已 map_ready 的作业改成 failed_retryable，与既有测试一致。

## Plan Change Log

## Review Triage Log

## Design Notes

旧库提示词不会被本次代码改写。读取时若 S02 仍是「只根据节点标题」旧种子，生成改用代码中的 v0.1.1；S01 若尚未包含补充约束则在组装时追加。上线后若要让后管 A35 与生成文本一致，仍需通过后管接口更新 `prompt_templates`，本次不执行。

练习生成每次一个知识点，题量 3，以便三种题型都能出现。解答接口优先返回已存解析。

## Verification

**Commands:**
- `go test ./services/api/... ./services/worker/... ./services/airuntime/... ./packages/contracts/...` -- expected: PASS
- `task lint` -- expected: PASS
