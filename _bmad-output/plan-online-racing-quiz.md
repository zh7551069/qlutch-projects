---
title: '在线竞速答题'
type: feature
ticket: ''
created: '2026-12-31'
status: draft
baseline_revision: '018f9aed91ef373c0f5b5a37aec893df2e3674a1'
route: full
route_source: pinned
risk: high
review: product
review_source: 产品经理PRD
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/正式PRD · 在线竞速答题（v0.1.1 · 2026-12-31）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/口径确认 · 在线竞速答题开放问题收口（2026-12-31 21:49）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/设计确认 · 在线竞速答题（2026-12-31 18:55）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/实施要求 · 在线竞速答题公共组件复用（2026-12-31 19:42）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/在线竞速答题-20261231/index.html'
---

# 计划 · 在线竞速答题（草稿 · 2026-12-31）

- 路线：BMAD 完整路线（route: full）。本切片改入口、大厅、局内竞速与结束页，属于改功能与前置条件，不走一次性路线。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改业务代码，不合 main，不部署，不打包，不推送。本稿放在仓库外的开发目录，不写入 `_bmad-output`。
- 代码基线：origin/main `018f9aed91ef373c0f5b5a37aec893df2e3674a1`（`学习材料页加载失败修复：裸 token 请求接入登录会话（双端）`）。主仓 checkout 有设计师未提交的图标改动与 `figma-files/刷题卡/Gizmo-激励规则调研.md`，本切片不碰。看代码只用 `git show origin/main:...` 与 `git grep`。
- 平台：只做 Android 与 iOS。不改鸿蒙。
- 设计确认：辉 2026-12-31 18:55 Asia/Shanghai 在产品经理会话原文「确认设计稿」。确认对象为 Figma 页 2022:174（fileKey `7r5a92UbzRTdFTuDaiM105`）当时画布，含 titles-1845 之后状态；帧 S01–S17、D01–D05。设计确认文件 md5 `0ed4c253315ee019e1ff2b612e5dbfd0`。Bridge 已导出：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/在线竞速答题-20261231/`。
- 口径：正式 PRD v0.1.1 md5 `b3b77e8fdd3a02c9cae5e0fd3903fd5e`；开放问题收口由辉 2026-12-31 21:49 确认（口径确认 md5 `e28b16562a518800e9f8cbb23344c4ce`）。实施要求 md5 `546e15f83afed965ffb35db2301738f9`。
- 派工：辉 2026-12-31 21:51「交给全栈」；产品经理 ask-uxyrcd 要求本步只交计划、不改代码。
- 对稿样式源：Bridge HTML（index.html + styles.css）为准，不以截图估样式。界面中文文案以 Bridge 为准（例如「游戏代码」「加入 Qlutch Live」「开始第 2 轮」）；PRD 里保留的 Gizmo 英文截图原文只作行为对照。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。frontmatter 的 review 留空。
- 风险：high。新建多人实时房间、倒计时同步、题间下注/道具、结束进度与结果回看；并要改三个顶部 Live 入口的点击结果，同时保证底部 tab Live 首页不被本功能改掉。

## 口径（摘录，以 PRD v0.1.1 与收口为准）

- 入口：仅首页、知识包、聊天页**顶部** Live 摇杆按钮。进入前检查有没有知识包；没有则 TopToast「请先去创建知识包」，不进房间。
- 不做：不改底部 tab 的 Live 首页；不把底部 tab Live 当作本功能入口；开赛后不允许再加入；不新做分享面板、不新做 toast、不新做知识包选择半弹框。
- 大厅：房主见题目名与 Edit、游戏码与二维码、邀请好友、玩家列表、Add player、等待时练习、开始按钮；至少一名其他人在线后房主才能开始。
- 局内：同题同步答；30 秒倒计时；超时算错；先答等待；题间先单题排行榜，再按规则出道具或下注；最后一题后先 Team Deck Progress，再 Results。
- 道具：默认在第 2、4、6… 题揭晓后的排行榜之后；若该间隔正好是最后一题答题前，改出下注。下注只在最后一题答题前。Skip interruptions 打开则整局无下注无道具。
- 经验：错/超时 0；对且 ≤5s 为 40；>5s 且 ≤10s 为 30；>10s 且 ≤30s 为 20。下注默认 50，步长 10，范围 10–100；押错不把本次或总经验扣成负数。
- 离开：中途离开用全局顶部提示公共组件；仍≥2 人在线则继续；只剩 1 人则本局作废不落库。
- 进度环：Team Deck Progress 使用已有立体进度环公共组件 `FacetedProgressRing`，不用 Figma/Bridge 进度环截图或分层图；组件内部样式以组件自身为准。

## 设计确认状态

- 已确认。辉 2026-12-31 18:55 确认设计稿。
- 开放问题收口已确认（2026-12-31 21:49）。本计划按收口后的 v0.1.1 写路径。

## 已知差异（写入计划，不自行改设计）

### S16 进度环描边

- Bridge 的 S16（知识包进度）可见浅色分面描边；已确认 Figma 画布上没有这层描边。
- **实现仍用 `FacetedProgressRing`**。不贴 Bridge/Figma 进度环截图，不临摹分层图。环的分面、描边、百分比字色等内部样式跟组件现有实现，不因 Bridge 多一笔描边去改公共组件默认样式，也不另做第二套环。

### S17 底部裁切 · 已定：按 Bridge 完整显示

- 已确认 Figma 导出里，S17（结果）最后一张题卡和「开始第 2 轮」大约从 y=1520 起被裁掉，只露出按钮顶弧。
- Bridge 里同帧完整：`s17` 帧高 1606，`top-[1508px]` 处有完整宽 355 的「开始第 2 轮」按钮，题卡与按钮都完整。
- **已定口径**：辉 2026-12-31 22:06 Asia/Shanghai 选择「S17 底部按 Bridge，完整显示题卡和开始第 2 轮」。S17 底部按 Bridge 完整显示最后一张题卡和「开始第 2 轮」，不按已确认 Figma 导出里被裁掉的底部。依据：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/口径确认 · 在线竞速答题 S17 底部按 Bridge（2026-12-31 22:06）.md`（md5 `49ef5bce7f1cd138cceb1089884ac2cc`）。

