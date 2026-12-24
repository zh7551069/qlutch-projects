---
title: '分步课程：Android 课程页自绘线性图标偏右下，改为按图标框左上角缩放'
type: bugfix
ticket: ''
created: '2026-12-24'
status: draft
baseline_revision: '56b9c03152bfb327dbb1861c503bc06c3af677ec'
route: full
route_source: pinned
risk: low
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/任务过程/AI私教分步课程-20261224/deliver-v9/'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/实施说明 · 照片导入 AI私教分步课程（deliver-v9 · 2026-12-24）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/设计 · 分步课程全流程（确认 v1.0.0 · 2026-12-24）.md'
---

<!--
本计划只做规划。产品经理核对通过之前不改代码；核对通过后计划单独提交，再开始改代码。
本文件未提交，status 保持 draft，review 与 review_source 保持空，评审结论由产品经理核对后填写，全栈不自己填。
范围：辉 2026-12-24 20:29「改代码」；现象与原因来自产品经理PRD ask-4psk7s 的派工。
基线：origin/main 56b9c03152bfb327dbb1861c503bc06c3af677ec（PR #127 合并提交），与派工所写 56b9c031 一致。
模板建议 900–1600 tokens；按要求逐条写入口、前置、请求、成功与失败，并列出每个图标位置，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Android 课程页自己画的线性图标整体偏右下。产品经理报告的真机现象：「第 1 步」胶囊的层叠图标、文档图标、「讲解 / 提问 / 更多细节」标签图标比旁边文字低约 6–7 个设计像素；底部撤销箭头和聊天气泡在圆钮里偏右下约 7 个设计像素。设计稿 deliver-v9 这些位置是居中的（目视 06-step-explain、10-quiz-explained：层叠、文档、标签图标与旁边文字垂直居中，底部撤销箭头和气泡在圆钮正中）。本次没有测量真机截图像素，偏移量沿用产品经理报告的现象。

**Approach:** 只改 Android `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` 里 `BoldArrowIcon`、`CourseStrokeIcon`、`CourseFilledIcon` 三处 `scale(scaleX = s, scaleY = s)`，补上 `pivot = Offset.Zero`，让 256 网格从画布左上角缩放；三处函数之前的 `translate` 居中保留。不改调用点的尺寸、颜色、线宽和点按行为，不改公共组件，不把自绘图标换成公共组件。iOS 同类图标用 `phosphorOutline(..., sx: s, sy: s)` 先把坐标乘进路径，再做平移居中，没有以中心为基准的缩放，按代码看没有这个问题，iOS 不改。

**Success signal:** Android 课程页上述图标与旁边文字垂直居中，圆钮里的箭头和气泡位于圆心，与 deliver-v9 一致；iOS 与公共组件外观不变。

## Boundaries & Constraints

**Always:**
- 三处缩放都改为以左上角为基准，三处都改，不漏任何调用点。
- 图标显示尺寸、线宽、颜色、圆钮直径和图标框尺寸保持现状。
- 点按行为保持现状：步骤胶囊、复制、「讲解」「更多细节」仍未定义；右侧重做仍无反应；撤销、气泡、「提问」行为不变。
- 走 BMAD 完整路线：计划核对通过后单独提交，再改代码。

**Never:**
- 不改公共组件 `CircleIconButton`、`CircleIconMark`、`drawPhosphor`（Android `ui/PublicLibrary.kt`、`ui/CircleIconMark.kt`、`ui/PhosphorRegular.kt`）。
- 不把课程页自绘图标换成公共组件。返回、关闭、分享、更多、编辑已经用公共 `CircleIconButton` + `CircleIconMark`，不动。
- 不改大纲行右侧箭头（第 151 行 `drawPhosphor(PhosphorIcon.CaretRight)`）和步骤胶囊下拉箭头（第 258、277 行 `drawPhosphor(PhosphorIcon.CaretDown)`）；它们走 `drawPhosphor`，不受影响。
- 不改 iOS 任何文件；iOS 顶栏圆钮默认直径 40、图标 20 与设计稿 36、18 不一致，这次不改。
- 不改课程逻辑、接口、生成与落库，不改答错重选等已合入行为。
- 不合 main，不推送，不部署，不打包。不做界面自测。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| A1 | 步骤胶囊层叠图标 | 讲解、答题、追问等课程内页面顶栏「第 N 步」 | 层叠图标与「第 N 步」文字、下拉箭头垂直居中 | 无 |
| A2 | 文档图标 | 步骤讲解的阶段列表标题左侧 | 文档图标与标题文字垂直居中 | 无 |
| A3 | 标签图标 | 「讲解」「提问」「更多细节」标签 | 气泡或三横线图标与标签文字垂直居中 | 无 |
| A4 | 复制图标 | 答后讲解、「讲解」状态、追问对话里「Qlutch AI」行右侧 | 复制图标与「Qlutch AI」文字垂直居中 | 无 |
| A5 | 对勾 | 答后讲解、「讲解」状态讲解正文末尾 | 绿色对勾与所在文字行垂直居中 | 无 |
| A6 | 底部撤销箭头 | 课程内有撤销的页面左下圆钮 | 左弧箭头位于圆钮圆心 | 无 |
| A7 | 底部重做箭头 | 答题各状态右下圆钮 | 右弧箭头位于圆钮圆心；点按仍无反应 | 无 |
| A8 | 底部圆点气泡 | 步骤讲解右下圆钮 | 圆点气泡位于圆钮圆心 | 无 |
| A9 | 底部方框气泡 | 答后讲解、追问对话右下圆钮 | 方框气泡位于圆钮圆心 | 无 |
| A10 | iOS 同类图标 | iOS 课程页 | 保持现状，不改 | 无 |

