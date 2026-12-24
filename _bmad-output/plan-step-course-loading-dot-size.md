---
title: '分步课程：「课程内容」页大纲生成中，标题下方 loading 点外层由 8 设计像素放大一倍到 16 设计像素'
type: bugfix
ticket: ''
created: '2026-12-24'
status: draft
baseline_revision: 'dc2f8bd693d7bcc6502028840f7f62fb3aca0432'
route: full
route_source: pinned
risk: low
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context:
  - '_bmad-output/plan-step-course-loading-dot.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/设计 · 分步课程全流程（确认 v1.0.0 · 2026-12-24）.md'
---

<!--
本计划只做规划。产品经理核对通过之前不改代码；核对通过后计划单独提交，再开始改代码。
本文件未提交，status 保持 draft，review 与 review_source 留空，评审结论由产品经理核对后在单独的评审提交里填写，全栈不自己填。
来源：辉 2026-12-24 23:34 Asia/Shanghai「黑点太小了，再调大一倍」，由产品经理PRD 转达（ask-mrnzns），并写明从 8 设计像素放大一倍到 16 设计像素。
基线：origin/main dc2f8bd693d7bcc6502028840f7f62fb3aca0432（PR #129 合并提交），与派工所写一致。
尺寸决定：8 → 16 来自辉的原话和产品经理的派工。设计目录里没有针对这次放大的设计稿或确认记录，见「设计确认情况」。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 用户进入还没有大纲的「课程内容」页，标题下方的 loading 点外层现在是 8 设计像素。辉 23:34 说「黑点太小了，再调大一倍」。

**Approach:** Android 和 iOS 各自把大纲生成中标题下方私有 `OutlineLoadingDot` 的外层尺寸从 8 设计像素改成 16 设计像素；失败后留在原位的空位也从 8 改成 16，失败前后布局不跳动。动效参数、颜色、位置的左边距、显示和隐藏的条件都不变。

**Success signal:** 生成中，两端标题下方的 loading 点外层是 16 设计像素，动效和原来一样；失败后点隐藏，留下的空位也是 16 设计像素，标题和其下内容的位置与生成中相同；其他行为和页面不变。

## Boundaries & Constraints

**Always:**
- 动效外层 16 × 16 设计像素，失败后的空位 16 × 16 设计像素，两端相同。设计像素仍乘页面现有的 `scale`。
- 动效不变：约 1.5 秒一轮；实心圆和实心正五边形来回变形；变成五边形时顺时针摆 65°，回到圆时摆回；五边形阶段相对缩到 0.76；颜色仍是 `Ink`。
- 左边距不变，与现在的点左对齐。
- 只在「大纲生成中」且 `loadError` 为空时播放。
- 失败后隐藏、聊天页失败后再进入重新播放、没有令牌或没有知识包时继续动，这些行为不变。
- 走 BMAD 完整路线：计划核对通过后单独提交，再改代码。

**Never:**
- 不改动效周期、形状、摆动角度、五边形缩放和颜色。
- 不改图标居中修复（Android `CourseUi.kt` 里图标绘制的 `pivot = Offset.Zero`）。
- 不改公共组件，不换公共 loading 组件。
- 不改入口、请求、生成、落库和失败提示逻辑，不改失败文案和顶部胶囊。
- 不改其他页面：大纲完成页、课程加载页、讲解、答题、追问、聊天页、知识地图。
- 不合 main，不推送，不部署，不打包。不做界面自测，不叫测试专家。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| P1 | 聊天页，还没有知识包 | 选「分步课程」点「开始课程」，`packId` 为空 | 先建包并上传，成功后进课程页；生成中播放 16 设计像素的动效 | 建包或上传失败：留在聊天页，胶囊「生成失败，请重试」，看不到这个点 |
| P2 | 聊天页，已建包但材料没传完 | `packId` 非空，`firstMaterialId` 为空 | 只补传；成功后同 P1 | 同 P1 |
| P3 | 聊天页，已有知识包且材料已上传 | `packId`、`firstMaterialId` 都非空 | 直接进课程页；无落库内容时生成中播放 16 设计像素的动效 | 生成失败见 P6 |
| P4 | 知识地图知识点「AI私教」 | 已有知识包，带 `packId` 和 `nodeId` | 进课程页；无落库内容时生成中播放 16 设计像素的动效 | 生成失败见 P6 |
| P5 | 生成成功 | 请求返回内容，或读到已落库内容 | 切到大纲完成，步骤列表出现，动效停止，点消失 | 无 |
| P6 | 生成失败 | 非 2xx、网络错误、解析失败、材料不足 | 顶部胶囊「生成失败，请重试」，保留返回；点隐藏，原位留 16 × 16 设计像素空位 | 已有胶囊 |
| P7 | 失败后再次进入（聊天页） | 聊天页保留 `courseState`，上次 `loadError` 非空 | 回到生成中，重新请求前清掉 `loadError`，请求期间重新播放 16 设计像素的动效 | 再失败同 P6 |
| P8 | 关闭后再进入（知识地图） | 每次「开始学习」重置为初始状态 | 回到生成中，请求读库或生成，期间播放 16 设计像素的动效 | 失败同 P6 |
| P9 | 没有登录令牌或没有知识包 | 课程页不发请求 | 停在生成中，继续播放 16 设计像素的动效 | 无提示 |