## 现状核对（origin/main `018f9aed`）

### 入口现状

- 首页顶部 `ResourceChip(Live)`：Android `HomeV1Screen.kt` TopBand、iOS `HomeV1Screen.swift`，点击目前是 `ShellCopy.pendingDev` 胶囊提示，未进竞速。
- 知识包页顶部 `LiveChip`：`PackHomePage` Header，当前 `onLive` 会切到底部 tab 的 Live 首页（Android `MainActivity` `selected = 1` / iOS 同类）。这与本切片「顶部 Live 进竞速、底部 tab Live 首页不改也不当入口」不一致，本切片要把**知识包顶部** Live 改接到竞速入口，并带知识包前置检查；底部 tab Live 首页保持现状。
- 聊天页顶部：origin/main 的 AI 聊天页头未见 Live 摇杆芯片。本切片需在聊天页顶部补上与首页同类的 Live 资源芯片，并接到同一套竞速入口与知识包检查。
- 底部 tab Live 首页：`LiveHomePage` 现状保留，不在本切片改版，也不作为竞速入口。
- 好友页顶部 Live、学习模式半弹里的 Live 行：PRD 未列入本功能入口，本切片不改它们的现有跳转（仍可去底部 Live 首页或现有 pending），避免扩大范围。

### 后端现状

- origin/main 的 `services` 下未见现成「在线竞速房间 / game code / 同步答题」接口。本切片需新增房间、加入、开局、作答、题间态、结束与经验结算等能力（HTTP + 实时通道）。具体协议在实现前按 PRD 收口落到 Code Map 对应模块；若架构另出薄 C，以薄 C 为准。

### 主仓脏文件（不碰）

- 设计师未提交的 Android/iOS 图标资源改动。
- `figma-files/刷题卡/Gizmo-激励规则调研.md` 保持 md5 `15ce313eeef887926fb0094e0eb34d2e`。

## 公共组件复用清单

