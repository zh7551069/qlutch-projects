---
title: '生成题卡顶部弹框宽度与高度'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '6cf9833cc18c7f64d3c2c6ce3f00230fa3cd1078'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - 'figma-files/知识包详情学习材料-分层稿-20261227/frames/导入结果全局弹框-组件稿.png'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/index.html'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/styles.css'
  - '_bmad-output/plan-materials-generate-card-dialog-status-bar.md'
---

# 计划 · 生成题卡顶部弹框宽度与高度（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。依据产品经理PRD ask-byb73p。本次调整生成题卡顶部弹框的宽度和高度。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不提交计划，不改代码，不合 main，不部署，不打包，不装真机，不做界面自测。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：fetch 后 origin/main 为 6cf9833cc18c7f64d3c2c6ce3f00230fa3cd1078，与产品经理给出的基线相同，没有前进。主仓 checkout 仍在 main 的 3490cc01，且有未提交改动。看代码只用 git show origin/main，不改主仓检出，不还原、不提交、不清理这些改动。
- 范围：思考中、生成成功、后台失败三种顶部弹框。Android 改共用卡片的宽高。iOS 宽度已符合，高度按代码核对不符合，拟只补高度，待产品经理确认。不做鸿蒙。
- 上一轮：_bmad-output/plan-materials-generate-card-dialog-status-bar.md 当时锁定了弹框宽度、内部间距，记录 Android 保持全宽。本次产品经理重新提出按组件稿调整宽高，因此本次解除宽高这一项；顶边和交互继续锁定。内部布局只为容纳超长内容增加滚动，见下文。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。

## 设计确认状态

- 已确认（产品经理PRD ask-byb73p）：组件稿和 D12 都是宽 354、高 151，左右各 18。Android 卡片宽改为 354 换算，思考中、成功、失败的卡片高度按组件稿 151 换算。保持已修好的顶边。
- Bridge 核对，样式源以 Bridge HTML 为准，没有调用 Figma Dev。目录为 figma-files/知识包详情学习材料-分层稿-20261227/code/。
  - 组件稿「导入结果全局弹框 · 组件稿」在 index.html 第 22007–22213 行。四个卡片分别为思考中第 22026–22028 行、成功第 22070–22072 行、失败有文件名第 22129–22131 行、失败无文件名第 22173–22175 行，都是 width:354px; height:151px。
  - D12 四帧都在 index.html：思考中第 6971–7083 行，成功第 7084–7211 行，失败有文件名第 7212–7324 行，失败无文件名第 7325–7438 行。帧宽 390px。四个 .toast 都是 left:18px; top:42px; width:354px; height:151px，位于第 7018、7131、7259、7372 行。右边距为 390 − 18 − 354 = 18px。
  - S18–S20 的四个弹框（第 16096、16209、16337、16450 行）尺寸相同。
  - styles.css 第 16–22 行规定 .frame、.shape、.text 等为 box-sizing:border-box；第 4976–4978 行 .fr-18q2vp 只定义白色背景。没有另定弹框宽高。
  - D12 成功：正文在 top 84px，第 7180 行。「开始学习」按钮 top 134px、width 322px、height 40px，第 7198 行。卡片底部为 42 + 151 = 193px，按钮底部为 174px，卡片内能完整放下按钮。组件稿成功卡同样如此：卡片 top 14px、高 151px，按钮 top 106px、高 40px。
- 待产品经理确认的两项：
  1. iOS 是否同步只改高度。本稿建议改，依据见「iOS 核对结论」。
  2. 思考内容和长失败文案超过 151 时，卡片是否固定为 151 并在卡片内滚动。本稿建议是。
- 锁住，不要改：
  - 顶边计算、Dialog 属性、iOS 顶部位置。
  - 关闭按钮、Android 返回键、点击弹框外区域的现有关闭行为。
  - 成功弹框的「开始学习」和进入分步课程的行为。
  - 失败文案，以及停留时失败显示 toast「生成失败」、关闭后或离开后失败显示失败弹框的区分。
  - 现有内部上下左右 16 内边距、元素间距 10、圆角 24、颜色、字号，以及深浅色样式。
  - 通用 TopToast、魔法导入半弹框、录音相关、鸿蒙。

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 华为 0.1.133 上，生成题卡的思考中、成功、失败顶部弹框左右贴边，卡片高度都小于组件稿。

