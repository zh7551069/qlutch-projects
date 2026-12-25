---
title: '分步课程：替换线上「AI 生成分步课程」提示词'
type: feature
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: '434454f844ac02bbe77e5bde7e1a043d04c2d982'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 分步课程内容区公共组件与提示词一起做（v0.1.0 · 2026-12-25）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/交互流程 · 分步课程章节讲解内容区公共组件（确认 v1.0.1 · 2026-12-25）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/设计 · 分步课程章节讲解内容区模板与生成提示词（确认样式 v0.3.1 · 2026-12-25）.md'
---

<!--
本文件是提示词替换的补计划。产品经理核对通过之前不提交，也不改提示词代码。核对通过后单独提交这份补计划，再改提示词代码。补计划和第一笔提示词代码不能在同一次提交。
status 保持 draft。review 留空，评审结论由产品经理核对后填写，全栈不自己填。
已提交计划 434454f844ac02bbe77e5bde7e1a043d04c2d982 写明不替换提示词。辉 2026-12-25 12:06 Asia/Shanghai 原文「一起吧，我现在不测，等你改好了，我一起测」，把提示词替换和内容区公共组件放在同一次交付。本补计划只补提示词这一部分，不改已提交计划的正文。
内容区公共组件继续按已提交计划改。本补计划不安排提交内容区代码。
不合 main，不部署，不打包，不装真机。辉现在不测。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 已提交计划不替换线上「AI 生成分步课程」提示词。现行 DefaultS03Prompt 只生成 knowledge_point、case、process。新生成的课程因此带不出 objective、definition、cause、worked_example、comparison、misconception、analogy、summary。后台库存如果仍保存着当前默认正文，展示也会继续是旧默认正文。

**Approach:** 把生成课程时实际使用的 `services/airuntime/prompt_defaults.go` 的 `DefaultS03Prompt` 换成确认样式 v0.3.1 第 3 节的生成提示词正文。后台库存里如果仍是替换前的当前默认提示词，生成和后台展示都换成新提示词，不能继续用旧默认正文。新生成的课程落库时保留 11 种 blocks。已有落库课程仍直接返回已落库内容，不因这次替换重新生成。

**Success signal:** 没有落库课程时，新生成并落库的课程可以带上这 11 种类型中材料支持的模块。后台看到的、以及生成实际使用的，在库存仍是旧默认正文时都是新提示词。再次打开已有落库课程时，返回的仍是原来落库的内容。

</frozen-after-approval>

## Boundaries & Constraints

**Always:**
- 生成课程时实际使用的是 `services/airuntime/prompt_defaults.go` 的 `DefaultS03Prompt`。`RunS03Course` 把 `DefaultS03Prompt` 放进 `TemplateVersion`，`completeS03Course` 在 `TemplateVersion` 非空时用这份正文。替换正文用确认样式 v0.3.1 第 3 节，从「你是分步课程的授课老师。」到「只输出了一个 JSON 对象。」，不改写这份正文。
- 替换前的当前 `DefaultS03Prompt` 正文要留下来，作为「当前默认提示词」的比对文本。后台库存正文等于这份替换前默认正文时，视为仍是当前默认提示词。
- 后台库存如果仍是当前默认提示词，生成和后台展示都要换成新提示词，不能继续用旧默认正文。库存升级要把这份旧默认正文写成新的 `DefaultS03Prompt`。后台展示不能因为 `BodySource` 是 managed 就继续返回旧默认正文。
- 新生成的课程要能落库并保留 objective、definition、cause、worked_example、comparison、misconception、analogy、summary，以及原有 knowledge_point、case、process。`stepCourseBlock` 已有 type、text、title、underlines、items。对比的两项放在 items 的 title 和 body，差别放在 text。校验不按 type 丢弃块。落库是整份 content 的 JSON。
- 已有落库课程仍直接返回已落库内容，不因这次替换重新生成。创建或读取时，`FindStepCourse` 找到未删除的已有课程就直接返回。
- 用户明确点「重新生成」时，会再次调用生成。这次生成使用替换后的 `DefaultS03Prompt`。这不是打开已有课程时的自动重新生成。
- 内容区公共组件继续按已提交计划 `434454f8` 改。本补计划不改那份计划，也不提交内容区代码。

