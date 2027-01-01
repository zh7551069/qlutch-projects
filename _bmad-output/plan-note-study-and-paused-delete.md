---
title: '笔记开始学习与暂停录音删除'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '5c00691cb0e8a7081d134c08a1b1a7cdb7bda27c'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收清单 · 知识包详情学习材料（2027-01-01）.md'
  - '/Users/zenghui/qlutch-device-review/materials-accept-20270101/cont18/note_study.png'
  - '/Users/zenghui/qlutch-device-review/materials-accept-20270101/cont18/note_study2.png'
  - '/Users/zenghui/qlutch-device-review/materials-accept-20270101/cont18/mic_paused.png'
---

# 计划 · 笔记开始学习与暂停录音删除（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。本次改笔记详情「开始学习」的去向，以及暂停录音后删除按钮的可见图标，属于改功能或入口，不走一次性路线。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改代码，不合 main，不部署，不打包，不推送。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：origin/main 5c00691cb0e8a7081d134c08a1b1a7cdb7bda27c（Merge branch 'cursor/learning-materials-acceptance-20270102'）。主仓 checkout 仍在 3490cc01，且有未提交改动（Android 启动图标、figma-files/刷题卡/Gizmo-激励规则调研.md 等）。本切片不碰这些改动。看代码只用 git show origin/main，没有切换、还原、提交或清理主仓。
- 验收记录：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md，md5 8b31cd83a67061311dc9b7408798d583，43791 字节。其中 F28、F31 记录了这两条。
- 验收清单：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收清单 · 知识包详情学习材料（2027-01-01）.md，md5 2177df47d48a784be75842402118d61d，86317 字节。F31 预期：开始学习进入分步课程的讲解和练习。F28 预期：暂停后左侧是麦克风和红色垃圾桶。
- 截图：/Users/zenghui/qlutch-device-review/materials-accept-20270101/cont18/note_study.png 可见页头「课程内容」、标题「Badcase 自动化修复流程」、toast「生成失败，请重试」，正文空白。同目录 note_study2.png 中 toast 已消失，标题仍在，正文仍空白。同目录 mic_paused.png 可见笔记详情暂停录音条：左侧麦克风，旁边是空白白圆，没有红色垃圾桶。
- 范围：只含上述 2 条。Android 与 iOS 都覆盖。不改鸿蒙。
- 不回退：上一轮已修的添加课程进入聊天页时不再出现失败卡片；导入第 1 步已显示「初稿.pdf」和「mmexport1798807475584.jpg」。这两条不改。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。frontmatter 的 review 留空。
- 风险：medium。笔记「开始学习」和课程卡片共用 PackPage 的课程打开回调。录音条按清单属于公共组件口径，样式以组件内部为准；代码里这段录音条写在 MaterialsLibrary 内，没有单独的录音条组件文件。

## 设计确认状态

- 已确认问题（产品经理PRD ask-jwhyjg）：
  1. 笔记详情「开始学习」进入「课程内容 / Badcase 自动化修复流程」，正文空白，并出现 toast「生成失败，请重试」。随后 toast 消失，正文仍空白。
  2. 笔记详情暂停录音后，删除位置是空白白圆，没有红色垃圾桶。
- 锁住，不要改：
  - 上一轮 5 条已修结果，尤其是添加课程失败处理和导入第 1 步来源名。
  - 录音条的其他样式：条的颜色、圆角、麦克风、波形、时长、「生成笔记」。不按切片稿改公共组件的其他样式。
  - 「保存后生成后来出现了题卡」。
  - 中文文案。

## Intent

**Problem:** 学习材料新包复查确认 2 个问题：笔记详情「开始学习」没有进入分步课程的讲解和练习，而是停在空白的「课程内容」页并 toast「生成失败，请重试」；暂停录音后删除按钮是空白白圆，看不到红色垃圾桶。

**Approach:** 笔记详情「开始学习」继续按现有空 node_id 请求整包分步课程。这次失败是 ensure 返回 401 AUTH_EXPIRED，课程请求没有像学习材料请求那样刷新登录并重试。拟改两处：课程 ensure 在 AUTH_EXPIRED 时刷新并重试一次；整包课程生成时不要把 PDF 原始字节当作文字材料送给模型。重试或生成成功后，CourseLogic.bindContent 先进入 OutlineDone 章节页，页上有「开始课程」。点「开始课程」之后才进入第 1 步讲解。刷新登录解决不了生成失败。不另选学习路径节点。暂停录音后的删除按钮改为在白色圆底上画出可见的红色垃圾桶，不改录音条其他样式。

## Boundaries & Constraints

**Always:**

- Android 与 iOS 都改。
- 笔记详情「开始学习」成功后进入分步课程的讲解和练习。
- 暂停后左侧仍是麦克风，旁边是可见的红色垃圾桶。删除录音的现有行为不改。
- 录音条其他样式不改。

