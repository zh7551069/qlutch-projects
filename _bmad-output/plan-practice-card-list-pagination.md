---
title: '题卡全部列表分页'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '741b0e6ece20f09e71a5ee68dc4653933254b843'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md'
  - '/Users/zenghui/qlutch-device-review/materials-accept-20270101/cont23/allcount00.png'
  - '/Users/zenghui/qlutch-device-review/materials-accept-20270101/cont23/allcount15.png'
---

# 计划 · 题卡全部列表分页（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。本次改题卡全部列表能列出的范围，属于改功能，不走一次性路线。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改代码，不合 main，不部署，不打包，不推送。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：origin/main 741b0e6ece20f09e71a5ee68dc4653933254b843（Merge branch 'cursor/note-study-and-paused-delete-20270102'），已核对一致。主仓 checkout 仍在 3490cc01，且有未提交改动（Android 启动图标、figma-files/刷题卡/Gizmo-激励规则调研.md 等）。本切片不碰这些改动。看代码只用 git show origin/main，没有切换、还原、提交或清理主仓。
- 验收记录：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md 的「## 0.1.128 笔记开始学习再查」。
- 证据：cont23/allcount00.png（07:53）顶部计数「题卡 (55)」。cont23/allcount15.png（07:54）底部最后一张答案标签「884 0 R」，下面没有更多题卡。记录写明从顶部滚到底、按相邻页重叠拼接去重后是 50 张。
- 范围：知识包学习材料里的题卡列表。Android 与 iOS 都覆盖。不改鸿蒙。
- 不列入：笔记详情「开始学习」。cont23 这次进入「课程」大纲，再点「开始课程」进入步骤 1 讲解，不作为仍在的缺陷。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。

## 设计确认状态

- 已确认问题（产品经理PRD ask-xydze2）：知识包「空状态验收」的题卡全部列表，顶部显示「题卡 (55)」。从顶部滚到底，去掉相邻页重复后实际列出 50 张，末张答案标签是「884 0 R」，后面没有更多题卡。
- 期望：全部列表能列出计数所表示的全部题卡，不能停在 50 张。计数继续用 total。
- 锁住，不要改：
  - 计数继续用响应里的 total，不改回用当前已加载的张数。
  - 列表的显示顺序：客户端把接口返回顺序反过来显示。
  - 笔记详情「开始学习」、暂停录音删除、笔记更多、判断题标签等上一轮已修结果。
  - 中文文案。不新造失败文案。

## Intent

**Problem:** 题卡全部列表顶部「题卡 (55)」用的是全部张数，列表只拿到第一页 50 张，滚到底也只有 50 张。

**Approach:** 服务端已经有按 cursor 分页的实现，但题卡列表在 cursor 非空时提前返回错误。去掉这处提前拒绝，让已有的分页生效。Android 与 iOS 的学习材料在第一次请求之后，只要 has_more 为 true，就带上返回的 next_cursor 继续请求，把各页按接口顺序接起来，直到 has_more 为 false。计数仍用 total。不新增接口，不把 limit 上限 50 改大。

## Boundaries & Constraints

**Always:**

- Android 与 iOS 都改。
- 全部列表列出的题卡张数，在后续页都成功时，等于计数里的 total。
- 计数继续用 total。
- 后续页请求沿用现有 GET /v1/knowledge/packs/{pack_id}/practice-cards，带 cursor。

**Never:**

- 不新增接口路径。
- 不把 limit 的默认值和上限 50 改大，不用一次请求拿完全部。
- 不把笔记详情「开始学习」重新列为缺陷。
- 不改列表反转显示的顺序。
- 不新造失败文案。

## 现状原因

产品经理给出的原因与 origin/main 741b0e6e 一致，补两点细节。

