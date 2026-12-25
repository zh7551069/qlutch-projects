---
title: '练习题干间距、答题缓存与作答反馈'
type: bugfix
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: '4f713fb71d0b6174aebc72d6e72d555a3264fd45'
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
依据：产品经理派工 ask-lpag2s，以及变更条「变更条 · 练习题干间距、答题缓存与作答反馈（v0.1.0 · 2026-12-25）.md」，md5 2076647fa8a62d31879c21ab875620f4。
变更条状态是增量变更。辉 2026-12-25 16:45 Asia/Shanghai 真机验收三处：练习题干离内容区上边太近；返回讲解页再点「我明白了」会清空已做题答案；点选后约一秒才显示结果和音效。变更条没有写设计未确认。
变更条写明不改写「变更条 · 分步课程讲解与练习页验收（v0.1.0 · 2026-12-25）.md」，也不改写更早的确认稿。
基线：origin/main 4f713fb71d0b6174aebc72d6e72d555a3264fd45，AI 聊天页等待回复改用课程 loading 的普通合并。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/step-course-practice-spacing-answer-cache-plan，分支 cursor/step-course-practice-spacing-answer-cache-plan。
risk 为 medium：点选后若仍用点击时捕获的旧状态回写结算，会把用户已经离开的题卡拉回结果页，或盖掉后来的作答。恢复已做题时若再次提交，会重复计分。iOS 读到了课程里的 answer_results，但没有写入页面状态，重新打开课程后底部返回也恢复不了已保存答案。
模板建议 900–1600 tokens；按要求逐条写用户路径，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 辉 2026-12-25 16:45 真机验收看到三处和这次口径不一致。练习答题页题干贴着白色内容区上边缘。用户答过题卡后继续往下，再返回上一道题的讲解页，点「我明白了」，已做过的题卡被清空成未作答，又要重新做。每次选择答案，无论对错，都要约一秒后才显示作答结果并播放音效。

**Approach:** Android 和 iOS 都改。练习页内容区给题干加上距白色内容区上边缘 24 的上边距，按已有内容宽/390 的 scale 只换算一次，内容宽大于 430 时按 430/390 封顶。这段间距加在练习页，不改题卡公共组件内部，答题卡页面不动，左右边距保持练习页现有值。从讲解页点「我明白了」进入已做题，以及从这道已做题再进入下一道已做题，按已有 answerResults 恢复，方式和底部返回已看过的题卡一致。恢复只展示，不再次提交，不重复计分、不重复扣心、不重复发奖励。点选后立刻按本地选项的正确答案显示对错并播放对应音效。结算请求仍发，返回后只更新经验、连对、红心、奖励等结算数据。

**Success signal:** 练习题干距白色内容区上边缘为换算后的 24，左右仍是练习页现有边距，答题卡题干位置不变。答过的题返回讲解页再点「我明白了」，仍显示当时答案和结果，不用重做。点选后立刻显示对错并播放音效，不等待答题请求返回。结算失败时，已经显示的本地对错保留，并用现有失败提示说明结算没有完成。

## Boundaries & Constraints

**Always:**
- 只改 Android 和 iOS 的分步课程练习答题页及其进入已做题的恢复，不做鸿蒙。
- 上边距 24 按页面已传入的 scale 换算一次。scale 已是 min(内容宽, 430) / 390。
- 恢复来源是状态里已有的 answerResults，键为 step:{stepIndex}:q:{questionIndex}。
- 已答对的，显示答对后的结果和当时选中的选项。已答错但未答对的，显示当时选中的选项和已点错的选项。
- 点选当下用该选项本地的 correct 判定对错。结算请求仍发出。
- 课程数据里已有的作答记录也按同样方式恢复。

**Never:**
- 不改题卡公共组件 PublicQuestionCardBody 的内部样式。
- 不改答题卡页面的题干位置和答题卡对错规则。
- 不改对错规则、音效种类和奖励规则。
- 恢复已做题时不再次提交答案。
- 结算返回后不再把对错结果和音效推迟到请求返回之后，也不把已经显示的结果清回未作答。
- 本步不改代码、不提交、不合 main、不部署、不打包、不装真机。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| S1 | 进入未作答练习题 | 讲解页点「我明白了」，该题没有 answerResults | 题干距白色内容区上边缘为换算后的 24，选项为未作答 | 保存学习进度失败沿用现状 |
| S2 | 返回讲解后再进已做题 | 该题 answerResults 已有作答，点「我明白了」 | 恢复当时答案和结果，不发答题请求 | 无新的失败态 |
| S3 | 已做题再进下一道已做题 | 当前已恢复，点「继续」，下一题已有记录 | 下一题同样恢复，不清空 | 无新的失败态 |
| S4 | 点选正确 | 本地选项 correct 为 true | 立刻显示答对并播放正确音效，同时发出结算请求 | 结算失败保留答对显示，提示「答题失败」 |
| S5 | 点选错误 | 本地选项 correct 为 false | 立刻显示答错并播放错误音效，同时发出结算请求 | 结算失败保留答错显示，提示「答题失败」 |
| S6 | 重新打开课程 | 课程数据带 answer_results | 进入已有记录的题时按记录恢复 | 读取失败沿用现状 |
| S7 | 答题卡页面 | 知识包刷题答题卡 | 题干位置不变 | 答题卡现有失败表现不改 |

