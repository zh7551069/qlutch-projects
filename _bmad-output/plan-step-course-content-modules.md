---
title: '分步课程章节讲解内容区公共组件：按材料出现的模块样式'
type: feature
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: '2893f2b329ef0dad040e1d39537304ce3a77291f'
route: full
route_source: pinned
risk: medium
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/设计 · 分步课程章节讲解内容区模板与生成提示词（确认样式 v0.3.0 · 2026-12-25）.md'
  - '/Users/zenghui/Documents/code/qlutch-projects/figma-files/AI私教分步课程-modules-v1-1225/code/index.html'
  - '/Users/zenghui/Documents/code/qlutch-projects/figma-files/AI私教分步课程-modules-v1-1225/code/styles.css'
---

<!--
本计划只做规划。产品经理核对通过之前不改代码，也不提交本文件。核对通过后先把计划单独提交，再开始改代码。计划和第一笔代码不能在同一次提交。
status 保持 draft。review 留空，评审结论由产品经理核对后填写，全栈不自己填。
依据：确认样式 v0.3.0，md5 79e43694c5416adc67691c046f6e7df9。
辉 2026-12-25 11:38 Asia/Shanghai 原文「可以」，确认 modules-v1-1225 这版样式，以及两处：原因、例题、对比、常见错误没有小标题时显示模块名；对比保持左右两列，长文案在列内换行。
基线：origin/main 2893f2b329ef0dad040e1d39537304ce3a77291f，分步课程验收修复的普通合并。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/step-course-content-modules-plan，分支 cursor/step-course-content-modules-plan。
样式源：主工作树 /Users/zenghui/Documents/code/qlutch-projects/figma-files/AI私教分步课程-modules-v1-1225/code/index.html 与 styles.css。该目录不在 git 里，本 worktree 没有这份文件。frames/01 到 14 只作对照。顶部灰条「knowledge_point 知识要点 · 沿用已确认样式」这类标注，以及组合图底部「本组合出现 / 本组合未出现」，不是页面内容。
Bridge 帧：01 knowledge_point 在 left 0 top 0；02 case 在 left 430 top 0；03 process 在 left 860 top 0；04 objective 在 left 1290 top 0；05 definition 在 left 0 top 900；06 cause 在 left 430 top 900；07 worked_example 在 left 860 top 900；08 comparison 在 left 1290 top 900；09 misconception 在 left 0 top 1800；10 analogy 在 left 430 top 1800；11 summary 在 left 860 top 1800；12 组合 A 在 left 1290 top 1800；13 组合 B 在 left 0 top 2700；14 组合 C 在 left 430 top 2700。页面底色 fr-18q2vp 为 rgb(255,255,255)。
risk 为 medium：两端讲解内容区新增公共组件和 8 个新模块，并补上目前没有画出来的步骤标题；不改提示词、生成逻辑、页头、奖励胶囊、底部按钮和滑到底追问。
模板建议 900–1600 tokens；按要求逐条写用户路径，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 章节讲解内容区现在只按已确认样式画 knowledge_point、case、process。objective、definition、cause、worked_example、comparison、misconception、analogy、summary 会落到未知类型的普通文字，没有 modules-v1-1225 的样式。讲解正文里也没有画出步骤标题。

**Approach:** 在 Android 和 iOS 各做一个章节讲解内容区公共组件，由讲解页调用。步骤标题画在内容区最上面。知识要点、案例、流程沿用已确认样式。其余 8 个模块按这版 Bridge 新样式。模块只渲染该步 blocks 里实际出现的类型，按落库顺序显示，不补空模块，不在客户端重排。现行「AI 生成分步课程」提示词不替换。

**Success signal:** 打开某一步讲解时，内容区顶部是该步标题，下面只出现该步 blocks 里有的模块。新模块对上 modules-v1-1225。原因、例题、对比、常见错误在 title 为空时显示模块名。对比保持左右两列，长文案在列内换行。线上提示词不变。

## Boundaries & Constraints

