import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Table, Tag, Typography, App, Button, Card, Row, Col, Statistic } from 'antd';
import { BarChartOutlined, UnorderedListOutlined, FileTextOutlined } from '@ant-design/icons';
import type { ColumnsType } from 'antd/es/table';
import api from '../api/client';
import { TYPE_LABELS, TYPE_COLORS } from '../api/exams';

const { Title, Text } = Typography;

const STATUS_MAP: Record<string, { color: string; label: string }> = {
  draft: { color: 'default', label: '草稿' },
  published: { color: 'green', label: '已发布' },
  closed: { color: 'red', label: '已关闭' },
};

interface OverviewItem {
  examId: number;
  title: string;
  type: string;
  status: string;
  submissionCount: number;
}

export default function StatsOverviewPage() {
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [data, setData] = useState<OverviewItem[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get<OverviewItem[]>('/exams/stats/overview')
      .then(r => setData(r.data))
      .catch(() => message.error('加载失败'))
      .finally(() => setLoading(false));
  }, []);

  const columns: ColumnsType<OverviewItem> = [
    {
      title: '标题', dataIndex: 'title', key: 'title', ellipsis: true,
      render: (title: string, r) => (
        <a onClick={() => navigate(`/stats/${r.examId}`)}>{title}</a>
      ),
    },
    {
      title: '类型', dataIndex: 'type', key: 'type', width: 80,
      render: (t: string) => <Tag color={TYPE_COLORS[t]}>{TYPE_LABELS[t] || t}</Tag>,
    },
    {
      title: '状态', dataIndex: 'status', key: 'status', width: 80,
      render: (s: string) => {
        const m = STATUS_MAP[s] || { color: 'default', label: s };
        return <Tag color={m.color}>{m.label}</Tag>;
      },
    },
    {
      title: '提交数', dataIndex: 'submissionCount', key: 'submissionCount', width: 80,
      render: (v: number) => <Text strong style={{ color: v > 0 ? '#1677ff' : '#8c8c8c' }}>{v}</Text>,
    },
    {
      title: '操作', key: 'actions', width: 180,
      render: (_: any, r: OverviewItem) => (
        <Button.Group>
          <Button size="small" icon={<BarChartOutlined />} onClick={() => navigate(`/stats/${r.examId}`)}>详情</Button>
          <Button size="small" icon={<UnorderedListOutlined />} onClick={() => navigate(`/submissions/${r.examId}`)}>答卷</Button>
        </Button.Group>
      ),
    },
  ];

  const totalSubmissions = data.reduce((sum, d) => sum + d.submissionCount, 0);

  return (
    <div>
      <Title level={3} style={{ marginBottom: 24 }}>统计概览</Title>

      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={8}>
          <Card size="small" hoverable>
            <Statistic title="总问卷数" value={data.length} suffix="份" prefix={<FileTextOutlined />} />
          </Card>
        </Col>
        <Col span={8}>
          <Card size="small" hoverable>
            <Statistic title="总提交数" value={totalSubmissions} suffix="份" valueStyle={{ color: '#1677ff' }} prefix={<BarChartOutlined />} />
          </Card>
        </Col>
        <Col span={8}>
          <Card size="small" hoverable>
            <Statistic title="已发布问卷" value={data.filter(d => d.status === 'published').length} suffix="份" valueStyle={{ color: '#52c41a' }} />
          </Card>
        </Col>
      </Row>

      <Table rowKey="examId" columns={columns} dataSource={data} loading={loading}
        pagination={false} scroll={{ x: 600 }} size="small" />
    </div>
  );
}
