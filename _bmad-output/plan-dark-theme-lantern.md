---
title: '深色主题与商城灯笼'
type: feature
ticket: ''
created: '2026-12-28'
status: draft
baseline_revision: '33447e9771db9ee46190e5849f277c5713e543e1'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/口径 · 深色主题与商城灯笼（确认 v1.0.0 · 2026-12-28）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/任务过程/深色主题背景与边框-20261228/说明.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/shop_dark_提手孔镂空.png'
---

# 计划 · 深色主题与商城灯笼（草稿 · 2026-12-28）

- 路线：BMAD 完整路线（route: full）。本次改深色模式开关打开后的整应用外观，并改商城灯笼的尺寸或位置，属于改功能和入口表现，不走一次性路线。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改代码，不合 main，不部署，不打包，不推送。本稿放在仓库外的开发目录，不写入 `_bmad-output`。
- 代码基线：origin/main `33447e9771db9ee46190e5849f277c5713e543e1`。已 fetch origin，origin/main 仍是这个提交。主仓分支仍是 main，HEAD 是 `6fa9afe2c2dc2c7fa7eb357cc4de86fcd473d08c`，工作区有未提交改动，porcelain md5 为 `e0a6d87193568e43e54eb43de6508c47`。看代码只用 `git show origin/main:...` 和 `git grep`，没有切换、还原、提交或清理主仓。
- 实施依据：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/口径 · 深色主题与商城灯笼（确认 v1.0.0 · 2026-12-28）.md`，md5 `5f60c1c5efcfc80359822ac5d22b2eb5`。辉 2026-12-28 13:42 Asia/Shanghai 确认这版深色主题预览。
- 预览：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/任务过程/深色主题背景与边框-20261228/`。`06-商城S1-浅色与深色对照.png` 左浅色、右深色。这张商城预览没有灯笼。设计说明写的是评估预览；开工口径已把其中主背景、边框、文字和按钮描边收成确认色值。
- 灯笼图：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/shop_dark_提手孔镂空.png`，md5 `9a7162638a480ca7f0f41af27e6f4f91`。
- 范围：只改 Android 与 iOS。不改鸿蒙客户端。不改服务端购买、开关和钱包。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。frontmatter 的 review 留空。
- 风险：medium。去掉整页反色后，若有页面或独立窗口仍走旧反色，或漏改底色，会出现深浅混用；灯笼若仍压住购买按钮，或提手孔在画面上仍是白色，验收会再退回。

## 口径

- 已购买且设置里的深色模式开关打开时，页面主背景和公共组件变成深色主题。不再做整页颜色反转。
- 深色主题主背景 `#171D32`。公共组件深色边框 `#55628A`。
- 按钮、弹框、列表等组件的背景保持主背景 `#171D32`，用边框区分边界，不另做一块不同底色。
- 主文字 `#F7F8FF`。次文字 `#C2C7E8`。
- 主按钮底也是主背景。主按钮用更亮的描边 `#C2C7E8`，比次按钮略粗。次按钮、取消按钮用边框 `#55628A`。主按钮文字 `#F7F8FF`。
- 弹框后面的遮罩 `#0B101C`。遮罩不是组件底色。弹框本身的底仍是 `#171D32`。
- 插图、角色、商品图保持原来的颜色，不反色，不整体压暗。
- 关闭开关后恢复原来的浅色外观。未购买时不能打开。购买、开关的既有条件不改。
- 浅色外观不因本条改色。公共组件若增加深色主题外观，只加深色主题下的颜色，不改浅色下公共组件内部已有样式。
- 商城深色模式购买卡片上，购买按钮和灯笼不要互相遮挡。灯笼要完整露出来，按钮也不能被灯笼压住。可以调小灯笼，也可以调整位置。
- 灯笼提手内部保持镂空透明，透出后面的卡片底色，不能再出现一块白色。解锁弹层里的同一张灯笼，提手孔同样保持镂空。不能只核对文件就当作画面已镂空。
- 不改购买记录、金币、提示库存。
- 已定：深色主题打开时，商城深色模式购买卡片和解锁弹层保持现有紫色渐变，不改成 `#171D32`。
- 已定：深色主题打开时，状态栏图标改为浅色，以便在 `#171D32` 上能看清。关闭开关后，状态栏恢复现在的样式。

## 现状核对（origin/main 33447e97）

### 整页反色

Android 的整页反色在 `apps/android/app/src/main/java/cn/com/qlutch/app/ui/TopToast.kt` 的 `QlutchSurface`，第 119–140 行。`DarkModeCenter.active` 为真时，给铺满的 `Box` 加 `graphicsLayer`，用颜色矩阵把 RGB 反转（第 123–135 行）。注释写明这是临时整页反色，不是已确认的深色配色。

