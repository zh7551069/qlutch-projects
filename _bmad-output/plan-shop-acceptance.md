---
title: '商城验收问题'
type: bugfix
ticket: ''
created: '2026-12-28'
status: draft
baseline_revision: '4ead97ef912082553549911fba2f5cdfe4b81d97'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 商城验收问题（草稿 v0.1.0 · 2026-12-28）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/正式PRD · 商城（确认 v1.0.0 · 2026-12-27）.md'
---

# 计划 · 商城验收问题（草稿 · 2026-12-28）

- 路线：BMAD 完整路线（route: full）。本次改购买结果展示、长按等待、进度条圆角、领取红点和提示次数，不走一次性路线。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改代码，不合 main，不部署，不打包，不推送。本稿放在仓库外的开发目录，不写入 `_bmad-output`。
- 代码基线：origin/main `4ead97ef912082553549911fba2f5cdfe4b81d97`（商城入口与商城学习材料英文改中文）。已 fetch origin，origin/main 仍是这个提交。主仓分支仍是 main，HEAD 是 `6fa9afe2c2dc2c7fa7eb357cc4de86fcd473d08c`，工作区有未提交改动。看代码只用 `git show origin/main:...` 和 `git grep`，没有切换、还原、提交或清理主仓。
- 实施依据：变更条《变更条 · 商城验收问题（草稿 v0.1.0 · 2026-12-28）》，md5 `0bb48f82e7d764d92b3977c1d3dcde97`，与派工一致。来源是辉 2026-12-28 10:43 Asia/Shanghai 验收原文。
- 范围：只改 Android 与 iOS，不做鸿蒙。不改公共组件内部样式。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。frontmatter 的 review 留空。
- 风险：medium。提示扣减顺序改的是服务端经济扣减，显示错误会让已购买的提示用不了；其余是商城展示。

## 与派工摘要的差异

派工摘要和变更条没有互相否定的口径。变更条比摘要多写了这些，计划按变更条：

- 解锁弹层仍按原口径出现。设置里的深色模式开关不因卡片消失而失效。
- 不要在请求成功前把按钮改成已购买，也不要先做乐观成功。
- 不改公共组件内部样式。
- 不改冻结、修复、超级爱心、商店蛋、怪兽栏位、宝箱已经接到使用场景的逻辑，除非核对发现它们实际没有读到购买结果。本轮核对见下文「购买结果是否接到使用场景」，没有发现要连带改的缺口，宝箱长按只因共用长按按钮而可能一起改变进度条外形。
- 精华未接喂养，本条不改，只记下。

「深色模式购买卡片」指商城里出售深色模式的那张紫色卡片，不是「应用当前是否处于深色外观」。变更条没有说浅色外观另有一套保留卡片的规则。购买成功后，无论当前外观，这张深色模式商品卡片都不再显示。

## 现状核对（origin/main 4ead97ef）

### 深色模式购买卡片

- Android `ShopPage.kt` 的 `ShopHome` 第 530 行无条件调用 `DarkModeCard`。`DarkModeCard` 第 743–772 行始终画出整张卡。已购买时 `HoldButton` 的 `purchased = snapshot.darkModePurchased`，按钮显示「已购买」（第 757、731 行）。
- iOS `ShopPage.swift` 第 195 行无条件调用 `darkCard`。第 467–485 行同样始终画出整张卡，`purchased: snapshot.darkModePurchased`，已购买时显示「已购买」（第 595–596 行）。
- 购买成功：Android `buyDark` 第 275–278 行在 `applyResult` 成功后设 `darkUnlocked = true`。iOS `darkCard` 第 474–476 行同样。解锁弹层 Android 第 384–387 行、iOS 第 89–91 行。关掉弹层只把 `darkUnlocked` 设回 false，不隐藏卡片。
- 服务端 `shop.go` `PurchaseDarkMode` 第 484–508 行：已购买则直接返回当前商城快照，不重复扣金币；否则扣 `dark_mode_price`，设 `DarkModePurchased = true`。`shopView` 第 215–216 行返回 `dark_mode_purchased`，以及 `dark_mode_enabled = purchased && enabled`。购买本身不改 `DarkModeEnabled`。
- 设置开关读的是 `DarkModeCenter.purchased`，不是商城卡片是否还在。Android `MeHomePage.kt` 第 322–331 行，未购买时开关直接返回。卡片从列表拿掉不会清掉 `dark_mode_purchased`。

### 购买中停留

长按满 `HOLD_MS = 1200` 后才发购买请求。请求返回前按钮显示「购买中...」。两端都没有在成功前改成「已购买」，也没有乐观成功。

