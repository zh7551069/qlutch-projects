---
title: '分步课程生成失败完整返回日志：记下模型完整返回和每道题 hint 的实际类型与原文'
type: bugfix
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: 'a5b66c744f9f0d73f6ac2a5952a7576ec62c9ecc'
route: full
route_source: pinned
risk: low
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context:
  - '_bmad-output/plan-step-course-acceptance-fix.md'
---

<!--
本计划只做规划。产品经理核对通过之前不改代码，也不提交本文件。核对通过后先把计划单独提交，再开始改代码。计划和第一笔代码不能在同一次提交。
status 保持 draft。review 留空，评审结论由产品经理核对后在单独的评审提交里填写，全栈不自己填。
辉 2026-12-25 13:36 Asia/Shanghai 原文：「刚才生成失败了，你看一下日志什么原因」
辉 2026-12-25 13:38 Asia/Shanghai 原文：「加日志代码，重新打包，定位问题」
本步只写计划。部署、打包、装真机不在本步。
基线：origin/main a5b66c744f9f0d73f6ac2a5952a7576ec62c9ecc，分步课程内容区公共组件与提示词替换的普通合并。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/step-course-failure-full-log-plan，分支 cursor/step-course-failure-full-log-plan。
本切片只改服务端日志，没有界面设计稿。客户端界面不改。
risk 为 low：只在生成失败分支多写日志和失败原文文件，不改生成结果、提示词、解析判定和客户端返回。写错的影响是日志不全或日志变大，不影响用户看到的结果。
模板建议 900–1600 tokens；按要求逐条写用户路径，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 2026-12-25 13:35:24 Asia/Shanghai，知识包「MinerU数据驱动新范式」（pack_d539c16b92e67cfcc0f7f737bbc5f15c）生成分步课程失败。`/opt/qlutch/log/api.log` 记下 `stage=json_parse`，`validation_item=json: cannot unmarshal string into Go struct field stepCourseContent.steps.0.questions.0.hint of type knowledge.stepCourseHint`。同一条里的 `raw_excerpt` 只留开头和结尾各约 250 字，中间的 `questions` 和 `hint` 被截掉，失败的完整返回没有留下，看不出这个 hint 字符串写了什么。

**Approach:** 分步课程生成失败时，把模型这次的完整返回原样另存成一个文件，文件名带知识包 id 和时间，并在原来的失败日志行里写上这个文件路径、返回长度和是否完整。同时记下每一道 `questions[].hint` 的实际 JSON 类型和原文；JSON 解析失败、按结构解不开时，也从原文里取出这些 hint。不改生成逻辑、提示词、解析是否通过的判定，也不改客户端收到的 `COURSE_GENERATE_FAILED`。

**Success signal:** 一次分步课程生成失败之后，按日志行里的 `pack_id` 能找到对应的完整返回文件，文件内容和模型返回逐字相同，中间的 `questions` 和 `hint` 都在；同一条日志能看到每道题 hint 的 JSON 类型和原文，包括 hint 是字符串的情况。客户端失败表现和改之前一样。

## Boundaries & Constraints

**Always:**
- 只补服务端失败日志。首次生成 `EnsureStepCourse` 和重新生成 `RegenerateStepCourse` 都经过 `generateStepCourse`，两处失败都要记下。
- 失败阶段沿用现有四种：`model_error`、`empty_return`、`json_parse`、`validation`。现有字段 `stage`、`pack_id`、`node_id`、`duration_ms`、`validation_item`、`raw_excerpt`、`error` 保留，含义不变。
- 模型有返回时，完整返回单独存文件，不截断，不合并空白，保留换行。
- 每道 `questions[].hint` 记下所在步骤、题目序号、实际 JSON 类型（string、object、array、number、boolean、null、missing）和原文。解析失败时也要取出。
- 不记录登录令牌、密钥。完整返回里是模型生成的课程内容，只写到服务端日志目录，不返回给客户端。
- 日志或文件写失败时，生成结果和接口返回不变，只在日志里记下写入失败原因。