</frozen-after-approval>

## 当前代码原因（已对照 origin/main `56b9c031`）

文件：`apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt`

- `BoldArrowIcon`（第 556–565 行）：第 559 行 `Canvas(Modifier.fillMaxSize())`；第 561 行 `translate(left = (size.width - 256f * s) / 2f, top = (size.height - 256f * s) / 2f)`；第 562 行 `scale(scaleX = s, scaleY = s) {`。
- `CourseStrokeIcon`（第 582–592 行）：第 584 行 `Canvas(Modifier.size(designDp(sizePx, scale)))`；第 586 行同样的 `translate`；第 587 行 `scale(scaleX = s, scaleY = s) {`。
- `CourseFilledIcon`（第 595–602 行）：第 597 行 `Canvas(Modifier.fillMaxSize())`；第 599 行同样的 `translate`；第 600 行 `scale(scaleX = s, scaleY = s) { drawPath(p, color) }`。
- 三处都是 `val s = size.minDimension / 256f`，画布都是正方形，所以 `translate` 的偏移为 0，居中不起作用也不出错。
- 本机 Compose 源码 `ui-graphics-android-1.13.0-sources.jar` 的 `DrawScope.kt` 第 174–179 行：`DrawScope.scale(scaleX, scaleY, pivot: Offset = center, block)`，默认 pivot 是画布中心。以中心缩放时，256 网格的左上角落到 `(边长/2) × (1 − s)`，即向右下偏移 `(边长/2) × (1 − 边长/256)`。
- 按公式推算（不是截图测量）：14 设计像素的线性图标偏移约 6.6；底部 18 的箭头约 8.4；20 的圆点气泡约 9.2；16 的方框气泡约 7.5。14 的线性图标与产品经理报告的 6–7 一致；底部圆钮按公式略大于报告的约 7，方向一致。
- 公共组件：`ui/PhosphorRegular.kt` 第 96–102 行 `drawPhosphor` 调用 `phosphorOutline(spec, scale, scale)` 先把坐标乘进路径，再 `translate` 居中，没有 `scale` 变换。`ui/CircleIconMark.kt` 第 49–51 行 `drawCircleIcon` 调用 `drawPhosphor`。所以公共圆钮图标不受影响，与产品经理判断一致。
- 结论：产品经理给出的原因与代码一致。

### 三处函数的全部调用点（`CourseUi.kt`，都在本文件内）

