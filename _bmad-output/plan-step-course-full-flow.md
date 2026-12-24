---
title: '分步课程全流程：照片导入先建包、失败重试与课程生成失败提示'
type: bugfix
ticket: ''
created: '2026-12-24'
status: draft
baseline_revision: '88899f595625ff599bab6c47b0656783b5f4dc17'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/设计 · 分步课程全流程（确认 v1.0.0 · 2026-12-24）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/开发任务 · 分步课程全流程（v0.1.0 · 2026-12-24 · 待开工）.md'
---

<!--
本计划只做规划。写计划不等于开工：产品核对通过之前不改代码、不提交代码、不合 main、不推送、不部署、不打包。
本地提交 e642d0abb137fedddbb5cc58d3b518c73ff2e4aa（分支 cursor/photo-import-course-start-ful156）只作对照，不作为已完成或已确认实现。
本文件未提交，status 保持 draft。
模板建议 900–1300 tokens；按要求逐条写路径 A–F 与任务 1–7，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 照片导入后的 AI 聊天页，标题识别只调用 `recognize-title`，不建知识包。此时选「分步课程」点「开始课程」，聊天页把空的 `packId` 传给课程页；Android `CourseUi.kt` 与 iOS `CourseView.swift` 在 `packId` 为空时不发 `step-courses` 请求，页面停在「课程内容」、标题和一个黑点。另外，课程生成失败时两端只把错误写进 `loadError`，界面不显示，同样只剩标题和黑点。

**Approach:** Android 与 iOS 两端：聊天页在还没有知识包或材料没传完时，点「开始课程」先按现有保存导入的方式建包（已有则复用）并只上传还没传成功的照片，期间「开始课程」和三张模式卡片都不可点，「开始课程」显示公共主按钮已有的 loading；建包和上传都成功后才打开课程页并请求生成，失败则留在聊天落地页并出现已有提示「生成失败，请重试」。只有这次需要上传的照片全部成功后才写入 `firstMaterialId`；部分成功时 `firstMaterialId` 保持为空，已成功的照片按本地路径另外记录。记忆模式保存复用已建出但材料未传完的知识包，按同一判断；保存面板名称与该知识包当前标题不同时，把面板名称写回这个知识包。课程生成失败时，课程页弹出已有顶部胶囊「生成失败，请重试」，黑点可以保留，保留返回，不改大纲页文字。知识地图「AI私教」、笔记、课程内推进不改。

## Boundaries & Constraints

**Always:**
- 两端同一套行为；首页拍照/相册导入和注册流程进入的是同一个聊天页。
- 建包和上传都成功后才打开课程页；课程页再请求生成整包课程，`nodeId` 为空。
- 课程准备不创建记忆模式导入作业（`createImport` / `createKnowledgeImport`，`learning_mode: "memory"`），不开始题卡生成，不改变聊天页 `phase`。
- 注册路径上为课程建包，不调用 `markFirstPackDone`；首包引导仍只在注册路径保存成功时标记（`shouldMarkFirstPackDone(fromFlow, savedSuccessfully)`）。
- 已有知识包且材料已上传（`packId` 与 `firstMaterialId` 都不为空）时，保持现在的进入方式，不重新建包、不重新上传。
- 已建出知识包但材料没传完时，复用这个 `packId`；重试只补还没传成功的照片。
- `firstMaterialId` 只在这次需要上传的照片全部成功后写入（写为第一张成功照片的 `material_id`，此时全部照片都已成功）。部分成功（例如第一张成功、后面失败）时 `firstMaterialId` 保持为空，已成功的照片按本地路径/URL 另外记录，不能因为有一张成功就写 `firstMaterialId`。课程准备和记忆模式保存复用都按这个判断：「材料已上传」= `packId` 与 `firstMaterialId` 都非空。
- 准备期间留在聊天落地页，「开始课程」不可点，沿用公共 `ActionButton` 已有的 `loading` 表现，不新做页面、不另定新文案。
- 准备期间三张模式卡片（记忆模式、笔记、分步课程）也不可点，避免同时改选记忆模式并打开保存面板。准备结束（成功打开课程，或失败留在落地页）后，模式卡片和「开始课程」恢复可点。
- 建包或上传失败的提示用已有的顶部胶囊：Android `showCapsule(AiChatLogic.FAIL_GENERATE)`，iOS `TopToastCenter.shared.showCapsule(AiChatLogic.failGenerate)`，文案都是「生成失败，请重试」。课程生成失败时也用这个已有顶部胶囊，不把大纲页黑点的位置改成这句文字；失败后黑点可以保留，但胶囊要出现。不调用 `onFailed`（它会把 `phase` 改成 Failed，落地页模式卡片和主按钮变为不可交互）。
- 课程生成失败时不写入空课程（服务端已保证：材料不足返回 422 `COURSE_MATERIAL_INSUFFICIENT`，不落库）。
- 课程界面样式继续用 deliver-v9。
- 记忆模式保存复用尚未传完材料的知识包时，保存面板里的名称与这个知识包当前标题不同，就把面板里的名称写回这个知识包；名称没改则保持原标题。

