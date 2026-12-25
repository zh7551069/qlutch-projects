---
title: '分步课程下划线 JSON 字面量'
type: bugfix
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: '94b1f96e78870966f7a37738d39c460f69498f8b'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context: []
---

<!--
本计划只做规划。本步只写计划并单独提交，不改代码。产品经理核对通过之前不改代码。计划和第一笔代码不能在同一次提交。
status 保持 draft。review 留空，评审结论由产品经理核对后在单独的评审提交里填写，全栈不自己填。
辉 2026-12-25 15:03:49 Asia/Shanghai 原文：「还是生成失败，再查一下日志看看原因，找到原因直接合代码修复部署打包，找我真机验证」
辉 2026-12-24 确认的开发顺序仍要求完整路线：先计划，计划单独提交，计划核对后再改代码。「直接合代码修复部署打包」不跳过计划。
基线：origin/main 94b1f96e78870966f7a37738d39c460f69498f8b，分步课程提示词补回追问要点对象的普通合并。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/step-course-underline-json-literal-plan，分支 cursor/step-course-underline-json-literal-plan。
本切片只改生成提示词 DefaultS03Prompt，没有界面设计稿。客户端界面不改。
risk 为 medium：提示词写偏时，新生成或重新生成仍可能在字符串后写方法调用，用户继续看到生成失败。不改解析判定，所以这类返回仍会失败，不会把错误课程落库。
模板建议 900–1600 tokens；按要求逐条写用户路径，并写出拟改的提示词原文，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 2026-12-25 15:02:46 Asia/Shanghai，知识包 pack_9e100d49f5322b81a1dc50313a2cb552 生成分步课程失败，stage=json_parse，duration_ms=30135。api.log 的 validation_item 是 `invalid character '.' after object key:value pair`。完整返回在内测服务器 `/opt/qlutch/log/step-course-failures/20261225T070246.359Z-pack_9e100d49f5322b81a1dc50313a2cb552-pack.txt`。这次已读到原文。课程标题「MinerU v2.5-Pro：数据驱动的新范式」，3 个步骤。第 2 步「训练数据的三个瓶颈维度」里，第二个 knowledge_point 的 underlines[1].text 写成了 `"中等/困难样本稀缺".replace("中等/困难样本", "Medium/Hard 样本")`。该块 text 是「维度二，信息量不均（Informativeness）：Easy 样本占主导，模型已经充分学习；Medium/Hard 样本稀缺，但训练价值最高。」下划线没有从这块正文原样摘取，而是先写成另一种说法，再在字符串后面接了 `.replace`。去掉这段 `.replace` 后，整份 JSON 可以解析。同一份返回里的 4 个 hint 都是对象。followups 的 bullets 每一项都是含 lead 和 text 的对象。内测 API 与 worker 二进制的 vcs.revision 是 94b1f96e78870966f7a37738d39c460f69498f8b，vcs.modified=false。

服务端用 `encoding/json` 解析模型返回。字符串后面的 `.replace(...)` 不是 JSON，解析在语法阶段失败，stage 为 json_parse。现行 `DefaultS03Prompt` 第 468 行只写 underlines 列出需要加下划线的片段，没有写必须从该块 text 原样摘取。第 511 行只写「只输出一个 JSON 对象」，没有写每个值都必须是 JSON 字面量，也没有写字符串后面不得跟方法调用。输出前自检第 571 行只写 underlines 只包含该块正文中的片段，第 579 行只写「只输出了一个 JSON 对象。」，没有检查合法 JSON，也没有检查字符串后的方法调用。

**Approach:** 只改 `services/airuntime/prompt_defaults.go` 里的 `DefaultS03Prompt`。写明每个值都必须是 JSON 字面量；字符串后面不得跟 `.replace` 等方法调用；underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。输出前自检补一条：输出是合法 JSON，没有字符串后的方法调用。不改 hint 对象口径，不改追问 bullets 对象口径。不把服务端改成接受字符串或代码表达式。不让解析器执行或剥掉 JavaScript 表达式。