**Always:**
- 只做 Android 和 iOS。两端同一套内容区行为。不做鸿蒙。
- 样式以 Bridge HTML 和 styles.css 为准，帧 01 到 14 只作对照。
- 步骤标题是页面标题，不是内容块。用该步 title。Bridge 组合示意和 04 的步骤标题是 26 / 700 / 行高 36 / 字距 -0.2 / rgb(15,23,42)。
- 知识要点、案例、流程的结构、颜色和图标含义沿用已确认样式，继续用现有 KnowledgePointBlock、CaseBlock、ProcessBlock，不另起一套。案例图标改用这版 Bridge 02 的打开的书 `svgs/1jkz46w.svg`（Phosphor Regular book-open），流程图标改用这版 Bridge 03 的带序号列表 `svgs/18irszi.svg`（Phosphor Regular list-numbers），不再用现在的 `CourseFramePaths.DOC` 和 `STACK`。字号改成这版 Bridge 01 到 03：知识要点正文 17 / 400 / 行高 31，下划线片段仍是 700，只划片段；案例标题 19 / 700 / 行高 28，案例正文 17 / 400 / 行高 30；流程标题 19 / 700 / 行高 28，步骤名和步骤说明 17 / 行高 29，步骤名仍是 700 并下划线，序号圆里的数字仍是 14 / 700。辉 2026-12-25 11:58 Asia/Shanghai 已确认。
- 讲解正文左右边距改为 20，模块宽 350。辉 2026-12-25 11:58 Asia/Shanghai 已确认。
- 本步目标、定义、原因、例题、对比、常见错误、类比、小结按 modules-v1-1225 新样式。
- 原因、例题、对比、常见错误：title 非空时显示该小标题；title 为空时分别显示「原因」「例题」「对比」「常见错误」。
- 对比保持左右两列。列标题或列正文过长时在列内换行，不改成上下两块，不缩小字号。
- 所有内容模块按该步已有 blocks 按需出现。没有的类型不出现，不补空模块，不一步出齐。
- 客户端按 blocks 的落库顺序显示，不按模板编号重排。生成侧的排列规则不在这次改。
- 没有 blocks 的旧课程，继续用现有 lead、list_title、items、closing 回退，不改这条回退。这条回退的讲解正文左右边距同样为 20，模块宽 350。
- 页头、奖励胶囊、底部「我明白了」和消息按钮、滑到底后的三个追问按钮和输入框，保持验收修复后的现状。
- 不替换线上「AI 生成分步课程」提示词。

**Never:**
- 不改 services/airuntime/prompt_defaults.go 的 DefaultS03Prompt，不改后台已保存的提示词。
- 不改生成成功或失败的判定、失败界面、生成中页面。
- 不改页头、奖励胶囊、底部按钮、滑到底判定和追问。
- 不把 Bridge 顶部灰条和组合图底部说明画进页面。
- 不合 main，不部署，不打包，不装真机。计划核对通过前不提交。
- 不安排界面自测。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| P-标题 | 进入某一步讲解 | 该步有 title | 内容区最上面显示该步标题 | 打开讲解不新增失败态 |
| P-沿用 | 该步只有 knowledge_point、case、process | 落库 blocks 只有这三类 | 三类结构、颜色和图标含义仍沿用。案例图标用 Bridge 02 的打开的书，流程图标用 Bridge 03 的带序号列表，不用 DOC 和 STACK。字号改成这版 Bridge 01 到 03 | 无 |
| P-新模块 | 该步 blocks 含新类型 | objective、definition、cause、worked_example、comparison、misconception、analogy 或 summary | 按 modules-v1-1225 显示该模块 | 无 |
| P-空标题 | 原因、例题、对比、常见错误的 title 为空 | title 为空字符串 | 显示模块名 | 无 |
| P-有小标题 | 上述四类 title 非空 | title 为材料小标题 | 显示该小标题 | 无 |
| P-对比换行 | 对比列标题或列正文较长 | items 两项 | 仍左右两列，长文案在列内换行 | items 不足两项时不崩溃，有几项显示几项，不补空列 |
| P-按需 | 该步只有部分模块 | blocks 是子集 | 只显示出现的模块，不补未出现的模块 | 无 |
| P-旧课程 | explain 没有 blocks | blocks 缺失或为空 | 仍显示 lead、列表和 closing。讲解正文左右边距为 20 | 无 |
| P-未知类型 | blocks 含未列出的 type | 例如 weird_future | 保持现在的未知类型回退：有 text 显示 text，否则显示 title，并显示 items | 不因此失败 |
| P-提示词 | 线上生成课程 | 现行提示词未替换 | 提示词和生成结果口径不变 | 生成失败界面不变 |

