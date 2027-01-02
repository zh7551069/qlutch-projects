---
title: 'D5搜索图标与占位文字位置'
type: bugfix
ticket: ''
created: '2027-01-02'
status: draft
baseline_revision: '796c6d7ee392cc039eb239da690fab589c1093a7'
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
---

# 计划 · D5搜索图标与占位文字位置（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。华为覆盖安装 0.1.142 (242) 后，D5 搜索图标粗细已对上分层稿，同一搜索框里的图标和占位文字仍比稿面偏左。
- 本轮：只交仓库外的计划草稿，供产品经理核对。核对通过前不提交、不改代码、不合 main、不部署、不打包。
- 基线：已 fetch，origin/main 为 `796c6d7ee392cc039eb239da690fab589c1093a7`。下文行号均来自该提交，用 git show / git grep 读取，不切主仓检出。
- 范围：Android 与 iOS 的 D5 移动目标选择（`screen == "move-target"`）搜索框内部左侧留白，以及搜索图标与文字之间的间距。不做鸿蒙。
- 对照上一版：`/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · D5搜索图标与占位文字位置（草稿 · 2027-01-02）.md.bak-b7c4d87148421c27568e1e9b2d3bb89e`。更早的已合入计划为仓库内 `_bmad-output/plan-materials-d5-search-icon.md`（D5 搜索图标粗细）。
- 锁定：D5 专用搜索图标及其粗细、颜色，搜索框外侧左 15、右 16，搜索框内部右侧 16，列表色块左边距 24，关闭按钮。
- 开放：D5 搜索框内部左侧留白从 16 改为 20，图标与文字之间的间距从 10 改为 11。占位文字和输入文字整体右移 5。

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** D5 搜索框内的搜索图标和占位文字在真机上比分层稿偏左。

**Approach:** Android 与 iOS 把 D5 搜索框内部左侧留白从 16 改到 20 设计单位，并把图标与文字之间的间距从 10 改到 11。26×26 图标框距搜索框左缘为 20，占位文字和输入文字的文字框距搜索框左缘为 20 + 26 + 11 = 57。

## Boundaries & Constraints

**Always:** Android 与 iOS 同时修改。样式以 D5 Bridge 为准，对照分层页 1738:1918 的 D5 移动目标选择 1748:2220。沿用现有缩放系数 min(内容宽, 430) / 390，只换算一次。使用横向排列和容器内边距保持布局。保持中文文案、搜索、移动和关闭行为。

**Never:** 不使用预览页 1737:2。不改专用图标 `search-move-target`、图标尺寸和图标内偏移，不改共享 `search`。不改 P7 选择卡组（添加子卡组时的 `pick-parent`）和题卡列表搜索。不改搜索框外侧左 15、右 16，不给整个 D5 容器加左右内边距。不改色块左边距 24 和关闭按钮。不改占位文字的字号、颜色和文案，不给图标或文字另加偏移。不改接口、请求时机或状态逻辑。不动关闭按钮分支 `cursor/materials-close-button-style-20270102`。

</frozen-after-approval>

## 设计依据