**Never:**
- 不改记忆模式刷题卡、知识地图结构、题卡生成提示词、笔记。
- 不改提示词正文，不改服务端接口和数据库。
- 不新做失败页、结算页或完成页，不重新设计视觉。
- 不把本地 `e642d0ab` 直接当作完成，也不在它的分支上继续改；实现从 origin/main `88899f59` 新开分支。
- 不合 main，除非辉当面说合；不部署，不打包。
- 不做鸿蒙。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| A | 聊天页，标题已识别，还没有知识包 | `packId` 为空，选「分步课程」点「开始课程」 | 先建包写标题，再上传本次照片；期间留在落地页，「开始课程」和三张模式卡片不可点，「开始课程」显示按钮 loading；全部照片上传成功后写回 `packId`、`firstMaterialId`，打开课程页，请求 `POST /v1/knowledge/packs/{packId}/step-courses`，`node_id: ""` | 建包失败或上传失败：不打开课程页，留在落地页，准备结束，模式卡片和「开始课程」恢复可点，顶部胶囊「生成失败，请重试」；部分成功时 `firstMaterialId` 保持为空 |
| B | 聊天页，已有知识包且材料已上传 | `packId`、`firstMaterialId` 都非空 | 不建包、不上传，直接打开课程页；无落库内容则生成，有则读库 | 生成失败见 F |
| C1 | 上次建包失败后再点 | `packId` 为空 | 重新建包并上传 | 再失败仍留在落地页，再次出现「生成失败，请重试」 |
| C2 | 上次建包成功、材料没传完后再点 | `packId` 非空，`firstMaterialId` 为空（包括上次部分照片已成功） | 复用 `packId`，只补还没传成功的照片；全部成功后才写 `firstMaterialId` | 再失败仍留在落地页，再次出现「生成失败，请重试」；同一包内不因重试出现重复照片 |
| D | 知识地图知识点「AI私教」 | 已有知识包，带 `packId` 和该知识点 `nodeId` | 不走聊天页建包和上传，课程页请求该知识点课程；再次进入读库 | 生成失败见 F，可返回知识包页 |
| E1 | 记忆模式保存 | 选「记忆模式」→「开始记忆」→保存面板「保存」 | 仍走原保存导入，创建记忆模式导入作业，进入题卡生成 | 保持现有失败表现（重试卡） |
| E2 | 路径 A 成功后改走记忆模式保存 | `packId`、`firstMaterialId` 都非空 | 复用 `packId` 和已上传材料，只创建导入作业，不新建知识包（现状已如此） | 保持现状 |
| E3 | 路径 C 只建出知识包、材料没传完后改走记忆模式保存 | `packId` 非空，`firstMaterialId` 为空（包括部分照片已成功） | 复用这个 `packId`，把还没传成功的照片补传到这个包，再创建导入作业，不另建知识包；面板名称与该包当前标题不同时写回面板名称，相同则保持原标题 | 保持现状失败表现 |
| E4 | 笔记 | 选「笔记」或点「生成笔记」 | 仍提示「暂未开放」 | 无 |
| F | 已进入课程页，课程生成失败 | 材料不足（422）或生成请求失败 | 课程页弹出已有顶部胶囊「生成失败，请重试」，黑点可以保留，保留返回；不改大纲页文字；不写入空课程 | 胶囊出现，失败与正在生成可区分 |

</frozen-after-approval>

## 路径 A–F（按用户实际路径逐条）

### 路径 A · 聊天页，标题已识别，还没有知识包
- 从哪里进入：首页拍照/相册导入，或注册流程拍照，进入 AI 聊天页。进入时只调用 `recognize-title` 识别标题（Android `preparePackAndRecognize`，iOS `AiChatSave.prepareAndRecognize`），停在落地页。选第三项「分步课程」，主按钮变为「开始课程」（`primaryLabel`）。
- 当时有没有知识包：没有，`state.packId` 为空。这是真机卡住的路径。
- 会不会发请求：会。依次为：`POST /v1/knowledge/packs` 建包（Android `createPack(bearer, packName)` 直接带标题；iOS `createKnowledgePack` 后 `setPackTitle` 写标题），每张照片 `POST /v1/knowledge/materials/upload-url` 再 PUT 上传。不调用 `createImport`，不开始题卡生成。建包和上传都成功后打开课程页，课程页再 `POST /v1/knowledge/packs/{packId}/step-courses`（`node_id: ""`）。
- 成功后看到什么：准备期间仍在聊天落地页，「开始课程」不可点，并显示公共 `ActionButton` 的 `loading` 表现，三张模式卡片也不可点（见下文「已有 loading 表现」），按钮文字保持「开始课程」，不改文案。之后进入「课程内容」；生成中显示课程标题和一个黑点；生成成功后显示步骤列表和「开始课程 (N 个步骤)」。
- 失败后看到什么：建包失败或上传失败时不打开课程页，留在聊天落地页，顶部胶囊出现「生成失败，请重试」；准备结束，模式卡片和「开始课程」恢复可点（即失败后仍可点）。若知识包已建出，聊天页记住这个 `packId`，供路径 C 复用。部分照片上传成功、其余失败时，已成功的照片按本地路径记录，`firstMaterialId` 保持为空，所以下次不会按路径 B 直接进课程。

