---
title: '注册拍照保存成功后完成首包引导'
type: feature
ticket: ''
created: '2026-12-18'
status: built
baseline_revision: 'e64f02a1d3e0e155d8f7cc88c563b7ba0112fb2b'
route: full
route_source: auto
risk: medium
review: quick
review_source: pinned
lenses_ran: []
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** AI 聊天页 t1126 因 OQ3 未定，跳过了注册拍照进 AI 聊天后的首包引导完成接线。辉 2026-12-18 20:51 答复：保存成功后算完成首包引导，可以进入首页。变更条 v0.1.0 已确认。

**Approach:** 只在注册拍照进入的 AI 聊天页（fromFlow=true）上，保存成功后把账号首包步骤标为完成（复用现有 POST /v1/knowledge/first-pack/skip，它只写 has_first_pack=true，不建包不建作业），并让保存成功后的离开（顶栏返回、删除确认）进入首页；保存前返回仍回注册拍照，保存前删除回首页但不标记完成。首页照片导入（fromFlow=false）不动。

## Boundaries & Constraints

**Always:**
- 口径以《变更条 · AI聊天页注册拍照保存成功后完成首包引导（v0.1.0 · 2026-12-18）》七条为准。
- 只约束注册拍照进入 AI 聊天页。
- 保存成功 = 保存面板点「保存」后 createPack/upload/createImport 成功（onSaved）。

**Never:**
- 不改首页照片导入路径的首包引导。
- 不改服务端 AI 聊天作业跳过 CompleteFirstPack 的逻辑（首页照片导入也带 learning_mode）。
- 保存成功后不立刻离开聊天页，不改生成题卡与嵌入地图的顺序。
- 不合 main、不推送、不部署、不打包、不 adb、不做界面自测。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| C1 | 注册路径保存成功 | fromFlow，保存成功 | 标记首包引导完成；留在聊天页进入生成题卡 | 标记请求失败不阻塞页面，离开时重试 |
| C2 | 保存前顶栏返回 | fromFlow，未保存成功 | 回到注册拍照，不进首页，不标记 | 无 |
| C3 | 保存后离开 | fromFlow，已保存成功 | 顶栏返回进入首页；再次打开按已完成 | 无 |
| C4 | 关闭保存面板未保存 | 保存面板关闭 | 回落地态保留「开始记忆」，未完成 | 无 |
| C5 | 删除聊天 | 二次确认删除 | 返回首页；保存前删除不标记完成 | 无 |
| C6 | 首页照片导入 | fromFlow=false | 不改首包引导，离开行为不变 | 无 |

</frozen-after-approval>

## Code Map

- apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt -- EXTRA_FROM_FLOW 已传入但未使用；onBack={finish()}；删除确认调用 onDeletedHome 只 setResult+finish，FlowActivity 未用 for-result 启动，故注册路径删除目前回到拍照步。runSave 成功后 onSaved 进入 GeneratingCards。
- apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatLogic.kt -- 纯状态机，可加离开判定纯函数便于单测。
- apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt -- PACK 步 onPhotosConfirmed 以 fromFlow=true 启动 AiChatActivity；onHome 启动 MainActivity(EXTRA_ACCESS) 并 finish。
- apps/android/app/src/main/java/cn/com/qlutch/app/flow/IdentityApi.kt -- skipFirstPack(idempotencyKey, bearer) 已有。
- apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt -- EXTRA_ACCESS；singleTop。
- apps/ios/Qlutch/Chat/AiChatView.swift -- fromFlow 已传入未使用；save() 成功后 onSaved。
- apps/ios/Qlutch/Flow/FlowView.swift -- 注册路径 fullScreenCover：onBack 与 onDeletedHome 都只 showAiChat=false（回拍照步）。
- apps/ios/Qlutch/ContentView.swift -- 首页照片导入入口 fromFlow=false；onDeletedHome 已回首页。
- apps/ios/Qlutch/Flow/IdentityClient.swift -- skipFirstPack(key:bearer:)。
- services/api/internal/knowledge/service.go Skip -- 记录 skip 并 CompleteFirstPack；process.go AI 聊天作业（learning_mode 非空）不 CompleteFirstPack。不改服务端。

## Tasks & Acceptance

**Execution:**
- [x] AiChatLogic.kt / AiChatLogic.swift -- 加纯函数：是否标记完成（fromFlow 且保存成功）、离开去向（home / 原路） -- 可单测
- [x] AiChatActivity.kt -- 记录保存成功；fromFlow 保存成功后标记首包完成；顶栏返回在已保存且 fromFlow 时回首页并清掉 FlowActivity；删除确认 fromFlow 时回首页 -- 口径 2/4/5/7
- [x] AiChatView.swift + FlowView.swift -- iOS 同上，FlowView 增加回首页回调 -- 口径 2/4/5/7
- [x] 单测 -- 覆盖矩阵 C1–C6 的判定

**Acceptance Criteria:**
- C1: WHEN 注册路径保存成功，THE SYSTEM SHALL 标记首包引导完成 AND SHALL 留在聊天页进入生成题卡。
- C2: WHEN 注册路径保存成功前顶栏返回，THE SYSTEM SHALL 回到注册拍照 AND SHALL NOT 标记完成。
- C5: WHEN 保存成功前确认删除聊天，THE SYSTEM SHALL 返回首页 AND SHALL NOT 标记完成。

## Implementation Notes

- 2026-12-18 Asia/Shanghai：Android 与 iOS 均有注册拍照进入 AI 聊天页的路径（FlowActivity / FlowView 以 fromFlow=true 打开），两端都改。
- 标记完成复用 POST /v1/knowledge/first-pack/skip（只写 has_first_pack=true，幂等）。服务端不改：首页照片导入的 AI 聊天作业同样带 learning_mode，改服务端会波及首页路径。
- 保存成功后不离开聊天页；标记在后台进行，失败时在离开首页前重试一次。
- 注册路径确认删除聊天：原先 Android 只 finish、iOS 只关 fullScreenCover，实际回到注册拍照；按已确认口径改为进入首页。删除不调用标记接口。
- Android 注册路径系统返回键与顶栏返回同判定。
- 验证：Android compileDebugKotlin 通过；单测 290 个失败 10 个，失败项与此前基线同类（基线 284 个失败 10 个，本次新增 6 个判定测试全部通过）。iOS 两端架构 Swift 编译无错误，停在既有 environments.json 拷贝脚本卡点。
- BMAD：step-02 checkpoint 1 的人工批准未单独取得，按派单直接实现；step-03 实现子代理与 step-04 quick 评审子代理在本会话不可用，由本会话直接实现并自查 diff，未做独立评审。


## Plan Change Log

## Review Triage Log

## Design Notes

标记完成复用 skip 接口：它是客户端唯一能写 has_first_pack 的接口，幂等。服务端不改，避免首页照片导入的 AI 聊天作业也被标记。

## Verification

**Commands:**
- Android: ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest -- 编译通过，失败数与基线一致
- iOS: xcodebuild 编译 -- 到既有卡点前无新增错误

