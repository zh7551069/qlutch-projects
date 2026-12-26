---
title: '连胜日历遮挡、聊天页页头、会话记录恢复与回复展示'
type: bugfix
ticket: ''
created: '2026-12-26'
status: review
baseline_revision: '7a503f017805f84a5ca89bb9399fc4c2262945d9'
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
status 保持 draft。review 留空，评审结论由产品经理核对后填写，全栈不自己填。
依据：变更条 v0.1.0，辉 2026-12-26 17:36 Asia/Shanghai 下达。
变更条：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 连胜日历遮挡、聊天页页头、会话记录恢复与回复展示（v0.1.0 · 2026-12-26）.md（md5 ee651c9239ed105d302eb384ebffb679）。
基线：origin/main 7a503f017805f84a5ca89bb9399fc4c2262945d9。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/streak-chat-session-restore-plan，分支 cursor/streak-chat-session-restore-plan。
路线：BMAD 完整路线。功能、入口和前置条件都有变化，不走一次性路线。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 首页火焰图标打开的连胜打卡日历画在底部 Tab 和右下角圆钮之前，这两处会盖住弹框。AI 聊天页页头没有知识包详情那种从上到下的渐变，主标题显示会话标题，默认是左侧的「Qlutch AI」，不是居中的「聊天」。从会话记录打开时，照片路径没有随会话保存，打开入口也不带照片；地图节点只在生成过程中加载，恢复到地图就绪时地图是空的；学习方式在生成完成后不可点，开始按钮也不再显示。用户发送后，等待用的是没有头像标识的 loading，AI 回复和「生成失败，请重试」上方也没有小松鼠头像和「Qlutch AI」。Android 聊天页没有按键盘高度抬起输入框。

**Approach:** 把连胜日历改到壳层里底部 Tab 和圆钮之后绘制，不改 PublicSheet 内部样式。聊天页头复用知识包详情的纵向渐变做法，起始色用聊天页自己的底色 #F6F8FF 渐到透明，不把整页底色改成详情页的 #F9FAFC。主标题固定为居中的「聊天」。会话在开始生成时把照片复制到该会话自己的本地文件。生成完成后再打开时，按离开前的完成态恢复照片、「我们来学习」、知识地图、「查看知识包」和之后的对话，不把已被地图替换的「正在生成题卡」思考卡再画出来；离开时仍在生成中，才恢复那张思考卡。地图就绪时重新加载知识地图。恢复后的学习方式可以切换，开始按钮保留，并按该模式是否已经生成过显示「开始记忆」「开始课程」或「重新生成」。重新生成先出只有「生成新版」和「确认覆盖」的确认。点遮罩或系统返回视为取消，不生成。分步课程生成新版时，用户看到另有一门名称带版本后缀的课程，旧课程保留且不改名；可以另建知识包，但不得调用会覆盖同一 courseId 的 regenerate。AI 等待和 AI 回复都复用第一轮的小松鼠头像加「Qlutch AI」，等待继续用已有 PublicMorphLoading。Android 和 iOS 的输入框都必须随键盘上移，保持在键盘上方。

**Success signal:** 日历弹框完整在底部 Tab 和圆钮之上，关闭后这两处仍在。聊天页头是聊天页自己的底色 #F6F8FF 渐到透明，标题「聊天」居中，对话里的「Qlutch AI」不变。生成完成后再从会话记录打开，按离开前的完成态看到照片、「我们来学习」、知识地图、「查看知识包」以及之后的对话，不再画出已被地图替换的「正在生成题卡」思考卡；离开时仍在生成中，才恢复那张思考卡。学习方式可切换。重新生成先确认。发送后先 loading 再出回复，AI 内容上方有头像和「Qlutch AI」。键盘弹出时，Android 和 iOS 的输入框都不被挡住。

## Boundaries & Constraints

