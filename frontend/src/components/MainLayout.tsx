import { useState, useEffect, useMemo, useCallback } from 'react';
import { Outlet, useNavigate, useLocation, Link } from 'react-router-dom';
import { Layout, Menu, Button, Typography, Dropdown, Breadcrumb, Avatar, Space, Badge, theme, List, Empty, Popover } from 'antd';
import type { MenuProps } from 'antd';
import {
  FormOutlined, BookOutlined, BarChartOutlined, TeamOutlined,
  ApartmentOutlined, SafetyOutlined, KeyOutlined, SettingOutlined,
  UserOutlined, MenuFoldOutlined, MenuUnfoldOutlined, LogoutOutlined,
  HomeOutlined, BellOutlined, QuestionCircleOutlined, CheckCircleOutlined,
  WarningOutlined, InfoCircleOutlined,
} from '@ant-design/icons';
import { useAuth } from '../store/AuthContext';
import api from '../api/client';

const { Sider, Header, Content } = Layout;
const { Text } = Typography;
const { useToken } = theme;

type MenuItem = Required<MenuProps>['items'][number];

function item(label: string, key: string, icon?: React.ReactNode, children?: MenuItem[]): MenuItem {
  return { key, icon, label, children } as MenuItem;
}

function buildMenu(role: string): MenuItem[] {
  const isSuper = role === 'SUPER_ADMIN';
  const isAdmin = role === 'SUPER_ADMIN' || role === 'TENANT_ADMIN';

  return [
    item('问卷中心', 'survey-group', <FormOutlined />, [
      item('我的问卷', '/dashboard'),
    ]),
    item('题库管理', 'question-group', <BookOutlined />, [
      item('题目列表', '/questions'),
    ]),
    item('数据统计', 'stats-group', <BarChartOutlined />, [
      item('统计概览', '/stats'),
    ]),
    item('消息通知', 'message-group', <BellOutlined />, [
      item('消息管理', '/messages'),
    ]),
    ...(isAdmin ? [
      item('系统管理', 'sys-group', <SettingOutlined />, [
        ...(isAdmin ? [item('用户管理', '/users')] : []),
        ...(isSuper ? [item('租户管理', '/tenants')] : []),
        ...(isSuper ? [item('数据字典', '/dictionaries')] : []),
        ...(isSuper ? [item('角色管理', '/roles')] : []),
        ...(isSuper ? [item('权限管理', '/permissions')] : []),
        ...(isSuper ? [item('操作日志', '/operations')] : []),
        ...(isSuper ? [item('系统设置', '/settings')] : []),
      ]),
    ] : []),
    item('个人中心', 'profile-group', <UserOutlined />, [
      item('个人信息', '/profile'),
    ]),
  ];
}

function getSelectedKey(pathname: string): string {
  if (pathname.startsWith('/stats/')) return '/stats';
  const top = '/' + pathname.split('/')[1];
  return top;
}

const groupKeys = ['survey-group', 'question-group', 'stats-group', 'sys-group', 'profile-group'];

const ROLE_LABELS: Record<string, string> = {
  SUPER_ADMIN: '超级管理员',
  TENANT_ADMIN: '租户管理员',
  USER: '普通用户',
};

const ROLE_COLORS: Record<string, string> = {
  SUPER_ADMIN: '#ff4d4f',
  TENANT_ADMIN: '#faad14',
  USER: '#1677ff',
};