**Never:**

- 不回退添加课程失败处理和导入第 1 步来源名。
- 不改「保存后生成后来出现了题卡」。
- 不把未核对到的服务端失败原因写成定论。
- 不按切片稿改录音条的其他样式。

## 现状原因

### 1. 笔记详情「开始学习」

- 入口：Android MaterialsLibrary.kt 笔记详情底部「开始学习」调用 `onOpenCourse("")`，第 378 行。iOS MaterialsLibrary.swift 第 148 行同样调用 `onOpenCourse("")`。
- 宿主：Android PackPage.kt 第 444–446 行把这个字符串写入 `tutorNodeId` 并打开 `showTutorCourse`。iOS PackPage.swift 第 450 行同样写入 `tutorNodeId` 并打开课程。笔记入口传入的是空字符串。
- 学习材料里的课程卡片不是这条路径。Android 第 625 行、iOS 第 321 行点课程卡片时传入 `lesson.nodeId`。
- 打开后，Android CourseUi.kt 第 151–161 行在大纲生成页调用 `CourseRemote.ensure(accessToken, packId, nodeId)`。`CourseRemote.ensure` 第 87–89 行 POST `/v1/knowledge/packs/{packId}/step-courses`，body 带 `node_id`。iOS CourseView.swift 第 134 行同样 ensure。
- 失败时 Android 第 187 行 toast `AiChatLogic.FAIL_GENERATE`，常量是「生成失败，请重试」。失败后 `bindLoadError` 仍停在 `OutlineGenerating`。该页页头文案是「课程内容」（CourseUi.kt 第 255 行，iOS CourseView.swift 第 164 行）。`loadError` 非空时不画加载动效，正文位置是空白。
- 标题「Badcase 自动化修复流程」是课程初始标题在传入标题为空时的回退。Android CourseLogic.kt 第 351 行，iOS CourseLogic.swift 第 251 行。笔记入口没有传入课程标题。PackPage 从学习材料打开课程时也不改 `tutorNodeTitle`。
- 截图与上述页面一致：页头「课程内容」，标题「Badcase 自动化修复流程」，toast「生成失败，请重试」，正文空白。toast 消失后正文仍空白。
- 空 node_id 不等于没有课程。origin/main 的 EnsureStepCourse 只在 packID 为空时返回 VALIDATION_MISSING_FIELD，不拒绝空的 node_id。随后按 user_id、pack_id、node_id 查找已有课程；node_id 为空时就是查找或生成整包分步课程。聊天页开始课程也调用 CourseRemote.ensure(bearer, packId, "")，见 AiChatActivity.kt 第 687 行和第 1036 行。因此不能把笔记入口传入空节点本身写成这次失败原因，也不因此要求另选一个学习路径节点。
- 这次实际失败原因：内测 /opt/qlutch/log/api.log 在 2027-01-02 01:15:17（Asia/Shanghai）记录 POST /v1/knowledge/packs/pack_54e5ebab1398bd3d67a8a186ff513d46/step-courses，result=AUTH_EXPIRED。nginx access.log 同一秒记录这条 POST 为 401，响应 109 字节。cont18 的 note_study.png 修改时间是 2027-01-02 01:15:18（Asia/Shanghai），note_study2.png 是 01:15:21。验收清单写明「空状态验收」的 pack_id 是 pack_54e5ebab1398bd3d67a8a186ff513d46。这次 POST 之后没有紧接着的 /v1/identity/session/refresh。同一秒前后，01:14:24 的笔记正文请求是 ok，01:16:56 的材料读取也是 ok。
- 对照：2027-01-02 00:18:14 材料读取 AUTH_EXPIRED 后，00:18:15 有 session/refresh 成功并重试成功。课程请求没有走这条刷新。Android CourseRemote.request 直接使用传入 token，401 时不刷新。学习材料 MaterialsLibraryRemote.request 在 401 AUTH_EXPIRED 时用 refresh_token 刷新并重试一次。iOS CourseRemote.ensure 同样把传入的 accessToken 放进 Authorization，没有在这一处刷新。这次真机复查是 Android。
- 客户端失败分支：ensure 非 2xx 时 parseCourse 返回 ok=false。CourseUi 随后 bindLoadError，并 toast「生成失败，请重试」，停在页头为「课程内容」的大纲生成页，正文空白。
- 01:35 这次是同一条整包课程请求，但不是 01:15 笔记入口那一次。nginx 在 2027-01-02 01:35:05（Asia/Shanghai）记录 POST /v1/knowledge/packs/pack_54e5ebab1398bd3d67a8a186ff513d46/step-courses，状态 502，响应 122 字节。api.log 同一秒记录 node_id=""，stage=model_error，error="provider call failed: status 400 code invalid_request_error"，result=COURSE_GENERATE_FAILED。cont19 的 course_start2.png 状态栏是 1:35，画面是聊天页已选「分步课程」，按钮「开始课程」带 loading。course_enter.png 在 01:34 显示同一聊天页和「开始课程」。聊天页在已有学习材料知识包时调用 CourseRemote.ensure(bearer, lessonPackId, "")，见 AiChatActivity.kt 第 1036 行。所以 01:35 是添加课程页「开始课程」发出的整包 ensure，node_id 为空，和笔记详情「开始学习」请求的是同一条整包课程接口。
- 登录有效时，这门整包课程没有生成成功。01:35 的 POST 已经进入生成，说明这次登录没有被 AUTH_EXPIRED 挡住，结果仍是 COURSE_GENERATE_FAILED。nginx 里这个 pack 的 POST step-courses 只有四次：00:20:18 为 401，01:15:17 为 401，01:35:05 为 502，01:37:32 为 401。没有一次 POST 返回 200。之后同一 pack 的 step-courses 只有 GET，01:38:02、01:39:41、01:53:58 都是 200 且 12 字节。12 字节与空列表 {"items":[]} 的长度一致。因此没有看到登录有效时这门整包课程生成成功。刷新登录只能处理 401 AUTH_EXPIRED，不能把 01:35 这种生成失败变成成功。
- 查过的地方：/Users/zenghui/qlutch-device-review/materials-accept-20270101/ 下没有这次的抓包或 logcat 文件。当前连接的 Android 设备 logcat 只保留到 01-02 01:48 之后，没有 01:15 的记录。内测 nginx access.log 和 /opt/qlutch/log/api.log 有上述响应。
- 「空状态验收」有没有课程卡片：cont18 的 materials_scrolled.png、materials_scrolled.xml、reopen_scroll1.png、reopen_scroll1.xml 显示，学习材料滚动后可见「笔记 (1)」和 note，以及「导入」和导入文件。这些记录里没有「课程」分区。代码里课程分区只在 lessons 非空时出现（Android MaterialsLibrary.kt 第 620 行，iOS MaterialsLibrary.swift 第 316 行）。lessons 来自 GET /v1/knowledge/packs/{packId}/step-courses。因此这次界面上没有已列出的分步课程卡片。没有课程卡片不等于没有整包课程。空 node_id 请求的是整包分步课程，不需要改用课程卡片或学习路径节点。
- 学习路径上有节点，但不是课程卡片。cont18 的 detail.xml 和 detail.png 可见「空状态验收」学习路径节点标题：「内容脚本 v3 章节大纲」（0 题）、「材料仅含PDF对象与字体资源定义」（0 题）、「字体宽度表与字符编码差异表」（8 题）、「字符图形过程（CharProcs）定义」（6 题）、「压缩内容流（FlateDecode）」（5 题）、「Type3 字体定义与字体矩阵」。界面记录只有标题和题数，没有节点编号。
- 已有、会带上节点编号的课程打开方式：学习路径节点的模式选择里，LearnMode.Tutor 时用 snap.nodes 中 learnNodeId 对应的节点，否则用当前节点，把 node.id 写入 tutorNodeId，并把节点标题写入 tutorNodeTitle 后打开课程。Android PackPage.kt 第 561–572 行，iOS PackPage.swift 第 280–289 行。找不到节点时调用 showDev / showDevNotice，不是笔记入口现在的空白课程页。本地记录没有证明从这个入口进入后看到了分步课程的讲解和练习。
- 01:35 的 400 能确定到哪一步：api.log 只记录 stage=model_error，error="provider call failed: status 400 code invalid_request_error"，raw_len=0，没有保存模型返回正文。providerBodyDetail 只从 provider 响应里取 code 和 type，不记录 message。worker.log 在 2027-01-02 01:35 只有 heartbeat。/opt/qlutch/log/step-course-failures 没有这一次的文件。因此日志没有 provider 的具体错误正文，不能从错误正文判定是哪一个请求字段被拒绝。
- 能看到的请求材料：内测库 knowledge_materials 中，「空状态验收」现有 3 份材料：document:35831 和 初稿.pdf 都是 application/pdf，各 1070252 字节；note 是 text/plain，3451 字节。两份 PDF 对象以 %PDF-1.4 开头，不是合法 UTF-8，各含 1693 个 NUL。note 是合法 UTF-8。knowledge_material_texts 只有 note 的正文，两份 PDF 没有抽出的文字。knowledge_step_courses 中这个 pack 没有课程行。
- 代码怎样组装课程请求：buildS03UserText 对非图片材料，只要 Body 非空，就把 string(sm.Body) 写入「导入材料」。application/pdf 不是 image/，所以 PDF 原始字节会被当成文字写入 user text。completeS03Course 把这段 user text 作为用户消息发给文本模型。没有图片时用文本模型，不用 OCR 模型。这一步发生在 provider 返回 400 之前。
- 判断：这次失败发生在模型调用阶段，provider 返回 400 invalid_request_error。请求内容里包含被当作文字发送的 PDF 原始字节，这是已核对到的请求内容问题。因为没有 provider 错误正文，不能把 400 定成某一个已写明的字段错误，也不能排除模型侧对这份请求的其他拒绝原因。它不是登录过期：01:35 已进入生成。
- 拟改法：不改笔记详情「开始学习」传入的空 node_id，也不改选学习路径节点。Android 与 iOS 的课程 ensure 请求在 401 AUTH_EXPIRED 时，按学习材料请求的口径刷新登录并重试一次。针对登录有效时的整包生成失败，改服务端 buildS03UserText：PDF 不要把原始字节写入模型用户文本。origin/main 没有已有的 PDF 文字抽取。knowledge_material_texts 和 MaterialText 只用于 paste_note 笔记正文，ownedNote 要求 source 为 paste_note，课程生成也不读取这张表里的 PDF 文字。实施时在 buildS03UserText 生成课程用户文本的时候，直接从这份 PDF 的对象字节得到可读文字，不读 knowledge_material_texts。做法是：解开 PDF 里的 FlateDecode 内容流，取出文字绘制指令里的字形编码，再用这份 PDF 自己的 ToUnicode 映射，把 beginbfchar 和 beginbfrange 中的编码换成 Unicode，写入用户文本。这两份 PDF 的对象字节相同，内容流里有文字绘制指令，并且有 ToUnicode 映射。抽取时必须用当前字体自己的 ToUnicode 映射，不能把不同字体的映射合成一张表，因为不同字体的同一编码会对应不同文字。同一文件用 pdftotext 能抽出可读中文，说明这些文字可以按字体映射得到。origin/main 没有现成的 PDF 抽取函数，这段抽取在 buildS03UserText 生成时做。抽不出可读文字时，不送这份 PDF 的原始字节。仍送 note 的合法 UTF-8 正文。如果没有任何可读材料，沿用现有 COURSE_MATERIAL_INSUFFICIENT，在调用模型前返回。改完后如果生成仍失败，不能把空白「课程内容」页和 toast「生成失败，请重试」写成成功，只按现状失败记录。不发明新的失败文案。生成仍失败时，现状仍是空白「课程内容」页和 toast「生成失败，请重试」，不把这个现状写成成功。
- 重试成功后先看到什么：Android CourseLogic.bindContent 第 741 行起把 screen 设为 OutlineDone。iOS CourseLogic.bindContent 第 534 行起把 screen 设为 outlineDone。OutlineDone 的页头是「课程」，不是生成中的「课程内容」。页上有「开始课程」（Android CourseUi.kt 第 443 行，iOS CourseView.swift 第 274 行）。点「开始课程」后，Android CourseLogic.startCourse 第 355 行进入 CourseLoading，afterCourseLoaded 第 357–363 行再进入第 1 步 StepExplain。讲解和练习在点「开始课程」之后，不在 ensure 成功的当下。
- 刷新失败时：现有学习材料刷新口径是，刷新被拒绝则交回原 401；会话仍在但刷新传输失败则当作网络异常，返回 0。课程页对 ensure 失败没有单独的改后表现。非成功时仍 bindLoadError，停在空白「课程内容」页，并 toast「生成失败，请重试」。验收没有另定失败文案。这是现状失败表现，不是改后成功结果。
- 刷新后重试仍是生成失败时：01:35 已证明登录有效时这门整包课程可以生成失败。课程页同样没有单独的改后表现，仍是空白「课程内容」页和 toast「生成失败，请重试」。这不是改后成功结果。本计划不发明新的失败文案。

