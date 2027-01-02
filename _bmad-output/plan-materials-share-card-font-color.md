---
title: '学习材料分享卡字体与颜色'
type: bugfix
ticket: ''
created: '2027-01-02'
status: built
baseline_revision: '5bcfd1603a25c433203d37cd3470d245d30a20d5'
route: full
route_source: pinned
risk: low
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - '/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/功能验收 · 学习材料功能验收（2027-01-01）.md'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/index.html'
  - 'figma-files/知识包详情学习材料-分层稿-20261227/code/styles.css'
  - '/Users/zenghui/qlutch-device-review/materials-accept-20270101/cont27/share_compare.png'
  - '/Users/zenghui/qlutch-device-review/materials-accept-20270101/cont27/materials.png'
---

# 计划 · 学习材料分享卡字体与颜色（草稿 · 2027-01-02）

- 路线：BMAD 完整路线（route: full）。依据产品经理PRD ask-mjqat4。
- 本轮：只交计划草稿，放在仓库外的开发目录。产品经理核对通过前不提交计划、不改代码、不合 main、不部署、不打包。
- 代码基线：origin/main 5bcfd1603a25c433203d37cd3470d245d30a20d5，本地 origin/main 与远端 main 一致。代码均从 origin/main 读取，主仓未提交文件未动。
- 对照上一版：origin/main 的 _bmad-output/plan-materials-share-card-font.md。上一轮计划保留系统字体；本轮产品经理明确改为 Noto Sans SC，并修改两行颜色。
- 评审栏留给产品经理填写。本稿不写自评当作评审。

## 设计确认状态

样式以 Bridge 为准：/Users/zenghui/Documents/code/qlutch-projects/figma-files/知识包详情学习材料-分层稿-20261227/code/index.html（第 8196–8216 行）和同目录 styles.css。没有调用 Figma Dev。Bridge 中另外四处分享卡文字样式相同。

| 文字 | Bridge | 当前 Android BridgeShareCard | 当前 iOS BridgeShareCard |
| --- | --- | --- | --- |
| 主文案「分享知识包，赚金币」 | Noto Sans SC，font-medium（500），text-[12.5px]，rgb(0,0,0) = #000000 | 第 206 行：未指定 fontFamily，系统字体；bridgeSp(12.5f, scale)；FontWeight.Medium；qlutchInk(Color(0xFF0D121F))，浅色 #0D121F | 第 131 行：.system，系统字体；bridgePx(12.5, scale)；.medium；QlutchDarkTheme.ink(...)，浅色 13/18/31 = #0D121F |
| 副文案「每次保存 +250 金币」 | Noto Sans SC，font-normal（400），text-[11px]，rgb(103,110,125) = #676E7D | 第 207 行：未指定 fontFamily，系统字体；bridgeSp(11f, scale)；FontWeight.Normal；qlutchMuted(Color(0xFF464E5C))，浅色 #464E5C | 第 132 行：.system，系统字体；bridgePx(11, scale)；.regular；QlutchDarkTheme.muted(...)，浅色 70/78/92 = #464E5C |

cont27：华为 0.1.130 (230)，比例 1260/390。主文案墨迹宽稿面 110、真机 113.60；副文案稿面 93、真机 99.36。真机两行仍偏大，主文案更重。

锁住：上一轮已改好的字号 12.5 和 11、字重 Medium 和 Regular；分享卡外框、圆角 16、高度 72、金币图、右侧分享图标、中文文案、间距和点击；顶部外壳、ShareFlows、底部「开始学习」、魔法导入、旧 EarnCard。

开放：仅学习材料首页分享卡这两行的字体家族和文字颜色。

## Intent

**Problem:** 学习材料首页分享卡两行字号已对上 Bridge，但仍使用系统字体，文字颜色也与 Bridge 不同。

**Approach:** Android 与 iOS 的 BridgeShareCard 只改这两行：字体改为 Noto Sans SC，浅色主文案改为 #000000，浅色副文案改为 #676E7D，保留现有深色模式颜色。

## 应用内字体核对

两端都有同名的静态 Noto Sans SC 字体文件，内容相同：