| 页面元素 | 复用结论 | 现有组件 / 位置 | 说明 |
| --- | --- | --- | --- |
| Team Deck Progress 进度环 | 复用 | Android `ui/FacetedProgressRing.kt`；iOS `UI/FacetedProgressRing.swift` | 禁止用稿面进度环截图/分层图；内部样式跟组件 |
| 无知识包 / 游戏码错误 / 房间已满 / 已开赛等提示 | 复用 | `TopToast` / `TopToastCenter` | 不新做 toast；文案见路径 |
| 邀请好友、Add player、局内右上分享 | 复用 | `ShareFlowCenter.openInvite()` + `InviteFriendsSheet`（`shell/ShareFlows`） | 不新做分享面板 |
| 等待时「练习」选知识包 | 复用 | `PackPickSheet`（`shell/LearnFlowSheet`） | 选完进现有分步课程；结束后回大厅 |
| 顶部 Live 摇杆图标 | 复用 | `ResourceChipKind.Live` / `LiveChip` + `PublicRaster.Joystick` | 改点击与前置检查，不改芯片默认视觉体系 |
| 圆形关闭 / 页头圆钮 | 复用 | `CircleIconButton` + `CircleIconMark` / 页头返回更多既有口径 | 不改公共默认样式去迁就竞速 |
| 半弹层容器 | 复用 | `PublicSheet` 等既有半弹 | Edit quiz、加入码、来源选择等优先套半弹 |
| 题干与选项卡 | 优先复用，局内态可扩展 | `PublicQuestionCard` / `PublicQuestionCardBody` | 竞速揭晓色、头像角标、30s 态若 API 不够，在公共题卡上扩展且保持旧调用不变；不新做第二套题卡外观 |
| 列表行 / 排行名次行 | 能复用则复用 | `PublicCards` 列表行、既有头像圆等 | 单题榜与 Results 名次行优先拼现有行组件 |
| 搜索胶囊 | 复用 | `SearchCapsule` | Edit 选 Deck 搜索我的知识包 |
| 二维码展示 | 复用既有能力 | `ShareFlows` 内 `QrCard` / 既有 QR 编码 | 大厅游戏码二维码不要另引一套库 |
| 知识包进度文案区 | 页面拼装 | — | 环用 FacetedProgressRing；「还差 N 题…」按收口计算 |
| 中途离开顶部提示 | **新建全局公共组件** | 拟：`ui` / `UI` 下 Live 离开横幅（名称实现时定） | PRD 要求做成全局公共组件；落地时更新本地公共组件索引 |
| 30 秒答题顶栏进度条（头像打点） | 新建局内组件（模块内） | — | 稿面特有；放竞速模块，不塞进 FacetedProgressRing |
| 下注金额步进、道具双卡 | 新建局内组件（模块内） | — | 无现成公共组件；不要做成第二套 toast/sheet 体系 |
| 表情条、局内消息层 | 新建局内 UI；消息可接现有聊天基础设施 | — | 可见状态按 Bridge；不新做全局分享/toast |
| 背景音乐开关 | 新建 Live 会话级音频控制 | — | 只关背景音乐，不关音效；离开 Live 后再进恢复 |

原则：能复用尽量复用；进度环与分享、toast、知识包选择半弹框为硬性复用。新建仅限 PRD 点名的离开横幅，以及稿面特有的局内控件。

## 改法边界

- 做：三个顶部 Live 入口（首页、知识包、聊天）接到在线竞速；大厅 / Edit / 加入 / 局内 / 题间 / 结束全流程；离开横幅公共组件；等待与答题两段循环 BGM 与开关；Android + iOS。
- 不做：鸿蒙；改版底部 tab Live 首页；新分享面板；新 toast；新知识包选择半弹；把底部 tab Live 当入口；本步不改代码、不合 main、不部署、不打包；不安排界面自测与测试专家。
- 文案与布局对 Bridge；行为与数值对 PRD v0.1.1 收口。
- 深色：Bridge 竞速帧以浅色为主。深色主题沿用现有 Qlutch 深色 token 做可读映射，不另造一套竞速深色稿；若产品要锁深色竞速帧，另补确认。

## 用户路径

