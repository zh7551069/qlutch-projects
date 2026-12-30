---
title: '圆形按钮对齐聊天页头'
type: feature
ticket: ''
created: '2026-12-29'
status: draft
baseline_revision: 'baeb697d3f083bdc8164fed5c695ed0c2739a2c0'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 圆形按钮对齐聊天页头（v0.1.0 · 2026-12-29）.md'
---

# 计划 · 圆形按钮对齐聊天页头（草稿 · 2026-12-29）

- 路线：BMAD 完整路线（route: full）。本次改七个圆形按钮的样式表现，属于改功能表现，不走一次性路线。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改代码，不合 main，不部署，不打包，不推送。本稿放在仓库外的开发目录，不写入 `_bmad-output`。
- 代码基线：origin/main `baeb697d3f083bdc8164fed5c695ed0c2739a2c0`，与变更条写的基线一致。看代码只用 `git show origin/main:...` 和 `git grep`，没有切换、还原、提交或清理主仓。
- 实施依据：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 圆形按钮对齐聊天页头（v0.1.0 · 2026-12-29）.md`，md5 `b7fa517e25902b56f18338c1952dc4ec`，与派工给出的 md5 一致。来源写明：辉 2026-12-28 23:10 Asia/Shanghai 要求这七个按钮参考 AI 聊天页头返回、更多按钮风格重新设计，先给预览；2026-12-29 09:14 要求除返回、更多外，其他 stroke 改为 1.6；09:17 辉说「粗细可以，深色主题需要保留圆形边框，然后替换一下代码中的圆形按钮」。
- 预览：
  - `/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/_tmp-circle-buttons-light-stroke16.png`：浅色确认预览。下排七个图标更粗，且没有圆形边框。
  - `/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/_tmp-circle-buttons-dark-stroke16.png`：深色图只确认线宽 1.6。下排没有边框，不是深色最终样子。
  - `/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/_tmp-circle-buttons-dark-current.png`：深色上排是现在的圆形边框，深色要保留这种边框。
- 范围：只改 Android 与 iOS 的七个按钮：首页页头左侧菜单、首页导入区「+」、「我的」页头搜索、消息、设置、「我的」查找好友旁边的编辑、分享。浅色和深色都覆盖。不改鸿蒙。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。frontmatter 的 review 留空。
- 风险：medium。这七个按钮都走公共 `CircleIconButton` 和公共 `CircleIconMark`。图标是 Phosphor regular 的填充轮廓，不是可直接改 stroke 的描边。若改公共默认样式、公共图标绘制，或按图标种类统一加粗，会把未列入的圆形按钮和同图形的其他入口一起改掉。

## 口径

- 菜单、导入「+」、搜索、消息、设置、编辑、分享的图标可见线宽改为 1.6 设计点。现在是 Phosphor regular，20 图标盒，可见线宽约 1.25。
- 图标仍用原来的图形：菜单、加号、搜索、铃铛、设置、编辑、分享。只加粗，不换图形，不放大图标盒。
- 直径保持 40。圆底仍用当前主题的按钮底。位置不变。
- 浅色主题：这七个按钮去掉圆形边框。
- 深色主题：这七个按钮保留现在的圆形边框。边框线宽 1.5，颜色 `#55628A`。
- 返回和更多不改。返回折线 stroke 仍是 2.5，更多圆点直径仍是 3.8。
- 不改公共 `CircleIconButton` 的默认样式。未列入的圆形按钮不变。
- 不改点击行为。
- 深色主题跟应用内深色开关，不跟随系统深色模式。本条不改深色主题规则。
- 「消息」在代码里是通知铃铛 `Bell`。「分享」在代码里是 `UploadSimple`。

## 现状核对（origin/main baeb697d）

### 公共组件

