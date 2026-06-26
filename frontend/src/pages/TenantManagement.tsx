import { useEffect, useState, useCallback } from 'react';
import { Table, Button, Modal, Form, Input, Popconfirm, Typography, App, Space, Card, Row, Col, Statistic, Tag, Switch } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined, ApartmentOutlined, UserOutlined } from '@ant-design/icons';
import { listTenants, createTenant, updateTenant, deleteTenant, toggleTenantEnabled, TenantItem } from '../api/tenants';

const { Title, Text } = Typography;

export default function TenantManagement() {
  const { message } = App.useApp();
  const [data, setData] = useState<TenantItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<TenantItem | null>(null);
  const [form] = Form.useForm();

  const fetch = useCallback(async () => {
    setLoading(true);
    try {
      setData(await listTenants());
    } catch (err: any) {
      message.error(err.response?.data?.error || '加载失败');
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => { fetch(); }, [fetch]);

  const handleSubmit = async (values: any) => {
    try {
      if (editing) {
        await updateTenant(editing.id, values);
        message.success('已更新');
      } else {
        await createTenant(values);
        message.success('已创建');
      }
      setOpen(false);
      setEditing(null);
      form.resetFields();
      fetch();
    } catch (err: any) {
      message.error(err.response?.data?.error || '操作失败');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteTenant(id);
      message.success('已删除');
      fetch();
    } catch (err: any) {
      message.error(err.response?.data?.error || '删除失败');
    }
  };

  const handleToggleEnabled = async (record: TenantItem, checked: boolean) => {
    try {
      await toggleTenantEnabled(record.id, checked);
      message.success(checked ? '已启用' : '已禁用');
      fetch();
    } catch (err: any) {
      message.error(err.response?.data?.error || '操作失败');
    }
  };

  const columns = [
    {
      title: '租户', dataIndex: 'name', key: 'name',
      render: (name: string) => (
        <Space>
          <div style={{
            width: 36, height: 36, borderRadius: 8,
            background: 'linear-gradient(135deg, #1677ff, #4096ff)',
            display: 'flex', alignItems: 'center', justifyContent: 'center',
            color: '#fff', fontWeight: 600,
          }}>
            {name?.charAt(0)?.toUpperCase()}
          </div>
          <Text strong>{name}</Text>
        </Space>
      ),
    },
    {
      title: '编码', dataIndex: 'code', key: 'code',
      render: (v: string) => <Tag>{v}</Tag>,
    },
    {
      title: '用户数', dataIndex: 'userCount', key: 'userCount', width: 100,
      render: (v: number) => (
        <Space size={4}>
          <UserOutlined style={{ color: '#8c8c8c' }} />
          <Text>{v}</Text>
        </Space>
      ),
    },
    {
      title: '状态', dataIndex: 'enabled', key: 'enabled', width: 80,
      render: (enabled: boolean, record: TenantItem) => (
        <Switch
          checked={enabled}
          checkedChildren="启用"
          unCheckedChildren="禁用"
          onChange={(checked) => handleToggleEnabled(record, checked)}
        />
      ),
    },
    {
      title: '创建时间', dataIndex: 'createdAt', key: 'createdAt',
      render: (t: string) => t ? new Date(t).toLocaleString('zh-CN') : '-',
    },
    {
      title: '操作', key: 'actions', width: 140,
      render: (_: any, record: TenantItem) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => { setEditing(record); form.setFieldsValue(record); setOpen(true); }}>编辑</Button>
          <Popconfirm title="确定删除此租户？" onConfirm={() => handleDelete(record.id)} okText="删除" cancelText="取消">
            <Button type="link" danger size="small" icon={<DeleteOutlined />}>删除</Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <Title level={3} style={{ margin: 0 }}>租户管理</Title>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => { setEditing(null); form.resetFields(); setOpen(true); }}>创建租户</Button>
      </div>

      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={8}>
          <Card size="small">
            <Statistic title="租户总数" value={data.length} suffix="个" prefix={<ApartmentOutlined />} />
          </Card>
        </Col>
        <Col span={8}>
          <Card size="small">
            <Statistic title="启用租户" value={data.filter(d => d.enabled).length} suffix="个" valueStyle={{ color: '#52c41a' }} />
          </Card>
        </Col>
        <Col span={8}>
          <Card size="small">
            <Statistic title="总用户数" value={data.reduce((sum, d) => sum + (d.userCount || 0), 0)} suffix="人" valueStyle={{ color: '#1677ff' }} />
          </Card>
        </Col>
      </Row>

      <Table rowKey="id" columns={columns} dataSource={data} loading={loading} pagination={{ pageSize: 10, showTotal: (t) => `共 ${t} 条` }} />

      <Modal title={editing ? '编辑租户' : '创建租户'} open={open}
        onCancel={() => { setOpen(false); setEditing(null); }}
        onOk={() => form.submit()}
        okText={editing ? '保存' : '创建'}
      >
        <Form form={form} layout="vertical" onFinish={handleSubmit}>
          <Form.Item name="name" label="租户名称" rules={[{ required: true, message: '请输入租户名称' }]}>
            <Input placeholder="请输入租户名称" />
          </Form.Item>
          {!editing && (
            <Form.Item name="code" label="租户编码" rules={[{ required: true, message: '请输入租户编码' }]}>
              <Input placeholder="唯一编码，如 tenant_a" />
            </Form.Item>
          )}
        </Form>
      </Modal>
    </div>
  );
}
