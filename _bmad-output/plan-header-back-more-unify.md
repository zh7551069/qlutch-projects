---
title: '页头返回与更多按钮统一'
type: feature
ticket: ''
created: '2026-12-28'
status: draft
baseline_revision: 'f2465860f5f3d2ea36ca29f1cde41bd27f4b431c'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · AI聊天页页头返回按钮对齐更多按钮（v0.1.6 · 2026-12-28）.md'
---

# 计划 · 页头返回与更多按钮统一（草稿 · v0.1.6 · 2026-12-28）

- 路线：BMAD 完整路线（route: full）。本次统一多个页头的返回和更多外观，属于改入口表现，不走一次性路线。
- 本轮：产品经理已核对通过（依据变更条 v0.1.6）。先把本计划单独提交到 `_bmad-output/plan-header-back-more-unify.md`，本提交不含业务代码。随后再按本计划改代码。计划和第一笔代码不在同一次提交。合 main 前须有产品经理另写的评审，评审栏不能空、也不能只写自己对照。不装真机，不部署生产，不做界面自测。
- 退回草稿保留，不覆盖：`/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · 页头返回与更多按钮统一（草稿 · 2026-12-28）.md`，md5 `72edd85a0c83232ee994d42056551c87`。备份：同目录 `计划 · 页头返回与更多按钮统一（草稿 · 2026-12-28）.md.bak-20261228-before-v016`。那份按 v0.1.5 写，学习材料页头未纳入，已被产品经理退回。
- 更早的仅聊天页草稿也保留，不覆盖：`/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · AI聊天页页头返回按钮对齐更多按钮（草稿 · 2026-12-28）.md`，md5 `c191f9810258ed2db4f5296079d66f6f`。
- 代码基线：origin/main `f2465860f5f3d2ea36ca29f1cde41bd27f4b431c`。本地 origin/main 仍是这个提交。主仓分支仍是 main，HEAD 是 `6fa9afe2c2dc2c7fa7eb357cc4de86fcd473d08c`，工作区有未提交改动，porcelain md5 为 `e0a6d87193568e43e54eb43de6508c47`。看代码只用 `git show origin/main:...` 和 `git grep`，没有切换、还原、提交或清理主仓。
- 实施依据：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · AI聊天页页头返回按钮对齐更多按钮（v0.1.6 · 2026-12-28）.md`，md5 `e0f6645cd957733c364760ed9a3cd98b`。辉 2026-12-28 18:09 Asia/Shanghai 确认返回线宽 2.5、更多圆点 3.8，并要求其他页头统一。v0.1.6 补入知识包学习材料题卡页、笔记页、编辑题卡页的页头返回，以及笔记页页头更多，并写明返回线宽按绝对设计点 2.5，图标盒 18 时也不缩成 2.25。产品目录里这份变更条目前是最高版本，没有更高版本。
- 范围：v0.1.6 列出的 15 类页头，Android 与 iOS。原先 14 类页头的结论保留。第 15 项纳入学习材料题卡页、笔记页、编辑题卡页的左侧返回，以及笔记页右侧更多。不改鸿蒙客户端。不改公共 `CircleIconButton` 默认样式。关闭、分享、搜索、设置、卡片上的更多、怪物详情左右翻页不改。笔记页分享不改。学习材料弹层页头左侧是关闭，不改。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。frontmatter 的 review 留空。
- 风险：medium。页头分散在多处，有的返回和分享、搜索、关闭共用同一个局部按钮。若改到共用实现，会把不在范围内的按钮一起改掉。

## 口径

- 返回按钮去掉灰色边框。外形与 AI 聊天页右侧更多按钮一致：圆底，底色用当前主题的按钮底，没有描边。
- 返回图标仍是左向折线，不换成 Phosphor 箭头，也不用文字「←」或「‹」。
- 返回折线线宽 2.5。更多按钮圆点直径保持 3.8。
- 更多按钮若还不是无描边圆底加圆点直径 3.8 的三点，改成与 AI 聊天页右侧更多按钮一致。
- 点击行为不变。按钮现有直径保持，不把 36 改成 40。
- 不改公共圆形图标按钮组件的默认样式。只改页头上的返回和更多调用处。
- 关闭、分享、搜索、设置、卡片上的更多、怪物详情左右翻页，不在这次范围。
- 返回折线线宽按绝对设计点 2.5。图标盒是 18 时也不缩成 2.25。

## 现状核对（origin/main f2465860）

对照样式是 AI 聊天页右侧更多：直径 40，无描边，底色 `qlutchSurface()` / `QlutchDarkTheme.surface(Color.white)`，三点 `PackMoreDots`，圆点直径 3.8。Android `AiChatActivity.kt` 第 1312–1325 行。iOS `AiChatView.swift` 第 417–423 行。`PACK_DOTS_DOT = 3.8f` 在 `PublicCards.kt` 第 102 行。

公共 `CircleIconButton` 默认直径 40、图标盒 20、`showEdge = true`。Android `PublicLibrary.kt` 第 327–365 行。iOS `PublicLibrary.swift` 第 187–210 行。浅色描边 `#E6E7E9`，宽 1.5。深色描边 `#55628A`。浅色默认底白色 `#FFFFFF`。深色底 `#171D32`。Ghost 样式不画描边，浅色底是 `PublicTone.ghost` `#F4F6FB`。

左向折线的样板是聊天页现在用的 `PublicIcon.Back`：24 网格上 `(14.5, 5) -> (8, 12) -> (14.5, 19)`，圆头圆角。当前线宽 `s * 1.5 / 24`，20 图标盒里是 1.25。其他页头的返回多用 `CircleIconKind.Back`，它映射到 Phosphor `CaretLeft`，是填充轮廓，不是这条折线。`drawPhosphor` 在 `PhosphorRegular.kt` 第 107–113 行直接填充路径。

### 线宽 2.5 的单位

