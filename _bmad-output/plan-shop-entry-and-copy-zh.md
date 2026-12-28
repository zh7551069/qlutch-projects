---
title: '商城入口与商城学习材料英文改中文'
type: feature
ticket: ''
created: '2026-12-28'
status: draft
baseline_revision: '50c2f31f122007d94113eaddbad45d9353c40a46'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 商城入口与商城学习材料英文改中文（草稿 v0.1.0 · 2026-12-28）.md'
  - 'figma-files/商城-分层稿-20261227/code/index.html'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/index.html'
---

# 计划 · 商城入口与商城学习材料英文改中文（草稿 · 2026-12-28）

- 路线：BMAD 完整路线（route: full）。本次改的是商城入口和返回落点，不走一次性路线。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改代码，不合 main，不部署，不打包，不推送。
- 代码基线：origin/main `50c2f31f122007d94113eaddbad45d9353c40a46`。主仓当前分支仍是 main，HEAD 是 `6fa9afe2c2dc2c7fa7eb357cc4de86fcd473d08c`，与 origin/main 不是同一个提交。看代码只用 `git show origin/main:...` 和 `git grep`，没有切换主仓分支，没有改主仓工作区。本轮没有 fetch。
- 实施依据：辉 2026-12-28 08:53 Asia/Shanghai 原文：「首页顶部金币按钮，连胜打卡日历左上角图标按钮点击后，都要可以进入商城，再检查一下商城和学习材料，所有英文文案都要翻译为中文」。范围以变更条草稿 v0.1.0 为准。
- 口径：入口、返回落点和英文对照以变更条为准。变更条标「稿上没有，建议」的中文是建议译法，不是稿面中文；辉验收时可以改用词。标「稿面中文」的只有学习材料分享卡两句。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。frontmatter 的 review 留空。
- 风险：medium。改的是入口、返回和展示文案，不改商城商品、价格、任务规则、奖励，也不改接口字段。

## 现状核对（origin/main 50c2f31f）

- 首页顶部金币：Android `HomeV1Screen.kt` 第 678 行、iOS `HomeV1Screen.swift` 第 422 行，金币 `ResourceChip` 的点击由首页自己传入，内容是弹出「功能待开发」（`ShellCopy.pendingDev`）。
- Live 顶部金币：Android `LiveHomePage.kt` 第 218 行、iOS `LiveHomePage.swift` 第 117 行，同样传入「功能待开发」。首页和 Live 共用 `ResourceChip`，点击各自由页面传入。
- 连胜日历：Android `StreakCalendarSheet.kt` 第 97、99 行，iOS `StreakCalendarSheet.swift` 第 35、36 行，左上角冰晶芯片和旁边的扳手芯片都没有点击处理。右上角关闭调用 `onDismiss`。
- 连胜日历只在首页顶部连胜芯片打开时出现：Android `MainActivity.kt` 第 345 行、iOS `ContentView.swift` 第 240 行把 `onOpenStreakCalendar` 接到 `streakCalendarOpen = true`。日历画在壳层，zIndex 10，盖住底部 Tab。Live 顶部连胜芯片仍是「功能待开发」。
- 现有商城 `ShopFlow` 只挂在「我的」页内部：Android `MeHomePage.kt` 第 384 行，iOS `MeHomePage.swift` 第 190 行。数据页签的「商店」把 `place` 设为 Shop。商城返回把 `place` 设回 Root，`tab` 不变，所以仍停在「数据」页签。商城里「前往设置」进入设置，设置返回时若 `shopReturn` 为真则回到商城。
- 商城在「我的」里时底部 Tab 隐藏（`MeHomeRules.hidesDock` 对 Shop 为真）。
- 商城加载：`GET /v1/economy/shop`。401 且错误码是 AUTH_EXPIRED 或 AUTH_REQUIRED 时 `authExpired` 为真。Android `ShopFlow` 调用 `onAuthExpired("登录已失效")`，壳层清掉会话并回到登录页。iOS `ShopFlow` 的 `onAuthExpired` 默认空处理，「我的」页挂载时没有传入，所以停在商城。加载失败且没有快照时，两端都只显示顶栏「商城」和返回，正文为空，没有失败文案。
- 三张任务标题由服务端 `services/api/internal/knowledge/shop.go` 的 `defaultShopQuests` 下发：`share_deck` 为 Share decks with 3 people，`quiz_10` 为 Answer 10 questions，`study_today` 为 Get a 10-day streak。客户端原样显示 `quest.title`。配置覆盖只改奖励，不改标题。
- 按钮文字在客户端：Android `ShopRemote.kt` 第 233、234 行，iOS `ShopRemote.swift` 第 273、274 行，`start_quiz` 显示 Start a quiz，`study_today` 且不是 `streak_5` 时显示 Study today。`streak_5` 未完成时按钮为空。
- 学习材料界面英文在 Android `MaterialsBridgeUi.kt`、`MaterialsImportFlow.kt`、`MaterialsLibrary.kt`，iOS `MaterialsBridgeUI.swift`、`MaterialsImportFlow.swift`、`MaterialsLibrary.swift`。导入结果弹框 `ImportResultHost` 只由学习材料导入流程启动。

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 首页顶部金币点击只提示「功能待开发」，连胜打卡日历左上角冰晶没有点击。已接通的商城入口只有「我的 → 数据 → 商店」。商城三张任务标题和两个任务按钮仍是英文，学习材料多处界面字仍是英文。