`QlutchSurface` 包住这些 Activity 的内容：

- `MainActivity.kt` 第 132 行
- `AiChatActivity.kt` 第 148 行
- `FlowActivity.kt` 第 178 行
- `WelcomeActivity.kt` 第 32 行

`SplashActivity` 不包 `QlutchSurface`。

Android `Dialog` 和 `Popup` 是独立窗口，不在 `QlutchSurface` 的这一层里。例如 `PublicConfirmDialog.kt` 第 48 行自己开 `Dialog`。现在的整页反色盖不到这些独立窗口。改成深色主题后，这些窗口也要按 `DarkModeCenter.active` 使用深色主题，不能只改被 `QlutchSurface` 包住的内容。

iOS 的整页反色在 `apps/ios/Qlutch/ContentView.swift`。第 38 行对根 `ZStack` 使用 `TemporaryDarkInvert(active: darkMode.active)`。第 863–867 行在 active 时调用 `colorInvert()`。

iOS 的 `fullScreenCover` 是单独呈现的内容，不继承呈现方视图上的 `colorInvert()`。`ContentView.swift` 第 95 行的 AI 聊天、`FlowView.swift` 第 153 行、`MaterialsLibrary.swift` 第 383 行都是这种呈现。改成深色主题后，这些呈现也要读同一个开关状态。

### 开关状态

Android `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShopRemote.kt` 第 151–161 行：`DarkModeCenter.active = snapshot.darkModePurchased && snapshot.darkModeEnabled`。

iOS `apps/ios/Qlutch/Shell/ShopRemote.swift` 第 186–194 行同样计算 `active`。

启动后读取商城快照并写入这个状态：Android `MainActivity.kt` 第 181–184 行 `ShopRemote.load`；iOS `ContentView.swift` 第 39–43 行 `ShopRemote.load`。进入设置页时再读一次：Android `MeHomePage.kt` 第 136–140 行；iOS `MeHomePage.swift` 第 215–219 行。

设置入口在「我的 → 设置」。

- 已购买：显示「深色模式」开关。Android `MeHomePage.kt` 第 1562 行，开关处理第 333–343 行。iOS `MeHomePage.swift` 第 815–822 行。切换时发 `PUT /v1/economy/shop/dark-mode`。成功且有快照时才 `apply`。Android 登录失效时提示「登录已失效」。其他失败不改 `DarkModeCenter`，开关和外观保持切换前的状态。iOS 失败同样不 `apply`。
- 未购买：这一行没有开关，右侧是「从商店解锁」。Android 第 1563 行，iOS 第 823 行。点击不打开深色模式。服务端 `SetDarkMode`（`services/api/internal/knowledge/shop.go` 第 527–528 行）在未购买且要求打开时返回 `SHOP_DARK_MODE_LOCKED`。

购买深色模式只把 `DarkModePurchased` 设为真，不打开 `DarkModeEnabled`（`shop.go` 第 503 行）。所以刚买完、还没打开开关时，外观仍是浅色。

本条不改这些购买和开关条件，也不改服务端。

### 商城灯笼和购买按钮

深色模式购买卡片只在尚未购买时显示。Android `ShopPage.kt` 第 532 行 `if (!snapshot.darkModePurchased)`。iOS `ShopPage.swift` 第 196 行同样。已购买后再进商城，看不到这张卡片上的灯笼。

Android `DarkModeCard` 第 767–797 行：

- 卡片是紫色渐变 `#8B3DFF` → `#5B21B6` → `#24126E`。
- 购买按钮在文字列里，`HoldButton` 宽满列、高 52。静止时底色是白色（第 728 行，`dark && !purchased`）。
- 灯笼 `ShopImage("shop_dark")` 在第 796 行，`align(TopEnd)`，尺寸 96×110。它写在文字列之后，所以画在按钮上面。
- 灯笼高 110，从卡片内容区顶部开始。按钮在标题、说明和 16 的间距下面，顶部大约在内容区 80 附近。灯笼下部落在按钮右侧，两者重叠。灯笼盖住按钮右端。

iOS `darkCard` 第 474–497 行同样：`ZStack(alignment: .topTrailing)`，文字列在前，第 492 行 `shopArt("shop_dark", 96 * scale, height: 110 * scale)` 画在后面，也就是画在按钮上面。`HoldBuyButton` 在 `darkStyle` 时底色是白色（第 601 行）。

按现有 96×110 和 `ContentScale.Fit` / `scaledToFit` 估算：图是 577×816，放进 96×110 后高度占满，宽度约 78，左右各留约 9。提手孔在图的上部，大约落在灯笼顶部往下 9–19 的位置，仍在紫色卡片上，不在白色按钮上。所以提手孔发白，不能用「孔正好压在白色按钮上」来解释。按钮被挡住的是灯笼下半的灯身。

