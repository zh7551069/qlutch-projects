---
title: '导入第1步标题行与弹层高度'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '3dce235ee4693360eb311fb5ca38102b786cf305'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - 'figma-files/知识包详情学习材料-分层稿-20261227/frames/S12-导入第1步-照片.png'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/frames/S13-导入第1步-PDF.png'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/index.html'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/styles.css'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收清单 · 知识包详情学习材料（2027-01-01）.md'
---

# 计划 · 导入第1步标题行与弹层高度（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。依据产品经理PRD ask-vgr5lb。本次只规划导入第 1 步的标题行，以及这一步弹层的位置、高度和纵向间距。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不提交计划，不改代码，不合 main，不部署，不打包，不做界面自测。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：fetch 后 origin/main 为 3dce235ee4693360eb311fb5ca38102b786cf305，与上一笔相同，没有前进。主仓 checkout 仍在 main 的 3490cc01，且有未提交改动。看代码只用 git show origin/main，不改主仓检出，不提交，不清理这些改动。
- 范围：Android 和 iOS 导入第 1 步。照片、PDF、笔记来源，以及来源删光后仍停在第 1 步的状态，共用这一行标题和这一层弹层。不做鸿蒙。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。

## 设计确认状态

- 已确认（产品经理PRD ask-vgr5lb）：华为 0.1.135 上，照片来源已是缩略图，PDF 仍是图标加文件名。同一屏标题行和弹层高度与 S12、S13 不一致。
- 清单 F18 路径：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收清单 · 知识包详情学习材料（2027-01-01）.md，第 441–466 行，「F18 导入第 1 步」。结构写明：底部贴底弹层。标题居中，左侧魔法棒，右上关闭。中间是来源缩略图和加号块。底部「导入」。尺寸写明弹层 @0,506，390×336，导入按钮 @16,736，358×50，关闭圆 42×42。照片对照 S12，PDF 对照 S13，笔记来源对照 S15。
- 清单截图：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料验收截图（2027-01-01）/F18-导入第1步-PDF.png。
- 真机记录：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md 的 cont37。照片 /Users/zenghui/qlutch-device-review/materials-accept-20270101/cont37/step1.png，PDF /Users/zenghui/qlutch-device-review/materials-accept-20270101/cont37/pdf_step1.png。
- Bridge 核对，样式源以 Bridge HTML 为准，没有调用 Figma Dev，也没有用截图估样式。Bridge 文件在主仓工作区，未跟踪，只读。
  - S12 在 index.html 第 14453–14830 行，帧宽 390，帧高 844。
  - 弹层 .sheet 第 14691 行：left:0; top:506px; width:390px; height:336px; 背景 #FFFFFF；顶角 28。弹层底边是 842。
  - 魔法棒 .wand 第 14742 行：left:112px; top:534px; width:24px; height:24px。相对弹层顶边 28，相对弹层左边 112。
  - 标题 .sheettitle 第 14763–14766 行：left:142px; top:534px；Inter Bold 18；文字 Importing 1 source。与魔法棒间距 142-112-24=6。实现文案仍用「正在导入 n 个来源」，不改成英文。
  - 右上关闭圆 .closecircle：left:333px; top:524px; width:42px; height:42px。相对弹层顶边 18，右边距 390-333-42=15。关闭叉在圆内。
  - 照片块 .photothumb 第 14786–14788 行：left:16px; top:598px; width:98px; height:98px。相对弹层顶边 92。
  - 缩略图关闭 .thumbclose 第 14790–14791 行：left:78px; top:606px; width:28px; height:28px。相对照片块 left 62、top 8。
  - 缩略图关闭叉 .thumbclosex：外框 14×14，内部图形约 9.6×9.6。
  - 加号块 .plustile 第 14808–14809 行：left:122px; top:598px; width:95px; height:98px。
  - 导入按钮第 14820–14821 行：left:16px; top:736px; width:358px; height:50px。按钮底边 786。来源块底边 696，到按钮顶边 40。按钮底边到弹层底边 842-786=56。按钮底边到画板底 844-786=58。
  - S13 第 14831–15220 行。弹层同样 left:0; top:506px; width:390px; height:336px。魔法棒 left:112px; top:534px。标题 left:142px; top:534px。关闭圆 left:333px; top:524px; 42×42。导入按钮同样 @16,736，358×50。PDF 块仍是 PDF 图标和文件名。
  - S15 笔记来源第 15221–15592 行。弹层同样 @0,506，390×336，标题行同样是左侧魔法棒、居中标题、右上关闭圆。笔记块高度是 132，顶边 556，和照片、PDF 的 98 高、顶边 598 不同。
  - S14 来源删光第 22867–23222 行。弹层同样 @0,506，390×336，标题行结构相同。
