---
title: 'D5移动目标选择搜索图标粗细'
type: bugfix
ticket: ''
created: '2027-01-02'
status: draft
baseline_revision: '0a8fa077203fe885bb80a8ae4bd38999d8095279'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/export/D5/code/index.html'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/export/D5/code/styles.css'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/export/D5/code/svgs/1gztcjn.svg'
---

# 计划 · D5移动目标选择搜索图标粗细（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。辉指出 D5 搜索框左侧搜索图标在真机上比分层稿粗，预期跟稿一致。
- 本轮：只交仓库外的计划草稿，供产品经理核对。核对通过前不提交、不改代码、不合 main、不部署、不打包。
- 基线：已 fetch，origin/main 为 `0a8fa077203fe885bb80a8ae4bd38999d8095279`。下文行号均来自该提交，用 git show / git grep 读取，不切主仓检出。
- 范围：Android 与 iOS 的 D5 移动目标选择（`screen == "move-target"`）搜索图标。不做鸿蒙。

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** D5 搜索框左侧的搜索图标在真机上比稿面大、笔画也更粗。

**Approach:** 两端只把 D5 的搜索图标换成从 D5 Bridge SVG 生成的专用图标，保留 26×26 的图标外框占位，让可见图形和笔画与分层稿一致。成功标志：D5 可见搜索图形为 21.15×21.15 设计单位，笔画与 D5 SVG 一致，其他搜索图标和布局不变。

## Boundaries & Constraints

**Always:** Android 与 iOS 同时修改。样式以 D5 Bridge 为准，对照分层页 1738:1918 的 D5 移动目标选择 1748:2220。沿用现有缩放系数 min(内容宽, 430) / 390，只换算一次。保持中文文案、搜索、移动和关闭行为。搜索框外框距左 15、距右 16，列表色块距左 24。

**Never:** 不使用预览页 1737:2。不覆盖共享的 search 资源，不改 P7 选择卡组（添加子卡组时的 `pick-parent`）和题卡列表搜索。不改搜索框左右间距、色块左边距。关闭按钮本轮不改。不改共用的 BridgeImage、BridgeArt、BridgeCircleButton 和 PublicSheet。不改接口、请求时机或状态逻辑。

</frozen-after-approval>

## 设计依据

- Bridge：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/export/D5/code/index.html`（md5 `ce577b17070de2ee43e81f62422ea8e0`）和同目录 `styles.css`。
- 搜索框 left 15、top 107、宽 359、高 55。搜索图标外框 `searchicon` left 35、top 121，26×26。内部 SVG left 2.42、top 2.42，宽高 21.15×21.15。右侧和下侧剩余 26 − 2.42 − 21.15 = 2.43。占位文字 left 72。
- 同目录旁的 `export/D5/composition.json` 对应 1748:2220：SearchIcon 1826:39 为 26×26；内部 Vector 1826:40 为 21.1479×21.1479，位置 37.415、123.415。
- SVG：`export/D5/code/svgs/1gztcjn.svg`（md5 `daa442209fad6edb5416816ae5c98de6`）。SVG 画布 22×22，viewBox `0 0 22 22`。图形是填充路径，没有 stroke；填充 `#5A687E`。
- 笔画：SVG 圆环左侧内缘在 x=1.64745，外缘约 0，圆环笔画约 1.65；手柄末端截面约 1.63。产品记录的「稿面图标外框约 22，笔画约 2」是近似值。本计划以该 SVG 的原路径为准，不把笔画另画成 2。

## 现状与根因 · origin/main 0a8fa077

- Android D5 第 881 行：`BridgeImage("search", Modifier.size(bridgeDp(26f, scale)))`。iOS D5 第 493 行：`BridgeArt(name: "search").frame(width: bridgePx(26, scale), height: bridgePx(26, scale))`。
- Android `BridgeImage` 读取 `materials-bridge/search.png`，按 `ContentScale.Fit` 绘制。iOS `BridgeArt` 读取 `MaterialsBridgeAssets/mb-search.png`，按 `scaledToFit` 绘制。两端这份 PNG 字节相同，96×96，可见图形占 x、y 的 0 到 94 像素，几乎铺满整张图。
- 原因一：26 的外框被整个图形占满。可见图形为 26 × 94 / 96 = 25.46，而稿面图形只是 26 外框内的 21.15。
- 原因二：共享 search 图本身的笔画比例比 D5 SVG 粗。现有图按 26 绘制时，圆环笔画按抗锯齿覆盖率计算约 2.85–2.92。即使只把现有图的可见部分缩到 21.15，笔画仍有约 2.35–2.42，比 D5 SVG 的约 1.65 粗。因此只缩小现有图不能完全对稿，必须用 D5 的 SVG 图形。
- 颜色：现有图不透明像素为 rgb(92,107,130)，即 `#5C6B82`；D5 SVG 为 `#5A687E`。换成 D5 SVG 后颜色也与稿一致。
- 华为 0.1.141 截图 `/Users/zenghui/qlutch-device-review/d3d5-0141/d5.png`，宽 1260。搜索图标按半透明阈值测量为 x=100–181、y=468–549，82×82 像素，即 25.38×25.38 设计单位。圆环笔画按像素覆盖率计算约 2.85–2.92；产品经理记录约 3.1，两种测量都明显粗于稿面，边缘像素计入方式会影响结果。截图中搜索框外框仍距左约 14.86、距右约 16.10。
- iOS 没有这轮真机截图，iOS 的结论来自代码和两端相同的资源。