**Never:**
- 不改生成逻辑，不改「AI 生成分步课程」提示词，不改解析和校验是否通过的判定。不把字符串 hint 改成可以通过。
- 不改 `COURSE_GENERATE_FAILED` 的错误码、HTTP 502、消息「课程生成失败」，不改客户端失败界面和文案。
- 不改题卡生成的 `clipPracticeLogText` 和题卡失败日志。
- 不改 Android、iOS、鸿蒙。
- 不把版本号或接口地址写进仓库。
- 本步不合 main，不部署，不打包，不装真机。计划核对通过前不提交。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| L-解析失败 | hint 类型不对，JSON 解不开 | 模型返回是合法 JSON，但 `steps[0].questions[0].hint` 是字符串，和 13:35:24 这次相同 | 完整返回存文件；日志带文件路径；列出每道题 hint 的类型和原文，这一题类型为 string，原文是该字符串 | 接口仍返回 COURSE_GENERATE_FAILED，HTTP 502 |
| L-语法错误 | 返回不是合法 JSON | 中间有语法错误，或被截断 | 完整返回存文件；能从原文扫出的 hint 仍记下类型和原文，并标明提取是否扫到结尾 | 同上 |
| L-校验失败 | JSON 能解开，内容校验不过 | `stage=validation` | 完整返回存文件；每道题 hint 的类型和原文照记 | 同上 |
| L-空返回 | 模型返回去掉空白后为空 | `stage=empty_return` | 不建文件，日志标明返回为空，长度 0 | 同上 |
| L-模型报错 | 模型调用返回错误 | `stage=model_error` | 没有模型返回可存，不建文件；保留现有 error 字段 | 同上 |
| L-写文件失败 | 日志目录不可写 | 保存完整返回失败 | 日志记下写入失败原因，并把完整返回按原文写进这条日志，不截断 | 同上，接口返回不变 |
| L-成功 | 生成成功，或已有落库课程直接返回 | 解析和校验通过 | 不写失败日志，不建文件 | 无 |

</frozen-after-approval>

## 现状（origin/main a5b66c74）

- `services/api/internal/knowledge/step_course_gen_log.go` 第 22 行：`excerpt := clipPracticeLogText(raw, 500)`。摘录在去掉代码围栏之前，从去掉首尾空白的返回上截。
- `services/api/internal/knowledge/practice_point_class.go` `clipPracticeLogText` 约 136–149 行：先把所有空白压成单个空格；超过上限时，`keep := maxRunes / 2`，保留开头 250 个字符和结尾 250 个字符，中间换成 ` … `。这就是这次 hint 被截掉的原因。
- 同文件 `parseAndValidateStepCourseDetailed`：空返回 `empty_return`；两次 `json.Unmarshal` 都失败为 `json_parse`，`Detail` 是解析错误；校验不通过为 `validation`。`Excerpt` 只在失败时带出。
- `services/api/internal/knowledge/step_course.go` `stepCourseHint` 约 109–114 行：`mode`、`remove_option_id`、`answer_first_letter`、`text`。`stepCourseQuestion.Hint` 是这个结构，所以 hint 是字符串时，整份 JSON 解不开，解出来的结构里拿不到 hint。
- 同文件 `generateStepCourse` 约 330–384 行：模型报错记 `stage=model_error` 和 `error`，没有返回内容。解析或校验失败记 `stage`、`pack_id`、`node_id`、`duration_ms`、`validation_item`、`raw_excerpt`。两处都返回 `codeErr("COURSE_GENERATE_FAILED")`。
- `EnsureStepCourse` 约 166 行、`step_course_lifecycle.go` `RegenerateStepCourse` 约 56 行调用 `generateStepCourse`。已有未删除课程时 `EnsureStepCourse` 直接返回，不生成，也不写失败日志。
- `services/api/internal/knowledge/errors.go`：`COURSE_GENERATE_FAILED` 消息「课程生成失败」，HTTP 502。
- `services/api/cmd/api/main.go` 第 27 行：`slog.NewTextHandler(os.Stdout, nil)`。进程标准输出落到 `/opt/qlutch/log/api.log`。文本格式会把换行转义，完整返回若直接写进日志行，会变成一行带转义的文本。
- 代码里没有给 S03 返回设长度上限，`RunS03Course` 原样返回模型文本。现行提示词的步骤数量按材料决定，不固定，所以返回长度没有固定上限。
- 现有测试 `step_course_gen_log_test.go` 只检查三种失败阶段和摘录非空。