解锁弹层使用同一张 `shop_dark`：Android `DarkUnlockedSheet` 第 866 行，128×148；iOS `DarkUnlockedSheet` 第 745 行，128×148。弹层底是紫色渐变。这里没有购买按钮。

### 灯笼文件和画面

| 位置 | md5 | 提手孔 |
| --- | --- | --- |
| 产品图 `shop_dark_提手孔镂空.png` | `9a7162638a480ca7f0f41af27e6f4f91` | alpha 0 |
| 仓库 Android `apps/android/app/src/main/assets/shop/shop_dark.png` | 同上 | alpha 0。透明像素里存的 RGB 接近白色 |
| 仓库 iOS `apps/ios/Qlutch/ShopAssets/shop_dark.png` | 同上 | alpha 0 |
| 安装包 Android `Qlutch-0.1.118-218-33447e97.apk` 内 `assets/shop/shop_dark.png` | 同上 | alpha 0 |
| 安装包 iOS `Qlutch-0.1.116-216-33447e97.app` 内 `shop_dark.png` | 文件 md5 `8ef61b2e0a658400b48fd931ddd8ad8f`，这是 Apple CgBI 重编码，不是另一张图 | 解开后 alpha 仍为 0，孔内没有不透明白块。透明像素解开后的 RGB 是黑，不是白 |

Android `ShopImage`（`ShopPage.kt` 第 103–109 行）从 `assets/shop/$name.png` 解码后直接 `Image`，没有给图加白底。iOS `shopArt`（`ShopPage.swift` 第 578–583 行）用 `shopImage`（`ShopRemote.swift` 第 313–320 行）读 `ShopAssets`，同样没有白底。

把当前文件按透明度叠到紫色上，提手孔透出紫色。文件本身已经镂空。口径写明：文件透明度是 0，仍要保证画面上提手孔镂空。本轮没有真机画面，不能从文件断定画面已经镂空。若画面上孔仍是白色，要查绘制和合成，不能只再换一次同一张图。


### 状态栏现状

Android `MainActivity.kt` 第 109–117 行在 `onCreate` 里调用 `enableEdgeToEdge`，`statusBarStyle` 是 `SystemBarStyle.light`，状态栏底透明。`SystemBarStyle.light` 表示浅色背景上的深色状态栏图标。`WelcomeActivity.kt` 第 18–23 行和 `SplashActivity.kt` 第 53–58 行同样用 `SystemBarStyle.light`。`FlowActivity.kt` 第 174 行是 `enableEdgeToEdge()`，没有另设深色状态栏。`AiChatActivity` 没有自己改状态栏样式。这些设置不跟 `DarkModeCenter.active` 变化。

iOS `Info.plist` 和 `Info-E1.plist` 没有 `UIStatusBarStyle`，也没有 `UIUserInterfaceStyle`。`QlutchApp.swift` 和页面代码没有设置 `preferredColorScheme` 或状态栏样式。当前状态栏是系统默认样式，本条关闭开关后恢复的就是这个默认样式，不另定一套浅色状态栏。

## Intent

**Problem:** 已购买且开关打开时，Android 和 iOS 现在把整个应用做颜色反转，插图颜色变得不对。预期是主背景和公共组件改成已确认的深色主题，插图保持原色。商城深色模式卡片上，灯笼盖住购买按钮右端。灯笼提手孔的文件已经透明，但画面上仍可能看到白色。

**Approach:** 去掉两端根上的整页反色。已购买且开关打开时，页面主背景和公共组件改用深色主题色；按钮、弹框、列表的底保持 `#171D32`，靠边框区分。独立窗口和全屏呈现跟同一个开关状态。浅色下的公共组件内部样式不改。商城深色模式卡片上缩小或移动灯笼，使灯笼和购买按钮不重叠。卡片和解锁弹层继续用当前这张提手孔透明的 `shop_dark`，并以画面上孔内是后面的底色、不是白色为准。

**Success signal:** 已购买且开关打开时，Android 与 iOS 的页面主背景是 `#171D32`，不是整页反色，插图保持原色。关闭开关后恢复浅色。未购买不能打开开关。再次进入后，外观与已保存的开关一致。商城深色模式卡片上灯笼与购买按钮不重叠。卡片和解锁弹层上的灯笼提手孔在画面上镂空，孔内是后面的底色，不是白色。

## Boundaries & Constraints

**Always:**

