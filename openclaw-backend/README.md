# OpenClaw Backend (Spring Boot)

## 1. 项目说明

本服务是 OpenClaw 业务后端，负责：

1. 小程序登录与 JWT 鉴权。
2. 设备资产管理（绑定、解绑、列表、详情）。
3. 设备配置管理（`API_KEY` 加密存储、脱敏展示、下发）。
4. 通过 Redis 与 `edge-gateway` 解耦通信，处理上行/下行与状态事件。
5. 通过 SSE 向小程序回推聊天流式消息。

链路关系：

`miniapp/h5 -> backend(http+sse) -> redis <-> edge-gateway(ws) <-> daemon -> openclaw`

注意：`backend` 不直连 `edge-gateway`，两者通过同一个 Redis 交互。

## 2. 当前进度（MVP）

已完成：

1. `POST /api/auth/login`、`GET /api/auth/me`
2. `POST /api/device/bind`、`POST /api/device/unbind`、`GET /api/device/list`、`GET /api/device/{deviceUuid}/detail`
3. `POST /api/device/config`、`GET /api/device/config/{deviceUuid}`
4. `GET /api/chat/session/{deviceUuid}`、`POST /api/chat/send`、`GET /api/chat/stream/{deviceUuid}?sessionId=...`
5. Redis topic 监听与发布：
   `iot:downlink`、`iot:uplink`、`iot:status_event`
6. 协议字段对齐为 snake_case（`device_id`、`msg_id`、`session_id`、`config_version` 等）
7. 基础联调页：
   `src/main/resources/static/index.html`
8. `remote_cmd` 真实下发与 `remote_cmd_result` 回执消费（已支持落库 + 查询）

预留未完成：

1. `remote_cmd` 审计增强（例如按用户/时间的统计筛选、后台管理查询）
2. 会话映射持久化、多实例会话一致性
3. 设备离线后的 SSE 会话反向索引清理
4. 更细粒度的会话恢复与多实例状态同步

已补充：

1. 账号能力状态（`NO_KEY` / `KEY_ACTIVE`）与聊天前置拦截
2. 测试期 `mock` 开通接口（写入完整最小可运行配置并触发配置下发）
3. 手动 OpenClaw 原生配置下发接口：
   `GET /api/device/{deviceUuid}/native-config/status`
   `POST /api/device/{deviceUuid}/native-config/apply`
   `POST /api/device/{deviceUuid}/native-config/rollback`

设备侧脚本契约见：

`docs/openclaw-native-device-script.md`

## 2.1 业务流程补充（无 Key 用户）

目标流程：

1. 用户注册/登录后，即使未购买 API Key，设备仍可正常上线与启动。
2. 未开通账号发送聊天时，后端在 `POST /api/chat/send` 前置拦截，直接返回“请先购买并配置 API Key”。
3. 测试期通过 `mock` 购买接口为账号写入完整最小配置，随后触发配置下发到设备。
4. 建议最小配置集：`API_KEY`、`OPENCLAW_GATEWAY_TOKEN`、`LLM_MODEL`、`PROVIDER_BASE_URL`、provider 对应的 API Key（如 `VORTEX_OPENAI_API_KEY`）。
5. 账号状态变为可用后，再放通聊天下行。

当前状态：

* 未开通账号不会下发模型调用密钥，但设备仍可正常绑定、上线和保活。
* 已支持查询账号能力、mock 开通能力，以及在 `POST /api/chat/send` 前置拦截未开通账号。

## 3. 运行依赖

1. JDK 11+
2. MySQL 8.x
3. Redis 6.x+

默认配置在：

`src/main/resources/application.yml`

关键配置项：

1. MySQL：`spring.datasource.*`
2. Redis：`spring.redis.*`
3. JWT：`backend.jwt.*`
4. AES：`backend.security.aes-key`
5. Redis topics：`backend.redis.topics.*`
6. mock 开通请求体：`apiKey`、`gatewayToken`、`llmModel/chatModel`、`imageModel`、`imageGenerationModel`、`videoGenerationModel`、`providerBaseUrl`、`providerApiType`、`providerApiKey`、`providerApiKeyEnv`

## 4. 数据库初始化

执行：

`sql/schema.sql`