**Approach:** 修改三种状态共用的 ImportResultHost 卡片：Android 宽度改为 354 × scale 并水平居中，三种状态高度改为 151 × scale；iOS 保留宽度，补上同样的高度。顶边保持上一轮修好的位置。内容超过卡片高度时只在卡片内滚动正文，不裁掉无法查看的内容。

## Boundaries & Constraints

**Always:**

- 思考中、成功、后台失败弹框宽 354 × scale、高 151 × scale，水平居中。首次出现、关闭后重新出现、离开学习材料后出现时一致。浅色和深色一致。
- Android 卡片顶边继续为 max(状态栏顶部 inset, 顶部挖孔 inset, 42 × scale)。尺寸只算卡片本身，不包含卡片上方的顶部留白。
- 关闭和「开始学习」始终完整可见、可点击。全部思考文字和失败文案都能看到。

**Never:**

- 不改回 y=0，不把顶部留白计入 151，不把系统 inset 再乘 scale。
- 不删除、合并或截断思考文字，不改关闭、开始学习的行为和失败文案。
- 不改轮询、接口、后端、通用 TopToast、魔法导入半弹框、录音相关和鸿蒙。
- 不复制 Bridge 的绝对定位。

</frozen-after-approval>

## 现状原因

- Android apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt 第 161–164 行：三种状态共用一个 Column，使用 Modifier.fillMaxWidth()，没有设置高度，卡片高度跟随内容。第 156 行外层 Box 为 Alignment.TopCenter。第 157–158 行 BoxWithConstraints 用 maxWidth 计算 scale。
- 换算：scale = publicContentScale(内容宽) = min(内容宽, 430) / 390（apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt 第 137–141 行）。bridgeDp 只乘一次 scale（MaterialsBridgeUi.kt 第 52 行）。
- 只读查看了华为 0.1.133 的已有截图和同名 XML，目录 /Users/zenghui/qlutch-device-review/materials-accept-20270101/cont34/。三张截图均为 1260×2720，每个设计单位约 1260/390 = 3.2308px。三张的卡片都在顶边 136px，状态栏在卡片上方，左右贴边。

| 状态 | 证据 | 当前高度 |
| --- | --- | --- |
| 思考中 | import/state_01.png、state_01.xml | 136–428px，292px，约 90.38 设计单位 |
| 成功 | import/state_15.png、state_15.xml | 136–589px，453px，约 140.21 设计单位 |
| 后台失败 | fail2/fail-dialog.png、fail-dialog.xml | 136–428px，292px，约 90.38 设计单位 |

## 三种弹框的宽高方案

三种状态继续共用一张卡片。设计单位均用现有 scale 换算一次。华为截图按 1260/390 估算：

| 状态 | 当前 Android | 计划 Android | 华为截图对应预计像素 | 卡片内显示 |
| --- | --- | --- | --- | --- |
| 思考中 | 全宽，单条时高约 90.38 | 宽 354 × scale，高 151 × scale | 宽约 1144px，左约 58px，高约 488px，底部约 624px | 标题行和关闭按钮；下方为全部思考文字 |
| 成功 | 全宽，高约 140.21 | 宽 354 × scale，高 151 × scale | 同上 | 标题行和关闭按钮、「已生成 N 张题卡，导入完成」、「开始学习」 |
| 后台失败（有文件名、无文件名） | 全宽，单行时高约 90.38 | 宽 354 × scale，高 151 × scale | 同上 | 标题行和关闭按钮；下方为原失败文案，没有「开始学习」 |

- 内容宽不超过 430 时，左右边距各为 18 × scale。内容宽超过 430 时沿用封顶系数，卡片宽度封顶，仍水平居中，左右边距相等且不小于 18 × scale。所有窄于或宽于 390 的手机竖屏都不贴边。
- 华为卡片顶边保持 136px。底部按 136 + 151 × 1260/390 ≈ 624px，仍在屏幕内。取整可能有 1px 差异。
- 内容不足 151 时，从卡片顶部按原顺序排列，多出的空白留在内容下方。保留现有内部排列，不复制稿面的绝对定位。

## 成功内容能否放进 151

