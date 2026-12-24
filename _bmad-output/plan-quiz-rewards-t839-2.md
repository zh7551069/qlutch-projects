---
title: '答题页刷题奖励补齐（今日蛋页 / 后管题数 / 答对出卡 / 同题一次）'
type: feature
ticket: ''
created: '2026-12-24'
status: built
baseline_revision: '3d53fcf18e6a46ee6f915a9a5cbf8db091e623ff'
route: oneshot
route_source: pinned
risk: medium
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/arch-spine-social-currency/arch-spine-social-currency.md
  - _bmad-output/plan-quiz-rewards-t839.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 上一轮本地提交已落地连对阶梯、今日蛋掉落、黄心叠卡与奖励卡优先级，但仍缺今日蛋页面两个入口、今日蛋题数后管配置、奖励卡仅答对出现、以及同一题只计一次当天连胜题量与今日蛋进度。

**Approach:** 在既有 `cursor/quiz-rewards-t839` / `3d53fcf` 上补服务端同题去重与后管可配题阈、扩展钱包读取蛋进度、Android/iOS 加今日蛋页并在顶栏芯片与获蛋回合结束两处进入；答错与点「答案」不出奖励卡。开蛋与挡蛋放开不做。

</frozen-after-approval>

## Code Map

- `services/api/internal/knowledge/practice_answers.go` — 答对/答错/点「答案」结算；同题去重后才调用 `noteQuestionForStreak` / `noteAnsweredForCatch` / `noteHatchProgress`
- `services/api/internal/knowledge/practice_model.go` — `cardRuntime` 增加已计入日题标志（如 `CountedForDay`）
- `services/api/internal/knowledge/catch_of_day.go` / `catch_of_day_test.go` — 保持挡蛋；补同题相关测试如需要
- `services/api/internal/knowledge/practice_reward_config.go` — 继续作为运行时配置；后管写入后 `SetPracticeRewardConfig`
- `services/api/internal/knowledge/schema.sql` + store — 新增 `practice_reward_settings`（或等价）持久化 `egg_questions_after_first`
- `services/api/internal/knowledge/practice_reward_admin.go`（新）— `GET/PUT /v1/admin/practice-reward-config`，挂到 `server.go` 与 PromptAdmin 同级
- `services/api/internal/knowledge/practice_economy.go` `GetWallet` — 返回 catch egg 进度字段供今日蛋页
- `apps/admin/src/pages/PracticeRewardSettings.tsx`（新）+ `nav.ts` + `App.tsx` — 后管页改「今日蛋之后每天题数」
- `apps/android/.../PublicRewardCard.kt` / `PracticeFlow.kt` — 仅 `answer.correct` 时组装奖励卡；获蛋回合结束后进今日蛋页
- `apps/android/.../LiveHomePage.kt` + 新 `MonsterEggPage` — 顶栏 Egg 芯片进入今日蛋页
- `apps/ios/Qlutch/UI/PublicRewardCard.swift` / `Home/PracticeFlow.swift` — 同上
- `apps/ios/Qlutch/Shell/LiveHomePage.swift` + 新 Monster egg 页 — 同上
- 复用插画 `dino-egg.png`；文案按参考图英文（You found a / Monster egg / Keep going! / Answer N more… / Continue）

## Tasks

1. 服务端：`cardRuntime.CountedForDay`；首次答错/首答对/首次 reveal 才计连胜与今日蛋进度；重试答对或答错后再 reveal 不计。
2. 服务端：后管配置表 + Admin API + 启动加载覆盖 env；默认仍为 5。
3. 服务端：`GetWallet` 暴露 `catch_egg_state/progress/need/rarity`（holding 时）。
4. Admin：新页面可读写 `egg_questions_after_first`。
5. Android/iOS：奖励卡仅答对出现（含今日蛋卡）。
6. Android/iOS：今日蛋页面（对照参考图）+ 顶栏芯片入口 + 本回合 `egg_dropped` 且回合结束后入口。
7. 单元测试：同题去重、后管配置、客户端正确才出卡；go test / Android 相关 test / iOS compile。

## Verification

- `cd services/api && go test ./internal/knowledge/ -count=1`
- Android：`PublicRewardCardComboTest` 及相关编译
- iOS：unsigned generic build

## Implementation Notes

- 同题去重：`cardRuntime.CountedForDay`；首次答对/首次答错结算/首次 reveal 才计连胜与今日蛋进度。
- 后管：`practice_reward_settings` + `GET/PUT /v1/admin/practice-reward-config` + 后管页「刷题奖励配置」；启动 env 后再加载 DB。
- 钱包：`GetWallet` 返回 catch_egg_*；首页顶栏 Egg 芯片拉钱包进今日蛋页。
- 今日蛋页：Android `MonsterEggPage.kt` / iOS `MonsterEggPage.swift`，文案按参考图英文；获蛋回合完成页 Continue/关闭进该页。
- 奖励卡：Android/iOS 仅 `answer.correct` 出卡；答错或点「答案」即使掉蛋也不出卡。
- 开蛋/挡蛋放开/快答困难轮：未做。

## Review Triage Log

- quick: 多实例 API 内存配置需各自收到 PUT 或重启才一致 — verdict defer（与现有后管提示词热加载同型运维缺口，非本轮回归）
- quick: 获蛋当回合客户端 remaining 默认写 10，与服务端 CatchEggNeed 一致；首页入口读钱包 — checked
- quick: 同题去重、仅答对出卡、挡蛋保持、后管题数 — checked against answers/admin/client，无高/中缺陷需 patch

## Plan Change Log

- 2026-12-24：本轮补齐计划；上一轮 plan-quiz-rewards-t839.md 保留。

## Implementation Notes

- 2026-12-24 复核补漏：点「答案」也可能让今日蛋出现。Android `onReveal` 与 iOS `reveal`（新增 `PracticeRemote.revealBundle` 带回 `rewards_flags`）在 reveal 成功且 `rewards.eggDropped` 时置 `sessionEggDropped`，本轮完成后完成页 Continue 与关闭进入今日蛋页。reveal 仍不出奖励卡。
- 答错 judge 路径两端原本已在 `answer.correct` 判断之外读取 `eggDropped`，无需改。advance 服务端固定 `egg_dropped=false`，蛋只在 judge/reveal 回包里出现，故 advance 不必再读。

## Review Triage Log

- quick（复核补漏）: reveal 未记录获蛋 — 已修复（两端 reveal 读 eggDropped）
- quick（复核补漏）: 答错 judge 是否漏记 — false，两端 judge 在正确判断之外已记录
- quick（复核补漏）: 点「答案」后出奖励卡 — false，reveal 处理不组装奖励卡
