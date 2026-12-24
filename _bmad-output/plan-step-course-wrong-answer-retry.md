---
title: '分步课程：答题页答错后可以继续选其他选项，课程页顶栏圆钮显示图标'
type: bugfix
ticket: ''
created: '2026-12-24'
status: draft
baseline_revision: '8364c133cba0d8de198e1972ad62e40b09c28852'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/提示词 · 照片导入 AI私教分步课程设计（辉确认 · 2026-12-24）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/设计 · 分步课程全流程（确认 v1.0.0 · 2026-12-24）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/实施说明 · 照片导入 AI私教分步课程（deliver-v9 · 2026-12-24）.md'
---

<!--
本计划只做规划。产品经理核对通过之前不改代码；核对通过后计划单独提交，再开始改代码。
本文件未提交，status 保持 draft，review 保持空，评审结论由产品经理核对后填写，全栈不自己填。
范围：辉 2026-12-24 19:28「改代码」；现象来自辉 18:57「到分步课程答题页，如果答错了，直接卡死了，阻塞不能进入下节了」。
19:31 范围扩大：顶栏图标空白与答错卡住写在同一份计划里。
19:37 产品经理PRD 核对：路径写全，6 条开放问题按产品经理给出的收口写进正文。
模板建议 900–1600 tokens；按要求逐条写两端路径，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:**
1. 答错卡住：分步课程答题页答错后，所选选项变成实心粉红，爱心减 1，但其他选项不能再点；底部只有左下撤销和右侧重做，没有「继续」，右侧重做点了没有反应。用户只能点左下撤销回到未作答，否则进不了下一题或下一步。已确认口径（辉确认提示词第 11 条）：答错后所选选项变红，仍停在这道题，可以继续选其他选项。第 12 条：答对后出现奖励，再进入下一题或后续内容。
2. 顶栏图标空白：Android 课程页里用公共 `CircleIconButton` 包 `CircleIconMark` 的圆钮只显示空白圆圈。`CircleIconMark` 内部是没有尺寸的 `Canvas`，调用时没给 `Modifier.fillMaxSize()`，在圆钮给定的图标框里量成 0×0。

**Approach:**
1. Android 与 iOS 两端，按辉确认提示词第 11 条：答错后仍停在这道题，可以继续选其他选项。答错状态（`QuizWrong`）以及答错后进入的「显示答案」（`ShowAnswer`）、「讲解」（`ExplainWhy`）状态下，选项都能点。点另一个尚未点错的错误选项仍停在这道题的答错状态，新点的选项变粉红，并再扣 1 颗爱心；点正确选项进入答对奖励，之后与现在一致。已点错的选项保持粉红且再点无效、不再扣心，直到本题结束或点左下撤销。答错后「提示」是不可用灰色，不能点。右侧重做保持现状，点了没有反应。左下撤销保持现状。不在答错、「显示答案」「讲解」状态新加「继续」。
2. 只在 Android 课程页的 9 处 `CircleIconMark(...)` 调用补上 `Modifier.fillMaxSize()`，与其他页面已有写法一致。不改公共组件 `CircleIconButton` / `CircleIconMark` 本身。iOS 的 `Canvas` 会铺满父视图给的图标框，不改。

**Success signal:** 两端答错后点正确选项能进入答对奖励，再点「继续」能进入下一题或下一步；Android 课程页大纲、加载、讲解、答题、追问、提问输入的顶栏圆钮和提问输入右侧圆钮显示与 deliver-v9 相同的图标。

## Boundaries & Constraints