- 只改 Android 与 iOS。
- 已购买且开关打开时使用深色主题，去掉整页反色。
- 主背景 `#171D32`，公共组件边框 `#55628A`，主文字 `#F7F8FF`，次文字 `#C2C7E8`。
- 按钮、弹框、列表的底保持 `#171D32`。主按钮描边 `#C2C7E8` 且比次按钮略粗。次按钮和取消按钮边框 `#55628A`。遮罩 `#0B101C`。
- 插图、角色、商品图保持原色。
- 关闭开关恢复浅色。未购买不能打开。购买和开关的既有条件不改。
- 浅色下公共组件内部已有样式不改。
- 深色主题打开时，商城深色模式购买卡片和解锁弹层保持现有紫色渐变，不改成 `#171D32`。
- 深色主题打开时，状态栏图标改为浅色。关闭开关后，状态栏恢复现在的样式。
- 商城深色模式卡片上，灯笼与购买按钮不重叠。
- 卡片和解锁弹层上的灯笼提手孔在画面上镂空，透出后面的底色，不是白色。
- 计划按用户路径写进入、前置、是否请求、成功、失败。

**Never:**

- 不改鸿蒙客户端。
- 不改购买记录、金币、提示库存。
- 不改购买价格、长按发送时机、解锁弹层文案，不新增成功 toast。
- 不把整页反色留作深色主题。
- 不改浅色外观。
- 本轮不提交，不改代码，不合 main，不部署，不打包，不装真机，不部署生产。
- 不安排界面自测，不点名测试专家。

## 实施要点

1. 去掉 Android `QlutchSurface` 第 121–135 行的反色矩阵，去掉 iOS `TemporaryDarkInvert` 的 `colorInvert()`。开关状态仍由现有 `DarkModeCenter.active` 决定，不另做一套开关。
2. 深色主题只在 `active` 为真时生效。页面主背景改为 `#171D32`。公共组件在深色主题下：底 `#171D32`，边框 `#55628A`，主文字 `#F7F8FF`，次文字 `#C2C7E8`。主按钮底 `#171D32`，描边 `#C2C7E8` 并比次按钮略粗，文字 `#F7F8FF`。次按钮、取消按钮描边 `#55628A`。弹框底 `#171D32`，遮罩 `#0B101C`。
3. 浅色分支继续用现在的颜色和内部样式。不要为了深色主题改浅色下的公共组件。
4. 插图、角色、商品图不套颜色反转，也不整体压暗。
5. Android 独立 `Dialog` / `Popup`，以及 iOS `fullScreenCover`，在深色主题打开时也使用深色主题。关闭后恢复浅色。
6. 商城深色模式卡片：调整 Android 第 796 行和 iOS 第 492 行灯笼的尺寸或位置，使灯笼完整可见，且与购买按钮没有重叠。不改购买按钮的长按规则。
7. 灯笼图：两端仓库和产品镂空图是同一张，提手孔 alpha 为 0。实施时保留这张图，除非画面检查证明绘制把孔画成了白色。若画面上孔是白色，修正绘制或合成，使孔透出卡片或弹层底色。解锁弹层同一张图同样处理。不以文件 alpha 为 0 代替画面结果。
8. 已定：深色主题打开时，商城深色模式购买卡片和解锁弹层保持现有紫色渐变，不改成 `#171D32`。提手孔透出的是这块卡片或弹层自己的紫色底。
9. 已定：深色主题打开时，状态栏图标改为浅色。Android 在 `DarkModeCenter.active` 为真时，把状态栏从现在的 `SystemBarStyle.light`（深色图标）改为浅色图标。关闭开关后恢复 `SystemBarStyle.light`。iOS 在深色主题打开时把状态栏图标改为浅色；关闭后恢复现在的系统默认状态栏样式。状态栏不另发请求，跟随开关成功后的 `active`。开关请求失败时不改状态栏。再次进入且已保存的开关为打开时，读到该状态后状态栏图标为浅色。不改导航栏样式。
10. 若实施改了公共组件，按既有要求更新本地公共组件目录和组件索引，并先备份被替换版本。本轮计划不改这些文档。

## Code Map

