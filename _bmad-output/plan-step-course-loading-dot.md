---
title: '分步课程：「课程内容」页大纲生成中，标题下方静态黑点改为参考视频的 loading 动效'
type: bugfix
ticket: ''
created: '2026-12-24'
status: draft
baseline_revision: '7f21e6c5ce542894decf58e98ac8fb1d10e5f198'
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
范围：辉 2026-12-24 21:52「改静态黑点问题」；更早 20:41 辉原文「另外还有一个问题，用户点击开始课程，进入的空数据的页面，标题下方的小圆点是一个loading动效图标，你再回看一下视频，目前是个静态黑点，用户看不出来后台在加载数据」。派工来自产品经理PRD ask-afgr7x。
基线：origin/main 7f21e6c5ce542894decf58e98ac8fb1d10e5f198（PR #128 合并提交），与派工所写一致。
模板建议 900–1600 tokens；按要求逐条写两端入口、前置、请求、生成中、成功、失败与离开，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 用户点「开始课程」进入还没有大纲的「课程内容」页，标题下方的小圆点现在是静态黑点，看不出后台在加载。辉 20:41 指出参考视频里这个点是 loading 动效。

**Approach:** Android 和 iOS 各自把大纲生成中的静态黑点换成在原位置绘制的动效：实心圆和实心五边形之间来回变形，同时转动，大小起伏，约 1.5 秒一轮，循环播放。圆的直径按现在的 8 设计像素，颜色仍用现在的 `Ink`。不换公共 loading 组件，不改位置、标题、返回和请求逻辑。失败时保持已有顶部胶囊「生成失败，请重试」和返回，但不再让这个点继续动或停在那里（见「失败处理」和开放问题 1）。

**Success signal:** 生成中，两端标题下方原来黑点的位置出现上述动效，能看出后台在加载；大纲出现时动效停止，点消失；失败时出现「生成失败，请重试」，保留返回，点不再表现为加载中；离开页面后动效停止。

## Boundaries & Constraints

**Always:**
- 动效位置、左边距与现在黑点一致，不左右移动。
- 圆的直径 8 设计像素；五边形阶段按视频缩小到约 0.8 倍。
- 颜色保持现在的 `Ink`（`#0F172A`），两端相同。
- 只在「大纲生成中」且没有失败时播放。
- 走 BMAD 完整路线：计划核对通过后单独提交，再改代码。

**Never:**
- 不改图标居中修复（Android `BoldArrowIcon`、`CourseStrokeIcon`、`CourseFilledIcon` 的 `pivot`）。
- 不改公共组件样式，不使用公共 `LoadingSpinner`、骨架屏等 loading 组件。
- 不改失败文案、顶部胶囊的样式和时长。
- 不改其他页面：大纲完成页、课程加载页、讲解、答题、追问、聊天页、知识地图。
- 不改请求、生成、落库和入口逻辑。
- 不合 main，不推送，不部署，不打包。不做界面自测，不叫测试专家。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| P1 | 聊天页，还没有知识包 | 选「分步课程」点「开始课程」，`packId` 为空 | 先建包并上传，期间留在聊天页；成功后进课程页，生成中播放动效 | 建包或上传失败：留在聊天页，胶囊「生成失败，请重试」，不进课程页，看不到这个点 |
| P2 | 聊天页，已建包但材料没传完 | `packId` 非空，`firstMaterialId` 为空 | 只补传；成功后同 P1 | 同 P1 |
| P3 | 聊天页，已有知识包且材料已上传 | `packId`、`firstMaterialId` 都非空 | 直接进课程页；无落库内容时生成中播放动效 | 生成失败见 P6 |
| P4 | 知识地图知识点「AI私教」 | 已有知识包，带 `packId` 和 `nodeId` | 进课程页；无落库内容时生成中播放动效 | 生成失败见 P6 |
| P5 | 生成成功 | 请求返回内容，或读到已落库内容 | 切到大纲完成，步骤列表出现，动效停止，点消失 | 无 |
| P6 | 生成失败 | 非 2xx、网络错误、解析失败、材料不足 | 顶部胶囊「生成失败，请重试」，保留返回；动效停止，点不再显示 | 已有胶囊 |
| P7 | 关闭课程后再进入（聊天页） | 聊天页保留 `courseState` | 上次已生成：直接显示上次进度，无点；上次失败或未完成：回到生成中，重新请求，重新播放动效 | 再失败同 P6 |
| P8 | 关闭课程后再进入（知识地图） | 每次「开始学习」重置为初始状态 | 回到生成中，请求读库或生成，期间播放动效 | 失败同 P6 |
| P9 | 没有登录令牌或没有知识包 | 课程页不发请求 | 停在生成中。此时点是否继续动，见开放问题 3 | 无提示 |

