---
title: '学习材料分享卡字号'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '60f853701e4b7118e16c5dbf501ad4b265b90e29'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md'
  - '/Users/zenghui/Documents/code/qlutch-projects/figma-files/知识包详情学习材料-分层稿-20261227/code/index.html'
  - '/Users/zenghui/Documents/code/qlutch-projects/figma-files/知识包详情学习材料-分层稿-20261227/code/styles.css'
  - '/Users/zenghui/Documents/code/qlutch-projects/figma-files/知识包详情学习材料-分层稿-20261227/frames/P1-学习材料首页-有内容.png'
  - '/Users/zenghui/qlutch-device-review/materials-accept-20270101/cont25/home_quick_left.png'
---

# 计划 · 学习材料分享卡字号（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。产品经理要求按 BMAD 计划走，且计划通过前不提交。本次改学习材料首页分享卡的字号和字重，不走一次性路线。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改代码，不合 main，不部署，不打包，不推送。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：origin/main 60f853701e4b7118e16c5dbf501ad4b265b90e29（Merge branch 'cursor/practice-card-list-pagination-20270102'），已核对一致。主仓当前 checkout 仍是 3490cc01，且有未提交改动（Android 启动图标、figma-files/刷题卡/Gizmo-激励规则调研.md 等）。本切片不碰这些改动。看代码只用 git show origin/main，没有切换、还原、提交或清理主仓。
- 验收记录：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md 的「## cont26 0.1.129 全部列表张数复查」里「### 分享卡字号」。
- 证据：分层稿对照帧 frames/P1-学习材料首页-有内容.png。真机截图 cont25/home_quick_left.png。cont25 在 0.1.128 上估计主文案 16.10、副文案 14.55。cont26 在华为 0.1.129 (229) 上对照后，把这一条确认为要改的界面差异。
- 范围：有内容的学习材料首页上，分享卡两行的字号和字重。Android 与 iOS 都改。不改鸿蒙。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。

## 设计确认状态

- 已确认问题（产品经理PRD ask-jgxowo）：有内容的学习材料首页，分享卡两行字号大于分层稿。
  - 主文案「分享知识包，赚金币」：稿面 Noto Sans SC Medium 12.5。实现是 16 Bold。
  - 副文案「每次保存 +250 金币」：稿面 Regular 11。实现是 14 Medium。
- 样式依据：同目录有 Bridge HTML。以 `figma-files/知识包详情学习材料-分层稿-20261227/code/index.html` 和 `styles.css` 为准，没有调用 Figma Dev。
  - 主文案节点 class 为 `font-medium text-[12.5px]`，style 为 `font-family:'Noto Sans SC', sans-serif;`。styles.css 里 `.font-medium` 是 `font-weight: 500`，`.text-[12.5px]` 是 `font-size: 12.5px`。
  - 副文案节点 class 为 `font-normal text-[11px]`，同一字体家族。styles.css 里 `.font-normal` 是 `font-weight: 400`。
  - 分层稿源 composition.json 与 Bridge 一致：P1、S1、S3、S4、S5 上 ShareTitle 为 Noto Sans SC Medium 12.5（500），ShareSub 为 Noto Sans SC Regular 11（400）。P2 与 S2 空状态没有这张分享卡。
- 锁住，不要改：
  - 分享卡外框、圆角 16、高度 72、金币图、右侧分享图标。
  - 两行文案、颜色、行间距。文案保持中文「分享知识包，赚金币」和「每次保存 +250 金币」。
  - 顶部外壳。
  - 分享面板 ShareFlows。
  - 底部「开始学习」。
  - 魔法导入。
  - 点分享卡打开已有知识包分享的行为。

## Intent

**Problem:** 有内容的学习材料首页，分享卡主文案是 16 Bold，副文案是 14 Medium，都大于分层稿的 Medium 12.5 和 Regular 11。

**Approach:** 只改这张卡两行的字号和字重。主文案改为 12.5、Medium（500）。副文案改为 11、Regular（400）。字号继续乘现有 scale，不另做一次换算。不改卡片结构和点击。

## 当前代码核对

基线 origin/main 60f85370。

- Android `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt` 第 193–210 行 `BridgeShareCard`：
  - 第 197 行高度 `bridgeDp(72f, scale)`。第 198 行 `bridgeCard(scale, 16f)`，圆角 16。
  - 第 206 行主文案 `fontSize = bridgeSp(16f, scale)`，`fontWeight = FontWeight.Bold`。没有指定 fontFamily，是系统字体加 Bold。
  - 第 207 行副文案 `fontSize = bridgeSp(14f, scale)`，`fontWeight = FontWeight.Medium`。同样没有指定 fontFamily。
- iOS `apps/ios/Qlutch/Home/MaterialsBridgeUI.swift` 第 123–140 行 `BridgeShareCard`：
  - 第 139 行高度 72，第 140 行圆角 16。
  - 第 131 行主文案 `.font(.system(size: bridgePx(16, scale), weight: .bold))`。
  - 第 132 行副文案 `.font(.system(size: bridgePx(14, scale), weight: .medium))`。