### 2. 暂停录音后的删除按钮

- 清单写明录音条是公共组件，样式以组件内部为准。origin/main 里这段录音条画在 MaterialsLibrary 内，没有单独的录音条组件文件。
- Android MaterialsLibrary.kt 第 407–417 行：暂停后左侧麦克风用 `BridgeImage("mic")`，旁边删除用 `BridgeImage("trash")`，圆底是 `qlutchSurface()`，浅色下为白。
- iOS MaterialsLibrary.swift 第 165–170 行：暂停后同样用 `BridgeArt(name: "mic")` 和 `BridgeArt(name: "trash")`，圆底白色。
- `BridgeImage` 读取 `materials-bridge/{name}.png`。`BridgeArt` 读取 `MaterialsBridgeAssets/mb-{name}.png`。两份 trash 图都是 96×96，不透明像素主要是白色 `(255, 255, 255)`。图标文件在，不是缺文件；白色图形画在白色圆底上，所以看起来是空白白圆。
- 验收记录写明：点这个空白白圆后录音条消失，回到未录音的笔记底部。删除功能成立，图标看不见。
- 同仓库另有 `public/trash-can.png` 和 `PublicAssets/trash-can.png`，图形不是这张白色 trash。本次不据此改录音条其他样式。
- 拟改法：只让暂停后的删除按钮在白色圆底上显示可见的红色垃圾桶。Android 与 iOS 都改这一处图标可见性。不改麦克风、波形、时长、「生成笔记」、录音条底色和圆角。删除点击后的现有行为不改。