1. Android `CircleIconButton` 在 `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt` 第 358–420 行。默认 `diameter = 40f`，`iconSize = 20f`，`showEdge = true`，`style = Default`。Default 且 `showEdge` 为真时，第 386–395 行画内缩圆形边框，线宽 `1.5 / diameter`，颜色 `qlutchBorder(CircleIconEdge)`。`CircleIconEdge` 是 `#E6E7E9`，第 352 行。
2. iOS `CircleIconButton` 在 `apps/ios/Qlutch/UI/PublicLibrary.swift` 第 214–251 行。默认 `diameter = 40`，`iconSize = 20`，`showEdge = true`。Default 且 `showEdge` 为真时，第 229–231 行用 `Circle().strokeBorder(..., lineWidth: 1.5 * scale)` 画边框，颜色 `QlutchDarkTheme.border(CircleIconEdge)`。
3. 深色边框颜色：Android `QlutchDarkTheme.border` 是 `#55628A`，`qlutchBorder` 在深色时返回它，`QlutchDarkTheme.kt` 第 13、32–33 行。iOS `QlutchDarkTheme.border` 是 rgb(85, 98, 138)，即 `#55628A`，`border` 在深色时返回它，`QlutchDarkTheme.swift` 第 5、16 行。所以这七个按钮现在深色边框已经是线宽 1.5、颜色 `#55628A`。
4. 圆底：Default 用 `qlutchSurface()`。浅色是白底，深色是页面底 `#171D32`。
5. 图标：Android `CircleIconMark.kt`、iOS `CircleIconMark.swift`。Phosphor regular 是填充轮廓，256 网格，笔画 16。20 盒上的可见线宽是 16 / 256 × 20 = 1.25。`drawPhosphor` / `phosphorFill` 只填充轮廓，没有单独的 stroke 参数。加粗不能靠改一个 strokeWidth，也不能改公共 `drawPhosphor`，否则所有 Phosphor 图标都会变粗。
6. 返回：`HEADER_BACK_STROKE = 2.5`。Android `PublicLibrary.kt` 第 261 行，iOS `PublicLibrary.swift` 第 188 行。AI 聊天页返回已经 `showEdge = false`。Android `AiChatActivity.kt` 第 1311–1321 行，iOS `AiChatView.swift` 第 411–415 行。
7. 更多：`PACK_DOTS_DOT = 3.8`，Android `PublicCards.kt` 第 102 行。AI 聊天页更多是圆底加 `PackMoreDots`，圆点 3.8。Android `AiChatActivity.kt` 第 1332–1346 行，iOS `AiChatView.swift` 第 417–423 行。

### 七个按钮

这七个都是 `CircleIconButton`，都用默认直径 40、默认图标盒 20、默认 `showEdge = true`。所以浅色现在有 `#E6E7E9` 的细边框，深色现在有 `#55628A`、线宽 1.5 的边框。浅色预览上排也能看到这层浅边框。

| 按钮 | Android | iOS | 图标 |
| --- | --- | --- | --- |
| 首页页头左侧菜单 | `HomeV1Screen.kt` 第 698–702 行，`CircleIconKind.Menu`，点击 `drawer = true` | `HomeV1Screen.swift` 第 428–430 行，`.Menu`，点击 `setDrawer(true)` | Phosphor List |
| 首页导入区「+」 | `HomeV1Screen.kt` 的 `LearnBand` 第 739–743 行，`CircleIconKind.Plus`，点击 `importEntry = ImportEntry.Plus` | `HomeV1Screen.swift` 的 `learnBand` 第 450–453 行，`.Plus`，点击 `importEntry = .plus` | Phosphor Plus |
| 「我的」页头搜索 | `MeHomePage.kt` 第 682 行，经私有 `MeCircleIcon`，`CircleIconKind.Search` | `MeHomePage.swift` 第 363–368 行，`.Search` | Phosphor MagnifyingGlass |
| 「我的」页头消息 | `MeHomePage.kt` 第 683 行，`CircleIconKind.Bell`，无障碍名「通知」 | `MeHomePage.swift` 第 369 行，`.Bell`，无障碍名「通知」 | Phosphor Bell |
| 「我的」页头设置 | `MeHomePage.kt` 第 684 行，`CircleIconKind.Settings` | `MeHomePage.swift` 第 370 行，`.Settings` | Phosphor Gear |
| 查找好友旁编辑 | `MeHomePage.kt` 第 746 行，`CircleIconKind.Edit` | `MeHomePage.swift` 第 1592 行，`.Edit` | Phosphor PencilSimple |
| 查找好友旁分享 | `MeHomePage.kt` 第 747 行，`CircleIconKind.Share` | `MeHomePage.swift` 第 1593 行，`.Share` | Phosphor UploadSimple |

Android 私有 `MeCircleIcon` 在 `MeHomePage.kt` 第 572–586 行，默认直径 `MeDynamicSpec.iconButtonDp`，值为 40。它只被上面五个「我的」按钮调用，第 682–684、746–747 行。改这个私有包装，不会改到未列入的按钮。

