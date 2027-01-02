---
title: '生成题卡顶部弹框状态栏'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: 'c5b68ea4828cd4851948b964b989da68343ba3b3'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/frames/D12-顶部弹框-思考中.png'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/index.html'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/styles.css'
---

# 计划 · 生成题卡顶部弹框状态栏（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。依据产品经理PRD ask-qamzlc。本次只调整生成题卡顶部弹框相对状态栏的位置。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不提交计划，不改代码，不合 main，不部署，不打包，不推送。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：fetch 后 origin/main 为 c5b68ea4828cd4851948b964b989da68343ba3b3，与上一轮题卡标题合入后的 origin/main 相同，没有前进。主仓 checkout 仍在 3490cc01，且有未提交改动（Android 启动图标、figma-files/刷题卡/Gizmo-激励规则调研.md 等）。看代码只用 git show origin/main，不改主仓检出，不还原、不提交、不清理这些改动。
- 范围：思考中、生成成功、生成失败三种顶部弹框。只改 Android ImportResultHost 的顶部位置。iOS 已核对，不改。不做鸿蒙。
- 风险：low。只改一个全局弹框的纵向位置，三种状态和各页面上重新出现的这个弹框会一起下移；不改请求和交互。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。

## 设计确认状态

- 已确认（产品经理PRD ask-qamzlc）：对照分层稿 D12，弹框落在状态栏下方，状态栏完整露在弹框上方。
- Bridge 核对，样式源以 Bridge HTML 为准，没有调用 Figma Dev：
  - D12 四帧都在 index.html：思考中第 6971–7083 行，生成成功第 7084–7211 行，失败有文件名第 7212–7324 行，失败无文件名第 7325–7438 行。帧宽都是 390px。
  - 四帧的 .toast 都是 left:18px; top:42px; width:354px，圆角 24px。位置分别在第 7018、7131、7259、7372 行。D12 思考中截图的白色弹框也从 y=42 开始。
  - 四帧都没有单独标出状态栏高度的容器。可见的状态栏内容是 .statusicons：left:63px; top:16px; width:48px; height:13px（第 6974、7087、7215、7328 行），图标底边为 16+13=29px。图标底边到弹框顶边相距 13px。29px 是图标底边，不能写成状态栏高度。
  - S18、S19、S20（第 16049 行起）的弹框同样是 top:42px，状态栏图标同样是 top:16px、height:13px。
  - styles.css 没有给 D12 弹框或状态栏另定纵向位置。.fr-1lkbmz（第 4984–4986 行）只定义帧背景。因此 42px 是 D12 从稿面顶部量起的弹框位置；真机状态栏的实际高度取系统 inset。
- 锁住，不要改：
  - 关闭按钮、Android 返回键、点击弹框外区域的现有关闭行为。
  - 成功弹框的「开始学习」和进入分步课程的行为。
  - 失败文案，以及停留时失败显示 toast「生成失败」、关闭后或离开后失败显示失败弹框的区分。
  - 弹框宽度、内部间距、圆角、颜色、字号，以及深浅色样式。Android 现在是全宽卡片，本次不改成 D12 的 354 宽。
  - 魔法导入半弹框、录音相关、iOS。

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Android 生成题卡的思考中、成功、失败顶部弹框都从屏幕顶部开始显示，被状态栏遮挡。华为真机上状态栏的时间压在弹框标题行。

**Approach:** Android 在 ImportResultHost 的共用卡片外增加顶部内边距，使卡片顶边不低于当前状态栏和屏幕顶部挖孔的下沿，并在系统区域较小时保持 D12 的 42 位置。iOS 三种弹框已经位于顶部安全区下方，保持不变。成功标志：三种弹框出现时，状态栏完整露在弹框上方，关闭、开始学习和失败文案不变。

## Boundaries & Constraints

**Always:**

- Android 思考中、成功、失败弹框的顶边在当前状态栏和顶部挖孔之下；关闭后重新出现、离开学习材料后出现时也一样。浅色和深色一致。
- 留白位于卡片背景之外，卡片上方不铺新的不透明底色，状态栏区域保持现有遮罩和页面背景。
- iOS 保持现有位置。

**Never:**

