---
title: '学习材料题卡标题'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '4d52fe58c8831d1b999a1a76319a00091c2165c1'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/frames/P1-学习材料首页-有内容.png'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/frames/P3-Cards全部列表.png'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/index.html'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/styles.css'
---

# 计划 · 学习材料题卡标题（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。本次改学习材料题卡列表显示的标题内容，属于改功能，不走一次性路线。依据产品经理PRD ask-qtdy6a。
- 本轮：只交计划草稿，供产品经理核对。核对通过前不单独提交计划，不改代码，不合 main，不部署，不打包，不推送。本稿放在仓库外的开发目录，不写入仓库。
- 代码基线：origin/main 4d52fe58c8831d1b999a1a76319a00091c2165c1（Merge branch 'cursor/materials-share-card-font-color-20270102'），与远端 main 一致。主仓 checkout 仍在 3490cc01，且有未提交改动（Android 启动图标、figma-files/刷题卡/Gizmo-激励规则调研.md 等）。本切片不碰这些改动。看代码只用 git show origin/main，没有切换、还原、提交或清理主仓。
- 范围：知识包详情「学习材料」首页的「题卡 (N)」分区，以及点「查看全部」进入的题卡全部列表。标题应显示题干，与收藏题卡一致。Android 与 iOS 都覆盖。不改鸿蒙。
- 不改录音相关。
- 评审栏：留给产品经理另写评审。本稿不写自评当作评审。

## 设计确认状态

- 已确认（产品经理PRD ask-qtdy6a）：分层稿 P1 和 P3 的题卡标题是题干，不是「未命名」。
- Bridge 核对，样式源以 Bridge HTML 为准，没有调用 Figma Dev：
  - P1 学习材料首页 · 有内容：index.html 第 8082–8774 行（class p1）。「Starred cards (1)」下的收藏题卡标题是「传统工作负载的访问目标未知。」（第 8307 行）。「Cards (50)」下的题卡标题依次是「传统工作负载中应用代码相对怎样？」「传统工作负载的访问目标是否可预期？」「传统工作负载服务间调用是否可建模？」「传统工作负载变更节奏按什么推进？」「传统工作负载的访问目标未知。」（第 8389、8429、8469、8509、8549 行）。都是题干，下面一行是答案标签。
  - P3 Cards 全部列表：index.html 第 20094–20383 行（class p3-cards）。标题依次是「传统工作负载的访问目标是否可预期?」「传统工作负载服务间调用是否可建模?」「传统工作负载变更节奏按什么推进?」「传统工作负载的访问目标未知。」「哪些属于传统工作负载的特征?」（第 20150、20192、20234、20276、20313 行）。都是题干。
  - P3 合并来源帧（第 8775–9089 行）和 S26「Cards列表 · 倒序与搜索」（第 17225–17514 行）的标题与 P3 相同。
  - 帧内没有「未命名」。
- 锁住，不要改：
  - 题卡卡片的样式、答案标签、计数用 total、列表反转显示的顺序、分页（limit 50 和 cursor 后续页）。
  - 收藏题卡现在已经显示题干，保持不变。
  - 详情和编辑页的题干显示，保持不变。
  - 「未命名」作为空标题的回退文案保留，不删除、不改字。
  - 中文文案。不新造失败文案。
  - 上一轮已修结果：分享卡字体与颜色、题卡全部列表分页、学习材料功能验收修复、笔记开始学习与暂停录音删除。

## Intent

**Problem:** 学习材料首页和题卡全部列表的题卡标题都显示「未命名」。原因不是数据本身：题卡都有题干，但列表接口没有返回 title，客户端读到空 title 后显示「未命名」。

**Approach:** 在列表接口 GET /v1/knowledge/packs/{pack_id}/practice-cards 组装每一项时，把该题卡已存的题干 stem 作为 title 返回。客户端已经读取 title，所以标题随之显示题干；搜索在客户端按显示的标题过滤，标题变成题干后自然按题干过滤。不新增 title 列，不改表结构，不只改客户端回退文案。

## 现状原因

产品经理已核对的原因与 origin/main 4d52fe58 一致。

