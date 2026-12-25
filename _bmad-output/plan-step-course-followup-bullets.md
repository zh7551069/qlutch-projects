---
title: '分步课程提示词补回追问要点对象'
type: bugfix
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: 'b4df76bf0617aaba522277a47457309a46100254'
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
本计划只做规划。产品经理核对通过之前不改代码，也不提交本文件。核对通过后先把计划单独提交，再开始改代码。计划和第一笔代码不能在同一次提交。
status 保持 draft。review 留空，评审结论由产品经理核对后在单独的评审提交里填写，全栈不自己填。
辉 2026-12-25 14:33 前后原文：「还是生成失败，你看一下日志，什么原因」
辉 2026-12-25 14:36 Asia/Shanghai 原文：「改代码，别等我确认」
「别等我确认」不跳过计划。本步只写计划。不合 main，不部署，不打包，不装真机。
基线：origin/main b4df76bf0617aaba522277a47457309a46100254，分步课程提示词补回 hint 对象的普通合并。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/step-course-followup-bullets-plan，分支 cursor/step-course-followup-bullets-plan。
本切片只改生成提示词里的追问 bullets 形状说明、输出示例和输出前自检，没有界面设计稿。客户端界面不改。
risk 为 medium：提示词写偏时，新生成或重新生成仍可能把 bullets 的每一项写成字符串，用户继续看到生成失败。不改解析判定，所以字符串要点仍会失败，不会把错误课程落库。
模板建议 900–1600 tokens；按要求逐条写用户路径，并写出拟改的提示词原文，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 2026-12-25 14:33:30 Asia/Shanghai，知识包 pack_839a33a4fceb2732ad118eb69538c717 生成分步课程失败，stage=json_parse，duration_ms=19274。错误是 `json: cannot unmarshal string into stepCourseContent.steps.0.followups.explain_more.bullets.0 of type knowledge.stepCourseFollowBullet`。完整返回在内测服务器 `/opt/qlutch/log/step-course-failures/20261225T063330.889Z-pack_839a33a4fceb2732ad118eb69538c717-pack.txt`，本机没有副本，这次没有独立读到原文。按已核对的记录：课程标题「MinerU v2.5-Pro：数据驱动的新范式」，3 个步骤；每一步的 followups.explain_more.bullets 和 followups.more_details.bullets 都是字符串数组。同一份返回里的 4 个 hint 都是对象，mode 为 remove_option。更早的 hint 字符串失败已在内测修好。内测 API 二进制的 vcs.revision 是 b4df76bf0617aaba522277a47457309a46100254。

服务端 `stepCourseFollowBullet` 有 Lead 和 Text。`stepCourseFollowup.Bullets` 是 `[]stepCourseFollowBullet`。bullets 的一项是字符串时，JSON 解不开，生成失败。现行 `DefaultS03Prompt` 第 502 行只写「每条有非空 lead，和 bullets 数组。」，没有写每一项是对象。输出示例第 556–557 行两处都是 `"bullets": []`，没有给出 `{"lead": "要点", "text": "说明"}`。替换前的默认提示词写明每项有 lead 和 text，explain_more 的示例是对象数组。14:00:23 那次完整返回的结尾已经是字符串要点，当时先在 hint 上解析失败，所以没有暴露 bullets。

**Approach:** 只改 `services/airuntime/prompt_defaults.go` 里 `DefaultS03Prompt` 的追问 bullets 形状说明、输出示例里的两处 bullets，以及输出前自检。写明 bullets 是数组，每一项是对象，字段为 lead 和 text，不是字符串；没有要点时为空数组。输出示例的 explain_more 和 more_details 都给出一项 `{"lead": "要点", "text": "说明"}`。不把服务端改成接受字符串 bullets。不改 hint 处理、解析判定、失败日志、客户端和已确认的交互口径。

**Success signal:** 还没有落库课程时再次生成，或用户点「重新生成」时，模型按提示词把 followups.explain_more.bullets 和 followups.more_details.bullets 的每一项写成含 lead 和 text 的对象，或在没有要点时写成空数组。解析和校验通过后，用户进入章节页。若模型仍返回字符串要点，客户端失败表现与现在相同，服务端仍按现有规则记失败日志。

