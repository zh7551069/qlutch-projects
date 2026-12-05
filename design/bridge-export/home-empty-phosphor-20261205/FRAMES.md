# FRAMES · 首页空态 + Phosphor Regular Bridge 导出（home-empty-phosphor-20261205）

- 导出时间：2026-12-05 16:54:37 Asia/Shanghai
- 主稿：`7r5a92UbzRTdFTuDaiM105`
- 官方管线：`use_figma` 按插件 collectNode / buildCompositionForNode 收集四帧 composition（含 SVG）→ base64 分块回传 → 合并栅格 → `POST /api/images/batch`、`/api/svgs/batch`、一次 `POST /api/composition`（204）
- 本包为新包 **home-empty-phosphor-20261205**，**不覆盖** `home-v1-20261205/`、`home-20261130/`、`home-20261129/`
- 写出前已备份旧 Figma-Bridge `output/` → `output-backup-before-home-empty-phosphor-20261205-20261205-165348/`（内含上一版 home-v1 index.md5 `5a21a2e3a2ac7a96690e388caf53448d`）

## 四帧（对稿源）

| 列 | 名称 | 帧 id | 尺寸 | HTML left, top | 深链 | 备注 |
|---|---|---|---|---|---|---|
| 1 | 首页v1 主框 | `859:2` | 390 × 1714 | (0, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=859-2 | 页 `858:2`；无单独包装，直接导主框 |
| 2 | 首页空状态 | `884:48` | 390 × 844 | (430, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=884-48 | **本刀必须纳入**；结构保持（Live 卡 + 摇杆 + 「玩 Qlutch Live」+ 搜索 50 亿） |
| 3 | A01 左侧抽屉 | `797:702` | 300 × 844 | (860, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=797-702 | 页 `752:3393` 公共组件；设置齿轮 / 错题笔记 / 最近对话气泡 / 邀请好友 users |
| 4 | 老首页内屏 | `628:650` | 390 × 1851 | (1290, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=628-650 | 包装帧 `628:648`（Label+内屏）；**HTML 对内屏** `628:650`，不是 Label |

composition：`absOrigin {x:0,y:0}`，一行 430px 栅格，bounds **1680 × 1851**，children 4。

## 抽核 `131:163`（上一版默认内屏，非本包对稿源）

- `131:163` 仍是组件实例路径，**不是**独立内联手绘图标。
- 经共享 Components：托盘 / 相机 / 下箭头已是 `Phosphor / tray-arrow-up|camera|caret-down`。
- 菜单 / 加号 / 搜索主件 `Icon / Menu`(`130:217`)、`Icon / Plus`(`121:232`)、`Icon / Search`(`83:23`) **仍是旧 Vector 路径**，未换到 Phosphor Regular。
- 本刀老首页对稿源以现稿默认帧 **`628:648` / `628:650`** 为准（`628:650` 内已见 `Phosphor / list|plus|tray-arrow-up|camera|caret-down|dots-three-vertical|magnifying-glass`）。未改稿、未把 `131:163` 纳进本包。

## 口径备注（对稿时遵守）

- **Overflow** 槽已接受为 **16×16**（竖向三点）；加号槽 13.3 / 17 **未重开**。
- 「搜索 50 亿张闪卡」**地球仍是插画 IMAGE**，不是 globe 线性图标。
- 苹果模拟数字（时间/电量等）**不当验收口径**。
- **背景 / 英雄位**以变更条 v0.1.0 为准：背景 `#F2F5F7` + 英雄位复用 StudyFloat；**不以空态帧旧静帧英雄为准**。
- 三张缺原图字节的位图（火焰 `dfea…`、抽屉头像 `f111…`、邀请/挑战头像 `fface…`）按 home-v1 同规：用节点 `exportAsync({format:'PNG', scale:1})` 立替，文件名仍用 imageHash；**文件 sha1 ≠ imageHash**。其余 26 张为缓存/原字节。

## HTML 抽核（官方 output）

- 四列位置：`left-[0px] h-[1714px] w-[390px]`、`left-[430px] h-[844px] w-[390px]`、`left-[860px] h-[844px] w-[300px]`、`left-[1290px] h-[1851px] w-[390px]`
- 可见文案：玩 Qlutch Live、搜索 50、邀请好友、错题复习、设置、最近对话、接着练、线上挑战、向好友发起、星河大学、好友挑战、学校排行
- 线性图标类名可见 `phosphor-plus` / `phosphor-tray-arrow-up` / `phosphor-dots-three-vertical` 等

## 本包文件

- `index.html` **151802** bytes，md5 `88d104fab3e209d26f8733768d1c8e5d`，sha256 `9d7bb91519477a48d13c2dd06e8985ccb889e196e3b7de90903bfe8e2b786f25`
- `styles.css` **15102** bytes，md5 `e08580b41605940f1ddb9d345eb43930`，sha256 `92e5c15d5eec7a5a455a3cea40a65dfb0b1d10d1ce9d4af6ea17e6bc218f5945`
- images/ **29** PNG，svgs/ **35** SVG

## 落盘

- 盒子交付目录：`/workspace/qlutch-hifi-preview/bridge-export-home-empty-phosphor-20261205/`
- 本机产品目录：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/home-empty-phosphor-20261205/`
- 官方服务写出：`/Users/zenghui/Documents/code/Figma-Bridge-main/output/`（写出前已备份；另归档 `Figma-Bridge-main/bridge-export-home-empty-phosphor-20261205/`）
- 收集工作目录：`/workspace/qlutch-hifi-preview/_tmp-bridge-collect-home-empty-phosphor-20261205/` 与本机 `Figma-Bridge-main/temp/home-empty-phosphor-20261205-export/`
- **未写入仓库**（全栈开 PR 时再拷）

## 变更条对照

- `/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 首页v1补空态并将首页与左侧菜单线性图标改为 Phosphor Regular（v0.1.0 · 2026-12-05）.md`