路径表字段：从哪里进入、前置、是否发请求、成功看到什么、失败看到什么。Android 与 iOS 同一套路径；验收时双端都要满足。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功 | 失败 / 边界 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 首页顶部 Live，无知识包 | 已登录首页，点页头右侧 Live 摇杆芯片 | 已登录；当前用户知识包数为 0 | 可读本地/已有目录缓存判断；不创建房间 | 不进入竞速；TopToast「请先去创建知识包」；仍停在首页 | 目录尚未就绪时，不以「假有包」放行；判断失败时宁可提示先去创建/稍后重试，不建空房 |
| P02 | 首页顶部 Live，有知识包 | 同上 | 已登录；至少 1 个知识包 | 是：创建/进入 Live 房间（房主大厅） | 进入房主大厅（Bridge S01 同类）：题目名、Edit、游戏码与二维码、邀请好友、1 名玩家、灰色「添加对手开始」等 | 建房失败：TopToast 说明失败，留在首页，不进半残大厅 |
| P03 | 知识包页顶部 Live，无知识包 | 底部知识包 Tab，点页头 LiveChip | 已登录；我的知识包为空 | 同 P01，不建房 | TopToast「请先去创建知识包」；仍停在知识包页；**不**切到底部 Live Tab | 同 P01 |
| P04 | 知识包页顶部 Live，有知识包 | 同上 | 至少 1 个知识包 | 是：建房/进大厅 | 进入竞速大厅；底部 tab Live 首页内容不被改写 | 建房失败：Toast，留在知识包页 |
| P05 | 聊天页顶部 Live，无知识包 | AI 聊天页头点 Live（本切片补芯片） | 已登录；无知识包 | 不建房 | TopToast「请先去创建知识包」；仍停在聊天 | 同 P01 |
| P06 | 聊天页顶部 Live，有知识包 | 同上 | 至少 1 个知识包 | 是：建房/进大厅 | 进入竞速大厅 | 建房失败：Toast，留在聊天 |
| P07 | 底部 tab Live 首页 | 点底部 Live Tab | 无本功能新前置 | 沿用现有 Live 首页请求 | **现状不变**；不是本功能入口，不进本切片大厅/局内 | 现有失败表现不变 |
| P08 | 房主大厅仅自己 | P02/P04/P06 成功后 | 房间内只有房主在线 | 大厅态订阅/轮询 | 1 名玩家；主按钮灰色不可开局；可见邀请与 Add player | 网络断开：按断线规则（见 P37） |
| P09 | 邀请好友 / 添加玩家 | 大厅点「邀请好友」或「添加玩家」 | 在大厅 | 分享组件既有邀请请求；可附带本局游戏码/链接 | 打开既有 `InviteFriendsSheet`，不出现新分享面板 | 分享失败沿用分享组件既有 Toast |
| P10 | 已添加仍无人在线 | 邀请后好友未进房 | 房主大厅；有已 ping 未上线的人 | 房间成员态更新 | 仍 1 名玩家；显示被 ping 说明；出现「等待好友时练习」；主按钮仍灰 | 不能开始 |
| P11 | 等待时练习 | 点练习入口 | P10 状态 | 打开 `PackPickSheet`；选包后进分步课程既有请求 | 选包 → 分步课程；练完回到**同一** Live 大厅 | 选包取消：关半弹留在大厅；课程失败沿用课程既有失败 |
| P12 | 有人在线，房主开始 | 至少 1 名其他人在线 | 当前用户是房主 | 是：Start game | 玩家数更新；邀请上可有绿点；主按钮「开始」可点；开局进第 1 题 | 开局失败：Toast，留在大厅 |
| P13 | 非房主等待开局 | 好友加入成功后 | 不是房主；未开赛 | 房间态订阅 | 大厅可见码与玩家；底部「正在等待房主…」；不能点开始 | 房主迟迟不开：继续等；可离开 |
| P14 | Edit quiz | 房主点 Edit | 房主；未开赛或规则允许编辑的大厅态 | 打开编辑层；Save 时写回房间配置 | 见题目、题数默认 10、跳过打断、输入游戏码入口、保存；关闭可关 | 保存失败：Toast，不静默丢改动 |
| P15 | 题目来源 Deck / 任意主题 / 输入游戏码 | Edit 内再点题目 Edit；或 Enter a code | 在 Edit 流程 | Deck：拉我的知识包列表；任意主题：按主题生成题；输入码：走加入 | Deck 列表可搜；任意主题未输入时主按钮灰；输入码可 Join | 列表失败/生成失败/加入失败：Toast，不离开可恢复的编辑态 |
| P16 | 题数与跳过打断 | Edit 内加减题数、开关 | 题数 5–20 步长 1；默认 10 | Save 时一并提交 | 开关说明与 Bridge 一致；打开后整局无下注无道具 | 超出范围不能再加/减 |
| P17 | 加入页输码成功 | 从分享链、二维码、或 Edit/独立加入页进「加入 Qlutch Live」 | 未开赛；码有效；房间可加入 | 是：join | 进等待房主大厅（非房主态） | 见 P18–P20 |
| P18 | 游戏码不正确 | 加入页点继续 | 码无效 | 是：join 返回错误 | — | TopToast「游戏码不正确」；不进房 |
| P19 | 房间已满 | 加入页点继续 | 服务端判定不可再加入 | 是 | — | TopToast「房间已满」；不进房 |
| P20 | 开赛后加入 | 开赛后用码/链加入 | 房间已开始 | 是 | — | 不能进本局；TopToast「竞速答题已开始，下次再来」 |
| P21 | 二维码 / 复制链接 / 邀请链接加入 | 扫码或打开链接 | 同加入规则 | 打开链接才算加入；复制链接本身只是发出 | 未开赛 → 等待大厅；已开赛 → P20 | 同 P18–P20 |
| P22 | 第 n 题作答 | 开局或题间进入 | 本局进行中；题干与选项已下发 | 是：提交作答与用时 | 顶栏 30s 倒计时；作答后头像打在时间点；累计 XP 展示 | 提交失败：可重试或超时按错；不丢房间 |
| P23 | 30 秒超时未答 | 倒计时结束仍未提交 | 在本题 | 系统记错 | 本题 0 XP，进入揭晓 | — |
| P24 | 先答完等待 | 已提交且仍有人未答且未到 30s | 已提交 | 否（本地锁定） | 不能改答案；等其他人或超时 | — |
| P25 | 本题揭晓 | 全员答完或超时 | — | 可能拉揭晓态 | 对：Correct、用时、分档 XP；错：Incorrect、+0、标出正确项；可见双方选项与头像 | 各自点「下一步」继续，不等别人、不靠倒计时自动跳过 |
| P26 | 单题排行榜 | 非最后一题揭晓后 | — | 可能拉榜 | Leaderboard + 本题序号；名次/头像/名称/本局 XP；点下一步 | 并列：本局累计用时短者在前；再用时相同则先加入房间者在前 |
| P27 | 道具 | 第 2、4、6… 题揭晓且排行榜之后；非最后一题前 | Skip interruptions 关 | 选道具请求；超时默认 50/50 | 倒计时文案；50/50 与 Moving Target；两人打唯一对手；多人打榜一（自己是第一则打第二） | 未选且倒计时结束：默认 50/50 进下一题 |
| P28 | 下注 | 最后一题答题前 | Skip interruptions 关 | 下注请求；未选则不结算 | 默认 50；±10；范围 10–100；选 Correct/Incorrect | 未选且倒计时结束：不加减下注 XP，正常进最后一题；押错不扣成负 |
| P29 | Skip interruptions 开 | 整局 | Edit 已打开并保存 | — | 整局不出现下注和道具；单题榜仍按规则出现 | — |
| P30 | XP 分档 | 每题揭晓 | 已作答或超时 | 结算随揭晓 | ≤5s 对 40；>5s≤10s 对 30；>10s≤30s 对 20；错/超时 0 | — |
| P31 | Team Deck Progress（S16） | 最后一题结束后 | 正常结束（非作废） | 是：汇总进度 | 标题知识包进度；**FacetedProgressRing** 显示百分比；还差 N 题文案（任意主题无知识包时不显示还差题）；玩家头像；Continue | 百分比与剩余题数按收口计算。环样式跟组件，见 S16 差异 |
| P32 | Results 与答案回看（S17） | P31 点继续 | — | 可能拉答案明细 | 名次与本局 XP；「你的答案」可切全部/正确/错误；错题显示你的答案与正确答案；按 Bridge 完整显示最后一张题卡和「开始第 2 轮」 | S17 底部已定为按 Bridge 完整显示，不按 Figma 导出里被裁掉的底部（辉 2026-12-31 22:06） |
| P33 | 开始第 2 轮 | Results 点「开始第 2 轮」 | 仍在结果页的任一参赛者可点（不限房主） | 是：新开一局，同房间人马 | 直接再开；随机抽题；本次竞速 XP 从 0 计；已计入总经验保留 | 开局失败：Toast，留在 Results |
| P34 | 关闭 / 结果页关掉 | 右上关闭或结果关闭 | — | 可能离开会话 | 回到该 Live 大厅（竞速大厅），不改底部 tab Live 首页 | — |
| P35 | 有人离开，仍≥2 人在线 | 中途退出/断线导致离开 | 仍≥2 人在线 | 是：广播离开 | 全局顶部离开提示公共组件：「{名字} 离开了游戏」；比赛继续 | 用户可关掉该提示 |
| P36 | 只剩一人，本局作废 | 离开后仅 1 人 | — | 是：作废；不落库；不计入总经验 | 提示「只剩你一人，本次竞速已结束」；回该 Live 大厅 | — |
| P37 | 断线重连 | 比赛未结束且未作废时断线 | 断线期间不算在线 | 是：重连回房 | 重连回原房间继续 | 若断线已导致只剩一人并作废，之后重连不能恢复该局 |
| P38 | 音乐开关 | 大厅或局内点音乐按钮 | 在 Live 会话中 | 否（本地） | 关闭则停背景音乐；等待与答题两段各循环对应曲；不关音效；离开 Live 再进恢复播放 | 无音频资源时不能崩溃，可静默 |
| P39 | 表情 | 右下表情 | 在大厅或局内 | 是：发送反应 | 展开反应与短句；按钮变关闭 | 发送失败：不打断答题 |
| P40 | 消息 | 左下消息 | 在大厅或局内 | 是：拉/发消息 | 聊天层：对端信息、加入记录、输入框、图片与语音入口按 Bridge 可见态 | 失败沿用消息通道既有提示 |
| P41 | 加入页左上返回 | 在加入页点左上返回 | 当前在加入页 | 口径未规定加入页返回是否发请求，不另增请求行为 | 回到进入加入页之前的页面 | 口径未另定返回失败的表现，不另增失败行为 |
| P42 | 道具在下一题的生效 | 从道具页进入下一题 | Skip interruptions 关；已选 50/50 或移动目标，或道具倒计时结束默认选中 50/50 | 口径未规定道具在下一题生效时是否另发请求，不另增请求行为 | 50/50 在下一题给使用者置灰两个错误选项，这两个选项不可选；错误选项不足两个时，置灰全部错误选项。移动目标在下一题持续交换目标玩家的选项位置，直到该玩家作答或 30 秒结束 | 口径未另定道具生效失败的表现，不另增失败行为 |
| P43 | 结束时本次竞速经验计入总经验 | 一局正常结束；或本局作废；或在结果页再开一局 | 已进入本局 | 口径只规定计入时点和作废局不落库、不计入总经验，未规定单独的请求；不另增请求行为 | 一局正常结束后，把本次竞速经验计入总经验。作废局不落库，也不计入总经验。再开一局时，清零的是新一局的本次竞速经验，已经计入的总经验保留 | 口径未另定计入总经验失败的表现，不另增失败行为。作废局不落库，也不计入总经验 |

