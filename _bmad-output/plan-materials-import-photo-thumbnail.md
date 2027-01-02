---
title: '导入第1步照片来源缩略图'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '944330ba50c29a29328bfafe14474302d2b9c214'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - 'figma-files/知识包详情学习材料-分层稿-20261227/frames/S12-导入第1步-照片.png'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/index.html'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/styles.css'
---

# 计划 · 导入第1步照片来源缩略图（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。依据产品经理PRD ask-lvp3ar。本次只改导入第 1 步里照片来源块的显示。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不提交计划，不改代码，不合 main，不部署，不打包，不做界面自测。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：fetch 后 origin/main 为 944330ba50c29a29328bfafe14474302d2b9c214，与上一笔相同，没有前进。主仓 checkout 仍在 main 的 3490cc01，且有未提交改动。看代码只用 git show origin/main，不改主仓检出，不提交，不清理这些改动。
- 范围：Android 和 iOS 导入第 1 步的照片来源块。PDF 来源保持 PDF 图标和文件名。笔记来源不在这次范围。不做鸿蒙。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。

## 设计确认状态

- 已确认（产品经理PRD ask-lvp3ar）：对照分层稿 S12，照片来源块是该照片的缩略图，右上有关闭，块内不显示文件名。PDF 来源仍是 PDF 图标和文件名。
- Bridge 核对，样式源以 Bridge HTML 为准，没有调用 Figma Dev，也没有用截图估样式。
  - S12 在 index.html 第 14453–14830 行，帧宽 390px。
  - 照片块 .photothumb 在第 14786–14788 行：left:16px; top:598px; width:98px; height:98px; rounded-[22px]；background-size:cover；background-position:center。背景图是 images/121560e786992028b35a1efb4c2272f3e8343a10.png，像素尺寸 98×98，内容是照片本身。
  - 关闭在右上：.thumbclose 第 14790–14791 行，left:78px; top:606px; width:28px; height:28px。
  - S12 这一段没有照片文件名文字。加号块 .plustile 第 14808–14809 行，left:122px; top:598px; width:95px; height:98px。导入按钮第 14820–14821 行。
  - S13 PDF 帧从第 14831 行开始。PDF 块保留图标和文件名：.pdfname 第 15214 行，文字为 juneyaoairs eat-1.pdf。
- 锁住，不要改：
  - 来源块右上关闭的删除行为。
  - 加号继续添加的现有行为。
  - 「导入」按钮进入「保存题卡到」的现有行为。
  - PDF 来源的 PDF 图标和文件名。
  - 笔记来源块。
  - 上传、生成、接口和后端。
  - 鸿蒙。

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 导入第 1 步的照片来源显示成通用导入图标，下方还有文件名。华为 0.1.134 上照片 mmexport1798807475584.jpg 就是这样。S12 要求照片来源块显示这张照片的缩略图，块内没有文件名。

**Approach:** Android 和 iOS 在导入第 1 步，对照片来源用已经读入的图片字节生成缩略图，铺满现有 98×98 来源块，并去掉块内文件名。PDF 和笔记来源保持现状。关闭、加号和导入按钮不改。

## Boundaries & Constraints

**Always:**

- 照片来源块显示这张照片自己的缩略图，铺满现有来源块，按 cover 居中裁切，圆角沿用现有 22。
- 照片来源块内不显示文件名。右上关闭仍在。
- PDF 来源仍显示 PDF 图标和文件名。
- 相册、拍照、从文件选择得到的照片来源都按这个显示。

**Never:**

- 不把 PDF 改成照片缩略图。
- 不改笔记来源。
- 不改关闭、加号和导入按钮的现有行为。
- 不改上传内容和文件名数据。文件名仍可留在来源数据里，只是照片块不显示。
- 不改鸿蒙。

</frozen-after-approval>

## 现状原因