| 文件 | 位置 | 作用 | 本轮 |
| --- | --- | --- | --- |
| `apps/android/app/src/main/java/cn/com/qlutch/app/ui/TopToast.kt` | `QlutchSurface` 第 119–140 行 | Android 整页反色 | 去掉反色。深色主题不在这里做颜色矩阵 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt` | 第 109–117 行 `enableEdgeToEdge`，`statusBarStyle = SystemBarStyle.light`；第 132 行包 `QlutchSurface`；第 181–184 行启动时读取商城快照 | 主壳、当前深色状态栏图标、启动时的开关状态 | 不改读取时机。外观改为深色主题。深色主题打开时状态栏图标改为浅色，关闭后恢复 `SystemBarStyle.light` |
| `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` | 第 148 行 | 聊天页也包 `QlutchSurface` | 去掉反色后，这里也要走深色主题 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt` | 第 178 行 | 登录注册流程 | 未登录时 `active` 为假，保持浅色 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/welcome/WelcomeActivity.kt` | 第 32 行 | 欢迎页 | 未登录保持浅色 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShopRemote.kt` | `DarkModeCenter` 第 151–161 行 | `active = purchased && enabled` | 复用，不改条件 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt` | 第 136–140 行进入设置时读取；第 333–343 行开关；第 1562–1563 行已购买显示开关、未购买显示「从商店解锁」 | 设置开关 | 不改开关条件和失败表现 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt` | `PublicTone` 第 110–131 行；`ActionButton` 第 697–780 行 | 公共色和主按钮、次按钮、文字按钮 | 只加深色主题颜色。浅色分支不改 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/ui/GroupedList.kt` | `GroupedListSection` 第 63–76 行，底 `PublicTone.white` | 分组列表 | 深色主题下底 `#171D32`，边框 `#55628A`。浅色不改 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicConfirmDialog.kt` | 第 48–67 行，独立 `Dialog`，弹框底白色，遮罩 `#0F172A` 40% | 确认弹框 | 深色主题下弹框底 `#171D32`，边框 `#55628A`，遮罩 `#0B101C`。这个窗口不在 `QlutchSurface` 内 |
| `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShopPage.kt` | 第 84 行 `ShopBg` `#F2F5F7`；第 532 行未购买才显示卡片；`DarkModeCard` 第 767–797 行；灯笼第 796 行；`ShopImage` 第 103–109 行；解锁弹层第 866 行 | 商城底、灯笼、购买按钮 | 深色主题下商城主背景改 `#171D32`。调整灯笼尺寸或位置。核对画面上的提手孔 |
| `apps/android/app/src/main/assets/shop/shop_dark.png` | 577×816，md5 `9a7162638a480ca7f0f41af27e6f4f91` | 卡片和弹层共用灯笼 | 文件已镂空。画面仍要镂空 |
| `apps/ios/Qlutch/ContentView.swift` | 第 38 行；`TemporaryDarkInvert` 第 863–867 行；第 39–43 行启动读取；第 95 行 `fullScreenCover` | iOS 整页反色 | 去掉 `colorInvert()`。全屏呈现也要跟深色主题 |
| `apps/ios/Info.plist`、`apps/ios/Info-E1.plist`、`apps/ios/Qlutch/QlutchApp.swift` | 没有状态栏样式，也没有强制浅色或深色外观 | iOS 当前状态栏是系统默认样式 | 深色主题打开时状态栏图标改为浅色。关闭后恢复这个系统默认样式 |
| `apps/ios/Qlutch/Shell/ShopRemote.swift` | `DarkModeCenter` 第 186–194 行；`shopImage` 第 313–320 行 | 开关状态和灯笼读取 | 复用状态。读取不加白底 |
| `apps/ios/Qlutch/Shell/MeHomePage.swift` | 第 215–219 行；第 815–823 行 | 设置开关 | 不改开关条件 |
| `apps/ios/Qlutch/UI/PublicLibrary.swift` | `ActionButton` 第 558 行起 | 公共按钮 | 只加深色主题颜色 |
| `apps/ios/Qlutch/UI/GroupedList.swift` | 第 37、151 行底 `PublicTone.white` | 分组列表 | 深色主题下改底和边框。浅色不改 |
| `apps/ios/Qlutch/UI/PublicConfirmDialog.swift` | 第 50 行弹框底白色 | 确认弹框 | 深色主题下弹框底 `#171D32`，边框 `#55628A`，遮罩 `#0B101C` |
| `apps/ios/Qlutch/Shell/ShopPage.swift` | 第 196 行卡片条件；`darkCard` 第 474–497 行；灯笼第 492 行；`shopArt` 第 578–583 行；解锁弹层第 745 行 | 商城灯笼 | 调整灯笼尺寸或位置。核对画面上的提手孔 |
| `apps/ios/Qlutch/ShopAssets/shop_dark.png` | 与 Android 同一张，md5 `9a7162638a480ca7f0f41af27e6f4f91` | 灯笼 | 文件已镂空。画面仍要镂空 |
| `services/api/internal/knowledge/shop.go` | `shopView` 第 215–216 行；`PurchaseDarkMode` 第 483–507 行；`SetDarkMode` 第 510–534 行 | 购买和开关 | 不改 |

页面自己写死的浅色底，例如商城 `ShopBg`，在深色主题打开时改为主背景 `#171D32`。彩色商品卡、邀请横幅和灯笼插图不按公共组件底色重涂。

## Tasks