## Code Map

### 入口与壳

- `apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt` — 首页 TopBand Live 芯片：去掉 `pendingDev`，改为知识包检查 + 打开竞速。
- `apps/ios/Qlutch/Home/HomeV1Screen.swift` — 同上。
- `apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt` — 页头 `LiveChip`：改为竞速入口，不再切到底部 Live Tab。
- `apps/ios/Qlutch/Shell/PackHomePage.swift` — 同上。
- `apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt` / `apps/ios/Qlutch/ContentView.swift` — 接线：顶部 Live → 竞速宿主；底部 tab Live 仍进 `LiveHomePage`。
- `apps/android/.../chat/AiChatActivity.kt` / `apps/ios/Qlutch/Chat/AiChatView.swift` — 页头补 Live 芯片并接线。
- `apps/android/.../shell/LiveHomePage.kt` / iOS 对应 — **不改版**（P07）。

### 复用公共组件（只调用；不改默认样式，除非为竞速扩展题卡 API）

- `apps/android/.../ui/FacetedProgressRing.kt`、`FacetedProgressRingMath.kt`；`apps/ios/Qlutch/UI/FacetedProgressRing.swift`
- `apps/android/.../ui/TopToast.kt`；iOS TopToast
- `apps/android/.../shell/ShareFlows.kt`（`InviteFriendsSheet` / `ShareFlowCenter.openInvite`）；`apps/ios/Qlutch/Shell/ShareFlows.swift`
- `apps/android/.../shell/LearnFlowSheet.kt`（`PackPickSheet`）；iOS `LearnFlowSheet.swift`
- `apps/android/.../ui/PublicLibrary.kt`（`ResourceChip` / `CircleIconButton`）；iOS `PublicLibrary.swift` / `ShellChrome` `LiveChip`
- `apps/android/.../ui/PublicQuestionCard.kt`；`apps/ios/Qlutch/UI/PublicQuestionCard.swift`
- `apps/android/.../ui/PublicSheet.kt` 等半弹