**Always:**
- 两端同一套答题行为。聊天页入口（首页导入、注册流程）和知识地图知识点入口进入的是同一个课程页组件，课程内行为相同。
- 答错后所选选项为实心粉红 `#FCC4CD`、文字 `#B23A52`，没有红色描边（deliver-v9 帧 08）。
- 每次点错一个尚未点错的错误选项都扣 1 颗爱心，同一题再次点另一个错误选项再扣 1 颗；再点已粉红的选项不扣。爱心到 0 后仍停在 0，不改。答对经验固定 +10（确认设计「课程内推进」第 5 条）。
- 已点错的选项保持粉红，直到本题结束或点左下撤销（收口 3）。
- 答错后「提示」不可用灰色，不能点（辉确认提示词：答错后「提示」呈不可用灰色）。
- 右侧重做保持现状，点了没有反应，不补行为（收口 2）。
- 答错交互以辉确认提示词第 11 条为准；deliver-v9 帧 08 是静态画面，与第 11 条不冲突（收口 6）。
- 答对后出现奖励浮层，关掉浮层后进入答后讲解，底部出现「继续」（第 12 条、deliver-v9 帧 09、10）。
- 未定义的点按结果不自行补流程（deliver-v9 验收第 10 条）。
- 课程界面样式继续用 deliver-v9。

**Never:**
- 不改顶栏图标的种类、尺寸、颜色和点按行为；只让 Android 已有图标显示出来。更多、编辑、分享、步骤下拉的点按结果仍未定义，不新增行为。
- 不改底部撤销、重做箭头（`BoldArrowIcon` / `BoldArcArrow`）、聊天气泡和方框图标的画法。它们的画布已铺满图标框，目前能显示。
- 不改公共组件 `CircleIconButton`、`CircleIconMark`（Android `PublicLibrary.kt`、`CircleIconMark.kt`；iOS `PublicLibrary.swift`、`CircleIconMark.swift`）。
- 不改服务端接口、数据库、课程生成和落库、聊天页建包与上传、记忆模式、笔记。
- 不在答错、「显示答案」「讲解」状态新加「继续」按钮，不新做结算页或完成页。
- 不给右侧重做补行为。
- 不合 main，不推送，不部署，不打包。不做界面自测。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| W1 | 答错后再点另一个错误选项 | 状态 `QuizWrong`，已有一个粉红选项 | 仍为 `QuizWrong`；新点的选项变粉红；之前点错的选项保持粉红；爱心再减 1，到 0 后停在 0 | 点已粉红的选项：无变化，不扣心 |
| W2 | 答错后点正确选项 | 状态 `QuizWrong` | 正确选项变绿，经验 +10，出现奖励浮层「正确」 | 无 |
| W3 | 答错后点灰色「提示」 | 状态 `QuizWrong`，「提示」灰色不可用 | 不进入提示状态，页面不变 | 无效点按，无变化 |
| W3b | 从可点的「提示」进入提示状态后再选 | 未作答 `Quiz` 点「提示」，进入 `Hint` | 选项可点；点正确选项进入奖励；点错误选项进入 `QuizWrong` 并扣 1 颗爱心 | 无 |
| W4 | 答错后点左下撤销 / 右侧重做 | 状态 `QuizWrong` | 撤销回到未作答的同一题，粉红清除；重做保持现状，无反应 | 无 |
| W6 | 「显示答案」后点选项 | 答错后点「显示答案」，状态 `ShowAnswer`，正确选项高亮 | 点正确选项进入奖励；点尚未点错的错误选项进入 `QuizWrong`，该选项变粉红，再扣 1 颗爱心 | 点已粉红的选项：无变化，不扣心 |
| W7 | 「讲解」后点选项 | 答错后点「讲解」，状态 `ExplainWhy`，正确选项高亮，下方有讲解正文 | 同 W6 | 点已粉红的选项：无变化，不扣心 |
| W8 | 粉红保留 | 已点错选项 | 保持粉红直到本题结束或点左下撤销；经过「提示」「显示答案」「讲解」状态也保留 | 无 |
| W5 | 答对后继续 | 奖励浮层已关，状态 `QuizExplained` | 点「继续」进入下一题；本步题目做完进入下一步讲解；最后一步停在当前页 | 无 |
| I1 | Android 顶栏圆钮 | 课程页各顶栏 | 圆钮内显示对应 Phosphor 图标 | 无 |
| I2 | iOS 顶栏圆钮 | 课程页各顶栏 | 已显示图标，不改 | 无 |

