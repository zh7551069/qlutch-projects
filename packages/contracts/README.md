# 契约包

机器可读源是 `openapi.yaml`。`gen/` 与后管使用的 TypeScript 客户端由 `task gen` 生成，不要手改。

当前包含探针 `/healthz`、`/readyz`、学习者身份域，以及知识包、预签名上传、导入受理、作业查询和跳过首包。`0.1.5-C` 另加录音页三条路径：申请录音上传、提交生成学习笔记、查询该作业。`recording` 不并入 `MaterialSource`。契约正文在 `docs/contracts/`。
