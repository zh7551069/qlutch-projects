# 锁定说明 · qlutch高保真 · 新用户流程 8 步对稿 Bridge HTML（2026-11-29）

日期：2026-11-29 20:29 Asia/Shanghai  
产品线：Qlutch  
切片：新用户流程8步对稿-Bridge  
车道：U，phase A（只导出样式；不改 Figma 主稿，不写调研稿，不开 Cloud，不部署）  
Figma：https://www.figma.com/design/7r5a92UbzRTdFTuDaiM105?node-id=1-44  
授权：产品经理 PRD（切片 Owner）点名本包。辉在产品经理会话 widget 确认「按这个拆，已完成的 7 步账号不回拉，P03-6 新文案先不改」。本说明是导出交付说明，不改 D07 正文。

## 对照

- D07 `/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/锁定说明 · 新用户流程8步对稿与薄C（D07 · 2026-11-29）.md`，信封所记 md5 `d510a5d0f057af672430177e4c0cd3b7`（本刀未改正文）
- 先前官方 Bridge 管线范例（沿用，未手写拼 HTML/CSS）：`/workspace/qlutch-hifi-preview/锁定说明-qlutch高保真-首页-bridge-export-home-20261129.md`、`/workspace/qlutch-hifi-preview/锁定说明-qlutch高保真-bridge-export-onboarding-20261125.md`

## 锁住

1. 导出走官方 Figma Bridge 管线：use_figma 按插件 collect 逻辑收集 17 个内屏 composition，先备齐图片与 SVG，再 POST `/api/composition`。未手写拼 HTML/CSS，未调用 `get_design_context`，未读 `design/dev-cache`，未开 Cloud，未改 brand-spec，未改 Figma 主稿，未写入调研稿。
2. 收集的是内屏（电话界面），不是包装上的 Label。FRAMES.md 同时写包装 id 与内屏 id。composition `absOrigin` 为 `(0, 40)`，17 帧按紧凑三行放置，行距 915：第 1 行建档 8 步（昵称 + 选头像熊猫/滑动中/大象 + P03-1～6）；第 2 行两页权限；第 3 行 P04 五帧。
3. 本包覆盖范围仅上表 17 帧，不并入开屏/登录/注册，不并入刷题卡或导入全局弹框，不重出 2026-11-25 那份 30 屏完整包。
4. 权限两页与 P04 五帧按主稿去进度条导出；建档 8 步保留页内进度条。
5. P03-6 主按钮按主稿现状导出为「建档完成，去开权限（可跳过）」。辉确认 U 对稿先不改这句，本刀未改稿。该句仍为开放文案，未升锁。
6. 等待页仍为看书 2s 静帧 + GIF，未改成别的占位。
7. 已导出的首页包 `/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/home-20261129/` 与本机 `Figma-Bridge-main/output/` 均未覆盖。盒子官方服务 `output/` 在生成本包后已恢复为首页包。

## 开放

- P03-6 主按钮最终用词若后续升锁或改回旧句，须另开导出，不覆盖本目录文件。
- 本包未含开屏到验证码等前序帧；若全栈需要完整流程包，另开标签，不覆盖本目录。

## 落盘

- 写出前已备份盒子官方服务当时的首页包（`index.html` md5 `41da6363d4d12157c3cdd4fed7c63f0f`）至 `/workspace/Figma-Bridge/output-backup-before-onboarding-8step-20261129-20261129-202649/`
- 生成后已把 `/workspace/Figma-Bridge/output/` 恢复为同一份首页包，避免首页导出留在被覆盖状态
- 盒子交付目录：`/workspace/qlutch-hifi-preview/bridge-export-onboarding-8step-20261129/`（含 `index.html`、`styles.css`、`images/`、`svgs/`、`FRAMES.md`）
- 收集工作目录：`/workspace/qlutch-hifi-preview/_tmp-bridge-collect-onboarding-8step-20261129/`
- 本机信封目录：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/onboarding-8step-20261129/`
- 本机 `Figma-Bridge-main/output/` 与 `设计/bridge-export/home-20261129/` 未改写

关键文件（盒子交付目录）：

- `index.html` 138567 字节，sha256 `3a6b6866a1f6380910e169dede0e0cbd3dcb43cf2f1a93d5cbd2a2d61422e0b0`，md5 `39934c8b72a69ec673f11bab8581bdbe`
- `styles.css` 6806 字节，sha256 `6c2f53b1a68334028ee887cf25c751367ada3879be0992f3f4a248eedc5031f2`，md5 `c2e30fa208a91e6535a9395e8e319eb2`
- `images/` 9 个，共 7892782 字节；`svgs/` 36 个，共 11225 字节

## 标签

bridge-export-onboarding-8step-20261129。本文件：`/workspace/qlutch-hifi-preview/锁定说明-qlutch高保真-bridge-export-onboarding-8step-20261129.md`