**Approach:** 只做 Android 与 iOS。首页金币和日历冰晶的点击由各自页面或弹层传入，打开现有同一套商城，不改 `ResourceChip` 内部。返回按进入来源回到首页、连胜日历或「我的」数据页签。商城任务标题在服务端默认标题改中文，按钮和学习材料界面字在两端客户端改中文。建议译法按变更条执行，不写成稿面中文。

成功信号：已登录用户从首页顶部金币、连胜日历左上角冰晶都能进入商城，返回回到进入前的页面；「我的 → 数据 → 商店」的返回不变；Live 顶部金币仍提示「功能待开发」；商城和学习材料对照表里的界面英文在两端都显示对应中文，Qlutch、PDF、AI 和用户数据不变。

## Boundaries & Constraints

**Always:**

- 只做 Android 与 iOS，不做鸿蒙。已合入的鸿蒙代码不动。
- 首页顶部金币点击进入商城，不再提示「功能待开发」。只改首页传入的点击。
- 连胜日历左上角冰晶点击进入商城。
- 从首页金币进入的商城，返回首页。从日历冰晶进入的商城，返回连胜打卡日历，日历仍打开，不是只回到日历下面的首页。从「我的 → 数据 → 商店」进入的商城，返回「我的」并保持「数据」页签。
- 两个新入口沿用现有商城的登录失效和其他加载失败表现，不另做登录提示，不编造失败文案。
- 中文用词按变更条对照表。标「稿上没有，建议」的保持为建议译法。
- 商城从新入口打开时，底部 Tab 与从「我的」进入商城时一样被盖住，避免在商城上切走 Tab。

**Never:**

- 不改 `ResourceChip` 内部，不把所有金币点击统一成进入商城。
- 不改 Live 页顶部金币，不改 Live 页顶部连胜芯片。
- 不改扳手和日历右上角关闭。
- 不改商城商品、价格、任务规则、奖励、任务去向和已有中文。
- 不翻译 Qlutch、PDF、AI，不翻译卡组名、文件名、题卡正文、选项正文、判断题选项正文和笔记正文里的 Key points。
- 文件名为空时回退显示的 content_type 不改成固定中文。
- 不新增接口，不改请求字段。
- 本轮不提交，不改代码，不合 main，不部署，不打包。
- 不安排测试专家，不做界面自测。

## I/O & Edge-Case Matrix

每条都写：从哪里进入、前置条件、会不会发请求、成功后看到什么、失败后看到什么。

