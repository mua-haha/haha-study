import { useEffect, useState, useMemo } from 'react';
import { Card, Spin, Typography, Tag, Space, Button, App, Transfer, Row, Col, Statistic, Badge } from 'antd';
import { SaveOutlined, SafetyOutlined, UserOutlined, TeamOutlined } from '@ant-design/icons';
import { listPermissions, listRolePermissions, updateRolePermissions, SysPermission, RolePermissions } from '../api/sys';

const { Title, Text } = Typography;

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

const ROLE_ICONS: Record<string, React.ReactNode> = {
  SUPER_ADMIN: <SafetyOutlined />,
  TENANT_ADMIN: <TeamOutlined />,
  USER: <UserOutlined />,
};

interface TransferRecord {
  key: string;
  title: string;
  description: string;
}

export default function RolesPage() {
  const { message } = App.useApp();
  const [permissions, setPermissions] = useState<SysPermission[]>([]);
  const [rolePerms, setRolePerms] = useState<RolePermissions>({});
  const [loading, setLoading] = useState(true);
  const [editState, setEditState] = useState<Record<string, string[]>>({});
  const [saving, setSaving] = useState<string | null>(null);

  const fetch = async () => {
    setLoading(true);
    try {
      const [perms, rp] = await Promise.all([listPermissions(), listRolePermissions()]);
      setPermissions(perms);
      setRolePerms(rp);
      setEditState(Object.fromEntries(Object.entries(rp).map(([k, v]) => [k, [...v]])));
    } catch { message.error('加载失败'); }
    finally { setLoading(false); }
  };

  useEffect(() => { fetch(); }, []);

  const dataSource: TransferRecord[] = useMemo(() =>
    permissions.map(p => ({
      key: p.code,
      title: p.name,
      description: p.code,
    })), [permissions]);

  const getTargetKeys = (role: string) =>
    (editState[role] || []) as string[];

  const handleChange = (role: string, nextTargetKeys: string[]) => {
    setEditState(prev => ({ ...prev, [role]: nextTargetKeys }));
  };

  const save = async (role: string) => {
    setSaving(role);
    try {
      await updateRolePermissions(role, editState[role] || []);
      setRolePerms(prev => ({ ...prev, [role]: [...(editState[role] || [])] }));
      message.success(`${ROLE_LABELS[role]} 权限已更新`);
    } catch { message.error('保存失败'); }
    finally { setSaving(null); }
  };

  if (loading) return <Spin size="large" style={{ display: 'block', margin: '100px auto' }} />;

  const roles = Object.keys(rolePerms);

  const renderLeftFooter = (props: any) => (
    <Space>
      <Text type="secondary" style={{ fontSize: 12 }}>已选 {props.selectedKeys.length} 项</Text>
    </Space>
  );

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <Title level={3} style={{ margin: 0 }}>角色管理</Title>
      </div>

      <Text type="secondary" style={{ display: 'block', marginBottom: 24 }}>
        为每个角色分配系统权限，左侧可选，右侧已授权。
      </Text>

      <Row gutter={16} style={{ marginBottom: 24 }}>
        {roles.map(role => {
          const count = (rolePerms[role] || []).length;
          return (
            <Col span={8} key={role}>
              <Card size="small" hoverable>
                <Statistic
                  title={ROLE_LABELS[role]}
                  value={count}
                  suffix={`/ ${permissions.length}`}
                  valueStyle={{ color: ROLE_COLORS[role], fontSize: 28 }}
                  prefix={ROLE_ICONS[role]}
                />
              </Card>
            </Col>
          );
        })}
      </Row>

      <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        {roles.map(role => {
          const changed = JSON.stringify((editState[role] || []).sort()) !== JSON.stringify((rolePerms[role] || []).sort());
          return (
            <Card
              key={role}
              title={
                <Space>
                  <Tag color={ROLE_COLORS[role]} style={{ fontSize: 14, padding: '2px 12px' }}>
                    {ROLE_ICONS[role]} {ROLE_LABELS[role]}
                  </Tag>
                  {changed && <Badge status="warning" text="未保存" />}
                </Space>
              }
              extra={
                <Button
                  type="primary"
                  icon={<SaveOutlined />}
                  disabled={!changed}
                  loading={saving === role}
                  onClick={() => save(role)}
                >保存</Button>
              }
            >
              <Transfer
                dataSource={dataSource}
                titles={['可选权限', '已授权']}
                targetKeys={getTargetKeys(role)}
                onChange={(nextTargetKeys) => handleChange(role, nextTargetKeys as string[])}
                render={(item) => `${item.title} (${item.description})`}
                listStyle={{ width: '100%', height: 300 }}
                showSearch
                filterOption={(input, option) => (option.title as string).includes(input) || (option.description as string).includes(input)}
                footer={renderLeftFooter}
              />
            </Card>
          );
        })}
      </div>
    </div>
  );
}