## Boundaries & Constraints

**Always:**
- 只改 `DefaultS03Prompt` 的追问 bullets 形状说明、输出示例中 explain_more 和 more_details 的 bullets，以及输出前自检里补上的 bullets 检查。内容区 blocks、hint、材料不足的写法保持现状。
- bullets 的每一项是对象，字段为 lead 和 text。没有要点时 bullets 为空数组。
- 输出示例的两处 bullets 都不能再是空数组，都要给出 `{"lead": "要点", "text": "说明"}`。
- 生成课程走 `RunS03Course`。它把 `DefaultS03Prompt` 放进 `TemplateVersion`。`completeS03Course` 在 `TemplateVersion` 非空时用这份正文，只有为空时才读库存。因此生成使用 `DefaultS03Prompt`，不使用库存正文。
- 首次生成和「重新生成」都经过 `generateStepCourse`，都使用同一份 `DefaultS03Prompt`。
- 已有未删除的落库课程再次打开时，直接返回已落库内容，不重新生成。

**Never:**
- 不把服务端改成接受字符串 bullets，不给 `stepCourseFollowBullet` 加自定义解析。
- 不改 hint 的提示词、`stepCourseHint` 和 hint 校验。
- 不改解析是否通过的判定，不改失败日志和完整返回文件，不改客户端，不改已确认的交互口径。
- 不改 `previousDefaultS03Prompt`、`preReplacementCurrentDefaultS03Prompt`、`EffectiveS03Prompt`、`DefaultS04Prompt` 和库存升级。
- 不改 Android、iOS、鸿蒙。
- 不把版本号或接口地址写进仓库。
- 本步不合 main，不部署，不打包，不装真机。计划核对通过前不提交本计划，也不改代码。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| B-成功 | 提示词改后，模型按示例返回 bullets 对象 | 没有未删除的落库课程，或用户点了重新生成 | explain_more.bullets 和 more_details.bullets 的每一项是对象，含 lead 和 text；没有要点时为空数组。解析和校验通过后落库，进入章节页 | 无 |
| B-仍是字符串 | 模型仍把 bullets 的项写成字符串 | 与 14:33:30 这次相同 | 仍按现有解析失败处理，不落库 | 接口仍返回 COURSE_GENERATE_FAILED，HTTP 502。客户端顶部胶囊「生成失败，请重试」，保留返回。失败日志保持现状 |
| B-已有课程 | 再次打开已落库课程 | 已有未删除的落库课程 | 直接返回已落库内容，不调用模型，不因提示词改动重新生成 | 读取失败沿用现状 |
| B-材料不足 | 模型返回 skip_reason，或步骤为空 | 材料里没有可讲解的内容 | 沿用 422 COURSE_MATERIAL_INSUFFICIENT | 沿用现有材料不足表现 |
| B-hint 不变 | 模型返回 hint 对象 | 与 hint 对象补回后的现状相同 | hint 仍按对象解析。这次不改 hint 说明和示例 | 字符串 hint 仍按现有失败处理 |

</frozen-after-approval>

## 现状（origin/main b4df76bf）

- `services/airuntime/prompt_defaults.go` 第 440 行起是现行 `DefaultS03Prompt`。
- 第 498–503 行现行【追问】：
  ```
  【追问】
  - 每一步给出 followups.explain_more 和 followups.more_details。
  - explain_more 换一种说法把本步骤再讲一遍。
  - more_details 补充本步骤在材料里的更多细节。
  - 每条有非空 lead，和 bullets 数组。
  - 仍然只依据材料。
  ```
- 第 555–558 行现行输出示例：
  ```
      "followups": {
        "explain_more": {"lead": "回复开头", "bullets": []},
        "more_details": {"lead": "回复开头", "bullets": []}
      }
  ```
