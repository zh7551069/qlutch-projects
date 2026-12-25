---
title: '分步课程提示词补回 hint 对象'
type: bugfix
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: '5f45ad0546766e7ef05ab298ff2d1ad0d02a355b'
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
辉 2026-12-25 14:01 Asia/Shanghai 原文：「找到原因了吗？能修改代码了吗？」
辉 2026-12-25 14:02 Asia/Shanghai 原文：「改」
本步只写计划。不合 main，不部署，不打包，不装真机。
基线：origin/main 5f45ad0546766e7ef05ab298ff2d1ad0d02a355b，分步课程生成失败完整返回日志的普通合并。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/step-course-hint-prompt-plan，分支 cursor/step-course-hint-prompt-plan。
本切片只改生成提示词里的 hint 形状说明和输出示例，没有界面设计稿。客户端界面不改。
risk 为 medium：提示词写偏时，新生成或重新生成仍可能把 hint 写成字符串，或把 mode 写在题目上，用户继续看到生成失败。不改解析判定，所以错误形状仍会失败，不会把错误课程落库。
模板建议 900–1600 tokens；按要求逐条写用户路径，并写出拟改的提示词原文，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 2026-12-25 14:00:23 Asia/Shanghai，知识包 pack_132a42d5bb924cf475210a2ed6de5613 生成分步课程失败。课程标题按产品经理描述为「MinerU v2.5-Pro：数据驱动的新范式」。失败原文路径为 `/opt/qlutch/log/step-course-failures/20261225T060023.385Z-pack_132a42d5bb924cf475210a2ed6de5613-pack.txt`。这份文件在内测服务器上，本机没有副本，这次没有独立读到原文。下面按产品经理的描述记录：4 道题的 hint 都是字符串，mode 写在题目上，值为 remove_option，没有 remove_option_id。四句 hint 字符串为：
1. 「回看核心洞察中的箭头结论，注意它先排除了什么、又指向了什么。」
2. 「三个维度各有侧重；覆盖度维度关注训练数据的分布与版式类型。」
3. 「回看信息量不均维度中不同样本的对比，注意谁已被充分学习、谁稀缺却更有价值。」
4. 「回看标注质量问题维度中对 Hard 样本的说明。」
服务端 `stepCourseQuestion.Hint` 的类型是 `stepCourseHint` 对象，hint 是字符串时 JSON 解不开，生成失败。现行 `DefaultS03Prompt` 第 489 行只写「hint 只给方向，不直接给答案。mode 只能是 remove_option 或 first_letter。」，没有写 hint 是对象，也没有写 mode 在 hint 里面。输出示例第 530 行是 `"questions": [],`，没有给出带 hint 对象的题目。替换前的默认提示词 `preReplacementCurrentDefaultS03Prompt` 里有 hint 对象示例。

**Approach:** 只改 `services/airuntime/prompt_defaults.go` 里 `DefaultS03Prompt` 的 hint 形状说明和输出示例。在【步骤选择题】写明 hint 是对象，字段为 mode、remove_option_id、answer_first_letter、text；mode 只能是 remove_option 或 first_letter，并且放在 hint 里面，不要写在题目上。把输出示例里的空 questions 换成一道含 hint 对象的题目。输出前自检补上原来对 hint 对象的检查。不把服务端改成接受字符串 hint。不改解析判定、失败日志、客户端和已确认的交互口径。

**Success signal:** 还没有落库课程时再次生成，或用户点「重新生成」时，模型按提示词把每道题的 hint 写成对象，mode 在 hint 内。解析和校验通过后，用户进入章节页。若模型仍返回字符串 hint，客户端失败表现与现在相同，服务端仍按现有规则记失败日志。

## Boundaries & Constraints

**Always:**
- 只改 `DefaultS03Prompt` 的 hint 形状说明、输出示例中的 questions，以及输出前自检里关于 hint 对象的那一条。内容区 blocks、追问、材料不足的写法保持现状。
- hint 对象字段为 mode、remove_option_id、answer_first_letter、text。
- mode 只能是 remove_option 或 first_letter，且位于 hint 内，不要写在题目上。
- 输出示例的 questions 不能再是空数组，要给出含 hint 对象的题目示例。
- 生成课程走 `RunS03Course`。它把 `DefaultS03Prompt` 放进 `TemplateVersion`。`completeS03Course` 在 `TemplateVersion` 非空时用这份正文，只有为空时才读库存。因此生成使用 `DefaultS03Prompt`，不使用库存正文。
- 首次生成和「重新生成」都经过 `generateStepCourse`，都使用同一份 `DefaultS03Prompt`。
- 已有未删除的落库课程再次打开时，直接返回已落库内容，不重新生成。