</frozen-after-approval>

## 参考视频核对

- 参考视频原文件后来找到了，在共享电脑上产品经理会话的附件里：`/home/box/sand-data/agents/ba079925-ca2e-4616-a2eb-a0f2cf85b59a/attachments/f2b3545f52b948f16ff9efaccdc084ac3e1df91df0a23b4dc0ff1cd4bde89330.mp4`。时长约 181.7 秒，828 × 1792，60 帧每秒。已从 3.6 秒到 8.7 秒按每秒 10 帧抽出 51 帧，用来核对转动。下面先保留先前根据旧抽帧写下的观察，转动结论以这次密抽帧为准。
- 先前没有在设计目录找到原视频。查过：设计目录 `/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/任务过程/AI私教分步课程-20261224/`（只有 deliver 各版 PNG 和变更说明）、`产品/AI私教参考-20261224/`（只有 10 张 jpg）、辉的 Mac 和外盘上 2026-12-23 以后的 mp4/mov（只有开蛋参考视频和微信里两段开蛋视频，内容不是分步课程）。
- 找到的是从这个参考视频抽出的帧，在共享 box `/workspace/` 下，文件时间 2026-12-24 10:03–10:12 Asia/Shanghai，画面是 Gizmo「Badooee 自动化修复流程」：
  - `ai-tutor-2fps/f_001.jpg`–`f_361.jpg`：每秒 2 帧，207 × 448。生成中页面对应 `f_009`–`f_017`，按 (n−1)/2 秒算是 4.0–8.0 秒；`f_008`（3.5 秒）还没出现这个点，`f_018`（8.5 秒）点已消失，开始出现「第 1 步」。与产品经理说的 3.8–8.5 秒一致。
  - 较高分辨率的单帧：`tutor-key/k_4.jpg`（414 × 896，4 秒，圆）、`tutor-early/r_5.5.jpg`、`r_6.5.jpg`、`r_7.5.jpg`、`r_8.5.jpg`（300 × 649）、`ai-tutor-frames/f_003.jpg`（360 × 779，五边形）、`f_004.jpg`（圆）。
  - 抽帧副本和放大图放在 box `/workspace/loading-dot-plan-check/`，不在仓库里。
- 旧的 2fps 抽帧每轮只有 3 个采样点，看不出转动。后来用原视频按每 0.1 秒抽帧，可以核对转动。

### 抽帧看到的结果

| 时间（秒） | 帧 | 形状 | 外接框（该帧像素） |
|-----------|----|------|------------------|
| 4.0 | 2fps f_009 | 实心圆，较大 | 8 × 7 |
| 4.5 | f_010 | 多边形，较小，有平边 | 6 × 6 |
| 5.0 | f_011 | 多边形，较小 | 6 × 6 |
| 5.5 | f_012 | 实心圆，较大 | 8 × 7 |
| 6.0 | f_013 | 多边形，较小 | 6 × 6 |
| 6.5 | f_014 | 多边形，较小 | 6 × 6 |
| 7.0 | f_015 | 实心圆，较大 | 8 × 7 |
| 7.5 | f_016 | 多边形，较小 | 6 × 6 |
| 8.0 | f_017 | 多边形，较小 | 6 × 6 |
| 8.5 | f_018 | 点已消失 | — |

- 位置：9 帧里图形中心都在 x 11.50、y 119.74（207 宽帧），不左右、不上下移动。
- 周期：圆出现在 4.0、5.5、7.0 秒，间隔 1.5 秒，与「约 1.5 秒一轮」一致。每轮大部分时间是多边形，圆只在一个采样点附近出现。
- 五边形：`ai-tutor-frames/f_003.jpg` 清楚是实心五边形，一个顶点朝右；`tutor-early/r_6.5.jpg` 也是五边形，但一个顶点朝左、右侧是竖直平边。两者朝向不同，说明在转，但方向判断不了。
- 大小：按面积开方，较小状态约为较大状态的 0.81（2fps：√(28.5/42.45)；300 宽帧：√(54.24/81.6)）。按外接框，约 0.73–0.75。
- 绝对尺寸：视频帧里圆的直径约 7.5（207 宽）、约 14.5（414 宽）、约 12（360 宽），折算到 390 宽约 13–14 设计像素。产品经理要求静止尺寸按现在的 8 设计像素，所以本计划只取相对比例，不取视频的绝对大小。
- 颜色：视频里是深色实心，保持现在的 `Ink`。