**Success signal:** 还没有落库课程时再次生成，或用户点「重新生成」时，模型按提示词输出合法 JSON。每个值是 JSON 字面量，字符串后面没有 `.replace` 等方法调用。underlines[].text 从该块 text 原样摘取。解析和校验通过后，用户进入章节页。若模型仍在字符串后写方法调用，客户端失败表现与现在相同，服务端仍按现有规则记失败日志。

## Boundaries & Constraints

**Always:**
- 只改 `DefaultS03Prompt`。改动限于 JSON 字面量说明、underlines[].text 原样摘取，以及输出前自检补上的合法 JSON 检查。
- 每个值都必须是 JSON 字面量。字符串后面不得跟 `.replace` 等方法调用。
- underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。
- 输出前自检补一条：输出是合法 JSON，没有字符串后的方法调用。
- hint 仍是对象。followups 的 bullets 每一项仍是含 lead 和 text 的对象。这两处现有说明、示例和自检不改。
- 生成课程走 `RunS03Course`。它把 `DefaultS03Prompt` 放进 `TemplateVersion`。生成使用 `DefaultS03Prompt`，不使用库存正文。
- 首次生成和「重新生成」都经过 `generateStepCourse`，都使用同一份 `DefaultS03Prompt`。
- 已有未删除的落库课程再次打开时，直接返回已落库内容，不重新生成。

**Never:**
- 不把服务端改成接受字符串 hint、字符串 bullets，或代码表达式。
- 不让解析器执行或剥掉 JavaScript 表达式，包括 `.replace`。
- 不改 hint 的提示词说明、hint 示例、hint 自检和 `stepCourseHint`。
- 不改追问 bullets 的提示词说明、bullets 示例、bullets 自检和 `stepCourseFollowBullet`。
- 不改解析是否通过的判定，不改失败日志和完整返回文件，不改客户端，不改已确认的交互口径。
- 不改 `previousDefaultS03Prompt`、`preReplacementCurrentDefaultS03Prompt`、`EffectiveS03Prompt`、`DefaultS04Prompt` 和库存升级。
- 不改 Android、iOS、鸿蒙。
- 不把版本号或接口地址写进仓库。
- 本步只提交计划，不改代码，不合 main，不部署，不打包，不装真机。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| U-成功 | 提示词改后，模型输出合法 JSON | 没有未删除的落库课程，或用户点了重新生成 | 每个值是 JSON 字面量。字符串后面没有方法调用。underlines[].text 从该块 text 原样摘取。解析和校验通过后落库，进入章节页 | 无 |
| U-仍有方法调用 | 模型仍在字符串后写 `.replace` 等方法调用 | 与 15:02:46 这次相同 | 仍按现有 json_parse 失败处理，不落库 | 接口仍返回 COURSE_GENERATE_FAILED，HTTP 502。客户端顶部胶囊「生成失败，请重试」，保留返回。失败日志保持现状 |
| U-已有课程 | 再次打开已落库课程 | 已有未删除的落库课程 | 直接返回已落库内容，不调用模型，不因提示词改动重新生成 | 读取失败沿用现状 |
| U-材料不足 | 模型返回 skip_reason，或步骤为空 | 材料里没有可讲解的内容 | 沿用 422 COURSE_MATERIAL_INSUFFICIENT | 沿用现有材料不足表现 |
| U-hint 与 bullets 不变 | 模型返回 hint 对象，且 bullets 每一项是对象 | 与 hint 对象、追问要点对象补回后的现状相同 | hint 和 bullets 仍按对象解析。这次不改这两处说明和示例 | 字符串 hint 或字符串 bullets 仍按现有失败处理 |

</frozen-after-approval>

## 现状（origin/main 94b1f96e）

