---
title: '答题页与课程练习奖励卡：小鸡与小蓝鲸'
type: bugfix
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: '5e1a6728a3b2318dfaeacaf76c7a0b40da4edd3c'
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
依据：产品经理派工 ask-zf7byc。辉 2026-12-25 19:28 Asia/Shanghai 说「修」。产品经理 ask-uuburo 已写入 4 条决定。
规格：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/提示词 · 答题页刷题奖励（草稿 · 2026-12-24 · 待辉确认）.md，md5 d5c5d98f59106c37fa94c997637fd7e2。
基线：origin/main 5e1a6728a3b2318dfaeacaf76c7a0b40da4edd3c。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/reward-card-chick-whale-plan，分支 cursor/reward-card-chick-whale-plan。
范围只做 Android 和 iOS 的答题页与分步课程练习页奖励卡，不做鸿蒙。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 最近测试在答题页和课程练习页几乎只看到 3 连命中奖励卡。普通答对没有出现小鸡或小蓝鲸。奖励卡只应在答对时出现；答错和点「答案」不出卡。同一题只出一张，顺序是今日蛋，然后连命中，然后小鸡或小蓝鲸。

**Approach:** Android 和 iOS 都改。答对且没有今日蛋、也没有连命中档时，出小鸡或小蓝鲸。连续打卡不足 2 天用小鸡，正文「+1 天」；2 天及以上用小蓝鲸，正文「+N 天」。黄心不单独出卡，只叠在这一刻实际出现的奖励卡上。课程练习不要把打卡当成黄心掉落，并按真实连续打卡天数区分小鸡和小蓝鲸。

**Success signal:** 普通答对能看到小鸡或小蓝鲸。连命中档仍出连命中卡。今日蛋优先。答错和点「答案」仍不出卡。黄心只叠在当时出现的那张卡上。课程页按真实连续打卡天数区分小鸡和小蓝鲸。

## Boundaries & Constraints

**Always:**
- 只改 Android 和 iOS，不做鸿蒙。
- 奖励卡只在答对时出现。答错、点「答案」（课程练习按钮文案是「显示答案」）不出奖励卡。
- 同一题只出一张。顺序：今日蛋，然后连命中，然后小鸡或小蓝鲸。
- 连命中档保持 3、5、10、15、20、25、30、35。
- 其余答对出小鸡或小蓝鲸。连续打卡不足 2 天用小鸡，正文「+1 天」。2 天及以上用小蓝鲸，正文「+N 天」。
- 黄心不单独出卡，叠在这一刻实际出现的奖励卡上。没掉黄心时，小鸡和小蓝鲸不加页头。
- 课程页用真实连续打卡天数区分小鸡和小蓝鲸，不把 check_in 当成黄心掉落。
- 不改公共奖励卡已有的插画、页头样式和抛洒素材，只改出卡条件和传入的信号。
- 决定 1：课程没有 accessToken、packId 或 courseId，走本地答对、不发结算请求时，不出奖励卡。不要用小鸡顶替未知的连续打卡天数。本地对错反馈可以保留。
- 决定 2：课程结算失败时不出奖励卡，沿用现有失败提示。不要因为本地已经停在答对奖励屏就出小鸡或小蓝鲸。
- 决定 3：答题页和课程练习的每次答对回包，服务端都返回当前 streak_day_count，包括普通答对。客户端在回包缺少该字段时，不要把已经拿到的天数覆盖成 null。展示仍按不足 2 天小鸡、正文「+1 天」；满 2 天及以上小蓝鲸，正文「+N 天」。不要只靠客户端记住上一次天数，因为本轮第一次普通答对可能从未拿到过天数。
- 决定 4：课程点选后会先本地进入答对奖励屏，奖励等结算返回。结算成功前不要出小鸡或小蓝鲸，也不要在结算返回前把答对奖励屏提前关掉，否则结算回来后出不了卡。结算成功后再按回包决定今日蛋、连命中，或小鸡/小蓝鲸。

