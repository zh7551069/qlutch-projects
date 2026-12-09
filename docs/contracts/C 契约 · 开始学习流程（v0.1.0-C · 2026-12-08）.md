# C 契约 · 开始学习流程（v0.1.0-C · 2026-12-08）

- 产品：Qlutch
- 切片：开始学习流程（首页悬浮球、知识包详情底部开始学习条、知识地图节点三入口）
- 阶段：C（契约 + 实现同批入库；本轮直接改三端壳，无后端改动）
- 版本：v0.1.0-C
- 日期：2026-12-08 Asia/Shanghai
- 采信源：
  - `figma-files/开始学习/交互流程.md`（8 行流程表，用户按约定格式提供）
  - `figma-files/开始学习/frames/`（7 张帧导出 + 素材切图）
  - 用户 2026-12-08 口径确认：①未定义终点一律 toast「功能待开发」；②空态页、异常帧本轮不做；③节点四态口径=待开始浅底嫩芽、进行中绿色涟漪嫩芽、完成对勾；④震动默认轻档；⑤列表展开 300ms。
- 机器可读源：无 OpenAPI 差量。本轮**不新增任何 HTTP 路径与 schema**，`packages/contracts/openapi.yaml` 不改，五端生成物不动。

---

## 1. 范围与非范围

**范围：** 三入口替换旧 `BeginLearnSheet` 为新弹层组（四层），未定义终点以 toast「功能待开发」占位。仅 iOS 与 Android；弹层出现与展开动效 300ms；弹层出现与展开带轻档震动。

**非范围 / 仍不变：**
- 空态页与异常帧（无知识点空态、无知识包空态、加载失败态）本轮不做。
- 各弹层「开始学习」的**真实终点页**（AI 私教、选包后链路、间隔重复入口）不在本轮，全部 toast 占位，等用户按「交互流程.md」同一格式补流程后另立契约差量。
- 鸿蒙端（三入口与弹层均不存在于当前鸿蒙壳）。
- 不改 `BeginLearnSheet` 以外的首页 v1/legacy 结构、不改知识地图四态视觉本身。
- 无新 HTTP 路径、无新 schema、不改 `services/`。

## 2. 入口与跳转

基线为 `figma-files/开始学习/交互流程.md` 8 行，补充占位口径后全表如下：

| # | 来源 · 入口 | 触发 | 条件 | 目标 | 呈现 | 异常与返回 |
|---|---|---|---|---|---|---|
| 1 | 首页 · 右下角悬浮球 | 点击 | — | 弹层A 学习方式选择·收起 | 底部弹层 300ms、轻震动 | 点遮罩收起 |
| 2 | 弹层A · 更多学习方式 | 点击 | — | 弹层A 展开（该行替换为练习模式锁定行） | 展开 300ms、轻震动 | 一味单向展开，无收起 |
| 3 | 弹层A · 开始学习（记忆模式） | 点击 | — | 弹层B 选择知识包 | 底部弹层 300ms、轻震动 | 右上 X 关闭整条链 |
| 4 | 弹层B · 开始学习 | 点击 | — | **toast「功能待开发」**（占位） | toast | X 关闭 |
| 5 | 弹层A/B/D · AI私教选中后开始学习 | 点击 | — | **toast「功能待开发」**（占位） | toast | — |
| 6 | 弹层A/B/D · 练习模式（锁定行）点击 | 点击 | — | **toast「功能待开发」**（占位） | toast | — |
| 7 | 知识包详情 · 底部开始学习条 | 点击 | — | 弹层C 选择知识点（标题「继续学习」） | 底部弹层 300ms、轻震动 | < 返回或 X 关闭 |
| 8 | 弹层C · 「接下来」卡片 | 点击 | — | 弹层D 知识点学习方式选择·继续学习变体 | 底部弹层 300ms、轻震动 | 点遮罩收起 |
| 9 | 弹层C · 「间隔重复」卡片（待复习/全部卡片） | 点击 | — | **toast「功能待开发」**（占位） | toast | — |
| 10 | 弹层C · 开始学习 | 点击 | — | **toast「功能待开发」**（占位） | toast | — |
| 11 | 知识地图 · 待开始节点（灰嫩芽） | 点击 | — | 弹层D·开始学习变体 | 底部弹层 300ms、轻震动 | 点遮罩收起 |
| 12 | 知识地图 · 进行中节点（涟漪嫩芽 / 进度环） | 点击 | — | 弹层D·继续学习变体 | 底部弹层 300ms、轻震动 | 点遮罩收起 |
| 13 | 知识地图 · 已完成节点（对勾） | 点击 | — | **toast「功能待开发」**（占位） | toast | — |
| 14 | 弹层D · 开始学习（记忆模式） | 点击 | — | **既有练习会话流程**（PracticeFlow，`/v1/knowledge/practice-sessions` 全链路），维持现状不重做 | — | — |
| 15 | 弹层A（首页语境）· QlutchLive 行 | 点击 | — | **切 Live tab**（维持现状） | — | — |
| 16 | 弹层D（知识包详情语境）· QlutchLive 行 | 点击 | — | **toast「功能待开发」**（维持现状口径） | toast | — |

既有行为保留：弹层D 记忆模式 CTA → 练习会话；首页语境 Live 行 → 切 tab。两者不是本轮新增，也不是占位。