2.5 是设计点，与更多圆点直径 3.8、按钮直径 40、图标盒 20 同一套设计坐标。scale 为 1 时，20 图标盒就是 20 个设计点，所以 2.5 也是 20 图标盒里的线宽 2.5。它不是 24 网格里的 2.5。若把 `1.5 / 24` 里的 1.5 换成 2.5，画出来是 `20 * 2.5 / 24 ≈ 2.083`。

实现时，线宽取 `2.5 * scale`，也就是按设计点画 2.5，不随图标盒从 20 改成 18 而改成别的数。课程大纲页头直径 36、图标盒 18，怪物图鉴直径 36。这两处按钮直径仍保持 36，折线线宽仍是 2.5 设计点，不缩成 2.25。变更条 v0.1.6 已写明按绝对设计点。

页面 scale 多数是 `min(内容宽, 430) / 390`。iOS 怪物图鉴返回写成固定 36，没有乘 scale。改图标时仍保持它现在的 36。

### 浅色和深色

| 项目 | 浅色 | 深色主题打开 |
| --- | --- | --- |
| 改后的返回和更多圆底 | 当前主题按钮底，白色 `#FFFFFF` | `#171D32` |
| 要去掉的灰边 | 多为 `#E6E7E9`，宽 1.5。商城是 `#E4E8F0`，宽 1 | 多为 `#55628A` |
| 返回折线颜色 | 沿用该按钮现在的图标色 | 沿用深色主题下该按钮现在的图标色，通常 `#F7F8FF` |
| 更多圆点 | 直径 3.8 | 直径 3.8 |

深色主题跟 `DarkModeCenter.active`，不跟随系统深色模式。本条不改深色主题规则。

### 逐项核对

1. AI 聊天页。Android 返回 `AiChatActivity.kt` 第 1295–1301 行，默认有边框，图标 `PublicIcon.Back`，折线 1.25。iOS 返回 `AiChatView.swift` 第 411–415 行，同样。右侧更多已是无描边圆底和圆点 3.8，不改。与口径一致。

2. 知识包详情页头。Android 返回 `PackPage.kt` 第 674 行 `NavCircle(..., Glyph.Back, ...)`。`NavCircle` 第 715–727 行同时服务返回、分享、搜索，图标是 `CircleIconMark`，返回即 Phosphor 左箭头，默认有边框。右侧更多第 691–707 行已是无描边圆底和 `PackMoreDots` 3.8，不改。分享第 689 行、搜索第 690 行不改。iOS 返回 `PackPage.swift` 第 465 行，`navCircle` 第 524–534 行同样共用。更多第 487 行圆点 `3.8 * scale`，不改。分享第 476 行、搜索第 485 行不改。与口径一致。

3. 知识包详情加载失败和骨架。Android 失败 `PackPage.kt` 第 377 行 `CircleButton(onLeave)`，骨架第 1482 行。`CircleButton` 第 1458–1462 行默认返回，`CircleIconKind.Back`，默认有边框。iOS 找不到知识包时第 229 行 `navCircle(scale, .back, onLeave)`，骨架第 751 行。与口径一致。

4. 录音页。Android `RecordScreen.kt` 第 260 行返回、第 279 行更多，都走第 354–358 行 `CircleButton`，默认有边框。更多是 `CircleIconKind.More`，Phosphor 竖三点。权限页第 276–277 行右侧是占位，没有更多，不新增更多。iOS `RecordPage.swift` 第 409 行返回、第 425 行更多，同样。权限页第 422–423 行右侧占位。与口径一致。

5. 课程大纲生成中。Android `CourseUi.kt` 第 241–243 行左侧是返回，直径 36，图标盒 18，默认有边框，Phosphor 左箭头。右侧更多第 245–252 行，直径 36，图标盒 18，默认有边框，Phosphor 竖三点。生成中时更多的点击不打开菜单，第 247 行 `if (!generating)`。iOS `CourseView.swift` 第 159 行左侧返回，第 161–166 行右侧更多，生成中点击同样不打开菜单。直径用默认 40。与口径一致。直径保持各自现状。

6. 课程大纲完成。Android 左侧关闭第 457–459 行，不改。右侧更多第 461–468 行，直径 36，有边框，Phosphor 竖三点，要改。iOS 左侧关闭第 280 行，不改。右侧更多第 282–287 行，默认直径 40，有边框，Phosphor 竖三点，要改。与口径一致。

7. 我的二级页、通知页等渐变页头。Android `MeV2.kt` 的 `MeGradientTopBar` 第 770–775 行，`CircleIconStyle.Default`，默认有边框，Phosphor 左箭头。调用在第 252 行和第 746 行。没有更多。iOS `MeV2.swift` 第 181 行同样。与口径一致。

8. 注册登录流程，以及看书加载页的仅返回页头。Android `BackButton` 在 `QlutchUi.kt` 第 216–218 行，默认有边框，Phosphor 左箭头。`FlowTopBar` 第 251 行、`BackOnlyTopBar` 第 265 行、验证码页 `FlowActivity.kt` 第 1188 行使用它。看书加载 `PublicReadingLoadingPage.kt` 第 49 行用 `BackOnlyTopBar`。iOS `Controls.swift` 第 67–73 行 `BackButton`，`FlowTopBar` 第 100 行，`BackOnlyTopBar` 第 112 行，看书加载 `PublicReadingLoadingPage.swift` 第 16 行。与口径一致。

9. 学校榜锁定页。Android `SchoolBoard.kt` 第 98–103 行用 `PageTopBar`。`PageTopBar` 在 `PublicCards.kt` 第 958–973 行，默认 `leadingStyle = Ghost`。Ghost 不画描边，浅色底 `#F4F6FB`。图标 Phosphor 左箭头。iOS `SchoolBoard.swift` 第 184–186 行用默认 `CircleIconButton`，有灰边，Phosphor 左箭头。与口径一致。