</frozen-after-approval>

## 现状（origin/main 2893f2b3）

- Android 讲解正文在 `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` 的 `StepExplainBody`，约 855–933 行。有 blocks 时按 type 分支：`knowledge_point` 走 `KnowledgePointBlock`，`case` 走 `CaseBlock`，`process` 走 `ProcessBlock`。其他 type 走 else，把 text 或 title 画成 15 号普通文字，items 画成带下划线的标题加说明。没有画出步骤标题。正文左右 padding 16，块间距 12。
- `KnowledgePointBlock` 约 936–969 行：普通正文，按下划线片段加粗并加下划线。正文 15 / 行高 24。解析已同时接受字符串和 `{"text":"..."}`。
- `CaseBlock` 约 971–1003 行：浅蓝底 #EFF6FF，圆角 22，蓝色圆标和蓝色标题，标题为空时显示「案例」，正文缩进 40。图标是 `CourseFramePaths.DOC`，不是 Bridge 02 的 book-open。标题 15，正文 14。
- `ProcessBlock` 约 1005–1063 行：浅紫底 #F5F3FF，紫色圆标、序号圆和竖线 #DDD6FE，步骤名加粗下划线。标题为空时不画标题行。图标是 `CourseFramePaths.STACK`。标题 15，步骤文字 14。
- Android 解析在 `CourseContentParse.kt` `parseBlocks` 约 76–97 行，保留 type、text、title、underlines、items。模型在 `CourseLogicExt.kt` `ExplainBlock`。状态字段 `blocksByStep` 在 `CourseLogic.kt` 约 100 行。
- iOS 讲解正文在 `apps/ios/Qlutch/Chat/Course/CourseView.swift` `stepExplain` 约 824–898 行，块渲染在 `explainBlockView` 约 901–997 行，分支与 Android 相同。未知类型同样是普通文字。没有画出步骤标题。左右 padding 16。
- iOS `knowledgePointText` 约 999–1009 行画知识要点下划线。解析在 `CourseRemote.swift` `parseBlocksByStep` 约 478–516 行，字符串和对象下划线都接受。`ExplainBlockPayload` 有 type、text、title、underlines、items。
- 服务端 `stepCourseBlock` 在 `services/api/internal/knowledge/step_course.go` 约 77–83 行，字段是 type、text、title、underlines、items。对比的两项可以放进 items 的 title 和 body。落库时 `json.Marshal(content)` 约 183 行，会保留这些字段和任意 type 字符串。服务端不按 type 丢弃块。`step_course_new_test.go` 已覆盖未知类型 `weird_future` 能被解析保留。
- 现行生成提示词是 `services/airuntime/prompt_defaults.go` 的 `DefaultS03Prompt`，约 307 行起，讲解块类型仍是 knowledge_point、case、process。这次不改。

## 用户路径

每条写：从哪里进入、当时有没有课程或前置条件、会不会发请求、成功后看到什么、失败后看到什么。

### 路径 1 · 聊天页选「分步课程」，点「开始课程」，课程生成成功

- 进入：首页拍照或相册导入后的 AI 聊天页，或注册流程拍照后的同一个聊天页。第三项「分步课程」，主按钮「开始课程」。
- 前置：还没有这门课程，或已有落库课程。入口和建包、上传前置不改。
- 请求：课程页请求创建或读取分步课程。没有落库课程时服务端按现行提示词生成并落库；已有时返回已落库内容。
- 成功：生成中页面保持现状。完成后进入章节页。本路径成功时不进入讲解页。之后从章节页进入讲解，见路径 4。
- 失败：见路径 3。建包或上传失败仍留在聊天落地页，出现「生成失败，请重试」，不改。

### 路径 2 · 知识地图知识点「AI私教」，点「开始学习」，课程生成成功