</frozen-after-approval>

## 现状（origin/main 4f713fb7）

- 练习题干：Android `CourseUi.kt` 的 `QuizBody` 滚动列只有左右 `padding(horizontal = d(16f))`，没有上边距。iOS `CourseView.swift` 的 `quizBody` 只有 `.padding(.horizontal, 16 * scale)`。两端题卡公共组件 `PublicQuestionCardBody` 的题干本身没有上内边距，所以题干贴着白色内容区上边缘。讲解页主标题已有 24：Android `CourseExplainContent.kt` 的 `padding(top = d(24f))`，iOS `CourseExplainContent.swift` 的 `padding(.top, 24 * scale)`。
- 缩放：Android `PublicLibrary.kt` 的 `designDp(px, scale)`，调用方 scale = min(contentWidth, 430) / 390。iOS 同一规则。练习页已经拿到这个 scale，不要再换算一次。
- 进入练习：Android `CourseLogic.continueFromExplain` 固定 `questionIndex = 0`，并把 `selectedChoiceId`、`wrongChoiceIds`、`eliminatedOptionIds`、`hintLetter` 清空。iOS `CourseLogic.continueFromExplain` 同样清空。所以从讲解页点「我明白了」不会读 answerResults。
- 下一题：Android 和 iOS 的 `continueAfterQuestion` 进入下一题时同样清空 `selectedChoiceId` 和 `wrongChoiceIds`。
- 底部翻页：Android `CourseLogic.restoreViewed`、iOS `CourseLogic.restoreViewed` 在 kind 为 quiz 时，用 answerResults 恢复。`settledCorrect` 或 `correct` 为真时，screen 为 QuizExplained，否则为 Quiz；`selectedChoiceId` 取记录的 `selectedId`；`wrongChoiceIds` 取记录的 `wrongIds`。这是这次恢复要对齐的方式。
- 点选：Android `QuizBody` 的 `onOptionClick` 在有登录、知识包和 courseId 时，先等待 `CourseRemote.answer`，成功后才 `PracticeSound.play` 并 `applyAnswerRemote`。失败只提示「答题失败」，界面仍是未作答。iOS `answerChoice` 同样先等待 `CourseRemote.answer`，再播音效、再改界面。没有登录或没有课程编号时，两端走本地 `selectChoice`，并立刻播音效。真机有登录，所以会先等请求。
- 已保存记录：Android `CourseRemote` 解析 `answer_results`，`CourseUi` 在 ensure 成功后把 `result.answerResults` 交给 `CourseLogic.bindContent`。iOS `CourseRemote` 也解析了 `answerResults`，但 `CourseLogic.bindContent` 没有把 `result.answerResults` 写入 `CourseState.answerResults`。iOS 本次会话里作答会写入 answerResults，重新打开课程后这份记录进不了页面状态。
- 服务端：`AnswerStepCourseQuestion` 在该题已经 `settledCorrect` 时返回 `already_settled`，不再次结算。客户端恢复时仍不应再发这次答题请求。

## 用户路径

每条写：从哪里进入、当时有没有课程或前置条件、会不会发请求、成功后看到什么、失败后看到什么。Android 和 iOS 相同，除非单独写出差别。

### 路径 1 · 聊天页进入分步课程，从讲解页点「我明白了」进入尚未作答的练习题

- 进入：AI 聊天页选「分步课程」，开始课程，进入章节页，再进入该步讲解，点底部「我明白了」。
- 前置：已有知识包，课程内容已在本地。当前题在 answerResults 里没有作答记录。
- 请求：点「我明白了」仍按现有逻辑保存该步已学习进度。不发答题请求。
- 成功：进入该步第一道练习题，选项为未作答。顶部主题色，左上关闭，中间步骤胶囊，右侧分享。奖励进度条在主题色区域、白色内容区上方。白色内容区顶边圆角。题干距白色内容区上边缘 24，按已有 scale 只换算一次。题干下方是竖排选项，再下方是提示、显示答案、讲解。左右边距保持练习页现有 16。底部翻页保持练习页现有底部。
- 失败：保存进度失败沿用现状，不因为这次间距改动新增失败界面。