- Android apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt 第 582–589 行：导入第 1 步遍历 sources。kind 为 pdf 时用 pdf-icon，kind 为 note 时用 ill-notes，其余走 else，照片因此用 BridgeImage("ill-import")，尺寸 36。第 588 行无论哪种来源都显示 Text(source.name)。照片从相册读取时，第 360–364 行把 DISPLAY_NAME 存进 name，所以块内出现 mmexport1798807475584.jpg。拍照得到的照片 name 是「照片」（第 370 行）。
- 照片字节已经在 ImportSource.bytes 里（第 79–85、357–364、366–371 行），不需要为缩略图再读文件或发请求。
- iOS apps/ios/Qlutch/Home/MaterialsImportFlow.swift 第 534–539 行同样处理：pdf 用 pdf-icon，note 用 ill-notes，其余用 ill-import，并且总是显示 source.name。相册照片的文件名来自 photoDisplayName（第 682–692 行）。拍照照片的 name 是「照片」（第 389 行）。字节在 ImportSourceItem.bytes（第 9–15 行）。
- 已有截图只读查看，没有操作真机：
  - cont18/album_step1.png 与 album_step1.xml：1 个来源，照片块是笔形导入图标，下方文件名 mmexport1798807475584.jpg。
  - cont36/s12/step1.png 与 step1.xml：2 个来源。PDF 块是 PDF 图标和 qlutch-blank-fail.pdf。照片块仍是导入图标和 mmexport1798807475584.jpg。
- 分层稿 S12 的照片块是照片缩略图，没有文件名。

## 计划要点

- 只改两端导入第 1 步的来源块渲染。
- 照片来源：用 source.bytes 解码成图片，铺满现有 98 × scale 的方块，ContentScale / scaledToFill 居中裁切，沿用块的圆角裁切。不显示 source.name。
- Android 可用 BitmapFactory 从字节解码。iOS 可用 UIImage(data:)。解码时按图片方向显示，避免缩略图横竖颠倒。可以缩小解码尺寸，但显示结果仍是这张照片。
- 关闭按钮仍叠在块的右上，点击仍删除该来源。
- PDF 分支不改。笔记分支不改。
- 照片读取失败、没有加入来源时，保持现有表现：不新增来源块。
- 来源已经加入，但字节无法解码成图片时：保留这个照片来源，块内不显示文件名，也不改回通用导入图标；块保持现有浅色底，右上关闭仍可删除。不新增失败文案。导入按钮仍按是否还有来源决定能否点击。

