---
title: '知识包详情学习材料'
type: feature
ticket: ''
created: '2026-12-27'
status: draft
baseline_revision: 'd78067743ddcca36e19edd49d9543ccadfb44eb6'
route: full
route_source: pinned
risk: high
review: product
review_source: 产品经理PRD
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/正式PRD · 知识包详情学习材料（确认 v1.0.0 · 2026-12-27）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/组件规格 · 录音公共组件与导入结果全局弹框（确认 v1.0.0 · 2026-12-27）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/交互流程 · 知识包详情学习材料（草稿 v0.1.0 · 2026-12-27 · 待核对）.md'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/index.html'
---

# 计划 · 知识包详情学习材料（草稿 · 2026-12-27）

- 路线：BMAD 完整路线（route: full）。不走一次性路线。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改代码，不合 main，不部署，不打包。
- 代码基线：origin/main `d78067743ddcca36e19edd49d9543ccadfb44eb6`。主仓工作区未改。
- 实施依据：辉 2026-12-27 19:39 原文要求基于分层稿导出后交给全栈开始实施。这就是按分层稿开始实施的依据。不另等一句「设计已确认」。
- 上一版备份：同目录 `计划 · 知识包详情学习材料（草稿 · 2026-12-27）.md.bak-20261227-before-review`。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。

## 产品经理退回意见与本版处理

1. 按辉 2026-12-27 19:39 原文，以分层稿导出作为开始实施的依据。本轮仍只交计划。
2. 卡片收藏、编辑读取与保存、删除卡片、移动卡片、删除笔记、笔记润色、把录音摘要拼回笔记、子卡组从属、导入设置三项、最终卡片数、逐条思考过程、Lessons 列表，都是确认 PRD 的成功路径。纳入本切片补齐所需服务端能力，不改成只做界面，也不留到以后。
3. 下面写清这些能力怎么补、客户端怎么接。新增路径和字段都标明「本切片拟新增」，不是现有接口。失败时不假装成功。
4. 右下角悬浮 + 是参考图里叠在卡片右侧、Study deck 上方的圆形 +。底部学习栏右侧、三个 tab 都有的「添加知识点」不是这颗，保留，不删。
5. 移动目标页点返回：不提交移动，回到学习材料。
6. Add a lesson 进入 AI 聊天页中，选中分步课程时点重新生成之后的那一页。已有分步课程时，点 Add a lesson 直接落到点「重新生成」后立刻出现的确认框，不停在聊天页等用户再点一次「重新生成」。确认框仍是标题「重新生成」，正文「确认将覆盖老版，不可恢复」，上「生成新版」，下「确认覆盖」。还没有分步课程时，打开 AI 聊天页并选中「分步课程」，主按钮是「开始课程」，不弹出覆盖确认。
7. 麦克风尚未询问时，正文只用「Qlutch 需要使用麦克风来录制音频。」，不加已有录音页多出来的那句。按钮仍是上「继续」、下「暂不」。

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 知识包详情的「学习材料」仍是旧内容：分享卡文案是「分享知识包，赚金币」，快捷入口只有「添加导入」「添加笔记」，区块旁还有 +，还有划词提示。卡片更多、编辑、移动、删除、笔记详情、录音条、导入第 1 步和可在离开页面后出现的结果弹框都还没有。确认 PRD 要求的收藏、编辑、删除、移动、子卡组、笔记处理和导入结果数据，现有对外接口也还没有。

**Approach:** 只改 Android 与 iOS 的 Materials tab 内容，并在本切片补齐这些成功路径所需的服务端能力。样式以分层 Bridge code 为准。产品口径以确认 PRD 为准。交互流程与确认 PRD 冲突时以确认 PRD 为准。新增接口先标明是拟新增，再由客户端接入。失败时不假装成功。

成功信号：用户从已有知识包详情进入学习材料后，有内容态和空状态、卡片整理、导入、笔记、课程和子卡组都按下面逐条路径到达确认 PRD 的成功结果；顶部返回、分享、搜索、更多，以及 Path / Materials / Leaderboard 与改前一致。

## Boundaries & Constraints

**Always:**

