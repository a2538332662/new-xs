# ClashCube App 需要改动的地方（从当前状态到 MVP 联调版）

> 目标：让 `clashcube-app` 具备对接后端的能力，完成设备管理（绑定/列表/在线）、设备配置（脱敏展示/下发触发）、AI 对话（发送 + 流式回推）。

## 1. 全局网络与鉴权

1. 新增统一的 API 客户端封装（例如：`src/utils/request.ts`）
   - 自动携带 `Authorization: Bearer <token>`
   - 统一处理 `Result<T>` 的 `code/message/data`
   - 对 401/403 做清理 token + 跳转登录（或提示）
2. 增加 `token` 的存储策略
   - 登录成功：`uni.setStorageSync('token', token)`
   - 进入页面：读取 token，作为请求头
3. 增加环境配置
   - `VITE_API_BASE_URL`（H5/APP）
   - `APP_API_BASE_URL` 或通过 uni 插件注入（mp-weixin）

## 2. 设备管理（tab：设备）

1. `pages/dashboard/index` 从静态数据改为：
   - 首次加载：`GET /api/device/list`
   - 列表展示：`deviceName/status/online times`
2. 扫码/绑定相关页面（若你现有“添加设备/订阅页”里已有入口）
   - 发起：`POST /api/device/bind`
   - 绑定后：刷新 `device/list`

## 3. 配置管理（tab：设置/设备配置页）

1. 设置页需要具备“设备配置读取 + 脱敏展示 + 编辑并触发下发”
   - `GET /api/device/config/{deviceUuid}`
   - `POST /api/device/config`
2. 根据 `sys_config_ack` / 后端回执状态在 UI 呈现：
   - `success`：提示“已应用/已重启就绪”
   - `failed`：展示 `error_code/error_message`

## 4. AI 对话（tab：AI助手）

当前 `pages/ai/index.vue` 是前端本地 Mock（Gemini Key、Mock chat 等）。

需要改为：
1. 发送消息
   - `POST /api/chat/send`
   - 成功后得到 `session_id/msg_id`，用于和流式回推关联
2. 流式回推
   - H5/APP：优先使用后端 SSE `GET /api/chat/stream/{deviceUuid}`
   - mp-weixin：若 SSE 不工作，需要后端兼容（但接口契约语义仍是 `chat_reply` 分片字段）
3. 停止生成
   - UI 的“停止”按钮应触发后端取消（若你不实现取消，至少在前端停止渲染，并向后端发 `cancel` 预留接口）
4. 统一错误处理
   - 设备离线：展示 `DEVICE_OFFLINE`
   - 网关不可达：展示 `GATEWAY_UNAVAILABLE`

## 5. 后续页面（可延后）

- 网络/固件/安全/语言等页：先用 `device/detail`/通用配置摘要占位
- 远程命令 `remote_cmd`：在后端实现后再接 UI（或先只做展示）

