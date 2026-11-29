# FRAMES · 高保真首页 Bridge HTML 导出（包 1 · 2026-11-29 / 落盘 2026-11-29 08:00 Asia/Shanghai）

完整包路径：

- 盒子交付目录：`/workspace/qlutch-hifi-preview/bridge-export-home-20261129/`
- 官方服务写出：`/workspace/Figma-Bridge/output/`（写出前已备份 2026-11-25 新用户流程包至 `/workspace/Figma-Bridge/output-backup-before-home-20261129-20261129-075924/`）
- 本机信封目录（优先）：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/home-20261129/`
- 本机 Figma-Bridge output：`/Users/zenghui/Documents/code/Figma-Bridge-main/output/`（拷前须备份）

包内文件：`index.html`、`styles.css`、`images/`（16 个位图）、`svgs/`（88 个 SVG）、本清单 `FRAMES.md`。

收集的是内屏（电话界面），不是包装上的 Label。HTML 排列以包装左上角为格子坐标，原点 `absOrigin (0, 40)`，故 HTML `left, top` 为相对该原点的坐标（各列 `y=0`）。子节点宽高取内屏尺寸，不含 31px Label。

Figma 文件：https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=122-2 （首页页 `122:2`）

| 列 | 名称 | 包装 id | 内屏 id | 包装坐标 (x, y) | HTML left, top | 内屏宽×高 | 备注 |
|---|---|---|---|---|---|---|---|
| 1 | 首页 · 默认 | `131:161` | `131:163` | (0, 40) | (0, 0) | 390×1475.375 | 现行默认。线上挑战邀请卡进度 Fill 232.7 / 358 ≈ 65%。接着练第二张卡在 374 可见宽内被裁切（行宽 572）。未改内容与尺寸。 |
| 2 | 首页 · 模块空态 | `131:372` | `131:374` | (430, 40) | (430, 0) | 390×1097.375 | 无「线上挑战」区（正确）。未改内容与尺寸。 |
| 3 | 首页 · 侧栏菜单 | `131:500` | `131:502` | (860, 40) | (860, 0) | 390×844 | 现行无底栏，导出未加底栏。未改内容与尺寸。 |
| 4 | 首页 · 邀请卡倒计时中途 | `202:227` | `202:229` | (1290, 40) | (1290, 0) | 390×1475.375 | 本轮补帧。复制默认后只改进度与标题。Fill **179 / 358 = 50%**（与默认 ≈65% 可区分）。CTA 仍为「接受邀约」+ 摇杆。深链：https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=202-227 |
| 5 | 首页 · 邀请卡倒计时打满 | `202:286` | `202:288` | (1720, 40) | (1720, 0) | 390×1475.375 | 本轮补帧。Fill **358 / 358 = 100%**，仍保留该卡与「线上挑战」区。CTA 仍为「接受邀约」+ 摇杆。深链：https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=202-286 |
| 6 | 首页 · 邀请卡倒计时消失 | `202:345` | `202:347` | (2150, 40) | (2150, 0) | 390×1254.375 | 本轮补帧。已去掉「线上挑战」整区（无空标题），下方「向好友发起 PK」等上移收紧；包装 390×1285.375，内屏 390×1254.375，FAB `y=1084.375`。表示超时后本卡消失、该区无卡则隐藏。深链：https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=202-345 |
| 7 | 首页 · 接着练第二张完整卡 | `202:404` | `202:406` | (2580, 40) | (2580, 0) | 390×1475.375 | 本轮补帧。接着练行 `Continue row` 改为 ABSOLUTE `x=-198`（572−374），第二张 `Card / Continue`（英语词汇 / 练习 · 词汇，280×80）完整落入 374 可见宽（可见区间左 94 至右 374）。未改卡尺寸，未把两张完整卡硬塞进一屏。深链：https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=202-404 |

## 核对

- 7 个内屏一次纳入同一份 composition，官方服务一次 POST `/api/composition` 生成完整包，不是手写拼 HTML/CSS，也不是覆盖写出的新用户流程包。
- 导出 HTML 可见：`接受邀约` ×4（默认 / 中途 / 打满 / 接着练第二张；消失帧无邀请卡）、`线上挑战` ×4（同上）、无 `Join game` / 无「应战」。进度条 Fill：默认与接着练 232.7px，中途 179px，打满 358px。接着练第二张帧 `continue-row` 为 `left-[-198px]`。
- 消失帧在 HTML 中位于 `left-[2150px] top-[0px] w-[390px]`，官方管线因主轴 AUTO 将高度写成 `height:auto`，FAB 仍在 `top-[1084.38px]`，无「线上挑战」标题或空区。
- 英雄区 Illustration / Study float 仍用现行帧位图 `fee2c25673144a8c1bc2932d290a132de415697c` 与字样 `f11531856037986e6a614d743e06c457965813d9`（t523 时代），未同步 t532 黑板粉笔字探路稿。
- 本包不要求、亦未补：应战失败、离开再回来续走、「查看全部」落地、搜索键盘、问候/本周经验/考期/广场。

## 关键文件哈希（盒子交付目录与官方 output 一致）

- `index.html` 306890 字节  
  sha256 `ee07095912f399979608f1a47a9f4149b909d035d4d1961d92c7e1cd3858a898`  
  md5 `41da6363d4d12157c3cdd4fed7c63f0f`
- `styles.css` 7638 字节  
  sha256 `6f14f87e56d44db5b6b6b6f81183fe3eca57c0aeeb3136cdc07395886e0d099c`  
  md5 `88018a95b3b728b00011f37094b2e57a`
- `images/` 16 个文件，共 6510240 字节
- `svgs/` 88 个文件，共 29023 字节
- 包内上述文件合计约 6.85 MB（写出 FRAMES.md 后略增）

旧 output 备份中的新用户流程 `index.html` 仍为 403695 字节，md5 `e6aae9f3ffd6cf52253725b2279d31c5`。