## 打算怎么改

1. 用 D5 的 `1gztcjn.svg` 原路径生成一张两端相同的专用透明 PNG，命名为 `search-move-target`。
   - Android：`apps/android/app/src/main/assets/materials-bridge/search-move-target.png`
   - iOS：`apps/ios/Qlutch/MaterialsBridgeAssets/mb-search-move-target.png`
   - PNG 为 416×416 像素，对应 26×26 设计单位（每设计单位 16 像素）。新建 SVG 画布 viewBox `0 0 26 26`，放入原路径，平移到 2.42、2.42，并把路径本身等比缩放到 21.15×21.15（缩放值 21.15 / 21.14790153503418）。背景透明，填充保持 `#5A687E`。一次渲染出两端共用的同一文件，中间文件放 `~/Library/Caches/qlutch-build` 本次目录，结束后删除。
2. Android 只把 D5 第 881 行改为 `BridgeImage("search-move-target", Modifier.size(bridgeDp(26f, scale)))`。
3. iOS 只把 D5 第 493 行改为 `BridgeArt(name: "search-move-target").frame(width: bridgePx(26, scale), height: bridgePx(26, scale))`。
4. 两端图标外框仍占 26×26，平移量已经包含在专用图内，不再额外加偏移。搜索框框内 16 的内边距、图标与输入框之间 10 的间距都不变，因此输入文字的位置不变。图形自身向内收，左、上距图标外框 2.42。
5. iOS 工程使用同步文件夹，新图与现有 `mb-search.png` 放在同一目录，预计不需要改工程文件。实现时确认新图能被现有加载器读到。
6. 不新增、不修改公共组件，不更新公共组件目录和组件索引。

## 用户路径