**Never:**
- 不把服务端改成接受字符串 hint，不给 `stepCourseHint` 加自定义解析。
- 不改解析是否通过的判定，不改失败日志和完整返回文件，不改客户端，不改已确认的交互口径。
- 不改 `previousDefaultS03Prompt`、`preReplacementCurrentDefaultS03Prompt`、`EffectiveS03Prompt` 和库存升级。
- 不改 Android、iOS、鸿蒙。
- 不把版本号或接口地址写进仓库。
- 本步不合 main，不部署，不打包，不装真机。计划核对通过前不提交本计划，也不改代码。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| H-成功 | 提示词改后，模型按示例返回 hint 对象 | 没有未删除的落库课程，或用户点了重新生成 | hint 是对象，含 mode、remove_option_id、answer_first_letter、text；mode 在 hint 内，值为 remove_option 或 first_letter。解析和校验通过后落库，进入章节页 | 无 |
| H-仍是字符串 | 模型仍把 hint 写成字符串，mode 写在题目上 | 与 14:00:23 这次相同 | 仍按现有解析失败处理，不落库 | 接口仍返回 COURSE_GENERATE_FAILED，HTTP 502。客户端顶部胶囊「生成失败，请重试」，保留返回。失败日志保持现状 |
| H-已有课程 | 再次打开已落库课程 | 已有未删除的落库课程 | 直接返回已落库内容，不调用模型，不因提示词改动重新生成 | 读取失败沿用现状 |
| H-材料不足 | 模型返回 skip_reason，或步骤为空 | 材料里没有可讲解的内容 | 沿用 422 COURSE_MATERIAL_INSUFFICIENT | 沿用现有材料不足表现 |

</frozen-after-approval>

## 现状（origin/main 5f45ad05）

- `services/airuntime/prompt_defaults.go` 第 440 行起是现行 `DefaultS03Prompt`。
- 第 489 行现行 hint 说明：
  `- hint 只给方向，不直接给答案。mode 只能是 remove_option 或 first_letter。`
- 第 530 行现行输出示例：
  `"questions": [],`
- 第 542–551 行输出前自检没有检查 hint 是不是对象，也没有检查 mode 在哪里。
- 替换前默认提示词 `preReplacementCurrentDefaultS03Prompt` 第 348–351 行：
  ```
  - hint：「提示」使用。按已确认口径，提示给方向，不直接给答案：去掉一个错误选项，或露出正确答案的首字母。
    - mode 为 "remove_option" 时，remove_option_id 填一个错误选项的 option_id，answer_first_letter 为空字符串。
    - mode 为 "first_letter" 时，answer_first_letter 填正确选项文字的第一个字或字母，remove_option_id 为空字符串。
    - text 是一句不说出答案、也不复述正确选项文字的方向提示。
  ```
- 同一份替换前正文第 397–415 行的题目示例含 hint 对象：
  ```
        "questions": [
          {
            "hard": false,
            "question": "题干",
            "choices": [
              {"option_id": "a", "text": "选项A"},
              {"option_id": "b", "text": "选项B"},
              {"option_id": "c", "text": "选项C"},
              {"option_id": "d", "text": "选项D"}
            ],
            "correct_option_ids": ["b"],
            "hint": {
              "mode": "remove_option",
              "remove_option_id": "a",
              "answer_first_letter": "",
              "text": "方向提示"
            },
            "explanation": "讲解文字"
          }
        ],
  ```
- 同一份替换前正文第 432 行自检：
  `6. 每道题的 hint：mode 只能是 remove_option 或 first_letter。remove_option 时 remove_option_id 是一个错误选项，且不是正确选项。first_letter 时 answer_first_letter 是正确选项的第一个字或字母。text 没有说出答案。`
