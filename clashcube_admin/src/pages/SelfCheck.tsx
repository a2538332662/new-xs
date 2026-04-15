import React from 'react';
import { useAdminMe } from '../context/AdminMeContext';

const PERM_DESC: Record<string, string> = {
  DASHBOARD_READ: '查看仪表盘',
  ORDER_READ: '查看订单',
  ORDER_WRITE: '修改订单（备注/发货/物流节点）',
  PAYMENT_READ: '查看支付',
  PAYMENT_SENSITIVE_READ: '查看支付敏感字段（渠道交易号/回调原文）',
  USER_READ: '查看用户',
  USER_PII_READ: '查看用户隐私/资金汇总（邮箱明文/支付汇总/最近支付时间）',
  AUDIT_READ: '查看审计日志',
  AUDIT_SENSITIVE_READ: '查看审计敏感 diff 明文',
  ADMIN_USER_MANAGE: '管理员账号管理（创建/禁用/重置密码/改角色）',
  SKU_READ: '查看 SKU',
  SKU_WRITE: '修改 SKU（改价/上下架）',
  OPS_METRICS_READ: '查看运维指标',
  AMOUNT_READ: '查看金额字段（订单/支付）',
};

function yesNo(v: boolean) {
  return v ? '是' : '否';
}

export default function SelfCheck() {
  const { me, loading, can } = useAdminMe();

  if (loading) return <div className="text-white/60">加载中…</div>;
  if (!me) return <div className="text-white/60">未获取到当前登录信息（请重新登录）。</div>;

  const perms = [...(me.permissions || [])].sort();

  return (
    <div className="space-y-6">
      <h1 className="text-3xl font-bold tracking-tight">权限自检</h1>

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 grid md:grid-cols-2 gap-4 text-sm">
        <div>账号：{me.email}</div>
        <div>状态：{me.status}</div>
        <div>管理员ID：{me.id}</div>
        <div>角色：{(me.roleCodes || []).join(', ') || '-'}</div>
      </div>

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5">
        <div className="font-semibold mb-3">权限列表（{perms.length}）</div>
        <div className="grid md:grid-cols-2 gap-2">
          {perms.map((p) => (
            <div key={p} className="rounded-xl border border-white/10 bg-black/40 px-3 py-2 text-sm">
              <div className="font-mono text-white/90">{p}</div>
              <div className="text-xs text-white/50 mt-1">{PERM_DESC[p] || '—'}</div>
            </div>
          ))}
          {perms.length === 0 && <div className="text-sm text-white/50">（无权限）</div>}
        </div>
      </div>

      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 space-y-2 text-sm text-white/70">
        <div className="font-semibold text-white mb-2">常见“为什么看不到”的原因</div>
        <div>金额显示为 “—”：需要 <span className="font-mono text-white/90">AMOUNT_READ</span>（当前：{yesNo(can('AMOUNT_READ'))}）</div>
        <div>支付详情渠道交易号/事件原文被脱敏：需要 <span className="font-mono text-white/90">PAYMENT_SENSITIVE_READ</span>（当前：{yesNo(can('PAYMENT_SENSITIVE_READ'))}）</div>
        <div>用户邮箱/支付汇总被脱敏：需要 <span className="font-mono text-white/90">USER_PII_READ</span>（当前：{yesNo(can('USER_PII_READ'))}）</div>
        <div>审计 diff_json 看到的是脱敏版：需要 <span className="font-mono text-white/90">AUDIT_SENSITIVE_READ</span>（当前：{yesNo(can('AUDIT_SENSITIVE_READ'))}）</div>
        <div>发货/写物流/改备注按钮不可见：需要 <span className="font-mono text-white/90">ORDER_WRITE</span>（当前：{yesNo(can('ORDER_WRITE'))}）</div>
        <div>SKU 改价/上下架按钮不可见：需要 <span className="font-mono text-white/90">SKU_WRITE</span>（当前：{yesNo(can('SKU_WRITE'))}）</div>
        <div>管理员模块不可见：需要 <span className="font-mono text-white/90">ADMIN_USER_MANAGE</span>（当前：{yesNo(can('ADMIN_USER_MANAGE'))}）</div>
      </div>
    </div>
  );
}

