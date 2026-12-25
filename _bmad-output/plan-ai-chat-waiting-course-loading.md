---
title: 'AI聊天页等待回复改用课程loading'
type: feature
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: '64557ccea4884c69273d6561dc8a5db4ea95408d'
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
本计划只做规划。本步只写计划，不改代码，不提交。产品经理核对通过之前不改代码。核对通过后，计划单独提交，再改代码。计划和第一笔代码不能在同一次提交。
status 保持 draft。review 留空，评审结论由产品经理核对后在单独的评审提交里填写，全栈不自己填。
依据：产品经理派工 ask-sk2j66，以及变更条「变更条 · AI聊天页等待回复改用课程loading（v0.1.0 · 2026-12-25）.md」。
变更条状态是增量变更。辉 15:52 提出把 AI 聊天页圆形 loading 改成课程内容页标题下方的 loading，并做成公共组件。辉 15:54 确认：学习方式先出来，按钮下方先显示 loading，标题回来后再显示摘要。变更条没有写设计未确认，也没有另点名设计稿。
变更条写明不改写分步课程确认稿，也不改写「变更条 · 分步课程讲解与练习页验收（v0.1.0 · 2026-12-25）.md」。
基线：origin/main 64557ccea4884c69273d6561dc8a5db4ea95408d，分步课程下划线 JSON 字面量的普通合并。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/ai-chat-waiting-course-loading-plan，分支 cursor/ai-chat-waiting-course-loading-plan。
risk 为 medium：学习方式现在要等标题识别返回才出现。提前展示后，若标题返回仍走 afterFirstThought 把阶段改回 Landing，用户已经打开的保存面板会被关掉。输入框发送时，头像下方和回复位置现在会同时出现圆形 loading。漏掉其中一处，就会继续看到两个 loading，或把头像下方的等待误留在后续回复上。
模板建议 900–1600 tokens；按要求逐条写用户路径，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** AI 聊天页等待 AI 回复时，现在用的是圆形转圈。发图后，头像下方的圆形 loading 要等到标题识别返回才消失，学习方式和「看起来你分享了关于 {材料名} 的幻灯片！」一起出现。输入框发送后，回复位置有一个圆形 loading，头像下方还会再出现一个圆形 loading。课程内容页标题下方已经有一套圆与正五边形来回变形的 loading，但它是课程页内部的私有绘制，聊天页没有复用。

**Approach:** Android 和 iOS 都改。把课程内容页标题下方的圆与五边形 loading 抽成公共组件。课程内容页标题下方继续用这一个组件，动效和尺寸不改。AI 聊天页等待 AI 回复时，用这个公共组件替换圆形 loading。每次等待只在即将显示的最新内容上方放一个 loading，内容返回或失败后移除。发图后、学习方式尚未出现时，loading 在头像下方。学习方式先出来，不等标题识别完成；出现后，主按钮下方先显示这个 loading。标题回来后，移除该 loading，再显示摘要。标题识别失败时，移除按钮下方 loading，不显示摘要，失败提示仍是现有「识别失败，请重试」和现有重试卡。输入框发送后，loading 只在即将出现的回复位置，头像下方不再额外放一个。按钮内部转圈和课程加载页松鼠旁的圆形转圈不改。

**Success signal:** 发图进入 AI 聊天页后，学习方式出现前，头像下方是课程内容页那套圆与五边形 loading，不是圆形转圈。学习方式出现后，头像下方不再放这个 loading，主按钮下方是同一个 loading，还没有摘要。标题返回后，主按钮下方 loading 消失，出现「看起来你分享了关于 {材料名} 的幻灯片！」。标题识别失败时，按钮下方 loading 消失，没有这句摘要，仍看到「识别失败，请重试」和现有重试卡。输入框发送后，即将出现回复的位置是同一个 loading，头像下方没有第二个 loading；回复返回或失败后，这个 loading 被换成回复或现有失败文案。课程内容页标题下方仍是这套动效。按钮内部转圈、课程加载页松鼠旁的圆形转圈不变。

