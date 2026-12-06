# FRAMES · 高保真首页v1 Bridge 导出（home-v1-20261205）

- 导出时间：2026-12-05 03:25 Asia/Shanghai
- 主稿：`7r5a92UbzRTdFTuDaiM105` 页 `858:2`（首页v1）
- 主框：`859:2`（首页v1）现稿尺寸 **390 × 1714**（说明里曾写 1781.7，以 Figma 现稿实测为准）
- 官方管线：`use_figma` 按插件 `collectNode` 逻辑收集主框 composition → 检查后 `POST /api/images/batch`（本机 temp/images 就位）、`/api/svgs/batch`、一次 `POST /api/composition`（204）
- 本包为「首页v1」新页单帧包，**不覆盖** `home-20261129/`、`home-20261130/`
- 写出前已备份旧 Figma-Bridge `output/` → `output-backup-before-home-v1-20261205-20261205-030739/`（及 debug-logs 旁路备份）

## 帧

| 包装/主框 id | 名称 | 尺寸 | 备注 |
|---|---|---|---|
| `859:2` | 首页v1 | 390 × 1714 | 页 `858:2` 上主框；无单独内屏包装，直接导出该主框 |

composition：`absOrigin {x:0,y:0}`，bounds 390 × 1714，children 仅 `859:2`。

## 管线偏差（仍为官方 Bridge 渲染，非截图拼包）

1. **头像椭圆 `870:9`（challenge-avatar）**：插件默认会把带 IMAGE fill 的 ELLIPSE `exportAsync` 成约 1.2MB 的 SVG（`8v307`）。收集时对「带 IMAGE fill 的 ELLIPSE」跳过 SVG，保留 style.fills 的 imageId，避免回传/上传超大 SVG。
2. **三张超大位图**（原 imageHash 字节分别为 hero≈704KB / avatar fill≈916KB / fab≈459KB）：`use_figma` 回传有约 48KB 上限且无 `fetch`，无法按官方 UI 路径一次性上传原图字节。这三张在包内使用对应节点 `exportAsync({format:'PNG', scale:1})` 产物，文件名仍用原 imageHash，便于 HTML 引用；**文件 sha1 ≠ imageHash**（节点导出立替）。其余 14 张图为 imageHash 原字节（sha1 一致）。
3. 文案/布局以现稿 composition 为准；HTML 内可见「好友挑战」「学校排行」「搜索」等；部分字样在位图上。

## 本包文件（本机实测）

- `index.html` 51159 bytes，md5 `5a21a2e3a2ac7a96690e388caf53448d`，sha256 `d699d148c707a351f690a633b4a94af1eb686abf3cc6ec0205c2dbbf5124e444`，mtime 2026-12-05 03:25 Asia/Shanghai
- `styles.css` 9267 bytes，md5 `e89c9f5419014a9a632f7543831efcf4`，sha256 `3a1b21ce09399f63d471bfe768df53587c7ba424b6a080de3baed5b40062d7c4`
- images/ 17 PNG，svgs/ 16 SVG

## 落盘

## 仓内路径

- `design/bridge-export/home-v1-20261205/`