- 进入：知识包详情的知识地图，点知识点，学习方式选「AI私教」，点「开始学习」。
- 前置：已有知识包。用该知识包和该知识点。
- 请求：请求该知识点的分步课程。已落库时返回已有内容。
- 成功：生成中页面保持现状。完成后是该知识点的章节页。之后进入讲解见路径 4。
- 失败：见路径 3，可关闭回知识包页。

### 路径 3 · 章节列表出现前，课程生成失败

- 进入：路径 1 或路径 2 打开课程页之后，生成没有成功。
- 前置：请求已经发出。
- 请求：创建或读取分步课程失败，接口仍返回原来的失败结果。
- 成功：不适用。
- 失败：停在生成中页面，保持现状，顶部胶囊「生成失败，请重试」，保留返回。这次不改这个界面，也不改提示词。

### 路径 4 · 从章节页进入某一步讲解

- 进入：章节页点「开始课程」，经现有课程加载页进入仍保留的第一步讲解；或点章节卡、切换步骤弹框进入某一步讲解；或上一步推进进入下一步讲解。
- 前置：大纲已生成，课程内容已在本地。
- 请求：打开或显示该步讲解不发保存请求。点「我明白了」才把该步讲解记为已学习并保存，口径不改。
- 成功：页头、奖励胶囊和底部按钮保持验收修复后的首屏。白色内容区最上面显示该步标题。下面按该步 blocks 的顺序显示已有模块。没有的模块不出现。讲解正文左右边距改为 20，模块宽 350。
- 失败：本路径打开讲解没有新的请求失败态。

### 路径 5 · 该步只有知识要点、案例或流程

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 只有 knowledge_point、case、process，或其中一部分。现行提示词生成的课程属于这条。
- 请求：不发请求。
- 成功：知识要点、案例、流程的结构、颜色和图标含义不变。知识要点仍是普通正文，只给 underlines 片段加下划线；正文改为 17 / 400 / 行高 31，下划线片段仍是 700，只划片段。案例仍是浅蓝底卡片、蓝色图标和蓝色标题，标题为空时显示「案例」。图标改为这版 Bridge 02 的打开的书 `svgs/1jkz46w.svg`，不再用 `CourseFramePaths.DOC`；标题改为 19 / 700 / 行高 28，正文改为 17 / 400 / 行高 30。流程仍是浅紫底卡片、序号圆和竖线、步骤名下划线。图标改为这版 Bridge 03 的带序号列表 `svgs/18irszi.svg`，不再用 `CourseFramePaths.STACK`；标题改为 19 / 700 / 行高 28，步骤名和步骤说明改为 17 / 行高 29，步骤名仍是 700 并下划线，序号圆里的数字仍是 14 / 700。讲解正文左右边距为 20，模块宽 350。
- 失败：无。

### 路径 6 · 该步有本步目标

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 含 objective。现行提示词不会生成这一类型；只有落库数据里已有该块时才会看到。
- 请求：不发请求。
- 成功：紧接在步骤标题下面。不加卡片。一行是紫色圆图标加标签「本步目标」，图标底和标签 rgb(124,58,237)，标签 16 / 700 / 行高 24。下面是目标正文，17 / 400 / 行高 31 / rgb(15,23,42)，与内容区左缘对齐，不缩进。图标用 Bridge 04 的 `svgs/opp6fp.svg`，Phosphor Regular target。与标题的上间距 14。标签行与正文间距 8。
- 失败：无。没有 objective 时不显示这一块。

### 路径 7 · 该步有定义

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 含 definition。title 是术语，text 是定义。
- 请求：不发请求。
- 成功：白底卡片，圆角 22，内描边 1.5 rgb(228,232,245)。内边距上 16、左右 18、下 18。左上小标签「定义」，13 / 500 / 行高 18 / rgb(100,116,139)，左缘与术语对齐。下面一行是圆形图标加术语，图标底 rgb(51,65,85)，术语 19 / 700 / 行高 28 / rgb(15,23,42)。术语下面是定义正文，缩进 40，17 / 400 / 行高 30。图标用 Bridge 05 的 `svgs/fyhyy6.svg`。单独的 05 帧里术语没有下划线，按 05 画，不按组合 A 里术语的下划线。
- 失败：无。

