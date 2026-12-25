---
title: '分步课程提示词补回下划线对象'
type: bugfix
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: '8696d38daac75d5ff2fa39c1b184b74c56d60780'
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
辉 2026-12-25 17:26 Asia/Shanghai 原文：「确定原因就改」
这授权修这个缺陷，但不跳过计划。本步只写计划。不合 main，不部署，不打包，不装真机。
基线：origin/main 8696d38daac75d5ff2fa39c1b184b74c56d60780，练习题干间距、答题缓存与作答反馈的普通合并。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/step-course-underline-object-plan，分支 cursor/step-course-underline-object-plan。
本切片只改生成提示词 DefaultS03Prompt 里 underlines 每一项必须是对象的说明和输出前自检，没有界面设计稿。客户端界面不改。
risk 为 medium：提示词写偏时，新生成或重新生成仍可能把 underlines 的每一项写成字符串，用户继续看到生成失败。不改解析判定，所以字符串下划线仍会失败，不会把错误课程落库。
模板建议 900–1600 tokens；按要求逐条写用户路径，并写出拟改的提示词原文，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 2026-12-25 17:20:45 Asia/Shanghai，知识包 pack_2f8024bcf395d9b9ec004b7d32d5b1e0 生成分步课程失败，stage=json_parse。错误是 `json: cannot unmarshal string into stepCourseContent.steps.0.explain.blocks.1.underlines.0 of type knowledge.stepCourseUnderlineSpan`。完整返回在内测服务器 `/opt/qlutch/log/step-course-failures/20261225T092045.206Z-pack_2f8024bcf395d9b9ec004b7d32d5b1e0-pack.txt`。按已核对的记录：`steps[0].explain.blocks[1].underlines` 是 `["数据驱动的新范式", "主要靠数据工程"]`。7 处 underlines、共 17 个元素都是字符串。同一份返回里的 hint 和 bullets 已是对象。JSON 语法本身合法。这不是此前 hint 字符串、bullets 字符串，也不是 15:02 那次下划线 JSON 字面量 `.replace`。当时内测 API 与 worker 的 vcs.revision 是 8696d38。

服务端 `stepCourseBlock.Underlines` 是 `[]stepCourseUnderlineSpan`，`stepCourseUnderlineSpan` 只有 `Text`。underlines 的一项是字符串时，JSON 解不开，生成失败。现行 `DefaultS03Prompt` 第 468 行写了 underlines 只列出需要加下划线的片段、没有可划片段时为 []、以及 `underlines[].text` 必须从该块 text 原样摘取，但没有写每一项是对象 `{"text": "..."}`，也没有写不是字符串。输出示例第 525 行已经是 `"underlines": [{"text": "要点片段"}]`，这次保持对象示例。输出前自检第 571 行同样没有写每一项是带 text 的对象。

**Approach:** 只改 `services/airuntime/prompt_defaults.go` 里 `DefaultS03Prompt` 的 knowledge_point 下划线形状说明，以及输出前自检。写明 underlines 是数组，每一项是对象 `{"text": "..."}`，不是字符串。没有片段时仍是空数组。输出示例保持现有对象。不把服务端改成接受字符串 underlines。不改解析器、hint、bullets、客户端，不做字段值转码。

**Success signal:** 还没有落库课程时再次生成，或用户点「重新生成」时，模型按提示词把 knowledge_point 的 underlines 写成对象数组，每一项是 `{"text": "..."}`，或在没有片段时写成空数组。解析和校验通过后，用户进入章节页；有下划线时按原文片段显示，没有片段时正文正常显示、不加下划线。若模型仍把 underlines 元素返回成字符串，客户端失败表现与现在相同，服务端仍按现有规则记失败日志。

## Boundaries & Constraints

