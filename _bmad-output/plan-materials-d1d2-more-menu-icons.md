---
title: 'D1卡片更多菜单与D2收藏卡更多菜单图标'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '90236c471915ced55efa69baa8fca9141113e10c'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D1D2更多菜单-20270102/code/index.html'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D1D2更多菜单-20270102/code/styles.css'
---

# 计划 · D1卡片更多菜单与D2收藏卡更多菜单图标（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。依据产品经理PRD ask-juvmmy。辉要求改 D1 卡片更多菜单与 D2 收藏卡更多菜单图标。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不提交计划，不改代码，不合 main，不部署，不打包，不做界面自测或截图回执。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：origin/main 90236c471915ced55efa69baa8fca9141113e10c。看代码只用 git show / git grep 看 origin/main，不 checkout、不 revert、不提交、不清理主仓未提交改动。
- 范围：Android 与 iOS 都改。不做鸿蒙。只改 D1、D2 题卡更多菜单右侧图标，以及收藏题卡标题旁的黄色五角星。不改菜单文案、收藏请求和移动、删除流程。
- 评审栏：留给产品经理另写。本稿不写自评当作评审。

## 设计依据

样式以最新 Bridge HTML 为准，不调用 Figma Dev，不用截图估样式。

- Bridge：/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D1D2更多菜单-20270102/code/index.html，同目录 styles.css、svgs/、images/。
- composition.json 确认两帧：1748:2113 名称「D1 卡片更多菜单」，1748:2138 名称「D2 收藏卡更多菜单」。
- 稿面宽 390。下列尺寸是稿面 px，实现时只乘一次 scale。

D1 更多菜单，节点 1808:52，left 161 top 308，213×209。第一行文案是英文 Star card，对应应用里的「收藏」。

| 行 | 图标框 | 框内图形 | 资源 | 颜色 |
| --- | --- | --- | --- | --- |
| 收藏 | 22×22，left 326 top 317 | left 1.38 top 1.38，19.25×18.56 | svgs/1wp9kli.svg，线性五角星 | 填充 #0F172A |
| 编辑 | 22×22，left 326 top 358.8 | left 2.75 top 2.06，17.19×17.19 | svgs/1oqbomq.svg | 填充 #0F172A |
| 分享 | 22×22，left 326 top 400.6 | left 3.44 top 1.37，15.13×17.88 | svgs/y3vx23.svg | 填充 #0F172A |
| 移动 | 22×22，left 326 top 442.4 | 三块拼成文件夹加向右箭头 | 见下 | 描边 #1F2938，线宽 1.7，圆头圆角 |
| 删除 | 22×22，left 326 top 484.2 | left 2.75 top 1.38，16.5×17.88 | svgs/4wrt1r.svg | 填充 #0F172A |

D1 移动图标没有单独文件名。HTML 里 frame menuiconmove 由三张 SVG 组成：

- svgs/hjkysl.svg：left 0.98 top 11.07，9.03×1.7，横线。
- svgs/vfxna2.svg：left 0.98 top 1.9，20.03×17.28，文件夹轮廓。
- svgs/1yi6sw2.svg：left 5.57 top 8.32，4.45×7.2，向右箭头。

D2 更多菜单，节点 1810:47，left 161 top 315，201×228。第一行文案是英文 Starred，对应应用里的「取消收藏」。编辑、分享、删除与 D1 用同一组资源和同一框内尺寸。

- 取消收藏右侧：frame menustarfilled，20.57×20.57，left 327.71 top 328.71。框内 left 1.29 top 1.29，17.99×17.35，资源 svgs/p56pv2.svg，黄色实心五角星，填充 #F49E0B。
- 移动：frame menuiconmove，22×22，left 326 top 463.6。三块位置与 D1 相同，文件名不同：svgs/170i9kc.svg 横线，svgs/g16jw3.svg 文件夹，svgs/8wcstt.svg 向右箭头。路径只差小数末位，外形与 D1 移动图标相同。