- 不把华为的 130px，或不考虑系统状态栏的固定 42dp，写死成所有 Android 设备的位置。
- 不改 Dialog 的 decorFitsSystemWindows、宽度和关闭属性，不隐藏状态栏。
- 不改关闭、开始学习、失败文案、轮询、接口和后端。
- 不改通用 TopToast、魔法导入半弹框、其他页面的状态栏处理、录音相关和鸿蒙。

</frozen-after-approval>

## 现状原因

- Android apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt：第 146 行 Dialog 使用 DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)，窗口从屏幕顶部开始。第 147 行 Box 使用 Alignment.TopCenter。第 150–151 行 Column 直接 clip、background，再加卡片内部 16 的 padding，卡片外部没有顶部留白。三种状态共用这一个 Column。
- 已有华为截图（1260×2720）只读查看：cont32/close2/c04.png 思考中、cont24/f23d_24.png 成功、cont32/close2/c09.png 失败。三张的白色弹框都从 y=0 开始，时间压在标题行。验收记录 cont33 写明华为状态栏为 [0,0][1260,130]，即高 130px。本次没有操作真机。

## Android 怎么留出状态栏

- 只改 apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt 的 ImportResultHost。
- 系统顶部距离取 WindowInsets.statusBars 与 WindowInsets.displayCutout 的 top 中较大者。挂载这个组件的 MainActivity 已 enableEdgeToEdge（MainActivity.kt 第 115–124 行）。在 Dialog 之前读取 MainActivity 窗口的这个值，在 Dialog 内读取弹框窗口的同名值，两者再取最大值，不累加。这样弹框窗口第一帧还没收到 inset 时，也能用主窗口已有的值；两个窗口都有值时不会重复留白。按 density 换算成 dp，不再乘 publicContentScale。
- 在第 148–149 行的 BoxWithConstraints 内，沿用现有 scale = publicContentScale(maxWidth.value)。卡片顶边 = max(系统顶部距离, bridgeDp(42f, scale))。
  - 系统顶部距离小于 D12 换算后的 42：卡片在 42 的换算位置，与 D12 一致。
  - 系统顶部距离大于或等于该值：卡片顶边落在系统状态栏或挖孔的下沿。华为竖屏状态栏 130px；若顶部挖孔不高于状态栏，卡片顶边为 max(130px, 按华为实际密度换算的 42 × scale)。无论密度多少，都不小于 130px，时间等状态栏内容完整露在卡片上方。
- 把这段 top padding 加在第 151 行 Column 的 fillMaxWidth() 之后、clip(...) 和 background(...) 之前。顺序保证整张卡片连同背景一起下移，卡片内部原有的 horizontal 16、vertical 16 不变。三种状态共用这个 Column，所以一起生效。
- 补齐所需 import：WindowInsets、statusBars、displayCutout、LocalDensity。

## iOS 核对结论

- iOS 不改。apps/ios/Qlutch/Home/MaterialsImportFlow.swift 第 100–108 行：卡片先画 background、clipShape 和 shadow，再加 .padding(.top, bridgePx(56, scale))，最后放进 maxWidth、maxHeight 均为 infinity 的顶部对齐 frame。padding 在背景之后，所以整张卡片下移。
- 这 56 不是从屏幕顶部量起。ImportResultHost 的 GeometryReader（第 62 行）和它的父视图都保留顶部安全区。层级是：QlutchApp.swift 第 6–7 行 WindowGroup → RootView；ContentView.swift 第 33–40 行 RootView，只让 background 自己忽略安全区；第 214 行首页进入 shell；shell 第 281–654 行是 ZStack，第 522–523 行放 importResultOverlay，第 651 行只忽略 .ignoresSafeArea(edges: .bottom)。importResultOverlay 第 157–164 行没有忽略安全区。ImportResultHost 内只有第 61 行的半透明遮罩单独忽略安全区。
- 因此 iOS 卡片顶边 = 当前顶部安全区高度 + 56 × scale。scale 为 min(宽度, 430) / 390（PublicLibrary.swift 第 41–47 行），正常宽度下大于 0。390pt 宽时，卡片在顶部安全区下方再下移 56pt。即使设备的顶部安全区本身高于 56pt，也不会被状态栏遮挡。三种状态共用这个 VStack。
- 以上依据基线代码。本次没有在 iOS 真机或模拟器上运行。iOS 现有位置比 D12 的 42 更低，但已满足不被状态栏遮挡；按本次要求保持不动。

