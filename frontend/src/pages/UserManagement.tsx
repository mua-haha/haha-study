import { useEffect, useState, useCallback } from 'react';
import { Table, Button, Modal, Form, Input, Select, Space, Tag, Typography, App, Avatar, Tooltip, Popconfirm, Card, Row, Col, Statistic, Switch } from 'antd';
import { PlusOutlined, EditOutlined, UserOutlined, TeamOutlined, SafetyOutlined, DeleteOutlined, ReloadOutlined, KeyOutlined } from '@ant-design/icons';
import { searchUsers, createUser, updateUser, updateUserRole, deleteUser, toggleUserEnabled, resetPassword, UserItem } from '../api/users';
import { listTenants, TenantItem } from '../api/tenants';
import { useAuth as useAuthContext } from '../store/AuthContext';

const { Title, Text } = Typography;

const ROLE_COLORS: Record<string, string> = {
  SUPER_ADMIN: '#ff4d4f',
  TENANT_ADMIN: '#faad14',
  USER: '#1677ff',
};

const ROLE_LABELS: Record<string, string> = {
  SUPER_ADMIN: '超级管理员',
  TENANT_ADMIN: '租户管理员',
  USER: '普通用户',
};

const ROLE_ICONS: Record<string, React.ReactNode> = {
  SUPER_ADMIN: <SafetyOutlined />,
  TENANT_ADMIN: <TeamOutlined />,
  USER: <UserOutlined />,
};