- Medium 500：apps/android/app/src/main/res/font/noto_sans_sc_medium.ttf；apps/ios/Qlutch/Resources/fonts/noto_sans_sc_medium.ttf。PostScript 名 NotoSansSC-Medium。
- Regular 400：apps/android/app/src/main/res/font/noto_sans_sc_regular.ttf；apps/ios/Qlutch/Resources/fonts/noto_sans_sc_regular.ttf。PostScript 名 NotoSansSC-Regular。

现有引用方式：

- Android HomeV1Screen.kt 第 140–141 行：FontFamily(Font(R.font.noto_sans_sc_regular)) 和 FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))。WelcomeType.kt 的 WelcomeType.notoRegular 引用 Regular；WelcomeType.notoSemiBold 实际是 Medium 字体文件，命名不同，本次不使用这个别名。
- iOS apps/ios/Qlutch/UI/Controls.swift 第 23–25 行：qlutchFont(name, size) 返回 .custom(name, size: size)。现有调用为 qlutchFont("NotoSansSC-Medium", ...) 和 qlutchFont("NotoSansSC-Regular", ...)。apps/ios/Info.plist 和 Info-E1.plist 的 UIAppFonts 登记了这两个文件。

缺字问题：上述两个静态字体各只有 401 个字符的映射，是子集。

- 主文案「分享知识包，赚金币」缺少「享、赚、金、币」。
- 副文案「每次保存 +250 金币」缺少「保、存、金、币」。
- 同目录的 semibold 和 extrabold 也缺少这些字。
- 直接引用这两个静态字体，缺字会由系统回退，同一行会混用两种字体，不能保证两行全部是 Noto Sans SC。

完整字体：

- Android 已有 apps/android/app/src/main/res/font/me_noto_sans_sc.ttf（17,772,300 字节）。apps/android/app/third_party/noto/SOURCE.txt 说明它是完整的 Noto Sans SC 可变字体，wght 轴 100–900，默认值是 Thin 100。已核对，两行全部字符都在其中。
- Android apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeDynamicType.kt 第 179–191 行的 internal val meSc 用这个文件构建 FontFamily，显式设置 FontVariation.weight。已包含 FontWeight.Normal（400）和 FontWeight.Medium（500）。不能只引用该文件而不设置字重，否则会用默认的 Thin。
- iOS 应用内只有上述四个静态子集字体，没有完整的 Noto Sans SC。

### 字体方案（需产品经理核对确认）

推荐方案：

1. Android：BridgeShareCard 两行直接复用 cn.com.qlutch.app.shell.meSc，主文案保留 FontWeight.Medium，副文案保留 FontWeight.Normal。不修改 MeDynamicType.kt，不新增 Android 字体文件。
2. iOS：从同一个完整字体 me_noto_sans_sc.ttf 生成两份仅供这张分享卡使用的静态字体，新增到 apps/ios/Qlutch/Resources/fonts/：
   - noto_sans_sc_share_medium.ttf：500，包含主文案「分享知识包，赚金币」的全部字符。
   - noto_sans_sc_share_regular.ttf：400，包含副文案「每次保存 +250 金币」的全部字符。
   - 内部名称使用独立名称，例如 NotoSansSCShare-Medium、NotoSansSCShare-Regular，避免与现有字体重名。保留 SIL OFL 许可。新增登记到 apps/ios/Info.plist 和 apps/ios/Info-E1.plist。
   - iOS 工程的 Qlutch 目录是同步目录，放入现有字体目录即可随现有方式打包。
3. 不覆盖、不重新生成两端现有字体文件，其他页面的字体不受影响。

iOS 登记位置的补充核对：当前两份 plist 的 UIAppFonts 写的是 fonts/noto_sans_sc_*.ttf；已有安装包 Qlutch-0.1.128-228-5bcfd160.app 中，这些 ttf 实际位于 .app 根目录，包内 Info.plist 仍写 fonts/ 路径。本次不追查或修改现有登记项。若产品经理采用新增 iOS 字体的方案，实现时要核对新字体实际打包位置，并按实际位置登记新字体；必要时只对新增字体在分享卡内用 CoreText 注册，确保这两行能加载到。

备选方案，仅供核对：