以下路径两端一致，除注明的差异外。下表中的「新图标」指 D5 专用搜索图标：可见图形 21.15×21.15，颜色 `#5A687E`。所有 D5 状态下，搜索框外框保持左 15、右 16，列表色块或「子」保持左 24，关闭按钮保持现状。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 进入学习材料 | 从知识包详情进入「学习材料」。 | 已登录。已有知识包。 | 会请求当前知识包的收藏题卡、子卡组、课程、题卡和材料。 | 显示学习材料。有题卡时，题卡右侧更多菜单有「移动」。 | 学习材料加载失败且当前没有任何内容时，显示「加载失败」，无法从题卡菜单进入移动。 |
| P02 | 没有知识包或没有题卡 | 用户没有可打开的知识包，或打开的知识包里没有题卡。 | 缺少知识包，或知识包内没有题卡。 | 不发进入移动或执行移动的请求。 | 不能进入 D5，不显示 D5 搜索图标。空知识包保留原来的添加入口。 | 没有 D5 请求失败。 |
| P03 | 首页题卡进入移动 | 学习材料首页「题卡」区，点一张题卡右侧更多，再点「移动」。 | 当前知识包有题卡，这张题卡存在。 | 会发 `GET /v1/knowledge/deck-targets`。 | 底部出现 D4「移动题卡」，这张卡已选。D4 本身没有搜索图标。 | D4 仍打开，目标列表被清空，D4 没有单独失败文案。 |
| P04 | 全部题卡列表进入移动 | 学习材料中点「查看全部」，在全部题卡列表点一张题卡右侧更多，再点「移动」。 | 已进入题卡列表，这张题卡存在。 | 会发 `GET /v1/knowledge/deck-targets`。 | 与 P03 相同的 D4。列表顶部的「搜索题卡…」图标仍是原来的 22。 | 与 P03 失败相同。 |
| P05 | 收藏题卡进入移动 | 学习材料首页「收藏题卡」区，点一张收藏题卡右侧更多，再点「移动」。 | 当前知识包有收藏题卡。 | 会发 `GET /v1/knowledge/deck-targets`。 | 与 P03 相同的 D4。 | 与 P03 失败相同。 |
| P06 | D4 调整选择 | 已打开 D4，点「全选」，或点后面的题卡取消、补选。 | D4 已打开。 | 不发请求。 | 「已选 N」随勾选变化。后面的题卡没有遮罩，仍可点。 | 勾选没有请求失败。 |
| P07 | D4 未选时点移动 | 已打开 D4，取消全部题卡后尝试点「移动」。 | 已选为 0。 | 不发请求。 | 「移动」按钮不可用，停在 D4，不进入 D5。 | 没有请求失败。 |
| P08 | D4 关闭 | 已打开 D4，点关闭。 | D4 已打开。 | 不发请求。 | 回到学习材料首页，选择清空，题卡没有移动。 | 关闭没有请求失败。 |
| P09 | 进入 D5 并等待目标列表 | 已打开 D4，已选至少 1 张，点底部「移动」。 | 已选不为空。 | 会再发 `GET /v1/knowledge/deck-targets`。 | 先进入 D5，不等请求返回。显示「选择卡组」、「正在移动 N 张」和搜索框，搜索图标立即显示为新图标。请求返回前保留已有的目标列表；首次为空。 | 不适用。 |
| P10 | D5 目标列表加载成功 | 同 P09，目标列表请求成功。 | 已进入 D5。 | 使用 P09 发出的请求，不另发请求。 | 列出除当前知识包以外的目标卡组。搜索框左侧显示新图标，右侧为「搜索我的卡组」。 | 见 P11。 |
| P11 | D5 目标列表加载失败 | 同 P09，目标列表请求失败或超时。 | 已进入 D5。 | 使用 P09 发出的请求。 | 不适用。 | 仍停在 D5，目标列表清空。标题、提示、搜索框和新图标仍显示。现有实现没有单独失败文案，本轮不新增。用户可以关闭 D5。 |
| P12 | 没有可移动到的卡组 | 同 P09，请求成功，但只返回当前知识包或空列表。 | 已进入 D5。 | 使用 P09 发出的请求。 | D5 列表为空，搜索框和新图标仍显示。 | 该请求失败时见 P11。 |
| P13 | 点搜索框唤起键盘 | 已打开 D5，点「搜索我的卡组」输入框。 | D5 已打开。 | 不发请求。 | 输入框获得焦点并弹出键盘。新图标大小和笔画不变，图标本身没有单独点击动作。 | 不涉及请求失败。 |
| P14 | 搜索到目标卡组 | 已打开 D5，在搜索框输入关键字。 | D5 已打开，目标列表已有卡组。 | 不发请求，本地按标题过滤。 | 只显示标题包含该输入的目标卡组，当前知识包仍不显示。新图标保持大小、粗细和位置。 | 没有匹配时见 P15。 |
| P15 | 搜索无结果 | 已打开 D5，输入一个任何目标卡组标题都不包含的关键字，或在目标列表为空时输入。 | D5 已打开。 | 不发请求。 | 不适用。 | 没有匹配时列表为空，已选中的待移动题卡不变。搜索框保留输入内容，新图标仍显示。现有实现没有无结果文案，本轮不新增。 |
| P16 | 修改或清空搜索词 | 已打开 D5 并输入过内容，修改关键字或全部删掉。 | D5 已打开。 | 不发请求。 | 列表随输入更新。删空后恢复全部可移动目标。只输入空格时，Android 显示全部目标，iOS 按空格过滤，保持两端现有行为。新图标不变。 | 过滤没有请求失败。 |
| P17 | 滚动 D5 列表 | 已打开 D5，上下滑动弹层内容。 | D5 已打开。 | 不发请求。 | 弹层内容整体滚动。搜索框随内容移动，搜索图标不变形、不被裁掉，搜索词保留。 | 滚动没有请求失败。 |
| P18 | 选择目标卡组并移动成功 | 已打开 D5，从完整列表或搜索结果点一个目标卡组。 | 目标列表有可点卡组，已选至少 1 张题卡。 | 会发 `POST /v1/knowledge/packs/{packId}/practice-cards/moves`。成功后再刷新当前知识包的学习材料。 | D5 关闭，回到学习材料首页并刷新，选择清空。被移动的题卡不再出现在当前知识包。 | 移动失败见 P19；移动成功但刷新失败见 P20。 |
| P19 | 选择目标卡组但移动失败 | 同 P18，移动请求失败或超时。 | 点了一个目标卡组。 | 会发移动请求。 | 不适用。 | 停在 D5，已选题卡和当前搜索词保留，可再次点目标或关闭。新图标仍显示。现有实现没有单独失败文案，本轮不新增。 |
| P20 | 移动成功后刷新失败 | 同 P18，移动请求成功，随后刷新学习材料失败。 | 移动已成功。 | 会发移动请求和刷新请求。 | 不适用。 | D5 已关闭并回到学习材料，移动不会撤销。加载失败状态被记录；若本地已没有任何内容则显示「加载失败」，否则保留刷新前的本地内容。 |
| P21 | 关闭 D5 | 已打开 D5，点右上圆形关闭。 | D5 已打开，未完成移动。 | 不发请求。 | D5 关闭，回到学习材料首页，不回到 D4，选择清空。题卡没有移动。关闭按钮样式和位置不变。 | 关闭没有请求失败。 |
| P22 | 关闭后再次进入 D5 | 关闭 D5 或完成移动后，从题卡更多菜单重新走 P03、P04 或 P05，再到 D5。 | 当前知识包仍有题卡。 | 进入 D4 和进入 D5 时各发一次 `GET /v1/knowledge/deck-targets`。 | 再次显示 D5 和新图标。同一学习材料页面内，现有代码不会在关闭时清空 `deckQuery`，再次进入会沿用上次搜索词并按它过滤；离开并重建学习材料页面后为空。 | 目标列表失败时与 P11 相同。 |
| P23 | P7 选择父卡组 | 学习材料点「添加子卡组」，再点「位于：」一栏。 | 已打开学习材料。 | 会发 `GET /v1/knowledge/catalog/mine`。 | 打开 `pick-parent`。Android 的搜索图标仍是原来的 `search`，尺寸设置仍为 26，外观不变。iOS 当前这个弹层没有搜索框，保持原样。选一个卡组后回到添加子卡组。 | Android 和 iOS 都显示「加载失败」，搜索图标不因本轮改变。 |
| P24 | 题卡列表搜索 | 从学习材料进入全部题卡列表，在「搜索题卡…」输入关键字。 | 已进入学习材料。 | 输入不发请求，本地过滤。 | 搜索图标仍是原来的 `search`，尺寸设置仍为 22。 | 没有匹配的题卡时，保持现有列表表现和原图标。 |
| P25 | 其他移动入口 | 从学习材料的子卡组菜单移动整个卡组。 | 当前知识包有子卡组。 | Android 打开时不发请求，iOS 打开时会发 `GET /v1/knowledge/deck-targets`；选定目标后发 `POST /v1/knowledge/packs/{packId}/moves`。 | 原有卡组移动弹层保持不变。 | 保持该弹层现有失败表现。 |
| P26 | 不同屏幕宽度 | 在窄于 390、等于 390、宽于 390 或宽于 430 的手机或屏幕上进入 D5。 | 已进入 D5。 | 不因屏幕宽度另发请求。 | 沿用当前页面 scale，图形、笔画和内偏移一起缩放。内容宽超过 430 时按 430/390 封顶。换回设计单位后仍与稿一致。 | 不涉及请求失败。 |

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt`：D5 为第 874–910 行，只改第 881 行。第 877–887 行搜索框、第 888–909 行列表和移动请求保持不变。
- `apps/ios/Qlutch/Home/MaterialsLibrary.swift`：D5 为第 489–519 行，只改第 493 行。第 915–921 行 `move(to:)` 保持不变。
- `apps/android/app/src/main/assets/materials-bridge/search.png`、`apps/ios/Qlutch/MaterialsBridgeAssets/mb-search.png`：共享旧资源，保留原文件。
- `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt` 第 68 行 `BridgeImage`、`apps/ios/Qlutch/Home/MaterialsBridgeUI.swift` 第 4–22 行 `MaterialsBridgeArt` / `BridgeArt`：复用加载方式，不修改。
- 不改的搜索：Android 第 415 行和 iOS 第 117 行的题卡列表搜索；Android 第 917 行 `pick-parent` 的 P7 搜索。
- 入口：Android 第 290–297 行、第 1116–1127 行；iOS 第 800 行、第 685–687 行、第 931–936 行。
- 新增专用资源：`apps/android/app/src/main/assets/materials-bridge/search-move-target.png`、`apps/ios/Qlutch/MaterialsBridgeAssets/mb-search-move-target.png`。
- 缩放：Android `PackPage.kt` 传入 `publicContentScale`；iOS `PackPage.swift` 传入 `PublicScale.of`。控件内沿用传入的 scale。

## Tasks & Acceptance

**Execution:**
- [ ] `_bmad-output/plan-materials-d5-search-icon.md` -- 产品经理核对通过后，从当时的 origin/main 另开分支，只提交这一份计划文件；若 origin/main 已变化，先核对相关代码 -- 计划和第一笔代码分开提交。
- [ ] `apps/android/app/src/main/assets/materials-bridge/search-move-target.png`、`apps/ios/Qlutch/MaterialsBridgeAssets/mb-search-move-target.png` -- 按「打算怎么改」从 D5 SVG 生成两端相同的专用 PNG -- 使用稿面图形、笔画和颜色。
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt` -- 只替换 D5 第 881 行的资源名 -- 保留外框和布局。
- [ ] `apps/ios/Qlutch/Home/MaterialsLibrary.swift` -- 只替换 D5 第 493 行的资源名 -- 与 Android 一致，实现提交的父提交是计划提交。
- [ ] `apps/android/app/src/test/java/cn/com/qlutch/app/home/MaterialsD5SearchIconSpecTest.kt` -- 新增静态检查：两端专用图存在且字节一致；两端 D5 使用专用资源名；P7 和题卡列表仍使用原 `search`；检查专用图在 2.42 偏移处附近开始有图形 -- 防止误改共享搜索图标。