**Always:**
- 只改 `DefaultS03Prompt` 的 knowledge_point 下划线形状说明，以及输出前自检里补上的 underlines 对象检查。输出示例保持对象。原样摘取、JSON 字面量、hint、bullets 的现有句子保持现状。
- underlines 是数组。每一项是对象 `{"text": "..."}`，不是字符串。没有片段时仍是空数组。
- 生成课程走 `RunS03Course`。它把 `DefaultS03Prompt` 放进 `TemplateVersion`。`completeS03Course` 在 `TemplateVersion` 非空时用这份正文，只有为空时才读库存。因此生成使用代码里的 `DefaultS03Prompt`，不使用数据库里已保存的提示词。
- 首次生成和「重新生成」都经过 `generateStepCourse`，都使用同一份 `DefaultS03Prompt`。
- 已有未删除的落库课程再次打开时，直接返回已落库内容，不重新生成。
- 部署后，新的默认提示词会用于生成。库存升级只替换空正文、占位种子、`previousDefaultS03Prompt` 和 `preReplacementCurrentDefaultS03Prompt`。若库存已经是改之前的现行 `DefaultS03Prompt`，后台展示仍可能是改之前的正文。本计划不改数据库。

**Never:**
- 不把服务端改成接受字符串 underlines，不给 `stepCourseUnderlineSpan` 加自定义解析，不做字段值转码。
- 不改解析器、解析是否通过的判定、失败日志和完整返回文件。
- 不改 hint 的提示词、`stepCourseHint` 和 hint 校验。
- 不改 bullets 的提示词、`stepCourseFollowBullet` 和 bullets 校验。
- 不改客户端展示，不改 Android、iOS、鸿蒙。
- 不改 `previousDefaultS03Prompt`、`preReplacementCurrentDefaultS03Prompt`、`EffectiveS03Prompt`、`DefaultS04Prompt` 和库存升级，不改数据库里已保存的提示词。
- 不把版本号或接口地址写进仓库。
- 本步不合 main，不部署，不打包，不装真机。计划核对通过前不提交本计划，也不改代码。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| U-成功有下划线 | 提示词改后，模型按示例返回 underlines 对象 | 没有未删除的落库课程，或用户点了重新生成；某块有下划线片段 | underlines 的每一项是 `{"text": "..."}`。解析和校验通过后落库，进入章节页，下划线按原文片段显示 | 无 |
| U-成功无片段 | 某块没有需要划线的片段 | 生成成功 | underlines 仍是空数组。页面正常显示该块正文，不加下划线 | 无 |
| U-仍是字符串 | 模型仍把 underlines 元素写成字符串 | 与 17:20:45 这次相同 | 仍按现有 json_parse 失败处理，不落库 | 接口仍返回 COURSE_GENERATE_FAILED，HTTP 502。客户端顶部胶囊「生成失败，请重试」，保留返回。失败日志保持现状 |
| U-已有课程 | 再次打开已落库课程 | 已有未删除的落库课程 | 直接返回已落库内容，不调用模型，不因提示词改动重新生成 | 读取失败沿用现状 |
| U-材料不足 | 模型返回 skip_reason，或步骤为空 | 材料里没有可讲解的内容 | 沿用 422 COURSE_MATERIAL_INSUFFICIENT | 客户端仍走现有失败胶囊「生成失败，请重试」。这次不改 |
| U-hint 与 bullets 不变 | 模型返回 hint 对象和 bullets 对象 | 与已补回对象后的现状相同 | hint 和 bullets 仍按对象解析。这次不改它们的说明、示例和自检 | 字符串 hint 或字符串 bullets 仍按现有失败处理 |

</frozen-after-approval>

## 现状（origin/main 8696d38）

- `services/airuntime/prompt_defaults.go` 第 440 行起是现行 `DefaultS03Prompt`。
- 第 468 行现行 knowledge_point 说明：
  ```
  - knowledge_point：知识要点。text 是正文。underlines 只列出需要加下划线的片段，不要整段划线。没有可划片段时 underlines 为 []。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。
  ```
- 第 525 行输出示例已经是对象，这次不改：
  ```
            {"type": "knowledge_point", "text": "知识要点正文", "underlines": [{"text": "要点片段"}]},
  ```
- 第 571 行输出前自检：
  ```
  3. 每块都有 type。knowledge_point 的 underlines 只包含该块正文中的片段。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。
  ```