- 锁住，不要改：
  - 照片来源缩略图、块内不显示文件名、右上关闭仍删除该来源。
  - PDF 来源的 PDF 图标和文件名。
  - 笔记来源块的现有内容和尺寸。
  - 加号继续添加的现有行为。
  - 「导入」进入「保存题卡到」的现有行为。
  - 上传、生成、接口和后端。
  - 鸿蒙。
  - BridgeSheetHeader 的默认左侧关闭，以及其他调用方。

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 导入第 1 步标题行左侧是没有圆底的关闭叉，没有魔法棒，右侧没有关闭。弹层按内容收成贴底矮卡，顶边偏低、高度偏矮，来源块到按钮、按钮到底边的间距都小于 S12、S13。

**Approach:** Android 和 iOS 只改导入第 1 步这一行：标题居中，左侧魔法棒，右上关闭圆钮，关闭仍取消导入。第 1 步在未展开照片加号菜单时，弹层固定为稿面高度 336×scale，贴底，使顶边回到相对底部的稿面位置。纵向间距按 S12、S13。照片缩略图和 PDF 图标加文件名保持现状。缩略图关闭的相对位置和关闭叉外框这次不一起改。

## Boundaries & Constraints

**Always:**

- 导入第 1 步标题居中，左侧魔法棒，右上关闭圆钮。关闭圆 42×scale。
- 标题文案保持「正在导入 n 个来源」。
- 未展开照片加号菜单时，弹层高度 336×scale，贴屏幕底，顶角沿用 28。
- 照片和 PDF 的纵向间距按 S12、S13：来源块底边到导入按钮 40，导入按钮底边到弹层底边 56。
- 照片来源仍是缩略图且无文件名。PDF 仍是 PDF 图标和文件名。
- 右上关闭仍关闭导入流程。来源块上的关闭仍只删除该来源。

**Never:**

- 不改 BridgeSheetHeader 的默认结构，不改它的其他调用方。
- 不改照片缩略图本身，不改缩略图关闭相对块的位置，不改缩略图关闭叉外框。
- 不把 PDF 或笔记来源改成照片缩略图。
- 不改笔记来源块的尺寸。
- 不改加号、导入按钮的行为。
- 不改鸿蒙。
- 本轮不提交，不改代码。

</frozen-after-approval>

## 现状原因

