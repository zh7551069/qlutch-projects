---
title: '连胜提醒页小松鼠占位换成单手起跳动画'
type: change
ticket: ''
created: '2026-12-26'
status: draft
baseline_revision: 'bf792a5c44f0a6980e59405070c3563a1af7a753'
route: full
route_source: pinned
risk: low
review: product
review_source: 产品经理PRD
lenses_ran: ['product']
review_loop_iteration: 0
context: []
---

<!--
本计划只规划这一条变更。产品经理核对通过之前不改动画代码，也不提交本文件。核对通过后先把本计划单独提交，再改动画代码。计划和第一笔动画代码不能在同一次提交。
不改已单独提交的计划 _bmad-output/plan-streak-reminder-calendar.md 正文。原计划里「连胜提醒页只做静态页，不做动画」由变更条覆盖，只覆盖提醒页中间的小松鼠。
status 保持 draft。review 留空，评审结论由产品经理核对后填写，全栈不自己填。
变更条：/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/变更条 · 连胜提醒页小松鼠占位换成单手起跳动画（v0.1.0 · 2026-12-26）.md
辉 2026-12-26 13:19 Asia/Shanghai 原文：「刚才设计师做了小松鼠单手起跳的动画，让全栈放到连胜打卡日历半弹框里，位置就放在figma稿的小松鼠占位的图片」。
辉 2026-12-26 13:21 Asia/Shanghai 确认：「放到连胜提醒页，替换 Figma 稿上的小松鼠占位」。
范围只做 Android 和 iOS，不做鸿蒙。
-->

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 连胜提醒页中间现在是静态小松鼠占位。设计师已交出小松鼠单手起跳动画。辉确认这段动画放到连胜提醒页，替换 Figma 稿上的小松鼠占位，不放到连胜打卡日历半弹框。

**Approach:** 只替换两端连胜提醒页中间那张 220×280 的静态小松鼠。换成 anim-skill-r1-20261226 的透明底单手起跳，循环播放。提醒页的出现条件、其余布局、分享和继续的离开方式都不改。日历半弹框不加这段动画。

</frozen-after-approval>

## Boundaries & Constraints

- 只改连胜提醒页中间的小松鼠占位。Android 在 `StreakReminderPage.kt`，iOS 在 `StreakReminderPage.swift`。
- 位置在等级名下面、星期条上面。显示区域 220×280。背景透明，不挡住标题、等级名和星期条。
- 动画用 `/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/任务过程/连胜提醒页-20261226/anim-skill-r1-20261226/`。不恢复已删除的 anim-r4，不用 anim-jump1 到 anim-jump6。
- 同目录透明底成片是 `streak-jump-2s-alpha.webm`（VP9，1080×1920，25fps，2 秒）和 `streak-jump-2s-alpha.mov`（ProRes 4444，带透明通道，50 帧）。同目录 `frames/frame-001.png` 到 `frame-050.png` 是这套成片的透明帧，1080×1920。
- 播放用这 50 张透明帧，按 25fps、2 秒一轮循环。不用预览 gif 和预览 mp4，这两份不是透明底成片。不用系统视频播放器直接播 webm 或 mov，避免透明通道丢失后出现底色。
- 离开提醒页时停止播放。再次进入时从第一帧重新循环。
- 不改日历半弹框，不加小松鼠，不加这段动画。
- 不改提醒页出现条件、标题天数、等级、星期条、分享入口和继续的去向。
- 不改原计划正文。不合并、不部署、不打包。
- 分享箭头和日历手柄是另一处按钮修正，不写进本条动画代码。

## 用户路径

1. 答题完成页点「继续」，这一轮已做完，并且这一次正好达到连胜等级升级。
   - 前置：已登录，这一轮结束时满足提醒页条件。若这一轮掉了今日蛋，先出现怪兽蛋页，蛋页继续或关闭后再判断提醒页。
   - 请求：沿用现有连胜数据请求。本条不新增请求。
   - 成功：进入整页连胜提醒页。标题、等级火焰和中文名仍在上面。等级名下面、星期条上面，原来的静态小松鼠换成单手起跳动画，区域 220×280，背景透明，循环播放。底部仍是「分享连胜」和「继续」。
   - 失败：连胜数据请求失败时仍按原口径，用户看不到提醒页，按原来的继续离开。不会单独为动画失败改离开方式。动画资源若无法解码，这一块保持空白透明，不退回静态小松鼠，也不改成别的动画。

