import { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Spin, Typography, Card, Statistic, Row, Col, Progress, Tag, App, Button } from 'antd';
import { ArrowLeftOutlined, DownloadOutlined, FilePdfOutlined } from '@ant-design/icons';
import { getExam, ExamItem } from '../api/exams';
import api, { API_BASE } from '../api/client';

const { Title, Text } = Typography;

interface QuestionStats {
  answerCount: number;
  distribution: Record<string, number>;
}

interface StatsData {
  submissionCount: number;
  questionStats: Record<number, QuestionStats>;
}

export default function StatsPage() {
  const { examId } = useParams<{ examId: string }>();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [exam, setExam] = useState<ExamItem | null>(null);
  const [stats, setStats] = useState<StatsData | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!examId) return;
    const id = Number(examId);
    if (isNaN(id)) return;
    Promise.all([
      getExam(id),
      api.get<StatsData>(`/exams/${id}/stats`).then(r => r.data),
    ])
      .then(([e, s]) => { setExam(e); setStats(s); })
      .catch((err) => message.error(err.response?.data?.error || '加载失败'))
      .finally(() => setLoading(false));
  }, [examId, message]);

  if (loading) return <Spin size="large" style={{ display: 'block', margin: '200px auto' }} />;
  if (!exam || !stats) return <div style={{ textAlign: 'center', marginTop: 200 }}>数据不存在</div>;

  const total = stats.submissionCount;

  return (
    <div>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 24 }}>
        <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/dashboard')} />
        <Title level={3} style={{ margin: 0 }}>{exam.title} - 统计数据</Title>
        <Tag color={exam.status === 'published' ? 'green' : 'default'}>{exam.status}</Tag>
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
        <Button icon={<FilePdfOutlined />} onClick={() => {
          const printWindow = window.open('', '_blank');
          if (!printWindow) return;
          const questions = (exam?.questions || []).map((q: any) => {
            const qs = stats?.questionStats[q.id];
            const dist = qs?.distribution || {};
            const total = stats?.submissionCount || 0;
            let distHtml = '';
            if (q.type === 'fill' || q.type === 'essay') {
              distHtml = Object.entries(dist).map(([v, c]) => `<div>${v} (${c}人)</div>`).join('') || '<div>暂无</div>';
            } else {
              distHtml = Object.entries(dist).map(([v, c]) => {
                const pct = total > 0 ? Math.round(((c as number) / total) * 100) : 0;
                return `<div>${v}: ${c}人 (${pct}%)</div>`;
              }).join('');
            }
            return `<div style="margin-bottom:16px;padding:12px;border:1px solid #eee;border-radius:6px">
              <div style="font-weight:600;margin-bottom:8px">${q.title} [${q.type}]</div>
              <div>已答: ${qs?.answerCount || 0}人</div>
              ${distHtml}
            </div>`;
          }).join('');
          printWindow.document.write(`<!DOCTYPE html><html><head><meta charset="utf-8"><title>${exam?.title} - 统计报告</title>
            <style>body{font-family:system-ui,sans-serif;max-width:800px;margin:0 auto;padding:24px}h1{font-size:20px;text-align:center}</style></head>
            <body><h1>${exam?.title} - 统计报告</h1>
            <p>提交总数: ${stats?.submissionCount || 0} 份</p>
            ${questions}</body></html>`);
          printWindow.document.close();
          printWindow.print();
        }}>导出PDF</Button>
      </div>

      <Card style={{ marginBottom: 24 }}>
        <Statistic title="提交总数" value={total} suffix="份" />
      </Card>

      {(exam.questions || []).map((q: any) => {
        const qs = stats.questionStats[q.id];
        if (!qs) return null;
        const dist = qs.distribution || {};
        const distTotal = Object.values(dist).reduce((a: number, b: number) => a + b, 0);

        return (
          <Card key={q.id} size="small" style={{ marginBottom: 16 }} title={`${q.title}`}
            extra={<Text type="secondary">[已答 {qs.answerCount} 题]</Text>}
          >
            {q.type === 'fill' || q.type === 'essay' ? (
              Object.entries(dist).length > 0 ? (
                Object.entries(dist).map(([val, count]) => (
                  <div key={val} style={{ marginBottom: 4 }}>{val} (共 {count} 人)</div>
                ))
              ) : (
                <Text type="secondary">暂无作答</Text>
              )
            ) : q.type === 'judge' ? (
              <Row gutter={16}>
                {[['true', '对'], ['false', '错']].map(([val, label]) => (
                  <Col span={12} key={val}>
                    <div style={{ marginBottom: 8 }}>{label}: {dist[val] || 0} 人 ({total > 0 ? Math.round(((dist[val] || 0) / total) * 100) : 0}%)</div>
                  </Col>
                ))}
              </Row>
            ) : (
              (q.options || []).map((o: any) => {
                const count = dist[o.label] || 0;
                const pct = total > 0 ? (count / total) * 100 : 0;
                return (
                  <div key={o.label} style={{ marginBottom: 8 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                      <Text>{o.label}. {o.text}</Text>
                      <Text type="secondary">{count} 人 ({Math.round(pct)}%)</Text>
                    </div>
                    <Progress percent={Math.round(pct)} size="small" showInfo={false} />
                  </div>
                );
              })
            )}
          </Card>
        );
      })}
    </div>
  );
}