</frozen-after-approval>

## 入口与前置（两条问题共用）

答题页和课程页顶栏出现在同一个课程页组件里：Android `CourseUi.kt` 的 `CourseFlow`，iOS `CourseView.swift` 的 `CourseFlowView`。调用方有两处：

- 聊天页：`AiChatActivity.kt`（Android）、`AiChatView.swift`（iOS）。首页拍照/相册导入和注册流程进入的是同一个聊天页，选「分步课程」点「开始课程」进入。
- 知识地图：`PackPage.kt`（Android）、`PackPage.swift`（iOS）。点知识点，选「AI私教」，点「开始学习」进入。

前置：能走到答题页，说明已经有知识包，课程内容已生成或已读库，并已从大纲点「开始课程 (N 个步骤)」。课程内作答、点选项、点工具、点撤销都不发请求；只有提问输入里发送问题才发请求，本计划不改提问。

## 一、答错后卡住

### 当前代码原因（已对照 origin/main `8364c133`）

- Android `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` 第 483 行：选项 `clickable(enabled = state.screen == CourseLogic.Screen.Quiz || state.screen == CourseLogic.Screen.Hint, ...)`。答错后 `screen == QuizWrong`，选项不可点。
- Android `.../chat/course/CourseLogic.kt` 第 237–242 行 `selectChoice`：只在 `Quiz`、`Hint`、`ShowAnswer`、`ExplainWhy` 时处理，`QuizWrong` 直接 `return state`。
- iOS `apps/ios/Qlutch/Chat/Course/CourseView.swift` 第 431 行：`if state.screen == .quiz || state.screen == .hint { state = CourseLogic.selectChoice(...) }`。
- iOS `apps/ios/Qlutch/Chat/Course/CourseLogic.swift` 第 165 行 `selectChoice`：`guard s.screen == .quiz || s.screen == .hint || s.screen == .showAnswer || s.screen == .explainWhy`。
- 「继续」只在步骤讲解、答后讲解、追问出现：Android `CourseLogic.kt` 第 436 行、iOS `CourseLogic.swift` 第 331 行 `showsContinue`。答错时底部右侧是重做（`showsRedo` 含 `QuizWrong`），点按为空实现并注明「重做点按结果未定义」（Android `CourseUi.kt` 第 548 行、iOS `CourseView.swift` 第 506 行）。
- 答错扣心：两端 `selectChoice` 错误分支 `hearts - 1`，不低于 0。
- 与产品经理描述的差异（按代码核实）：
  - 产品经理说「点『显示答案』或『讲解』后，再点那个正确答案，才会进入答对奖励」。代码里逻辑层 `selectChoice` 接受 `ShowAnswer`、`ExplainWhy`，但界面层选项只在 `Quiz`、`Hint` 可点。所以现在在「显示答案」或「讲解」状态下点高亮的正确答案没有反应。
  - 产品经理说「点『提示』后可以再选」。代码一致：`Hint` 状态下选项可点。
  - 答错时「提示」只是变灰（`muted = screen == QuizWrong`，透明度 0.4），点击仍会执行 `openHint`。

### 路径 1 · 答错后点另一个错误选项

- 进入：任一入口进入课程，从步骤讲解点「继续」进入该步选择题。前置：已有知识包，课程内容已加载。
- 当时状态：已点过一个错误选项，状态 `QuizWrong`；该选项实心粉红；爱心比作答前少 1；底部左下撤销、右侧重做，没有「继续」。
- 点了什么：另一个还没点过的错误选项。
- 请求：不发请求。
- 成功后看到什么（计划）：仍停在这道题，状态仍为 `QuizWrong`；新点的错误选项变实心粉红；之前点错的选项保持粉红；爱心再减 1 颗，爱心已是 0 时仍停在 0。
- 失败或无效点按看到什么：再点已经粉红的选项，没有变化，不再扣心。修复前：任何选项都不能点，页面不变。

### 路径 2 · 答错后点正确选项