### 路径 B · 聊天页，已有知识包且材料已上传
- 从哪里进入：同一落地页，选「分步课程」点「开始课程」。知识包来自之前的记忆模式保存，或来自路径 A 已成功建包并上传。
- 当时有没有知识包：有，`packId` 与 `firstMaterialId` 都非空。
- 会不会发请求：不建包、不上传。直接打开课程页，课程页请求 `step-courses`：这门课程（`user_id, pack_id, node_id=""`）还没有内容时服务端生成并落库；已有内容时服务端直接返回已落库内容，不重新生成（`EnsureStepCourse` 先 `FindStepCourse`）。
- 成功后看到什么：已生成的步骤列表；若仍在生成，显示标题和黑点，完成后出现步骤列表。关闭课程回到聊天页；再点「开始课程」，从聊天页保存的 `courseState` 继续。回到聊天后不新增进度展示。
- 失败后看到什么：课程生成失败时人已在课程页，见路径 F。

### 路径 C · 建包或上传失败后再点
- 从哪里进入：路径 A 失败后仍在聊天落地页，仍选「分步课程」，再点「开始课程」。
- 当时有没有知识包、会不会发请求、看到什么：
  - 上次没有建出知识包（`packId` 为空）：再点时重新建包并上传。
  - 上次已建出知识包但材料没有传完（`packId` 非空、`firstMaterialId` 为空，包括上次部分照片已成功）：复用这个 `packId`，不再建包，只补传还没传成功的照片。
  - 多张照片传到一半失败：重试只补还没传成功的照片，已传成功的不再传；同一个知识包里不因重试出现重复照片。
- 成功后看到什么：这次需要上传的照片全部成功后，才写入 `firstMaterialId`，然后打开课程页，之后与路径 A 成功相同。
- 失败后看到什么：仍留在聊天落地页，再次出现「生成失败，请重试」；准备结束，模式卡片和「开始课程」恢复可点；仍有照片没传成功时 `firstMaterialId` 保持为空。

### 路径 D · 知识地图知识点的「AI私教」
- 从哪里进入：知识包详情的知识地图，点知识点，学习方式选「AI私教」，再点「开始学习」（Android `PackPage.kt` 的 `onStart` 中 `LearnMode.Tutor` 分支，iOS `PackPage.swift` 的 `learnMode == .tutor` 分支）。
- 当时有没有知识包：有。使用该知识包 `packId` 和该知识点 `nodeId`（`tutorNodeId`）。不走聊天页的建包和上传，不新建知识包。
- 会不会发请求：会。课程页 `step-courses` 带该 `node_id`；服务端用该知识包已导入材料，并加「限定知识点」文字只讲这个知识点。
- 成功后看到什么：该知识点的课程大纲，生成完成后是步骤列表；再次进入读已落库内容。
- 失败后看到什么：见路径 F；返回回到知识包页。
- 同一知识点选「记忆模式」开始，仍进入原来的刷题卡（`beginPractice()`）。

### 路径 E · 记忆模式和笔记不被带偏
- 从哪里进入：聊天落地页选「记忆模式」，点「开始记忆」，打开保存面板，点「保存」。
- 当时有没有知识包：
  - 没有（`packId` 为空）：现状，建包并上传全部照片，再创建记忆模式导入作业。
  - 路径 A 已成功建包并上传（`packId`、`firstMaterialId` 都非空）：现状已复用，只创建导入作业，不新建知识包。
  - 路径 C 只建出知识包、材料没传完（`packId` 非空、`firstMaterialId` 为空，包括部分照片已成功）：现状 `saveAndImport` / `AiChatSave.save` 只在两者都非空时复用，否则会另建一个知识包。需要改为复用这个 `packId`，把还没传成功的照片补传到这个包，再创建导入作业。保存面板里的名称与这个知识包当前标题不同时，把面板里的名称写回这个知识包（Android `IdentityApi.setPackTitle`，iOS `AiChatSave.setPackTitle`，都是 `POST /v1/knowledge/packs/{packId}/title`）；名称没改则保持原标题。
- 会不会发请求：会，按上面三种情况。
- 成功后看到什么：保存成功后进入题卡生成，与现状相同。注册路径保存成功时仍标记首包引导完成。
- 失败后看到什么：保持现状（`onFailed` 追加重试卡「生成失败，请重试」+「重试」）。
- 笔记：选「笔记」后按钮是「生成笔记」，点击仍提示「暂未开放」（`notesOrStepToast` 只对笔记为真）。