## 用户路径

每条写：从哪里进入、当时有没有课程或前置条件、会不会发请求、成功后看到什么、失败后看到什么。

### 路径 1 · 聊天页选「分步课程」，点「开始课程」，生成成功

- 进入：导入材料后的 AI 聊天页，第三项「分步课程」，主按钮「开始课程」。
- 前置：已登录，已有这次导入的知识包。还没有这门课程。
- 请求：`POST /v1/knowledge/packs/{pack_id}/step-courses`。没有落库课程时服务端调用模型生成并落库。
- 成功：生成中页面结束后进入章节页。
- 失败：见路径 3。成功时不写失败日志，不建完整返回文件。

### 路径 2 · 知识地图知识点选「AI私教」，点「开始学习」，生成成功

- 进入：知识包详情的知识地图，点知识点，学习方式选「AI私教」，点「开始学习」。
- 前置：已登录，已有知识包。该知识点还没有落库课程。
- 请求：同一个创建或读取接口，带该知识点 `node_id`。
- 成功：生成中页面结束后是该知识点的章节页。
- 失败：见路径 3。

### 路径 3 · 章节列表出现前生成失败，包括这次的「MinerU数据驱动新范式」

- 进入：路径 1 或路径 2 打开课程页之后，生成没有成功。13:35:24 这次是这个知识包生成失败。
- 前置：请求已经发出，服务端已经调用模型。
- 请求：创建或读取分步课程失败，接口仍返回 `COURSE_GENERATE_FAILED`，HTTP 502，消息「课程生成失败」。
- 成功：不适用。
- 失败：停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。这次不改这个界面。服务端写失败日志，见路径 6。

### 路径 4 · 已有落库课程，再次进入

- 进入：路径 1 或路径 2 的入口，再打开同一门课。
- 前置：这门课程已经落库，且没有删除。
- 请求：同一个接口，服务端直接返回已落库内容，不再调用模型。
- 成功：进入章节页。
- 失败：读取失败沿用现状。这条不生成，不写生成失败日志。

### 路径 5 · 章节页「重新生成」失败

- 进入：章节页滑到底，点「重新生成」。
- 前置：这门课程已经生成过。
- 请求：`POST /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/regenerate`，服务端再次调用模型。
- 成功：沿用现有重新生成结果，不改。
- 失败：界面保持现状，顶部胶囊「生成失败，请重试」。服务端同样走 `generateStepCourse`，写路径 6 的失败日志和完整返回文件。

### 路径 6 · 生成失败后，查看日志和完整返回

- 进入：用户看不到日志。辉或排查的人在服务端看 `/opt/qlutch/log/api.log`。
- 前置：失败发生在已经部署了这次日志改动的服务端。只重新打包 App 不会让日志生效，要部署 API。部署不在本计划这一步。
- 请求：不新增接口。
- 成功：在 `api.log` 里按 `step course generation failed` 和 `pack_id=pack_d539c16b92e67cfcc0f7f737bbc5f15c` 找到这一行。行里仍有 `stage`、`validation_item`、`raw_excerpt`，并新增：
  - `raw_len`：模型返回的字符数。
  - `raw_file`：完整返回文件路径。
  - `raw_complete`：文件是否写入了完整返回。
  - `hints`：每道题 hint 的步骤、题目序号、JSON 类型和原文。
  - `hints_scan_complete`：hint 提取是否扫到原文结尾。
  打开 `raw_file` 就能看到模型完整返回，包括中间的 `questions` 和 `hint`。