## Boundaries & Constraints

**Always:**
- 范围是 Qlutch AI 聊天页等待 AI 回复的 loading，以及课程内容页标题下方的同一套 loading。Android 和 iOS，不做鸿蒙。
- 动效约 1.5 秒一轮，实心圆和实心正五边形来回变形，变成五边形时顺时针摆约 65° 再摆回，五边形阶段缩到 0.76，颜色仍是 Ink，外层 16 设计像素，按内容宽/390 只换算一次。聊天页使用页面已有的内容宽 scale，组件内部不再自己换算一次。
- 之后每一次在 AI 聊天页等待 AI 回复，loading 出现在即将显示的最新一条内容上方，内容返回后移除。同一次等待只出现一个 loading。
- 用户发送图片后，在选择学习方式出现之前，loading 在头像下方。
- 学习方式先出来，不等标题识别完成。学习方式出现后，按钮下方先显示这个 loading。标题回来后，移除 loading，再显示摘要。标题还没回来时，学习方式可以选。主按钮若还没有材料名，沿用现有空名称回退，不因为提前展示学习方式而新增拦截。
- 标题识别失败时，移除按钮下方的 loading，不显示这句摘要。失败提示仍用现有「识别失败，请重试」和现有重试卡，不新增失败文案。
- 在输入框发送文字、等待 AI 回复时，loading 出现在即将显示的回复位置。回复返回后移除，再显示回复。失败时移除 loading，失败表现沿用现状，也就是把等待位置换成「生成失败，请重试」。
- 输入框发送后等待回复时，头像下方不再额外放一个 loading。
- 课程内容页标题下方继续用抽出的公共组件，动效和尺寸不改。
- 公共组件真正新增时，更新 `/Users/zenghui/Documents/code/qlutch/v1.0.0/架构/` 下的《开发规范 · 公共组件目录与组件索引（初始化 v0.1.2 · 2026-12-10）.md》和《组件索引（初始化 · 未进仓 · 2026-12-10）.md》。更新前先备份。本步只写计划，不更新这两份文档。

**Never:**
- 不改按钮内部的圆形 loading，例如保存、重试、开始课程按钮上的转圈。
- 不改课程加载页里松鼠旁边的圆形转圈。
- 不改标题识别接口、回复接口、生成提示词和落库。
- 不把课程追问会话页改成这套 loading。该页等待追问回复时现在显示的是占位讲解文案，不是 AI 聊天页的圆形 loading。变更条范围写的是 AI 聊天页。
- 不改题卡生成过程卡里的进度文案。
- 不改确认稿正文，不改讲解与练习页验收分支。
- 不写版本号或接口地址进仓库。
- 本步不改代码，不提交，不合 main，不部署，不打包，不装真机。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| A1 | 发图后，学习方式尚未出现 | 照片已进入 AI 聊天页，标题识别已发出，学习方式块还没出现 | 头像下方是公共的圆与五边形 loading | 此时还没有失败结果 |
| A2 | 学习方式已出现，标题尚未返回 | 学习方式块已显示，标题识别仍在进行 | 头像下方不再放 loading。主按钮下方是同一个 loading。没有摘要。学习方式可以选 | 不因为还没有材料名而新增拦截 |
| A3 | 标题已返回 | 标题识别成功 | 主按钮下方 loading 移除，显示「看起来你分享了关于 {材料名} 的幻灯片！」 | 无 |
| A4 | 标题识别失败 | 识别失败、空标题、未登录或读不到照片 | 按钮下方 loading 移除，不显示摘要。提示「识别失败，请重试」，并出现现有重试卡 | 沿用现有失败提示，不新增文案 |
| A5 | 输入框发送后等待回复 | 用户发出文字，回复尚未返回 | 即将出现回复的位置是公共 loading。头像下方不再额外放一个 loading | 无 |
| A6 | 输入框回复返回或失败 | 回复成功，或请求失败 | loading 移除。成功显示回复。失败显示现有「生成失败，请重试」 | 失败表现沿用现状 |
| A7 | 课程内容页生成中 | 大纲生成中，标题下方 loading | 仍是圆与五边形 loading，动效和 16 设计像素尺寸不改 | 生成失败时仍按现有方式换成空白占位，不改 |
| A8 | 按钮内部和课程加载页 | 保存、重试、开始课程按钮上的转圈，或课程加载页松鼠旁的转圈 | 仍是原来的圆形转圈 | 不改 |

