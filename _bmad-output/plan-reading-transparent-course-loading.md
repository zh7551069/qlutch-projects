---
title: '看书动画改透明底，课程加载页改用看书动画'
type: feature
ticket: ''
created: '2026-12-27'
status: draft
baseline_revision: '9519d7e3896d90818aa53d315a639d397178038a'
route: full
route_source: pinned
risk: medium
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context: []
---

<!--
本计划只做规划。产品经理核对通过之前不改代码，也不提交本文件。核对通过后先把计划单独提交，再开始改代码。计划和第一笔代码不能在同一次提交。
status 保持 draft。## Review 留空，评审结论由产品经理核对后填写，全栈不自己填。
依据：辉 2026-12-27 01:44 Asia/Shanghai「改成透明背景的，然后把课程加载页的小松鼠奔跑图也换成小松鼠放大镜看书的动画」。01:46 在被告知锁定说明背景是 #F2F5F7、设计确认前不规划之后回复「确认」。这次确认只覆盖这两处：看书动画改透明底，以及课程加载页的奔跑静图换成这段看书动画。辉 2026-12-27 01:55 Asia/Shanghai 补充：「需要让小松鼠接近现在的大小」。课程加载页的看书动画按现在奔跑静图的可见高度来放大，只裁课程加载页上的显示，不裁共享动画文件。
锁定说明：/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/任务过程/看书-2s-晶石柔光晕-t829-20261219/锁定说明 · 看书 2s 晶石光斑改柔光晕 t829（2026-12-19）.md。锁住背景 #F2F5F7。辉这次确认把动画背景改为透明，页面底色不改。
基线：origin/main 9519d7e3896d90818aa53d315a639d397178038a。
worktree /Users/zenghui/Documents/code/qlutch-worktrees/reading-transparent-course-loading-plan，detached，未建分支，未提交。
路线：BMAD 完整路线。改的是已有画面素材和课程加载页展示，不走一次性路线。
模板建议 900–1600 tokens；按要求逐条写用户路径，因此超出该长度。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 小松鼠用放大镜看书的动画 reading_2s.gif 自带不透明浅灰底，解码后角落约为 #F0F3F5，和页面 #F2F5F7 接近但不相同，看起来像多了一层浅灰。等待页底下还垫着不透明静图 reading_still，角落是 #F2F5F7。课程加载页中间仍是静态奔跑松鼠 squirrel-body-transparent.png，不是这段看书动画。

**Approach:** 从当前已上线的 2026-12-19 晶石柔光晕版做出带透明通道的动画，保留柔光晕，不换回 2026-11-23 的旧透明序列。Android 和 iOS 等待页去掉或换成透明静图，避免透明动画下面仍露出灰底。鸿蒙不在这次范围内，等待页和资源保持现状。Android 和 iOS 课程加载页把奔跑静图换成这段透明看书动画。只在课程加载页的显示上裁掉透明外边，并放大到可见高度接近现在奔跑静图。仍放在原来的 140 位置，不改「加载中」、转圈和加载条。等待页和答题加载盖层保持现在的动画画幅。

**Success signal:** 看书动画周围不再有浅灰方块，透出该页原来的底色，晶石柔光晕还在。课程加载页中间播放这段看书动画，不再显示奔跑静图，可见大小接近现在的奔跑静图。

## Boundaries & Constraints

**Always:**
- 画面内容仍是当前柔光晕版：小松鼠、书、放大镜、翻页和晶石柔光晕。源是 origin/main 上的 reading_2s.gif，md5 681cab961700fa5138eb5485a97baba3，与锁定目录「看书2s-晶石柔光晕-t829.gif」一致。画幅保持 540×960，循环，帧间隔保持现在的 40ms。
- 透明只去掉背景。柔光晕是叠在背景上的半透明淡紫，必须留成半透明像素，不能被抠成硬边，也不能被旧透明轮廓裁掉。
- 等待页的静图垫底必须一起处理。只改 GIF、静图仍不透明时，灰层还在。
- 课程加载页保持现有布局：上方「加载中」，中间原松鼠位置，下方圆形转圈，再下方加载条。顶部主题色、左上关闭、白色圆角内容区不改。
- 课程加载页的看书动画可见高度接近现在奔跑静图的可见高度。裁切和放大只作用在课程加载页的显示，不改共享动画文件的 540×960 画幅，等待页和答题加载盖层的画幅不变。
- 不新增请求，不改导入、开局和课程开始的成功或失败逻辑。