Android `HoldButton`（`ShopPage.kt` 第 678–741 行）：

1. 手指按下后开始计时。满 1200ms 且仍按着时，`holding = false`，`busy = true`，显示「购买中...」，然后 `onComplete()` 发请求。不必等松手。
2. `buyDark` 在 `Dispatchers.IO` 上调用 `ShopRemote.buyDarkMode`，即 `POST /v1/economy/shop/dark-mode/purchase`。
3. `wireRequest`（`ApiWire.kt` 第 55 行）连接超时和读取超时各 5000ms。若返回 401 `AUTH_EXPIRED`，会刷新令牌并原样重试一次。没有购买成功后的额外延时动画。
4. 请求返回后 `applyResult` 写入快照，`buyDark` 返回。然后 `busy = false`，`progress = 0`。成功时快照里 `darkModePurchased` 为真，按钮变成「已购买」，同时解锁弹层出现。失败时回到价格文案，并提示「购买失败，请重试」（登录失效除外）。

iOS `HoldBuyButton`（`ShopPage.swift` 第 575–641 行）：

1. 按下开始计时。进度满 1200ms 后，如果手指还没抬起，按钮仍停在按住态「长按购买...」，进度为满，**还不发请求，也不显示「购买中...」**。
2. 只有 `onEnded`（松手）且按下时长 ≥ 1200ms 时，才 `busy = true`，显示「购买中...」，再 `Task { await onComplete() }`。
3. `ShopRemote.call` 先 `AuthSession.validBearer`，再发请求。401 `AUTH_EXPIRED` 且刷新成功时再请求一次。没有购买成功后的额外延时。
4. 请求返回后 `busy = false`，`progress = 0`。成功则快照变为已购买，按钮显示「已购买」，解锁弹层出现。

因此「停在购买中」在代码里对应的是等购买请求返回。iOS 另外还有一段：进度已经走满、手指还按着时，请求尚未发出。这次验收没有当时的请求耗时，计划不编造耗时数字。

宝箱在没有未开宝箱时也用同一个长按按钮（Android 第 499 行，iOS 第 387 行）。宝箱按住时 `holdingLabel` 为空，按住期间仍显示价格；满 1200ms 进入请求后同样显示「购买中...」。

### 长按黑色进度条

- Android 第 711 行按钮 `clip(RoundedCornerShape(d(26f)))`，高度 52，所以按钮本身是胶囊圆角。第 727–728 行进度是 `fillMaxWidth(progress)` 的矩形，自身没有圆角。左端会被外层胶囊裁成圆角。进度未满时，前进端是竖直直线。进度到满格时，右端也会被外层圆角裁到。
- iOS 第 591–592 行用 `scaleEffect` 从左侧拉出海军蓝矩形，第 610 行外层 `clipShape(Capsule())`。同样是左端被裁成圆角，前进端在未满时是竖直直线。
- 画板 S15 上前进端也是竖直直线。变更条按辉这次的预期，要求左端和前进端都做成与按钮一致的圆角。

### 灯笼提手孔

- Android `apps/android/app/src/main/assets/shop/shop_dark.png` 与 iOS `apps/ios/Qlutch/ShopAssets/shop_dark.png` 是同一 blob `771524efd68a98189f7ea91a1992974ba4f25600`，md5 都是 `9b1a40e6cf2e5cfbf657aa7dbea8cb1e`，577×816，RGBA。
- 本地未跟踪的商城 Bridge `figma-files/商城-分层稿-20261227/code/images/61edaaea745595d7aa7d281fb9427b44f62e71fc.png` 以及 `_src/images/` 下同名文件，md5 相同。Bridge 不在 origin/main 里。
- 提手孔中心像素是 `(255, 255, 255, 255)`，不透明白色。孔外背景有透明像素。
- Android `DarkModeCard` 第 772 行、解锁弹层第 842 行使用 `shop_dark`。iOS `darkCard` 第 485 行、解锁弹层第 730 行使用 `shop_dark`。换图会同时影响卡片和弹层上的同一张图。
- 仓库和产品目录里没有已经做好的镂空替换图。本轮不换图。

### 领取红点

- Android 任务卡「领取」按钮第 644 行：可领取时 `Badge(1)` 放在 `Alignment.CenterEnd`，`padding(end = d(16f))`，即按钮右侧、垂直居中。
- iOS 第 273–274 行同样把 `badge(1)` 放在按钮右侧、垂直居中。
- 「全部领取」右侧红圈：Android 第 468–469 行，iOS 第 216–218 行。数字是可领取任务数。
- Android `Badge` 第 597–600 行：20 的圆，`contentAlignment = Alignment.Center`，文字 12sp Bold，没有单独设 lineHeight，也没有关 font padding。
- iOS `badge` 第 529–533 行：文字放进 20×20 的 frame，默认居中。
- 宝箱「打开」按钮右侧也用同一个 `Badge`（Android 第 496 行，iOS 第 378 行）。变更条没有要求移动宝箱红点。若只改数字在圆内的居中，共用 Badge 会一起变；宝箱红点的位置不改。
- 画板 S4 上「领取」红点在按钮右侧、垂直居中，与当前代码一致。变更条按辉这次的预期改到「领取」文案右上角。