- 只做 Android 与 iOS，不做鸿蒙。已合入的鸿蒙代码不动。
- 学习材料只改 Materials tab 内容。顶部返回、分享、搜索、更多，以及 Path / Materials / Leaderboard 不变。
- 有内容首页快捷入口按确认 PRD 横滑，包含 Add import、Add notes、Add a lesson、Add a subdeck。
- 有内容时能看到 Share deck → earn coins。文案按确认 PRD，不改成稿面上的「分享知识包，赚金币」。看不到 Add cards，看不到右下角悬浮 +。
- 右下角悬浮 + 指参考图里叠在卡片右侧、Study deck 上方的圆形 +。底部学习栏右侧、三个 tab 都有的「添加知识点」不是这颗，保留，不删。
- 空状态只出现 Add import、Add PDF、Add notes、Add a lesson，没有分享卡。
- 删除笔记确认后回到学习材料页，并刷新 Notes。
- 导入中途关闭即取消，不保留已选内容。
- 导入结果弹框须能在离开学习材料页后出现。
- 首页与学习材料共用 ImportSheetHost。学习材料的新导入流程不改首页导入的既有步骤、提交和关闭。
- 公共组件内部样式不改。已有公共组件只调用，不按本切片改写内部样式。
- 样式以分层 Bridge 的 index.html 与 styles.css 为准。画板 PNG 只作对照，不作样式源。不调用 Figma Dev。
- 不安排测试专家，不做界面自测、截图和自测回执。后续实施可以做编译、单元测试和 BMAD 构建本身要求的代码检查。本轮不执行。
- 计划和第一笔代码不得在同一次提交。核对通过后，计划单独提交，然后才改代码。本轮不提交。
- 确认 PRD 的成功路径都在本切片补齐，包括所需服务端能力。不把这些功能降成只做界面。

**Never:**

- 不改知识包详情顶部菜单，不改学习路径和排行榜的内容。
- 不删底部学习栏右侧的「添加知识点」。
- 不做 Cards、Imports、Lessons 旁的 +，不做参考图里的右下角悬浮 +，不做 Cards 页右上角 +，不做 Notes 右侧 +。
- 不做「Tap and drag to highlight key terms」，不做 Generate study note，不显示 Add cards。
- Magic Import 不做 PowerPoint、YouTube、See more。拍照来源不做 Show more。
- 不新做分享面板。笔记分享暂时只留入口。
- 不改首页 ImportSheetHost 的默认行为来迁就学习材料。
- 不把结果弹框改成底部半弹 PublicSheet。
- 不把已有整页录音页拿来替换笔记详情底部录音条。
- 不把拟新增接口写成现有接口。
- 不在本轮提交、合 main、部署、打包或装真机。

## I/O & Edge-Case Matrix

每条都写：从哪里进入、前置条件、会不会发请求、成功后看到什么、失败后看到什么。

