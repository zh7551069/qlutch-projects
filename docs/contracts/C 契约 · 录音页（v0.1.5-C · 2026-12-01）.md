# C 契约 · 录音页

- 产品：Qlutch
- 切片：切片 7 · 录音页（看板 id qh-7）
- 阶段：C（正式薄 C；本轮只交文档，不进仓，不写业务代码，不开 Cloud，不点全栈，不部署，不改看板，不自动开包 5，不与快修同 PR）
- 版本：v0.1.5-C
- 日期：2026-12-01 01:16 Asia/Shanghai
- 作者：架构师Arch
- 采信源：依 Owner 信封（信封称辉 t695u 已手动导出 Bridge，并按该口径进入 C）。架构师Arch 未独立核到辉 t695u 自由文本原话，下文不写成当面听审，也不把信封摘要写成辉原话。
- 正式 PRD：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/正式PRD · 录音页（v0.1.0 · 2026-12-01）.md`，实测 md5 `d9308db9edf56a7d30ea4961248ee8a2`（与信封声称值一致）。
- 开放项收口：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/收口 · 录音页开放项（2026-11-30）.md`，实测 md5 `c66d9c8de9afd1d8d4614f1ef0d3c775`（与信封声称值一致）。本包口径以该收口与正式 PRD v0.1.0 为准。
- 对照评估：`/Users/zenghui/Documents/code/qlutch/v1.0.0/架构/包级B评估 · 录音页（v0.1.0-待确认 · 2026-11-30）.md`，实测 md5 `865fdeda6b8aa6feeabbdd6e443f6716`（与信封声称值一致）。本轮不改写该评估正文，也不把它升为已确认版。与 B 评估推荐方向一致处从之；若有出入，以 PRD 与收口为准。
- 录音页 Bridge 快照：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/record-20261201/output/`。锁定说明 `/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/bridge-export/record-20261201/锁定说明 · 录音页 Bridge（2026-12-01）.md`，实测 md5 `656db8f6f39faad8f527eaadc12a2da0`。`output/index.html` 57334 字节，md5 `738814f164ba7f49e2cef091800397c1`，sha256 `cbf6ef22af26477cccf0265cdbf35645b7ac659fa307028584a43ff7d2fe342c`。`output/styles.css` 4841 字节，md5 `14488f966eaa741ff529e164cd8ec971`，sha256 `5eea12aeb715d35aaf3c3890ef14ec76e28e95bcdb2712b4f84cdce5211aa838`。svg 目录按文件名拼接内容的 sha256 `79b4d66a4f7349261b4b7b3f1c87cf4231206a6ab278704aefedb5b43b5bdee2`（已独立复算一致）。`output/` 为 30 个文件（index.html、styles.css、28 个 svg）加空目录 `images/`，锁定说明所载树 sha256 `4253c2adb5396b8e30e2cfb04ebea331529b663430138a576c5f265a7ab884ca` 按该说明引用；本轮未复算出与之相同的聚合算法，但构成文件哈希与树结构已核，不因此停写。样式源以该 Bridge 为准。本轮未使用 `get_design_context`，未读 `design/dev-cache`，不出 UI 技术评审三行全套。
- 视觉锁定（只读）：`/Users/zenghui/Documents/code/qlutch/v1.0.0/设计/任务过程/录音-20261129/锁定说明 · 录音页（2026-11-29）.md`。
- D08（只读，不并入）：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/锁定说明 · 导入全局弹框对稿（D08 · 2026-11-29）.md`。不并 237:2，不改已锁首页 Bridge 与导入弹框。
- 对照基线：`origin/main@da05a15f`（完整 SHA `da05a15f08e7558e5f47c448c00e7b2daf00ff97`，PR#51 普通 merge，未 squash）。本轮独立核当时 `origin/main` 尖，仍是该提交，尖端未前移；`packages/contracts/openapi.yaml` 的 `info.version` 在基线与当前尖均为 `0.1.4-C`，录音相关路径 / 模型无变化。本轮不更新其他文档里的对照基线。
- 本补丁版本：`0.1.5-C`。不得占用已用号 `0.1.0-C` / `0.1.1-C` / `0.1.2-C` / `0.1.3-C` / `0.1.4-C`，Owner 明文禁止打 `0.1.9`。本机已发布但尚未并入当前 tip 的差量中，`0.1.2-C` 为 A4 知识包列表 GET 补丁（现行 tip 的 yaml 仍声明不包含该 GET）；本刀不依赖、不合并该补丁。
- 机器源差量：同目录 `openapi-knowledge-recording.v0.1.5-C.yaml`。不得用该文件整文件替换现行 `packages/contracts/openapi.yaml`。
- 仓库：`zh7551069/qlutch-projects`（信封写作 qlutch-projects）