### 路径 F · 已经进入课程页，但课程生成失败
- 从哪里进入：聊天页入口（路径 A/B/C 成功后）或知识地图入口（路径 D）打开的课程页。
- 当时有没有知识包：有，且已带 `packId`。
- 会不会发请求：已发出 `step-courses`，返回失败（材料不足 422 `COURSE_MATERIAL_INSUFFICIENT`，或其他非 2xx、网络错误、解析失败）。
- 成功后看到什么：不适用；成功时显示步骤列表。
- 失败后看到什么：现状两端把错误写进 `loadError`，但 `loadError` 没有任何界面读取，页面仍是「课程内容」、标题和黑点，与正在生成分不清。改为：课程页弹出已有顶部胶囊「生成失败，请重试」（Android `showCapsule(AiChatLogic.FAIL_GENERATE)`，iOS `TopToastCenter.shared.showCapsule(AiChatLogic.failGenerate)`），黑点可以保留，但不改大纲页黑点位置的文字；保留左上返回；不新做失败页；不写入空课程。胶囊出现后，失败与正在生成可以区分。真机卡住页虽然也是标题和黑点，但当时原因是没有知识包、没有发请求，不是生成失败。

## 已有 loading 表现（按当前按钮组件）

- Android：公共组件 `ActionButton`（`apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt` 第 657 行起）有 `loading: Boolean = false` 参数。`loading = true` 时在文字左侧显示 18dp 的 `LoadingSpinner`，并且点击被禁用（`enabled = enabled && !loading`）。保存面板的「保存」已这样用：`label = if (saving) "保存中…" else "保存", enabled = !saving, loading = saving`。
- iOS：公共组件 `ActionButton`（`apps/ios/Qlutch/UI/PublicLibrary.swift` 第 521 行起）同样有 `loading`。`loading` 为真时文字左侧显示 18pt `LoadingSpinner`，并 `.disabled(!enabled || loading)`。保存面板的「保存」已这样用：`ActionButton(type: .Primary, label: saving ? "保存中…" : "保存", enabled: !saving, loading: saving, ...)`。
- 本计划沿用这个 `loading` 参数：准备期间给落地页主按钮传 `loading = 准备中`，不新做进度表现。是否同时把文字改成「…中」属于文案变化，设计要求不另定新文案，因此文字保持「开始课程」。

## 已上传照片怎样记录，供部分重试

- 服务端不能区分：`POST /v1/knowledge/materials/upload-url` 在签发上传地址时就写入 `knowledge_materials`（`service.go` 的 `InsertMaterial`），没有上传完成状态字段；PUT 失败也会留下一条材料记录。`GET /v1/knowledge/packs/{pack_id}/materials` 返回的 `filename` 可以重复（多张照片可能同名），也没有上传完成标记。因此不能靠服务端材料列表判断哪张照片已传成功。
- 客户端可以记录：本次导入的照片在聊天页是固定的本地列表（Android `photoPaths`，进入时 `take(5)`；iOS `photoURLs`，上传时 `prefix(5)`）。在聊天页状态里按本地路径/URL 记录「PUT 返回 2xx」的照片，以及对应的 `material_id`。重试时跳过已记录成功的照片，只上传其余照片。只有这次需要上传的照片全部成功后，才写入 `firstMaterialId`（第一张成功照片的 `material_id`）。部分成功时 `firstMaterialId` 保持为空，已成功的照片只记在按本地路径的记录里；否则第一张成功、后面失败时 `firstMaterialId` 非空，下次点「开始课程」会按路径 B 直接打开课程，剩下的照片不会补传。
- 边界：如果 PUT 实际已成功但客户端没收到成功响应（例如超时），客户端会把它当作未成功，重试时再传一次，服务端会多一条材料。代码无法排除这种情况。
- 记忆模式保存复用时，使用同一份记录和同一判断：`firstMaterialId` 为空且 `packId` 非空，就复用该包、只补未成功的照片；保存时补传全部成功后才写 `firstMaterialId`。

## 对照：本地提交 e642d0ab（不作已完成）

`e642d0ab` 改了 3 个文件：Android `AiChatActivity.kt`，iOS `AiChatSave.swift`、`AiChatView.swift`。它做了：没有知识包时先建包并上传、成功后才打开课程；已有 `packId` 且 `firstMaterialId` 非空时直接进入；上传失败时记住已建的 `packId`；失败时顶部胶囊「生成失败，请重试」。
它没有做确认设计的四项：
1. 准备期间「开始课程」不可点并沿用已有 loading：只加了 `preparingCourse` 变量在点击处理里拦截重复点击，落地页 `ActionButton` 没有传 `enabled`/`loading`，按钮外观不变，看不出正在处理。
2. 重试只补还没传成功的照片：`prepareCoursePack` 重试时从第一张照片重新上传全部照片；之前已成功的照片会再次申请 upload-url 并再次 PUT，同一包里会出现重复照片。
3. 记忆模式保存复用尚未传完材料的知识包：没有改 `saveAndImport` / `AiChatSave.save`，它们在 `packId` 非空但 `firstMaterialId` 为空时仍新建知识包。
4. 课程生成失败时课程页显示「生成失败，请重试」并保留返回：没有改 `CourseUi.kt`、`CourseView.swift`。
另外，它在「已有知识包」判断里用 `firstMaterialId` 非空作为「材料已上传」。这个判断只有在「全部照片成功后才写 `firstMaterialId`」时才成立；它自己的 `prepareCoursePack` 在部分成功时不返回 materialId，但如果以后按「第一张成功就写 `firstMaterialId`」实现，就会出错。本计划规定只有全部成功才写。它也没有做：准备期间模式卡片不可点；保存复用时名称不同写回标题；课程生成失败用顶部胶囊。