- 把整份完整字体复制到 iOS，并分别设置 500 和 400。iOS 包体会增加约 17.8 MB 的未压缩字体，还需处理可变字重。
- 两端直接使用现有 noto_sans_sc_medium.ttf 和 noto_sans_sc_regular.ttf。改动最小，但上述缺字仍会回退系统字体。不推荐。

产品经理未确认字体方案前，不新增字体文件。

## 深色模式

两端颜色都经过主题函数，深色模式会换色：

- Android apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchDarkTheme.kt：深色时 qlutchInk 返回 #F7F8FF，qlutchMuted 返回 #C2C7E8；浅色时返回传入颜色。
- iOS apps/ios/Qlutch/UI/QlutchDarkTheme.swift：QlutchDarkTheme.ink 和 QlutchDarkTheme.muted 与 Android 相同，深色分别是 #F7F8FF 和 #C2C7E8。
- 分享卡底色也随主题变化：浅色为白色，深色为 #171D32。本次对照的 Bridge 分享卡是白色底，没有定义深色样式。

本计划：两端颜色只改浅色，不固定成稿面颜色。保留两端现有的主题函数，只替换传给它们的浅色值。

| 模式 | 主文案 | 副文案 |
| --- | --- | --- |
| 浅色，修改后 | #000000 | #676E7D |
| 深色，保持现状 | #F7F8FF | #C2C7E8 |

字体家族在浅色和深色下都改为 Noto Sans SC。若产品经理要把深色也固定为 #000000 和 #676E7D，需要另行确认；固定后的黑色文字会落在深色卡片底上。不修改公共主题函数。

## Boundaries & Constraints

**Always:**

- Android 与 iOS 都改。
- 主文案保持 12.5、Medium（500），副文案保持 11、Regular（400）。字号继续乘现有 scale，只换算一次。
- 文案保持中文「分享知识包，赚金币」和「每次保存 +250 金币」。
- 颜色改动只作用于浅色；深色沿用现有颜色。

**Never:**

- 不改分享卡外框、圆角 16、高度 72、金币图、右侧分享图标、文案和间距。不为缩小墨迹宽度而改字号、字距或行距。
- 不改顶部外壳、ShareFlows、底部「开始学习」、魔法导入和 PackPage 旧 EarnCard / earnCard。
- 不改公共主题函数、公共字体函数、现有字体文件，不改鸿蒙。

## 用户路径

Android 与 iOS 都走。已登录，从知识包详情进入「学习材料」页签。