**Always:**
- 首页点顶部火焰图标打开的连胜打卡日历，完整显示在首页底部 Tab 和首页右下角圆形按钮之上。弹框打开期间，这两处不得画在弹框上面。关闭后，这两处恢复原来的显示。
- 不改公共半弹框 PublicSheet 的内部样式。层级只改壳层里日历和底部控件的绘制顺序。
- AI 聊天页顶部页头改为与知识包详情首页相同的白色渐变透明：从上到下由聊天页自己的底色 #F6F8FF 渐变到透明。做法与知识包详情相同。不把聊天页整页底色改成知识包详情的 #F9FAFC。不再是一整块看起来不透明的灰底。
- 页头主标题改为「聊天」，在页头水平居中。左侧返回、右侧更多保留。
- 对话里小松鼠旁边的「Qlutch AI」不改成「聊天」。会话列表标题规则不变。
- 从首页左侧菜单的会话记录，或首页「最近聊天」，打开上次会话时，恢复这条会话已经出现过的内容。不得只剩「查看知识包」。
- 生成完成后再打开会话，按离开前的完成态恢复：照片、「我们来学习」、知识地图、「查看知识包」和之后的对话。不要把已经替换掉的「正在生成题卡」思考卡再画出来。离开时仍在生成中，才恢复那张思考卡。课程卡片若当时有，也还在。
- 打开已有会话不新建另一条会话。
- 从会话记录进入后，学习方式可以再次点击切换。「开始记忆」「开始课程」不消失。
- 当前选中记忆模式，且这条会话还没有生成过题卡：按钮仍为「开始记忆」。已经生成过题卡：改为「重新生成」。
- 当前选中分步课程，且这条会话还没有生成过课程：按钮仍为「开始课程」。已经生成过课程：改为「重新生成」。
- 点「重新生成」先出二次确认，不直接开始生成。弹框只有「生成新版」和「确认覆盖」。点这两个选择之前不开始生成。不新增第三个按钮。点遮罩或系统返回视为取消，不生成。
- 点「确认覆盖」：替换原来的知识包或分步课程。
- 点「生成新版」：原来的知识包或分步课程保留，旧课程不改名。分步课程生成新版时，用户看到另有一门名称带版本后缀的课程。第一次新版名称用「{名称}_V1」。同一名称再次生成新版时，按已有最大序号加 1，依次为「_V2」「_V3」。若必须另建知识包才能得到另一门课程，可以另建。不得调用会覆盖同一 courseId 的 regenerate。
- 「笔记」仍提示暂未开放，不因这次恢复而开始生成笔记。
- 用户发送消息后，先在即将出现回复的位置显示课程内容页那套 loading 公共组件 PublicMorphLoading。回复返回后移除 loading，再显示 AI 返回的内容。返回「生成失败，请重试」时也先经过这次 loading。
- 只要是 AI 生成的消息，消息上方左侧都有第一轮对话里的小松鼠头像和「Qlutch AI」，包括「生成失败，请重试」。用户自己发送的消息不加这个标识。
- 系统键盘弹出时，Android 和 iOS 的输入框都必须保持在键盘上方，不被键盘遮挡。
- Android 与 iOS 同一套行为。范围不含鸿蒙。

