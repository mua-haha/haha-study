import { useEffect, useState, useCallback } from 'react';
import { Table, Button, Input, Select, Space, Tag, App, Typography, Card, Statistic, Row, Col, Popconfirm } from 'antd';
import { ReloadOutlined, DeleteOutlined, CheckCircleOutlined, MailOutlined, SearchOutlined } from '@ant-design/icons';
import api from '../api/client';

const { Text } = Typography;

interface Message {
  id: number;
  type: string;
  title: string;
  content: string;
  read: boolean;
  refType?: string;
  refId?: number;
  createdAt: string;
}

export default function MessagesPage() {
  const [messages, setMessages] = useState<Message[]>([]);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [pageSize, setPageSize] = useState(20);
  const [keyword, setKeyword] = useState('');
  const [typeFilter, setTypeFilter] = useState<string | null>(null);
  const [readFilter, setReadFilter] = useState<boolean | null>(null);
  const [selectedRowKeys, setSelectedRowKeys] = useState<number[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const { message } = App.useApp();

  const fetchMessages = useCallback(async () => {
    setLoading(true);
    try {
      const params: any = { page, size: pageSize };
      if (keyword) params.keyword = keyword;
      if (typeFilter) params.type = typeFilter;
      if (readFilter !== null) params.isRead = readFilter;

      const res = await api.get('/messages', { params });
      setMessages(res.data.content || []);
      setTotalElements(res.data.totalElements || 0);

      const countRes = await api.get('/messages/unread-count');
      setUnreadCount(countRes.data.count || 0);
    } catch (err: any) {
      message.error('加载失败');
    } finally {
      setLoading(false);
    }
  }, [page, pageSize, keyword, typeFilter, readFilter, message]);

  useEffect(() => {
    fetchMessages();
  }, [fetchMessages]);

  const handleMarkAsRead = async (id: number) => {
    try {
      await api.put(`/messages/${id}/read`);
      message.success('已标记为已读');
      fetchMessages();
    } catch {
      message.error('操作失败');
    }
  };

  const handleMarkAllAsRead = async () => {
    try {
      await api.put('/messages/read-all');
      message.success('已全部标记为已读');
      fetchMessages();
    } catch {
      message.error('操作失败');
    }
  };

  const handleDelete = async (ids: number[]) => {
    try {
      await api.delete('/messages', { data: ids });
      message.success('已删除');
      setSelectedRowKeys([]);
      fetchMessages();
    } catch {
      message.error('删除失败');
    }
  };

  const TYPE_MAP: Record<string, { label: string; color: string }> = {
    info: { label: '通知', color: 'blue' },
    success: { label: '成功', color: 'green' },
    warning: { label: '警告', color: 'orange' },
    error: { label: '错误', color: 'red' },
  };

  const columns = [
    {
      title: '',
      dataIndex: 'read',
      key: 'read',
      width: 40,
      render: (read: boolean) => read
        ? <MailOutlined style={{ color: '#bbb' }} />
        : <MailOutlined style={{ color: '#1677ff' }} />,
    },
    {
      title: '类型',
      dataIndex: 'type',
      key: 'type',
      width: 80,
      render: (type: string) => {
        const t = TYPE_MAP[type] || { label: type, color: 'default' };
        return <Tag color={t.color}>{t.label}</Tag>;
      },
    },
    {
      title: '标题',
      dataIndex: 'title',
      key: 'title',
      render: (title: string, record: Message) => (
        <div>
          <Text strong={!record.read}>{title}</Text>
        </div>
      ),
    },
    {
      title: '内容',
      dataIndex: 'content',
      key: 'content',
      ellipsis: true,
      render: (content: string) => <Text type="secondary">{content}</Text>,
    },
    {
      title: '时间',
      dataIndex: 'createdAt',
      key: 'createdAt',
      width: 180,
      render: (time: string) => new Date(time).toLocaleString('zh-CN'),
    },
    {
      title: '操作',
      key: 'action',
      width: 120,
      render: (_: any, record: Message) => (
        <Space>
          {!record.read && (
            <Button size="small" type="link" onClick={() => handleMarkAsRead(record.id)}>
              标为已读
            </Button>
          )}
          <Popconfirm title="确定删除？" onConfirm={() => handleDelete([record.id])}>
            <Button size="small" type="link" danger>删除</Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <div style={{ padding: 24 }}>
      <Card style={{ marginBottom: 16 }}>
        <Row gutter={24}>
          <Col span={6}>
            <Statistic title="未读消息" value={unreadCount} prefix={<MailOutlined />} />
          </Col>
          <Col span={6}>
            <Statistic title="总消息数" value={totalElements} prefix={<CheckCircleOutlined />} />
          </Col>
        </Row>
      </Card>

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
        <Space>
          <Input
            placeholder="搜索消息标题"
            prefix={<SearchOutlined />}
            value={keyword}
            onChange={e => setKeyword(e.target.value)}
            onPressEnter={() => { setPage(0); fetchMessages(); }}
            style={{ width: 240 }}
            allowClear
          />
          <Select
            placeholder="消息类型"
            value={typeFilter}
            onChange={v => { setTypeFilter(v); setPage(0); }}
            allowClear
            style={{ width: 120 }}
            options={[
              { label: '通知', value: 'info' },
              { label: '成功', value: 'success' },
              { label: '警告', value: 'warning' },
              { label: '错误', value: 'error' },
            ]}
          />
          <Select
            placeholder="已读状态"
            value={readFilter}
            onChange={v => { setReadFilter(v); setPage(0); }}
            allowClear
            style={{ width: 120 }}
            options={[
              { label: '未读', value: false },
              { label: '已读', value: true },
            ]}
          />
        </Space>
        <Space>
          {selectedRowKeys.length > 0 && (
            <Popconfirm title={`确定删除 ${selectedRowKeys.length} 条消息？`} onConfirm={() => handleDelete(selectedRowKeys)}>
              <Button danger icon={<DeleteOutlined />}>删除选中 ({selectedRowKeys.length})</Button>
            </Popconfirm>
          )}
          <Button icon={<CheckCircleOutlined />} onClick={handleMarkAllAsRead}>全部已读</Button>
          <Button icon={<ReloadOutlined />} onClick={fetchMessages}>刷新</Button>
        </Space>
      </div>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={messages}
        loading={loading}
        rowSelection={{
          selectedRowKeys,
          onChange: keys => setSelectedRowKeys(keys as number[]),
        }}
        pagination={{
          current: page + 1,
          pageSize,
          total: totalElements,
          showSizeChanger: true,
          showTotal: t => `共 ${t} 条`,
          onChange: (p, ps) => { setPage(p - 1); setPageSize(ps); },
        }}
      />
    </div>
  );
}
