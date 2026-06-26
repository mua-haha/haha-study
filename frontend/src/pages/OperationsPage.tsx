import { useEffect, useState, useCallback } from 'react';
import { Table, Typography, Tag, Card, Input, Select, Space, Row, Col, Statistic, DatePicker, Button } from 'antd';
import { ClockCircleOutlined, UserOutlined, SearchOutlined, DownloadOutlined } from '@ant-design/icons';
import type { ColumnsType } from 'antd/es/table';
import { listOperations, OperationLogItem } from '../api/operations';

const { Title, Text } = Typography;
const { RangePicker } = DatePicker;

const ACTION_LABELS: Record<string, string> = {
  CREATE: '创建',
  UPDATE: '修改',
  DELETE: '删除',
  PUBLISH: '发布',
  UNPUBLISH: '下架',
  LOGIN: '登录',
  EXPORT: '导出',
};

const ACTION_COLORS: Record<string, string> = {
  CREATE: 'green',
  UPDATE: 'blue',
  DELETE: 'red',
  PUBLISH: 'purple',
  UNPUBLISH: 'orange',
  LOGIN: 'gray',
  EXPORT: 'cyan',
};

export default function OperationsPage() {
  const [data, setData] = useState<OperationLogItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [actionFilter, setActionFilter] = useState<string | undefined>(undefined);
  const [userFilter, setUserFilter] = useState<string>('');
  const [dateRange, setDateRange] = useState<[string | null, string | null] | null>(null);
  const pageSize = 20;

  const fetch = useCallback(async (p: number) => {
    setLoading(true);
    try {
      const params: { page: number; size: number; action?: string; username?: string; startDate?: string; endDate?: string } = {
        page: p,
        size: pageSize,
      };
      if (actionFilter) params.action = actionFilter;
      if (userFilter) params.username = userFilter;
      if (dateRange && dateRange[0]) params.startDate = dateRange[0];
      if (dateRange && dateRange[1]) params.endDate = dateRange[1];

      const res = await listOperations(params);
      setData(res.content);
      setTotal(res.totalElements);
      setPage(res.page);
    } finally {
      setLoading(false);
    }
  }, [actionFilter, userFilter, dateRange]);

  useEffect(() => { fetch(0); }, [fetch]);

  const handleExportCSV = () => {
    const headers = ['时间', '用户', '操作', '对象类型', '对象ID', '详情', 'IP'];
    const rows = data.map(item => [
      new Date(item.createdAt).toLocaleString('zh-CN'),
      item.username,
      ACTION_LABELS[item.action] || item.action,
      item.targetType,
      item.targetId ?? '',
      item.detail,
      item.ip,
    ]);
    const csv = [headers, ...rows].map(r => r.map(c => `"${String(c).replace(/"/g, '""')}"`).join(',')).join('\n');
    const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `操作日志_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const columns: ColumnsType<OperationLogItem> = [
    {
      title: '时间', dataIndex: 'createdAt', width: 180,
      render: (v: string) => (
        <Space size={4}>
          <ClockCircleOutlined style={{ color: '#8c8c8c' }} />
          <Text>{new Date(v).toLocaleString('zh-CN')}</Text>
        </Space>
      ),
    },
    {
      title: '用户', dataIndex: 'username', width: 120,
      render: (v: string) => (
        <Space size={4}>
          <UserOutlined style={{ color: '#8c8c8c' }} />
          <Text>{v}</Text>
        </Space>
      ),
    },
    {
      title: '操作', dataIndex: 'action', width: 100,
      render: (v: string) => <Tag color={ACTION_COLORS[v]}>{ACTION_LABELS[v] || v}</Tag>,
    },
    { title: '对象类型', dataIndex: 'targetType', width: 100 },
    { title: '对象ID', dataIndex: 'targetId', width: 80, render: (v: number | null) => v ?? '-' },
    { title: '详情', dataIndex: 'detail', ellipsis: true },
    { title: 'IP', dataIndex: 'ip', width: 130, render: (v: string) => <Text type="secondary" copyable>{v}</Text> },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <Title level={3} style={{ margin: 0 }}>操作日志</Title>
        <Button icon={<DownloadOutlined />} onClick={handleExportCSV}>导出CSV</Button>
      </div>

      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={6}>
          <Card size="small">
            <Statistic title="总记录数" value={total} suffix="条" />
          </Card>
        </Col>
        <Col span={6}>
          <Card size="small">
            <Statistic title="当前页" value={data.length} suffix="条" valueStyle={{ color: '#1677ff' }} />
          </Card>
        </Col>
        <Col span={6}>
          <Card size="small">
            <Statistic title="操作用户" value={new Set(data.map(d => d.username)).size} suffix="人" valueStyle={{ color: '#52c41a' }} />
          </Card>
        </Col>
        <Col span={6}>
          <Card size="small">
            <Statistic title="删除操作" value={data.filter(d => d.action === 'DELETE').length} suffix="次" valueStyle={{ color: '#ff4d4f' }} />
          </Card>
        </Col>
      </Row>

      <Card style={{ marginBottom: 16 }}>
        <Space size={16} wrap>
          <Select
            placeholder="操作类型"
            allowClear
            style={{ width: 140 }}
            value={actionFilter}
            onChange={v => setActionFilter(v)}
            options={Object.entries(ACTION_LABELS).map(([k, v]) => ({ label: v, value: k }))}
          />
          <Input
            placeholder="搜索用户"
            prefix={<SearchOutlined />}
            allowClear
            style={{ width: 180 }}
            value={userFilter}
            onChange={e => setUserFilter(e.target.value)}
          />
          <RangePicker
            onChange={(dates) => {
              if (dates) {
                setDateRange([
                  dates[0]?.startOf('day').toISOString() || null,
                  dates[1]?.endOf('day').toISOString() || null,
                ]);
              } else {
                setDateRange(null);
              }
            }}
          />
        </Space>
      </Card>

      <Table
        rowKey="id"
        size="small"
        dataSource={data}
        columns={columns}
        loading={loading}
        pagination={{
          current: page + 1,
          pageSize,
          total,
          onChange: (p) => fetch(p - 1),
          showTotal: (t) => `共 ${t} 条`,
        }}
      />
    </div>
  );
}