## 用户路径

Android 与 iOS 都走下列入口。下表中的统一位置：

- Android 位置 A：卡片顶边 = max(当前状态栏顶部 inset, 顶部挖孔 inset, 42 × scale)。华为且挖孔不高于状态栏时，不小于 130px。
- iOS 位置 B：卡片顶边 = 当前顶部安全区高度 + 56 × scale，保持现状。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 打开导入，未提交 | 打开已有知识包详情 →「学习材料」→「添加导入」或「添加笔记」。有内容页、空状态，以及点开已有导入材料再进入导入，都进入同一个导入流程。 | 已登录，已进入一个知识包。知识包可以有或没有学习材料。没有进入知识包时，不从这里打开该导入流程，也不出现这个顶部弹框。 | 打开导入半弹框时，现有请求 GET /v1/knowledge/deck-targets 获取可选卡组。选择材料、进入「保存题卡到」不新增请求。 | 显示原有导入半弹框，不显示生成题卡顶部弹框。没有选择材料时，保存按钮不可用。此时关闭导入半弹框，不出现顶部弹框。 | 沿用现有卡组目标加载表现。没有提交，不出现顶部弹框。 |
| P02 | 提交导入后出现思考中弹框 | P01 选好照片、PDF 或笔记，进入「保存题卡到」，保留当前卡组或选择其他卡组，点「保存」。 | 已登录。至少有一个导入来源。未在保存中。 | 会。上传流程请求 POST /v1/knowledge/materials/upload-url、上传文件、POST /v1/knowledge/imports。创建任务后轮询 GET /v1/knowledge/jobs/{id}，每 1200ms 一次。提交后学习材料页 reload。定位弹框不发请求。 | 导入半弹框关闭，出现思考中弹框，初始文字「正在整理知识点…」，随后按轮询结果更新思考文字。Android 在位置 A，iOS 在位置 B。状态栏完整露在弹框上方。 | 第一个任务创建前上传或创建失败：不出现这个顶部弹框，显示现有 toast「生成失败」，停在「保存题卡到」。文案和表现不变。 |
| P03 | 停留时生成成功 | P02 之后留在学习材料，等待生成完成。 | 思考中弹框正在显示。 | 沿用现有任务轮询。切换到成功不新增请求。 | 同一弹框变为成功：显示「已生成 N 张题卡，导入完成」和「开始学习」。Android 仍在位置 A，iOS 仍在位置 B，顶边不随卡片高度变化。 | 见 P04。轮询请求本身返回非成功响应时，沿用现状继续轮询，思考中弹框保持原位置。 |
| P04 | 停留时生成失败 | P02 之后留在学习材料，没有关闭思考中弹框。 | 思考中弹框可见，未关闭，也未离开学习材料。 | 沿用现有任务轮询。返回 failed_retryable 或 failed_terminal。 | 任务成功则见 P03。 | 思考中弹框关闭，显示通用 TopToast「生成失败」，不显示失败弹框。通用 TopToast 已使用顶部安全区定位，本次不改它的位置和文案。 |
| P05 | 思考中关闭弹框 | 在思考中弹框点右上角关闭；Android 也可按系统返回。 | 思考中弹框可见。 | 关闭本身不发请求，也不取消任务。后台继续现有轮询。 | 弹框消失，停在当前页，生成继续。之后的结果见 P06、P07。 | 关闭不涉及失败请求。后台最终失败见 P07。 |
| P06 | 关闭思考中弹框或离开页面后，生成成功 | 先按 P05 关闭，或在生成中离开学习材料页，等到完成。 | 已创建生成任务。 | 沿用现有任务轮询。 | 成功弹框再次出现在当前页，即使已离开学习材料。Android 在位置 A，iOS 在位置 B。 | 见 P07。 |
| P07 | 关闭思考中弹框或离开页面后，生成失败，出现失败弹框 | 关闭思考中弹框后等待失败，或在思考中弹框仍显示时离开学习材料再等待失败。 | 已创建生成任务。已关闭弹框或已离开学习材料。 | 沿用现有任务轮询。返回 failed_retryable 或 failed_terminal。 | 任务成功则见 P06。 | 当前页出现失败弹框，没有「开始学习」。PDF 等有文件名时显示「文件名，生成题卡失败」；照片或笔记显示「上一次导入的材料，生成题卡失败」。两种文案的失败弹框在 Android 都在位置 A，在 iOS 都在位置 B。 |
| P08 | 关闭成功或失败弹框 | 在成功弹框或失败弹框点右上角关闭；Android 也可按系统返回。 | 成功或失败弹框可见。 | 不发请求。 | 弹框消失，停在当前页。生成结果和已有学习材料不变。 | 无新增失败表现。 |
| P09 | 成功后开始学习 | 在成功弹框点「开始学习」。 | 生成成功，成功弹框可见。 | 弹框定位不发请求。进入分步课程后，课程沿用现有加载请求。 | 弹框关闭，phase 变为 idle，进入当前卡组的分步课程。若当前没有打开知识包，沿用主壳打开该卡组课程的现有跳转。 | 课程加载失败沿用课程页现有表现。本次不改。 |
| P10 | 一次导入多个来源 | P02 中选择多个来源并保存。 | 至少两个来源。 | 按顺序提交：前一个等待结束后再提交下一个。每个新任务创建时 ImportResultCenter.start 重新进入思考中。 | 每次重新出现的思考中弹框，以及最终结果弹框，都使用 Android 位置 A 或 iOS 位置 B。 | 后续来源创建任务失败时，停止提交其余来源，保留已开始任务的现有表现。已创建任务生成失败时，按 P04 或 P07。 |
| P11 | 新建卡组后返回导入 | 在「保存题卡到」或「选择卡组」点「新建卡组」，创建后回到导入并保存。 | 已登录，已选好导入来源。 | 新建卡组沿用现有请求；保存后的请求同 P02。 | 新建卡组本身不显示这个顶部弹框。保存并创建任务后，思考中、成功、失败与 P02–P09 相同。 | 新建失败沿用现有表现，不出现这个顶部弹框。保存失败同 P02。 |
| P12 | 深色模式，或弹框显示期间切到后台再回来 | 在深色模式下走 P02、P03、P06 或 P07；或弹框显示时把 App 切到后台再回前台。 | 已登录。对应弹框可见。 | 布局和切换深浅色本身不发请求。生成中的任务继续现有轮询。 | 两种主题都使用 Android 位置 A 或 iOS 位置 B。回到前台后若弹框仍显示，按当前系统 inset 定位。状态栏颜色不变。 | 生成失败仍按 P04 或 P07 的现有规则和文案显示；失败弹框仍在对应位置。 |
| P13 | 没有进行中的生成任务 | 进入知识包学习材料或其他主壳页面。 | ImportResultCenter 为 idle，或弹框已关闭且没有新的结果。 | 不因这个弹框发请求。页面自身加载不变。 | 不显示生成题卡顶部弹框。 | 页面加载失败沿用原页面表现，不因此新增弹框。 |

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt -- 要改。ImportResultHost 第 118–195 行；Dialog 第 146 行；共用卡片第 150–151 行。第 111–114 行 closeDialog、第 120–144 行轮询和失败分支不改。第 531 行是启动生成结果弹框的位置。
- apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt -- 第 115–124 行 enableEdgeToEdge；第 592–598 行挂载 ImportResultHost 和处理开始学习。只读。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt -- 第 52 行 bridgeDp，复用，不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt -- 第 137 行 publicContentScale，复用，不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/ui/TopToast.kt -- 第 142–149 行通用 toast 已用 WindowInsets.safeDrawing 的顶部 inset。仅作参考，不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt -- 第 509–523、648 行导入入口，第 719 行打开导入，第 1159 行离开页面标记。只读。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt -- 第 215–221 行开始学习打开课程。只读。
- apps/ios/Qlutch/Home/MaterialsImportFlow.swift -- ImportResultHost 第 54–138 行；第 61 行遮罩，第 62 行 GeometryReader，第 107 行顶部 padding 56。不改。
- apps/ios/Qlutch/ContentView.swift -- 第 157–164、523 行挂载；第 651 行只忽略底部安全区。不改。
- apps/ios/Qlutch/QlutchApp.swift -- 第 6–7 行 WindowGroup 直接放 RootView。不改。