**Never:**
- 不另出设计稿。不改公共组件内部样式，不另做一套 UI。
- 不改会话列表标题、排序和删除规则。
- 不改「查看知识包」的跳转目标。
- 不把对话里的「Qlutch AI」改成「聊天」。
- 计划核对通过前不提交、不改业务代码、不合 main、不部署、不打包。
- 不做界面自测，不点名测试专家。不装真机，不部署生产。
- 不把版本号或接口地址写进仓库。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| AC-1 | 打开连胜日历 | 首页点顶部火焰图标 | 日历弹框在底部 Tab 和右下角圆钮之上 | 没有缓存且拉取失败时，沿用「网络异常，请重试」，不打开弹框 |
| AC-2 | 关闭连胜日历 | 弹框已打开，点关闭或遮罩 | 弹框关闭，底部 Tab 和圆钮恢复原来的显示 | 无 |
| AC-3 | 聊天页头 | 进入 AI 聊天页 | 页头为聊天页自己的底色 #F6F8FF 到透明的纵向渐变，做法与知识包详情相同，整页底色仍是 #F6F8FF。主标题「聊天」水平居中，返回和更多仍在 | 无 |
| AC-4 | 恢复记忆会话 | 照片导入后开始记忆并生成成功，再从会话记录打开 | 按离开前的完成态看到照片、「我们来学习」、知识地图和「查看知识包」，以及之后的对话。不把已经替换掉的「正在生成题卡」思考卡再画出来。离开时仍在生成中，才恢复那张思考卡 | 照片文件已不在时，其余已保存记录仍恢复 |
| AC-5 | 恢复课程会话 | 点「开始课程」生成后，再从会话记录打开 | 课程卡片和之后与 AI 的对话仍在 | 无 |
| AC-6 | 恢复后切换学习方式 | 从会话记录进入已生成过的会话 | 学习方式可点，「开始记忆」或「开始课程」或「重新生成」仍在 | 笔记仍提示暂未开放 |
| AC-7 | 按钮文案 | 按当前模式，以及该模式是否已经生成过 | 未生成过题卡且选记忆：开始记忆。已生成过题卡且选记忆：重新生成。未生成过课程且选分步课程：开始课程。已生成过课程且选分步课程：重新生成 | 无 |
| AC-8 | 重新生成确认 | 点「重新生成」 | 先出确认，选项为「生成新版」「确认覆盖」。未选择前不生成。不新增第三个按钮 | 点遮罩或系统返回视为取消，不生成 |
| AC-9 | 确认覆盖 | 确认框点「确认覆盖」 | 替换原来的知识包或分步课程 | 生成失败沿用「生成失败，请重试」，原内容不被这次失败清掉 |
| AC-10 | 生成新版 | 确认框点「生成新版」 | 旧的知识包或分步课程保留，旧课程不改名。用户看到另有一门名称带版本后缀的课程，第一次为「{名称}_V1」，再次新版递增为「_V2」「_V3」。可以另建知识包，但不得调用会覆盖同一 courseId 的 regenerate | 失败时旧的仍保留 |
| AC-11 | 发送后的等待和标识 | 在输入框发送消息 | 先出现 PublicMorphLoading，再显示 AI 返回内容。AI 回复上方左侧有小松鼠头像和「Qlutch AI」 | 失败文案「生成失败，请重试」同样先 loading，并带上头像和「Qlutch AI」 |
| AC-12 | 键盘 | 点输入框弹出系统键盘 | Android 和 iOS 的输入框都必须在键盘上方，不被遮挡 | 无 |

</frozen-after-approval>

## Code Map

基线 7a503f017805f84a5ca89bb9399fc4c2262945d9。

### 连胜日历层级

- apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt 第 165 行 streakCalendarOpen。第 339 行首页火焰回调把它设为 true。第 398–447 行在壳层 Box 里画 StreakCalendarSheet。第 511–512 行之后才画 TabFooter。第 516–521 行再画首页右下角 HomeV1FloatingButton。后画的在上面，所以底部 Tab 和圆钮盖住日历。
- 同文件第 449 行之后还有学习方式、选择知识包等弹层。日历若只挪到 Tab 和圆钮之后，仍要保证它在这些后画内容之上，或给日历更高的绘制顺序。关闭只把 streakCalendarOpen 设回 false，Tab 和圆钮本来就还在，关闭后会重新露出来。
- apps/ios/Qlutch/ContentView.swift 第 178 行 streakCalendarOpen。第 199 行火焰回调打开。第 295–341 行画 StreakCalendarSheet。第 410–412 行之后画 tabFooter。第 415–426 行再画右下角圆钮。同样是后画的盖住日历。
- apps/android/app/src/main/java/cn/com/qlutch/app/ui/StreakCalendarSheet.kt 第 43–55 行，以及 apps/ios/Qlutch/UI/StreakCalendarSheet.swift 第 4–18 行，都包在 PublicSheet 里。PublicSheet 是同一层里的遮罩和底部半弹，不是独立窗口。不改 PublicSheet 内部。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt 第 682 行，apps/ios/Qlutch/Home/HomeV1Screen.swift 第 423 行：顶部火焰打开日历。入口不改。

### 聊天页头

- apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt 第 117 行 PageBg 为 0xFFF6F8FF。第 575 行整页铺这个底色。第 583–634 行顶栏是一行：返回、weight 为 1 的 state.title、更多。这一行没有渐变背景。标题默认在第 221 行是「Qlutch AI」，左对齐在返回按钮右侧。
- apps/ios/Qlutch/Chat/AiChatView.swift 第 50 行 pageBg 同样是浅灰蓝。第 63 行铺底。第 292–311 行 topBar：返回、state.title、Spacer、更多。标题左对齐，没有渐变。
- 知识包详情：apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt 第 137 行 pageBg 为 0xFFF9FAFC，第 425–429 行页头叠在内容上，背景是 pageBg 到透明的纵向渐变。apps/ios/Qlutch/Home/PackPage.swift 第 407 行 pageColor 同色，第 442–447 行同样的纵向渐变。
- 对话标识不要改：Android AiChatAvatarHeader 第 1333–1342 行，小松鼠 ai_chat_avatar 加「Qlutch AI」。iOS avatarHeader 第 344–355 行相同。