**Never:**
- 不用 /workspace/qlutch-squirrel-reading-crystal-20261123/_work/frames-rgba-nearest 或 frames-rgba-char 直接替换。那是柔光晕改版之前的透明序列。
- 不恢复奔跑动画。practice/run 的 50 帧和 run-loop-2s-alpha.webm 没有界面调用。loadRunFrames 与 PracticeFrames 只留在代码里。
- 不改页面底色。等待页和答题加载页仍是 #F2F5F7。课程加载页内容区仍是接近白色的 ContentBg #FFFFFFFE。
- 不改连胜提醒页的跳跃松鼠，不改欢迎页动画。
- 不把 GIF 的 1 位透明当作完成。1 位透明留不住柔光晕的半透明外缘。
- 不改鸿蒙。辉 2026-11-29 确认后续需求只实现 Android 与 iOS，已合入 main 的鸿蒙代码先不动。不改 apps/harmony 下的 reading_2s.gif、reading_still.png 和 FlowHost.ets。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| P-WAIT | Android 与 iOS 等待页正在挖掘 | 导入任务进行中，等待页未失败 | 看书动画循环，背景透明，透出页面 #F2F5F7，底下没有灰静图 | 动画解码失败时不露出旧的灰色静图 |
| P-WAIT-FAIL | 等待页失败 | 任务失败，失败页替换动画区 | 不显示看书动画，沿用「挖掘没有完成」和现有重试 | 不改失败文案 |
| P-PRACTICE | 开始记忆加载 | 知识包页开始练习，开局请求未返回 | 加载盖层播放透明看书动画，下方「加载中」 | 开局失败则盖层消失，留在知识包页并提示原文案 |
| P-COURSE | 课程加载页 | 大纲页点「开始课程」后的约 700ms | 原奔跑静图位置播放透明看书动画 | 进入加载页前的保存失败不进入该页，沿用「保存失败，请稍后再试」 |
| P-STILL | Android 与 iOS 静图垫底 | 等待页动画尚未画出或正在播放 | 垫底若保留，必须是透明首帧 | 不透明静图视为未完成 |

</frozen-after-approval>

## 现状（origin/main 9519d7e3）

- 三端 reading_2s.gif 是同一文件，sha256 6b106ba997496e528ea8b4e6175ba32f7d10952e2ba26567e5e13f383e0cf91f，540×960，48 帧，GIF89a，无透明索引，每帧角落 #F0F3F5，全部不透明。路径：apps/android/app/src/main/res/raw/reading_2s.gif、apps/ios/Qlutch/Resources/reading_2s.gif、apps/harmony/entry/src/main/resources/rawfile/reading_2s.gif。
- 静图三端也是同一文件，sha256 a83b6d3ee943b7dd1f9a9659c2703f5d38641cb7b0c2df86003638814159e3c1，1080×1920 RGB，无透明通道，角落 #F2F5F7。路径：apps/android/app/src/main/res/drawable-nodpi/flow_reading_still.png、apps/ios/Qlutch/Resources/reading_still.png、apps/harmony/entry/src/main/resources/rawfile/reading_still.png。
- 等待页「正在挖掘知识点」：Android FlowActivity WaitScreen 先画 flow_reading_still，再叠 ReadingGif。iOS FlowView 的 ReadingStage 同样先画 reading_still。鸿蒙 FlowHost waitPage 同样叠 reading_still 和 reading_2s.gif。失败时这三处都不画动画，改显示「挖掘没有完成」。鸿蒙这套现状本次不改。
- 答题前加载：Android PracticeLoadingCover 和 LoadingPage、iOS PracticeLoadingCover 和 loadingPage 播放 reading_2s.gif，没有静图垫底。知识包页在 starting 且尚未进入 practice 时盖上 PracticeLoadingCover。PracticeFlow 打开时初始阶段已是答题，内部 LoadingPage 现在没有入口把它设回加载。资源仍被这段代码引用，换素材时要一起改引用，避免留下旧灰底 GIF。
- 课程加载页：Android CourseUi CourseLoadingScreen 读取 course/squirrel-body-transparent.png，尺寸 140×scale。iOS CourseView loadingScreen 用 CourseAssetImage squirrel-body-transparent，140×scale。这是透明底的静态奔跑姿势，不是奔跑动画。鸿蒙没有课程页，也没有这张奔跑图。
- 范围：辉 2026-11-29 确认后续需求只实现 Android 与 iOS，已合入 main 的鸿蒙代码先不动。上面列出的鸿蒙文件只说明现状，本次不改 apps/harmony 下的 reading_2s.gif、reading_still.png 和 FlowHost.ets。
- 柔光晕目录 /workspace/qlutch-reading-glow-t829 里，work/out、clean、deliver 都是不透明底。没有现成的柔光晕透明序列。旧透明序列只在 2026-11-23 目录。对照旧透明轮廓，柔光晕第 40 帧约有一万多个可见像素落在旧轮廓之外，直接套旧 alpha 会切掉柔光晕。