- 失败原文：`/opt/qlutch/log/step-course-failures/20261225T070246.359Z-pack_9e100d49f5322b81a1dc50313a2cb552-pack.txt`。文件本身是模型返回的 JSON 文本，没有单独的 stage 头。stage 和 validation_item 在 api.log：`2026/12/25 15:02:46 ERROR step course generation failed stage=json_parse pack_id=pack_9e100d49f5322b81a1dc50313a2cb552 node_id="" duration_ms=30135 validation_item="invalid character '.' after object key:value pair"`，`raw_file` 指向上述文件，`raw_complete=true`。随后 `result=COURSE_GENERATE_FAILED`。
- 原文第 105 行：
  ```
              {"text": "中等/困难样本稀缺".replace("中等/困难样本", "Medium/Hard 样本")}
  ```
  这是第 2 步第二个 knowledge_point 的 underlines[1].text。全文只有这一处 `.replace`。
- 同一块第 102 行 text：「维度二，信息量不均（Informativeness）：Easy 样本占主导，模型已经充分学习；Medium/Hard 样本稀缺，但训练价值最高。」正文里的片段是「Medium/Hard 样本稀缺」，不是「中等/困难样本稀缺」。
- 去掉这段 `.replace`、只留下字符串 `"中等/困难样本稀缺"` 后，整份 JSON 可以解析。解析后 3 个步骤共 4 个 hint，都是对象。各步 explain_more.bullets 和 more_details.bullets 的每一项都是含 lead 和 text 的对象。
- `services/airuntime/prompt_defaults.go` 第 440 行起是现行 `DefaultS03Prompt`。
- 第 468 行：
  ```
  - knowledge_point：知识要点。text 是正文。underlines 只列出需要加下划线的片段，不要整段划线。没有可划片段时 underlines 为 []。
  ```
- 第 489–494 行是 hint 对象说明。第 548–553 行是 hint 对象示例。第 575 行是 hint 自检。这次不改。
- 第 502–504 行是追问 bullets 对象说明。第 557–560 行示例的 bullets 已是 `[{"lead": "要点", "text": "说明"}]`。第 577 行是 bullets 自检。这次不改。
- 第 510–511 行：
  ```
  【输出】
  只输出一个 JSON 对象：
  ```
- 第 525 行示例 underlines 是 `[{"text": "要点片段"}]`，本身是 JSON 字面量。这次不改示例结构。
- 第 568–579 行输出前自检。第 571 行：「3. 每块都有 type。knowledge_point 的 underlines 只包含该块正文中的片段。」第 579 行：「11. 只输出了一个 JSON 对象。」没有写合法 JSON，也没有写字符串后不得有方法调用。
- `services/airuntime/scene.go` `RunS03Course` 第 563–564 行：`template := DefaultS03Prompt`，并放入 `TemplateVersion`。
- `services/api/internal/knowledge/step_course.go` 第 85–87 行：`stepCourseUnderlineSpan.Text` 是 string。第 162–166 行：找到未删除的已有课程就直接返回，否则 `generateStepCourse`。`generateStepCourse` 调用 `RunS03Course`。解析或校验失败返回 `COURSE_GENERATE_FAILED`。stage 为 json_parse 或 validation 时保存完整返回。
- `services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse` 再次调用 `generateStepCourse`。
- `services/api/internal/knowledge/step_course_gen_log.go` 第 38–45 行：JSON 解不开时 stage 为 json_parse。这次不改这些判定。
- `services/api/internal/knowledge/errors.go`：`COURSE_GENERATE_FAILED` 消息「课程生成失败」，HTTP 502。`COURSE_MATERIAL_INSUFFICIENT` 消息「材料不足以生成课程」，HTTP 422。
- 客户端失败时顶部胶囊显示「生成失败，请重试」，保留返回。Android `CourseUi.kt`，iOS `CourseView.swift`。
- `services/airuntime/prompt_s03_replace_test.go` 断言 `DefaultS03Prompt` 以「只输出了一个 JSON 对象。」结尾。新自检插在这一句之前，保留结尾，现有测试不用改。

## 拟改的提示词原文

下面只写进计划，不改 Go 文件。以后实现时只改 `DefaultS03Prompt`。

### 1. 【输出】写明 JSON 字面量