### 计划采用的动效参数（可核对）

- 周期 T = 1.5 秒，线性时间，循环。
- 形状：t = 0 为实心圆；t = 0.75 秒为实心正五边形；t = 1.5 秒回到实心圆。形状过渡用平滑的往返曲线（例如 (1 − cos(2πt/T)) / 2）。
- 大小：圆阶段直径 8 设计像素（缩放 1.0）；五边形阶段缩放到约 0.8（直径约 6.4）；中间按同一曲线过渡。
- 旋转：不是持续朝一个方向转，也不是每轮转 360°。按每 0.1 秒的相邻帧做图形对齐：从圆变成五边形时顺时针转，从五边形回到圆时逆时针转回来，来回摆动。单向摆过去大约 50° 到 80°，三轮重复同一模式。圆心保持不动。
- 密抽帧的大小：圆阶段平均半径约 14.2 视频像素，五边形阶段约 10.9，半径比约 0.76。计划仍按约 0.8 倍写，和先前面积开方约 0.81 接近；若要更贴这批帧，用 0.76。
- 圆心固定在现在黑点的中心。

## 当前代码（已对照 origin/main `7f21e6c5`）

- Android `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt`：
  - `OutlineScreen` 第 135–138 行：`state.screen == CourseLogic.Screen.OutlineGenerating` 时，`Spacer(12)` 后画 `Box(Modifier.size(d(8f)).clip(CircleShape).background(Ink))`，静态。
  - 第 82–101 行 `LaunchedEffect(state.screen, packId, nodeId, accessToken)`：在 `OutlineGenerating` 且令牌、`packId` 非空、`content == null` 时请求 `CourseRemote.ensure`。成功 `bindContent` 进入 `OutlineDone`；失败 `bindLoadError` 保持 `OutlineGenerating`，并 `showCapsule(AiChatLogic.FAIL_GENERATE)`，然后 `delay(1200)`。
- iOS `apps/ios/Qlutch/Chat/Course/CourseView.swift`：
  - `outline` 第 78–80 行：`state.screen == .outlineGenerating` 时画 `Circle().fill(ink).frame(width: 8 * scale, height: 8 * scale)`，静态。
  - 第 46–62 行 `.task(id: state.screen)`：条件是令牌、`packId` 非空、`remoteSteps` 为空。失败时写 `state.loadError`，并 `TopToastCenter.shared.showCapsule(AiChatLogic.failGenerate)`，屏幕保持 `outlineGenerating`。
- 失败后两端都没有离开「大纲生成中」，`loadError` 没有任何界面读取。顶部胶囊约 3 秒后自动消失（`TopToastLogic.HOLD_MS = 3_000`）。胶囊消失后页面又只剩标题和黑点。
- 入口：
  - 聊天页 Android `chat/AiChatActivity.kt` 第 632–660 行、第 1133–1147 行；iOS `Chat/AiChatView.swift` 第 313–350 行、第 57–68 行。聊天页持有 `courseState`，关闭只收起，再进从原进度继续。
  - 知识地图 Android `home/PackPage.kt` 第 530–541 行、第 603–617 行；iOS `Home/PackPage.swift` 第 262–271 行、第 327–337 行。每次「开始学习」都 `initial(...)`，从生成中重新开始。

## 失败处理

- 已确认设计（`设计 · 分步课程全流程（确认 v1.0.0 · 2026-12-24）.md` 路径 F）：课程页用已有提示「生成失败，请重试」，保留返回，不新做失败页，不能只停在标题和黑点，以免和正在生成分不清。
- 现在：失败时出现胶囊「生成失败，请重试」，保留返回，但标题下仍是黑点；胶囊约 3 秒后消失，之后又只剩标题和黑点。如果黑点改成动效，失败后继续动会更像还在加载。
- 计划改为：失败后（`loadError` 非空）停止动效，不再显示这个点；保留标题、顶部胶囊「生成失败，请重试」和左上返回。不在黑点位置加文字，不新做失败页，不改胶囊。这样胶囊消失后也不会被看成正在加载。此项需产品经理确认，见开放问题 1。