### 会话恢复

- 打开入口：Android MainActivity.kt 第 354–361 行，从首页最近聊天或侧边栏打开时只传 sessionId，不传照片。HomeV1Screen.kt 第 468、482、569 行进入这个回调。侧边栏标题是「最近对话」，首页区块是「最近聊天」。
- iOS ContentView.swift 第 61–66 行打开会话时把 aiChatPhotos 设为空，只带 sessionId。第 68–72 行把空照片和 initialSessionId 交给 AiChatView。
- Android 照片显示用页面参数 photoPaths，第 644 行。iOS 用 photoURLs，第 103 行。快照只存 photoCount，不存路径。见 LocalChatSessions.kt 第 202、278 行，LocalChatSessions.swift 第 205、264 行。
- 照片落在可被下次导入覆盖的位置。Android ImportSheet.kt 第 204 行写 cacheDir 的 ai-chat-shot-序号.jpg。注册流程 FlowActivity.kt 第 1933 行写 ai-chat-flow-序号.jpg。iOS ImportSheet.swift 第 944 行写临时目录。会话创建时要把当时的照片复制到该会话自己的目录，恢复时读这份副本。
- Android 恢复：AiChatActivity.kt 第 246–273 行 decodeState。有快照则恢复 state。没有快照但有标题时，落到 Landing 并钉住学习方式。第 276–296 行在恢复完成后才写回快照，避免打开时用空状态覆盖。
- iOS 恢复：AiChatView.swift 第 177–206 行同样 decodeState。
- 地图：Android mapNodes 初始为空，第 227 行。只有生成轮询在地图就绪时加载，第 451–452 行要求 phase 为 GeneratingCards 且 jobId 非空，第 563 行才 loadMapNodes。恢复到 MapReady 时不会再加载，地图为空。第 939–962 行 MapReady 仍画「我们来学习」、知识地图和「查看知识包」。地图空时，看起来就像只剩「查看知识包」。
- iOS 第 262 行 pollIfNeeded，第 914–915 行同样只在 generatingCards 时轮询。第 578–587 行 MapReady 画地图和「查看知识包」。
- 学习方式：AiChatLogic.kt 第 450–455 行。landingPinned 在生成后仍为 true，所以模式卡还在。landingInteractive 只在 Landing，或钉住且 ThinkingFirst 时为 true。MapReady 时模式卡 enabled 为 false。Android 第 726、751 行，开始按钮只在 interactive 时显示，所以生成后按钮消失。iOS landingBlock 第 441–445 行相同。
- 按钮文案：AiChatLogic.primaryLabel 第 136–140 行只返回「开始记忆」「生成笔记」「开始课程」，没有「重新生成」。
- 课程卡片：withCourseCard，AiChatLogic.kt 第 106–109 行。恢复时若 stored.hasCourseCard，Android 第 258–259 行、iOS 第 190–191 行会补上课程卡片。气泡和时间线在快照里，LocalChatSessions.kt 第 204–217 行。
- 生成中的题卡卡片：Generation 行在 GeneratingCards 时画「正在生成题卡」思考卡，Android 第 837–937 行，iOS 第 503–576 行。到 MapReady 后同一行改画地图，不再画这张思考卡。

### 重新生成

- 当前没有「重新生成」「生成新版」「确认覆盖」。
- 记忆保存：Android saveAndImport 第 1646–1695 行。已有 packId 时复用该包，再 createImport。新包走 createPack。改名可用 setPackTitle。
- 课程：CourseRemote.ensure 按知识包创建或取得课程。CourseRemote.regenerate 对已有 courseId 重新生成，路径是已有课程的 regenerate。课程页内部已有重新生成调用，不在这次聊天页按钮上。分步课程点「生成新版」时，用户看到另有一门名称带版本后缀的课程，旧课程保留且不改名。若必须另建知识包才能得到另一门课程，可以另建。不得调用会覆盖同一 courseId 的 regenerate。
- 删除确认是现有对话框，Android 第 1197–1232 行，有「取消」和「删除」。这次确认框不要照搬成第三个按钮；变更条要求只有「生成新版」和「确认覆盖」。可以沿用这个对话框的外观，但按钮只放这两个。