| 行 | 调用 | 图标 | 页面与位置 | 图标框（设计像素） |
|----|------|------|-----------|------------------|
| 254 | `CourseStrokeIcon(CourseFramePaths.STACK, ...)` | 层叠 | `CourseTopBar`：紫色顶栏「第 N 步」胶囊左侧（讲解、答题、答错、奖励、答后讲解、提示、显示答案、讲解） | 14 |
| 273 | `CourseStrokeIcon(CourseFramePaths.STACK, ...)` | 层叠 | `LightTopBar`：浅色顶栏「第 N 步」胶囊左侧（追问对话、提问输入） | 14 |
| 309 | `CourseStrokeIcon(CourseFramePaths.DOC, ...)` | 文档 | 步骤讲解的阶段列表标题左侧 | 14 |
| 348 | `CourseStrokeIcon(CourseFramePaths.LINES, ...)` | 三横线 | `ConversationChip("更多细节")`，用于步骤讲解（第 334 行）和追问对话（第 417 行） | 14 |
| 349 | `CourseStrokeIcon(CourseFramePaths.BUBBLE_SQUARE, ...)` | 方框气泡 | `ConversationChip("讲解")`，同上两处（第 332、415 行） | 14 |
| 350 | `CourseStrokeIcon(CourseFramePaths.BUBBLE_SQUARE, ...)` | 方框气泡 | `ConversationChip("提问")`，同上两处（第 333、416 行） | 14 |
| 366 | `CourseCopyIcon(scale)` → 第 607 行 `CourseStrokeIcon(COPY_FRONT, ..., extraPath = COPY_BACK)` | 复制 | `AiExplainBlock` 的「Qlutch AI」行右侧；出现在答后讲解（第 490 行）和「讲解」状态（第 495 行） | 14 |
| 374 | `CourseStrokeIcon(CourseFramePaths.CHECK, ..., strokeUnits = 18f)` | 绿色对勾 | `AiExplainBlock` 讲解正文末尾，行内排版 | 14 |
| 401 | `CourseCopyIcon(scale)` | 复制 | 追问对话、提问输入的「Qlutch AI」行右侧 | 14 |
| 543 | `CourseStrokeIcon(CourseFramePaths.BUBBLE_SQUARE, ..., 16f, 14f, scale)` | 方框气泡 | 底部右侧圆钮（答后讲解、追问对话） | 16 |
| 541 | `CourseFilledIcon(CourseFramePaths.BUBBLE_DOTS, ...)` | 圆点气泡 | 底部右侧圆钮（步骤讲解） | 20 |
| 525 | `BoldArrowIcon(left = true)` | 左弧箭头 | 底部左侧撤销圆钮 | 18 |
| 548 | `BoldArrowIcon(left = false)` | 右弧箭头 | 底部右侧重做圆钮（答题、答错、奖励、提示、显示答案、讲解） | 18 |

`CourseStrokeIcon` 共 9 个直接调用点（含 `CourseCopyIcon` 内部第 607 行），`CourseCopyIcon` 有 2 个调用点（第 366、401 行）；`CourseFilledIcon` 1 个；`BoldArrowIcon` 2 个。答后讲解右侧的「告诉我更多细节」（第 492 行）只有文字，没有图标。

## 入口与前置

课程页组件：Android `CourseUi.kt` 的 `CourseFlow`，iOS `CourseView.swift` 的 `CourseFlowView`。两个入口都在代码里：

- 聊天页：Android `AiChatActivity.kt` 第 1139 行、iOS `AiChatView.swift` 第 58 行。聊天页选「分步课程」点「开始课程」进入。已有知识包且材料已全部上传时直接打开课程页；还没有知识包或材料没传完时先建包、上传，成功后打开；建包或上传失败时留在聊天页，顶部胶囊「生成失败，请重试」，不进课程页。
- 知识地图：Android `PackPage.kt` 第 609 行、iOS `PackPage.swift` 第 328 行。点知识点，选「AI私教」，点「开始学习」进入，传该知识包和知识点。

打开课程页后：
- 大纲生成中：已登录且有知识包、课程内容未加载时请求 `POST /v1/knowledge/packs/{packId}/step-courses`；已落库时读库。成功显示大纲；失败写 `loadError`，顶部胶囊「生成失败，请重试」，停在大纲生成中，保留返回。没有登录或知识包时不请求，停在大纲生成中。
- 大纲页和课程加载页（大纲点「开始课程 (N 个步骤)」后约 0.7 秒）只有公共圆钮图标、大纲行箭头和图片，没有这三处自绘图标。
- 加载结束进入第 1 步讲解后，课程内页面才出现这些自绘图标。本计划涉及的图标都只在课程页渲染出来之后可见；生成失败或未进入课程内容时看不到它们。
- 课程内推进、点选项、点撤销、点标签都不发请求；只有提问输入里发送问题才请求 `asks`，本计划不改。

## 用户路径与可见结果

以下路径中，请求一栏除特别说明外都是「不发请求」。iOS 各路径下同类图标按代码看已居中，不改。

### 路径 1 · 进入第 1 步讲解

- 进入：任一入口打开课程页，大纲完成页点「开始课程 (N 个步骤)」，经过加载页进入第 1 步讲解。前置：已有知识包，课程内容已生成或已读库。
- 现在看到（Android）：顶栏「第 1 步」胶囊左侧层叠图标比「第 1 步」文字低；阶段列表标题左侧文档图标比标题低；下方「讲解」「提问」「更多细节」标签里的图标比文字低；底部左下撤销箭头、右下圆点气泡在圆钮里偏右下。
- 修好后看到：层叠图标与「第 1 步」和下拉箭头垂直居中；文档图标与阶段列表标题垂直居中；三个标签图标与各自文字垂直居中；撤销箭头、圆点气泡位于各自圆钮圆心。与 deliver-v9 帧 06 一致。
- 失败后看到：进入前生成失败时停在大纲生成中并出现「生成失败，请重试」，看不到这些图标。

