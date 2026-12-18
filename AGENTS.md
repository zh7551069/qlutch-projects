<!-- bmad:context -->
<!-- Verified 2026-12-17 against a227b135fbc30f69c1b4c4e2a18b87b22ff696f7. Managed by bmad-project-context; edits inside this block are replaced on refresh. Keep anything you want preserved outside the markers. -->

## qlutch-projects

Qlutch 学习 App 的单仓，包含 Android、iOS、鸿蒙客户端，后管，API，作业进程和共享契约。Go 1.27.4，Node >= 26.13.1，pnpm 12.21.0。契约正文的索引在 `docs/contracts/README.md`，机器可读源是 `packages/contracts/openapi.yaml`。BMAD 的规划产物放在 `_bmad-output/`。

## Policy

- 合入 main 用普通 merge，不要 squash。
- 不要手改生成客户端。改 `packages/contracts/openapi.yaml` 后运行 `task gen`。生成物标有 `DO NOT EDIT`。
- 模型调用只走 `services/airuntime` 的 `Call`、`RunS01` 或 `RunS02`，不要直接引入云厂商或模型 SDK。`services/api/sdk_guard_test.go`、`services/worker/sdk_guard_test.go` 和 `services/airuntime/sdk_guard_test.go` 会因此失败。
- 客户端和后管只依赖契约生成的客户端，不要引用服务端内部包。

## Where things are

- 改接口时先看 `docs/contracts/README.md`，再改 `packages/contracts/openapi.yaml`。
- HTTP 路由在 `services/api/internal/server/server.go` 挂载，分别进入 `services/api/internal/identity/`、`knowledge/`、`home/`、`engage/`。改 identity、knowledge 或 engage 的行为前先读该目录的 `doc.go`。`home/` 没有 `doc.go`，包说明在 `services/api/internal/home/service.go` 开头的注释里。
- 导入后的挖掘在 `services/api/importworker/importworker.go`，队列在 `services/worker/internal/queue/queue.go`。
- 首页聚合在 `services/api/internal/home/`，首页读取知识包的部分在 `services/api/internal/knowledge/home_read.go`。
- Android 与 iOS 的接口根在 `config/environments.json`，各端读取处是 `apps/android/app/src/main/java/cn/com/qlutch/app/ApiConfig.kt`、`apps/ios/Qlutch/ApiConfig.swift`、`apps/harmony/entry/src/main/ets/config/ApiConfig.ets`。
- 生成客户端的副本在 `apps/ios/Qlutch/Generated/QlutchClient.swift`、`apps/android/app/src/main/java/dev/qlutch/contract/QlutchClient.kt`、`apps/harmony/entry/src/main/ets/generated/QlutchClient.ets`。

## Running and verifying

- 本地 PostgreSQL、Redis 和对象存储要先 `task up`。
- `task test` 和 `task lint` 都不跑后管类型检查。CI 的 admin 工作流会跑 `pnpm --filter @qlutch/admin typecheck`。
- contracts 工作流会再跑一次 `task gen`，然后用 `git diff --exit-code` 检查生成物有没有漏提交。

## Known pitfalls

- `healthz` 只表示 API 进程还活着。依赖是否可达要看 `readyz`。
- 导入受理后作业停在 `accepted`。只有作业进程经 `airuntime` 跑完挖掘并写入地图后，才会变成 `map_ready`。

<!-- /bmad:context -->

架构约束见 `_bmad-output/arch-spine-social-currency/arch-spine-social-currency.md`。