- 标题行。Android apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt 第 623 行，导入第 1 步调用 BridgeSheetHeader("正在导入 " + sources.size + " 个来源", scale, onClose)，没有传 leading，也没有传 trailing。iOS apps/ios/Qlutch/Home/MaterialsImportFlow.swift 第 531 行同样调用 BridgeSheetHeader，标题为「正在导入 n 个来源」。
- Android BridgeSheetHeader 在 MaterialsBridgeUi.kt 第 329–348 行。默认 leading = "close"，左侧放 BridgeCircleButton，标题居中占中间，右侧在没有 trailing 时放 42 的空白。iOS BridgeSheetHeader 在 MaterialsBridgeUI.swift 第 212–224 行，同样默认左侧 close，右侧透明占位 42×42。
- 左侧关闭看起来没有圆底，是因为 BridgeCircleButton 在 icon 为 close 时把背景设成透明。Android 第 88–95 行，关闭圆尺寸 36，背景 Transparent。iOS 第 59 行，close 的背景是 Color.clear。所以左侧是没有圆底的关闭叉。
- 魔法导入标题行已经是目标结构：居中组里有 mi-wand，右侧是 42 关闭圆。Android MagicImportTitleRow 第 703–726 行，iOS 第 612–633 行。导入第 1 步没有用这一行，而是用了默认 BridgeSheetHeader。
- 弹层高度。Android 第 436 行把 step1 的 sheetTop 设为 506，但第 464–466 行只有魔法导入三行态使用固定高度。step1 走 heightIn(max = maxSheetHeight)，第 440–441 行写明内容短时贴底矮卡。第 472 行上下内边距 16，第 476 行纵向间距 12。
- iOS 第 325 行 step1 的 sheetTop 也是 506。第 352–365 行非魔法导入态不固定高度，内容短时贴底。第 331 行纵向间距 12，第 348–349 行上内边距 16、下内边距 24。
- 因此 sheetTop 506 只是最大高度上限，不是实际顶边。内容高度约为：上内边距 + 标题行 42 + 间距 12 + 来源块 98 + 间距 12 + 按钮 50 + 下内边距。Android 下内边距 16，合计约 246，和华为实测高度约 246.7、顶边约 595.2 一致。按钮底边到屏幕底约 16.1，对应 Android 下内边距 16。来源块底到按钮约 12.1，对应纵向间距 12。iOS 下内边距是 24，没有这次华为实测，但同样是内容撑高的矮卡。
- 照片缩略图关闭。Android 第 645–650 行，关闭叠在右上，padding 6，圆 28，叉 12。iOS stepPane 同样 padding 6、圆 28、叉 12。稿面相对照片块 left 62、top 8，对应内边距 8。实测相对 left 约 64.4、top 约 5.9，关闭叉外框约 11.1，稿面叉约 10。

## 计划要点

- 标题行只改导入第 1 步。不要改 BridgeSheetHeader 的默认左侧关闭。在两端导入流程里为第 1 步单独画标题行，结构参考已有 MagicImportTitleRow：中间是魔法棒加标题，右侧是 42 关闭圆钮。魔法棒用已有 mi-wand，尺寸 24。标题用 Bold 18，文案仍是「正在导入 n 个来源」。魔法棒在标题左侧，间距 6。这一组在标题行内居中。右侧关闭圆按 S12：圆 42，距弹层顶 18，右边距约 15。点击右侧关闭仍执行现有 onClose，取消导入。左侧不再放关闭叉。魔法棒只是装饰，不承担关闭。
- 其他 BridgeSheetHeader 调用方不改，因为它们的稿面不是「左侧魔法棒、右上关闭圆」这一结构，或者不在这次范围：
  - Android / iOS 导入流程「选择卡组」。
  - Android / iOS 导入流程「从笔记导入」。这是粘贴页，不是导入第 1 步。
  - Android / iOS 学习材料「选择卡组」「添加子卡组」「编辑」「移动题卡」「删除题卡」。
- 弹层只在 stage == "step1" 且照片加号菜单未展开时，改为固定高度 336 × scale，贴底。不要再用内容高度决定弹层高度。这样在 844 高的稿面比例下，顶边回到 506。屏幕更高或更矮时，弹层仍贴底，高度仍是 336×scale，不按屏幕高度把 506 当成绝对顶边。
- 纵向间距按 S12、S13，只约束照片和 PDF 这一行来源为 98 高的情况：
  - 标题行关闭圆顶边距弹层顶边 18。
  - 来源块顶边距弹层顶边 92。
  - 来源块底边到导入按钮顶边 40。
  - 导入按钮高 50。
  - 导入按钮底边到弹层底边 56。画板高 844，弹层底边 842，所以按钮底边到画板底是 58。实现按弹层内部计算，用 56，不把 58 再加进弹层内部。
