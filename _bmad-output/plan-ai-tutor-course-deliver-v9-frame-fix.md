---
title: 'AI私教分步课程 deliver-v9 帧差异修正'
type: bugfix
ticket: ''
created: '2026-12-24'
status: in-progress
baseline_revision: '6c03720053c614625dbd166669ebb8e7ba4272f6'
route: full
route_source: auto
risk: medium
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '_bmad-output/plan-ai-tutor-course-deliver-v9.md'
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 课程流程（分支 cursor/ai-tutor-course-deliver-v9，6c03720）与 deliver-v9 帧不一致：05 加载页、06 文案与编号样式、10 讲解态内容与底栏、11/12 追问会话、08/09/13/14/15 复用了 07 题目、统计胶囊经验缺「+ 」。

**Approach:** 按各帧静态 mock 给每个状态配自己的步骤、统计数值、题目与选项；重做 05、11、12 的页面结构；两端同步。

**Success:** 05、06、08–15 的文案、数值、布局与 deliver-v9 对应帧一致；Android 编译与单测、iOS 编译通过；本地提交。

## Boundaries & Constraints

**Always:**
- 样式与文案以 deliver-v9 帧（及设计渲染源）为准；只做 Android / iOS。
- 复用公共组件（ActionButton、CircleIconButton、LoadingSpinner、Phosphor），不改组件内部样式。
- 答对固定 +10；重新生成 / 编辑标题 / 步骤下拉 / 分享 / 右侧重做保留且点按无动作；关闭回聊天不补进度展示。

**Never:**
- 不编造按速度加经验；不改已对上的入口与 07。
- 不合 main、不推送、不部署、不打包；不做界面自测；不提交本地版本号改动；不动主工作树。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| F-05 | 课程加载 | CourseLoading | 浅底、返回、课程内容、加载中、松鼠、转圈、加载条；无课程顶栏与统计胶囊 | — |
| F-06 | 步骤讲解 | StepExplain | 三段文案与结语同帧；紫色圆圈数字 + 连接线 + 下划线阶段名 | — |
| F-10 | 答后讲解 | QuizExplained | 第 5 步、5/7/+ 220、困难、帧 10 题目与选项、Qlutch AI 讲解、右侧「告诉我更多细节」、底栏撤销+继续+方框；无三工具按钮 | — |
| F-11/12 | 追问 / 提问输入 | AskFollowup / AskInput | 浅色顶栏、第 5 步、无统计胶囊、会话内容 | — |
| F-08 | 答错 | QuizWrong | 第 2 步、5/14/+ 0、帧 08 题目；「跟踪 issue 状态」实心粉红 | — |
| F-09/13/14/15 | 答对奖励与工具态 | 对应状态 | 第 2 步、5/15、帧题目；09 + 10，13–15 + 0 | — |
| F-XP | 统计胶囊 | 任意含胶囊的帧 | 经验显示「+ N」 | — |

</frozen-after-approval>

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseLogic.kt` — 状态机与 mock 文案；stageItems 旧文案；quizQuestion/quizChoices 仅 07；showsSquareTrail。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` — LessonScreen 对加载态也套课程壳；StepExplainBody「1.」编号；AskInputBody；QuizBody 复用 07；CourseStatsCapsule 经验无加号；CourseBottomBar。
- `apps/ios/Qlutch/Chat/Course/CourseLogic.swift` / `CourseView.swift` — iOS 对等实现。
- `apps/android/app/src/test/java/cn/com/qlutch/app/chat/course/CourseLogicTest.kt` — 课程单测。
- 复用：`ui/PublicSpinner` LoadingSpinner、CircleIconButton、ActionButton、`ai_chat_avatar`（设计 avatar.png）、练习图标。
- 新增资源：设计松鼠 `squirrel-body-transparent.png` → Android assets `course/`、iOS `PracticeRun/`。

## Tasks & Acceptance

**Execution:**
- [ ] `CourseLogic.kt` / `CourseLogic.swift` -- 各状态静态 mock（步骤、钥匙、心、经验、题目、选项、正确项、讲解）与显示辅助 -- 每帧用自己的 mock
- [ ] `CourseUi.kt` -- 05 加载页、06 编号与文案、10/11/12 布局、按状态取题目、经验「+ N」 -- 对齐帧
- [ ] `CourseView.swift` -- 同上 iOS -- 两端一致
- [ ] `CourseLogicTest.kt` -- 各状态 mock 数值与文案断言 -- 防回归

**Acceptance Criteria:**
- WHEN 进入 CourseLoading，THE 页面 SHALL 显示帧 05 的返回、「课程内容」、「加载中」、松鼠、转圈与加载条。
- WHEN 显示统计胶囊，THE 经验 SHALL 带「+ 」前缀。
- WHEN 状态为 08–15 对应状态，THE 题目与数值 SHALL 为该帧的静态 mock。

## Implementation Notes

## Plan Change Log

## Review Triage Log

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest` -- expected: BUILD SUCCESSFUL
- `xcodebuild -project apps/ios/Qlutch.xcodeproj -scheme Qlutch -destination generic/platform=iOS -configuration Debug build CODE_SIGNING_ALLOWED=NO` -- expected: BUILD SUCCEEDED
