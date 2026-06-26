import { useEffect, useState, useMemo } from 'react';
import { Spin, Typography, Card, Row, Col, Statistic, Collapse, Tag, Space } from 'antd';
import { KeyOutlined } from '@ant-design/icons';
import { listPermissions, SysPermission } from '../api/sys';

const { Title, Text } = Typography;

const MODULE_LABELS: Record<string, string> = {
  user: '用户管理',
  exam: '考试管理',
  tenant: '租户管理',
  question: '题目管理',
  system: '系统管理',
  auth: '认证管理',
  upload: '文件上传',
  operation: '操作日志',
};

const MODULE_COLORS: Record<string, string> = {
  user: '#1677ff',
  exam: '#722ed1',
  tenant: '#faad14',
  question: '#52c41a',
  system: '#ff4d4f',
  auth: '#13c2c2',
  upload: '#eb2f96',
  operation: '#8c8c8c',
};

export default function PermissionsPage() {
  const [data, setData] = useState<SysPermission[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    listPermissions()
      .then(setData)
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const groupedPermissions = useMemo(() => {
    const groups: Record<string, SysPermission[]> = {};
    data.forEach(p => {
      const module = p.code.split(':')[0] || 'other';
      if (!groups[module]) groups[module] = [];
      groups[module].push(p);
    });
    return groups;
  }, [data]);

  if (loading) return <Spin size="large" style={{ display: 'block', margin: '100px auto' }} />;

  const collapseItems = Object.entries(groupedPermissions).map(([module, permissions]) => ({
    key: module,
    label: (
      <Space>
        <Tag color={MODULE_COLORS[module] || '#8c8c8c'}>{permissions.length}</Tag>
        <Text strong>{MODULE_LABELS[module] || module}</Text>
      </Space>
    ),
    children: (
      <div style={{ padding: '8px 0' }}>
        {permissions.map(p => (
          <div key={p.id} style={{ display: 'flex', alignItems: 'center', padding: '6px 0', borderBottom: '1px solid #f0f0f0' }}>
            <Tag color="blue" style={{ minWidth: 180, fontFamily: 'monospace' }}>{p.code}</Tag>
            <Text strong style={{ minWidth: 120 }}>{p.name}</Text>
            <Text type="secondary">{p.description || '-'}</Text>
          </div>
        ))}
      </div>
    ),
  }));

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <Title level={3} style={{ margin: 0 }}>权限列表</Title>
      </div>

      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={8}>
          <Card size="small">
            <Statistic title="总权限数" value={data.length} suffix="个" prefix={<KeyOutlined />} />
          </Card>
        </Col>
        <Col span={8}>
          <Card size="small">
            <Statistic title="模块数" value={Object.keys(groupedPermissions).length} suffix="个" valueStyle={{ color: '#722ed1' }} />
          </Card>
        </Col>
      </Row>

      <Collapse items={collapseItems} defaultActiveKey={Object.keys(groupedPermissions)} />
    </div>
  );
}