| ID | 路径 | 从哪里进入 / 前置条件 | 请求 | 成功后看到什么 | 失败后看到什么 |
|----|------|----------------------|------|----------------|----------------|
| P01 | 进入学习材料 | 用户打开某个已有知识包详情。详情默认停在学习路径，再点「学习材料」。前置：该知识包存在且能打开。 | 会。打开详情时已有详情、地图、材料列表、题卡列表、排行榜请求。本切片再请求拟新增的收藏列表、子卡组列表和 Lessons 列表。切 tab 本身不再另发一套。 | Materials 内容换成新的有内容态或空状态。顶部和三个 tab 不变。 | 知识包不存在时仍是已有「找不到对应内容」。打开失败时仍是已有失败文案。登录失效走已有登录失效处理。 |
| P02 | 从学习材料离开再回来 | 在学习材料点顶部返回离开，或切到学习路径、排行榜后再点回学习材料。前置：仍是同一个知识包。 | 回到详情或重新打开时会再拉已有列表和本切片拟新增的列表。只切 tab 不新发请求。 | 仍停在该知识包的学习材料，内容按最新列表。 | 重新加载失败时沿用详情已有失败页，不出现半截新材料。 |
| P03 | 有内容首页 | 进入学习材料，且该包已有卡片、笔记、导入、课程或子卡组中的内容。 | 会。用已有材料列表和题卡列表，加上拟新增的收藏、子卡组和 Lessons 列表。 | 横滑快捷入口含 Add import、Add notes、Add a lesson、Add a subdeck。分享卡文案是 Share deck → earn coins。有对应内容时出现 Starred cards、Cards、Notes、Imports、Lessons、Subdecks。Subdecks 右侧 + 保留。底部仍是已有「开始学习」，学习栏右侧「添加知识点」保留。 | 列表请求失败时不把有内容画成空状态。沿用详情已有失败表现。 |
| P04 | 有内容首页不出现的入口 | 同 P03。 | 不因隐藏入口发请求。 | 看不到 Add cards，看不到 Cards、Imports、Lessons 旁的 +，看不到 Notes 右侧 +，看不到划词提示，看不到 Generate study note，看不到参考图里叠在卡片右侧、Study deck 上方的圆形悬浮 +。底部学习栏的「添加知识点」仍在。 | 无单独失败态。 |
| P05 | 空状态 | 进入学习材料，且该包没有可展示的学习材料内容。 | 会。仍读已有材料和题卡列表，以及拟新增的收藏、子卡组和 Lessons 列表。 | 只出现 Add import、Add PDF、Add notes、Add a lesson。没有分享卡。Study deck 保持固定位置，即已有底部「开始学习」。 | 列表失败时不误显示空状态。 |
| P06 | 快捷入口 Add import | 有内容横滑里的 Add import，或空状态的 Add import。前置：已在该知识包学习材料。 | 打开 Magic Import 本身不发请求。 | 打开 Magic Import，只保留拍照、PDF、笔记。 | 无网络时仍可打开选择层。后续提交失败见导入路径。 |
| P07 | 空状态 Add PDF | 空状态点 Add PDF。 | 打开文件选择前不发业务请求。选中文件后进入第 1 步，仍未提交。 | 进入 Magic Import 的 PDF，随后是导入第 1 步的 PDF 态，显示 PDF 图标和文件名。 | 用户取消系统文件选择时回到进入前，不保留已选内容。 |
| P08 | 快捷入口 Add notes | 有内容或空状态点 Add notes。 | 打开粘贴笔记不发请求。 | 打开粘贴笔记。Continue 后先进入第 1 步笔记来源，不直接保存。 | 关闭粘贴笔记即取消，不保留已输入内容。 |
| P09 | 点导入材料 | 有内容首页点 Imports 里的一条导入材料。 | 打开流程不发请求。 | 进入与 Add import 相同的 Magic Import。 | 同导入中途关闭：取消，不保留已选内容。 |
| P10 | 卡片本身不可点 | 有内容首页或 Cards 列表点卡片正文。 | 不发请求。 | 不进入详情，不翻转。 | 无。 |
| P11 | Cards 查看全部、倒序、搜索 | 有内容首页点 Cards 的 View all。 | 会。列表数据来自已有题卡列表。搜索只在本地按标题过滤。 | 进入 Cards 全部列表。列表倒序。搜索只按标题过滤。右上角没有 +。 | 题卡列表失败时不展示伪造列表。 |
| P12 | 卡片更多 | 在卡片上点更多。前置：该卡属于当前卡组。 | 打开菜单不发请求。收藏状态来自已加载的拟新增收藏列表。 | 普通卡菜单：收藏、编辑、分享、移动、删除。收藏卡菜单第一项为取消收藏。 | 无。 |
| P13 | 收藏与取消收藏 | 从卡片更多点收藏或取消收藏。 | 会。调用本切片拟新增的收藏和取消收藏接口。 | 收藏或取消收藏后更新收藏区数量。取消最后一张收藏后，整个 Starred cards 区块消失。 | 请求失败时收藏状态和数量保持原样，不假装已收藏或已取消。 |
| P14 | 编辑进入 | 卡片更多点 Edit。 | 会。调用本切片拟新增的单张卡片读取。现有题卡列表只返回 card_id、pack_id、node_id、position、title。库表 knowledge_practice_cards 已有 card_type、stem、options、correct_option_ids，但现有列表接口明确不返回这些字段。 | 进入编辑卡片，带出题型、题干、选项和正确答案。单选可在 Card text 和 Multiple choice 之间切换，切换不改题型、不丢内容。多选没有这个切换。判断题可点 True 或 False。 | 读取失败时不进入可保存的编辑，也不用标题拼出假内容。 |
| P15 | 编辑保存 | 编辑页点右上角勾。 | 会。调用本切片拟新增的卡片保存。 | 无改动时勾为灰色且不能保存。有改动时勾高亮且能保存。空内容不能保存。保存成功回学习材料，卡片内容已更新。 | 保存失败时留在编辑页，不回到学习材料并假装已保存。 |
| P16 | 编辑返回 | 编辑页点返回。 | 无改动返回不发请求。有改动且选择依然退出也不保存。 | 无改动返回，直接回学习材料。有改动返回，出现「退出后，已修改内容不会保留」，按钮「依然退出」「返回修改」。返回修改留在编辑页。依然退出回学习材料，不保存。确认框复用 PublicConfirmDialog，不改它的内部样式。 | 无。 |
| P17 | 编辑选项规则 | 在编辑页改选项。 | 本地编辑不发请求。保存见 P15。 | 减号删除选项，至少留 2 个。单选正确答案在 Card text 的 Back 里改。选项上的勾不可点，只标记正确答案。单选 Multiple choice 不出现 Whole back 和该行另一个按钮。多选里 Does apply 是正确项，Doesn't apply 是错误项，不能重新分组，只能手改。全部输入非空时 Add option 才可点。判断题点 True 或 False 改答案。 | 无。 |
| P18 | 移动卡片 | 卡片更多点 Move，进入移动选择态，再选目标。 | 会。目标列表用已有 GET /v1/knowledge/catalog/mine，并用拟新增的子卡组从属标出「子」。提交调用拟新增的卡片移动。现有 POST /v1/knowledge/packs/{pack_id}/moves 是移动知识包，不拿来移动卡片。 | 移动立即生效，不确认。当前卡组不能作为目标，隐藏。子卡组可作为目标，同级展示，名称左侧「子」标记。移动后留在当前卡组学习材料页，并刷新卡片列表。 | 移动失败时留在当前卡组，卡片列表不假装已移动。 |
| P19 | 移动中途返回 | 移动目标页点返回。 | 不提交移动，不发移动请求。 | 不提交移动，回到学习材料。 | 无。 |
| P20 | 删除卡片 | 卡片更多点 Delete，进入删除选择态。可继续选卡片，可用 Select all。 | 会。调用本切片拟新增的卡片删除。服务端内部已有 DeletePracticeCards，只用于生成后裁剪，没有对外接口。 | 点红色 Delete 不再确认。删除后回学习材料并刷新卡片。 | 删除失败时不从列表里去掉卡片。 |
| P21 | 卡片分享 | 卡片更多点 Share。 | 调用已有分享。已有分享会走已有分享请求。 | 打开已有 ShareFlows，不新做分享面板。关闭后回到原来的学习材料。 | 分享失败沿用已有分享失败表现。 |
| P22 | 有内容分享卡 | 有内容学习材料点 Share deck → earn coins。 | 调用已有分享，会走已有分享请求。 | 打开已有分享公共组件。文案保持 Share deck → earn coins。 | 分享失败沿用已有分享失败表现。 |
| P23 | Magic Import 拍照来源 | Magic Import 点拍照。 | 打开相机、相册或文件管理前不提交导入。 | 拍照来源只有 Camera、Photos、Image from files。Camera 开相机，Photos 开相册，Image from files 开文件管理。选好后进入第 1 步照片态。 | 关闭拍照来源即取消，不保留已选内容。系统选择取消时不进入第 1 步。 |
| P24 | 导入第 1 步 | 已选照片、PDF 或笔记后。 | 第 1 步展示和删除来源不发请求。 | 点 Import 打开 Save cards into。缩略图 X 删除该来源。照片来源的加号重新进入相机或相册。当前来源是文件、PDF 或笔记时，加号打开 Magic Import。PDF 按 PDF 图标和文件名展示。笔记来源缩略图按确认口径：参考 photograph-06，把 PDF 改成 note，下方是名称。 | 来源全部删掉后，Import 不可点。 |
| P25 | 导入中途关闭 | 在 Magic Import、拍照来源、第 1 步、粘贴笔记或 Save cards into 中途关闭。 | 关闭不提交，不发导入请求。 | 取消本次导入，不保留已选内容。再次进入是空白的新流程。 | 无。 |
| P26 | Save cards into、设置、选择卡组 | 第 1 步点 Import。 | 打开这些层不提交。Save 时上传并创建导入任务，并把设置三项交给本切片拟扩展的导入请求。选择卡组列表读已有 catalog/mine。 | 齿轮打开导入设置。三项是目标卡片数、给 AI 的说明、保留原文。关掉开关会隐藏下方输入。目标数量为空仍可 Save，由 AI 决定数量。关闭设置页回到 Save cards into。卡组下拉打开选择卡组。New deck + 打开 Add subdeck。 | 保存失败时 toast「生成失败」，停在学习材料页，不假装已按设置生成。 |
| P27 | 保存到其他卡组或新建卡组 | 在 Save cards into 选了其他卡组，或新建卡组后 Save。 | Save 走已有上传地址、上传，以及拟扩展的创建导入。新建子卡组走拟扩展的创建知识包，带上父卡组。 | 新建成功后回到 Save cards into，列表刷新，默认显示刚新增的卡组。Save 成功后仍回到当前卡组的学习材料，不是保存进去的那个卡组。成功弹框标题显示当前卡组名称。 | 新建失败时不把未创建的卡组写进列表。 |
| P28 | 停留在生成弹框 | Save 成功后回到当前卡组学习材料，顶部出现结果弹框。 | 会。提交导入后轮询已有 GET /v1/knowledge/jobs/{id}，并读取本切片拟扩展的逐条思考和最终卡片数。 | 先是思考中，思考过程逐条更新。文案由 AI 提供，句式参考 AI 聊天页点「开始记忆」后生成题卡时的思考过程。成功时显示最终卡片数，并有 Start quiz。 | 停留在该弹框时如果失败，toast「生成失败」。这条不改成失败弹框。导入失败时 toast「生成失败」，停留在学习材料页。 |
| P29 | 关闭顶部弹框后仍在学习材料 | 思考中点右上角关闭。 | 关闭只关弹框，不取消后台生成。之后继续查询任务。 | 弹框消失，停在学习材料页。生成继续在后台。完成时结果弹框再次出现，显示最终卡片结果。 | 后台失败时用思考过程弹框提示，不展示 Start quiz。 |
| P30 | 离开学习材料页后的结果弹框 | 关闭思考弹框后，离开学习材料，例如返回、切 tab 后离开详情，或去别的页面。 | 会。后台继续查询导入任务。弹框挂在应用根上，不挂在学习材料页内部。 | 后台完成时，即使用户已经离开学习材料页，结果弹框仍然出现。 | 后台失败时，即使用户已经离开学习材料页，失败弹框也要出现。 |
| P31 | 后台失败文案与关闭 | 后台生成失败，弹框出现。 | 会。读取任务失败状态。文件名来自这次导入材料自己的文件名。 | 有文件名时：「${文件名称}，生成题卡失败」。没有文件名时，例如照片或粘贴笔记：「上一次导入的材料，生成题卡失败」。保存目标不是当前卡组时，仍用这次导入材料自己的文件名。失败弹框没有 Start quiz，右上角有关闭。关闭只关掉弹框。 | 同上，失败就是这条失败弹框。 |
| P32 | Start quiz | 成功结果弹框点 Start quiz。 | 进入已有分步课程时，走已有课程请求。 | 进入当前卡组的分步课程讲解和练习。即使卡片保存进了别的卡组，也进入当前卡组。 | 课程打不开时沿用已有课程失败表现，不改跳到保存进去的卡组。 |
| P33 | 导入成功后的学习材料 | 导入成功并回到当前卡组学习材料。 | 会。刷新已有材料列表。 | 能看到笔记模块和 Imports 模块。 | 刷新失败时不展示过期的成功列表冒充已刷新。 |
| P34 | 点课程卡 | 有内容首页点 Lessons 里的课程卡。 | 会。Lessons 列表来自本切片拟新增的课程列表。进入课程走已有分步课程。 | 进入分步课程页。 | 列表失败时不展示伪造课程。课程打不开时沿用已有课程失败表现。 |
| P35 | Add a lesson | 有内容横滑的 Add a lesson，或空状态的 Add a lesson。 | 打开时，若要判断是否已有分步课程，会请求拟新增的 Lessons 列表。之后的生成走已有课程请求。 | 已有分步课程时，点 Add a lesson 直接落到点「重新生成」后立刻出现的确认框，不停在聊天页等用户再点一次「重新生成」。确认框标题「重新生成」，正文「确认将覆盖老版，不可恢复」，上「生成新版」，下「确认覆盖」。还没有分步课程时，打开 AI 聊天页并选中「分步课程」，主按钮是「开始课程」，停在选中分步课程后的聊天页，不弹出覆盖确认。成功后返回学习材料页，并刷新 Lessons。 | 失败用公共 toast「生成失败」，留在当前页。 |
| P36 | Add a subdeck | 有内容横滑的 Add a subdeck，或 Subdecks 右侧 +，或 Save cards into 的 New deck +。 | 会。调用拟扩展的创建知识包，写入父卡组。 | 打开 Add subdeck。添加成功后，学习材料出现子卡组。从 Save cards into 新建时，回到 Save cards into 并默认显示新卡组。 | 子卡组名为空时不能点 Add deck。任一输入为空时 Add another 为灰。创建失败时不出现新的子卡组。 |
| P37 | 子卡组行与更多 | 点 Subdecks 里的一行，或点该行更多。 | 进入子卡组详情会发该包的已有详情请求。更多菜单里的分享走已有分享。 | 点子卡组行，进入该子卡组的知识包详情。更多菜单与知识包首页知识包卡片更多菜单相同：编辑、分享、移动、复制、归档。 | 子卡组不存在或打不开时，沿用详情已有找不到或失败表现。 |
| P38 | 「In:」选择卡组 | Add subdeck 点「In:」。 | 打开选择卡组可读已有 catalog/mine。 | 打开选择卡组页。 | 目录失败时不展示伪造卡组。 |
| P39 | 笔记详情 | 点笔记卡片。前置：该条材料的 source 是 paste_note。 | 会。列表没有正文。用已有 GET /v1/knowledge/materials/{material_id}/read-url 取读取地址，再读正文。 | 打开笔记详情，展示笔记全文。 | 读取失败时不展示空白全文冒充成功。 |
| P40 | 笔记详情 Study、分享、更多 | 笔记详情点 Study、分享或更多。 | Study 进入已有分步课程会发已有请求。分享调用已有分享。更多打开菜单不发请求。 | Study 进入分步课程的讲解和练习。分享调用已有分享公共组件，暂时只留入口，不出现新的分享面板。更多只出现删除。 | Study 或分享失败沿用已有失败表现。 |
| P41 | 开始录音 | 笔记详情底部麦克风。前置：麦克风已授权。 | 开始录音先在本机录。之后生成笔记时才上传。 | 出现底部录音条，进入录音中。Generate notes 是组件内部固有元素，置灰不可点。外观是底部录音条，不换成整页录音页。 | 未授权见 P43、P44，不得开始录音。 |
| P42 | 暂停、继续、删除这段录音 | 录音中点暂停。 | 暂停、继续、删除本段录音是本地操作，不发删除笔记请求。 | 暂停后出现麦克风和红色垃圾桶，仍显示 Generate notes，可以点。点麦克风继续录音。点垃圾桶删掉这段录音，回到未录音的笔记页。 | 无。 |
| P43 | 麦克风未授权，尚未询问 | 笔记详情点麦克风，且尚未弹出过系统麦克风权限。 | 不开始录音，不发录音请求。点「继续」后才出现系统权限框。 | 引导弹框正文只用「Qlutch 需要使用麦克风来录制音频。」，不加已有录音页多出来的「录音会先保存在本机……」。按钮上「继续」、下「暂不」。「继续」后出现系统麦克风权限框。「暂不」关闭弹框，停在笔记详情，不开始录音。 | 用户拒绝系统权限后，不开始录音。 |
| P44 | 麦克风未授权，已拒绝 | 笔记详情点麦克风，且已经拒绝过麦克风。 | 不开始录音。 | 正文为「需要麦克风权限才能录音。可以到系统设置里打开。」按钮「去设置打开」和「暂不」。「去设置打开」进入系统设置。「暂不」关闭弹框，停在笔记详情，不开始录音。 | 从设置返回后若仍未授权，仍不开始录音。 |
| P45 | Generate notes | 暂停后点 Generate notes。 | 会。调用本切片拟新增的笔记录音摘要接口。可复用已有录音上传地址和录音任务的转写能力，但现有录音生成会另产学习笔记，不会把摘要拼回这份笔记。 | 先把笔记音频整理成文字，再把文字交给 AI 做摘要，摘要出现在笔记最后面。 | 失败 toast「生成笔记失败，请重试」。原文不被改掉。 |
| P46 | AI 润色 | 笔记详情底部右侧 AI 润色。 | 会。调用本切片拟新增的笔记润色。 | 成功后替换全文。 | 失败 toast「AI润色失败，请重试」。原文保持不变。 |
| P47 | 删除笔记 | 笔记详情更多点删除。 | 确认删除时调用本切片拟新增的删除笔记。现有 DELETE 只有分步课程。 | 出现「删除笔记后，不可恢复」。按钮上「返回」，下「确认删除」。点返回不删除，停在笔记详情。点确认删除后回到学习材料页，并刷新 Notes。确认框复用 PublicConfirmDialog。 | 删除失败时不离开笔记详情，也不从 Notes 里去掉这条。 |
| P48 | Study deck 与 Study starred cards | 底部已有「开始学习」，或收藏区的 Study starred cards。 | 走已有开始学习流程，会发已有练习请求。Study starred cards 使用拟新增收藏列表里的卡片。 | 进入已有学习流程。Study starred cards 走同一流程。 | 沿用已有开始学习失败表现。不把底部按钮改名。 |
| P49 | 首页导入不被改坏 | 从首页打开已有导入。前置：不经过学习材料。 | 仍走首页现有 ImportSheetHost。拟扩展的导入字段都是可选，首页不传这些字段时行为不变。 | 首页导入的入口、步骤、提交、关闭和进入挖掘或聊天的去向与改前一致。 | 首页导入失败仍是现有失败提示。 |