### 3. 笔记详情自己的更多

- cont18/note_bottom.png 底部有灰色「删除」行。cont19/note_inner_more2.png 和 note_inner_more2.xml 没有「删除」，也没有右上角小菜单。
- Android MaterialsLibrary.kt 第 356 行，笔记详情自己的更多把 noteMenu 设为 true。第 639 行在页面内容之后画 BridgeMenu，只有「删除」，所以会出现在底部。iOS MaterialsLibrary.swift 第 127 行同样设置 noteMenu，第 336 行在内容之后画只有「删除」的菜单。
- 拟改法：Android 与 iOS 把这个菜单放到笔记详情自己的更多按钮右上角，菜单仍只有「删除」。

### 4. 判断题保存后的列表标签

- cont19/mat_second_edit.png 再次打开编辑页时「错误」选中。cont19/list_2617_label.png 学习材料列表这张卡仍显示「正确」。
- Android 保存成功后会 reload，见 MaterialsLibrary.kt 第 727 行。answers 在第 260 行的 LaunchedEffect 里加载，key 是卡片 id 集合。保存答案不会改变 id 集合，所以列表标签仍用旧答案。
- iOS 保存成功后 reload，reload 末尾会 loadAnswers。iOS 是否同样留下旧标签，这次截图是 Android。
- 拟改法：Android 在保存题卡成功后重新加载答案，即使卡片 id 集合没有变化。列表标签显示保存后的答案。iOS 保持保存后重新加载答案。