收藏题卡标题旁：D2 节点 1810:28 Star，left 18 top 246，22×21，仍是位图 images/c941c58dc7914bf03f2a20ffdff0f259f0ff661f.png。这张图与两端现用 star.png / mb-star.png 的 md5 相同，都是 14a7ef6285e57b7795e9246c68185e9a，22×21。辉要求原来的黄色五角星边缘清楚，标题旁这颗也改成 p56pv2.svg 的清楚实心星，不照抄这张位图。标题旁外框保持现有 22×21，只换图形来源，不改标题位置。

## 现状 · origin/main 90236c47

入口：打开知识包，切到「学习材料」。Android PackPage.kt 第 456 行、iOS PackPage.swift 第 456 行挂 MaterialsLibraryPane。

更多菜单出现在三处，两端都用同一套行：

- 学习材料首页「题卡」区，最多 3 张。
- 「查看全部」后的题卡列表。
- 「收藏题卡」区。这一区只在已有收藏时出现。

Android：

- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt
  - 第 444～448 行，全部题卡列表的菜单行。
  - 第 548～552 行，收藏题卡区的菜单行。
  - 第 580～584 行，首页题卡区的菜单行。
  - 三处都是：(if (card.starred) "取消收藏" else "收藏") to "star"，"编辑" to "pencil"，"分享" to "share-arrow"，"移动" to null，"删除" to "trash"。
  - 第 533 行，收藏题卡标题旁 BridgeImage("star")，22×22 的 size 调用，资源是 22×21 的 star.png。
  - 第 267～300 行 openCardMenuAction。打开菜单不走这里。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt
  - 第 293～326 行 BridgeMenu。图标非空时 BridgeImage，外框 22×22。移动的 icon 为 null，所以右侧没有图标。
  - 第 59～70 行 BridgeImage 只读 assets/materials-bridge/{name}.png。
- 资源：
  - apps/android/app/src/main/assets/materials-bridge/star.png，22×21，黄色实心星。未收藏和已收藏的菜单第一行都用它，标题旁也用它。
  - pencil.png，96×96，缩进 22×22。
  - share-arrow.png，96×96，缩进 22×22。
  - trash.png，96×96，不透明像素全是白色 (255,255,255)，画在白底菜单上看不见。

iOS：

- apps/ios/Qlutch/Home/MaterialsLibrary.swift
  - 第 82～84 行 cardMenuRows，与 Android 相同：star、pencil、share-arrow、移动 nil、trash。
  - 第 129 行全部题卡列表，第 198 行收藏题卡区，第 210 行首页题卡区，都传入 cardMenuRows。
  - 第 195 行标题旁 BridgeArt(name: "star")，22×21。
  - 第 786～793 行 openCardMenu，第 873～879 行 toggleStar。
- apps/ios/Qlutch/Home/MaterialsBridgeUI.swift
  - 第 226～251 行 BridgeMenu。有图标时 BridgeArt，外框 22×22。icon 为 nil 时不画。
  - 第 4～21 行 MaterialsBridgeArt 只读 MaterialsBridgeAssets/mb-{name}.png。
- 资源：mb-star.png、mb-pencil.png、mb-share-arrow.png、mb-trash.png，尺寸和 Android 对应文件一致。mb-star.png 与 Bridge 标题旁位图 md5 相同。

因此：未收藏菜单第一行现在是黄色实心星，不是线性星。已收藏菜单和标题旁是同一张有毛边的位图。编辑、分享是偏大的位图缩进 22×22。移动没有图标。删除是白图，看不见。

笔记详情的更多菜单也调用 BridgeMenu，只有「删除」和 trash：Android MaterialsLibrary.kt 第 470 行，iOS MaterialsLibrary.swift 第 139 行。这不是 D1/D2 题卡菜单，本轮不改它的图标。

## 打算怎么改

只换图标，不改文案、行高、菜单宽度和点击流程。