---

## 1. 范围与非范围

平台：只做 Android 与 iOS。鸿蒙已有代码本刀不动。

本流目标：已完成首包、首页已有至少一个知识包的学习者，从首页「更多 → 录音 → 选已有知识包 → 保存」进入独立录音页，把一段应用内录音归入该包，并生成学习笔记。本流不是首次导入教材出地图。

### 1.1 做

- 入口衔接：`223:1048` 用 `GET /v1/home` 已下发的真实 `knowledge_packs` 选择已有包；保存后关闭导入弹框，进入独立录音页，不再 toast「功能尚未开放」。
- 新材料源正式 slug 锁定为 `recording`。
- 新路径：申请录音预签名上传、提交「生成学习笔记」、按作业 id 查询该作业。鉴权沿用已登录 Bearer，不新开鉴权。
- 作业状态机与内容不足专用失败码；成功态为 `notes_ready`，不复用 `map_ready`。
- 与 A4 / S01 导入作业在路径、状态、互斥与首包闸门上隔离。
- 选包只读复用首页列表；「新建知识包」不可提交。
- 客户端约束：麦克风权限、本机暂存再上传、杀进程尽量恢复草稿、禁止调用出题 / 删除接口。

### 1.2 不做

- 不走 P04「确认导入」，不改 `next_step` 枚举，不因本流把 `has_first_pack` 置真。
- 不把应用内录音塞进 `source=file`（或 `camera` / `paste_note`）再走 `POST /v1/knowledge/imports` 出知识地图。
- 不触发 S01 出地图，不触发 S02 出题。
- 不把现稿 `298:1605` 写入本刀成功态，不编造成功笔记正文屏，不做分享，本刀不返回笔记正文。
- 不并 D08「+」五入口，不改已锁首页 Bridge 与导入弹框，不把独立录音页并进导入弹框。
- 不新开「生成刷题卡」提交接口，不新开删除录音 / 笔记接口；菜单两项只展示不提交。「删除」也不清本机草稿。
- 不把「新建知识包」做成可提交（现行 `POST /v1/knowledge/packs` 不能写标题）；不新开知识包列表 GET，不合并尚未进仓的 A4 `0.1.2-C` 列表补丁。
- 不做后台续录，不静默增加后台麦克风权限。
- 不做「再录一段」的连续拼接；只在同一页开一段新草稿。
- 不与 t376u 第 1–3 条快修同 PR，不自动打 0.1.9，不自动开包 5，不部署。
- 本轮不进仓、不开 Cloud、不开 PR、不改看板、不写业务代码、不点全栈、不做 UI 技术评审三行全套。

---

## 2. 对照基线与现行接口

独立只读核 `zh7551069/qlutch-projects` 的 `origin/main@da05a15f`（完整 SHA 见文首）。当时 tip 与该基线为同一提交。未 clone、未改仓、未开 PR、未在 GitHub 留评。

现行 `packages/contracts/openapi.yaml`（`info.version` = `0.1.4-C`）对外路径只有：

- 探针：`/healthz`、`/readyz`
- 身份：`/v1/identity/otp/send`、`/v1/identity/otp/verify`、`/v1/identity/session/refresh`、`/v1/identity/session/revoke`、`/v1/identity/onboarding`、`/v1/identity/profile`
- 知识：`POST /v1/knowledge/packs`、`POST /v1/knowledge/materials/upload-url`、`POST /v1/knowledge/imports`、`GET /v1/knowledge/jobs/{id}`、`POST /v1/knowledge/first-pack/skip`
- 首页：`GET /v1/home`