### 路径 8 · 该步有原因

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 含 cause。
- 请求：不发请求。
- 成功：浅橙底 rgb(255,247,237) 卡片，圆角 22，内边距上 18、左右 18、下 20。标题行是圆形图标加标题，图标底和标题 rgb(194,65,12)，标题 19 / 700 / 行高 28。title 非空时显示该小标题；title 为空时显示「原因」。下面是原因及其结果的正文，缩进 40，17 / 400 / 行高 30。图标用 Bridge 06 的 `svgs/1vvzu8c.svg`。
- 失败：无。

### 路径 9 · 该步有例题

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 含 worked_example。
- 请求：不发请求。
- 成功：白底卡片，圆角 22，内描边 1.5 rgb(147,197,253)。标题行是圆形图标加标题，图标底和标题 rgb(29,78,216)，标题 19 / 700。title 非空时显示该小标题；title 为空时显示「例题」。下面是示范题目、做法和结果的一段正文，缩进 40，17 / 400 / 行高 30。不拆成三个固定小标题。图标用 Bridge 07 的 `svgs/1xiawjq.svg`，Phosphor Regular pencil-simple，两端已有这个图标。
- 失败：无。

### 路径 10 · 该步有对比

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 含 comparison。items 是被对比的两边，每项有 title 和 body。text 是差别。
- 请求：不发请求。
- 成功：浅靛底 rgb(238,242,255) 卡片，圆角 22，左右内边距 16，上下 18。标题行是圆形图标加标题，图标底和标题 rgb(67,56,202)，标题 19 / 700。title 非空时显示该小标题；title 为空时显示「对比」。下面左右两列白底小卡，列圆角 16，列间距 10，列内边距上 12、左右 12、下 14。列标题 16 / 700 / 行高 24，列正文 15 / 400 / 行高 24，都是 rgb(15,23,42)。两列下面是差别，17 / 行高 30，「差别：」加粗，后面接 text。若 text 已以「差别：」开头，不重复加。列标题或列正文过长时在列内换行，两列仍并排，不改成上下两块，不缩小字号。图标用 Bridge 08 的 `svgs/1jyee17.svg`。
- 失败：无。items 不足两项时不崩溃，不补空列。

### 路径 11 · 该步有常见错误

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 含 misconception。
- 请求：不发请求。
- 成功：浅红底 rgb(254,242,242) 卡片，圆角 22。标题行是圆形图标加标题，图标底和标题 rgb(220,38,38)，标题 19 / 700。title 非空时显示该小标题；title 为空时显示「常见错误」。下面是一段正文，缩进 40，17 / 400 / 行高 30，不拆成「错 / 对」两行。图标用 Bridge 09 的 `svgs/18qv6ba.svg`。
- 失败：无。

### 路径 12 · 该步有类比

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 含 analogy。只有 text。
- 请求：不发请求。
- 成功：浅黄底 rgb(255,251,235) 卡片，圆角 22。标题行是圆形图标加固定标题「类比」，图标底和标题 rgb(161,98,7)，标题 19 / 700。下面是类比正文，缩进 40，17 / 400 / 行高 30。图标用 Bridge 10 的 `svgs/1lw2sim.svg`。
- 失败：无。

### 路径 13 · 该步有小结

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 含 summary。
- 请求：不发请求。
- 成功：浅绿底 rgb(240,253,244) 卡片，圆角 22。标题行是圆形图标加固定标题「小结」，图标底和标题 rgb(21,128,61)，标题 19 / 700。下面是收束正文，缩进 40，17 / 400 / 行高 30。单独的 11 帧里小结正文没有下划线，按 11 画。位置跟落库顺序，生成侧会把小结放在最后，客户端不重排。图标用 Bridge 11 的 `svgs/1egym6o.svg`。
- 失败：无。

### 路径 14 · 一步只出现部分模块

- 进入：路径 4 的讲解正文。
- 前置：该步 blocks 是部分类型。组合 A 是步骤标题、本步目标、知识要点、定义。组合 B 是步骤标题、知识要点、例题、对比、常见错误、小结。组合 C 是步骤标题、原因、案例、流程、类比。
- 请求：不发请求。
- 成功：只显示该步实际有的模块，顺序与 blocks 一致。不补未出现的模块，不一步出齐 11 个模块。卡片模块与上一块的间距按 Bridge 为 22。标题之后的第一段或本步目标上间距 14。知识要点段落之间上间距 14。
- 失败：无。