1. 未收藏卡片菜单第一行「收藏」右侧，改为 1wp9kli.svg 的线性五角星。外框 22×22，图形按框内 19.25×18.56 放置，颜色 #0F172A。不再用黄色实心 star.png。
2. 已收藏卡片菜单第一行「取消收藏」右侧，改为 p56pv2.svg 的黄色实心五角星。外框约 20.57×20.57，图形按框内 17.99×17.35 放置，颜色 #F49E0B。边缘用矢量，不再用有毛边的 star.png。20.57 的框在原来 22 的右侧图标位置里居中，对应稿面 left 327.71 相对 22 框 left 326 的内缩。
3. 收藏题卡标题旁改为同一颗 p56pv2.svg 实心星，颜色 #F49E0B，外框保持 22×21。不再使用 star.png / mb-star.png。
4. 编辑改为 1oqbomq.svg，外框 22×22，图形 17.19×17.19，偏移 left 2.75 top 2.06，颜色 #0F172A。不把现有 pencil.png 继续放大使用。
5. 分享改为 y3vx23.svg，外框 22×22，图形 15.13×17.88，偏移 left 3.44 top 1.37，颜色 #0F172A。不把现有 share-arrow.png 继续放大使用。
6. 移动补上文件夹加向右箭头。外框 22×22。D1 用 hjkysl.svg、vfxna2.svg、1yi6sw2.svg；D2 用 170i9kc.svg、g16jw3.svg、8wcstt.svg。两组外形相同，实现可以共用一套路径，但来源按上面的文件确认，不另找图标。描边 #1F2938。
7. 删除改为 4wrt1r.svg，外框 22×22，图形 16.5×17.88，偏移 left 2.75 top 1.38，颜色 #0F172A。替换看不见的白色 trash.png。

画法：用矢量路径绘制，Android 可沿用已有的 PathParser，iOS 用 Path。不要把这些 SVG 再导出成位图后放进 22×22。不要改菜单文案。

BridgeMenu 是学习材料模块内共用菜单。题卡菜单和笔记删除菜单都走它。改图标绘制时，只让题卡更多菜单使用新矢量图标，笔记删除菜单继续用现在的 trash.png，避免改到范围外。

star.png 和 mb-star.png 若别处仍在用，文件保留，只停止在本轮这三处引用。

## 公共组件文档

- BridgeMenu、BridgeImage、BridgeArt 是学习材料模块内组件，写在 MaterialsBridgeUi.kt 和 MaterialsBridgeUI.swift。
- 《组件索引（初始化 · 未进仓 · 2026-12-10）.md》和《开发规范 · 公共组件目录与组件索引（初始化 v0.1.2 · 2026-12-10）.md》里没有 BridgeMenu 条目。
- 若实现时改了 BridgeMenu 的图标绘制，属于模块组件修改。索引里本来没有这条，本轮不新增条目，也不改这两份文档。若只在题卡菜单调用处换图标、不改 BridgeMenu 的共用行为，同样不改文档。本次不改文档。