## Code Map

Android
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` -- 聊天页。落地页主按钮约第 607–626 行，StepByStep 分支现在直接 `showCourse = true`；`saving` 第 216 行；`runSave` 第 236–270 行（保存成功后按 `shouldMarkFirstPackDone` 标记首包）；`saveAndImport` 第 1336–1392 行（`existingPackId` 与 `existingMaterialId` 都非空才复用，否则 `createPack` 新建并上传全部 `photoPaths`，再 `createImport(..., learningMode = "memory")`）；`preparePackAndRecognize` 第 1320 行只识别标题；三张 `ModeCard` 约第 576–606 行，`enabled = interactive`；课程弹窗第 1089–1105 行，`packId = state.packId`、`nodeId = ""`。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatLogic.kt` -- `State.packId`、`State.firstMaterialId`；`FAIL_GENERATE = "生成失败，请重试"`；`TOAST_CLOSED = "暂未开放"`；`primaryLabel`；`notesOrStepToast`；`landingInteractive` 只在 `Phase.Landing` 为真；`onFailed` 把 phase 改为 Failed；`shouldMarkFirstPackDone`。可在此放纯函数：判断是否需要准备、计算还需上传的照片、判断是否全部上传成功。
- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt` -- `ActionButton` 的 `loading` 参数，复用，不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/TopToast.kt` -- `showCapsule`，复用，不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/flow/IdentityApi.kt` -- `createPack`、`setPackTitle`（第 130 行，`POST /v1/knowledge/packs/{id}/title`）、`createUploadUrl`、`putMaterial`，复用，不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` -- `CourseFlow` 第 76–103 行：`OutlineGenerating` 时仅当 `accessToken`、`packId` 非空且 `content == null` 才请求；失败时 `bindLoadError` 并 `delay(1200)`。`OutlineScreen` 第 116–157 行：生成中显示标题和黑点，没有任何失败提示。失败时在 `CourseFlow` 的失败分支触发顶部胶囊，`OutlineScreen` 不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseLogic.kt` -- `State.loadError` 第 73 行、`bindLoadError` 第 201 行；`loadError` 目前没有界面读取。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseRemote.kt` -- `ensure` 调 `POST /v1/knowledge/packs/{packId}/step-courses`，复用，不改。
- `apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt` -- 知识地图 `onStart` 约第 525–543 行；`CourseFlow` 调用第 608–617 行，传 `packId`、`nodeId = tutorNodeId`。任务 6 只核对。
- `apps/android/app/src/test/java/cn/com/qlutch/app/chat/AiChatLogicTest.kt`、`apps/android/app/src/test/java/cn/com/qlutch/app/chat/course/CourseLogicTest.kt` -- 可补单元测试。

iOS
- `apps/ios/Qlutch/Chat/AiChatView.swift` -- 落地页 `landingBlock` 第 294–318 行，StepByStep 分支现在取 token 后直接 `showCourse = true`；三个 `modeButton` 第 296–298 行，`enabled: interactive`；`save()` 第 595–621 行；课程页第 51–64 行，`packId: state.packId`、`nodeId: ""`；`saving` 第 17 行。
- `apps/ios/Qlutch/Chat/AiChatSave.swift` -- `save` 第 69–124 行（两者都非空才复用，否则新建、`setPackTitle`、`prefix(5)` 上传、`createKnowledgeImport`）；`prepareAndRecognize` 第 53 行；`setPackTitle` 第 330 行（`private`，保存复用写回标题时可在同文件内调用）。
- `apps/ios/Qlutch/Chat/AiChatLogic.swift` -- `packId`、`firstMaterialId`、`failGenerate`、`toastClosed`、`onFailed`、`shouldMarkFirstPackDone`。
- `apps/ios/Qlutch/UI/PublicLibrary.swift` -- `ActionButton` 的 `loading`，复用，不改。
- `apps/ios/Qlutch/UI/TopToast.swift` -- `TopToastCenter.shared.showCapsule`，复用，不改。
- `apps/ios/Qlutch/Chat/Course/CourseView.swift` -- `.task` 第 47–63 行：仅当 token、`packId` 非空且 `remoteSteps` 为空才请求，失败写 `state.loadError`；`outline` 第 65–102 行生成中只显示标题和黑点，失败时在 `.task` 的失败分支触发顶部胶囊，`outline` 不改。
- `apps/ios/Qlutch/Chat/Course/CourseLogic.swift` -- `loadError` 第 29 行，界面未读取。
- `apps/ios/Qlutch/Chat/Course/CourseRemote.swift` -- `ensure`，复用，不改。
- `apps/ios/Qlutch/Home/PackPage.swift` -- `onStart` 约第 258–271 行；`CourseFlowView` 调用第 328–339 行。任务 6 只核对。

