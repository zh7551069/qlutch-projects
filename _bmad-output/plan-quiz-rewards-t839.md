---
title: '答题页刷题奖励（Android / iOS）'
type: feature
ticket: ''
created: '2026-12-23'
status: built
baseline_revision: 'e371897bf61044eed1664ce50324e983601e6fe7'
route: oneshot
route_source: pinned
risk: medium
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/arch-spine-social-currency/arch-spine-social-currency.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 答题页刷题奖励判定与展示仍沿用旧阶梯（2 连 1.5x、3 连 2x、黄心单独出卡、连命中正文带「+1 天」），且缺今日蛋出卡、答错计入连胜题量、黄心叠卡等已确认口径。

**Approach:** 在同一条 practice answer 结算路径上改服务端判定（连胜计数、今日蛋掉落、黄心条件与可配置数值），并改 Android/iOS 公共奖励卡组装与插画；倍率只放大 XP。不合 main、不部署、不打包。

</frozen-after-approval>

## Code Map

- `services/api/internal/knowledge/practice_answers.go` -- judge/reveal 结算
- `services/api/internal/knowledge/check_in_streak.go` -- 连胜按答过计数
- `services/api/internal/knowledge/practice_model.go` -- wallet 今日蛋字段与默认值入口
- `services/api/internal/knowledge/practice_reward_config.go` -- 可配置奖励数值
- `services/api/internal/knowledge/catch_of_day.go` -- 今日蛋出现规则
- `services/api/internal/config/config.go` -- env 覆盖
- `apps/android/.../PublicRewardCard.kt` + tests -- 阶梯/优先级/黄心叠卡
- `apps/ios/.../PublicRewardCard.swift` -- 同上
- `PracticeFlow` Android/iOS + assets octopus/demon/dino-egg

## Tasks & Acceptance

**Execution:**
- [x] Server config + streak answered + egg + yellow
- [x] Android/iOS factory + flow + assets + tests
- [x] Compile and unit tests

**Acceptance Criteria:**
- WHEN combo hits 3/5/10/15/20/25/30/35, show N连命中 with XP-only multipliers 1.5/2/2.5/3/3.5/4/4.5/5x
- WHEN yellow drops with a reward card, yellow header + yellow spray on that card; no standalone yellow card
- WHEN egg drops, dinosaur egg card with 「+1 颗」; priority egg > combo > check-in
- WHEN wrong or reveal, count toward daily streak questions

## Verification

- `cd services/api && go test ./internal/knowledge/ -count=1`
- `cd apps/android && ./gradlew :app:testDebugUnitTest --tests cn.com.qlutch.app.ui.PublicRewardCardComboTest`
- `cd apps/android && ./gradlew :app:compileDebugKotlin`

## Implementation Notes

Oneshot；服务端改动仅限 practice 结算同路径。

## Plan Change Log

- 2026-12-23：创建计划，baseline e371897bf61044eed1664ce50324e983601e6fe7

## Implementation Notes

- 服务端：`practice_reward_config.go` 集中 XP/金币/黄心上限/今日蛋题阈/连对阶梯；`QLUTCH_PRACTICE_*` env 可覆盖；`LoadPracticeRewardConfigFromEnv` 在 api main 启动时加载。
- 连胜：`noteQuestionForStreak` 由答对/首错结算/点「答案」调用，答过错计入当天题量。
- 今日蛋：`catch_of_day.go` 首蛋 1 题、之后可配置 N 题（默认 5）、日上限 1、未孵化挡蛋、跨日进度清零；`rewards_flags.egg_dropped`。
- 黄心：配置上限；免费用户 stub（AD-5 前全员免费）；p≈1/(focus+1) 用稳定 hash；客户端叠卡不再单独「黄心奖励！」。
- 客户端：去掉 2 连；3→1.5x…35→5x；插画 octopus/demon/dino-egg；出卡优先级蛋>连命中>打卡；连命中正文空；黄心叠卡只播黄心抛洒。
- 未接：快答/困难轮 XP（answer body 无单题耗时）；今日蛋后管页面（现为 env）；新手蛋 2 轮孵化与怪物/精华发放（仅掉落与挡蛋+进度字段骨架）。

## Review Triage Log

- quick: 快答/困难轮 XP 未接入 — verdict defer（既有契约无单题耗时字段；非本 diff 引入的回归）
- quick: 今日蛋阈无后管 UI，仅 env — verdict defer（范围钉 Android/iOS；数值已可配置）
- quick: 孵化完成/怪物未做完 — verdict defer（提示词出卡与出现规则已覆盖；孵化属后续）
- quick: 客户端阶梯/黄心叠卡/今日蛋出卡 — checked against factory+tests，无高/中缺陷需 patch
