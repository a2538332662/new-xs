# OpenClaw Native Device Script Contract

## 1. 目标

设备侧通过预置脚本承接 OpenClaw 原生配置应用逻辑，后端只负责：

1. 生成 `openclaw.json`
2. 将配置写入临时文件
3. 调起设备脚本应用配置
4. 根据脚本返回结果更新后端状态

当前后端调用入口固定为：

`~/.openclaw/bin/apply-native-config.sh`

## 2. 调用参数

后端调用脚本时传入 3 个参数：

1. 参数 1：待应用 JSON 文件路径
2. 参数 2：`rolloutId`
3. 参数 3：`nativeConfigVersion`

示例：

```bash
~/.openclaw/bin/apply-native-config.sh /tmp/openclaw-native-rollout-xxx.json rollout-xxx 12
```

## 3. 脚本职责

脚本需要按顺序完成以下动作：

1. 校验入参是否存在
2. 校验 JSON 文件可读取且格式合法
3. 确保 `~/.openclaw` 目录存在
4. 备份当前 `~/.openclaw/openclaw.json`
5. 将新配置移动或复制到正式路径
6. 执行 `openclaw gateway restart`
7. 根据本地探活结果决定成功或失败
8. 若失败则恢复备份配置
9. 输出结构化结果 JSON

## 4. 推荐路径

正式配置路径：

`~/.openclaw/openclaw.json`

备份文件推荐路径：

`~/.openclaw/openclaw.json.bak`

或带时间戳/版本号：

`~/.openclaw/openclaw.json.bak.<timestamp>`

## 5. 标准输出

脚本应在 stdout 输出单行 JSON，推荐字段如下：

```json
{
  "success": true,
  "stage": "restart",
  "message": "gateway restart success",
  "backupPath": "/Users/demo/.openclaw/openclaw.json.bak"
}
```

字段说明：

1. `success`
   是否成功
2. `stage`
   当前结果对应阶段
   可选值建议：`validate`、`backup`、`write`、`restart`、`probe`、`rollback`
3. `message`
   面向运维的简短描述
4. `backupPath`
   备份文件路径；无备份时可为空

后端当前会优先从 stdout JSON 中读取：

1. `message`
2. `stage`
3. `backupPath`

并将其拼接进 `nativeApplyMessage`。

## 6. 退出码约定

推荐脚本使用以下退出码：

1. `0`
   全部成功
2. `11`
   JSON 校验失败
3. `12`
   写文件失败
4. `13`
   重启失败
5. `14`
   探活失败
6. `15`
   回滚失败

当前后端约定：

1. `0` 视为应用成功
2. `13` 或 `14` 视为设备已执行回滚，后端状态写为 `ROLLED_BACK`
3. 其他非 0 退出码视为 `FAILED`

## 7. 探活建议

建议按以下优先级探活：

1. 本地健康检查接口
2. `openclaw gateway status`
3. 最小模型调用自检

若探活失败，脚本应优先尝试恢复备份，再以非 0 退出码结束。

## 8. 后端联调要点

后端已提供以下接口：

1. `GET /api/device/{deviceUuid}/native-config/status`
2. `POST /api/device/{deviceUuid}/native-config/apply?force=false`
3. `POST /api/device/{deviceUuid}/native-config/rollback`

同时以下现有接口也会带上 native 状态字段：

1. `GET /api/device/config/{deviceUuid}`
2. `GET /api/device/{deviceUuid}/detail`

## 9. 注意事项

1. 当前阶段不要替换现有 `ENV_ONLY` 主链路
2. 脚本失败不能影响设备继续使用旧配置
3. 脚本输出必须尽量稳定，避免后端依赖自由文本
4. 同一设备同一时间只允许一个 native rollout 在执行