- 第 511 行和第 579 行已经要求合法 JSON 字面量，字符串后面不得跟 `.replace`。这次不改。
- hint 说明、hint 示例、hint 自检第 7 条，以及 bullets 说明、bullets 示例、bullets 自检第 9 条，这次不改。
- 替换前默认提示词 `preReplacementCurrentDefaultS03Prompt` 第 331 行也只写 underlines 列出片段、没有片段时为空数组，没有写每一项是对象。示例第 383 行是对象。
- `services/airuntime/scene.go` `RunS03Course` 第 563–564 行：`template := DefaultS03Prompt`，并放入 `TemplateVersion`。
- `services/airuntime/remote.go` `completeS03Course` 第 809–815 行：`TemplateVersion` 非空时用调用方传入的正文；为空时才 `lookupScenePrompt(SceneS03)` 并经过 `EffectiveS03Prompt`。生成路径传入的是 `DefaultS03Prompt`，所以不读库存。
- `services/api/internal/knowledge/step_course.go` 第 81 行和第 85–87 行：`Underlines []stepCourseUnderlineSpan`，`stepCourseUnderlineSpan` 只有 `Text`。
- 同文件 `EnsureStepCourse` 第 162–166 行：找到未删除的已有课程就直接返回，否则 `generateStepCourse`。
- `generateStepCourse` 第 349 行调用 `RunS03Course`。解析或校验失败返回 `COURSE_GENERATE_FAILED`。第 365 行在 stage 为 json_parse 或 validation 时保存完整返回。
- `services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse` 再次调用 `generateStepCourse`。
- `services/api/internal/knowledge/step_course_gen_log.go`：JSON 解不开时 stage 为 json_parse。这次不改这些判定。
- `services/api/internal/knowledge/errors.go`：`COURSE_GENERATE_FAILED` 消息「课程生成失败」，HTTP 502。`COURSE_MATERIAL_INSUFFICIENT` 为 HTTP 422。
- 客户端失败时顶部胶囊显示「生成失败，请重试」，保留返回。Android `CourseUi.kt`，iOS `CourseView.swift`。
- 客户端能读对象 underlines，也能读字符串 underlines。Android `CourseContentParse.kt` 对对象取 `text`，对字符串取该字符串。iOS `CourseRemote.swift` 同样两种都收。但字符串项在服务端解析阶段已经失败，不会落库，所以成功打开的课程里 underlines 不会是这次失败的字符串数组。这次不改客户端。
- 库存升级 `maybeUpgradeS03Inventory` 只在库存为空、占位种子、等于 `previousDefaultS03Prompt` 或等于 `preReplacementCurrentDefaultS03Prompt` 时写成当前 `DefaultS03Prompt`。生成不读库存。这次不改库存升级，也不改数据库。若库存里已经是改之前的现行 `DefaultS03Prompt`，后台展示仍可能是改之前的正文；部署后生成仍用代码里的新 `DefaultS03Prompt`。

## 拟改的提示词原文

下面只写进计划，不改 Go 文件。

### 1. knowledge_point 的 underlines 说明

把第 468 行：

```
- knowledge_point：知识要点。text 是正文。underlines 只列出需要加下划线的片段，不要整段划线。没有可划片段时 underlines 为 []。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。
```

换成：

```
- knowledge_point：知识要点。text 是正文。underlines 是数组，只列出需要加下划线的片段，不要整段划线。underlines 的每一项是对象 {"text": "..."}，不是字符串。没有可划片段时 underlines 仍为空数组。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。
```

同一节其余 type 说明不改。

### 2. 输出示例

第 525 行保持：

```
            {"type": "knowledge_point", "text": "知识要点正文", "underlines": [{"text": "要点片段"}]},
```

不把示例改成空数组，也不改成字符串数组。

### 3. 输出前自检

把第 571 行：

```
3. 每块都有 type。knowledge_point 的 underlines 只包含该块正文中的片段。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。
```

换成：

```
3. 每块都有 type。knowledge_point 的 underlines 是数组，每一项是带 text 的对象，不是字符串。没有片段时 underlines 仍为空数组。underlines 只包含该块正文中的片段。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。
```

不新增编号，后面各条编号不顺延。hint 自检第 7 条、bullets 自检第 9 条、合法 JSON 自检第 11 条不改。结尾仍是「只输出了一个 JSON 对象。」

## 用户路径

每条写：从哪里进入、当时有没有知识包或落库课程这类前置条件、会不会发请求、成功后看到什么、失败后看到什么。

### 路径 1 · 聊天页选「分步课程」，点「开始课程」，已有知识包，还没有落库课程，生成成功