</frozen-after-approval>

## 现有服务端核对

对照 origin/main `d78067743ddcca36e19edd49d9543ccadfb44eb6`。下面这些是现有能力，不是本切片新造的。

- 知识包：knowledge_packs 没有父卡组字段。已有 GET /v1/knowledge/catalog/mine、POST /v1/knowledge/packs、GET /v1/knowledge/packs/{pack_id}。已有 POST /v1/knowledge/packs/{pack_id}/moves 移动的是知识包，不是卡片。
- 材料：knowledge_materials 有 object_key。已有 GET /v1/knowledge/packs/{pack_id}/materials，列表不返回正文。已有 GET /v1/knowledge/materials/{material_id}/read-url。没有删除笔记、润色、把录音摘要拼回笔记的对外接口。
- 题卡：knowledge_practice_cards 已有 card_type、stem、options、correct_option_ids。已有 GET /v1/knowledge/packs/{pack_id}/practice-cards 只返回元数据：card_id、pack_id、node_id、position、title。没有收藏、单张读取、保存、对外删除、卡片移动。内部 DeletePracticeCards 用于生成后裁剪，没有对外暴露。
- 导入：已有上传地址、POST /v1/knowledge/imports、GET /v1/knowledge/jobs/{id}。knowledge_jobs 只有一条 progress_message，状态有 accepted、running、map_ready、failed。导入请求没有目标卡片数、给 AI 的说明、保留原文。任务响应没有逐条思考数组，也没有最终卡片数。
- 课程：knowledge_step_courses 已有。已有 POST 确保分步课程。没有按知识包列出 Lessons 的 GET。
- 录音：已有录音上传和录音笔记任务。成功后生成的是单独的学习笔记，不会把摘要追加到当前这份笔记末尾。
- 分享：已有知识包分享。