### 路径 2 · 知识地图「AI私教」进入同一练习题

- 进入：知识包详情的知识地图，点知识点，学习方式选「AI私教」，点「开始学习」，进入章节页和讲解页，再点「我明白了」。
- 前置：已有知识包和该知识点。当前题尚未作答。
- 请求：与路径 1 相同，只保存学习进度。
- 成功：练习题干上边距、左右边距和底部与路径 1 相同。
- 失败：与路径 1 相同。

### 路径 3 · 答题卡页面

- 进入：知识包里的现有刷题答题卡，不是分步课程练习。
- 前置：已有练习会话和当前题卡。
- 请求：答题卡现有请求不改。
- 成功：题干位置保持答题卡现状。不把练习页的上边距 24 加到答题卡，也不改题卡公共组件内部。
- 失败：答题卡现有失败表现不改。

### 路径 4 · 练习题点选正确选项

- 进入：练习题卡上点一个本地标记为正确的选项。
- 前置：该题尚未答对。该选项可点。已点错的选项仍不可再点。
- 请求：点选当下发出原有 POST .../answers。不等待它返回才改界面。
- 成功：立刻按本地正确显示答对结果，并立刻播放正确音效。选项高亮与现在答对后的结果一致。连对音效仍只在结算返回且达到现有连对节点时播放，不推迟正确音效。奖励卡、经验、连对、红心等结算数据等请求返回后再更新。返回后不重播这次对错音效，也不把已经显示的答对清掉。请求未返回前，同一题不再接受第二次点选，避免重复提交。
- 失败：见路径 6。

### 路径 5 · 练习题点选错误选项

- 进入：练习题卡上点一个本地标记为错误的选项。
- 前置：该题尚未答对。该选项不是已经点错的选项。
- 请求：点选当下发出原有 POST .../answers。
- 成功：立刻按本地错误显示答错结果，该选项进入已点错状态，并立刻播放错误音效。现有答错震动与错误音效一起立刻发生。红心、连对等结算数据等请求返回后再更新，不在本地先扣一次再被返回值改写。返回后不重播错误音效。
- 失败：见路径 6。

### 路径 6 · 点选后结算请求失败

- 进入：路径 4 或路径 5 已经立刻显示了本地对错并播放了音效，随后结算请求失败。
- 前置：本地对错已经显示。
- 请求：结算请求已发出并失败。
- 成功：不适用。
- 失败：保留已经显示的本地对错和当时选中的选项，用现有提示「答题失败」说明结算没有完成。不要把已经显示的结果清回未作答。本地已记下的这次作答留在 answerResults，同一会话里之后按已做题恢复时仍能看到。

### 路径 7 · 答过的题继续往下，返回该题之前的讲解页，再点「我明白了」

- 进入：答过题卡后继续往下，用底部返回回到这道题之前的讲解页，再点「我明白了」。
- 前置：该步第一道练习题已有 answerResults。用户是从已看过的记录返回讲解页，不是重新生成课程。
- 请求：点「我明白了」仍可保存学习进度。不发答题请求。
- 成功：进入的已做题恢复当时的作答结果。已答对的，显示答对后的结果和当时选中的选项，界面与底部返回该题时一样，为答对后的讲解态。已答错但未答对的，显示当时选中的选项和已点错的选项，不把选项清掉，界面与底部返回该题时一样，仍可按现有规则再选其他选项。不再次提交，不重复计分、不重复扣心、不重复发奖励。
- 失败：恢复不依赖新的请求。保存进度失败沿用现状，不影响已经恢复的答案显示。

### 路径 8 · 从恢复后的已做题点「继续」，进入下一道已做题

- 进入：路径 7 恢复出的已做题，点底部「继续」。
- 前置：同一步还有下一道题，且下一道题已有 answerResults。
- 请求：不发答题请求。
- 成功：下一道已做题同样按 answerResults 恢复，不清空成未作答。恢复规则与路径 7 相同。
- 失败：无新的请求失败态。

### 路径 9 · 底部返回或前进到已看过的题卡

- 进入：练习页底部左侧返回，或右侧前进，回到已经看过的题卡。
- 前置：viewedScreens 里有对应题卡。
- 请求：翻页不发答题请求。
- 成功：保持现在的 restoreViewed 结果。已答对显示答对结果和当时选项；已答错但未答对显示当时选中项和已点错项。这次不改这条已经正确的恢复。
- 失败：无新的请求失败态。

