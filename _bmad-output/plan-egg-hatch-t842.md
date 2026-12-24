---
title: '开蛋流程按第一稿（图鉴 / 开蛋 / 孵出 / 收录 / 详情 / 音效）'
type: feature
ticket: ''
created: '2026-12-24'
status: built
baseline_revision: '218a95f94cfcf4c46862d9cdad557c73ef504905'
route: oneshot
route_source: pinned
risk: medium
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/arch-spine-social-currency/arch-spine-social-currency.md
  - _bmad-output/plan-quiz-rewards-t839-2.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 答题奖励分支已有今日蛋持有与孵化题进度，但没有开蛋交互、孵出结果、怪物图鉴/详情与音效；首页恐龙蛋芯片仍进今日蛋页，不符合开蛋确认稿「进怪物图鉴」。

**Approach:** 在 cursor/egg-hatch-t842 / 218a95f 上按变更条与第一稿 deliver-v2 实现 Android/iOS 开蛋全流程与服务端孵出写图鉴；首页芯片改图鉴；今日蛋页保留给获蛋回合结束入口。鸿蒙不做。不合 main、不推送、不部署；另打 Android APK 供真机。

</frozen-after-approval>

## Code Map

- services/api/internal/knowledge/practice_model.go — economyWallet 增 Monsters / Equipped / FeedInventory / EquipSlots
- services/api/internal/knowledge/monster_catalog.go (new) — 30 pets
- services/api/internal/knowledge/egg_hatch.go (new) + egg_hatch_test.go
- services/api/internal/knowledge/practice_economy.go + http.go — GET /v1/economy/monsters, POST /v1/economy/egg/hatch
- Android/iOS pages and assets per deliver-v2; LiveHome chip -> dex; MonsterEggPage kept for grant round

## Tasks

1. [ ] Assets copy (egg shells, sounds, 30 pets)
2. [ ] Server hatch/monsters + unit tests
3. [ ] Android pages + chip nav
4. [ ] iOS pages
5. [ ] Sounds per trigger table
6. [ ] Compile/tests + APK (version not committed)

## Verification

- go test ./internal/knowledge/ -count=1
- Android compile + unit tests
- iOS unsigned generic build
- APK aapt version check

## Implementation Notes

- Ready when holding and progress>=need; newbie 2-round exception not this round
- Tap progress client-only; close before 100% keeps egg
- Retreat after 1s idle, 1/3 per second
- Odd xp_bonus, even streak_xp; feed 0; slots 2; rarity common
- Full hatch on device needs deploy of new APIs — do not self-deploy

## Open Questions

_None_


## Review Triage Log

- quick: 未部署时客户端 monsters/hatch 失败回落本地目录与本地随机孵出；真机完整开蛋需部署本分支 API
- quick: egg-tap 保留不播；跨档 crack/break；回退满 1s 后每秒减 1/3
- quick: 首页芯片进图鉴；今日蛋页保留给获蛋回合
- quick: 新手蛋 2 轮次例外未实现（变更条允许）

## Plan Change Log

- 2026-12-24：实现开蛋流程 Android/iOS + 服务端；BMAD oneshot + quick review。

## 修复 · 回退连续退到 0（2026-12-24，产品经理PRD 核对）

- 问题：iOS scheduleRetreat 空闲 1 秒后只退 1/3 即停；Android 回退效果以 progress 为 key 且动画中写 progress，导致每退一点就取消并重新等 1 秒，且目标只是 start - 1/3；另有 LaunchedEffect(progress) snapTo 打断匀速动画。
- 修复 iOS：满 1 秒空闲后按经过时间连续匀速退到 0（每秒 1/3），再点、取消或进入完成流程才停；到 100% 不再安排回退。
- 修复 Android：回退效果只以 tapSeq（每次点击递增）为 key，满 1 秒后 ring 从当前值按每秒 1/3 匀速退到 0；移除 progress 触发的 snapTo，改为点击时 0.2s 推进；打断回退时从环当前值 +1/3。
- 保持：跨档边界才退档并播对应 stepback 音；回退过程播 egg-ring-retreat；回到 0 提示恢复「点击恐龙蛋来打开它」。
- 验证：Android compileDebugKotlin + EggHatchRulesTest(4) + PublicRewardCardComboTest(7) 通过；iOS unsigned generic build 成功。服务端未改。

## 换图 · 破碎蛋壳改为 deliver-v8-t842e（2026-12-24）

- 只替换两端的 egg-crack-1/2/3.png（轻度、更重、最重），来源 deliver-v8-t842e 透明底三张；完整蛋 egg-intact.png 不变。
- 规则、音效、页面、服务端未改。