**Never:**
- 核对通过并单独提交本补计划之前，不改提示词代码。
- 不改内容区样式、页头、奖励胶囊、底部按钮、滑到底和追问。
- 不把后台里和替换前默认正文不同的自定义提示词改掉。这类自定义正文保持原样。生成课程仍走 `DefaultS03Prompt`，所以生成用新提示词。
- 不合 main，不部署，不打包，不装真机。不安排界面自测。

## 现状

- `RunS03Course` 在 `services/airuntime/scene.go` 约 555–564 行，课程生成固定使用 `DefaultS03Prompt`。
- `completeS03Course` 在 `services/airuntime/remote.go` 约 808–816 行。`TemplateVersion` 非空时用调用方传入的正文。为空时才读库存，并经过 `EffectiveS03Prompt`。
- `EffectiveS03Prompt` 在 `prompt_defaults.go` 约 461–466 行。空正文、占位种子、以及 `previousDefaultS03Prompt` 会换成 `DefaultS03Prompt`。等于当前 `DefaultS03Prompt` 的库存正文会原样返回。替换 `DefaultS03Prompt` 之后，如果库存仍保存替换前的默认正文，后台展示会继续显示旧默认正文，除非把替换前默认正文纳入比对。
- `maybeUpgradeS03Inventory` 在 `step_course_lifecycle.go` 约 476–501 行。只在库存为空、占位种子、或等于 `previousDefaultS03Prompt` 时写成 `DefaultS03Prompt`。库存等于当前默认正文时不会升级。
- 后台展示在 `prompt_admin.go` 的 `effectiveAdminBody`。`BodySource` 为 managed 时直接返回库存正文。
- 已有课程在 `step_course.go` 约 162–165 行直接返回。没有已有课程时才 `generateStepCourse`，再 `json.Marshal` 落库。
- 校验在 `step_course_gen_log.go`，检查步骤编号、标题、lead、追问和题目，不检查 blocks 的 type。

## 用户路径

每条写：从哪里进入、当时有没有前置条件、会不会发请求、成功后看到什么、失败后看到什么。

### 路径 1 · 聊天页选「分步课程」，点「开始课程」，还没有落库课程，生成成功

- 进入：首页拍照或相册导入后的 AI 聊天页，或注册流程拍照后的同一个聊天页。第三项「分步课程」，主按钮「开始课程」。
- 前置：这个用户、知识包和知识点还没有未删除的落库课程。
- 请求：请求创建分步课程。服务端用替换后的 `DefaultS03Prompt` 生成并落库。
- 成功：生成中页面保持现状。完成后进入章节页。落库内容保留模型返回的 blocks，包括 objective、definition、cause、worked_example、comparison、misconception、analogy、summary，以及 knowledge_point、case、process 中实际出现的类型。之后进入讲解，由内容区公共组件按落库 blocks 显示。
- 失败：见路径 3。

### 路径 2 · 知识地图知识点「AI私教」，点「开始学习」，还没有落库课程，生成成功

- 进入：知识包详情的知识地图，点知识点，学习方式选「AI私教」，点「开始学习」。
- 前置：已有知识包。这个知识点还没有未删除的落库课程。
- 请求：请求该知识点的分步课程。服务端用替换后的 `DefaultS03Prompt` 生成并落库。
- 成功：生成中页面保持现状。完成后是该知识点的章节页。落库 blocks 的保留规则与路径 1 相同。
- 失败：见路径 3，可关闭回知识包页。

### 路径 3 · 章节列表出现前，课程生成失败

