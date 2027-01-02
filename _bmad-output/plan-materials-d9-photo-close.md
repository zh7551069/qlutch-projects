---
title: 'D9拍照来源关闭与标题垂直位置'
type: bugfix
ticket: ''
created: '2027-01-03'
status: draft
baseline_revision: '4d26ad8605f92baac91b7e64e0ced182551110bd'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/关闭按钮统一样式-20270102/D9-拍照来源/index.html'
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/关闭按钮统一样式-20270102/D8-Magic-Import/index.html'
---

# 计划 · D9拍照来源关闭与标题垂直位置（草稿 · 2027-01-03）

- 路线：BMAD 完整路线（route: full）。华为 ALN-AL00 覆盖安装 0.1.144 (244) 后复查，D9 拍照来源的关闭和标题偏上。
- 本轮：只交仓库外的计划草稿，供产品经理核对。核对通过前不提交、不改代码、不合 main、不部署、不打包。
- 基线：origin/main 及远端 main 均为 `4d26ad8605f92baac91b7e64e0ced182551110bd`。下文行号均来自该提交，用 git show / git grep 读取。主仓检出较旧，且有未提交文件，不切换、不改动。关闭按钮旧分支已清理，后续从当时的 origin/main 另开独立工作树和分支。
- 范围：Android 与 iOS 的 D9，即从 D8「拍摄你的笔记」进入、标题为「魔法导入」的拍照来源页。不做鸿蒙。
- 对照上一版：仓库内已合入的 `_bmad-output/plan-materials-close-button-style.md`（学习材料弹框关闭按钮统一样式，合并提交 4d26ad86）。
- 锁定：D8，D3/D4、D5、D13、D14、D11、P6、导入第 1 步、P7，分享的水平和纵向位置，顶部失败通知，PublicSheet 默认关闭，D5 搜索位置。
- 开放：只调整 D9 的顶部内边距，让标题和关闭一起下移 3。

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Android 和 iOS 的 D9 使用通用顶部内边距 16，比 D8 的 19 少 3，因此 D9 的标题和关闭整行偏上。

**Approach:** 两端只把 D9 的顶部内边距改为 19，继续共用现有 `MagicImportTitleRow`。修正后，D9 关闭的布局位置距弹层顶为 21，标题垂直位置与 D8 一致。

## Boundaries & Constraints

**Always:** 两端 D9 标题、魔法棒图标和关闭一起下移。保留 D9 现有底部内边距、左右内边距、内容间距和滚动。所有数值使用当前页面 scale。计划经产品经理核对通过后单独提交，之后再改代码。

**Never:** 不改共用标题行和公共关闭组件，不改 PublicSheet 默认关闭，不通过把 D9 并入 `isMagicChoices` 来改，因为该标记还控制固定高度、间距和滚动。不改 D8 和其他已核对页面，不改请求、入口和关闭行为。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| R1 | D9 拍照来源 | settings、pickDeck、saveInto 均为 false，stage 为 magic，photoMenu 为 true | 顶部 19；关闭布局值 21；标题与 D8 同高 | 卡组列表加载失败仍显示 D9，位置相同 |
| R2 | D8 魔法导入 | 同样前置状态，photoMenu 为 false | 顶部保持 19，固定高度 564 | 保持现有失败表现 |
| R3 | 导入第 1 步追加照片 | stage 为 step1，photoMenu 为 true | 保持顶部 16 和 Step1TitleRow | 取消选择保持当前页面 |
| R4 | 其他导入状态 | 导入第 1 步、粘贴、保存、设置、选择卡组 | 导入第 1 步顶部 18，其余 16；保存等页面优先于 photoMenu | 保持现有失败表现 |

</frozen-after-approval>

## 设计依据

