# FRAMES · 知识包 v1 详情四帧 Bridge 导出（pack-detail-v1-map-20261206）

- 导出时间：2026-12-06 Asia/Shanghai（本文件落盘时刻以文件系统 mtime 为准）
- 主稿：`7r5a92UbzRTdFTuDaiM105`，页「知识包V1」`1012:2`
- 官方管线：`use_figma` 按插件 collectNode / buildCompositionForNode 收集四帧 composition（含 SVG）→ 分块回传 → 合并栅格 → `POST /api/images/batch`、`/api/svgs/batch`、一次 `POST /api/composition`（204）
- 本包为新包 **pack-detail-v1-map-20261206**，**不覆盖** `pack-detail-v1-20261206/`（其 `index.html` md5 仍为 `97c1a5f4c8044470a20f0e67889be9ab`）
- 写出前已备份旧 Figma-Bridge `output/` → `output-backup-before-pack-detail-v1-map-20261206-20261206-170124/`（内含上一包 pack-detail-v1 index.md5 `97c1a5f4c8044470a20f0e67889be9ab`）

## 四帧（对稿源）

| 列 | 名称 | 帧 id | 尺寸 | HTML left, top | 深链 | 备注 |
|---|---|---|---|---|---|---|
| 1 | 知识包详情首页（学习路径） | `1012:3` | 390 × 842 | (0, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=1012-3 | 页 `1012:2`；蛇形地图图标/文案本刀更新 |
| 2 | 学习材料 | `1077:2` | 390 × 1650.07 | (470, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=1077-2 | 同包导出；非辉点名范围 |
| 3 | 排行榜 | `1077:3` | 390 × 816.69 | (940, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=1077-3 | 同包导出；非辉点名范围 |
| 4 | 导入知识点 | `1115:2` | 390 × 842 | (0, 950) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=1115-2 | 同包导出；非辉点名范围 |

composition：`absOrigin {x:0,y:0}`，栅格约 470px 列距，bounds **1330 × 1792**，children 4。

## 与旧包 `pack-detail-v1-20261206` 可测差别（1012:3）

### 图标资产（框尺寸未变；框内更紧裁；原图 sha1=imageHash）

| 角色 | 节点 | 框 left,top / w×h | 旧 hash | 新 hash | 新原图像素 |
|---|---|---|---|---|---|
| 立体进度环 | `1047:20` | 15.79,304.26 / 69.33×68.71 | `aa35fb…`（224×222） | `afb2763c62bf392a85af279197d1d5565fa85f06` | 1024×1024；**无**样例 91% 像素 |
| 已完成打勾 | `1047:24`/`1047:27` | 68.4×68.4 | `d6f7e6…` | `acb4cb77e96f1853a9d9ad37e7bf413bf13ccb77` | 1024×1024 |
| 进行中绿芽 | `1047:31` | 68.4×68.4 | `c1628e…` | 未变 | — |
| 待开始灰芽 | `1047:34` | 68.4×68.4 | `46c63a…` | `e5990d3414b1179ad07f64519d5533ed7ae3d697` | 1024×1024 |
| 添加加号 | `1047:36` | 68.4×68.4 | `6ebcd0…` | `e74fd03ef0442d44c8d406d5c322a57067060ff3` | 1024×1024 |
| 底部光晕 | `1047:30` | 95.02×60.36 | `4ad34a…` | 未变 | — |

### 文案位置

| 文案 | 旧 left,top | 新 left,top |
|---|---|---|
| 纵向与横向逻辑关系 | 169, 704.48 | 177, 704.48 |
| 添加知识点 | 114.52, 792.38 | 137.52, 799.38 |

环心「91%」仍为独立文本层 `1047:21`；应用须独立绘制 `progress_percent`。

## 口径备注

- 22 张 PNG 全部为原图字节（文件 sha1 = imageHash），**无** exportAsync 立替。
- 18 个 SVG 与旧包同 id，复用原 SVG 字节。
- 苹果模拟数字不当验收口径。

## 本包文件

- `index.html` **63425** bytes，md5 `ac08918857fd4016bd1ac5c218c170cf`，sha256 `ad3ee5fd6ffb1aa08c00191c1773685291fcf8bbbe375eb9304f33b3d7ac7b48`
- `styles.css` **11656** bytes，md5 `75154cb7656e0779cd9f2290625b9344`，sha256 `59c15af5347516d6c5769455e3da30e3aae5726189ce7c388fd229d63f539ef1`
- images/ **22** PNG，svgs/ **18** SVG
- `FRAMES.md` 本文件

## 落盘

- 本机产品目录：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/pack-detail-v1-map-20261206`
- 官方服务写出：`/Users/zenghui/Documents/code/Figma-Bridge-main/output/`（写出前已备份）
- 归档：`/Users/zenghui/Documents/code/Figma-Bridge-main/bridge-export-pack-detail-v1-map-20261206/`
- 收集工作目录：`/Users/zenghui/Documents/code/Figma-Bridge-main/temp/pack-detail-v1-map-20261206-export/`
- **未写入仓库**（全栈开 PR 时再拷）

## 旧包抽核（未改写）

- `pack-detail-v1-20261206/index.html` md5 仍为 `97c1a5f4c8044470a20f0e67889be9ab`