</frozen-after-approval>

## 设计确认情况

- 尺寸决定：辉 2026-12-24 23:34「黑点太小了，再调大一倍」，产品经理派工写明外层从 8 设计像素放大一倍到 16 设计像素，失败后的空位同样改成 16。
- 查过本地设计和产品文档：`设计/任务过程/AI私教分步课程-20261224/`（deliver-v11-t860 是章节、讲解和练习页，不含这个点的尺寸）、`产品/设计 · 分步课程全流程（确认 v1.0.0 · 2026-12-24）.md` 和产品目录下的实施说明，没有找到这次放大的设计稿或单独的设计确认记录。本计划把辉的原话和产品经理派工记为尺寸决定，不另造设计确认。
- 上一轮 loading 动效计划记录，参考视频里圆的直径折算到 390 宽约 13–14 设计像素；当时按产品经理要求静止尺寸用 8。16 比视频略大，以这次辉的要求为准。

## 当前代码（已对照 origin/main `dc2f8bd6`）

- Android `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt`：
  - `OutlineScreen` 第 139–147 行：`OutlineGenerating` 时，`Spacer(height 12)` 后，`loadError` 为空画 `OutlineLoadingDot(scale)`（第 143 行），否则 `Spacer(Modifier.size(d(8f)))`（第 145 行）。
  - `OutlineLoadingDot` 第 638–675 行：第 651 行 `Canvas(Modifier.size(designDp(8f, scale)))`，形状按画布尺寸的一半为半径绘制，所以外层改大后图形等比变大。
  - 动效参数第 623–626 行：`OUTLINE_DOT_PERIOD_MS = 1500`、`OUTLINE_DOT_SWING_DEG = 65f`、`OUTLINE_DOT_PENTAGON_SCALE = 0.76f`、`OUTLINE_DOT_SAMPLES = 180`。
  - `designDp`：`ui/PublicLibrary.kt` 第 143 行，`(px * scale).dp`。
  - 请求与再进入：第 86–107 行。令牌、`packId` 非空且 `content == null` 时，若 `loadError` 非空先清空，再请求；失败写 `bindLoadError` 并弹胶囊。没有令牌或没有知识包时不请求，停在生成中，`loadError` 为空，点继续动。
- iOS `apps/ios/Qlutch/Chat/Course/CourseView.swift`：
  - `outline` 第 83–90 行：`outlineGenerating` 时，`loadError` 为空画 `OutlineLoadingDot(scale: scale, color: ink)`（第 86 行），否则 `Color.clear.frame(width: 8 * scale, height: 8 * scale)`（第 88 行）。外层 `VStack(alignment: .leading, spacing: 12 * scale)`。
  - `OutlineLoadingDot` 第 624–672 行：第 657 行 `.frame(width: 8 * scale, height: 8 * scale)`；参数 `period = 1.5`、`swingDegrees = 65`、`pentagonScale = 0.76`、`samples = 180`。
  - 请求与再进入：第 47–63 行，条件和 Android 相同。
- `OutlineLoadingDot` 只在各自文件内使用，没有测试或其他文件引用。

## 用户路径与可见结果

