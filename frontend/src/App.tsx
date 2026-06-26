import { Routes, Route, Navigate } from 'react-router-dom';
import { ConfigProvider, Spin, App as AntApp } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import { AuthProvider, useAuth } from './store/AuthContext';
import Login from './pages/Login';
import Register from './pages/Register';
import Dashboard from './pages/Dashboard';
import ExamEditorPage from './pages/ExamEditorPage';
import SubmitPage from './pages/SubmitPage';
import UserManagement from './pages/UserManagement';
import TenantManagement from './pages/TenantManagement';
import StatsPage from './pages/StatsPage';
import SubmissionsPage from './pages/SubmissionsPage';
import QuestionsPage from './pages/QuestionsPage';
import StatsOverviewPage from './pages/StatsOverviewPage';
import RolesPage from './pages/RolesPage';
import PermissionsPage from './pages/PermissionsPage';
import SettingsPage from './pages/SettingsPage';
import ProfilePage from './pages/ProfilePage';
import OperationsPage from './pages/OperationsPage';
import MessagesPage from './pages/MessagesPage';
import DictionariesPage from './pages/DictionariesPage';
import MainLayout from './components/MainLayout';
import ErrorBoundary from './components/ErrorBoundary';
import './App.css';

const theme = {
  token: {
    colorPrimary: '#1677ff',
    borderRadius: 8,
    fontFamily: "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'PingFang SC', 'Microsoft YaHei', sans-serif",
    colorBgLayout: '#f5f7fa',
    colorBgContainer: '#ffffff',
    colorBgElevated: '#ffffff',
    fontSize: 14,
    colorText: '#1f1f1f',
    colorTextSecondary: '#8c8c8c',
    controlHeight: 36,
    boxShadow: '0 1px 2px 0 rgba(0, 0, 0, 0.03), 0 1px 6px -1px rgba(0, 0, 0, 0.02), 0 2px 4px 0 rgba(0, 0, 0, 0.02)',
  },
  components: {
    Layout: {
      siderBg: '#001529',
      headerBg: '#ffffff',
      bodyBg: '#f5f7fa',
    },
    Menu: {
      darkItemBg: '#001529',
      darkSubMenuItemBg: '#000c17',
      darkItemSelectedBg: '#1677ff',
    },
    Table: {
      headerBg: '#fafafa',
      rowHoverBg: '#f0f5ff',
      borderRadius: 8,
    },
    Card: {
      borderRadiusLG: 10,
    },
    Button: {
      borderRadius: 8,
    },
    Input: {
      borderRadius: 8,
    },
    Select: {
      borderRadius: 8,
    },
    Modal: {
      borderRadiusLG: 12,
    },
  },
};

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) return <div className="app-loading"><Spin size="large" /></div>;
  if (!user) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

function SuperAdminRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) return <div className="app-loading"><Spin size="large" /></div>;
  if (!user) return <Navigate to="/login" replace />;
  if (user.role !== 'SUPER_ADMIN') return <Navigate to="/dashboard" replace />;
  return <>{children}</>;
}

function AdminRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) return <div className="app-loading"><Spin size="large" /></div>;
  if (!user) return <Navigate to="/login" replace />;
  if (user.role !== 'SUPER_ADMIN' && user.role !== 'TENANT_ADMIN') return <Navigate to="/dashboard" replace />;
  return <>{children}</>;
}

function GuestRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) return <div className="app-loading"><Spin size="large" /></div>;
  if (user) return <Navigate to="/dashboard" replace />;
  return <>{children}</>;
}

function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<GuestRoute><Login /></GuestRoute>} />
      <Route path="/register" element={<GuestRoute><Register /></GuestRoute>} />
      <Route path="/submit/:examId" element={<SubmitPage />} />
      <Route path="/editor/:examId" element={<ProtectedRoute><ExamEditorPage /></ProtectedRoute>} />
      <Route element={<ProtectedRoute><MainLayout /></ProtectedRoute>}>
        <Route path="/dashboard" element={<Dashboard />} />
        <Route path="/users" element={<AdminRoute><UserManagement /></AdminRoute>} />
        <Route path="/tenants" element={<SuperAdminRoute><TenantManagement /></SuperAdminRoute>} />
        <Route path="/stats/:examId" element={<StatsPage />} />
        <Route path="/submissions/:examId" element={<SubmissionsPage />} />
        <Route path="/questions" element={<AdminRoute><QuestionsPage /></AdminRoute>} />
        <Route path="/stats" element={<StatsOverviewPage />} />
        <Route path="/roles" element={<SuperAdminRoute><RolesPage /></SuperAdminRoute>} />
        <Route path="/permissions" element={<SuperAdminRoute><PermissionsPage /></SuperAdminRoute>} />
        <Route path="/operations" element={<AdminRoute><OperationsPage /></AdminRoute>} />
        <Route path="/messages" element={<MessagesPage />} />
        <Route path="/dictionaries" element={<SuperAdminRoute><DictionariesPage /></SuperAdminRoute>} />
        <Route path="/settings" element={<SuperAdminRoute><SettingsPage /></SuperAdminRoute>} />
        <Route path="/profile" element={<ProfilePage />} />
      </Route>
      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}

export default function App() {
  return (
    <ErrorBoundary>
      <ConfigProvider locale={zhCN} theme={theme}>
        <AntApp>
          <AuthProvider>
            <AppRoutes />
          </AuthProvider>
        </AntApp>
      </ConfigProvider>
    </ErrorBoundary>
  );
}
