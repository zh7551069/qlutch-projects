---
title: '分步课程验收修复与生成日志：讲解首屏、滑到底、流程与案例模块、iOS 下划线，以及生成失败日志'
type: bugfix
ticket: ''
created: '2026-12-25'
status: draft
baseline_revision: '66f84bcb52682ff8774f5f89fc0a2ca45bd41773'
route: full
route_source: pinned
risk: medium
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 分步课程验收修复与生成日志（v0.2.0 · 2026-12-25）.md'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/交互流程 · 分步课程新稿（确认 v1.0.0 · 2026-12-25）.md'
  - '_bmad-output/plan-step-course-new-design.md'
---

<!--
本计划只做规划。产品经理核对通过之前不改代码；核对通过后先把计划单独提交，再开始改代码。
本文件未提交，status 保持 draft。review 留空，评审结论由产品经理核对后在单独的评审提交里填写，全栈不自己填。
依据：变更条 v0.2.0，md5 d313e80aecffd4280b578eac62cde65f。
辉 2026-12-25 09:13 Asia/Shanghai 原文：「附件1，章节讲解页把第二屏作为了默认样式，首屏，二屏长是什么样的？你没有搞清楚吗？你找设计师对一下完整的交互细节还有默认输入框就出来了，默认应该是不出来的，奖励进度环位置也不对，附件3章节列表页生成失败了」
辉 2026-12-25 09:20 Asia/Shanghai 原文：「确认，章节页没有出现案例，流程的样式，是给AI的提示词的问题吗，还是根本没有开发」
辉 2026-12-25 10:59 Asia/Shanghai 原文：「增加日志捕捉更完整的异常信息，UI不一致的问题也修复」
基线：origin/main 66f84bcb52682ff8774f5f89fc0a2ca45bd41773。worktree /Users/zenghui/Documents/code/qlutch-worktrees/step-course-acceptance-fix-plan，分支 cursor/step-course-acceptance-fix-plan。
样式源：主工作树 /Users/zenghui/Documents/code/qlutch-projects/figma-files/AI私教分步课程/code/index.html 与 styles.css。该目录不在 git 里，本 worktree 没有这份文件。帧图 frames/05-讲解首屏.png、06-讲解第2步.png、07-讲解滑到底.png 只作对照。PNG 透明处可能显示为黑，颜色以 Bridge 为准。
Bridge 帧位置：05 在 left 1720；06 的容器 class 为「06-2」，在 left 2150；07 在 left 2580。05、06 的页面底色来自 styles.css 的 .fr-6rzxo1，为 rgb(139, 92, 246)。课程主题色仍用这门课保存的颜色，旧课程没有保存时用 #6C5CE7，不把 Bridge 示例色写成固定主题色。
risk 为 medium：改讲解页默认态和滑到底的判定，两端同一套行为，并补服务端失败日志；不改生成逻辑、提示词和失败界面。
模板建议 900–1600 tokens；按要求逐条写用户路径，因此超出该长度。
已合入的计划 _bmad-output/plan-step-course-new-design.md 只读，不改。
修订：产品经理PRD 核对未通过计划 md5 7482359086d9e09acec8ad5acf00fd0c 后，写入两条已定口径：离开底部回到首屏；讲解页奖励胶囊起始在主题色区域并随内容滚动。上一版备份：同目录 plan-step-course-acceptance-fix.md.bak-74823590。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 验收时讲解页把滑到底的样子当成了默认首屏：默认就出现追问按钮或输入框，内容不满一屏也被当成已经滑到底。奖励胶囊落在白色内容区里，经验数在经验徽章前面。步骤胶囊左侧不是路线形图标。process 块和 case 块没有对上帧 06、05/07。iOS 丢掉对象形式的下划线。课程生成失败时，服务日志只有 COURSE_GENERATE_FAILED，分不清模型报错、返回为空、JSON 解析失败和内容校验失败。

**Approach:** 讲解默认首屏按 Bridge 05/06 重排，只有真正滑到讲解底部才进入 07，三个追问按钮和输入框一起出现。有 process 或 case 块时按对应模块样式显示。iOS 下划线同时接受字符串和 {text}。生成失败只补服务端日志，区分四种失败并记下错误、校验项、截断摘录、知识包、节点和耗时，不改生成结果和失败界面。