## 本切片拟新增的服务端能力

下列路径和字段都是本切片拟新增或拟扩展，不是现有接口。只覆盖确认 PRD 的成功路径，不超出 PRD。失败返回错误，客户端保持原数据，不假装成功。

1. 卡片收藏。拟新增表 knowledge_practice_card_stars，字段 user_id、pack_id、card_id、created_at。拟新增 PUT /v1/knowledge/packs/{pack_id}/practice-cards/{card_id}/star 收藏，DELETE 同一路径取消收藏，GET /v1/knowledge/packs/{pack_id}/starred-cards 返回收藏卡片。客户端在卡片更多里调用，成功后刷新收藏区。失败不改收藏状态。
2. 编辑读取与保存。拟新增 GET 与 PUT /v1/knowledge/packs/{pack_id}/practice-cards/{card_id}。读取返回 card_id、card_type、stem、options、correct_option_ids。保存提交同样这些可改字段。不改现有列表只返回元数据的约定。客户端打开编辑时读取，点勾时保存。读取失败不进入可保存编辑。保存失败留在编辑页。
3. 删除卡片。拟新增 POST /v1/knowledge/packs/{pack_id}/practice-cards/deletes，字段 card_ids。服务端复用内部删除存储，并删除对应收藏记录。客户端在删除选择态点红色 Delete 后调用，成功后刷新卡片。失败不从列表去掉卡片。
4. 移动卡片。拟新增 POST /v1/knowledge/packs/{pack_id}/practice-cards/moves，字段 card_ids、target_pack_id。不复用移动知识包的接口。目标不能是当前卡组。子卡组可以作为目标。客户端提交成功后留在当前卡组并刷新。移动目标页点返回不调用这个接口。失败不假装已移动。
5. 删除笔记。拟新增 DELETE /v1/knowledge/materials/{material_id}，只允许删除本人的 paste_note。删除材料行和对象内容，并处理任务引用，使 Notes 不再出现这条。客户端确认删除后调用，成功后回到学习材料并刷新 Notes。失败留在笔记详情。
6. 笔记润色。拟新增 POST /v1/knowledge/materials/{material_id}/polish。成功后替换这份笔记的存储全文。失败不改原文。客户端成功后替换全文，失败 toast「AI润色失败，请重试」。
7. 把录音摘要拼回笔记。拟新增 POST /v1/knowledge/materials/{material_id}/recording-summaries。客户端先用已有录音上传地址上传音频，再提交录音材料标识。服务端转写、做摘要，并追加到这份笔记末尾。不走现有录音笔记成功后另建学习笔记的结果。失败不改原文，客户端 toast「生成笔记失败，请重试」。
8. 子卡组从属。拟新增 knowledge_packs.parent_pack_id。拟扩展 POST /v1/knowledge/packs，增加可选 parent_pack_id。不传时保持现有创建行为。拟新增 GET /v1/knowledge/packs/{pack_id}/subdecks，返回该包的子卡组。客户端创建成功后刷新 Subdecks，或在 Save cards into 里默认选中新卡组。失败不出现新子卡组。
9. 导入设置三项。拟扩展 POST /v1/knowledge/imports，增加可选 target_cards、ai_instruction、keep_original。不传时保持现有导入行为，首页导入不变。target_cards 为空时由 AI 决定数量。客户端在 Save 时带上这三项。失败 toast「生成失败」，不假装已按设置生成。
10. 逐条思考过程和最终卡片数。拟扩展 GET /v1/knowledge/jobs/{id}，增加 thinking_steps 数组和 card_count。保留现有 progress_message。客户端轮询时按 thinking_steps 逐条更新思考过程，成功时用 card_count 显示最终卡片数。失败不把未完成显示成成功卡片数。
11. Lessons 列表。拟新增 GET /v1/knowledge/packs/{pack_id}/step-courses，返回未删除课程的 course_id、course_title、node_id。客户端用它展示 Lessons，并判断 Add a lesson 时是否已有分步课程。列表失败不展示伪造课程。