### 5. 移动后计数没有刷新

- cont19/move_done2.png 和 all_after_move_top.png 的可见列表没有 /Identity-H，计数仍是「题卡 (50)」。
- Android 移动成功后 screen 回到 home 并 reload，见第 868 行。计数用 cardItems.size。nginx 在 01:53:57 记录移动 POST 为 200，01:53:58 记录 GET practice-cards 为 200。列表响应正文没有留下，不能断定服务端仍返回 50 张。
- 原因：GET /v1/knowledge/packs/{packId}/practice-cards 默认 limit 是 50，limit 最大也是 50，带 cursor 会返回 VALIDATION_MISSING_FIELD。Android 与 iOS 都不读 has_more 和 next_cursor。计数用的是这一页的 cardItems.size。移动成功后代码已经 reload 并重新 GET practice-cards。01:53:58 这次列表响应仍是 200、8500 字节，和移动前多次列表响应的 8500 字节相同。随后客户端又请求了 50 张题卡的详情。当前内测库里「空状态验收」有 55 张题卡，超过一页 50 张。所以移走一张后，第一页仍可以是 50 张，计数仍显示「题卡 (50)」，被移走的 /Identity-H 不在这一页。列表响应正文没有留下，不能从正文逐张核对当时的 50 张。
- 拟改法：服务端在题卡列表响应里增加这个知识包的题卡总数。Android 与 iOS 的「题卡 (N)」改用这个总数，不改用当前页的张数。移动成功后仍重新拉取列表。当前列表和全部列表的计数都用总数。不把 limit 上限改大，也不依赖已被拒绝的 cursor。删除后计数仍是 50 的现象先不写成已确认缺陷。
- 排序图标点了之后顺序没变，不列入。清单 F08 要求的是列表倒序，没有写点排序图标后要反过来。

## 用户路径