**Success signal:** 打开讲解页时默认是 05/06 首屏，不满一屏仍是首屏；真正滑到底才看到 07。奖励胶囊在主题色区域，经验徽章在经验数前，步骤图标是路线形。有流程块或案例块时样式对上 06、05/07。iOS 能画出对象下划线。一次生成失败的日志能看出是哪一种失败。

## Boundaries & Constraints

**Always:**
- 只做 Android 和 iOS，两端同一套讲解页行为。服务端只补生成失败日志。不做鸿蒙。
- 样式以 Bridge HTML 和 styles.css 为准，帧 05、06、07 只作对照。
- 讲解默认首屏是 05；第 2 步首屏是 06，与 05 同一套首屏结构。
- 顶部用这门课程的主题色。没有保存主题色的旧课程用 #6C5CE7。默认首屏不用滑到底的浅色页头。
- 中间「步骤 N」左侧是路线形图标，不是三横线，也不是叠层图标。
- 讲解页奖励胶囊的起始位置在主题色区域里、白色内容区上方，并随内容滚动。它不固定在主题色区域。从左到右是钥匙、红心、连续细进度条、经验徽章，然后才是经验数。共用奖励胶囊的经验徽章移到经验数前面，练习页和追问页可以一起改，因为练习帧 09 也是徽章在前。把胶囊挪出白色内容区只限讲解页。进度在起点时只是浅灰轨道，没有紫色圆点。进度条已完成部分保持 #6C5CE7。
- 默认首屏底部是「我明白了」和右侧消息按钮。不出现「讲得简单一点」「提个问题」「更多细节」，也不出现输入框「提个问题…」。步骤 1 左侧没有返回；不是第 1 步时底部左侧有返回。
- 内容不满一屏、不用滑动就能看到底部时，仍按首屏。
- 只有用户真正滑到讲解底部之后，才进入 07：页头保持固定，内容从页头下穿过，页头改成浅色渐变，奖励胶囊不显示，正文下面同时出现三个追问按钮，再下面是输入框「提个问题…」和关闭。「我明白了」和右侧消息按钮这时不出现。
- 07 只在内容可以滚动、并且滚动位置停在底部时成立。进入 07 之后，用户再向上滑、离开底部，回到首屏，三个追问按钮和输入框一起收起。输入框右侧关闭会恢复消息按钮，这是已确认口径，和向上滑开离开底部不是同一件事。
- 流程模块按帧 06：浅紫底卡片，标题前有图标，序号之间有竖线，步骤名有下划线。
- 案例模块按帧 05 和 07：浅蓝底卡片，蓝色图标，蓝色「案例」标题。不要求每一步都生成案例，也不改生成提示词。有案例块时按这条显示。
- iOS 解析知识要点下划线时，同时接受字符串和 {"text":"..."} 对象。
- 生成失败日志区分：模型调用报错、模型返回为空、JSON 解析失败、内容校验失败。记下错误信息或具体不满足的校验项、模型返回的截断摘录、知识包 id、节点 id 和这次生成耗时。不记录登录令牌、密钥和完整用户材料。
- 这次只补日志，不改生成失败后的界面，也不改生成逻辑。生成中页面保持现状。
- 已确认的讲解推进、进度算法、完成时点、重新生成清空范围和主题色保留，不在这次改口径。