1. Android：去掉 `QlutchSurface` 整页反色。深色主题打开时，主背景和公共组件使用确认色值。独立 Dialog / Popup 同样跟随。浅色不改。
2. iOS：去掉 `TemporaryDarkInvert`。深色主题打开时使用同一套色值。`fullScreenCover` 同样跟随。浅色不改。
3. Android 与 iOS：调整商城深色模式卡片上的灯笼尺寸或位置，使灯笼和购买按钮不重叠。
4. Android 与 iOS：保证卡片和解锁弹层上的灯笼提手孔在画面上镂空。文件已透明时，不把换图当作画面已修好。
5. Android 与 iOS：深色主题打开时状态栏图标改为浅色；关闭开关后恢复现在的状态栏样式。再次进入且已保存开关为打开时，状态栏图标为浅色。
6. 编译与相关单元测试。不做界面自测。

## I/O & Edge-Case Matrix

每条都写：从哪里进入、前置条件、会不会发请求、成功后看到什么、失败后看到什么。

| ID | 路径 | 从哪里进入 / 前置条件 | 请求 | 成功后看到什么 | 失败后看到什么 |
| --- | --- | --- | --- | --- | --- |
| P01 | Android 打开深色模式 | 底部「我的」进入「我的」，再进设置，打开「深色模式」开关。也可以从商城解锁弹层点「前往设置」。前置：已登录；已购买深色模式；开关当前关闭。不要求有知识包。 | 会。`PUT /v1/economy/shop/dark-mode`，`enabled` 为真。 | 开关打开。页面主背景变为 `#171D32`，不是整页反色。公共组件底为 `#171D32`，边框 `#55628A`。按钮、弹框、列表底保持主背景，靠边框区分。主按钮描边 `#C2C7E8`。主文字 `#F7F8FF`，次文字 `#C2C7E8`。插图、角色、商品图保持原色。 | 见 P09。 |
| P02 | iOS 打开深色模式 | 与 P01 相同入口和前置。 | 会。同一接口。 | 与 P01 相同。 | 见 P10。 |
| P03 | Android 关闭深色模式 | 「我的 → 设置」，关闭「深色模式」开关。前置：已购买；开关当前打开。 | 会。`PUT /v1/economy/shop/dark-mode`，`enabled` 为假。 | 开关关闭。恢复原来的浅色外观。公共组件回到浅色下已有样式。 | 见 P09。失败时保持关闭前的深色主题。 |
| P04 | iOS 关闭深色模式 | 与 P03 相同入口和前置。 | 会。同一接口。 | 与 P03 相同，恢复浅色。 | 见 P10。 |
| P05 | Android 未购买 | 「我的 → 设置」。前置：已登录；尚未购买深色模式。 | 进入设置时会 `GET /v1/economy/shop`，用来决定这一行显示开关还是「从商店解锁」。这一行没有开关，点它不发打开深色模式的请求。 | 不适用。 | 这一行显示「从商店解锁」，不能打开深色模式。外观保持浅色。若仍直接请求打开，服务端返回锁定，客户端不把外观改成深色主题。设置读取失败时，沿用进入设置时的现有结果，不因此打开深色模式。 |
| P06 | iOS 未购买 | 与 P05 相同入口和前置。 | 与 P05 相同。 | 不适用。 | 与 P05 相同：显示「从商店解锁」，不能打开，保持浅色。 |
| P07 | Android 再次进入 | 已购买且开关已打开后，离开设置再进入其他页，或杀掉应用后重新打开。前置：服务端已保存打开。 | 会。重新打开应用时，`MainActivity` 启动后请求 `GET /v1/economy/shop`，再写入 `DarkModeCenter`。进程还在、只是换页时，不因为换页再改开关。 | 读取成功后仍是深色主题：主背景 `#171D32`，不是整页反色，插图保持原色。开关仍为打开。若上次已关闭，再次进入仍是浅色。 | 启动读取失败时，不把未读到的状态当成已打开。当前进程里还没有成功写入时，保持浅色。已在本进程成功写入过的状态不因一次失败被改掉。登录失效沿用现有回登录处理。 |
| P08 | iOS 再次进入 | 与 P07 相同。前置相同。 | 会。重新打开时 `ContentView` 请求 `GET /v1/economy/shop`。 | 与 P07 相同。 | 与 P07 相同。 |
| P09 | Android 开关请求失败 | 在设置里打开或关闭「深色模式」。前置：已购买。网络失败或服务端错误。 | 会。请求失败。 | 不适用。 | 不 `apply` 失败结果。开关和外观保持操作前的状态。登录失效时提示「登录已失效」。其他失败现在没有单独的失败 toast，本条不新增。 |
| P10 | iOS 开关请求失败 | 与 P09 相同。 | 会。 | 不适用。 | 与 P09 相同：保持操作前的开关和外观。 |
| P11 | 购买成功但还没打开开关 | 从首页顶部金币、连胜日历左上角冰晶，或「我的 → 数据 → 商店」进入商城，在「功能」里长按购买深色模式。前置：已登录；尚未购买；金币足够。 | 会。购买请求 `POST /v1/economy/shop/dark-mode/purchase`。购买成功不打开开关。 | 出现解锁弹层。应用仍是浅色，因为开关还没打开。关掉弹层后，深色模式购买卡片不再显示。之后到设置打开开关，才进入 P01 或 P02。 | 购买失败不出现解锁弹层，卡片仍在，外观保持浅色。失败提示沿用现有「购买失败，请重试」。 |
| P12 | Android 商城灯笼与购买按钮 | 从 P11 的入口进入商城，向下到「功能」里的深色模式卡片。前置：已登录；尚未购买，所以卡片还在。不要求有知识包。 | 进入商城会 `GET /v1/economy/shop`。看灯笼和按钮不另发请求。 | 灯笼完整露出。购买按钮完整露出。两者不重叠。灯笼可以比现在的 96×110 更小，也可以换位置。提手孔在画面上镂空，孔内是卡片紫色底，不是白色。 | 商城加载失败且没有快照时，不展示这张卡片。没有单独的灯笼失败提示。 |
| P13 | iOS 商城灯笼与购买按钮 | 与 P12 相同入口和前置。 | 与 P12 相同。 | 与 P12 相同：灯笼与购买按钮不重叠，提手孔画面镂空。 | 与 P12 相同。 |
| P14 | Android 解锁弹层灯笼 | 深色模式购买成功后出现解锁弹层。前置：这次购买成功。 | 弹层本身不再为灯笼发请求。购买请求已在成功前完成。 | 弹层上的同一张灯笼，提手孔在画面上镂空，孔内是弹层紫色底，不是白色。弹层文案和按钮不因本条改变。 | 购买失败不出现解锁弹层。 |
| P15 | iOS 解锁弹层灯笼 | 与 P14 相同。 | 与 P14 相同。 | 与 P14 相同。 | 与 P14 相同。 |
| P16 | 浅色下公共组件不变 | 未购买，或已购买但开关关闭。从首页、「我的」、设置或商城看到按钮、弹框、列表。 | 不因本条新增请求。 | 浅色外观与现在一致。公共组件内部已有样式不改。 | 无单独失败。 |
| P17 | 已购买后再进商城 | 已购买深色模式的账号再次进入商城。前置：`dark_mode_purchased` 为真。 | 会。进入时 `GET /v1/economy/shop`。 | 「功能」里不显示深色模式购买卡片，因此看不到卡片上的灯笼。若开关打开，商城主背景是 `#171D32`，插图保持原色。若开关关闭，商城保持浅色。 | 商城加载失败且没有快照时，沿用现有失败表现，不展示伪造卡片。 |
| P18 | 独立窗口和全屏页 | 深色主题已打开时，打开确认弹框，或进入 Android 聊天页、iOS 全屏聊天或学习材料。前置：已购买且开关打开。 | 打开这些界面不因深色主题新增请求。 | 这些界面也是深色主题，不是漏掉的浅色，也不是整页反色。插图保持原色。弹框底 `#171D32`，遮罩 `#0B101C`。 | 这些界面自己的加载失败沿用现有表现。失败不把已打开的深色主题改回反色。 |
| P19 | Android 打开深色主题后状态栏图标变浅 | 「我的 → 设置」，打开「深色模式」开关。前置：已登录；已购买；开关当前关闭。 | 会。与 P01 同一次 `PUT /v1/economy/shop/dark-mode`。状态栏不另发请求。 | 开关成功后，页面主背景为 `#171D32`，状态栏图标改为浅色，在这块深色背景上能看清。 | 开关请求失败时不改 `DarkModeCenter`。状态栏保持操作前的现在样式，也就是 `SystemBarStyle.light` 的深色图标。 |
| P20 | iOS 打开深色主题后状态栏图标变浅 | 与 P19 相同入口和前置。 | 会。与 P02 同一次开关请求。状态栏不另发请求。 | 开关成功后，页面主背景为 `#171D32`，状态栏图标改为浅色。 | 开关请求失败时不改状态。状态栏保持操作前的系统默认样式。 |
| P21 | Android 关闭深色主题后状态栏恢复 | 「我的 → 设置」，关闭「深色模式」开关。前置：已购买；开关当前打开，状态栏图标此时是浅色。 | 会。与 P03 同一次 `PUT /v1/economy/shop/dark-mode`。状态栏不另发请求。 | 开关成功后恢复浅色外观。状态栏恢复现在的样式，即 `MainActivity` 的 `SystemBarStyle.light`，深色图标。 | 开关请求失败时保持关闭前的深色主题，状态栏图标仍为浅色。 |
| P22 | iOS 关闭深色主题后状态栏恢复 | 与 P21 相同入口和前置。 | 会。与 P04 同一次开关请求。状态栏不另发请求。 | 开关成功后恢复浅色外观。状态栏恢复现在的系统默认样式。 | 开关请求失败时保持关闭前的深色主题，状态栏图标仍为浅色。 |
| P23 | Android 再次进入且已保存开关为打开 | 已购买且开关已打开后，杀掉应用再打开，或离开后再回到应用页面。前置：服务端已保存开关打开。 | 会。重新打开时 `MainActivity` 请求 `GET /v1/economy/shop`。状态栏不另发请求。进程还在、只是换页时，不因换页重设开关。 | 读取成功并写入打开状态后，仍是深色主题，状态栏图标为浅色。 | 启动读取失败且本进程还没有成功写入打开状态时，不把状态栏改成浅色，保持现在的 `SystemBarStyle.light`。本进程已经成功写入打开状态时，一次失败不把浅色图标改回去。 |
| P24 | iOS 再次进入且已保存开关为打开 | 与 P23 相同。 | 会。重新打开时 `ContentView` 请求 `GET /v1/economy/shop`。状态栏不另发请求。 | 读取成功并写入打开状态后，仍是深色主题，状态栏图标为浅色。 | 启动读取失败且本进程还没有成功写入打开状态时，状态栏保持现在的系统默认样式。本进程已经成功写入打开状态时，一次失败不把浅色图标改回去。 |