export default function UserManagement() {
  const { user } = useAuthContext();
  const { message } = App.useApp();
  const [data, setData] = useState<UserItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [createOpen, setCreateOpen] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [editingUser, setEditingUser] = useState<UserItem | null>(null);
  const [tenants, setTenants] = useState<TenantItem[]>([]);
  const [form] = Form.useForm();
  const [editForm] = Form.useForm();

  const [searchText, setSearchText] = useState('');
  const [roleFilter, setRoleFilter] = useState<string | undefined>(undefined);
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const pageSize = 10;

  const [resetResultOpen, setResetResultOpen] = useState(false);
  const [resetNewPassword, setResetNewPassword] = useState('');

  const isSuper = user?.role === 'SUPER_ADMIN';

  const fetch = useCallback(async (p: number) => {
    setLoading(true);
    try {
      const res = await searchUsers({ page: p, size: pageSize, search: searchText || undefined, role: roleFilter || undefined });
      setData(res.content);
      setTotal(res.totalElements);
      setPage(res.page);
    } catch (err: any) {
      message.error(err.response?.data?.error || `请求失败 (${err.response?.status || '网络错误'})`);
    } finally {
      setLoading(false);
    }
  }, [searchText, roleFilter, message]);

  useEffect(() => { fetch(0); }, [fetch]);

  useEffect(() => {
    if (createOpen || editOpen) {
      listTenants().then(res => {
        const list = Array.isArray(res) ? res : (res as any).content || [];
        if (isSuper) {
          setTenants(list);
        } else {
          setTenants(list.filter((t: TenantItem) => t.id === user?.tenantId));
        }
      }).catch(() => {});
    }
  }, [createOpen, editOpen, isSuper, user?.tenantId]);

  const handleCreate = async (values: any) => {
    try {
      await createUser(values);
      message.success('用户创建成功');
      setCreateOpen(false);
      form.resetFields();
      fetch(0);
    } catch (err: any) {
      message.error(err.response?.data?.error || '创建失败');
    }
  };

  const handleEdit = (record: UserItem) => {
    setEditingUser(record);
    editForm.setFieldsValue({
      nickname: record.nickname,
      role: record.role,
      tenantId: record.tenantId,
    });
    setEditOpen(true);
  };

  const handleEditSave = async (values: any) => {
    if (!editingUser) return;
    try {
      await updateUser(editingUser.id, values);
      message.success('用户已更新');
      setEditOpen(false);
      setEditingUser(null);
      fetch(page);
    } catch (err: any) {
      message.error(err.response?.data?.error || '更新失败');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteUser(id);
      message.success('已删除');
      fetch(page);
    } catch (err: any) {
      message.error(err.response?.data?.error || '删除失败');
    }
  };

  const handleToggleEnabled = async (record: UserItem, checked: boolean) => {
    try {
      await toggleUserEnabled(record.id, checked);
      message.success(checked ? '已启用' : '已禁用');
      fetch(page);
    } catch (err: any) {
      message.error(err.response?.data?.error || '操作失败');
    }
  };

  const handleResetPassword = async (record: UserItem) => {
    try {
      const res = await resetPassword(record.id);
      setResetNewPassword(res.newPassword);
      setResetResultOpen(true);
      message.success('密码已重置');
    } catch (err: any) {
      message.error(err.response?.data?.error || '重置失败');
    }
  };

  const columns = [
    {
      title: '用户', dataIndex: 'username', key: 'username',
      render: (username: string, record: UserItem) => (
        <Space>
          <Avatar
            size={36}
            style={{ background: `linear-gradient(135deg, ${ROLE_COLORS[record.role] || '#1677ff'}, ${ROLE_COLORS[record.role] || '#4096ff'}88)` }}
          >
            {(record.nickname || username || '').charAt(0).toUpperCase()}
          </Avatar>
          <div>
            <Text strong>{record.nickname || username}</Text>
            {record.nickname && <Text type="secondary" style={{ display: 'block', fontSize: 12 }}>@{username}</Text>}
          </div>
        </Space>
      ),
    },
    {
      title: '角色', dataIndex: 'role', key: 'role',
      render: (role: string) => (
        <Tooltip title={`角色标识: ${role}`}>
          <Tag color={ROLE_COLORS[role]} style={{ cursor: 'default' }}>
            {ROLE_ICONS[role]} {ROLE_LABELS[role] || role}
          </Tag>
        </Tooltip>
      ),
    },
    {
      title: '租户', dataIndex: 'tenantName', key: 'tenantName',
      render: (v: string) => v || <Text type="secondary">未分配</Text>,
    },
    {
      title: '状态', dataIndex: 'enabled', key: 'enabled', width: 80,
      render: (enabled: boolean, record: UserItem) => (
        <Switch
          checked={enabled}
          checkedChildren="启用"
          unCheckedChildren="禁用"
          onChange={(checked) => handleToggleEnabled(record, checked)}
          disabled={!isSuper || record.id === user?.id}
        />
      ),
    },
    {
      title: '操作', key: 'actions', width: 180,
      render: (_: any, record: UserItem) => (
        isSuper ? (
          <Space>
            <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>编辑</Button>
            <Button type="link" size="small" icon={<KeyOutlined />} onClick={() => handleResetPassword(record)}>重置密码</Button>
            {record.id !== user?.id && (
              <Popconfirm title="确定删除此用户？" onConfirm={() => handleDelete(record.id)} okText="删除" cancelText="取消">
                <Button type="link" danger size="small" icon={<DeleteOutlined />}>删除</Button>
              </Popconfirm>
            )}
          </Space>
        ) : null
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <Title level={3} style={{ margin: 0 }}>用户管理</Title>
        <Space>
          <Button icon={<ReloadOutlined />} onClick={() => fetch(page)}>刷新</Button>
          {isSuper && <Button type="primary" icon={<PlusOutlined />} onClick={() => setCreateOpen(true)}>创建用户</Button>}
        </Space>
      </div>

      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={6}>
          <Card size="small">
            <Statistic title="总用户数" value={total} suffix="人" />
          </Card>
        </Col>
        <Col span={6}>
          <Card size="small">
            <Statistic title="当前页" value={data.length} suffix="人" valueStyle={{ color: '#52c41a' }} />
          </Card>
        </Col>
      </Row>

      <Card style={{ marginBottom: 16 }}>
        <Space size={16}>
          <Input.Search
            placeholder="搜索用户名或昵称"
            allowClear
            style={{ width: 240 }}
            value={searchText}
            onChange={e => setSearchText(e.target.value)}
            onSearch={() => fetch(0)}
          />
          <Select
            placeholder="角色筛选"
            allowClear
            style={{ width: 140 }}
            value={roleFilter}
            onChange={v => { setRoleFilter(v); setPage(0); }}
            options={[
              { label: '超级管理员', value: 'SUPER_ADMIN' },
              { label: '租户管理员', value: 'TENANT_ADMIN' },
              { label: '普通用户', value: 'USER' },
            ]}
          />
        </Space>
      </Card>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={data}
        loading={loading}
        pagination={{
          current: page + 1,
          pageSize,
          total,
          onChange: (p) => fetch(p - 1),
          showTotal: (t) => `共 ${t} 条`,
        }}
      />

      <Modal title="创建用户" open={createOpen} onCancel={() => setCreateOpen(false)} onOk={() => form.submit()} okText="创建">
        <Form form={form} layout="vertical" onFinish={handleCreate}>
          <Form.Item name="username" label="用户名" rules={[{ required: true, message: '请输入用户名' }, { min: 3, message: '至少3个字符' }]}>
            <Input prefix={<UserOutlined />} placeholder="请输入用户名" />
          </Form.Item>
          <Form.Item name="password" label="密码" rules={[{ required: true, message: '请输入密码' }, { min: 6, message: '至少6个字符' }]}>
            <Input.Password placeholder="请输入密码" />
          </Form.Item>
          <Form.Item name="nickname" label="昵称">
            <Input placeholder="选填" />
          </Form.Item>
          {isSuper && (
            <>
              <Form.Item name="role" label="角色" initialValue="USER">
                <Select options={[
                  { label: '普通用户', value: 'USER' },
                  { label: '租户管理员', value: 'TENANT_ADMIN' },
                ]} />
              </Form.Item>
              <Form.Item name="tenantId" label="所属租户">
                <Select allowClear placeholder="不指定则无租户" options={tenants.map(t => ({ label: t.name, value: t.id }))} />
              </Form.Item>
            </>
          )}
        </Form>
      </Modal>

      <Modal title="编辑用户" open={editOpen} onCancel={() => { setEditOpen(false); setEditingUser(null); }} onOk={() => editForm.submit()} okText="保存">
        <Form form={editForm} layout="vertical" onFinish={handleEditSave}>
          <Form.Item name="nickname" label="昵称">
            <Input />
          </Form.Item>
          <Form.Item name="role" label="角色">
            <Select options={Object.entries(ROLE_LABELS).map(([k, v]) => ({ label: v, value: k }))} />
          </Form.Item>
          {isSuper && (
            <Form.Item name="tenantId" label="所属租户">
              <Select allowClear placeholder="不指定则无租户" options={tenants.map(t => ({ label: t.name, value: t.id }))} />
            </Form.Item>
          )}
        </Form>
      </Modal>

      <Modal
        title="重置密码成功"
        open={resetResultOpen}
        onCancel={() => { setResetResultOpen(false); setResetNewPassword(''); }}
        footer={[
          <Button key="close" onClick={() => { setResetResultOpen(false); setResetNewPassword(''); }}>关闭</Button>,
        ]}
      >
        <Card size="small" style={{ background: '#f6ffed', borderColor: '#b7eb8f' }}>
          <Text>新密码：</Text>
          <Text copyable strong style={{ fontSize: 16 }}>{resetNewPassword}</Text>
        </Card>
      </Modal>
    </div>
  );
}