| ID | 路径 | 从哪里进入 / 前置条件 | 请求 | 成功后看到什么 | 失败后看到什么 |
|----|------|----------------------|------|----------------|----------------|
| P01 | 首页顶部金币进入商城 | 底部 Tab「首页」。点顶部金币按钮。前置：已登录并停在首页。点击不检查登录，也不要求有知识包。 | 会。打开商城后发已有 `GET /v1/economy/shop`。点击本身不另发请求。 | 进入现有商城，顶栏「商城」、返回、余额、每日任务、宝箱和商品与从「我的」进入时相同。不再出现「功能待开发」。底部 Tab 被商城盖住。 | 登录失效见 P08、P09。其他加载失败见 P10。 |
| P02 | 从首页金币进入的商城返回 | 在 P01 打开的商城首页，点商城顶栏返回。Android 系统返回与顶栏返回同一落点。前置：商城停在商城首页，没有打开宝箱页、选择卡组页或学习方式弹框。 | 返回本身不发请求。 | 回到首页，首页顶部金币、连胜芯片和原来的首页内容仍在。不落到「我的」。 | 无单独失败。 |
| P03 | 打开连胜打卡日历 | 底部 Tab「首页」，点顶部连胜芯片。前置：已登录并停在首页。 | 会。沿用已有连胜日历请求。 | 出现连胜打卡日历。左上角是冰晶库存芯片，旁边是扳手库存芯片，右上角是关闭。 | 没有缓存且请求失败时，沿用已有「网络异常，请重试」，日历关闭，停在首页。这时点不到冰晶。 |
| P04 | 日历左上角冰晶进入商城 | 在 P03 打开的连胜日历里，点左上角冰晶。前置：日历已打开。不要求有知识包。 | 会。打开商城后发已有 `GET /v1/economy/shop`。 | 进入现有商城，内容和 P01 相同。商城盖在日历之上。 | 登录失效见 P08、P09。其他加载失败见 P10。 |
| P05 | 从日历冰晶进入的商城返回 | 在 P04 打开的商城首页，点商城顶栏返回。Android 系统返回与顶栏返回同一落点。前置：商城停在商城首页。 | 返回本身不发请求。 | 回到连胜打卡日历，日历仍打开，左上角仍是冰晶。不是只回到日历下面的首页。 | 无单独失败。 |
| P06 | 日历扳手 | 在打开的连胜日历里，点冰晶旁边的扳手。 | 不发请求。 | 保持现在的行为：扳手没有点击处理，不进入商城，不出现「功能待开发」，日历不关闭。 | 无。 |
| P07 | 日历关闭 | 在打开的连胜日历里，点右上角关闭。 | 不发请求。 | 关闭日历，回到首页。不进入商城。 | 无。 |
| P08 | 新入口遇到登录失效，Android | 从 P01 或 P04 打开商城。前置：商城加载返回 401，且错误码是 AUTH_EXPIRED 或 AUTH_REQUIRED。正常启动时没有登录会话会先到欢迎和登录，到不了首页，所以这是会话失效后的情况。 | 会。已有商城加载请求。 | 不适用。 | 沿用现有 Android 商城：按「登录已失效」清掉会话，回到登录页。不另做登录提示。 |
| P09 | 新入口遇到登录失效，iOS | 与 P08 相同的前置。 | 会。iOS 商城请求在 AUTH_EXPIRED 时会先尝试刷新；刷新后仍是 401 且错误码是 AUTH_EXPIRED 或 AUTH_REQUIRED，才算登录失效。 | 不适用。 | 沿用现有 iOS 商城：登录失效回调没有接到页面，默认空处理。停在商城，顶栏有「商城」和返回，正文为空，不展示余额、任务、宝箱和商品。点返回按进入来源回到首页或连胜日历。 |
| P10 | 新入口遇到其他加载失败 | 从 P01 或 P04 打开商城。前置：加载失败，但不是 P08、P09 的登录失效。 | 会。已有商城加载请求。 | 不适用。 | Android 与 iOS 都停在商城，顶栏有「商城」和返回，正文为空，不编造失败文案。点返回按进入来源回到首页或连胜日历。从冰晶进入的，返回后日历仍打开。 |
| P11 | 「我的 → 数据 → 商店」 | 底部 Tab「我的」，切到「数据」页签，点「商店」。前置：已登录。点击不检查登录。 | 会。打开商城后发已有 `GET /v1/economy/shop`。 | 进入现有商城。行为与现在相同。 | 登录失效和其他加载失败沿用现有表现，与 P08、P09、P10 相同，只是返回落点是「我的」。 |
| P12 | 从「我的」进入的商城返回 | 在 P11 打开的商城首页，点商城顶栏返回。 | 返回本身不发请求。 | 回到「我的」页根页，不切换底部 Tab，仍停在进入前的「数据」页签。 | 无单独失败。 |
| P13 | 商城里进入设置再返回 | 在商城深色模式已解锁提示里点「前往设置」。前置：商城已打开，来源可以是首页金币、日历冰晶或「我的 → 数据 → 商店」。 | 沿用设置页已有请求。 | 打开设置。设置返回回到商城。之后再点商城返回，仍按进入来源回到首页、连胜日历或「我的」数据页签。从新入口进设置时，不把用户留在「我的」页。 | 设置页失败沿用已有表现。 |
| P14 | 商城内部页返回 | 在商城打开宝箱页、选择卡组页或学习方式弹框后返回或关闭。 | 沿用这些页已有请求。关闭后回到商城首页时沿用已有刷新。 | 先回到商城首页，不直接离开商城。再点商城返回，才按进入来源离开。 | 刷新失败时沿用现有商城表现。 |
| P15 | Live 顶部金币 | 底部 Tab「Live」，点顶部金币。 | 不发请求。 | 仍弹出「功能待开发」，不进入商城。 | 无。 |
| P16 | Live 顶部连胜 | 底部 Tab「Live」，点顶部连胜芯片。 | 不发请求。 | 仍弹出「功能待开发」，打不开连胜日历，因此也不会从 Live 进入冰晶这条路径。 | 无。 |
| P17 | 商城每日任务标题 | 从任一入口进入商城，商城加载成功。前置：对应任务未领取，仍显示在每日任务里。 | 会。标题来自已有 `GET /v1/economy/shop` 的 `title`。 | Share decks with 3 people 显示「向 3 人分享卡组」。Answer 10 questions 显示「回答 10 道题」。Get a 10-day streak 显示「连续学习 10 天」。三句都是「稿上没有，建议」。已是中文的「连续学习 5 天」「赢得一场直播对局」「关注 3 位好友」不变。 | 加载失败时正文为空，看不到任务标题。见 P10。 |
| P18 | 商城任务按钮 | 与 P17 相同。 | 按钮文字在客户端，不另发请求。 | Start a quiz 显示「开始学习」。Study today 显示「今天学习」。两句都是「稿上没有，建议」。已是中文的「分享卡组」「开始直播」「查找好友」「领取」不变。「连续学习 5 天」未完成时仍没有按钮。按钮去向不变：开始学习和今天学习仍打开选择学习方式。 | 与 P17 相同。 |
| P19 | 邀请说明 | 商城邀请横幅，以及从「邀请好友」打开的邀请说明。 | 沿用已有请求。 | 横幅「每邀请一位好友！」不改。邀请说明「每邀请一位好友加入 Qlutch，可得 1,000 金币」保持原句，Qlutch 保留。 | 沿用已有表现。 |
| P20 | 进入学习材料 | 打开某个已有知识包详情，点「学习材料」。前置：该知识包存在且能打开。 | 会。沿用详情和学习材料已有请求。 | 进入学习材料。有内容或空状态的界面字按下面各条显示中文。 | 知识包不存在或打开失败时，沿用详情已有失败表现。 |
| P21 | 有内容首页分享卡 | 学习材料有内容首页。前置：该包已有内容，分享卡出现。 | 不因文案另发请求。 | 分享卡显示「分享知识包，赚金币」和「每次保存 +250 金币」，不再显示 Share deck → earn coins、+250 coins per save。这两句是稿面中文。点分享卡仍打开已有知识包分享。 | 分享失败沿用已有表现。 |
| P22 | 快捷入口 | 学习材料有内容首页或空状态。 | 不因文案另发请求。 | 有内容首页：Add import →「添加导入」，Add notes →「添加笔记」，Add a lesson →「添加课程」，Add a subdeck →「添加子卡组」。空状态：Add import →「添加导入」，Add PDF →「添加 PDF」，Add notes →「添加笔记」，Add a lesson →「添加课程」。PDF 保留。这些都是「稿上没有，建议」。点击去向不变。 | 沿用各入口已有失败表现。 |
| P23 | 学习材料分区 | 有内容首页的各个分区。 | 不因文案另发请求。 | Subdecks (n) →「子卡组 (n)」，Starred cards (n) →「收藏题卡 (n)」，Study starred cards →「学习收藏题卡」，Cards (n) →「题卡 (n)」，View all →「查看全部」，Notes (n) →「笔记 (n)」，Imports (n) →「导入 (n)」，Lessons (n) →「课程 (n)」。都是「稿上没有，建议」。子卡组名、笔记内容、课程名是用户数据，不翻译。 | 列表失败沿用已有表现。 |
| P24 | 导入分区的文件名 | 学习材料 Imports 分区的导入卡片。 | 沿用已有请求。 | 有文件名时显示文件名，文件名不翻译。 | 文件名为空时可能显示 content_type，例如 application/pdf。这是数据回退，不改成某一句固定中文。 |
| P25 | 题卡列表 | 学习材料点 Cards 的 View all，或进入题卡列表。 | 沿用已有题卡请求。 | 标题 Cards →「题卡」，搜索占位 Search cards... →「搜索题卡…」，Cards (n) →「题卡 (n)」。都是「稿上没有，建议」。题卡正文和答案是用户数据，不翻译。判断题答案若是 True / False，按选项正文不翻译。 | 沿用已有失败表现。 |
| P26 | 笔记页 | 学习材料打开一条笔记。 | 沿用已有笔记请求。 | 底部 Study →「开始学习」，Generate notes →「生成笔记」。都是「稿上没有，建议」。笔记正文不翻译，包括其中的 Key points。 | 润色失败仍是「AI润色失败，请重试」。生成笔记失败仍是「生成笔记失败，请重试」。加载失败仍是「加载失败」。 |
| P27 | 编辑题卡 | 题卡更多菜单点「编辑」。 | 沿用已有读取和保存。 | Edit card →「编辑题卡」，Card text →「文本题」，Multiple choice →「选择题」，Front →「正面」，Back →「背面」，Does apply (n) →「适用 (n)」，Doesn't apply (n) →「不适用 (n)」，n options →「n 个选项」，Add option →「添加选项」。都是「稿上没有，建议」。题干和选项正文不翻译。判断题编辑里的 True / False 是选项正文，不翻译。 | 保存失败沿用已有表现，不假装已保存。 |
| P28 | 移动题卡和删除题卡 | 题卡更多菜单点「移动」或「删除」。 | 沿用已有请求。 | Move cards →「移动题卡」，Delete cards →「删除题卡」，n selected →「已选 n」，Select all →「全选」，Move →「移动」，Delete →「删除」。移动目标页：Select deck →「选择卡组」，Search my decks →「搜索我的卡组」，Moving n card →「正在移动 n 张」，My decks →「我的卡组」。都是「稿上没有，建议」。卡组名不翻译。 | 移动或删除失败沿用已有表现。 |
| P29 | 选择卡组和子卡组 | 添加子卡组、选择父卡组、导入里的选择卡组。 | 沿用已有请求。 | Select deck →「选择卡组」，Search my decks →「搜索我的卡组」，My decks →「我的卡组」，Add subdeck →「添加子卡组」，In: →「位于：」，Deck name →「卡组名称」，E.g. Enzymes →「例如：酶」，Add another →「再添加一个」，Colour →「颜色」，Add deck →「添加卡组」。都是「稿上没有，建议」。「例如：酶」是占位示例，不是用户数据。用户输入或已有的卡组名不翻译。 | 创建失败沿用已有表现。 |
| P30 | 编辑卡组名称 | 子卡组更多菜单点「编辑」。 | 沿用已有保存。 | 标题已是「编辑」，按钮已是「保存」，不改。iOS 输入框占位 Deck name 改为「卡组名称」，「稿上没有，建议」。Android 这个输入框没有占位文字，不新增。已填入的卡组名不翻译。 | 保存失败沿用已有表现。 |
| P31 | 学习材料导入 | 学习材料的 Add import、Add PDF、Add notes，或导入卡片。 | 沿用已有导入请求。 | Save cards into →「保存题卡到」，New deck →「新建卡组」，Target number of cards →「目标题卡数」，Enter number →「输入数字」，Add instructions to AI →「给 AI 添加说明」，Preserve exact wording →「保留原文」，Save →「保存」，Import from notes →「从笔记导入」，Paste your notes... →「在这里粘贴笔记…」，Continue →「继续」，Importing n source →「正在导入 n 个来源」，Camera →「拍照」，Photos →「相册」，Image from files →「从文件选择」，Import →「导入」，Magic Import →「魔法导入」，Photograph your notes →「拍摄你的笔记」，Paste notes →「粘贴笔记」。PDF 仍显示 PDF。AI 保留。都是「稿上没有，建议」。Add any special instructions e.g. topics to focus on →「可填写希望关注的主题等补充说明」，「稿上没有，建议」，目前只在 iOS 出现；Android 这个输入框没有占位文字，不新增。 | 生成失败仍是已有「生成失败」。 |
| P32 | 导入结果弹框 | 学习材料导入提交后出现的结果弹框。这个弹框只由学习材料导入启动。 | 沿用已有任务轮询。 | 成功时 n cards created — import complete →「已生成 n 张题卡，导入完成」，Start quiz →「开始学习」。都是「稿上没有，建议」。弹框上的知识包名不翻译。思考过程已是中文，例如「正在整理知识点…」。 | 失败时已是「文件名，生成题卡失败」或「上一次导入的材料，生成题卡失败」，不改。 |
| P33 | Study deck | 学习材料卡片列表。 | 不发请求。 | origin/main 学习材料代码没有 Study deck，界面不出现这句。若以后出现，变更条写明改为「开始学习」。本次不新增这个按钮。 | 无。 |
| P34 | 已是中文的学习材料菜单 | 卡片更多菜单、笔记更多菜单、子卡组更多菜单。 | 不发请求。 | 卡片更多仍是「收藏 / 取消收藏、编辑、分享、移动、删除」。子卡组更多仍是「编辑、分享、移动、复制、归档」。不改。 | 无。 |