- 表没有 title 列：services/api/internal/knowledge/schema.sql 第 204–218 行的 knowledge_practice_cards 只有 card_id、pack_id、node_id、position、card_type、type_label、stem、options、correct_option_ids、explanation。stem 有 CHECK (char_length(stem) > 0)，所以已存题卡的题干不为空。
- 列表查询不读标题：services/api/internal/knowledge/practice_pg.go 第 13 行 SELECT card_id, pack_id, node_id, position, card_type, type_label, stem, options, correct_option_ids, explanation，第 43 行 scan 到 card.Stem，没有把 stem 赋给 Title。内存存储 practice_mem.go 第 10–25 行的 ListPracticeCards 原样返回内存里的卡片。
- 列表响应：services/api/internal/knowledge/pack_read.go 第 81 行 Title 带 json:"title,omitempty"，第 356 行 Title: card.Title。card.Title 为空时，JSON 省略 title。
- 详情和收藏有标题：materials_library_store.go 第 359 行（ListStarredCards）和第 374 行（FindPracticeCard）都是 card.Title = card.Stem。materials_library.go 第 104 行详情返回 "title": card.Title，第 153 行收藏列表返回 "title": card.Title。所以收藏题卡显示题干。
- 生成时的标题不落库：practice_generate.go 第 289 行 Title: "考点" 只在内存对象上。practice_pg.go 第 251 行 INSERT 的列不含 title。
- 编辑时的标题不持久：materials_library.go 第 204 行 card.Title = body.Stem 只影响当次保存响应（第 208 行 cardView）。UpdatePracticeCard 在 practice 库里只更新 card_type、stem、options、correct_option_ids（materials_library_store.go 第 387 行）。之后再读列表，title 仍为空。
- 客户端：
  - Android apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt：parsePracticeCards 第 1240 行 o.optString("card_id") to o.optString("title")，缺 title 时得到空串。第 219 行 cardItems 用 it.second.ifBlank { "未命名" }。首页「题卡」分区第 591 行、全部列表第 336 行、删除和移动选择页第 302 行都显示 card.title。收藏用 parseCards 第 1264 行，接口已返回题干。
  - iOS apps/ios/Qlutch/Home/MaterialsLibrary.swift：LibraryParse.practicePairs 第 1141 行读 $0["title"]，缺时为空串。第 80 行和第 85 行 title: ....isEmpty ? "未命名" : ...。首页第 279 行、全部列表第 121 行、删除和移动选择页第 97 行显示 card.title。
  - 后续页也走同一个解析：Android loadRemainingPracticeCards 第 1219 行请求后续页并用 parsePracticeCards；iOS 第 899 行请求后续页并用 LibraryParse.practicePairs。所以修复对第 51 张之后的题卡同样生效。
- 数据：「空状态验收」pack_54e5ebab1398bd3d67a8a186ff513d46 共 55 张，stem 都不空，也都不等于「未命名」。
- 验收记录：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md 的 F08 记录本包列表标题都是「未命名」，搜索「未命名」能命中，但因为标题都一样，不能证明会排除另一种标题。

## 列表接口怎么带上题干

- 改 services/api/internal/knowledge/pack_read.go 的 PackPracticeCards，第 356 行把 Title: card.Title 改为 Title: card.Stem。
- 这样第一页和带 cursor 的后续页都返回 title，值是该题卡当前存的 stem。分页在第 345 行 practiceCardPage 之后组装 items，所以每一页都经过这一处。
- 不新增数据库列，不改 schema.sql，不改 practice_pg.go 的查询。stem 已经在查询结果里。
- 不新增 stem 字段。契约 docs/contracts/openapi-knowledge-pack-page.v0.1.6-C.yaml 的 KnowledgePracticeCard（第 495–513 行）additionalProperties 为 false，属性只有 card_id、pack_id、node_id、position、title；c-0.1.6-C.md 第 3.5 节写明「title 为列表展示名，可空」。把题干放进已有的 title，不增加字段，契约不用改。
- 同一契约禁止把 knowledge_prefetch.stem（预取）当作列表内容。这里返回的是 knowledge_practice_cards 已存的题干，不是预取。pack_read.go 第 322、332 行注释写的是不返回预取题干、列表只给元数据。实现时把这两行注释改成说明 title 是该题卡的题干，只改注释，不改其他行为。
- 不返回 options、correct_option_ids、explanation。答案仍由客户端按现状逐张请求详情取得。
- 编辑题干后，stem 已更新，列表再次读取时 title 就是新题干。