### 发送、loading、键盘

- Android 发送：第 1043–1068 行。先追加用户气泡和 thinking 气泡，请求 aiChatReply，再用回复或 FAIL_GENERATE 替换 thinking。第 995–1011 行 thinking 只画 PublicMorphLoading，完成的气泡只画文字，没有头像。
- iOS bubbleView 第 424–437 行相同。发送在 sendDraft。
- PublicMorphLoading：apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicMorphLoading.kt，apps/ios/Qlutch/UI/PublicMorphLoading.swift。课程页也用它：CourseUi.kt 第 271 行，CourseView.swift 第 181 行。继续用这个公共组件，不改它的内部样式。
- Android 聊天输入行第 1018–1076 行没有 imePadding。AiChatActivity 在 AndroidManifest.xml 第 67 行没有单独的 windowSoftInputMode。targetSdk 为 37，边到边时窗口不因键盘缩小。因此键盘会盖住输入框。
- iOS composer 第 650–661 行在页面底部 VStack 里。AiChatView 没有对键盘 ignoresSafeArea。键盘弹出时，iOS 输入框必须在键盘上方。按键盘高度给输入区留底，使输入框不被键盘遮挡。不改别的页面。

## 用户路径

每条都写进入、前置、请求、成功、失败。

### 路径 1 · 首页火焰打开连胜日历

- 进入：首页顶部火焰图标。Android 在 MainActivity 壳层打开 StreakCalendarSheet。iOS 在 ContentView 壳层打开同一个半弹框。
- 前置：已登录，当前在首页。底部 Tab 和右下角圆钮此时显示。
- 请求：会读本地连胜缓存，并请求连胜数据。不改这个请求。
- 成功：日历半弹框完整在底部 Tab 和右下角圆钮之上。弹框内容仍是库存、关闭、天数、连胜、月份格子和底部两个按钮。
- 失败：没有缓存且请求失败时，提示「网络异常，请重试」，不打开弹框。底部 Tab 和圆钮保持原样。
- 空态：不适用。

### 路径 2 · 关闭连胜日历

- 进入：路径 1 打开的弹框，点内容里的关闭，或点遮罩。
- 前置：弹框正在显示，并盖住底部 Tab 和圆钮。
- 请求：关闭本身不发请求。
- 成功：弹框关闭。底部 Tab 和右下角圆钮恢复原来的显示。
- 失败：不适用。
- 平台：Android 与 iOS 都按绘制顺序处理，不改 PublicSheet 内部。

### 路径 3 · 进入 AI 聊天页看页头

- 进入：首页照片导入，或注册流程拍照，进入 AI 聊天页。从会话记录打开也是同一页头。
- 前置：已登录。
- 请求：新导入会做现有标题识别。看页头本身不另发请求。
- 成功：页头背景是从上到下由聊天页自己的底色 #F6F8FF 渐变到透明，做法与知识包详情首页相同。聊天页整页底色仍是 #F6F8FF，不改成详情页的 #F9FAFC。主标题是「聊天」，水平居中。左侧返回、右侧更多仍在。对话里小松鼠旁仍是「Qlutch AI」。
- 失败：识别失败不改变页头标题「聊天」。
- 平台：Android 改 AiChatActivity 顶栏。iOS 改 AiChatView.topBar。两边页头现在都没有渐变，标题都是左对齐的 state.title。

### 路径 4 · 照片导入后开始记忆，再从会话记录打开

- 进入：照片导入 AI 聊天页，点「开始记忆」，保存并生成成功。离开后，从首页左侧菜单会话记录，或首页「最近聊天」，点这条会话。
- 前置：这条会话已经因点开始按钮而存在。生成已到地图就绪。打开时不新建会话。
- 请求：打开时读本地会话。恢复到地图就绪且有 packId 时，按现有方式加载该知识包的地图节点。不为打开会话新建会话。
- 成功：生成完成后再打开，按离开前的完成态恢复：照片、「我们来学习」、知识地图、「查看知识包」，以及之后与 AI 的对话，按原顺序还在。不要把已经替换掉的「正在生成题卡」思考卡再画出来。离开时仍在生成中，才恢复那张思考卡。
- 失败：本地没有这条会话时，不新建一条。地图加载失败时，已保存的文字记录仍在，不把整段记录清掉。
- 平台：Android 打开时 intent 只有 sessionId。iOS 打开时照片数组被清空。两边都要从会话自己保存的照片副本恢复。

