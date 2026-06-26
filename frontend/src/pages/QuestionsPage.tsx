import { useEffect, useState, useCallback } from 'react';
import { Table, Button, Modal, Form, Input, Select, InputNumber, Switch, Space, Tag, Typography, App, Tabs, Skeleton, Upload, Popconfirm, Row, Col, Statistic, Card } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined, MinusCircleOutlined, UploadOutlined, SearchOutlined, BookOutlined, CopyOutlined } from '@ant-design/icons';
import type { ColumnsType } from 'antd/es/table';
import { listBankQuestions, createBankQuestion, updateBankQuestion, deleteBankQuestion, importQuestionsCSV, listQuestionCategories, BankQuestion } from '../api/questions';

const { Title, Text } = Typography;
const { TextArea } = Input;

const QUESTION_TYPES = [
  { value: 'single', label: '单选题' },
  { value: 'multi', label: '多选题' },
  { value: 'judge', label: '判断题' },
  { value: 'fill', label: '填空题' },
  { value: 'essay', label: '简答题' },
  { value: 'rank', label: '排序题' },
];

const Q_TYPE_LABELS: Record<string, string> = {
  single: '单选题', multi: '多选题', judge: '判断题',
  fill: '填空题', essay: '简答题', rank: '排序题',
};

const Q_TYPE_COLORS: Record<string, string> = {
  single: 'blue', multi: 'green', judge: 'orange',
  fill: 'cyan', essay: 'purple', rank: 'magenta',
};