### 路径 2 · 选择题及答错、提示、显示答案

- 进入：步骤讲解点「继续」进入选择题；作答错误进入答错；点「提示」或「显示答案」。
- 现在看到（Android）：顶栏层叠图标偏低；底部左下撤销、右下重做箭头在圆钮里偏右下。
- 修好后看到：层叠图标与「第 N 步」垂直居中；撤销、重做箭头位于圆钮圆心。点按行为不变，重做仍无反应。与帧 07、08、13、14 一致。
- 失败或无效点按：不涉及请求。

### 路径 3 · 答对奖励、答后讲解、「讲解」状态

- 进入：答对出现奖励浮层，关掉后进入答后讲解；或答错后点「讲解」。
- 现在看到（Android）：顶栏层叠图标偏低；「Qlutch AI」行右侧复制图标偏低；讲解正文末尾绿色对勾偏低；答后讲解底部右侧方框气泡在圆钮里偏右下；撤销箭头偏右下。
- 修好后看到：层叠图标与「第 N 步」垂直居中；复制图标与「Qlutch AI」垂直居中；对勾与所在文字行垂直居中；方框气泡、撤销箭头位于圆钮圆心。与帧 09、10、15 一致。
- 失败或无效点按：不涉及请求。

### 路径 4 · 追问对话和提问输入

- 进入：步骤讲解底部右侧圆点气泡、讲解下方「提问」、答后讲解「告诉我更多细节」、答后讲解底部右侧方框气泡。
- 请求：只在提问输入里发送问题时请求 `asks`；发送失败时回复区显示「暂时没法回答，请稍后再试。」，图标位置不受影响。
- 现在看到（Android）：浅色顶栏「第 N 步」胶囊左侧层叠图标偏低；「Qlutch AI」行右侧复制图标偏低；「讲解」「提问」「更多细节」标签图标偏低；追问对话底部左下撤销箭头、右下的方框气泡偏右下；提问输入时底部是输入框，没有底部图标。
- 修好后看到：层叠、复制、标签图标与旁边文字垂直居中；撤销箭头和方框气泡位于圆钮圆心。与帧 11、12 一致。

### 路径 5 · 返回进入前页面

- 进入：课程内任意页面点左上关闭或返回，或系统返回。
- 请求：不发请求。
- 结果：回到聊天页或知识包页，与现在一致。公共圆钮图标不受本计划影响。

## 两端差异

- Android：三处函数用 `DrawScope.scale` 且未传 pivot，默认以画布中心缩放，图标偏右下。需要改。
- iOS `CourseView.swift`：`BoldArcArrow`（第 515–525 行，第 522 行 `phosphorOutline(spec, sx: s, sy: s)`）、`CourseStrokeIcon`（第 558–574 行，第 568 行）、`CourseFilledIcon`（第 577–586 行，第 584 行）、`CourseCheckImage`（第 592–604 行，第 599 行）都先用 `UI/PhosphorRegular.swift` 第 106 行起的 `phosphorOutline` 把每个坐标乘以 `sx`、`sy`，再用 `CGAffineTransform(translationX:y:)` 居中，线宽写成 `strokeUnits * s`。没有 `scaleEffect`，也没有以中心为基准的缩放。iOS 调用点：层叠第 181、203 行，文档第 241 行，标签第 288、290、292 行，复制第 308 行（`aiWho(copy: true)` 第 316、338 行），对勾第 317 行，撤销第 482 行，圆点气泡第 496 行，方框气泡第 500 行，重做第 506 行。结论：按代码看 iOS 没有同样偏移，iOS 不改。本结论来自代码，没有跑界面。
- iOS 顶栏圆钮用 `CircleIconButton` 默认直径 40、图标 20（`UI/PublicLibrary.swift` 第 190、194 行），与设计稿 36、18 不一致，这次不改。

## 与产品经理描述的核对