## 课程加载页大小测量（origin/main 9519d7e3）

- 当前奔跑静图 `squirrel-body-transparent.png`：Android 与 iOS 是同一文件，sha256 6bf8aee206d459e2d437364d9f8d870da0771873d50579c5a91eae2b2229ec3a。画布 132×187，RGBA。alpha 只有 0 和 255。可见范围 x 4..128、y 19..181，可见宽 125、高 163。
- Android `CourseLoadingScreen` 把这张图放进 `designDp(140, scale)` 的正方形，`ContentScale.Fit`。iOS `loadingScreen` 用 `CourseAssetImage`，`scaledToFit`，框是 140 * scale 见方。Fit 比例取 140/187，因为高度先碰到框。scale=1 时，整张图显示为 98.824×140，可见松鼠显示为宽 93.583、高 122.032。
- 看书动画 `reading_2s.gif` 为 540×960，48 帧。背景角落 #F0F3F5，即 RGB(240,243,245)。48 帧里凡是与背景不同的像素，并集为 x 37..528、y 266..751，宽 492、高 486。这个并集包含书、放大镜、晶石和最淡的柔光晕。再往外没有与背景不同的像素。
- 整幅 540×960 按 Fit 放进 140 方框时，可见内容只有宽 71.750、高 70.875，明显小于现在的可见高度 122.032。
- 采用：共享动画仍是 540×960。只在课程加载页显示时裁切。裁切比并集各向外扩 4 像素，避免缩放时切到柔光晕：x 33..532、y 262..755，裁切尺寸 500×494。扩出的边仍在画幅内。
- 缩放按并集内容的高度对齐现在的可见高度：486 像素对应 122.032，比例 122.032/486 = 0.251095。scale=1 时，并集内容显示为宽 123.539、高 122.032。含 4 像素边的裁切框显示为宽 125.547、高 124.041。这个框小于原来的 140 方框，放在该方框正中。140 方框的位置、上方 28、下方 28、「加载中」、转圈、加载条、关闭和白色内容区都不改。
- 看书画面接近正方形，奔跑静图更高更窄。对齐高度后，看书内容宽 123.539，比奔跑静图可见宽 93.583 更宽，高度相同。不对齐宽度，因为对齐宽度会把高度降到约 92.442，松鼠会再次偏小。
- 以上显示尺寸都是 scale=1 的设计尺寸，实际再乘页面 scale。

## 透明怎么做