### 钥匙数字与提示扣减

商城购买提示会写入购买库存。`grantShopItem`（`shop.go` 第 263–264 行）对 `hint` 执行 `wallet.HintInventory += qty`。`hint_5` 数量 5，`hint_10` 数量 10。

答题页：

- 服务端开局把 `wallet.HintInventory` 放进会话（`practice.go` 第 799 行）。会话视图的 `hint_inventory` 没有 omitempty（第 1410 行），0 也会返回。
- Android `PracticeFlow.kt` 第 213–214 行读入 `hintLeft = hint_remaining_today` 和 `hintInventory`。钥匙显示只用 `hintLeft`：第 1557 行和第 1993 行 `TopStat(icons.key, hintLeft)`。`hintInventory` 被保存，但不参与钥匙数字。
- iOS `PracticeFlow.swift` 第 565 行只用 `opened.hint_remaining_today` 初始化 `hintLeft`。钥匙显示第 1043、1451 行是 `hintLeft`。提示成功后第 2129 行仍只更新 `hintLeft`。iOS 没有把购买库存加进显示。
- 使用提示 `CreatePracticeHint`（`practice.go` 第 876–934 行）：
  - 同一张卡已经出过提示时，直接返回已有提示，不再扣。
  - 若 `quota.Hint >= 5`（`hintDailyCapDefault = 5`），直接 `PRACTICE_HINT_EXHAUSTED`，文案「今日免费提示次数已用完」。这时即使 `HintInventory > 0` 也不能用。
  - 今日次数还没用完时，顺序是：先扣会话免费提示 `SessionFreeHints`（开局默认 `hintSessionFreeDefault = 0`）；否则若 `HintInventory > 0`，先扣购买库存；否则走每日次数。随后无论扣的是哪一项，都 `quota.Hint++`。
  - 所以当前不是「先扣今日剩余，今日用完再扣购买库存」。有购买库存且今日还有剩余时，会先扣购买库存，并且每日已用次数也会加 1。
- 提示响应里的 `hint_inventory` 带 omitempty（第 1529 行）。库存扣到 0 时字段会省略。Android 第 860 行只在字段非空时更新 `hintInventory`，最后一次把库存扣到 0 时，本地库存会停在旧值。

分步课程页：

- 课程加载、作答和提示响应只带 `hint_remaining_today`（`step_course_lifecycle.go` 第 237、339、401 行），不带 `hint_inventory`。
- Android `CourseRemote.kt` 第 190、219 行和提示解析只读 `hint_remaining_today`。`CourseLogic` 把 `keys` 设成 `hintRemaining`。钥匙画在 `CourseUi.kt` 第 923 行。
- iOS `CourseRemote.swift` 第 471、532 行同样只读 `hint_remaining_today`。`CourseView.swift` 第 404–405 行 `keys = result.hintRemaining`。钥匙画在第 912 行。
- `consumeCourseHintQuota` 第 433–446 行：今日已用达到 5 就返回 `PRACTICE_HINT_EXHAUSTED`，否则只给每日提示次数加 1，不读也不扣 `HintInventory`。
- 课程提示失败时，两端客户端把非 2xx 收成「提示失败」，不展示服务端的「今日免费提示次数已用完」。Android `CourseRemote.kt` 第 207 行，iOS `CourseRemote.swift` 第 523 行。

答题页提示失败：文案含「提示」「HINT」「用尽」「不足」时打开现有「补充提示」弹层，否则错误 toast。Android 第 850–854 行，iOS 第 2121–2124 行。这个弹层的购买按钮仍是「支付未接通，未扣款」，本条不改这个旧弹层。

### 购买结果是否接到使用场景

- 提示：购买写入 `HintInventory`，但答题页和分步课程页钥匙都不显示它；今日次数用完后也不能继续用购买库存。这是本条要改的。
- 精华：购买写入 `EssenceCommon` / `EssenceRare` / `EssenceLegendary`。喂养读取的是 `FeedInventory`（`egg_hatch.go` 的 `feed_inventory`）。本条不改。
- 冻结、修复、超级爱心、商店蛋、怪兽栏位、宝箱：本轮没有把它们列为要改的路径。变更条说除非它们实际没有读到购买结果。计划不扩大去改这些使用场景。

