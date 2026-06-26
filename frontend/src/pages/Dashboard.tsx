import { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { Table, Button, Input, Space, Tag, Popconfirm, Modal, Typography, App, Skeleton, Empty, Row, Col, Statistic, Card, Select } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined, QrcodeOutlined, BarChartOutlined, CopyOutlined, FileTextOutlined, CheckCircleOutlined, ClockCircleOutlined, EyeOutlined } from '@ant-design/icons';
import type { ColumnsType } from 'antd/es/table';
import { listExams, deleteExam, updateExamStatus, createExam, copyExam, ExamItem, TYPE_LABELS, TYPE_COLORS } from '../api/exams';
import { API_BASE } from '../api/client';
import { useAuth } from '../store/AuthContext';

const { Text } = Typography;

const STATUS_MAP: Record<string, { color: string; label: string }> = {
  draft: { color: 'default', label: '草稿' },
  published: { color: 'green', label: '已发布' },
  closed: { color: 'red', label: '已关闭' },
};

const VISIBILITY_MAP: Record<string, string> = {
  PUBLIC: '公开',
  TENANT: '租户',
  PRIVATE: '私有',
};

export default function Dashboard() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const { message } = App.useApp();

  const [data, setData] = useState<ExamItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [initialLoading, setInitialLoading] = useState(true);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState<string | undefined>(undefined);
  const [shareModal, setShareModal] = useState<{ id: number; title: string } | null>(null);
  const [qrCode, setQrCode] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [createType, setCreateType] = useState<string>('survey');
  const [createVisibility, setCreateVisibility] = useState<string>('');
  const [selectedRowIds, setSelectedRowIds] = useState<number[]>([]);
  const [batchLoading, setBatchLoading] = useState(false);

  const fetchData = useCallback(async (p: number) => {
    setLoading(true);
    try {
      const res = await listExams({ page: p, size: 20, search: search || undefined, type: typeFilter || undefined });
      setData(res.content);
      setTotal(res.totalElements);
      setPage(res.page);
    } catch (err: any) {
      message.error(err.response?.data?.error || '加载失败');
    } finally {
      setLoading(false);
    }
  }, [search, typeFilter, message]);

  useEffect(() => { fetchData(0).finally(() => setInitialLoading(false)); }, [fetchData]);

  useEffect(() => {
    if (!shareModal) { setQrCode(''); return; }
    setQrCode(`${API_BASE}/api/exams/${shareModal.id}/qrcode`);
  }, [shareModal]);

  const handleDelete = async (id: number) => {
    try { await deleteExam(id); message.success('已删除'); fetchData(page); } catch (err: any) { message.error(err.response?.data?.error || '删除失败'); }
  };

  const handlePublish = async (id: number, status: string) => {
    const target = status === 'published' ? 'draft' : 'published';
    try { await updateExamStatus(id, target); message.success(target === 'published' ? '已发布' : '已取消发布'); fetchData(page); } catch (err: any) { message.error(err.response?.data?.error || '操作失败'); }
  };

  const handleNew = async (type: string) => {
    try {
      const title = type === 'exam' ? '未命名考试' : type === 'vote' ? '未命名投票' : type === 'assessment' ? '未命名测评' : type === 'registration' ? '未命名报名' : '未命名问卷';
      const vis = createVisibility || (user?.role === 'SUPER_ADMIN' ? 'PUBLIC' : 'TENANT');
      const exam = await createExam({ title, visibility: vis, type });
      navigate(`/editor/${exam.id}`);
    } catch (err: any) { message.error(err.response?.data?.error || '创建失败'); }
  };

  const handleCopy = async (id: number) => {
    try { await copyExam(id); message.success('复制成功'); fetchData(page); } catch (err: any) { message.error(err.response?.data?.error || '复制失败'); }
  };

  const handleBatchDelete = async () => {
    if (selectedRowIds.length === 0) return;
    Modal.confirm({
      title: `确认删除选中的 ${selectedRowIds.length} 个问卷？`, content: '删除后不可恢复', okText: '删除', okType: 'danger', cancelText: '取消',
      onOk: async () => {
        setBatchLoading(true);
        try { await Promise.all(selectedRowIds.map(id => deleteExam(id))); message.success(`已删除 ${selectedRowIds.length} 个问卷`); setSelectedRowIds([]); }
        catch { message.error('批量删除失败'); }
        finally { setBatchLoading(false); fetchData(page); }
      },
    });
  };

  const handleBatchPublish = async (status: string) => {
    if (selectedRowIds.length === 0) return;
    const target = status === 'published' ? 'draft' : 'published';
    setBatchLoading(true);
    try { await Promise.all(selectedRowIds.map(id => updateExamStatus(id, target))); message.success(`已${target === 'published' ? '发布' : '下架'} ${selectedRowIds.length} 个问卷`); setSelectedRowIds([]); }
    catch { message.error('批量操作失败'); }
    finally { setBatchLoading(false); fetchData(page); }
  };

  const columns: ColumnsType<ExamItem> = [
    { title: '标题', dataIndex: 'title', key: 'title', ellipsis: true, render: (text: string, r: ExamItem) => <a onClick={() => navigate(`/editor/${r.id}`)}>{text}</a> },
    { title: '类型', dataIndex: 'type', key: 'type', width: 70, render: (t: string) => <Tag color={TYPE_COLORS[t]}>{TYPE_LABELS[t] || t}</Tag> },
    { title: '状态', dataIndex: 'status', key: 'status', width: 70, render: (s: string) => { const m = STATUS_MAP[s] || { color: 'default', label: s }; return <Tag color={m.color}>{m.label}</Tag>; } },
    { title: '可见性', dataIndex: 'visibility', key: 'visibility', width: 60, render: (v: string) => VISIBILITY_MAP[v] || v },
    { title: '题目', key: 'questions', width: 50, align: 'center', render: (_: any, r: ExamItem) => r.questions?.length || 0 },
    { title: '提交', key: 'submissions', width: 50, align: 'center', render: (_: any, r: ExamItem) => <span style={{ color: r.submissionCount > 0 ? '#1677ff' : '#bfbfbf', fontWeight: r.submissionCount > 0 ? 500 : 400 }}>{r.submissionCount || 0}</span> },
    { title: '创建者', dataIndex: 'creatorName', key: 'creatorName', width: 80, ellipsis: true },
    { title: '创建时间', dataIndex: 'createdAt', key: 'createdAt', width: 130, render: (t: string) => new Date(t).toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) },
    {
      title: '操作', key: 'actions', width: 200, fixed: 'right',
      render: (_: any, record: ExamItem) => (
        <Space size={4}>
          <Button size="small" icon={<EditOutlined />} onClick={() => navigate(`/editor/${record.id}`)}>编辑</Button>
          <Button size="small" icon={<CopyOutlined />} onClick={() => handleCopy(record.id)}>复制</Button>
          <Button size="small" onClick={() => handlePublish(record.id, record.status)}>{record.status === 'published' ? '下架' : '发布'}</Button>
          <Button size="small" icon={<QrcodeOutlined />} onClick={() => setShareModal({ id: record.id, title: record.title })} />
          <Button size="small" icon={<BarChartOutlined />} onClick={() => navigate(`/stats/${record.id}`)} />
          <Popconfirm title="确认删除？" onConfirm={() => handleDelete(record.id)}>
            <Button size="small" danger icon={<DeleteOutlined />} />
          </Popconfirm>
        </Space>
      ),
    },
  ];

  if (initialLoading) return <div style={{ padding: 24 }}><Skeleton active paragraph={{ rows: 8 }} /></div>;

  return (
    <div>
      <div className="page-header">
        <Typography.Title level={4} style={{ margin: 0 }}>我的问卷</Typography.Title>
        <Button type="primary" size="small" icon={<PlusOutlined />} onClick={() => setCreateOpen(true)}>新建</Button>
      </div>

      <Row gutter={12} style={{ marginBottom: 12 }}>
        {[
          { title: '总问卷', value: total, suffix: '份', color: '#1677ff', icon: <FileTextOutlined /> },
          { title: '已发布', value: data.filter(d => d.status === 'published').length, suffix: '份', color: '#52c41a', icon: <CheckCircleOutlined /> },
          { title: '草稿', value: data.filter(d => d.status === 'draft').length, suffix: '份', color: '#faad14', icon: <ClockCircleOutlined /> },
          { title: '总提交', value: data.reduce((sum, d) => sum + (d.submissionCount || 0), 0), suffix: '次', color: '#722ed1', icon: <EyeOutlined /> },
        ].map(s => (
          <Col span={6} key={s.title}>
            <Card size="small" className="compact-card" bodyStyle={{ padding: '10px 14px' }}>
              <Statistic title={s.title} value={s.value} suffix={s.suffix} valueStyle={{ color: s.color, fontSize: 18, fontWeight: 600 }} prefix={s.icon} />
            </Card>
          </Col>
        ))}
      </Row>

      <div className="filter-bar">
        <Input.Search
          placeholder="搜索标题"
          allowClear
          style={{ width: 200 }}
          size="small"
          value={search}
          onChange={e => setSearch(e.target.value)}
          onSearch={() => fetchData(0)}
        />
        <Select
          placeholder="类型筛选"
          allowClear
          style={{ width: 110 }}
          size="small"
          value={typeFilter}
          onChange={v => { setTypeFilter(v); setPage(0); }}
          options={Object.entries(TYPE_LABELS).map(([k, v]) => ({ label: v, value: k }))}
        />
        {selectedRowIds.length > 0 && (
          <>
            <Text type="secondary" style={{ fontSize: 12 }}>已选 {selectedRowIds.length}</Text>
            <Button size="small" onClick={() => setSelectedRowIds([])}>取消</Button>
            <Button size="small" danger loading={batchLoading} onClick={handleBatchDelete}>删除</Button>
            <Button size="small" loading={batchLoading} onClick={() => handleBatchPublish('draft')}>发布</Button>
            <Button size="small" loading={batchLoading} onClick={() => handleBatchPublish('published')}>下架</Button>
          </>
        )}
      </div>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={data}
        loading={loading}
        size="small"
        scroll={{ x: 'max-content' }}
        locale={{ emptyText: <Empty description="暂无问卷" /> }}
        rowSelection={{ selectedRowKeys: selectedRowIds, onChange: (keys) => setSelectedRowIds(keys as number[]) }}
        pagination={{
          current: page + 1,
          pageSize: 20,
          total,
          onChange: (p) => fetchData(p - 1),
          showTotal: (t) => `共 ${t} 条`,
          size: 'small',
        }}
      />

      <Modal title="分享问卷" open={!!shareModal} onCancel={() => setShareModal(null)} footer={null} width={360}>
        {shareModal && (
          <div style={{ textAlign: 'center' }}>
            <p style={{ fontWeight: 'bold', marginBottom: 8 }}>{shareModal.title}</p>
            <p style={{ fontSize: 13, marginBottom: 8 }}>链接：<Text copyable style={{ fontSize: 13 }}>{`${window.location.origin}/submit/${shareModal.id}`}</Text></p>
            {qrCode && <img src={qrCode} alt="二维码" style={{ width: 160, height: 160 }} />}
          </div>
        )}
      </Modal>

      <Modal title="新建" open={createOpen} onCancel={() => { setCreateOpen(false); setCreateVisibility(''); }} onOk={() => { setCreateOpen(false); setCreateVisibility(''); handleNew(createType); }} width={480}>
        <div style={{ padding: '8px 0' }}>
          <Text strong style={{ display: 'block', marginBottom: 6, fontSize: 13 }}>选择类型</Text>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(5, 1fr)', gap: 8, marginBottom: 12 }}>
            {[
              { type: 'survey', label: '问卷' }, { type: 'exam', label: '考试' }, { type: 'vote', label: '投票' },
              { type: 'assessment', label: '测评' }, { type: 'registration', label: '报名' },
            ].map(item => (
              <div key={item.type} onClick={() => setCreateType(item.type)}
                style={{ padding: '10px 4px', border: `2px solid ${createType === item.type ? '#1677ff' : '#f0f0f0'}`, borderRadius: 6, cursor: 'pointer', textAlign: 'center', background: createType === item.type ? '#e6f4ff' : '#fafafa', fontSize: 13, fontWeight: 500 }}>
                {item.label}
              </div>
            ))}
          </div>
          <Text strong style={{ display: 'block', marginBottom: 6, fontSize: 13 }}>可见性</Text>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 8, marginBottom: 12 }}>
            {[
              { value: 'PUBLIC', label: '公开', desc: '所有人' }, { value: 'TENANT', label: '租户', desc: '本租户' }, { value: 'PRIVATE', label: '私有', desc: '仅自己' },
            ].map(item => (
              <div key={item.value} onClick={() => setCreateVisibility(item.value)}
                style={{ padding: '8px 4px', border: `2px solid ${(createVisibility || (user?.role === 'SUPER_ADMIN' ? 'PUBLIC' : 'TENANT')) === item.value ? '#1677ff' : '#f0f0f0'}`, borderRadius: 6, cursor: 'pointer', textAlign: 'center', background: (createVisibility || (user?.role === 'SUPER_ADMIN' ? 'PUBLIC' : 'TENANT')) === item.value ? '#e6f4ff' : '#fafafa' }}>
                <div style={{ fontWeight: 500, fontSize: 13 }}>{item.label}</div>
                <div style={{ fontSize: 11, color: '#8c8c8c' }}>{item.desc}</div>
              </div>
            ))}
          </div>
          <Text strong style={{ display: 'block', marginBottom: 6, fontSize: 13 }}>快捷模板</Text>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 6 }}>
            {[
              { label: '员工满意度调查', type: 'survey', questions: [
                { type: 'single', title: '您对目前的工作环境满意吗？', required: true, score: 5, options: [{ label: 'A', text: '非常满意' }, { label: 'B', text: '比较满意' }, { label: 'C', text: '一般' }, { label: 'D', text: '不满意' }] },
                { type: 'multi', title: '您认为公司需要改进的方面', required: true, score: 10, options: [{ label: 'A', text: '薪资待遇' }, { label: 'B', text: '晋升机制' }, { label: 'C', text: '培训学习' }, { label: 'D', text: '团队氛围' }] },
                { type: 'essay', title: '您的建议或意见', score: 10 },
              ]},
              { label: '新员工入职登记', type: 'registration', questions: [
                { type: 'fill', title: '姓名', required: true, score: 1 },
                { type: 'single', title: '性别', required: true, options: [{ label: 'A', text: '男' }, { label: 'B', text: '女' }] },
                { type: 'fill', title: '手机号码', required: true, score: 1 },
                { type: 'fill', title: '电子邮箱', required: true, score: 1 },
              ]},
              { label: '活动投票', type: 'vote', questions: [
                { type: 'single', title: '您最希望参加的活动', options: [{ label: 'A', text: '户外拓展' }, { label: 'B', text: '聚餐K歌' }, { label: 'C', text: '短途旅游' }] },
              ]},
              { label: '产品反馈调查', type: 'survey', questions: [
                { type: 'single', title: '您是否愿意推荐我们的产品？', required: true, score: 5, options: [{ label: 'A', text: '非常愿意' }, { label: 'B', text: '愿意' }, { label: 'C', text: '一般' }, { label: 'D', text: '不愿意' }] },
                { type: 'essay', title: '请描述您的使用体验', score: 10 },
              ]},
            ].map(tpl => (
              <Button key={tpl.label} size="small" style={{ textAlign: 'left', height: 'auto', padding: '6px 10px', fontSize: 12 }}
                onClick={() => {
                  setCreateOpen(false);
                  (async () => {
                    try {
                      const vis = createVisibility || (user?.role === 'SUPER_ADMIN' ? 'PUBLIC' : 'TENANT');
                      const exam = await createExam({ title: tpl.label, visibility: vis, type: tpl.type });
                      await import('../api/exams').then(m => m.updateExam(exam.id, { title: tpl.label, visibility: vis, questions: tpl.questions }));
                      navigate(`/editor/${exam.id}`);
                    } catch (err: any) { message.error('创建失败'); }
                  })();
                }}
              >{tpl.label}</Button>
            ))}
          </div>
        </div>
      </Modal>
    </div>
  );
}