1. 从当前 reading_2s.gif 解出 48 帧。这就是柔光晕版。不要从旧透明序列出片。
2. 以该 GIF 的背景色约 #F0F3F5 做去底，按像素离背景的远近生成 8 位 alpha，并把半透明边缘的颜色还原成未叠背景的颜色。背景像素 alpha 为 0。
3. 旧透明序列的 alpha 只用来保护角色、书和晶石内部那些接近背景色的像素，避免被当成背景抠穿。保护范围不能用来裁掉轮廓外的柔光晕。轮廓外、相对背景有颜色差的柔光晕，按第 2 步保留半透明。
4. 书和松鼠的投影比背景暗，保留为半透明暗部，不要挖空。
5. 输出带 8 位透明的动画。GIF 只有 1 位透明，不用 GIF 作为完成格式。优先动画 WebP：Android minSdk 28 的 ImageDecoder 能播动画图；iOS 部署目标 18，现有代码用 CGImageSource 逐帧取图。扩展名必须和真实格式一致，并改 Android 和 iOS 的引用。不改鸿蒙等待页和鸿蒙资源。
6. 静图：只处理 Android 和 iOS 等待页。reading_still / flow_reading_still 换成同一透明动画的透明首帧 PNG，或者去掉垫底。鸿蒙 reading_still.png 不改。不能继续用现在的不透明静图。去掉垫底也可以，只要动画出来前和播放中都不出现灰底。
7. 抽帧核对：四角 alpha 为 0；角色内部没有被抠穿；柔光晕外缘仍是渐隐，不是硬边；叠回 #F2F5F7 后与现在的柔光晕画面一致，叠到白底上不再出现浅灰方块。

## 用户路径

### 路径 1 · 注册流程上传文件后进入等待页

- 进入：注册流程的更多资料页上传文件，提交成功后进入「正在挖掘知识点」。
- 前置：尚未完成首次建包。这次等待针对正在生成的知识包，不是已经在首页打开的包。
- 请求：提交时已有上传和创建导入任务的请求。等待页继续轮询任务。这次改动画不新增请求。
- 成功：标题「正在挖掘知识点」。中间看书动画循环，背景透明，看到的是页面底色 #F2F5F7，没有浅灰方块。柔光晕仍在。下方脚注和进度条不改。任务完成后进入首页。
- 失败：任务失败时动画区域换成「挖掘没有完成」。可重试时有「再试一次」。不显示看书动画，也不改失败文案。

### 路径 2 · 注册流程粘贴笔记后进入等待页

- 进入：注册流程粘贴笔记，点继续，提交成功后进入同一等待页。
- 前置：与路径 1 相同，尚未进入首页。
- 请求：提交笔记并创建导入任务，等待页轮询。不因换动画新增请求。
- 成功：与路径 1 相同，看书动画透明底，没有浅灰层。
- 失败：与路径 1 相同，失败页不显示这段动画。

### 路径 3 · 注册流程选择照片

- 进入：注册流程资料页选择照片。
- 前置：照片走 AI 聊天，不进入等待页。
- 请求：不因为这次改动改变照片去向。
- 成功：进入 AI 聊天页，不出现看书动画。
- 失败：照片没有进入聊天时，也不出现这页等待动画。

### 路径 4 · Android 首页导入文件或笔记后的挖掘等待

- 进入：Android 首页导入弹层提交文件、笔记，或照片入口里选了非图片文件，随后打开挖掘等待。
- 前置：已在首页。可以是新建包，也可以是往已有知识包追加材料。
- 请求：导入成功后打开 WaitScreen，并轮询任务。不新增请求。
- 成功：同一套「正在挖掘知识点」等待页。看书动画透明底，底下静图不再铺灰。完成后关闭等待，回到首页并刷新。
- 失败：显示「挖掘没有完成」。动画不出现。返回则关掉等待页。

### 路径 5 · iOS 首页导入文件或笔记

- 进入：iOS 首页导入弹层提交文件或笔记。
- 前置：已在首页。
- 请求：上传并创建导入任务。当前首页导入完成后不打开 ReadingStage。
- 成功：不出现「正在挖掘知识点」看书动画。这次不新增这个等待页。
- 失败：沿用导入失败提示，不出现看书动画。

### 路径 6 · 鸿蒙注册流程进入等待页

- 进入：鸿蒙注册流程提交文件或笔记成功后进入等待页。
- 前置：尚未进入首页。
- 请求：等待页轮询任务。这次不改鸿蒙，不新增请求。
- 成功：鸿蒙注册等待页保持现状，仍是现在的浅灰底，这次不改。
- 失败：失败页不显示看书动画，沿用现有失败和重试。这次也不改。

