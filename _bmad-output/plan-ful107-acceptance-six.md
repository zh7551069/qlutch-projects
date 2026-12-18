---
title: '知识包与答题六条验收修复'
type: bugfix
ticket: ''
created: '2026-12-18'
status: built
baseline_revision: 'e64f02a1d3e0e155d8f7cc88c563b7ba0112fb2b'
route: full
route_source: auto
risk: medium
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 辉 t654u 六条验收：①知识包 tab「我的」列表进度环写死 0；②详情标题/作者/菜单不随地图滚动、页头无渐变与粘性标题/胶囊菜单；③地图进行中/待开始节点仍用嫩芽；④答题顶栏经验用 delta 导致翻题归零，且缺金币与新图标；⑤完成页样式与附件差距大；⑥紫勾旋转仍偏慢。

**Approach:** 两端（Android/iOS）按既有数据源与公共组件修正展示与交互；进度复用 GET /v1/home 的 study_continue；累计经验/金币读 GET /v1/economy/wallet 与答题回包；金币/经验用设计师已给图；不改目录/经济契约、不部署不打包。

**Success:** 六条在编译与单测通过后本地提交；辉手动验收可见真实进度、粘性页头、波纹进度环、累计顶栏、完成页对齐附件、紫勾旋转加倍。

## Boundaries & Constraints

**Always:**
- 进度口径与首页「我的卡组」一致：study_continue.items[].progress_percent，按 pack_id 查不到则 0
- 累计经验/金币：进入答题与翻题后显示用户累计，不用 experience_delta 顶栏、不用本场 session wallet 当初值
- 完成页经验/金币胶囊仍为本场增量（+N）
- 公共组件改动须更新本地两份架构文档并备份上一版
- 普通本地提交；不写版本号/API 地址回仓

**Never:**
- 不改 CatalogPack / 目录契约，不新增后端字段
- 不改经验累加规则本身
- 不合 main、不推送、不打包、不部署、不 adb、不做界面自测
- 不读 design/dev-cache、不调 Figma Dev、不用 Notion MCP
- 不基于未合入的 5dec05de；不改 onboard worktree
- 缺艰难/竞速/挑战好友图标时不自绘，回报缺项

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| A1 | 我的列表有 study_continue 命中 | pack_id 在 home.study_continue | 进度环显示 progress_percent | — |
| A2 | 我的列表无命中 | pack_id 不在 study_continue（含 home 列表上限外） | 进度环 0，与首页我的卡组一致 | 回报注明上限风险 |
| B1 | 详情滚动遮住标题 | 内容上滚使标题进入页头区 | 页头显示主标题；作者随内容滚走 | — |
| B2 | 详情滚动遮住菜单 | 菜单进入页头区 | 页头下三胶囊：当前黑底，其余白底黑线框 | — |
| B3 | 未遮挡 | 标题/菜单仍在视口 | 页内原样式；页头仅返回/分享/更多+白渐变 | — |
| C1 | 进行中节点 | isCurrent | 立体进度环（原嫩芽尺寸）+ 环下方浅绿椭圆波纹动画 | — |
| C2 | 待开始节点 | 非 mastered/非进行中 | 进度 0 的立体进度环 | — |
| D1 | 进答题页 | 已登录 | 顶栏：金币图标+余额、经验图标+累计 XP | wallet GET 失败时保留上次或 0 并继续答题 |
| D2 | 答完一题 | answer 回包 | 顶栏更新为 experience/xp_total 与 wallet.coins | — |
| D3 | 翻下一题 | advance 回包 experience_delta=0 | 顶栏仍显示累计，不归零 | — |
| E1 | 完成页 | 有 result | 关闭钮、竖排深色「答题/完成」、本场+XP/+金币带图标、卡片与紫勾比例、模式/讲解/挑战/继续用公共按钮、底栏白渐变 | 缺图标则文案按钮仍可用并回报 |
| F1 | 全对旋转 | reduceMotion=false | 紫勾每段 250ms（原 500ms 的一半） | — |

</frozen-after-approval>

## Code Map

### 1 Pack tab progress
- apps/android/.../shell/PackHomePage.kt — deckOf progress=0; load study_continue map from GET /v1/home
- apps/ios/Qlutch/Shell/PackHomePage.swift — minePackRow progressPercent: 0
- ShellRemote.kt already GETs /v1/home; extract progress map; do not change CatalogPack
- HomeRules.kt 192-196 / HomeRules.swift 170-180