**Never:**
- 不改已合入的计划 _bmad-output/plan-step-course-new-design.md。
- 不改「AI 生成分步课程」提示词，不要求每一步都生成案例。
- 不改生成失败后的客户端界面，不改 COURSE_GENERATE_FAILED 的返回。
- 不改生成中页面。
- 不把版本号或接口地址写进仓库。
- 不合 main，不部署，不打包，不装真机。计划核对通过前不提交。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| P-首屏 | 打开讲解默认首屏 | 进入某一步讲解，尚未滑到底 | 主题色顶、路线形步骤图标、奖励胶囊在主题色区域且徽章在经验数前、底部「我明白了」和消息按钮。没有三个追问按钮，没有输入框 | 打开讲解不因本修复新增失败态 |
| P-不满一屏 | 内容不用滑动就能看到底部 | 讲解内容高度不超过可视区域 | 仍是首屏，不出三个追问按钮，不出输入框 | 无 |
| P-滑到底 | 内容超出一屏，用户滑到讲解底部 | 内容可以滚动，并且滚动位置停在底部 | 进入 07：页头固定，内容从页头下穿过，浅色渐变页头，奖励胶囊不显示，三个追问按钮和输入框一起出现，没有「我明白了」 | 提问失败仍显示「暂时没法回答，请稍后再试。」 |
| P-离开底部 | 已进入 07 后向上滑、离开底部 | 滚动位置不再停在底部 | 回到首屏，三个追问按钮和输入框一起收起 | 无 |
| P-流程 | 该步有 process 块 | 落库内容含 process | 浅紫底、标题前图标、序号竖线、步骤名下划线 | 无 |
| P-案例 | 该步有 case 块 | 落库内容含 case | 浅蓝底、蓝色图标、蓝色「案例」 | 无 |
| P-无案例 | 该步没有 case 块 | 例如只有 knowledge_point 和 process | 不显示案例卡片，不因此改生成 | 无 |
| P-下划线 | iOS 读到对象下划线 | underlines 元素是 {"text":"..."} 或字符串 | 两种都画出对应片段下划线 | 空 text 不画 |
| P-日志 | 课程生成失败 | 模型报错、返回为空、JSON 解析失败或校验失败 | 日志能区分这四种，并带 pack、node、耗时；接口仍返回原来的失败 | 日志不写令牌、密钥和完整用户材料 |

</frozen-after-approval>

## 现状（origin/main 66f84bcb）

- Android 讲解页 `LessonScreen` 在 `Screen.StepExplain` 分支：`explainScroll.maxValue == 0`，或距离最大偏移不超过 140dp，就当成滑到底。内容不满一屏时 `maxValue == 0`，默认进入滑到底。
- Android `StepExplainBody` 无条件画出三个追问按钮。输入框只在 `showAskInput = explainAskShown` 时出现。所以不满一屏时默认会出现输入框，三个按钮在首屏也一直在。
- iOS `explainShell` 用 `maxOffset <= 1`，或距离底部不超过 `140 * scale`，当成 `explainAtBottom`。`stepExplain` 同样无条件画出三个追问按钮，输入框只在 `explainAskShown` 时出现。
- 两端奖励胶囊都放在白色内容区里面。Android `CourseStatsCapsule` 先写经验数，再放经验徽章。iOS `statsCapsule` 只写经验数，没有经验徽章。
- Android 步骤胶囊左侧是 `PhosphorIcon.List`，三横线。iOS 左侧是 `CourseFramePaths.stack`，叠层图标。Bridge 05/06/07 的步骤图标是 `svgs/17u6nax.svg`，路线形。
- Android `ProcessBlock` 和 iOS `explainBlockView` 的 process 分支只有加粗标题和紫色序号，没有浅紫底卡片、标题前图标、序号竖线、步骤名下划线。iOS 在没有内容块、走旧结构列表时，已经有竖线和步骤名下划线，但那不是 process 块。
- 两端 case 块底色是 `#F5F7FB`，标题用课程主题色，没有蓝色图标。Bridge 案例底是 rgb(239,246,255)，图标圆和「案例」是 rgb(37,99,235)。
- iOS `CourseRemote.swift` 解析 underlines 时只保留字符串。Android `CourseContentParse.parseBlocks` 已经同时接受字符串和 `{"text":"..."}`。
- `generateStepCourse` 在模型调用出错或 `parseAndValidateStepCourse` 返回 false 时，都变成 `COURSE_GENERATE_FAILED`。`finish` 只记 path 和 result。空返回、JSON 解析失败、校验失败都落在同一个 false 上。`parseAndValidateStepCourse` 把空字符串也当成解析失败。

## 用户路径

每条写：从哪里进入、当时有没有课程或前置条件、会不会发请求、成功后看到什么、失败后看到什么。

### 路径 1 · 聊天页选「分步课程」，点「开始课程」，课程生成成功

- 进入：首页拍照或相册导入后的 AI 聊天页，或注册流程拍照后的同一个聊天页。第三项「分步课程」，主按钮「开始课程」。
- 前置：还没有这门课程，或已有落库课程。入口和建包、上传前置不改。
- 请求：课程页请求创建或读取分步课程。没有落库课程时服务端生成并落库；已有时返回已落库内容。
- 成功：生成中页面保持现状。完成后进入章节页。本路径成功时不进入讲解页。之后从章节页进入讲解，见路径 4。
- 失败：课程生成失败见路径 3。建包或上传失败仍留在聊天落地页，出现「生成失败，请重试」，不改。