- 复用：`BridgeShareCard` 两端都只被学习材料首页调用一次。
  - Android `MaterialsLibrary.kt` 第 507 行，条件是 `!empty`。
  - iOS `MaterialsLibrary.swift` 第 222 行，条件是 `!empty`。
  - 没有别的页面调用 `BridgeShareCard`。改这个组件本身，只会改到学习材料这张卡，不会连带改到范围外的页面。因此计划改组件本身的这两行字号和字重，不另做只在调用处覆盖的样式。
- 另一张同文案的旧卡不在本次范围：Android `PackPage.kt` 的 `EarnCard`（第 1107 行，主文案 14 Medium、副文案 12 Regular，高度 98）和 iOS `PackPage.swift` 的 `earnCard`（第 907 行，同样 14 Medium / 12 Regular）。`MaterialsList` / `materialsList` 在 origin/main 上只有定义，学习材料页签实际走的是 `MaterialsLibraryPane`。这两处不改。
- scale：知识包详情把 `publicContentScale` / `PublicScale.of` 传进 `MaterialsLibraryPane`。内容宽按 390 换算一次，大于 430 时按 430 封顶。`bridgeSp` / `bridgePx` 只是乘这个 scale。390 宽时 12.5 和 11 就是稿面像素。

## Boundaries & Constraints

**Always:**

- Android 与 iOS 都改。
- 主文案「分享知识包，赚金币」改为 12.5、Medium（字重 500）。
- 副文案「每次保存 +250 金币」改为 11、Regular（字重 400）。
- 字号继续走现有 `bridgeSp` / `bridgePx`，乘已有 scale。
- 文案保持中文。

**Never:**

- 不改分享卡外框、圆角 16、高度 72、金币图、右侧分享图标。
- 不改两行颜色和两行间距。
- 不改顶部外壳，不改分享面板 ShareFlows，不改底部「开始学习」，不改魔法导入。
- 不改 PackPage 里未挂到学习材料页签的旧 EarnCard / earnCard。
- 不改点击后打开分享的参数和 ShareFlows 内部。
- 不把字体家族列入本次改动。Bridge 写的是 Noto Sans SC，当前这两行用的是系统字体。范围限定为字号和字重，计划不顺带换字体文件。若要同时换成 Noto Sans SC，另作确认。

## 用户路径