### 路径 15 · 旧课程没有 blocks

- 进入：路径 4 的讲解正文。
- 前置：该步 explain 没有 blocks，或 blocks 为空。
- 请求：不发请求。
- 成功：继续显示现有 lead、list_title、items、closing。不把旧结构改成新模块。步骤标题仍显示在内容区最上面。讲解正文左右边距为 20，模块宽 350。
- 失败：无。

### 路径 16 · 未知块类型

- 进入：路径 4 的讲解正文。
- 前置：blocks 里有上述 11 种以外的 type。
- 请求：不发请求。
- 成功：保持现在的未知类型回退，不丢这块文字。
- 失败：无。

### 路径 17 · 讲解滑到底和追问

- 进入：路径 4 的讲解，内容超出一屏，用户滑到讲解底部；或向上滑离开底部；或点输入框右侧关闭。
- 前置：讲解已显示。
- 请求：滑到底本身不发请求。自己输入并发送仍按当前步骤请求追问。
- 成功：滑到底、离开底部、关闭输入框，都保持验收修复后的行为。内容区模块随正文滚动。
- 失败：提问请求失败仍显示「暂时没法回答，请稍后再试。」

### 路径 18 · 重新生成

- 进入：章节页滑到底，点「重新生成」。
- 前置：大纲已生成。
- 请求：请求服务端重新生成这门课程。仍用现行提示词。
- 成功：沿用已确认的重新生成结果。之后进入讲解，内容区按落库 blocks 显示。
- 失败：停在生成中页面，保持现状，顶部胶囊「生成失败，请重试」，保留返回。

### 路径 19 · 生成中页面

- 进入：课程正在生成，或生成失败停在生成中页面。
- 前置：沿用已确认现状。
- 请求：沿用现有生成请求。
- 成功或失败：生成中页面保持现状，不在这次改。

## Code Map

Android：
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` `StepExplainBody` 约 855–933 行 -- 讲解内容区现状。改为调用公共组件，并传入该步 title 和 blocks。追问按钮和输入框仍留在这里，不搬进内容模块。
- 同文件 `KnowledgePointBlock` 约 936–969 行、`CaseBlock` 约 971–1003 行、`ProcessBlock` 约 1005–1063 行 -- 已确认的知识要点、案例、流程。公共组件复用这三块，不重写一套。案例图标换成 Bridge 02 的 `svgs/1jkz46w.svg`，流程图标换成 Bridge 03 的 `svgs/18irszi.svg`，不再用 `CourseFramePaths.DOC` 和 `STACK`。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseContentParse.kt` `parseBlocks` 约 76–97 行 -- 已保留 type、text、title、underlines、items，新类型不需要新字段。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseLogicExt.kt` `ExplainBlock` -- 块模型。
- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PhosphorRegular.kt` -- 已有 Target、PencilSimple。新模块还缺 book-bookmark、arrow-elbow-down-right、columns、warning-circle、quotes、checks 时，从本版 Bridge svgs 补官方 Regular 路径。案例的 book-open 用 Bridge 02 的 `svgs/1jkz46w.svg`，流程的 list-numbers 用 Bridge 03 的 `svgs/18irszi.svg`。
- 新建 `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseExplainContent.kt` -- 章节讲解内容区公共组件。

iOS：
- `apps/ios/Qlutch/Chat/Course/CourseView.swift` `stepExplain` 约 824–898 行 -- 讲解内容区现状。改为调用公共组件。追问仍留在这里。
- 同文件 `explainBlockView` 约 901–997 行、`knowledgePointText` 约 999–1009 行 -- 知识要点、案例、流程和未知类型回退。公共组件复用这三块。
- `apps/ios/Qlutch/Chat/Course/CourseRemote.swift` `ExplainBlockPayload` 约 4–9 行、`parseBlocksByStep` 约 478–516 行 -- 已保留块字段。
- `apps/ios/Qlutch/UI/PhosphorRegular.swift` -- 已有 target、pencilSimple。其余新图标同样从本版 Bridge svgs 补。案例 book-open 和流程 list-numbers 同样用 Bridge 02、03 的图形，不再用文档和叠层。
- 新建 `apps/ios/Qlutch/Chat/Course/CourseExplainContent.swift` -- 章节讲解内容区公共组件。工程用同步根目录，新文件会编进目标。