10. 商城页头。Android `ShopPage.kt` 第 465–469 行，直径 40，描边宽 1，浅色描边 `#E4E8F0`，图标是图片 `shop_back`，尺寸 7×13。iOS `ShopPage.swift` 第 156–161 行同样。底色 `shopSurface()`，浅色白，深色 `#171D32`。与口径一致。

11. 好友聊天和好友文件。Android 聊天 `FriendsPage.kt` 第 649 行 `IconButton("‹", onBack)`，文件第 719 行同样。`IconButton` 在 `ShellChrome.kt` 第 449–457 行，`"‹"` 映射到 `CircleIconKind.Back`，默认有边框。iOS 聊天 `FriendsPage.swift` 第 345 行，文件第 431 行，`ShellChrome.swift` 第 355–365 行同样。右侧的「+」和文件图标不是更多，不改。与口径一致。

12. 怪物图鉴。Android 返回 `MonsterDexFlow.kt` 第 232 行，文字「←」。局部 `CircleIconButton` 第 374–383 行，直径 36，浅色底 `#E8E8EE`，深色加 1 的描边。这个局部函数也用于关闭「×」和左右翻页「‹」「›」，第 481、550、621、683、695、707 行。只能改返回这一处调用，不能改这个局部函数本身。iOS `MonsterDexFlow.swift` 第 177 行，文字「←」，直径 36，底 `Color(white: 0.91)`，深色有描边。与口径一致。

13. Android 练习加载和失败。加载 `PracticeFlow.kt` 第 1206 行，失败第 1264 行，`CircleButton` 第 2413–2419 行，文字「←」，直径默认 40，底 `qlutchSurface()`，无描边。这个局部函数也用于关闭，第 1510、1827 行 `close = true`，直径 36。只改加载和失败的返回调用。iOS 对应位置是「×」：`PracticeFlow.swift` 第 1797–1799 行，加载盖层第 2717–2719 行。不改。与口径一致。

14. 继续学习的选知识点弹层。Android 左侧返回 `LearnFlowSheet.kt` 第 430 行，`FlowCircleButton` 第 506–516 行，默认有边框，Phosphor 左箭头。右侧关闭第 431 行，不改。iOS 左侧 `LearnFlowSheet.swift` 第 425 行 `CircleBackButton`，定义第 531–536 行。右侧关闭第 427 行，不改。与口径一致。

15. 知识包学习材料的题卡页、笔记页、编辑题卡页。对照 origin/main `f2465860`，与变更条 v0.1.6 第 15 项一致：左侧返回是图片箭头，有阴影，没有灰色描边；直径是 46 或 42。笔记页右侧更多也是图片，有阴影。

共用绘制在 `BridgeCircleButton`。Android `MaterialsBridgeUi.kt` 第 66–77 行：默认直径 42，`.shadow(bridgeDp(4f, scale), CircleShape)`，圆底 `qlutchSurface()`，图标是 `BridgeImage`，显示边长为直径的 0.42。没有描边。iOS `MaterialsBridgeUI.swift` 第 34–48 行：默认直径 42，圆底 `QlutchDarkTheme.surface(Color.white)`，阴影 `Color.black.opacity(0.06)`，半径 `4 * scale`，向下 `2 * scale`。没有描边。浅色圆底是白色，深色圆底是 `#171D32`，已经是当前主题按钮底。图片 `back` 是左向折角箭头，主色约 `#1B2433`。图片 `more` 是竖排三点，主色约 `#000013`。`BridgeCircleButton` 同时用于分享和弹层关闭，不能改这个共用函数的默认阴影和默认图片。

- 题卡页左侧返回。Android `MaterialsLibrary.kt` 第 245 行，`BridgeCircleButton(scale, "back", 46f)`，直径 46，点击 `{ screen = "home" }`。iOS `MaterialsLibrary.swift` 第 96 行，`size: 46`，同样回学习材料首页。
- 笔记页左侧返回。Android 第 276 行，`BridgeCircleButton(scale, "back", 42f)`，直径 42，点击 `{ screen = "home"; note = null }`。iOS 第 117 行，未传 size，用默认 42。
- 笔记页右侧分享。Android 第 278 行，图片 `share-arrow`，直径 42。iOS 第 119 行，默认直径 42。分享不改，阴影保留。
- 笔记页右侧更多。Android 第 279 行，图片 `more`，直径 42，点击 `{ noteMenu = true }`。iOS 第 120 行，默认直径 42。要去掉阴影，换成竖排圆点，圆点直径 3.8。`PackMoreDots` 是竖排三点，圆点直径常量 `PACK_DOTS_DOT = 3.8f`，在 `PublicCards.kt` 第 102 行。
- 编辑题卡页左侧返回。这一页是底部弹层，但左侧是返回，不是关闭。Android 第 629 行，直径 46。有改动时弹出「退出后，已修改内容不会保留」，没有改动时 `screen = "home"`。iOS 第 413 行，`size: 46`，同样。点击行为保持。右侧勾选保存不是返回或更多，不改。
- 学习材料弹层页头左侧默认是关闭。Android `BridgeSheetHeader` 第 280–288 行，`leading` 默认 `"close"`，直径 42。iOS 第 179–186 行同样。调用处没有改成返回。导入流程里的圆形按钮也是关闭。这些关闭不改。
- 卡片上的更多是图片 `more`，不是页头圆钮。Android `MaterialsLibrary.kt` 第 433 行，iOS 第 238 行。不改。

进入方式：打开一个知识包，进入「学习材料」页。题卡多于 3 张时，点「查看全部」进入题卡页。点一条笔记进入笔记页，同时请求该笔记正文。从题卡卡片更多菜单点「编辑」，先请求该题卡详情，成功后打开编辑题卡页；详情请求失败则不打开编辑页。

## Intent

**Problem:** 多个页头的返回仍有灰边，或图标是 Phosphor 左箭头、图片箭头、文字「←」或「‹」。录音页和课程大纲页头的更多仍有灰边，并且是 Phosphor 竖三点，不是圆点直径 3.8。学习材料题卡页、笔记页、编辑题卡页的返回是图片箭头并带阴影。笔记页更多是图片竖三点并带阴影。

