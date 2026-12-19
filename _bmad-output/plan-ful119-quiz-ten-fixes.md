---
title: '答题页十条验收修复'
type: bugfix
ticket: ''
created: '2026-12-19'
status: built
baseline_revision: '8dbb110270b3eac792906b9d0f6cbe1ddf4fbf0b'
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

**Problem:** 辉验收答题页提出十条 UI/交互修复。

**Approach:** 在本地 8dbb1102 上改 Android/iOS PracticeFlow 及相关音效/规则/hint 服务端；第10条缺产品颜色时如实留缺口。

</frozen-after-approval>

## Implementation Notes



## Implementation Notes
- Android/iOS 答题页十条本地修复；服务端 hint 排除扩到全部题型；multi_partial 音效入仓。
- 第10条附件3图标已接，颜色暂用附件样例；完整状态字段与定稿颜色仍待产品。
- Star/Edit/Delete 仅 UI；鸿蒙无答题页。

## Verification
- Android compileDebugKotlin OK；iOS xcodebuild generic/platform=iOS OK
- Unit tests: 既有失败基线 + PracticeRulesTest 已随题型前缀剥离更新