- 笔记来源共用这一标题行和这一弹层外框，所以标题行和 336 高度同样适用。笔记块在实现里仍是现有 98 高，不改成 S15 的 132，也不为笔记块单独改内部间距。
- 来源删光后仍在第 1 步，标题为「正在导入 0 个来源」，同一标题行和同一弹层高度。
- 照片来源点加号后，photoMenu 为真，选项「拍照」「相册」「从文件选择」出现在同一弹层里。这时现有 sheetTop 是 417。固定 336 会裁掉这些选项。照片菜单展开时，不套用 336 固定高度，保持现有可增高的贴底行为，选项仍能看见。菜单收起后回到 336。
- 缩略图关闭两项这次不一起改。理由：本次范围是标题行和弹层高度、纵向间距。cont37 已确认照片来源是缩略图、块内没有文件名、右上有关闭。关闭圆实测约 27.9×27.9，稿面 28×28，已经对上。相对位置差约 2，关闭叉外框差约 1，是来源块内部的小偏差，不是标题行或弹层高度造成的。S13 的 PDF 关闭 top 是 608，相对 PDF 块顶边 598 为 10，和照片关闭的相对 top 8 也不相同，不宜顺手统一。保持现状，避免把已通过的缩略图显示再改一遍。

## 用户路径

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 打开导入，尚未选择来源 | 打开已有知识包详情 →「学习材料」→「添加导入」。有内容页和空状态都进入同一个导入流程。 | 已登录，已进入一个知识包。 | 打开导入半弹框时，现有请求 GET /v1/knowledge/deck-targets 获取可选卡组。此时还不是第 1 步。 | 显示魔法导入。这一屏的标题行不在本次修改范围。 | 卡组目标加载失败沿用现有表现。 |
| P02 | 照片进入导入第 1 步 | P01 点「拍摄你的笔记」，再经拍照、相册或从文件选择加入照片。 | 已登录，已进入知识包。 | 选择照片只在本地读取字节，不因标题行或弹层高度发请求。 | 进入导入第 1 步。标题居中，左侧魔法棒，右上关闭圆钮。弹层为稿面高度，贴底。照片来源仍是这张照片的缩略图，块内没有文件名，右上有关闭。 | 取消选择或读取失败：不新增来源，不进入新的来源块。已加入但无法解码时，仍保留照片来源和浅色底，不显示文件名，不改回通用导入图标。标题行和弹层高度仍按本次方案。 |
| P03 | PDF 进入导入第 1 步 | 魔法导入点「PDF」并选择 PDF；或空状态点「添加 PDF」。 | 已登录，已进入知识包。 | 只在本地读取 PDF，不因显示发请求。 | 进入导入第 1 步。标题行和弹层与照片第 1 步相同。PDF 来源块仍是 PDF 图标和文件名，右上有关闭。 | 取消选择或读取失败：不新增 PDF 来源。 |
| P04 | 笔记来源进入导入第 1 步 | 「粘贴笔记」或添加笔记，继续后进入导入第 1 步。 | 已登录，已进入知识包。 | 粘贴本身不因本次显示发请求。 | 笔记来源和照片、PDF 共用第 1 步标题行和弹层，所以标题居中，左侧魔法棒，右上关闭圆钮，弹层高度同为 336×scale。笔记来源块保持现有笔记图和名称，不改块的尺寸。 | 没有可贴内容时，继续不可用，不进入第 1 步。沿用现有表现。 |
| P05 | 关闭导入第 1 步 | 点标题行右上关闭圆钮。 | 导入第 1 步可见。 | 关闭不发请求。 | 关闭导入流程，回到学习材料。再次进入不保留刚才的来源。关闭从左侧改到右上，取消行为不变。 | 关闭没有请求失败。 |
| P06 | 点来源块上的关闭 | 点照片、PDF 或笔记来源块右上的关闭。 | 导入第 1 步显示该来源。 | 删除不发请求。 | 该来源移除。照片缩略图关闭的相对位置和叉的外框保持现状。删光后仍停在第 1 步，标题「正在导入 0 个来源」，标题行和弹层高度不变，「导入」不可点。 | 删除本身没有请求失败。 |
| P07 | 点加号 | 在导入第 1 步点加号。 | 已在导入第 1 步。 | 点加号本身不发上传请求。 | 最后一个来源是照片时，打开「拍照」「相册」「从文件选择」。菜单展开期间弹层可以高于 336，以便选项可见。最后一个来源是 PDF 或笔记，或来源已删光时，加号回到魔法导入选项。加号行为不变。 | 取消继续添加：已有来源不变。 |
| P08 | 点「导入」 | 在导入第 1 步点「导入」。 | 至少有一个来源。 | 点「导入」本身不发上传请求。进入「保存题卡到」。之后保存才走现有上传。 | 进入现有「保存题卡到」。按钮行为不变。按钮在弹层内的纵向位置按 S12、S13。 | 没有来源时，「导入」不可点。保存失败沿用现有表现，不在这次修改。 |

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt — 要改。第 623 行第 1 步标题调用 BridgeSheetHeader。第 436 行 sheetTop 506。第 456–476 行 step1 不是固定高度，上下内边距 16，间距 12。第 622–672 行第 1 步内容。第 645–650 行来源块关闭，padding 6，这次不改。第 703–726 行 MagicImportTitleRow 可参考，不改魔法导入本身。
- apps/ios/Qlutch/Home/MaterialsImportFlow.swift — 要改。第 531 行第 1 步标题。第 325 行 sheetTop 506。第 331、348–365 行间距 12、上 16、下 24，内容自适应高度。stepPane 第 530 行起。来源块关闭 padding 6，这次不改。第 612–633 行 MagicImportTitleRow 可参考。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt — BridgeSheetHeader 第 329–348 行，BridgeCircleButton 第 79–95 行。只读，不改默认。
- apps/ios/Qlutch/Home/MaterialsBridgeUI.swift — BridgeSheetHeader 第 212–224 行，BridgeCircleButton 第 34–63 行。只读，不改默认。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt — BridgeSheetHeader 调用：第 875、912、954、1058、1076、1101、1120 行。只读，不改。
- apps/ios/Qlutch/Home/MaterialsLibrary.swift — BridgeSheetHeader 调用：第 490、518、548、623、640、670、688 行。只读，不改。
- 导入流程里另外两处 BridgeSheetHeader：Android 第 525 行「选择卡组」、第 607 行「从笔记导入」；iOS 第 477 行「选择卡组」、第 511 行「从笔记导入」。只读，不改。
- figma-files/知识包详情学习材料-分层稿-20261227/code/index.html — S12、S13、S15、S14。只读。