**Approach:** 只在 v0.1.6 列出的页头返回和需要改的更多调用处改外观。返回改成无描边圆底，图标换成左向折线，线宽 2.5 设计点。需要改的更多换成无描边或无阴影圆底，圆点直径 3.8。学习材料这三处返回去掉阴影，换成左向折线，线宽 2.5，直径保持 46 或 42。笔记页更多去掉阴影，换成圆点直径 3.8。不改公共 `CircleIconButton` 默认样式，不改关闭、分享、搜索、设置、卡片更多和怪物详情翻页。

**Success signal:** 上列页头返回没有灰色边框，圆底是当前主题按钮底，图标是左向折线，线宽 2.5。学习材料三处返回没有阴影，是左向折线，线宽 2.5，直径仍是 46 或 42。录音页和课程大纲页头的更多没有灰边，三点是圆点直径 3.8。笔记页更多没有阴影，三点是圆点直径 3.8。AI 聊天和知识包详情的更多保持现状。点击行为不变。直径 36 仍是 36。

## Boundaries & Constraints

**Always:**

- 只改 Android 与 iOS。覆盖 v0.1.6 列出的 15 类页头，含第 15 项学习材料页头。
- 返回去掉灰色边框，圆底用当前主题按钮底，没有描边。
- 返回图标是左向折线，线宽一律 2.5 设计点。课程大纲 Android 图标盒 18 时仍是 2.5，不缩成 2.25。
- 录音页更多、课程大纲生成中和完成页头的更多，去掉灰边，三点改为圆点直径 3.8。
- 学习材料题卡页、笔记页、编辑题卡页的返回去掉阴影，换成左向折线，线宽 2.5，直径保持 46 或 42，圆底保持当前主题按钮底。
- 笔记页更多去掉阴影，换成圆点直径 3.8。直径保持 42。
- AI 聊天页和知识包详情页头右侧更多保持现状。
- 保持各按钮现有直径。
- 点击行为不变。
- 计划按用户路径写进入、前置、是否请求、成功、失败。

**Never:**

- 不改鸿蒙客户端。
- 不改公共 `CircleIconButton` 的默认样式和默认 `showEdge`。
- 不改关闭、分享、搜索、设置、卡片上的更多、怪物详情左右翻页。笔记页分享不改。学习材料弹层页头左侧关闭不改。
- 不把 36 改成 40。
- 不把返回线宽写成 3.8。
- 不更新公共组件文档，因为本条不改公共组件。
- 本轮不提交，不改代码，不合 main，不部署，不打包，不装真机，不部署生产。
- 不安排界面自测，不点名测试专家。

## 实施要点

1. 去掉边框用调用点已有参数 `showEdge = false`。不改 `CircleIconButton` 默认值，不改它画边框的代码。
2. 返回图标在该调用点换成左向折线：24 网格 `(14.5, 5) -> (8, 12) -> (14.5, 19)`，圆头圆角，线宽 `2.5 * scale`。不改 `CircleIconMark` 里 Phosphor `CaretLeft` 的公共绘制，不改 `PublicIcon.Back` 的公共绘制。
3. 共用局部按钮只改返回或更多这一支。`NavCircle` 只在 `Glyph.Back` 时改。`IconButton` 只在标记是 `‹` 时改。怪物图鉴局部按钮只改返回调用。练习局部 `CircleButton` 只改加载和失败的返回调用。`FlowCircleButton` 只改返回，不改关闭。
4. 学校榜 Android 走 `PageTopBar`，默认 Ghost。不改 `PageTopBar` 的默认样式。在 `SchoolBoard` 调用处改成默认样式的圆底并去掉描边，或在该调用处自己画同样的页头。不改公共组件默认外观。
5. 需要改的更多：调用点 `showEdge = false`，图标换成 `PackMoreDots`，圆点直径 3.8 设计点。保持该更多现在的直径。
6. 商城去掉自己画的描边，把图片 `shop_back` 换成左向折线，线宽 2.5。
7. 怪物图鉴把「←」换成左向折线，灰底改成当前主题按钮底，深色描边去掉，直径保持 36。
8. Android 练习加载和失败把「←」换成左向折线。圆底已经是按钮底且无描边，保持。
9. 点击回调不改。课程大纲生成中的更多现在点了不打开菜单，保持。
10. 学习材料只改这四处调用：题卡页返回、笔记页返回、编辑题卡页返回、笔记页更多。不改 `BridgeCircleButton` 的默认阴影和默认图片，因为分享和弹层关闭也走它。可以在调用处单独画无阴影圆底，或给这个局部函数加默认保持现状的参数，只在这四处传入。返回图标换成左向折线，线宽 `2.5 * scale`。笔记页更多换成 `PackMoreDots`，圆点直径 `3.8 * scale`。圆底继续用现在的当前主题按钮底。直径保持 46 或 42。
11. 产品经理核对通过后，先把计划单独提交，再改代码。计划和第一笔代码不能在同一次提交里。

## Code Map