首页实际入口是 `HomeV1Screen`。Android `MainActivity.kt` 第 367 行，iOS `ContentView.swift` 第 243 行。「我的」是 `MeHomePage`。Android `MainActivity.kt` 第 417 行，iOS `ContentView.swift` 第 295 行。

### 容易混的同类按钮，不改

- 首页「我的卡组」右侧加号没有圆底，不是圆形按钮。Android `HomeV1Screen.kt` 的 `MineHeader` 第 830–831 行，`PlusMark`。iOS `mineHeader` 第 515–517 行，`PhosphorMark(icon: .plus)`。只有已有知识包时才出现这一行，`packs.isNotEmpty()`，Android 第 469 行。变更条写明不是这个加号。
- `HomeImportPlusMark` 是同一套 Phosphor Plus 的其他调用，不是首页导入区圆钮。Android `HomeImportGlyph.kt` 第 25–27 行。
- 同图形出现在未列入页面：聊天设置、聊天分享、课程分享、课程编辑、刷题设置、知识包详情的分享和搜索。它们不在这七个按钮里。
- Android `HomeScreen.kt` 只 import 了圆形按钮相关符号，主源码里没有调用 `HomeScreen(`，不是用户入口。
- 侧边栏里的分享、设置是 `PublicIconMark` 放在幽灵圆底上，不是这七个 `CircleIconButton`。

### 点击结果（保持）

- 菜单：打开首页侧边栏。
- 导入区「+」：`importEntry` 设为 Plus，打开 `ImportSheetHost`，起始框是加号导入框。Android `ImportSheetLogic.kt` 第 147 行。
- 搜索：切到「我的」知识包 Tab，清空搜索词，打开搜索，弹出键盘。Android 第 444–449 行，iOS 第 363–368 行。进入搜索后，页头换成搜索框和「取消」，这三个圆钮暂时不在。点「取消」后回到原来的页头。
- 消息：进入通知页。Android `place = MePlace.Notice`，第 455 行。iOS `place = .notice`。
- 设置：进入设置页。Android `place = MePlace.Settings`，第 456 行。iOS `place = .settings`。
- 编辑：进入编辑资料。Android `place = MePlace.Edit`，第 279 行。iOS `openEdit()` 设 `place = .edit`，第 401–403 行。
- 分享：现有 `onPending`，顶部胶囊提示「功能待开放」。Android 第 195 行，iOS 第 128 行。文案 `ShellCopy.pending`。

## 改法边界

- 只在这七个实例上改外观。不改 `CircleIconButton` 的默认 `showEdge`、默认直径、默认图标盒、默认圆底和默认边框颜色。
- 边框：给这七个实例按当前应用内主题决定是否画边框。浅色不画边框。深色继续画现在的边框，线宽 1.5，颜色 `#55628A`。不要把这七个实例写成固定 `showEdge = false`，否则深色也会去掉边框，变成深色线宽预览下排那种不是最终样子的效果。
- 图标：只让这七个实例的图标可见线宽到 1.6 设计点。保持 20 图标盒和原来的 Phosphor regular 轮廓。不要改 `CircleIconMark` 的默认绘制，不要改 `drawPhosphor` / `phosphorFill`，不要按 `CircleIconKind` 全局加粗。可以在这七个调用处换用只给它们用的加粗绘制，或给标记加一个默认仍是现在线宽的可选参数。若加了公共可选参数，默认绘制必须与现在一致，并在实施时按公共组件文档规则判断是否要更新组件文档。本轮不改这些文档。
- 加粗后图形外轮廓会略向外扩，但图标盒仍是 20，图形种类不变。不要靠放大图标盒来显得更粗。
- 不改点击回调、位置、直径、圆底、无障碍名称。
- 不改返回、更多，不改鸿蒙。

## 用户路径