### 路径 7 · 知识包页节点模式选「开始记忆」

- 进入：打开已有知识包，点节点，在模式里选开始记忆并开始。
- 前置：已有知识包。要有当前知识点。若题卡仍在生成，不进入加载。
- 请求：beginPractice 发送开局请求。加载盖层本身不另发请求。
- 成功：知识包页上盖住 PracticeLoadingCover。中间透明看书动画，下方「加载中」。背景 #F2F5F7，动画周围没有浅灰方块。这里没有静图垫底。开局成功后进入答题。
- 失败：没有当前知识点时提示「当前没有要攻克的知识点」，不出现加载动画。题卡生成中提示「题卡正在生成，请稍后重试」，不出现加载动画。开局失败则盖层消失，留在知识包页，提示失败原文或「服务暂时不可用」。

### 路径 8 · 知识点选择里的「开始学习」

- 进入：继续学习打开知识点选择，点「开始学习」。
- 前置：已有知识包，并且选中的节点存在。
- 请求：同样走 beginPractice 开局请求。
- 成功：同一加载盖层，透明看书动画加「加载中」。
- 失败：与路径 7 相同。节点不存在时走现有未开放提示，不出现加载动画。

### 路径 9 · 首页接着学自动开始练习

- 进入：首页接着学的练习项，打开知识包后 autoStartPractice 在页面就绪时自动 beginPractice。
- 前置：已有该知识包。
- 请求：自动开始时发送开局请求。
- 成功：同一加载盖层，透明看书动画。
- 失败：与路径 7 相同。页面未就绪时还不开始，不提前显示加载动画。

### 路径 10 · 加载中离开

- 进入：路径 7、8、9 的加载盖层，点左上离开。
- 前置：开局请求可能还没返回。
- 请求：离开不新发请求。已发出的开局请求返回后不再打开答题。
- 成功：盖层关闭，回到知识包页。
- 失败：没有单独的失败画面。

### 路径 11 · 答题流程内部的加载页

- 进入：没有当前用户入口。PracticeFlow 以已打开的会话进入答题。
- 前置：会话已经开好。
- 请求：无。
- 成功：用户看不到内部 LoadingPage。若以后又走到它，它和盖层共用看书动画，也必须是透明底。
- 失败：答题失败页不播放看书动画。

### 路径 12 · 聊天页选择课程后，大纲页点「开始课程」

- 进入：AI 聊天里进入分步课程，大纲完成后点「开始课程」。
- 前置：课程内容已生成，大纲可以开始。编辑大纲时若保存删除步骤失败，不进入加载页。
- 请求：点「开始课程」时，只有保存大纲删除才会发请求。进入课程加载页后的约 700ms 不再发请求，然后进入第 1 步讲解。
- 成功：课程加载页上方仍是「加载中」，中间原来的奔跑静图换成透明看书动画，下面仍是圆形转圈和加载条。内容区是白色，透明处看到白色，不再是奔跑松鼠，也不带浅灰方块。只在这一页的显示上裁到 x 33..532、y 262..755，并放大。scale=1 时，可见内容高 122.032，与现在奔跑静图的可见高度相同，宽 123.539。裁切框放在原来的 140×scale 框正中。共享动画文件不裁。约 700ms 后进入讲解。
- 失败：保存删除失败时留在大纲页，提示「保存失败，请稍后再试」，不出现课程加载页。课程生成失败停在大纲生成，提示生成失败，也不出现这页。

### 路径 13 · 知识包节点模式选 AI 私教，再点「开始课程」

- 进入：知识包页节点模式选择 AI 私教，打开课程大纲，再点「开始课程」。
- 前置：已有知识包和该节点。
- 请求：打开课程时沿用现有课程加载请求。点「开始课程」后的加载页本身约 700ms，不新增请求。
- 成功：与路径 12 相同，中间是透明看书动画，可见高度接近现在的奔跑静图。
- 失败：与路径 12 相同。

### 路径 14 · 首页接着学打开已有课程，再点「开始课程」