服务端（只读，核对用）
- `services/api/internal/knowledge/step_course.go` -- `EnsureStepCourse`：已有课程直接返回；材料不足或无步骤返回 422，不落库。`buildS03UserText`：`nodeID` 非空时加「限定知识点」。
- `services/api/internal/knowledge/service.go` -- `UploadURL` 在签发时 `InsertMaterial`，无上传完成状态。

## Tasks & Acceptance

**Execution:**

任务 1 · 聊天页还没有知识包时，先准备再进课程（路径 A）
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` -- 落地页 StepByStep 分支：`packId` 与 `firstMaterialId` 都非空时保持 `showCourse = true`；否则进入准备：置准备中状态，后台建包（`createPack(bearer, name)`，name 为 `state.packName`，空则「未命名知识包」）并上传照片，不调用 `createImport`，不改 `phase`，不调用 `markFirstPackDone`。只有这次需要上传的照片全部成功后，才写回 `packId`、`firstMaterialId` 再 `showCourse = true`；部分成功只记录已成功照片，`firstMaterialId` 保持为空。落地页 `ActionButton` 增加 `loading = 准备中`。准备期间三张 `ModeCard` 的 `enabled` 改为 `interactive && !准备中`，准备结束（成功或失败）后恢复。准备函数可参考 e642d0ab 的 `prepareCoursePack`，但要加上逐张记录（任务 3）。 -- 修掉空 packId 打开课程页且不发请求的卡住
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatLogic.kt` -- 如需要，增加纯函数判断是否需要先准备、准备结果如何落到状态，便于单元测试。 -- 把判断从界面里分离
- [ ] `apps/ios/Qlutch/Chat/AiChatView.swift` -- 同样分支：已有包且材料已上传时保持现状（取 token 后 `showCourse = true`）；否则准备，`preparingCourse` 期间落地页 `ActionButton` 传 `loading: preparingCourse`，三个 `modeButton` 传 `enabled: interactive && !preparingCourse`；只有全部照片成功才写回 `firstMaterialId` 并打开课程；不标记首包。 -- 与 Android 同一行为
- [ ] `apps/ios/Qlutch/Chat/AiChatSave.swift` -- 新增准备函数：建包、`setPackTitle`、上传 `photoURLs.prefix(5)`，不创建导入作业；返回 `packId`、首个 `materialId` 和逐张上传结果。 -- 复用现有保存导入的建包与上传步骤
- 验收：还没有知识包时点「开始课程」，不会立刻进入只有标题和黑点、且不发请求的课程页；建包和上传成功后才打开课程，课程页请求生成；准备期间「开始课程」不可点，按钮左侧出现已有 loading 转圈，三张模式卡片也不可点；不会因此开始记忆模式题卡生成；注册路径不把首包引导记为完成；首页导入和注册流程进入的同一聊天页行为一致。

任务 2 · 已有知识包且材料已上传时，直接进课程（路径 B）
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt`、`apps/ios/Qlutch/Chat/AiChatView.swift` -- 保留现状：`packId` 与 `firstMaterialId` 都非空（即上次全部照片已上传成功）时直接打开课程，不建包、不上传；`courseState` 继续保存在聊天页。 -- 不重复建包
- 验收：已有知识包且材料已上传时，点「开始课程」直接进入课程，不新增知识包；再次进入同一门课程，内容与已落库一致；关闭回到聊天页，再点从保留进度继续，聊天页不新增进度展示。

任务 3 · 建包或上传失败，以及失败后重试（路径 C）
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` -- 失败时结束准备中状态，不打开课程页，模式卡片和「开始课程」恢复可点；若已建出知识包则记住 `packId`；按本地路径记录每张 PUT 成功的照片，部分成功时 `firstMaterialId` 保持为空；用 `showCapsule(AiChatLogic.FAIL_GENERATE)`，不调用 `onFailed`。重试时复用 `packId`，只上传未记录成功的照片。 -- 失败留在落地页，重试不重复照片
- [ ] `apps/ios/Qlutch/Chat/AiChatView.swift`、`apps/ios/Qlutch/Chat/AiChatSave.swift` -- 同上，用 `TopToastCenter.shared.showCapsule(AiChatLogic.failGenerate)`。 -- 两端一致
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatLogic.kt` -- 如放纯函数，增加「还需上传的照片」计算，供单元测试。 -- 验证只补未成功照片
- 验收：失败时人留在聊天页，准备已结束，模式卡片和「开始课程」恢复可点，出现「生成失败，请重试」，不会停在没有请求的课程页；上次没建出包时再点重新建包；上次已建出包时再点复用该 `packId`，不新增知识包；多张照片传到一半失败后，`firstMaterialId` 仍为空，再点会走补传而不是直接进课程；已成功的照片不再上传，同一知识包里不因重试出现重复照片。

任务 4 · 记忆模式和笔记不被带偏（路径 E）
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` 的 `saveAndImport` -- `existingPackId` 非空但 `existingMaterialId` 为空时，不 `createPack`，复用 `existingPackId`，只上传尚未成功的照片，全部成功后才写 `firstMaterialId`，再 `createImport(..., learningMode = "memory")`；面板名称与该包当前标题不同时，用 `setPackTitle` 把面板名称写回该包，相同则不改标题；两者都非空、两者都为空的现有分支保持不变。 -- 路径 C 之后改走保存不另建知识包
- [ ] `apps/ios/Qlutch/Chat/AiChatSave.swift` 的 `save` -- 同样处理 `existingPackId` 非空、`existingMaterialId` 为空；名称不同时调用同文件的 `setPackTitle` 写回。 -- 两端一致
- [ ] `apps/ios/Qlutch/Chat/AiChatView.swift` 的 `save()` 与 `apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt` 的 `runSave()` -- 把已记录的逐张上传结果和该知识包当前标题传给保存函数，用于判断名称是否改过；保存成功后照旧写回状态。 -- 让保存知道哪些照片已成功、标题是否变化
- 不改：`onStartMemory`、保存面板、`notesOrStepToast`、笔记提示。
- 验收：记忆模式保存仍进入题卡生成；路径 A 成功后再保存不新增知识包；只建出知识包、材料没传完（含部分照片已成功）时再保存，复用该包并只补未成功照片，不新增知识包；此时面板名称改过则该包标题变为面板名称，没改则保持原标题；保存失败表现不变；笔记仍提示「暂未开放」。

