import { Form, Input, Button, Card, Typography, App, Checkbox } from 'antd';
import { UserOutlined, LockOutlined } from '@ant-design/icons';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../store/AuthContext';

const { Title, Text } = Typography;

interface RegisterForm {
  username: string;
  password: string;
  confirmPassword: string;
  nickname?: string;
  agreement: boolean;
}

export default function Register() {
  const [form] = Form.useForm<RegisterForm>();
  const { register } = useAuth();
  const navigate = useNavigate();
  const { message } = App.useApp();

  const handleSubmit = async (values: RegisterForm) => {
    try {
      await register(values.username, values.password, values.nickname);
      message.success('注册成功');
      navigate('/dashboard');
    } catch (err: any) {
      message.error(err.response?.data?.error || '注册失败');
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
            background: 'linear-gradient(135deg, #52c41a 0%, #73d13d 100%)',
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
          <Title level={3} style={{ marginBottom: 4 }}>创建账号</Title>
          <Text type="secondary">注册快乐学习管理系统</Text>
        </div>

        <Form form={form} onFinish={handleSubmit} size="large">
          <Form.Item name="username" rules={[
            { required: true, message: '请输入用户名' },
            { min: 3, message: '用户名至少3位' },
          ]}>
            <Input prefix={<UserOutlined style={{ color: '#bfbfbf' }} />} placeholder="用户名" />
          </Form.Item>
          <Form.Item name="nickname">
            <Input prefix={<UserOutlined style={{ color: '#bfbfbf' }} />} placeholder="昵称（选填）" />
          </Form.Item>
          <Form.Item name="password" rules={[
            { required: true, message: '请输入密码' },
            { min: 6, message: '密码至少6位' },
          ]}>
            <Input.Password prefix={<LockOutlined style={{ color: '#bfbfbf' }} />} placeholder="密码" />
          </Form.Item>
          <Form.Item name="confirmPassword" rules={[
            { required: true, message: '请确认密码' },
            ({ getFieldValue }) => ({
              validator(_, value) {
                if (!value || getFieldValue('password') === value) return Promise.resolve();
                return Promise.reject(new Error('两次密码不一致'));
              },
            }),
          ]}>
            <Input.Password prefix={<LockOutlined style={{ color: '#bfbfbf' }} />} placeholder="确认密码" />
          </Form.Item>
          <Form.Item name="agreement" valuePropName="checked" rules={[
            { validator: (_, value) => value ? Promise.resolve() : Promise.reject(new Error('请同意服务条款')) },
          ]}>
            <Checkbox>我已阅读并同意 <span style={{ color: '#1677ff', cursor: 'pointer' }}>服务条款</span> 和 <span style={{ color: '#1677ff', cursor: 'pointer' }}>隐私政策</span></Checkbox>
          </Form.Item>
          <Form.Item>
            <Button type="primary" htmlType="submit" block style={{ fontWeight: 500, height: 44 }}>
              注册
            </Button>
          </Form.Item>
        </Form>

        <div style={{ textAlign: 'center' }}>
          <Text type="secondary">已有账号？</Text>
          <Link to="/login" style={{ fontWeight: 500 }}>去登录</Link>
        </div>
      </Card>
    </div>
  );
}
