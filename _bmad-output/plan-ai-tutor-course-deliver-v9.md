---
title: '照片导入 AI私教 / 分步课程（deliver-v9）'
type: feature
ticket: ''
created: '2026-12-24'
status: built
baseline_revision: '90374699adf989045c814aaadd307ecae75f3405'
route: full
route_source: auto
risk: medium
review: quick
review_source: pinned
lenses_ran: ['quick-self']
review_loop_iteration: 0
context:
  - '_bmad-output/plan-ai-tutor-course-deliver-v9.md'
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 照片导入后的 AI 聊天第三模式仍是「逐步讲解」，主按钮对 StepByStep 为 null（选中后按钮消失），点选弹「暂未开放」。deliver-v9 要求改成「分步课程」+「开始课程」，并实现大纲到答题/追问的静态课程 UI（Android + iOS）。

**Approach:** 改聊天入口文案与主按钮；新增课程流程壳（mock 静态内容对齐 deliver-v9 各帧）；复用现有公共组件；未定义点按结果与进度展示保持未做。

**Success:** 两端能从聊天选「分步课程」→「开始课程」进入大纲，并走完 03–15 静态态；关闭回聊天；无进度条；编译与相关单测通过。

## Boundaries & Constraints

**Always:**
- 界面以 deliver-v9 与锁定说明为准；提示词冲突时 deliver-v9 胜出；课程页/答题页无进度条。
- 主题色 #6C5CE7；内容区 #FFFFFE 顶圆角；统计白色胶囊（钥匙+心 / xp-badge+数值）；经验不用「+ N XP」文字胶囊。
- 「提示」「显示答案」「讲解」答题卡按钮样式与图标，文案三词固定，无「求助好友」。
- 底部撤销/重做用 Phosphor Bold arrow-arc-left/right 源路径，不自绘。
- 08 选错实心粉红 #FCC4CD / 字 #B23A52，无红描边。
- 关闭回进入课程前的聊天页；记忆模式与笔记行为不改。
- 能复用的公共组件复用；公共组件内部样式不以本切片稿改写。
- 只做 Android/iOS；不合 main、不部署、不打包；不做界面自测。

**Never:**
- 不编造：重新生成/编辑标题/步骤下拉/分享的点按结果；关闭回聊天后的进度展示；结算页；动效音效；每日额度页。
- 不改记忆模式保存/生成题卡/知识地图；不写版本号或 API 地址进仓；不动主工作树。
- 不等 Figma；不用 design/dev-cache / get_design_context。
- 不做鸿蒙。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| AC-01 | 选中分步课程 | landing 可选 | 第三项标题「分步课程」；主按钮文案「开始课程」仍显示 | — |
| AC-02 | 开始课程 | 点主按钮 StepByStep | 进入大纲（先 03 生成中，再 04 完成） | 无网络依赖（静态 mock） |
| AC-03 | 大纲开始 | 点「开始课程 (N 个步骤)」 | 05 加载 → 06 步骤讲解 | — |
| AC-04 | 选择题态 | 07–15 | 无进度条；统计胶囊；三工具按钮；错选粉红；对选奖励小鸡+xp-badge | 未定义顶栏按钮 noop |
| AC-05 | 关闭 | 点关闭 | 回到进入前聊天，不补进度 UI | — |
| AC-06 | 笔记仍关闭 | 选笔记 / 点生成笔记 | 仍 toast「暂未开放」 | — |

**Frozen decisions (undefined → leave unimplemented):**
- 重新生成 / 编辑标题 / 步骤下拉 / 分享：保留控件，点按无流程。
- 回聊天后进度如何展示：不补界面。
- 爱心耗尽等边界：不编造。
- 本轮静态界面，课程内容用 deliver-v9 同款 mock，不接新 API。

</frozen-after-approval>

## Code Map