## 用户路径

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 学习材料首页，未收藏题卡打开更多菜单 | 打开知识包，进入「学习材料」。在首页「题卡」区点该卡片右侧更多。 | 已登录。该知识包有题卡。这张卡未收藏。 | 打开菜单本身不发请求，也不改变收藏状态。 | 菜单第一行是「收藏」，右侧是线性五角星，不是黄色实心星。编辑、分享、移动、删除右侧是对应线性图标。移动和删除右侧都能看见图标。文案不变。 | 打开菜单没有请求失败。 |
| P02 | 查看全部题卡列表，未收藏题卡打开更多菜单 | 学习材料首页题卡超过 3 张时点「查看全部」，再点未收藏卡片右侧更多。 | 已进入题卡列表。这张卡未收藏。 | 打开菜单不发请求，不改变收藏状态。 | 与 P01 相同：「收藏」右侧是线性五角星，其余四项右侧是 Bridge 线性图标。 | 打开菜单没有请求失败。 |
| P03 | 收藏题卡区，已收藏卡片打开更多菜单 | 学习材料首页「收藏题卡」区，点该卡片右侧更多。 | 至少有一张收藏题卡，这一区才出现。这张卡已收藏。 | 打开菜单不发请求，不改变收藏状态。 | 第一行是「取消收藏」，右侧是黄色实心五角星，边缘清楚，没有阶梯毛边。编辑、分享、移动、删除右侧与 D1 同一套线性图标。移动和删除右侧都能看见。 | 打开菜单没有请求失败。 |
| P04 | 题卡列表里的已收藏卡片打开更多菜单 | 首页「题卡」区或「查看全部」列表中，点一张已收藏卡片的更多。 | 这张卡已收藏。题卡列表会带上收藏状态。 | 打开菜单不发请求，不改变收藏状态。 | 第一行是「取消收藏」，右侧是清楚的黄色实心五角星，不是线性星，也不是有毛边的位图。其余右侧图标与 P03 相同。 | 打开菜单没有请求失败。 |
| P05 | 看到收藏题卡标题旁的星 | 学习材料首页，收藏题卡区上方。 | 至少有一张收藏题卡。 | 不发请求。 | 标题「收藏题卡 (n)」左侧是黄色实心五角星，边缘清楚，不再是有毛边的 star.png。外框仍按现在的 22×21，标题位置不改。 | 没有单独的显示失败。 |
| P06 | 点收藏成功 | 未收藏卡片的更多菜单里点「收藏」。 | 菜单已打开，第一行是「收藏」。 | 会。沿用现有 PUT /v1/knowledge/packs/{packId}/practice-cards/{cardId}/star，成功后 reload。本轮不改这个请求。 | 菜单关闭。刷新后这张卡变为已收藏；若原先没有收藏区，出现「收藏题卡」。再打开它的更多菜单时，第一行是「取消收藏」，右侧是清楚的黄色实心星。 | 不适用。 |
| P07 | 点收藏失败 | 未收藏卡片的更多菜单里点「收藏」。 | 菜单已打开。 | 会。仍是现有 PUT。失败时不 reload。 | 不适用。 | 菜单关闭。收藏状态保持未收藏。没有新增失败提示。再打开菜单时，第一行仍是「收藏」，右侧仍是线性五角星。 |
| P08 | 点取消收藏成功 | 已收藏卡片的更多菜单里点「取消收藏」。 | 菜单已打开，第一行是「取消收藏」。 | 会。沿用现有 DELETE /v1/knowledge/packs/{packId}/practice-cards/{cardId}/star，成功后 reload。 | 菜单关闭。刷新后这张卡不再是已收藏。若没有剩余收藏，收藏题卡区和标题旁星一起消失。若这张卡仍在题卡列表，再打开更多菜单时第一行是「收藏」，右侧是线性五角星。 | 不适用。 |
| P09 | 点取消收藏失败 | 已收藏卡片的更多菜单里点「取消收藏」。 | 菜单已打开。 | 会。仍是现有 DELETE。失败时不 reload。 | 不适用。 | 菜单关闭。仍保持已收藏。没有新增失败提示。再打开菜单时，第一行仍是「取消收藏」，右侧仍是清楚的黄色实心星。 |
| P10 | 点编辑 | 题卡更多菜单点「编辑」。 | 菜单已打开。D1 或 D2 都可以。 | 会。沿用现有 GET /v1/knowledge/packs/{packId}/practice-cards/{cardId}。 | 菜单关闭，进入现有编辑页。编辑流程不改。 | 详情请求失败：菜单已关闭，不进入编辑页。沿用现有表现，本轮不新增提示。 |
| P11 | 点分享 | 题卡更多菜单点「分享」。 | 菜单已打开。 | 打开分享不因本轮图标修改新增请求。沿用现有打开知识包分享。 | 菜单关闭，出现现有分享。分享流程不改。 | 分享失败沿用现有表现，本轮不改。 |
| P12 | 点移动 | 题卡更多菜单点「移动」。 | 菜单已打开。移动右侧现在能看到文件夹加向右箭头。 | 会。进入移动页后沿用现有 GET /v1/knowledge/deck-targets。 | 菜单关闭，进入现有移动页，并带上这张卡。移动流程不改。 | 目标列表请求失败：仍进入移动页，目标列表为空。沿用现有表现。 |
| P13 | 点删除 | 题卡更多菜单点「删除」。 | 菜单已打开。删除右侧现在能看到线性垃圾桶。 | 点菜单这一下不发删除请求。沿用现有进入删除页。 | 菜单关闭，进入现有删除页，并选中这张卡。删除流程不改。 | 进入删除页本身没有这次点击的请求失败。 |
| P14 | 关闭菜单，不点菜单项 | 菜单打开后，点菜单以外或再次关闭。 | 菜单正在显示。 | 不发请求，不改变收藏状态。 | 菜单关闭。卡片仍保持原来的收藏或未收藏。 | 关闭没有请求失败。 |
| P15 | 笔记详情更多菜单 | 学习材料打开一篇笔记，点笔记页更多。 | 笔记详情已打开。 | 沿用现有行为。 | 仍是现在的笔记删除菜单，不换成题卡菜单的新图标。 | 沿用现有表现。 |

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt — 要改。第 444、548、580 行第一行图标按 card.starred 区分线性星和实心星。第 445～448、549～552、581～584 行编辑、分享、移动、删除换成矢量图标，移动不再传 null。第 533 行标题旁星改为 p56pv2 矢量。第 267～300 行收藏、编辑、分享、移动、删除动作不改。第 470 行笔记删除菜单不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt — 可能要改。第 293～326 行 BridgeMenu 现在只按 png 名画 22×22 图标，移动为 null 时不画。若在这里支持题卡菜单的矢量图标，不要改变第 470 行笔记菜单的 trash.png。第 59～70 行 BridgeImage 继续服务其他 png。
- apps/android/app/src/main/assets/materials-bridge/star.png、pencil.png、share-arrow.png、trash.png — 题卡菜单和标题旁不再用这些位图表现本轮图标。文件可保留。
- apps/ios/Qlutch/Home/MaterialsLibrary.swift — 要改。第 82～84 行 cardMenuRows 按 starred 区分两颗星，并给出编辑、分享、移动、删除的矢量图标。第 195 行标题旁星改为 p56pv2 矢量。第 786～793 行和第 873～879 行动作不改。第 139 行笔记删除菜单不改。
- apps/ios/Qlutch/Home/MaterialsBridgeUI.swift — 可能要改。第 226～251 行 BridgeMenu，第 179 行由 BridgeCardFace 调用。第 4～21 行 BridgeArt 继续读 png。题卡菜单改用矢量时，笔记菜单仍走原来的 trash。
- apps/ios/Qlutch/MaterialsBridgeAssets/mb-star.png、mb-pencil.png、mb-share-arrow.png、mb-trash.png — 本轮题卡菜单和标题旁不再用这些位图。文件可保留。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt 第 456 行、apps/ios/Qlutch/Home/PackPage.swift 第 456 行 — 学习材料入口。只读。
- /Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/D1D2更多菜单-20270102/code/index.html 与 svgs/ — 图标依据。只读。