### 新建（拟名，实现时可微调，须双端对称）

- Android `apps/android/.../live/`（或 `shell/live/`）与 iOS `apps/ios/Qlutch/Live/`：大厅、Edit、加入、局内题、题间榜/下注/道具、Team Deck Progress、Results、会话状态机、音频。
- 全局离开横幅：Android `ui/` + iOS `UI/` 新公共组件；并在组件真正落地时更新本地 `/Users/zenghui/Documents/code/qlutch/v1.0.0/架构/` 公共组件目录与组件索引。
- 服务端：房间创建/加入/开始/作答/题间/结束/作废/经验；实时同步通道。仓库内现无对应服务，实现阶段新增；若同期有架构薄 C，路径以薄 C 为准。

### 明确不改

- 底部 tab Live 首页业务与布局。
- `FacetedProgressRing` 内部绘法不被 S16 Bridge 描边带着改。
- 未列入的 Live 入口（好友页顶部 Live、学习半弹 Live 行）本切片不改跳转。
- 鸿蒙。
- 主仓未提交的设计师图标与 Gizmo 调研 md。

## 实施顺序（核对通过且计划单独提交之后才动手）

1. 计划单独提交到分支（仅计划文件）→ 产品经理核对计划提交。
2. 房间与实时协议 / 客户端状态机骨架。
3. 三个顶部入口 + 知识包前置 + Toast。
4. 大厅、邀请复用、加入页与错误码。
5. Edit quiz 与题目来源。
6. 局内答题、揭晓、榜、道具、下注。
7. Team Deck Progress（FacetedProgressRing）与 Results（S17 底部按 Bridge，完整显示题卡和「开始第 2 轮」；不按 Figma 导出里被裁掉的底部）。
8. 离开横幅公共组件、作废、重连、音乐、表情与消息可见态。
9. 编译与单元测试（BMAD 构建要求的检查）。不安排模拟器/真机界面自测，不叫测试专家。
10. 停在产品评审前；评审通过后的合 main / 部署 / 打包不在本草稿步骤。