### 路径 2 · 知识地图知识点「AI私教」，点「开始学习」，课程生成成功

- 进入：知识包详情的知识地图，点知识点，学习方式选「AI私教」，点「开始学习」。
- 前置：已有知识包。用该知识包和该知识点。
- 请求：请求该知识点的分步课程。已落库时返回已有内容。
- 成功：生成中页面保持现状。完成后是该知识点的章节页。之后进入讲解见路径 4。
- 失败：见路径 3，可关闭回知识包页。

### 路径 3 · 章节列表出现前，课程生成失败

- 进入：路径 1 或路径 2 打开课程页之后，生成没有成功。辉 09:13 说的章节列表页生成失败属于这条。
- 前置：请求已经发出。
- 请求：创建或读取分步课程失败，接口仍返回原来的失败结果。
- 成功：不适用。
- 失败：停在生成中页面，保持现状，顶部胶囊「生成失败，请重试」，保留返回。这次不改这个界面。服务端在失败时写一条能区分原因的日志，见路径 10。

### 路径 4 · 从章节页进入讲解默认首屏

- 进入：章节页点「开始课程」，经现有课程加载页进入仍保留的第一步讲解；或点章节卡、切换步骤弹框进入某一步讲解；或上一步推进进入下一步讲解。
- 前置：大纲已生成，课程内容已在本地。
- 请求：打开或显示该步讲解不发保存请求。点「我明白了」才把该步讲解记为已学习并保存，口径不改。
- 成功：默认是首屏，对应 05；第 2 步首屏对应 06。顶部是这门课的主题色，没有保存时用 #6C5CE7。左上关闭，中间白色步骤胶囊，左侧路线形图标，「步骤 N」，右侧下箭头，右上分享。奖励胶囊的起始位置在主题色区域、白色内容区上方，并随内容滚动，不固定在主题色区域。从左到右是钥匙、红心、连续细进度条、经验徽章、经验数。白色内容区顶边圆角。底部是「我明白了」和右侧消息按钮。步骤 1 左侧没有返回；不是第 1 步时左侧有返回。不出现三个追问按钮，不出现输入框「提个问题…」。
- 失败：本路径打开讲解没有新的请求失败态。

### 路径 5 · 讲解内容不满一屏

- 进入：路径 4 进入的讲解，内容不用滑动就能看到底部。
- 前置：该步讲解已显示。
- 请求：不发请求。
- 成功：仍按首屏。不出三个追问按钮，也不出输入框。现在两端把这种内容当成已经滑到底，要改掉。
- 失败：无。

### 路径 6 · 讲解内容超出一屏，用户真正滑到底

- 进入：路径 4 的讲解，内容超出一屏，用户滑到讲解底部。
- 前置：内容可以滚动，并且已经到达底部。只是接近底部、还没到底，不算。
- 请求：滑到底本身不发请求。
- 成功：进入 07。页头保持固定，内容从页头下穿过，页头改成浅色渐变，奖励胶囊不显示。正文下面同时出现「讲得简单一点」「提个问题」「更多细节」，再下面是输入框「提个问题…」和关闭。「我明白了」和右侧消息按钮这时不出现。三个按钮和输入框一起出现，不是先出按钮、到底才出输入框。
- 离开底部：进入 07 之后，用户再向上滑、离开底部，回到首屏，三个追问按钮和输入框一起收起。07 只在内容可以滚动、并且滚动位置停在底部时成立。
- 「讲得简单一点」「更多细节」仍进入现有课程内追问。自己输入并发送仍按当前步骤请求追问。
- 输入框右侧关闭：收起键盘和输入框，恢复到底部右侧是消息按钮的状态。已确认口径不改。这和向上滑开离开底部不是同一件事。
- 失败：提问请求失败仍显示「暂时没法回答，请稍后再试。」

### 路径 7 · 讲解里出现流程模块或案例模块