- `services/airuntime/scene.go` `RunS03Course` 第 563–564 行：`template := DefaultS03Prompt`，并放入 `TemplateVersion`。
- `services/airuntime/remote.go` `completeS03Course` 第 809–815 行：`TemplateVersion` 非空时用调用方传入的正文；为空时才 `lookupScenePrompt(SceneS03)` 并经过 `EffectiveS03Prompt`。生成路径传入的是 `DefaultS03Prompt`，所以不读库存。
- `services/api/internal/knowledge/step_course.go` `stepCourseHint` 第 109–114 行字段为 mode、remove_option_id、answer_first_letter、text。`stepCourseQuestion.Hint` 是这个结构。
- 同文件 `EnsureStepCourse` 第 162–166 行：找到未删除的已有课程就直接返回，否则 `generateStepCourse`。
- `generateStepCourse` 第 349 行调用 `RunS03Course`。解析或校验失败返回 `COURSE_GENERATE_FAILED`。
- `services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse` 第 56 行再次调用 `generateStepCourse`。
- `services/api/internal/knowledge/step_course_gen_log.go` 第 92–102 行：hint.mode 只能是 remove_option 或 first_letter；remove_option 时 remove_option_id 必须是存在的错误选项；first_letter 时 answer_first_letter 不能为空。这次不改这些判定。
- `services/api/internal/knowledge/errors.go`：`COURSE_GENERATE_FAILED` 消息「课程生成失败」，HTTP 502。
- 客户端失败时顶部胶囊显示「生成失败，请重试」，保留返回。Android `CourseUi.kt`，iOS `CourseView.swift`。
- 库存升级 `maybeUpgradeS03Inventory` 只在库存为空、占位种子、等于 `previousDefaultS03Prompt` 或等于 `preReplacementCurrentDefaultS03Prompt` 时写成当前 `DefaultS03Prompt`。生成不读库存。这次不改库存升级。若库存里已经是改之前的现行 `DefaultS03Prompt`，后台展示仍可能是改之前的正文；生成仍用代码里的 `DefaultS03Prompt`。

## 拟改的提示词原文

下面只写进计划，不改 Go 文件。

### 1. 【步骤选择题】的 hint 说明

把第 489 行：

```
- hint 只给方向，不直接给答案。mode 只能是 remove_option 或 first_letter。
```

换成：

```
- hint：「提示」使用。hint 是对象，不是字符串。按已确认口径，提示给方向，不直接给答案：去掉一个错误选项，或露出正确答案的首字母。
  - hint 对象有四个字段：mode、remove_option_id、answer_first_letter、text。
  - mode 放在 hint 里面，不要写在题目上。mode 只能是 remove_option 或 first_letter。
  - mode 为 "remove_option" 时，remove_option_id 填一个错误选项的 option_id，answer_first_letter 为空字符串。
  - mode 为 "first_letter" 时，answer_first_letter 填正确选项文字的第一个字或字母，remove_option_id 为空字符串。
  - text 是一句不说出答案、也不复述正确选项文字的方向提示。
```

同一节其余句子不改：某一步可以没有题目；整节课程至少有一道选择题；四个选项的单选题；题干不出现正确选项；干扰项来自同一材料；explanation；hard 一律为 false。

### 2. 输出示例的 questions

把第 530 行：

```
      "questions": [],
```

换成：

```
      "questions": [
        {
          "hard": false,
          "question": "题干",
          "choices": [
            {"option_id": "a", "text": "选项A"},
            {"option_id": "b", "text": "选项B"},
            {"option_id": "c", "text": "选项C"},
            {"option_id": "d", "text": "选项D"}
          ],
          "correct_option_ids": ["b"],
          "hint": {
            "mode": "remove_option",
            "remove_option_id": "a",
            "answer_first_letter": "",
            "text": "方向提示"
          },
          "explanation": "讲解文字"
        }
      ],
```

这道示例的 hint 是对象。mode 在 hint 内，值为 remove_option。remove_option_id 为 a，不是正确选项 b。answer_first_letter 为空字符串。text 为「方向提示」。题目上没有 mode。

示例后面第 540 行「示例里的 blocks 只说明字段，不表示每一步都要输出全部类型。」保留。questions 示例表示有题目时的字段形状；某一步可以没有题目，仍按【步骤选择题】原句。

### 3. 输出前自检

在第 548 行「6. 整节课程至少有一道选择题。」之后、现有第 7 条之前，插入替换前正文里的 hint 检查，并写明 hint 是对象、mode 在 hint 内：

```
7. 每道题的 hint 是对象，不是字符串。hint 里的 mode 只能是 remove_option 或 first_letter，mode 不写在题目上。remove_option 时 remove_option_id 是一个错误选项，且不是正确选项。first_letter 时 answer_first_letter 是正确选项的第一个字或字母。text 没有说出答案。
```

原来的第 7、8、9 条顺延为第 8、9、10 条，文字不改。