**Never:**
- 不做辉 2026-12-24 09:29 暂缓的一条：当天第一次作答不论对错都出小鸡。
- 不放开「未孵化的蛋挡住新蛋」。
- 不做开蛋。
- 不做鸿蒙。
- 不安排界面自测、截图或 APP测试专家。
- 本步不改产品代码，不提交，不合 main，不部署，不打包，不装机。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| R1 | 普通答对 | 答对，没有今日蛋，连对不是 3/5/10/15/20/25/30/35 | 出小鸡或小蓝鲸 | 请求失败见路径 |
| R2 | 连命中 | 答对，连对达到上述档位，没有今日蛋 | 仍出对应连命中卡 | 无 |
| R3 | 今日蛋优先 | 答对且这一题出现今日蛋 | 出今日蛋卡，即使同时是连命中档 | 无 |
| R4 | 答错或看答案 | 答错，或点「答案」/「显示答案」 | 不出奖励卡 | 无 |
| R5 | 黄心 | 答对且掉黄心 | 黄心叠在实际出现的那张卡上 | 没掉黄心时小鸡和小蓝鲸无页头 |
| R6 | 课程打卡天数 | 课程普通答对，结算成功 | 按回包里的真实 streak_day_count 区分小鸡和小蓝鲸；check_in 不当成黄心掉落 | 结算失败不出奖励卡 |
| R7 | 课程本地答对且不结算 | 没有 accessToken、packId 或 courseId | 不出奖励卡。本地对错反馈可以保留。不用小鸡顶替未知天数 | 无结算请求 |
| R8 | 课程结算失败 | 本地已进入答对奖励屏，结算失败 | 不出奖励卡，沿用现有失败提示 | 不因停在答对奖励屏而出小鸡或小蓝鲸 |
| R9 | 课程等待结算 | 点选后本地先进入答对奖励屏，结算尚未返回 | 结算成功前不出小鸡或小蓝鲸，也不提前关掉答对奖励屏 | 结算成功后再按回包出今日蛋、连命中，或小鸡/小蓝鲸 |

</frozen-after-approval>

## 现状（origin/main 5e1a6728）

产品经理假设成立，并还有课程侧把打卡当成黄心、以及连续打卡天数丢失的问题。

### 公共工厂

Android `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicRewardCard.kt` 第 456–508 行，iOS `apps/ios/Qlutch/UI/PublicRewardCard.swift` 第 60–116 行，`fromPracticeSignals` 条件相同：

- `showEgg = eggDropped`
- `showCombo = !showEgg && comboBreakpoint(combo)`，档位是 3、5、10、15、20、25、30、35
- `showCheckIn = !showEgg && !showCombo && (checkIn || yellowDropped)`
- 若 `!showEgg && !showCombo && !showCheckIn`，返回 null

因此没有今日蛋、没有连命中档、且 `checkIn` 与 `yellowDropped` 都为 false 时，普通答对不出小鸡也不出小蓝鲸。小鸡/小蓝鲸分支本身已经按 `streakDayCount >= 2` 选小蓝鲸，否则小鸡；没掉黄心时 `headerVisible = yellowDropped`，即不加页头。

Android 测试 `PublicRewardCardComboTest.twoComboNoLongerShowsCard` 在 checkIn 与 yellow 默认 false 时断言 `spec(2)` 为 null，和上述条件一致。

### 答题页

Android `apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt` 第 603–616 行，iOS `apps/ios/Qlutch/Home/PracticeFlow.swift` 第 1925–1936 行：只有 `answer.correct` 为真才调用 `fromPracticeSignals`。答错不调用。点「答案」走 reveal，Android 第 854 行注释写明不出奖励卡，也不调用工厂。

传入：`checkIn = rewards.checkIn`，`yellowDropped = rewards.yellowDropped || 黄心数量比作答前增加`，`eggDropped = rewards.eggDropped`，`streakDayCount = lastStreakDayCount`。