- 进入：路径 4、5 或 6 的讲解正文。
- 前置：该步落库内容里有 process 块或 case 块。早上成功生成的「IMIC推理一致性挖掘策略」第 1 步只有 knowledge_point 和 process，没有 case。
- 请求：不发请求。
- 成功：有 process 块时，按帧 06 显示浅紫底卡片、标题前图标、序号之间的竖线、步骤名下划线。有 case 块时，按帧 05 和 07 显示浅蓝底卡片、蓝色图标、蓝色「案例」标题。没有 case 块时不显示案例卡片。这不是客户端漏做案例样式，也不要求每一步都生成案例。
- 失败：无。

### 路径 8 · iOS 知识要点下划线

- 进入：iOS 讲解页显示知识要点块。
- 前置：块里的 underlines 是字符串，或是 {"text":"..."} 对象。
- 请求：不发请求。
- 成功：两种写法都给正文里对应片段加下划线。Android 已经两种都接受，保持。
- 失败：无。空片段不画下划线。

### 路径 9 · 重新生成失败

- 进入：章节页滑到底，点「重新生成」。
- 前置：大纲已生成。
- 请求：请求服务端重新生成这门课程。
- 成功：沿用已确认的重新生成结果，本切片不改成功界面。
- 失败：停在生成中页面，保持现状，顶部胶囊「生成失败，请重试」，保留返回。界面不改。服务端同样写路径 10 的失败日志。

### 路径 10 · 服务端记录生成失败原因

- 进入：路径 3 或路径 9 的服务端生成失败。用户看不到这条日志。
- 前置：生成已经开始。
- 请求：不新增接口。
- 成功：不适用。
- 失败：写一条日志，标明失败发生在哪一步：模型调用报错、模型返回为空、JSON 解析失败，或内容校验失败。模型调用报错时记下错误信息。解析或校验失败时记下具体不满足的校验项，以及模型返回内容的截断摘录。同时记下知识包 id、节点 id 和这次生成耗时。不记录登录令牌、密钥和完整用户材料。对客户端的失败结果不变。

### 路径 11 · 生成中页面

- 进入：课程正在生成，或生成失败停在生成中页面。
- 前置：沿用已确认现状。
- 请求：沿用现有生成请求。
- 成功或失败：生成中页面保持现状，不在这次改。

## Code Map