## 用户路径

每条写：从哪里进入、当时有没有知识包或落库课程这类前置条件、会不会发请求、成功后看到什么、失败后看到什么。

### 路径 1 · 聊天页选「分步课程」，点「开始课程」，还没有落库课程，生成成功

- 进入：导入材料后的 AI 聊天页，第三项「分步课程」，主按钮「开始课程」。
- 前置：已登录。照片导入后如果还没有知识包，点「开始课程」会先建包并上传材料；已有知识包时复用。这个用户、知识包还没有未删除的落库课程。
- 请求：会发 `POST /v1/knowledge/packs/{pack_id}/step-courses`。没有落库课程时，服务端调用模型，使用改后的 `DefaultS03Prompt`，生成并落库。
- 成功：生成中页面结束后进入章节页。落库的每道题 hint 是对象，mode 在 hint 内。之后做题点「提示」时，仍按已确认口径给方向：去掉一个错误选项，或露出正确答案的首字母。
- 失败：见路径 3。

### 路径 2 · 知识地图知识点选「AI私教」，点「开始学习」，还没有落库课程，生成成功

- 进入：知识包详情的知识地图，点知识点，学习方式选「AI私教」，点「开始学习」。
- 前置：已登录，已有知识包。该知识点还没有未删除的落库课程。
- 请求：会发同一个创建或读取接口，带该知识点 `node_id`。服务端使用改后的 `DefaultS03Prompt` 生成并落库。
- 成功：生成中页面结束后是该知识点的章节页。hint 对象规则与路径 1 相同。
- 失败：见路径 3。

### 路径 3 · 现在的生成失败，包括 14:00:23 这次

- 进入：路径 1 或路径 2 打开课程页之后，生成没有成功。14:00:23 这次是 pack_132a42d5bb924cf475210a2ed6de5613 生成失败。
- 前置：请求已经发出，当时没有可直接返回的落库课程，服务端已经调用模型。
- 请求：创建或读取分步课程失败。接口返回 `COURSE_GENERATE_FAILED`，HTTP 502，消息「课程生成失败」。
- 成功：不适用。
- 失败：停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。这次不改这个界面。按产品经理描述，这次 4 道题的 hint 都是字符串，mode 在题目上且为 remove_option，没有 remove_option_id。失败原文文件这次没有独立读到。提示词改完之前，同样的字符串 hint 仍会失败。提示词改完之后，如果模型仍返回字符串 hint，失败表现不变，失败日志也保持现状。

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
- 成功：用新生成的内容覆盖这门课程，回到章节页。新内容里的 hint 是对象，mode 在 hint 内。
- 失败：停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。若返回的 hint 仍是字符串，仍按现有失败处理。

### 路径 6 · 失败后再次进入，重新请求生成

- 进入：上次生成失败后离开课程页，再从路径 1 或路径 2 进入。
- 前置：上次失败没有落库课程。已有知识包。
- 请求：会再次发创建或读取接口。没有未删除的落库课程时，服务端再次生成，使用改后的 `DefaultS03Prompt`。
- 成功：进入章节页，hint 为对象。
- 失败：仍停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。

### 路径 7 · 材料不足，不是这次的解析失败

- 进入：路径 1 或路径 2。
- 前置：模型返回了 skip_reason，或步骤为空。
- 请求：会发创建或读取接口。接口返回 422 `COURSE_MATERIAL_INSUFFICIENT`。
- 成功：不适用。
- 失败：沿用现有材料不足表现。这次不改。

## Code Map

以后会改：
- `services/airuntime/prompt_defaults.go` `DefaultS03Prompt` 第 489 行、第 530 行，以及输出前自检 -- 只改 hint 形状说明、输出示例里的 questions、以及 hint 自检。
- `services/airuntime/prompt_s03_replace_test.go` 或同包新的测试 -- 断言输出示例不再是 `"questions": [],`，并含 hint 对象的 mode、remove_option_id、answer_first_letter、text，且写明 mode 在 hint 内。现有检查开头、结尾和 11 种 blocks 的断言应继续通过。