| 文件 | 位置 | 现状 | 本轮 |
| --- | --- | --- | --- |
| `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` | 返回 1295–1301；更多 1312–1325 | 返回有边框，折线 1.25。更多已符合 | 只改返回 |
| `apps/ios/Qlutch/Chat/AiChatView.swift` | 返回 411–415；更多 417–423 | 同上 | 只改返回 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt` | 详情返回 674；`NavCircle` 715–727；更多 691–707；失败 377；骨架 1482；`CircleButton` 1458–1462 | 返回有边框，Phosphor 左箭头。更多已符合 | 改详情、失败、骨架的返回。不改分享、搜索、更多 |
| `apps/ios/Qlutch/Home/PackPage.swift` | 详情返回 465；`navCircle` 524–534；更多 487；找不到 229；骨架 751 | 同上 | 同上 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/home/RecordScreen.kt` | 返回 260；更多 279；`CircleButton` 354–358 | 返回和更多都有边框。更多是 Phosphor 竖三点 | 返回和更多都改 |
| `apps/ios/Qlutch/Home/RecordPage.swift` | 返回 409；更多 425 | 同上 | 返回和更多都改 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` | 生成中返回 241–243；生成中更多 245–252；完成关闭 457–459；完成更多 461–468 | 直径 36，图标盒 18。更多有边框，Phosphor 竖三点 | 改生成中返回，以及两处更多。不改完成页关闭 |
| `apps/ios/Qlutch/Chat/Course/CourseView.swift` | 生成中返回 159；生成中更多 161–166；完成关闭 280；完成更多 282–287 | 默认直径 40。更多有边框，Phosphor 竖三点 | 同上 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeV2.kt` | `MeGradientTopBar` 770–775 | 有边框，Phosphor 左箭头 | 改这个共用渐变页头的返回 |
| `apps/ios/Qlutch/Shell/MeV2.swift` | 181 | 同上 | 同上 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt` | `BackButton` 216–218；`FlowTopBar` 251；`BackOnlyTopBar` 265 | 有边框，Phosphor 左箭头 | 改 `BackButton` 这一处共用返回。它的调用方都在第 8 项 |
| `apps/ios/Qlutch/UI/Controls.swift` | `BackButton` 67–73 | 同上 | 同上 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt` | 1188 及 FlowTopBar / BackOnlyTopBar 调用 | 注册登录返回 | 随 `BackButton` 改变外观，不改点击 |
| `apps/ios/Qlutch/Flow/FlowView.swift` | FlowTopBar / BackOnlyTopBar 调用 | 同上 | 同上 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicReadingLoadingPage.kt` | 49 | 仅返回 | 随 `BackButton` |
| `apps/ios/Qlutch/UI/PublicReadingLoadingPage.swift` | 16 | 仅返回 | 随 `BackButton` |
| `apps/android/app/src/main/java/cn/com/qlutch/app/home/SchoolBoard.kt` | 98–103 | Ghost，浅灰底，无描边，Phosphor 左箭头 | 浅灰底改为按钮底，图标改为折线 2.5 |
| `apps/ios/Qlutch/Home/SchoolBoard.swift` | 184–186 | 有边框，Phosphor 左箭头 | 去边框，图标改为折线 2.5 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShopPage.kt` | 465–469 | 描边，图片左箭头 | 去描边，换成折线 2.5 |
| `apps/ios/Qlutch/Shell/ShopPage.swift` | 156–161 | 同上 | 同上 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/shell/FriendsPage.kt` | 聊天 649；文件 719 | `IconButton("‹")`，有边框，Phosphor 左箭头 | 只改这两处返回 |
| `apps/ios/Qlutch/Shell/FriendsPage.swift` | 聊天 345；文件 431 | 同上 | 同上 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt` | `IconButton` 449–457 | 多个标记共用 | 不改这个共用函数的默认外观。只在好友返回调用处处理 |
| `apps/ios/Qlutch/Shell/ShellChrome.swift` | `IconButton` 355–365 | 同上 | 同上 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/home/MonsterDexFlow.kt` | 返回 232；局部按钮 374–383 | 文字「←」，直径 36，灰底，深色有描边 | 只改返回调用。不改关闭和翻页 |
| `apps/ios/Qlutch/Shell/MonsterDexFlow.swift` | 177 | 同上 | 改这处返回 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt` | 加载 1206；失败 1264；`CircleButton` 2413–2419 | 文字「←」，无描边 | 只改加载和失败返回的图标 |
| `apps/ios/Qlutch/Home/PracticeFlow.swift` | 1797–1799；2717–2719 | 「×」关闭 | 不改 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt` | 返回 430；关闭 431；`FlowCircleButton` 506–516 | 返回有边框，Phosphor 左箭头 | 只改返回 |
| `apps/ios/Qlutch/Shell/LearnFlowSheet.swift` | 返回 425；关闭 427；`CircleBackButton` 531–536 | 同上 | 只改返回 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt` | `CircleIconButton` 327–365 | 公共默认样式 | 不改 |
| `apps/ios/Qlutch/UI/PublicLibrary.swift` | `CircleIconButton` 187–210 | 公共默认样式 | 不改 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicCards.kt` | `PACK_DOTS_DOT` 102；`PageTopBar` 958–973 | 圆点 3.8。学校榜用的页头默认 Ghost | 不改圆点常量，不改 `PageTopBar` 默认 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt` | 题卡返回 245，直径 46；笔记返回 276，直径 42；笔记分享 278；笔记更多 279，直径 42；编辑返回 629，直径 46；卡片更多 433 | 返回和更多是图片，有阴影，无灰边 | 改三处返回和笔记页更多。不改分享、卡片更多 |
| `apps/ios/Qlutch/Home/MaterialsLibrary.swift` | 题卡返回 96，直径 46；笔记返回 117，默认 42；笔记分享 119；笔记更多 120，默认 42；编辑返回 413，直径 46；卡片更多 238 | 同上 | 同上 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt` | `BridgeCircleButton` 66–77；`BridgeSheetHeader` 280–288 | 阴影 elevation 4。弹层左侧默认关闭 | 不改默认阴影和默认图片。弹层关闭不改 |
| `apps/ios/Qlutch/Home/MaterialsBridgeUI.swift` | `BridgeCircleButton` 34–48；`BridgeSheetHeader` 179–186 | 阴影黑色 0.06，半径 4，向下 2。弹层左侧默认关闭 | 同上 |

## Tasks

1. 等产品经理核对通过本计划。核对通过后，先把计划单独提交，再改代码。
2. Android：按清单改各页头返回，以及录音页、课程大纲页头和笔记页的更多。含学习材料第 15 项。
3. iOS：同样。练习加载和失败的「×」不改。
4. 编译与相关单元测试。不做界面自测。

## I/O & Edge-Case Matrix

每条都写：从哪里进入、前置条件、会不会发请求、成功后看到什么、失败后看到什么。

| ID | 路径 | 从哪里进入 / 前置条件 | 请求 | 成功后看到什么 | 失败后看到什么 |
| --- | --- | --- | --- | --- | --- |
| P01 | Android AI 聊天页头 | 已登录后从首页导入照片、最近对话，或从知识包学习材料「添加课程」进入。注册拍照也可进入。前置：首页入口已登录。不一律要求已有知识包。 | 照片进入会识别标题。看页头不另发请求。 | 左侧返回无灰边，圆底为当前主题按钮底，左向折线线宽 2.5。右侧更多仍无描边，圆点 3.8。 | 识别失败提示「识别失败，请重试」。页头返回仍是改后外观。 |
| P02 | iOS AI 聊天页头 | 与 P01 相同。 | 与 P01 相同。 | 与 P01 相同。 | 与 P01 相同。 |
| P03 | Android 知识包详情页头 | 从首页或知识包列表打开一个知识包。前置：已登录；有这个知识包。 | 会。进入时读取知识包详情。看页头不另发请求。 | 左侧返回无灰边，圆底为当前主题按钮底，左向折线线宽 2.5，不再是 Phosphor 左箭头。右侧更多仍无描边，圆点 3.8。分享和搜索不变。 | 加载失败或仍在骨架时，见 P05。 |
| P04 | iOS 知识包详情页头 | 与 P03 相同。 | 与 P03 相同。 | 与 P03 相同。 | 与 P03 相同。 |
| P05 | Android 知识包详情失败和骨架 | 打开知识包后，详情尚未返回，或加载失败、知识包不存在。前置：已进入该知识包页。 | 会。详情请求尚未成功。 | 骨架页头左侧返回无灰边，左向折线线宽 2.5。骨架右侧仍是占位圆，不改成更多。 | 失败页左侧返回同样是改后外观。失败文案沿用现有。 |
| P06 | iOS 知识包详情失败和骨架 | 与 P05 相同。iOS 找不到知识包的页头在第 229 行，骨架在第 751 行。 | 与 P05 相同。 | 与 P05 相同。 | 与 P05 相同。 |
| P07 | Android 录音页页头 | 从知识包进入录音。前置：已登录；有这个知识包。 | 进入录音页不因本条新增请求。看页头不另发请求。 | 返回和更多都无灰边，圆底为当前主题按钮底。返回是左向折线，线宽 2.5。更多是圆点直径 3.8 的三点。 | 权限页右侧没有更多，仍不显示更多。录音失败沿用现有提示，不改页头按钮。 |
| P08 | iOS 录音页页头 | 与 P07 相同。 | 与 P07 相同。 | 与 P07 相同。 | 与 P07 相同。 |
| P09 | Android 课程大纲生成中 | 从聊天或学习材料进入分步课程，大纲仍在生成。前置：已有对应知识包或课程。 | 会。生成过程沿用现有课程请求。看页头不另发请求。 | 左侧返回无灰边，直径仍 36，左向折线线宽 2.5。右侧更多无灰边，直径仍 36，圆点直径 3.8。 | 生成失败沿用现有表现。页头按钮仍是改后外观。点更多仍不打开菜单。 |
| P10 | iOS 课程大纲生成中 | 与 P09 相同。直径保持现在的默认 40。 | 与 P09 相同。 | 与 P09 相同，直径仍是现在的 40。 | 与 P09 相同。 |
| P11 | Android 课程大纲完成 | 大纲生成完成后看到课程页头。前置：大纲已完成。 | 不因本条新增请求。 | 左侧仍是关闭，不改。右侧更多无灰边，直径仍 36，圆点直径 3.8。 | 更多菜单自己的失败沿用现有表现。 |
| P12 | iOS 课程大纲完成 | 与 P11 相同。更多直径保持现在的默认 40。 | 不因本条新增请求。 | 左侧仍是关闭。右侧更多无灰边，圆点直径 3.8。 | 与 P11 相同。 |
| P13 | Android 我的二级页和通知 | 底部「我的」进入设置、编辑资料、通知等二级页。前置：已登录。 | 进入这些页沿用现有读取。看页头不另发请求。 | 左侧返回无灰边，圆底为当前主题按钮底，左向折线线宽 2.5。没有更多。 | 这些页自己的加载失败沿用现有表现。页头返回仍是改后外观。 |
| P14 | iOS 我的二级页和通知 | 与 P13 相同。 | 与 P13 相同。 | 与 P13 相同。 | 与 P13 相同。 |
| P15 | Android 注册登录和看书加载 | 注册登录流程的页头，或看书加载页的仅返回页头。前置：注册登录流程不要求已有知识包。 | 这些页原有请求不因本条改变。看页头不另发请求。 | 返回无灰边，圆底为当前主题按钮底，左向折线线宽 2.5。 | 流程或加载失败沿用现有表现。返回按钮仍是改后外观。 |
| P16 | iOS 注册登录和看书加载 | 与 P15 相同。 | 与 P15 相同。 | 与 P15 相同。 | 与 P15 相同。 |
| P17 | Android 学校榜锁定页 | 进入尚未解锁的学校榜。前置：已登录。 | 沿用现有学校榜读取。看页头不另发请求。 | 返回仍无描边。浅灰底改为当前主题按钮底。图标改为左向折线，线宽 2.5。 | 锁定页本身就是未解锁状态。返回仍是改后外观。 |
| P18 | iOS 学校榜锁定页 | 与 P17 相同。 | 与 P17 相同。 | 返回去掉灰边，圆底为当前主题按钮底，左向折线线宽 2.5。 | 与 P17 相同。 |
| P19 | Android 商城页头 | 从首页顶部金币、连胜日历或「我的」进入商城。前置：已登录。 | 会。进入商城读取商城快照。看页头不另发请求。 | 返回圆去掉描边，圆底为当前主题按钮底。图片左箭头换成左向折线，线宽 2.5。 | 商城加载失败时页头返回仍在，仍是改后外观。 |
| P20 | iOS 商城页头 | 与 P19 相同。 | 与 P19 相同。 | 与 P19 相同。 | 与 P19 相同。 |
| P21 | Android 好友聊天和好友文件 | 从好友进入聊天，再进入好友文件。前置：已登录。 | 沿用现有好友会话读取。看页头不另发请求。 | 返回无灰边，圆底为当前主题按钮底，左向折线线宽 2.5，不再是「‹」对应的 Phosphor 左箭头。右侧「+」和文件图标不改。 | 会话加载失败沿用现有表现。返回仍是改后外观。 |
| P22 | iOS 好友聊天和好友文件 | 与 P21 相同。 | 与 P21 相同。 | 与 P21 相同。 | 与 P21 相同。 |
| P23 | Android 怪物图鉴 | 从直播或首页进入怪物图鉴。前置：已登录。 | 沿用现有图鉴读取。看页头不另发请求。 | 返回直径仍 36。文字「←」换成左向折线，线宽 2.5。灰底改为当前主题按钮底。深色描边去掉。关闭和左右翻页不改。 | 图鉴加载失败沿用现有表现。返回仍是改后外观。 |
| P24 | iOS 怪物图鉴 | 与 P23 相同。直径仍 36。 | 与 P23 相同。 | 与 P23 相同。 | 与 P23 相同。 |
| P25 | Android 练习加载和失败 | 开始练习后的加载页，或练习失败页。前置：已登录；有这个知识包。 | 会。练习加载沿用现有请求。看页头不另发请求。 | 返回圆底仍无描边，仍是按钮底。文字「←」换成左向折线，线宽 2.5。 | 失败页返回同样换成左向折线。失败文案沿用现有。 |
| P26 | iOS 练习加载和失败 | 对应位置是「×」关闭。 | 不因本条改变。 | 「×」关闭外观不变。 | 不变。 |
| P27 | Android 继续学习选知识点弹层 | 首页继续学习，打开选知识点弹层。前置：已登录。 | 沿用现有继续学习读取。看页头不另发请求。 | 左侧返回无灰边，左向折线线宽 2.5。右侧关闭不改。 | 弹层内容失败沿用现有表现。返回仍是改后外观。 |
| P28 | iOS 继续学习选知识点弹层 | 与 P27 相同。 | 与 P27 相同。 | 与 P27 相同。 | 与 P27 相同。 |
| P29 | 点返回 | 在上列页头，以及学习材料题卡页、笔记页、编辑题卡页点返回。 | 点返回不因外观变化新增请求。 | 仍按该页原来的返回逻辑离开。编辑题卡页有改动时，仍先确认是否退出。 | 离开失败沿用现有行为。 |
| P30 | 点更多 | 在 AI 聊天、知识包详情、录音页、课程大纲页头，以及笔记页页头点更多。 | 点更多不因外观变化新增请求。 | 仍按原来的更多逻辑打开或关闭菜单。生成中的课程更多仍不打开菜单。 | 沿用现有表现。 |
| P31 | 深色主题 | 已购买且深色模式开关打开后，进入上述页头。前置：`DarkModeCenter.active` 为真。 | 不因深色主题新增请求。 | 改后的返回和更多圆底是 `#171D32`，无描边。学习材料这几处去掉阴影，圆底仍是 `#171D32`。返回是左向折线，线宽 2.5。需要改的更多圆点直径 3.8。 | 页面自己的加载失败不把灰边加回来。 |
| P32 | 不在范围的按钮 | 看关闭、分享、搜索、设置、卡片更多、怪物详情左右翻页，笔记页分享，学习材料弹层页头左侧关闭，以及其他仍用公共圆形按钮默认描边的按钮。 | 不因本条新增请求。 | 外观不变。公共 `CircleIconButton` 默认仍有描边。 | 无单独失败。 |
| P33 | Android 学习材料题卡页返回 | 打开一个知识包，进入「学习材料」。题卡多于 3 张时点「查看全部」。前置：已登录；有这个知识包。 | 进入学习材料会读取题卡、笔记等列表。看页头不另发请求。 | 左侧返回没有阴影，圆底仍是当前主题按钮底，图片箭头换成左向折线，线宽 2.5。直径仍是 46。 | 列表加载失败时显示「加载失败」。若仍停在题卡页，返回仍是改后外观。点返回仍回到学习材料首页。 |
| P34 | iOS 学习材料题卡页返回 | 与 P33 相同。 | 与 P33 相同。 | 与 P33 相同。直径仍是 46。 | 与 P33 相同。 |
| P35 | Android 学习材料笔记页返回 | 在学习材料里点一条笔记。前置：已登录；有这个知识包；有这条笔记。 | 会。打开笔记时请求该笔记正文。看页头不另发请求。 | 左侧返回没有阴影，圆底仍是当前主题按钮底，图片箭头换成左向折线，线宽 2.5。直径仍是 42。右侧分享仍是原来的图片和阴影。 | 正文加载失败时提示「加载失败」，正文为空。页头返回仍是改后外观。点返回仍回到学习材料首页，并清掉当前笔记。 |
| P36 | iOS 学习材料笔记页返回 | 与 P35 相同。 | 与 P35 相同。 | 与 P35 相同。直径仍是 42。 | 与 P35 相同。 |
| P37 | Android 学习材料编辑题卡页返回 | 在学习材料的题卡卡片更多菜单里点「编辑」。前置：已登录；有这个知识包；详情请求成功后才打开编辑页。 | 会。打开前请求该题卡详情。看页头不另发请求。保存时才提交修改。 | 左侧返回没有阴影，圆底仍是当前主题按钮底，图片箭头换成左向折线，线宽 2.5。直径仍是 46。右侧勾选保存不改。 | 详情请求失败时不打开编辑页，没有这处页头。有改动时点返回仍弹出「退出后，已修改内容不会保留」。没有改动时仍回到学习材料首页。 |
| P38 | iOS 学习材料编辑题卡页返回 | 与 P37 相同。 | 与 P37 相同。 | 与 P37 相同。直径仍是 46。 | 与 P37 相同。 |
| P39 | Android 笔记页更多 | 与 P35 相同，看笔记页右侧更多。 | 与 P35 相同。点更多本身不因外观变化新增请求。 | 更多没有阴影，圆底仍是当前主题按钮底，图片竖三点换成圆点直径 3.8 的竖排三点。直径仍是 42。分享不改。 | 正文加载失败时更多仍是改后外观。点更多仍打开原来的删除菜单。 |
| P40 | iOS 笔记页更多 | 与 P39 相同。 | 与 P39 相同。 | 与 P39 相同。 | 与 P39 相同。 |
| P41 | 学习材料里不改的按钮 | 看笔记页分享、学习材料弹层页头左侧关闭、卡片上的更多。 | 不因本条新增请求。 | 外观不变。分享和弹层关闭仍保留原来的阴影和图片。卡片更多仍是原来的图片。 | 无单独失败。 |