若旧库缺少 `gateway_token_masked` 列，执行：

```sql
ALTER TABLE device_config
  ADD COLUMN gateway_token_masked VARCHAR(128) DEFAULT NULL
  AFTER gateway_token_ciphertext;
```

若旧库缺少账号能力表与 provider 投影字段，执行：

```sql
CREATE TABLE IF NOT EXISTS account_capability (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    capability_status VARCHAR(32) NOT NULL DEFAULT 'NO_KEY',
    api_key_ciphertext TEXT DEFAULT NULL,
    api_key_masked VARCHAR(128) DEFAULT NULL,
    gateway_token_ciphertext TEXT DEFAULT NULL,
    gateway_token_masked VARCHAR(128) DEFAULT NULL,
    llm_model VARCHAR(128) DEFAULT NULL,
    image_model VARCHAR(128) DEFAULT NULL,
    image_generation_model VARCHAR(128) DEFAULT NULL,
    video_generation_model VARCHAR(128) DEFAULT NULL,
    provider_api_key_env VARCHAR(128) DEFAULT NULL,
    provider_base_url VARCHAR(512) DEFAULT NULL,
    provider_api_type VARCHAR(64) DEFAULT NULL,
    provider_api_key_ciphertext TEXT DEFAULT NULL,
    provider_api_key_masked VARCHAR(128) DEFAULT NULL,
    config_version BIGINT NOT NULL DEFAULT 1,
    last_activated_time DATETIME DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_capability (user_id)
);

ALTER TABLE device_config
  ADD COLUMN image_model VARCHAR(128) DEFAULT NULL AFTER llm_model,
  ADD COLUMN image_generation_model VARCHAR(128) DEFAULT NULL AFTER image_model,
  ADD COLUMN video_generation_model VARCHAR(128) DEFAULT NULL AFTER image_generation_model,
  ADD COLUMN provider_api_key_env VARCHAR(128) DEFAULT NULL AFTER video_generation_model,
  ADD COLUMN provider_base_url VARCHAR(512) DEFAULT NULL AFTER provider_api_key_env,
  ADD COLUMN provider_api_type VARCHAR(64) DEFAULT NULL AFTER provider_base_url,
  ADD COLUMN provider_api_key_ciphertext TEXT DEFAULT NULL AFTER provider_base_url,
  ADD COLUMN provider_api_key_masked VARCHAR(128) DEFAULT NULL AFTER provider_api_key_ciphertext;
```

若旧库的 `account_capability` / `device_config` 缺少多能力模型字段与 provider 扩展字段，执行：

```sql
ALTER TABLE account_capability
  ADD COLUMN image_model VARCHAR(128) DEFAULT NULL AFTER llm_model,
  ADD COLUMN image_generation_model VARCHAR(128) DEFAULT NULL AFTER image_model,
  ADD COLUMN video_generation_model VARCHAR(128) DEFAULT NULL AFTER image_generation_model,
  ADD COLUMN provider_api_key_env VARCHAR(128) DEFAULT NULL AFTER video_generation_model,
  ADD COLUMN provider_base_url VARCHAR(512) DEFAULT NULL AFTER provider_api_key_env,
  ADD COLUMN provider_api_type VARCHAR(64) DEFAULT NULL AFTER provider_base_url;

ALTER TABLE device_config
  ADD COLUMN image_model VARCHAR(128) DEFAULT NULL AFTER llm_model,
  ADD COLUMN image_generation_model VARCHAR(128) DEFAULT NULL AFTER image_model,
  ADD COLUMN video_generation_model VARCHAR(128) DEFAULT NULL AFTER image_generation_model,
  ADD COLUMN provider_api_key_env VARCHAR(128) DEFAULT NULL AFTER video_generation_model,
  ADD COLUMN provider_base_url VARCHAR(512) DEFAULT NULL AFTER provider_api_key_env,
  ADD COLUMN provider_api_type VARCHAR(64) DEFAULT NULL AFTER provider_base_url;
```

若旧库缺少远程命令审计表，执行：