2. 分步课程最后一屏点「继续」，这一轮已做完，并且这一次正好达到连胜等级升级。
   - 前置与请求同路径 1。
   - 成功：进入同一张连胜提醒页，中间同样是这段循环动画。
   - 失败：同路径 1，不出现提醒页时回到首页第一个底部 Tab。

3. 提醒页点「继续」或离开。
   - 从答题完成页进来的，继续后回到知识包详情。从分步课程进来的，继续后回到首页。
   - 离开后动画停止。

4. 答题完成或分步课程结束，但不满足提醒页条件。
   - 不进入提醒页，因此看不到这段动画。离开方式保持原样。

5. 首页顶部火焰打开连胜打卡日历半弹框。
   - 日历半弹框不出现小松鼠，也不出现这段动画。
   - 日历加载失败仍按原口径：有缓存用上次缓存，第一次没有缓存时提示「网络异常，请重试」。

6. 未登录。
   - 仍去注册登录页，不进入提醒页，不播放这段动画。

## Code Map

- Android 提醒页：`apps/android/app/src/main/java/cn/com/qlutch/app/ui/StreakReminderPage.kt`，现在中间是 `R.drawable.streak_squirrel`，宽 220、高 280。
- iOS 提醒页：`apps/ios/Qlutch/UI/StreakReminderPage.swift`，现在中间是 `Image("streak_squirrel")`，宽 220、高 280。
- 动画源：`anim-skill-r1-20261226/frames/frame-001.png` 至 `frame-050.png`。
- 不改：`StreakCalendarSheet.kt`、`StreakCalendarSheet.swift`。

## Tasks & Acceptance

- [ ] Android 提醒页用 anim-skill-r1-20261226 的 50 张透明帧替换静态小松鼠，循环播放，区域 220×280。
- [ ] iOS 提醒页做同样替换。
- [ ] 日历半弹框保持没有这段动画。
- [ ] 编译通过。不做界面自测，不叫测试专家。

验收：

1. 连胜提醒页中间不再显示静态小松鼠，改为这段单手起跳动画，循环播放。
2. 动画在等级名下面、星期条上面，显示区域 220×280，背景透明。
3. 连胜打卡日历半弹框不出现这段动画。
4. 用的是 anim-skill-r1-20261226，不是 anim-r4，也不是 anim-jump1 到 anim-jump6。

## Open Questions

无。放置位置已由辉 13:21 确认在连胜提醒页。

## Review

- 2026-12-26 13:40 Asia/Shanghai · 产品经理PRD 评审，针对代码提交 `333224fc8cc46045ea2f5e29cc429edf156f9d74` 与测试修复 `f2ff5d0ecc70176cf8bf2daa58edc33dbd84ff55`。不是全栈自己对照。
- 结论：通过。
- 顺序：动画计划提交 `0d739c6241bc99363bbd13a7615ee68e3873d108` 的父提交是 `7e989616bfd08540aea8a820cc67699f36da459e`，只含本计划，md5 `a861180f7e7226327802604b4dde03a3`。动画代码 `072aec62` 的父提交是这份计划。
- 改动：两端连胜提醒页中间的静态小松鼠换成 anim-skill-r1-20261226 的 frame-001 到 frame-050，25fps 循环，区域 220×280，背景透明。50 帧按同一范围 x 66 到 869、y 177 到 1466 裁掉透明边后再放进该区域。离开停止，再进入从第一帧开始。日历半弹框没有这段动画。
- 核对：两端入库帧与源帧一致。iOS 裁切原点为左上，裁切结果与源帧左上裁切一致。Android 单元测试 352 个，失败 0。未做界面自测。
- 必改：无。
- 建议：无。