任务 5 · 课程生成失败时能看出失败（路径 F，两个入口都适用）
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` -- `CourseFlow` 在 `OutlineGenerating` 请求失败、`state.loadError` 被写入后，调用已有 `showCapsule(AiChatLogic.FAIL_GENERATE)` 弹出「生成失败，请重试」。`OutlineScreen` 的标题和黑点不改，黑点可以保留；左上返回 `onClose` 保留。请求失败分支现在的 `delay(1200)` 不改变界面，保持或去掉由实现决定，不新增行为。 -- 失败与生成中可区分
- [ ] `apps/ios/Qlutch/Chat/Course/CourseView.swift` -- `.task` 在 `outlineGenerating` 请求失败、写入 `state.loadError` 后，调用 `TopToastCenter.shared.showCapsule(AiChatLogic.failGenerate)`；`outline` 的标题和黑点不改，保留返回。 -- 两端一致
- 不改大纲页布局和文字。
- 两个入口共用这两个课程页组件，所以聊天页入口和知识地图入口同时生效。
- 验收：生成失败后课程页出现顶部胶囊「生成失败，请重试」；可以返回进入前的页面（聊天页或知识包页）；失败和正在生成可以区分；失败不写入空课程（服务端现状）。

任务 6 · 知识地图「AI私教」保持按知识点进入（路径 D）
- [ ] 不改文件。只核对 `apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt` 第 525–543、608–617 行和 `apps/ios/Qlutch/Home/PackPage.swift` 第 258–271、328–339 行：传该知识包 `packId` 和 `tutorNodeId`，不经过聊天页准备逻辑。 -- 确认聊天页改动不影响该入口
- 验收：知识地图选「AI私教」并开始后，进入该知识点的分步课程；不新建知识包；记忆模式仍进刷题卡；聊天页整包课程与知识点课程分别保存、互不覆盖（服务端按 `user_id, pack_id, node_id` 唯一）。

任务 7 · 已合入的课程内推进只核对，不重做
- [ ] 不改文件。只核对 `CourseLogic.kt`、`CourseLogic.swift`、`CourseUi.kt`、`CourseView.swift` 中：大纲列出全部步骤并按生成结果推进；答错扣 1 颗爱心，答对 +10；「提示」不直接给答案；「重新生成」、编辑标题、步骤下拉、分享保留按钮且不新增行为；最后一步后不出现结算页或完成页；界面沿用 deliver-v9。 -- 确认本次改动不碰课程内推进
- 注意：任务 5 只在 `CourseUi.kt`、`CourseView.swift` 的请求失败处弹出顶部胶囊，不改大纲页显示。
- 验收：已合入行为与确认设计一致的，不改；发现偏离时先停下来回报，不自行改口径。

建议顺序：任务 1 → 任务 3（共用准备函数和逐张记录）→ 任务 4 → 任务 2 → 任务 5 → 任务 6、7 核对。

**Acceptance Criteria:**
- A: WHEN 照片导入后标题已识别、`packId` 为空，用户选「分步课程」点「开始课程」，THEN 两端先建包并上传照片，期间留在落地页且「开始课程」显示已有 loading 并不可点，三张模式卡片也不可点，全部照片上传成功后才写入 `firstMaterialId`、打开课程页并请求生成整包课程。
- A-fail: IF 建包或上传失败，THEN 不打开课程页，留在落地页，准备结束后模式卡片和「开始课程」恢复可点，出现「生成失败，请重试」；部分成功时 `firstMaterialId` 保持为空。
- B: WHEN `packId` 与 `firstMaterialId` 都非空时点「开始课程」，THEN 不建包、不上传，直接进入课程；已有落库内容时读库。
- C: WHEN 上次已建出知识包但材料没传完，用户再点「开始课程」，THEN 复用该 `packId`，只上传还没传成功的照片，同一包内不出现重复照片；全部成功后才写 `firstMaterialId`。
- D: WHEN 知识地图知识点选「AI私教」并开始学习，THEN 进入该知识点课程，带该 `packId` 和 `nodeId`，不新建知识包。
- E: WHEN 已建出知识包但材料没传完，用户改走记忆模式保存，THEN 复用该 `packId` 补传未成功照片，再创建记忆模式导入作业，不另建知识包；面板名称与该包当前标题不同时写回面板名称，相同则保持原标题；笔记仍提示「暂未开放」。
- F: WHEN 课程页的生成请求失败或材料不足，THEN 课程页弹出已有顶部胶囊「生成失败，请重试」并保留返回，黑点可以保留，大纲页文字不改。
- G: 注册路径为课程建包时，不把首包引导记为完成。

## Implementation Notes

## Plan Change Log

- 2026-12-24 Asia/Shanghai · 产品经理PRD 核对退回，按四点修订，仍为 draft：
  1. `firstMaterialId` 只在这次需要上传的照片全部成功后写入；部分成功保持为空，已成功照片按本地路径另记。原因：原先「取第一张成功照片」会让第一张成功、后面失败时下次按路径 B 直接进课程，剩余照片不补传。
  2. 课程生成失败改用已有顶部胶囊「生成失败，请重试」，不把大纲页黑点位置改成文字；黑点可保留，保留返回。
  3. 准备期间三张模式卡片也不可点；准备结束（成功或失败）后恢复可点，与失败后仍可点不冲突。
  4. 保存复用尚未传完材料的知识包时，面板名称与该包当前标题不同则写回面板名称，相同则保持原标题。
  原三个开放问题按 2、3、4 收口，已从 Open Questions 移除。KEEP：路径 A–F 的逐条结构、已有 loading 表现的引用、e642d0ab 只作对照。

## Review Triage Log

- 2026-12-24 18:01 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `cce651512ace768ed94bd1b5ce7de1863a96b839`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `3b693598b5c52815944fb176fdf8bcf3058a35d4` 早于代码提交 `74750193ad4e8b6497a1889c920987d8eecebb2c`，修正提交 `cce651512ace768ed94bd1b5ce7de1863a96b839` 在代码之后。路线 `full`。
- 路径：只有这次需要上传的照片全部成功才写 `firstMaterialId`；部分成功保持为空，已成功照片按本地路径记录。准备期间「开始课程」和三张模式卡片不可点，结束后恢复。课程生成失败用已有顶部胶囊「生成失败，请重试」，不改大纲页黑点文字，保留返回。保存复用尚未传完材料的知识包时只补未成功照片；面板名称不同才写回标题。
- 上次退回后已改：iOS 聊天页根上放已有 `TopToastHost`，落地页和课程页的失败胶囊都能显示；iOS 复用已有知识包时不再写标题；保存写回标题后，两端更新比较用的标题。
- 必改：无。
- 建议：无。界面由辉手动测试。

## Design Notes

准备状态与「材料已上传」的关系：

```
packId 空                         -> 建包 + 上传未成功照片
packId 非空, firstMaterialId 空   -> 复用 packId + 只上传未成功照片
packId 非空, firstMaterialId 非空 -> 直接打开课程（路径 B）
```

逐张记录示例（3 张照片，第 2 张 PUT 失败）：

```
第 1 次：p1 成功，p2 失败 -> 停止，按本地路径记录 {p1}，firstMaterialId 仍为空
再点「开始课程」：firstMaterialId 为空 -> 走补传，跳过 p1，只传 p2、p3
p2、p3 都成功 -> 写入 firstMaterialId，打开课程
```

失败提示不走 `onFailed`：`onFailed` 会把 `phase` 改成 Failed，而 `landingInteractive` 只在 Landing 为真，模式卡片和「开始课程」会不可点，与设计「仍可点」不符。

## 已收口

产品经理PRD 核对本计划后退回，以下三点已收口，原 Open Questions 已移除：

1. 课程生成失败的提示：用已有顶部胶囊「生成失败，请重试」，不把大纲页黑点的位置改成这句文字。失败后黑点可以保留，但胶囊要出现，以此和正在生成区分。保留返回，不新做失败页。
2. 准备期间：三张模式卡片也不可点，避免同时改选记忆模式并打开保存面板。准备结束（成功或失败）后恢复可点；失败后模式卡片和「开始课程」仍可点。
3. 保存复用尚未传完材料的知识包：保存面板里的名称与这个知识包当前标题不同时，把面板里的名称写回这个知识包；名称没改则保持原标题。

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest` -- expected: 编译通过，`AiChatLogicTest`、`CourseLogicTest` 通过
- `cd apps/ios && xcodebuild -project Qlutch.xcodeproj -scheme Qlutch -destination 'generic/platform=iOS Simulator' build` -- expected: 编译通过

**Manual checks (if no CLI):**
- 按开发任务「代码完成后再按验收逐条对照」执行；本轮不安排界面自测，交付后由辉手动测试。
- 代码检查：课程准备路径不出现 `createImport` / `createKnowledgeImport`；不出现 `markFirstPackDone`；失败分支不调用 `onFailed`。