- 进入：导入材料后的 AI 聊天页，第三项「分步课程」，主按钮「开始课程」。
- 前置：已登录，已有知识包，且材料已上传。这个用户、知识包还没有未删除的落库课程。聊天入口的 `node_id` 为空。
- 请求：会发 `POST /v1/knowledge/packs/{pack_id}/step-courses`。没有落库课程时，服务端调用模型，使用改后的 `DefaultS03Prompt`，生成并落库。
- 成功：生成中页面结束后进入章节页。有下划线时见路径 4，没有片段时见路径 3。
- 失败：见路径 5。

### 路径 2 · 知识包详情点知识点，学习方式选「AI私教」，点「开始学习」，还没有落库课程，生成成功

- 进入：知识包详情的知识地图，点知识点，打开学习方式半弹框，选「AI私教」，点「开始学习」。
- 前置：已登录，已有知识包。该知识点还没有未删除的落库课程。
- 请求：会发同一个创建或读取接口，带该知识点 `node_id`。服务端使用改后的 `DefaultS03Prompt` 生成并落库。
- 成功：生成中页面结束后是该知识点的章节页。underlines 规则与路径 1 相同。
- 失败：见路径 5。
- 其他入口：首页右下角「开始学习」里点选「AI私教」再点「开始学习」，打开的是「选择课程」弹框，用来源导入或「继续学」打开知识包详情，不直接发分步课程生成请求。真正生成发生在进入课程页之后。

### 路径 3 · 生成成功，且某块没有下划线片段

- 进入：路径 1 或路径 2，生成成功后打开该步讲解。
- 前置：模型对该 knowledge_point 返回 `"underlines": []`，或没有 underlines 字段。
- 请求：已经发出并成功。空数组可以解成 `[]stepCourseUnderlineSpan`，不会因为空数组失败。
- 成功：该块正文正常显示，不加下划线。提示词改后仍要求没有片段时 underlines 为空数组。
- 失败：不适用。若模型把没有片段写成别的非法形状，仍按现有解析失败处理。

### 路径 4 · 生成成功，且有下划线

- 进入：路径 1 或路径 2，生成成功后打开该步讲解。
- 前置：模型返回的 underlines 每一项是 `{"text": "..."}`，text 从该块正文原样摘取。
- 请求：已经发出并成功，内容落库。
- 成功：客户端按这些片段在正文里加下划线。片段对不上正文时，现有客户端只是不划这一段，这次不改这个展示。
- 失败：不适用。

### 路径 5 · 模型仍把 underlines 元素返回成字符串，包括 17:20:45 这次

- 进入：路径 1 或路径 2 打开课程页之后，生成没有成功。17:20:45 这次是 pack_2f8024bcf395d9b9ec004b7d32d5b1e0 生成失败，stage=json_parse。
- 前置：请求已经发出，当时没有可直接返回的落库课程，服务端已经调用模型。
- 请求：创建或读取分步课程失败。接口返回 `COURSE_GENERATE_FAILED`，HTTP 502，消息「课程生成失败」。
- 成功：不适用。
- 失败：停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。这次不改这个界面。原文 `steps[0].explain.blocks[1].underlines` 是 `["数据驱动的新范式", "主要靠数据工程"]`。7 处 underlines 共 17 个元素都是字符串。hint 和 bullets 已是对象。JSON 语法合法。提示词改完之前，同样的字符串下划线仍会失败。提示词改完之后，如果模型仍返回字符串 underlines，失败表现不变，失败日志也保持现状。这次不改服务端去接受字符串。

### 路径 6 · 已有落库课程，再次打开，不重新生成

- 进入：路径 1 或路径 2 的同一个入口，再打开同一门课。聊天页关闭课程只收起界面；同一次聊天里再点「开始课程」，若内存里已有这门课的内容，沿用原进度。
- 前置：这门课程已经落库，且没有删除。
- 请求：若客户端内存里已有内容，这次可以不再发请求。若重新打开课程页且内容为空，会发同一个创建或读取接口。服务端找到未删除的落库课程就直接返回，不再调用模型，不因这次提示词改动重新生成。
- 成功：进入原来的课程内容。已落库的 underlines 保持原样。
- 失败：读取失败沿用现状。这条不生成。

### 路径 7 · 章节页「重新生成」