## Tasks & Acceptance

**Execution:**

- [ ] 产品经理核对通过后，从基线 c5b68ea4828cd4851948b964b989da68343ba3b3 建独立分支或 worktree，先把本稿单独提交为 _bmad-output/plan-materials-generate-card-dialog-status-bar.md，确认该提交只含计划。然后才改代码。不动主仓的未提交改动。
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt -- 按「Android 怎么留出状态栏」给共用卡片增加外部顶部留白和所需 import。
- [ ] apps/ios/Qlutch/Home/MaterialsImportFlow.swift -- 不改，核对工作区差异中没有 iOS 文件。
- [ ] 实现后停在 built，本地提交，交产品评审。评审通过前不合 main、不部署、不打包。

**Acceptance Criteria:**

- WHEN Android 出现思考中弹框, the system shall 显示在状态栏下方，状态栏完整露在弹框上方。
- WHEN Android 出现生成成功弹框, the system shall 显示在状态栏下方，状态栏完整露在弹框上方。
- WHEN Android 出现生成失败弹框（有文件名或无文件名）, the system shall 显示在状态栏下方，状态栏完整露在弹框上方，失败文案不变。
- WHEN 关闭思考中弹框或离开学习材料后重新出现结果弹框, the system shall 使用与首次出现相同的顶部位置。
- WHEN 系统顶部距离小于 D12 换算后的 42, the system shall 把 Android 弹框顶边放在 42 × scale 的位置。
- WHEN iOS 出现三种弹框, the system shall 继续显示在顶部安全区下方，位置与修改前相同。
- WHEN 用户关闭任一弹框, the system shall 只关闭弹框并停留当前页，生成中的任务继续。
- WHEN 用户在成功弹框点「开始学习」, the system shall 关闭弹框并进入当前卡组的分步课程。

