# OpenClaw 后端-小程序对接接口文档

## 1. 概述

本文件用于微信小程序与 `backend` 对接，覆盖登录、设备管理、能力态查询、聊天发送与 SSE 拉流。

当前基础地址（联调环境）：

- `https://api.arborverse.cn`

统一响应结构（除 SSE）：

```json
{
  "code": 200,
  "message": "success",
  "errorCode": null,
  "data": {}
}
```

## 2. 鉴权规则

- 除 `POST /api/auth/login` 外，`/api/**` 其他接口都需要 JWT。
- Header：`Authorization: Bearer <token>`
- 鉴权失败返回：`code=401`，`message=未登录或登录已失效`

## 3. 接口清单（小程序必需）

### 3.1 登录

`POST /api/auth/login`

请求体：

```json
{
  "openId": "wx-openid-xxx",
  "nickname": "可选",
  "avatarUrl": "可选"
}
```

约束：

- `openId` 必填

返回 `data`：

```json
{
  "token": "jwt-token",
  "userId": 10,
  "openId": "wx-openid-xxx",
  "nickname": "昵称",
  "avatarUrl": null
}
```

---

### 3.2 获取当前用户

`GET /api/auth/me`

返回当前登录用户资料。

---

### 3.3 绑定设备

`POST /api/device/bind`

请求体：

```json
{
  "deviceUuid": "00:16:96:ee:70:22",
  "deviceName": "可选"
}
```

约束：

- `deviceUuid` 必填

---

### 3.4 解绑设备

`POST /api/device/unbind`

请求体：

```json
{
  "deviceUuid": "00:16:96:ee:70:22"
}
```

---

### 3.5 设备列表

`GET /api/device/list`

返回 `data` 为数组，元素示例：

```json
{
  "deviceUuid": "00:16:96:ee:70:22",
  "deviceName": "e2e-device",
  "status": "ONLINE",
  "activated": 1,
  "lastOnlineTime": "2026-04-04T03:06:18",
  "lastOfflineTime": "2026-04-04T03:03:23",
  "daemonVersion": null
}
```

状态含义（当前可见）：

- `ONLINE` 在线
- 其他值按后端返回显示（建议前端做未知值兜底）

---

### 3.6 设备详情

`GET /api/device/{deviceUuid}/detail`

返回包含设备信息与配置脱敏信息（`config` 可能为 `null`）。

---

### 3.7 账号能力查询

`GET /api/account/capability`

返回示例：

```json
{
  "capabilityStatus": "NO_KEY",
  "chatEnabled": false,
  "apiKeyMasked": null,
  "gatewayTokenMasked": null,
  "llmModel": null,
  "providerApiKeyEnv": null,
  "providerApiKeyMasked": null,
  "configVersion": null,
  "lastActivatedTime": null
}
```

能力态：

- `NO_KEY`：未开通，不允许聊天
- `KEY_ACTIVE`：已开通，允许聊天

---

### 3.8 mock 开通能力（测试期）

`POST /api/account/mock/activate-key`

请求体：

```json
{
  "apiKey": "sk-xxxx",
  "llmModel": "moonshot/kimi-k2.5",
  "providerApiKey": "可空，默认复用 apiKey"
}
```

说明：

- 当前后端实现中 `gatewayToken` 默认固定为 `123456`，小程序可不传。
- 该接口主要用于测试环境替代真实支付开通流程。

返回示例：

```json
{
  "capability": {
    "capabilityStatus": "KEY_ACTIVE",
    "chatEnabled": true,
    "apiKeyMasked": "sk-4***FLzr",
    "gatewayTokenMasked": "****",
    "llmModel": "moonshot/kimi-k2.5",
    "providerApiKeyEnv": "VORTEX_OPENAI_API_KEY",
    "providerApiKeyMasked": "sk-4***FLzr",
    "configVersion": 3,
    "lastActivatedTime": "2026-04-04T12:00:00"
  },
  "syncedDeviceCount": 1,
  "pushedDeviceCount": 1
}
```

---

### 3.9 发送聊天

`POST /api/chat/send`

请求体：

```json
{
  "deviceUuid": "00:16:96:ee:70:22",
  "text": "你好",
  "sessionId": "可空，后端可自动生成",
  "stream": true
}
```

约束：

- `deviceUuid` 必填
- `text` 必填

返回示例：

```json
{
  "msgId": "uuid",
  "sessionId": "uuid-or-client-session",
  "deviceUuid": "00:16:96:ee:70:22"
}
```

---

### 3.10 聊天流（SSE）

`GET /api/chat/stream/{deviceUuid}?sessionId=xxx`

请求头建议：

- `Accept: text/event-stream`
- `Authorization: Bearer <token>`

事件格式：

```text
event:connected
data:connected

event:chat_reply
data:{"role":"assistant","text":"OK","session_id":"xxx","chunk_seq":1,"is_final":false,"is_end":false}

event:chat_reply
data:{"role":"assistant","text":"OK","session_id":"xxx","chunk_seq":2,"is_final":true,"is_end":true,"finish_reason":"stop"}

event:done
data:done
```

字段说明（`chat_reply.data`）：

- `text`：当前分片文本
- `session_id`：会话 ID
- `chunk_seq`：分片序号（可能偶发乱序，前端不要强依赖严格递增）
- `is_final`：是否最终分片
- `is_end`：是否会话消息结束
- `error_code` / `error_message`：失败时返回（如 `CHAT_EXECUTION_FAILED`）

## 4. 小程序推荐时序

1. `POST /api/auth/login` 获取 token。
2. `POST /api/device/bind`（首次）或 `GET /api/device/list`（已绑定用户）。
3. 进入聊天页前先调用 `GET /api/account/capability`：
   - `chatEnabled=false` 时禁用输入框并提示“请先购买并配置 API Key”。
   - `chatEnabled=true` 时允许发言。
4. 建立 SSE：`GET /api/chat/stream/{deviceUuid}?sessionId=...`。
5. 用户发送：`POST /api/chat/send`（使用同一个 `sessionId`）。
6. 持续消费 `chat_reply`，收到 `done` 后结束本轮渲染。

## 5. 错误码与处理建议

- `401`：未登录或登录失效。前端应清 token 并跳登录。
- `403 + ACCOUNT_KEY_REQUIRED`：未开通能力。前端展示能力开通引导。
- `403`（无 `errorCode`）：通常为设备未绑定或无权限。
- `404`：设备不存在或配置不存在。
- `410`：`/api/device/config` 已废弃，不应再调用。
- `500`：服务异常，前端提示稍后重试并可重建 SSE。

## 6. 已废弃接口

- `POST /api/device/config`：已废弃，固定返回 `410`。

建议小程序只使用本文件 3.1 ~ 3.10 所列接口。