把第 511 行：

```
只输出一个 JSON 对象：
```

换成：

```
只输出一个 JSON 对象。每个值都必须是 JSON 字面量。字符串后面不得跟 .replace 等方法调用。
```

输出示例本身不改。

### 2. underlines[].text 原样摘取

把第 468 行：

```
- knowledge_point：知识要点。text 是正文。underlines 只列出需要加下划线的片段，不要整段划线。没有可划片段时 underlines 为 []。
```

换成：

```
- knowledge_point：知识要点。text 是正文。underlines 只列出需要加下划线的片段，不要整段划线。没有可划片段时 underlines 为 []。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。
```

### 3. 输出前自检

在第 579 行「11. 只输出了一个 JSON 对象。」之前，插入：

```
11. 输出是合法 JSON。每个值都是 JSON 字面量，没有字符串后的方法调用。
```

原来的第 11 条顺延为第 12 条，文字不改，仍是结尾「只输出了一个 JSON 对象。」

同时把第 571 行补上原样摘取，不改它已有的意思：

```
3. 每块都有 type。knowledge_point 的 underlines 只包含该块正文中的片段。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。
```

hint 自检第 7 条、bullets 自检第 9 条不改。

## 用户路径

每条写：从哪里进入、当时有没有知识包或落库课程这类前置条件、会不会发请求、成功后看到什么、失败后看到什么。

### 路径 1 · 聊天页选「分步课程」，点「开始课程」，还没有落库课程，生成成功

- 进入：导入材料后的 AI 聊天页，第三项「分步课程」，主按钮「开始课程」。
- 前置：已登录。照片导入后如果还没有知识包，点「开始课程」会先建包并上传材料；已有知识包时复用。这个用户、知识包还没有未删除的落库课程。
- 请求：会发 `POST /v1/knowledge/packs/{pack_id}/step-courses`。没有落库课程时，服务端调用模型，使用改后的 `DefaultS03Prompt`，生成并落库。
- 成功：生成中页面结束后进入章节页。落库内容是合法 JSON。underlines[].text 从该块 text 原样摘取。hint 仍是对象。followups 的 bullets 每一项仍是含 lead 和 text 的对象。
- 失败：见路径 3。

### 路径 2 · 知识地图知识点选「AI私教」，点「开始学习」，还没有落库课程，生成成功

- 进入：知识包详情的知识地图，点知识点，学习方式选「AI私教」，点「开始学习」。
- 前置：已登录，已有知识包。该知识点还没有未删除的落库课程。
- 请求：会发同一个创建或读取接口，带该知识点 `node_id`。服务端使用改后的 `DefaultS03Prompt` 生成并落库。
- 成功：生成中页面结束后是该知识点的章节页。JSON 字面量和 underlines 原样摘取的规则与路径 1 相同。
- 失败：见路径 3。

### 路径 3 · 现在的生成失败，包括 15:02:46 这次

- 进入：路径 1 或路径 2 打开课程页之后，生成没有成功。15:02:46 这次是 pack_9e100d49f5322b81a1dc50313a2cb552 生成失败，stage=json_parse，duration_ms=30135。
- 前置：请求已经发出，当时没有可直接返回的落库课程，服务端已经调用模型。
- 请求：创建或读取分步课程失败。接口返回 `COURSE_GENERATE_FAILED`，HTTP 502，消息「课程生成失败」。
- 成功：不适用。
- 失败：停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。这次不改这个界面。原文在 `/opt/qlutch/log/step-course-failures/20261225T070246.359Z-pack_9e100d49f5322b81a1dc50313a2cb552-pack.txt`。第 2 步 knowledge_point 的 underlines[1].text 是 `"中等/困难样本稀缺".replace("中等/困难样本", "Medium/Hard 样本")`。validation_item 是 `invalid character '.' after object key:value pair`。同一份返回的 hint 已是对象，followups 的 bullets 已是 lead/text 对象。提示词改完之前，同样在字符串后写方法调用的返回仍会失败。提示词改完之后，如果模型仍这样返回，失败表现不变，失败日志也保持现状。解析器不执行、也不剥掉这段表达式。