export default function QuestionsPage() {
  const { message } = App.useApp();
  const [data, setData] = useState<BankQuestion[]>([]);
  const [loading, setLoading] = useState(false);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(20);
  const [typeFilter, setTypeFilter] = useState<string>('');
  const [search, setSearch] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<BankQuestion | null>(null);
  const [form] = Form.useForm();
  const [importOpen, setImportOpen] = useState(false);
  const [categories, setCategories] = useState<string[]>([]);

  const fetchCategories = useCallback(async () => {
    try {
      const cats = await listQuestionCategories();
      setCategories(cats);
    } catch {}
  }, []);

  useEffect(() => { fetchCategories(); }, [fetchCategories]);

  const fetch = useCallback(async (p: number, ps?: number) => {
    setLoading(true);
    try {
      const res = await listBankQuestions({
        page: p,
        size: ps || pageSize,
        search: search || undefined,
        category: categoryFilter || undefined,
      });
      // Client-side type filter (backend doesn't have type filter param yet)
      const filtered = typeFilter ? res.content.filter(q => q.type === typeFilter) : res.content;
      setData(filtered);
      setTotal(typeFilter ? filtered.length : res.totalElements);
      setPage(p);
    } catch (err: any) {
      message.error(err.response?.data?.error || '加载失败');
    } finally {
      setLoading(false);
    }
  }, [typeFilter, search, categoryFilter, pageSize, message]);

  useEffect(() => { fetch(0); }, [fetch]);

  const handleSubmit = async (values: any) => {
    try {
      const payload = {
        ...values,
        score: values.score || 0,
        required: values.required ?? true,
        options: values.type === 'single' || values.type === 'multi'
          ? (values.options || []).filter((o: any) => o.text)
          : values.type === 'rank'
            ? (values.options || []).filter((o: any) => o.text).map((o: any, i: number) => ({ ...o, label: String(i + 1) }))
            : undefined,
      };
      if (editing) {
        await updateBankQuestion(editing.id, payload);
        message.success('已更新');
      } else {
        await createBankQuestion(payload);
        message.success('已创建');
      }
      setOpen(false);
      setEditing(null);
      form.resetFields();
      fetch(page);
      fetchCategories();
    } catch (err: any) {
      message.error(err.response?.data?.error || '操作失败');
    }
  };

  const handleEdit = (record: BankQuestion) => {
    setEditing(record);
    form.setFieldsValue({
      ...record,
      options: record.options?.length ? record.options : [{ label: '', text: '' }],
    });
    setOpen(true);
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteBankQuestion(id);
      message.success('已删除');
      fetch(page);
      fetchCategories();
    } catch (err: any) {
      message.error('删除失败');
    }
  };

  const handleImportCSV = async (file: File) => {
    try {
      const res = await importQuestionsCSV(file);
      message.success(res.message || '导入成功');
      setImportOpen(false);
      fetch(0);
      fetchCategories();
    } catch (err: any) {
      message.error(err.response?.data?.error || '导入失败');
    }
    return false;
  };

  const columns: ColumnsType<BankQuestion> = [
    {
      title: '类型', dataIndex: 'type', key: 'type', width: 90,
      render: (t: string) => <Tag color={Q_TYPE_COLORS[t]}>{Q_TYPE_LABELS[t] || t}</Tag>,
    },
    {
      title: '标题', dataIndex: 'title', key: 'title', ellipsis: true,
    },
    {
      title: '选项', key: 'options', width: 60, align: 'center',
      render: (_: any, r: BankQuestion) => r.options?.length || 0,
    },
    {
      title: '分值', dataIndex: 'score', key: 'score', width: 60, align: 'center',
      render: (v: number) => v || 0,
    },
    {
      title: '必答', dataIndex: 'required', key: 'required', width: 60, align: 'center',
      render: (v: boolean) => v ? <Tag color="red">是</Tag> : <Tag>否</Tag>,
    },
    {
      title: '分类', dataIndex: 'category', key: 'category', width: 100,
      render: (v: string) => v || <Text type="secondary">-</Text>,
    },
    {
      title: '创建者', dataIndex: 'creatorName', key: 'creatorName', width: 100,
    },
    {
      title: '创建时间', dataIndex: 'createdAt', key: 'createdAt', width: 160,
      render: (t: string) => t ? new Date(t).toLocaleString('zh-CN') : '-',
    },
    {
      title: '操作', key: 'actions', width: 140, fixed: 'right',
      render: (_: any, r: BankQuestion) => (
        <Space size="small">
          <Button size="small" icon={<EditOutlined />} onClick={() => handleEdit(r)}>编辑</Button>
          <Popconfirm title="确定删除此题目？" onConfirm={() => handleDelete(r.id)} okText="删除" cancelText="取消">
            <Button size="small" danger icon={<DeleteOutlined />} />
          </Popconfirm>
        </Space>
      ),
    },
  ];

  const type = Form.useWatch('type', form);

  if (loading && data.length === 0 && page === 0) {
    return <div style={{ padding: 24 }}><Skeleton active paragraph={{ rows: 8 }} /></div>;
  }

  return (
    <div style={{ padding: 24 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
        <Title level={3} style={{ margin: 0 }}>题库管理</Title>
        <Space>
          <Input
            placeholder="搜索标题"
            prefix={<SearchOutlined />}
            allowClear
            value={search}
            onChange={e => setSearch(e.target.value)}
            onPressEnter={() => fetch(0)}
            style={{ width: 200 }}
          />
          <Select
            placeholder="分类筛选"
            allowClear
            value={categoryFilter || undefined}
            onChange={v => { setCategoryFilter(v || ''); }}
            style={{ width: 140 }}
            options={categories.map(c => ({ label: c, value: c }))}
          />
          <Button icon={<UploadOutlined />} onClick={() => setImportOpen(true)}>批量导入</Button>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => { setEditing(null); form.resetFields(); setOpen(true); }}>
            新建题目
          </Button>
        </Space>
      </div>

      <Row gutter={16} style={{ marginBottom: 16 }}>
        <Col span={4}>
          <Card size="small" style={{ textAlign: 'center' }}>
            <Statistic title="总题数" value={total} />
          </Card>
        </Col>
        {QUESTION_TYPES.slice(0, 4).map(t => (
          <Col key={t.value} span={4}>
            <Card size="small" style={{ textAlign: 'center', cursor: 'pointer' }}
              onClick={() => setTypeFilter(typeFilter === t.value ? '' : t.value)}>
              <Statistic
                title={t.label}
                value={data.filter(q => q.type === t.value).length}
                valueStyle={{ color: typeFilter === t.value ? '#1677ff' : undefined }}
              />
            </Card>
          </Col>
        ))}
      </Row>

      <Tabs
        activeKey={typeFilter || 'all'}
        onChange={(k) => setTypeFilter(k === 'all' ? '' : k)}
        items={[
          { key: 'all', label: `全部 (${total})` },
          ...QUESTION_TYPES.map(t => ({ key: t.value, label: t.label })),
        ]}
        style={{ marginBottom: 16 }}
      />
      <Table
        rowKey="id"
        columns={columns}
        dataSource={data}
        loading={loading}
        scroll={{ x: 1000 }}
        pagination={{
          current: page + 1,
          pageSize,
          total,
          showSizeChanger: true,
          pageSizeOptions: ['10', '20', '50'],
          onChange: (p, ps) => { setPageSize(ps); fetch(p - 1, ps); },
          showTotal: (t) => `共 ${t} 条`,
        }}
      />

      <Modal
        title={editing ? '编辑题目' : '新建题目'}
        open={open}
        onCancel={() => { setOpen(false); setEditing(null); }}
        onOk={() => form.submit()}
        width={640}
      >
        <Form form={form} layout="vertical" onFinish={handleSubmit} initialValues={{ required: true, score: 0, options: [{ label: '', text: '' }] }}>
          <Form.Item name="type" label="题型" rules={[{ required: true }]}>
            <Select options={QUESTION_TYPES} onChange={() => form.setFieldsValue({ options: [{ label: '', text: '' }] })} />
          </Form.Item>
          <Form.Item name="title" label="题目标题" rules={[{ required: true }]}>
            <TextArea rows={2} />
          </Form.Item>
          <Space size={16}>
            <Form.Item name="required" label="必答" valuePropName="checked"><Switch /></Form.Item>
            <Form.Item name="score" label="分值"><InputNumber min={0} /></Form.Item>
            <Form.Item name="category" label="分类"><Input style={{ width: 160 }} placeholder="如：数学、英语" /></Form.Item>
            {type === 'multi' && (
              <Form.Item name="maxSelect" label="最多可选"><InputNumber min={1} /></Form.Item>
            )}
            {type === 'fill' && (
              <Form.Item name="answer" label="参考答案"><Input style={{ width: 200 }} /></Form.Item>
            )}
            {type === 'essay' && (
              <Form.Item name="maxLength" label="最大字数"><InputNumber min={0} /></Form.Item>
            )}
            {type === 'judge' && (
              <Form.Item name="correctAnswer" label="正确答案">
                <Select style={{ width: 100 }} options={[{ value: true as any, label: '对' }, { value: false as any, label: '错' }]} />
              </Form.Item>
            )}
          </Space>

          {(type === 'single' || type === 'multi') && (
            <Form.List name="options">
              {(fields, { add, remove }) => (
                <div style={{ marginTop: 16 }}>
                  <Text strong>选项</Text>
                  {fields.map(({ key, name, ...rest }) => (
                    <Space key={key} style={{ display: 'flex', marginTop: 8 }} align="baseline">
                      <Form.Item {...rest} name={[name, 'label']}><Input style={{ width: 60 }} placeholder="编号" /></Form.Item>
                      <Form.Item {...rest} name={[name, 'text']} rules={[{ required: true, message: '请输入选项' }]}><Input style={{ width: 300 }} placeholder="选项内容" /></Form.Item>
                      <MinusCircleOutlined onClick={() => remove(name)} />
                    </Space>
                  ))}
                  <Button type="dashed" onClick={() => add({ label: '', text: '' })} style={{ marginTop: 8 }}>添加选项</Button>
                </div>
              )}
            </Form.List>
          )}

          {type === 'rank' && (
            <Form.List name="options">
              {(fields, { add, remove }) => (
                <div style={{ marginTop: 16 }}>
                  <Text strong>排序项</Text>
                  {fields.map(({ key, name, ...rest }) => (
                    <Space key={key} style={{ display: 'flex', marginTop: 8 }} align="baseline">
                      <Form.Item {...rest} name={[name, 'text']} rules={[{ required: true, message: '请输入内容' }]}><Input style={{ width: 360 }} placeholder="排序项内容" /></Form.Item>
                      <MinusCircleOutlined onClick={() => remove(name)} />
                    </Space>
                  ))}
                  <Button type="dashed" onClick={() => add({ text: '' })} style={{ marginTop: 8 }}>添加排序项</Button>
                </div>
              )}
            </Form.List>
          )}
        </Form>
      </Modal>

      <Modal title="批量导入题目" open={importOpen} onCancel={() => setImportOpen(false)} footer={null}>
        <div style={{ padding: '16px 0' }}>
          <Text style={{ display: 'block', marginBottom: 12 }}>CSV格式：类型,标题,必答,分值,分类,选项1,选项2,...（单选/多选题需填选项）</Text>
          <Upload.Dragger
            accept=".csv"
            beforeUpload={handleImportCSV}
            showUploadList={false}
          >
            <p style={{ fontSize: 40, color: '#1677ff' }}><UploadOutlined /></p>
            <p>点击或拖拽CSV文件到此处</p>
          </Upload.Dragger>
        </div>
      </Modal>
    </div>
  );
}