- 失败：文件没写成时，这一行带 `raw_file_error`，完整返回改写在这条日志里，不截断。13:35:24 那次失败发生在改动之前，当时的完整返回没有保存，事后补不回来；要等这次改动部署后，再失败一次才能拿到完整返回。

### 路径 7 · 材料不足，不是生成失败

- 进入：路径 1 或路径 2。
- 前置：模型返回了 `skip_reason`，或步骤为空。
- 请求：接口返回 422 `COURSE_MATERIAL_INSUFFICIENT`。
- 成功：不适用。
- 失败：沿用现有材料不足表现。这不是 `COURSE_GENERATE_FAILED`，这次不新增日志。

## Code Map

- `services/api/internal/knowledge/step_course.go` `generateStepCourse` 约 330–384 行 -- 失败日志的写入点。在解析或校验失败的分支，保存完整返回并补上新字段。模型报错分支没有返回内容，只标明没有完整返回。不要改返回的错误。
- `services/api/internal/knowledge/step_course_gen_log.go` `parseAndValidateStepCourseDetailed` 约 17–51 行 -- 现在生成截断摘录并给出阶段。可以在这里带上未截断的返回，但不要改 `OK`、`Stage`、`Detail` 的结果。摘录算法保持现状。
- 同文件可新增：保存完整返回的函数，以及从原文提取 `questions[].hint` 的函数。
- `services/api/internal/knowledge/practice_point_class.go` `clipPracticeLogText` 约 136–149 行 -- 题卡日志也在用。不改这个函数。
- `services/api/internal/knowledge/step_course.go` `stepCourseHint` 约 109–114 行 -- 只说明为什么字符串 hint 解不开。不改这个类型，不加自定义解析。
- `services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse` 约 56 行 -- 共用 `generateStepCourse`，不必单独改。
- `services/api/internal/knowledge/errors.go` -- `COURSE_GENERATE_FAILED` 不改。
- `services/api/internal/knowledge/step_course_gen_log_test.go` -- 补完整返回、hint 提取和写文件失败的单元测试。
- `services/airuntime/prompt_defaults.go` `DefaultS03Prompt` -- 不改。
- Android `CourseUi.kt`、iOS `CourseView.swift` -- 不改。

保存位置和长度：
- 完整返回写到 `/opt/qlutch/log/step-course-failures/`，和 `api.log` 在同一个日志目录下。文件名 `{UTC时间精确到毫秒}-{pack_id}-{node_id或pack}.txt`，内容是模型返回原文，不截断。
- 不设长度上限。原因：现在的问题就是 500 字摘录截掉了中间；代码没有限制 S03 返回长度，步骤数也不固定，任何固定上限都可能再次截掉 `questions` 和 `hint`。单独文件不受日志行长度影响，也不会把 `api.log` 撑成超长行。
- 文件只在生成失败时写。目录不存在时创建。
- 读取：先在 `api.log` 按时间和 `pack_id` 找到失败行，再按行里的 `raw_file` 打开文件。

hint 提取：
- 不依赖解成 `stepCourseHint`。先按现有规则去掉代码围栏，再按 JSON 记号逐个读取。
- 找到 `steps` 数组里每个步骤的 `questions` 数组，再取每道题的 `hint`。记下步骤序号、题目序号、值的 JSON 类型，以及这个值在原文里的片段。
- 记号读取在语法错误处停下时，停下之前已经读到的 hint 仍然保留，`hints_scan_complete=false`。
- 某道题没有 `hint` 字段时，类型记为 missing。
- 提取结果只用于日志，不参与解析是否通过。

## Tasks & Acceptance

