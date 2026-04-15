import React, { useEffect, useMemo, useState } from 'react';
import { Link, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { Activity, BarChart3, Box, CreditCard, KeyRound, LogOut, PackageSearch, Shield, Smartphone, Users } from 'lucide-react';
import { getAdminToken, setAdminToken } from './api/client';
import { AdminMeProvider, useAdminHomePath, useAdminMe } from './context/AdminMeContext';
import Login from './pages/Login';
import Orders from './pages/Orders';
import OrderDetail from './pages/OrderDetail';
import Dashboard from './pages/Dashboard';
import Payments from './pages/Payments';
import PaymentDetail from './pages/PaymentDetail';
import UsersPage from './pages/Users';
import UserDetail from './pages/UserDetail';
import AuditLogs from './pages/AuditLogs';
import AdminUsers from './pages/AdminUsers';
import AdminUserDetail from './pages/AdminUserDetail';
import Skus from './pages/Skus';
import OpsMetrics from './pages/OpsMetrics';
import SelfCheck from './pages/SelfCheck';

function RequireAuth({ children }: { children: React.ReactNode }) {
  const nav = useNavigate();
  const loc = useLocation();
  const [authed, setAuthed] = useState(!!getAdminToken());

  useEffect(() => {
    const onChange = () => setAuthed(!!getAdminToken());
    window.addEventListener('storage', onChange);
    window.addEventListener('cc_admin_auth_change' as any, onChange);
    return () => {
      window.removeEventListener('storage', onChange);
      window.removeEventListener('cc_admin_auth_change' as any, onChange);
    };
  }, []);

  useEffect(() => {
    if (!authed) nav(`/login?redirect=${encodeURIComponent(loc.pathname + loc.search)}`);
  }, [authed, nav, loc.pathname, loc.search]);

  if (!authed) return null;
  return <>{children}</>;
}

function Layout({ children }: { children: React.ReactNode }) {
  return (
    <AdminMeProvider>
      <LayoutShell>{children}</LayoutShell>
    </AdminMeProvider>
  );
}

function LayoutShell({ children }: { children: React.ReactNode }) {
  const loc = useLocation();
  const { can } = useAdminMe();
  const homePath = useAdminHomePath(can);
  const onOrders = useMemo(() => loc.pathname.startsWith('/orders'), [loc.pathname]);
  const onDashboard = useMemo(() => loc.pathname.startsWith('/dashboard'), [loc.pathname]);
  const onPayments = useMemo(() => loc.pathname.startsWith('/payments'), [loc.pathname]);
  const onUsers = useMemo(() => loc.pathname.startsWith('/users'), [loc.pathname]);
  const onAudit = useMemo(() => loc.pathname.startsWith('/audit-logs'), [loc.pathname]);
  const onAdminUsers = useMemo(() => loc.pathname.startsWith('/admin-users'), [loc.pathname]);
  const onSkus = useMemo(() => loc.pathname.startsWith('/skus'), [loc.pathname]);
  const onOps = useMemo(() => loc.pathname.startsWith('/ops'), [loc.pathname]);

  return (
    <div className="min-h-screen bg-[#0b0b0c] text-white">
      <div className="fixed top-0 left-0 right-0 z-50 bg-black/60 backdrop-blur-md border-b border-white/10">
        <div className="max-w-6xl mx-auto px-6 h-16 flex items-center justify-between">
          <Link to={homePath} className="flex items-center gap-2 font-bold tracking-tight">
            <Box className="text-[#00c6ff]" size={20} />
            ClashCube Admin
          </Link>

          <div className="flex items-center gap-4">
            {can('DASHBOARD_READ') && (
              <Link
                to="/dashboard"
                className={`text-sm font-semibold px-3 py-2 rounded-lg transition-colors ${
                  onDashboard ? 'bg-white/10 text-white' : 'text-white/70 hover:text-white hover:bg-white/5'
                }`}
              >
                <span className="inline-flex items-center gap-2">
                  <BarChart3 size={16} />
                  仪表盘
                </span>
              </Link>
            )}
            {can('ORDER_READ') && <Link
              to="/orders"
              className={`text-sm font-semibold px-3 py-2 rounded-lg transition-colors ${
                onOrders ? 'bg-white/10 text-white' : 'text-white/70 hover:text-white hover:bg-white/5'
              }`}
            >
              <span className="inline-flex items-center gap-2">
                <PackageSearch size={16} />
                订单
              </span>
            </Link>}
            {can('PAYMENT_READ') && <Link
              to="/payments"
              className={`text-sm font-semibold px-3 py-2 rounded-lg transition-colors ${
                onPayments ? 'bg-white/10 text-white' : 'text-white/70 hover:text-white hover:bg-white/5'
              }`}
            >
              <span className="inline-flex items-center gap-2">
                <CreditCard size={16} />
                支付
              </span>
            </Link>}
            {can('USER_READ') && <Link
              to="/users"
              className={`text-sm font-semibold px-3 py-2 rounded-lg transition-colors ${
                onUsers ? 'bg-white/10 text-white' : 'text-white/70 hover:text-white hover:bg-white/5'
              }`}
            >
              <span className="inline-flex items-center gap-2">
                <Users size={16} />
                用户
              </span>
            </Link>}
            {can('AUDIT_READ') && <Link
              to="/audit-logs"
              className={`text-sm font-semibold px-3 py-2 rounded-lg transition-colors ${
                onAudit ? 'bg-white/10 text-white' : 'text-white/70 hover:text-white hover:bg-white/5'
              }`}
            >
              <span className="inline-flex items-center gap-2">
                <Shield size={16} />
                审计
              </span>
            </Link>}
            {can('ADMIN_USER_MANAGE') && <Link
              to="/admin-users"
              className={`text-sm font-semibold px-3 py-2 rounded-lg transition-colors ${
                onAdminUsers ? 'bg-white/10 text-white' : 'text-white/70 hover:text-white hover:bg-white/5'
              }`}
            >
              <span className="inline-flex items-center gap-2">
                <KeyRound size={16} />
                管理员
              </span>
            </Link>}
            {can('SKU_READ') && <Link
              to="/skus"
              className={`text-sm font-semibold px-3 py-2 rounded-lg transition-colors ${
                onSkus ? 'bg-white/10 text-white' : 'text-white/70 hover:text-white hover:bg-white/5'
              }`}
            >
              <span className="inline-flex items-center gap-2">
                <Smartphone size={16} />
                SKU
              </span>
            </Link>}
            {can('OPS_METRICS_READ') && <Link
              to="/ops"
              className={`text-sm font-semibold px-3 py-2 rounded-lg transition-colors ${
                onOps ? 'bg-white/10 text-white' : 'text-white/70 hover:text-white hover:bg-white/5'
              }`}
            >
              <span className="inline-flex items-center gap-2">
                <Activity size={16} />
                运维
              </span>
            </Link>}
            <button
              type="button"
              onClick={() => setAdminToken(null)}
              className="text-sm font-semibold px-3 py-2 rounded-lg text-white/70 hover:text-white hover:bg-white/5 transition-colors inline-flex items-center gap-2"
            >
              <LogOut size={16} />
              退出
            </button>
            <Link
              to="/self-check"
              className="text-sm font-semibold px-3 py-2 rounded-lg text-white/70 hover:text-white hover:bg-white/5 transition-colors"
            >
              自检
            </Link>
          </div>
        </div>
      </div>

      <div className="pt-24 px-6 pb-16">
        <div className="max-w-6xl mx-auto">{children}</div>
      </div>
    </div>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route
        path="/dashboard"
        element={
          <RequireAuth>
            <Layout>
              <Dashboard />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/orders"
        element={
          <RequireAuth>
            <Layout>
              <Orders />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/orders/:id"
        element={
          <RequireAuth>
            <Layout>
              <OrderDetail />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/payments"
        element={
          <RequireAuth>
            <Layout>
              <Payments />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/users"
        element={
          <RequireAuth>
            <Layout>
              <UsersPage />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/users/:userId"
        element={
          <RequireAuth>
            <Layout>
              <UserDetail />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/audit-logs"
        element={
          <RequireAuth>
            <Layout>
              <AuditLogs />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/admin-users"
        element={
          <RequireAuth>
            <Layout>
              <AdminUsers />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/admin-users/:adminUserId"
        element={
          <RequireAuth>
            <Layout>
              <AdminUserDetail />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/skus"
        element={
          <RequireAuth>
            <Layout>
              <Skus />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/ops"
        element={
          <RequireAuth>
            <Layout>
              <OpsMetrics />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/payments/:paymentId"
        element={
          <RequireAuth>
            <Layout>
              <PaymentDetail />
            </Layout>
          </RequireAuth>
        }
      />
      <Route
        path="/self-check"
        element={
          <RequireAuth>
            <Layout>
              <SelfCheck />
            </Layout>
          </RequireAuth>
        }
      />
      <Route path="*" element={<Login />} />
    </Routes>
  );
}

