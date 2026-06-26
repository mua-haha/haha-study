import { useState, useEffect, useCallback } from 'react';
import { Typography, Card, Form, Input, Button, Descriptions, App, Avatar, Row, Col, Statistic, Divider, Space, Tag, Tabs, Table, Upload } from 'antd';
import { UserOutlined, SafetyOutlined, TeamOutlined, LockOutlined, EditOutlined, SaveOutlined, UploadOutlined } from '@ant-design/icons';
import { useAuth } from '../store/AuthContext';
import api from '../api/client';
import { updateProfile, getLoginLogs } from '../api/users';
import { API_BASE } from '../api/client';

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

interface LoginLogItem {
  id: number;
  loginTime: string;
  ip: string;
  success: boolean;
  device: string;
}

export default function ProfilePage() {
  const { user } = useAuth();
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const [loading, setLoading] = useState(false);

  const [editingNickname, setEditingNickname] = useState(false);
  const [nicknameValue, setNicknameValue] = useState(user?.nickname || '');
  const [nicknameLoading, setNicknameLoading] = useState(false);

  const [loginLogs, setLoginLogs] = useState<LoginLogItem[]>([]);
  const [logsLoading, setLogsLoading] = useState(false);

  const fetchLoginLogs = useCallback(async () => {
    setLogsLoading(true);
    try {
      const res = await getLoginLogs({ page: 0, size: 10 });
      setLoginLogs(res.content || res || []);
    } catch {
    } finally {
      setLogsLoading(false);
    }
  }, []);

  const handleChangePassword = async (values: { currentPassword: string; newPassword: string; confirmPassword: string }) => {
    setLoading(true);
    try {
      await api.put('/auth/password', values);
      message.success('密码修改成功');
      form.resetFields();
    } catch (err: any) {
      message.error(err.response?.data?.error || '修改失败');
    } finally {
      setLoading(false);
    }
  };

  const handleSaveNickname = async () => {
    setNicknameLoading(true);
    try {
      await updateProfile({ nickname: nicknameValue });
      message.success('昵称已更新');
      setEditingNickname(false);
    } catch (err: any) {
      message.error(err.response?.data?.error || '更新失败');
    } finally {
      setNicknameLoading(false);
    }
  };

  const handleAvatarUpload = async (file: File) => {
    const formData = new FormData();
    formData.append('file', file);
    try {
      const res = await api.post('/files/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      const avatarUrl = res.data.url || res.data;
      await updateProfile({ avatar: avatarUrl });
      message.success('头像已更新');
    } catch (err: any) {
      message.error(err.response?.data?.error || '上传失败');
    }
    return false;
  };

  const loginLogColumns = [
    {
      title: '登录时间', dataIndex: 'loginTime', key: 'loginTime',
      render: (v: string) => v ? new Date(v).toLocaleString('zh-CN') : '-',
    },
    { title: 'IP', dataIndex: 'ip', key: 'ip' },
    {
      title: '状态', dataIndex: 'success', key: 'success',
      render: (v: boolean) => <Tag color={v ? 'green' : 'red'}>{v ? '成功' : '失败'}</Tag>,
    },
    { title: '设备', dataIndex: 'device', key: 'device', ellipsis: true },
  ];

  return (
    <div>
      <Title level={3} style={{ marginBottom: 24 }}>个人中心</Title>

      <Row gutter={24}>
        <Col span={8}>
          <Card style={{ textAlign: 'center', marginBottom: 24 }}>
            <Avatar
              size={96}
              src={user?.avatar}
              style={{
                background: `linear-gradient(135deg, ${ROLE_COLORS[user?.role || 'USER'] || '#1677ff'}, ${ROLE_COLORS[user?.role || 'USER'] || '#4096ff'}88)`,
                marginBottom: 16,
                fontSize: 36,
              }}
            >
              {!user?.avatar && (user?.nickname || user?.username || '').charAt(0).toUpperCase()}
            </Avatar>
            <Title level={4} style={{ marginBottom: 4 }}>{user?.nickname || user?.username}</Title>
            <Tag color={ROLE_COLORS[user?.role || 'USER']} style={{ fontSize: 13, padding: '2px 12px' }}>
              {ROLE_ICONS[user?.role || 'USER']} {ROLE_LABELS[user?.role || 'USER']}
            </Tag>

            <Upload showUploadList={false} beforeUpload={handleAvatarUpload} accept="image/*">
              <Button icon={<UploadOutlined />} style={{ marginTop: 16 }} size="small">更换头像</Button>
            </Upload>
          </Card>

          <Card title="账号信息" size="small">
            <Descriptions column={1} size="small">
              <Descriptions.Item label="用户名">{user?.username}</Descriptions.Item>
              <Descriptions.Item label="昵称">
                {editingNickname ? (
                  <Space>
                    <Input
                      size="small"
                      value={nicknameValue}
                      onChange={e => setNicknameValue(e.target.value)}
                      style={{ width: 120 }}
                    />
                    <Button size="small" type="primary" icon={<SaveOutlined />} loading={nicknameLoading} onClick={handleSaveNickname}>保存</Button>
                    <Button size="small" onClick={() => { setEditingNickname(false); setNicknameValue(user?.nickname || ''); }}>取消</Button>
                  </Space>
                ) : (
                  <Space>
                    {user?.nickname || '-'}
                    <Button size="small" type="link" icon={<EditOutlined />} onClick={() => setEditingNickname(true)}>编辑</Button>
                  </Space>
                )}
              </Descriptions.Item>
              <Descriptions.Item label="租户">{user?.tenantName || '-'}</Descriptions.Item>
              <Descriptions.Item label="状态">
                <Tag color="green">正常</Tag>
              </Descriptions.Item>
            </Descriptions>
          </Card>
        </Col>

        <Col span={16}>
          <Tabs
            defaultActiveKey="password"
            items={[
              {
                key: 'password',
                label: <Space><LockOutlined /> 修改密码</Space>,
                children: (
                  <Card>
                    <Form form={form} layout="vertical" onFinish={handleChangePassword} style={{ maxWidth: 480 }}>
                      <Form.Item name="currentPassword" label="当前密码" rules={[{ required: true, message: '请输入当前密码' }]}>
                        <Input.Password placeholder="请输入当前密码" />
                      </Form.Item>
                      <Form.Item name="newPassword" label="新密码" rules={[
                        { required: true, message: '请输入新密码' },
                        { min: 6, message: '密码至少6位' },
                      ]}>
                        <Input.Password placeholder="请输入新密码" />
                      </Form.Item>
                      <Form.Item name="confirmPassword" label="确认密码" dependencies={['newPassword']} rules={[
                        { required: true, message: '请确认新密码' },
                        ({ getFieldValue }) => ({
                          validator(_, value) {
                            if (!value || getFieldValue('newPassword') === value) return Promise.resolve();
                            return Promise.reject(new Error('两次输入的密码不一致'));
                          },
                        }),
                      ]}>
                        <Input.Password placeholder="请再次输入新密码" />
                      </Form.Item>
                      <Form.Item>
                        <Button type="primary" htmlType="submit" loading={loading}>修改密码</Button>
                      </Form.Item>
                    </Form>
                  </Card>
                ),
              },
              {
                key: 'loginHistory',
                label: '登录记录',
                children: (
                  <Table
                    rowKey="id"
                    dataSource={loginLogs}
                    columns={loginLogColumns}
                    loading={logsLoading}
                    pagination={false}
                    size="small"
                    onExpand={() => fetchLoginLogs()}
                  />
                ),
              },
            ]}
          />
        </Col>
      </Row>
    </div>
  );
}