## 搜索过滤在哪一侧

- 在客户端，不在服务端。
  - Android MaterialsLibrary.kt 第 334 行：cardItems.filter { query.isBlank() || it.title.contains(query) }。
  - iOS MaterialsLibrary.swift 第 120 行：items.filter { query.isEmpty || $0.title.contains(query) }。
  - 服务端 http.go 第 171–183 行的 packPracticeCards 只读 limit、cursor、node_id，没有搜索参数。客户端的列表请求（Android 第 190、1219 行，iOS 第 861、899 行）也不带搜索词。输入搜索词不发请求。
- 过滤用的是显示出来的 card.title。现在所有标题都是「未命名」，所以搜「未命名」会命中全部。列表返回题干后，card.title 是题干，搜索就按题干是否包含输入的文字来过滤。匹配规则保持现状，Android 和 iOS 的 contains 都区分大小写。
- 因此搜索不需要单独改代码。搜索范围仍是已加载的题卡，分页已把全部页取回，后续页失败时只在已拿到的题卡里过滤，保持现状。
- 计数在过滤时仍显示 total，保持现状。

## Boundaries & Constraints

**Always:**

- 列表接口每一项的 title 等于该题卡的 stem。
- Android 与 iOS 的学习材料首页「题卡」分区和题卡全部列表显示题干。
- 收藏题卡继续显示题干。
- 失败表现沿用现状。

**Never:**

- 不只把客户端的「未命名」回退改成别的文字来掩盖问题。
- 不新增 title 列，不改表结构，不写迁移。
- 不新增接口，不新增响应字段，不改契约文件。
- 不改分页、计数、排序、反转顺序。
- 不改收藏、详情、编辑的接口行为。
- 不改录音相关，不改鸿蒙。
- 不改知识包页里已经没有调用的旧 MaterialsList / materialsList。

## 用户路径