## Code Map

只定位，本轮不改这些文件。

- Android 知识包详情：apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt、PackPageLogic.kt。MaterialsList 现有分享卡「分享知识包，赚金币」、两个入口「添加导入」「添加笔记」、区块旁 +、划词提示。底部学习栏右侧「添加知识点」保留。
- iOS 知识包详情：apps/ios/Qlutch/Home/PackPage.swift。同样的旧材料内容和底部「添加知识点」。
- 首页与详情共用导入：Android 与 iOS 的 ImportSheetHost。学习材料新导入单独做，不改首页默认行为。
- 公共组件：ShareFlows、PublicConfirmDialog、PublicSheet、PublicScrim、TopToast、知识包卡片更多菜单 PackMenuAction。只调用，不改内部样式。
- 结果弹框挂载：apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt，apps/ios/Qlutch/ContentView.swift，使离开学习材料后仍能出现。
- AI 聊天：Android 与 iOS 的分步课程主按钮。已有课程时文案是「重新生成」，没有时是「开始课程」。点「重新生成」后的确认框已有：标题「重新生成」，正文「确认将覆盖老版，不可恢复」，上「生成新版」，下「确认覆盖」。现有入口参数只有 from_flow、photo_paths、session_id，没有知识包标识，也没有预选「分步课程」的入口。本切片在客户端增加从 Add a lesson 打开的入口，不改其他聊天入口。已有分步课程时，这个入口直接打开点「重新生成」后立刻出现的确认框，不要求用户再点一次「重新生成」。还没有分步课程时，打开 AI 聊天页并选中「分步课程」，主按钮是「开始课程」。
- 录音权限文案：已有录音页未询问时的正文在「Qlutch 需要使用麦克风来录制音频。」之后还有「录音会先保存在本机，上传后才会归入……的学习笔记。」笔记详情未询问时不用这句多出来的话。
- 服务端：知识包、材料、题卡、导入任务、分步课程、录音任务的现有处理。本切片按上一节拟新增能力补齐。