</frozen-after-approval>

## 现状（origin/main 64557cce）

课程内容页标题下方 loading：
- Android `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt`。大纲生成中、标题下方，`state.loadError` 为空时调用私有 `OutlineLoadingDot(scale)`，约第 236 行。失败时换成 `Spacer(Modifier.size(d(16f)))`。绘制在约第 1349–1475 行：周期 1500ms，摆动 65°，五边形阶段 0.76，采样 180，外层 `designDp(16f, scale)`，颜色 `Ink`，用帧时间驱动。
- iOS `apps/ios/Qlutch/Chat/Course/CourseView.swift`。大纲生成中、标题下方，`state.loadError` 为空时调用私有 `OutlineLoadingDot`，约第 133 行。绘制在约第 1220–1270 行：周期 1.5 秒，摆动 65°，五边形阶段 0.76，外层 `16 * scale`，`TimelineView(.animation)` 驱动。

AI 聊天页圆形 loading：
- Android `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` 的 `AiChatAvatarHeader`，约第 1160–1174 行。`thinking` 为真时，在头像行下方画 `LoadingSpinner(color = Ink, size = 22.dp)`。调用处约第 578–581 行，条件是 `phase == ThinkingFirst || recognizing || composerThinking || bubbles.any { it.thinking }`。因此输入框发送后，头像下方也会出现圆形 loading。
- 同一文件气泡行约第 843–844 行：`bubble.thinking` 时画 `LoadingSpinner(color = Ink, size = 20.dp)`。
- iOS `apps/ios/Qlutch/Chat/AiChatView.swift` 的 `avatarHeader`，约第 255–271 行，条件相同，圆形 `LoadingSpinner` 尺寸 22。气泡约第 297–298 行，尺寸 20。
- 圆形转圈定义在 `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicSpinner.kt` 和 `apps/ios/Qlutch/UI/PublicSpinner.swift`。按钮内部也用它，这次不改这个圆形组件本身。

学习方式与摘要：
- Android `runRecognize` 约第 289–308 行。进入页面 `LaunchedEffect(Unit)` 调用它。成功后 `AiChatLogic.afterFirstThought` 把阶段设为 Landing，写入 `packName`，并钉住学习方式块。失败时 toast `识别失败，请重试`，并 `onFailed`。
- iOS `recognizeOnEnter` 约第 633–641 行，同样成功后 `afterFirstThought`，失败后 toast 和 `onFailed`。
- `showLandingBlock` 在 `landingPinned` 或阶段为 Landing / SaveSheet 时为真。初始阶段是 ThinkingFirst，`landingPinned` 为假，所以学习方式要等识别成功才出现。
- `landingInteractive` 只在阶段为 Landing 时为真。
- 摘要 `ShareNoteRow` / `shareNoteRow` 只在 `state.packName.isNotBlank()` 时显示。空名称回退文案是「这份材料」，但空白时整行不显示。
- 识别失败会 `onFailed`，它会钉住学习方式，并追加重试卡。失败后学习方式可见，但阶段是 Failed，现有规则下不可点。
- 识别失败后的重试：没有知识包时 `onRetry` 回到 ThinkingFirst，再重新识别。学习方式保持钉住。重试期间 `recognizing` 为真，头像下方现在会再出现圆形 loading。重试卡按钮在重试中显示内部转圈。