export default function MainLayout() {
  const [collapsed, setCollapsed] = useState(false);
  const [openKeys, setOpenKeys] = useState<string[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [notifList, setNotifList] = useState<any[]>([]);
  const navigate = useNavigate();
  const location = useLocation();
  const { user, logout } = useAuth();
  const { token } = useToken();

  const refreshNotifs = useCallback(async () => {
    try {
      const [countRes, listRes] = await Promise.all([
        api.get('/messages/unread-count'),
        api.get('/messages', { params: { page: 0, size: 10, isRead: false } }),
      ]);
      setUnreadCount(countRes.data.count || 0);
      setNotifList(listRes.data.content || []);
    } catch {
      // silent
    }
  }, []);

  useEffect(() => {
    refreshNotifs();
    const timer = setInterval(refreshNotifs, 30000);
    return () => clearInterval(timer);
  }, [refreshNotifs]);

  useEffect(() => {
    const path = location.pathname;
    const top = '/' + path.split('/')[1];
    for (const gk of groupKeys) {
      const items = buildMenu(user?.role || 'USER');
      const group = items.find(i => i && typeof i === 'object' && 'key' in i && (i as any).key === gk) as any;
      if (group?.children?.some((c: any) => c.key === top)) {
        if (!openKeys.includes(gk)) {
          setOpenKeys(prev => [...prev, gk]);
        }
        break;
      }
    }
  }, [location.pathname, user?.role]);

  const breadcrumbMap: Record<string, string> = {
    '/dashboard': '我的问卷',
    '/questions': '题目列表',
    '/stats': '统计概览',
    '/users': '用户管理',
    '/tenants': '租户管理',
    '/dictionaries': '数据字典',
    '/roles': '角色管理',
    '/permissions': '权限管理',
    '/settings': '系统设置',
    '/operations': '操作日志',
    '/messages': '消息管理',
    '/profile': '个人信息',
  };

  const breadcrumbItems = useMemo(() => {
    const path = location.pathname;
    const items: { title: React.ReactNode }[] = [{ title: <Link to="/dashboard"><HomeOutlined /> 首页</Link> }];
    if (path.startsWith('/stats/')) {
      items.push({ title: <Link to="/stats">统计概览</Link> });
      items.push({ title: '详细统计' });
    } else if (path.startsWith('/submissions/')) {
      items.push({ title: <Link to="/stats">统计概览</Link> });
      items.push({ title: '答卷列表' });
    } else if (path.startsWith('/editor/')) {
      items.push({ title: '编辑问卷' });
    } else {
      const name = breadcrumbMap[path];
      if (name) items.push({ title: name });
    }
    return items;
  }, [location.pathname]);

  if (!user) return null;

  const menuItems = buildMenu(user.role);
  const selectedKey = getSelectedKey(location.pathname);

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider
        collapsible
        collapsed={collapsed}
        onCollapse={setCollapsed}
        trigger={null}
        theme="dark"
        width={240}
        style={{
          borderRight: 'none',
          boxShadow: '2px 0 8px rgba(0,0,0,0.15)',
          position: 'fixed',
          left: 0,
          top: 0,
          bottom: 0,
          zIndex: 100,
        }}
      >
        <div style={{
          height: 64,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          borderBottom: '1px solid rgba(255,255,255,0.1)',
          gap: 10,
        }}>
          <div style={{
            width: 32,
            height: 32,
            borderRadius: 8,
            background: 'linear-gradient(135deg, #1677ff 0%, #4096ff 100%)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: 16,
            color: '#fff',
            fontWeight: 700,
          }}>
            {collapsed ? 'H' : 'H'}
          </div>
          {!collapsed && (
            <Text style={{ color: '#fff', fontSize: 16, fontWeight: 600, letterSpacing: 1 }}>
              快乐学习
            </Text>
          )}
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[selectedKey]}
          openKeys={collapsed ? [] : openKeys}
          onOpenChange={setOpenKeys}
          items={menuItems}
          onClick={({ key }) => {
            if (key.startsWith('/')) navigate(key);
          }}
          style={{ borderInlineEnd: 'none', padding: '8px 0', overflowY: 'auto', overflowX: 'hidden', maxHeight: 'calc(100vh - 64px)' }}
        />
      </Sider>

      <Layout style={{ marginLeft: collapsed ? 80 : 240, transition: 'margin-left 0.2s' }}>
        <Header style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          background: '#fff',
          padding: '0 24px',
          height: 64,
          boxShadow: '0 1px 4px rgba(0,0,0,0.08)',
          position: 'sticky',
          top: 0,
          zIndex: 99,
        }}>
          <Space size={16}>
            <Button
              type="text"
              icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
              onClick={() => setCollapsed(!collapsed)}
              style={{ fontSize: 16, width: 40, height: 40 }}
            />
          </Space>

          <Space size={16}>
            <Button
              type="text"
              icon={<QuestionCircleOutlined />}
              style={{ fontSize: 16, width: 40, height: 40 }}
            />
            <Popover
              trigger="click"
              placement="bottomRight"
              title={
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <span>通知</span>
                  {unreadCount > 0 && (
                    <Button type="link" size="small" onClick={async () => {
                      await api.put('/messages/read-all');
                      refreshNotifs();
                    }}>
                      全部已读
                    </Button>
                  )}
                </div>
              }
              content={
                <div style={{ width: 320 }}>
                  {notifList.length === 0 ? (
                    <Empty description="暂无通知" style={{ padding: '24px 0' }} />
                  ) : (
                    <>
                      <List
                        size="small"
                        dataSource={notifList}
                        renderItem={(item: any) => (
                          <List.Item
                            style={{ cursor: 'pointer', opacity: item.read ? 0.6 : 1, padding: '8px 0' }}
                            onClick={async () => {
                              await api.put(`/messages/${item.id}/read`);
                              refreshNotifs();
                            }}
                          >
                            <List.Item.Meta
                              avatar={
                                item.type === 'success' ? <CheckCircleOutlined style={{ color: '#52c41a', fontSize: 16 }} /> :
                                item.type === 'warning' ? <WarningOutlined style={{ color: '#faad14', fontSize: 16 }} /> :
                                <InfoCircleOutlined style={{ color: '#1677ff', fontSize: 16 }} />
                              }
                              title={<span style={{ fontSize: 13, fontWeight: item.read ? 400 : 500 }}>{item.title}</span>}
                              description={<span style={{ fontSize: 12 }}>{item.content}</span>}
                            />
                          </List.Item>
                        )}
                      />
                      <div style={{ textAlign: 'center', borderTop: '1px solid #f0f0f0', paddingTop: 8 }}>
                        <Button type="link" size="small" onClick={() => navigate('/messages')}>查看全部消息</Button>
                      </div>
                    </>
                  )}
                </div>
              }
            >
              <Badge count={unreadCount} size="small">
                <Button
                  type="text"
                  icon={<BellOutlined />}
                  style={{ fontSize: 16, width: 40, height: 40 }}
                />
              </Badge>
            </Popover>
            <Dropdown
              menu={{
                items: [
                  {
                    key: 'user-info',
                    disabled: true,
                    label: (
                      <div style={{ padding: '4px 0' }}>
                        <div style={{ fontWeight: 600, fontSize: 14 }}>{user.nickname || user.username}</div>
                        <div style={{ fontSize: 12, color: '#8c8c8c' }}>
                          <span style={{
                            display: 'inline-block',
                            width: 6,
                            height: 6,
                            borderRadius: '50%',
                            background: ROLE_COLORS[user.role] || '#1677ff',
                            marginRight: 6,
                          }} />
                          {ROLE_LABELS[user.role] || user.role}
                        </div>
                      </div>
                    ),
                  },
                  { type: 'divider' },
                  { key: 'profile', icon: <UserOutlined />, label: '个人信息', onClick: () => navigate('/profile') },
                  { type: 'divider' },
                  { key: 'logout', icon: <LogoutOutlined />, label: '退出登录', onClick: logout, danger: true },
                ],
              }}
              placement="bottomRight"
              trigger={['click']}
            >
              <div style={{
                cursor: 'pointer',
                display: 'flex',
                alignItems: 'center',
                gap: 10,
                padding: '6px 12px',
                borderRadius: 8,
                transition: 'background 0.2s',
              }}
              onMouseEnter={e => (e.currentTarget.style.background = '#f5f5f5')}
              onMouseLeave={e => (e.currentTarget.style.background = 'transparent')}
              >
                <Avatar
                  size={36}
                  style={{
                    background: `linear-gradient(135deg, ${ROLE_COLORS[user.role] || '#1677ff'}, ${ROLE_COLORS[user.role] || '#4096ff'}88)`,
                    fontWeight: 600,
                    fontSize: 14,
                  }}
                >
                  {(user.nickname || user.username || '').charAt(0).toUpperCase()}
                </Avatar>
                <div style={{ lineHeight: 1.3 }}>
                  <div style={{ fontWeight: 500, fontSize: 14 }}>{user.nickname || user.username}</div>
                  <div style={{ fontSize: 11, color: '#8c8c8c' }}>{ROLE_LABELS[user.role] || user.role}</div>
                </div>
              </div>
            </Dropdown>
          </Space>
        </Header>

        <Content style={{ margin: 24, minHeight: 280 }}>
          <Breadcrumb items={breadcrumbItems} style={{ marginBottom: 16 }} />
          <div className="page-container">
            <Outlet />
          </div>
        </Content>
      </Layout>
    </Layout>
  );
}
