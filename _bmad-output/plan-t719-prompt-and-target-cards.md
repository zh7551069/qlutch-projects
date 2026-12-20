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

oneshot（t719/t720/t721）：
- 题卡数量由模型按知识点复杂程度与材料密度决定；人手 target_cards 为整包上限。
- 上限写入生成请求并作为模型题量提示；服务端仅做不超过上限的兜底 trim，并按剩余点数做公平 hint；预算耗尽后后续 point 不再出新题（可能漏覆盖，见回报）。
- 去掉每点固定最多 3 张的出题策略。
- S02 恢复 option_id 与输出前自检；S01 强调不遗漏/不乱加，覆盖图片/PDF/视频/文本。
- 架构仍是按材料/片段分别 S01、按 point 分别 S02；整包一次摘要需另议。


## Plan Change Log