输入框发送：
- Android 约第 890–910 行，iOS `sendDraft` 约第 814–830 行。先追加用户气泡，再追加 `thinking = true` 的占位气泡，并设 `composerThinking = true`。返回后用回复或 `FAIL_GENERATE`（「生成失败，请重试」）替换占位气泡。等待期间发送按钮不可用。
- 请求是 `POST /v1/knowledge/ai-chat/reply`。标题识别是 `POST /v1/knowledge/recognize-title`。

不改的圆形转圈：
- 按钮内部：保存 `loading = saving`，重试 `loading = card.enabled && retrying`，开始课程 `loading = preparingCourse && mode == StepByStep`。Android 在 `AiChatActivity.kt`，iOS 在 `AiChatView.swift`。公共按钮内部转圈在 `QlutchUi.kt` / `Controls.swift`。
- 课程加载页松鼠旁：Android `CourseUi.kt` `CourseLoadingScreen` 约第 756 行 `LoadingSpinner` 36。iOS `CourseView.swift` `loadingScreen` 约第 729 行 `LoadingSpinner` 36。

课程追问会话：
- Android `CourseUi.kt` 追问会话在 `askReplied` 为假时显示 `CourseLogic.conversationReplyLead` 占位文案，不是圆形 loading。iOS `CourseView.swift` `conversation` 同样。

缩放：
- Android 聊天页 `publicContentScale`，内容宽大于 430 时按 430/390 封顶。iOS 聊天页 `PublicScale.of`，同样封顶。课程页把已有 scale 传给 `OutlineLoadingDot`。

## 用户路径

每条写：从哪里进入、前置条件、会不会发请求、成功后看到什么、失败后看到什么。Android 和 iOS 相同，除非单独写出差别。

### 路径 1 · 首页照片导入，发图后进入 AI 聊天页，学习方式尚未出现

- 进入：首页选择或拍摄照片，进入 AI 聊天页。
- 前置：已带上刚发送的照片。还没有识别出的材料名。学习方式块尚未出现。
- 请求：会发标题识别请求 `recognize-title`。
- 成功：用户发出的图片在上方。其下是头像和「Qlutch AI」。头像下方是课程内容页那套圆与五边形 loading，不是圆形转圈。
- 失败：这一段还在等待，失败见路径 5。若识别在学习方式出现前就失败，移除头像下方 loading，提示「识别失败，请重试」，并出现现有重试卡。

### 路径 2 · 注册拍照，发图后进入 AI 聊天页，学习方式尚未出现

- 进入：注册流程拍照后进入 AI 聊天页。
- 前置：与路径 1 相同，只是入口是注册拍照。
- 请求：会发标题识别请求。
- 成功：与路径 1 相同。头像下方是公共的圆与五边形 loading。
- 失败：与路径 1 的失败相同。

### 路径 3 · 学习方式已出现，标题尚未返回

- 进入：仍在 AI 聊天页。学习方式不等标题识别完成就出现。
- 前置：照片已显示。标题识别仍在进行，还没有材料名。
- 请求：标题识别请求仍在进行，这一步不另发新请求。
- 成功：头像下方不再放这个 loading。出现记忆模式、笔记、分步课程，以及主按钮。主按钮下方是同一个公共 loading。还没有「看起来你分享了关于 … 的幻灯片！」。标题还没回来时，学习方式可以选。主按钮没有材料名时，沿用现有空名称回退，不新增拦截。
- 失败：见路径 5。

### 路径 4 · 标题返回，按钮下方 loading 换成摘要

- 进入：路径 3 之后，标题识别成功返回。
- 前置：学习方式已经在。主按钮下方正在显示 loading。
- 请求：就是这次标题识别的返回，不再另发请求。
- 成功：主按钮下方的 loading 移除。主按钮下方显示「看起来你分享了关于 {材料名} 的幻灯片！」。头像下方仍然没有 loading。若用户在标题返回前已经打开保存面板或开始准备课程，标题返回只补上材料名和摘要，不把用户已经进入的阶段改回学习方式落地。
- 失败：不适用。识别失败走路径 5。