## Intent

**Problem:** 辉验收商城时看到：深色模式买完后卡片还在并显示「已购买」；长按购买会停在「购买中」；长按进度条前进端是直角；灯笼提手孔是白块；领取红点不在文案右上角，红圈数字看起来不居中；商城买到的提示没有加到答题页和分步课程页的钥匙上，今日次数用完后也不能继续用购买的提示。

**Approach:** 按变更条改 Android、iOS 和提示扣减。深色模式购买成功并关掉解锁弹层后隐藏整张深色模式商品卡片。购买中只等到请求返回，成功前不改成已购买。长按进度条两端做成与按钮一致的圆角。两端一起换上提手孔透明的 `shop_dark.png`。领取红点移到「领取」文案右上角，两处红圈数字在圆内水平和垂直居中。钥匙显示今日剩余加未用掉的购买提示库存，扣减改为先扣今日剩余，用完再扣购买库存。

## Boundaries & Constraints

**Always:**

- 只改 Android 与 iOS。
- 深色模式长按购买成功后，解锁弹层仍出现。关掉弹层后，整张深色模式购买卡片从商城消失。已经买过的账号再次进入商城，也不再显示这张卡。
- 设置里的深色模式开关继续只看是否已购买，不因卡片消失而失效。
- 购买请求返回前，按钮可以停在「购买中」。请求成功后马上离开「购买中」。成功前不改成已购买，不做乐观成功。
- 长按黑色进度条的左端和前进端都是与按钮一致的圆角。
- 灯笼提手孔镂空透明，露出卡片底色。Android 与 iOS 一起换同一张图。
- 「领取」红色次数圆点在「领取」文案右上角。数字在红圈内水平和垂直居中。「全部领取」右侧红圈数字同样居中。
- 钥匙数字 = 今日剩余提示次数 + 商城购买且尚未用掉的提示库存。今日剩余 5、购买库存 10 时显示 15。
- 使用提示先扣今日剩余。今日用完后继续扣购买库存。购买库存大于 0 时，不能因为今日次数用完就提示次数耗尽。分步课程同样。用掉后两处钥匙数字随之减少。
- 计划按用户路径写进入、前置、是否请求、成功、失败。

**Never:**

- 不改鸿蒙。
- 不改公共组件内部样式。商城长按按钮和红圈是 `ShopPage` 里的私有实现，不改公共组件。
- 不改精华库存和喂养库存的接通。
- 不改冻结、修复、超级爱心、商店蛋、怪兽栏位、宝箱已经接到使用场景的逻辑。
- 不改宝箱「打开」按钮上红点的位置。
- 不改商品价格、任务规则和领取发金币。
- 本轮不提交，不改代码，不合 main，不部署，不打包，不装真机，不部署生产。
- 不安排测试专家，不做界面自测。

## I/O & Edge-Case Matrix

每条都写：从哪里进入、前置条件、会不会发请求、成功后看到什么、失败后看到什么。

