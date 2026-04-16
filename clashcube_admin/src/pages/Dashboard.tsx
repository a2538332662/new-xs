import React, { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { adminFetch } from '../api/client';

type Stats = {
  totalOrders: number;
  pendingPayOrders: number;
  pendingShipOrders: number;
  shippingOrders: number;
  users: number;
  payments: number;
  paidPayments: number;
  revenueCents: number;
};

type TrendPoint = {
  bucket: string;
  label: string;
  orders: number;
  paidPayments: number;
  revenueCents: number;
};

type TrendResp = {
  range: string;
  points: TrendPoint[];
};

type DistItem = { key: string; value: number };
type DistResp = { orderStatus: DistItem[]; paymentChannels: DistItem[] };
type ComparisonMetric = { key: string; current: number; previous: number };
type ComparisonResp = { range: string; metrics: ComparisonMetric[] };
type SavedView = {
  id: string;
  name: string;
  range: 'day' | 'week' | 'month' | 'year';
  startDate: string;
  endDate: string;
  createdAt: number;
};
const DASHBOARD_VIEWS_KEY = 'cc_admin_dashboard_saved_views_v1';

export default function Dashboard() {
  const nav = useNavigate();
  const [stats, setStats] = useState<Stats | null>(null);
  const [trend, setTrend] = useState<TrendResp | null>(null);
  const [dist, setDist] = useState<DistResp | null>(null);
  const [comparison, setComparison] = useState<ComparisonResp | null>(null);
  const [range, setRange] = useState<'day' | 'week' | 'month' | 'year'>('day');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [savedViews, setSavedViews] = useState<SavedView[]>([]);
  const [error, setError] = useState<string | null>(null);
  const startDateRef = useRef<HTMLInputElement>(null);
  const endDateRef = useRef<HTMLInputElement>(null);

  const openDatePicker = (ref: React.RefObject<HTMLInputElement | null>) => {
    const el = ref.current;
    if (!el) return;
    if (typeof el.showPicker === 'function') {
      el.showPicker();
    } else {
      el.focus();
    }
  };

  useEffect(() => {
    adminFetch<Stats>('/admin/api/dashboard/stats')
      .then(setStats)
      .catch((e: any) => setError(e?.message || '加载失败'));
  }, []);

  useEffect(() => {
    try {
      const raw = localStorage.getItem(DASHBOARD_VIEWS_KEY);
      if (!raw) return;
      const parsed = JSON.parse(raw);
      if (!Array.isArray(parsed)) return;
      setSavedViews(parsed);
    } catch {
      // ignore invalid local storage
    }
  }, []);

  useEffect(() => {
    const q = new URLSearchParams({ range });
    if (startDate && endDate) {
      q.set('startDate', startDate);
      q.set('endDate', endDate);
    }
    adminFetch<TrendResp>(`/admin/api/dashboard/trends?${q.toString()}`)
      .then(setTrend)
      .catch((e: any) => setError(e?.message || '趋势加载失败'));
    adminFetch<DistResp>(`/admin/api/dashboard/distributions?${q.toString()}`)
      .then(setDist)
      .catch((e: any) => setError(e?.message || '趋势加载失败'));
    adminFetch<ComparisonResp>(`/admin/api/dashboard/comparisons?${q.toString()}`)
      .then(setComparison)
      .catch((e: any) => setError(e?.message || '对比数据加载失败'));
  }, [range, startDate, endDate]);

  const saveCurrentView = () => {
    const name = window.prompt('请输入视图名称');
    if (!name || !name.trim()) return;
    const v: SavedView = {
      id: `${Date.now()}_${Math.random().toString(36).slice(2, 8)}`,
      name: name.trim(),
      range,
      startDate,
      endDate,
      createdAt: Date.now(),
    };
    const next = [v, ...savedViews].slice(0, 12);
    setSavedViews(next);
    localStorage.setItem(DASHBOARD_VIEWS_KEY, JSON.stringify(next));
  };

  const applySavedView = (v: SavedView) => {
    setRange(v.range);
    setStartDate(v.startDate || '');
    setEndDate(v.endDate || '');
  };

  const removeSavedView = (id: string) => {
    const next = savedViews.filter((v) => v.id !== id);
    setSavedViews(next);
    localStorage.setItem(DASHBOARD_VIEWS_KEY, JSON.stringify(next));
  };

  const applyPreset = (preset: 'today' | '7d' | '30d' | 'month') => {
    const now = new Date();
    const yyyy = now.getFullYear();
    const mm = String(now.getMonth() + 1).padStart(2, '0');
    const dd = String(now.getDate()).padStart(2, '0');
    const fmt = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
    if (preset === 'today') {
      setRange('day');
      setStartDate(`${yyyy}-${mm}-${dd}`);
      setEndDate(`${yyyy}-${mm}-${dd}`);
      return;
    }
    if (preset === 'month') {
      setRange('month');
      setStartDate(`${yyyy}-${mm}-01`);
      setEndDate(`${yyyy}-${mm}-${dd}`);
      return;
    }
    const days = preset === '7d' ? 6 : 29;
    const from = new Date(now);
    from.setDate(now.getDate() - days);
    setRange('month');
    setStartDate(fmt(from));
    setEndDate(fmt(now));
  };

  const exportCsv = () => {
    if (!trend) return;
    const rows: string[] = [];
    rows.push(['bucket', 'label', 'orders', 'paidPayments', 'revenueYuan'].join(','));
    trend.points.forEach((p) => {
      rows.push([p.bucket, p.label, String(p.orders), String(p.paidPayments), String((p.revenueCents / 100).toFixed(2))].map(csvEsc).join(','));
    });
    rows.push('');
    rows.push(['orderStatus', 'count'].join(','));
    (dist?.orderStatus || []).forEach((i) => rows.push([csvEsc(i.key), String(i.value)].join(',')));
    rows.push('');
    rows.push(['paymentChannel', 'count'].join(','));
    (dist?.paymentChannels || []).forEach((i) => rows.push([csvEsc(i.key), String(i.value)].join(',')));
    const content = '\uFEFF' + rows.join('\n');
    const blob = new Blob([content], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    const suffix = `${range}${startDate && endDate ? `_${startDate}_${endDate}` : ''}`;
    a.href = url;
    a.download = `dashboard_${suffix}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      <h1 className="text-3xl font-bold tracking-tight">仪表盘</h1>
      {error && <div className="bg-red-500/10 border border-red-500/30 text-red-200 rounded-2xl px-4 py-3 text-sm">{error}</div>}
      {stats && (
        <div className="grid md:grid-cols-2 xl:grid-cols-4 gap-4">
          <Card title="订单总数" value={stats.totalOrders} />
          <Card title="待支付" value={stats.pendingPayOrders} />
          <Card title="待发货" value={stats.pendingShipOrders} />
          <Card title="运输中" value={stats.shippingOrders} />
          <Card title="用户数" value={stats.users} />
          <Card title="支付单数" value={stats.payments} />
          <Card title="已支付单数" value={stats.paidPayments} />
          <Card title="已支付收入" value={`¥${Math.round(stats.revenueCents / 100).toLocaleString()}`} />
        </div>
      )}
      {comparison && (
        <div className="grid md:grid-cols-3 gap-4">
          {comparison.metrics.map((m) => (
            <CompareCard key={m.key} metric={m} />
          ))}
        </div>
      )}
      <div className="bg-black/30 border border-white/10 rounded-2xl p-5 space-y-4">
        <div className="flex items-center justify-between">
          <div className="font-semibold">趋势图表</div>
          <div className="flex gap-2 items-center flex-wrap justify-end">
            <button type="button" onClick={() => applyPreset('today')} className="px-2 py-1 rounded text-xs border border-white/20 text-white/70 hover:bg-white/10">今天</button>
            <button type="button" onClick={() => applyPreset('7d')} className="px-2 py-1 rounded text-xs border border-white/20 text-white/70 hover:bg-white/10">近7天</button>
            <button type="button" onClick={() => applyPreset('30d')} className="px-2 py-1 rounded text-xs border border-white/20 text-white/70 hover:bg-white/10">近30天</button>
            <button type="button" onClick={() => applyPreset('month')} className="px-2 py-1 rounded text-xs border border-white/20 text-white/70 hover:bg-white/10">本月</button>
            <button
              type="button"
              onClick={saveCurrentView}
              className="px-2 py-1 rounded text-xs border border-[#00c6ff]/60 text-[#00c6ff] hover:bg-[#00c6ff]/10"
            >
              保存当前视图
            </button>
            <button
              type="button"
              onClick={exportCsv}
              className="px-2 py-1 rounded text-xs border border-emerald-400/60 text-emerald-300 hover:bg-emerald-400/10"
            >
              导出CSV
            </button>
            <button
              type="button"
              onClick={() => openDatePicker(startDateRef)}
              className="relative px-2 py-1 text-xs rounded border border-white/20 bg-black text-white/80 cursor-pointer text-left min-w-[132px]"
              title="请选择年月日"
            >
              <span>{startDate || '请选择年月日'}</span>
              <input
                ref={startDateRef}
                type="date"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                className="absolute inset-0 opacity-0 pointer-events-none"
                tabIndex={-1}
                aria-hidden="true"
              />
            </button>
            <span className="text-xs text-white/50">至</span>
            <button
              type="button"
              onClick={() => openDatePicker(endDateRef)}
              className="relative px-2 py-1 text-xs rounded border border-white/20 bg-black text-white/80 cursor-pointer text-left min-w-[132px]"
              title="请选择年月日"
            >
              <span>{endDate || '请选择年月日'}</span>
              <input
                ref={endDateRef}
                type="date"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
                className="absolute inset-0 opacity-0 pointer-events-none"
                tabIndex={-1}
                aria-hidden="true"
              />
            </button>
            <button type="button" onClick={() => { setStartDate(''); setEndDate(''); }} className="px-2 py-1 rounded text-xs border border-white/20 text-white/70 hover:bg-white/10">清除日期</button>
            {(['day', 'week', 'month', 'year'] as const).map((r) => (
              <button
                key={r}
                type="button"
                onClick={() => setRange(r)}
                className={`px-3 py-1 rounded-lg text-xs border ${range === r ? 'bg-[#00c6ff] text-black border-[#00c6ff]' : 'bg-black border-white/20 text-white/80 hover:bg-white/10'}`}
              >
                {r === 'day' ? '日' : r === 'week' ? '周' : r === 'month' ? '月' : '年'}
              </button>
            ))}
          </div>
        </div>
        {savedViews.length > 0 && (
          <div className="flex flex-wrap gap-2">
            {savedViews.map((v) => (
              <div key={v.id} className="inline-flex items-center gap-1 rounded-lg border border-white/15 bg-black/40 px-2 py-1">
                <button
                  type="button"
                  onClick={() => applySavedView(v)}
                  className="text-xs text-white/80 hover:text-white"
                  title={`${v.range}${v.startDate && v.endDate ? ` | ${v.startDate}~${v.endDate}` : ''}`}
                >
                  {v.name}
                </button>
                <button
                  type="button"
                  onClick={() => removeSavedView(v.id)}
                  className="text-xs text-white/40 hover:text-rose-300"
                  aria-label={`删除视图 ${v.name}`}
                >
                  ×
                </button>
              </div>
            ))}
          </div>
        )}
        {trend && trend.points.length > 0 ? (
          <div className="grid lg:grid-cols-2 gap-4 xl:grid-cols-4">
            <LineChartCard
              title="订单/支付单趋势"
              points={trend.points}
              lineA={(p) => p.orders}
              lineB={(p) => p.paidPayments}
              legendA="订单"
              legendB="已支付单"
              onClickPoint={(p) => {
                const [from, to] = bucketToDateRange(trend.range, p.bucket);
                nav(`/orders?createdFrom=${from}&createdTo=${to}`);
              }}
            />
            <BarChartCard
              title="收入趋势（元）"
              points={trend.points}
              value={(p) => Math.round(p.revenueCents / 100)}
              onClickBar={(p) => {
                const [from, to] = bucketToDateRange(trend.range, p.bucket);
                nav(`/payments?createdFrom=${from}&createdTo=${to}&status=PAID`);
              }}
            />
            <PieLikeCard
              title="订单状态分布"
              items={dist?.orderStatus || []}
              onClickItem={(key) => nav(`/orders?status=${encodeURIComponent(key)}`)}
            />
            <PieLikeCard
              title="支付渠道占比"
              items={dist?.paymentChannels || []}
              onClickItem={(key) => nav(`/payments?channel=${encodeURIComponent(key)}`)}
            />
          </div>
        ) : (
          <div className="text-sm text-white/50">暂无趋势数据</div>
        )}
      </div>
    </div>
  );
}

function PieLikeCard({ title, items, onClickItem }: { title: string; items: DistItem[]; onClickItem?: (key: string) => void }) {
  const total = items.reduce((s, i) => s + i.value, 0);
  const colors = ['#00c6ff', '#8b5cf6', '#22c55e', '#f59e0b', '#ef4444', '#14b8a6'];
  return (
    <div className="rounded-xl border border-white/10 p-4">
      <div className="text-sm font-semibold mb-3">{title}</div>
      {items.length === 0 || total === 0 ? (
        <div className="text-xs text-white/50">暂无数据</div>
      ) : (
        <div className="space-y-2">
          {items.map((i, idx) => {
            const pct = Math.round((i.value / total) * 100);
            return (
              <button
                key={i.key}
                type="button"
                onClick={() => onClickItem?.(i.key)}
                className="space-y-1 w-full text-left hover:opacity-90"
              >
                <div className="text-xs text-white/80 flex justify-between">
                  <span>{i.key}</span>
                  <span>{i.value} ({pct}%)</span>
                </div>
                <div className="h-2 rounded bg-white/10 overflow-hidden">
                  <div className="h-full rounded" style={{ width: `${pct}%`, backgroundColor: colors[idx % colors.length] }} />
                </div>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}

function CompareCard({ metric }: { metric: ComparisonMetric }) {
  const label = metric.key === 'orders' ? '订单环比' : metric.key === 'paidPayments' ? '已支付单环比' : '收入环比';
  const delta = metric.current - metric.previous;
  const pct = metric.previous <= 0 ? (metric.current > 0 ? 100 : 0) : Math.round((delta / metric.previous) * 100);
  const up = delta >= 0;
  return (
    <div className="bg-black/30 border border-white/10 rounded-2xl p-4">
      <div className="text-xs text-white/60">{label}</div>
      <div className="mt-1 text-lg font-bold">
        {metric.key === 'revenueCents' ? `¥${Math.round(metric.current / 100).toLocaleString()}` : metric.current}
      </div>
      <div className={`text-xs mt-2 ${up ? 'text-emerald-300' : 'text-rose-300'}`}>
        {up ? '▲' : '▼'} {Math.abs(pct)}%（上期 {metric.key === 'revenueCents' ? `¥${Math.round(metric.previous / 100).toLocaleString()}` : metric.previous}）
      </div>
    </div>
  );
}

function Card({ title, value }: { title: string; value: number | string }) {
  return (
    <div className="bg-black/30 border border-white/10 rounded-2xl p-5">
      <div className="text-xs text-white/60 mb-2">{title}</div>
      <div className="text-2xl font-bold text-[#00c6ff]">{value}</div>
    </div>
  );
}

function LineChartCard({
  title,
  points,
  lineA,
  lineB,
  legendA,
  legendB,
  onClickPoint,
}: {
  title: string;
  points: TrendPoint[];
  lineA: (p: TrendPoint) => number;
  lineB: (p: TrendPoint) => number;
  legendA: string;
  legendB: string;
  onClickPoint?: (p: TrendPoint) => void;
}) {
  const w = 520;
  const h = 200;
  const pad = 24;
  const valsA = points.map(lineA);
  const valsB = points.map(lineB);
  const max = Math.max(1, ...valsA, ...valsB);
  const x = (i: number) => pad + (i * (w - pad * 2)) / Math.max(1, points.length - 1);
  const y = (v: number) => h - pad - (v / max) * (h - pad * 2);
  const path = (vals: number[]) => vals.map((v, i) => `${i === 0 ? 'M' : 'L'}${x(i)} ${y(v)}`).join(' ');
  return (
    <div className="rounded-xl border border-white/10 p-4">
      <div className="flex items-center justify-between mb-2">
        <div className="text-sm font-semibold">{title}</div>
        <div className="text-xs text-white/60">{legendA} / {legendB}</div>
      </div>
      <svg viewBox={`0 0 ${w} ${h}`} className="w-full h-52">
        <path d={path(valsA)} fill="none" stroke="#00c6ff" strokeWidth="2.5" />
        <path d={path(valsB)} fill="none" stroke="#8b5cf6" strokeWidth="2.5" />
        {points.map((p, i) => (
          <circle
            key={`${p.bucket}-${i}`}
            cx={x(i)}
            cy={y(valsA[i])}
            r={4}
            className="fill-[#00c6ff] cursor-pointer"
            onClick={() => onClickPoint?.(p)}
          />
        ))}
      </svg>
      <div className="text-[10px] text-white/40 flex justify-between">
        <span>{points[0]?.label}</span>
        <span>{points[Math.floor(points.length / 2)]?.label}</span>
        <span>{points[points.length - 1]?.label}</span>
      </div>
    </div>
  );
}

function BarChartCard({
  title,
  points,
  value,
  onClickBar,
}: {
  title: string;
  points: TrendPoint[];
  value: (p: TrendPoint) => number;
  onClickBar?: (p: TrendPoint) => void;
}) {
  const vals = points.map(value);
  const max = Math.max(1, ...vals);
  return (
    <div className="rounded-xl border border-white/10 p-4">
      <div className="text-sm font-semibold mb-2">{title}</div>
      <div className="h-52 flex items-end gap-1">
        {vals.map((v, i) => (
          <div
            key={points[i].bucket}
            title={`${points[i].label}: ${v}`}
            className="flex-1 bg-[#00c6ff]/70 hover:bg-[#00c6ff] transition-colors rounded-t cursor-pointer"
            style={{ height: `${Math.max(4, (v / max) * 100)}%` }}
            onClick={() => onClickBar?.(points[i])}
          />
        ))}
      </div>
      <div className="text-[10px] text-white/40 flex justify-between mt-2">
        <span>{points[0]?.label}</span>
        <span>{points[Math.floor(points.length / 2)]?.label}</span>
        <span>{points[points.length - 1]?.label}</span>
      </div>
    </div>
  );
}

function bucketToDateRange(range: string, bucket: string): [string, string] {
  if (range === 'day') {
    const d = bucket.split(' ')[0];
    return [d, d];
  }
  if (range === 'year') {
    const [y, m] = bucket.split('-').map((x) => Number(x));
    const from = `${y}-${String(m).padStart(2, '0')}-01`;
    const last = new Date(y, m, 0).getDate();
    const to = `${y}-${String(m).padStart(2, '0')}-${String(last).padStart(2, '0')}`;
    return [from, to];
  }
  return [bucket, bucket];
}

function csvEsc(v: string): string {
  if (v.includes(',') || v.includes('"') || v.includes('\n')) {
    return `"${v.replaceAll('"', '""')}"`;
  }
  return v;
}

