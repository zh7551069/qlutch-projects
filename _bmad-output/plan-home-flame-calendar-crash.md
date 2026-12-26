---
title: '首页火焰图标打开连胜日历闪退'
type: bugfix
ticket: ''
created: '2026-12-26'
status: draft
baseline_revision: 'b50c05fe75509f4ad78f4218db0db34dbed0297b'
route: full
route_source: pinned
risk: low
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context: []
---

<!--
本计划只做规划。产品经理核对通过之前不改代码，也不提交本文件。核对通过后先把计划单独提交，再开始改代码。计划和第一笔代码不能在同一次提交。
status 保持 draft。review 留空，评审结论由产品经理核对后填写，全栈不自己填。
依据：产品经理派工。辉 2026-12-26 16:03 Asia/Shanghai 同意修首页顶部火焰图标闪退，走 BMAD 完整路线。
缺陷记录：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/缺陷 · 首页火焰图标打开连胜日历闪退（2026-12-26）.md（md5 995f887965ef4b1058cdacd3e6449ee0）。
基线：origin/main b50c05fe75509f4ad78f4218db0db34dbed0297b。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/home-flame-calendar-crash-plan，分支 cursor/home-flame-calendar-crash-plan。
范围只做 Android 和 iOS，不做鸿蒙。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 安卓 0.1.106 (206) 在 2026-12-26 16:00:45 Asia/Shanghai 于首页点击顶部火焰图标后闪退，异常为 java.lang.IllegalStateException: Vertically scrollable component was measured with an infinity maximum height constraints，应用帧在 PublicSheet.kt 第 366 行 sheetTravel。同样异常在 13:57 的 0.1.105 (205) 也出现过。

**Approach:** 去掉 Android 连胜日历内容里多出来的那层竖向滚动，继续用 PublicSheet 内容区自己的滚动。不改 PublicSheet 的内部样式和测量。iOS 连胜日历没有再套 ScrollView，不改 iOS。

**Success signal:** 首页点击顶部火焰图标不闪退，打开连胜打卡日历半弹框；内容过高时内容区仍可上下滚动，底部两个按钮留在半弹框底部。

## Boundaries & Constraints

**Always:**
- 去掉连胜日历内容里多出来的竖向滚动，继续用 PublicSheet 自己的内容滚动。
- 连胜日历的文案、按钮、日历格子、关闭按钮和入口保持不变。
- 底部「分享连胜」和主按钮继续放在 PublicSheet 的 footer 里，不跟着内容滚走。

**Never:**
- 不改 PublicSheet 公共组件的内部样式和测量，包括内容区的 verticalScroll、footer 预留和 sheetTravel。
- 不为了对齐去改 iOS。
- 不改其他 PublicSheet 调用方，包括 PracticeFlow.kt 里 Quiz Settings 半弹框内容同样多套的一层竖向滚动；那一处不在本缺陷范围，只记录，不顺手修。
- 不改服务端、接口和连胜数据请求。
- 不做鸿蒙。不动主工作树里未提交的启动图标和 figma-files/刷题卡/Gizmo-激励规则调研.md。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| AC-1 | 首页点顶部火焰 | 已登录，在首页，有连胜缓存或请求成功 | 不闪退，打开连胜打卡日历半弹框 | 不应再抛无限最大高度异常 |
| AC-2 | 内容高于可用高度 | 日历半弹框已打开，内容高于内容区 | 内容区仍可上下滚动，由 PublicSheet 内容区滚动 | 无 |
| AC-3 | 底部按钮 | 日历半弹框已打开，内容滚动 | 「分享连胜」和主按钮仍在半弹框底部 | 无 |
| AC-4 | 关闭 | 点内容里的关闭圆钮，或点遮罩 | 半弹框关闭，与现在一致 | 无 |
| AC-5 | 其他半弹框 | 打开其他使用 PublicSheet 的半弹框 | 打开方式和外观不变 | 无 |

</frozen-after-approval>

## 现状（origin/main b50c05fe）

### 入口

- apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt 第 679–684 行：TopBand 右侧火焰芯片（连胜大于 0 用 Streak，否则用 StreakZero），点击走 onOpenStreakCalendar。
- apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt 第 337 行把 onOpenStreakCalendar 设为 streakCalendarOpen = true。第 395–409 行：先读按账号的本地缓存，有缓存先显示；再请求 StreakRemote.get；请求成功写入缓存并更新；请求失败且没有缓存时提示「网络异常，请重试」并关闭，不显示半弹框。第 411–421 行在有快照时显示 StreakCalendarSheet。

### 嵌套滚动（已核对）

- apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicSheet.kt 第 282–295 行：内容区 Column 已加 verticalScroll(rememberScrollState())。第 296–298 行 footer 在内容滚动区之外，所以底部按钮不跟着内容滚。有 footer 且没有 minHeight 时，第 242 行和第 288 行用 weight(1f, fill = false) 把内容区限制在 header 和 footer 之间剩下的高度。
- apps/android/app/src/main/java/cn/com/qlutch/app/ui/StreakCalendarSheet.kt 第 57 行用 PublicSheet，并传 footer（「分享连胜」和第 75–87 行的主按钮，文案按下一档连胜变化）。第 94–96 行内容 Column 的 Modifier 是 fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = d(8f))。第 23、26 行是 rememberScrollState 和 verticalScroll 的 import。
- git blame 显示第 95 行来自 7a3e147（2026-12-26 12:24 Asia/Shanghai，连胜日历初版），之后没有改过。
- 结论：缺陷记录里的嵌套说法成立。外层 PublicSheet 内容区的竖向滚动用无限最大高度测量子节点，内层连胜日历的竖向滚动因此抛出异常。

### iOS

- apps/ios/Qlutch/UI/StreakCalendarSheet.swift 第 18–32 行用 PublicSheet 并传 footer，第 33–60 行内容是 VStack，没有 ScrollView。文件里没有任何 Scroll 字样。
- apps/ios/Qlutch/UI/PublicSheet.swift 第 262–271 行内容区自己有 ScrollView，footer 在其后。
- 结论：iOS 没有同样嵌套，本次不改 iOS。

### 其他调用方

- apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt 第 2197–2206 行 Quiz Settings 的 PublicSheet 内容 Column 也加了 verticalScroll。这是同类嵌套，但不在本缺陷范围，本次不改。

## 用户路径

每条都写进入、前置、请求、成功、失败、空态。

### 路径 1 · 首页点顶部火焰，打开连胜打卡日历

- 进入：已登录进入首页，点顶部右侧的火焰芯片（旁边是金币和 Live）。
- 前置：已登录。不要求有知识包。连胜为 0 时火焰芯片仍可点。
- 请求：会。打开时先读本地缓存，再请求连胜数据；成功后写入缓存。
- 成功：现在 Android 会闪退。修复后不闪退，打开连胜打卡日历半弹框：上方冻结和修复库存、关闭圆钮、「N 天」「连胜」、可见时的升级提醒卡、月份和日历格子，底部「分享连胜」和主按钮。
- 失败：见路径 6。
- 空态：不适用。

### 路径 2 · 日历内容高于可用高度

- 进入：路径 1 打开的半弹框，例如升级提醒卡可见、月份有多行时，或屏幕较矮。
- 前置：半弹框已打开。
- 请求：不会另发请求。
- 成功：在内容区上下滑动，内容随之滚动，由 PublicSheet 自己的内容滚动承担。
- 失败：不适用。
- 空态：不适用。

### 路径 3 · 日历内容不高于可用高度

- 进入：路径 1 打开的半弹框，内容没有超出内容区。
- 前置：半弹框已打开。
- 请求：不会另发请求。
- 成功：半弹框按内容高度显示，不闪退，外观与原来一致。
- 失败：不适用。
- 空态：不适用。

### 路径 4 · 底部两个按钮

- 进入：路径 1 打开的半弹框。
- 前置：半弹框已打开。
- 请求：不会。
- 成功：「分享连胜」和主按钮（「去拿…连胜」）留在半弹框底部，内容滚动时不跟着滚走。点「分享连胜」仍是现在的空动作；点主按钮仍关闭半弹框并打开开始学习，与现在一致。
- 失败：不适用。
- 空态：不适用。

### 路径 5 · 关闭按钮和遮罩关闭

- 进入：路径 1 打开的半弹框。
- 前置：半弹框已打开。
- 请求：不会。
- 成功：点内容右上角关闭圆钮，半弹框关闭；点遮罩，半弹框关闭。都与现在一致。
- 失败：不适用。
- 空态：不适用。

### 路径 6 · 连胜数据请求失败

- 进入：路径 1 点火焰。
- 前置：没有本地缓存，且请求失败。
- 请求：会，失败。
- 成功：不适用。
- 失败：提示「网络异常，请重试」，不显示半弹框，与现在一致。有缓存时继续显示缓存，与现在一致。
- 空态：不适用。

### 路径 7 · 日历里点漏掉的一天

- 进入：路径 1 打开的半弹框，点可修复的漏掉日期。
- 前置：半弹框已打开。
- 请求：会，按现在的修复逻辑。
- 成功：沿用现在的修复结果和提示，不改。
- 失败：沿用现在的提示，不改。
- 空态：不适用。