Android 与 iOS 都走。已登录。从知识包「空状态验收」的学习材料进入笔记详情。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 笔记详情点「开始学习」 | 打开知识包「空状态验收」，进入学习材料，打开笔记 note，点底部「开始学习」。 | 已登录。该笔记详情已打开。当前未在必须先处理的录音确认中。 | 会打开课程页，并请求 POST /v1/knowledge/packs/{packId}/step-courses。当前笔记入口传入空的 nodeId。01:15:17 这次响应是 401 AUTH_EXPIRED。 | ensure 成功后先看到 OutlineDone 章节页，页头「课程」，页上有「开始课程」。点「开始课程」之后进入第 1 步讲解。不把空白「课程内容」页和 toast「生成失败，请重试」写成成功。 | 刷新失败时：现有代码没有单独的改后失败页。课程页仍按现状停在空白「课程内容」页，并 toast「生成失败，请重试」。这是现状失败表现，不是成功。刷新后重试仍是生成失败时：同样没有单独的改后表现，仍是空白「课程内容」页和 toast「生成失败，请重试」。01:35 登录有效时的整包生成失败就是这类结果。验收没有另定失败文案，不发明新文案。 |
| P02 | 从课程页返回笔记详情 | 在 P01 打开的课程页点返回。 | 课程页已打开。 | 返回不为本条新增请求。 | 回到笔记详情。 | 无单独失败页。 |
| P03 | 学习材料课程卡片打开课程 | 学习材料有课程卡片时，点一张课程卡片。 | 已登录。该包有课程。 | 沿用现有课程请求，传入该课程的 nodeId。 | 仍进入该课程。本条不改课程卡片入口。 | 沿用现有失败表现。 |
| P04 | 暂停录音后看删除按钮 | 笔记详情点麦克风开始录音，再点暂停。 | 已登录。麦克风已授权。录音已开始并已暂停。 | 暂停本身不为本条新增列表请求。 | 暂停后左侧是麦克风，旁边是可见的红色垃圾桶。仍显示「生成笔记」。 | 无单独失败页。现状是旁边空白白圆，没有红色垃圾桶。 |
| P05 | 暂停后点删除录音 | 在 P04 的暂停态点删除按钮。 | 录音已暂停。 | 删除这段本地录音，不要求新的笔记列表请求。 | 录音条收起，回到未录音的笔记详情底部。 | 沿用现有表现。 |
| P06 | 暂停后点麦克风继续录音 | 在 P04 的暂停态点左侧麦克风。 | 录音已暂停。 | 不为本条新增请求。 | 继续录音，回到录音中的暂停图标。 | 沿用现有表现。 |
| P07 | 上一轮添加课程失败处理不回退 | 学习材料点「添加课程」，进入聊天页。 | 已登录。 | 沿用上一轮行为。 | 不出现「生成失败，请重试」重试卡片。 | 添加课程失败仍 toast「生成失败」，停在当前聊天页。 |
| P08 | 上一轮导入第 1 步来源名不回退 | 学习材料导入 PDF 或相册图片，进入第 1 步。 | 已登录。 | 沿用现有导入。 | 来源名仍是用户看到的文件名，例如「初稿.pdf」和「mmexport1798807475584.jpg」。 | 沿用现有失败表现。 |
| P09 | 当前包没有课程卡片时，从笔记详情点「开始学习」 | 打开知识包「空状态验收」。学习材料滚动后只有笔记 note 和导入，没有「课程」分区。打开笔记 note，点底部「开始学习」。 | 已登录。该笔记详情已打开。学习材料没有课程卡片。没有课程卡片不等于没有整包分步课程。 | 会请求 POST /v1/knowledge/packs/{packId}/step-courses。笔记入口传入空的 node_id，服务端按整包分步课程查找或生成。01:15:17 的响应是 401 AUTH_EXPIRED。01:35:05 添加课程页「开始课程」对同一 pack、空 node_id 的 POST 是 502 COURSE_GENERATE_FAILED。 | ensure 成功后先看到 OutlineDone 章节页，页头「课程」，页上有「开始课程」。点「开始课程」之后进入第 1 步讲解。不把空白「课程内容」页和 toast「生成失败，请重试」写成成功。 | 刷新失败时：现有代码没有单独的改后失败页。课程页仍按现状停在空白「课程内容」页，并 toast「生成失败，请重试」。这是现状失败表现，不是成功。刷新后重试仍是生成失败时：同样没有单独的改后表现，仍是空白「课程内容」页和 toast「生成失败，请重试」。01:35 登录有效时的整包生成失败就是这类结果。验收没有另定失败文案，不发明新文案。 |

