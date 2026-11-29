import { lazy, Suspense, type ReactNode } from 'react';
import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { ShieldCheck } from 'lucide-react';
import { AuthProvider, useAuth } from './auth/AuthContext';
import { LoginPage } from './auth/LoginPage';
import { AppShell } from './components/AppShell';

const operationsRoles = ['PLATFORM_ADMIN', 'TENANT_ADMIN', 'FLEET_MANAGER', 'DISPATCHER', 'DRIVER', 'ANALYST', 'AUDITOR'];
const warehouseRoles = [...operationsRoles, 'WAREHOUSE_MANAGER'];
const financeRoles = ['PLATFORM_ADMIN', 'TENANT_ADMIN', 'FINANCE_MANAGER', 'ANALYST', 'AUDITOR'];
const adminRoles = ['PLATFORM_ADMIN', 'TENANT_ADMIN'];

const DashboardPage = lazy(() => import('./pages/DashboardPage').then((module) => ({ default: module.DashboardPage })));
const LiveMapPage = lazy(() => import('./pages/LiveMapPage').then((module) => ({ default: module.LiveMapPage })));
const FleetPage = lazy(() => import('./pages/FleetPage').then((module) => ({ default: module.FleetPage })));
const DriversPage = lazy(() => import('./pages/DriversPage').then((module) => ({ default: module.DriversPage })));
const ShipmentsPage = lazy(() => import('./pages/ShipmentsPage').then((module) => ({ default: module.ShipmentsPage })));
const RoutesPage = lazy(() => import('./pages/RoutesPage').then((module) => ({ default: module.RoutesPage })));
const WarehousesPage = lazy(() => import('./pages/WarehousesPage').then((module) => ({ default: module.WarehousesPage })));
const AnalyticsPage = lazy(() => import('./pages/AnalyticsPage').then((module) => ({ default: module.AnalyticsPage })));
const FinancePage = lazy(() => import('./pages/FinancePage').then((module) => ({ default: module.FinancePage })));
const NotificationsPage = lazy(() =>
  import('./pages/NotificationsPage').then((module) => ({ default: module.NotificationsPage }))
);
const AuditPage = lazy(() => import('./pages/AuditPage').then((module) => ({ default: module.AuditPage })));
const UsersPage = lazy(() => import('./pages/UsersPage').then((module) => ({ default: module.UsersPage })));

function RequireAuth() {
  const { ready, isAuthenticated } = useAuth();
  const location = useLocation();

  if (!ready) {
    return (
      <div className="boot-screen">
        <div className="brand-mark">
          <ShieldCheck size={22} />
        </div>
        <span>Loading FleetMatrix…</span>
      </div>
    );
  }
  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }
  return <Outlet />;
}

function RoleGuard({ roles, children }: { roles: string[]; children: ReactNode }) {
  const { hasAnyRole } = useAuth();
  return hasAnyRole(roles) ? children : <Navigate to="/" replace />;
}

function NotFoundPage() {
  return (
    <div className="page-stack">
      <div className="empty-page">
        <h1>Page not found</h1>
        <p>The page you requested is not part of this control tower.</p>
        <a className="primary-button" href="/">Return to dashboard</a>
      </div>
    </div>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Suspense
          fallback={
            <div className="boot-screen">
              <div className="brand-mark">
                <ShieldCheck size={22} />
              </div>
              <span>Loading view…</span>
            </div>
          }
        >
          <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route element={<RequireAuth />}>
            <Route element={<AppShell />}>
              <Route index element={<DashboardPage />} />
              <Route path="live-map" element={<RoleGuard roles={operationsRoles}><LiveMapPage /></RoleGuard>} />
              <Route path="fleet" element={<RoleGuard roles={operationsRoles}><FleetPage /></RoleGuard>} />
              <Route path="drivers" element={<RoleGuard roles={operationsRoles}><DriversPage /></RoleGuard>} />
              <Route path="shipments" element={<RoleGuard roles={operationsRoles}><ShipmentsPage /></RoleGuard>} />
              <Route path="routes" element={<RoleGuard roles={operationsRoles}><RoutesPage /></RoleGuard>} />
              <Route path="warehouses" element={<RoleGuard roles={warehouseRoles}><WarehousesPage /></RoleGuard>} />
              <Route path="analytics" element={<RoleGuard roles={warehouseRoles}><AnalyticsPage /></RoleGuard>} />
              <Route path="finance" element={<RoleGuard roles={financeRoles}><FinancePage /></RoleGuard>} />
              <Route path="notifications" element={<NotificationsPage />} />
              <Route path="audit" element={<RoleGuard roles={['AUDITOR', ...adminRoles]}><AuditPage /></RoleGuard>} />
              <Route path="users" element={<RoleGuard roles={adminRoles}><UsersPage /></RoleGuard>} />
              <Route path="*" element={<NotFoundPage />} />
            </Route>
          </Route>
          </Routes>
        </Suspense>
      </AuthProvider>
    </BrowserRouter>
  );
}