## Acceptance Criteria

- WHEN 已购买且深色模式开关打开，Android 与 iOS 的页面主背景和公共组件 shall 使用深色主题，主背景为 `#171D32`，公共组件边框为 `#55628A`，且 shall 不再整页反色。
- WHEN 深色主题打开，按钮、弹框、列表的底 shall 保持 `#171D32`，并用边框区分。主按钮描边 shall 为 `#C2C7E8`。
- WHEN 深色主题打开，插图、角色、商品图 shall 保持原来的颜色。
- WHEN 关闭开关，the system shall 恢复原来的浅色外观。
- WHEN 尚未购买，设置里的深色模式 shall 不能打开。
- WHEN 再次进入且开关仍为打开，the system shall 仍显示深色主题。
- WHEN 显示商城深色模式购买卡片，灯笼与购买按钮 shall 不互相遮挡。
- WHEN 显示商城深色模式卡片或解锁弹层上的灯笼，提手孔在画面上 shall 镂空，孔内是后面的底色，不是白色。
- WHEN 处于浅色外观，公共组件内部已有样式 shall 不因本条改变。
- WHEN 深色主题打开，商城深色模式购买卡片和解锁弹层 shall 保持现有紫色渐变，不改成 `#171D32`。
- WHEN 深色主题打开，状态栏图标 shall 改为浅色。
- WHEN 关闭深色模式开关，状态栏 shall 恢复现在的样式。
- WHEN 再次进入且已保存的开关为打开，状态栏图标 shall 为浅色。