- `apps/android/.../chat/AiChatLogic.kt` — LearningMode.StepByStep；primaryLabel 现 null → 「开始课程」；notesOrStepToast 仅 Notes。
- `apps/android/.../chat/AiChatActivity.kt` — ModeCard 标题「逐步讲解」→「分步课程」；去掉选中 toast；主按钮跳转课程；关闭回聊天。
- `apps/android/app/src/test/.../AiChatLogicTest.kt` — 更新 primaryLabel / toast 断言；课程 logic 单测。
- `apps/ios/Qlutch/Chat/AiChatLogic.swift` / `AiChatView.swift` — 同上入口。
- **新增** `apps/android/.../chat/course/` — CourseLogic.kt（态机+mock）、CourseScreens.kt / Activity；共用顶栏、统计胶囊、底部弧形按钮、讲解/答题各帧。
- **新增** `apps/ios/Qlutch/Chat/Course/` — 对等 SwiftUI。
- `PublicLibrary` / Phosphor — 复用 ActionButton、CircleIconButton、ChatCircle、X、UploadSimple、PencilSimple、CaretDown；新增 Bold ArrowArcLeft/Right 源路径。
- PublicReward / Practice icons / xp-badge — 09 小鸡与工具按钮图标复用，不改组件内部样式契约。
- AndroidManifest — 若独立 Activity 则注册。

**Reuse:** ActionButton、CircleIconButton、TopToast、Phosphor 现有图标、奖励小鸡、xp-badge、答题 Tool 图标、AiChat 页壳。

**沉淀评估（交付写结论）：**
- 底部圆形撤销/重做 Bold 弧箭：本轮可沉淀路径+圆形用法。
- 主题色上白色统计胶囊：适合沉淀 CourseStatsCapsule。
- 课程顶栏 / 大纲步骤卡 / 讲解三按钮 / 白底顶圆角容器：暂不沉淀。

## Design Notes

- 缩放内容宽/390，封顶 430/390。
- Android Activity 或全屏 Compose；iOS fullScreenCover。关闭 dismiss 回 AiChat。
- mock 对齐 deliver-v9 文案。选中分步课程不 toast；笔记仍暂未开放。
- 06 右下对话气泡、10/11 右下方框不是箭头。

## Tasks & Acceptance

1. 本计划落盘。
2. AiChatLogic 两端 — primaryLabel / notesOrStepToast。
3. AiChat UI 两端 — 分步课程入口与跳转。
4. Android chat/course/* 全帧静态 UI。
5. iOS Chat/Course/* 对等。
6. 单测更新 + CourseLogic 态测。
7. 编译 Android + iOS；unit test；记录预存失败。
8. 回执：复用清单、沉淀评估、未定义未编造、BMAD 步骤。

**AC (EARS):**
- When 用户在 landing 选中分步课程，the 主按钮 shall 显示「开始课程」且第三项标题为「分步课程」。
- When 用户点「开始课程」，the app shall 展示大纲帧（含 03→04），无进度条。
- When 用户在课程/答题帧，the UI shall 显示白色统计胶囊与 xp-badge 数值，且无「+ N XP」文字胶囊、无进度条、无「求助好友」。
- When 用户答错，the 错选项 shall 为实心粉红无红描边。
- When 用户点关闭，the app shall 回到进入前聊天且不新增进度展示。
- While 「重新生成/编辑/步骤下拉/分享」可见，the 点按 shall 不编造新流程。

## Verification

- Android compileDebugKotlin + testDebugUnitTest
- iOS xcodebuild Qlutch generic/platform=iOS
- 对照 deliver-v9 01–16（不做截图自测回执）

## Plan Change Log

- 2026-12-24：按实施说明 deliver-v9 与辉「开始实施」起草；Open Questions 空；辉已授权，按批准继续 Implement。

- 2026-12-24：Implement 完成；Android compile+chat/course 单测通过；iOS xcodebuild SUCCEEDED；review=quick（本会话自检，无独立 review 子代理可用）；status=built。