- 现有证据中的成功弹框能放进 151。state_15 成功卡高 453px，约 140.21 设计单位，比 151 少约 10.79 设计单位，约 35px。保留现在的内边距、间距、字号和 40 高的「开始学习」按钮即可，不需要缩小字体或压缩间距。
- 宽度缩小后仍是一行。卡片内可用宽度 = 354 − 16 − 16 = 322 设计单位。state_15.xml 中「已生成 4 张题卡，导入完成」为 x=52 到 621，宽 569px，约 176 设计单位。state_01.xml 的思考文字「正在通览照片，识别大纲章节…」宽 696px，约 215 设计单位。fail-dialog.xml 的「qlutch-blank-fail.pdf，生成题卡失败」宽 786px，约 243 设计单位。三者都小于 322。
- 成功文案没有限制行数。若题卡数量位数很多，或用户调大系统字体，使成功文字变成两行，可能超过 151。按华为单行文字约 24.14 设计单位估算，多一行约为 140.21 + 24.14 = 164.35。这种情况不使用会裁切按钮的固定高度：固定标题行和 40 高的「开始学习」按钮，只让成功文字在剩余区域内滚动。

## 思考中和失败的超长内容

- 思考中不是始终只有一条。Android 第 175 行、iOS 第 74–76 行逐条显示全部 steps。后端 services/api/internal/knowledge/materials_thinking.go 会累积多条思考文字。
- 已有记录 cont24/f23_thinking_now.xml 和 cont16/before_close.xml 含 6 条思考文字。按华为单行约 24.14、每条之间 10 估算：两条单行约 124，能放进 151；三条单行约 158，已经超过 151。长章节名或长文件名换行时还会更高。
- 因此不能只把卡片设为固定 151 而不处理溢出。拟议方案：三种状态都固定 151；标题行和关闭按钮固定在卡片上部，成功时「开始学习」按钮也固定在卡片内；标题行下方的正文用当前列的 weight 占据剩余可用空间，并加纵向滚动。内容放得下时不滚动，按原位置从上排列；放不下时用户上下滑动正文查看全部内容。
- 思考中新增文字且内容超过正文区域时，正文自动滚到最新一条，便于看到当前进度；用户仍可向上滑动查看前面的文字。不删除、不合并文字，不新增文案。
- 这是为实现固定尺寸而增加的布局和滚动。关闭按钮和「开始学习」的点击处理、失败文案内容都不改。内部 16 内边距、间距、颜色和字号保持不变。
- 如果产品经理不希望固定高度内出现滚动，另一种做法是最小高度 151、超长时向下增高。本稿不采用这一种，因为它会使部分弹框高于组件稿。

## Android 修改位置

- 只改 apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt 的 ImportResultHost，以及必要的 import。
- 第 162 行把最前面的 Modifier.fillMaxWidth() 改为 Modifier.width(bridgeDp(354f, scale))。不要再叠加左右 18 的外边距，否则卡片会比 354 更窄。
- 保留 .padding(top = cardTop) 及第 150–160 行的 cardTop 计算。高度 .height(bridgeDp(151f, scale)) 放在 .padding(top = cardTop) 之后、clip 和 background 之前。这样卡片高度是 151，顶部留白另外加在卡片上方。若把高度放在顶部留白之前，151 会包含顶部留白，卡片会变矮，不能这样写。
- 水平居中：外层 Box 第 156 行已是 Alignment.TopCenter。为避免中间容器按默认左上对齐，第 157 行 BoxWithConstraints 设为 Modifier.fillMaxWidth() 和 contentAlignment = Alignment.TopCenter。这个容器是透明的，不加背景和内边距；它仍用整个可用宽度计算 scale。
- 正文滚动使用文件中已有的 verticalScroll、rememberScrollState。分段：标题行保持不动；标题后的思考文字、成功文字或失败文字分别放入带 weight(1f, fill = false) 的可滚动区域；成功时「开始学习」仍在其下方，保持 40 高。weight 不填充剩余空间时，内容较短的卡片继续从上排列。当前每个思考文字之间有 10 的间距，放入同一滚动列时保留 10。
- 修改后的完整尺寸链示意：Modifier.width(bridgeDp(354f, scale)).padding(top = cardTop).height(bridgeDp(151f, scale)).clip(...).background(...).padding(horizontal = ..., vertical = ...)。

