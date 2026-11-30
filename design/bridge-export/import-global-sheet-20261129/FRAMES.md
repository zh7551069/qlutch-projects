# FRAMES · 导入全局弹框对稿 Bridge HTML（2026-11-30 13:59 Asia/Shanghai）

完整包路径：

- 盒子副本：`/workspace/qlutch-hifi-preview/bridge-export-import-global-sheet-20261129/`
- 本机目标：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/import-global-sheet-20261129/`

包内文件：`index.html`、`styles.css`、`images/`（18 个位图）、`svgs/`（110 个 SVG）、本清单 `FRAMES.md`、导出锁定说明。

本包只导出「导入全局弹框」页上已锁已核的 10 个内屏（7 个迁出包装 + 3 个拍照补帧），按紧凑一行 430px 步距排列。未整页导出 `267:2`，**不含**未核的 `298:3516`、`298:3552`、`298:3623`、`298:3694`（拍照确认、ISBN/书名/PDF 专帧）。未并入首页包或 8 步建档包。

composition `absOrigin` 为 `(0, 40)`。下表「包装坐标」为导出构图中包装左上角（含 31px Label 槽，本包 HTML 只含内屏）。HTML `left, top` 为内屏相对 `absOrigin` 的坐标。

| 分组 | 名称 | 包装 id | 内屏 id | 包装坐标 (x, y) | HTML left, top | 宽×高 |
|---|---|---|---|---|---|---|
| 1 导入面板 | +导入面板 | `212:708` | `212:710` | (0, 40) | (0, 0) | 390×844 |
| 2 更多 | 更多 | `223:908` | `223:910` | (430, 40) | (430, 0) | 390×844 |
| 2 更多 | 选择知识包 | `223:978` | `223:980` | (860, 40) | (860, 0) | 390×844 |
| 3 拍照导入 | 空态 | `268:932` | `268:934` | (1290, 40) | (1290, 0) | 390×844 |
| 3 拍照导入 | 来源菜单 | `268:967` | `268:969` | (1720, 40) | (1720, 0) | 390×844 |
| 3 拍照导入 | 待上传 | `218:903` | `218:905` | (2150, 40) | (2150, 0) | 390×844 |
| 3 拍照导入 | 上传中 | `268:1002` | `268:1004` | (2580, 40) | (2580, 0) | 390×844 |
| 4 录音导入 | 录音归入知识包 | `223:1048` | `223:1050` | (3010, 40) | (3010, 0) | 390×844 |
| 5 笔记导入 | 从笔记导入 | `223:1118` | `223:1120` | (3440, 40) | (3440, 0) | 390×844 |
| 6 视频导入 | 从视频链接导入 | `223:1188` | `223:1190` | (3870, 40) | (3870, 0) | 390×844 |

## 核对

- 10 个内屏按官方 Figma Bridge 管线收集（payloadHash 已校验），合并后一次 `POST /api/composition` 生成完整包，不是手写 HTML，也不是首页包或 8 步建档包。
- composition bounds `4260×844`，children=10，节点树中 **0** 个 `298:*` id。
- 生成后本包文件（盒子落点，随后拷到本机并复核）：
  - `index.html` 391951 字节，md5 `3aac941a25275873376b00a61dcb87a1`，sha256 `baf612f45f79106440f4c613ab45600f78922628f34a57d17ef1e75fe804c9d9`
  - `styles.css` 9798 字节，md5 `16f7f11a0dc18d378bce55bdc84b24b7`，sha256 `b24a68a0a0268f2d39ff3e2ec2a5031018a514376586ef228b5fb92e4f2cd367`
- 写出前备份：
  - 盒子：`/workspace/Figma-Bridge/output-backup-before-import-global-sheet-20261129-20261130-135841/`（当时仍是首页包，index.md5 `41da6363d4d12157c3cdd4fed7c63f0f`）
  - 本机：`/Users/zenghui/Documents/code/Figma-Bridge-main/output-backup-before-import-global-sheet-20261129-20261130-135854/`（当时已不是首页包，index 3818 字节、md5 `eca5321227eea1ff14f331937447f466`，mtime 2026-11-29 22:08:49 Asia/Shanghai；未覆盖既有备份）
- 生成后盒子 `/workspace/Figma-Bridge/output/` 已恢复为首页包。本机 `Figma-Bridge-main/output/` 在备份现行内容后恢复为首页包，本包只落到 `bridge-export/import-global-sheet-20261129/`。
- 未解包或改写 `home-20261129/` 与 `onboarding-8step-20261129/`。