以后不改：
- 同文件 `previousDefaultS03Prompt`、`preReplacementCurrentDefaultS03Prompt`、`EffectiveS03Prompt` -- 比对文本和库存展示规则保持现状。
- `services/airuntime/scene.go` `RunS03Course` -- 继续固定传入 `DefaultS03Prompt`。
- `services/airuntime/remote.go` `completeS03Course` -- 不改。
- `services/api/internal/knowledge/step_course.go` `stepCourseHint`、`generateStepCourse`、`EnsureStepCourse` -- 不改解析类型，不接受字符串 hint。
- `services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse`、`maybeUpgradeS03Inventory` -- 不改。
- `services/api/internal/knowledge/step_course_gen_log.go` -- 解析判定和失败日志不改。
- `services/api/internal/knowledge/errors.go` -- `COURSE_GENERATE_FAILED` 不改。
- `services/api/internal/knowledge/prompt_admin.go` -- 不改。
- Android `CourseUi.kt`、`CourseLogic.kt`，iOS `CourseView.swift` -- 不改。

## Tasks & Acceptance

**Execution:**
- [ ] `services/airuntime/prompt_defaults.go` -- 按上面「拟改的提示词原文」改 `DefaultS03Prompt` 的 hint 说明、输出示例 questions 和 hint 自检 -- 让模型看到 hint 对象和 mode 的位置
- [ ] `services/airuntime/prompt_s03_replace_test.go` -- 补单元测试，锁住 hint 对象示例和 mode 在 hint 内的说明 -- 防止输出示例再变回空数组

**Acceptance Criteria:**
- AC1: WHEN 没有未删除的落库课程并开始生成，the system shall 使用改后的 `DefaultS03Prompt`，其中输出示例含 hint 对象，且 mode 写明在 hint 内。
- AC2: WHEN 用户点「重新生成」，the system shall 使用同一份改后的 `DefaultS03Prompt`。
- AC3: WHEN 模型仍返回字符串 hint，the system shall 仍判定生成失败，客户端仍显示顶部胶囊「生成失败，请重试」。
- AC4: WHEN 已有未删除的落库课程被再次打开，the system shall 直接返回已落库内容，不重新生成。
- AC5: WHEN 检查这次改动，the system shall 没有改解析判定、失败日志、客户端和 `stepCourseHint`。

## Implementation Notes

## Open Questions

目前没有开放问题。14:00:23 的失败原文在内测服务器，本机没有读到；计划按产品经理描述记录该次失败，不据此改解析判定。

## Plan Change Log

## Review Triage Log

- 2026-12-25 14:13 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `78a99da82d6e5d375e008613e869922e0b32ad34`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `3b2a0efe9e7e27f393baede7ea73705157d0242b` 的父提交是 origin/main `5f45ad0546766e7ef05ab298ff2d1ad0d02a355b`，只含计划文件，md5 `525591d6fe9dce6e07a0046c3515047c`。代码提交的父提交是计划提交，只含 `services/airuntime/prompt_defaults.go` 和 `services/airuntime/prompt_s03_replace_test.go`。路线 `full`。
- 改动：`DefaultS03Prompt` 写明 hint 是对象，字段为 mode、remove_option_id、answer_first_letter、text，mode 放在 hint 里面，不要写在题目上。输出示例的 questions 含 hint 对象。输出前自检补了 hint 是对象、mode 在 hint 内。
- 未改：`stepCourseHint`、解析判定、失败日志、客户端。服务端没有改成接受字符串 hint。
- 核对：`go test ./...`（airuntime）、`go test ./internal/knowledge/`、`go build ./...` 通过。
- 必改：无。
- 建议：无。

## Design Notes

- 补回的是替换前输出示例里的 hint 对象，不把现行内容区 blocks 示例改回旧讲解结构。
- 输出示例给一道 remove_option 的题目，与替换前示例一致。first_letter 的写法放在 hint 说明里，不另加第二道示例。
- 不采用让服务端接受字符串 hint。字符串 hint 缺少对象字段，尤其是 remove_option_id，接受它会改变已确认的提示结构。

## Verification

**Commands:**
- `cd services/airuntime && go test ./... -count=1` -- expected: 提示词相关单元测试通过
- `cd services/api && go test ./internal/knowledge/ -count=1` -- expected: 分步课程解析和失败日志相关单元测试通过
- `cd services/api && go build ./...` -- expected: 编译通过

**Manual checks (if no CLI):**
- 代码检查：`DefaultS03Prompt` 的输出示例 questions 不再是空数组，示例 hint 是对象，字段为 mode、remove_option_id、answer_first_letter、text。mode 说明写在 hint 内。`stepCourseHint`、解析判定、失败日志和客户端相对基线无改动。
- 界面由辉在交付后手动测试。本步不安排界面自测，不合 main，不部署，不打包，不装真机。