## iOS 核对结论

- 宽度符合，不改。apps/ios/Qlutch/Home/MaterialsImportFlow.swift 第 103 行：.frame(width: bridgePx(354, scale), alignment: .leading)。第 108 行外层 frame 水平撑满并顶部对齐，卡片水平居中。
- 高度不符合组件稿。第 103 行只设置了宽度，没有设置 height 或 minHeight。第 64–105 行三种状态共用这个 VStack，背景和裁切在第 104–105 行，因此背景高度跟随内容。上下内边距各 16，元素间距 10，标题行 24，「开始学习」按钮 40。
- 按 Mac 上系统字体测量中文估算（14 号字一行约 17，15 号字一行约 19；不是 iOS 真机测量）：单条思考中约 16 + 24 + 10 + 19 + 16 = 85；单行失败约 16 + 24 + 10 + 17 + 16 = 83；单行成功约 16 + 24 + 10 + 17 + 10 + 40 + 16 = 133。成功内容约有 18 的余量，示例成功文案测得宽约 169，小于 322，能放进 354 × 151。多条思考文字同样可能超过 151。
- 因为有上述代码依据，本稿建议 iOS 同步修改高度，待产品经理确认。做法：保留 bridgePx(354, scale) 宽度，在第 103 行的同一 frame 中增加高度 bridgePx(151, scale)，对齐改为 topLeading，位置仍在 background 和 clipShape 之前。超长内容与 Android 一致：标题行和「开始学习」固定，正文超过时在卡片内滚动。
- iOS 顶部位置不变。第 107 行 .padding(.top, bridgePx(56, scale)) 仍在背景之后，卡片位于顶部安全区下方。上一轮已核对其父层级保留顶部安全区。
- 以上依据基线代码。本次没有在 iOS 真机或模拟器上运行。若产品经理决定 iOS 暂不改，则只改 Android，iOS 高度差异保留为未处理，不写成已符合。

## 用户路径

下列统一尺寸：