服务端，只读，不改：
- `services/api/internal/knowledge/step_course.go` `stepCourseBlock` 约 77–83 行 -- 已能保存新类型和 items。
- `services/airuntime/prompt_defaults.go` `DefaultS03Prompt` 约 307 行 -- 现行提示词，不替换。

不改：提示词、生成逻辑、页头、奖励胶囊、底部按钮、滑到底和追问、鸿蒙、主仓未提交改动。

## Tasks & Acceptance

**Execution:**
- [ ] `CourseExplainContent.kt` -- 新增 Android 章节讲解内容区公共组件：步骤标题，按 blocks 顺序分发模块，复用知识要点、案例、流程，新增 8 个模块样式，保留旧课程回退和未知类型回退 -- 路径 4 到 16
- [ ] `CourseUi.kt` `StepExplainBody` -- 讲解正文改为调用该公共组件，追问按钮和输入框不动 -- 路径 4、17
- [ ] `PhosphorRegular.kt` -- 补新模块缺少的 Regular 图标，并把案例、流程图标换成 Bridge 02 的打开的书和 Bridge 03 的带序号列表 -- 路径 5 到 13
- [ ] `CourseExplainContent.swift` -- 新增 iOS 同样的公共组件 -- 路径 4 到 16
- [ ] `CourseView.swift` `stepExplain` -- 讲解正文改为调用该公共组件，追问不动 -- 路径 4、17
- [ ] `PhosphorRegular.swift` -- 补新模块缺少的 Regular 图标，并把案例、流程图标换成 Bridge 02 的打开的书和 Bridge 03 的带序号列表 -- 路径 5 到 13
- [ ] Android `CourseLogicTest.kt` -- 单元测试覆盖空标题显示模块名、对比仍为两列的数据分支、未知类型和旧课程回退。不跑界面自测 -- 路径 8 到 11、15、16

**Acceptance Criteria:**
- AC1: WHEN 用户进入某一步讲解，the system shall 在内容区最上面显示该步标题，并且讲解正文左右边距为 20，模块宽 350。
- AC2: WHEN 该步 blocks 含 knowledge_point、case 或 process，the system shall 保持这三块的结构、颜色和图标含义，案例图标用 Bridge 02 的打开的书 `svgs/1jkz46w.svg`，流程图标用 Bridge 03 的带序号列表 `svgs/18irszi.svg`，不用 `CourseFramePaths.DOC` 和 `STACK`，并把字号改成这版 Bridge 01 到 03：知识要点正文 17 / 400 / 行高 31，下划线片段仍是 700；案例标题 19 / 700 / 行高 28，案例正文 17 / 400 / 行高 30；流程标题 19 / 700 / 行高 28，步骤名和步骤说明 17 / 行高 29，步骤名仍是 700 并下划线，序号圆里的数字仍是 14 / 700。
- AC3: WHEN 该步 blocks 含 objective、definition、cause、worked_example、comparison、misconception、analogy 或 summary，the system shall 按 modules-v1-1225 显示对应模块。
- AC4: WHEN 原因、例题、对比或常见错误的 title 为空，the system shall 显示对应模块名；title 非空时显示该小标题。
- AC5: WHEN 对比的列标题或列正文较长，the system shall 保持左右两列，并让长文案在列内换行。
- AC6: WHEN 该步只有部分模块，the system shall 只显示这些模块，不补未出现的模块。
- AC7: WHEN 该步没有 blocks，the system shall 继续显示旧的 lead、列表和 closing。
- AC8: WHEN 线上生成或重新生成课程，the system shall 不替换现行「AI 生成分步课程」提示词。
- AC9: 页头、奖励胶囊、底部按钮、滑到底和追问 shall 保持验收修复后的现状。

## Open Questions

目前没有开放问题。