### 路径 5 · 标题识别失败

- 进入：发图后的标题识别失败，包括请求失败、空标题、未登录或读不到照片。
- 前置：可能还停在头像下方 loading，也可能学习方式已经出现、按钮下方正在 loading。
- 请求：这次识别请求已经失败返回。
- 成功：不适用。
- 失败：移除仍在显示的等待 loading，包括按钮下方的 loading。不显示摘要。提示仍是现有「识别失败，请重试」。出现现有重试卡。不新增失败文案。失败后学习方式是否可点，沿用现有失败阶段规则。

### 路径 6 · 识别失败后点重试，再次等待标题

- 进入：路径 5 的重试卡，点「重试」。此时还没有可重试的知识包和材料，所以重试会重新做标题识别。
- 前置：学习方式已经因失败被钉住。摘要没有出现。
- 请求：会再次发标题识别请求。
- 成功：重试等待期间，loading 在即将出现的摘要位置，也就是主按钮下方，不在头像下方再放一个。标题回来后，移除该 loading，显示摘要。
- 失败：再次移除按钮下方 loading，不显示摘要。仍用「识别失败，请重试」和新的现有重试卡。重试按钮内部的转圈不改。

### 路径 7 · 输入框发送文字，等待回复并成功

- 进入：AI 聊天页底部输入框输入文字，点「发送」。学习方式出现前、出现后、标题返回后都可以发，只要当前没有另一条文字回复正在等待。
- 前置：输入不为空。当前没有正在等待的文字回复。
- 请求：会发 `ai-chat/reply`。
- 成功：用户刚发出的消息在上方。其下方、即将出现回复的位置，是同一个公共 loading。头像下方不再额外放一个 loading。回复返回后，该 loading 移除，显示回复。
- 失败：见路径 8。

### 路径 8 · 输入框发送文字，回复失败

- 进入：与路径 7 相同。
- 前置：与路径 7 相同。
- 请求：会发 `ai-chat/reply`，这次失败，或没有可用登录态。
- 成功：不适用。
- 失败：回复位置的 loading 移除。该位置显示现有「生成失败，请重试」。头像下方不补一个 loading。

### 路径 9 · 之后再次从输入框发送，等待后续 AI 回复

- 进入：上一条回复已经返回或失败后，再次在输入框发送。
- 前置：上一次文字等待已经结束。
- 请求：会再发 `ai-chat/reply`。
- 成功：新的 loading 只出现在这一次即将显示的回复位置。头像下方不再额外放一个 loading。返回后移除 loading，显示这一次回复。
- 失败：移除这一次的 loading，该位置显示现有「生成失败，请重试」。

### 路径 10 · 标题尚未返回时，又从输入框发送文字

- 进入：学习方式已经出现、按钮下方仍在等标题时，用户从输入框发送文字。
- 前置：标题识别还没结束。文字回复也还没返回。
- 请求：标题识别仍在进行。这次发送会发 `ai-chat/reply`。
- 成功：这是两次等待。标题等待的 loading 留在主按钮下方，直到标题返回或失败。文字等待的 loading 在即将出现的回复位置。头像下方不再为其中任何一次等待额外放 loading。各自返回后，只移除自己那一个 loading。
- 失败：标题失败按路径 5，只处理按钮下方 loading 和识别失败提示。文字失败按路径 8，只处理回复位置。

### 路径 11 · 标题返回前选择学习方式，或点主按钮

- 进入：路径 3，标题还没回来。
- 前置：学习方式已经显示，可以选。还没有材料名。
- 请求：只切换模式不发请求。点「开始记忆」打开现有保存面板，这一下不发保存请求。点「开始课程」时，若还没有知识包或材料没传完，会走现有准备课程请求。点「笔记」仍提示现有「暂未开放」。
- 成功：可以切换记忆模式、笔记、分步课程。主按钮没有材料名时，沿用现有空名称回退，不新增拦截。按钮下方在标题返回前仍是 loading，除非用户已经离开这一块。
- 失败：准备课程失败仍用现有「生成失败，请重试」。标题识别随后失败时，按路径 5 移除按钮下方 loading，不显示摘要。