## Tasks & Acceptance

**Execution:**

- [ ] 产品经理核对通过后，从基线 3dce235ee4693360eb311fb5ca38102b786cf305 建独立分支或 worktree，先把计划单独提交为 _bmad-output/plan-materials-import-step-header-height.md，确认该提交只含计划。然后才改代码。不动主仓的未提交改动。
- [ ] Android 导入第 1 步标题行改为居中标题、左侧魔法棒、右上关闭圆钮。
- [ ] iOS 导入第 1 步标题行做同样修改。
- [ ] Android 和 iOS 在第 1 步且照片加号菜单未展开时，弹层固定高度 336×scale 并贴底，纵向间距按 S12、S13。
- [ ] 实现后停在 built，本地提交，交产品评审。评审通过前不合 main、不部署、不打包。

**Acceptance Criteria:**

- WHEN 导入第 1 步显示, the system shall 标题居中，左侧魔法棒，右上关闭圆钮。
- WHEN 导入第 1 步显示且照片加号菜单未展开, the system shall 弹层位置和高度回到稿面 @0,506，390×336，纵向间距按 S12、S13。
- WHEN 导入第 1 步显示照片来源, the system shall 仍显示该照片缩略图，且不显示文件名。
- WHEN 导入第 1 步显示 PDF 来源, the system shall 仍显示 PDF 图标和文件名。
- WHEN 导入第 1 步显示笔记来源, the system shall 使用同一标题行和同一弹层外框，笔记来源块保持现状。
- WHEN 用户点第 1 步右上关闭, the system shall 取消导入，行为与现在的关闭相同。
- WHEN 用户点来源块关闭、加号或「导入」, the system shall 保持现有行为。
- WHEN 其他弹层使用 BridgeSheetHeader, the system shall 保持原来的左侧关闭。

