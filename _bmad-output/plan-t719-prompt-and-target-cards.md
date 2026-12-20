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
- 上限写入生成请求，并作为整包剩余上限（target_cards 减去已有题卡）告诉模型，不是每个知识点的配额；已去掉按剩余点数平均分配。
- 有上限时也先让每个待出题知识点都出题，不因数量跳过；全部出完后若整包总数超过上限，在整包层面裁剪：上限不少于有题的知识点数时，每个有题的知识点至少留 1 张，再从题多的知识点去掉多余题；本次新生成的题先于原有题被去掉。
- 上限小于知识点数时无法每个知识点都有题：按生成顺序（原有题的知识点优先）保留上限数量的知识点各 1 张，其余知识点不留题，并写 warn 日志。
- 无上限时不截断、不因数量跳过知识点。
- S01 提示词中的 invent 改为「自行编造」。
- 去掉每点固定最多 3 张的出题策略。
- S02 恢复 option_id 与输出前自检；S01 强调不遗漏/不乱加，覆盖图片/PDF/视频/文本。
- 架构仍是按材料/片段分别 S01、按 point 分别 S02；整包一次摘要需另议。


## Plan Change Log