- 进入、前置：同路径 1。
- 当时状态：`QuizWrong`，至少一个选项粉红。
- 点了什么：正确选项。
- 请求：不发请求。
- 成功后看到什么（计划）：正确选项变绿，经验 +10，出现奖励浮层（小鸡、「正确」、「+ 10」加经验图标）；之前点错的选项保持粉红，直到关掉奖励后进入答后讲解、本题结束。之后同路径 5。
- 失败或无效点按看到什么：修复前点正确选项没有反应。

### 路径 3 · 答错后点「提示」「显示答案」「讲解」

- 三个按钮都显示。以下按按钮和后续点选分开写。
- 收口：「显示答案」「讲解」之后选项要能点（收口 4，选 B）。逻辑层 `selectChoice` 已接受 `ShowAnswer`、`ExplainWhy`，两端界面现在拦住了，两端都要放开。这两个状态不新加「继续」。答错后「提示」不能点（收口 5）。

#### 路径 3a · 答错后点灰色「提示」

- 进入、前置：同路径 1。
- 当时状态：`QuizWrong`，「提示」是不可用灰色。
- 点了什么：灰色「提示」。
- 请求：不发请求。
- 成功后看到什么：没有成功分支。
- 失败或无效点按看到什么（计划）：点按无效，仍停在答错状态，粉红选项和爱心都不变。修复前：会进入提示状态。

#### 路径 3b · 从可点的「提示」进入提示状态后继续选

- 进入：同路径 1 的选择题，尚未作答，或撤销回到未作答。
- 当时状态：`Quiz`，「提示」正常可点。
- 点了什么：先点「提示」，进入 `Hint`；按题目提示方式去掉一个错误选项，或显示「正确答案首字母：X」。再点选项。
- 请求：不发请求。
- 成功后看到什么：提示状态下选项仍可点。点正确选项进入答对奖励。点错误选项进入 `QuizWrong`，该选项变粉红，扣 1 颗爱心；之前在本题点错的选项若有，保持粉红。之后按路径 1、2 继续。
- 失败或无效点按看到什么：提示去掉的错误选项不再显示，不能点。

#### 路径 3c · 答错后点「显示答案」，再点选项

- 进入、前置：同路径 1。
- 当时状态：`QuizWrong`，至少一个选项粉红。「显示答案」可点。
- 点了什么：先点「显示答案」，进入 `ShowAnswer`，正确选项变绿高亮。再点选项。
- 请求：不发请求。
- 成功后看到什么（计划）：
  - 点正确选项：进入答对奖励，经验 +10；之后同路径 5。
  - 点尚未点错的错误选项：进入 `QuizWrong`，该选项变粉红，之前点错的选项保持粉红，爱心再减 1（到 0 后停在 0）。正确选项的绿色高亮随状态切回答错而取消。之后按路径 1、2 继续。
- 失败或无效点按看到什么：点已粉红的选项，无变化，不扣心。修复前：在「显示答案」状态下点任何选项都没有反应。
- 底部：「显示答案」状态仍是左下撤销、右侧重做，没有「继续」。

#### 路径 3d · 答错后点「讲解」，再点选项

- 进入、前置：同路径 1。
- 当时状态：`QuizWrong`，至少一个选项粉红。「讲解」可点。
- 点了什么：先点「讲解」，进入 `ExplainWhy`，正确选项变绿高亮，下方出现讲解正文。再点选项。
- 请求：不发请求。
- 成功后看到什么（计划）：
  - 点正确选项：进入答对奖励，经验 +10；之后同路径 5。
  - 点尚未点错的错误选项：进入 `QuizWrong`，该选项变粉红，之前点错的选项保持粉红，爱心再减 1（到 0 后停在 0）。讲解正文随状态切回答错而不再显示。之后按路径 1、2 继续。
- 失败或无效点按看到什么：点已粉红的选项，无变化，不扣心。修复前：在「讲解」状态下点任何选项都没有反应。
- 底部：「讲解」状态仍是左下撤销、右侧重做，没有「继续」。