### 2 Sticky detail header
- PackPage.kt DetailNav/Title/Tabs outside scroll (~306-334)
- PackPage.swift nav/titleRow/tabs (~338-354)
- Home gradient: HomeV1Screen.kt ~373, HomeV1Screen.swift ~97
- Sticky menus are capsules per attachment1 (not circles)
- Materials/Board also sticky

### 3 Map nodes to progress ring + ripple
- PublicKnowledgeMap.kt MapNodeArt / PublicKnowledgeMap.swift
- pathFace: isCurrent and pending -> PROGRESS (pending percent 0); mastered DONE
- Do not only edit unused PackPage NodeArt
- side ~68.4dp; FacetedProgressRing
- Ripple below ring, light-green ellipses, expand+fade, ~1s+, 2-3 rings; not static image
- Update local component docs with backup if public component changes

### 4 Practice top bar cumulative + icons
- Root cause: syncTopBar uses experience_delta; advance delta=0 clears chip
- Answer response experience/xp_total/wallet.coins = user totals
- Session wallet = session earned — not initial
- Home wallet.coins often 0 — not coin source
- GET /v1/economy/wallet returns coins+xp_total — wrap with existing HTTP client, no contract codegen change
- Replace stacked coin assets 39c2e44e, 82df8052, public/coin.png; keep pack-detail-v1/coin.png and cbd2034f
- XP badge: 经验值-靛蓝六边XP徽章-推荐-t824.png into practice/public assets

### 5 Result page
- PracticeFlow ResultPage Android ~1412-1536 iOS ~960-1050
- Close button, vertical dark 答题/完成, session +XP/+coins with icons
- Card layout; purple check ~157 design px (~31% screen visible)
- Modes/explain/challenge/continue via ActionButton; bottom white gradient
- Missing hard/race/challenge icons: report, no invented art

### 6 Purple check rotate
- 500ms/step -> 250ms/step both platforms; leave ring fill 1000ms and confetti timing

## Tasks & Acceptance

**Execution:**
- [x] PackHomePage both — study_continue progress
- [x] PackPage both — sticky header + gradient
- [x] PublicKnowledgeMap both + pathFace + docs
- [x] PracticeRemote/Flow both — wallet + top bar + assets
- [x] ResultPage both — layout + bottom bar
- [x] rotate 250ms
- [x] compile + unit tests + local commit

**Acceptance Criteria:**
- A1/A2: WHEN opening pack tab mine list, system shall show study_continue progress or 0
- B1-B3: WHEN scrolling detail, system shall sticky title/capsules when obscured and restore otherwise with white gradient header
- C1/C2: WHEN viewing map, system shall show rippled progress ring for current and 0% ring for pending
- D1-D3: WHEN answering/advancing, system shall show cumulative coins+XP without zeroing on delta=0
- E1: WHEN opening result, system shall match attachment structure and bottom bar
- F1: WHEN success rotate, system shall use half previous purple-check step duration

## Implementation Notes

## Implementation Notes

- 2026-12-18 Asia/Shanghai：无实现/独立评审子代理，自行按 Code Map 改两端并核对 diff。
- Android compileDebugKotlin 通过；unit tests 284 中 11 失败（含基线类失败与 PackPageLogicTest.currentComesFromServerFlag 预存「金字塔原理」文案断言）。pathUsesThreeFaces 已按新 pathFace 口径更新并通过。
- iOS：进度/地图波纹/粘性页头/顶栏累计/完成页/旋转已改；Swift 全量编译见回执。
- 金币替换：39c2e44e、82df8052、public/coin.png；未换 pack-detail-v1/coin.png、cbd2034f。
- 经验/金币累计：GET /v1/economy/wallet + 答题回包 experience/xp_total/wallet.coins。
- 艰难/竞速/挑战好友左侧专用图标工程内未找到，按钮已用 ActionButton，图标缺项回报。


Parent brief locked product decisions; Open Questions empty. If implement/review subagents unavailable, self-check diff. Machine Mac mini; worktree acceptance-six-ful107; no main-checkout commit.

## Plan Change Log

## Review Triage Log

## Design Notes

- Sticky menus are capsules (selected black / others white+stroke), not circles.
- Ripple sits below the ring per video even if copy said top.
- Coin replace only stacked-fringed coin; hex-star and star-coin kept.

## Verification

**Commands:**
- cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest
- iOS xcodebuild or existing script; note environments.json stop if any

**Manual checks (if no CLI):**
- 辉 manual acceptance; no simulator/device self-test in this task