- Android 尺寸 A：宽 354 × scale，高 151 × scale，水平居中。顶边 = max(当前状态栏顶部 inset, 顶部挖孔 inset, 42 × scale)。
- iOS 尺寸 B：宽保持 354 × scale，高改为 151 × scale，水平居中。顶边保持为当前顶部安全区高度 + 56 × scale。若产品经理不批准 iOS 修改，iOS 保持原样。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 打开导入，未提交 | 打开已有知识包详情 →「学习材料」→「添加导入」或「添加笔记」。有内容页、空状态，以及从已有导入材料进入导入，都进入同一导入流程。 | 已登录，已进入一个知识包。知识包可以有或没有学习材料。没有知识包时，不从这里打开该导入流程。 | 打开导入半弹框时，现有请求 GET /v1/knowledge/deck-targets 获取可选卡组。选择材料不新增因弹框尺寸产生的请求。 | 显示原有导入半弹框，不显示生成题卡顶部弹框。没有选择材料时，保存按钮不可用。关闭导入半弹框后不出现顶部弹框。 | 沿用现有卡组目标加载表现。没有提交，不出现顶部弹框。 |
| P02 | 提交导入后出现思考中弹框 | P01 选好照片、PDF 或笔记，进入「保存题卡到」，保留当前卡组或选择其他卡组，点「保存」。 | 已登录。至少有一个导入来源。未在保存中。 | 会。上传流程请求 POST /v1/knowledge/materials/upload-url、上传文件、POST /v1/knowledge/imports。创建任务后轮询 GET /v1/knowledge/jobs/{id}，每 1200ms 一次。提交后学习材料页 reload。设置弹框尺寸不发请求。 | 导入半弹框关闭，出现思考中弹框，初始文字「正在整理知识点…」。Android 为尺寸 A，iOS 为尺寸 B，顶边在状态栏下方。 | 第一个任务创建前上传或创建失败：不出现这个顶部弹框，显示现有 toast「生成失败」，停在「保存题卡到」。 |
| P03 | 思考文字更新，包括多条或换行 | 停留在 P02 的思考中弹框等待。 | 思考中弹框可见。 | 沿用现有任务轮询。查看和滑动卡片内文字不发请求。 | 轮询返回的全部思考文字保留。内容放得下时直接显示；超过 151 可容纳的正文区域时，正文滚到最新一条，用户可上下滑动查看其余文字。卡片仍为尺寸 A 或 B，标题和关闭按钮不动。 | 轮询请求本身返回非成功响应时，沿用现状继续轮询，思考中弹框保持原尺寸。任务失败见 P05、P08。 |
| P04 | 停留时生成成功 | P02 之后留在学习材料，等待生成完成。 | 思考中弹框正在显示。 | 沿用现有任务轮询。切换到成功不新增请求。 | 同一弹框变为成功：显示「已生成 N 张题卡，导入完成」和完整的「开始学习」。Android 仍为尺寸 A，iOS 仍为尺寸 B。常规文案一行，完整内容放在卡片内，无需滚动。成功文字多到超出时，只有成功文字区域可滚动，「开始学习」仍完整可见。 | 见 P05。 |
| P05 | 停留时生成失败 | P02 之后留在学习材料，没有关闭思考中弹框。 | 思考中弹框可见，未关闭，也未离开学习材料。 | 沿用现有任务轮询。返回 failed_retryable 或 failed_terminal。 | 任务成功则见 P04。 | 思考中弹框关闭，显示通用 TopToast「生成失败」，不显示失败弹框。通用 TopToast 的尺寸、位置和文案不变。 |
| P06 | 思考中关闭弹框 | 在思考中弹框点右上角关闭；Android 也可按系统返回。 | 思考中弹框可见，内容可为一行或多条。 | 关闭本身不发请求，也不取消任务。后台继续现有轮询。 | 弹框消失，停在当前页，生成继续。之后的结果见 P07、P08。 | 关闭不涉及失败请求。后台最终失败见 P08。 |
| P07 | 关闭思考中弹框或离开页面后，生成成功 | 先按 P06 关闭，或在生成中离开学习材料页，等到完成。 | 已创建生成任务。 | 沿用现有任务轮询。 | 成功弹框再次出现在当前页，即使已离开学习材料。尺寸和内容同 P04。 | 见 P08。 |
| P08 | 后台失败，出现失败弹框 | 关闭思考中弹框后等待失败，或在思考中弹框仍显示时离开学习材料再等待失败。 | 已创建生成任务。已关闭弹框或已离开学习材料。 | 沿用现有任务轮询。返回 failed_retryable 或 failed_terminal。滑动长文案不发请求。 | 任务成功则见 P07。 | 当前页出现失败弹框，Android 为尺寸 A，iOS 为尺寸 B，没有「开始学习」。PDF 等有文件名时显示「文件名，生成题卡失败」；照片或笔记显示「上一次导入的材料，生成题卡失败」。长文件名允许换行；超出卡片时正文可滚动，完整文案可查看，关闭按钮仍可见。 |
| P09 | 关闭成功或失败弹框 | 在成功弹框或失败弹框点右上角关闭；Android 也可按系统返回。 | 成功或失败弹框可见。 | 不发请求。 | 弹框消失，停在当前页。生成结果和已有学习材料不变。 | 无新增失败表现。 |
| P10 | 成功后开始学习 | 在成功弹框点「开始学习」。 | 生成成功，成功弹框可见。 | 点击弹框本身不因尺寸发请求。进入分步课程后，课程沿用现有加载请求。 | 弹框关闭，phase 变为 idle，进入当前卡组的分步课程。若当前没有打开知识包，沿用主壳打开该卡组课程的现有跳转。 | 课程加载失败沿用课程页现有表现。本次不改。 |
| P11 | 一次导入多个来源 | P02 中选择多个来源并保存。 | 至少两个来源。 | 按顺序提交：前一个等待结束后再提交下一个。每个新任务创建时 ImportResultCenter.start 重新进入思考中。 | 每次重新出现的思考中弹框，以及最终结果弹框，都使用 Android 尺寸 A 或 iOS 尺寸 B。 | 后续来源创建任务失败时，停止提交其余来源，保留已开始任务的现有表现。已创建任务生成失败时，按 P05 或 P08。 |
| P12 | 新建卡组后返回导入 | 在「保存题卡到」或「选择卡组」点「新建卡组」，创建后回到导入并保存。 | 已登录，已选好导入来源。 | 新建卡组沿用现有请求；保存后的请求同 P02。 | 新建卡组本身不显示这个顶部弹框。保存并创建任务后，思考中、成功、失败与 P02–P10 相同。 | 新建失败沿用现有表现，不出现这个顶部弹框。保存失败同 P02。 |
| P13 | 深色模式，或弹框显示期间切到后台再回来 | 在深色模式下走 P02、P04、P07 或 P08；或弹框显示时把 App 切到后台再回前台。 | 已登录。对应弹框可见。 | 布局和切换深浅色本身不发请求。生成中的任务继续现有轮询。 | 两种主题都使用 Android 尺寸 A 或 iOS 尺寸 B，颜色沿用现有深浅色。回到前台后若弹框仍显示，按当前系统 inset 定位顶边。 | 生成失败仍按 P05 或 P08 的现有规则和文案显示；失败弹框仍为对应尺寸。 |
| P14 | 不同宽度的手机或字体较大 | 在窄于 390、等于 390、介于 390 与 430 之间，或宽于 430 的竖屏上走 P02、P04、P07、P08；或用户调大系统字体后走这些路径。 | 已创建生成任务。 | 不新增请求，沿用现有任务轮询。 | 思考中和成功弹框按该屏 scale 换算宽高并居中，不贴边，顶边仍在状态栏下方。文字较多时卡片内正文滚动，关闭和「开始学习」完整可见。 | 前台失败同 P05；后台失败同 P08，失败弹框按同一规则换算，长文案可滚动查看。 |
| P15 | 没有进行中的生成任务 | 进入知识包学习材料或其他主壳页面。 | ImportResultCenter 为 idle，或弹框已关闭且没有新的结果。 | 不因这个弹框发请求。页面自身加载不变。 | 不显示生成题卡顶部弹框。 | 页面加载失败沿用原页面表现，不因此新增弹框。 |

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt -- 要改。ImportResultHost 第 122–206 行；Dialog 第 153 行；BoxWithConstraints 第 157 行；共用卡片第 161–164 行；三种状态第 173–200 行。第 115–118 行 closeDialog、第 124–148 行轮询和失败分支不改。第 181–186 行「开始学习」点击处理不改。第 518–548 行保存并启动生成结果弹框。
- apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt -- 第 592 行挂载 ImportResultHost。只读。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt -- 第 52–53 行 bridgeDp、bridgeSp，复用，不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt -- 第 137 行 publicContentScale，复用，不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt -- 第 488–502 行导入入口，第 1140 行离开页面标记。只读。
- apps/ios/Qlutch/Home/MaterialsImportFlow.swift -- ImportResultHost 第 54–138 行；第 64 行共用 VStack；第 103 行宽度；第 107 行顶部 padding 56。产品确认后只改高度和超长内容的布局。
- apps/ios/Qlutch/Home/MaterialsBridgeUI.swift -- 第 24 行 bridgePx，复用，不改。
- apps/ios/Qlutch/UI/PublicLibrary.swift -- 第 41–47 行 PublicScale，复用，不改。
- services/api/internal/knowledge/materials_thinking.go -- 思考文字来源。只读。

