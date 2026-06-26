import { useEffect, useState } from 'react';
import { Typography, Card, Form, Input, Button, Spin, App, Tabs, Space, Descriptions, InputNumber } from 'antd';
import { SaveOutlined, GlobalOutlined, InfoCircleOutlined, SafetyOutlined } from '@ant-design/icons';
import api from '../api/client';

const { Title, Text } = Typography;

export default function SettingsPage() {
  const [form] = Form.useForm();
  const [securityForm] = Form.useForm();
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const { message } = App.useApp();

  useEffect(() => {
    api.get('/sys/settings')
      .then(res => {
        const data = res.data as Record<string, string>;
        form.setFieldsValue(data);
        securityForm.setFieldsValue({
          sessionTimeout: data.sessionTimeout || '30',
          maxLoginAttempts: data.maxLoginAttempts || '5',
        });
      })
      .catch(() => message.error('加载设置失败'))
      .finally(() => setLoading(false));
  }, [form, securityForm, message]);

  const handleSave = async (values: Record<string, string>) => {
    setSaving(true);
    try {
      await api.put('/sys/settings', values);
      message.success('设置已保存');
    } catch (err: any) {
      message.error(err.response?.data?.error || '保存失败');
    } finally {
      setSaving(false);
    }
  };

  const handleSecuritySave = async (values: Record<string, string>) => {
    setSaving(true);
    try {
      await api.put('/sys/settings', values);
      message.success('安全设置已保存');
    } catch (err: any) {
      message.error(err.response?.data?.error || '保存失败');
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <Spin size="large" style={{ display: 'block', margin: '100px auto' }} />;

  return (
    <div>
      <Title level={3} style={{ marginBottom: 24 }}>系统设置</Title>

      <Card>
        <Tabs
          defaultActiveKey="site"
          items={[
            {
              key: 'site',
              label: <Space><GlobalOutlined /> 站点设置</Space>,
              children: (
                <Form form={form} layout="vertical" onFinish={handleSave} style={{ maxWidth: 600 }}>
                  <Form.Item name="siteName" label="系统名称" rules={[{ required: true, message: '请输入系统名称' }]}>
                    <Input placeholder="例如：快乐学习" />
                  </Form.Item>
                  <Form.Item name="siteDescription" label="系统描述">
                    <Input.TextArea rows={3} placeholder="系统简短描述" />
                  </Form.Item>
                  <Form.Item name="icp" label="备案号">
                    <Input placeholder="例如：京ICP备xxxxxxxx号" />
                  </Form.Item>
                  <Form.Item>
                    <Button type="primary" htmlType="submit" loading={saving} icon={<SaveOutlined />}>保存设置</Button>
                  </Form.Item>
                </Form>
              ),
            },
            {
              key: 'security',
              label: <Space><SafetyOutlined /> 安全设置</Space>,
              children: (
                <Form form={securityForm} layout="vertical" onFinish={handleSecuritySave} style={{ maxWidth: 600 }}>
                  <Form.Item name="sessionTimeout" label="会话超时（分钟）" rules={[{ required: true, message: '请输入会话超时时间' }]}>
                    <InputNumber min={1} max={1440} style={{ width: '100%' }} placeholder="例如：30" />
                  </Form.Item>
                  <Form.Item name="maxLoginAttempts" label="最大登录尝试次数" rules={[{ required: true, message: '请输入最大尝试次数' }]}>
                    <InputNumber min={1} max={100} style={{ width: '100%' }} placeholder="例如：5" />
                  </Form.Item>
                  <Form.Item>
                    <Button type="primary" htmlType="submit" loading={saving} icon={<SaveOutlined />}>保存安全设置</Button>
                  </Form.Item>
                </Form>
              ),
            },
            {
              key: 'about',
              label: <Space><InfoCircleOutlined /> 关于系统</Space>,
              children: (
                <Descriptions bordered column={1} size="small" style={{ maxWidth: 600 }}>
                  <Descriptions.Item label="系统名称">快乐学习管理平台</Descriptions.Item>
                  <Descriptions.Item label="版本号">v1.0.0</Descriptions.Item>
                  <Descriptions.Item label="技术栈">React 18 + TypeScript + Ant Design 5 + Spring Boot 3.2</Descriptions.Item>
                  <Descriptions.Item label="作者">haha-study</Descriptions.Item>
                </Descriptions>
              ),
            },
          ]}
        />
      </Card>
    </div>
  );
}
