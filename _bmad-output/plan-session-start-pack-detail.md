---
title: '会话改在开始记忆或开始课程时新建，并修查看知识包被首页盖住'
type: bugfix
ticket: ''
created: '2026-12-26'
status: review
baseline_revision: 'd7aaebeada252d9a0ac45c8e8b109ca9fb831c3b'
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
依据：变更条 v0.1.0，辉 2026-12-26 16:45 Asia/Shanghai 下达。
变更条：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 会话改在开始记忆或开始课程时新建，并修查看知识包被首页盖住（v0.1.0 · 2026-12-26）.md（md5 45dedb19b7da31ee508323e63d596bf8）。
基线：origin/main d7aaebeada252d9a0ac45c8e8b109ca9fb831c3b。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/session-start-pack-detail-plan，分支 cursor/session-start-pack-detail-plan。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 现在点「记忆模式」或「分步课程」模式卡就会新建本地会话，而点「开始记忆」或「开始课程」本身不新建。Android 从 AI 聊天页点「查看知识包」会打开该知识包详情，但首页随后画在详情上面，底部 Tab 也不显示。

**Approach:** 把新建会话挪到点「开始记忆」或「开始课程」的当下，模式卡只切换模式。同一次导入仍只保留一条会话。Android 在深链知识包详情显示期间不再把首页或其他 Tab 画在它上面。iOS 详情画在首页内容之后，没有这层盖住，不改 iOS 导航。

**Success signal:** 只点模式卡或笔记不增加会话；点「开始记忆」或「开始课程」时两处列表各看到同一次导入的一条会话，生成失败也保留。Android「查看知识包」看到该知识包详情，离开后底部 Tab 恢复。

## Boundaries & Constraints

**Always:**
- 只有点「开始记忆」或「开始课程」才新建会话。点下去就新建，不等保存、题卡生成或课程生成成功。
- 记忆模式默认已选中。不点模式卡，直接点「开始记忆」，也新建会话。
- 点「记忆模式」或「分步课程」模式卡只切换模式，不新建会话。
- 「笔记」模式卡和「生成笔记」都不新建会话。
- 同一次拍照导入只建一条会话。已经点过其中一个开始按钮后，再点另一个或再点同一个，都不另建。再次拍照导入并再点开始按钮，才新建下一条。
- 从侧边栏「最近对话」或首页「最近聊天」打开上次记录，不新建会话。
- 列表标题、没有名字时显示「对话」、最近活动排序、删除后的移除，仍按既有会话规则，不因改时机而改。
- Android 与 iOS 使用同一套会话时机。
- Android「查看知识包」仍打开这次的知识包。详情在最上面。详情显示期间底部 Tab 仍隐藏。离开详情后回到首页，底部 Tab 恢复显示。

**Never:**
- 不改公共组件内部样式，不另做一套 UI。
- 不改会话列表标题、排序和删除规则。
- 不改「查看知识包」的跳转目标。
- iOS 没有被首页盖住，不改 iOS 导航。
- 不改服务端接口。会话仍是本地记录，不为新建会话单独发请求。
- 计划核对通过前不提交、不改业务代码、不合 main、不部署、不打包。
- 不做界面自测，不点名测试专家。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| AC-1 | 只点模式卡 | 拍照导入后的 AI 聊天页，只点「记忆模式」或「分步课程」 | 只切换选中模式。侧边栏「最近对话」和首页「最近聊天」不新增会话 | 无 |
| AC-2 | 默认记忆模式点开始记忆 | 记忆模式默认选中，未点模式卡，点「开始记忆」 | 点下去就新增一条会话，两处列表都能看到。随后出现保存面板 | 保存或生成失败时，这条会话仍保留 |
| AC-3 | 分步课程点开始课程 | 已选中「分步课程」，点「开始课程」 | 点下去就新增一条会话，不等课程打开或生成成功 | 准备失败提示「生成失败，请重试」，会话仍保留 |
| AC-4 | 笔记 | 只选「笔记」，或再点「生成笔记」 | 提示「暂未开放」。不新增会话 | 无 |
| AC-5 | 同一次导入点两个开始按钮 | 同一次导入里先后点「开始记忆」和「开始课程」，或重复点同一个开始按钮 | 仍只有一条会话 | 无 |
| AC-6 | 打开上次记录 | 从侧边栏「最近对话」或首页「最近聊天」点开已有会话 | 打开上次聊天记录，不另建一条 | 无 |
| AC-7 | Android 查看知识包 | AI 聊天页地图就绪后点「查看知识包」 | 看到该知识包详情，不被首页盖住。详情期间底部 Tab 隐藏 | 详情加载失败沿用「暂时无法打开这个知识包」或「找不到对应内容」 |
| AC-8 | 离开 Android 详情 | 从 AC-7 的详情离开 | 回到首页，底部 Tab 重新显示 | 无 |