没有录音会话、学习笔记、录音条目列表 / 删除、或「生成刷题卡」的路径。yaml 声明仍写：不包含知识包列表 GET，不包含 S02 出题或 worker 内部接口。

可复用但语义不等同于本流的模型：

- `MaterialSource` 仅 `camera` / `file` / `paste_note`。A4 允许 `source=file` 使用若干音频 MIME，随后 `POST /v1/knowledge/imports` 入队的是 S01 出知识地图，作业状态含 `map_ready`。这是「从文件导入音频教材」，不是「生成学习笔记」。
- 预签名 PUT 与对象存储形态可复用；作业语义不可直接复用。
- 字节上限 A4 明文不锁死，超限为 `VALIDATION_MEDIA_TOO_LARGE`，可在 `details.max_bytes` 给出。本包沿用该处理，不编造已终锁的上限数字。
- 同一知识包已有 `accepted` 或 `running` 的 **导入** 作业时，再提交导入为 `CONFLICT`（409）。该互斥不得套用到本流，也不得被本流触发。
- `POST /v1/knowledge/packs` 可建空包，但请求体不能写标题。
- `GET /v1/home` 的 `knowledge_packs`（`KnowledgePackSummary`：`pack_id`、`title`、`exam_point_count`、`map_ready`）是目前唯一已锁且已进仓的知识包列表读模型。

本包采用 B 评估推荐方案 A：复用上传与查询形态，隔离作业语义。不采用备选 C（把录音塞进 `source=file` + 导入出地图）。不把本刀做成完整独立录音域（备选 B）。

---

## 3. 新资源与路径

未特别声明的接口均产生 JSON。平台约定沿用 I03、A1、A4：无访问令牌为 `AUTH_REQUIRED`（401），令牌过期或已吊销为 `AUTH_EXPIRED`（401）。资源不存在、或存在但不属于当前学习者（不可枚举时与无权同形）：`NOT_FOUND`（404）。请求头 `X-Request-Id` 均可选；响应回写 `X-Request-Id`。全部新路径需登录（Bearer）。不改已锁 A1 路径与 `next_step` 枚举。

本包新增三条路径，不修改既有路径的 operation、参数与 schema 名。既有 `MaterialSource`、`JobStatus`、`KnowledgeJob`、`ImportRequest` 保持原样，不把 `recording` 并入 `MaterialSource`。

### 3.1 申请录音预签名上传

`POST /v1/knowledge/recordings/upload-url`

请求体（JSON，`additionalProperties: false`）：

| 字段 | 必填 | 说明 |
|---|---|---|
| `pack_id` | 是 | 已选知识包，必须属于当前学习者 |
| `source` | 是 | 必须是 `recording`，否则 `VALIDATION_INVALID_SOURCE`（400） |
| `content_type` | 是 | 见第 4 节允许表；须与随后 PUT 使用的 `Content-Type` 一致 |
| `byte_size` | 是 | 将上传的字节数，正整数 |
| `filename` | 否 | 本地文件名，非空字符串；不作为格式依据 |

成功 `200`：

| 字段 | 说明 |
|---|---|
| `material_id` | 新材料标识 |
| `pack_id` | 回显 |
| `source` | 回显，必为 `recording` |
| `upload_url` | 预签名上传地址 |
| `upload_method` | 固定 `PUT` |
| `upload_headers` | 随后 PUT 必须带上的头（含声明过的 `Content-Type`） |
| `expires_in` | 预签名剩余有效秒数，正整数。具体秒数本约不锁死 |
| `account` | 与 A1 同形；`has_first_pack` 不因本次申请而变 |
| `next_step` | 与 A1 同形，不因本次申请而变 |

`pack_id` 不存在或不属于当前学习者：`NOT_FOUND`。`content_type` 不在允许表：`VALIDATION_UNSUPPORTED_MEDIA`（400）。申报 `byte_size` 超过服务端上限：`VALIDATION_MEDIA_TOO_LARGE`（400），可在 `details.max_bytes` 给出上限，但不得把某个具体数字写成产品已终锁。缺必填字段：`VALIDATION_MISSING_FIELD`（400）。

客户端随后对 `upload_url` 做 `PUT`，把本机草稿完整上传。该 PUT 不是本 API 的路径，约束与 A4 相同：`Content-Type` 须与申报一致，字节须与申报 `byte_size` 一致。