| ID | 路径 | 从哪里进入 / 前置条件 | 请求 | 成功后看到什么 | 失败后看到什么 |
|----|------|----------------------|------|----------------|----------------|
| P01 | Android 深色模式长按购买成功后卡片消失 | 从首页顶部金币、连胜日历左上角冰晶，或「我的 → 数据 → 商店」进入商城，向下看到「功能」里的深色模式卡片。前置：已登录；`dark_mode_purchased` 为假；金币足够支付深色模式价格。不要求有知识包。当前外观是浅色或深色都不改变这条。 | 会。长按满 1200ms 后发 `POST /v1/economy/shop/dark-mode/purchase`。 | 解锁弹层仍出现。关掉弹层后，商城不再显示整张深色模式购买卡片，也不再留下「已购买」按钮。余额按购买结果减少。 | 见 P03。 |
| P02 | iOS 深色模式长按购买成功后卡片消失 | 与 P01 相同的三个入口，进入同一张深色模式卡片。前置与 P01 相同。 | 会。同一购买接口。iOS 要等松手且按下时长满 1200ms 才发请求，见 P07。 | 与 P01 相同：解锁弹层仍出现；关掉后整张深色模式购买卡片消失。 | 见 P04。 |
| P03 | Android 深色模式购买失败 | 在 P01 的卡片上长按满 1200ms。前置：未购买。金币不足、网络失败或服务端错误。 | 会。发出购买请求。 | 不适用。 | 不出现解锁弹层。卡片仍在。按钮离开「购买中」，回到价格和「购买」。不显示「已购买」。非登录失效时提示「购买失败，请重试」。登录失效沿用现有「登录已失效」并回登录页。 |
| P04 | iOS 深色模式购买失败 | 在 P02 的卡片上长按满 1200ms 后松手。前置与 P03 相同。 | 会。 | 不适用。 | 与 P03 相同：弹层不出现，卡片仍在，按钮回到购买价格，不显示「已购买」。 |
| P05 | 长按未满就松手 | Android 或 iOS，在未购买的深色模式按钮上按住，未满 1200ms 松手。 | 不发购买请求。 | 不适用。进度清零，按钮回到价格和「购买」。卡片仍在。 | 无单独失败。 |
| P06 | 购买中停留，Android | 在未购买的深色模式卡片上按住满 1200ms。前置：未购买。手指可以继续按着。 | 会。满 1200ms 且仍按着时发出购买请求，不必等松手。 | 请求返回前按钮显示「购买中...」，黑色进度为满。请求成功返回后马上离开「购买中」。随后解锁弹层出现。此时不先把按钮改成「已购买」再等请求。关掉弹层后卡片消失，见 P01。请求期间若卡片仍在，按钮保持「购买中」，不提前变成已购买。 | 请求失败后离开「购买中」，回到购买价格，见 P03。超时按现有连接和读取各 5000ms，以及可能的一次令牌刷新重试，结束后才更新按钮。 |
| P07 | 购买中停留，iOS | 在未购买的深色模式卡片上按住。前置：未购买。 | 会，但发出时机与 Android 不同。进度满 1200ms 后若手指还按着，还不发请求，按钮仍是「长按购买...」。松手且按下时长满 1200ms 后才发购买请求，并显示「购买中...」。 | 请求返回前停在「购买中...」。请求成功返回后马上离开「购买中」，解锁弹层出现。成功前不改成「已购买」。关掉弹层后卡片消失，见 P02。实施时若进度已满但尚未松手，不把这段按住显示成已经购买成功。不在松手前做乐观成功。 | 请求失败后离开「购买中」，回到购买价格，见 P04。401 过期时可能刷新后再请求一次，这段仍算等待请求返回。 |
| P08 | 已经买过深色模式后再进商城 | 从 P01 的任一入口再次进入商城。前置：`dark_mode_purchased` 为真，包括本次购买后离开再回来，以及以前已经买过。 | 会。进入商城发已有 `GET /v1/economy/shop`。 | 商城不显示整张深色模式购买卡片。不显示「已购买」。下面的邀请横幅仍在。 | 商城加载失败时沿用现有空白加载失败，不编造卡片。登录失效沿用现有回登录页。 |
| P09 | 解锁弹层和设置开关 | 购买成功后出现解锁弹层。可点关闭，或点前往设置。之后到「我的」设置里看深色模式开关。前置：刚刚购买成功，或以前已购买。 | 关闭弹层不发请求。前往设置不因本条新增请求。切换开关仍走已有 `PUT /v1/economy/shop/dark-mode`。 | 弹层仍按原口径出现，仍使用灯笼图。关闭后回到商城，且深色模式购买卡片已消失。设置开关在已购买后仍可打开或关闭，不因卡片消失而锁住。 | 开关请求失败时沿用设置页现有失败表现，本条不改设置页。 |
| P10 | Android 长按进度条圆角 | 在商城长按深色模式购买按钮，或长按尚无未开宝箱时的宝箱购买按钮。前置：按钮处于按住过程，黑色进度正在前进。 | 按住过程本身不发请求。满 1200ms 后才发购买请求。 | 黑色进度条左端和前进端都是与按钮一致的圆角，不是直角。进度未满时前进端也是圆角。 | 无单独失败。中途松手仍取消，进度消失。 |
| P11 | iOS 长按进度条圆角 | 与 P10 相同的两个长按按钮。 | 按住过程本身不发请求。 | 与 P10 相同：左端和前进端都是与按钮一致的圆角。 | 无单独失败。 |
| P12 | Android 灯笼提手孔 | 进入商城，看到深色模式卡片右上角灯笼。未购买时卡片在。购买成功后的解锁弹层上也有同一张灯笼。 | 不发请求。只换本地图。 | 提手孔透明，能看到卡片紫色底或弹层底，没有白色块。 | 无单独失败。本轮不换图。实施时若没有镂空图，不能用现在这张白孔图交差。 |
| P13 | iOS 灯笼提手孔 | 与 P12 相同的卡片和弹层。 | 不发请求。 | 与 P12 相同，且与 Android 使用同一张替换后的图。 | 无单独失败。 |
| P14 | Android 「领取」红点 | 进入商城，每日任务下方某张任务按钮是「领取」。前置：该任务状态是可领取。 | 只看位置不发请求。点「领取」仍发已有领取请求。 | 红色次数圆点在「领取」文案右上角，不在按钮右侧垂直居中。数字在红圈内水平和垂直居中。当前这个数字是 1。 | 领取失败沿用现有表现，红点位置不因失败改回右侧。 |
| P15 | iOS 「领取」红点 | 与 P14 相同。 | 与 P14 相同。 | 与 P14 相同。 | 与 P14 相同。 |
| P16 | Android 「全部领取」红圈数字 | 进入商城，每日任务标题右侧「全部领取」。前置：可领取数量大于 0，红圈才出现。 | 只看数字居中不发请求。点「全部领取」仍发已有全部领取请求。 | 红圈仍在「全部领取」右侧。数字在红圈内水平和垂直居中。 | 没有可领取任务时不显示这个红圈。领取失败不改位置要求。 |
| P17 | iOS 「全部领取」红圈数字 | 与 P16 相同。 | 与 P16 相同。 | 与 P16 相同。 | 与 P16 相同。 |
| P18 | Android 答题页钥匙显示购买的提示 | 进入答题页。前置：已登录，已有知识包并打开练习会话。今日剩余为 5，商城购买且未用掉的提示库存为 10，例如买了两次、每次数量合计 10。 | 会。打开会话的已有响应带回 `hint_remaining_today` 和 `hint_inventory`。本条不新增进入请求。 | 顶部钥匙数字是 15，即今日剩余加购买库存。不是只显示 5。 | 会话打不开时沿用答题页现有失败，不显示编造的钥匙数字。 |
| P19 | iOS 答题页钥匙显示购买的提示 | 与 P18 相同。 | 与 P18 相同。 | 与 P18 相同，钥匙显示 15。 | 与 P18 相同。 |
| P20 | Android 分步课程页钥匙显示购买的提示 | 从知识包进入分步课程，停在带钥匙的课程页。前置：已登录，有该知识包和课程。今日剩余 5，购买库存 10。 | 会。课程加载或作答的已有响应目前只带 `hint_remaining_today`。实施后这些响应还要能得到购买库存，或直接得到两者之和。 | 钥匙数字是 15。 | 课程加载失败时沿用现有失败，不显示编造的钥匙数字。 |
| P21 | iOS 分步课程页钥匙显示购买的提示 | 与 P20 相同。 | 与 P20 相同。 | 钥匙数字是 15。 | 与 P20 相同。 |
| P22 | Android 答题页今日次数用完后继续用购买提示 | 在答题页点「提示」。前置：今日剩余已是 0，购买库存大于 0。该卡还没有出过提示。 | 会。`POST /v1/knowledge/practice-sessions/{session_id}/hints`。 | 提示成功出现。扣 1 个购买库存，不因为今日次数用完而提示耗尽。钥匙数字减少 1。 | 今日剩余和购买库存都是 0 时，沿用现有失败：打开「补充提示」弹层。网络等其他失败仍是错误提示。 |
| P23 | iOS 答题页今日次数用完后继续用购买提示 | 与 P22 相同。 | 会。同一提示接口。 | 与 P22 相同。 | 与 P22 相同。 |
| P24 | Android 答题页先扣今日剩余 | 在答题页点「提示」。前置：今日剩余大于 0，购买库存也大于 0。 | 会。同一提示接口。 | 提示成功。只扣今日剩余 1，购买库存不变。钥匙数字减少 1。 | 请求失败时不扣，钥匙数字不变。 |
| P25 | iOS 答题页先扣今日剩余 | 与 P24 相同。 | 会。 | 与 P24 相同。 | 与 P24 相同。 |
| P26 | Android 分步课程今日次数用完后继续用购买提示 | 在分步课程页点提示。前置：今日剩余 0，购买库存大于 0。 | 会。`POST /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/hints`。 | 提示成功。扣 1 个购买库存。钥匙数字减少 1。不能因为今日次数用完就失败。 | 今日剩余和购买库存都是 0 时，沿用现有「提示失败」。 |
| P27 | iOS 分步课程今日次数用完后继续用购买提示 | 与 P26 相同。 | 会。同一课程提示接口。 | 与 P26 相同。 | 与 P26 相同。 |
| P28 | 分步课程先扣今日剩余 | Android 与 iOS 分步课程页点提示。前置：今日剩余大于 0，购买库存也大于 0。 | 会。课程提示接口。 | 只扣今日剩余 1，购买库存不变。钥匙数字减少 1。 | 请求失败时不扣，钥匙数字不变。 |
| P29 | 精华未接喂养 | 在商城购买普通、稀有或传说精华。 | 会。已有商品购买请求。 | 本条不改。购买仍只记入精华库存。 | 本条不改。不把喂养库存改成读取精华库存。 |