</frozen-after-approval>

## 现有服务端核对

- 商城任务标题由 `GET /v1/economy/shop` 下发。默认标题在 `services/api/internal/knowledge/shop.go` 的 `defaultShopQuests`。三张英文标题写在这里。配置覆盖只改 `QuestRewards`，不改标题。
- `services/api/internal/knowledge/shop_quest_progress_test.go` 断言这三张标题是英文。改标题后要同步这个测试。
- 按钮 Start a quiz、Study today 不由服务端下发。
- 学习材料界面英文都在客户端。服务端思考过程是中文。
- 本切片不新增接口，不改字段。

## 本切片拟改的服务端文案

- 把 `defaultShopQuests` 里 `share_deck`、`quiz_10`、`study_today` 的 Title 分别改为「向 3 人分享卡组」「回答 10 道题」「连续学习 10 天」。奖励、目标、动作和进度不变。
- 这样两端客户端继续原样显示服务端标题，不必在客户端再映射一遍。标题改动要等服务端部署后才在已装客户端上生效；本轮不部署。

## 漏检的英文

对照 origin/main，检查了商城页面、商城规则、商城打开的邀请、查找好友、知识包分享和学习方式弹框，以及学习材料的首页、列表、编辑、移动、删除、子卡组、导入和导入结果。