既有 `POST /v1/knowledge/materials/upload-url` **不得**接受 `source=recording`（现行 `MaterialSource` 无此值，非法源仍为 `VALIDATION_INVALID_SOURCE`）。

### 3.2 提交生成学习笔记

`POST /v1/knowledge/recordings`

请求头：`Idempotency-Key` 必填；`X-Request-Id` 可选。

请求体（JSON，`additionalProperties: false`）：

| 字段 | 必填 | 说明 |
|---|---|---|
| `pack_id` | 是 | 须与材料所属包一致 |
| `material_id` | 是 | 须由 3.1 签发，且 `source=recording` |

成功 `202`：返回「生成学习笔记」作业对象（见 3.3、第 5 节），初始 `status=accepted`，`notes_ready=false`，`retryable=false`。幂等键相同且请求体相同：重放同一作业与同一结果，仍为 202。幂等键相同但请求体不同：`IDEMPOTENCY_KEY_MISMATCH`（409），不创建新作业。

材料尚未上传完成、字节与申报 `byte_size` 不符、或预签名已过期且对象不存在：`VALIDATION_MATERIAL_NOT_UPLOADED`（422），不创建作业。`pack_id` / `material_id` 不存在、不属于当前学习者、或二者不匹配：`NOT_FOUND`。材料不是 `source=recording`（例如误用 A4 的 file / camera / paste_note 材料）：`VALIDATION_INVALID_SOURCE`（400），不创建作业。

同一知识包已有 `accepted` 或 `running` 的 **生成学习笔记** 作业：`CONFLICT`（409），不创建第二条进行中的本流作业。该互斥只看本流作业，**不理** 同一包上是否有进行中的 A4 导入作业。反过来，本流受理也不得让 A4 的导入接口因此 `CONFLICT`。

本接口不得把作业写入 A4 导入队列，不得把 `status` 写成 `map_ready`，不得触发 S01 / S02，不得把 `has_first_pack` 置真，不得把 `next_step` 改成需要 P04 的值。

既有 `POST /v1/knowledge/imports` **不得**接受 `source=recording` 的材料；若收到此类 `material_id`，返回 `VALIDATION_INVALID_SOURCE`（400），不创建 S01 作业。

### 3.3 查询生成学习笔记作业

`GET /v1/knowledge/recording-jobs/{id}`

路径参数 `id` 即 `job_id`。成功 `200`：作业对象。查询只读，不改变作业状态，也不触发 S01 / S02。

作业不属于当前学习者、不存在、或该 id 实际是 A4 导入作业：`NOT_FOUND`。对称地，既有 `GET /v1/knowledge/jobs/{id}` 若收到本流作业 id，亦为 `NOT_FOUND`，不得把本流作业以 `KnowledgeJob`（含 `map_ready`）返回。

本刀不新开作业列表、笔记正文读取、录音条目列表、分页或筛选接口。

作业对象字段：

| 字段 | 说明 |
|---|---|
| `job_id` | 作业标识 |
| `pack_id` | 所属知识包 |
| `material_id` | 已传录音材料 |
| `source` | 恒为 `recording` |
| `status` | 见第 5 节 |
| `notes_ready` | 学习笔记是否已生成；仅 `status=notes_ready` 时为 `true` |
| `retryable` | 是否可用同一材料再次提交生成；仅 `status=failed_retryable` 时为 `true` |
| `progress_message` | 可选，给人看的进度说明，可随端本地化；客户端不把它当状态机 |
| `failure_code` | 失败时的稳定机器码；未失败为省略或 `null`。本包锁定的专用码见第 5 节 |
| `failure_message` | 失败时可选的可读原因；未失败为省略或 `null`。不得包含录音转写全文或笔记正文 |
| `account` | 与 A1 同形；成功或失败都不因本作业把 `has_first_pack` 置真 |
| `next_step` | 与 A1 同形，不因本作业而变 |

本刀成功响应不包含笔记正文、分享地址或 `298:1605` 所需字段。