**Acceptance Criteria:**
- WHEN Android 或 iOS 打开 D5, the system shall 显示可见范围为 21.15×21.15 设计单位的搜索图形，位于 26×26 图标外框内，左、上偏移 2.42。
- WHEN D5 显示搜索图标, the system shall 使用 D5 SVG 的图形绘制，圆环笔画约 1.65、手柄约 1.63 设计单位，不再约为 3。
- WHEN D5 显示搜索图标, the system shall 使用填充色 `#5A687E`。
- WHEN D5 处于空搜索、有搜索结果、无搜索结果、加载失败或移动失败状态, the system shall 显示同一个新搜索图标。
- WHEN D5 打开, the system shall 保持搜索框外框距左 15、距右 16，列表色块距左 24。
- WHEN D5 打开, the system shall 保持关闭按钮现在的样式和位置。
- WHEN 用户打开 P7 选择卡组或题卡列表搜索, the system shall 显示原来的搜索图标。
- WHEN 用户搜索、清空、选择目标或关闭 D5, the system shall 保持现有请求和结果。

## Design Notes

- Bridge HTML 把整个 SVG 图片放进 21.15×21.15 的容器。SVG 自身画布是 22×22，路径在原生画布上占 21.1479×21.1479。若浏览器把带右侧和下侧空白的整张 22×22 画布再缩进 21.15，可见路径会变成约 20.33×20.33。
- 本计划把可见路径绘制为 21.15×21.15。依据是 Bridge HTML 给内部图形标注的宽高、分层数据 Vector 1826:40 的 21.1479×21.1479，以及产品经理明确的「内部图形 21.15×21.15」。不叠加第二次缩小。
- 两端各有 D5、题卡列表（Android 还有 P7）等搜索调用点，但只有 D5 要对这张稿。保留各调用点原来的写法，只在 D5 换成专用资源，不合并成公共组件。
- 风险为 low：只替换一个静态图标，不改数据和交互。