- 没有发现变更条对照表以外、仍会显示给用户的界面英文。
- 下面这些保持不翻译，与变更条一致：Qlutch、PDF、AI、卡组名、文件名、题卡正文、选项正文、判断题 True / False、笔记正文里的 Key points、文件名为空时的 content_type。
- 平台差异，不是漏项：说明占位 Add any special instructions e.g. topics to focus on 只在 iOS；编辑卡组的占位 Deck name 只在 iOS。Android 这两处没有占位文字。

## Code Map

只定位，本轮不改这些文件。

- Android 首页金币：`apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt` 第 678 行，把金币点击从「功能待开发」改为由壳层打开商城。首页连胜芯片第 679 行不改。
- iOS 首页金币：`apps/ios/Qlutch/Home/HomeV1Screen.swift` 第 422 行，同样只改首页金币传入的点击。
- 不改：Android `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt` 的 `ResourceChip`，iOS `apps/ios/Qlutch/UI/PublicLibrary.swift` 的 `ResourceChip`。
- 不改：Android `apps/android/app/src/main/java/cn/com/qlutch/app/shell/LiveHomePage.kt` 第 218 行，iOS `apps/ios/Qlutch/Shell/LiveHomePage.swift` 第 117 行。
- Android 日历冰晶：`apps/android/app/src/main/java/cn/com/qlutch/app/ui/StreakCalendarSheet.kt` 第 97 行冰晶芯片。给冰晶加点击回调。第 99 行扳手不加进入商城。第 102 行关闭不改。冰晶和扳手共用的 `InventoryChip` 若要接收点击，只让冰晶传入，扳手保持没有点击。
- iOS 日历冰晶：`apps/ios/Qlutch/UI/StreakCalendarSheet.swift` 第 35 行冰晶。第 36 行扳手不改。第 38 行关闭不改。
- Android 壳层：`apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt`。首页和日历都在这里。商城现在只在 `MeHomePage` 内部。新入口需要在壳层打开同一套 `ShopFlow`，并记住来源是首页还是日历。从日历进入时不要把 `streakCalendarOpen` 清掉，这样返回后日历还在。商城要画在日历之上，日历现在是 zIndex 10。Android 登录失效继续用这里已有的 `onAuthExpired`。
- iOS 壳层：`apps/ios/Qlutch/ContentView.swift`。同样在壳层打开同一套 `ShopFlow`，记住来源，日历保持打开。iOS 新入口不接登录失效回调，保持空处理。
- 现有商城挂载：Android `apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt` 第 384 行，iOS `apps/ios/Qlutch/Shell/MeHomePage.swift` 第 190 行。从「我的」进入和返回不改落点。商城进入设置后的返回仍回商城。
- 商城本体：Android `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShopPage.kt`，iOS `apps/ios/Qlutch/Shell/ShopPage.swift`。复用，不改商品、价格和任务去向。
- 商城按钮：Android `apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShopRemote.kt` 第 233、234 行，iOS `apps/ios/Qlutch/Shell/ShopRemote.swift` 第 273、274 行。
- 商城任务标题：`services/api/internal/knowledge/shop.go` 第 94 到 96 行。测试 `services/api/internal/knowledge/shop_quest_progress_test.go`。
- 学习材料分享卡：Android `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt` 第 166、167 行，iOS `apps/ios/Qlutch/Home/MaterialsBridgeUI.swift` 第 106、107 行。
- 学习材料页面：Android `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt`，iOS `apps/ios/Qlutch/Home/MaterialsLibrary.swift`。
- 学习材料导入和导入结果：Android `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt`，iOS `apps/ios/Qlutch/Home/MaterialsImportFlow.swift`。iOS 第 326 行用标题是否等于 "Magic Import" 决定字号。改成「魔法导入」时，这个判断要跟着改，否则字号会变。
- 不改旧的未挂载 `MaterialsList`：Android `PackPage.kt`、iOS `PackPage.swift` 里的旧材料列表没有被调用。

