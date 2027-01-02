---
title: 'D3删除卡片 D4移动卡片选择 D5移动目标选择'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '94ad71bccc07175ad70258aba2f4cb62fd004d6d'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/export/D3/code/index.html'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/export/D4/code/index.html'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/export/D5/code/index.html'
---

# 计划 · D3删除卡片 D4移动卡片选择 D5移动目标选择（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。依据设计师figma ask-5ztndu。辉点名修复知识包详情学习材料 D3 删除卡片、D4 移动卡片选择、D5 移动目标选择与分层稿的结构差异。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不提交计划，不改代码，不合 main，不部署，不打包，不做界面自测或截图回执。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：origin/main 94ad71bccc07175ad70258aba2f4cb62fd004d6d。已 fetch。看代码只用 git show / git grep 看 origin/main，不 checkout、不 revert、不提交、不清理主仓未提交改动。
- 范围：Android 与 iOS 都改。不做鸿蒙。只改这三页的关闭位置与关闭外形、D4 移动按钮左侧图标、D5 标题、提示、搜索的上下顺序和提示对齐。中文文案保持，不改回 Bridge 里的英文。
- 评审栏：留给产品经理另写。本稿不写自评当作评审。

## 设计依据

样式以 Bridge HTML 为准，不调用 Figma Dev，不在线取 Figma 样式，不用截图估样式。对照分层页 1738:1918 导出的这三帧，不用同名预览页 1737:2。

