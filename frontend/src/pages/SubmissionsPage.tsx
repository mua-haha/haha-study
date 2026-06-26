import { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Table, Typography, App, Button, Modal, Descriptions, Tag } from 'antd';
import { ArrowLeftOutlined, DownloadOutlined } from '@ant-design/icons';
import type { ColumnsType } from 'antd/es/table';
import api, { API_BASE } from '../api/client';
import { getExam, ExamItem, TYPE_LABELS } from '../api/exams';

const { Title, Text } = Typography;

interface SubmissionItem {
  id: number;
  submittedAt: string;
}

interface AnswerDetail {
  questionId: number;
  questionTitle: string;
  questionType: string;
  value: string;
}

interface SubmissionDetail {
  id: number;
  examId: number;
  examTitle: string;
  submittedAt: string;
  answers: AnswerDetail[];
}

export default function SubmissionsPage() {
  const { examId } = useParams<{ examId: string }>();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [exam, setExam] = useState<ExamItem | null>(null);
  const [submissions, setSubmissions] = useState<SubmissionItem[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);
  const [detail, setDetail] = useState<SubmissionDetail | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [page, setPage] = useState(0);

  const fetchData = async (p: number) => {
    if (!examId) return;
    const id = Number(examId);
    setLoading(true);
    try {
      const [e, s] = await Promise.all([
        getExam(id),
        api.get(`/exams/${id}/submissions?page=${p}&size=20`).then(r => r.data),
      ]);
      setExam(e);
      setSubmissions(s.content);
      setTotal(s.totalElements);
      setPage(s.page);
    } catch { message.error('加载失败'); }
    finally { setLoading(false); }
  };

  useEffect(() => { fetchData(0); }, [examId]);

  const viewDetail = async (submissionId: number) => {
    try {
      const d = await api.get<SubmissionDetail>(`/submissions/${submissionId}`).then(r => r.data);
      setDetail(d);
      setDetailOpen(true);
    } catch { message.error('加载失败'); }
  };

  const columns: ColumnsType<SubmissionItem> = [
    { title: '编号', dataIndex: 'id', key: 'id', width: 80 },
    {
      title: '提交时间', dataIndex: 'submittedAt', key: 'submittedAt', width: 180,
      render: (t: string) => new Date(t).toLocaleString('zh-CN'),
    },
    {
      title: '操作', key: 'actions', width: 100,
      render: (_: any, r: SubmissionItem) => (
        <Button size="small" onClick={() => viewDetail(r.id)}>查看</Button>
      ),
    },
  ];

  const questionTypeLabel = (type: string) => {
    const map: Record<string, string> = { single: '单选', multi: '多选', judge: '判断', fill: '填空', essay: '简答', rank: '排序' };
    return map[type] || type;
  };

  return (
    <div>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 24 }}>
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/stats')} />
        <Title level={3} style={{ margin: 0 }}>{exam?.title || '加载中...'} - 答卷管理</Title>
        {exam && <Tag color={TYPE_LABELS[exam.type] ? 'blue' : 'default'}>{TYPE_LABELS[exam.type] || exam.type}</Tag>}
        <div style={{ flex: 1 }} />
        <Button icon={<DownloadOutlined />} onClick={async () => {
          try {
            const token = localStorage.getItem('token');
            const res = await window.fetch(`${API_BASE}/api/exams/${examId}/export/csv`, {
              headers: { Authorization: `Bearer ${token}` },
            });
            if (!res.ok) { message.error('导出失败'); return; }
            const blob = await res.blob();
            const url = URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            a.download = `${exam?.title || 'export'}-答卷.csv`;
            a.click();
            URL.revokeObjectURL(url);
          } catch { message.error('导出失败'); }
        }}>导出CSV</Button>
      </div>

      <Table rowKey="id" columns={columns} dataSource={submissions} loading={loading}
        pagination={{ current: page + 1, pageSize: 20, total, onChange: (p) => fetchData(p - 1), showTotal: (t) => `共 ${t} 条` }}
      />

      <Modal title="答卷详情" open={detailOpen} onCancel={() => setDetailOpen(false)} footer={null} width={640}>
        {detail && (
          <div>
            <Descriptions column={1} size="small" style={{ marginBottom: 16 }}>
              <Descriptions.Item label="提交编号">{detail.id}</Descriptions.Item>
              <Descriptions.Item label="提交时间">{new Date(detail.submittedAt).toLocaleString('zh-CN')}</Descriptions.Item>
            </Descriptions>
            {detail.answers.map((a, i) => (
              <div key={a.questionId} style={{
                padding: 12, marginBottom: 8, borderRadius: 6,
                background: '#fafafa', border: '1px solid #f0f0f0',
              }}>
                <div style={{ marginBottom: 4 }}>
                  <Text strong>{i + 1}. {a.questionTitle}</Text>
                  <Tag style={{ marginLeft: 8 }}>{questionTypeLabel(a.questionType)}</Tag>
                </div>
                <Text>{a.value || <Text type="secondary">未作答</Text>}</Text>
              </div>
            ))}
          </div>
        )}
      </Modal>
    </div>
  );
}