以下两端行为相同。每条写清从哪里进入、有没有知识包、会不会发请求、成功、失败、失败后再进入。

### 路径 1 · 聊天页，还没有知识包

- 进入：照片导入后的 AI 聊天页，落地页选「分步课程」，点「开始课程」。此时没有知识包。
- 请求：先建包并上传照片；成功后打开课程页，课程页请求 `step-courses` 生成大纲。
- 生成中：标题下方播放动效。现在外层 8 设计像素，改后 16 设计像素，动效和颜色不变。
- 成功：步骤列表和「开始课程 (N 个步骤)」出现，点消失。
- 失败：建包或上传失败时不进课程页，留在聊天页，胶囊「生成失败，请重试」，看不到这个点，保持现状。进入课程页后生成失败见路径 5。
- 失败后再进入：见路径 6。

### 路径 2 · 聊天页，已建包但材料没传完

- 进入：上次建包成功但上传没完成，再点「开始课程」。
- 请求：复用 `packId`，只补传没成功的照片；成功后打开课程页并请求生成。
- 生成中、成功：同路径 1，生成中的点改后是 16 设计像素。
- 失败：补传失败留在聊天页，保持现状；进入课程页后失败见路径 5。
- 失败后再进入：见路径 6。

### 路径 3 · 聊天页，已有知识包且材料已上传

- 进入：`packId` 和 `firstMaterialId` 都非空，点「开始课程」，直接打开课程页。
- 请求：不建包、不上传。没有落库内容时请求生成；已有落库内容时读库。
- 生成中：读库或生成期间都停在生成中，改后播放 16 设计像素的动效。
- 成功：同路径 1。
- 失败：见路径 5。
- 失败后再进入：见路径 6。

### 路径 4 · 知识地图知识点「AI私教」

- 进入：知识包页的知识地图，点知识点，选「AI私教」，点「开始学习」。当时已有知识包。
- 请求：课程页请求该知识包、该知识点的课程，带 `nodeId`。
- 生成中、成功：同路径 3。
- 失败：见路径 5；返回回到知识包页。
- 失败后再进入：每次「开始学习」重置为生成中，请求读库或生成，期间播放 16 设计像素的动效；再失败同路径 5。

### 路径 5 · 已进入课程页，课程生成失败

- 会不会发请求：已发出 `step-courses`，返回失败（材料不足、非 2xx、网络错误、解析失败）。
- 现在看到：胶囊「生成失败，请重试」，保留返回；点隐藏，原位留 8 × 8 设计像素空位。
- 改后看到：胶囊和返回不变；点隐藏，原位留 16 × 16 设计像素空位。空位与生成中的点同高同宽，失败前后标题和其下内容不跳动。

### 路径 6 · 失败后再次进入（聊天页）

- 进入：失败后点左上返回回到聊天页，再点「开始课程」。聊天页保留上次的 `courseState`，`loadError` 非空。
- 请求：回到生成中，重新请求前清掉 `loadError`，再发请求。
- 重新请求期间：点重新出现并播放动效，改后外层 16 设计像素。
- 成功：同路径 1。
- 再失败：同路径 5，点隐藏，留 16 × 16 设计像素空位。
- 上次已生成后再进入：直接显示上次进度，没有点，不变。

### 路径 7 · 没有登录令牌或没有知识包

- 进入：课程页处于大纲生成中，但令牌或 `packId` 为空。
- 请求：不发请求，停在生成中，`loadError` 为空。
- 看到：继续播放动效，改后外层 16 设计像素。行为不变。

### 路径 8 · 离开这页

- 点左上返回：课程页离开，动效停止。聊天页回到聊天页，知识地图回到知识包页。
- 生成中退到后台再回来：继续播放，不要求保持原来的相位。不变。

## 改动文件

- Android `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt`：
  - 第 651 行 `Canvas(Modifier.size(designDp(8f, scale)))` 改为 `designDp(16f, scale)`。
  - 第 145 行失败后的 `Spacer(Modifier.size(d(8f)))` 改为 `d(16f)`。
- iOS `apps/ios/Qlutch/Chat/Course/CourseView.swift`：
  - 第 657 行 `.frame(width: 8 * scale, height: 8 * scale)` 改为 `16 * scale`。
  - 第 88 行失败后的 `Color.clear.frame(width: 8 * scale, height: 8 * scale)` 改为 `16 * scale`。

