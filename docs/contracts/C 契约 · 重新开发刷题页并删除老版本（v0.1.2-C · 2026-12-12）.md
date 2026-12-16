# C 契约 · 重新开发刷题页并删除老版本

- 产品线：Qlutch
- 仓库：https://github.com/zh7551069/qlutch-projects
- 切片：重新开发刷题页并删除老版本
- 阶段：C（正式可读契约；本轮只交文档，不进仓 `docs/contracts/`，不写业务代码，不开 Cloud，不点全栈，不合 main，不改仓库工作树）
- 版本：v0.1.2-C
- 日期：2026-12-12 Asia/Shanghai
- 作者：架构师Arch
- 平台：仅 Android 与 iOS（鸿蒙不动）
- 采信源：
  - 正式 PRD v0.1.0：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/正式PRD · 重新开发刷题页并删除老版本（v0.1.0 · 2026-12-12）.md`（26614 字节，md5 `704b7f205c377da55346c74772d9d1d1`）
  - 架构评审 v0.1.0：`/Users/zenghui/Documents/code/qlutch/v1.0.0/架构/架构评审 · 正式PRD 重新开发刷题页并删除老版本（v0.1.0 · 2026-12-12）.md`（14820 字节，md5 `8b555a15867921305b5d60c0f2e52c86`；结论有条件通过）
  - 切片记录：`/Users/zenghui/Documents/code/qlutch/v1.0.0/产品/切片记录 · 重新开发刷题页并删除老版本（2026-12-12）.md`（1786 字节，md5 `0738f5d1953b750401b5d0345a286109`）
  - 口径 v0.1.9（只读核对）：md5 `dcf777b05f47acf4953e3d80d6af67a0`
- 辉 t1056u：已独立核到（产品经理PRD 会话 position 4557，2026-12-12 03:35:03 Asia/Shanghai）。本文件不授权点全栈、合 main、部署或打包。
- 对照现网薄 C：同目录既有 `openapi-qh-12-practice.v0.1.0-C.yaml`（只读对照，**不覆盖**）。现网 tip 只读核：`main` @ `30fa54721c8720a27776a8c884d0789d87a2dae8`；`practiceFocusStart=15`、`practiceFocusCooldown=30m` **本契约废弃**。
- 冲突优先级：正式 PRD > 口径 v0.1.9 > 调研 > B 设计 / B 评估。B 设计早于后续口径，冲突处不沿用旧冷却 / 库存预留边界。
- 样式：本契约不评样式还原；对稿仍只读 Bridge HTML，禁止 `design/dev-cache` / MCP `figma-dev-cache` / `get_design_context`。
- 本文件只留当下有效结论。
- 上一版：`/Users/zenghui/Documents/code/qlutch/v1.0.0/架构/C 契约 · 重新开发刷题页并删除老版本（v0.1.1-C · 2026-12-12）.md`（32100 字节，md5 `0b7597dc834551483cddec7143053d74`；保留不覆盖）
- 蓝心接续口径：Owner（产品经理PRD）已核 v0.1.1-C 后收口；本版按该收口写死（§7.2）。

---

## 1. 范围与非范围

### 1.1 做

1. 升版刷题会话与作答契约：点选即判、多选选项级判定（服务端权威）、`reveal` 揭示、答错再入队、只读翻看。
2. 专注改为账户日额度 + 自然恢复；落地蓝心（账号备用命）与黄心（本轮护盾）能力字段。
3. 提示改为「日上限 + 提示库存 + 本轮 session free」；答案 / 解答不扣金币；解答不占 AI Tutor 日会话额度。
4. 统一 Economy 账本接到作答成功路径：账户、余额、分录、来源码、幂等与首答去重。
5. 旧活跃会话恢复进入新刷题页，按本契约新规则继续（不保留先选再提交）。
6. 支付 / 买包 / 跳过 / Unlimited：可展示；明确未开放错误码；不真扣款、不开通。
7. 删旧页只删界面与旧判定路径；保留题卡、会话、配额、晶石数据面；入口改接。
8. 求助好友只预留入口（客户端 no-op；服务端无新求助 path）。

### 1.2 不做

1. 不写业务代码、不删旧页实现、不开 Cloud、不合 main、不点全栈、不进仓。
2. 不实现联赛、怪物收集、今日蛋、好友/群组连胜、邀请发币等非答题首场景完整落地（账本可预留来源码）。
3. 不接通真实支付 / 内购到账 / Unlimited 开通。
4. 不把调研演示价（如跳过 2000、提示包 5/75 等）写成不可配置契约常量。
5. 不新造可花费货币种；顶栏钥匙 / 红心 / 蓝心 / 黄心按能力映射。蓝心 / 黄心中文正式名仍开放，契约用能力字段名。
6. 不做鸿蒙。

---

## 2. 兼容策略（选定）

**选定：保留现有 practice path 骨架，升版语义；废除 `action=next|submit` 整题一次提交作为唯一判定路径。**

| 项 | 决定 |
|---|---|
| Path | 继续使用 §3 所列既有 path；本切片新增未开放商店桩 `POST /v1/economy/shop/hint-packs`、`POST /v1/economy/shop/blue-hearts`、`POST /v1/economy/shop/unlimited` 与账户读模型扩展 |
| 作答 | `POST /v1/knowledge/practice-sessions/{session_id}/answers` 的 `action` 升为 `judge \| reveal \| advance` |
| 旧枚举 | `next` / `submit` **不再接受**；请求携带时返回 `PRACTICE_ACTION_MISMATCH`（400）。本切片删除旧刷题 UI，无双轨兼容义务 |
| 多选 | 每点一项上报一次 `judge`（选项级）；服务端权威；禁止客户端本地当真相源 |
| 收卷 | 不再依赖「末题 submit」；当会话队列无待答且全部题卡已有本轮正确通过记录时，服务端在推进响应中置 `session_status=completed` 并附 `result` |
| 旧活跃会话 | `GET …/active` / 开局 200 返回的会话，客户端必须进入**新**刷题页；服务端按本契约规则解释队列、心与结算。不提供「只读收尾旧交互」模式 |

---

## 3. 路径一览

鉴权：全部需登录 Bearer。无令牌 `AUTH_REQUIRED`（401）；过期/吊销 `AUTH_EXPIRED`（401）。

请求头：

- 写操作 **必须** 带 `Idempotency-Key`（非空字符串）：`POST …/answers`（`judge` / `reveal` / `advance`）、`POST …/hints`、`POST …/solutions`、`POST …/solution-followups`。缺失或为空 → `IDEMPOTENCY_KEY_REQUIRED`（400），不产生任何判定、扣减或结算。
- 开局 `POST /v1/knowledge/packs/{pack_id}/practice-sessions` 沿用现网 qh-12：`Idempotency-Key` 必填。
- 读接口（`GET …/active`、`GET …/{session_id}`、`GET …/result`、`GET /v1/economy/wallet`）不要求 `Idempotency-Key`。
- `X-Request-Id` 可选；响应回写 `X-Request-Id`。

| Method | Path | 本切片语义 |
|---|---|---|
| POST | `/v1/knowledge/packs/{pack_id}/practice-sessions` | 开局或返回未完成同知识点会话（骨架沿用；回包字段升版） |
| GET | `/v1/knowledge/packs/{pack_id}/practice-sessions/active` | 断点续答；有则返回会话对象，无则 `session=null` |
| GET | `/v1/knowledge/practice-sessions/{session_id}` | 按 id 读会话（升版字段） |
| POST | `/v1/knowledge/practice-sessions/{session_id}/answers` | **升版**：`judge` / `reveal` / `advance` |
| POST | `/v1/knowledge/practice-sessions/{session_id}/hints` | 用提示：扣库存/日限；不扣金币 |
| POST | `/v1/knowledge/practice-sessions/{session_id}/solutions` | 解答：不扣金币；**不占** Tutor 日 5 |
| POST | `/v1/knowledge/practice-sessions/{session_id}/solution-followups` | 追问 / 小白解答：同上 |
| GET | `/v1/knowledge/practice-sessions/{session_id}/result` | 完成后结果 |
| POST | `/v1/knowledge/practice-sessions/{session_id}/focus-skips` | 专注跳过：**未开放**，不扣款 |
| POST | `/v1/economy/shop/hint-packs` | 买提示包：**未开放**桩 |
| POST | `/v1/economy/shop/blue-hearts` | 买蓝心：**未开放**桩 |
| POST | `/v1/economy/shop/unlimited` | 开通 Unlimited：**未开放**桩 |
| GET | `/v1/economy/wallet` | 读 XP / 金币余额（可与会话回包并存；单一真相源） |

题卡生成 path（`practice-card-generation*`）本切片不改语义，仅要求入口仍可用。只读 `GET …/practice-cards` 仍不得当开局或作答。

---

## 4. 配置键（可配置参考，非契约常量）

服务端必须从配置读取；契约禁止写死下列演示值。下列为**默认参考**，后管可改：

| 配置键 | 默认参考 | 说明 |
|---|---|---|
| `focus.daily` | 10 | 非注册日专注日额度 / 自然恢复上限 |
| `focus.signup_day` | 15 | 注册当天额度 |
| `focus.regen_seconds` | 600 | 每恢复 1 颗专注的间隔秒 |
| `hint.daily_cap` | 5 | 每日提示次数上限（买库存也不能突破） |
| `hint.per_card_cap` | 1 | 同会话同题默认最多提示次数 |
| `hint.session_free_default` | 0 | 本轮免费 session hints 默认颗数（Owner 收口） |
| `xp.first_correct` | 10 | 首答正确 XP |
| `xp.retry_correct` | 10 | 重试后答对 XP（可与首答同或另配） |
| `coins.first_correct` | 1 | 首答金币 |
| `yellow_heart.max_per_session` | 3 | 单轮黄心上限 |
| `yellow_heart.drop_formula` | `1/(focus_left+1)` | 掉落概率公式，可乘加成；不锁死 |
| 商店价目 / 跳过价 | 调研演示值 | **仅展示配置**；未开放支付前不得扣款 |

废弃：开局固定 `practiceFocusStart=15` + 清零后 `practiceFocusCooldown=30m` 一次回满。

---

## 5. 数据模型

### 5.1 Economy 账户与余额

| 字段 | 形态 | 规则 |
|---|---|---|
| `xp_total` | 非负整数 | XP 只累计不花费；无 XP 支付分录 |
| `coins` | 非负整数 | 可增可减；不得为负 |
| `focus_remaining` | 非负整数 | 当前专注（红心能力）；上限为当日额度配置 |
| `focus_daily_cap` | 正整数 | 当日生效额度（注册日用 `focus.signup_day`，否则 `focus.daily`） |
| `focus_next_regen_at` | date-time 或 null | 下一颗恢复时间；满额时为 null。**替代**旧 `focus_cooldown_ends_at` 一次回满语义；本切片回包只以 `focus_next_regen_at` 表示下一颗恢复时间 |
| `blue_heart_inventory` | 非负整数 | 蓝心：账号级永久备用命库存 |
| `hint_inventory` | 非负整数 | 已购提示库存 |
| `hint_remaining_today` | 非负整数 | 今日还可提示次数（受 `hint.daily_cap`） |
| `streak_day_count` 等 | 可选 | 本切片可不暴露完整连胜 UI；答错**不计入**连胜今日题量 |

`WalletSummary` 升版：至少含 `coins`、`xp_total`。客户端禁止本地加减余额。

### 5.2 分录（ledger entry）

每笔变动一条不可变分录，与余额同事务更新：

| 字段 | 说明 |
|---|---|
| `entry_id` | 唯一 id |
| `user_id` | 账户 |
| `asset` | `xp` \| `coins` \| `focus` \| `blue_heart` \| `hint_inventory` \| `yellow_heart`（黄心亦可会话内记账） |
| `delta` | 有符号整数；`xp` 仅允许 ≥0 |
| `balance_after` | 变动后余额 |
| `source` | 来源码（§5.3） |
| `dedupe_key` | 业务幂等键；唯一约束 `(user_id, source, dedupe_key)` |
| `ref_type` / `ref_id` | 如 `practice_session` / `session_id`，`practice_card` / `card_id` |
| `created_at` | 时间 |

### 5.3 来源码（本切片必接 + 预留）

**本切片作答必写：**

| source | asset | 场景 |
|---|---|---|
| `quiz.first_correct_xp` | xp | 首答正确 XP |
| `quiz.retry_correct_xp` | xp | 重试后答对 XP |
| `quiz.first_correct_coins` | coins | 首答金币（含「用提示后仍属首答」） |
| `quiz.wrong_focus` | focus 或 yellow_heart | 答错扣心（黄心优先） |
| `quiz.reveal` | — | 揭示：无 XP/金币/专注扣减；只记会话标记 `revealed=true`，不写分录 |
| `quiz.hint_use` | hint_inventory / session_free | 用提示 |
| `quiz.yellow_drop` | yellow_heart | 答对掉落黄心 |
| `quiz.blue_consume` | blue_heart | 专注耗尽后接续消耗蓝心 |

**预留（可不实现发放，枚举可占位）：** `league.*`、`invite.*`、`iap.coins`、`shop.hint_pack`、`shop.blue_heart`、`focus.skip_coins`、`subscribe.unlimited` 等。未开放支付路径不得产生真实扣款分录。

### 5.4 幂等

1. **HTTP 幂等**：写操作必须带 `Idempotency-Key`（缺失 → `IDEMPOTENCY_KEY_REQUIRED`，400）。同一键、同一请求体重试只回放原响应，不重复写入；同一键但请求体不同 → `IDEMPOTENCY_KEY_MISMATCH`（409）。
2. **业务幂等**：`(user_id, source, dedupe_key)` 唯一。建议：
   - XP：`{session_id}:{card_id}:xp`
   - 首答金币：`{session_id}:{card_id}:first_correct_coins`
   - 答错扣心：`{session_id}:{card_id}:{attempt_id}:wrong_heart`（每次答错交互一次）
   - 提示：`{session_id}:{card_id}:hint`（同会话同题只允许一次有效提示，已提示则回放，不重复扣）
3. 同一题同一会话不得重复发放首答金币 / 首次有效答对 XP。
4. Reveal 后再答对：按**重试**结算（给 XP、不给金币）；dedupe 走 `quiz.retry_correct_xp`，不得再写 `quiz.first_correct_coins`。

### 5.5 会话扩展字段

`PracticeSession` 在现网骨架上**追加**（不得拆除既有 session_id / pack_id / node_id / cards 等）：

| 字段 | 说明 |
|---|---|
| `focus_remaining` | 当前专注 |
| `focus_daily_cap` | 当日额度 |
| `focus_next_regen_at` | 下一颗恢复时间 |
| `blue_heart_inventory` | 蓝心库存 |
| `yellow_heart_count` | 本轮黄心 |
| `yellow_heart_dropped` | 本轮已掉落次数 |
| `hint_remaining_today` | 日剩余 |
| `hint_inventory` | 已购库存 |
| `session_free_hints_remaining` | 本轮免费剩余；开局按 `hint.session_free_default`（默认 0） |
| `combo` / `max_combo` | 连对 |
| `xp_total` / `experience` | 累计 XP；`experience` 与 `xp_total` 对齐（废除恒 0） |
| `wallet.coins` / `wallet.xp_total` | 余额快照 |
| `progress_numerator` / `progress_denominator` | 进度：仅有效正确推进前进 |
| `queue` 或等价 | 待答 / 再入队顺序；服务端权威 |
| `ruleset_version` | 如 `quiz-rebuild-v1`；旧会话恢复后按新规则解释 |

`PracticeSessionCard` 追加：

| 字段 | 说明 |
|---|---|
| `needs_recall` | 是否出现「阅题思考」（仅曾错过的题为 true） |
| `ever_wrong_in_session` | 本会话是否错过 |
| `passed_in_session` | 本轮是否已正确通过 |
| `revealed` | 是否已点「答案」 |
| `hint_used_count` | 本会话本题已用提示次数 |
| `option_verdicts` | 多选过程中已判定选项（可空） |
| `browse_readonly` | 翻看态标记；由客户端按本地导航位置推导，服务端不下发浏览游标（见 §6.5） |

`PracticeSessionStatus`：`in_progress` \| `focus_exhausted` \| `completed`。`focus_remaining=0` 但本轮仍有黄心，或仍有可接续的提前持有蓝心时，保持 `in_progress`；`focus_remaining=0` 且无黄心、且无可接续蓝心时为 `focus_exhausted`。蓝心接续时 `focus_remaining` 保持 0，会话保持 `in_progress`（§7.2）。

---

## 6. 作答升版 · `POST …/answers`

### 6.1 请求

`additionalProperties: false`。必填：`card_id`、`action`。

| 字段 | 条件 | 说明 |
|---|---|---|
| `card_id` | 必填 | 当前判定题卡；非当前可判卡 → `PRACTICE_CARD_NOT_CURRENT` |
| `action` | 必填 | `judge` \| `reveal` \| `advance` |
| `option_id` | `judge` 时必填 | 本次点选的选项；单选 / 判断 / 多选统一用单选项上报 |
| `selected_option_ids` | 禁止传入 | 请求体出现 `selected_option_ids`（不论取值）→ 固定返回 `VALIDATION_ERROR`（400），不判定、不结算；判定只以 `option_id` 为准 |

禁止：`action=next|submit`。

### 6.2 `action=judge`（点选即判）

**单选 / 判断**

1. 服务端判定该 `option_id` 对错，立即结算。
2. 正确：写 XP（首答或重试规则见 §8）；可能写首答金币；连对 +1；进度前进；自动指向下一题（`auto_advance=true`，`stay_on_card=false`）；可掉落黄心（规则 §7.3）。
3. 错误：XP/金币 0；扣心（黄心优先，专注为 0 时由提前持有蓝心接续，见 §7）；连对归零；本题再入队；`stay_on_card=true`；`auto_advance=false`；须客户端再调 `advance` 离开。
4. 不存在「已选未判定」状态。

**多选（选项级）**

1. 每点一项调用一次 `judge` + 该 `option_id`。
2. 回包必须带该项 `option_verdict`（`option_id`、`selected=true`、`is_correct`）。
3. 若该项错误：整题记一次答错交互（扣心、断连对、进度不前进、再入队标记）；`stay_on_card=true`；后续须 `advance`。
   - **本次停留内**：该项判错之后，用户再点其他选项，服务端不再重复扣心、不再重复再入队、不再重复断连对；回包仍按 `option_id` 给出该项 `option_verdict`，`requeued=false`（本题已在首次错选时入队），`stay_on_card=true`。
   - **离开后再次出现**：用户点「下一题」`advance` 离开后，该题再次出现时清空上次选择与过程 verdict，重新按选项级判定；再次出现后若又错选，按新一次答错交互处理。
4. 若该项正确：累计已选正确项；未选齐全部正确项前 `card_complete=false`，不切题、进度不前进。
5. 当已选齐全部正确项且过程无未处理错选：`card_complete=true`，按答对结算（§8），`auto_advance=true`。
6. 服务端权威；客户端不得本地宣布整题正确。

### 6.3 `action=reveal`（点「答案」）

1. 回包带 `correct_option_ids` 与完整 `option_verdicts`。
2. **算答错交互**：进度不前进；断连对；本轮再入队；`stay_on_card=true`；不自动离开。
3. **不扣**专注、**不扣**黄心、**不扣**蓝心、**不扣**金币、**不扣**提示库存 / 日限。
4. 标记 `revealed=true`；之后再次答对按**重试**：给 XP、不给金币。
5. 幂等：同会话同题重复 `reveal` 只回放，不重复结算副作用。

### 6.4 `action=advance`

1. 仅用于：当前卡处于「须停留」态（答错或已 reveal）后，用户点底部「下一题」离开。`advance` **不**用于只读翻看（§6.5）。
2. 不重新判定、不改答、不发奖、不扣心。
3. 推进到队列下一张；若因此会话完成，返回 `session_status=completed` + `result`。
4. 非法时机（例如当前卡仍可继续多选且未完成）→ `PRACTICE_ACTION_MISMATCH`。

### 6.5 只读翻看

1. **固定为客户端本地浏览**：对已出现过的题，底部「上一题 / 下一题」翻看只在客户端本地切换已下发的 `cards[]`，**不调用** `advance`，也不调用 `judge` / `reveal` / `hints` / `solutions`。
2. **不新增**浏览意图字段或浏览游标接口；服务端 `current_card_id` 始终指向当前可答位置，翻看不改变它。
3. 翻看不得改答、不得改 `passed_in_session`、不得重播结算、不得重扣心、不得重发奖；从翻看返回可答位置后继续按当前卡作答。

### 6.6 响应（`PracticeAnswerResponse` 升版要点）

必含（在现网字段基础上调整）：

| 字段 | 说明 |
|---|---|
| `action` | 回显 |
| `card_id` | |
| `correct` | 本题本事件是否记为「有效正确推进」；选项级过程中可为 false |
| `card_complete` | 多选是否已完成 |
| `stay_on_card` | 是否须停留 |
| `auto_advance` | 是否应自动切题 |
| `requeued` | 是否已再入队 |
| `option_verdicts` | 选项级结果 |
| `correct_option_ids` | reveal 或完成判定后可给；未揭示的进行中多选可不给未选正确项 |
| `focus_remaining` / `yellow_heart_count` / `blue_heart_inventory` | 心状态 |
| `focus_next_regen_at` | |
| `hint_*` | 快照 |
| `combo` / `max_combo` / `combo_hit_3` | |
| `xp_total` / `experience_delta` / `coins_delta` | 废除恒 0；以账本为准 |
| `ledger_entries` | 可选：本次新写入分录摘要 |
| `rewards_flags` | 可选：打卡卡、黄心掉落、3 连命中等客户端反馈开关 |
| `session_status` / `result` | 完成时附带 |
| `account` / `next_step` / `wallet` | |

错误：缺 `Idempotency-Key` `IDEMPOTENCY_KEY_REQUIRED`（400）；传入 `selected_option_ids` `VALIDATION_ERROR`（400）；会话非活跃 `PRACTICE_SESSION_NOT_ACTIVE`（409）；专注为 0 且无黄心、蓝心用尽不可继续 `PRACTICE_FOCUS_COOLDOWN`（403，唯一码）；选项非法 `PRACTICE_OPTION_INVALID`（400）；同键不同体重试 `IDEMPOTENCY_KEY_MISMATCH`（409）。

---

## 7. 专注、蓝心、黄心

### 7.1 专注（红心能力）

1. 日额度：默认参考 `focus.daily=10`；注册日 `focus.signup_day=15`；均可配置。
2. 恢复：每 `focus.regen_seconds`（默认 600）回 1，直到 `focus_daily_cap`；**不是**清零后一次回满。
3. 答错扣 1：有黄心时先扣黄心，专注不动。
4. 点「答案」不扣专注。
5. 耗尽（`focus_remaining=0`）：无黄心且无可接续的提前持有蓝心时，`session_status=focus_exhausted`；有黄心或有可接续蓝心时保持 `in_progress`（蓝心接续见 §7.2）。半屏产品 UI 可展示跳过 / Unlimited；真实跳过见 §9。
6. 开局：读取账户当前专注（含自然恢复后的值），**不得**每局重置为 15。

### 7.2 蓝心（`blue_heart_inventory`）

1. 账号级永久库存；跨轮次。
2. 专注耗尽后自动接续；须提前持有。Owner 收口如下：
   - **接续时机与消耗**：`focus_remaining` 已为 0 时，下一次本应扣专注的答错消耗 1 颗提前持有的蓝心（来源码 `quiz.blue_consume`，`blue_heart_inventory` -1），会话保持 `in_progress`，不返回 `PRACTICE_FOCUS_COOLDOWN`。
   - **接续后专注**：`focus_remaining` 保持 0，不回满、不补 1。此后每次本应扣专注的答错同样各消耗 1 颗提前持有的蓝心，直到蓝心用尽。
   - **该次答错仍算答错**：0 XP、0 金币、断连对、再入队；`stay_on_card=true`，须 `advance` 离开。
   - **黄心优先**：有黄心时先扣黄心，专注不动，也不消耗蓝心；蓝心只在无黄心且 `focus_remaining=0` 的本应扣专注的答错时消耗。
   - **点「答案」（`reveal`）不扣蓝心**，也不扣专注、黄心。
   - **返回 `PRACTICE_FOCUS_COOLDOWN` 的条件**：本应扣专注的答错发生时，`focus_remaining=0`、无黄心、且无可接续的提前持有蓝心（蓝心用尽）。
3. 事后获得蓝心：专注已为 0 之后才获得的蓝心，不用于当前耗尽状态的接续，须等专注自然回满后才生效（服务端校验接续时机）。
4. 与黄心互斥掉落：黄心掉落要求 `blue_heart_inventory=0`。
5. 购买未开放（§9）。

### 7.3 黄心（`yellow_heart_count`）

1. 本轮临时；退出本轮 / 会话结束清零；不可购买。
2. 掉落条件（须同时）：答对、免费用户、专注仅剩 1～5、蓝心库存 = 0、本轮未达上限。
3. 单轮最多参考 `yellow_heart.max_per_session=3`。
4. 概率公式可配置；不锁死。
5. 消耗最先扣黄心。

### 7.4 顶栏映射（非新货币）

| 图标（暂用） | 能力字段 |
|---|---|
| 钥匙 | `hint_remaining_today` + 可用库存展示（产品可合成「可提示次数」） |
| 红心 | `focus_remaining` |
| 蓝心 | `blue_heart_inventory` |
| 黄心 | `yellow_heart_count` |

不新增第三类可花费币种。正式中文名待辉；契约与 API 用上表能力字段。

---

## 8. 结算表（答题写入）

| 结果 | XP | 金币 | 心 | 连对 | 进度 | 再入队 |
|---|---|---|---|---|---|---|
| 首答正确 | 配置（参考 10） | 配置（参考 +1） | 不扣；可掉黄心 | +1；计每日题量 | 前进 | 否 |
| 答错 | 0 | 0 | 黄心优先；无黄心且专注 >0 则专注 -1；无黄心且专注 =0 则消耗 1 颗可接续蓝心，专注保持 0 | 归零；**不计入**连胜今日题量 | 不前进 | 是 |
| 答错并由蓝心接续 | 0 | 0 | 蓝心 -1；专注保持 0；会话 `in_progress` | 归零；**不计入**连胜今日题量 | 不前进 | 是 |
| 重试后答对 | 给 XP | 0 | 不扣 | 从 1× 再积 | 前进 | 否 |
| 用提示后仍属首答正确 | 给 XP | 可给首答金币 | 不扣 | 倍率不生效；连续答对断开后再积规则按产品 | 前进 | 否 |
| 点「答案」 | 0 | 0 | **不扣** | 归零 | 不前进 | 是 |

唯一写入点：作答 / 揭示成功路径内调用 Economy，余额与分录在同一数据库事务内更新。收卷 / 晶石回写保留；`result` 中 `coins_earned` / XP 与账本一致。

用提示后再答对：若本题尚未有过错误判定且未 reveal，仍属首答 → 可写首答金币；连对倍率不生效。

Reveal 后再答对：固定按重试（Owner 收口 / PRD 默认）。

---

## 9. 提示、解答、商店与未开放支付

### 9.1 提示 · `POST …/hints`

1. 日上限 `hint.daily_cap`（参考 5）；`hint_remaining_today` 耗尽 → 固定 `PRACTICE_HINT_EXHAUSTED`（403），不回 `INSUFFICIENT_HINTS`。
2. 可用量 = `session_free_hints_remaining` + `hint_inventory`；优先扣 free，再扣库存；**不扣** `coins`。
3. 同题默认最多 `hint.per_card_cap` 次；超限 → `PRACTICE_HINT_CARD_CAP`。
4. 同会话同题幂等：已提示则回放，不重复扣。
5. 不得扣成负数、不得赊账。
6. 回包：`hint_text`（不得直接宣布正确答案；判断题排除错误项后仍保留两项）、库存与日剩快照。
7. Unlimited 真开通前：不得跳过库存校验。

### 9.2 解答 · `POST …/solutions` 与 followups

1. **不扣金币**。
2. **不占** AI Tutor 每日 5 次会话额度；与 Tutor 配额解耦。
3. 可保留服务端自身限流；限流耗尽 → 固定 `PRACTICE_SOLUTION_EXHAUSTED`（429），语义为 Explain 自身限流，**不是** Tutor 日 5。不使用 `PRACTICE_SOLUTION_RATE_LIMITED`。
4. 同会话同题幂等回放。

### 9.3 未开放支付 / 订阅

下列请求本切片固定失败，**不得**扣金币、不得加库存、不得回满专注、不得开通 entitlement：

| Path | 错误码 | HTTP |
|---|---|---|
| `POST …/focus-skips` | `FEATURE_NOT_STARTED` | 403 |
| `POST /v1/economy/shop/hint-packs` | `PAYMENT_NOT_OPEN` | 403 |
| `POST /v1/economy/shop/blue-hearts` | `PAYMENT_NOT_OPEN` | 403 |
| `POST /v1/economy/shop/unlimited` | `PAYMENT_NOT_OPEN` | 403 |

客户端可展示弹层与演示价（配置下发）；点击确认调用上述桩后展示未开放。`FEATURE_NOT_STARTED` 与 `PAYMENT_NOT_OPEN` 均可被客户端识别为「未接通」；focus-skips 沿用现网码以减少旧客户端歧义，商店新桩用 `PAYMENT_NOT_OPEN`。

---

## 10. 错误码

### 10.1 沿用（qh-12 已列，语义有升版者见说明）

| code | HTTP | 说明 |
|---|---|---|
| `FEATURE_NOT_STARTED` | 403 | 专注跳过等未接通 |
| `PRACTICE_MAP_NOT_READY` | 409 | 地图未就绪 |
| `PRACTICE_QUOTA_EXHAUSTED` | 429 | 日练习开局额度 |
| `PRACTICE_NO_CURRENT_NODE` / `PRACTICE_NODE_NOT_CURRENT` | 4xx | 节点 |
| `PRACTICE_NO_CARDS` | 409 | 无题卡 |
| `PRACTICE_FOCUS_COOLDOWN` | 403 | **升版**：专注为 0、等待自然恢复（且无黄心、蓝心用尽、无可接续的提前持有蓝心）；专注耗尽对外唯一码。不再表示「30 分钟一次回满冷却中」 |
| `PRACTICE_HINT_EXHAUSTED` | 403 | 日限或可用库存不足 |
| `PRACTICE_SOLUTION_EXHAUSTED` | 429 | Explain 自身限流（非 Tutor） |
| `PRACTICE_SELECTION_REQUIRED` | 400 | 缺少 `option_id`（替代旧「未选题就提交」） |
| `PRACTICE_ACTION_MISMATCH` | 400 | 非法 action（含旧 `next`/`submit`）或 advance 时机错误 |
| `PRACTICE_CARD_NOT_CURRENT` | 409 | 非当前可答卡 |
| `PRACTICE_SESSION_NOT_ACTIVE` | 409 | 会话非进行中 |
| `PRACTICE_SESSION_NOT_COMPLETED` | 409 | 结果接口在未完成时 |

### 10.2 本切片追加

| code | HTTP | 说明 |
|---|---|---|
| `PRACTICE_OPTION_INVALID` | 400 | `option_id` 不属于该卡 |
| `PRACTICE_HINT_CARD_CAP` | 403 | 同题提示次数达上限 |
| `VALIDATION_ERROR` | 400 | 请求体不合契约；含 `answers` 传入 `selected_option_ids` |
| `IDEMPOTENCY_KEY_REQUIRED` | 400 | 写操作缺 `Idempotency-Key` 或为空 |
| `IDEMPOTENCY_KEY_MISMATCH` | 409 | 同一 `Idempotency-Key` 但请求体不同 |
| `PAYMENT_NOT_OPEN` | 403 | 商店 / 订阅未接通 |
| `ECONOMY_DEDUPE_CONFLICT` | 409 | 业务幂等冲突（通常应回放 200；仅在键冲突且回放失败时） |

合并进仓时：只追加新码到现行 `ErrorBody.error.code` 枚举，不得整段替换，不得删除已有码。

---

## 11. 开局、恢复与删旧页

### 11.1 开局

1. 进入加载页同时 `POST …/practice-sessions`；成功前不得露答题页。
2. 新开 201 可扣日练习额度（沿用）；同知识点未完成 200 返回，不重复扣额。
3. 回包必须带：题序、题型、`needs_recall`、顶栏能力字段（提示日剩、库存、session free、专注、蓝心、黄心、XP/金币快照）、`ruleset_version`。
4. `session_free_hints_remaining` 初始 = 配置默认（Owner 收口：**0**）。

### 11.2 旧活跃会话

1. 升级后仍 `in_progress` 的会话：恢复时进入**新**刷题页。
2. 按新规则继续：点选即判、新专注模型、新结算；**不**保留旧「先选再提交」。
3. 不采用「旧会话只读收尾」。
4. 服务端可将会话标记 `ruleset_version=quiz-rebuild-v1`；若旧会话缺少黄心等字段，按 0 / 空队列补齐后继续。

### 11.3 删旧页

1. 删除旧刷题 UI 与旧判定客户端路径。
2. **保留**题卡、会话、日配额、晶石等数据面与相关接口骨架。
3. 知识包详情、继续学习、活跃会话恢复全部改接新页。
4. 双端（Android / iOS）+ 后端同步；鸿蒙不动。

### 11.4 求助好友

入口可渲染；点击不进入流程；无服务端求助 API；不得误调 answers/hints。

---

## 12. 客户端约束（契约层）

1. 判定与余额以服务端为准；禁止本地私自加减 XP/金币/心/库存。
2. 多选过程必须逐项上报；不得攒齐后一次提交充作选项级反馈。
3. 答错 / reveal 后必须用户点「下一题」才 `advance`；正确自动切题可直接跟 `auto_advance`。
4. 翻看已答题不重播结算音效（产品）；契约不强制音效 path。
5. 支付确认不得在未开放码之外「假成功」。
6. 平台仅 Android / iOS。

---

## 13. 与现网薄 C / B 设计的差异摘要

| 主题 | 现网 / B 设计 | 本契约 |
|---|---|---|
| 作答 action | `next\|submit` 整题提交 | `judge\|reveal\|advance` |
| 经验增量 | 恒 0 | 接账本，可非 0 |
| 专注 | 开局 15 + 30min 回满 | 日 10/注册 15 + 每 10 分钟回 1 |
| 蓝心黄心 | 无 / B 仅预留 | 本切片必落字段与规则 |
| 提示 | 仅日限 | 日限 + 库存 + session free（默认 0） |
| 答案 | 无 | `reveal`；不扣专注/金币 |
| 解答与 Tutor | 计入解答日限描述 | 不占 Tutor 日 5；不扣金币 |
| 支付 | focus-skips 403 | 保持未开放；商店桩 `PAYMENT_NOT_OPEN` |

---

## 14. 开放问题（不挡本契约；已按默认实施）

1. 支付接通：未确认前固定未开放错误码。
2. Reveal 后再答对：按重试（给 XP、不给金币）。
3. session free 默认 0。
4. 跳过动态价：配置下发；未接通不扣。
5. 蓝心 / 黄心正式中文名：待辉；API 用能力字段。

---

## 15. 本文件边界

- 已完成：覆盖架构评审必改的可读 C 契约（path / 字段 / 错误码 / 幂等 / 结算 / 心与提示 / Economy / 旧会话 / 未开放支付）。
- 未做：不进仓、不写 yaml 覆盖 `openapi-qh-12-practice.v0.1.0-C.yaml`、不写业务代码、不点全栈、不合 main、不开 Cloud、不做 UI 技术评审三行全套。
- 下一步：由 Owner 核本契约。本文件不点全栈、不合 main。

---

## 变更记录

- v0.1.2-C（2026-12-12 Asia/Shanghai）：改蓝心接续。按 Owner 收口写死：接续后 `focus_remaining` 保持 0，不回满、不补 1；专注已为 0 时下一次本应扣专注的答错消耗 1 颗提前持有的蓝心，会话保持 `in_progress`；该次答错仍 0 XP、0 金币、断连对、再入队；有黄心先扣黄心、不消耗蓝心；点「答案」不扣蓝心；蓝心用尽且专注仍为 0 时才返回 `PRACTICE_FOCUS_COOLDOWN`；事后获得蓝心须等专注自然回满才生效。同步改 §5.5 `PracticeSessionStatus` 说明、§6.2、§6.6、§7.1、§8 结算表、§10.1，并删除 §14 蓝心接续开放项。上一版：`/Users/zenghui/Documents/code/qlutch/v1.0.0/架构/C 契约 · 重新开发刷题页并删除老版本（v0.1.1-C · 2026-12-12）.md`。
- v0.1.1-C（2026-12-12 Asia/Shanghai）：收口 v0.1.0-C 的实现二选一，均为架构可选、不改产品口径。1）`selected_option_ids` 传入固定 `VALIDATION_ERROR`（400）。2）专注耗尽对外唯一码 `PRACTICE_FOCUS_COOLDOWN`（403，专注耗尽、等待自然恢复），删除 `PRACTICE_FOCUS_EXHAUSTED`，§6.6 同步。3）解答限流对外唯一码 `PRACTICE_SOLUTION_EXHAUSTED`（429，Explain 自身限流），删除 `PRACTICE_SOLUTION_RATE_LIMITED`。4）只读翻看固定为客户端本地浏览已下发 `cards[]`，不调 `advance`，不新增浏览意图字段；`advance` 只用于答错或 reveal 后点「下一题」离开。5）写操作 answers / hints / solutions / solution-followups 必须带 `Idempotency-Key`，缺失 `IDEMPOTENCY_KEY_REQUIRED`（400），读接口不要求。6）§2 商店桩路径统一为 `/v1/economy/shop/hint-packs`、`/v1/economy/shop/blue-hearts`、`/v1/economy/shop/unlimited`。7）多选错选后本次停留内后续点选不重复扣心、不重复再入队，离开后再次出现清空选择。8）§15 下一步改为由 Owner 核契约，不再以「辉确认进入完整交付并点全栈」为前置。9）核对正式 PRD：蓝心接续后专注数值未写，标明保持开放，不自行定恢复颗数。另：提示耗尽统一 `PRACTICE_HINT_EXHAUSTED`；`focus_next_regen_at` 不再与旧字段「过渡期并存」；`quiz.reveal` 只记会话标记；提示去重键固定 `{session_id}:{card_id}:hint`；账本写入固定同一事务。上一版：`/Users/zenghui/Documents/code/qlutch/v1.0.0/架构/C 契约 · 重新开发刷题页并删除老版本（v0.1.0-C · 2026-12-12）.md`。
- v0.1.0-C（2026-12-12 Asia/Shanghai）：新建。对照正式 PRD v0.1.0、架构评审 v0.1.0（有条件通过）、切片记录 Owner 收口；材料字节/md5 已核。选定保留 practice path、升版 answers 语义。不覆盖现网薄 C yaml。