</frozen-after-approval>

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt 第 720–748 行 -- 「记忆模式」模式卡现在切换到 Memory，若 importSessionKey 为空则写成 imp_ 加时间，并调用 LocalChatSessions.ensureForImport，mode 为 memory。要改成只切换模式，不调用 ensureForImport。
- 同文件第 750–758 行 -- 「笔记」模式卡只切换到 Notes，并提示「暂未开放」。不建会话。不改。
- 同文件第 760–786 行 -- 「分步课程」模式卡现在切换模式并 ensureForImport，mode 为 course。要改成只切换模式，不新建会话。
- 同文件第 787–835 行 -- 主按钮文案来自 AiChatLogic.primaryLabel：记忆模式是「开始记忆」，笔记是「生成笔记」，分步课程是「开始课程」。笔记分支只提示「暂未开放」。分步课程分支在已有 packId 和 firstMaterialId 时直接 showCourse；否则准备知识包并上传，成功才打开课程，失败提示「生成失败，请重试」。记忆分支调用 onStartMemory，进入保存面板。这三支现在都不新建会话。要在「开始记忆」和「开始课程」点击当下新建或复用本次导入的会话，不要放到准备成功之后。笔记分支不建。
- 同文件第 150 行、第 969–970 行 -- 「查看知识包」调用 onOpenPack(state.packId)。按钮出现在 phase == MapReady。
- 同文件第 148–153 行 -- onOpenPack 发出 qlutch://pack/{packId}，然后 finish 聊天页。跳转目标不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/chat/LocalChatSessions.kt 第 72–105 行 -- ensureForImport 按 importKey 查找。已有则更新 mode、标题、packId 和 lastActivityAt，不新增。没有则新建，标题空时为「对话」。mode 不是 memory 或 course 时返回 null。同一次导入去重可以继续用它。不改标题和排序规则。
- apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt 第 241–272 行 -- 从列表打开时带 initialSessionId，恢复 chatSessionId 和 stored.importKey，不在打开时新建。第 276 行起只有 chatSessionId 非空才保存快照。
- apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatLogic.kt 第 52 行 -- 默认 mode 是 Memory。第 136–139 行是三个主按钮文案。第 196–198 行 onStartMemory 只在记忆模式把阶段改成 SaveSheet。第 447–448 行 notesOrStepToast 只对笔记为真。
- apps/ios/Qlutch/Chat/AiChatView.swift 第 612–646 行 -- modeButton 在点「记忆模式」或「分步课程」时生成 importSessionKey 并 ensureForImport。笔记不建会话，并提示暂未开放。要改成模式卡不建会话。
- 同文件第 445–493 行 -- 主按钮与 Android 相同：笔记提示暂未开放；开始课程打开或先准备课程；否则 onStartMemory。现在不在这里建会话。要把新建挪到「开始记忆」和「开始课程」点击当下。
- apps/ios/Qlutch/Chat/LocalChatSessions.swift 第 99 行 -- ensureForImport 与 Android 同样按 importKey 去重。
- apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt 第 51–56 行 -- MainActivity 为 singleTop，qlutch://pack 由它接收。onCreate 第 122 行和 onNewIntent 第 140 行调用 PackLink.offer。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPageLogic.kt 第 204–216 行 -- PackLink.offer 从 qlutch://pack 解析 packId。
- apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt 第 251–258 行 -- linked 非空时先画 PackPage，离开时 PackLink.clear。
- 同文件第 298–323 行与第 323 行之后 -- 后面另有一段：openedPack 非空时画 PackPage，否则按 selected 画首页或其他 Tab。linked 详情这条不设置 openedPack，所以 selected 仍为 0 时首页会画在前面那层 PackPage 上面。底部 Tab 在第 508 行因 linked 非空而隐藏，所以看起来像到了首页且没有底部 Tab。要改的是 linked 详情显示期间，不要再画首页或其他 Tab。不要改 PackPage 内部样式。
- 同文件第 508–516 行 -- 底部 Tab 和首页圆钮在 linked 或 openedPack 非空时不显示。离开详情清掉 linked 后恢复。保持这个规则。
- apps/ios/Qlutch/ContentView.swift 第 75–82 行 -- 聊天页 onOpenPack 关闭聊天并打开 qlutch://pack。第 32–37 行把 packId 设为该知识包。第 230–256 行先画各 Tab 首页内容，第 258–268 行再画 packId 对应的 PackPage，所以详情在首页内容之后，不会被首页盖住。iOS 导航不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt 第 259 行、第 454 行，以及侧边栏「最近对话」第 562 行 -- 两处列表都读 LocalChatSessions.list。不改列表展示。
- 进入 AI 聊天页的拍照入口：首页 HomeV1Screen.kt 第 601 行，注册流程 FlowActivity.kt 第 757 行。从首页最近聊天打开记录：MainActivity.kt 第 353–359 行，带 sessionId。