- 默认 limit 50：services/api/internal/knowledge/http.go 的 pageQuery 第 278 行 limit 默认 50。传了 limit 时，小于 1 或大于 50 返回 VALIDATION_MISSING_FIELD（第 283 行）。契约 PageLimit 也是 minimum 1、maximum 50、default 50。所以客户端不能靠把 limit 调到 55 一次拿完。
- 非空 cursor 被拒绝：pageQuery 本身接受非空 cursor，只在 cursor 参数存在且为空串时返回 VALIDATION_MISSING_FIELD。真正拒绝非空 cursor 的是 services/api/internal/knowledge/pack_read.go 的 PackPracticeCards，第 331–333 行：cursor 非空就直接返回 VALIDATION_MISSING_FIELD，不再往下走。
- 分页实现已经存在，但走不到：同一文件第 347 行调用 practiceCardPage(cards, limit, cursor)。practiceCardPage 在 cursor 非空时，找到 card_id 等于 cursor 的那张，从它的下一张开始取 limit 张；找不到该 card_id 时返回错误。还有后续时，next_cursor 是本页最后一张的 card_id，has_more 为 true。因为第 331 行提前返回，带 cursor 的请求到不了这里。
- total：第 363 行 Total 是 len(cards)，即该包（或该 node_id 过滤后）的全部张数，不是本页张数。所以计数是 55。
- 客户端没有带后续页，也没有读分页字段：
  - Android apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt 第 190 行，reload 里 GET /v1/knowledge/packs/$packId/practice-cards，不带 limit，也不带 cursor。parsePracticeCards 只读 items，parsePracticeCardTotal 只读 total（第 1205 行起）。没有读 has_more 或 next_cursor。
  - iOS apps/ios/Qlutch/Home/MaterialsLibrary.swift 第 861 行同样 GET，不带 limit 和 cursor。LibraryParse.practicePairs 只读 items，practiceTotal 只读 total。没有读 has_more 或 next_cursor。
- 全部列表和当前列表是同一份数据、同一次请求：学习材料首页的「题卡 (N)」和前 3 张，以及点「查看全部」进入的全部列表，都用 liveCards。Android 第 217 行、iOS 第 80 和 84 行把 liveCards 反过来显示。进入全部列表本身不再发列表请求。删除、移动的选择页也用同一份 cardItems。所以这些地方同样只有第一页 50 张。
- 顺序：接口按 position, card_id 升序返回。客户端反过来显示，所以接口顺序靠后的题卡显示在上面。后续页接在接口顺序末尾，反过来之后会出现在当前显示列表的顶部一侧，而不是接在底部「884 0 R」下面。验收按去重后的张数是否等于 total 判断，不只在底部找新增的题卡。
- 另一个入口：知识包页加载时，Android PackPage.kt 第 1589 行、iOS PackPage.swift 第 1252 行也调用 listKnowledgePackPracticeCards，不带 limit 和 cursor，只拿第一页。这份 snap.cards 传给了 MaterialsLibraryPane 的 cards 参数，但学习材料面板没有使用这个参数，列表仍以自己的请求为准。snap.cards 的张数用于分享里的「N 张卡片」、继续学习选择里的 allCards、刷题流程的 packCardCount。这不是本次确认的全部列表问题，本稿不把它列入修改范围，只记录它同样只拿到第一页。

## 修复方式

1. 服务端：删除 PackPracticeCards 里 cursor 非空就返回 VALIDATION_MISSING_FIELD 的提前返回。之后非空 cursor 交给已有的 practiceCardPage。cursor 对应的 card_id 不在列表里时，仍返回 VALIDATION_MISSING_FIELD。空 cursor 参数、非法 limit 的现有校验不改。不改路径，不改响应字段，不改 limit 上限。契约已经声明 cursor、next_cursor、has_more，这次是让已实现但被挡住的 cursor 生效，不需要新接口。
2. 客户端怎样拿到第 51 张之后的题卡（Android 与 iOS 相同）：
   - 第一次请求保持现状：GET /v1/knowledge/packs/{pack_id}/practice-cards，不带 cursor。得到第一页 items、total、has_more、next_cursor。
   - 若 has_more 为 true 且 next_cursor 非空，再请求 GET /v1/knowledge/packs/{pack_id}/practice-cards?limit=50&cursor={next_cursor}。cursor 做 URL 编码。题卡 id 形如 card_ 前缀，编码后仍可原样传递。
   - 把这一页的 items 按接口顺序接到已有列表后面，按 card_id 去重。
   - 用这一页新的 has_more 和 next_cursor 重复上一步，直到 has_more 为 false，或 next_cursor 为空，或 next_cursor 与上一次相同（防止循环）。
   - 55 张时共两次列表请求：第一次 50 张，第二次带第一次返回的 next_cursor，得到剩下 5 张。
   - 这些请求放在学习材料现有的 reload 里，和现在的第一次列表请求同一时机：进入学习材料、回到前台、移动或删除成功后等。进入全部列表不另发请求，直接显示 reload 已经拼好的列表。
   - 计数仍取 total。显示仍把拼好的完整列表反过来。
3. 答案标签：列表现在会对已加载的每张题卡再 GET 详情取答案。列表补全后，这些详情请求覆盖补进来的题卡，沿用现有逻辑。

## 用户路径