- 进入：首页接着学的课程项打开课程流程。先到大纲生成或大纲完成，点「开始课程」才进入课程加载页。
- 前置：已有知识包和课程。
- 请求：打开时沿用现有课程请求。加载页 700ms 不新增请求。
- 成功：若恢复进度直接进入讲解或答题，不经过课程加载页，也就看不到这次替换。只有进入课程加载页时，中间才是透明看书动画，可见高度接近现在的奔跑静图。
- 失败：课程打不开时沿用现有失败提示，不出现课程加载页。

### 路径 15 · 课程加载页点关闭

- 进入：课程加载页左上关闭。
- 前置：正在这约 700ms 的加载页。
- 请求：关闭不发请求。
- 成功：离开课程页，回到进入前的页面。
- 失败：无单独失败画面。

### 路径 16 · 鸿蒙课程加载页

- 进入：鸿蒙没有课程加载页，也没有 squirrel-body-transparent。
- 前置：无。
- 请求：无。
- 成功：鸿蒙没有课程加载页，不改鸿蒙课程界面。鸿蒙等待页也不改，仍是现在的浅灰底。
- 失败：无。

## Code Map

- apps/android/app/src/main/res/raw/reading_2s.gif -- 当前柔光晕 GIF。换成透明动画，或改为新文件并更新引用。
- apps/ios/Qlutch/Resources/reading_2s.gif -- 同上。
- apps/harmony/entry/src/main/resources/rawfile/reading_2s.gif -- 不改。鸿蒙只在等待页使用，保持现在的 md5 681cab961700fa5138eb5485a97baba3。
- apps/android/app/src/main/res/drawable-nodpi/flow_reading_still.png -- 等待页不透明垫底。换成透明首帧或删除引用。
- apps/ios/Qlutch/Resources/reading_still.png -- 同上。
- apps/harmony/entry/src/main/resources/rawfile/reading_still.png -- 不改。鸿蒙等待页静图保持现状。
- apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt -- WaitScreen 约 2138 行静图，ReadingGif 约 2160 行。
- apps/ios/Qlutch/Flow/ReadingStage.swift -- 静图和 GIF 叠放，约 18–25 行。
- apps/harmony/entry/src/main/ets/flow/FlowHost.ets -- 不改。waitPage 约 773–777 行保持现状。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt -- PracticeLoadingCover、LoadingPage、ReadingLoadingGif。
- apps/ios/Qlutch/Home/PracticeFlow.swift -- loadingPage、PracticeLoadingCover、ReadingLoadingGifView。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt -- starting 时显示 PracticeLoadingCover；beginPractice 的前置和失败。
- apps/ios/Qlutch/Home/PackPage.swift -- 同上。
- apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt -- CourseLoadingScreen 约 842 行，squirrelBmp 约 555 行。内容区 ContentBg。
- apps/ios/Qlutch/Chat/Course/CourseView.swift -- loadingScreen 约 835 行。
- apps/android/app/src/main/assets/course/squirrel-body-transparent.png 与 apps/ios/Qlutch/PracticeRun/squirrel-body-transparent.png -- 课程加载页当前静图。加载页不再引用即可，文件可留。
- apps/android/app/src/test/java/cn/com/qlutch/app/flow/FlowLogicTest.kt -- waitCopyAndGifBytes 锁定 GIF 大小 2848407 和 md5 681cab961700fa5138eb5485a97baba3，并要求三端一致。换素材后改这条断言：只要求 Android 与 iOS 的新动画一致且有透明像素，并断言鸿蒙文件仍是现在的 md5 681cab961700fa5138eb5485a97baba3。
- 不改 loadRunFrames、PracticeFrames，不改奔跑资源。

## Tasks & Acceptance