### 路径 12 · 课程内容页标题下方的 loading

- 进入：从 AI 聊天页选「分步课程」并进入课程，停在大纲生成中。
- 前置：课程正在生成，生成错误为空。
- 请求：沿用现有课程生成请求。这次不改请求。
- 成功：标题下方仍是圆与五边形 loading，来自抽出的公共组件。动效、颜色和 16 设计像素尺寸与现在相同。
- 失败：生成失败时，标题下方仍按现有方式不显示这个 loading，换成同样大小的空白占位。

### 路径 13 · 按钮内部的圆形转圈

- 进入：AI 聊天页的保存、重试，或分步课程的「开始课程」准备中。
- 前置：对应按钮正在执行。
- 请求：保存、重试或准备课程沿用现有请求。
- 成功：按钮内部仍是原来的圆形转圈，不换成圆与五边形。
- 失败：按钮恢复现有失败表现。按钮内部转圈样式不改。

### 路径 14 · 课程加载页松鼠旁边的圆形转圈

- 进入：课程章节页点开始后的课程加载页。
- 前置：处于课程加载页。
- 请求：沿用现有课程加载，不因这次改 loading 新增请求。
- 成功：松鼠旁边仍是原来的圆形转圈。
- 失败：沿用现有课程加载失败表现。圆形转圈不改。

### 路径 15 · 课程追问会话等待回复

- 进入：分步课程讲解或追问会话里提问。
- 前置：在课程追问会话，不在 AI 聊天页。
- 请求：会发课程追问请求。
- 成功：等待期间仍显示现有占位讲解文案，不新增 AI 聊天页的圆形 loading，也不改成公共圆与五边形 loading。
- 失败：仍显示现有「暂时没法回答，请稍后再试。」。

### 路径 16 · 记忆模式开始后的题卡生成过程

- 进入：学习方式里选记忆模式并保存，进入题卡生成。
- 前置：已经离开标题识别等待。
- 请求：沿用现有题卡生成和轮询。
- 成功：生成过程卡仍显示现有进度文案。这次不把过程卡改成等待回复 loading。
- 失败：仍用现有生成失败和重试卡。重试按钮内部转圈不改。

## Code Map