## 用户路径与可见结果

以下两端行为相同，分别写出现在和改后。

### 路径 1 · 聊天页，还没有知识包

- 进入：照片导入后的 AI 聊天页，落地页选「分步课程」，点「开始课程」。此时没有知识包。
- 请求：先建包并上传照片；成功后打开课程页，课程页请求 `POST /v1/knowledge/packs/{packId}/step-courses`，`node_id` 为空。
- 生成中：现在是标题下一个静态黑点。改后在同一位置播放圆与五边形来回变形、转动、大小起伏的动效，约 1.5 秒一轮。
- 成功：步骤列表和「开始课程 (N 个步骤)」出现，点随生成中状态一起移除，动效停止。
- 失败：建包或上传失败时不进课程页，留在聊天页，胶囊「生成失败，请重试」，看不到这个点，保持现状。进入课程页后生成失败见路径 5。

### 路径 2 · 聊天页，已建包但材料没传完

- 进入：上次建包成功但上传没完成，再点「开始课程」。
- 请求：复用 `packId`，只补传没成功的照片；成功后打开课程页并请求生成。
- 生成中、成功、失败：同路径 1。补传失败留在聊天页，保持现状。

### 路径 3 · 聊天页，已有知识包且材料已上传

- 进入：`packId` 和 `firstMaterialId` 都非空，点「开始课程」，直接打开课程页。
- 请求：不建包、不上传。没有落库内容时请求生成；已有落库内容时读库。
- 生成中：读库或生成期间都停在生成中，改后播放动效。
- 成功：同路径 1。
- 失败：见路径 5。

### 路径 4 · 知识地图知识点「AI私教」

- 进入：知识包页的知识地图，点知识点，选「AI私教」，点「开始学习」。当时已有知识包。
- 请求：课程页请求该知识包、该知识点的课程，带 `nodeId`。
- 生成中、成功：同路径 3。
- 失败：见路径 5；返回回到知识包页。

### 路径 5 · 已进入课程页，课程生成失败

- 会不会发请求：已发出 `step-courses`，返回失败（材料不足、非 2xx、网络错误、解析失败）。
- 现在看到：胶囊「生成失败，请重试」，标题下仍是静态黑点，保留返回；胶囊约 3 秒后消失，只剩标题和黑点。
- 改后看到：胶囊「生成失败，请重试」，保留返回；动效停止，点不再显示（待产品经理确认）。

### 路径 6 · 离开这页、关闭课程、已生成后再进入

- 点左上返回或关闭课程：课程页离开组合，动效随之停止。聊天页回到聊天页，知识地图回到知识包页。
- 聊天页再点「开始课程」：沿用聊天页保存的进度。上次已生成：直接显示大纲完成或课程内页面，没有点，也没有动效。上次失败或还没完成：回到生成中，重新请求，重新从一轮开始播放动效。
- 知识地图再点「开始学习」：重置为生成中，请求读库或生成，期间播放动效；已落库时很快切到大纲完成，点消失。
- 生成中退到后台再回来：回到生成中时继续播放，不要求保持原来的相位。

## 改动文件

- Android `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt`：把 `OutlineScreen` 里第 136 行的静态 `Box` 换成同文件内新增的私有 `OutlineLoadingDot`。用 `Canvas` 在 8 设计像素的位置按固定中心绘制；用 `rememberInfiniteTransition` 或帧时间得到周期进度，按角度采样圆和正五边形的半径并插值，再叠加旋转和缩放。失败时（`state.loadError` 非空）不画。外层仍占 8 设计像素，左边距不变。
- iOS `apps/ios/Qlutch/Chat/Course/CourseView.swift`：把 `outline` 里第 79 行的静态 `Circle()` 换成同文件内新增的私有 `OutlineLoadingDot`。用 `TimelineView(.animation)` 加 `Canvas` 或 `Shape` 按同样参数绘制。失败时（`state.loadError` 非空）不画。
- 可选：如需单元测试形状和缩放随时间的取值，可把参数计算放到两端 `CourseLogic`，不改其他逻辑。

## 不改的文件

- 两端课程逻辑 `CourseLogic.kt`、`CourseLogic.swift`、`CourseRemote.*`（除非上面可选项采用）。
- 入口 `AiChatActivity.kt`、`AiChatView.swift`、`PackPage.kt`、`PackPage.swift`。
- 公共组件：`ui/PublicSpinner.kt`、`PublicSkeleton.kt`、`TopToast*.kt`、`CircleIconButton`、`CircleIconMark` 等。
- 服务端、接口、数据库。