## Tasks & Acceptance

**Execution:**

- [ ] 核对通过后，先单独提交本计划。本轮不做。
- [ ] 计划单独提交之后，再补齐上列服务端能力，并改 Android 与 iOS 学习材料。本轮不做。
- [ ] 不改鸿蒙，不动主仓未提交的图标、BMAD 规则和 Gizmo 调研。

**Acceptance Criteria:**

- Given 用户从已有知识包详情点「学习材料」，when 该包有内容，then 快捷入口横滑包含 Add import、Add notes、Add a lesson、Add a subdeck，分享卡是 Share deck → earn coins，看不到 Add cards 和参考图里的右下角悬浮 +，底部学习栏右侧「添加知识点」仍在。
- Given 该包没有学习材料内容，when 进入学习材料，then 只出现 Add import、Add PDF、Add notes、Add a lesson，没有分享卡。
- Given 确认 PRD 的收藏、编辑、删除、移动、笔记删除、润色、录音摘要、子卡组、导入设置、思考过程、最终卡片数和 Lessons，when 用户走对应成功路径，then 本切片补齐的服务端能力返回成功结果，客户端展示该结果。失败时不假装成功。
- Given 移动目标页，when 点返回，then 不提交移动，回到学习材料。
- Given Add a lesson，when 已有分步课程，then 直接落到点「重新生成」后立刻出现的确认框，不等用户再点一次「重新生成」。when 还没有分步课程，then 打开 AI 聊天页并选中「分步课程」，主按钮是「开始课程」，不弹出覆盖确认。
- Given 笔记详情麦克风尚未询问，when 出现引导，then 正文只有「Qlutch 需要使用麦克风来录制音频。」，按钮上「继续」、下「暂不」。

