---
title: '聊天页按真实练习题卡进度生成，完成后再出地图'
type: bugfix
ticket: ''
created: '2026-12-20'
status: built
baseline_revision: '5a5574240f97e87bfc81b25b33271b2fe2a58b00'
route: full
route_source: auto
risk: high
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/arch-spine-social-currency/arch-spine-social-currency.md
  - docs/contracts/README.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** AI 聊天保存后，「已生成 N 张题卡」和最新名称来自导入作业 `progress_message` 里的预生成题干，`complete=1` 后立刻展示知识地图。练习题卡此时仍是 0 张。练习题卡生成是同步请求，结束才落库；客户端短超时断开后生成中止、不落库。

**Approach:** 练习题卡生成改为受理后后台继续，过程中落库并给出已生成张数和最新题干。聊天页等练习题卡成功后再展示地图。失败沿用「生成失败，请重试」。Android 与 iOS 行为一致。

**Success signal:** 保存后聊天页张数和最新名称随真实练习题卡增加；题卡未成功前不出现地图；成功后最新一条才出现地图；失败或断开不会装成完成。

## Boundaries & Constraints

**Always:**
- 只做 Android 和 iOS。模型调用只走 `Call` / `RunS01` / `RunS02`。
- 进度展示的是已保存的练习题卡，最新名称用该卡 `stem`。
- 练习题卡未成功时，聊天页停在「正在生成题卡」。
- 生成失败走现有失败卡和重试，不展示地图。
- 客户端断开或短超时不得中止已受理的生成，也不得因此不落库。
- 改 `packages/contracts/openapi.yaml` 后运行 `task gen`，不手改生成客户端。

**Never:**
- 不改鸿蒙。不改知识包详情页的地图展示。
- 不改 `ImportCamera`、`ImportSheet`、`PhotoQualityCompressor`。
- 不恢复或覆盖本地未推送的 iOS 修复。
- 不合 main、不部署、不打包。
- 不把 `knowledge_prefetch.stem` 继续当作聊天页题卡进度。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| C1 | 保存后生成中 | 导入地图已就绪，练习题卡未完成 | 停在生成题卡；张数和最新名称随已保存练习题卡更新 | 无 |
| C2 | 生成成功 | 练习题卡作业 `succeeded` | 最新一条消息展示知识地图 | 无 |
| C3 | 生成失败 | 练习题卡作业失败 | 失败卡「生成失败，请重试」，不展示地图 | 重试可再生成 |
| C4 | 客户端断开 | 生成请求被客户端或短超时掐断 | 服务端继续生成并落库 | 聊天页继续轮询，不装成完成 |
| C5 | 预生成先结束 | 导入作业已写 `complete=1`，练习题卡仍为 0 | 聊天页仍不展示地图 | 无 |

</frozen-after-approval>

## Code Map

- `apps/android/.../chat/AiChatActivity.kt` L301–336、L518–564 -- 轮询 `GET /v1/knowledge/jobs/{id}`，用 `progress_message` 更新张数；`complete=1` 后拉地图并 `onMapReady`。不调用练习题卡生成。
- `apps/android/.../chat/AiChatLogic.kt` `parseProgress` / `onProgress` / `isCardsComplete` -- 解析 `cards=` / `latest=` / `complete=1`。
- `apps/ios/Qlutch/Chat/AiChatView.swift` `pollIfNeeded`、`generationBlock`；`AiChatLogic.swift`；`AiChatSave.swift` -- 与 Android 相同。
- `services/api/internal/knowledge/process.go` `runPrefetch` / `markCardsComplete` -- 把预生成题干写入导入作业 `progress_message`。最多 2 个知识点。失败仍写 `complete=1`。
- `services/api/internal/knowledge/practice.go` `CreatePracticeGeneration` -- 同步生成全部节点后才 `SavePracticeGen`。作业直接 `succeeded`。`s.mu` 覆盖整段生成。请求 `ctx` 取消会使 `RunS02` 失败且不落库。
- `GET /v1/knowledge/packs/{pack_id}/practice-cards` -- 只读列表无 `stem`，`title` 固定「考点」，不能当最新名称来源。
- `packages/contracts/openapi.yaml` -- POST 已允许 202；作业状态已有 `accepted`/`running`；`PracticeCardGenerationJob` 无进度字段。GET `/v1/knowledge/practice-card-generation-jobs/{job_id}` 已存在。生成客户端已有 create/get。
- `schema.sql` `knowledge_practice_gen_jobs` -- 已有进行中唯一索引，实现未写入 `accepted`/`running`。
- `apps/android/.../home/PracticeRemote.kt` `generate` 读超时 8000ms，且要求 `status == succeeded`。`PackPage.kt` 打开详情时调用。
- `apps/ios/Qlutch/Home/PracticeFlow.swift` `generate` 同样要求 `succeeded`。`PackPage.swift` 打开时调用。
- 失败卡：`FAIL_GENERATE` / `failGenerate`，「生成失败，请重试」。
- 不改：详情页地图展示、鸿蒙、`ImportCamera` / `ImportSheet` / `PhotoQualityCompressor`。

## Tasks & Acceptance