#### 路径 3e · 未作答时点「显示答案」或「讲解」

- 当时状态：`Quiz`，尚未作答。点「显示答案」或「讲解」后选项同样可点（界面放开后）。
- 请求：不发请求。
- 点正确选项：进入答对奖励。点错误选项：进入 `QuizWrong`，该选项变粉红，扣 1 颗爱心。
- 说明：这是界面放开后的连带结果，与逻辑层现有判断一致。

### 路径 4 · 答错后点左下撤销、右侧重做

- 进入、前置：同路径 1。当时状态：`QuizWrong`。请求：都不发请求。
- 左下撤销（现状，代码核实）：`undo` 在 `QuizWrong` 时把状态改为 `Quiz`，清掉 `selectedChoiceId`，回到未作答的同一题；粉红消失；爱心不恢复；已用过的提示去掉的选项不恢复（`eliminatedOptionIds` 不清）。计划不改撤销本身；已点错选项集合在撤销时清空，粉红随之清除（收口 3）。「显示答案」「讲解」状态下点撤销同样回到未作答并清除粉红。
- 右侧重做（现状，代码核实）：按钮显示，点按为空实现，没有反应。
- 收口 2：右侧重做保持现状，点了没有反应，不补行为。

### 路径 5 · 答对后关掉奖励，再点「继续」

- 进入：直接答对，或按路径 2 在答错后点正确选项。
- 当时状态：`QuizCorrectReward`，奖励浮层覆盖页面。请求：不发请求。
- 点浮层任意处：关闭浮层，进入 `QuizExplained`（答后讲解）：正确选项保持绿色，下方出现讲解正文和「告诉我更多细节」，底部左下撤销、中间「继续」、右侧方框图标。
- 点「继续」：`continueAfterQuestion`。本步还有下一题时进入下一题（未作答）；本步题目做完且有下一步时进入下一步讲解，顶栏「第 N 步」变化；已是最后一步时停在当前页，不新做结算页。
- 失败或无效点按：最后一步最后一题的答后讲解点「继续」，页面不变。
- 计划不改这条路径，只保证路径 2 进入奖励后接到这里。

### 爱心

- 第一次答错扣 1 颗，两端一致，口径已确认。
- 收口 1：同一题再次点另一个尚未点错的错误选项，再扣 1 颗爱心。已是粉红的选项再点无效，不再扣。在「显示答案」「讲解」状态下点尚未点错的错误选项，同样再扣 1 颗。
- 爱心为 0 后再答错：现在停在 0，这条不改。

## 二、顶栏图标空白

### 当前代码原因（已对照 origin/main `8364c133`）

- Android `ui/CircleIconMark.kt` 第 53–58 行：`CircleIconMark` 内部 `Canvas(modifier)`，默认 `modifier` 为空。Compose 的 `Canvas` 没有尺寸时量成 0×0。
- Android `ui/PublicLibrary.kt` `CircleIconButton`：图标放在 `Modifier.size(iconSize)` 的居中 Box 里，子项约束是 0 到 iconSize，不会把没有尺寸的画布撑开。
- 其他页面调用都写了 `Modifier.fillMaxSize()`，例如 `PublicSheet.kt` 第 335 行、`QlutchUi.kt` 第 211 行、`AiChatActivity.kt` 第 1127 行。课程页 9 处都没写。Android 主代码里没写 `fillMaxSize` 的 `CircleIconMark(CircleIconKind...)` 调用只有课程页这 9 处。
- 底部箭头 `BoldArrowIcon`、气泡 `CourseFilledIcon` 用 `Canvas(Modifier.fillMaxSize())`，方框 `CourseStrokeIcon` 用 `Canvas(Modifier.size(...))`，所以能显示。
- iOS `UI/CircleIconMark.swift` 第 50–58 行：`Canvas { context, size in ... }` 会占用父视图给的空间；`PublicLibrary.swift` 第 210 行 `.frame(width: iconSize * scale, height: iconSize * scale)` 给出图标框，所以 iOS 画布会铺满，图标能显示。iOS 不改。本结论来自代码，没有跑界面。