## Design Notes

- 取最大值而不是「系统 inset + 42」：D12 的 42 是从稿面顶部量起，稿面没有单独的状态栏高度。相加会在所有设备上把弹框放得比稿面更低。取最大值既保留稿面位置，又保证系统状态栏较高时不被遮挡。
- 不把 130px 当作常量，状态栏和挖孔高度随设备变化。
- 留白加在共用卡片上，三种状态只改一处，不另建组件。

## Verification

- Android：在 apps/android 运行 ./gradlew :app:compileDebugKotlin，编译通过。
- iOS：不改代码，不要求为本切片重新打包。
- 检查差异范围：代码差异只在 Android MaterialsImportFlow.kt 的 ImportResultHost 及其 import。确认关闭、开始学习、失败文案和轮询代码没有变化。
- 不做界面自测、模拟器或真机截图。界面由辉手动测试。

## 评审

结论：通过。
必改：无。
建议：无。

## Implementation Notes

- 计划提交 5118e5552ef762d5d9dd8966f434c9d833822b87，父提交 c5b68ea4828cd4851948b964b989da68343ba3b3，只含 _bmad-output/plan-materials-generate-card-dialog-status-bar.md，md5 94670ca3ba895f73c0890536fa30fd49。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt：ImportResultHost 在 Dialog 之前读取主窗口的 WindowInsets.statusBars 与 displayCutout 的 top，在 Dialog 内读取弹框窗口的同名值，两者取最大值后按 density 换成 dp。卡片顶边取该系统顶部距离与 bridgeDp(42f, scale) 中的较大者。
- 顶部留白加在共用 Column 的 fillMaxWidth() 之后、clip 和 background 之前，位于卡片背景之外。思考中、成功、失败共用这一处。
- 未改 Dialog 的 decorFitsSystemWindows，未改关闭、开始学习、失败文案和轮询。未改 iOS。
- Android ./gradlew :app:compileDebugKotlin 通过。构建产物放在 ~/Library/Caches/qlutch-build/generate-card-dialog-status-bar-20270102，结束后删除。未做界面自测。
- 停在 built，待产品评审。未推送，未合 main，未部署，未打包。
- 评审栏仍空。

## Plan Change Log

- 2027-01-02 新草稿。依据产品经理PRD ask-qamzlc。代码基线 origin/main c5b68ea4828cd4851948b964b989da68343ba3b3。只写仓库外草稿，未提交，未改代码。评审栏留空。
- 2027-01-02 实现完成，状态改为 built。计划提交与实现提交分开。评审栏留空。