- 第 566–576 行输出前自检检查了 hint 是对象，没有检查 bullets 的每一项是不是对象。第 575 行只写「课程标题、步骤、讲解、题目和追问都能在材料中找到依据。」
- 第 489–494 行和第 535–554 行已经是 hint 对象说明和 hint 对象示例。这次不改。
- 替换前默认提示词 `preReplacementCurrentDefaultS03Prompt` 第 355–359 行：
  ```
  【追问】
  - 每一步给出 followups，供讲解或答后讲解里的固定追问使用：
    - explain_more：「讲解」。换一种说法把本步骤再讲一遍。
    - more_details：「更多细节」或「告诉我更多细节」。补充本步骤在材料里的更多细节。
  - 每条回复有 lead（开头段，不能为空）和 bullets（要点列表，每项有 lead 和 text；没有要点时为空数组）。
  ```
- 同一份替换前正文第 417–420 行：
  ```
      "followups": {
        "explain_more": {"lead": "回复开头", "bullets": [{"lead": "要点", "text": "说明"}]},
        "more_details": {"lead": "回复开头", "bullets": []}
      }
  ```
- 同一份替换前正文第 434 行自检只要求两条 followup 的 lead 非空，没有单独写 bullets 的项是对象。对象形状由说明和 explain_more 示例给出。
- `DefaultS04Prompt` 第 594–597 行是用户自己提问时的回复示例，bullets 已经是 `[{"lead": "要点", "text": "说明"}]`。这次生成失败走的是 `DefaultS03Prompt`，不改 S04。
- `services/airuntime/scene.go` `RunS03Course` 第 563–564 行：`template := DefaultS03Prompt`，并放入 `TemplateVersion`。
- `services/airuntime/remote.go` `completeS03Course` 第 809–815 行：`TemplateVersion` 非空时用调用方传入的正文；为空时才 `lookupScenePrompt(SceneS03)` 并经过 `EffectiveS03Prompt`。生成路径传入的是 `DefaultS03Prompt`，所以不读库存。
- `services/api/internal/knowledge/step_course.go` 第 121–129 行：`stepCourseFollowup.Bullets` 是 `[]stepCourseFollowBullet`，`stepCourseFollowBullet` 字段为 Lead、Text。
- 同文件 `EnsureStepCourse` 第 162–166 行：找到未删除的已有课程就直接返回，否则 `generateStepCourse`。
- `generateStepCourse` 第 349 行调用 `RunS03Course`。解析或校验失败返回 `COURSE_GENERATE_FAILED`。第 365 行在 stage 为 json_parse 或 validation 时保存完整返回。
- `services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse` 第 56 行再次调用 `generateStepCourse`。
- `services/api/internal/knowledge/step_course_gen_log.go` 第 38–45 行：JSON 解不开时 stage 为 json_parse。第 71–72 行只检查两条 followup 的 lead 非空，不检查 bullets 的项。这次不改这些判定。
- `services/api/internal/knowledge/errors.go`：`COURSE_GENERATE_FAILED` 消息「课程生成失败」，HTTP 502。
- 客户端失败时顶部胶囊显示「生成失败，请重试」，保留返回。Android `CourseUi.kt`，iOS `CourseView.swift`。
- 客户端读取 bullets 时只收对象。Android `CourseContentParse.kt` `parseBullets` 第 125–132 行跳过不是对象的项。iOS `CourseRemote.swift` 第 220–224 行只把 `[[String: Any]]` 当作 bullets。若服务端改成接受字符串并原样落库，客户端会丢掉这些要点。这是不放宽解析的另一个原因。
- 库存升级 `maybeUpgradeS03Inventory` 只在库存为空、占位种子、等于 `previousDefaultS03Prompt` 或等于 `preReplacementCurrentDefaultS03Prompt` 时写成当前 `DefaultS03Prompt`。生成不读库存。这次不改库存升级。若库存里已经是改之前的现行 `DefaultS03Prompt`，后台展示仍可能是改之前的正文；生成仍用代码里的 `DefaultS03Prompt`。

## 拟改的提示词原文

下面只写进计划，不改 Go 文件。