### 路径 10 · 重新打开已保存课程，再进入已有作答记录的题

- 进入：离开课程后再次打开已落库课程，进入讲解页，点「我明白了」，或用底部翻页进入已有记录的题。
- 前置：课程数据里已有 answer_results。
- 请求：打开课程仍走现有读取。进入已做题不发答题请求。
- 成功：Android 继续把读取到的 answerResults 放进状态，并按路径 7 恢复。iOS 现在解析了 answer_results，但 bindContent 没有写入状态，要补上，使重新打开后也能按同样方式恢复。
- 失败：读取课程失败沿用现状。

### 路径 11 · 恢复出来的已答错题再次选择其他选项

- 进入：恢复后的题是已答错但未答对，用户再点一个尚未点错的选项。
- 前置：该题没有 settledCorrect，也没有 correct。已点错的选项仍不可再点。
- 请求：这是一次新的作答，发出结算请求。不是恢复动作本身发出的请求。
- 成功：与路径 4 或路径 5 相同，立刻显示这次的本地对错并播放对应音效。
- 失败：与路径 6 相同，保留这次已经显示的结果。

### 路径 12 · 没有登录或没有课程编号时的本地点选

- 进入：练习题上点选项，但 accessToken、packId 或 courseId 为空。
- 前置：走现有本地 selectChoice，不发结算请求。
- 请求：不发答题请求。
- 成功：本来就是立刻显示对错并播放音效。这次同时把这次本地作答写入 answerResults，这样之后从讲解页再点「我明白了」也能恢复。
- 失败：没有结算请求，没有这次的结算失败态。

### 路径 13 · 生成中、生成失败、章节页