其它错误形态与 A4 相同：400 / 401 / 403 / 404 / 409 / 422 / 429 / 500，复用现行 `ErrorBody`。本包不向 `ErrorBody.code` 枚举追加内容不足码（该码只出现在作业的 `failure_code`，见第 5 节）。本包也不为录音流新锁一条产品级免费间隔；不得把 A4 导入间隔在未另锁的情况下套用到本接口。

---

## 4. source 与上传约束

### 4.1 正式源

本流材料源正式 slug 锁定为 `recording`。仅 3.1 / 3.2 / 3.3 可以使用。不得用 `file`、`camera`、`paste_note` 冒充应用内麦克风录音。

### 4.2 允许的 `content_type`

须与 `source=recording` 匹配，否则 `VALIDATION_UNSUPPORTED_MEDIA`。本刀 MVP 只允许应用内录音的 AAC / MPEG-4 容器，不必支持用户自选 WAV / MP3：

- `audio/mp4`
- `audio/x-m4a`
- `audio/aac`

建议两端把本机草稿写成 `.m4a`（AAC）。同一格式若需追加罕见别名，用契约补丁，不得由某端私放其它容器或视频。

A4 `source=file` 已允许的音频 MIME 表仍然只服务于「文件导入教材」；不得因此把应用内录音改走 `source=file`。

### 4.3 大小与时长上限

字节上限与时长上限本约均不锁死，不编造已终锁数字。超出服务端字节上限：`VALIDATION_MEDIA_TOO_LARGE`（400），可在 `details.max_bytes` 给出当时上限。若日后补时长上限，须另出补丁，不得在实现里写死一个未写入本约的数字还当作产品终锁。

客户端在服务端已给出上限（例如通过 `details.max_bytes` 或后续补丁）时，应尽量在录制中途接近上限时停止并提示，避免只在上传时报错。本刀不把「尚未锁死上限」写成可以无限录。

### 4.4 本机暂存再上传

- 录音先落在应用沙箱私有目录，按 `pack_id` 与本地草稿 id 索引；不进相册，不自动备份到 iCloud 或系统共享目录。
- 本地落盘不等于已归入知识包。只有 3.2 已被受理且作业达到 `notes_ready` 之后，才算该段录音已归入该包的学习笔记。未上传或生成中，不得假装包内已有该段录音。
- 上传失败可重试同一本地文件。若预签名过期或对象不完整，可重新调用 3.1 取得新的 `material_id`，再提交 3.2。
- 生成作业为 `failed_retryable` 时，可用同一 `pack_id` + `material_id` 再次调用 3.2，但须使用 **新的** `Idempotency-Key`（沿用旧键只会重放已失败的作业）。
- `failure_code=NOTES_CONTENT_INSUFFICIENT` 或其它 `failed_terminal`：不得用同一材料再次提交；用户须「再录一段」新草稿（新材料、新幂等键）。

---

## 5. 「生成学习笔记」作业状态机与专用失败码；与 A4 隔离

### 5.1 状态

| `status` | 含义 | `notes_ready` | `retryable` | 客户端主帧 |
|---|---|---|---|---|
| `accepted` | 已受理，尚未进入生成 | `false` | `false` | `237:93` |
| `running` | 正在生成学习笔记 | `false` | `false` | `237:93` |
| `notes_ready` | 学习笔记已生成 | `true` | `false` | 成功条目态（见 7.2），可打开 `237:137` |
| `failed_retryable` | 失败且可重试同一材料 | `false` | `true` | 通用失败，不进 `237:112` |
| `failed_terminal` | 失败且不可用同一材料重试 | `false` | `false` | 仅当 `failure_code` 为第 5.2 节专用码时进 `237:112`；其它终端失败走通用失败 |

不变量：`notes_ready == (status == notes_ready)`；`retryable == (status == failed_retryable)`。

禁止出现 `map_ready` 作为本流 `status` 的值，也禁止在本流作业对象上输出 `map_ready` 字段。客户端不得把本流成功理解为地图已成，不得据此进入知识地图或 P04。

`accepted` 与 `running` 都对应生成中帧 `237:93`。本约不锁 SLA 与轮询间隔；客户端须能长时间停留在该帧。断网、请求超时、HTTP 5xx 或可重试失败，一律按通用可重试失败处理，不得展示「内容不足」文案，不得进入 `237:112`。