下列路径 Android 与 iOS 都走。看按钮样式本身不发请求。点击不因本条新增请求。浅色和深色写在同一条的成功结果里。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 首页菜单，浅色 | 已登录后进入首页，或从其他底部 Tab 回到首页，看页头左侧菜单。 | 已登录。首页可以没有知识包。应用内是浅色。 | 否。看样式不发请求。 | 菜单仍是原来的三横线，可见线宽 1.6。没有圆形边框。圆底是当前浅色按钮底。直径 40。位置不变。 | 首页加载失败或骨架沿用现有表现。若菜单仍显示，样式仍按本条浅色结果。不新增失败页。 |
| P02 | 首页菜单，深色 | 同 P01，应用内是深色。 | 已登录。可以没有知识包。应用内是深色。 | 否。 | 菜单仍是原来的三横线，可见线宽 1.6。保留圆形边框，线宽 1.5，颜色 `#55628A`。圆底是当前深色按钮底。直径 40。 | 同 P01。若菜单仍显示，样式仍按本条深色结果。 |
| P03 | 首页菜单点击 | 在 P01 或 P02 的首页点左侧菜单。 | 已登录。侧边栏尚未打开。 | 点击打开侧边栏不因本条新增请求。沿用现有侧边栏。 | 打开现有侧边栏，与改前相同。菜单按钮本身的点击结果不变。 | 侧边栏里的现有提示沿用现状。不因样式改变点击结果。 |
| P04 | 首页导入区「+」，浅色 | 在首页看导入区左侧圆钮「+」，在「我想学…」搜索框左边。 | 已登录。不要求已有知识包。浅色。 | 否。 | 加号仍是原来的加号，可见线宽 1.6。没有圆形边框。圆底是浅色按钮底。直径 40。 | 首页加载失败沿用现有表现。若这个「+」仍显示，样式仍按浅色结果。 |
| P05 | 首页导入区「+」，深色 | 同 P04，深色。 | 已登录。不要求已有知识包。深色。 | 否。 | 加号可见线宽 1.6。保留圆形边框，线宽 1.5，颜色 `#55628A`。直径 40。 | 同 P04，样式按深色结果。 |
| P06 | 首页导入区「+」点击 | 在 P04 或 P05 点导入区「+」。 | 已登录。 | 打开导入框本身沿用现有流程。本条不新增请求。之后若用户继续导入，沿用现有导入请求。 | 打开现有加号导入框，与改前相同。 | 导入框里的权限、上传失败沿用现有表现。关闭后回到首页，这个「+」仍是本条样式。 |
| P07 | 「我的」页头搜索、消息、设置，浅色 | 已登录后点底部「我的」，看页头右侧三个圆钮。 | 已登录。不要求已有知识包。浅色。未处于搜索态。 | 否。我的页沿用现有加载。看样式不另发请求。 | 搜索、铃铛、设置仍是原来的图形，可见线宽 1.6。三个都没有圆形边框。圆底是浅色按钮底。直径 40。 | 我的页加载失败沿用现有表现。若这三个按钮仍显示，样式仍按浅色结果。 |
| P08 | 「我的」页头搜索、消息、设置，深色 | 同 P07，深色。 | 已登录。深色。未处于搜索态。 | 否。 | 三个图标可见线宽 1.6，图形不变。保留圆形边框，线宽 1.5，颜色 `#55628A`。直径 40。 | 同 P07，样式按深色结果。 |
| P09 | 「我的」向下滚动后的页头 | 在「我的」向下滚动，页头进入紧凑态。 | 已登录。已进入我的。未处于搜索态。 | 否。 | 右侧仍是搜索、消息、设置这三个圆钮。浅色无边框，深色保留边框。线宽仍是 1.6。 | 滚动不产生新的失败页。 |
| P10 | 「我的」搜索点击，以及取消后回来 | 在 P07 或 P08 点搜索。之后点「取消」。 | 已登录。已进入我的。 | 打开搜索不因本条新增请求。 | 切到知识包 Tab，出现「搜索我的知识包…」和「取消」，键盘弹出，与改前相同。此时搜索、消息、设置三个圆钮不在页头。点「取消」后回到原来的页头，三个圆钮仍是本条样式。 | 搜索无结果沿用现有空态。取消后按钮样式仍按当前主题。 |
| P11 | 「我的」消息点击 | 在 P07 或 P08 点消息铃铛。 | 已登录。已进入我的。 | 进入通知页沿用现有加载。本条不新增请求。 | 进入现有通知页，与改前相同。 | 通知为空或加载失败沿用现有表现。返回「我的」后，铃铛仍是本条样式。 |
| P12 | 「我的」设置点击 | 在 P07 或 P08 点设置。 | 已登录。已进入我的。 | 进入设置页沿用现有加载。本条不新增请求。 | 进入现有设置页，与改前相同。 | 设置页现有失败表现不变。返回「我的」后，设置按钮仍是本条样式。 |
| P13 | 查找好友旁编辑、分享，浅色 | 在「我的」看资料区「查找好友」右侧的编辑、分享圆钮。 | 已登录。已进入我的。浅色。未处于搜索态。 | 否。 | 编辑、分享仍是原来的图形，可见线宽 1.6。没有圆形边框。圆底是浅色按钮底。直径 40。查找好友按钮本身不改。 | 我的页加载失败沿用现有表现。若这两个按钮仍显示，样式仍按浅色结果。 |
| P14 | 查找好友旁编辑、分享，深色 | 同 P13，深色。 | 已登录。深色。 | 否。 | 编辑、分享可见线宽 1.6，图形不变。保留圆形边框，线宽 1.5，颜色 `#55628A`。直径 40。 | 同 P13，样式按深色结果。 |
| P15 | 编辑点击 | 在 P13 或 P14 点编辑。 | 已登录。已进入我的。 | 进入编辑资料沿用现有加载。本条不新增请求。 | 进入现有编辑资料页，与改前相同。 | 编辑资料页现有失败表现不变。返回后编辑按钮仍是本条样式。 |
| P16 | 分享点击 | 在 P13 或 P14 点分享。 | 已登录。已进入我的。 | 否。现有行为是本地提示。 | 出现现有顶部胶囊「功能待开放」，与改前相同。不打开新的分享页。 | 这个点击现在就是提示「功能待开放」，没有另一套失败页。提示后仍停在「我的」，分享按钮仍是本条样式。 |
| P17 | 在首页或「我的」切换应用内深色开关 | 停在首页或「我的」，切换应用内深色。 | 已登录。这七个按钮当时可见。搜索态下「我的」页头三个圆钮不可见，不在这一条。 | 切换主题沿用现有设置。本条不新增请求。 | 切到浅色后，可见的这七个按钮没有圆形边框，图标线宽 1.6。切到深色后，保留圆形边框，线宽 1.5，颜色 `#55628A`，图标线宽 1.6。 | 主题切换失败沿用现有表现。按钮保持切换前主题对应的样式。 |
| P18 | AI 聊天页返回和更多，不改 | 进入 AI 聊天页，看页头返回和更多。 | 已登录。已进入聊天页。 | 否。 | 返回仍是线宽 2.5 的左向折线。更多仍是直径 3.8 的圆点。浅色和深色都保持现状。聊天页返回和更多现在没有这七个按钮那种圆形边框，本条不改它们。 | 聊天页现有失败表现不变。 |
| P19 | 其他已统一的页头返回和更多，不改 | 进入知识包详情、录音、课程等已统一返回或更多的页面。 | 已登录。能进入该页。 | 否。 | 返回仍是 2.5，更多仍是圆点直径 3.8。样式不变。 | 这些页现有失败表现不变。 |
| P20 | 未列入的圆形按钮和卡组加号，不改 | 看到未列入的圆形按钮，或首页「我的卡组」右侧没有圆底的加号。 | 卡组加号只在已有知识包时出现。没有知识包时看不到卡组加号。 | 否。 | 未列入的圆形按钮保持现在的边框、线宽和图形。卡组加号仍没有圆底，线宽不改。公共 `CircleIconButton` 默认样式不变。 | 这些入口现有失败表现不变。 |

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt` -- 公共 `CircleIconButton`。默认直径 40、图标盒 20、`showEdge = true`、边框线宽 1.5。默认样式不改。`HEADER_BACK_STROKE = 2.5` 不改。
- `apps/ios/Qlutch/UI/PublicLibrary.swift` -- iOS 公共 `CircleIconButton`。默认样式不改。`HEADER_BACK_STROKE = 2.5` 不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/CircleIconMark.kt` -- 圆形图标到 Phosphor regular 的映射。默认绘制不改。
- `apps/ios/Qlutch/UI/CircleIconMark.swift` -- iOS 同样映射。默认绘制不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PhosphorRegular.kt` -- `drawPhosphor` 填充轮廓。不要改这个公共绘制。
- `apps/ios/Qlutch/UI/PublicLibrary.swift` -- `phosphorFill` 同样是填充。不要改公共绘制。
- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchDarkTheme.kt` -- 深色边框 `#55628A`，深色圆底 `#171D32`。不改颜色定义。
- `apps/ios/Qlutch/UI/QlutchDarkTheme.swift` -- iOS 同样的深色边框和圆底。不改颜色定义。
- `apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt` -- 首页菜单第 698–702 行，导入区「+」第 739–743 行。卡组加号第 830–831 行不改。
- `apps/ios/Qlutch/Home/HomeV1Screen.swift` -- 首页菜单第 428–430 行，导入区「+」第 450–453 行。卡组加号第 515–517 行不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt` -- 私有 `MeCircleIcon` 第 572–586 行；搜索、消息、设置第 682–684 行；编辑、分享第 746–747 行。
- `apps/ios/Qlutch/Shell/MeHomePage.swift` -- 搜索、消息、设置第 363–370 行；编辑、分享第 1592–1593 行。
- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicCards.kt` -- `PACK_DOTS_DOT = 3.8`。不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` -- 聊天页返回和更多。不改。
- `apps/ios/Qlutch/Chat/AiChatView.swift` -- iOS 聊天页返回和更多。不改。

## Tasks & Acceptance

**Execution:**

- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt` -- 只改首页菜单和导入区「+」这两个实例：图标可见线宽 1.6，浅色去掉圆形边框，深色保留线宽 1.5、颜色 `#55628A` 的圆形边框。直径 40、图形、点击不变。 -- 这两个是首页上的列入按钮。
- [ ] `apps/ios/Qlutch/Home/HomeV1Screen.swift` -- 同样只改 iOS 首页菜单和导入区「+」。 -- 与 Android 对齐。
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt` -- 只改搜索、消息、设置、编辑、分享这五个实例，或只改它们共用的私有 `MeCircleIcon`。规则同上。 -- `MeCircleIcon` 只服务这五个按钮。
- [ ] `apps/ios/Qlutch/Shell/MeHomePage.swift` -- 只改这五个 iOS 实例。规则同上。 -- iOS 没有单独的 `MeCircleIcon` 包装。
- [ ] 若加粗需要一个只给这七处用的绘制，放在不改变公共默认绘制的位置。 -- 避免 `CircleIconMark` 或 `drawPhosphor` 的默认结果变粗。
- [ ] 不改 `PublicLibrary.kt`、`PublicLibrary.swift` 里 `CircleIconButton` 的默认样式。不改返回 2.5 和更多圆点 3.8。

**Acceptance Criteria:**

- 验收 1：上列七个按钮的图标可见线宽为 1.6 设计点，图形仍是原来的菜单、加号、搜索、铃铛、设置、编辑、分享。
- 验收 2：浅色主题下，这七个按钮没有圆形边框，圆底是当前浅色按钮底，直径 40。
- 验收 3：深色主题下，这七个按钮保留圆形边框，边框线宽 1.5、颜色 `#55628A`，直径 40。
- 验收 4：AI 聊天页及其他已统一的页头返回仍是线宽 2.5 的左向折线，更多仍是直径 3.8 的圆点，样式不变。
- 验收 5：公共 `CircleIconButton` 默认样式不变。未列入的圆形按钮不变。
- 验收 6：这七个按钮的点击结果与改前相同。