现状与变更条的差别：变更条要求点开始按钮才新建。当前代码仍是点模式卡新建，开始按钮不新建。这正是本次要改的行为，不是口径冲突。iOS 代码与变更条一致：详情在首页之后，不改 iOS 导航。

## 用户路径

每条都写进入、前置、请求、成功、失败。

### 路径 1 · 拍照导入进入 AI 聊天页

- 进入：首页导入选择照片并确认，或注册流程拍照后，进入 AI 聊天页。Android 走 AiChatActivity，iOS 走 AiChatView。
- 前置：已登录。照片已带到聊天页。记忆模式默认选中。
- 请求：会做现有标题识别。进入页面本身不新建会话。
- 成功：看到三张模式卡和主按钮。识别出标题后显示知识包名。此时两处会话列表不因进入而新增。
- 失败：识别失败提示「识别失败，请重试」。不新建会话。
- 空态：不适用。

### 路径 2 · 只点「记忆模式」或「分步课程」模式卡

- 进入：路径 1 的 AI 聊天页，只点「记忆模式」或「分步课程」，不点开始按钮。
- 前置：落地页可交互。准备课程期间模式卡不可点，保持现状。
- 请求：不因点模式卡发会话请求。会话是本地记录。
- 成功：只切换选中的模式卡。侧边栏「最近对话」和首页「最近聊天」不新增会话。
- 失败：不适用。
- 空态：不适用。

### 路径 3 · 默认记忆模式直接点「开始记忆」

- 进入：路径 1 之后，不点模式卡，直接点「开始记忆」。
- 前置：记忆模式默认选中。本次导入还没有会话。
- 请求：点「开始记忆」时本地新建会话，不为此单独发网络请求。随后出现「保存题卡到知识包」面板。点面板「保存」后才走现有保存和生成题卡请求。
- 成功：点「开始记忆」当下，侧边栏和首页最近聊天新增一条。标题用识别标题；没有可用名字时显示「对话」。不等保存成功，也不等题卡生成成功。
- 失败：保存失败进入现有失败和重试表现。点「开始记忆」时已建的会话仍保留。
- 空态：不适用。

### 路径 4 · 选中分步课程后点「开始课程」

- 进入：AI 聊天页点「分步课程」模式卡，再点「开始课程」。
- 前置：已登录，照片在聊天页。点模式卡本身不新建会话，见路径 2。
- 请求：点「开始课程」当下本地新建会话。若还没有知识包，或材料没传完，随后才建包并上传。已有知识包且材料已上传时，直接打开课程。
- 成功：点「开始课程」当下两处列表新增一条，不等准备成功，也不等课程生成成功。
- 失败：准备失败提示「生成失败，请重试」，不打开课程。这条已建会话仍保留。
- 空态：不适用。