| P10 | 笔记详情自己的更多 | 打开知识包「空状态验收」，进入学习材料，打开笔记 note，点笔记详情自己的更多。 | 已登录。笔记详情已打开。 | 打开菜单本身不发请求。 | 右上角出现小菜单，只有「删除」。 | 现状：cont18/note_bottom.png 底部有灰色「删除」行。cont19/note_inner_more2.png 和 note_inner_more2.xml 没有「删除」，也没有右上角小菜单。不发明新的失败文案。 |
| P11 | 判断题保存后看列表标签 | 学习材料打开判断题编辑页，把答案改为「错误」并保存，回到学习材料列表。 | 已登录。该判断题已保存为「错误」。 | 保存会 PUT 题卡。列表标签来自已缓存的 answers。Android 的 answers 只在卡片 id 集合变化时重新加载。 | 列表这张卡的标签显示「错误」。再次打开编辑页时「错误」仍选中。 | 现状：cont19/mat_second_edit.png 再次打开时「错误」选中。cont19/list_2617_label.png 列表这张卡仍显示「正确」。 |
| P12 | 移动题卡后看计数 | 学习材料把第一张 /Identity-H 移到「Agent发展简史」，回到当前列表，再打开全部列表。 | 已登录。移动请求成功。 | 移动 POST /v1/knowledge/packs/{packId}/practice-cards/moves。成功后代码会 reload，重新 GET practice-cards。这个列表默认且最多返回 50 张。 | 当前列表和全部列表都没有这张卡。计数显示这个知识包剩余题卡的总数，不是当前页最多 50 张。 | 现状：cont19/move_done2.png 和 all_after_move_top.png 都找不到 /Identity-H，计数仍是「题卡 (50)」。删除后计数也仍是 50，但被删题卡是否消失还没单独核实，删除不写成已确认缺陷。 |

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt -- 笔记「开始学习」第 378 行传入空字符串。暂停删除第 417 行 `BridgeImage("trash")`。
- apps/ios/Qlutch/Home/MaterialsLibrary.swift -- 笔记「开始学习」第 148 行传入空字符串。暂停删除第 170 行 `BridgeArt(name: "trash")`。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt -- 学习材料 `onOpenCourse` 第 444–446 行。课程宿主第 635–648 行。
- apps/ios/Qlutch/Home/PackPage.swift -- 学习材料 `onOpenCourse` 第 450 行。课程宿主第 346–357 行。
- apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt -- ensure 第 161 行，失败 toast 第 187 行，页头「课程内容」第 255 行。
- apps/ios/Qlutch/Chat/Course/CourseView.swift -- ensure 第 134 行，失败 toast 第 140 行，页头「课程内容」第 164 行。
- apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseLogic.kt -- 空标题回退「Badcase 自动化修复流程」第 351 行。
- apps/ios/Qlutch/Chat/Course/CourseLogic.swift -- 同样回退第 251 行。
- apps/android/app/src/main/assets/materials-bridge/trash.png -- 白色垃圾桶图。
- apps/ios/Qlutch/MaterialsBridgeAssets/mb-trash.png -- 白色垃圾桶图。

## Tasks & Acceptance

**Execution:**

- [x] CourseRemote.kt 与 CourseRemote.swift -- 课程 ensure 在 401 AUTH_EXPIRED 时刷新登录并重试一次。不改笔记入口传入的空 node_id。
- [x] services/api/internal/knowledge/step_course.go 的 buildS03UserText -- 整包课程生成时，不把 application/pdf 的原始字节当作文字送给模型。解开 PDF 的 FlateDecode 内容流，按该 PDF 的 ToUnicode 映射把字形编码换成可读文字再送入。抽不出可读文字时，不送这份 PDF 的原始字节，仍送 note 的合法 UTF-8 正文。没有任何可读材料时，沿用现有 COURSE_MATERIAL_INSUFFICIENT，在调用模型前返回。
- [x] MaterialsLibrary.kt 与 MaterialsLibrary.swift -- 笔记详情自己的更多菜单放到该更多按钮右上角，菜单只有「删除」。
- [x] MaterialsLibrary.kt -- 保存题卡成功后重新加载答案，即使卡片 id 集合没有变化。
- [x] 服务端题卡列表响应增加该知识包的题卡总数。MaterialsLibrary.kt 与 MaterialsLibrary.swift 的「题卡 (N)」改用这个总数，不用当前页最多 50 张的张数。
- [x] 不改 PackPage 为笔记入口另选节点。课程卡片入口不改。
- [x] MaterialsLibrary.kt 与 MaterialsLibrary.swift -- 暂停后的删除按钮显示可见的红色垃圾桶。只改这一处图标可见性。

**Acceptance Criteria:**

- 笔记详情点「开始学习」后，进入分步课程的讲解和练习，不出现空白「课程内容」页和 toast「生成失败，请重试」。
- 暂停录音后，左侧麦克风旁边是可见的红色垃圾桶。
- 录音条其他样式不改。
- 添加课程失败处理和导入第 1 步来源名不回退。
- 点笔记详情自己的更多后，右上角出现小菜单，只有「删除」。底部灰色「删除」行不算这个菜单。
- 判断题保存为「错误」后，学习材料列表这张卡的标签显示「错误」。
- 移动题卡成功后，当前列表和全部列表的「题卡 (N)」显示这个知识包剩余题卡的总数，不显示当前页最多 50 张的张数。

## Design Notes

- 录音条按清单是公共组件口径。代码位置在 MaterialsLibrary。空白不是缺图标文件，而是白色 trash 图画在白色圆底上。只补这一处可见的红色垃圾桶，不改组件其他样式。