## Acceptance Criteria

- WHEN 用户看到 v0.1.6 列出的页头返回，该返回 shall 没有灰色边框，圆底 shall 为当前主题按钮底。学习材料三处返回现在没有灰色描边，shall 去掉阴影。
- WHEN 学校榜 Android 锁定页显示返回，浅灰底 shall 改为按钮底。
- WHEN 怪物图鉴显示返回，灰底 shall 改为按钮底，深色描边 shall 去掉，直径 shall 仍为 36。
- WHEN 看到这些返回图标，图标 shall 是左向折线，shall 不是 Phosphor 箭头，也 shall 不是文字「←」或「‹」。
- WHEN 看到这些返回折线，线宽 shall 为 2.5 设计点。课程大纲 Android 图标盒为 18 时，线宽 shall 仍为 2.5，shall 不缩成 2.25。
- WHEN 看到录音页更多，或课程大纲生成中和完成页头的更多，该更多 shall 没有灰色边框，三点 shall 是圆点直径 3.8。
- WHEN 看到 AI 聊天页或知识包详情页头右侧更多，外观 shall 保持现状：无描边，圆点 3.8。
- WHEN 点击这些返回或更多，行为 shall 不变。
- WHEN 看到关闭、分享、搜索、设置、卡片更多、怪物详情翻页，或公共圆形图标按钮的默认描边，外观 shall 不变。
- WHEN iOS 练习加载或失败页显示「×」，外观 shall 不变。
- WHEN 看到学习材料题卡页、笔记页、编辑题卡页的返回，该返回 shall 没有阴影，shall 是左向折线，线宽 shall 为 2.5。直径 shall 仍是原来的 46 或 42。
- WHEN 看到笔记页更多，该更多 shall 没有阴影，三点 shall 是圆点直径 3.8。
- WHEN 看到笔记页分享、学习材料弹层页头左侧关闭、卡片上的更多，外观 shall 不变。