### Android 课程页所有缺尺寸的调用（`CourseUi.kt`）

| 行 | 页面 | 位置 | 图标 | deliver-v9 |
|----|------|------|------|-----------|
| 124 | 大纲生成中 / 大纲完成 | 顶栏左 | 返回 ‹ | 帧 03、04 左上返回 |
| 126 | 大纲生成中 / 大纲完成 | 顶栏右 | 更多 ⋮ | 帧 04 右上更多 |
| 131 | 大纲生成中 / 大纲完成 | 标题右侧 | 编辑 ✎（灰色，无圆边） | 帧 04 标题右侧编辑 |
| 223 | 课程加载中 | 顶栏左 | 返回 ‹ | 帧 05 左上返回 |
| 251 | 步骤讲解、选择题、答错、奖励、答后讲解、提示、显示答案、讲解 | 顶栏左 | 关闭 × | 帧 06–10、13–15 左上关闭 |
| 261 | 同上 | 顶栏右 | 分享 | 同上右上分享 |
| 270 | 追问对话、提问输入 | 浅色顶栏左 | 关闭 × | 帧 11、12 |
| 280 | 追问对话、提问输入 | 浅色顶栏右 | 分享 | 帧 11、12 |
| 456 | 提问输入 | 输入框右侧圆钮 | 关闭 ×（灰色） | 帧 12 输入框右侧 × |

加载页第 223 行同样缺尺寸，一起修，产品经理已同意。iOS 图标不改，产品经理已同意。

### 图标路径 I-A · 大纲页

- 进入：聊天页选「分步课程」点「开始课程」，或知识地图知识点选「AI私教」点「开始学习」。前置：已有知识包。
- 请求：课程内容未落库时请求生成；已落库时读库。
- 现在看到：Android 左上返回、右上更多、标题右侧编辑都是空白圆钮（编辑钮没有圆边，只是空白）。iOS 显示返回、更多、编辑。
- 修好后看到：Android 左上返回 ‹、右上更多 ⋮、标题右侧灰色编辑 ✎，与 deliver-v9 帧 03、04 一致。点按行为不变：返回回到进入前页面；更多、编辑仍未定义。

### 图标路径 I-B · 课程加载中

- 进入：大纲完成页点「开始课程 (N 个步骤)」。不发请求。
- 现在看到：Android 左上返回空白。修好后看到：左上返回 ‹，与帧 05 一致。点它返回大纲。

### 图标路径 I-C · 讲解页和答题页

- 进入：加载结束后进入第 1 步讲解；点「继续」进入选择题；作答后进入答错、奖励、答后讲解；或点提示、显示答案、讲解。
- 请求：不发请求。
- 现在看到：Android 左上关闭、右上分享是空白圆钮。iOS 显示关闭、分享。
- 修好后看到：Android 左上关闭 ×、右上分享图标，与帧 06–10、13–15 一致。点按行为不变：关闭回到进入前页面；分享仍未定义。

### 图标路径 I-D · 追问对话和提问输入

- 进入：步骤讲解底部右侧对话气泡，或讲解下方「提问」，或答后讲解「告诉我更多细节」。
- 请求：只在发送问题时发请求，本计划不改。
- 现在看到：Android 浅色顶栏左上关闭、右上分享空白；提问输入时输入框右侧圆钮空白。
- 修好后看到：左上关闭 ×、右上分享；输入框右侧灰色 ×，与帧 11、12 一致。输入框右侧圆钮点按行为不变：草稿为空时关闭输入，回到追问对话；草稿不为空时发送。

## 两端差异