### 1. 【追问】的 bullets 说明

把第 502 行：

```
- 每条有非空 lead，和 bullets 数组。
```

换成：

```
- 每条回复有 lead（开头段，不能为空）和 bullets（要点列表）。
- bullets 是数组。每一项是对象，不是字符串。对象有两个字段：lead 和 text。
- 没有要点时 bullets 为空数组。
```

同一节其余句子不改：每一步给出 followups.explain_more 和 followups.more_details；explain_more 换一种说法把本步骤再讲一遍；more_details 补充本步骤在材料里的更多细节；仍然只依据材料。

### 2. 输出示例的 followups

把第 555–558 行：

```
      "followups": {
        "explain_more": {"lead": "回复开头", "bullets": []},
        "more_details": {"lead": "回复开头", "bullets": []}
      }
```

换成：

```
      "followups": {
        "explain_more": {"lead": "回复开头", "bullets": [{"lead": "要点", "text": "说明"}]},
        "more_details": {"lead": "回复开头", "bullets": [{"lead": "要点", "text": "说明"}]}
      }
```

两处示例的 bullets 都是对象数组，每一项有 lead 和 text。替换前示例只在 explain_more 给出对象，more_details 仍是空数组。14:33:30 这次两处都是字符串数组，所以两处都给出对象示例。没有要点时仍可为空数组，这一点写在【追问】说明里，不靠空数组示例表达。

示例后面第 564 行「示例里的 blocks 只说明字段，不表示每一步都要输出全部类型。」保留。questions 里的 hint 对象示例保留。

### 3. 输出前自检

在第 575 行「9. 课程标题、步骤、讲解、题目和追问都能在材料中找到依据。」之前，插入：

```
9. 每一步的 followups.explain_more.bullets 和 followups.more_details.bullets 是数组。每一项是对象，不是字符串，对象有 lead 和 text。没有要点时 bullets 为空数组。两条回复的 lead 都非空。
```

原来的第 9、10 条顺延为第 10、11 条，文字不改。hint 自检第 7 条不改。

## 用户路径

每条写：从哪里进入、当时有没有知识包或落库课程这类前置条件、会不会发请求、成功后看到什么、失败后看到什么。

### 路径 1 · 聊天页选「分步课程」，点「开始课程」，还没有落库课程，生成成功

- 进入：导入材料后的 AI 聊天页，第三项「分步课程」，主按钮「开始课程」。
- 前置：已登录。照片导入后如果还没有知识包，点「开始课程」会先建包并上传材料；已有知识包时复用。这个用户、知识包还没有未删除的落库课程。
- 请求：会发 `POST /v1/knowledge/packs/{pack_id}/step-courses`。没有落库课程时，服务端调用模型，使用改后的 `DefaultS03Prompt`，生成并落库。
- 成功：生成中页面结束后进入章节页。落库的每一步里，followups.explain_more.bullets 和 followups.more_details.bullets 的每一项是含 lead 和 text 的对象，或没有要点时为空数组。之后点「讲得简单一点」或「更多细节」时，追问回复仍显示 lead 和要点。
- 失败：见路径 3。

### 路径 2 · 知识地图知识点选「AI私教」，点「开始学习」，还没有落库课程，生成成功

- 进入：知识包详情的知识地图，点知识点，学习方式选「AI私教」，点「开始学习」。
- 前置：已登录，已有知识包。该知识点还没有未删除的落库课程。
- 请求：会发同一个创建或读取接口，带该知识点 `node_id`。服务端使用改后的 `DefaultS03Prompt` 生成并落库。
- 成功：生成中页面结束后是该知识点的章节页。bullets 对象规则与路径 1 相同。
- 失败：见路径 3。

### 路径 3 · 现在的生成失败，包括 14:33:30 这次