## Code Map

- Android 黑点：`CourseUi.kt` 第 135–138 行；失败处理：第 95–100 行；`loadError`：`CourseLogic.kt` 第 75、203–204 行。
- iOS 黑点：`CourseView.swift` 第 78–80 行；失败处理：第 52–56 行；`loadError`：`CourseLogic.swift` 第 31 行。

## Tasks & Acceptance

**Execution:**
- [ ] Android `CourseUi.kt` -- 静态黑点换成原位动效，失败时不显示 -- P1–P8
- [ ] iOS `CourseView.swift` -- 同上 -- P1–P8
- [ ] 编译与单元测试 -- Android 编译和课程逻辑单元测试；iOS 编译 -- 回归

**Acceptance Criteria:**
- WHEN 两端「课程内容」页处于大纲生成中且没有失败，SHALL 在标题下方原黑点位置播放动效：实心圆与实心五边形来回变形，同时转动，圆阶段直径 8 设计像素，五边形阶段约 0.8 倍，约 1.5 秒一轮，位置不移动，颜色为 `Ink`。
- WHEN 生成成功，SHALL 显示步骤列表，动效停止，点消失。
- WHEN 生成失败，SHALL 出现已有顶部胶囊「生成失败，请重试」，保留返回，点不再显示或不再表现为加载中。
- WHEN 离开课程页，SHALL 动效停止；已生成后再进入 SHALL 不出现这个点。
- 图标居中、公共组件、失败文案和其他页面 SHALL 不变。

## Open Questions

1. 失败后：本计划按「停止动效并不再显示这个点，保留胶囊和返回」写。上一轮全流程计划写的是「黑点可以保留」。请产品经理确认失败后是隐藏这个点，还是保留静态黑点。
2. 转动：已按原视频每 0.1 秒抽帧核对。不是单向转 360°，而是圆变五边形时顺时针摆过去，回到圆时逆时针摆回来。请产品经理确认按这个来回摆动实现。
3. 没有登录令牌或没有知识包时，课程页不发请求，停在生成中。这种情况下点是继续动，还是保持静态？本计划暂按继续动，因为它仍在生成中状态。
4. 系统开启「减少动态效果」时，本计划暂按继续播放，因为这个动效本身就是加载提示。是否改为静止的圆，请确认。

## Implementation Notes

## Plan Change Log

## Review Triage Log

- 2026-12-24 22:55 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `32db70cf03e314245e5afedc058ed25fa7efabeb` 和补丁提交 `51114243b0887515db17b89821ca54a496b6a97a`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `164b6c5bc9ef30c8d1409a7b16d8c3df3e9b8e8f` 早于代码提交 `32db70cf03e314245e5afedc058ed25fa7efabeb`，补丁 `51114243b0887515db17b89821ca54a496b6a97a` 在代码之后单独提交。路线 `full`。
- 改动：两端课程页在大纲生成中、`loadError` 为空时，于标题下方原 8 设计像素位置播放私有 `OutlineLoadingDot`。约 1.5 秒一轮，实心圆与实心正五边形来回变形；变成五边形时顺时针摆 65°，回到圆时摆回；五边形阶段缩到 0.76。颜色 `Ink`。失败后 `loadError` 非空时不画这个点，原位置留空。聊天页失败后再进入、重新请求前清掉 `loadError`，请求期间重新播放动效；再次失败重新写入错误并隐藏。图标 `pivot = Offset.Zero` 仍在。公共组件、入口和课程逻辑未改。
- 必改：无。
- 建议：无。动效外观未在屏幕上核对，界面由辉手动测试。


## Design Notes

- 形状插值用极坐标半径：对每个角度取圆半径和正五边形半径，按过渡系数插值，顶点数足够多即可平滑。这样圆和五边形之间连续变形，不需要两套图形切换。
- 缩放和外层占位分开：外层固定 8 设计像素，内部绘制按缩放变化，避免布局跳动。

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests 'cn.com.qlutch.app.chat.course.CourseLogicTest'` -- expected: 编译通过，课程逻辑单元测试通过
- iOS：`xcodebuild` 编译 Qlutch -- expected: 编译通过
- `git diff --stat` -- expected: 只有两端课程页文件（以及可选的 `CourseLogic`）

界面由辉交付后手动测试。