## Design Notes

- 深色最终样子跟深色现状图的上排，不跟深色线宽预览的下排。下排无边框只说明线宽，不说明深色去边框。
- 浅色现在的边框是 `#E6E7E9`，在白底上比较淡，但代码会画。浅色确认预览的下排没有这层边框。
- 边框是否显示要跟应用内深色开关走，不能在实例上写死 `showEdge = false`。
- 图标是填充轮廓。可见线宽从约 1.25 到 1.6，是加粗轮廓本身，不是给按钮外圆加粗。

## Verification

本轮只交计划，不编译、不改代码、不跑界面自测。后续实施时做编译、单元测试和 BMAD 构建本身要求的代码检查。界面由辉手动测试。

实施时可做的代码检查：

- Android 与 iOS 编译。
- 确认只有这七个实例的图标可见线宽改为 1.6，图形和 20 图标盒不变。
- 确认这七个实例浅色不画圆形边框，深色仍画线宽 1.5、颜色 `#55628A` 的圆形边框。
- 确认 `CircleIconButton` 默认 `showEdge` 仍为 true，默认直径仍为 40。
- 确认返回 stroke 仍为 2.5，更多圆点直径仍为 3.8。
- 确认七个按钮的点击回调没有改。
- 确认卡组页头没有圆底的加号没有改。

## 评审

- 结论：通过。
- 必改：无。
- 建议：无，界面由辉手动测试。

## Plan Change Log

- 2026-12-29 新草稿。依据变更条 v0.1.0，md5 `b7fa517e25902b56f18338c1952dc4ec`。代码基线 origin/main `baeb697d3f083bdc8164fed5c695ed0c2739a2c0`。只写计划草稿，不提交，不改代码。评审栏留空，留给产品经理。