## 用户路径

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 打开导入，尚未选择来源 | 打开已有知识包详情 →「学习材料」→「添加导入」。有内容页和空状态都进入同一个导入流程。空状态另有「添加 PDF」，见 P05。 | 已登录，已进入一个知识包。没有进入知识包时，不从这里打开该导入流程。 | 打开导入半弹框时，现有请求 GET /v1/knowledge/deck-targets 获取可选卡组。此时还没有来源块。 | 显示魔法导入选项：「拍摄你的笔记」、PDF、粘贴笔记。不显示导入第 1 步的来源块。 | 卡组目标加载失败沿用现有表现。没有选择来源，不出现照片来源块。 |
| P02 | 从相册选照片进入导入第 1 步 | P01 点「拍摄你的笔记」，再点「相册」，选一张照片。 | 已登录，已进入知识包。相册选择器可用。 | 选择照片只在本地读取图片字节，不发上传请求。 | 进入导入第 1 步。照片来源块显示这张照片的缩略图，右上有关闭，块内没有文件名。旁边是加号，下方是「导入」。 | 取消相册选择：不新增来源，停在选择前的界面。读取失败：不新增来源，不出现照片来源块。已加入但无法生成缩略图：见 P09。 |
| P03 | 从拍照进入导入第 1 步 | P01 点「拍摄你的笔记」，再点「拍照」，拍一张。代码里存在这个入口：Android 第 366–371、611、624 行；iOS 第 387–390、567、579 行。 | 已登录，已进入知识包。设备有相机，或系统允许使用相机。 | 拍照结果在本地转成 JPEG 字节，不发上传请求。 | 进入导入第 1 步。照片来源块显示刚拍照片的缩略图，块内没有「照片」或其他文件名。 | 取消拍照：不新增来源。没有得到图片：不新增来源。已加入但无法生成缩略图：见 P09。 |
| P04 | 从文件选择照片进入导入第 1 步 | P01 点「拍摄你的笔记」，再点「从文件选择」，选一张图片。代码里存在这个入口：Android imageFile，第 375–377、613、626 行；iOS showImageFile，第 392–393、569、581 行。 | 已登录，已进入知识包。 | 只在本地读取文件字节，不发上传请求。 | 进入导入第 1 步。该图片来源按照片显示缩略图，块内没有文件名。 | 取消选择或读取失败：不新增来源。已加入但无法生成缩略图：见 P09。 |
| P05 | PDF 来源 | 魔法导入点「PDF」并选择 PDF；或空状态点「添加 PDF」，打开后直接进入 PDF 选择。 | 已登录，已进入知识包。 | 只在本地读取 PDF，不因来源块显示发请求。 | 进入导入第 1 步。PDF 来源块仍显示 PDF 图标和文件名，不改成照片缩略图。 | 取消选择或读取失败：不新增 PDF 来源。 |
| P06 | 多张照片，以及照片和 PDF 同时存在 | 已在导入第 1 步，点加号，再通过拍照、相册或从文件选择加入照片。也可以先有 PDF，再加入照片。相册和文件选择每次选一张。 | 导入第 1 步已有至少一个来源。 | 继续添加只在本地读取，不发上传请求。 | 每个照片来源块都显示各自照片的缩略图，块内没有文件名。PDF 来源块仍是 PDF 图标和文件名。来源较多时仍可横向滚动。cont36 的两个来源中，PDF 保持现状，照片改为缩略图。 | 取消继续添加：已有来源不变。新照片读取失败：不加入这一张，已有来源不变。 |
| P07 | 删除照片 | 在照片来源块右上点关闭。 | 导入第 1 步显示该照片来源。 | 删除不发请求。 | 该照片来源从列表移除，其余来源保持各自显示。删光后仍停在导入第 1 步，来源数为 0，「导入」不可用。这是现有行为，不改。 | 删除本身没有请求失败。 |
| P08 | 加号继续添加，以及点「导入」 | 在导入第 1 步点加号；或点「导入」。 | 加号：已在导入第 1 步。导入：至少有一个来源。 | 点加号和点「导入」本身不发上传请求。点「导入」进入「保存题卡到」。之后保存才走现有上传请求。 | 最后一个来源是照片时，加号打开「拍照」「相册」「从文件选择」。最后一个来源不是照片时，加号回到魔法导入选项。点「导入」进入现有「保存题卡到」。这些行为不变。 | 没有来源时，「导入」不可用。保存失败沿用现有 toast「生成失败」，不在这次修改。 |
| P09 | 照片已加入，但无法生成缩略图 | 照片字节已经作为来源加入导入第 1 步，但无法解码成图片。 | 该来源 kind 为 photo。 | 不发请求。 | 能解码时见 P02–P04。 | 保留这个照片来源。块内不显示文件名，不显示通用导入图标，块保持现有浅色底。右上关闭仍可删除。不新增失败文案。「导入」仍可点。 |
| P10 | 笔记来源，明确排除 | 「添加笔记」，或魔法导入里的「粘贴笔记」，继续后进入导入第 1 步。 | 已登录，已进入知识包。 | 粘贴笔记本身不因本次显示发请求。 | 笔记来源块保持现状，不改成照片缩略图，也不按本次要求去掉它的现有文字。 | 笔记流程的现有失败表现不变。 |
| P11 | 关闭导入第 1 步 | 点导入第 1 步左上或右上的关闭。 | 导入第 1 步可见。 | 关闭不发请求。 | 关闭导入流程，回到学习材料。关闭行为不变。 | 关闭没有请求失败。 |

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt -- 要改。导入第 1 步来源块第 579–617 行。照片落入 else，第 587 行 ill-import，第 588 行显示文件名。相册读取第 372–374、360–364 行。拍照第 366–371 行。从文件选择第 375–377 行。关闭第 590–597 行、加号第 600–606 行、导入第 617 行不改行为。
- apps/ios/Qlutch/Home/MaterialsImportFlow.swift -- 要改。stepPane 第 530–573 行。照片落入 ill-import，第 537–539 行显示文件名。相册第 377–385、682–692 行。拍照第 387–390 行。从文件选择第 392–393 行。关闭第 545–553 行、加号第 556–562 行、导入第 572 行不改行为。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt -- 第 488–502、704 行导入入口。只读。
- apps/ios/Qlutch/Home/MaterialsLibrary.swift -- 第 156–169、319–323 行导入入口。只读。
- figma-files/知识包详情学习材料-分层稿-20261227/code/index.html -- S12 第 14453–14830 行，照片块第 14786–14788 行。S13 PDF 文件名第 15214 行。只读。