## 验收对照（开发完成后由辉真机验；本稿不写界面自测步骤）

对照正式 PRD v0.1.1「验收标准」1–30 条，以及本计划 P01–P43。特别核对：

- 无包 Toast；有包进大厅；底部 tab Live 不变。
- 分享 / Toast / PackPick / FacetedProgressRing 均为复用。
- 道具间隔、下注仅决胜前、Skip interruptions、XP 分档、作废不落库、开始第 2 轮清零本次 XP。
- S16 用公共环；S17 底部按 Bridge 验收，完整显示最后一张题卡和「开始第 2 轮」，不按 Figma 导出里被裁掉的底部。

## 评审栏

- 结论：通过。可以普通合并进 main，部署内测，并打包。不合生产，不装真机。
- 必改：无。
- 评审对象：分支 `cursor/online-racing-quiz-20261231`，顶端 `45aaa587f910dc0d3da6fb94f68ba2d34c6aaf0e`。
- 来源：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/产品评审 · 在线竞速答题第二轮修复（2027-01-01 00:15）.md`。

## 变更记录

- 2027-01-01：写入产品经理第二轮修复评审结论（通过）。仅更新评审栏与 frontmatter，不改实现。

- 2026-12-31：初稿。按正式 PRD v0.1.1、开放问题收口确认、设计确认、实施要求与 Bridge 20261231 编写。仅草稿，未提交仓库。
- 2026-12-31：按产品经理退回意见补充 P41–P43；S17 底部改为尚未决定、待产品核对。上一版备份：同目录「计划 · 在线竞速答题（草稿 · 2026-12-31）.md.bak-20261231-before-path-补」。仅草稿，未提交仓库。
- 2026-12-31：记录辉 22:06 Asia/Shanghai 决定，S17 底部按 Bridge，完整显示题卡和「开始第 2 轮」；同步更新 P32、实施顺序与验收对照。上一版备份：同目录「计划 · 在线竞速答题（草稿 · 2026-12-31）.md.bak-20261231-before-s17-bridge」。仅草稿，未提交仓库。