## Design Notes

- 不把 Bridge 的绝对定位逐项搬进代码。用贴底固定高度和纵向间距还原 336 高弹层。
- 尺寸乘一次 scale。scale 为 min(内容宽, 430) / 390。
- 标题行可参考 MagicImportTitleRow 的魔法棒、居中组和右侧关闭圆，但文案是「正在导入 n 个来源」，并且只用于第 1 步。

## Verification

- Android：在 apps/android 运行 ./gradlew :app:compileDebugKotlin，编译通过。
- iOS：编译 iOS 工程通过。
- 编译产物放到 ~/Library/Caches/qlutch-build，结束后删除本次产生的目录。
- 检查差异只在两端导入第 1 步的标题行和弹层高度。确认 BridgeSheetHeader 其他调用方、照片缩略图、PDF 图标和文件名、来源块关闭、加号和导入按钮没有被改掉。
- 不做界面自测、模拟器或真机截图。界面由辉手动测试。

## 评审

## Implementation Notes

- 计划提交 d660052391b80fa630cea67f73045c901a9cf821，父提交 3dce235ee4693360eb311fb5ca38102b786cf305，只含 _bmad-output/plan-materials-import-step-header-height.md，md5 683e67599c910ef50d844f7b94499ff1。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt：导入第 1 步改为 Step1TitleRow。标题居中，左侧 mi-wand，右侧 42 关闭圆钮，关闭仍调用 onClose。未展开照片加号菜单时，弹层固定高度 336×scale 并贴底，上内边距 18，下内边距 56，标题行下间距 32，来源块到导入按钮 40。照片加号菜单展开时不固定 336，沿用原来的贴底自适应。
- apps/ios/Qlutch/Home/MaterialsImportFlow.swift：同样增加 Step1TitleRow，并在第 1 步且照片加号菜单未展开时固定弹层高度 336×scale，上 18、下 56、标题到内容 32、来源块到按钮 40。菜单展开时不固定 336。
- BridgeSheetHeader 默认结构和其他调用方未改。缩略图关闭的相对位置和关闭叉外框未改。照片缩略图、PDF 图标和文件名、笔记来源块尺寸未改。
- Android ./gradlew :app:compileDebugKotlin 通过。iOS xcodebuild Debug 模拟器编译通过。构建产物放在 ~/Library/Caches/qlutch-build/import-step-header-height-20270102，结束后删除。未做界面自测。
- 停在 built，待产品评审。未推送，未合 main，未部署，未打包。
- 评审栏仍空。


## Plan Change Log

- 2027-01-02 新草稿。依据产品经理PRD ask-vgr5lb。代码基线 origin/main 3dce235ee4693360eb311fb5ca38102b786cf305。只写仓库外草稿，未提交，未改代码。评审栏留空。
- 2027-01-02 产品经理PRD ask-65nc5t 核对通过。计划单独提交。实现完成，状态改为 built。评审栏留空。