## 现有服务端核对

- 深色模式购买不需要新接口。隐藏卡片由客户端根据已有 `dark_mode_purchased` 决定。服务端继续保存已购买，设置开关继续用这个标记。
- 提示购买已经写入 `HintInventory`。缺的是使用顺序、今日用完后的放行，以及课程响应没有购买库存。
- 答题提示响应的 `hint_inventory` 在值为 0 时会因 omitempty 省略。若客户端把省略当成「不更新」，最后一次扣到 0 后钥匙会偏大。实施时要让 0 也能被客户端看到，或者客户端把省略的库存按 0 处理。会话打开响应没有这个问题。
- 课程加载、作答、提示响应目前没有 `hint_inventory`。

## 本切片拟改的服务端能力

- 答题提示：今日剩余大于 0 时只增加今日已用次数，不扣购买库存。今日剩余为 0 且购买库存大于 0 时，扣 1 个购买库存，不返回次数耗尽，也不再增加已经用完的每日次数。两者都是 0 时才返回 `PRACTICE_HINT_EXHAUSTED`。
- 同一张答题卡重复要提示，仍返回已有提示，不再扣。
- 会话免费提示默认是 0。若某次会话里这项大于 0，变更条没有要求改它。实施时不要让它破坏「先扣今日剩余，再扣购买库存」。
- 分步课程提示使用同一套顺序，并扣同一个 `HintInventory`。
- 课程相关响应补上购买库存，或补上已经加总的钥匙数字。客户端最终显示今日剩余加购买库存。
- 不改精华和喂养。

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShopPage.kt` — `DarkModeCard` 第 530、743 行始终显示；`HoldButton` 第 678–741 行负责长按、购买中和矩形进度；任务「领取」红点第 644 行；`Badge` 第 597 行；`shop_dark` 第 772、842 行。
- `apps/ios/Qlutch/Shell/ShopPage.swift` — `darkCard` 第 195、467 行始终显示；`HoldBuyButton` 第 575–641 行在松手后才发请求；「领取」红点第 273 行；`badge` 第 529 行；`shop_dark` 第 485、730 行。
- `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShopRemote.kt` — `buyDarkMode` 第 68 行；`HOLD_MS = 1200` 第 164 行。
- `apps/ios/Qlutch/Shell/ShopRemote.swift` — `buyDarkMode` 第 63 行；`holdMs = 1200` 第 198 行；401 刷新重试第 85–110 行。
- `apps/android/app/src/main/java/cn/com/qlutch/app/ApiWire.kt` — `wireRequest` 超时 5000ms，过期刷新后重试一次。
- `apps/android/app/src/main/assets/shop/shop_dark.png`、`apps/ios/Qlutch/ShopAssets/shop_dark.png` — 当前同一张图，提手孔不透明白。
- `services/api/internal/knowledge/shop.go` — `grantShopItem` 把购买提示加到 `HintInventory`；`PurchaseDarkMode` 写入已购买。
- `services/api/internal/knowledge/practice.go` — `CreatePracticeHint` 第 876 行；今日用完先拒绝；有库存时先扣库存。
- `services/api/internal/knowledge/step_course_lifecycle.go` — `consumeCourseHintQuota` 第 433 行只扣每日次数；响应只有 `hint_remaining_today`。
- `apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt` — 钥匙第 1557、1993 行只显示 `hintLeft`。
- `apps/ios/Qlutch/Home/PracticeFlow.swift` — 钥匙第 1043、1451 行只显示 `hintLeft`。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseRemote.kt`、`CourseLogic.kt`、`CourseUi.kt` — 课程钥匙只来自 `hint_remaining_today`。
- `apps/ios/Qlutch/Chat/Course/CourseRemote.swift`、`CourseLogic.swift`、`CourseView.swift` — 同上。
- `apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt`、`apps/ios/Qlutch/Shell/MeHomePage.swift` — 设置深色模式开关看是否已购买。不改开关逻辑，只确认卡片消失不影响它。

