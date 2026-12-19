---
title: '知识包详情九条验收修复'
type: bugfix
ticket: ''
created: '2026-12-19'
status: built
baseline_revision: 'c95c32e47d9ac45ad179f6c49cb2e987453072a7'
route: oneshot
route_source: pinned
risk: medium
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 知识包详情验收九条：地图立体环偏小；紫勾与添加知识点图标需换设计师最新稿；进行中波纹太细；选择学习方式弹框图标未与地图同步；滚动后粘性菜单样式不对且未走公共组件；顶栏分享/三点未接已有半弹框与 pop；进行中节点被遮挡时缺「当前进度」按钮；底栏开始学习与「+」太贴底且缺白渐变。

**Approach:** 优先改公共知识地图与相关公共组件（胶囊菜单、地图节点艺术、波纹），详情页接线分享/三点/当前进度与底栏位置渐变；Android 与 iOS 对齐；换装 check / plus-node 素材；不改服务端、不合 main、不打包部署。

</frozen-after-approval>

## Implementation Notes

- 2026-12-19 10:46 Asia/Shanghai：九条已落 Android/iOS。公共：PublicKnowledgeMap 环盒 79.4 + 六边加粗波纹；PublicCapsuleTabs；check/plus 换装 t826（md5 47957333… / 67c1100c…）。详情：粘性菜单走公共胶囊；分享→SharePackSheet；三点→PackActionMenu+PackMoreDots；当前进度按钮+底栏上移白渐变；Learn 弹框图标同步环+波纹。单测：桥接断言已跟新图标；全量约 11 失败（含基线与 PackPage 中预存「金字塔原理」文案断言）。未推送、未合 main、未打包部署。

- 2026-12-19 11:05 Asia/Shanghai：补缺口。第 3 条波纹：逐像素核对附件 1，波纹是尖顶 / 左右尖角 / 下半两个折角 / 尖底的扁六边带，不是椭圆；保留六边形态，改为左右尖角朝向，带宽约 4.8、两条带、间距约一个带宽，并下移到环下方；Learn 弹框复用同一 MapRippleHalo。第 8 条：当前进度改用公共 ActionButton（Secondary 白底胶囊，左侧 Phosphor ArrowUp），未新增或修改公共组件；当前进度与「+」同一行（当前进度居中、「+」靠右），隐藏时「+」仍在开始学习上方右侧。iOS 当前进度点击改为 ScrollViewReader 滚回进行中节点。第 4 条：mastered 节点点击走 PARKED（开发中提示），不打开选择学习方式弹框。Android 编译通过，单测 285 个中 11 个失败，与上一轮记录的基线一致；iOS Swift 编译链接通过，xcodebuild 停在 Copy environments.json 脚本（plutil 不接受 JSON，仓内既有问题）。未推送、未合 main、未打包部署。

- 2026-12-19 11:15 Asia/Shanghai：再补两处缺口。第 3 条波纹：保留附件 1 的扁六边带形态，Android 与 iOS 的 MapRippleHalo 带宽由 4.8 加粗到 6.2（设计 px，落在附件折算的 5.7–6.6 区间内）；两条带尺寸不变，左右尖角处相邻带净间距 = 20 − 6.2 ≈ 13.8，约为带宽的 2.2 倍，与附件约 2–2.5 倍一致；Learn 弹框继续复用同一 MapRippleHalo。第 9 条：iOS 知识包详情整页滚动底部留白由 104 增至 128，与 Android 外层滚动底部 128 对齐。Android 编译通过；单测 285 个中 11 个失败，与上一轮基线一致；iOS Swift 编译链接通过，xcodebuild 仍停在仓内既有的 Copy environments.json 脚本。未推送、未合 main、未打包部署。

Oneshot：九条同属知识包详情一页验收抛光，跨层但单一交付目标。基线 origin/main `c95c32e47d9ac45ad179f6c49cb2e987453072a7`。

## Plan Change Log

| Date | Change |
|------|--------|
| 2026-12-19 | Created oneshot plan for pack-detail nine acceptance fixes. |

## Verification

- Android unit tests: `cd apps/android && ./gradlew testDebugUnitTest`（已知基线约 10 失败，不新增本改相关失败）
- Android compile: `./gradlew :app:compileDebugKotlin`
- iOS: `xcodebuild -scheme Qlutch -destination 'platform=iOS Simulator,name=iPhone 16' build` when feasible; otherwise Swift syntax review
- Confirm main checkout Gizmo md5 unchanged; no push