## Design Notes

- 深色主题跟现有 `DarkModeCenter.active`，也就是已购买且开关打开。不要改成跟随系统深色模式。
- 去掉反色后，颜色要落到页面和组件自己的底、边框和文字上。只删反色、不改底色，页面会停在浅色。
- 灯笼与按钮的重叠来自灯笼画在按钮上面，且 96×110 的下部落在按钮右侧。缩小或上移、外移都可以，结果必须是两者不重叠，灯笼完整可见。
- 提手孔不要只看 PNG。当前文件孔是透明的，透明处在源文件里存着接近白色的 RGB。画面若忽略透明度，Android 源图的孔会显出白色。实施以画面为准。

## Verification

本轮只交计划，不编译、不改代码、不跑界面自测。后续实施时做编译、单元测试和 BMAD 构建本身要求的代码检查。界面由辉手动测试。

实施时可做的代码检查：

- Android 与 iOS 编译。
- 与深色模式状态、商城卡片显示条件相关的现有单元测试。
- 确认代码里不再用整页颜色矩阵或 `colorInvert()` 作为深色模式外观。

## Open Questions

- 无。紫色卡片和状态栏已按产品经理退回时的决定写成结论。

## 评审

- 结论：通过。分支 `cursor/dark-theme-lantern-20261228` tip `a167586b452954fdb59e2e6725425d0b38d8f00e`。
- 必改：无。
- 建议：无。
- 评审文件：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/评审 · 深色主题与商城灯笼（产品经理 · 2026-12-28）.md`

## Plan Change Log

- 2026-12-28 第一版计划草稿。没有上一版。本轮不提交，不改代码。
- 2026-12-28 按产品经理退回修订草稿：深色主题打开时，商城深色模式购买卡片和解锁弹层保持现有紫色渐变；状态栏图标改为浅色，关闭开关后恢复现在的状态栏样式。补上 P19–P24。上一版备份：`/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · 深色主题与商城灯笼（草稿 · 2026-12-28）.md.bak-20261228-before-statusbar`。本轮不提交，不改代码。
