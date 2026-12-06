# FRAMES · 知识包 v1 详情四帧 Bridge 导出（pack-detail-v1-20261206）

- 导出时间：2026-12-06 13:06:52 Asia/Shanghai（FRAMES 落盘 2026-12-06 13:07:56 Asia/Shanghai）
- 主稿：`7r5a92UbzRTdFTuDaiM105`，页「知识包V1」`1012:2`
- 官方管线：`use_figma` 按插件 collectNode / buildCompositionForNode 收集四帧 composition（含 SVG）→ 分块回传 → 合并栅格 → `POST /api/images/batch`、`/api/svgs/batch`、一次 `POST /api/composition`（204）
- 本包为新包 **pack-detail-v1-20261206**，**不覆盖** `knowledge-pack-20261201/`、`knowledge-pack-page/`、`knowledge-pack-home-424-20261202/`、`home-empty-phosphor-20261205/`
- 写出前已备份旧 Figma-Bridge `output/` → `output-backup-before-pack-detail-v1-20261206-20261206-125938/`（内含上一版 home-empty-phosphor index.md5 `88d104fab3e209d26f8733768d1c8e5d`，151802 bytes）

## 四帧（对稿源）

| 列 | 名称 | 帧 id | 尺寸 | HTML left, top | 深链 | 备注 |
|---|---|---|---|---|---|---|
| 1 | 知识包详情首页（学习路径） | `1012:3` | 390 × 842 | (0, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=1012-3 | 页 `1012:2`；页面帧 |
| 2 | 学习材料 | `1077:2` | 390 × 1650.07 | (470, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=1077-2 | 页面帧 |
| 3 | 排行榜 | `1077:3` | 390 × 816.69 | (940, 0) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=1077-3 | 页面帧 |
| 4 | 导入知识点 | `1115:2` | 390 × 842 | (0, 950) | https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=1115-2 | 页面帧；第二行 |

composition：`absOrigin {x:0,y:0}`，栅格约 470px 列距，bounds **1330 × 1792**（viewport 1338×1800），children 4。未导出 coin/wand 等素材帧。

## 口径备注（对稿时遵守）

- 四帧均为页面帧；素材帧未纳入本包。
- 22 张 PNG 全部为原图字节（文件 sha1 = imageHash），**无** exportAsync 立替。
- 18 个 SVG 全部上传成功。
- 苹果模拟数字（时间/电量等）**不当验收口径**。

## HTML 抽核（官方 output）

- 四列位置：`left-[0px] top-[0px] h-[842px] w-[390px]`、`left-[470px] top-[0px] h-[1650.07px] w-[390px]`、`left-[940px] top-[0px] h-[816.69px] w-[390px]`、`left-[0px] top-[950px] h-[842px] w-[390px]`
- 可见文案：学习路径、学习材料、排行榜

## 本包文件

- `index.html` **63425** bytes，md5 `97c1a5f4c8044470a20f0e67889be9ab`，sha256 `d33b6d33f4a5835344e584d088655be4b4fb97b5f97780ac7a62de0633463b9d`
- `styles.css` **11656** bytes，md5 `cc5635db02afc0f4f486582dc9c88133`，sha256 `22df1fd1b4f9a9b0226a0100aa3a68523f49603f850b9e06b356e9fb15328b85`
- images/ **22** PNG，svgs/ **18** SVG
- `FRAMES.md` 本文件

## 落盘

- 盒子交付目录：`/workspace/qlutch-hifi-preview/bridge-export-pack-detail-v1-20261206/`
- 本机产品目录：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/pack-detail-v1-20261206/`
- 官方服务写出：`/Users/zenghui/Documents/code/Figma-Bridge-main/output/`（写出前已备份；另归档 `Figma-Bridge-main/bridge-export-pack-detail-v1-20261206/`）
- 收集工作目录：`/workspace/qlutch-hifi-preview/_tmp-bridge-collect-pack-detail-v1-20261206/` 与本机 `Figma-Bridge-main/temp/pack-detail-v1-20261206-export/`
- **未写入仓库**（全栈开 PR 时再拷）

## 旧包抽核（未改写）

- `home-empty-phosphor-20261205/index.html` md5 仍为 `88d104fab3e209d26f8733768d1c8e5d`
- `knowledge-pack-20261201/index.html` md5 仍为 `426114265b2c56cc6ef8e8f2a3c4197f`
