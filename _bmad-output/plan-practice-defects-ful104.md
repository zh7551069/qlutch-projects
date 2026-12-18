# Plan: 刷题连对倍数、详情跳转与动画缺陷

**Status:** built
**Route:** oneshot
**Baseline:** origin/main 4d6dbbc6e513238437801c39886c0f266d70e403

## Goal
按辉 2026-12-18 10:44 验收四条缺陷修复：连对倍率胶囊间距与 ×N 文案；知识包详情勿自动进答题；完成页环/紫勾旋转加快一倍且彩纸在环透明度 0 时开播；靶心/黄心抛洒可见。

## Code Map
- `apps/android/.../ui/PublicRewardCard.kt` / `apps/ios/Qlutch/UI/PublicRewardCard.swift` — 倍率文案、胶囊与白卡间距、抛洒全屏
- `apps/android/.../MainActivity.kt` / `apps/ios/Qlutch/ContentView.swift` — openPack 清除残留 autoStart
- `apps/android/.../home/PracticeFlow.kt` / `apps/ios/Qlutch/Home/PracticeFlow.swift` — ResultAccuracyRing 旋转时长与彩纸时机
- 单测：`PublicRewardCardComboTest.kt` 等

## Tasks
- [x] 倍率：`2×`/`1.5×` → `×2`/`×1.5`；胶囊与白卡间距 = title top padding 14
- [x] openPack 进入详情时清除 autoStartPractice / openPointPickOnArrive；保留接着学与 PointPick 开始学习
- [x] 完成页：环 0→90 与紫勾 -90→0 各段由 1000ms 改为 500ms；ringAlpha 首次到 0 时 onStartSuccessCelebration
- [x] 抛洒：390×844 帧改 fullBleed（FillWidth），不再 220 方框
- [x] 更新本地公共组件文档（备份上一版）
- [x] 编译与单元测试；本地提交不推送

## Acceptance
- 连对卡倍率显示 ×1.5 / ×2，胶囊底边与白卡顶间距 14 设计 px
- 从我的知识包/普通 openPack 进详情停在地图，不自动开局；接着学仍直接答题；继续学习 PointPick「开始学习」仍直接答题
- 全对完成页旋转速度约为原 2 倍；彩纸在环透明度为 0 时开始
- 靶心/黄心抛洒全屏可见（资源已在 motions/bullseye 与 yellow-heart）
