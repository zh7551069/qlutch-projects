---
title: '优化知识地图与题卡提示词，并打通目标题卡数'
type: bugfix
ticket: ''
created: '2026-12-20'
status: built
baseline_revision: '025e473c9b5434e0be10cb38b50c73612292c088'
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

**Problem:** 拍照导入后知识地图把材料切得过碎（年代/页码式 chapter 被当成知识点且题卡为 0），题卡也偏多；客户端「目标题卡数」开了 10 却生成 70+ 张，因为设置只留在 UI、生成接口发空 body，服务端固定每个 point 最多 3 张。

**Approach:** 收紧 S01/S02 默认提示词并让 EffectiveS01 替换库里遗留短模板；服务端与客户端打通 target_cards 作为整包题卡预算。

</frozen-after-approval>

## Implementation Notes

oneshot：评估已完成（pack_db246d…，3 材料 / 44 节点 / 75 题卡；S02 运行时已用 DefaultS02，S01 仍叠加遗留短模板；targetCards 未入请求）。直接实现提示词与题量上限贯通。