**Execution:**
- [ ] 从当前 reading_2s.gif 生成带 8 位透明的柔光晕动画，按上文「透明怎么做」处理，不使用旧透明序列成片。
- [ ] Android 和 iOS 替换看书动画资源，并更新播放引用。不改 apps/harmony 下的 reading_2s.gif。
- [ ] Android 和 iOS 等待页处理静图垫底，使透明动画下面不再出现灰底。不改鸿蒙 reading_still.png 和 FlowHost.ets。
- [ ] apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt -- 课程加载页原 140 框改为播放透明看书动画。只在这一页裁切并放大，使可见高度接近现在奔跑静图的 122.032×scale。保留「加载中」、转圈、加载条和关闭。不改共享动画文件画幅。
- [ ] apps/ios/Qlutch/Chat/Course/CourseView.swift -- 同样替换 loadingScreen 中间的奔跑静图，并使用与 Android 相同的课程页裁切和显示尺寸。
- [ ] apps/android/app/src/test/java/cn/com/qlutch/app/flow/FlowLogicTest.kt -- 更新 waitCopyAndGifBytes：只要求 Android 与 iOS 的新动画一致且有透明像素，并断言鸿蒙文件仍是现在的 md5 681cab961700fa5138eb5485a97baba3。

**Acceptance Criteria:**
- WHEN Android 与 iOS 等待页正在显示「正在挖掘知识点」, the system shall 播放透明底的看书动画，动画周围透出页面底色，不出现浅灰方块。
- WHEN 等待页失败, the system shall 不显示看书动画，并保持现有失败文案。
- WHEN 知识包页开始记忆并等待开局, the system shall 在加载盖层播放透明底看书动画，下方仍是「加载中」。
- WHEN 开局失败, the system shall 收起加载盖层，并保持现有失败提示。
- WHEN 课程加载页出现, the system shall 在原奔跑松鼠位置播放透明底看书动画，可见高度接近现在奔跑静图的可见高度，并保持「加载中」、转圈和加载条的现有位置。
- WHEN 课程加载页关闭, the system shall 离开课程页，不改变关闭行为。
- WHEN 查看鸿蒙, the system shall 保持鸿蒙资源与等待页代码不变，等待页仍是现在的浅灰底。

## Design Notes

- 辉 2026-12-27 01:55 Asia/Shanghai：「需要让小松鼠接近现在的大小」。课程加载页不再把整幅 540×960 放进 140 方框。只在课程加载页显示时裁到 x 33..532、y 262..755，按可见内容高度对齐现在奔跑静图的可见高度 122.032×scale。scale=1 时可见内容为 123.539×122.032。共享动画文件保持 540×960，等待页和答题加载盖层不改画幅。140 方框留作位置，裁切后的动画在框内居中。
- 课程加载页内容区是白色，不是 #F2F5F7。透明后看到白色。
- 等待页和答题加载页底色是 #F2F5F7。透明后看到这个底色。

## Implementation Notes

## Plan Change Log

## Review Triage Log

## Verification

**Commands:**
- 检查新动画四角 alpha 为 0，并确认 Android 与 iOS 的新动画一致。鸿蒙 reading_2s.gif 仍是 md5 681cab961700fa5138eb5485a97baba3。
- cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests cn.com.qlutch.app.flow.FlowLogicTest -- expected: 编译成功，等待页素材断言通过。
- cd apps/ios && xcodebuild -scheme Qlutch -destination 'generic/platform=iOS Simulator' -configuration Debug build -- expected: 编译成功。不跑界面自测。

- 本步不跑界面自测，不点名测试专家，交付后由辉手动测试。
- 计划阶段不编译、不改代码、不提交。

## Review

- 结论：通过。代码提交 6001daeac3d24fe440c11bb3004469bdaefa8f69，父提交为计划提交 4cf1634dff8491a20d478e8c44e892192ff7fdda。计划提交只含本计划文件。只改 Android 和 iOS，鸿蒙 reading_2s.gif 仍是 md5 681cab961700fa5138eb5485a97baba3。
- 必改：无。
- 建议：原 GIF 第 13、37 帧时长是 80ms，一轮 2000ms。新 WebP 的 48 帧都是 40ms，一轮 1920ms。计划写的是「帧间隔保持现在的 40ms」，这次不退回。Android 按文件时长播放，一轮大约快 80ms。iOS 按 0.04 秒取帧，不受这两处 80ms 影响。若要保留原来两处 80ms，另开变更。界面效果以辉真机为准。