`lastStreakDayCount` 在每次判定回包时被覆盖：Android 第 580 行、iOS 第 1900 行，`rewards.streakDayCount ?: answer.streak_day_count`。回包没有该字段时写成 null。初始值也是 null。

服务端 `services/api/internal/knowledge/practice_answers.go` 第 608–618 行：`rewards_flags` 含 `check_in`、`yellow_dropped`、`combo_hit_3`、`egg_dropped`。顶层 `streak_day_count` 只在 `checkInJustNow || comboTierHit(session.Combo) || eggDropped` 时写入。普通答对若不是刚打卡、不是连命中档、也没有今日蛋，回包没有 `streak_day_count`。随后客户端把 `lastStreakDayCount` 覆盖成 null。即使工厂改为普通答对也出打卡卡，天数为空时 `streakIcon` 按小鸡处理，连续打卡已满 2 天也会显示小鸡。

`check_in` 只在当天答题数首次达到 2、写入今日打卡时为 true（`noteQuestionForStreak`）。所以打卡那一题可以出小鸡或小蓝鲸；之后的普通答对 `check_in` 为 false，工厂返回 null。这与「最近只看到 3 连命中卡」相符。

### 课程练习页

Android `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` 第 734–743 行，iOS `apps/ios/Qlutch/Chat/Course/CourseView.swift` 第 512–519 行：仅在 `QuizCorrectReward` 展示奖励层。

两端都把 `yellowDropped` 设成 `state.rewardShowCheckIn`，并把 `checkIn` 也设成 `state.rewardShowCheckIn`。`streakDayCount` 在 `rewardShowCheckIn` 为真时写 1，否则 null。因此课程页即使出了打卡卡，连续打卡满 2 天也仍是小鸡；并且打卡会被当成黄心掉落，给小鸡/小蓝鲸加上黄色页头。

Android `CourseRemote.kt` 第 180–181 行、iOS `CourseRemote.swift` 第 409–410 行读取 `check_in` 和 `egg_dropped`，不读取 `yellow_dropped`。

服务端 `services/api/internal/knowledge/step_course_lifecycle.go`：答对时若 `maybeDropYellowCourse` 为真，写入 `yellow_dropped: true`（第 287 行）。`check_in` 在答对或答错且当天首次达到打卡题量时为 true。响应里没有 `streak_day_count`。

本地答对会先进入 `QuizCorrectReward`，此时 `rewardCombo = 0`、`rewardShowEgg = false`、`rewardShowCheckIn = false`（Android `applyLocalAnswerFeedback`）。结算回包到达后 `applyAnswerSettlement` 才写入 combo、egg、checkIn。若工厂返回 null，两端约 600 毫秒后 `dismissReward`。

没有 accessToken、packId 或 courseId 时，课程走本地 `selectChoice`，进入 `QuizCorrectReward`，不发结算请求，奖励标记保持空。

## 用户路径

每条写：从哪里进入、当时有没有知识包或落库课程这类前置条件、会不会发请求、成功后看到什么、失败后看到什么。Android 和 iOS 相同，除非单独写出差别。

### 路径 1 · 进入答题页

- 进入：首页「开始学习」，或知识包页继续学习里的「开始学习」，进入答题页。
- 前置：已有知识包和可刷的题。
- 请求：会请求练习会话和题目。
- 成功：看到当前题。此时还没有奖励卡。
- 失败：停在进入前的页面或现有失败提示，不出奖励卡。

### 路径 2 · 答题页普通答对，出小鸡或小蓝鲸

- 进入：路径 1 的答题页，点一个会让这一题答对的选项。
- 前置：这一题答对；这一题没有出现今日蛋；当前连对不是 3、5、10、15、20、25、30、35。
- 请求：会发答题判定请求。
- 成功：出一张奖励卡。这次答对回包带当前 streak_day_count，包括普通答对。连续打卡不足 2 天是小鸡，正文「+1 天」。2 天及以上是小蓝鲸，正文「+N 天」。没掉黄心时这张卡不加页头。经验和金币若有，显示在卡的内容区。不靠客户端记住上一次天数来区分小鸡和小蓝鲸。
- 失败：判定失败时沿用现有失败提示，不出奖励卡。若回包缺少 streak_day_count，不要把已经拿到的天数覆盖成 null。