### 路径 5 · 只选笔记或点「生成笔记」

- 进入：AI 聊天页点「笔记」，或再点「生成笔记」。
- 前置：已登录，来自拍照导入。
- 请求：不生成笔记，也不新建会话。
- 成功：提示「暂未开放」。两处列表不增加会话。
- 失败：不适用。
- 空态：不适用。

### 路径 6 · 同一次导入先后点两个开始按钮，或重复点同一个

- 进入：同一次拍照导入的 AI 聊天页。
- 前置：这次导入里已经点过「开始记忆」或「开始课程」，已经有一条会话。
- 请求：再次点击只复用同一 importKey 的已有会话，不新增。
- 成功：仍只有一条会话。可以更新这条的模式和最近活动时间，但不另建。
- 失败：后一次开始若生成失败，仍不另建。
- 空态：不适用。

### 路径 7 · 再次拍照导入后再点开始按钮

- 进入：离开后再次拍照导入，进入新的 AI 聊天页，再点「开始记忆」或「开始课程」。
- 前置：上一次导入已经有会话。新的聊天页有新的导入，importSessionKey 初始为空。
- 请求：点开始按钮时为这次新导入本地新建一条。
- 成功：列表新增下一条会话。上一条仍在。
- 失败：与路径 3、路径 4 相同。已建的新会话保留。
- 空态：不适用。

### 路径 8 · 从会话列表打开上次记录

- 进入：首页「最近聊天」，或侧边栏「最近对话」，点开一条已有会话。
- 前置：这条会话已经存在。
- 请求：不新建会话。打开时恢复本地快照。
- 成功：打开上次聊天记录，列表不另增一条。
- 失败：本地没有这条记录时，不凭打开动作新建。沿用现有打不开时的表现，不新做页面。
- 空态：没有会话时，列表不出现这条。

### 路径 9 · 注册流程拍照导入

- 进入：注册流程拍照后进入同一个 AI 聊天页。
- 前置：注册路径 fromFlow 为真。
- 请求：与路径 1 相同的识别。会话仍只在点「开始记忆」或「开始课程」时本地新建。
- 成功：与路径 2 到路径 6 相同。
- 失败：与对应路径相同。
- 说明：变更条没有排除注册路径。文件、PDF 等不进入这个 AI 聊天页的导入，代码里没有这条会话新建。

### 路径 10 · Android 在 AI 聊天页点「查看知识包」

- 进入：记忆模式保存并生成后，聊天页进入地图就绪，点「查看知识包」。
- 前置：按钮在 phase 为 MapReady 时出现。state.packId 是这次的知识包。
- 请求：关闭聊天页后，MainActivity 接收 qlutch://pack/{packId}，详情页按现有方式请求这个知识包。
- 成功：看到该知识包详情，首页不画在详情上面。详情显示期间底部 Tab 隐藏。
- 失败：详情加载失败时，详情页沿用「暂时无法打开这个知识包」。找不到时沿用「找不到对应内容」。失败页也不应被首页盖住。
- 空态：不适用。

### 路径 11 · 离开 Android 知识包详情

- 进入：路径 10 的详情页，点离开或回到首页。
- 前置：详情是从「查看知识包」打开的深链详情。
- 请求：不因离开而新建会话。
- 成功：回到首页，底部 Tab 重新显示。
- 失败：不适用。
- 空态：不适用。

### 路径 12 · iOS 点「查看知识包」

- 进入：iOS AI 聊天页地图就绪后点「查看知识包」。
- 前置：与 Android 相同，打开这次的知识包。
- 请求：关闭聊天后打开 qlutch://pack，详情按现有方式加载。
- 成功：PackPage 画在首页 Tab 内容之后，详情在最上面。这次不改 iOS 导航。
- 失败：沿用 iOS 详情现有失败表现。
- 空态：不适用。

## Tasks & Acceptance