## Verification

- Android：编译通过，并运行 `./gradlew :app:testDebugUnitTest --tests cn.com.qlutch.app.home.MaterialsD5SearchIconSpecTest --tests cn.com.qlutch.app.home.MaterialsImportSheetSpecTest --tests cn.com.qlutch.app.home.MaterialsLibrarySessionSpecTest`（在 `apps/android` 执行）。
- iOS：编译通过。
- 静态检查：两端新增 PNG 相同；按 26 设计单位换算，可见图形约 21.15×21.15，左上偏移约 2.42，圆环笔画约 1.65。检查 git diff，确认共享 search 资源、其他搜索调用点、搜索框、列表和关闭按钮没有改动。
- 构建产物放到 `~/Library/Caches/qlutch-build`，结束后删除本次目录。
- 不做界面自测，不截图，不写自测回执。界面由辉手动测试。
- 核对通过并实现后停在 built，本地提交，不自动推送。评审由产品经理填写后再按授权合并。

## 评审

结论：通过。
必改：无。
建议：Android 指定单元测试里 MaterialsImportSheetSpecTest.magicImportChoicesUseSheetLocalArtAndFixedLayout 失败，这次改动没有改这个用例读取的导入选择布局。iOS 未做真机核对。

## Implementation Notes

## Plan Change Log

## Review Triage Log