### 5.2 内容不足专用失败码

本包锁定一枚作业失败码：

- `NOTES_CONTENT_INSUFFICIENT`

仅当作业 `status=failed_terminal`、`retryable=false`、且 `failure_code` **精确等于** `NOTES_CONTENT_INSUFFICIENT` 时，客户端进入 `237:112`。其它任何失败（包括 `failure_code` 缺省、其它机器码、客户端本地断网或超时）都不得使用该帧或该文案。

内容不足的判定阈值（时长、有效语音、主题可识别性等）本约不锁，不编造。服务端在判定为不足时必须返回上述专用码；算法后补不挡本包先按该码接线。

### 5.3 与 A4 / S01 隔离（验收必须核对）

| 事项 | A4 导入出地图 | 本流生成学习笔记 |
|---|---|---|
| 材料源 | `camera` / `file` / `paste_note` | 仅 `recording` |
| 申请上传 | `POST /v1/knowledge/materials/upload-url` | `POST /v1/knowledge/recordings/upload-url` |
| 提交作业 | `POST /v1/knowledge/imports` | `POST /v1/knowledge/recordings` |
| 查询作业 | `GET /v1/knowledge/jobs/{id}` | `GET /v1/knowledge/recording-jobs/{id}` |
| 成功态 | `status=map_ready`，`map_ready=true` | `status=notes_ready`，`notes_ready=true` |
| 进行中互斥 | 只与同包进行中的导入作业 `CONFLICT` | 只与同包进行中的本流作业 `CONFLICT`；互不影响 |
| 首包闸门 | 地图已成后可把 `has_first_pack` 置真（A4 / A5 已锁规则） | 任何状态都不得把 `has_first_pack` 置真 |
| 下游 | S01 出地图；S02 不得堵塞 A4 状态，但导入流与出题链相关 | 不得触发 S01 / S02 |

两端作业 id 空间在对外语义上隔离：用错查询路径即为 `NOT_FOUND`，不得交叉返回。

---

## 6. 选包读模型

选包数据复用 `GET /v1/home` 的 `knowledge_packs.items[]`，使用已有字段 `pack_id` 与 `title` 展示并提交。本刀不新开列表接口，也不把尚未进仓的 `GET /v1/knowledge/packs`（A4 `0.1.2-C`）当作本刀依赖。

不得再使用写死示例包名作为唯一数据源。保存进入录音页时，必须带上用户选中的真实 `pack_id`；无有效已选 `pack_id` 不得开录，也不得申请 3.1。

「新建知识包」在本流不可提交：不得为该入口调用 `POST /v1/knowledge/packs`，也不得新开可写标题的建包接口。空列表时的专文案本约不新锁；目标用户是已有至少一个知识包的账号，本刀不把空列表空态做成可创建首包的捷径。

`223:1048` 的视觉仍以已锁 D08 / 导入弹框对稿为准，本包只改其保存后的去向与列表数据源，不改该帧 Bridge。

---

## 7. 客户端约束

只做 Android 与 iOS。两端都要补麦克风权限声明（iOS usage description，Android `RECORD_AUDIO` 运行时请求）。

### 7.1 权限与回退

- 尚未获得系统麦克风授权时，进入录音页必须先出示 `237:6`；点「继续」后再弹出系统权限框。未授权不得开录，也不得跳到生成。
- 已获得系统授权时，可跳过 `237:6`，直接进入录制（`237:36`）。
- 用户拒绝授权或事后在系统设置关闭：应用内须能再次说明，并提供去系统设置打开的出口；未授权仍不得开录。
- 「暂不」、点关闭、点遮罩同一落点：关闭权限面板，退出录音页，回到首页，导入弹框也关闭。不要回到选包帧，也不要停在未授权的空白录音页。

前台可录、可暂停、可续录。暂停是实现细节（停采并保留已录），本刀不单锁「暂停中」一屏。不做后台续录，不因本刀静默增加 `UIBackgroundModes=audio` 或 Android 后台麦克风前台服务权限。用户切走或灭屏导致中断，按通用失败或保留已录草稿处理，不编造成功。

### 7.2 录制、生成与成功态

