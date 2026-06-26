import { useState } from 'react';
import { Form, Input, Button, Card, Typography, App, Checkbox, Modal } from 'antd';
import { UserOutlined, LockOutlined, QuestionCircleOutlined } from '@ant-design/icons';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../store/AuthContext';

const { Title, Text } = Typography;

interface LoginForm {
  username: string;
  password: string;
  remember: boolean;
}

export default function Login() {
  const [form] = Form.useForm<LoginForm>();
  const { login } = useAuth();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [forgotOpen, setForgotOpen] = useState(false);

  const handleSubmit = async (values: LoginForm) => {
    try {
      await login(values.username, values.password);
      message.success('登录成功');
      navigate('/dashboard');
    } catch (err: any) {
      message.error(err.response?.data?.error || '登录失败');
    }
  };

  return (
    <div style={{
      display: 'flex',
      justifyContent: 'center',
      alignItems: 'center',
      minHeight: '100vh',
      background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    }}>
      <Card
        style={{
          width: 420,
          borderRadius: 16,
          boxShadow: '0 20px 60px rgba(0,0,0,0.15)',
        }}
        bodyStyle={{ padding: '40px 32px 32px' }}
      >
        <div style={{ textAlign: 'center', marginBottom: 32 }}>
          <div style={{
            width: 56,
            height: 56,
            borderRadius: 16,
            background: 'linear-gradient(135deg, #1677ff 0%, #4096ff 100%)',
            display: 'inline-flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: 24,
            color: '#fff',
            fontWeight: 700,
            marginBottom: 16,
          }}>
            H
          </div>
          <Title level={3} style={{ marginBottom: 4 }}>欢迎回来</Title>
          <Text type="secondary">登录快乐学习管理系统</Text>
        </div>

        <Form form={form} onFinish={handleSubmit} size="large" initialValues={{ remember: true }}>
          <Form.Item name="username" rules={[{ required: true, message: '请输入用户名' }]}>
            <Input prefix={<UserOutlined style={{ color: '#bfbfbf' }} />} placeholder="用户名" />
          </Form.Item>
          <Form.Item name="password" rules={[{ required: true, message: '请输入密码' }]}>
            <Input.Password prefix={<LockOutlined style={{ color: '#bfbfbf' }} />} placeholder="密码" />
          </Form.Item>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
            <Form.Item name="remember" valuePropName="checked" style={{ marginBottom: 0 }}>
              <Checkbox>记住我</Checkbox>
            </Form.Item>
            <Typography.Link onClick={() => setForgotOpen(true)} style={{ fontSize: 13 }}>
              <QuestionCircleOutlined /> 忘记密码？
            </Typography.Link>
          </div>
          <Form.Item>
            <Button type="primary" htmlType="submit" block style={{ fontWeight: 500, height: 44 }}>
              登录
            </Button>
          </Form.Item>
        </Form>

        <div style={{ textAlign: 'center' }}>
          <Text type="secondary">还没有账号？</Text>
          <Link to="/register" style={{ fontWeight: 500 }}>立即注册</Link>
        </div>
      </Card>

      <Modal
        title="忘记密码"
        open={forgotOpen}
        onCancel={() => setForgotOpen(false)}
        footer={[
          <Button key="ok" type="primary" onClick={() => setForgotOpen(false)}>我知道了</Button>,
        ]}
      >
        <div style={{ padding: '16px 0' }}>
          <Text>请联系系统管理员重置密码：</Text>
          <div style={{ margin: '16px 0', padding: 12, background: '#f5f5f5', borderRadius: 8 }}>
            <Text strong>管理员邮箱：</Text><Text>admin@haha-study.com</Text><br />
            <Text strong>联系电话：</Text><Text>400-xxx-xxxx</Text>
          </div>
          <Text type="secondary" style={{ fontSize: 12 }}>
            提示：请提供您的用户名和注册时的相关信息以便核实身份。
          </Text>
        </div>
      </Modal>
    </div>
  );
}