## Tasks & Acceptance

**Execution:**

- [ ] 产品经理核对通过后，从基线 90236c471915ced55efa69baa8fca9141113e10c 建独立分支或 worktree，先把计划单独提交，确认该提交只含计划文件。然后才改代码。不动主仓的未提交改动。
- [ ] Android 更换 D1、D2 题卡更多菜单右侧图标，以及收藏题卡标题旁星标。
- [ ] iOS 做同样更换。
- [ ] 实现后停在 built，本地提交，交产品评审。评审通过前不合 main、不部署、不打包。

**Acceptance Criteria:**

- WHEN 未收藏卡片打开更多菜单, the system shall 让「收藏」右侧是线性五角星，不是黄色实心星。
- WHEN 已收藏卡片打开更多菜单, the system shall 让「取消收藏」右侧是黄色实心五角星，边缘清楚，没有阶梯毛边。
- WHEN 收藏题卡标题显示, the system shall 让标题旁黄色五角星边缘清楚，不再使用有毛边的 star.png。
- WHEN D1 或 D2 更多菜单打开, the system shall 让编辑、分享、移动、删除右侧外形与最新 Bridge 对应线性图标一致，并且移动和删除右侧都能看见图标。
- WHEN 编辑或分享图标显示, the system shall 按 Bridge 矢量在 22×22 外框内的大小绘制，不把现有偏大的位图继续放大使用。
- WHEN 只打开更多菜单, the system shall 不改变收藏状态。
- WHEN 点收藏或取消收藏, the system shall 保持现有成功与失败行为。
- WHEN 笔记详情打开更多菜单, the system shall 不因本轮题卡菜单图标修改而改变笔记删除菜单。