## 3. 弹层规格（390×844 基准）

通用：卡片宽 358（左右边距 16）、贴底、圆角 32、白底、阴影；遮罩 black 40% 点按关闭；出现/展开 300ms ease-in-out；出现与展开轻档震动（iOS `UIImpactFeedbackGenerator(.light)`，Android `HapticFeedbackType.LongPress`）。文案与配色沿用 `ShellCopy` / `ShellTone` 现值。

- **弹层A 学习方式选择（无头）**：行序 = 记忆模式（默认选中）→ AI私教 → QlutchLive → 「更多学习方式 ⌄」；展开后第四行替换为练习模式（锁定，环+锁图，副题「再答 N 题即可解锁」，不可选中态）；底部 CTA「开始学习」。行选中 = mint 底 + mintLine 描边。
- **弹层B 选择知识包**：标题居中 + 右上 X；「搜索知识包」胶囊输入框（客户端过滤标题）；包卡片 = 左色条（`CatalogPack.color`）+ 标题 + 「N 题卡」（`card_count`）+ 右侧进度环；选中 = 描边高亮；底部 CTA。数据源 `GET /v1/knowledge/catalog/mine`。
- **弹层C 选择知识点（标题「继续学习」）**：左上 < 返回（关闭本级）+ 标题 + 右上 X；搜索框；「↳ 接下来」分组 = 当前节点卡片（进度环 + 标题 + 「N 题卡」，`is_current` 节点）；「间隔重复」分组 = 待复习 / 全部卡片 两张横向卡片；底部 CTA。数据源 = 当前包地图节点与练习卡计数（页面已有数据，不新增请求）。
- **弹层D 知识点学习方式选择（Learn 头）**：头部 = 「Learn」大标题 + 节点水晶插画 + 节点标题；水晶按节点状态取图（见第 4 节）；行组与 CTA 同弹层A。

## 4. 节点状态 → 弹层D 变体（与 `pathFace` 口径一致）

| 节点状态 | 判定 | 头部水晶 | 变体 |
|---|---|---|---|
| 待开始 | 非 current 且 crystal 非 mastered/half_cleared/dusty（灰嫩芽） | 插画·浅底嫩芽 | 开始学习 |
| 进行中 | `is_current`（涟漪嫩芽）或 crystal ∈ {half_cleared, dusty}（进度环） | 插画·进行中嫩芽 + 插画·光晕 | 继续学习 |
| 已完成 | crystal == mastered（对勾） | — | toast 占位（#13） |

## 5. 素材

- 新增 3 张（内容 sha1 命名，iOS `ShellAssets/`、Android `assets/home/`，并登记 `ShellArt`）：
  - `989d78ec4972a792ea7480dc9c50148a32816eac` = 插画·浅底嫩芽·t302
  - `d3436bc9282098d3c0663b631d8d8f568b91624a` = 插画·进行中嫩芽·t302
  - `fedc8924d7216f96f5c9dbf5773fa6c12678c624` = 插画·光晕·t302
- 复用不改：`ShellArt.practice`（`53d3fe53…`，环+锁，与新稿展开帧一致，`practice-lock.png` 不入库）；学习方式行图标（记忆 `96967778…`、AI私教 `ba1309ac…`、Live `bf95226a…`）；进度环 `progress-ring`（知识包卡与节点卡的环复用此资产 + 文字覆盖百分比，设计给的 12%/17% 样例图**不入库**，百分比必须数据驱动）。
- 「间隔重复」卡左侧图标：t737 复习蓝循环透明底 `review-icon-blue-cycle-t737-transparent-1024.png`（iOS `ShellAssets/`、Android `assets/shell/`，`ShellArt.review`），槽位 56。选择知识包与「接下来」的进度环仍用 `progress-ring` 静图，不换 FacetedProgressRing。

## 6. 数据源与开放项

- 弹层B：`GET /v1/knowledge/catalog/mine`（`CatalogPack`：`pack_id/title/color/card_count/exam_point_count/badges`）。**开放项**：包级练习进度百分比无接口，进度环先不带百分比文案（环空心），等接口另立差量。
- 弹层C：「接下来」= 地图 `is_current` 节点；「全部卡片」= 页面已有练习卡计数；**开放项**：「待复习」计数无接口，先显示 0，等练习账本后另立差量。
- 无新增 HTTP 路径与 schema；本轮零 OpenAPI 差量、零 `task gen`。

## 7. 平台实现与测试

- iOS：`Qlutch/Shell/LearnFlowSheet.swift`（四层弹层 + 共用行组 + 震动），`BeginLearnSheet.swift` 删除；`ContentView.swift`（首页链）、`PackPage.swift`（详情链）接线；`ShellChrome.swift` 补文案与素材常量。
- Android：`shell/LearnFlowSheet.kt` 同构；`MainActivity.kt`、`PackPage.kt`、`ShellChrome.kt` 对应改动。
- 纯逻辑抽 `LearnFlowLogic`（节点入口判定、题卡行文案、搜索过滤）双端同名同实现，测试双端源码一致 + 行为断言。
- 更新既有测试：`PackPageLogicTest`、`SchoolBoardTest` 中对 `BeginLearnSheet` 的源码断言改指新文件；不弱化断言。
- `tools/codegen/check-shells.mjs` 不受影响（无生成物与三端 tab 结构变更）。