## Tasks & Acceptance

**Execution:**

- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShopPage.kt` — 已购买时不画 `DarkModeCard`；购买成功后的等待只持续到请求返回；长按进度左端和前进端做成与按钮一致的圆角；「领取」红点改到文案右上角；红圈数字在圆内居中 — 对应 P01、P03、P05、P06、P08、P10、P14、P16。
- [ ] `apps/ios/Qlutch/Shell/ShopPage.swift` — 同样隐藏已购买的深色模式卡片；写清并保持请求返回前才离开「购买中」，成功前不显示已购买；进度条两端圆角；领取红点和数字居中 — 对应 P02、P04、P05、P07、P08、P11、P15、P17。
- [ ] `apps/android/app/src/main/assets/shop/shop_dark.png` 与 `apps/ios/Qlutch/ShopAssets/shop_dark.png` — 两端换成提手孔透明的同一张图。本轮不换 — 对应 P12、P13。
- [ ] `services/api/internal/knowledge/practice.go` — 先扣今日剩余，今日用完后扣购买库存；库存为 0 时响应仍能让客户端知道是 0 — 对应 P22–P25。
- [ ] `services/api/internal/knowledge/step_course_lifecycle.go` — 课程提示按同一顺序扣购买库存，并让课程响应带上购买库存 — 对应 P20、P21、P26–P28。
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt` 与 `apps/ios/Qlutch/Home/PracticeFlow.swift` — 钥匙显示今日剩余加购买库存，用掉后跟着减少 — 对应 P18、P19、P22–P25。
- [ ] 两端分步课程的 Remote、Logic 和页面 — 钥匙显示今日剩余加购买库存 — 对应 P20、P21、P26–P28。
- [ ] 为提示扣减顺序、今日用完后仍可用购买库存、库存扣到 0 后的返回值补单元测试。不跑界面自测。
- [ ] 不改鸿蒙，不改精华与喂养，不动主仓未提交的图标、BMAD 规则和 Gizmo 调研。