| ID | 路径 | 进入 | 前置 | 是否请求 | 成功后看到 | 失败后看到 |
| --- | --- | --- | --- | --- | --- | --- |
| P01 | 有内容的学习材料首页看到分享卡 | 打开知识包详情，点「学习材料」。 | 知识包至少有题卡、笔记、导入、课程、子卡组、收藏中的一类，empty 为 false；首次加载已结束；浅色模式。 | 进入时现有 reload 请求收藏、子卡组、课程、题卡（含后续页）和材料。Android 恢复页面时也会 reload。分享卡和字体不发网络请求，字体随应用打包。 | 出现分享卡。主文案「分享知识包，赚金币」为 Noto Sans SC Medium 12.5、#000000；副文案「每次保存 +250 金币」为 Noto Sans SC Regular 11、#676E7D。外框、圆角、高度、图标和间距不变。 | 加载失败见 P06。若采用的字体缺少字符，缺失字符由系统回退；推荐方案要求两行全部字符都存在。不新增字体失败提示。 |
| P02 | 点分享卡打开已有分享 | 点击 P01 的分享卡。 | 分享卡已显示。 | 点击只调用 ShareFlowCenter.openPackShare，传入当前知识包标题和 packId，sheets 为空字符串。openPackShare 只设置本地分享状态，打开本身不发请求。弹层内部操作沿用 ShareFlows 已有请求。 | 打开已有「分享知识包」底部弹层，内容和样式不变。 | 沿用 ShareFlows 已有失败表现，见 P04。 |
| P03 | 空状态没有这张卡 | 打开没有内容的知识包详情，点「学习材料」。 | 已登录，加载成功，六类内容都为空。 | 进入时仍发出现有 reload 请求。 | 显示空状态四个入口：添加导入、添加 PDF、添加笔记、添加课程。没有分享卡。 | 加载失败且没有内容时见 P06，也不显示分享卡。 |
| P04 | 分享失败 | 点击分享卡，或在已打开的分享弹层内继续分享。 | 分享卡已显示。 | 点击分享卡不发请求。分享弹层内需要网络的操作沿用原请求。 | 打开成功时同 P02。 | 沿用已有分享表现，不新增失败文案，不改 ShareFlows。 |
| P05 | 首次加载中 | 刚进入学习材料。 | firstLoadPending 为 true。 | 现有 reload 正在请求。 | 加载完成且有内容时转 P01；空内容转 P03。加载中显示现有骨架，没有分享卡。 | 加载失败转 P06。 |
| P06 | 学习材料加载失败 | 进入学习材料，或刷新学习材料。 | 已登录。列表请求失败，或题卡后续页失败。 | 会发出现有 reload 请求，必要时请求题卡后续页。 | 不适用。 | 沿用现有表现。没有内容时显示「加载失败」，没有分享卡；Android 上方和内容区都可能显示该文字。已有内容时保留这些内容和分享卡，分享卡使用修改后的字体和颜色；Android 上方显示「加载失败」，iOS 已有内容时不额外显示。 |
| P07 | 深色模式下查看分享卡 | 深色模式下从知识包详情进入「学习材料」，或在该页切换主题。 | 学习材料有内容，分享卡显示。 | 切换主题本身不因本次修改新增请求。进入页面仍是现有 reload。 | 深色：卡片底 #171D32，主文案仍 #F7F8FF，副文案仍 #C2C7E8，两行使用 Noto Sans SC。切回浅色：主文案 #000000，副文案 #676E7D。 | 加载失败同 P06。 |
| P08 | 关闭分享弹层 | 从 P02 打开的分享弹层关闭。 | 分享弹层已打开。 | 关闭不因本次字体或颜色修改新增请求。 | 不改关闭行为。关闭层只把分享状态清空。若仍显示学习材料首页，分享卡保持 P01 的样式。cont27 记录过：系统返回键没有关闭弹层，右上角关闭后到了首页，没有停在学习材料。本次不处理该返回表现。 | 沿用已有表现，不新增文案。 |

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt -- BridgeShareCard 第 193–211 行，主文案第 206 行，副文案第 207 行。
- apps/ios/Qlutch/Home/MaterialsBridgeUI.swift -- BridgeShareCard 第 123–143 行，主文案第 131 行，副文案第 132 行。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt 第 507 行；apps/ios/Qlutch/Home/MaterialsLibrary.swift 第 222 行 -- 两端各自唯一调用，条件 !empty。只读，不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt 第 434 行；apps/ios/Qlutch/Home/PackPage.swift 第 450 行 -- 学习材料页签入口。只读，不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeDynamicType.kt 第 179–191 行 -- 完整字体 meSc。复用，不改定义。
- apps/ios/Qlutch/UI/Controls.swift 第 23–25 行 -- qlutchFont。只读，不改。
- apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchDarkTheme.kt；apps/ios/Qlutch/UI/QlutchDarkTheme.swift -- 深浅色切换。只读，不改。
- apps/ios/Qlutch/Resources/fonts/、apps/ios/Info.plist、apps/ios/Info-E1.plist -- 仅在采用推荐方案时新增 iOS 分享卡专用字体及登记。

## Tasks & Acceptance

**Execution:**

