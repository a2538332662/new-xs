# 发布前回归清单（两周冲刺版）

本清单用于每次发布/合并到主分支前的“最小可信回归”。

## 0. 环境
- 后端已启动（Docker Compose 或本地），健康检查 `GET /api/health` 返回 `status=ok`
- Admin 登录可用（`/admin/api/auth/login`）

## 1. 冒烟脚本（优先）
- 执行：`bash scripts/smoke-admin.sh`
- 期望：脚本最终输出 `OK: smoke passed`

## 2. 权限与脱敏（核心）
准备 4 个管理员账号（角色：ADMIN / OPS / SUPPORT / FINANCE），对比以下行为：

### 2.1 订单
- **SUPPORT**
  - 能访问订单列表/详情
  - **金额显示 `—`**（无 `AMOUNT_READ`）
  - 收件信息 **脱敏**（姓名/手机/地址）
  - 不可见发货/备注编辑等写操作
- **OPS / ADMIN**
  - 金额可见
  - 收件信息明文可见（有 `USER_PII_READ`）
  - 有 `ORDER_WRITE` 的账号可发货/写物流/改备注

### 2.2 支付
- **FINANCE / ADMIN**
  - 支付详情：渠道交易号明文可见（`PAYMENT_SENSITIVE_READ`）
  - 支付事件：`rawBody` 明文可见
  - 金额可见（`AMOUNT_READ`）
- **非 FINANCE**
  - 无 `PAYMENT_READ` 则支付模块不可见/接口 403
  - 有 `PAYMENT_READ` 但无敏感权限时，渠道交易号/事件原文应为脱敏或 `[REDACTED]`

### 2.3 用户
- **SUPPORT**
  - 用户邮箱脱敏
  - 用户支付汇总（totalPaidCents/paymentCount/paidPaymentCount）应为 `null`/“已脱敏”
- **OPS / ADMIN**
  - 邮箱明文可见
  - 支付汇总可见（`USER_PII_READ`）

### 2.4 审计
- **FINANCE / ADMIN**
  - `diff_json` 明文可见（`AUDIT_SENSITIVE_READ`）
- **其他**
  - `diff_json` 结构化脱敏优先（email/phone/address/token/raw_body 等）
  - 非 JSON diff 走回退脱敏（至少 email/phone）

## 3. 后台自检页
- 访问 `/self-check`
- 能看到当前角色/权限列表
- “为什么看不到”的解释与实际表现一致（金额/敏感字段/按钮显隐）

## 4. 基础链路
- 下单（多 SKU）-> 支付 -> 发货 -> 收货确认（可参考现有集成测试 `OrderFlowIT`）