- 答错卡住：两端同样卡住，判断条件一致，两端都要改界面层和逻辑层。
- 顶栏图标：只有 Android 空白，iOS 不改。
- 状态命名：Android `CourseLogic.Screen.QuizWrong`，iOS `CourseScreen.quizWrong`，含义相同。

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` -- 第 483 行选项可点条件加入 `QuizWrong`、`ShowAnswer`、`ExplainWhy`；第 501 行答错时「提示」灰色且不可点；第 477 行粉红判断改为「已点错的选项」；第 124、126、131、223、251、261、270、280、456 行 `CircleIconMark(...)` 补 `Modifier.fillMaxSize()`。不改第 525、541、543、548 行底部按钮图标。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseLogic.kt` -- 第 49–74 行 `State` 增加本题已点错选项集合；第 237–258 行 `selectChoice` 在 `QuizWrong` 接受点选，在 `ShowAnswer`、`ExplainWhy` 沿用现有接受；每次点错尚未点错的错误选项扣 1 颗爱心，记录点错选项，忽略已点错选项；进入下一题、下一步、撤销、从讲解进入题目时清空该集合（第 155–187、287–296 行）。
- `apps/ios/Qlutch/Chat/Course/CourseView.swift` -- 第 431 行选项可点条件加入 `.quizWrong`、`.showAnswer`、`.explainWhy`；第 455 行答错时「提示」灰色且不可点；第 428 行粉红判断改为「已点错的选项」。不改顶栏图标。
- `apps/ios/Qlutch/Chat/Course/CourseLogic.swift` -- 同 Android 逻辑改动：`selectChoice` 第 164–170 行、状态、清空位置。
- `apps/android/app/src/test/java/cn/com/qlutch/app/chat/course/CourseLogicTest.kt` -- 增加单元测试：答错后再点另一个错误选项并再扣 1 颗爱心、爱心为 0 时停在 0、再点正确选项、再点已粉红选项不扣心、撤销后集合清空、「显示答案」「讲解」后点正确选项和点错误选项。
- 只读不改：`apps/android/app/src/main/java/cn/com/qlutch/app/ui/CircleIconMark.kt`、`ui/PublicLibrary.kt`、`apps/ios/Qlutch/UI/CircleIconMark.swift`、`apps/ios/Qlutch/UI/PublicLibrary.swift`。
- 复用：其他页面已有的 `CircleIconMark(kind, Modifier.fillMaxSize())` 写法。

## Tasks & Acceptance

**Execution:**
- [ ] `CourseLogic.kt` -- 记录本题已点错选项；`selectChoice` 在 `QuizWrong` 接受点选；每次点错尚未点错的错误选项扣 1 颗爱心，到 0 停在 0；已点错选项再点不变、不扣心；换题、换步、撤销时清空 -- 路径 1、2、3c、3d、4
- [ ] `CourseUi.kt` -- 选项在 `QuizWrong`、`ShowAnswer`、`ExplainWhy` 可点；已点错选项保持粉红；答错时「提示」灰色且不可点 -- 路径 1、2、3a、3c、3d
- [ ] `CourseLogic.swift` -- 与 Android 逻辑一致 -- 路径 1、2、3c、3d、4
- [ ] `CourseView.swift` -- 与 Android 界面一致，含「显示答案」「讲解」后选项可点、答错时「提示」不可点 -- 路径 1、2、3a、3c、3d
- [ ] `CourseUi.kt` -- 9 处 `CircleIconMark` 补 `Modifier.fillMaxSize()` -- 图标路径 I-A 至 I-D
- [ ] `CourseLogicTest.kt` -- 覆盖上述单元场景 -- 回归