## Tasks & Acceptance

**Execution:**

- [ ] 核对通过后，先单独提交本计划。本轮不做。
- [ ] 计划单独提交之后，再改 Android 与 iOS 入口、返回，以及商城和学习材料文案。本轮不做。
- [ ] 不改鸿蒙，不动主仓未提交的图标、BMAD 规则和 Gizmo 调研。

**Acceptance Criteria:**

- WHEN 已登录用户点首页顶部金币，the system shall 打开商城，不出现「功能待开发」。
- WHEN 用户在连胜打卡日历点左上角冰晶，the system shall 打开商城。
- WHEN 用户点日历扳手或右上角关闭，the system shall 不进入商城；关闭仍关闭日历。
- WHEN 用户从首页金币进入的商城返回，the system shall 回到首页。
- WHEN 用户从日历冰晶进入的商城返回，the system shall 回到仍打开的连胜打卡日历。
- WHEN 用户从「我的 → 数据 → 商店」进入的商城返回，the system shall 回到「我的」并保持「数据」页签。
- WHEN 用户点 Live 顶部金币，the system shall 仍提示「功能待开发」。
- WHEN 商城显示三张任务标题和 Start a quiz、Study today 这两个按钮，the system shall 显示变更条中的中文。
- WHEN 学习材料显示对照表中的界面英文，the system shall 在 Android 与 iOS 显示对应中文，并保留 Qlutch、PDF、AI 和用户数据。

## Design Notes

- 新入口复用现有 `ShopFlow`，不另做一套商城。
- 从日历进入商城时保留日历打开状态，返回才能回到日历，而不是日历下面的首页。
- 任务标题改服务端默认值，因为客户端原样显示下发标题。
- 建议译法在实施和交付说明里仍标明「稿上没有，建议」。

## Verification

本轮只交计划，不编译、不改代码、不跑界面自测。后续实施时做编译、单元测试和 BMAD 构建本身要求的代码检查，包括同步商城任务标题测试。界面由辉手动测试。

## Open Questions

无。返回落点、Live 不连带、登录失效沿用现有表现，变更条已经写明。

## Plan Change Log

本轮是第一版计划草稿。没有上一版。本轮不提交，不改代码。

## Review

- 结论：通过。分支 tip 62695e42c94e8842b625fa7efaae7854846b81f6。
- 必改：无。
- 建议：无。