**Execution:**
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt -- 模式卡只切换模式，去掉模式卡上的 ensureForImport。在「开始记忆」和「开始课程」点击当下，若本次导入还没有 importSessionKey 则生成，再 ensureForImport。已有 chatSessionId 或同一 importKey 时复用，不另建。笔记不建。 -- 把新建时机改到开始按钮，并保证同一次导入只有一条。
- [ ] apps/ios/Qlutch/Chat/AiChatView.swift -- 与 Android 同一套：模式卡不建会话；「开始记忆」和「开始课程」点击当下新建或复用；笔记不建。 -- 两端会话规则一致。
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt -- linked 知识包详情显示期间，不再绘制后面的首页或其他 Tab。离开后 PackLink.clear 的现有恢复不变。 -- 详情不被首页盖住，离开后底部 Tab 恢复。
- [ ] apps/android/app/src/test 与现有 iOS 检查 -- 能用单元测试覆盖时，补会话时机：模式卡不新增，开始按钮新增，同一 importKey 仍一条，笔记不新增。不跑界面自测。 -- 防止模式卡再次建会话。

**Acceptance Criteria:**
- AC-1: WHEN 拍照导入后只点「记忆模式」或「分步课程」模式卡，the app shall 不在侧边栏「最近对话」和首页「最近聊天」新增会话。
- AC-2: WHEN 记忆模式默认选中且用户点「开始记忆」，the app shall 在点击当下新增一条会话，两处列表都能看到。
- AC-3: WHEN 已选中分步课程且用户点「开始课程」，the app shall 在点击当下新增一条会话。
- AC-4: WHEN 用户只选「笔记」或点「生成笔记」，the app shall 不新增会话。
- AC-5: WHEN 同一次导入里点过开始按钮后再点另一个或同一个开始按钮，the app shall 仍只保留一条会话。
- AC-6: WHEN 从会话列表打开已有会话，the app shall 打开上次记录且不另建。
- AC-7: WHEN Android 在 AI 聊天页点「查看知识包」，the app shall 显示该知识包详情，且首页不盖在详情上。
- AC-8: WHEN 用户离开该 Android 详情，the home bottom tab shall 重新显示。

## Design Notes

会话继续用现有 LocalChatSessions.ensureForImport 和 importSessionKey 去重，不另存一套会话。开始按钮在生成 importKey 时，若当前已经从列表恢复出 chatSessionId，就不要再造一条。

Android 盖住的原因是 linked 详情和后面的 Tab 内容是两段独立的 if。linked 非空且 openedPack 为空时，后面会画首页。修的是这段绘制条件，不改深链目标，也不改 PackPage。

## Implementation Notes

## Plan Change Log

## Review Triage Log

- 2026-12-26 17:04 Asia/Shanghai · 产品经理PRD：通过。必改：无。建议：无。

## Verification

**Commands:**
- cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest -- expected: 编译成功，单元测试通过。
- iOS 模拟器 Debug 编译成功即可。不跑界面自测。

- 本步不跑界面自测，不点名测试专家，交付后由辉手动测试。
- 计划阶段不编译、不改代码、不提交。

## Review

- 2026-12-26 17:04 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `255809255338058d1925d917796f7b1cff111b3b`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `b1aa74277bbdfafa7a261086bd65e36da69c0c42` 的父提交是 `d7aaebeada252d9a0ac45c8e8b109ca9fb831c3b`，只含本计划。第一笔代码 `255809255338058d1925d917796f7b1cff111b3b` 的父提交是这份计划。
- 改动：Android 与 iOS 的「记忆模式」「分步课程」模式卡不再新建会话。点「开始记忆」或「开始课程」当下调用 rememberSessionOnStart，新建或按 importKey 复用。笔记分支不建会话。从列表恢复且已有会话、没有 importKey 时不另建。Android MainActivity 在 linked 非空时不再绘制后面的首页或其他 Tab。iOS 导航未改。
- 核对：Android 编译成功。单元测试重新跑过，359 个，失败 0，结果时间 2026-12-26 17:02:45。iOS 模拟器 Debug 编译成功。未做界面自测。
- 必改：无。
- 建议：无。