- 进入：路径 1 或路径 2 打开课程页之后，生成没有成功。14:33:30 这次是 pack_839a33a4fceb2732ad118eb69538c717 生成失败，stage=json_parse，duration_ms=19274。
- 前置：请求已经发出，当时没有可直接返回的落库课程，服务端已经调用模型。
- 请求：创建或读取分步课程失败。接口返回 `COURSE_GENERATE_FAILED`，HTTP 502，消息「课程生成失败」。
- 成功：不适用。
- 失败：停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。这次不改这个界面。按已核对的记录，这次 3 个步骤的 explain_more.bullets 和 more_details.bullets 都是字符串数组，解析停在第 1 步的 explain_more.bullets[0]。同一份返回的 4 个 hint 都是对象。失败原文文件这次没有在本机独立读到。提示词改完之前，同样的字符串要点仍会失败。提示词改完之后，如果模型仍返回字符串要点，失败表现不变，失败日志也保持现状。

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
- 成功：用新生成的内容覆盖这门课程，回到章节页。新内容里的 bullets 每一项是含 lead 和 text 的对象，或没有要点时为空数组。
- 失败：停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。若返回的 bullets 仍是字符串数组，仍按现有失败处理。

### 路径 6 · 失败后再次进入，重新请求生成

- 进入：上次生成失败后离开课程页，再从路径 1 或路径 2 进入。
- 前置：上次失败没有落库课程。已有知识包。
- 请求：会再次发创建或读取接口。没有未删除的落库课程时，服务端再次生成，使用改后的 `DefaultS03Prompt`。
- 成功：进入章节页，bullets 的每一项为对象，或没有要点时为空数组。
- 失败：仍停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。

### 路径 7 · 材料不足，不是这次的解析失败

- 进入：路径 1 或路径 2。
- 前置：模型返回了 skip_reason，或步骤为空。
- 请求：会发创建或读取接口。接口返回 422 `COURSE_MATERIAL_INSUFFICIENT`。
- 成功：不适用。
- 失败：沿用现有材料不足表现。这次不改。

## Code Map

以后会改：
- `services/airuntime/prompt_defaults.go` `DefaultS03Prompt` 第 502 行、第 555–558 行，以及输出前自检 -- 只改追问 bullets 形状说明、输出示例里的两处 bullets、以及 bullets 自检。
- `services/airuntime/prompt_s03_replace_test.go` 或同包新的测试 -- 断言输出示例的 explain_more 和 more_details 都含 `"bullets": [{"lead": "要点", "text": "说明"}]`，并写明 bullets 的每一项是对象、不是字符串。现有检查开头、结尾、11 种 blocks 和 hint 对象的断言应继续通过。

以后不改：
- 同文件 `previousDefaultS03Prompt`、`preReplacementCurrentDefaultS03Prompt`、`EffectiveS03Prompt`、`DefaultS04Prompt` -- 比对文本、库存展示规则和用户提问回复提示词保持现状。
- 同文件 `DefaultS03Prompt` 的 hint 说明、hint 示例和 hint 自检 -- 已补回的 hint 对象保持现状。
- `services/airuntime/scene.go` `RunS03Course` -- 继续固定传入 `DefaultS03Prompt`。
- `services/airuntime/remote.go` `completeS03Course` -- 不改。
- `services/api/internal/knowledge/step_course.go` `stepCourseFollowBullet`、`stepCourseHint`、`generateStepCourse`、`EnsureStepCourse` -- 不改解析类型，不接受字符串 bullets。
- `services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse`、`maybeUpgradeS03Inventory` -- 不改。
- `services/api/internal/knowledge/step_course_gen_log.go` -- 解析判定和失败日志不改。
- `services/api/internal/knowledge/errors.go` -- `COURSE_GENERATE_FAILED` 不改。
- `services/api/internal/knowledge/prompt_admin.go` -- 不改。
- Android `CourseUi.kt`、`CourseLogic.kt`、`CourseContentParse.kt`，iOS `CourseView.swift`、`CourseRemote.swift` -- 不改。

## Tasks & Acceptance