- Bridge：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/export/D5/code/index.html`（md5 `ce577b17070de2ee43e81f62422ea8e0`）和同目录 `styles.css`（md5 `147100e60fff296bac5192df98e01e50`）。
- 搜索框 `searchfield`（1826:38）left 15、top 107、宽 359、高 55，白色背景，内描边 1，不占据内容空间。
- 搜索图标框 `searchicon`（1826:39）left 35、top 121，26×26。35 − 15 = **20**。内部 SVG 在图标框内 left 2.42，宽高 21.15×21.15，所以可见图形左缘距搜索框为 20 + 2.42 = 22.42。
- 占位文字 `searchplaceholder`（1826:41）left 72、top 125。72 − 15 = **57**。图标框右缘到占位文字框为 72 − 35 − 26 = 11。
- 本地 `export/D5/composition.json` 的 D5 1748:2220 数据与上述坐标一致。占位文字的实际绘制左缘为 72.909，距搜索框左缘约 57.91。
- 截图：`/Users/zenghui/qlutch-device-review/d5-search-0142/d5.png`，华为 0.1.142 (242)，1260×2720。按 1260/390 换算，搜索框左缘约在像素 48，图标可见左缘约 108，占位文字可见左缘约 219，即分别距搜索框左缘 18.57 和 52.93，与产品记录一致。

## 现状与根因 · origin/main 796c6d7e

已读取基线代码核对：

- **Android** `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt`：D5 从第 874 行开始。第 877–887 行是搜索框 Row。第 878 行依次为：外侧 `padding(start = bridgeDp(15f, scale), end = bridgeDp(16f, scale))`、填满宽度、高度 55、圆角裁剪、背景、内描边，最后是内部 `.padding(horizontal = bridgeDp(16f, scale))`。内部留白在背景之后，Android 描边不挤占内容，因此图标框距搜索框左缘为 16，输入框到搜索框右缘的内部留白也是 16。
- Android 第 881 行为 `BridgeImage("search-move-target", Modifier.size(bridgeDp(26f, scale)))`，第 882 行为宽度 10 的 Spacer，第 883–886 行为 BasicTextField，占位文字和输入框叠放在同一位置。
- **iOS** `apps/ios/Qlutch/Home/MaterialsLibrary.swift`：D5 从第 489 行开始。第 492–495 行是 HStack，间距 10，内含 26×26 的 `BridgeArt(name: "search-move-target")` 和 TextField「搜索我的卡组」。第 496 行为内部 `.padding(.horizontal, bridgePx(16, scale))`，之后第 497–500 行设置高度、背景、描边和裁剪，第 501–502 行是外侧 leading 15、trailing 16。因此 iOS 图标框同样距搜索框左缘 16。
- 两端 D5 所在的可滚动容器（Android 第 710–713 行，iOS 从第 333–334 行开始，容器修饰在第 664–669 行）没有给 D5 加左右内边距。
- 根因：两端都把 D5 内部左侧留白设为 16，比 Bridge 少 4，图标因此偏左 4。图标与文字之间的间距为 10，比 Bridge 少 1，占位文字和输入文字因此共偏左 5。已核对 796c6d7e，间距所在行是 Android 第 882 行和 iOS 第 492 行。
- 相同写法但不是 D5 的位置：Android P7 第 914、918 行，Android 题卡列表第 412、416 行，iOS 题卡列表第 116、120 行，都不能改。

## 打算怎么改

1. **Android** 改第 878 行末尾的内部留白：
   - 现在：`.padding(horizontal = bridgeDp(16f, scale))`
   - 改为：`.padding(start = bridgeDp(20f, scale), end = bridgeDp(16f, scale))`
   - Android 第 882 行间距：`Spacer(Modifier.width(bridgeDp(10f, scale)))` 改为 `Spacer(Modifier.width(bridgeDp(11f, scale)))`。
2. **iOS** 改第 496 行的内部留白，保留在背景修饰之前：
   - 现在：`.padding(.horizontal, bridgePx(16, scale))`
   - 改为：`.padding(EdgeInsets(top: 0, leading: bridgePx(20, scale), bottom: 0, trailing: bridgePx(16, scale)))`
   - iOS 第 492 行间距：`HStack(spacing: bridgePx(10, scale)) {` 改为 `HStack(spacing: bridgePx(11, scale)) {`。
3. 两端搜索框结构保持横向、垂直居中：搜索框撑满外侧留白后的宽度，高 55。图标占 26×26，图标与文字间距 11，输入框占剩余宽度，右侧内部留白 16。输入框可用宽度因此减少 5，由弹性宽度自然吸收。不使用绝对定位，不再给图标或文字额外加偏移。
4. 不新增、不修改公共组件，不更新公共组件目录和组件索引。

| 位置（距搜索框左缘，设计单位） | 现在 | 改后 | Bridge / 稿面 |
| --- | --- | --- | --- |
| 图标框 | 16 | 20 | 20 |
| 图标与文字间距 | 10 | 11 | 11 |
| 文字框 | 52（16 + 26 + 10） | 57（20 + 26 + 11） | 57 |
| 截图中图标可见左缘 | 18.57 | 预计 22.57 | 产品记录约 22；Bridge 计算 22.42 |
| 截图中占位文字可见左缘 | 52.93 | 预计 57.93 | 产品记录约 58；Bridge 文字框为 57 |

截图改后预计值是推算，尚未真机测量：图标按华为截图测量值右移 4，占位文字右移 5。实际可见文字边缘包含字侧留白。验收以布局位置为准：图标框距搜索框左缘 20，图标与文字间距 11，占位文字和输入文字的文字框距搜索框左缘 57。

## 用户路径

以下路径适用于 Android 和 iOS，差异处单独注明。数值均为设计单位。所有 D5 状态下，搜索框外框保持左 15、右 16，列表色块或「子」保持左 24，关闭按钮保持现状。「新位置」指 D5 图标框距搜索框左缘 20，图标与文字间距 11，占位文字和输入文字的文字框距搜索框左缘 57（20 + 26 + 11）。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 进入学习材料 | 从知识包详情进入「学习材料」。 | 已登录，已有知识包。 | 会请求当前知识包的收藏题卡、子卡组、课程、题卡和材料，题卡有后续页时继续请求。 | 先显示骨架屏，再显示学习材料。有题卡时，题卡右侧更多菜单有「移动」。 | 本地没有任何内容时显示「加载失败」，无法进入 D4 或 D5。已有本地内容时保留原内容，上方显示「加载失败」（Android），iOS 此时不显示该文案。 |
| P02 | 没有知识包或没有题卡 | 用户没有可打开的知识包，或打开的知识包里没有题卡。 | 缺少知识包，或知识包内没有题卡。 | 不发进入移动或执行移动的请求；进入已有空知识包的学习材料时仍加载该页内容。 | 不能进入 D5，不显示 D5 搜索框。空知识包保留原来的添加入口。 | 没有 D5 请求失败。 |
| P03 | 首页题卡进入移动 | 学习材料首页「题卡」区，点一张题卡右侧更多，再点「移动」。 | 当前知识包有题卡，这张题卡存在。 | 会发 GET /v1/knowledge/deck-targets。 | 底部出现 D4「移动题卡」，这张卡已选。D4 没有搜索框。 | D4 仍打开，目标列表清空，D4 没有单独失败文案。 |
| P04 | 全部题卡列表进入移动 | 学习材料点「查看全部」，在全部题卡列表点一张题卡右侧更多，再点「移动」。 | 已进入题卡列表，这张题卡存在。 | 会发 GET /v1/knowledge/deck-targets。 | 与 P03 相同的 D4。列表顶部「搜索题卡…」的内部左右留白仍为 16。 | 与 P03 失败相同。 |
| P05 | 收藏题卡进入移动 | 学习材料首页「收藏题卡」区，点一张收藏题卡右侧更多，再点「移动」。 | 当前知识包有收藏题卡。 | 会发 GET /v1/knowledge/deck-targets。 | 与 P03 相同的 D4。 | 与 P03 失败相同。 |
| P06 | D4 调整选择 | 已打开 D4，点「全选」，或点后面的题卡取消、补选。 | D4 已打开。 | 不发请求。 | 「已选 N」随勾选变化。后面的题卡没有遮罩，仍可点。 | 勾选没有请求失败。 |
| P07 | D4 未选时尝试移动 | 已打开 D4，取消全部题卡后尝试点「移动」。 | 已选为 0。 | 不发请求。 | 「移动」按钮不可用，停在 D4，不进入 D5。 | 没有请求失败。 |
| P08 | 关闭 D4 | 已打开 D4，点关闭。 | D4 已打开。 | 不发请求。 | 回到学习材料首页，选择清空。题卡没有移动，不显示 D5。 | 关闭没有请求失败。 |
| P09 | 进入 D5 并等待目标列表 | 已打开 D4，已选至少 1 张，点底部「移动」。 | 已选不为空，当前知识包存在。 | 会再发 GET /v1/knowledge/deck-targets。 | 立即进入 D5「选择卡组」，显示「正在移动 N 张」和搜索框，从第一帧起就是框内左 20，图标与文字间距 11。搜索词为空时显示占位文字「搜索我的卡组」，文字框距搜索框左缘 57。请求返回前保留已有目标列表，首次为空。 | 不适用，请求失败见 P11。 |
| P10 | D5 目标列表加载成功 | 同 P09，目标列表请求成功。 | 已进入 D5。 | 使用 P09 的请求，不另发请求。 | 列出除当前知识包以外的目标卡组。图标框距搜索框左缘 20，图标与文字间距 11，占位文字「搜索我的卡组」的文字框距左缘 57。 | 见 P11。 |
| P11 | D5 目标列表加载失败 | 同 P09，目标列表请求失败或超时。 | 已进入 D5。 | 使用 P09 的请求。 | 不适用。 | 停在 D5，目标列表清空。标题、提示和搜索框仍显示，搜索框内图标和占位文字仍在新位置。图标框距左 20，图标与文字间距 11，文字框距左 57。无单独失败文案。用户可关闭 D5。 |
| P12 | 没有可移动到的卡组 | 同 P09，请求成功，但只返回当前知识包或空列表。 | 已进入 D5。 | 使用 P09 的请求。 | D5 列表为空，搜索框内图标和文字仍在新位置：图标框距左 20，图标与文字间距 11，文字框距左 57。用户只能关闭 D5。 | 该请求失败时见 P11。 |
| P13 | 点搜索框唤起键盘 | 已打开 D5，点「搜索我的卡组」输入框。 | D5 已打开。 | 不发请求。 | 输入框获得焦点并弹出键盘。光标和占位文字的起点距搜索框左缘 57，图标框距左缘 20，两者间距 11。图标没有单独点击动作。 | 不涉及请求失败。 |
| P14 | 搜索到目标卡组 | 已打开 D5，输入关键字。 | D5 已打开，目标列表已有卡组。 | 不发请求，本地按标题过滤。 | 占位文字消失，输入内容的文字框同样距搜索框左缘 57，与图标间距 11。只显示标题包含该输入的目标卡组，当前知识包不显示。图标仍距左 20。 | 没有匹配时见 P15。 |
| P15 | 搜索无结果 | 已打开 D5，输入任何目标卡组标题都不包含的关键字，或在空列表时输入。 | D5 已打开。 | 不发请求。 | 不适用。 | 列表为空，待移动题卡的选择不变。搜索框保留输入内容，图标和输入内容保持新位置。图标框距左 20，图标与文字间距 11，文字框距左 57。无单独的无结果文案。 |
| P16 | 修改或清空搜索词 | 已打开 D5 并输入过内容，修改关键字或全部删掉。 | D5 已打开。 | 不发请求。 | 列表随输入更新。删空后恢复全部可移动目标，占位文字在文字框距左 57 处重新显示，与图标间距 11。只输入空格时，Android 显示全部目标和占位文字，iOS 按空格过滤且不显示占位文字，保持两端现有行为。 | 过滤没有请求失败。 |
| P17 | 输入较长搜索词 | 已打开 D5，输入超过输入框宽度的文字。 | D5 已打开。 | 不发请求。 | 输入框沿用现有的横向滚动。图标框仍距左 20，图标与输入框间距仍为 11，输入框起点距左 57，文字不越过搜索框右侧 16 的内部留白。 | 过滤没有请求失败。 |
| P18 | 滚动 D5 列表 | 已打开 D5，上下滑动弹层内容。 | D5 已打开。 | 不发请求。 | 弹层内容整体滚动，搜索框随内容移动，框内横向位置不变：图标框距左 20，间距 11，文字框距左 57。搜索词保留。 | 滚动没有请求失败。 |
| P19 | 选择目标卡组并移动成功 | 已打开 D5，从完整列表或搜索结果点一个目标卡组。 | 目标列表有可点卡组，已选至少 1 张题卡。 | 会发 POST /v1/knowledge/packs/{packId}/practice-cards/moves，成功后刷新学习材料。 | D5 关闭，回到学习材料首页并刷新，选择清空。刷新后被移动的题卡不再出现在当前知识包。 | 移动失败见 P20；移动成功但刷新失败见 P21。 |
| P20 | 选择目标卡组但移动失败 | 同 P19，移动请求失败或超时。 | 点了一个目标卡组。 | 会发移动请求。 | 不适用。 | 停在 D5，已选题卡和搜索词保留，搜索框内仍是新位置。可再次点目标或关闭。图标框距左 20，图标与文字间距 11，文字框距左 57。无单独失败文案。 |
| P21 | 移动成功后刷新失败 | 同 P19，移动成功，随后刷新学习材料失败。 | 移动已成功。 | 会发移动请求和刷新请求。 | 不适用。 | D5 已关闭并回到学习材料，移动不撤销。本地保留刷新前的内容；Android 显示「加载失败」。iOS 仅在本地没有任何内容时显示「加载失败」。 |
| P22 | 关闭 D5 | 已打开 D5，点右上圆形关闭。 | D5 已打开，未完成移动。 | 不发请求。 | 回到学习材料首页，不回到 D4，选择清空。题卡没有移动。关闭按钮样式和位置不变。 | 关闭没有请求失败。 |
| P23 | 关闭后再次进入 D5 | 关闭 D5 或完成移动后，从题卡更多菜单重新走 P03、P04 或 P05，再到 D5。 | 当前知识包仍有题卡。 | 进入 D4 和进入 D5 时各发一次 GET /v1/knowledge/deck-targets。 | 再次显示 D5 搜索框，图标框距左 20，图标与文字间距 11，文字框距左 57。同一学习材料页面内，关闭时不清空 deckQuery，再次进入沿用上次搜索词；离开并重建学习材料页面后为空，显示占位文字。 | 目标列表失败时与 P11 相同。 |
| P24 | P7 选择父卡组 | 学习材料点「添加子卡组」，再点「位于：」一栏。 | 已打开学习材料。 | 会发 GET /v1/knowledge/catalog/mine。 | 打开 pick-parent。Android 的搜索框内部左右留白仍为 16，图标与文字间距仍为 10，图标仍是原来的 search。iOS 这个弹层没有搜索框。选一个卡组后回到添加子卡组。 | 两端都显示「加载失败」，搜索框不变。 |
| P25 | 题卡列表搜索 | 从学习材料进入全部题卡列表，在「搜索题卡…」输入关键字。 | 已进入学习材料。 | 输入不发请求，本地过滤。 | 两端搜索框内部左右留白仍为 16，图标与文字间距仍为 10，图标仍是原来的 search，尺寸设置仍为 22。 | 没有匹配的题卡时，保持现有列表表现和原搜索框。 |
| P26 | 移动整个子卡组 | 从学习材料的子卡组菜单移动整个卡组。 | 当前知识包有子卡组。 | Android 打开时不发请求，iOS 打开时会发 GET /v1/knowledge/deck-targets；选定目标后发 POST /v1/knowledge/packs/{packId}/moves。 | 原有卡组移动弹层保持不变。 | 保持该弹层现有失败表现。 |
| P27 | 不同屏幕宽度 | 在窄于 390、等于 390、宽于 390 或宽于 430 的屏幕上进入 D5。 | 已进入 D5。 | 不因屏幕宽度另发请求。 | 左内边距 20 和图标与文字间距 11 沿用当前页面 scale，只换算一次，换回设计单位后文字框距左 57；内容宽超过 430 时按 430/390 封顶。图标、文字和框内其他间距一起缩放。 | 不涉及请求失败。 |

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt`：D5 为第 874–910 行，搜索框为第 877–887 行，只改第 878 行末尾内部留白和第 882 行图标与文字间距。第 888–909 行列表和移动请求不变。
- `apps/ios/Qlutch/Home/MaterialsLibrary.swift`：D5 为第 489–519 行，搜索框为第 492–502 行，只改第 492 行图标与文字间距和第 496 行内部留白。第 503–516 行列表和第 915–921 行 `move(to:)` 不变。
- 入口：Android 第 290–297 行、第 1111–1127 行；iOS 第 800 行、第 677–688 行、第 931–936 行。
- 不改的搜索：Android 第 411–420 行和 iOS 第 116–122 行的题卡列表搜索；Android 第 913–921 行的 P7 搜索。
- 不改的图标：`apps/android/app/src/main/assets/materials-bridge/search-move-target.png`、`apps/ios/Qlutch/MaterialsBridgeAssets/mb-search-move-target.png`，两端当前为同一 blob `8167c1e6ee122d2be5a209f5564fd1e38794e314`。
- 缩放：Android `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt` 第 61 行 `bridgeDp`，iOS `apps/ios/Qlutch/Home/MaterialsBridgeUI.swift` 第 24 行 `bridgePx`，都只乘一次传入的 scale。
- 测试：`apps/android/app/src/test/java/cn/com/qlutch/app/home/MaterialsD5SearchIconSpecTest.kt` 检查两端专用图标，不检查内部留白。

## Tasks & Acceptance

**Execution:**
- [ ] `_bmad-output/plan-materials-d5-search-position.md` -- 产品经理核对通过后，从当时的 origin/main 另开分支，只提交这一份计划文件；若 origin/main 已变化，先按 Code Map 核对相关代码和行号 -- 计划和第一笔代码分开提交，计划提交的父提交是当时的 origin/main。
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt` -- 只把 D5 内部左侧留白改为 20、图标与文字间距改为 11，右侧保持 16 -- Android 对齐 Bridge。
- [ ] `apps/ios/Qlutch/Home/MaterialsLibrary.swift` -- 只把 D5 内部左侧留白改为 20、图标与文字间距改为 11，右侧保持 16 -- 与 Android 一致，实现提交的父提交是计划提交。
- [ ] `apps/android/app/src/test/java/cn/com/qlutch/app/home/MaterialsD5SearchIconSpecTest.kt` -- 实现提交中新增一项静态检查：两端 D5 内部左侧 20、右侧 16；外侧左 15、右 16；图标与文字间距 11；P7 和题卡列表搜索的内部留白仍为 16，图标与文字间距仍为 10 -- 防止改错搜索框或改动外侧间距。

**Acceptance Criteria:**
- WHEN Android 或 iOS 打开 D5, the system shall 让 26×26 搜索图标框距搜索框左缘为 20 设计单位。
- WHEN D5 显示占位文字或输入文字, the system shall 让图标与文字间距为 11 设计单位，文字框距搜索框左缘为 57 设计单位，比现在右移 5，字号、颜色和文案不变。
- WHEN D5 显示搜索图标, the system shall 继续使用当前专用图标，大小、粗细和颜色不变。
- WHEN D5 打开, the system shall 保持搜索框外侧左 15、右 16，内部右侧 16，列表色块或「子」左 24，以及关闭按钮现状。
- WHEN 用户打开 P7 或题卡列表搜索, the system shall 显示原来的搜索框和图标。
- WHEN 用户搜索、清空、选择目标或关闭 D5, the system shall 保持现有请求和结果。

## Design Notes

- 风险为 low：两端各改两行布局，不改数据和交互。
- 关闭按钮分支改动同一个 MaterialsLibrary 文件。本轮另开独立分支，不写入该分支。若关闭按钮先合入 main，提交计划前重新核对行号，并保留已合入的关闭按钮改动。

## Verification

- Android：在 `apps/android` 编译，并运行 `./gradlew :app:testDebugUnitTest --tests cn.com.qlutch.app.home.MaterialsD5SearchIconSpecTest --tests cn.com.qlutch.app.home.MaterialsLibrarySessionSpecTest`。
- iOS：编译通过。
- 静态检查：检查 git diff，确认生产代码只有两端 D5 各两行改动，图标资源和公共组件没有改动。
- 构建产物放到 `~/Library/Caches/qlutch-build`，结束后删除本次目录。
- 不做界面自测，不截图，不写自测回执。界面由辉手动测试。
- 核对通过并实现后停在 built，本地提交，不自动推送。评审由产品经理填写后再按授权合并。

## 评审

结论：通过。
必改：无。
建议：位置要等装到华为后再量。iOS 未做真机核对。

## Implementation Notes

## Plan Change Log

## Review Triage Log