### 路径 4 · 已有落库课程，再次进入

- 进入：路径 1 或路径 2 的同一个入口，再打开同一门课。
- 前置：这门课程已经落库，且没有删除。
- 请求：会发同一个接口。服务端直接返回已落库内容，不再调用模型，不因这次提示词改动重新生成。
- 成功：进入章节页，内容仍是原来落库的课程。
- 失败：读取失败沿用现状。这条不生成。

### 路径 5 · 章节页「重新生成」

- 进入：章节页滑到底，点「重新生成」。
- 前置：这门课程已经存在。用户明确要求重新生成。
- 请求：会发 `POST /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/regenerate`。服务端再次调用 `generateStepCourse`，使用同一份改后的 `DefaultS03Prompt`。
- 成功：用新生成的内容覆盖这门课程，回到章节页。新内容是合法 JSON，字符串后面没有方法调用，underlines[].text 从该块 text 原样摘取。
- 失败：停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。若返回仍在字符串后写方法调用，仍按现有 json_parse 失败处理。

### 路径 6 · 失败后再次进入，重新请求生成

- 进入：上次生成失败后离开课程页，再从路径 1 或路径 2 进入。
- 前置：上次失败没有落库课程。已有知识包。
- 请求：会再次发创建或读取接口。没有未删除的落库课程时，服务端再次生成，使用改后的 `DefaultS03Prompt`。
- 成功：进入章节页。返回是合法 JSON，字符串后面没有方法调用。
- 失败：仍停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。

### 路径 7 · 材料不足，不是这次的解析失败

- 进入：路径 1 或路径 2。
- 前置：模型返回了 skip_reason，或步骤为空。
- 请求：会发创建或读取接口。接口返回 422 `COURSE_MATERIAL_INSUFFICIENT`。
- 成功：不适用。
- 失败：沿用现有材料不足表现。这次不改。

## Code Map

以后会改：
- `services/airuntime/prompt_defaults.go` `DefaultS03Prompt` 第 468 行、第 511 行、第 571 行，以及第 579 行之前 -- 只改 underlines 原样摘取、JSON 字面量说明，以及输出前自检。

以后不改：
- 同文件 `previousDefaultS03Prompt`、`preReplacementCurrentDefaultS03Prompt`、`EffectiveS03Prompt`、`DefaultS04Prompt` -- 比对文本、库存展示规则和用户提问回复提示词保持现状。
- 同文件 `DefaultS03Prompt` 的 hint 说明、hint 示例和 hint 自检 -- 已补回的 hint 对象保持现状。
- 同文件 `DefaultS03Prompt` 的追问 bullets 说明、bullets 示例和 bullets 自检 -- 已补回的 bullets 对象保持现状。
- `services/airuntime/prompt_s03_replace_test.go` -- 现有结尾断言依赖「只输出了一个 JSON 对象。」仍是最后一句。新自检插在它前面，这个测试文件不改。
- `services/airuntime/scene.go` `RunS03Course` -- 继续固定传入 `DefaultS03Prompt`。
- `services/airuntime/remote.go` `completeS03Course` -- 不改。
- `services/api/internal/knowledge/step_course.go` `stepCourseUnderlineSpan`、`stepCourseFollowBullet`、`stepCourseHint`、`generateStepCourse`、`EnsureStepCourse` -- 不改解析类型，不执行或剥掉表达式。
- `services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse`、`maybeUpgradeS03Inventory` -- 不改。
- `services/api/internal/knowledge/step_course_gen_log.go` -- 解析判定和失败日志不改。
- `services/api/internal/knowledge/errors.go` -- `COURSE_GENERATE_FAILED` 不改。
- Android `CourseUi.kt`、iOS `CourseView.swift` -- 不改。

## Tasks & Acceptance