只改这 4 处数字，可顺带把相关注释里的尺寸说法改成 16。

## 不改的文件

- 两端课程逻辑 `CourseLogic.*`、`CourseRemote.*`。
- 入口 `AiChatActivity.kt`、`AiChatView.swift`、`PackPage.kt`、`PackPage.swift`。
- 公共组件，包括 `ui/PublicLibrary.kt` 的 `designDp`、`LoadingSpinner`、顶部胶囊。
- 服务端、接口、数据库。

## Code Map

- Android 点外层：`CourseUi.kt` 第 651 行；失败空位：第 145 行；显示条件：第 141 行；动效参数：第 623–626 行；再进入清 `loadError`：第 92–94 行。
- iOS 点外层：`CourseView.swift` 第 657 行；失败空位：第 88 行；显示条件：第 84 行；动效参数：第 626–629 行；再进入清 `loadError`：第 52–54 行。
- 复用：形状按画布尺寸绘制，外层尺寸改大即可等比放大，不改绘制代码。
- 位置：两端点都在左对齐的纵向布局里，放大后左边距和上边距不变，图形中心相对现在向右、向下各移 4 设计像素。见开放问题 1。

## Tasks & Acceptance

**Execution:**
- [ ] Android `CourseUi.kt` -- 点外层和失败空位 8 改 16 -- P1–P9
- [ ] iOS `CourseView.swift` -- 同上 -- P1–P9
- [ ] 编译与单元测试 -- Android 编译和课程逻辑单元测试；iOS 编译 -- 回归

**Acceptance Criteria:**
- WHEN 两端「课程内容」页处于大纲生成中且 `loadError` 为空，SHALL 在标题下方播放外层 16 × 16 设计像素的动效，约 1.5 秒一轮，圆与正五边形来回变形，五边形阶段顺时针摆 65° 再摆回并缩到 0.76，颜色 `Ink`。
- WHEN 生成失败，SHALL 隐藏这个点，原位留 16 × 16 设计像素空位，保留胶囊「生成失败，请重试」和返回，布局不跳动。
- WHEN 聊天页失败后再次进入，SHALL 在重新请求期间重新播放 16 设计像素的动效。
- WHEN 没有登录令牌或没有知识包，SHALL 停在生成中并继续播放 16 设计像素的动效。
- WHEN 生成成功，SHALL 显示步骤列表，点消失。
- 图标居中、公共组件、入口和其他页面 SHALL 不变。

## Open Questions

1. 放大后的对齐：本计划按保持左边距不变写，图形中心会向右、向下各移 4 设计像素。另一种做法是保持图形中心不动，需要两端把点向左、向上各偏 4 设计像素。请产品经理确认按哪一种。

## Implementation Notes

## Plan Change Log

## Review Triage Log

- 2026-12-24 23:46 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `db140f74604f8fb78c13f99828f8997ba487a9dc`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `7529af12746155215a301ecb8175f2700dedb284` 早于代码提交 `db140f74604f8fb78c13f99828f8997ba487a9dc`。路线 `full`。
- 改动：两端课程页四处尺寸从 8 设计像素改为 16。Android `OutlineLoadingDot` 外层和失败后空位，iOS `OutlineLoadingDot` 外层和失败后空位。左边距不变，与课程标题左对齐。动效参数、颜色、失败隐藏、失败后再进入重新播放未改。图标 `pivot = Offset.Zero` 仍在。
- 必改：无。
- 建议：无。放大后的外观未在屏幕上核对，界面由辉手动测试。


## Design Notes

- 两端形状都以画布短边的一半为圆半径，五边形阶段再乘 0.76。外层从 8 改到 16 后，圆阶段直径 16，五边形阶段约 12.16 设计像素，比例和动效不变。
- 失败空位与点外层同尺寸，保证失败前后占位一致。

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests 'cn.com.qlutch.app.chat.course.CourseLogicTest'` -- expected: 编译通过，课程逻辑单元测试通过
- iOS：`xcodebuild` 编译 Qlutch -- expected: 编译通过
- `git diff` -- expected: 只有 `CourseUi.kt` 和 `CourseView.swift`，且只有上述 4 处尺寸（及可选注释）

界面由辉交付后手动测试。