- 进入：路径 1 或路径 2 打开课程页之后，生成没有成功。
- 前置：请求已经发出，并且当时没有可直接返回的落库课程。
- 请求：生成失败。失败判定和失败日志保持现状。
- 成功：不适用。
- 失败：停在生成中页面，保持现状，顶部胶囊「生成失败，请重试」，保留返回。不因为换了提示词而改这个界面。

### 路径 4 · 已有落库课程，再次打开

- 进入：路径 1 或路径 2 的同一个入口，再次打开这门课程。
- 前置：这个用户、知识包和知识点已有未删除的落库课程。
- 请求：请求读取分步课程。服务端找到已有课程后直接返回已落库内容，不调用生成，不因提示词替换重新生成。
- 成功：进入章节页。讲解内容仍是原来落库的 blocks，或旧课程没有 blocks 时的 lead、list_title、items、closing。
- 失败：读取失败时保持现有失败结果，不改失败界面。

### 路径 5 · 后台查看「AI 生成分步课程」提示词，库存仍是替换前的当前默认正文

- 进入：后台提示词里打开场景 S03，「AI 生成分步课程」。
- 前置：库存正文等于替换前的当前 `DefaultS03Prompt`。包括库存来源是 managed、但正文仍是这份默认正文的情况。
- 请求：打开后台提示词时读取库存。库存升级把这份旧默认正文写成新的 `DefaultS03Prompt`。
- 成功：后台展示新提示词，也就是确认样式 v0.3.1 第 3 节的正文。之后生成课程也使用这份新提示词。
- 失败：读取库存失败时保持现有后台失败结果。不把旧默认正文当成展示结果。

### 路径 6 · 后台库存是和默认正文不同的自定义提示词

- 进入：后台提示词里打开场景 S03。
- 前置：库存正文既不是空，也不是占位种子，也不是更早的 previous default，也不是替换前的当前默认正文。
- 请求：读取库存。不改这份自定义正文。
- 成功：后台仍展示这份自定义正文。生成课程仍使用 `DefaultS03Prompt`，因此生成用的是替换后的新提示词。
- 失败：读取失败时保持现有后台失败结果。

### 路径 7 · 章节页点「重新生成」

- 进入：章节页滑到底，点「重新生成」。
- 前置：这门课程已经存在。用户明确要求重新生成。
- 请求：请求服务端重新生成这门课程。生成使用替换后的 `DefaultS03Prompt`。
- 成功：用新生成的内容覆盖这门课程。新内容可以带上 11 种 blocks 中材料支持的类型。之后进入讲解，内容区按新落库的 blocks 显示。
- 失败：停在生成中页面，保持现状，顶部胶囊「生成失败，请重试」，保留返回。

### 路径 8 · 新生成的课程进入某一步讲解

- 进入：路径 1、路径 2 或路径 7 成功之后，从章节页进入某一步讲解。
- 前置：这门课程是替换提示词之后新生成并落库的。
- 请求：进入讲解不另发保存请求。客户端读取已经落库的该步 title 和 explain.blocks。
- 成功：内容区最上面是该步标题。下面按落库顺序显示实际有的模块。新类型按内容区公共组件的样式显示。没有的类型不出现。
- 失败：打开讲解不新增失败态。未知 type 仍走现有未知类型回退。

## Code Map

- `services/airuntime/prompt_defaults.go` `DefaultS03Prompt` 约 307 行 -- 生成课程实际使用的正文。换成确认样式 v0.3.1 第 3 节。把替换前的当前默认正文留作比对文本。
- 同文件 `EffectiveS03Prompt` 约 461 行 -- 库存等于替换前当前默认正文时，返回新的 `DefaultS03Prompt`。
- `services/api/internal/knowledge/step_course_lifecycle.go` `maybeUpgradeS03Inventory` 约 476 行 -- 库存仍是替换前当前默认正文时，写成新的 `DefaultS03Prompt`。
- `services/api/internal/knowledge/prompt_admin.go` `effectiveAdminBody` 约 108 行，以及全局提示词查找约 58 行 -- 库存仍是替换前当前默认正文时，后台展示新提示词，不因 managed 继续返回旧默认正文。
- `services/airuntime/scene.go` `RunS03Course` 约 564 行 -- 已把 `DefaultS03Prompt` 传给生成。替换常量后这里不用另选提示词。
- `services/api/internal/knowledge/step_course.go` 约 162–165 行 -- 已有落库课程直接返回，保持。
- 同文件 `stepCourseBlock` 约 77–83 行，以及 `json.Marshal(content)` 约 183 行 -- 已能保存任意 type 和 items。实现时核对新类型落库后仍在，不新增丢弃逻辑。
- `services/api/internal/knowledge/step_course_gen_log.go` 校验 -- 不按 blocks type 拒绝新类型。保持。