- 原因一致：三处 `scale` 未传 pivot。
- 范围一致：三处函数都在 `CourseUi.kt`，课程页以外没有调用。
- 补充：产品经理列出的撤销、重做、两个底部气泡、层叠、文档、三横线、复制、对勾之外，步骤讲解和追问对话里的「讲解」「提问」标签用的是方框气泡，也走 `CourseStrokeIcon`；复制图标经 `CourseCopyIcon` 间接调用 `CourseStrokeIcon`，有两处。都在上表。
- 偏移量：底部圆钮按公式约 7.5–9.2 设计像素，产品经理报告约 7。本次没有测量截图，只记录差异，不影响修法。
- 公共库有 `ChatCircle`（`PublicLibrary.kt` 第 305 行），课程页没有用；本计划不替换。

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` -- 第 562、587、600 行 `scale(scaleX = s, scaleY = s)` 改为 `scale(scaleX = s, scaleY = s, pivot = Offset.Zero)`；如需，补 `import androidx.compose.ui.geometry.Offset`。不改第 561、586、599 行 `translate`，不改调用点，不改路径数据、线宽、颜色。
- 只读不改：`apps/android/app/src/main/java/cn/com/qlutch/app/ui/CircleIconMark.kt`、`ui/PublicLibrary.kt`、`ui/PhosphorRegular.kt`、`apps/ios/Qlutch/Chat/Course/CourseView.swift`、`apps/ios/Qlutch/UI/PhosphorRegular.swift`、`apps/ios/Qlutch/UI/PublicLibrary.swift`。
- 备选做法：先把坐标乘进路径，与 `drawPhosphor` 一致。此时线性图标线宽要改成 `strokeUnits * s`，否则线宽会变。计划选 pivot 方案，线宽行为不变。

## Tasks & Acceptance

**Execution:**
- [ ] `CourseUi.kt` 第 562 行 `BoldArrowIcon` -- `scale` 补 `pivot = Offset.Zero` -- 路径 1–4，A6、A7
- [ ] `CourseUi.kt` 第 587 行 `CourseStrokeIcon` -- `scale` 补 `pivot = Offset.Zero` -- 路径 1–4，A1–A5、A9
- [ ] `CourseUi.kt` 第 600 行 `CourseFilledIcon` -- `scale` 补 `pivot = Offset.Zero` -- 路径 1，A8
- [ ] 编译与单元测试 -- Android 编译和课程逻辑单元测试；iOS 不改，可不重编 -- 回归

**Acceptance Criteria:**
- WHEN Android 课程页显示「第 N 步」胶囊，SHALL 层叠图标与「第 N 步」文字垂直居中，紫色顶栏和浅色顶栏都如此。
- WHEN Android 步骤讲解显示阶段列表标题，SHALL 文档图标与标题文字垂直居中。
- WHEN Android 显示「讲解」「提问」「更多细节」标签，SHALL 标签图标与文字垂直居中。
- WHEN Android 显示「Qlutch AI」行，SHALL 复制图标与文字垂直居中；讲解正文末尾对勾 SHALL 与所在文字行垂直居中。
- WHEN Android 底部显示撤销、重做箭头或两种聊天气泡，SHALL 图标位于圆钮圆心。
- 上述图标的尺寸、线宽、颜色和点按行为 SHALL 不变。
- 公共圆钮图标、大纲行箭头、步骤下拉箭头 SHALL 不变。
- iOS 课程页 SHALL 保持现状。

## Open Questions

无。

## Implementation Notes

## Plan Change Log

## Review Triage Log

- 2026-12-24 20:45 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `7893505d59214e1f13f9c7b6130784ca6c71c1b5`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `e7c88be2b43f816acaaf9d8f6eea9582f4fe534a` 早于代码提交 `7893505d59214e1f13f9c7b6130784ca6c71c1b5`。路线 `full`。
- 改动：Android `CourseUi.kt` 的 `BoldArrowIcon`、`CourseStrokeIcon`、`CourseFilledIcon` 三处 `scale` 补了 `pivot = Offset.Zero`，并补一行 import。translate、调用点、尺寸、线宽、颜色、公共组件和 iOS 未改。
- 必改：无。
- 建议：无。界面由辉手动测试。


## Design Notes

- 选 `pivot = Offset.Zero`：缩放在 `translate` 之内，以该坐标系原点为基准，等价于先把坐标乘进路径；线宽在缩放坐标系内定义，行为不变。
- 三处画布都是正方形，`translate` 偏移为 0，保留它不影响结果，也保留非正方形时的居中。

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests 'cn.com.qlutch.app.chat.course.CourseLogicTest'` -- expected: 编译通过，课程逻辑单元测试通过
- `git diff --stat` -- expected: 只有 `CourseUi.kt` 三处 `scale` 和可能的一行 import

界面由辉交付后手动测试。