**Execution:**
- [ ] `services/api/internal/knowledge/step_course_gen_log.go` -- 增加完整返回保存和 hint 原文提取，保留现有阶段判定和截断摘录 -- 路径 6
- [ ] `services/api/internal/knowledge/step_course.go` -- 在 `generateStepCourse` 的失败日志里加上 `raw_len`、`raw_file`、`raw_complete`、`hints`、`hints_scan_complete`，写文件失败时加 `raw_file_error` 并写入完整返回 -- 路径 3、5、6
- [ ] `services/api/internal/knowledge/step_course_gen_log_test.go` -- 覆盖矩阵里的解析失败、语法错误、校验失败、空返回，以及 hint 为字符串、对象、缺失 -- 证明完整返回不被截断，解析失败也能取出 hint

**Acceptance Criteria:**
- WHEN 分步课程生成因 JSON 解析失败或内容校验失败，the system shall 把模型完整返回原样写入 `/opt/qlutch/log/step-course-failures/` 下按知识包和时间命名的文件，并在 `api.log` 的失败行写出该路径。
- WHEN 失败返回超过 500 字，the system shall 仍保存全文，文件内容与模型返回相同。
- WHEN `questions[].hint` 是字符串，且按 `stepCourseHint` 解析失败，the system shall 在日志里记下该 hint 的类型 string 和原文。
- WHEN 返回有语法错误，the system shall 记下出错前能读到的 hint，并标明提取没有扫到结尾。
- WHEN 生成失败，the system shall 仍向客户端返回原来的 `COURSE_GENERATE_FAILED`。
- WHEN 生成成功，the system shall 不写失败文件。

## Implementation Notes

## Plan Change Log

## Review Triage Log

- 2026-12-25 13:56 Asia/Shanghai · 产品经理PRD 评审，针对日志代码提交 `b4a18dfe26d520c3cee2836d9c1d1f2e17905920`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `58ff4fbd37dc97dabddece8d1f8d5a050a438083` 的父提交是 origin/main `a5b66c744f9f0d73f6ac2a5952a7576ec62c9ecc`，只含计划文件。代码提交的父提交是计划提交，只含三个服务端文件。路线 `full`。
- 改动：`json_parse` 和 `validation` 失败时，模型返回原样写入 `/opt/qlutch/log/step-course-failures/`，不截断。日志行保留原字段，并增加 `raw_len`、`raw_file`、`raw_complete`、`hints`、`hints_scan_complete`。写文件失败时记 `raw_file_error`，并把完整返回写入 `raw`。hint 按 JSON 记号从原文提取，字符串 hint 记为 string。不改生成逻辑、提示词、解析判定和客户端 `COURSE_GENERATE_FAILED`。
- 必改：无。
- 建议：无。这是服务端日志，只重新打包 App 不会生效。13:35:24 那次的完整返回没有保存，事后补不回来。本轮不合 main，不部署，不打包，不装真机。


## Design Notes

- 完整返回放单独文件，而不是放进 `api.log` 的一行：文本日志会转义换行，超长行也不方便按行查看。日志行只放路径和 hint 摘要，完整原文在文件里按原样保存。
- `raw_excerpt` 保留，避免已有的查日志方式失效。它仍然是截断摘录，定位以 `raw_file` 为准。
- 保存目录写在日志目录下，不新增配置项。若部署后的运行用户不能在 `/opt/qlutch/log` 下建目录，写入失败会走 `raw_file_error`，完整返回仍在 `api.log` 这一行里。

## Verification

**Commands:**
- `cd services/api && go test ./internal/knowledge/ -run 'StepCourse' -count=1` -- expected: 分步课程相关单元测试通过
- `cd services/api && go build ./...` -- expected: 编译通过

**Manual checks (if no CLI):**
- 代码检查：`DefaultS03Prompt`、`stepCourseHint`、`clipPracticeLogText`、`errors.go` 相对基线无改动；解析和校验的通过与失败结果不变。
- 这是服务端日志。只重新打包 App 不会生效，需要部署 API。本步不部署。界面由辉交付后手动测试。