**Acceptance Criteria:**

- WHEN 深色模式购买成功并关掉解锁弹层，the system shall 在 Android 与 iOS 商城都不再显示整张深色模式购买卡片。
- WHEN 账号已经购买过深色模式并再次进入商城，the system shall 不显示这张卡片，也不显示「已购买」。
- WHEN 解锁弹层出现，the system shall 仍按原口径出现。
- WHEN 已购买用户打开设置里的深色模式开关，the system shall 仍可切换。
- WHEN 购买请求尚未成功返回，the system shall 不把按钮改成已购买。
- WHEN 购买请求成功返回，the system shall 马上离开「购买中」。
- WHEN 长按黑色进度条正在前进，the system shall 让左端和前进端都是与按钮一致的圆角。
- WHEN 显示深色模式灯笼，the system shall 让提手孔透明并露出底色。
- WHEN 任务按钮显示「领取」且可领取，the system shall 把红色次数圆点放在「领取」文案右上角，并让数字在红圈内水平和垂直居中。
- WHEN 「全部领取」右侧显示红圈，the system shall 让数字在红圈内水平和垂直居中。
- WHEN 今日剩余 5 且购买提示库存 10，the system shall 在答题页和分步课程页钥匙上显示 15。
- WHEN 今日提示次数用完且购买库存大于 0，the system shall 仍允许答题页和分步课程页使用提示，并扣购买库存，钥匙数字随之减少。
- WHEN 今日剩余大于 0，the system shall 先扣今日剩余，不先扣购买库存。

## Design Notes

- 隐藏的是深色模式商品卡片，不是把按钮改成「已购买」后留卡。
- 进度条共用长按按钮。宝箱在需要长按购买时也会看到同一条黑色进度，圆角会一起改变。宝箱购买结果和开箱逻辑不改。
- 红圈数字居中若改共用的私有 `Badge`，宝箱「打开」上的数字也会一起居中。宝箱红点位置不改。
- 灯笼卡片和解锁弹层共用 `shop_dark`，换图会一起换。
- 没有现成的镂空替换图。实施换图前需要一张提手孔 alpha 为 0 的图，尺寸可继续用 577×816。
- 领取红点要相对「领取」这几个字的右上角定位，而不是相对整颗按钮的右侧居中。

## Verification

本轮只交计划，不编译、不改代码、不跑界面自测。后续实施时做编译、单元测试和 BMAD 构建本身要求的代码检查。界面由辉手动测试。

## Open Questions

- 镂空灯笼图目前没有单独文件。实施换图时需要提供提手孔透明的图。这不阻塞本轮计划草稿。
- iOS 在进度已满、手指未松时还不发请求。变更条要求写清这段等待，没有要求改成和 Android 一样在按住满 1200ms 时就发请求。计划保持「请求返回前可以停在购买中，成功前不显示已购买」，不把 iOS 的松手才发请求改掉，除非核对时另定。

## 评审

## Plan Change Log

本轮是第一版计划草稿。没有上一版。本轮不提交，不改代码。

## Review

- 结论：通过。分支 tip a3f152554cae99e2906b5c0e9f15f744e924d5a6。
- 必改：无。
- 建议：无。