## Tasks & Acceptance

**Execution:**
- [ ] `prompt_defaults.go` -- 用确认样式 v0.3.1 第 3 节替换 `DefaultS03Prompt`，并保留替换前默认正文供库存比对 -- 路径 1、2、5、7
- [ ] `EffectiveS03Prompt`、`maybeUpgradeS03Inventory`、后台展示 -- 库存仍是替换前当前默认正文时，生成和后台展示都换成新提示词 -- 路径 5
- [ ] 落库与已有课程返回 -- 核对新类型能落库保留，已有落库课程不重新生成 -- 路径 1、4、8
- [ ] 单元测试 -- 覆盖新默认正文包含 11 种 type、库存仍是旧默认正文时展示和升级为新正文、已有课程不因读取而重新生成。不跑界面自测 -- 路径 1、4、5

**Acceptance Criteria:**
- AC1: WHEN 没有落库课程并生成成功，the system shall 使用确认样式 v0.3.1 第 3 节写入的 `DefaultS03Prompt` 生成课程。
- AC2: WHEN 后台库存仍是替换前的当前默认提示词，the system shall 让生成和后台展示都使用新提示词，不继续使用旧默认正文。
- AC3: WHEN 新生成的课程落库，the system shall 保留 objective、definition、cause、worked_example、comparison、misconception、analogy、summary，以及 knowledge_point、case、process。
- AC4: WHEN 已有未删除的落库课程被再次打开，the system shall 直接返回已落库内容，不因这次提示词替换重新生成。

## Open Questions

目前没有开放问题。

## Plan Change Log

- 2026-12-25 Asia/Shanghai · 按辉 12:06「一起吧」补写提示词替换计划。未提交。不改已提交计划 `434454f8`。

## Review Triage Log

- 2026-12-25 12:28 Asia/Shanghai · 产品经理PRD 评审，针对提示词代码提交 `5fd9856a6664c6b5b190a9096e4438dafb16a1e8`，并与内容区代码提交 `f6f5e3f3c91e98b3f5eb23fea2e69bbc0403e570` 一起核对。不是全栈自己对照。
- 结论：通过。
- 顺序：补充计划提交 `8ae037a7896d809995a5f1c5308525b893bdce7e` 早于提示词代码。提示词代码的父提交是该补充计划。路线 `full`。
- 改动：`DefaultS03Prompt` 与确认样式 v0.3.1 第 3 节一致。库存仍等于替换前默认提示词的记录会换成新提示词。自定义正文保留。已有未删除课程返回已存内容，不因替换而重新生成。内容区提交没有再改 services。
- 必改：无。
- 建议：无。界面由辉手动测试。本轮不合 main，不部署，不打包，不装真机。

## Verification

**Commands:**
- `cd services/airuntime && go test ./...` -- expected: 提示词相关单元测试通过
- `cd services/api && go test ./internal/knowledge/` -- expected: 课程落库和库存升级相关单元测试通过

**Manual checks (if no CLI):**
- 代码检查：`DefaultS03Prompt` 与确认样式 v0.3.1 第 3 节正文一致。已有课程返回分支仍在生成之前。
- 界面由辉在公共组件和提示词都改好后一起手动测试。本轮不安排界面自测。