## Tasks & Acceptance

**Execution:**

- [ ] 产品经理核对通过后，从基线 944330ba50c29a29328bfafe14474302d2b9c214 建独立分支或 worktree，先把计划单独提交为 _bmad-output/plan-materials-import-photo-thumbnail.md，确认该提交只含计划。然后才改代码。不动主仓的未提交改动。
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt -- 照片来源块改为这张照片的缩略图，不显示文件名。
- [ ] apps/ios/Qlutch/Home/MaterialsImportFlow.swift -- 同样修改照片来源块。
- [ ] 实现后停在 built，本地提交，交产品评审。评审通过前不合 main、不部署、不打包。

**Acceptance Criteria:**

- WHEN 导入第 1 步显示照片来源, the system shall 在该来源块显示这张照片的缩略图，而不是通用导入图标。
- WHEN 导入第 1 步显示照片来源, the system shall 不在该来源块内显示文件名，右上关闭仍在。
- WHEN 导入第 1 步显示 PDF 来源, the system shall 仍显示 PDF 图标和文件名。
- WHEN 用户点来源块关闭、加号或「导入」, the system shall 保持现有行为。
- WHEN 照片来源已经加入但无法生成缩略图, the system shall 保留该来源，不显示文件名，也不改回通用导入图标。
- WHEN 导入第 1 步显示笔记来源, the system shall 保持现状。

## Design Notes

- 缩略图铺满现有来源块，对应 Bridge 的 background-size:cover 和居中。不把 Bridge 的绝对定位搬进代码。
- 文件名继续保存在来源数据中，只是照片块不画出来。生成失败弹框对照片来源本来就不使用文件名，这次不改那条逻辑。

## Verification

- Android：在 apps/android 运行 ./gradlew :app:compileDebugKotlin，编译通过。
- iOS：编译 iOS 工程通过。
- 编译产物放到 ~/Library/Caches/qlutch-build，结束后删除本次产生的目录。
- 检查差异只在两端导入第 1 步的照片来源显示。确认 PDF、笔记、关闭、加号和导入按钮的行为没有变化。
- 不做界面自测、模拟器或真机截图。界面由辉手动测试。

## 评审

结论：通过。
必改：无。
建议：无。

## Implementation Notes

- 计划提交 218db490b4eca81faf3dee42370860723b93a4d4，父提交 944330ba50c29a29328bfafe14474302d2b9c214，只含 _bmad-output/plan-materials-import-photo-thumbnail.md，md5 70558785c9fbadf1d5933932e7d04341。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt：导入第 1 步 kind 为 photo 的来源块，用已读入的 source.bytes 解码缩略图。解码按最长边约 512 降采样，并按 EXIF 方向旋转或翻转。缩略图铺满现有 98 来源块，ContentScale.Crop 居中裁切。照片块不显示文件名。无法解码或字节为空时不画图，也不改回通用导入图标，块保持现有浅色底，来源仍保留。右上关闭仍叠在块上。PDF 和笔记仍走原来的图标和文件名。
- apps/ios/Qlutch/Home/MaterialsImportFlow.swift：导入第 1 步 kind 为 photo 的来源块，用 UIImage(data: source.bytes) 显示已读入的照片。scaledToFill 铺满现有 98 来源块并 clipped，居中裁切。照片块不显示文件名。无法解码时用透明占位，不显示文件名，也不改回通用导入图标，块保持现有浅色底，来源仍保留。右上关闭未改。PDF 和笔记仍走原来的图标和文件名。
- 关闭、加号和导入按钮未改。
- Android ./gradlew :app:compileDebugKotlin 通过。iOS xcodebuild Debug 模拟器编译通过。构建产物放在 ~/Library/Caches/qlutch-build/import-photo-thumbnail-20270102，结束后删除。未做界面自测。
- 停在 built，待产品评审。未推送，未合 main，未部署，未打包。
- 评审栏仍空。


## Plan Change Log

- 2027-01-02 新草稿。依据产品经理PRD ask-lvp3ar。代码基线 origin/main 944330ba50c29a29328bfafe14474302d2b9c214。只写仓库外草稿，未提交，未改代码。评审栏留空。
- 2027-01-02 产品经理PRD ask-z5dx6y 核对通过。计划单独提交。实现完成，状态改为 built。评审栏留空。