Android 与 iOS 都走。已登录。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 总数大于 50 时打开全部列表 | 打开知识包「空状态验收」，进入「学习材料」，在「题卡 (N)」分区点「查看全部」。 | 已登录。该包有 55 张题卡，大于 50。学习材料已加载完。 | 进入学习材料时已经请求列表。第一次 GET /v1/knowledge/packs/{pack_id}/practice-cards，不带 cursor。has_more 为 true 时，再 GET 同一路径，带 limit=50 和上一页的 next_cursor，直到 has_more 为 false。点「查看全部」本身不再发列表请求。每张已加载题卡仍按现状请求详情取答案标签。 | 全部列表顶部仍是「题卡 (55)」，计数用 total。从顶部滚到底，去重后列出 55 张，不停在 50 张。因为显示顺序是接口顺序的反转，补进来的 5 张出现在列表顶部一侧，不要求它们出现在底部「884 0 R」下面。 | 见 P03、P06。 |
| P02 | 总数不超过 50 时打开全部列表 | 同上，进入学习材料后点「查看全部」。 | 已登录。该包题卡总数不超过 50，包括正好 50 张和 0 张以外的少量题卡。 | 第一次 GET practice-cards。响应 has_more 为 false，不再发后续页请求。 | 计数是 total。列出的张数等于 total。正好 50 张时也只有这一页，不因为满 50 张再请求一次。 | 第一次请求失败时见 P06。 |
| P03 | 加载后续页失败 | 同 P01，该包总数大于 50。第一页成功，后续某一页失败。 | 已登录。第一页已经返回。后续页网络失败、非 2xx，或 cursor 被拒绝。 | 会发出后续页请求。该页失败后停止继续翻页，不把失败页当成空页结束。 | 不适用。这是失败路径。 | 保留已经拿到的题卡，不清空列表。计数仍用已经成功返回的 total。Android 现有加载失败时显示「加载失败」。iOS 只在列表为空时显示「加载失败」，已有题卡时不额外出现这行字。不新造文案。此时列出的张数可以少于 total，这是失败态，不是成功。再次进入学习材料或回到前台时，现有 reload 会重新从第一页拉取并继续翻页。 |
| P04 | 当前列表，也就是学习材料首页的题卡分区 | 打开知识包，进入「学习材料」，看「题卡 (N)」分区，不点「查看全部」。 | 已登录。 | 与全部列表同一次 reload、同一个 practice-cards 请求。总数大于 50 时，现状也只拿到第一页 50 张。 | 计数继续用 total。首页仍只展示前 3 张和「查看全部」。补全后的完整列表保存在同一份 liveCards 里，供全部列表使用。首页展示张数不改。 | 第一次请求失败时，沿用现有加载失败表现。后续页失败时同 P03，首页已有的前几张保留。 |
| P05 | 全部列表里搜索 | 在全部列表的「搜索题卡…」输入标题关键字。 | 已登录。全部列表已打开。 | 搜索只在已加载的列表里按标题过滤，不另发列表请求。 | 后续页都成功时，搜索范围是全部题卡，不只是第一页 50 张。 | 后续页失败时，搜索范围只是已经拿到的题卡。 |
| P06 | 第一次列表请求失败 | 进入知识包的「学习材料」。 | 已登录。第一次 GET practice-cards 失败。 | 会发第一次列表请求。失败后不发后续页。 | 不适用。 | 沿用现状：Android 显示「加载失败」。iOS 在内容为空时显示「加载失败」。不新造文案。 |
| P07 | 删除或移动的选择页 | 在题卡的更多菜单点「删除」或「移动」，进入选择页。 | 已登录。 | 选择页不另发列表请求，使用同一份 cardItems。 | 后续页都成功时，选择页可以选到第 51 张之后的题卡。 | 后续页失败时，选择页只有已经拿到的题卡。 |
| P08 | 从全部列表返回学习材料 | 在全部列表点左上角返回。 | 全部列表已打开。 | 返回本身不新增请求。 | 回到学习材料首页。计数仍用 total。 | 无单独失败页。 |
| P09 | 知识包页自己的题卡数据 | 打开知识包页，不进入学习材料的全部列表。 | 已登录。 | 知识包页自己 GET practice-cards，不带 cursor，只拿第一页。学习材料面板收到这份数据但没有使用。 | 本次确认的问题不在这里。本稿不改知识包页的这次请求。分享「N 张卡片」、继续学习的 allCards、刷题流程的 packCardCount 仍按第一页张数。若产品要求这些也用全部张数，另作确认，不在本计划里顺带改。 | 沿用现有表现。 |

## Code Map