## Design Notes

- 分层稿：figma-files/知识包详情学习材料-分层稿-20261227/code/index.html 与 styles.css。
- 有内容分享卡在稿面上仍写「分享知识包，赚金币」。实施文案按确认 PRD 用 Share deck → earn coins。
- 辉 2026-12-27 19:39 原文要求基于分层稿导出后交给全栈开始实施。这是按分层稿开始实施的依据。

## Verification

本轮只交计划，不编译、不改代码、不跑界面自测。后续实施时做编译、单元测试和 BMAD 构建本身要求的代码检查。界面由辉手动测试。

## Open Questions

无。拟新增路径和字段是本切片提议，核对时按提议看待，不当成已经存在的接口。

## Plan Change Log

- 2026-12-27：按产品经理退回意见改计划。修改前备份为 `计划 · 知识包详情学习材料（草稿 · 2026-12-27）.md.bak-20261227-before-review`。本轮仍只交计划，不提交，不改代码。
- 2026-12-27：只改 P35。已有分步课程时，Add a lesson 直接落到重新生成确认框。修改前备份为 `计划 · 知识包详情学习材料（草稿 · 2026-12-27）.md.bak-20261227-before-p35`。本轮仍不提交，不改代码。

## Review

- 结论：通过。分支 tip e232e5c3c639eac2e4d1ea674866a6b363c3355c。
- 必改：无。
- 建议：结果弹框刚打开、第一次轮询前，两端仍先显示本地占位「正在整理知识点…」。不单独退回。