- D9：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/关闭按钮统一样式-20270102/D9-拍照来源/index.html` 及同目录 `styles.css`。弹层 top 417；标题文字框 top 446，相对 29；魔法棒 top 445，相对 28；选项卡 top 510，相对 93；关闭容器 left 324、top 430。
- D8：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/关闭按钮统一样式-20270102/D8-Magic-Import/index.html`。弹层 top 278；标题文字框 top 307，相对 29；魔法棒 top 306，相对 28；选项卡 top 371，相对 93；关闭容器 left 324、top 291。两份稿中标题和关闭相对弹层顶的位置完全相同。
- 华为截图：`/Users/zenghui/qlutch-device-review/close-0144/d9-again.png` 与 `/Users/zenghui/qlutch-device-review/close-0144/d8-again.png`，均为 1260×2720。D9 关闭可见圆相对弹层顶 17.23，标题可见顶 26.0；D8 关闭 20.01，标题 28.79。截图中两页的标题和关闭各自在同一行。
- 设计数值复核：本次验收沿用关闭 21 的布局口径，即 D8 现有代码的 19 + 2。实际核对两份 Bridge 的关闭 SVG（D9 `svgs/16r3hg.svg`、D8 `svgs/cyduco.svg`），圆为 `cy="27" r="21"`，可见圆顶在容器顶下 6，不是之前按 +8 计算的位置。同目录 `composition.json` 也记录 D9 关闭圆 y=436、弹层 y=417，D8 关闭圆 y=297、弹层 y=278，两页都是 19；叉的中心与标题文字框中心相同。因此本计划以让 D9 与 D8 完全一致为准，不单独调整共用关闭偏移。若产品经理要求按稿把关闭本身改为 19，需要同时改 D8 或其他共用位置，这超出本次「不要改 D8」的范围。

## 现状与根因 · origin/main 4d26ad86

产品经理给出的原因与两端代码一致：

| 页面 | Android | iOS | 关闭布局位置 |
| --- | --- | --- | --- |
| D8 | 第 445 行 `isMagicChoices`；第 463 行顶部 19 | 第 327 行 `isMagicChoices`；第 353 行顶部 19 | 19 + 2 = 21 |
| D9 | `isMagicChoices` 排除 `photoMenu`；第 465 行上下均为 16 | 同样排除 `photoMenu`；第 353 行顶部 16，第 354 行底部 24 | 16 + 2 = 18 |
| 导入第 1 步 | 第 464 行顶部 18、底部 56 | 第 353–354 行顶部 18、底部 56 | 18 + 2 = 20 |

- 两端 D8 和 D9 共用 `MagicImportTitleRow`：Android 第 713–728 行，iOS 第 648–666 行。标题行高 42，标题垂直居中，关闭在右端，纵向偏移 y=2，没有横向偏移。
- D9 与 D8 的代码差是 3。真机差值：关闭 20.01 − 17.23 = 2.78，标题 28.79 − 26.0 = 2.79，方向和幅度相符。真机可见文字顶包含字形留白，关闭白色圆边缘受阴影影响，所以实测值与代码布局值不完全相同。
- 通用的 16 分支还被 D11、P6、D13、导入内 pickDeck，以及导入第 1 步追加照片使用，不能把整个默认分支改成 19。
- 导入第 1 步点「+」且最后一个来源是照片时，也会设置 `photoMenu`，但显示的是 `Step1TitleRow`。只判断 `photoMenu` 会误改这个相邻状态。

## 打算怎么改

1. **Android** `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt`
   - 新增局部标记：`val isPhotoSource = !settings && !pickDeck && !saveInto && stage != "paste" && stage != "step1" && photoMenu`。
   - 第 462–466 行顶部内边距分支增加：`else if (isPhotoSource) Modifier.padding(top = bridgeDp(19f, scale), bottom = bridgeDp(16f, scale)).verticalScroll(rememberScrollState())`。
2. **iOS** `apps/ios/Qlutch/Home/MaterialsImportFlow.swift`
   - 新增局部标记：`let isPhotoSource = !settings && !pickDeck && !saveInto && stage != "paste" && stage != "step1" && photoMenu`。
   - 第 353 行改为：`.padding(.top, bridgePx(isMagicChoices || isPhotoSource ? 19 : (isStep1Fixed ? 18 : 16), scale))`。只改顶部，第 354 行底部 24 不变。
3. 改后两端 D9 标题行距弹层顶 19，关闭为 19 + 2 = 21，标题和关闭与 D8 相同。下面的三个选项与标题行之间仍间隔 12，一起下移 3，关闭不会压到选项。D9 贴底自适应，内容高度增加 3，关闭相对弹层顶的距离不变。

## 不改的内容