### 路径 3 · 答题页连命中档仍出连命中

- 进入：答题页答对。
- 前置：答对，没有今日蛋，连对达到 3、5、10、15、20、25、30 或 35。
- 请求：会发判定请求。
- 成功：出对应「N连命中」卡。3、5、10 用小章鱼，15 及以上用小恶魔。不改成小鸡或小蓝鲸。
- 失败：判定失败不出奖励卡。

### 路径 4 · 答题页今日蛋优先

- 进入：答题页答对，且这一题让今日蛋出现。
- 前置：答对，`egg_dropped` 为真。可以同时达到连命中档。
- 请求：会发判定请求。
- 成功：只出今日蛋卡，插画恐龙蛋，页头「今日蛋」，正文「+1 颗」。不出连命中卡，也不出小鸡或小蓝鲸。
- 失败：判定失败不出奖励卡。

### 路径 5 · 答题页答错不出卡

- 进入：答题页点错选项。
- 前置：这一题判为答错。
- 请求：会发判定请求。
- 成功：看到答错反馈，不出奖励卡，黄心也不单独出卡。
- 失败：现有失败提示，不出奖励卡。

### 路径 6 · 答题页点「答案」不出卡

- 进入：答题页点工具「答案」。
- 前置：当前题尚未按答对结算。
- 请求：会发 reveal 请求。
- 成功：显示答案，不出奖励卡。即使这一下让今日蛋进度增加，也不出今日蛋卡。
- 失败：现有失败提示，不出奖励卡。

### 路径 7 · 答题页黄心只叠在实际出现的卡上

- 进入：答题页答对，并且这一题掉了黄心。
- 前置：答对。实际出卡可能是今日蛋、连命中、小鸡或小蓝鲸。
- 请求：会发判定请求。
- 成功：黄心不单独出卡。实际出现的那张卡页头改成黄色，并播黄心抛洒，内容区同一行可有「+1 黄心」。小鸡掉黄心时黄色页头写「今日打卡」；小蓝鲸掉黄心时写「连续打卡」。没掉黄心时小鸡和小蓝鲸不加页头。
- 失败：判定失败不出奖励卡，也不单独出黄心卡。

### 路径 8 · 进入课程练习页

- 进入：聊天页选「分步课程」，点「开始课程」，经过章节和讲解，点「我明白了」进入练习题。
- 前置：已有知识包，课程已生成或已落库。
- 请求：进入课程时会请求课程内容。
- 成功：看到练习题。未作答时没有奖励卡。
- 失败：现有课程失败提示，不出奖励卡。

### 路径 9 · 课程练习普通答对，出小鸡或小蓝鲸

- 进入：路径 8 的练习题，点正确选项并结算完成。多选要选全正确项才算这一题答对。
- 前置：答对；没有今日蛋；连对不是连命中档。
- 请求：会发课程答题请求。本地会先进入答对奖励屏，奖励等结算返回。
- 成功：结算成功前不出小鸡或小蓝鲸，也不提前关掉答对奖励屏。结算成功后，按回包决定出小鸡或小蓝鲸。回包带当前 streak_day_count。连续打卡不足 2 天是小鸡，正文「+1 天」。2 天及以上是小蓝鲸，正文「+N 天」。不把 `check_in` 当成黄心掉落。没掉黄心时不加页头。
- 失败：结算失败时不出奖励卡，沿用现有顶部胶囊「答题失败」或服务端原文。不要因为本地已经停在答对奖励屏就出小鸡或小蓝鲸。

### 路径 10 · 课程练习连命中档仍出连命中