- 进入：章节页滑到底，点「重新生成」。
- 前置：这门课程已经存在。用户明确要求重新生成。
- 请求：会发 `POST /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/regenerate`。服务端再次调用 `generateStepCourse`，使用同一份改后的 `DefaultS03Prompt`。
- 成功：用新生成的内容覆盖这门课程，回到章节页。新内容里 underlines 的每一项是 `{"text": "..."}`，或没有片段时为空数组。
- 失败：停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。若返回的 underlines 仍是字符串数组，仍按现有失败处理。

### 路径 8 · 失败后再次进入，重新请求生成

- 进入：上次生成失败后离开课程页，再从路径 1 或路径 2 进入。
- 前置：上次失败没有落库课程。已有知识包。
- 请求：会再次发创建或读取接口。没有未删除的落库课程时，服务端再次生成，使用改后的 `DefaultS03Prompt`。
- 成功：进入章节页，underlines 的每一项为对象，或没有片段时为空数组。
- 失败：仍停在生成中页面，顶部胶囊「生成失败，请重试」，保留返回。

### 路径 9 · 没有知识包，或生成前置不满足

- 进入：聊天页选「分步课程」，点「开始课程」。
- 前置：照片导入后还没有知识包，或已建出知识包但材料没传完。
- 请求：先建包并上传材料，这一步还不是分步课程生成。准备成功后才打开课程页，再发创建或读取接口。准备期间「开始课程」和三张模式卡片不可点。
- 成功：材料准备成功后进入课程页，后续与路径 1 相同。
- 失败：这次需要上传的照片没有全部成功时，停在聊天页，顶部胶囊「生成失败，请重试」，不打开课程页。课程页若没有登录或没有知识包，不发请求，不展示样例大纲，停在大纲生成中，保留返回。
- 材料不足：模型返回 skip_reason，或步骤为空时，接口返回 422 `COURSE_MATERIAL_INSUFFICIENT`。客户端仍显示现有失败胶囊「生成失败，请重试」。这次不改。

### 路径 10 · hint、bullets、客户端展示保持现状

- 进入：以上任一路径。
- 前置：不因这次改动变化。
- 请求：生成仍走同一接口。
- 成功：hint 仍是对象，followups 的 bullets 每一项仍是含 lead 和 text 的对象。客户端下划线、hint、追问展示不改。
- 失败：字符串 hint、字符串 bullets 仍按现有失败处理。这次不改这些口径。

## Code Map

以后会改：
- `services/airuntime/prompt_defaults.go` `DefaultS03Prompt` 第 468 行和第 571 行 -- 只改 underlines 每一项必须是对象的说明，以及输出前自检。第 525 行输出示例保持对象。
- `services/airuntime/prompt_s03_replace_test.go` 或同包新的测试 -- 断言说明和自检写明 underlines 是数组、每一项是对象 `{"text": "..."}`、不是字符串，没有片段时仍为空数组。现有检查开头、结尾、11 种 blocks、hint 对象和 bullets 对象的断言应继续通过。输出示例仍含 `"underlines": [{"text": "要点片段"}]`。

以后不改：
- 同文件 `previousDefaultS03Prompt`、`preReplacementCurrentDefaultS03Prompt`、`EffectiveS03Prompt`、`DefaultS04Prompt` -- 比对文本、库存展示规则和用户提问回复提示词保持现状。
- 同文件 `DefaultS03Prompt` 的输出示例、hint 说明、hint 示例、hint 自检、bullets 说明、bullets 示例、bullets 自检、JSON 字面量说明 -- 保持现状。
- `services/airuntime/scene.go` `RunS03Course` -- 继续固定传入 `DefaultS03Prompt`。
- `services/airuntime/remote.go` `completeS03Course` -- 不改。
- `services/api/internal/knowledge/step_course.go` `stepCourseUnderlineSpan`、`generateStepCourse`、`EnsureStepCourse` -- 不改解析类型，不接受字符串 underlines，不做字段值转码。
- `services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse`、`maybeUpgradeS03Inventory` -- 不改。
- `services/api/internal/knowledge/step_course_gen_log.go` -- 解析判定和失败日志不改。
- `services/api/internal/knowledge/errors.go` -- `COURSE_GENERATE_FAILED` 不改。
- `services/api/internal/knowledge/prompt_admin.go` -- 不改。不改数据库里已保存的提示词。
- Android `CourseUi.kt`、`CourseLogic.kt`、`CourseContentParse.kt`、`CourseExplainContent.kt`，iOS `CourseView.swift`、`CourseRemote.swift`、`CourseExplainContent.swift` -- 不改。