- D8：保持顶部 19、关闭 y=2、固定高度 564。
- 两端 `MagicImportTitleRow`、`Step1TitleRow`、`MaterialsSheetCloseButton`、`MaterialsUnifiedCloseButton` 和 PublicSheet 默认关闭。
- 关闭水平位置：D8、D9 距右 16，x=332。D3、D4 为 x=331；D13、D14 为 x=333；P7 和 D5 为 x=332；分享为 x=331；D11 左 16。
- D3/D4、S27/S28 距顶 16；D5 距顶 11；D13、D14、S24、S25 距顶 23；D11、P6、S16、S17 距顶 20；导入第 1 步距顶 20、距右 15；P7 距顶 19。
- 导入第 1 步追加照片的展开状态，以及 pickDeck、卡组编辑、卡组移动的左侧裸叉。
- 分享纵向仍跟 PublicSheet。顶部失败通知继续以原来 14 叉的中心放置。
- D5 搜索图标和位置：保留 main 中的 search-move-target、内部左 20、间距 11、内部右 16。
- 不涉及公共组件，无需更新公共组件文档。

## 用户路径

以下路径适用于 Android 和 iOS，差异处单独注明。数值均为设计单位。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 进入学习材料 | 从已有知识包详情切到「学习材料」。 | 已登录，已有知识包。 | 会请求当前知识包的收藏题卡、子卡组、课程、题卡和材料；题卡有后续页时继续请求。 | 先显示骨架屏，加载后显示学习材料和「添加导入」。 | 本地没有内容时显示「加载失败」，不显示添加入口。已有内容时保留原内容，Android 另显示「加载失败」，iOS 不另显示。 |
| P02 | 没有知识包 | 用户没有可打开的知识包，停留在原页面。 | 缺少知识包。 | 不发本计划相关的导入请求。 | 不能进入 D8 或 D9。 | 没有 D8、D9 失败界面。 |
| P03 | 打开 D8 对照 | 在有内容的知识包「学习材料」点「添加导入」。 | 知识包内已有内容，没有待恢复的保存草稿。 | 打开导入弹层时两端都发 GET /v1/knowledge/deck-targets。 | 显示 D8「魔法导入」，有「拍摄你的笔记」「PDF」「粘贴笔记」。顶部 19，关闭布局值 21，真机原约 20.01；标题可见顶真机约 28.79，保持不变。 | D8 仍显示。Android 保留原有卡组列表，iOS 把卡组列表置空，没有单独失败文案。 |
| P04 | 从 D8 进入 D9 | 在 D8 点「拍摄你的笔记」。 | D8 已打开，当前知识包存在。有内容的知识包不是必需条件。 | 这次切换不发请求，只把 photoMenu 设为 true。打开 D8 时已发出的卡组请求可继续返回。 | 显示 D9，选项为「拍照」「相册」「从文件选择」。标题和右上关闭随顶部内边距一起下移 3。标题行距弹层顶 19，关闭布局值 21，与 D8 同一行对齐；标题可见位置与 D8 一致。关闭距右仍为 16。 | 切换本身没有请求失败。若打开 D8 时的卡组请求失败，D9 仍显示三个选项，标题和关闭保持修正后的位置。 |
| P05 | 空知识包进入 D8 和 D9 | 空知识包「学习材料」点「添加导入」，再点「拍摄你的笔记」。 | 知识包存在且已加载，内容为空。 | 打开导入弹层时发 GET /v1/knowledge/deck-targets；点「拍摄你的笔记」不发请求。 | 先显示与 P03 相同的 D8，再显示与 P04 相同的修正后 D9。 | 与 P03、P04 的卡组请求失败相同。 |
| P06 | 从导入记录进入 D8 和 D9 | 「学习材料」的「导入」区点一张导入卡片，再在 D8 点「拍摄你的笔记」。 | 当前知识包有导入记录。 | 打开时发 GET /v1/knowledge/deck-targets；进入 D9 不发请求。 | 打开 D8，再进入修正后的 D9。 | 与 P03、P04 相同。 |
| P07 | D9 拍照 | 在 D9 点「拍照」。 | D9 已打开。 | 打开系统相机，所选照片在本地保存；此时不上传。点保存到目标卡组后才上传。 | 拍完进入导入第 1 步，显示照片缩略图和「正在导入 N 个来源」，关闭距顶 20、距右 15。iOS 没有可用相机时，系统选择器改用相册。 | 取消拍照或 Android 返回空结果时，不添加来源，留在修正后的 D9。 |
| P08 | D9 从相册选择 | 在 D9 点「相册」。 | D9 已打开。 | 打开系统相册并读取本地图片，此时不上传。 | 选中后进入导入第 1 步，显示照片，导入第 1 步位置不变。 | 取消选择时留在 D9。iOS 读取图片失败也不添加来源、留在 D9。Android 读取为空时返回、留在 D9。D9 标题和关闭保持修正后的位置。 |
| P09 | D9 从文件选择图片 | 在 D9 点「从文件选择」。 | D9 已打开。 | 打开系统文件选择器，读取所选本地图片，此时不上传。 | 读取成功后进入导入第 1 步，显示照片。 | 取消选择或读取结果为空时留在修正后的 D9；iOS 文件选择器返回失败时同样留在 D9。 |
| P10 | D9 小屏幕滚动 | 在 D9 上下滑动弹层内容。 | D9 已打开，可用高度不足以显示全部内容。 | 不发请求。 | 弹层仍贴底，顶部上限 417，内容可滚动。两端保留原滚动方式；滚回起始位置时，标题和关闭仍与 D8 的相对位置一致。 | 滚动没有请求失败。 |
| P11 | 不同屏幕宽度 | 在窄于 390、等于 390、宽于 390 或超过封顶宽度的屏幕进入 D9。 | 可进入 D9。 | 不因屏幕宽度另发请求。 | D9 顶部 19 和关闭偏移 2 使用当前页面的 scale 换算。换回设计单位后关闭距弹层顶 21，标题垂直位置与同屏 D8 一致。 | 不涉及请求失败。 |
| P12 | 关闭 D9 | 在 D9 点右上圆形关闭。 | D9 已打开。 | 不发请求。 | 整个导入弹层关闭，直接回到学习材料，不返回 D8。清除已选来源和恢复保存标记；Android 还清除草稿目标卡组。 | 关闭没有请求失败。 |
| P13 | 点 D9 外部或系统返回 | D9 打开时点上方遮罩；Android 也可按系统返回。 | D9 已打开。 | 不发请求。 | 遮罩没有关闭动作，Android Dialog 的 onDismissRequest 为空，iOS fullScreenCover 的 set 不关闭弹层。D9 保持显示，用户用右上关闭退出。 | 没有请求失败。 |
| P14 | 关闭 D9 后重新进入 | 关闭 D9 后，再点「添加导入」，然后点「拍摄你的笔记」。 | 已回到学习材料。 | 重新打开导入弹层时再发 GET /v1/knowledge/deck-targets；进入 D9 不发请求。 | 重新显示 D8，已选来源为空。再次进入的 D9 从第一次显示起就是修正后的位置。 | 重新打开时若卡组请求失败，界面处理与 P03 相同。 |
| P15 | 关闭 D8，或从 D8 导入 PDF | 在 D8 点右上关闭；或者点「PDF」。空知识包也可直接点「添加 PDF」。 | D8 已打开；直接导入 PDF 时知识包为空且已加载。 | 打开导入弹层时发卡组列表请求；关闭和选择 PDF 不上传。 | 关闭后回到学习材料。选中 PDF 后进入导入第 1 步，关闭距顶 20、距右 15。D8 本身不变。 | 取消 PDF 选择或读取为空时不添加来源，显示原 D8。 |
| P16 | D13 粘贴笔记 | 在 D8 点「粘贴笔记」，或在学习材料点「添加笔记」。 | 当前知识包存在。 | 打开新导入弹层时发卡组列表请求；从 D8 切换、输入和点「继续」时不上传。 | 显示「从笔记导入」，关闭距顶 23、距右 15。输入内容后点「继续」进入导入第 1 步。 | 内容为空时「继续」不可用，停在粘贴页。 |
| P17 | 导入第 1 步继续添加照片 | 在导入第 1 步点「+」，最后一个来源是照片。 | 导入第 1 步已打开。 | 追加显示选项时不发请求。 | 仍显示「正在导入 N 个来源」的标题行，下面展开拍照、相册、从文件选择和「导入」按钮。这个状态不是 D9，顶部仍为 16，关闭仍为 18，保持现状。最后一项不是照片或来源为空时，进入 D8。 | 取消追加选择时留在当前展开状态，已有来源不变。 |
| P18 | 删除来源 | 在导入第 1 步点来源缩略图右上的叉。 | 导入第 1 步有来源。 | 不发请求。 | 移除该来源。删光后停在导入第 1 步，「导入」不可用，标题和关闭位置不变。 | 删除本地来源没有请求失败。 |
| P19 | D11 保存题卡到 | 选好来源后，在导入第 1 步点「导入」，再点「保存」。 | 至少有一个来源和目标卡组。 | 进入保存页不上传。点「保存」会上传来源并发起生成请求。 | 进入 D11「保存题卡到」，左上关闭距顶 20，左侧位置 16。保存成功后关闭弹层、刷新学习材料并显示顶部通知。 | 首个来源上传或发起生成失败时，提示「生成失败」，恢复按钮，停在保存页。后续来源失败时停止后续提交。 |
| P20 | P6 导入设置和导入内选择卡组 | 在 D11 点右上齿轮进入 P6，或点「选择卡组」。 | D11 已打开。 | 切换到设置或选择已有卡组不发新请求，使用打开导入时取得的卡组列表。 | P6 左上关闭距顶 20；保存设置返回 D11。导入内的卡组选择 pickDeck 仍是左侧裸叉，选卡组后返回。 | 取卡组列表失败时，按 P03 保留 Android 原列表或 iOS 空列表，关闭位置不变。 |
| P21 | D14 添加子卡组与 P7 | 在学习材料点「添加子卡组」，再点父卡组一栏；或从 D11、P6 点「新建卡组」。 | 当前知识包存在。 | 打开 D14 不发创建请求。打开 P7 发 GET /v1/knowledge/catalog/mine。提交子卡组发 POST /v1/knowledge/packs。 | D14 关闭距顶 23。P7 关闭距顶 19，与标题对齐；Android 搜索框顶 67，iOS 原本没有搜索框。选父卡组后回 D14。从导入进入的，创建成功后回到 D11。 | P7 加载失败显示「加载失败」，列表为空。创建子卡组失败时停在 D14；部分附加卡组失败时刷新学习材料并停留。 |
| P22 | D3 删除题卡 | 学习材料中点一张题卡的更多菜单，点「删除」。 | 当前知识包有题卡。 | 打开时不发删除请求；确认删除发 POST /v1/knowledge/packs/{packId}/practice-cards/deletes。 | D3 关闭距顶 16，x=331。删除成功后回到学习材料并刷新。 | 删除失败时停在 D3，选中的题卡保留，关闭位置不变。 |
| P23 | D4 移动题卡 | 学习材料中点一张题卡的更多菜单，点「移动」。 | 当前知识包有题卡。 | 发 GET /v1/knowledge/deck-targets。 | D4 关闭距顶 16，x=331，显示该题卡已选中。 | D4 仍显示，目标列表清空，关闭位置不变。 |
| P24 | D5 选择移动目标 | 在 D4 选中至少一张题卡，点「移动」。 | 已选不为空。 | 发 GET /v1/knowledge/deck-targets；选择目标后发 POST /v1/knowledge/packs/{packId}/practice-cards/moves。 | D5 关闭距顶 11，x=332。搜索仍用 search-move-target，内部左 20、图标与文字间距 11、内部右 16，外侧左 15、右 16，色块左边距 24。移动成功后回学习材料。 | 目标列表失败时 D5 列表为空。移动失败时停在 D5，保留所选内容。没有选中题卡时不能从 D4 进入 D5。 |
| P25 | 学习材料分享 | 在学习材料点分享卡片，或从题卡、子卡组更多菜单点「分享」。 | 当前知识包或对应卡组已打开。 | 打开分享不提交分享；分享列表原有加载保持原样。关闭不发请求。 | 显示分享弹层，右上关闭水平位置 x=331，纵向继续跟随 PublicSheet。其他产品页面的分享仍用 PublicSheet 默认关闭。 | 分享列表加载失败时分享弹层仍在，关闭位置不变。 |
| P26 | 顶部失败通知 | D11 保存失败，或已提交的导入生成失败。 | 已提交或尝试提交导入。 | 保存时发上传和生成请求；提交后轮询生成结果。关闭通知不发新的生成请求。 | 生成成功时顶部显示成功通知，关闭仍在原位置。 | 显示原来的顶部失败通知。关闭继续以原来 14 叉的中心放置。 |
| P27 | 卡组编辑与卡组移动 | 学习材料中打开子卡组的更多菜单，点编辑或移动。 | 当前知识包有子卡组。 | 打开编辑不发修改请求。保存编辑发 PATCH /v1/knowledge/packs/{packId}；移动发 POST /v1/knowledge/packs/{packId}/moves。打开移动时 iOS 会取卡组列表，Android 不发该请求。 | 显示原有卡组编辑或卡组移动弹层，左侧裸叉不变。成功后返回学习材料。 | 失败时保留原弹层，关闭位置不变。 |

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt`：第 445–449 行状态标记和高度；第 450–470 行弹层内边距、滚动和间距，只改这里的顶部内边距分支；第 615–668 行导入第 1 步；第 669–690 行 D8/D9；第 713–728 行共用标题行，不改。
- `apps/ios/Qlutch/Home/MaterialsImportFlow.swift`：第 326–332 行状态标记和高度；第 334–370 行弹层，只新增 D9 标记并改第 353 行顶部内边距；第 539–604 行导入第 1 步；第 606–625 行 D8/D9；第 648–666 行共用标题行，不改。
- 只读入口：`apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt` 第 482–506、684–709 行；`apps/ios/Qlutch/Home/MaterialsLibrary.swift` 第 149–172、312–332、932–937 行。
- 只读公共关闭：两端 `MaterialsUnifiedCloseButton`，分别为 `apps/android/app/src/main/java/cn/com/qlutch/app/ui/MaterialsUnifiedCloseButton.kt` 和 `apps/ios/Qlutch/UI/MaterialsUnifiedCloseButton.swift`。
- 测试：`apps/android/app/src/test/java/cn/com/qlutch/app/home/MaterialsImportSheetSpecTest.kt` 第 94 行要求 iOS 包含原字符串 `isMagicChoices ? 19 : (isStep1Fixed ? 18 : 16)`，实现时需同步更新这条断言。

## Tasks & Acceptance

**Execution:**
- [ ] `_bmad-output/plan-materials-d9-photo-header.md` -- 产品经理核对通过后，从当时的 origin/main 另开工作树和分支，只提交这一份计划文件；若 origin/main 已变化，先按 Code Map 核对相关代码和行号 -- 计划提交必须先于代码提交。
- [ ] `apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt` -- 仅 D9 顶部内边距 16 改 19，底部保持 16 -- Android D9 标题和关闭与 D8 一致。
- [ ] `apps/ios/Qlutch/Home/MaterialsImportFlow.swift` -- 仅 D9 顶部内边距 16 改 19，底部保持 24 -- 与 Android 一致；实现提交的父提交是计划提交。
- [ ] `apps/android/app/src/test/java/cn/com/qlutch/app/home/MaterialsImportSheetSpecTest.kt` -- 同一实现提交中更新第 94 行断言，并新增静态检查：两端 D9 标记排除 settings、pickDeck、saveInto、paste、step1；D9 顶部 19；D8 顶部 19；导入第 1 步顶部 18；其余顶部 16；Android D9 底部 16 且可滚动，iOS 其余底部 24 -- 防止默认分支被整体修改。

**Acceptance Criteria:**
- WHEN Android 或 iOS 从 D8 点「拍摄你的笔记」进入 D9, the system shall 显示标题行距弹层顶 19、关闭布局位置距弹层顶 21，标题与关闭在同一行。
- WHEN 在同一屏幕分别查看 D8 和 D9, the system shall 让两页标题相对各自弹层顶的垂直位置一致。
- WHEN 用户打开 D8 或本计划列出的其他相邻页面, the system shall 保持这些页面原来的标题和关闭位置。
- WHEN 用户在 D9 点关闭, the system shall 不发请求，关闭整个导入弹层并回到学习材料。

## Design Notes

- 风险为 low：只改两端 D9 的顶部内边距，不改数据和交互。通用分支被多个页面共用，所以用独立标记限定范围。
- Android 和 iOS 各自增加一个局部标记，条件与现有 `isMagicChoices` 对应，便于两端对照；不为这一处重构公共组件。

## Verification

- Android：在 `apps/android` 编译，并运行 `./gradlew :app:testDebugUnitTest --tests cn.com.qlutch.app.home.MaterialsImportSheetSpecTest --tests cn.com.qlutch.app.home.MaterialsLibrarySessionSpecTest --tests cn.com.qlutch.app.home.ImportSheetLogicTest`。
- iOS：编译通过。
- 静态检查：检查 git diff，确认生产代码只有两端 MaterialsImportFlow 的 D9 标记和顶部内边距改动。
- 构建产物放到 `~/Library/Caches/qlutch-build`，结束后删除本次目录。
- 不做界面自测，不截图，不写自测回执。界面由辉手动测试。
- 实现后停在 built，本地提交，不自动推送。评审由产品经理填写后单独提交，再按授权普通合并。

## 评审

结论：通过。
必改：无。
建议：合入并打包后装到华为，对照 D8 再量 D9 标题和关闭的可见位置。iOS 未做真机核对。

## Implementation Notes

## Plan Change Log

## Review Triage Log