- 进入：课程练习答对。
- 前置：结算后的连对达到 3、5、10、15、20、25、30 或 35，没有今日蛋。
- 请求：会发课程答题请求。
- 成功：结算成功前不出连命中卡，也不提前关掉答对奖励屏。结算成功后出对应连命中卡。
- 失败：结算失败不出奖励卡，沿用现有失败提示。不把连命中档画成小鸡或小蓝鲸。

### 路径 11 · 课程练习今日蛋优先

- 进入：课程练习答对，且这一题出现今日蛋。
- 前置：答对，`egg_dropped` 为真。
- 请求：会发课程答题请求。
- 成功：结算成功前不出今日蛋卡，也不提前关掉答对奖励屏。结算成功后只出今日蛋卡。
- 失败：结算失败不出奖励卡，沿用现有失败提示。

### 路径 12 · 课程练习答错不出卡

- 进入：课程练习点错选项。
- 前置：这一题判错，停在答错屏。
- 请求：会发课程答题请求。
- 成功：答错反馈，不出奖励卡。
- 失败：现有失败提示，不出奖励卡。

### 路径 13 · 课程练习点「显示答案」不出卡

- 进入：课程练习点「显示答案」。
- 前置：当前题未按答对结算。
- 请求：会发 `show_answer` 请求。
- 成功：显示答案，不出奖励卡。
- 失败：现有失败提示，不出奖励卡。

### 路径 14 · 课程练习黄心只叠在实际出现的卡上

- 进入：课程练习答对，并且服务端返回 `yellow_dropped`。
- 前置：答对。
- 请求：会发课程答题请求。服务端答对且掉黄心时返回 `yellow_dropped: true`。
- 成功：结算成功后，黄心叠在实际出现的奖励卡上。结算成功前不出卡。`check_in` 为真但没有 `yellow_dropped` 时，不当成黄心掉落，不加黄色页头。
- 失败：结算失败不出奖励卡，沿用现有失败提示，也不把打卡显示成黄心。

### 路径 15 · 课程练习按真实连续打卡天数区分小鸡和小蓝鲸

- 进入：课程练习普通答对，走到小鸡或小蓝鲸。
- 前置：连续打卡天数来自账号当天的连续打卡计数，不是固定的 1。
- 请求：会发课程答题请求。实现后，每次答对回包都返回当前 `streak_day_count`，包括普通答对。当前代码的课程响应还没有这个字段。
- 成功：结算成功后，按这次回包的 streak_day_count 区分。不足 2 天小鸡「+1 天」；2 天及以上小蓝鲸「+N 天」，N 为真实天数。不把天数固定成 1，也不只靠客户端记住上一次天数。
- 失败：结算失败不出奖励卡。回包缺少 streak_day_count 时，不要把已经拿到的天数覆盖成 null。

### 路径 16 · 多选尚未选全

- 进入：答题页或课程练习的多选题，点中一个正确项但还没选全。
- 前置：这一题尚未完成。
- 请求：课程练习在未选全时不提交结算。答题页按现有多选阶段性判定。
- 成功：留在本题，不出奖励卡。
- 失败：现有失败提示，不出奖励卡。

### 路径 17 · 课程没有 accessToken、packId 或 courseId，本地答对

- 进入：课程练习页点正确选项。
- 前置：没有 accessToken、packId 或 courseId。走本地答对，不发结算请求。
- 请求：不发结算请求。
- 成功：本地对错反馈可以保留。不出奖励卡。不要用小鸡顶替未知的连续打卡天数。
- 失败：没有结算请求。仍不出奖励卡。

### 路径 18 · 课程结算失败

- 进入：课程练习页点正确选项，本地先进入答对奖励屏，随后结算请求失败。
- 前置：有 accessToken、packId 和 courseId，已发出结算请求。
- 请求：会发课程答题请求，但失败。
- 成功：结算若成功，不走本路径，按结算回包出今日蛋、连命中，或小鸡/小蓝鲸。
- 失败：不出奖励卡，沿用现有失败提示。不要因为本地已经停在答对奖励屏就出小鸡或小蓝鲸。