### 路径 8 · iOS 首页点顶部火焰

- 进入：iOS 首页点顶部火焰。
- 前置：已登录。
- 请求：会，与 Android 同样先缓存再请求。
- 成功：打开连胜打卡日历半弹框。iOS 内容没有再套 ScrollView，本次不改 iOS，表现不变。
- 失败：与现在一致。
- 空态：不适用。

### 路径 9 · 其他 PublicSheet 半弹框

- 进入：打开选择知识包、导入、AI 聊天保存题卡等其他使用 PublicSheet 的半弹框。
- 前置：各自原有前置。
- 请求：各自原有请求。
- 成功：打开方式和外观不变，因为不改 PublicSheet，也不改其他调用方。
- 失败：不变。
- 空态：不变。

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/ui/StreakCalendarSheet.kt 第 94–96 行 -- 唯一要改的地方。去掉内容 Column 上的 .verticalScroll(rememberScrollState())，保留 Modifier.fillMaxWidth() 和 .padding(bottom = d(8f))，以及 Column 的 spacedBy。第 23、26 行的 rememberScrollState、verticalScroll import 去掉后若不再使用就删掉。
- apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicSheet.kt 第 282–298 行 -- 复用它的内容滚动和 footer 布局。不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt 第 395–421 行 -- 打开、请求、失败提示。不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt 第 679–684 行 -- 火焰入口。不改。
- apps/ios/Qlutch/UI/StreakCalendarSheet.swift -- 没有嵌套 ScrollView。不改。
- apps/android/app/src/test/java/cn/com/qlutch/app/ui/PublicSheetTest.kt、StreakCalendarLayoutTest.kt -- 现有单元测试，改后应继续通过。可在 StreakCalendarLayoutTest.kt 加一条源码检查：StreakCalendarSheet.kt 不含 verticalScroll。

## Tasks & Acceptance

**Execution:**
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/ui/StreakCalendarSheet.kt` -- 去掉第 95 行内容 Column 上多出来的 verticalScroll(rememberScrollState())，保留其余 Modifier 和内容；清理不再使用的 import -- 消除嵌套竖向滚动导致的无限最大高度测量崩溃，滚动交给 PublicSheet 内容区。
- [ ] `apps/android/app/src/test/java/cn/com/qlutch/app/ui/StreakCalendarLayoutTest.kt` -- 可选：加源码检查，确认 StreakCalendarSheet.kt 不再含 verticalScroll，且仍把两个底部按钮放在 footer -- 防止嵌套滚动被重新加回。

**Acceptance Criteria:**
- AC-1: WHEN 在首页点击顶部火焰图标，the Android app shall 不闪退，并打开连胜打卡日历半弹框。
- AC-2: WHEN 半弹框内容高于可用高度，the content area shall 仍可上下滚动。
- AC-3: WHILE 内容滚动，the bottom 「分享连胜」 and 主按钮 shall 仍在半弹框底部。
- AC-4: WHEN 点关闭按钮或点遮罩，the half sheet shall 按原来的方式关闭，日历展示不变。
- AC-5: WHEN 打开其他使用 PublicSheet 的半弹框，they shall 保持原来的打开方式和外观。

## Design Notes

只删内层滚动修饰符，不换成别的滚动或固定高度。PublicSheet 内容区在有 footer 时已被限制高度并可滚动，所以去掉内层后内容过高仍能滚动，底部按钮仍在 footer。

## Implementation Notes

## Plan Change Log

## Review Triage Log

评审栏留空，由产品经理核对后填写。

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest` -- expected: 编译成功，单元测试全部通过。
- iOS 本次不改代码，不要求重新编译；如需确认，模拟器 Debug 编译成功即可。

- 本步不跑界面自测，不点名测试专家，交付后由辉手动测试。
- 计划阶段不编译、不改代码。

## Review

- 2026-12-26 16:16 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `4d52e843d8bcabca62610392ff889044ca1f586d`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `dccfbc8e7b9c5e9a6440d902d032947d8e568c4e` 的父提交是 `b50c05fe75509f4ad78f4218db0db34dbed0297b`，只含本计划。第一笔代码 `4d52e843d8bcabca62610392ff889044ca1f586d` 的父提交是这份计划。
- 改动：只改 Android `StreakCalendarSheet.kt`。去掉内容 Column 上多出来的 `verticalScroll`，保留原来的宽度和底部间距，并删掉不再使用的 import。未改 PublicSheet、iOS，也未改 PracticeFlow 里 Quiz Settings 的同类嵌套。
- 核对：Android 编译成功。单元测试重新跑过，357 个，失败 0。未做界面自测。
- 必改：无。
- 建议：无。
