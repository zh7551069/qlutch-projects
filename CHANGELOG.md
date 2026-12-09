# Changelog

## [0.1.29] - 2026-12-09

### Added

- 开始学习流程四层弹层：首页悬浮球、知识地图节点、底部开始学习条三入口，接 `LearnModeSheet` / `PackPickSheet` / `PointPickSheet` / `NodeModeSheet`
- 弹层B 知识包选择接 `GET /v1/knowledge/catalog/mine`；弹层C「继续学习」复用页面快照，零新增请求
- 纯逻辑 `LearnFlowLogic`（节点入口判定、题卡行文案、搜索过滤）双端同名同实现
- 验证码页图标换透明底图集 `sms-send.png`，宽取屏宽 1/5
- `docs/contracts/C 契约 · 开始学习流程（v0.1.0-C）` 与 `figma-files/` 设计源

### Changed

- 首页悬浮球固定右下角（不再随内容滚动），换新手柄图标
- 学习方式弹层层级提到底部 Tab 之上，遮罩覆盖全局
- 知识包详情学习条改两行：`+` 独占一行贴右下、「开始学习」全宽独占一行
- 弹层线性图标（展开/返回/关闭/接下来）按 figma SVG 矢量重绘，线宽统一 `dp.toPx()`
- 验证码页键盘避让改为「窗口是否已压缩」优先判定，避免华为双源上报叠加
- 验证码页去掉与标题重复的「请查看短信」提示行
- Android `versionName` 0.1.29（`versionCode` 129），同步 7 处测试版本锁

### Removed

- `BeginLearnSheet.kt` / `BeginLearnSheet.swift`（由 `LearnFlowSheet` 取代）

## [0.1.0] - 2026-11-29

### Added

- 启动页 slogan 下方展示版本号，格式为 `0.1.0 (构建号)`