- `237:36` 可见已选包名；主行动为「生成学习笔记」。点该行动前须保证本机文件完整，再走 3.1 上传与 3.2 受理。
- 受理后进入 `237:93`，按 3.3 轮询独立作业。
- 成功（`notes_ready`）后停在「已有 1 段录音」条目态，可打开 `237:137`。不得进入 `298:1605`，不得另做笔记正文屏，不得把成功理解成地图已成。
- 「再录一段」在同一页开始一段新的录音草稿（新本地文件，成功后再走新的 3.1 / 3.2），不做与上一段的连续拼接。
- 杀进程后，未上传的本地草稿应尽量可恢复（持久化 `pack_id`、本地路径、时长、未上传 / 已上传未生成等元数据）。若不能恢复，须有明确失败提示，不得假装已生成笔记。锁定没有「恢复草稿」专帧，不另做未锁视觉。

### 7.3 禁止调用出题、删除接口

现行对外契约不存在出题提交接口，也不存在删除录音 / 笔记接口。本包也不新增它们。

`237:137` 菜单两项都要渲染，但本刀只展示、不提交：

- 「生成刷题卡」：点击只提示「功能尚未开放」，不调用任何出题、导入、S02 或本流生成接口，不进入知识地图，不新造提交成功态。
- 「删除」：点击不提交任何删除接口，也不清本机草稿。锁定没有删除确认框，本刀不把它写成已锁视觉。

客户端不得调用尚不存在的出题接口或删除接口，也不得对现行 `POST /v1/knowledge/imports`、`POST /v1/knowledge/first-pack/skip` 或其它未在本包允许的路径「顺便」发起本流请求。

---

## 8. 对 UI / 对稿约束要点

对稿权威是录音页 Bridge 快照（路径与哈希见文首）。覆盖已锁五帧：`237:6`（麦克风权限）、`237:36`（正在录制）、`237:93`（正在生成学习笔记）、`237:112`（内容不足）、`237:137`（录音条目菜单）。明确不含 `298:1605`。`223:1048` 在本导出中不含，入口对稿仍以已锁导入弹框为准。

开发与评审只读该快照的 `index.html`、`styles.css`、`svgs/`。禁止再读 `design/dev-cache`、禁止用 `get_design_context` 取样式。PNG 不能代替本 Bridge。

成功条目态的产品口径是「已有 1 段录音」（正式 PRD）；可见文案以 Bridge 快照为准（快照可见「1 段录音」）。`237:112` 可见文案与主行动「再录一段」以该快照为准。本轮不出 UI 技术评审三行全套，不在本包锁字号、色值或间距表。

不改已锁首页 Bridge，不改 D08 导入弹框 Bridge。

---

## 9. 开放问题与本轮未做

开放、不挡本包验收：

- 内容不足的具体判定阈值后补；本包已锁专用失败码与进帧规则。
- 音频时长 / 字节上限的具体数字后补；本包已锁超限错误形态，不编造死数字。
- 「生成刷题卡」是否跳过知识地图，留到真正开通出题时再定。
- 本流 worker 是否新开 D04 场景码：本包不编造场景码。实现可沿已有转写思路，但不得把本流作业当成 S01 出地图。

本轮未做：

- 未把本文或差量 yaml 进仓到 `docs/contracts/` 或 `packages/contracts/openapi.yaml`。
- 未开 Cloud、未开 PR、未在 GitHub 留评、未写业务代码、未部署、未点全栈、未自动开包 5、未打 0.1.9、未与快修同 PR。
- 未改看板（`/Users/zenghui/Documents/code/qlutch/v1.0.0/项目/board/Qlutch · 切片交付看板.json`）。
- 未改已锁首页 Bridge、D08 导入弹框、B 评估正文。
- 未做 UI 技术评审三行全套。
- 密钥 / API Key 未写入正文。

---

## 10. 变更记录

- 2026-12-01 v0.1.5-C：首版正式薄 C。锁定 `source=recording`、三条新路径、「生成学习笔记」状态机与专用失败码 `NOTES_CONTENT_INSUFFICIENT`，并写明与 A4 / S01 隔离及客户端不得调用出题 / 删除接口。成功态为 `notes_ready`，不走 P04，不写 `298:1605`。上一版：无。