- services/api/internal/knowledge/pack_read.go -- PackPracticeCards 第 331–333 行拒绝非空 cursor。第 347 行 practiceCardPage 已支持 cursor。第 363 行 total 为全部张数。practiceCardPage 第 369 行起。
- services/api/internal/knowledge/http.go -- packPracticeCards 第 171 行。pageQuery 第 277 行起，limit 默认 50、上限 50，空 cursor 参数才报错。
- packages/contracts/openapi.yaml -- GET /v1/knowledge/packs/{pack_id}/practice-cards 第 538 行，参数含 PageLimit、PageCursor。KnowledgePracticeCardList 第 3213 行含 next_cursor、has_more。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt -- reload 第 183 行，列表请求第 190 行，total 第 204 行，反转第 217 行，全部列表第 305 行起，计数第 329 行，搜索第 332 行，首页计数第 587 行，「查看全部」第 611 行，删除和移动选择页第 297 行。parsePracticeCardTotal 第 1205 行，parsePracticeCards 第 1209 行。
- apps/ios/Qlutch/Home/MaterialsLibrary.swift -- 全部列表第 101 行起，计数第 116 行，搜索第 120 行，首页计数第 278 行，「查看全部」第 281 行，reload 第 857 行，列表请求第 861 行，total 第 874 行，反转第 80 和 84 行。practiceTotal 第 1101 行，practicePairs 第 1106 行。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt 第 1589 行、apps/ios/Qlutch/Home/PackPage.swift 第 1252 行 -- 知识包页自己的第一页请求。本计划不改。

## Tasks & Acceptance

**Execution:**

- [x] services/api/internal/knowledge/pack_read.go -- 去掉 PackPracticeCards 对非空 cursor 的提前拒绝，让 practiceCardPage 处理 cursor。cursor 找不到对应题卡时仍返回 VALIDATION_MISSING_FIELD。
- [x] services/api 测试 -- 超过 50 张时，不带 cursor 返回 50 张、has_more 为 true、next_cursor 非空、total 为全部张数；带该 next_cursor 返回其余题卡，has_more 为 false；不存在的 cursor 仍是 VALIDATION_MISSING_FIELD。
- [x] MaterialsLibrary.kt -- reload 在第一页之后，按 has_more 和 next_cursor 继续 GET practice-cards?limit=50&cursor=...，按接口顺序拼接并按 card_id 去重，直到没有更多。计数仍用 total。后续页失败时保留已拿到的题卡。
- [x] MaterialsLibrary.swift -- 与 Android 相同的翻页、拼接、去重和失败保留。
- [x] 不改 limit 上限，不新增接口，不改知识包页自己的列表请求，不改笔记详情「开始学习」。

**Acceptance Criteria:**

- 知识包「空状态验收」题卡总数为 55 时，全部列表顶部仍显示「题卡 (55)」，从顶部滚到底去重后列出 55 张。
- 总数不超过 50 时，全部列表列出的张数等于 total，且不发多余的后续页请求。
- 计数继续用 total。
- 后续页失败时，已拿到的题卡仍在，列表不被清空，不出现新的失败文案。
- Android 与 iOS 行为一致。
- 笔记详情「开始学习」不在本次范围内。

## Design Notes

- 不增加「加载更多」按钮。后续页在学习材料 reload 时自动取完，全部列表打开时已经是完整列表。
- 显示顺序保持反转。补进来的题卡在接口顺序末尾，显示时靠上。

## Verification

- Go：services/api 的 knowledge 相关测试通过，包含上面的 cursor 分页用例。
- Android：编译通过。
- iOS：编译通过。
- 不做界面自测、模拟器或真机截图。界面由辉手动测试。

## 评审

- 结论：通过。计划提交 3adf6f4309d6ba9430c6e557c1184f10bb68f4af 的父提交是 741b0e6e，只含计划文件，md5 仍是 8a9b2ff64b034f8bd8087fd9af4e8ff1。实现去掉了非空 cursor 的提前拒绝，找不到的 cursor 仍返回 VALIDATION_MISSING_FIELD。Android 和 iOS 在第一页之后按 has_more 和 next_cursor 继续取，按接口顺序拼接并按 card_id 去重，计数仍用 total，显示顺序仍反转。后续页失败时保留已拿到的题卡；Android 现有「加载失败」和 iOS 仅空列表显示「加载失败」，符合计划 P03。
- 必改：无。
- 建议：无。

## Plan Change Log

- 2027-01-02 新草稿。依据产品经理PRD ask-xydze2，学习材料功能验收 0.1.128 (228) 的全部列表只列出 50 张、计数 55。代码基线 origin/main 741b0e6ece20f09e71a5ee68dc4653933254b843。只写计划草稿，不提交，不改代码。评审栏留空。

- 2027-01-02 计划核对通过后单独提交计划，再按计划实现。实现停在 built，评审栏仍空，未合 main、未部署、未打包。
