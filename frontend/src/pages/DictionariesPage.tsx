import { useEffect, useState, useCallback } from 'react';
import { Table, Button, Modal, Form, Input, InputNumber, Select, Space, Tag, Typography, App, Card, Row, Col, Statistic, Switch, Popconfirm, Collapse } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined, ReloadOutlined, BookOutlined } from '@ant-design/icons';
import api from '../api/client';

const { Title, Text } = Typography;

interface DictItem {
  id: number;
  category: string;
  code: string;
  label: string;
  sortOrder: number;
  enabled: boolean;
  remark?: string;
}

const CATEGORY_LABELS: Record<string, string> = {
  gender: '性别',
  education: '学历',
  age_range: '年龄段',
  marriage: '婚姻状况',
  city_level: '城市级别',
  industry: '行业',
  occupation: '职业',
  nationality: '国籍',
  ethnicity: '民族',
};

export default function DictionariesPage() {
  const { message } = App.useApp();
  const [grouped, setGrouped] = useState<Record<string, DictItem[]>>({});
  const [loading, setLoading] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<DictItem | null>(null);
  const [form] = Form.useForm();
  const [total, setTotal] = useState(0);
  const [categoryCount, setCategoryCount] = useState(0);

  const fetch = useCallback(async () => {
    setLoading(true);
    try {
      const res = await api.get('/sys/dictionaries');
      const data = res.data || {};
      setGrouped(data);
      let totalItems = 0;
      let cats = 0;
      for (const key of Object.keys(data)) {
        totalItems += data[key].length;
        cats++;
      }
      setTotal(totalItems);
      setCategoryCount(cats);
    } catch (err: any) {
      message.error('加载失败');
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => { fetch(); }, [fetch]);

  const handleCreate = () => {
    setEditing(null);
    form.resetFields();
    form.setFieldsValue({ sortOrder: 0, enabled: true });
    setModalOpen(true);
  };

  const handleEdit = (item: DictItem) => {
    setEditing(item);
    form.setFieldsValue(item);
    setModalOpen(true);
  };

  const handleSave = async (values: any) => {
    try {
      if (editing) {
        await api.put(`/sys/dictionaries/${editing.id}`, values);
        message.success('已更新');
      } else {
        await api.post('/sys/dictionaries', values);
        message.success('已创建');
      }
      setModalOpen(false);
      fetch();
    } catch (err: any) {
      message.error(err.response?.data?.error || '操作失败');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await api.delete(`/sys/dictionaries/${id}`);
      message.success('已删除');
      fetch();
    } catch (err: any) {
      message.error('删除失败');
    }
  };

  const handleToggle = async (item: DictItem, checked: boolean) => {
    try {
      await api.put(`/sys/dictionaries/${item.id}/enabled`, { enabled: checked });
      message.success(checked ? '已启用' : '已禁用');
      fetch();
    } catch (err: any) {
      message.error('操作失败');
    }
  };

  const columns = [
    {
      title: '编码', dataIndex: 'code', key: 'code', width: 160,
      render: (v: string) => <Text code>{v}</Text>,
    },
    {
      title: '名称', dataIndex: 'label', key: 'label',
      render: (v: string) => <Text strong>{v}</Text>,
    },
    {
      title: '排序', dataIndex: 'sortOrder', key: 'sortOrder', width: 80,
    },
    {
      title: '状态', dataIndex: 'enabled', key: 'enabled', width: 100,
      render: (enabled: boolean, record: DictItem) => (
        <Switch
          checked={enabled}
          checkedChildren="启用"
          unCheckedChildren="禁用"
          onChange={(checked) => handleToggle(record, checked)}
          size="small"
        />
      ),
    },
    {
      title: '操作', key: 'actions', width: 140,
      render: (_: any, record: DictItem) => (
        <Space>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>编辑</Button>
          <Popconfirm title="确定删除？" onConfirm={() => handleDelete(record.id)}>
            <Button type="link" danger size="small" icon={<DeleteOutlined />}>删除</Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <div style={{ padding: 24 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <Title level={3} style={{ margin: 0 }}>数据字典</Title>
        <Space>
          <Button icon={<ReloadOutlined />} onClick={fetch}>刷新</Button>
          <Button type="primary" icon={<PlusOutlined />} onClick={handleCreate}>新增字典项</Button>
        </Space>
      </div>

      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={6}>
          <Card size="small">
            <Statistic title="字典分类" value={categoryCount} suffix="个" prefix={<BookOutlined />} />
          </Card>
        </Col>
        <Col span={6}>
          <Card size="small">
            <Statistic title="字典项总数" value={total} suffix="项" />
          </Card>
        </Col>
      </Row>

      <Card loading={loading}>
        <Collapse defaultActiveKey={Object.keys(grouped)}>
          {Object.entries(grouped).map(([category, items]) => (
            <Collapse.Panel
              key={category}
              header={
                <Space>
                  <Text strong>{CATEGORY_LABELS[category] || category}</Text>
                  <Tag>{items.length} 项</Tag>
                  <Text type="secondary" style={{ fontSize: 12 }}>({category})</Text>
                </Space>
              }
            >
              <Table
                rowKey="id"
                columns={columns}
                dataSource={items}
                pagination={false}
                size="small"
              />
            </Collapse.Panel>
          ))}
        </Collapse>
      </Card>

      <Modal
        title={editing ? '编辑字典项' : '新增字典项'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => form.submit()}
        okText="保存"
        width={480}
      >
        <Form form={form} layout="vertical" onFinish={handleSave}>
          <Form.Item name="category" label="分类编码" rules={[{ required: true, message: '请输入分类编码' }]}>
            <Input placeholder="如 education, gender" disabled={!!editing} />
          </Form.Item>
          <Form.Item name="code" label="字典项编码" rules={[{ required: true, message: '请输入编码' }]}>
            <Input placeholder="如 bachelor, male" />
          </Form.Item>
          <Form.Item name="label" label="字典项名称" rules={[{ required: true, message: '请输入名称' }]}>
            <Input placeholder="如 本科、男" />
          </Form.Item>
          <Form.Item name="sortOrder" label="排序">
            <InputNumber min={0} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="enabled" label="状态" valuePropName="checked">
            <Switch checkedChildren="启用" unCheckedChildren="禁用" />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