Android：
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt` `LessonScreen` 约 527–643 行 -- 讲解页滚动判定。`explainScroll.maxValue == 0` 把不满一屏当成滑到底；`explainBottomSlack` 为 140dp，会在尚未到底时进入滑到底。奖励胶囊 `CourseStatsCapsule` 在白色内容 Column 内，约 574 行。滑到底时页头渐变和 `scrolledUnder` 也由这个判定驱动。
- 同文件 `StepExplainBody` 约 844–920 行 -- 三个追问按钮无条件显示；输入框受 `showAskInput` 控制。
- 同文件 `CourseTopBar` 约 758–779 行 -- 步骤胶囊左侧 `PhosphorIcon.List`。
- 同文件 `CourseStatsCapsule` 约 800–841 行 -- 经验数在徽章前。该组件也被练习页和追问页使用。共用奖励胶囊的经验徽章移到经验数前面，顺序改在这个共用组件里，练习页和追问页可以一起改，因为练习帧 09 也是徽章在「+ 0」前面。把胶囊挪出白色内容区只限讲解页，不把练习页或追问页的胶囊挪出白色内容区。讲解页胶囊起始位置在主题色区域、白色内容区上方，并随内容滚动，不固定在主题色区域。
- 同文件 `CaseBlock` 约 958–978 行、`ProcessBlock` 约 980–1008 行 -- 案例和流程块现状。
- 同文件 `CourseBottomBar` 约 1342–1396 行 -- 首屏底部「我明白了」和右侧消息按钮。滑到底时现在整条底栏被拿掉。
- `apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseContentParse.kt` `parseBlocks` 约 85–90 行 -- 已同时接受字符串和对象下划线，不改解析。

iOS：
- `apps/ios/Qlutch/Chat/Course/CourseView.swift` `explainShell` 约 628–681 行 -- `maxOffset <= 1` 把不满一屏当成滑到底；`140 * scale` 提前量会在尚未到底时进入。奖励胶囊在白色内容里，约 638 行。
- 同文件 `topBar` 约 718–734 行 -- 步骤胶囊左侧 `CourseFramePaths.stack`。
- 同文件 `statsCapsule` 约 761–785 行 -- 没有经验徽章。经验徽章资源在 `apps/ios/Qlutch/PracticeRun/icons/xp-badge.png`。
- 同文件 `stepExplain` 约 790–860 行 -- 三个追问按钮无条件显示；输入框受 `explainAskShown` 控制。
- 同文件 `explainBlockView` 约 863–926 行 -- case 与 process 块现状。
- 同文件 `knowledgePointText` 约 929–938 行 -- 按下划线片段给正文加下划线，依赖解析结果。
- `apps/ios/Qlutch/Chat/Course/CourseRemote.swift` 约 503 行 -- underlines 只保留字符串。

服务端：
- `services/api/internal/knowledge/step_course.go` `generateStepCourse` 约 329–361 行 -- 模型错误和解析校验失败都返回 `COURSE_GENERATE_FAILED`，没有区分日志。
- 同文件 `parseAndValidateStepCourse` 约 540–573 行、`validateStepCourseSelfCheck` 约 575–623 行 -- 现在只返回是否成功。空返回、JSON 解析失败、校验失败需要在不改变成功失败结果的前提下分开。
- `services/api/internal/knowledge/step_course.go` `EnsureStepCourse` 约 165 行、`services/api/internal/knowledge/step_course_lifecycle.go` `RegenerateStepCourse` 约 56 行 -- 两个生成入口都走 `generateStepCourse`。
- `services/api/internal/knowledge/http.go` `finish` 约 292–303 行 -- 只记 path 和 result，失败时 result 是 `COURSE_GENERATE_FAILED`。
- `services/airuntime/scene.go` `RunS03Course` 约 555–581 行 -- 模型调用失败返回 error；成功时返回文本，文本可能为空。
- `services/api/internal/knowledge/practice_point_class.go` `clipPracticeLogText` 约 136–149 行 -- 已有截断摘录，可复用，不把完整模型返回写入日志。

不改：生成中页面、提示词、生成成功失败的判定结果、客户端失败文案、鸿蒙、已合入的旧计划。

## Tasks & Acceptance

**Execution:**
- [ ] `CourseUi.kt` 讲解页 -- 默认首屏按 05/06：主题色顶，奖励胶囊起始位置移到主题色区域、白色内容区上方，并随内容滚动，不固定；不满一屏不算滑到底；只有内容可以滚动且滚动位置停在底部才进入 07。进入 07 后离开底部回到首屏，三个追问按钮和输入框一起收起。三个追问按钮和输入框只在 07 一起出现。首屏保留「我明白了」和消息按钮。进入 07 时页头固定，内容从页头下穿过，奖励胶囊不显示 -- 路径 4、5、6
- [ ] `CourseUi.kt` `CourseTopBar` -- 步骤胶囊左侧改为 Bridge 路线形图标 -- 路径 4
- [ ] `CourseUi.kt` `CourseStatsCapsule` -- 经验徽章放到经验数前面 -- 路径 4
- [ ] `CourseUi.kt` `ProcessBlock`、`CaseBlock` -- 流程按 06，案例按 05/07。没有对应块时不补一块 -- 路径 7
- [ ] `CourseView.swift` 讲解页 -- 与 Android 同一套首屏、不满一屏、真正滑到底，以及离开底部回到首屏；奖励胶囊起始在主题色区域并随内容滚动 -- 路径 4、5、6
- [ ] `CourseView.swift` `topBar`、`statsCapsule` -- 路线形步骤图标；补上经验徽章并放在经验数前面 -- 路径 4
- [ ] `CourseView.swift` `explainBlockView` -- 流程按 06，案例按 05/07 -- 路径 7
- [ ] `CourseRemote.swift` 下划线解析 -- 同时接受字符串和 {"text":"..."} -- 路径 8
- [ ] `step_course.go` 生成失败日志 -- 区分模型调用报错、返回为空、JSON 解析失败、内容校验失败，记下错误或校验项、截断摘录、pack、node、耗时。不改返回给客户端的失败结果，不改生成逻辑 -- 路径 3、9、10
- [ ] 单元测试 -- 覆盖日志四种失败的区分，以及 iOS 下划线两种写法的解析。不做界面自测

**Acceptance Criteria:**
- AC1: WHEN 用户进入讲解页且尚未真正滑到底，the system shall 显示 05/06 首屏：主题色顶、路线形步骤图标、奖励胶囊在主题色区域且经验徽章在经验数前、底部「我明白了」和消息按钮，并且不出现三个追问按钮和输入框。
- AC2: WHEN 讲解内容不满一屏，the system shall 仍按首屏显示，不出三个追问按钮，也不出输入框。
- AC3: WHEN 用户真正滑到讲解底部，the system shall 进入 07：页头固定，内容从页头下穿过，浅色渐变页头，奖励胶囊不显示，三个追问按钮和输入框「提个问题…」一起出现，并且不出现「我明白了」。
- AC3b: WHEN 已进入 07 后用户向上滑、离开底部，the system shall 回到首屏，三个追问按钮和输入框一起收起。07 只在内容可以滚动、并且滚动位置停在底部时成立。
- AC3c: WHEN 讲解页显示奖励胶囊，the system shall 让它的起始位置在主题色区域、白色内容区上方，并随内容滚动，不固定在主题色区域。
- AC4: WHEN 讲解内容含 process 块，the system shall 按帧 06 显示浅紫底、标题前图标、序号竖线和步骤名下划线。
- AC5: WHEN 讲解内容含 case 块，the system shall 按帧 05 和 07 显示浅蓝底、蓝色图标和蓝色「案例」。没有 case 块时不显示案例卡片。
- AC6: WHEN iOS 读到字符串或 {"text":"..."} 下划线，the system shall 都画出对应片段下划线。
- AC7: WHEN 课程生成失败，the system shall 在日志中区分模型调用报错、模型返回为空、JSON 解析失败和内容校验失败，并记下错误或校验项、截断摘录、知识包 id、节点 id 和耗时，且不记录令牌、密钥和完整用户材料。
- AC8: WHEN 课程生成失败，the system shall 保持原来的失败界面和失败返回。
- AC9: 生成中页面 shall 保持现状。

## Open Questions

目前没有开放问题。

## Implementation Notes

## Plan Change Log

- 2026-12-25 Asia/Shanghai · 产品经理PRD 核对未通过计划 md5 7482359086d9e09acec8ad5acf00fd0c。写入两条已定口径：进入 07 后离开底部回到首屏，三个追问按钮和输入框一起收起；讲解页奖励胶囊起始在主题色区域、白色内容区上方，并随内容滚动，不固定。共用胶囊的经验徽章移到经验数前，练习页和追问页可以一起改；把胶囊挪出白色内容区只限讲解页。两条开放问题已移除。上一版备份 `plan-step-course-acceptance-fix.md.bak-74823590`。

## Review Triage Log

## Design Notes

- 滑到底的判定改为：内容可以滚动，并且滚动位置到达底部。内容不能滚动时保持首屏。不再用「距离底部 140」提前进入 07。离开底部后回到首屏，三个追问按钮和输入框一起收起。
- 讲解页奖励胶囊起始位置在主题色区域、白色内容区上方，并随内容一起滚动，不固定在主题色区域。进入 07 时页头固定，内容从页头下穿过，奖励胶囊不显示。
- 三个追问按钮现在和输入框不是同一个显示条件。改为同一个条件：只有 07 才一起出现。
- 日志阶段用稳定的原因名区分四种失败。校验失败写出未满足的那一项，例如步骤序号不连续、缺少讲解开头、选项不是四个。摘录复用已有截断。
- 空返回单独记为返回为空，不再并进 JSON 解析失败。

## Verification

**Commands:**
- `cd services/api && go test ./internal/knowledge/...` -- expected: 生成失败日志能区分四种原因，客户端失败码不变
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests 'cn.com.qlutch.app.chat.course.CourseLogicTest'` -- expected: 编译通过，课程逻辑单元测试通过
- `cd apps/ios && xcodebuild -project Qlutch.xcodeproj -scheme Qlutch -destination 'generic/platform=iOS Simulator' build` -- expected: 编译通过

**Manual checks (if no CLI):**
- 代码检查：生成中页面相对基线无改动；生成提示词无改动；失败返回码无改动。
- 界面由辉交付后手动测试。本轮不安排界面自测。
