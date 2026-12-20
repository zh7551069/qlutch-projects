---
title: '知识包首页空状态'
type: feature
ticket: ''
created: '2026-12-20'
status: built
baseline_revision: '6cba44973732bf6e720e7d79b30e521358e0039c'
route: full
route_source: auto
risk: low
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt
  - apps/ios/Qlutch/Shell/PackHomePage.swift
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 知识包首页「我的知识包」在没有知识包时是空白列表，缺少已确认预览里的空状态。

**Approach:** 仅在「我的知识包」成功读到空目录后，展示浅色圆底插画、标题「还没有知识包」和副文案「创建第一个知识包开始学习」。顶栏、页签、加号、底栏保持现状。仓库没有查看已归档入口，因此不加归档行。公共知识包空列表保持现状。

## Boundaries & Constraints

**Always:**
- 只改 Android 与 iOS。
- 空状态只在「我的知识包」成功得到空列表时出现；加载中走骨架，加载失败不显示空状态。
- 有知识包时列表保持原样。
- 尺寸按 390 稿面比例换算，空状态在页签下方剩余区域居中，不把预览绝对坐标写成唯一布局。
- 插画使用透明底翻开空白知识包，圆底按预览还原。

**Never:**
- 不改顶栏、页签、加号、底栏样式。
- 不把预览标注「未定稿·文案草稿」和归档说明小字做进 App。
- 不新做归档功能，不放点了没反应的「查看已归档的知识包」。
- 不把「还没有知识包 / 创建第一个」套到公共知识包页签。
- 不合 main，不部署，不打包，不做真机或模拟器界面自测。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| REQ-01 | 我的知识包为空 | 首次或缓存后成功读到空目录 | 显示圆底插画、标题、副文案 | 无错误 |
| REQ-02 | 我的知识包有数据 | 目录非空 | 仍显示原列表 | 无错误 |
| REQ-03 | 加载中 | initialLoading | 骨架屏，不显示空状态 | 无错误 |
| REQ-04 | 加载失败 | 我的目录请求失败且没有成功结果 | 不显示空状态 | 沿用现有失败提示 |
| REQ-05 | 公共知识包为空 | 公共页签且列表空 | 仍是筛选条加空白列表 | 无错误 |
| REQ-06 | 归档入口 | 仓库无已归档页面 | 空状态不含归档行 | 无错误 |

</frozen-after-approval>

## Code Map

- `apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt` -- 我的/公共页签、骨架、目录加载
- `apps/ios/Qlutch/Shell/PackHomePage.swift` -- 同上
- `apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt` -- PublicRaster 资源表
- `apps/ios/Qlutch/UI/PublicLibrary.swift` -- PublicRaster 资源表
- `apps/android/app/src/main/assets/public/` 与 `apps/ios/Qlutch/PublicAssets/` -- 公共插画目录
- `apps/android/app/src/test/java/cn/com/qlutch/app/ui/SkeletonScreenTest.kt` -- 锁住骨架分支原文
- 归档：仅有卡片菜单 `POST /v1/knowledge/packs/{id}/archive`，没有已归档列表页或入口
- 公共空列表：筛选条 + 无行，没有「还没有知识包」文案

## Tasks & Acceptance

**Execution:**
- [x] 放入透明底插画并登记 PublicRaster
- [x] Android / iOS 增加空状态规则与界面
- [x] 仅在我的知识包成功空目录时展示
- [x] 补单元测试覆盖出现条件、失败/加载、公共页签、无归档行

**Acceptance Criteria:**
- WHEN 「我的知识包」成功返回空列表，THE SYSTEM SHALL 显示确认预览中的空状态文案与插画
- WHEN 正在加载或我的目录读取失败，THE SYSTEM SHALL 不把该状态显示成空状态
- WHEN 公共知识包为空，THE SYSTEM SHALL 保持现有筛选条与空白列表

## Implementation Notes

- 2026-12-20：仓库只有归档动作 `POST /v1/knowledge/packs/{id}/archive`，没有已归档列表页或「查看已归档」入口，空状态不加归档行。
- 公共知识包空列表仍是筛选条加空白，没有套用「还没有知识包」。
- 我的目录只有成功读取后才把 `mineReady` 置真；失败不写空缓存，避免把失败当成空状态。
- Android 编译通过。相关单测通过。全量 Android 单测 299 个里 11 个失败，失败项不在本次改动文件。本环境没有 Xcode，iOS 未编译。

## Plan Change Log

## Review Triage Log

## Design Notes

预览在 390 宽上测得圆底约 156、色约 `#E9ECF6`，圆底到标题约 26，标题到副文案约 12。实现用这些稿面尺寸乘 `tabScale` / `PublicScale`，并把整组放在页签下方剩余高度里居中。现有公共 `EmptyState` 圆底 96、标题 28，和本预览不一致，不复用。

## Verification

**Commands:**
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests cn.com.qlutch.app.shell.PackHomeEmptyTest --tests cn.com.qlutch.app.ui.SkeletonScreenTest` -- expected: 编译通过，相关单测通过
- iOS：本环境无 Xcode 时做源码核对，不跑模拟器

**Manual checks (if no CLI):**
- 不跑真机或模拟器界面自测