已确认，辉 2026-12-25 11:58 Asia/Shanghai：
- 知识要点、案例、流程的结构、颜色和图标含义不变，字号改成这版 Bridge 01 到 03。知识要点正文 17 / 400 / 行高 31，下划线片段仍是 700，只划片段。案例标题 19 / 700 / 行高 28，案例正文 17 / 400 / 行高 30。流程标题 19 / 700 / 行高 28，步骤名和步骤说明 17 / 行高 29，步骤名仍是 700 并下划线，序号圆里的数字仍是 14 / 700。
- 讲解正文左右边距改为 20，模块宽 350。

## Implementation Notes

## Plan Change Log

- 2026-12-25 Asia/Shanghai · 按产品经理核对：案例图标改为这版 Bridge 02 的打开的书 `svgs/1jkz46w.svg`，流程图标改为 Bridge 03 的带序号列表 `svgs/18irszi.svg`，不再用 `CourseFramePaths.DOC` 和 `STACK`。路径 15 旧课程回退写明讲解正文左右边距为 20。上一版备份 `plan-step-course-content-modules.md.bak-f001c43f`。

- 2026-12-25 Asia/Shanghai · 按辉 11:58 已定的两项改计划：沿用的知识要点、案例、流程改成这版 Bridge 01 到 03 的字号；讲解正文左右边距改为 20，模块宽 350。两项写入约束、对照表、路径 4、路径 5 和验收标准。开放问题已清空。上一版备份 `plan-step-course-content-modules.md.bak-206e5988`。

## Review Triage Log

- 2026-12-25 12:28 Asia/Shanghai · 产品经理PRD 评审，针对内容区代码提交 `f6f5e3f3c91e98b3f5eb23fea2e69bbc0403e570`。不是全栈自己对照。
- 结论：通过。
- 顺序：计划提交 `434454f844ac02bbe77e5bde7e1a043d04c2d982` 早于内容区代码。提示词计划 `8ae037a7896d809995a5f1c5308525b893bdce7e` 和提示词代码 `5fd9856a6664c6b5b190a9096e4438dafb16a1e8` 在内容区代码之前。内容区提交的父提交是提示词代码。路线 `full`。
- 改动：讲解页正文改为调用内容区公共组件，传入该步标题和 blocks。讲解正文左右边距 20。追问按钮和输入框仍在讲解页，左右边距 16。11 种模块按落库顺序渲染。案例用打开的书，流程用带序号列表。blocks 为空走旧课程回退。未知类型保持原来的正文和 items 回退。
- 必改：无。
- 建议：对比模块两列下面到「差别：」的间距，两端都是 14，样式说明写的是 12。不挡这次核对。界面由辉手动测试。本轮不合 main，不部署，不打包，不装真机。

## Design Notes

- 公共组件只负责内容区：步骤标题加按顺序出现的模块。页头、奖励胶囊、底部按钮和追问不放进这个组件。
- 新模块图标优先用本版 Bridge `code/svgs/` 的图形，放进两端已有的 Phosphor Regular 绘制。案例用这版 Bridge 02 的打开的书 `svgs/1jkz46w.svg`（Phosphor Regular book-open）。流程用这版 Bridge 03 的带序号列表 `svgs/18irszi.svg`（Phosphor Regular list-numbers）。不再用现在的 `CourseFramePaths.DOC` 和 `STACK`。当前 DOC 是文档，STACK 是叠层，和这版 Bridge 不是同一个图形。结构、颜色和图标含义不变，图形以这版 Bridge 为准。
- 组合 A 的步骤标题里「失败样本」有下划线，步骤标题没有下划线字段，按普通步骤标题画，不加下划线。
- 组合 A 的定义术语、组合 B 的小结正文有下划线。单独模块帧 05、11 没有这些下划线。按单独模块帧画。
- 客户端不重排 blocks。objective 在标题下、summary 在最后，由生成数据的顺序保证。

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests 'cn.com.qlutch.app.chat.course.CourseLogicTest'` -- expected: 编译通过，课程逻辑单元测试通过
- `cd apps/ios && xcodebuild -project Qlutch.xcodeproj -scheme Qlutch -destination 'generic/platform=iOS Simulator' build` -- expected: 编译通过

**Manual checks (if no CLI):**
- 代码检查：`DefaultS03Prompt` 相对基线无改动；页头、奖励胶囊、底部按钮和追问无改动。
- 界面由辉交付后手动测试。本轮不安排界面自测。