- 进入：课程还在生成，或生成失败，或停在章节列表。
- 前置：还没有进入练习答题页。
- 请求：沿用现有创建或读取。
- 成功：这些页面不改。
- 失败：生成失败界面不改。

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` -- `QuizBody` 滚动列加 padding top `d(24f)`，左右仍 `d(16f)`。`onOptionClick` 改为先按本地 correct 更新界面并播放音效，再发 `CourseRemote.answer`；返回后只把结算数据写回当前状态。失败保留本地结果并提示「答题失败」。
- `apps/ios/Qlutch/Chat/Course/CourseView.swift` -- `quizBody` 加 `.padding(.top, 24 * scale)`，左右仍 `16 * scale`。`answerChoice` 改为先本地判定、显示和播音效，再等待 `CourseRemote.answer`；返回后只更新结算数据。读取课程成功后把 `answerResults` 写入状态。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseLogic.kt` -- `continueFromExplain` 进入 `questionIndex = 0` 时，若 answerResults 有该题记录，按 `restoreViewed` 的 quiz 分支恢复，不清空。`continueAfterQuestion` 进入下一题时同样恢复。点选当下把本地作答写入 answerResults。结算返回时更新结算字段，不覆盖用户已经离开的页面，也不重播音效。
- `apps/ios/Qlutch/Chat/Course/CourseLogic.swift` -- `continueFromExplain`、`continueAfterQuestion` 同样恢复。`bindContent` 把 `EnsureResult.answerResults` 映射进 `CourseState.answerResults`。`CourseAnswerRecord` 目前没有 showedAnswer、everWrong，恢复判定用已有的 correct、selectedId、wrongIds、settledCorrect，与现在 `restoreViewed` 一致。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseLogic.kt` 的 `restoreViewed`，以及 `apps/ios/Qlutch/Chat/Course/CourseLogic.swift` 的 `restoreViewed` -- 底部返回已看过题卡的恢复方式，作为「我明白了」和「继续」进入已做题时的对齐标准。不要改坏这条已有恢复。
- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicQuestionCard.kt` 与 `apps/ios/Qlutch/UI/PublicQuestionCard.swift` -- 题卡公共组件 `PublicQuestionCardBody`。练习页和答题卡都调用它。这次不改它的内部间距。
- `apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt` 与 `apps/ios/Qlutch/Home/PracticeFlow.swift` -- 答题卡页面。不改题干位置。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseExplainContent.kt` 与 `apps/ios/Qlutch/Chat/Course/CourseExplainContent.swift` -- 讲解页主标题已有上边距 24，只作同一口径对照，这次不改讲解页。
- `apps/android/app/src/test/java/cn/com/qlutch/app/chat/course/CourseLogicTest.kt` -- 补单元测试：从讲解再进已做题会恢复；继续进入下一道已做题会恢复；恢复不依赖再次提交。

## Tasks & Acceptance

**Execution:**
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` -- 练习内容列加上边距 24，点选后立刻显示本地对错并播放音效 -- 对应间距和卡顿
- [ ] `apps/ios/Qlutch/Chat/Course/CourseView.swift` -- 练习内容加上边距 24，点选后立刻显示本地对错并播放音效，并把已保存作答写入状态 -- 对应间距、卡顿和重新打开后的缓存
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseLogic.kt` -- 「我明白了」和「继续」进入已做题时按 answerResults 恢复 -- 对应答案被清空
- [ ] `apps/ios/Qlutch/Chat/Course/CourseLogic.swift` -- 同样恢复，并在 bindContent 写入 answerResults -- 对应答案被清空
- [ ] `apps/android/app/src/test/java/cn/com/qlutch/app/chat/course/CourseLogicTest.kt` -- 覆盖恢复已做题且不清空 -- 单元测试

**Acceptance Criteria:**
- WHEN 用户进入练习答题页，the system shall 让题干距白色内容区上边缘为换算后的 24，左右边距保持练习页现有值。
- WHEN 用户打开答题卡页面，the system shall 保持答题卡题干位置不变。
- WHEN 用户答过题后返回该题之前的讲解页并点「我明白了」，the system shall 恢复当时的答案和结果，不再次提交，不重复计分。
- WHEN 用户从这道已做题再进入下一道已做题，the system shall 同样恢复，不清空。
- WHEN 用户点选一个选项，the system shall 立刻按本地正确答案显示对错并播放对应音效，同时仍发出结算请求。
- WHEN 结算请求返回，the system shall 只更新经验、连对、红心、奖励等结算数据。
- WHEN 结算请求失败，the system shall 保留已经显示的本地对错，并用现有失败提示说明结算没有完成。

## Implementation Notes

## Open Questions

目前没有需要产品再定的开放问题。iOS 没有把课程数据里的 answer_results 写入页面状态，这是实现缺口，按变更条「课程数据里已有的作答记录也按同样方式恢复」补上，不另改口径。

## Plan Change Log

## Review Triage Log

- 2026-12-25 17:03 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `8b5e595cc26e8c1052d90916773a6abd75c008ab`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `d8df04ca3aef7aefe93a65158f81541c13eb9630` 的父提交是 `4f713fb71d0b6174aebc72d6e72d555a3264fd45`，只含计划文件，md5 `43331ee20b9e9487087cfbb69d9a013c`。代码提交的父提交是计划提交。路线 `full`。
- 改动：练习页内容列上边距 24，左右仍 16。没有改 `PublicQuestionCardBody`，没有改答题卡。`continueFromExplain` 和 `continueAfterQuestion` 进入已做题时按 `answerResults` 恢复，判定对齐 `restoreViewed`。点选后先按本地 correct 显示对错并播放对应音效，再发结算请求。返回后只更新结算数据，并核对仍是发出请求的那道题。结算失败保留本地结果，提示「答题失败」。iOS `bindContent` 已写入保存的 `answerResults`。
- 必改：无。
- 建议：本地答对会先进入 `QuizCorrectReward`，奖励字段为空时约 600 毫秒后进入答对讲解。若结算在这之后才返回，且仍停在这道题，会再次进入 `QuizCorrectReward`。有奖励卡时这是结算后出现奖励；没有奖励卡时会再停约 600 毫秒。对错高亮和音效已经在点选当下出现，不挡这次核对。


## Design Notes

- 上边距加在练习页包住题卡的滚动内容上，不加进 PublicQuestionCardBody。答题卡也用这个组件，改组件内部会带动答题卡题干位置。
- 恢复时复用 restoreViewed 对 quiz 的判定，不要另做一套显示规则。continueFromExplain 现在总是进入该步 questionIndex 0。从该步讲解页点「我明白了」，进入的就是这道题；若它已有记录，恢复它。
- 本地立刻显示对错时，不要先进入会弹出奖励卡的结算展示。奖励卡依赖结算返回的经验、连对和掉落。选项上的对错先显示；奖励卡等结算返回后再按现有规则出现。
- 结算回调必须写回当时的最新状态，并核对仍是发出请求的那道题。Android 现在在协程里使用点击时的 state，直接套用会在用户已经翻页后把旧题结果写回来。
- 连对音效取决于结算返回的 combo，可以在结算返回后补播。正确音效和错误音效不能等这次返回。

## Verification

**Commands:**
- Android：在实现工作树运行 CourseLogicTest，以及 compileDebugKotlin。预期通过。
- iOS：在实现工作树编译 Qlutch。预期通过。

**Manual checks (if no CLI):**
- 界面由辉在真机验收。本计划阶段不跑模拟器或真机界面自测，不截图，不写自测回执。