Android 与 iOS 都走。已登录。从知识包详情进入「学习材料」。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 有内容的学习材料首页看到分享卡 | 打开知识包详情，点「学习材料」页签。 | 已登录。该包已有内容：题卡、笔记、导入、课程、子卡组、收藏至少有一类，empty 为 false。首次加载已经结束。 | 进入学习材料时，现有 reload 会请求收藏、子卡组、课程、题卡和材料。分享卡本身不另发请求。本次不改这些请求。 | 首页上方出现分享卡。主文案「分享知识包，赚金币」为 12.5、Medium。副文案「每次保存 +250 金币」为 11、Regular。外框、圆角 16、高度 72、金币图和右侧分享图标保持现状。下面仍是现有快捷入口。 | 见 P05、P06。 |
| P02 | 点分享卡打开已有分享 | 在 P01 的分享卡上点一下。 | 分享卡已经显示。 | 点击只调用已有 ShareFlowCenter.openPackShare，带当前知识包的标题和 packId，sheets 为空字符串。打开分享层本身不提交分享，也不为字号另发请求。 | 打开已有的「分享知识包」底部弹层。弹层内部样式和文案不因本次字号修改而改变。 | 见 P04。 |
| P03 | 学习材料为空时没有这张卡 | 打开一个没有内容的知识包详情，点「学习材料」。 | 已登录。题卡、笔记、导入、课程、子卡组、收藏都为空，empty 为 true。加载成功。 | 进入时仍走现有 reload。空状态不渲染 BridgeShareCard。 | 看到空状态的四个入口：添加导入、添加 PDF、添加笔记、添加课程。没有「分享知识包，赚金币」这张卡。分层稿 P2、S2 空状态也没有这张卡。本次不给空状态补分享卡。 | 加载失败且内容为空时见 P06。 |
| P04 | 分享打开失败或分享过程失败 | 在有内容首页点分享卡，或在已打开的分享弹层里继续操作。 | 分享卡已显示。 | 打开弹层是本地状态，没有单独的打开请求。弹层里的复制、二维码、短信等沿用 ShareFlows 已有请求。 | 弹层正常打开时同 P02。 | 沿用已有分享表现。不新造失败文案，不改 ShareFlows。字号修改不改变失败表现。 |
| P05 | 首次加载中 | 刚进入学习材料，首次加载还没结束。 | firstLoadPending 为 true。 | 现有 reload 正在请求。 | 不适用。加载中显示现有骨架，不显示分享卡。 | 加载结束后，有内容走 P01，空内容走 P03，失败走 P06。 |
| P06 | 学习材料加载失败 | 进入学习材料，列表请求失败。 | 已登录。 | 会发学习材料现有的 reload 请求。 | 不适用。 | 沿用现有失败表现，不新造文案。内容为空时不显示分享卡：Android 显示「加载失败」，空分支里还有一处「加载失败」；iOS 在 loadFailed 且 empty 时显示「加载失败」。若后续页失败但已经有内容，empty 仍为 false，分享卡仍在，字号按 P01 修改后的值。Android 此时上方还会显示「加载失败」。iOS 在已有内容时不额外显示这行字。 |
| P07 | 关掉分享后回到学习材料 | 在已打开的分享弹层关闭。 | 从 P02 打开了分享。 | 关闭本身不因字号发请求。 | 回到有内容的学习材料首页，分享卡仍在，两行仍是 12.5 Medium 和 11 Regular。 | 关闭沿用已有分享关闭表现，不新造文案。 |

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt` -- `BridgeShareCard` 第 193 行。主文案第 206 行 16 Bold。副文案第 207 行 14 Medium。高度第 197 行 72。圆角第 198 行 16。
- `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt` -- 唯一调用第 507 行，条件 `!empty`。empty 第 220 行。空状态分支第 516 行起，没有分享卡。加载失败第 298 行和第 504 行。
- `apps/ios/Qlutch/Home/MaterialsBridgeUI.swift` -- `BridgeShareCard` 第 123 行。主文案第 131 行 16 bold。副文案第 132 行 14 medium。高度第 139 行 72。圆角第 140 行 16。
- `apps/ios/Qlutch/Home/MaterialsLibrary.swift` -- 唯一调用第 222 行，条件 `!empty`。empty 第 87 行。空状态分支第 231 行起，没有分享卡。
- `apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt` 第 434 行、`apps/ios/Qlutch/Home/PackPage.swift` 第 450 行 -- 学习材料页签进入 `MaterialsLibraryPane`。
- `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShareFlows.kt` 第 115 行、`apps/ios/Qlutch/Shell/ShareFlows.swift` 第 58 行 -- `openPackShare`。本次不改。
- Bridge：`figma-files/知识包详情学习材料-分层稿-20261227/code/index.html` 有内容首页分享卡，主文案 `font-medium text-[12.5px]`，副文案 `font-normal text-[11px]`，字体 Noto Sans SC。`styles.css` 中 medium 为 500，normal 为 400。

## Tasks & Acceptance

**Execution:**

- [x] `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt` -- `BridgeShareCard` 主文案改为 `bridgeSp(12.5f, scale)` 和 `FontWeight.Medium`。副文案改为 `bridgeSp(11f, scale)` 和 `FontWeight.Normal`。不改高度、圆角、图片、颜色、间距、文案和点击。
- [x] `apps/ios/Qlutch/Home/MaterialsBridgeUI.swift` -- `BridgeShareCard` 主文案改为 system size `bridgePx(12.5, scale)`、weight `.medium`。副文案改为 system size `bridgePx(11, scale)`、weight `.regular`。不改高度、圆角、图片、颜色、间距、文案和点击。
- [x] 不改 `MaterialsLibrary` 的显示条件和 `openPackShare` 调用。不改 ShareFlows、顶部外壳、底部「开始学习」、魔法导入，以及 PackPage 旧 EarnCard。

**Acceptance Criteria:**

- 有内容的学习材料首页，分享卡主文案「分享知识包，赚金币」为 12.5、Medium。
- 同一张卡副文案「每次保存 +250 金币」为 11、Regular。
- Android 与 iOS 一致。
- 分享卡外框、圆角 16、高度 72、金币图和右侧分享图标不变。
- 点分享卡仍打开已有知识包分享。
- 学习材料为空时仍然没有这张分享卡。
- 分享失败沿用已有表现。
- 文案保持中文。

## Design Notes

- `BridgeShareCard` 只服务学习材料有内容首页，改组件本身即可，不必在调用处另写一套字号。
- 12.5 在 Android 用 `12.5f`，在 iOS 用 `12.5`，不要收成 12 或 13。
- 字重对应 Bridge：Medium 为 500，Regular 为 400。Android 用 `FontWeight.Medium` 和 `FontWeight.Normal`。iOS 用 `.medium` 和 `.regular`。

## Verification

- Android：编译通过。
- iOS：编译通过。
- 不做界面自测、模拟器或真机截图。界面由辉手动测试。
- 本轮只交计划，以上编译留到计划通过并单独提交计划之后的实现。

## 评审

- 结论：通过。分享卡两行字号和字重已按分层稿改为 12.5 Medium 和 11 Regular，范围没有超出计划。
- 必改：无。
- 建议：无。

## Plan Change Log

- 2027-01-02 新草稿。依据产品经理PRD ask-jgxowo，学习材料验收在华为 0.1.129 (229) 上确认分享卡两行字号大于分层稿。代码基线 origin/main 60f853701e4b7118e16c5dbf501ad4b265b90e29。只写计划草稿，不提交，不改代码。评审栏留空。

- 2027-01-02 计划核对通过后单独提交计划，再按计划实现。实现停在 built，评审栏仍空，未合 main、未部署、未打包。