以后会改：
- 新建 Android 公共组件，放在 `apps/android/app/src/main/java/cn/com/qlutch/app/ui/`，建议名 `PublicMorphLoading`。从 `CourseUi.kt` 的私有 `OutlineLoadingDot`、`pentagonRadius` 和动效常量抽出。外层 16 设计像素，使用调用方传入的 scale。
- 新建 iOS 公共组件，放在 `apps/ios/Qlutch/UI/`，建议名 `PublicMorphLoading`。从 `CourseView.swift` 的私有 `OutlineLoadingDot` 抽出。iOS 工程使用文件系统同步分组，新文件放进 `Qlutch/UI` 即可。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` -- 标题下方改为调用公共组件。删除页内重复绘制。生成失败时的空白占位不改。`CourseLoadingScreen` 的圆形转圈不改。
- `apps/ios/Qlutch/Chat/Course/CourseView.swift` -- 同样改为调用公共组件。`loadingScreen` 的圆形转圈不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` -- 头像下方圆形 loading 换成公共组件，并且只在学习方式尚未出现、仍在等标题识别时显示。学习方式出现后，头像下方不再因为 `recognizing`、`composerThinking` 或气泡 thinking 显示 loading。气泡 thinking 占位换成公共组件。学习方式出现且标题尚未写入、识别未失败时，在主按钮下方显示公共组件。标题写入后显示现有摘要。识别失败时不显示按钮下方 loading。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatLogic.kt` -- 让学习方式在开始识别时就能显示，并且在标题未返回、阶段仍是 ThinkingFirst 时可以选。`afterFirstThought` 写入标题时，不要把用户已经打开的 SaveSheet 或之后的阶段改回 Landing。失败仍走现有 `onFailed`。
- `apps/ios/Qlutch/Chat/AiChatView.swift` 和 `apps/ios/Qlutch/Chat/AiChatLogic.swift` -- 与 Android 对应修改。
- `apps/android/app/src/test/java/cn/com/qlutch/app/chat/AiChatLogicTest.kt` -- 补学习方式提前出现、标题返回不打断已打开保存面板、失败仍保留重试卡的单元测试。

以后不改：
- `PublicSpinner.kt` 和 `PublicSpinner.swift` -- 圆形转圈留给按钮内部和课程加载页。
- 标题识别和回复接口。
- 课程追问会话的占位文案。
- 讲解与练习页验收工作树。
- 公共组件文档本步不改。实现并真正新增公共组件时，再更新架构目录里的两份文档。

与另一处进行中的工作：讲解与练习页验收正在改 `CourseUi.kt` 和 `CourseView.swift`。本切片以后实现时也会改这两个文件里的 `OutlineLoadingDot` 调用。现在只写计划，不碰那个工作树。以后改代码时以当时的 main 为准，避免覆盖那一处已经合入的讲解页改动。

## Tasks & Acceptance

**Execution:**
- [ ] 新建 Android 和 iOS 公共圆与五边形 loading -- 从课程内容页标题下方的现有绘制抽出，动效和 16 设计像素不变 -- 做成公共组件
- [ ] `CourseUi.kt` 和 `CourseView.swift` -- 标题下方改为调用公共组件 -- 课程内容页继续用同一个组件
- [ ] `AiChatLogic.kt` 和 `AiChatLogic.swift` -- 学习方式在标题识别完成前出现并可选择；标题返回不打断用户已经进入的保存面板 -- 对齐 15:54 确认
- [ ] `AiChatActivity.kt` 和 `AiChatView.swift` -- 按等待位置放置公共 loading：学习方式出现前在头像下方，出现后在主按钮下方，输入框发送后在回复位置；同一次等待不在头像下方再放一个 -- 替换圆形等待 loading
- [ ] `AiChatLogicTest.kt` -- 覆盖提前展示学习方式和失败仍保留重试卡 -- 防止标题返回把阶段改乱

**Acceptance Criteria:**
- AC1: WHEN 用户发图进入 AI 聊天页且学习方式尚未出现，the system shall 在头像下方显示课程内容页那套圆与五边形 loading，而不是圆形转圈。
- AC2: WHEN 学习方式已经出现且标题尚未返回，the system shall 在主按钮下方显示同一个 loading，头像下方不再放这个 loading，并且不显示摘要。学习方式可以选。
- AC3: WHEN 标题识别成功返回，the system shall 移除主按钮下方的 loading，并显示「看起来你分享了关于 {材料名} 的幻灯片！」。
- AC4: WHEN 标题识别失败，the system shall 移除按钮下方的 loading，不显示摘要，并继续使用现有「识别失败，请重试」和现有重试卡。
- AC5: WHEN 用户从输入框发送文字并等待回复，the system shall 只在即将显示的回复位置显示这个 loading，头像下方不再额外放一个。回复返回后移除 loading 并显示回复。失败时移除 loading，并沿用现有失败文案。
- AC6: WHEN 用户之后再次等待 AI 回复，the system shall 再次只在即将显示的最新内容上方显示这个 loading，返回后移除。
- AC7: WHEN 课程内容页处于大纲生成中，the system shall 继续在标题下方显示同一套公共 loading，动效和尺寸不改。
- AC8: WHEN 保存、重试或开始课程按钮显示内部转圈，或课程加载页显示松鼠旁的转圈，the system shall 保持原来的圆形转圈。

## Implementation Notes

## Open Questions

目前没有需要产品再定的开放问题。

「学习方式尚未出现」按对稿清单保留。学习方式改为不等标题识别完成就出现。不人为延迟学习方式来制造这一段。若进入后学习方式在第一帧就出现，头像下方 loading 只存在于学习方式尚未出现的时刻。

课程追问会话等待时现在不是圆形 loading，变更条范围写的是 AI 聊天页，所以本计划不改追问会话。

## Plan Change Log

## Review Triage Log

- 2026-12-25 16:16 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `db7a314279ed525478913928aadb62a0c25b7bd1`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `27b73b06a3891ffb13269ee545cab41714e22a56` 的父提交是 `64557ccea4884c69273d6561dc8a5db4ea95408d`，只含计划文件，md5 `f806fc892cc6ebd78f4d666300a37ce3`。代码提交的父提交是计划提交。路线 `full`。
- 改动：课程标题下方的圆与五边形 loading 抽成 `PublicMorphLoading`，课程页继续调用，周期 1.5 秒、摆动 65°、五边形阶段 0.76、外层 16、颜色 Ink。标题识别开始就钉住学习方式。学习方式出现前若仍在等标题，头像下方用这个组件。学习方式出现后，标题未回且材料名为空时，主按钮下方显示它；标题回来后换成摘要。失败阶段不显示。输入框等待时回复位置用这个组件，头像下方不再包含输入框思考。标题返回时，只有思考或落地阶段回到落地，已打开的保存面板或更后阶段不改回去。
- 未改：按钮内部转圈，课程加载页松鼠旁的圆形转圈。
- 核对：对照变更条 v0.1.0 和已通过的计划。学习方式一开始就出现时，头像下方 loading 可以不出现，这是计划里已接受的首帧情况。全栈回报 Android 编译、`AiChatLogicTest` 和 iOS 模拟器目标编译通过。
- 必改：无。
- 建议：本分支基于 `64557cce`。origin/main 已是讲解与练习页验收的 `1016155d`。合入时 `CourseUi.kt` 和 `CourseView.swift` 会冲突，必须保留已合入的讲解页和练习页改动，只叠上 loading 公共组件替换。讲解与练习页的内测部署和打包完成前，先不合这条。


## Design Notes

- 学习方式是客户端界面，不是标题识别的另一段返回。提前展示的做法是：开始识别时就钉住学习方式块，并且在阶段仍是 ThinkingFirst、标题尚未失败时允许选择。不要等 `afterFirstThought` 才插入学习方式。
- `afterFirstThought` 现在会把阶段设为 Landing。提前选择后，用户可能已经打开保存面板。标题返回时只写入材料名，让摘要出现，不要把 SaveSheet 改回 Landing。
- 头像下方现在的圆形 loading 同时被识别中、输入框等待和气泡 thinking 打开。改完后，头像下方只表示“学习方式尚未出现时的标题等待”。输入框等待只画在回复占位气泡上。
- 摘要行现在只在 `packName` 非空时显示。标题未返回时 `packName` 为空，所以按钮下方可以放 loading，而不会同时露出摘要。
- 公共组件从课程页现有绘制抽出，课程页和聊天页都调用它。不要在聊天页另画一套相似动效。
- 聊天页现有圆形等待是固定 22 和 20，没有按内容宽缩放。换成公共组件后，外层按 16 设计像素，并用聊天页已有的内容宽 scale 换算一次。

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests cn.com.qlutch.app.chat.AiChatLogicTest` -- expected: 编译通过，聊天逻辑单元测试通过
- iOS 使用现有工程编译检查 -- expected: 编译通过

**Manual checks (if no CLI):**
- 代码检查：课程标题下方和 AI 聊天页等待位置调用同一个公共组件。头像下方 loading 不再由 `composerThinking` 或气泡 thinking 打开。学习方式不再只在 `afterFirstThought` 之后出现。按钮内部 `LoadingSpinner` 和课程加载页松鼠旁 `LoadingSpinner` 相对基线无改动。
- 界面由辉在交付后手动测试。本步不安排界面自测，不合 main，不部署，不打包，不装真机。