**Acceptance Criteria:**
- WHEN 答错后点另一个尚未点错的错误选项，两端 SHALL 仍停在这道题，新点的选项变实心粉红，之前点错的选项保持粉红，爱心再减 1 颗；爱心为 0 时仍为 0。
- WHEN 点已粉红的选项，两端 SHALL 不改变页面，也不扣心。
- WHEN 已点错选项显示为粉红，两端 SHALL 保持粉红直到本题结束或点左下撤销。
- WHEN 答错后点「显示答案」或「讲解」，两端 SHALL 让选项可点；点正确选项进入答对奖励，点尚未点错的错误选项进入答错并再扣 1 颗爱心；这两个状态 SHALL 不出现「继续」。
- WHEN 答错后「提示」为灰色，两端 SHALL 不响应点按。
- WHEN 从未作答状态点「提示」进入提示状态，两端 SHALL 保持选项可点。
- WHEN 答错后点正确选项，两端 SHALL 显示正确选项为绿色并出现奖励浮层，经验 +10。
- WHEN 奖励浮层关闭后点「继续」，两端 SHALL 进入下一题或下一步，与现在一致。
- WHEN 答错后点左下撤销，两端 SHALL 回到未作答的同一题。
- WHEN 答错后点右侧重做，两端 SHALL 保持现状，点了没有反应。
- Android 课程页大纲、加载、讲解、答题、追问、提问输入的顶栏圆钮和提问输入右侧圆钮 SHALL 显示 deliver-v9 对应图标。
- iOS 顶栏图标 SHALL 保持现状。
- 底部撤销、重做、聊天气泡、方框图标 SHALL 不变。

## Open Questions

无待确认项。产品经理PRD 核对后，原 6 条已收口并写入正文：

1. 再次点另一个错误选项再扣 1 颗爱心；已粉红选项再点无效、不扣；爱心到 0 停在 0。写入 Always、矩阵 W1、路径 1、爱心、Tasks、Acceptance。
2. 右侧重做保持现状，点了没有反应。写入 Always、Never、矩阵 W4、路径 4、Acceptance。
3. 已点错选项保持粉红，直到本题结束或点左下撤销；再点无效。写入 Always、矩阵 W8、路径 1、2、4、Acceptance。
4. 选 B：「显示答案」「讲解」后选项可点，点正确选项进入奖励，点尚未点错的错误选项进入答错并扣心，不新加「继续」。写入 Approach、Never、矩阵 W6、W7、路径 3c、3d、3e、Code Map、Tasks、Acceptance。
5. 答错后「提示」不可用灰色，不能点；提示状态下选项仍可点。写入 Approach、Always、矩阵 W3、W3b、路径 3a、3b、Code Map、Tasks、Acceptance。
6. 答错交互以辉确认提示词第 11 条为准，deliver-v9 帧 08 与之不冲突。写入 Approach、Always。

## Implementation Notes

## Plan Change Log

## Review Triage Log

- 2026-12-24 19:46 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `aaa41151170ac63e58592ac74a9cecab8cdbc0fa`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `4c9642c841543eecdc854b0a2377bad295fe8e35` 早于代码提交 `aaa41151170ac63e58592ac74a9cecab8cdbc0fa`。路线 `full`。
- 路径：答错后两端可以继续选其他选项。再点另一个尚未点错的错误选项仍停在这道题，新选项变粉红，再扣 1 颗爱心，到 0 停在 0。点已粉红的选项无效，不扣心。已点错选项保持粉红，直到本题结束或点左下撤销。点正确选项进入答对奖励，之后关掉奖励再点「继续」。「显示答案」「讲解」之后选项可点，包括未作答时先点这两个按钮。答错后灰色「提示」不能点。右侧重做保持无反应。没有新加「继续」。
- 图标：Android 课程页 9 处 `CircleIconMark` 补了 `Modifier.fillMaxSize()`，含加载页返回。iOS 图标、公共组件、底部箭头和气泡未改。
- 必改：无。
- 建议：无。界面由辉手动测试。

## Design Notes

- 已点错选项用集合记录，而不是只看 `selectedChoiceId`，这样连续点错多个选项时之前的粉红不会消失。集合只属于当前题。
- 顶栏图标只在课程页调用处补尺寸，不改公共 `CircleIconMark` 默认 modifier，避免影响其他页面。

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests 'cn.com.qlutch.app.chat.course.CourseLogicTest'` -- expected: 编译通过，课程逻辑单元测试通过
- `cd apps/ios && xcodebuild -project Qlutch.xcodeproj -scheme Qlutch -destination 'generic/platform=iOS Simulator' build` -- expected: 编译通过

界面由辉交付后手动测试。