### 路径 5 · 开始课程后从会话记录打开

- 进入：AI 聊天页选「分步课程」，点「开始课程」，生成后离开，再从会话记录打开。
- 前置：这条会话已有课程卡片，或已有课程记录。
- 请求：读本地会话。不新建会话。
- 成功：课程卡片仍在。之后与 AI 的对话仍在。照片若当时有，也还在。
- 失败：课程内容再次打开失败时，沿用课程页现有失败表现。聊天记录不因此清空。

### 路径 6 · 从会话记录进入后切换学习方式

- 进入：路径 4 或路径 5 打开的已有会话，点「记忆模式」「分步课程」或「笔记」。
- 前置：当前若已生成完成，现在模式卡不可点，开始按钮不显示。改完后应可点。
- 请求：只切换本地模式，不因切换模式发请求，也不新建会话。
- 成功：选中的学习方式改变。对应按钮仍在。笔记提示「暂未开放」。
- 失败：不适用。

### 路径 7 · 按钮文案

- 进入：已打开的会话，看当前模式对应的主按钮。
- 前置：看这条会话是否已经生成过题卡，以及是否已经生成过课程。
- 请求：只看按钮不发请求。
- 成功：记忆模式且未生成过题卡，文案「开始记忆」。记忆模式且已生成过题卡，文案「重新生成」。分步课程且未生成过课程，文案「开始课程」。分步课程且已生成过课程，文案「重新生成」。
- 失败：不适用。
- 说明：一边生成过、另一边没生成过时，按当前选中的模式分别判断。

### 路径 8 · 点重新生成后确认

- 进入：按钮已是「重新生成」时点它。
- 前置：当前模式对应的内容已经生成过。
- 请求：点「重新生成」本身不开始生成，也不发请求。
- 成功：出现确认弹框，只有「生成新版」和「确认覆盖」。
- 失败：不适用。
- 关闭：没有第三个按钮。点遮罩或系统返回视为取消，不生成。

### 路径 9 · 确认覆盖

- 进入：确认弹框点「确认覆盖」。
- 前置：当前是记忆模式则覆盖原知识包；当前是分步课程则覆盖原分步课程。
- 请求：会发重新生成请求。记忆模式沿用已有知识包再生成。课程覆盖沿用已有课程的重新生成。
- 成功：原来的知识包或分步课程被替换。仍在这条会话里看到新的结果。
- 失败：提示「生成失败，请重试」。失败不把原来的内容先删掉。

### 路径 10 · 生成新版

- 进入：确认弹框点「生成新版」。
- 前置：已有知识包或分步课程。
- 请求：会新建一份，不覆盖旧的。记忆模式新建带版本后缀名称的知识包。分步课程生成新版时，得到另有一门名称带版本后缀的课程；若必须另建知识包才能得到另一门课程，可以另建。不得调用会覆盖同一 courseId 的 regenerate。
- 成功：旧的知识包或分步课程保留，旧课程不改名。用户看到另有一门名称带版本后缀的课程。第一次新版名称是「{名称}_V1」。同一名称已有 _V1 时，下一次是「_V2」，再下一次是「_V3」。
- 失败：提示「生成失败，请重试」。旧的保留，旧课程不改名。

### 路径 11 · 发送消息后的等待和 AI 标识

- 进入：AI 聊天页输入框输入文字，点「发送」。新会话和从记录恢复的会话都一样。
- 前置：输入不为空，当前没有正在等待的回复。
- 请求：会请求 AI 回复。
- 成功：先在回复位置出现 PublicMorphLoading。返回后去掉 loading，显示 AI 内容。AI 回复上方左侧有小松鼠头像和「Qlutch AI」。用户自己的消息不加这个标识。
- 失败：返回失败时显示「生成失败，请重试」。这句也先经过 loading，上方左侧同样有小松鼠头像和「Qlutch AI」。
- 平台：Android 与 iOS 的气泡现在都没有这组标识。

### 路径 12 · 键盘弹出