**Execution:**
- [ ] `services/airuntime/prompt_defaults.go` -- 按上面「拟改的提示词原文」改 `DefaultS03Prompt` 的 JSON 字面量说明、underlines[].text 原样摘取，以及输出前自检 -- 让模型输出合法 JSON，并且下划线从该块正文原样摘取

**Acceptance Criteria:**
- AC1: WHEN 没有未删除的落库课程并开始生成，the system shall 使用改后的 `DefaultS03Prompt`，其中写明每个值都必须是 JSON 字面量，字符串后面不得跟 `.replace` 等方法调用，并且 underlines[].text 必须从该块 text 原样摘取。
- AC2: WHEN 用户点「重新生成」，the system shall 使用同一份改后的 `DefaultS03Prompt`。
- AC3: WHEN 模型仍在字符串后写方法调用，the system shall 仍判定生成失败，客户端仍显示顶部胶囊「生成失败，请重试」。解析器不执行、也不剥掉这段表达式。
- AC4: WHEN 已有未删除的落库课程被再次打开，the system shall 直接返回已落库内容，不重新生成。
- AC5: WHEN 检查这次改动，the system shall 只改了 `DefaultS03Prompt`，没有改 hint 口径、追问 bullets 口径、解析判定、失败日志和客户端。

## Implementation Notes

## Open Questions

目前没有开放问题。15:02:46 的失败原文已在内测服务器读到。

## Plan Change Log

## Review Triage Log

- 2026-12-25 15:13 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `d377968da2da972fbd490e46343d5248f9b4e10e`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `31de231b167352e2b87c84d86a0c1f5cfe3935ed` 的父提交是 origin/main `94b1f96e78870966f7a37738d39c460f69498f8b`，只含计划文件，md5 `bd1caedf96f5bd08cdb53b736a41cb45`。代码提交的父提交是计划提交。路线 `full`。
- 改动：`DefaultS03Prompt` 写明每个值都必须是 JSON 字面量，字符串后面不得跟 `.replace` 等方法调用。underlines[].text 必须从该块 text 原样摘取。输出前自检补了合法 JSON 检查，原来的结尾顺延为第 12 条。测试 `TestDefaultS03PromptHintIsObjectExample` 只把期望编号从 11 改成 12，检查的句子没变。
- 未改：hint 和 bullets 的说明、示例、自检，解析判定，失败日志，客户端。没有做字段值转码。解析器不执行也不剥掉表达式。
- 核对：`go test ./...`（airuntime）、`go test ./internal/knowledge/`、`services/api` 与 `services/airuntime` 的 `go build ./...` 通过。
- 必改：无。
- 建议：无。

## Design Notes

- 这次失败发生在 JSON 语法阶段，不是 hint 或 bullets 的类型错误。hint 和 bullets 这次已经是对象，所以不回头改那两处口径。
- 不采用让解析器执行或剥掉 `.replace`。那会把模型输出里的代码表达式当成可接受内容，也会改掉现有失败判定。
- 下划线原文先写成「中等/困难样本稀缺」，再用 `.replace` 试图改回「Medium/Hard 样本」。所以除了禁止字符串后的方法调用，还要求 underlines[].text 从该块 text 原样摘取。
- 新自检插在「只输出了一个 JSON 对象。」之前，保留现有测试检查的结尾。

## Verification

**Commands:**
- `cd services/airuntime && go test ./... -count=1` -- expected: 提示词相关单元测试通过
- `cd services/api && go test ./internal/knowledge/ -count=1` -- expected: 分步课程解析和失败日志相关单元测试通过
- `cd services/api && go build ./...` -- expected: 编译通过

**Manual checks (if no CLI):**
- 代码检查：`DefaultS03Prompt` 写明每个值都必须是 JSON 字面量，字符串后面不得跟 `.replace` 等方法调用。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。输出前自检有一条：输出是合法 JSON，没有字符串后的方法调用。hint 说明和示例、bullets 说明和示例、解析判定、失败日志和客户端相对基线无改动。
- 界面由辉在交付后手动测试。本步不安排界面自测，不合 main，不部署，不打包，不装真机。