## Tasks & Acceptance

**Execution:**
- [ ] `services/airuntime/prompt_defaults.go` -- 按上面「拟改的提示词原文」改 `DefaultS03Prompt` 的 knowledge_point 下划线说明和 underlines 自检，输出示例保持对象 -- 让模型看到 underlines 每一项是 `{"text": "..."}`，不是字符串
- [ ] `services/airuntime/prompt_s03_replace_test.go` -- 补单元测试，锁住 underlines 对象说明、空数组规则和自检句子，并确认示例仍是对象 -- 防止说明再漏掉每一项必须是对象

**Acceptance Criteria:**
- AC1: WHEN 没有未删除的落库课程并开始生成，the system shall 使用改后的 `DefaultS03Prompt`，其中写明 underlines 是数组，每一项是对象 `{"text": "..."}`，不是字符串，没有片段时仍为空数组，且输出示例仍是对象。
- AC2: WHEN 用户点「重新生成」，the system shall 使用同一份改后的 `DefaultS03Prompt`。
- AC3: WHEN 模型仍返回字符串 underlines，the system shall 仍判定生成失败，客户端仍显示顶部胶囊「生成失败，请重试」。
- AC4: WHEN 已有未删除的落库课程被再次打开，the system shall 直接返回已落库内容，不重新生成。
- AC5: WHEN 生成成功且某块没有下划线片段，the system shall 仍接受空数组，页面正常显示该块正文。
- AC6: WHEN 检查这次改动，the system shall 只改了 `DefaultS03Prompt` 的下划线对象说明和自检，没有改解析器、hint、bullets、客户端、数据库提示词和字段值转码。

## Implementation Notes

## Open Questions

目前没有开放问题。17:20:45 的失败原因已按产品经理给出的已核对记录写入。本步没有再次读取内测服务器上的失败文件。

## Plan Change Log

## Review Triage Log

- 2026-12-25 17:35 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `045f0f4aaeb2173c292551a97bca8b90f570941a`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `7125bf731e63ddda6916bf5aedd8320d8e7af148` 的父提交是 `8696d38daac75d5ff2fa39c1b184b74c56d60780`，只含计划文件，md5 `e7564b64628cadb74bdde006cd9651ff`。代码提交的父提交是计划提交。路线 `full`。
- 改动：`DefaultS03Prompt` 的 knowledge_point 说明和输出前自检写明 underlines 是数组，每一项是对象 `{"text": "..."}`，不是字符串。输出示例仍是对象。新增测试锁住这两句和示例。解析器未改，字符串 underlines 仍在 JSON 解析时失败。
- 必改：无。
- 建议：无。


## Design Notes

- 这次失败是类型错误：JSON 合法，但 underlines 的元素是字符串，服务端要求对象。不是 hint 字符串、bullets 字符串，也不是字符串后的 `.replace`。
- 输出示例已经是 `{"text": "要点片段"}`，所以不改示例。缺的是说明和自检没有写明每一项必须是对象。
- 不采用让服务端接受字符串 underlines。客户端虽然能读字符串，但放宽服务端会改变现有失败判定。之前 hint 和 bullets 也是补回提示词里的对象，没有放宽解析。
- 自检补在现有第 3 条里，不新增编号，保留现有测试检查的结尾。

## Verification

**Commands:**
- `cd services/airuntime && go test ./... -count=1` -- expected: 提示词相关单元测试通过
- `cd services/api && go test ./internal/knowledge/ -count=1` -- expected: 分步课程解析和失败日志相关单元测试通过
- `cd services/api && go build ./...` -- expected: 编译通过

**Manual checks (if no CLI):**
- 代码检查：`DefaultS03Prompt` 写明 underlines 是数组，每一项是对象 `{"text": "..."}`，不是字符串。没有片段时仍是空数组。输出示例仍是对象。输出前自检有：underlines 的每一项是带 text 的对象。hint 说明和示例、bullets 说明和示例、解析判定、失败日志和客户端相对基线无改动。数据库提示词未改。
- 界面由辉在交付后手动测试。本步不安排界面自测，不合 main，不部署，不打包，不装真机。