### 路径 19 · 课程点选后等待结算，再出卡

- 进入：课程练习页点正确选项。
- 前置：会发结算请求。点选后本地先进入答对奖励屏，奖励等结算返回。
- 请求：会发课程答题请求。
- 成功：结算成功前不出小鸡或小蓝鲸，也不要在结算返回前把答对奖励屏提前关掉。结算成功后再按回包决定今日蛋、连命中，或小鸡/小蓝鲸。
- 失败：结算失败不出奖励卡，沿用现有失败提示。

## Code Map

以后会改：

- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicRewardCard.kt` 与 `apps/ios/Qlutch/UI/PublicRewardCard.swift` -- `fromPracticeSignals` 在没有今日蛋、没有连命中档时，不要再要求 `checkIn || yellowDropped` 才出小鸡或小蓝鲸。调用方只在答对时调用，所以工厂在这种情况下应返回打卡卡。黄心仍只决定叠层和页头，不决定是否出打卡卡。
- `apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt` 与 `apps/ios/Qlutch/Home/PracticeFlow.swift` -- 普通答对继续只在 `answer.correct` 时出卡。每次答对回包都应带当前 `streak_day_count`。回包缺少该字段时，不要把已经拿到的天数覆盖成 null。不要只靠客户端记住上一次天数。
- `services/api/internal/knowledge/practice_answers.go` -- 每次答对回包都返回当前 `streak_day_count`，包括普通答对。现在只在刚打卡、连命中档或今日蛋时写这个字段。
- `services/api/internal/knowledge/step_course_lifecycle.go` -- 课程每次答对回包都返回当前 `streak_day_count`，包括普通答对。已有 `yellow_dropped`。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseRemote.kt` 与 `apps/ios/Qlutch/Chat/Course/CourseRemote.swift` -- 读取 `yellow_dropped` 和连续打卡天数。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseLogic.kt` 与 `apps/ios/Qlutch/Chat/Course/CourseLogic.swift` -- 保存黄心掉落和连续打卡天数，不要用 `rewardShowCheckIn` 代替黄心。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` 与 `apps/ios/Qlutch/Chat/Course/CourseView.swift` -- 奖励层把真实 `yellowDropped` 和真实 `streakDayCount` 传给工厂。没有 accessToken、packId 或 courseId 的本地答对不出奖励卡。结算成功前不出小鸡或小蓝鲸，也不提前关掉答对奖励屏。结算失败不出奖励卡。
- `apps/android/app/src/test/java/cn/com/qlutch/app/ui/PublicRewardCardComboTest.kt` -- 普通答对、非连命中档、无蛋、无打卡、无黄心时，应得到小鸡或小蓝鲸，而不是 null。

不改：

- 奖励卡插画和抛洒素材。
- 今日蛋挡蛋、开蛋。
- 当天第一次作答不论对错都出小鸡。
- 鸿蒙。

## Tasks & Acceptance

**Execution:**
- [ ] 两端 `PublicRewardCardFactory.fromPracticeSignals` -- 普通答对在无蛋、无连命中档时出小鸡或小蓝鲸 -- 路径 2、9
- [ ] 答题页与课程练习的答对回包 -- 服务端每次答对都返回当前 `streak_day_count`，包括普通答对。客户端缺字段时不把已有天数覆盖成 null -- 路径 2、15
- [ ] 课程答题响应、两端 CourseRemote 和奖励层 -- 读取 `yellow_dropped` 与连续打卡天数；不要把 `check_in` 传成 `yellowDropped`；不要把天数固定成 1 -- 路径 9、14、15
- [ ] 课程本地答对、结算等待和结算失败 -- 无结算请求的本地答对不出卡；结算成功前不出卡且不提前关掉答对奖励屏；结算失败不出卡 -- 路径 17、18、19
- [ ] 单元测试 -- 覆盖普通答对出打卡卡、连命中仍优先于打卡、今日蛋优先、黄心只叠层

