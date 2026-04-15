# ClashCube App 改动 Plan（从现有工程到 MVP 联调版）

## Milestone 0：打通后端基座（联调准备）

1. 后端实现并部署：
   - `/api/auth/login`、`/api/auth/me`
   - `/api/device/bind`、`/api/device/unbind`、`/api/device/list`、`/api/device/{deviceUuid}/detail`
   - `/api/device/config`（POST/GET）
   - `/api/chat/send` 与 `/api/chat/stream/{deviceUuid}`（SSE）
2. 明确鉴权头与 token 生命周期
   - 约定 `Authorization: Bearer ...`
3. 在后端提供“可验证的 Mock”以便前端先行开发（尤其是 SSE 与流式分片）。

## Milestone 1：前端 API 层 + 登录态（1~2 天）

1. 新增 `src/api/*`：
   - `auth.ts`：login/me
   - `device.ts`：bind/unbind/list/detail
   - `config.ts`：get/post
   - `chat.ts`：send/stream
2. 新增 `src/utils/request.ts`：
   - 自动带 token
   - 统一处理 `Result<T>` 错误
3. 修改登录页（`pages/login`、`pages/register` 如果存在）：
   - 替换 mock/跳转为真实 `POST /api/auth/login`

交付标准：
- 任何一个页面能成功请求 `GET /api/auth/me` 并展示昵称头像。

## Milestone 2：设备管理接入（1~2 天）

1. `pages/dashboard/index`：
   - 接入 `GET /api/device/list`
   - 列表按 `status` 显示在线/离线状态
2. 扫码/绑定入口（若有）：
   - 调用 `POST /api/device/bind`
   - 完成后刷新设备列表

交付标准：
- 设备列表能正常加载，并可点击进入对应设备对话入口（或详情页）。

## Milestone 3：设置页配置接入（1~2 天）

1. 设置页新增“配置读取 + 脱敏展示 + 保存触发下发”的 UI 状态机
2. 调用：
   - `GET /api/device/config/{deviceUuid}`
   - `POST /api/device/config`
3. 展示 `configVersion/status/message`（尤其失败时的提示）

交付标准：
- 修改配置后，设置页能显示“已应用/失败原因”。

## Milestone 4：AI 对话（2~4 天）

1. 替换现有本地 Mock：
   - `POST /api/chat/send`
2. 接入 SSE：
   - `GET /api/chat/stream/{deviceUuid}?session_id=...`
   - 处理分片字段：`chunk_seq/is_final/is_end/finish_reason/text`
3. 停止生成：
   - 若后端提供取消接口：调用取消并结束 SSE
   - 若后端暂无：前端 stop 渲染并提示“可能仍在后台生成”

交付标准：
- 在 H5 与 mp-weixin 上，能够实现“发送 -> 流式打字 -> 结束事件”，并在设备离线时正确展示错误码文案。

## Milestone 5：收尾与兼容性（1 天）

1. 统一错误提示文案（基于后端 `error_code/error_message`）
2. 处理 mp-weixin 平台差异：
   - 若 SSE 不工作：要求后端提供兼容方案（轮询/WS），前端保持同样的 `chat_reply` 拼接逻辑
3. 清理/删除无用 mock 代码与无效 Gemini Key 依赖（避免泄露风险）。

## 风险与确认点（建议提前写到任务单里）

1. `mp-weixin` 是否能稳定接收 SSE（EventSource / uni-stream）。若不能，需要后端提前给兼容实现。
2. `chat_reply` 分片字段在前后端是否完全一致（尤其 `chunk_seq` 与 `is_final/is_end`）。
3. `config_version` 是否会递增并能回补（离线设备重连是否会自动下发）。