## Tasks & Acceptance

**Execution:**

- [ ] 产品经理核对通过后，从基线 6cf9833cc18c7f64d3c2c6ce3f00230fa3cd1078 建独立分支或 worktree，先把本稿单独提交为 _bmad-output/plan-materials-generate-card-dialog-size.md，确认该提交只含计划。然后才改代码。不动主仓的未提交改动。
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt -- 按「Android 修改位置」修改共用卡片宽高、居中和超长正文滚动。
- [ ] apps/ios/Qlutch/Home/MaterialsImportFlow.swift -- 产品经理确认后，按「iOS 核对结论」只补高度和超长正文滚动；未确认则不改。
- [ ] 实现后若本地公共组件文档收录了 ImportResultHost，按公共组件约定备份并更新 /Users/zenghui/Documents/code/qlutch/v1.0.0/架构/ 下的开发规范和组件索引。
- [ ] 实现后停在 built，本地提交，交产品评审。评审通过前不合 main、不部署、不打包。

**Acceptance Criteria:**

- WHEN Android 出现思考中弹框, the system shall 显示宽 354 × scale、高 151 × scale 的居中卡片，内容宽不超过 430 时左右各留 18 × scale。
- WHEN Android 出现生成成功弹框, the system shall 显示宽 354 × scale、高 151 × scale 的居中卡片，「开始学习」完整可见且不被裁切；成功文字默认完整可见，超出时可通过正文滚动查看。
- WHEN Android 出现后台失败弹框（有文件名或无文件名）, the system shall 显示宽 354 × scale、高 151 × scale 的居中卡片，原失败文案完整可查看。
- WHEN 任一状态弹框出现或关闭后重新出现, the system shall 保持 Android 顶边为 max(状态栏顶部 inset, 顶部挖孔 inset, 42 × scale)，不回到 y=0。
- WHEN 思考文字或多行失败文案超过卡片容量, the system shall 允许在卡片内滚动查看全部文字，标题和关闭按钮保持可见。
- WHEN 产品确认修改 iOS 且 iOS 出现三种弹框, the system shall 保持 iOS 宽度 354 × scale 和原顶部位置，高度为 151 × scale。
- WHEN 用户关闭任一弹框, the system shall 只关闭弹框并停留当前页，生成中的任务继续。
- WHEN 用户在成功弹框点「开始学习」, the system shall 关闭弹框并进入当前卡组的分步课程。