- 进入：AI 聊天页点输入框。
- 前置：系统键盘弹出。
- 请求：不发请求。
- 成功：Android 和 iOS 的输入框都必须保持在键盘上方，不被键盘遮挡。
- 失败：不适用。
- 平台：Android 聊天页没有按键盘高度留底，这是当前被挡住的原因，改完后输入框必须在键盘上方。iOS 输入区在底部。键盘弹出时，iOS 输入框也必须在键盘上方，按键盘高度抬起输入区。

### 路径 13 · 注册流程进入的聊天页

- 进入：注册流程拍照后进入同一个 AI 聊天页。
- 前置：fromFlow 为真。
- 请求：与对应路径相同。
- 成功：页头、发送等待、AI 标识和键盘与首页进入的聊天页相同。之后若这条导入已经形成会话，从会话记录打开时按路径 4 恢复。
- 失败：与对应路径相同。

## Tasks & Acceptance

**Execution:**
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt -- 让连胜日历画在 TabFooter 和首页右下角圆钮之后。不改 PublicSheet。 -- 日历不被底部 Tab 和圆钮遮挡。
- [ ] apps/ios/Qlutch/ContentView.swift -- 同样把 StreakCalendarSheet 放到 tabFooter 和右下角圆钮之后。 -- iOS 层级一致。
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt -- 页头加上与 PackPage 相同的纵向渐变。主标题固定「聊天」并水平居中。恢复会话时读回照片副本，地图就绪时加载地图节点。恢复后允许切换学习方式并保留主按钮。按是否生成过显示「重新生成」。重新生成先确认。AI 等待和 AI 回复加上小松鼠头像和「Qlutch AI」。输入区避开键盘。 -- 覆盖页头、恢复、重新生成、回复展示和键盘。
- [ ] apps/ios/Qlutch/Chat/AiChatView.swift -- 与 Android 同一套页头、恢复、按钮、确认、AI 标识和键盘处理。 -- 两端行为一致。
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/chat/LocalChatSessions.kt 与 apps/ios/Qlutch/Chat/LocalChatSessions.swift -- 会话保存照片副本的位置，恢复时能找回。不改列表标题规则。 -- 照片不依赖会被覆盖的导入缓存路径。
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatLogic.kt 与对应 iOS 逻辑 -- 恢复后的可切换判断，以及「重新生成」文案。笔记仍暂未开放。 -- 按钮规则集中，避免两端不一致。
- [ ] 现有单元测试 -- 能覆盖时补：恢复后按钮文案、版本后缀递增、AI 标识只加在 AI 消息上。不跑界面自测。 -- 防止文案和后缀回退。

**Acceptance Criteria:**
- AC-1: WHEN 首页点火焰图标打开连胜打卡日历，the sheet shall 显示在底部 Tab 和右下角圆形按钮之上。
- AC-2: WHEN 关闭该日历，the bottom tab and round button shall 恢复原来的显示。
- AC-3: WHEN 进入 AI 聊天页，the header shall 显示聊天页自己的底色 #F6F8FF 到透明的渐变，整页底色仍是 #F6F8FF，主标题「聊天」水平居中。
- AC-4: WHEN 从会话记录打开已生成完成的题卡会话，the chat shall 按离开前的完成态显示照片、「我们来学习」、知识地图和「查看知识包」，不把已经替换掉的「正在生成题卡」思考卡再画出来。离开时仍在生成中，才恢复那张思考卡。
- AC-5: WHEN 从会话记录打开已生成课程的会话，the chat shall 保留课程卡片和之后的对话。
- AC-6: WHEN 从会话记录进入，the learning modes shall 可以切换，开始按钮仍在。
- AC-7: WHEN 点「重新生成」，the app shall 先显示「生成新版」和「确认覆盖」，选择前不生成。点遮罩或系统返回视为取消，不生成。不新增第三个按钮。
- AC-8: WHEN 用户发送消息，the app shall 先显示 PublicMorphLoading，再显示 AI 内容，且 AI 内容上方左侧有小松鼠头像和「Qlutch AI」。
- AC-9: WHEN 系统键盘弹出，Android 和 iOS 的 input shall 都保持在键盘上方，不被键盘遮挡。

## Design Notes

日历遮挡是壳层绘制顺序，不是 PublicSheet 样式问题。把日历放到 Tab 和圆钮之后即可，关闭后不必再单独把 Tab 加回来。