- D3 删除卡片 1748:2192：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/export/D3/code/index.html`
- D4 移动卡片选择 1748:2207：同目录 `export/D4/code/index.html`
- D5 移动目标选择 1748:2220：同目录 `export/D5/code/index.html`
- 并排图只用来确认真机差异，不作为尺寸来源：
  - `/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/D3-side-by-side.png`
  - `/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/D4-side-by-side.png`
  - `/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D3D5删除与移动-20270102/D5-side-by-side.png`

Bridge 文案是英文。应用已定中文，继续用：

| 页面 | Bridge 英文 | 应用中文，保持 |
| --- | --- | --- |
| D3 | Delete cards | 删除题卡 |
| D4 | Move cards | 移动题卡 |
| D5 | Select deck | 选择卡组 |
| D3 / D4 | 1 selected | 已选 1 |
| D3 / D4 | Select all | 全选 |
| D3 | Delete | 删除 |
| D4 | Move | 移动 |
| D5 | Search my decks | 搜索我的卡组 |
| D5 | Moving 1 card | 正在移动 1 张 |

### D3 删除卡片

- 底部弹层 Sheet 1822:87：left 0，top 599，390×245，上圆角 28。
- 标题 SheetTitle 1822:88：left 140，top 628，17 半粗，#0F1729。界面文案是「删除题卡」。
- 关闭圆 CloseBtn 1822:89：left 334，top 616，36×36。相对弹层顶 17，距屏幕右缘 20。圆填充 #F6F6F7，资源 `svgs/1hlbxuy.svg`。
- 关闭叉 CloseIcon 1823:3：left 344，top 626，16×16，叉图形约 10.5×10.5，颜色 #111827，资源 `svgs/j5qkiv.svg`。
- 删除按钮已有左侧垃圾桶图标，本轮不改删除按钮。

### D4 移动卡片选择

- 底部弹层 Sheet 1824:86：left 0，top 599，390×245，上圆角 28。
- 标题 SheetTitle 1824:87：left 146，top 628。界面文案是「移动题卡」。
- 关闭圆 CloseBtn 1824:88：left 334，top 616，36×36，与 D3 相同，浅灰圆 #F6F6F7 加叉。叉 CloseIcon 1824:95：left 344，top 626，16×16。
- 移动按钮 MoveBtn 1824:91：left 16，top 735，358×51，底色 #0F1729。
- 移动图标 MoveIcon 1824:113：left 150，top 749，22×22，在「Move」文字左侧。由三段白色描边组成，描边宽 1.7：
  - `svgs/1angjyv.svg`，框内 left 0.98 top 11.07，9.03×1.7
  - `svgs/qqnjcw.svg`，框内 left 0.98 top 1.9，20.03×17.28
  - `svgs/pupibu.svg`，框内 left 5.57 top 8.32，4.45×7.2
- 这三段与题卡更多菜单里的 card-move 路径相同，但是白色。菜单里的 card-move 描边是 #1F2938，不能把深色菜单图标直接放到深色按钮上。

### D5 移动目标选择

- 弹层 Sheet 1826:22：left 0，top 40，390×802，上圆角 28。
- 从上到下：标题、标题下居中提示、再搜索。
- 标题 Title 1826:34：left 143，top 62，104×22，18 粗体，#000007。界面文案是「选择卡组」。
- 提示「Moving 1 card」1826:55：left 152，top 86，87×16，13 中等，#5C6878，在标题下方、搜索上方，水平居中。界面文案是「正在移动 1 张」，数量随已选张数变化。
- 搜索框 SearchField 1826:38：left 15，top 107，359×55。
- 关闭圆 CloseCircle 1826:35：left 332，top 49，42×42。相对弹层顶 9，距屏幕右缘 16。白底，描边 #ECEDF0，资源 `svgs/ufn16q.svg`。
- 关闭叉 CloseXBold 1826:53：left 344，top 61，18×18，叉图形约 11.82×11.82，颜色 #111420，资源 `svgs/tyi43l.svg`。

## 现状 · origin/main 94ad71bc

三页都在学习材料库页面里，用 `screen` 切换。

### Android

文件：`apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt`

- 进入：`openCardMenuAction` 第 267 行。更多菜单第 4 项「移动」（index 3）把当前卡放入 `selected`，`screen = "move"`，并请求 `GET /v1/knowledge/deck-targets`。第 5 项「删除」（index 4）把当前卡放入 `selected`，`screen = "delete"`，打开删除弹层本身不发请求。
- D3：`screen == "delete"`，第 1115–1134 行。标题行是 `BridgeSheetHeader("删除题卡", …)`，第 1120 行。关闭回到 `screen = "home"` 并清空选择。下面是「已选 N」和「全选」。删除按钮是 `BridgePrimaryButton("删除", …, icon = "trash")`，第 1125 行，已有左侧垃圾桶。确认后 `POST /v1/knowledge/packs/$packId/practice-cards/deletes`。成功才回首页、清空选择并刷新。失败不改 screen，停在删除弹层，没有单独失败文案。
- D4：`screen == "move"`，第 1096–1113 行。标题行是 `BridgeSheetHeader("移动题卡", …)`，第 1101 行。移动按钮是 `BridgePrimaryButton("移动", …)`，第 1106 行，没有传 icon，所以只有文字。点移动后 `screen = "move-target"`，并再次请求 `GET /v1/knowledge/deck-targets`。
- D5：`screen == "move-target"`，第 874–910 行。顺序是：第 875 行 `BridgeSheetHeader("选择卡组", …)`，然后搜索框「搜索我的卡组」，然后第 887 行 `Text("正在移动 " + selected.size + " 张")`。这个 Text 没有居中，落在搜索下面并靠左。关闭回到首页并清空选择，不回到 D4。点某个目标后 `POST /v1/knowledge/packs/$packId/practice-cards/moves`。成功才回首页、清空选择并刷新。失败停在 D5。目标列表请求失败时 `decks` 为空列表，弹层仍在。
- 选择态：`screen == "delete"` 或 `"move"` 时，第 397–402 行在弹层后面列出题卡，点卡片切换选中。

共用标题行：`apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt` 的 `BridgeSheetHeader`，第 341–360 行。它先放左侧 `BridgeCircleButton(scale, leading, 42f)`，默认 `leading = "close"`，中间标题居中，右侧是 42 的空白。`BridgeCircleButton` 第 87–120 行把 `icon == "close"` 画成透明底上的裸叉，注释写明按导入弹框做成无圆底。所以 D3、D4、D5 的关闭都在左侧，而且是没有圆框的叉。

`BridgePrimaryButton` 第 124–151 行已支持可选 `icon`，图标在文字左侧，但走 `BridgeImage` 位图。card-move 是矢量路径，不能直接把 `"card-move"` 当作这个 icon 名。

### iOS

文件：`apps/ios/Qlutch/Home/MaterialsLibrary.swift`

- 进入：`openCardMenu` 第 786–793 行。index 3 移动：`selected = [card.id]`，`screen = "move"`，`loadDecks()`。其余删除：`selected = [card.id]`，`screen = "delete"`。
- D3：`screen == "delete"`，第 686–700 行。`BridgeSheetHeader(title: "删除题卡", …)` 第 688 行。删除按钮带 `icon: "trash"`，第 694 行。`deleteSelected()` 第 914–919 行，成功才回首页。
- D4：`screen == "move"`，第 668–685 行。`BridgeSheetHeader(title: "移动题卡", …)` 第 670 行。`BridgePrimaryButton(label: "移动", …)` 第 676 行，没有 icon。点移动后进入 `move-target` 并 `loadDecks()`。
- D5：`screen == "move-target"`，第 489–516 行。顺序是第 490 行标题行、搜索框、第 500 行 `Text("正在移动 \(selected.count) 张")`。外层 `VStack(alignment: .leading)`，所以提示在搜索下面靠左。`move(to:)` 第 906–911 行，成功才回首页。`loadDecks()` 第 922–926 行，失败时 `decks = []`。
- 选择态：第 103–107 行，删除或移动时在后面列出可勾选题卡。

共用标题行：`apps/ios/Qlutch/Home/MaterialsBridgeUI.swift` 的 `BridgeSheetHeader`，第 212–224 行。左侧关闭，中间标题，右侧 42 空白。`BridgeCircleButton` 第 34–63 行同样把 close 画成透明底裸叉。

`BridgePrimaryButton` 第 66–96 行的可选 icon 也走 `BridgeArt` 位图，不能直接显示 card-move 矢量。

### 共用关闭不能整体改到右侧

`BridgeSheetHeader` 还用于这些不在本轮范围的弹层，默认仍是左侧裸叉：

- Android `MaterialsLibrary.kt`：「选择卡组」第 912 行、「添加子卡组」第 954 行、卡组「编辑」第 1058 行、卡组移动「选择卡组」第 1076 行。D5 自己在第 875 行。
- Android `MaterialsImportFlow.kt`：「选择卡组」第 518 行、「从笔记导入」第 600 行。
- iOS `MaterialsLibrary.swift`：第 518、548、623、640 行，以及 D5 第 490 行。
- iOS `MaterialsImportFlow.swift`：第 482、516 行。

因此不能改 `BridgeSheetHeader` 的默认左右，也不能改 `BridgeCircleButton` 里 close 的默认裸叉。否则导入、子卡组、卡组编辑和卡组移动的关闭会一起变。

## 打算怎么改

只改结构，不改中文文案，不改删除、移动、搜索和关闭后的现有流程。

1. D3、D4 关闭从左侧改到标题行右上。标题继续居中，左侧用与右侧关闭同宽的空白占位。
2. D3、D4 稿面右上关闭是 36×36 浅灰圆 #F6F6F7 加叉，不是裸叉。真机左侧现在是裸叉。本轮移到右上时，按这颗浅灰圆加叉来做，避免只换边后仍是裸叉。叉外框 16×16。这是对照分层稿关闭外形得出的，派工原文对 D3、D4 只写了改到右上；若产品核对认为 D3、D4 只换边、保留裸叉，以核对结论为准。
3. D4 底部「移动」按钮在文字左侧补上 22×22 的白色文件夹加向右箭头。复用已有 card-move 三段路径和框内位置，颜色改为白色，不使用菜单里的 #1F2938。已选为 0、按钮不可用时，图标仍在文字左侧。不改按钮文案、颜色和点击后进入 D5 的流程。
4. D5 顺序改回：标题行，标题下居中的「正在移动 N 张」，再搜索框，再目标列表。提示不再放在搜索下面，也不再靠左。
5. D5 关闭改到右上，做成 42×42 圆形框加叉。圆是白底，描边 #ECEDF0。叉外框 18×18。
6. 实现方式：给这三处单独排标题行，或给 `BridgeSheetHeader` 增加默认关闭的可选参数，只有 D3、D4、D5 传入右上关闭。默认行为保持左侧裸叉。不要改 `BridgeCircleButton` 对 close 的全局画法。
7. 不改 D3 删除按钮已有的垃圾桶图标。不改勾选、全选、搜索过滤、接口和失败后停留的行为。
8. 不把 Bridge 的绝对定位搬进代码。尺寸按内容宽相对 390 只换算一次。

## 公共组件文档

- `BridgeSheetHeader`、`BridgeCircleButton`、`BridgePrimaryButton` 是学习材料模块内组件，写在 `MaterialsBridgeUi.kt` 和 `MaterialsBridgeUI.swift`。
- 《组件索引（初始化 · 未进仓 · 2026-12-10）.md》和《开发规范 · 公共组件目录与组件索引（初始化 v0.1.2 · 2026-12-10）.md》没有这几个标题行或关闭钮的条目。
- 若实现只在 D3、D4、D5 调用处重排，不改共用默认，不更新这两份文档。
- 若给 `BridgeSheetHeader` 增加可选的右上关闭，属于模块组件增加可选能力，默认不变。索引里本来没有这条，本轮不新增条目，也不改这两份文档。
- 本次不改文档。

## 用户路径

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 学习材料首页题卡，更多菜单进入删除 | 打开已有知识包，进入学习材料。在首页「题卡」区点一张卡右侧更多，再点「删除」。 | 已登录。当前知识包已打开。这张题卡存在。 | 打开删除弹层不发删除请求。 | 底部出现 D3「删除题卡」。这张卡已选，显示「已选 1」。关闭在标题行右上，不再在左侧。关闭是浅灰圆加叉。删除按钮仍有左侧垃圾桶。文案仍是中文。 | 打开弹层没有请求失败。 |
| P02 | 查看全部题卡列表进入删除 | 首页题卡超过 3 张时点「查看全部」，再从该列表的更多菜单点「删除」。 | 已进入题卡全部列表。该卡存在。 | 打开删除弹层不发删除请求。 | 与 P01 相同的 D3：关闭在右上。 | 打开弹层没有请求失败。 |
| P03 | 收藏题卡区进入删除 | 学习材料首页「收藏题卡」区，点一张收藏题卡右侧更多，再点「删除」。 | 该知识包有收藏题卡。 | 打开删除弹层不发删除请求。 | 与 P01 相同的 D3：关闭在右上。 | 打开弹层没有请求失败。 |
| P04 | D3 勾选或取消勾选 | 已打开 D3。点弹层后面列表里的题卡。 | D3 已打开。后面是可勾选的题卡列表。 | 勾选不发请求。 | 「已选 N」随勾选变化。关闭仍在右上。 | 勾选没有请求失败。取消到 0 张时，删除按钮不可用，弹层仍在。 |
| P05 | D3 全选 | 已打开 D3，点「全选」。 | D3 已打开，列表里有题卡。 | 全选不发请求。 | 当前列表题卡都选中，「已选 N」等于列表张数。关闭仍在右上。 | 全选没有请求失败。 |
| P06 | D3 关闭 | 已打开 D3，点右上关闭。 | D3 已打开。 | 关闭不发请求。 | 弹层关闭，回到学习材料，选择清空。题卡没有被删除。 | 关闭没有请求失败。 |
| P07 | D3 确认删除成功 | 已打开 D3，已选至少 1 张，点「删除」。 | 已选不为空。 | 会发 `POST /v1/knowledge/packs/{packId}/practice-cards/deletes`。 | 弹层关闭，回到学习材料并刷新，已删题卡不再出现。 | 见 P08。 |
| P08 | D3 确认删除失败 | 同 P07，但删除请求失败。 | 已选不为空。 | 会发删除请求。 | 不适用。 | 停在 D3。选择保留。关闭仍在右上。现有实现没有单独失败文案，本轮不新增。 |
| P09 | 学习材料首页题卡，更多菜单进入移动 | 打开已有知识包，进入学习材料。在首页「题卡」区点一张卡右侧更多，再点「移动」。 | 已登录。当前知识包已打开。这张题卡存在。 | 会发 `GET /v1/knowledge/deck-targets`，给后面的 D5 准备目标列表。 | 底部出现 D4「移动题卡」。这张卡已选，显示「已选 1」。关闭在标题行右上。底部「移动」文字左侧有白色移动图标。文案仍是中文。 | 目标列表请求失败时，D4 仍打开，关闭和移动图标仍按上面显示。之后进入 D5 时目标列表为空。 |
| P10 | 查看全部题卡列表进入移动 | 点「查看全部」，再从该列表更多菜单点「移动」。 | 已进入题卡全部列表。 | 会发 `GET /v1/knowledge/deck-targets`。 | 与 P09 相同的 D4：关闭在右上，移动按钮左侧有移动图标。 | 与 P09 失败相同。 |
| P11 | 收藏题卡区进入移动 | 首页「收藏题卡」区更多菜单点「移动」。 | 该知识包有收藏题卡。 | 会发 `GET /v1/knowledge/deck-targets`。 | 与 P09 相同的 D4。 | 与 P09 失败相同。 |
| P12 | D4 勾选或取消勾选 | 已打开 D4，点后面列表里的题卡。 | D4 已打开。 | 勾选不发请求。 | 「已选 N」变化。关闭仍在右上。移动按钮左侧仍有图标。 | 勾选没有请求失败。取消到 0 张时，移动按钮不可用，图标仍在文字左侧。 |
| P13 | D4 全选 | 已打开 D4，点「全选」。 | D4 已打开，列表里有题卡。 | 全选不发请求。 | 列表题卡都选中。关闭仍在右上，移动图标仍在。 | 全选没有请求失败。 |
| P14 | D4 关闭 | 已打开 D4，点右上关闭。 | D4 已打开。 | 关闭不发请求。 | 弹层关闭，回到学习材料，选择清空。题卡没有被移动。 | 关闭没有请求失败。 |
| P15 | D4 点移动进入 D5 | 已打开 D4，已选至少 1 张，点底部「移动」。 | 已选不为空。 | 会再发 `GET /v1/knowledge/deck-targets`。 | 进入 D5。从上到下是「选择卡组」、居中的「正在移动 N 张」、搜索框「搜索我的卡组」、目标列表。关闭在右上，是圆形框加叉。文案仍是中文。 | 见 P16。 |
| P16 | 进入 D5 时目标列表请求失败 | 同 P15，但目标列表请求失败。 | 已从 D4 点移动。 | 会发目标列表请求。 | 不适用。 | 仍进入 D5。标题、居中提示、搜索的顺序不变，关闭仍在右上且为圆形框加叉。目标列表为空。现有实现没有单独失败文案，本轮不新增。 |
| P17 | D4 未选时点移动 | 已打开 D4，已选为 0。 | 移动按钮不可用。 | 不发请求。 | 仍停在 D4。按钮左侧仍有移动图标。 | 没有请求失败。 |
| P18 | D5 关闭 | 已打开 D5，点右上圆形关闭。 | D5 已打开。 | 关闭不发请求。 | 关闭后回到学习材料首页，选择清空。现有行为不回到 D4，本轮不改。题卡没有被移动。 | 关闭没有请求失败。 |
| P19 | D5 搜索目标卡组 | 已打开 D5，在「搜索我的卡组」输入关键字。 | D5 已打开。 | 搜索是本地过滤，不发请求。 | 列表只留下标题包含关键字的目标。上方仍是标题、居中提示、搜索。关闭仍在右上。 | 没有匹配时列表为空。标题、居中提示和搜索仍在。 |
| P20 | D5 选择目标成功 | 已打开 D5，点一个目标卡组。 | 目标列表里有可点的卡组。 | 会发 `POST /v1/knowledge/packs/{packId}/practice-cards/moves`。 | 弹层关闭，回到学习材料并刷新。被移动的题卡离开当前列表。 | 见 P21。 |
| P21 | D5 选择目标失败 | 同 P20，但移动请求失败。 | 点了某个目标。 | 会发移动请求。 | 不适用。 | 停在 D5。选择保留。顺序仍是标题、居中提示、搜索。关闭仍在右上圆形框加叉。现有实现没有单独失败文案，本轮不新增。 |
| P22 | 其他共用标题行的弹层 | 打开导入里的选择卡组、从笔记导入、添加子卡组、子卡组的选择卡组、卡组编辑或卡组移动。 | 进入了这些原有弹层。 | 保持各自原有请求，本轮不改。 | 这些弹层的关闭仍在左侧，仍是原来的裸叉。不因 D3、D4、D5 的关闭改到右上而改变。 | 保持各自原有失败表现。 |

## Code Map

- Android 页面：`apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt`
  - D5 `screen == "move-target"`：第 874–910 行
  - D4 `screen == "move"`：第 1096–1113 行
  - D3 `screen == "delete"`：第 1115–1134 行
  - 进入删除和移动：`openCardMenuAction` 第 267–300 行
- Android 共用标题行和按钮：`apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt`
  - `BridgeCircleButton` 第 87–120 行
  - `BridgePrimaryButton` 第 124–151 行
  - `BridgeSheetHeader` 第 341–360 行
  - card-move 路径约第 444–447 行，`BridgeCardMenuGlyph` 第 453 行
- iOS 页面：`apps/ios/Qlutch/Home/MaterialsLibrary.swift`
  - D5 第 489–516 行
  - D4 第 668–685 行
  - D3 第 686–700 行
  - 进入删除和移动：`openCardMenu` 第 786–793 行
  - `move(to:)` 第 906 行，`deleteSelected()` 第 914 行，`loadDecks()` 第 922 行
- iOS 共用标题行和按钮：`apps/ios/Qlutch/Home/MaterialsBridgeUI.swift`
  - `BridgeCircleButton` 第 34–63 行
  - `BridgePrimaryButton` 第 66–96 行
  - `BridgeSheetHeader` 第 212–224 行
  - card-move 路径约第 356 行

## Tasks & Acceptance

实现前先把核对通过的计划单独提交，且该提交只含计划文件。然后再改代码。计划和第一笔代码不放在同一次提交。本轮不提交。

1. Android 与 iOS 的 D3、D4 标题行：关闭改到右上，标题保持居中，中文「删除题卡」「移动题卡」不变。关闭按 36×36 浅灰圆 #F6F6F7 加叉。
2. Android 与 iOS 的 D4「移动」按钮：文字左侧补 22×22 白色移动图标，路径与 D4 Bridge 三段矢量一致。
3. Android 与 iOS 的 D5：顺序改为标题、「正在移动 N 张」居中、搜索、列表。关闭改到右上，42×42 白圆、描边 #ECEDF0、内有叉。中文「选择卡组」「正在移动 N 张」「搜索我的卡组」不变。
4. 其他 `BridgeSheetHeader` 调用保持左侧裸叉。
5. 不改请求、勾选、全选和关闭后的去向。

验收：

- WHEN 打开 D3 或 D4, the system shall 把关闭放在右上，不再放在左侧。
- WHEN 打开 D4, the system shall 在底部「移动」文字左侧显示移动图标。
- WHEN 打开 D5, the system shall 从上到下显示标题、居中提示、搜索。
- WHEN 打开 D5, the system shall 把关闭放在右上，并显示圆形框加叉，而不是左侧裸叉。
- WHEN 这三页显示文案, the system shall 继续使用「删除题卡」「移动题卡」「选择卡组」「已选」「全选」「删除」「移动」「搜索我的卡组」「正在移动 N 张」。
- WHEN 打开其他共用标题行的弹层, the system shall 保持原来的左侧关闭。
- WHEN 关闭、删除、移动或搜索, the system shall 保持现有成功与失败行为。

## Design Notes

- D3、D4 关闭圆 36，距右 20，相对弹层顶 17。D5 关闭圆 42，距右 16，相对弹层顶 9。
- D3、D4 圆填充 #F6F6F7。D5 圆填充白色，描边 #ECEDF0。
- D4 移动图标是白色描边，不是菜单深色描边。
- 按钮高度现状是 50，稿面按钮高 51。本轮不改按钮高度。
- D5 标题稿面是 18 粗体，现状标题行是 17 半粗。本轮只改顺序和关闭，不改标题字号，除非产品核对要求一起改。

## Verification

- Android：编译通过。
- iOS：编译通过。
- 构建产物放到 ~/Library/Caches/qlutch-build，结束后删除本次目录。
- 不做界面自测，不截图，不写自测回执。界面由辉手动测试。

## 评审

结论：通过。
必改：无。
建议：实施记录仍写 iOS 的 D5 容器有 16 内边距，与代码不符。D4「移动」图标与文字间距实现为 8，稿面约 6，不作为必改。

## Implementation Notes

- 2027-01-02 实现。计划提交 236e417015702907150f3073b184174cdcf65ca0 只含本计划文件，父提交 94ad71bccc07175ad70258aba2f4cb62fd004d6d。
- Android：MaterialsBridgeUi.kt 新增 BridgeSheetHeaderCloseEnd（D3、D4 右上 36×36 浅灰圆 #F6F6F7 加叉 #111827，标题居中）、BridgeSheetHeaderCloseEndCircle（D5 右上 42×42 白圆、描边 #ECEDF0、叉 #111420）、BridgeMoveButtonGlyph（card-move 路径改白色）。BridgePrimaryButton 增加可选 leading，默认不变。BridgeCardMenuGlyph 增加可选 tint，默认不变。BridgeSheetHeader 与 BridgeCircleButton 未改。
- Android：MaterialsLibrary.kt 的 D3、D4 改用右上浅灰圆关闭；D4「移动」传入白色移动图标；D5 改用右上白圆描边关闭，并把「正在移动 N 张」移到标题下、搜索上，水平居中。
- iOS：MaterialsBridgeUI.swift 与 MaterialsLibrary.swift 做同样改动。BridgePrimaryButton 增加可选 showsMoveIcon，默认不变。
- 叉按 Bridge 矢量绘制：D3、D4 用 j5qkiv.svg（11 视图，居中放在 16 外框），D5 用 tyi43l.svg（12 视图，居中放在 18 外框）。
- 位置：D3、D4 关闭圆距右 20、相对弹层顶 17；D5 关闭圆距右 16、相对弹层顶 9。Android 的 D5 容器没有 16 内边距，所以按屏幕边计算；iOS 的 D5 容器有 16 内边距，按内容边计算。
- 中文文案、请求、勾选、全选、关闭后的去向未改。其他共用标题行的弹层仍是左侧裸叉。
- Android compileDebugKotlin 通过。iOS Debug 模拟器构建 BUILD SUCCEEDED。未做界面自测。评审栏留空。


## Plan Change Log

- 2027-01-02 新草稿。依据设计师figma ask-5ztndu。代码基线 origin/main 94ad71bccc07175ad70258aba2f4cb62fd004d6d。只写仓库外草稿，未提交，未改代码。评审栏留空。
