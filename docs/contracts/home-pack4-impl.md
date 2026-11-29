# 高保真首页包 4 实现说明

- 产品线：Qlutch。
- 对照基线：`origin/main@0a215e4f14c8ef498392ea8a4f5dc99f9ba2defc`（PR#33 普通 merge，包 3 已合入）。不是 E1 基线 `826ac56b`。
- 范围：只做包 4。消费已进仓的 `GET /v1/home`，不新增生产写接口。
- 未做：包 5 知识包列表 `GET /v1/knowledge/packs`。未改 `info.version`（仍是 `0.1.3-C`）。未部署，未改 ECS / Worker / env。未更新 E1 对照基线。

包 3 已经让无卡的 `online_challenges.items` 为空，并让三端因此隐藏「线上挑战」。那只是空数据上的壳。本包补上邀请卡第一次进入某用户成功响应时起 10 秒、之后按本次 `server_time` 回 `remaining_seconds`、归零后该卡不再出现，以及服务端记下超时转推。

现在没有生产路径能写出邀请卡。测试通过进程内装具种下一张卡，再走真正的 `GET /v1/home`。转推对象的顺序没有升锁：装具给出一个学习者队列，一次只展示给队首尚未看过的人。某次成功读取发现窗口已尽（剩余秒向下取整后为 0，或已到 `expires_at`）时，服务端记下从当前观看者到下一位的转推。下一位要等自己的成功响应才开始新的 10 秒，不从别人超时的时刻起算。队列用尽时仍然记下转推，目标为空，卡离开首页。

`online_challenges` 与 `friend_pk` 都只下发 `items`。服务端不为线上挑战补空态标题或空态文案。好友 PK 继续不带剩余秒。三端用同一条 `inviteVisible`：进度条只吃服务端 `remaining_seconds`；剩余秒已是 0，或 `expires_at` 不晚于本次 `server_time`，就不画这张卡。设备时钟不参与这个判断。