## Design Notes

- 去掉边框用调用点 `showEdge = false`，不改公共默认值。
- 折线画在各页头调用处，不改 Phosphor 返回图标的公共绘制。
- 共用局部按钮按图标种类分支，避免分享、搜索、关闭、翻页跟着变。
- 2.5 是设计点，不是 24 网格数值。
- 学习材料页头的阴影画在共用的 `BridgeCircleButton` 上。只改题卡返回、笔记返回、编辑返回和笔记更多这四处调用，不改这个函数的默认阴影，避免分享和弹层关闭跟着去掉阴影。
- 学习材料圆底已经是当前主题按钮底，去掉阴影后保持这个底色。
- 课程大纲 Android 图标盒 18 时，返回线宽仍是 2.5 设计点。

## Verification

本轮只交计划，不编译、不改代码、不跑界面自测。后续实施时做编译、单元测试和 BMAD 构建本身要求的代码检查。界面由辉手动测试。

实施时可做的代码检查：

- Android 与 iOS 编译。
- `PublicLibraryTest` 里关于 `CircleIconButton` 默认描边、默认直径 40、默认图标盒 20 的现有单元测试。
- 确认公共 `CircleIconButton` 默认样式没有改动。
- 确认清单内返回是左向折线，线宽为 `2.5 * scale`。
- 确认录音页、课程大纲页头和笔记页更多使用圆点直径 3.8。
- 确认学习材料三处返回去掉阴影，折线线宽为 `2.5 * scale`，直径仍是 46 或 42。
- 确认笔记页分享、弹层关闭和卡片更多仍保留原来的阴影或图片。

## Open Questions

无。上一稿的两条已由变更条 v0.1.6 定下：学习材料题卡页、笔记页、编辑题卡页的返回和笔记页更多纳入；返回线宽按绝对设计点 2.5，图标盒 18 时不缩成 2.25。对照 origin/main `f2465860`，第 15 项的阴影、图片图标和直径 46 或 42 与变更条一致，没有新的口径冲突。

## 评审

- 结论：通过。分支 `cursor/header-back-more-20261228` tip `70fc7977835553db242963dd2badb4042f90a849`。
- 必改：无。
- 建议：无。
- 评审文件：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/评审 · 页头返回与更多按钮统一（产品经理复评 · 2026-12-28）.md`

## Plan Change Log

- 2026-12-28 新草稿。依据变更条 v0.1.5，范围扩到列出的全部页头返回和需要统一的更多。返回折线线宽 2.5，更多圆点直径 3.8。上一份只改聊天页的草稿保留，未覆盖。本轮不提交，不改代码。
- 2026-12-28 按变更条 v0.1.6 另写本稿。纳入第 15 项学习材料题卡页、笔记页、编辑题卡页返回，以及笔记页更多。返回线宽一律 2.5 设计点。退回草稿已备份，未覆盖。本轮不提交，不改代码。
