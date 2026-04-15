# ClashCube App - 接口清单（后端对接版，MVP）

> 说明：以下接口契约来自你提供的 `clawos开发md`（PRD / backend-dev-plan / protocol / daemon-dev-plan）整理，并结合当前 `clashcube-app` 的页面结构（tab：设备 / AI助手 / 设置）。
>
> 约定：除下载等特殊接口外，所有响应都使用统一结构 `Result<T>`，成功 `code=200`。

## 0. 统一返回结构 `Result<T>`

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

- 失败：`code != 200`，`message` 面向前端展示（可直接 toast 展示），`data` 可为 `null`。

## 1. 认证接口

### 1.1 登录

- 方法：`POST`
- 路径：`/api/auth/login`
- 用途：微信登录（或开发期 mock）后换取 JWT
- 请求体（示例）：
```json
{
  "provider": "wechat",
  "code": "wx-login-code",
  "device_id": "optional-device-uuid"
}
```
- 响应体（示例）：
```json
{
  "token": "jwt-token",
  "user": { "id": "user-1", "nickname": "Alex", "avatarUrl": "..." }
}
```

### 1.2 获取当前用户

- 方法：`GET`
- 路径：`/api/auth/me`
- 用途：校验 token、拉取用户信息
- 响应体（示例）：
```json
{ "id": "user-1", "nickname": "Alex", "avatarUrl": "..." }
```

## 2. 设备接口（设备管理）

### 2.1 绑定设备

- 方法：`POST`
- 路径：`/api/device/bind`
- 用途：扫码（设备二维码 UUID / device_uuid）绑定到当前用户
- 请求体（示例）：
```json
{
  "device_uuid": "OpenClaw-XXXX",
  "verify": { "type": "optional", "value": "optional" }
}
```
- 响应体（示例）：
```json
{ "deviceId": "db-device-1", "bindStatus": "BOUND" }
```

### 2.2 解绑设备

- 方法：`POST`
- 路径：`/api/device/unbind`
- 用途：解除绑定
- 请求体（示例）：
```json
{ "device_uuid": "OpenClaw-XXXX" }
```

### 2.3 查询设备列表（含在线状态）

- 方法：`GET`
- 路径：`/api/device/list`
- 用途：tab「设备」列表展示（在线/离线）
- 响应体（示例）：
```json
{
  "items": [
    {
      "deviceUuid": "OpenClaw-XXXX",
      "deviceName": "可为空",
      "status": "ONLINE|OFFLINE|UNACTIVATED",
      "lastOnlineTime": 1678888888888,
      "lastOfflineTime": 1678887777777
    }
  ]
}
```

### 2.4 设备详情

- 方法：`GET`
- 路径：`/api/device/{deviceUuid}/detail`
- 用途：设置页 / 网络页 / 详情页所需摘要信息

## 3. 配置接口（设备配置下发）

> 与 `protocol.md` 对齐：配置下发最终会被桥接到设备侧 `sys_config`，并回执 `sys_config_ack`（含 `config_version`、`applied`、`status` 等）。

### 3.1 更新设备配置（触发下行）

- 方法：`POST`
- 路径：`/api/device/config`
- 用途：配置 API_KEY、模型参数等，并触发向设备下发
- 请求体（示例）：
```json
{
  "device_uuid": "OpenClaw-XXXX",
  "config": {
    "apiKey": "sk-xxxxx", 
    "llmModel": "gpt-4-turbo|gemini-3-flash-preview|...",
    "systemPrompt": "可为空"
  }
}
```
- 响应体（示例）：
```json
{
  "configVersion": 12,
  "status": "success|queued"
}
```

### 3.2 获取设备配置（脱敏）

- 方法：`GET`
- 路径：`/api/device/config/{deviceUuid}`
- 用途：设置页展示脱敏后的 API Key / 配置摘要
- 响应体（示例）：
```json
{
  "configVersion": 12,
  "apiKeyMasked": "sk-xxxx***xxxx",
  "llmModel": "..."
}
```

## 4. 对话接口（AI 助手）

> 与 `protocol.md` 对齐：小程序与设备通过“云端后端桥接”，后端需要生成 `session_id`、`msg_id`，并与设备侧 `chat_msg/chat_reply` 的 `payload` 字段做最小必要映射。

### 4.1 发送聊天消息

- 方法：`POST`
- 路径：`/api/chat/send`
- 用途：用户点击发送后创建消息任务并触发下行
- 请求体（示例）：
```json
{
  "device_uuid": "OpenClaw-XXXX",
  "session_id": "前端可传/后端生成",
  "role": "user",
  "text": "帮我写一首关于春天的诗",
  "stream": true,
  "metadata": { "source": "miniapp|h5|..." }
}
```
- 响应体（示例）：
```json
{
  "session_id": "session-20260402-001",
  "msg_id": "chat-msg-001",
  "status": "queued"
}
```

### 4.2 流式接收回复（SSE）

- 方法：`GET`
- 路径：`/api/chat/stream/{deviceUuid}`
- 用途：接收设备侧 `chat_reply` 分片，并在 UI 中逐步拼接
- Query（建议）：
  - `session_id=...`
  - `after_chunk_seq=...`（可选，便于重连续传）
- 事件（建议命名，与 `protocol.md` payload 对齐）：
  - `message`：普通分片（包含 `chunk_seq`、`is_final`、`is_end`、`finish_reason` 等）
  - `error`：失败事件（包含 `error_code/error_message`）

> 注意：如果 `mp-weixin` 端的 SSE 支持不足，需要后端增加兼容接口（例如 WebSocket 或轮询），但接口契约依然应复用 `chat_reply` 的字段语义。

## 5. 运维预留（可延后）

### 5.1 远程命令（预留）

- 方法：`POST`
- 路径：`/api/device/remote-command`
- 用途：下发 `remote_cmd`（未来阶段）