页头渐变沿用 PackPage 的纵向渐变。起始色用聊天页自己的底色 #F6F8FF，渐到透明，做法与知识包详情相同。聊天页整页底色仍是 #F6F8FF，不改成知识包详情的 #F9FAFC。

照片必须在会话建立时复制到该会话目录。只保存原来的缓存路径不够，因为下一次导入会写同一个缓存文件名。

恢复地图时，MapReady 且 packId 非空就加载地图节点。不要为了加载地图把阶段改回 GeneratingCards，否则会重新走生成。

「生成题卡的卡片」在生成中是「正在生成题卡」思考卡，完成后同一条记录改成地图。生成完成后再打开，按离开前的完成态恢复照片、「我们来学习」、知识地图、「查看知识包」和之后的对话。不要把已经替换掉的「正在生成题卡」思考卡再画出来。只有离开时仍在生成中，才恢复那张思考卡。

生成新版的名称后缀按同一基础名称已有的最大序号加 1。基础名称去掉末尾的「_V数字」后再比较，避免把「名称_V1」再加成「名称_V1_V1」。

## 已定结论

1. 生成完成后再打开会话，按离开前的完成态恢复：照片、「我们来学习」、知识地图、「查看知识包」和之后的对话。不要把已经替换掉的「正在生成题卡」思考卡再画出来。只有离开时仍在生成中，才恢复那张思考卡。
2. 分步课程点「生成新版」时，用户看到另有一门名称带版本后缀的课程，例如「{名称}_V1」。旧课程保留且不改名。若必须另建知识包才能得到另一门课程，可以另建。不得调用会覆盖同一 courseId 的 regenerate。
3. 确认弹框点遮罩或系统返回，视为取消，不生成。不新增第三个按钮。
4. 页头渐变用聊天页自己的底色 #F6F8FF 渐到透明，做法与知识包详情相同。不把聊天页整页底色改成 #F9FAFC。
5. 键盘弹出时，Android 和 iOS 的输入框都必须在键盘上方，不被键盘遮挡。

## Implementation Notes

## Plan Change Log

## Review Triage Log

- 2026-12-26 19:01 Asia/Shanghai · 产品经理PRD：通过。必改：无。建议：升级前已有会话没有照片副本，从会话记录打开时照片不会恢复；分步课程新版的版本后缀在聊天课程卡片和新建知识包名称上，课程页标题可能仍是课程内容生成的标题。

## Verification

**Commands:**
- cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest -- expected: 编译成功，单元测试通过。
- iOS 模拟器 Debug 编译成功即可。不跑界面自测。

- 本步不跑界面自测，不点名测试专家，交付后由辉手动测试。
- 计划阶段不编译、不改代码、不提交。

## Review

- 2026-12-26 19:01 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `b07d1d14b33e5890b39a93e9438b202f29152f38`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `452f3b7fb70c89bb3d949507565bfc8f7e2287ec` 的父提交是 `7a503f017805f84a5ca89bb9399fc4c2262945d9`，只含本计划。第一笔代码 `b07d1d14b33e5890b39a93e9438b202f29152f38` 的父提交是这份计划。
- 改动：Android 与 iOS 把连胜日历画在底部 Tab 和右下角圆钮之后，不改 PublicSheet。聊天页头用 #F6F8FF 渐到透明，主标题居中为「聊天」。会话在开始时把照片复制到该会话目录，恢复时读回；地图就绪时重新加载地图节点。恢复后学习方式可切换，按钮按是否生成过显示「重新生成」。重新生成先确认「生成新版」和「确认覆盖」，点遮罩或返回取消。课程新版另建知识包再 ensure，不覆盖同一 courseId。AI 消息带小松鼠和「Qlutch AI」，等待用 PublicMorphLoading。Android 输入区 imePadding，iOS 按键盘高度抬起输入区。
- 核对：Android 单元测试结果 363 个，失败 0，最新结果时间 2026-12-26 18:49。全栈回报 Android 编译通过，iOS 模拟器 Debug 编译成功。未做界面自测。
- 必改：无。
- 建议：这次改动之前创建的会话没有照片副本，从会话记录打开时照片不会恢复；改动之后新建的会话可以恢复。分步课程生成新版后，版本后缀显示在聊天里的课程卡片和新建知识包名称上，打开课程页时标题可能仍是课程内容生成的标题。