## Verification

- Go：`go test ./internal/knowledge/pdftext/` 与 `go test ./internal/knowledge/` 通过。
- Android：`./gradlew :app:compileDebugKotlin` 通过。
- iOS：`xcodebuild -scheme Qlutch -sdk iphonesimulator` Debug 编译通过。
- 不做界面自测、模拟器或真机截图。界面由辉手动测试。

## 评审

- 结论：通过。
- 必改：无。
- 建议：抽出的 PDF 文字含可读中文，但页序从后往前，部分汉字是康熙部首字形。不挡合入。装包后复查笔记详情「开始学习」是否进入课程。
- 依据：产品经理PRD ask-uhcinl。评审记录：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/评审 · 笔记开始学习与暂停录音删除 8d5926c0（2027-01-02）.md。测试修正提交 8d5926c085628e04de38c98c244747bfef881160。

## Plan Change Log

- 2027-01-02 按产品经理PRD ask-6wsfb3 只补验收标准。补上笔记详情自己的更多、判断题保存后的列表标签、移动后题卡总数三条可测试结果。改法不改。上一版备份：/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · 笔记开始学习与暂停录音删除（草稿 · 2027-01-02）.bak-20270102-022200.md，md5 a69a48d65b75a7e0e914390d645d6a6e。评审栏仍空。

- 2027-01-02 新草稿。依据学习材料新包 0.1.127 (227) 复查的 2 条已确认问题，截图 note_study.png、note_study2.png、mic_paused.png，清单 F31、F28。代码基线 origin/main 5c00691cb0e8a7081d134c08a1b1a7cdb7bda27c。只写计划草稿，不提交，不改代码。评审栏留空。
- 2027-01-02 按产品经理PRD ask-chspzo 退回补计划。补写「空状态验收」没有课程卡片、学习路径节点没有编号、P09，以及没有课程卡片时用哪个节点的开放问题。去掉把课程页现有失败表现当作改后结果的写法。上一版备份：/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · 笔记开始学习与暂停录音删除（草稿 · 2027-01-02）.bak-20270102-014533.md。评审栏仍空。
- 2027-01-02 按产品经理PRD ask-l4bsek 再补计划。核对 EnsureStepCourse 不拒绝空 node_id。这次 01:15:17 的 ensure 是 401 AUTH_EXPIRED。去掉开放问题，拟改法改为课程请求在登录过期时刷新并重试。上一版备份：/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · 笔记开始学习与暂停录音删除（草稿 · 2027-01-02）.bak-20270102-015144.md。
- 2027-01-02 按产品经理PRD ask-jzyb62 再补计划。写明 01:35 是添加课程页「开始课程」对同一 pack 的整包 ensure，登录有效时生成失败。ensure 成功后先到 OutlineDone 章节页，点「开始课程」后才进入讲解。P01 和 P09 补写刷新失败、以及重试仍生成失败时的现状表现。上一版备份：/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · 笔记开始学习与暂停录音删除（草稿 · 2027-01-02）.bak-20270102-015647.md。评审栏仍空。
- 2027-01-02 按产品经理PRD ask-xrikm4 再补计划。核对 01:35 的 provider 400。日志没有 provider 错误正文。课程请求会把 PDF 原始字节当作文字送出。拟改法补上不把 PDF 原始字节送给模型。上一版备份：/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · 笔记开始学习与暂停录音删除（草稿 · 2027-01-02）.bak-20270102-020150.md。评审栏仍空。
- 2027-01-02 按产品经理PRD ask-elwux6 再补计划。写明 origin/main 没有已有 PDF 文字抽取，生成时从 PDF 字节抽出可读文字；抽不出时不送 PDF 原始字节，仍送 note 正文。补入笔记详情更多、判断题列表标签、移动后计数三条路径。排序图标不列入。随后补明 PDF 可读文字的取得方式：解开 FlateDecode 内容流，按该 PDF 的 ToUnicode 映射换成 Unicode；抽不出时不送 PDF 原始字节，仍送 note 正文。移动后计数仍为 50，是因为列表默认且最多返回 50 张，客户端用这一页的张数做计数。上一版备份：/Users/zenghui/Documents/code/qlutch/v1.0.0/开发/计划 · 笔记开始学习与暂停录音删除（草稿 · 2027-01-02）.bak-20270102-022400.md，md5 4788d141633a34a4cfe6f8f8d1270bb8。产品经理退回的上一版备份仍是 bak-20270102-021602.md，md5 c2ed195c871d76a67f994431dc3472e9。评审栏仍空。

- 2027-01-02 计划核对通过后单独提交计划，再按计划实现。实现停在 built，评审栏仍空，未合 main、未部署、未打包。