## Design Notes

- 不把 Bridge 的绝对定位搬进代码。
- 尺寸乘一次 scale。
- 线性星、编辑、分享、删除的填充色是 #0F172A。移动三块描边是 #1F2938。实心星填充是 #F49E0B。
- 移动图标没有单独文件。D1 是 hjkysl.svg、vfxna2.svg、1yi6sw2.svg。D2 是 170i9kc.svg、g16jw3.svg、8wcstt.svg。
- D2 菜单稿面宽 201，D1 和当前代码宽 213。本轮不改菜单宽度。
- Bridge 菜单文案是英文，应用文案是「收藏」「取消收藏」「编辑」「分享」「移动」「删除」。不改文案。

## Verification

- Android：编译通过。
- iOS：编译通过。
- 构建产物放到 ~/Library/Caches/qlutch-build，结束后删除本次目录。
- 不做界面自测，不截图，不写自测回执。界面由辉手动测试。

## 评审

结论：通过。
必改：无。
建议：标题旁实心星可见范围约 19×18.33，原稿位图约 18×17，外框仍为 22×21，不作为必改。

## Implementation Notes

- 计划提交 4e9fa9fb7cb9f15d3b78a214c4defad18a915e87，父提交 90236c471915ced55efa69baa8fca9141113e10c，只含本计划文件，md5 f08d33fe21d24a59c8ac28a29f6d2f02。
- Android：MaterialsLibrary.kt 三处题卡更多菜单改为 card-star-outline / card-star-filled、card-edit、card-share、card-move、card-delete。收藏题卡标题旁改为 BridgeTitleFilledStar。笔记删除菜单仍传 trash。
- Android：MaterialsBridgeUi.kt 的 BridgeMenu 只在图标名以 card- 开头时用 Canvas 和 PathParser 画矢量。线性星 1wp9kli，外框 22×22，框内 left 1.38 top 1.38，19.25×18.56，#0F172A。已收藏实心星 p56pv2，20.57 框在 22 槽内居中，框内 left 1.29 top 1.29，17.99×17.35，#F49E0B。编辑 1oqbomq、分享 y3vx23、删除 4wrt1r 按 Bridge 框内尺寸。移动由 hjkysl、vfxna2、1yi6sw2 三块描边组成，#1F2938，线宽 1.7，圆头圆角。标题旁实心星外框 22×21，图形按 19×19 居中。
- iOS：MaterialsLibrary.swift 的 cardMenuRows 与标题旁星同样替换。MaterialsBridgeUI.swift 同样只让 card- 图标走 Canvas 矢量，笔记删除菜单仍用 mb-trash.png。路径解析支持本批 SVG 的绝对命令。
- 未改菜单文案、收藏请求、移动和删除流程。未改鸿蒙。未把 SVG 导出成位图。star.png 与 mb-star.png 文件保留。
- Android compileDebugKotlin 通过。iOS Debug generic/platform=iOS、CODE_SIGNING_ALLOWED=NO 通过。未做界面自测。
- 评审栏留空，由产品经理另写。

## Plan Change Log

- 2027-01-02 新草稿。依据产品经理PRD ask-juvmmy。代码基线 origin/main 90236c471915ced55efa69baa8fca9141113e10c。只写仓库外草稿，未提交，未改代码。评审栏留空。
- 2027-01-02 实现完成，status 改为 built。评审栏仍空。