Android 与 iOS 都走。已登录。从知识包详情进入「学习材料」页签。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 学习材料首页的题卡分区 | 打开知识包详情，点「学习材料」，看「题卡 (N)」分区。 | 已登录。该包有题卡，例如「空状态验收」55 张。首次加载已结束。 | 进入时现有 reload 请求收藏、子卡组、课程、题卡列表和材料；题卡超过 50 张时继续请求后续页。每张题卡仍按现状请求详情取答案标签。本次不新增请求。 | 首页前 3 张题卡的标题是各自的题干，与同一页收藏题卡的标题规则一致，不再是「未命名」。计数、顺序、答案标签不变。 | 见 P06、P07。 |
| P02 | 题卡全部列表 | 在首页「题卡 (N)」分区点「查看全部」。 | 学习材料已加载成功，有题卡。 | 点「查看全部」不另发列表请求，使用同一份已加载的 liveCards。 | 全部列表每张题卡的标题是各自的题干，包括第 51 张之后的题卡。顶部计数仍是「题卡 (N)」，N 用 total。 | 见 P06、P07。 |
| P03 | 全部列表按题干搜索 | 在全部列表的「搜索题卡…」输入某张题干里的一段文字。 | 全部列表已打开，题卡已加载。 | 搜索只在客户端按显示的标题过滤，不发请求。 | 标题包含这段文字的题卡留下，其余不显示。输入另一张题干才有、当前题干没有的文字时，不匹配的题卡被排除。输入「未命名」时，题干不含「未命名」的题卡不再出现。计数仍显示 total。 | 无单独失败。后续页失败时只在已拿到的题卡里过滤，见 P07。 |
| P04 | 清空搜索 | 删除搜索框里的文字。 | 已输入过搜索词。 | 不发请求。 | 恢复显示全部已加载题卡，标题仍是题干。 | 无单独失败。 |
| P05 | 编辑题干后回到列表 | 在题卡更多菜单点「编辑」，修改题干并保存。 | 题卡存在，保存成功。 | 保存发 PUT /v1/knowledge/packs/{pack_id}/practice-cards/{card_id}。成功后回到首页并 reload，重新 GET practice-cards（含后续页）。 | 该题卡在首页和全部列表的标题是修改后的题干。 | 保存失败时停留在编辑页，沿用现有表现，不新增文案。 |
| P06 | 第一次列表请求失败 | 进入知识包的「学习材料」。 | 已登录。第一次 GET practice-cards 或同批其他请求失败。 | 会发出现有 reload 请求。 | 不适用。 | 沿用现状：Android 显示「加载失败」。iOS 在内容为空时显示「加载失败」。没有题卡标题可显示。不新造文案。 |
| P07 | 后续页失败 | 进入学习材料，该包题卡超过 50 张，第一页成功，后续某一页失败。 | 第一页已返回。 | 会发出后续页请求。 | 不适用。 | 保留已经拿到的题卡，这些题卡的标题是题干。Android 显示「加载失败」；iOS 已有内容时不额外显示。沿用现状。 |
| P08 | 删除或移动的选择页 | 在题卡更多菜单点「删除」或「移动」。 | 学习材料已加载，有题卡。 | 选择页不另发列表请求，使用同一份 cardItems。 | 选择页的题卡标题也来自同一份列表数据，因此同样显示题干。这是同一数据的结果，不单独改选择页。 | 沿用现有表现。 |
| P09 | 收藏题卡 | 在学习材料首页看「收藏题卡 (N)」分区。 | 该包有收藏题卡。 | 现有 GET starred-cards，详情和收藏已把题干作为 title。 | 收藏题卡标题仍是题干，与修改前一致。 | 沿用现有表现。 |
| P10 | 从全部列表返回学习材料 | 在全部列表点左上角返回。 | 全部列表已打开。 | 返回本身不新增请求。 | 回到学习材料首页，首页题卡标题仍是题干。 | 无单独失败页。 |
| P11 | 没有题卡 | 打开没有题卡的知识包的「学习材料」。 | 加载成功，题卡为空。 | 现有 reload 请求。 | 没有「题卡」分区，或没有题卡标题。本次不改变空状态。 | 加载失败见 P06。 |

## Code Map

- services/api/internal/knowledge/pack_read.go -- PackPracticeCards 第 323 行起。第 81 行 title omitempty。第 356 行 Title: card.Title，改为 card.Stem。第 322、332 行注释。第 345 行分页。
- services/api/internal/knowledge/practice_pg.go -- 第 13 行和第 43 行已读 stem。只读，不改。
- services/api/internal/knowledge/materials_library_store.go -- 第 359、374 行收藏和详情已用 stem 作为 title。只读，不改。
- services/api/internal/knowledge/schema.sql -- 第 204–218 行，没有 title 列，stem 不为空。只读，不改。
- services/api/internal/knowledge/http.go -- 第 171–183 行，列表只接受 limit、cursor、node_id。只读，不改。
- docs/contracts/openapi-knowledge-pack-page.v0.1.6-C.yaml -- KnowledgePracticeCard 第 495–513 行，title 已是可选属性。只读，不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt -- 第 219 行回退「未命名」，第 334 行客户端搜索，第 591 行首页标题，第 336 行全部列表标题，第 1240 行读 title。预计不改；若核对发现客户端没有显示返回的 title，再说明。
- apps/ios/Qlutch/Home/MaterialsLibrary.swift -- 第 80、85 行回退「未命名」，第 120 行客户端搜索，第 279 行首页标题，第 121 行全部列表标题，第 1141 行读 title。预计不改。
- services/api/internal/knowledge/practice_card_cursor_test.go -- 现有列表分页测试，可在旁边补 title 等于 stem 的断言。

## Tasks & Acceptance

**Execution:**