## Design Notes

- 三种状态使用同一尺寸，继续共用一个卡片，不另建组件。
- 宽度由卡片自身指定，水平居中由外层容器负责。左右边距来自居中后的剩余空间。
- 保留现有内部间距和文字样式，成功的常规内容已能放进 151，不需要为了对齐稿面内部位置而重排。

## Verification

- Android：在 apps/android 运行 ./gradlew :app:compileDebugKotlin，编译通过。
- iOS：若修改，编译 iOS 工程通过；若不修改，不要求重新编译。
- 编译产物放到 ~/Library/Caches/qlutch-build，结束后删除本次产生的目录。
- 检查差异范围：代码差异只在计划修改的 ImportResultHost 及其 import。确认顶边计算、关闭、开始学习、失败文案和轮询代码没有变化。
- 不做界面自测、模拟器或真机截图。界面由辉手动测试。

## 评审

结论：通过。
必改：无。
建议：无。

## Implementation Notes

- 计划提交 7d6729afd4e7d2f2cc15e0127320a1264debce9f，父提交 6cf9833cc18c7f64d3c2c6ce3f00230fa3cd1078，只含 _bmad-output/plan-materials-generate-card-dialog-size.md，md5 ff784dd3c99db54a97e5e046f034f1ca。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt：共用卡片改为 width 354 × scale，高度 151 × scale 加在顶部留白之后、clip 和 background 之前。BoxWithConstraints 水平居中。标题行保持不动。思考中、成功文字、失败文字放进 weight(1f, fill = false) 的纵向滚动区域；成功时「开始学习」仍在其下方。思考文字更新且超出时滚到最新一条。
- 顶边计算未改：cardTop 仍取系统状态栏、顶部挖孔与 bridgeDp(42f, scale) 的较大者。
- apps/ios/Qlutch/Home/MaterialsImportFlow.swift：保留宽度 bridgePx(354, scale)，同一 frame 增加高度 bridgePx(151, scale)，对齐改为 topLeading。顶部 padding 56 未改。内容放得下时用 ViewThatFits 保持从上排列；超出时正文在卡片内滚动，标题、关闭和「开始学习」保持可见。思考文字超出时滚到最新一条。iOS 未在设备上核对。
- Android ./gradlew :app:compileDebugKotlin 通过。iOS xcodebuild Debug 模拟器编译通过。构建产物放在 ~/Library/Caches/qlutch-build/generate-card-dialog-size-20270102，结束后删除。未做界面自测。
- 公共组件文档未收录 ImportResultHost，未改组件索引。
- 停在 built，待产品评审。未推送，未合 main，未部署，未打包。
- 评审栏仍空。


## Plan Change Log

- 2027-01-02 新草稿。依据产品经理PRD ask-byb73p。代码基线 origin/main 6cf9833cc18c7f64d3c2c6ce3f00230fa3cd1078。只写仓库外草稿，未提交，未改代码。评审栏留空。
- 2027-01-02 实现完成，状态改为 built。计划提交与实现提交分开。评审栏留空。
