import { useEffect, useState, useCallback, useMemo } from 'react';
import { useParams } from 'react-router-dom';
import { Spin, Button, Radio, Checkbox, Input, Typography, App, Card, Space, Descriptions, Tag, Progress, Alert } from 'antd';
import { CheckCircleOutlined, FileTextOutlined, ClockCircleOutlined } from '@ant-design/icons';
import { getExam, ExamItem } from '../api/exams';
import api from '../api/client';

const { Title, Text } = Typography;

interface Answer {
  questionId: number;
  value: string;
}

interface VisibleCondition {
  sourceQuestionSortOrder: number;
  expectedValue: string;
}

function formatTimeLeft(seconds: number): string {
  const h = Math.floor(seconds / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  const s = seconds % 60;
  if (h > 0) return `${h}小时${m}分${s}秒`;
  if (m > 0) return `${m}分${s}秒`;
  return `${s}秒`;
}

export default function SubmitPage() {
  const { examId } = useParams<{ examId: string }>();
  const [exam, setExam] = useState<ExamItem | null>(null);
  const [loading, setLoading] = useState(true);
  const [answers, setAnswers] = useState<Record<number, string>>({});
  const [submitting, setSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [submissionId, setSubmissionId] = useState<number | null>(null);
  const [timeLeft, setTimeLeft] = useState<number | null>(null);
  const { message } = App.useApp();

  useEffect(() => {
    if (!examId) return;
    getExam(Number(examId))
      .then(setExam)
      .catch((err) => {
        message.error(err.response?.data?.error || '加载失败');
      })
      .finally(() => setLoading(false));
  }, [examId, message]);

  useEffect(() => {
    if (!exam?.deadline) {
      setTimeLeft(null);
      return;
    }
    const deadlineTime = new Date(exam.deadline).getTime();
    const tick = () => {
      const now = Date.now();
      const diff = Math.ceil((deadlineTime - now) / 1000);
      if (diff <= 0) {
        setTimeLeft(0);
        message.warning('问卷已截止');
      } else {
        setTimeLeft(diff);
      }
    };
    tick();
    const timer = setInterval(tick, 1000);
    return () => clearInterval(timer);
  }, [exam?.deadline, message]);

  const setAnswer = useCallback((questionId: number, value: string) => {
    setAnswers((prev) => ({ ...prev, [questionId]: value }));
  }, []);

  const handleMultiChange = (questionId: number, checkedValues: any[]) => {
    setAnswer(questionId, checkedValues.join(','));
  };

  const questions = exam?.questions || [];

  const isQuestionVisible = useCallback((q: any, index: number, currentAnswers: Record<number, string>): boolean => {
    const cond: VisibleCondition | null = q.visibleCondition || null;
    if (!cond) return true;

    const sourceQ = questions[cond.sourceQuestionSortOrder];
    if (!sourceQ) return true;

    const sourceAnswer = currentAnswers[sourceQ.id];
    if (sourceAnswer === undefined || sourceAnswer === '') return false;

    return sourceAnswer === cond.expectedValue;
  }, [questions]);

  const visibleQuestions = useMemo(() => {
    return questions
      .map((q, i) => ({ q, index: i }))
      .filter(({ q, index }) => isQuestionVisible(q, index, answers))
      .map(({ q, index }) => ({ q, originalIndex: index }));
  }, [questions, answers, isQuestionVisible]);

  const answeredCount = visibleQuestions.filter(({ q }) => answers[q.id] && answers[q.id].trim() !== '').length;

  const handleSubmit = async () => {
    if (!examId) return;
    const missing = visibleQuestions.filter(({ q }) => q.required && (!answers[q.id] || answers[q.id].trim() === ''));
    if (missing.length > 0) {
      message.warning(`还有 ${missing.length} 道必填题未作答，请完成后再提交`);
      return;
    }
    const answerList: Answer[] = visibleQuestions.map(({ q }) => ({
      questionId: q.id,
      value: answers[q.id] || '',
    }));
    setSubmitting(true);
    try {
      const res = await api.post(`/exams/${examId}/submit`, { answers: answerList });
      setSubmissionId(res.data.submissionId);
      setSubmitted(true);
      message.success('提交成功');
    } catch (err: any) {
      message.error(err.response?.data?.error || '提交失败');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <Spin size="large" style={{ display: 'block', margin: '200px auto' }} />;
  if (!exam) return <div style={{ textAlign: 'center', marginTop: 200 }}>问卷不存在</div>;

  if (submitted) {
    return (
      <div style={{ maxWidth: 600, margin: '80px auto', textAlign: 'center' }}>
        <CheckCircleOutlined style={{ fontSize: 64, color: '#52c41a', marginBottom: 16 }} />
        <Title level={3}>提交成功</Title>
        <Text style={{ display: 'block', marginBottom: 24, color: '#888' }}>感谢您的参与！</Text>
        <Card style={{ textAlign: 'left', marginBottom: 24 }}>
          <Descriptions column={1} size="small">
            <Descriptions.Item label="问卷标题">{exam.title}</Descriptions.Item>
            <Descriptions.Item label="总题数">{questions.length}</Descriptions.Item>
            <Descriptions.Item label="已作答">{answeredCount}</Descriptions.Item>
            <Descriptions.Item label="提交时间">{new Date().toLocaleString()}</Descriptions.Item>
          </Descriptions>
        </Card>
        <Space>
          <Button onClick={() => window.location.href = `/submit/${examId}`}>重新填写</Button>
          {submissionId && <Button icon={<FileTextOutlined />} onClick={() => window.open(`/submissions/${examId}?view=${submissionId}`, '_blank')}>查看我的答卷</Button>}
          <Button onClick={() => window.location.href = '/'}>返回首页</Button>
        </Space>
      </div>
    );
  }

  return (
    <div style={{ maxWidth: 800, margin: '0 auto', padding: 24 }}>
      <Title level={3} style={{ textAlign: 'center', marginBottom: 32 }}>{exam.title}</Title>
      {exam.description && <Text style={{ display: 'block', marginBottom: 24 }}>{exam.description}</Text>}

      {timeLeft !== null && timeLeft > 0 && (
        <Alert
          type={timeLeft < 300 ? 'warning' : 'info'}
          icon={<ClockCircleOutlined />}
          message={`距离截止还有 ${formatTimeLeft(timeLeft)}`}
          style={{ marginBottom: 16 }}
          showIcon
        />
      )}
      {timeLeft === 0 && (
        <Alert type="error" message="问卷已截止，无法提交" style={{ marginBottom: 16 }} showIcon />
      )}

      <Progress
        percent={visibleQuestions.length > 0 ? Math.round((answeredCount / visibleQuestions.length) * 100) : 0}
        style={{ marginBottom: 24 }}
        format={() => `${answeredCount}/${visibleQuestions.length}`}
      />

      {visibleQuestions.map(({ q, originalIndex }, displayIndex) => (
        <Card key={q.id} size="small" style={{ marginBottom: 16 }}>
          <div style={{ marginBottom: 12 }}>
            <Text strong>{displayIndex + 1}. {q.title}</Text>
            {q.required && <Text type="danger"> *</Text>}
            <Tag style={{ marginLeft: 8 }}>{TYPE_MAP[q.type]}</Tag>
            {q.visibleCondition && (
              <Tag color="purple" style={{ marginLeft: 4, fontSize: 11 }}>条件显示</Tag>
            )}
          </div>

          {q.type === 'single' && (
            <Radio.Group
              value={answers[q.id] || null}
              onChange={(e) => setAnswer(q.id, e.target.value)}
            >
              <Space direction="vertical">
                {(q.options || []).map((o: any) => (
                  <Radio key={o.label} value={o.label}>{o.label}. {o.text}</Radio>
                ))}
              </Space>
            </Radio.Group>
          )}

          {q.type === 'multi' && (
            <Checkbox.Group
              value={answers[q.id] ? answers[q.id].split(',') : []}
              onChange={(v) => handleMultiChange(q.id, v)}
            >
              <Space direction="vertical">
                {(q.options || []).map((o: any) => (
                  <Checkbox key={o.label} value={o.label}>{o.label}. {o.text}</Checkbox>
                ))}
              </Space>
            </Checkbox.Group>
          )}

          {q.type === 'fill' && (
            <Input
              value={answers[q.id] || ''}
              onChange={(e) => setAnswer(q.id, e.target.value)}
              placeholder="请输入答案"
            />
          )}

          {q.type === 'essay' && (
            <Input.TextArea
              rows={4}
              value={answers[q.id] || ''}
              onChange={(e) => setAnswer(q.id, e.target.value)}
              placeholder="请输入"
              maxLength={q.maxLength || undefined}
              showCount={!!q.maxLength}
            />
          )}

          {q.type === 'judge' && (
            <Radio.Group
              value={answers[q.id] || null}
              onChange={(e) => setAnswer(q.id, e.target.value)}
            >
              <Radio value="true">对</Radio>
              <Radio value="false">错</Radio>
            </Radio.Group>
          )}

          {q.type === 'rank' && (
            <Space direction="vertical" style={{ width: '100%' }}>
              {(q.options || []).map((o: any, oi: number) => (
                <div key={o.label || oi} style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <Input
                    type="number" min={1} max={(q.options || []).length}
                    style={{ width: 60 }}
                    value={answers[q.id]?.split(',')[oi] || ''}
                    onChange={(e) => {
                      const parts = answers[q.id]?.split(',') || [];
                      parts[oi] = e.target.value;
                      setAnswer(q.id, parts.join(','));
                    }}
                  />
                  <Text>{o.text}</Text>
                </div>
              ))}
            </Space>
          )}
        </Card>
      ))}

      {visibleQuestions.length === 0 && (
        <div style={{ textAlign: 'center', padding: 40, color: '#999' }}>暂无可见题目</div>
      )}

      <Button type="primary" size="large" block loading={submitting} onClick={handleSubmit} disabled={visibleQuestions.length === 0 || timeLeft === 0}>
        提交
      </Button>
    </div>
  );
}

const TYPE_MAP: Record<string, string> = {
  single: '单选题', multi: '多选题', fill: '填空题', essay: '简答题', judge: '判断题', rank: '排序题',
};