**Execution:**
- [x] `packages/contracts/openapi.yaml` -- 给 `PracticeCardGenerationJob` 增加可选 `progress_message` -- 聊天页读取真实张数和最新题干
- [x] `task gen` -- 更新生成客户端 -- 不手改生成物
- [x] `schema.sql`、`store_postgres.go`、`practice_pg.go`、`practice_mem.go`、`store.go` -- 作业可更新进度并增量保存题卡 -- 生成中可查询
- [x] `practice.go`、`http.go` -- POST 受理后后台生成；请求取消不中止；按已保存题卡写 `cards=N|latest=STEM`；成功才 `succeeded`；失败写失败状态 -- 断开仍落库，进度来自练习题卡
- [x] `practice_flow_test.go` 及新增取消/进度测试 -- POST 后等到 `succeeded` 再开局；覆盖断开后仍落库、进度递增 -- 旧测试与新行为都能跑
- [x] Android `AiChatActivity.kt` / `AiChatLogic.kt` / 保存与网络辅助 -- 地图就绪后发起练习题卡生成并轮询作业；用作业进度刷新张数和名称；仅 `succeeded` 后展示地图 -- 对齐口径
- [x] iOS `AiChatView.swift` / `AiChatLogic.swift` / `AiChatSave.swift` -- 同上 -- 两端一致
- [x] Android `PracticeRemote.generate`、iOS `PracticeRemote.generate` -- POST 若返回进行中则轮询到终态 -- 避免详情页把 202 进行中当成失败；不改详情页地图展示
- [x] `AiChatLogicTest.kt` -- 覆盖：预生成 `complete=1` 不能单独让聊天页出地图；练习题卡成功才出地图；失败不出地图

**Acceptance Criteria:**
- C1: WHEN 保存后练习题卡仍在生成，THE SYSTEM SHALL 在聊天页刷新已保存练习题卡张数和最新一张题干 AND SHALL NOT 展示知识地图。
- C2: WHEN 练习题卡生成成功，THE SYSTEM SHALL 在消息列表最新一条展示知识地图。
- C3: WHEN 练习题卡生成失败，THE SYSTEM SHALL 展示「生成失败，请重试」 AND SHALL NOT 展示知识地图。
- C4: WHEN 生成请求被客户端断开，THE SYSTEM SHALL 继续生成并保存题卡。

## Implementation Notes

- 练习题卡生成改为受理后后台继续，过程中按节点落库，进度写在生成作业 `progress_message`。
- 聊天页等导入地图就绪后发起练习题卡生成，只在作业 `succeeded` 后展示地图。
- 详情页只改生成等待：202 进行中则轮询到终态；地图展示未改。
- `task gen` 会覆盖 iOS 生成客户端。为避免丢掉 main 上已有的 `ImportRequest.learning_mode`，契约补上该可选字段，并让 `IdentityClient` 显式传入 `nil`。
- 评审后补了：进程内恢复未完成作业、幂等重放返回当前作业状态、非进行中的 409 不再死循环、iOS 取消不误报失败。
- 验证：Go 测试通过；Android 编译通过，`AiChatLogicTest` 18 通过；全量 Android 单测 302 个中 11 个失败，与既有基线同类。iOS 无 xcodebuild。

## Plan Change Log

## Review Triage Log

- quick / practice.go leftover running job after process restart — high — in-process goroutine is the only worker; ActivePracticeGen then 409s and chat polls forever. Patch: resume a running job that this process is not already generating.
- quick / PracticeRemote.generate idempotency `gen-$packId` — high — replayPractice returns the stored 202 running body after the job later fails or succeeds, so pack detail cannot start a new generation. Patch: replay returns the live job view.
- quick / clients treat every HTTP 409 as in-flight — medium — PRACTICE_MAP_NOT_READY and PRACTICE_NO_CARDS are also 409 and have no job_id, so start loops forever and never shows the failure card. Patch: only attach when details.job_id is present; otherwise fail.
- quick / iOS pollIfNeeded maps cancelled start to onFailed — medium — startPracticeGeneration returns nil when the task is cancelled, and the chat page then shows the failure card while the server job may still be running. Patch: cancelled start returns without failing.
- quick / runPracticeGeneration marks failed after cards saved if succeeded update fails — medium — failPracticeGeneration overwrites a completed generation. Patch: retry the succeeded update and do not mark failed once cards are saved.

## Design Notes

进度格式继续用 `cards=N|latest=STEM`，成功时作业 `status=succeeded`。聊天页以练习题卡作业成功为出地图条件，不再把导入作业的 `complete=1` 当成题卡完成。

POST 在需要新生成时返回 202 且 `status=running`，生成在 `context.Background()` 上继续。已有题卡的幂等重放仍可 200/`succeeded`。

详情页只改 `generate` 的等待方式：进行中则轮询作业，直到成功或失败。地图仍按现在的时机展示。

`latest` 用练习题卡 `stem`。只读 practice-cards 列表没有题干，不能当进度源。

## Verification

**Commands:**
- `go test ./services/api/... ./services/worker/... ./services/airuntime/... ./packages/contracts/...` -- expected: PASS
- `task gen` 后 `git diff --exit-code` 仅允许本次契约生成物 -- expected: 无漏提交
- `cd apps/android && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest` -- expected: 编译通过；本改相关单测通过
- iOS：能编译则 `xcodebuild`；否则至少保证 Swift 语法与生成客户端一致 -- expected: 无本次引入的编译错误