- [ ] 产品经理核对通过后，从基线 4d52fe58 建分支，先把本稿单独提交为 _bmad-output/plan-materials-practice-card-title.md，该提交只含计划。然后才改代码。
- [ ] services/api/internal/knowledge/pack_read.go -- 第 356 行 Title: card.Title 改为 Title: card.Stem。第 322、332 行注释改为说明列表 title 返回该题卡的题干。
- [ ] services/api 测试 -- 增加或补充用例：生成或保存带题干的题卡后，PackPracticeCards 第一页和后续页每一项的 title 等于该题卡 stem；编辑题干后再次列表，title 等于新题干。
- [ ] Android 与 iOS -- 核对客户端读取的是 title，且后续页用同一解析。不改客户端，除非核对发现显示的不是接口 title。
- [ ] 实现后停在 built，交产品评审。评审通过前不合 main、不部署、不打包。

**Acceptance Criteria:**

- 「空状态验收」学习材料首页「题卡」分区的前 3 张，标题是各自题干，不是「未命名」。
- 题卡全部列表的每张标题是各自题干，包括第 51 张之后。
- GET /v1/knowledge/packs/{pack_id}/practice-cards 每一项带 title，值等于该题卡 stem。
- 全部列表搜索输入某题干的片段时，只留下标题包含该片段的题卡；搜索按题干过滤。
- 编辑题干并保存后，列表标题是新题干。
- 收藏题卡仍显示题干。
- 列表失败和后续页失败的表现不变。
- Android 与 iOS 行为一致。
- 录音相关不变。

## Design Notes

- 在响应组装处用 stem 填 title，而不是在存储层给 card.Title 赋值。列表的 postgres 查询本来就读出了 stem，响应处一处修改同时覆盖 postgres 和内存存储，也不依赖内存里生成时写入的「考点」。
- 客户端保留「未命名」回退。stem 约束不为空，正常数据不会走到回退。

## Verification

- Go：services/api 的 knowledge 相关测试通过，包含列表 title 等于 stem 的用例。
- Android：编译通过。
- iOS：编译通过。
- 检查差异范围，确认不改表结构、契约、录音和鸿蒙。
- 不做界面自测、模拟器或真机截图。界面由辉手动测试。

## 评审

结论：通过。
必改：无。
建议：无。

## Implementation Notes

- 计划提交 5bff179e82aabacc188fd9ac80f9fe99be53465a，父提交 4d52fe58c8831d1b999a1a76319a00091c2165c1，只含 _bmad-output/plan-materials-practice-card-title.md，md5 ab4f3704c43f11fa37e073e38179d299。
- services/api/internal/knowledge/pack_read.go：列表项 Title 改为 card.Stem。第 322、332 行注释改为说明列表 title 返回该题卡已存的题干。
- 新增 services/api/internal/knowledge/practice_card_title_test.go：TestPracticeCardListTitleIsStem 检查第一页和后续页的 title 等于 stem，并在编辑 card_052 的题干后再次列表，title 等于新题干。
- 未改 Android、iOS 客户端，未改表，未改契约，未改录音，未改鸿蒙。
- go test ./internal/knowledge/ 通过。go test ./internal/server/ 有 4 个失败：TestEngageCatalogPackWritesAndChat、TestFreeStartAfterFiveSessionsKeepsSolutionDailyLimit、TestPracticeCheckInStreakDayCount/fresh_first_day_is_1、TestPracticeGenerationProgressComesFromSavedCards。在计划提交 5bff179e、不含本次代码改动时，这 4 个失败同样出现。
- Android ./gradlew :app:compileDebugKotlin 通过。iOS xcodebuild Debug 模拟器构建通过。未做界面自测。
- 停在 built，待产品核对。未推送，未合 main，未部署，未打包。
- 评审栏仍空。

## Plan Change Log

- 2027-01-02 新草稿。依据产品经理PRD ask-qtdy6a。代码基线 origin/main 4d52fe58c8831d1b999a1a76319a00091c2165c1。只写仓库外草稿，未提交，未改代码。评审栏留空。
- 2027-01-02 实现完成，状态改为 built。计划提交与实现提交分开。评审栏留空。