```sql
CREATE TABLE IF NOT EXISTS remote_command_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    device_uuid VARCHAR(128) NOT NULL,
    command_id VARCHAR(128) NOT NULL,
    command_text TEXT DEFAULT NULL,
    timeout_sec INT DEFAULT NULL,
    operator VARCHAR(128) DEFAULT NULL,
    reason VARCHAR(512) DEFAULT NULL,
    status VARCHAR(32) NOT NULL,
    exit_code INT DEFAULT NULL,
    stdout_text MEDIUMTEXT DEFAULT NULL,
    stderr_text MEDIUMTEXT DEFAULT NULL,
    stdout_truncated TINYINT DEFAULT NULL,
    stderr_truncated TINYINT DEFAULT NULL,
    started_at BIGINT DEFAULT NULL,
    finished_at BIGINT DEFAULT NULL,
    duration_ms BIGINT DEFAULT NULL,
    message VARCHAR(512) DEFAULT NULL,
    error_code VARCHAR(64) DEFAULT NULL,
    error_message VARCHAR(512) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_command_id (command_id),
    KEY idx_device_time (device_uuid, create_time)
);
```

## 5. 本地启动（开发）

1. 准备环境变量：

```bash
export MYSQL_PASSWORD='你的mysql密码'
```

2. 打包：

```bash
mvn clean package -DskipTests
```

3. 启动：

```bash
java -jar target/backend-0.0.1-SNAPSHOT.jar
```

4. 打开联调页面：

`http://localhost:8080/index.html`

## 6. 远端部署（Docker）

已提供脚本：

`deploy.sh`

脚本特性：

1. 与 `edge-gateway/deploy.sh` 同风格（`sshpass + scp/rsync + remote docker build/run`）
2. 容器对外暴露 `8080`
3. Redis 与 MySQL 都默认连接容器外宿主机（自动识别 host gateway IP）
4. Redis topic 与网关保持一致（同一 Redis）

必要环境变量：

```bash
export REMOTE_USER='ghq'
export REMOTE_HOST='x.x.x.x'
export REMOTE_PASSWORD='你的ssh密码'
export MYSQL_PASSWORD='mysql密码'
```

可选环境变量：

```bash
export MYSQL_PORT='3306'                # 默认 3306
export MYSQL_DATABASE='openclaw_backend' # 默认 openclaw_backend
export MYSQL_USERNAME='root'             # 默认 root
export REDIS_PORT='6379'                 # 默认 6379
export HOST_PORT='8080'                  # 默认 8080
```

执行部署：

```bash
bash deploy.sh
```

## 7. API 摘要

认证：

1. `POST /api/auth/login`
2. `GET /api/auth/me`

账号能力：

1. `GET /api/account/capability`
2. `POST /api/account/mock/activate-key`
   请求体：`apiKey`、`gatewayToken`、`llmModel`、`providerApiKey`（可空，默认复用 `apiKey`）

设备：

1. `POST /api/device/bind`
2. `POST /api/device/unbind`
3. `GET /api/device/list`
4. `GET /api/device/{deviceUuid}/detail`

配置：

1. `POST /api/device/config`
2. `GET /api/device/config/{deviceUuid}`

聊天：

1. `POST /api/chat/send`
2. `GET /api/chat/session/{deviceUuid}`
3. `GET /api/chat/stream/{deviceUuid}?sessionId=...`

运维：

1. `POST /api/device/remote-command`（下发远程命令）
2. `POST /api/device/remote-command/batch`（批量下发远程命令）
3. `GET /api/device/remote-command/{commandId}`（查询单条命令记录）
4. `GET /api/device/remote-command/batch/{batchId}`（查询批次命令记录）
5. `GET /api/device/{deviceUuid}/remote-command/list?limit=20`（查询设备命令记录列表）

批量下发说明：

1. 批量接口请求体使用 `deviceUuids` 数组，并沿用单设备接口的 `command/args/timeoutSec/workDir/operator/reason` 字段。
2. 后端会为每台设备生成独立 `commandId`，同时返回一个 `batchId` 便于统一查询。
3. `GET /api/device/remote-command/batch/{batchId}` 返回该批次下所有设备的命令记录。

若数据库是旧版本，需执行以下迁移：

```sql
ALTER TABLE remote_command_record
  ADD COLUMN batch_id VARCHAR(128) DEFAULT NULL AFTER command_id,
  ADD KEY idx_batch_id (batch_id);
```
