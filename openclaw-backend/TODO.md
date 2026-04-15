# backend TODO 清单

| 模块 | 当前处理方式 | TODO内容 | 期望入参 | 期望出参 |
| --- | --- | --- | --- | --- |
| 设备上线配置回补归属解析 | 先用“任一已绑定用户”作为设备归属兜底 | 后续改成按设备主归属或配置所有者做精确回补，避免多用户场景歧义 | `deviceUuid` | `ownerUserId` |
| SSE 会话反向索引 | 当前只维护 `deviceUuid:userId:sessionId -> emitter` 正向映射 | 设备离线时增加 `deviceUuid -> sessionKeys` 反向索引，向活跃会话推送离线事件并及时清理 | `deviceUuid` | 命中的 `sessionKeys` |
| 聊天回复用户路由 | 已切到 `device_chat_session` 持久映射 | 补充多实例部署下的 SSE emitter 反向索引与更细粒度告警指标 | `deviceUuid`、`sessionId` | `userId`、命中状态 |
| remote_cmd 审计增强 | 已支持真实下发、结果回流、审计表落库和查询接口 | 增加按用户/时间范围筛选与统计字段，便于后台管理与排障 | `deviceUuid`、`from`、`to`、`status` | 分页结果、统计摘要 |
| 设备配置扩展字段 | 当前仅存 `API_KEY`、模型和提示词 | 后续按 daemon 配置模型补齐 `OPENCLAW_GATEWAY_TOKEN`、`CLOUD_WS_URL` 等字段的查询与修改能力 | `deviceUuid`、`apiKey`、`gatewayToken`、`cloudWsUrl`、`llmModel` | 配置详情与下发结果 |
| 账号能力状态 | 当前未区分“未购 Key”与“可对话”账号态 | 增加账号能力状态建模（至少 `NO_KEY` / `KEY_ACTIVE`）并对外提供查询接口 | `userId` | `capabilityStatus`、提示文案 |
| 聊天前置拦截 | 当前 `/api/chat/send` 默认直接下发到设备 | 在发布 `chat_msg` 前校验账号能力；`NO_KEY` 时返回统一错误码与提示，不下发设备 | `deviceUuid`、`sessionId`、`text` | `ACCOUNT_KEY_REQUIRED` 等业务码 |
| mock 购买接口 | 当前无支付替代链路 | 提供测试专用接口，为账号写入完整最小可运行配置并触发配置下发（不依赖默认 API Key） | `userId`（或当前登录态） | 激活结果、配置下发结果、配置版本 |
| mock 下发配置模板 | 当前仅有“写入 Key”方向说明，缺少标准模板 | 明确测试期最小下发集：`API_KEY`、`OPENCLAW_GATEWAY_TOKEN`、`LLM_MODEL`、`VORTEX_OPENAI_API_KEY`（或当前 provider 等效 key） | `capabilityProfile`（可选） | 标准化 `sys_config.payload.config` |