**Execution:**
- [ ] `services/airuntime/prompt_defaults.go` -- 按上面「拟改的提示词原文」改 `DefaultS03Prompt` 的追问 bullets 说明、输出示例两处 bullets 和 bullets 自检 -- 让模型看到 bullets 每一项是含 lead 和 text 的对象
- [ ] `services/airuntime/prompt_s03_replace_test.go` -- 补单元测试，锁住两处 bullets 对象示例和「每一项是对象，不是字符串」的说明 -- 防止输出示例再变回空数组

**Acceptance Criteria:**
- AC1: WHEN 没有未删除的落库课程并开始生成，the system shall 使用改后的 `DefaultS03Prompt`，其中输出示例的 explain_more.bullets 和 more_details.bullets 都含 `{"lead": "要点", "text": "说明"}`，且写明每一项是对象，不是字符串。
- AC2: WHEN 用户点「重新生成」，the system shall 使用同一份改后的 `DefaultS03Prompt`。
- AC3: WHEN 模型仍返回字符串 bullets，the system shall 仍判定生成失败，客户端仍显示顶部胶囊「生成失败，请重试」。
- AC4: WHEN 已有未删除的落库课程被再次打开，the system shall 直接返回已落库内容，不重新生成。
- AC5: WHEN 检查这次改动，the system shall 没有改 hint 处理、解析判定、失败日志、客户端和 `stepCourseFollowBullet`。

## Implementation Notes

## Open Questions

目前没有开放问题。14:33:30 的失败原文在内测服务器，本机没有读到；计划按已核对的记录写该次失败，不据此改解析判定。

## Plan Change Log

## Review Triage Log

- 2026-12-25 14:46 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `86c4c13301f498d91b3ae5d7a9946ca5a907d644`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `873db54aa669d6f66d4a64f29bd4d3273e730ec6` 的父提交是 origin/main `b4df76bf0617aaba522277a47457309a46100254`，只含计划文件，md5 `86a8810092b8b76898c039915e3a13df`。代码提交的父提交是计划提交，只含 `services/airuntime/prompt_defaults.go` 和 `services/airuntime/prompt_s03_replace_test.go`。路线 `full`。
- 改动：`DefaultS03Prompt` 写明追问 bullets 是数组，每一项是对象，不是字符串，对象有 lead 和 text；没有要点时为空数组。输出示例的 explain_more 和 more_details 的 bullets 都是 `[{"lead": "要点", "text": "说明"}]`。输出前自检补了 bullets 对象检查。
- 未改：hint 正文、`stepCourseFollowBullet`、解析判定、失败日志、客户端、S04 和库存升级。服务端没有改成接受字符串 bullets。
- 核对：`go test ./...`（airuntime）、`go test ./internal/knowledge/`、`go build ./...` 通过。
- 必改：无。
- 建议：无。

## Design Notes

- 补回的是替换前说明里的 bullets 对象项，以及 explain_more 示例里的 `{"lead": "要点", "text": "说明"}`。不把现行内容区 blocks 示例改回旧讲解结构。
- 替换前 more_details 示例是空数组。这次两处失败都是字符串数组，所以 more_details 示例也给出同一对象项。空数组仍表示没有要点。
- 不采用让服务端接受字符串 bullets。字符串项没有 lead 和 text 两个字段。客户端读取 bullets 时跳过不是对象的项，放宽服务端会让要点在客户端丢失。hint 切片也是补回提示词里的对象，没有放宽解析。

## Verification

**Commands:**
- `cd services/airuntime && go test ./... -count=1` -- expected: 提示词相关单元测试通过
- `cd services/api && go test ./internal/knowledge/ -count=1` -- expected: 分步课程解析和失败日志相关单元测试通过
- `cd services/api && go build ./...` -- expected: 编译通过

**Manual checks (if no CLI):**
- 代码检查：`DefaultS03Prompt` 的输出示例 explain_more 和 more_details 的 bullets 不再是空数组，示例项是对象，字段为 lead 和 text。追问说明写明每一项是对象，不是字符串。hint 说明和示例、`stepCourseFollowBullet`、解析判定、失败日志和客户端相对基线无改动。
- 界面由辉在交付后手动测试。本步不安排界面自测，不合 main，不部署，不打包，不装真机。