- [x] 产品经理核对通过，并确认字体方案和深色处理。之后从基线建分支，先把计划单独提交为 _bmad-output/plan-materials-share-card-font-color.md，该提交只含计划。然后才改代码。
- [x] apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt -- 第 206 行增加 fontFamily = cn.com.qlutch.app.shell.meSc，颜色改为 qlutchInk(Color(0xFF000000))。第 207 行增加同一 fontFamily，颜色改为 qlutchMuted(Color(0xFF676E7D))。字号和字重不动。
- [x] apps/ios/Qlutch/Resources/fonts/ -- 推荐方案下生成两份分享卡专用字体，并在 apps/ios/Info.plist 和 apps/ios/Info-E1.plist 新增登记。
- [x] apps/ios/Qlutch/Home/MaterialsBridgeUI.swift -- 第 131 行字体改为专用 Medium 字体，大小仍为 bridgePx(12.5, scale)，颜色改为 QlutchDarkTheme.ink(Color(red: 0, green: 0, blue: 0))。第 132 行改为专用 Regular 字体，大小仍为 bridgePx(11, scale)，颜色改为 QlutchDarkTheme.muted(Color(red: 103/255, green: 110/255, blue: 125/255))。
- [x] 实现后停在 built，交产品评审。评审通过前不合 main、不部署、不打包。

**Acceptance Criteria:**

- 浅色下，两端有内容的学习材料首页分享卡：主文案为 Noto Sans SC Medium 12.5、#000000；副文案为 Noto Sans SC Regular 11、#676E7D。
- 推荐方案下，两行所有字符都由 Noto Sans SC 提供。
- 深色下两行颜色保持 #F7F8FF 和 #C2C7E8。
- 分享卡其他外观、点击分享、空状态和失败表现不变。
- 其他页面和旧 EarnCard 不变。

## Design Notes

- iOS 当前 .system(size:) 是固定字号。现有 qlutchFont 使用 .custom(name, size:)，SwiftUI 会让这种字体随系统动态字体缩放。为保持现有字号行为，iOS 这两行使用 .custom(<专用字体名>, fixedSize: bridgePx(...))，不改公共 qlutchFont。
- Android 只引用 meSc，不套用 meStyle，因为 meStyle 还会设置行高、字距和 includeFontPadding。
- BridgeShareCard 两端都只有学习材料首页调用，修改组件本身不会影响其他页面。

## Verification

- Android 与 iOS 编译通过。
- 用字体文件检查 Medium 500、Regular 400，以及两行全部字符的覆盖情况；检查 iOS 新增字体的打包位置和登记。
- 检查差异范围，确认只涉及上述文字属性和确认过的新增字体资源。
- 不做界面自测、模拟器或真机截图。界面由辉手动测试。

## 评审

- 结论：通过。分享卡两行已改为 Noto Sans SC，浅色颜色已改为 #000000 和 #676E7D，范围没有超出计划。
- 必改：无。
- 建议：无。

## Implementation Notes

- 2027-01-02 产品经理确认推荐字体方案和只改浅色。计划单独提交 7c925489，父提交 5bcfd160，只含本计划。
- Android：BridgeShareCard 两行加 fontFamily = cn.com.qlutch.app.shell.meSc，字重仍 Medium / Normal。浅色主文案 #000000，浅色副文案 #676E7D，仍经 qlutchInk / qlutchMuted，深色仍为 #F7F8FF / #C2C7E8。
- iOS：从 me_noto_sans_sc.ttf 实例化 500 和 400，并子集到两行全部字符，生成 apps/ios/Qlutch/Resources/fonts/noto_sans_sc_share_medium.ttf（PostScript NotoSansSCShare-Medium）和 noto_sans_sc_share_regular.ttf（PostScript NotoSansSCShare-Regular）。两份都包含两行全部字符，保留 OFL 许可说明。
- iOS 编译产物中新字体位于 Qlutch.app 根目录，与源文件 sha256 一致。Info.plist 和 Info-E1.plist 新增登记 noto_sans_sc_share_medium.ttf 和 noto_sans_sc_share_regular.ttf，按根目录路径。现有登记项未改。
- iOS 两行用 .custom(name, fixedSize:)，浅色颜色同上，深色主题函数保留。
- Android :app:compileDebugKotlin 成功。iOS 模拟器 Debug 编译成功。未做界面自测。

## Plan Change Log

- 2027-01-02 新草稿。依据产品经理PRD ask-mjqat4 和 cont27 复查。基线 origin/main 5bcfd1603a25c433203d37cd3470d245d30a20d5。只写仓库外草稿，未提交，未改代码。评审栏留空。

- 2027-01-02 计划核对通过后单独提交计划，再按确认的推荐方案实现。实现停在 built，评审栏仍空，未合 main、未部署、未打包。