**Acceptance Criteria:**
- AC1: WHEN 答题页或课程练习普通答对，且没有今日蛋、连对不是连命中档，the system shall 出小鸡或小蓝鲸。连续打卡不足 2 天为小鸡，正文「+1 天」；2 天及以上为小蓝鲸，正文「+N 天」。
- AC2: WHEN 答对且连对达到 3、5、10、15、20、25、30 或 35，且没有今日蛋，the system shall 仍出对应连命中卡。
- AC3: WHEN 答对且这一题出现今日蛋，the system shall 只出今日蛋卡。
- AC4: WHEN 答错，或答题页点「答案」，或课程练习点「显示答案」，the system shall 不出奖励卡。
- AC5: WHEN 答对且掉黄心，the system shall 把黄心叠在这一刻实际出现的奖励卡上。WHEN 没掉黄心，the system shall 让小鸡和小蓝鲸不加页头。
- AC6: WHEN 课程练习出小鸡或小蓝鲸，the system shall 按这次答对回包里的真实连续打卡天数区分，且不把 `check_in` 当成黄心掉落。
- AC7: WHEN 课程没有 accessToken、packId 或 courseId，走本地答对且不发结算请求，the system shall 不出奖励卡，也不用小鸡顶替未知的连续打卡天数。本地对错反馈可以保留。
- AC8: WHEN 课程结算失败，the system shall 不出奖励卡，并沿用现有失败提示。不因本地已经停在答对奖励屏而出小鸡或小蓝鲸。
- AC9: WHEN 课程点选后本地先进入答对奖励屏、结算尚未返回，the system shall 不出小鸡或小蓝鲸，也不提前关掉答对奖励屏。WHEN 结算成功，the system shall 再按回包决定今日蛋、连命中，或小鸡/小蓝鲸。
- AC10: WHEN 答题页或课程练习答对，the system shall 在这次回包返回当前 `streak_day_count`，包括普通答对。WHEN 回包缺少该字段，the system shall 不把已经拿到的天数覆盖成 null。

## Implementation Notes

无。本步只写计划，不改代码。

## Open Questions

无。产品经理 ask-uuburo 的 4 条决定已写入 Boundaries、矩阵、路径 2、9、10、11、14、15、17、18、19、Code Map、Tasks 和 Acceptance Criteria。原先 3 条开放问题分别由决定 1、决定 2、决定 3 回答。

## Verification

- 实现后运行奖励卡相关单元测试，以及 Android `compileDebugKotlin`、iOS 编译。本步不跑界面自测。

## Review Triage Log

- 2026-12-25 19:48 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `784746e978c445d96edb2f8fdffa077083540ff2`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `25d811ca16a48f97ae190b69d386deadad97021d` 的父提交是 `5e1a6728a3b2318dfaeacaf76c7a0b40da4edd3c`，只含计划文件，md5 `1396e199c439bff4115e44acc07869c5`。代码提交的父提交是计划提交。路线 `full`。
- 改动：两端奖励卡工厂在没有今日蛋、没有连命中档时，普通答对出小鸡或小蓝鲸。答题页仍只在答对时出卡。答题页和课程练习的每次答对回包返回当前 `streak_day_count`；回包缺少该字段时，不把已有天数覆盖成 null。课程两端读取 `yellow_dropped`，不再把打卡当成黄心。课程在结算成功前不出卡，也不提前关掉答对奖励屏；没有结算请求的本地答对和结算失败不出卡。点「显示答案」仍停在显示答案屏，不出奖励卡。
- 核对：`go test -count=1 ./internal/knowledge/` 通过。Android `PublicRewardCardComboTest` 7 个、`CourseLogicTest` 27 个，0 失败；`compileDebugKotlin` 通过。iOS Debug 模拟器产物时间 19:42，晚于相关源文件，产物含 `rewardAwaitingSettlement`、`rewardSettlementReady`、`rewardYellowDropped`、`rewardStreakDayCount`。未做界面自测。
- 必改：无。
- 建议：无。
