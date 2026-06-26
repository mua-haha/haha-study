import { Layout, Input, Button, Space, Select, App, Modal, Table, Tag, DatePicker } from 'antd';
import { DownloadOutlined, UploadOutlined, EyeOutlined, ArrowLeftOutlined, SaveOutlined, DatabaseOutlined, CopyOutlined } from '@ant-design/icons';
import { useExamContext } from '../store/ExamContext';
import { useRef, useCallback, useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Question, Option, RankOption } from '../types/question';
import { createExam, updateExam, listExams, getExam, ExamItem, TYPE_LABELS as EXAM_TYPE_LABELS } from '../api/exams';
import { listBankQuestions, BankQuestion } from '../api/questions';
import { v4 as uuidv4 } from 'uuid';
import dayjs from 'dayjs';

const { Header: AntHeader } = Layout;

const TYPE_LABELS: Record<string, string> = {
  single: '单选题', multi: '多选题', fill: '填空题', essay: '简答题', judge: '判断题', rank: '排序题',
};

function renderOptions(options: Option[] | RankOption[]): string {
  return (options as Option[]).map(o =>
    `    <div style="margin:4px 0">${o.label ? `<span style="font-weight:600;margin-right:8px">${o.label}.</span>` : ''}${o.text}${o.image ? `<br><img src="${o.image}" style="max-width:200px;margin-top:4px" />` : ''}</div>`
  ).join('\n');
}

function renderQuestions(questions: Question[]): string {
  return questions.map((q, i) => {
    let body = '';
    switch (q.type) {
      case 'single':
        body = renderOptions(q.options);
        break;
      case 'multi':
        body = renderOptions(q.options) + (q.maxSelect ? `\n    <div style="color:#888;font-size:13px">最多可选 ${q.maxSelect} 项</div>` : '');
        break;
      case 'fill':
        body = '    <div style="border-bottom:1px solid #ccc;width:300px;margin-top:8px">&nbsp;</div>';
        break;
      case 'essay':
        body = '    <div style="border:1px solid #ccc;border-radius:4px;height:100px;margin-top:8px"></div>';
        break;
      case 'judge':
        body = '    <div>○ 对 &nbsp;&nbsp; ○ 错</div>';
        break;
      case 'rank':
        body = (q.options as RankOption[]).map(o => `    <div style="padding:6px;border:1px solid #eee;border-radius:4px;margin:4px 0">↕ ${o.text}</div>`).join('\n');
        break;
    }
    return `<div style="background:#fff;border:1px solid #f0f0f0;border-radius:8px;padding:16px;margin-bottom:12px">
      <div style="display:flex;justify-content:space-between;margin-bottom:8px">
        <span style="font-weight:600">${i + 1}. ${q.title || '(未填写)'}${q.required ? ' <span style="color:red">*</span>' : ''} <span style="font-weight:400;color:#888;font-size:13px;margin-left:8px">[${TYPE_LABELS[q.type]}]</span></span>
        <span style="color:#888;font-size:13px">${q.score} 分</span>
      </div>
      <div style="margin-bottom:8px">${q.titleImage ? `<img src="${q.titleImage}" style="max-width:300px;margin-top:4px" />` : ''}</div>
${body}
    </div>`;
  }).join('\n');
}

function toBackendQuestions(questions: Question[]): any[] {
  return questions.map((q) => {
    const base: any = {
      type: q.type,
      title: q.title,
      titleImage: q.titleImage,
      required: q.required,
      score: q.score,
      saveToBank: q.saveToBank || false,
    };
    if (q.type === 'single' || q.type === 'multi') {
      base.options = q.options.map((o: Option) => ({ label: o.label, text: o.text, image: o.image }));
      if (q.type === 'multi') base.maxSelect = (q as any).maxSelect;
    }
    if (q.type === 'rank') {
      base.options = q.options.map((o: RankOption) => ({ text: o.text }));
    }
    if (q.type === 'fill') base.answer = (q as any).answer;
    if (q.type === 'essay') base.maxLength = (q as any).maxLength;
    if (q.type === 'judge') base.correctAnswer = (q as any).correctAnswer;
    return base;
  });
}

function bankToEditorQuestion(bq: BankQuestion): Question {
  return {
    id: uuidv4(),
    type: bq.type as any,
    title: bq.title,
    titleImage: bq.titleImage || undefined,
    required: bq.required,
    score: bq.score,
    options: bq.type === 'single' || bq.type === 'multi'
      ? bq.options.map(o => ({ id: uuidv4(), label: o.label, text: o.text, image: o.image || undefined }))
      : bq.type === 'rank'
        ? bq.options.map(o => ({ id: uuidv4(), text: o.text }))
        : undefined as any,
    ...(bq.type === 'multi' ? { maxSelect: bq.maxSelect } : {}),
    ...(bq.type === 'essay' ? { maxLength: bq.maxLength } : {}),
    ...(bq.type === 'judge' ? { correctAnswer: bq.correctAnswer } : {}),
  } as Question;
}

export default function Header() {
  const { state, dispatch } = useExamContext();
  const fileInputRef = useRef<HTMLInputElement>(null);
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [importOpen, setImportOpen] = useState(false);
  const [bankQuestions, setBankQuestions] = useState<BankQuestion[]>([]);
  const [selectedIds, setSelectedIds] = useState<number[]>([]);
  const [examImportOpen, setExamImportOpen] = useState(false);
  const [examsList, setExamsList] = useState<ExamItem[]>([]);
  const [selectedExamId, setSelectedExamId] = useState<number | null>(null);
  const [deadline, setDeadline] = useState<string | null>(null);
  const lastSavedRef = useRef<string>('');

  // Auto-save every 30 seconds if there are unsaved changes
  useEffect(() => {
    if (!state.examId) return;
    const interval = setInterval(async () => {
      const current = JSON.stringify(toBackendQuestions(state.questions));
      if (current !== lastSavedRef.current) {
        try {
          await updateExam(state.examId!, {
            title: state.examTitle,
            visibility: state.visibility,
            questions: toBackendQuestions(state.questions),
            deadline: deadline || undefined,
          } as any);
          lastSavedRef.current = current;
          message.info('已自动保存');
        } catch { /* silent */ }
      }
    }, 30000);
    return () => clearInterval(interval);
  }, [state.examId, state.questions, state.examTitle, state.visibility, deadline, message]);

  const handleSave = async () => {
    try {
      const data: any = {
        title: state.examTitle,
        visibility: state.visibility,
        questions: toBackendQuestions(state.questions),
        deadline: deadline || undefined,
      };
      if (state.examId) {
        await updateExam(state.examId, data);
        lastSavedRef.current = JSON.stringify(toBackendQuestions(state.questions));
        message.success('保存成功');
      } else {
        const exam = await createExam(data);
        dispatch({ type: 'SET_EXAM_ID', payload: { id: exam.id } });
        lastSavedRef.current = JSON.stringify(toBackendQuestions(state.questions));
        message.success('创建成功');
        navigate(`/editor/${exam.id}`, { replace: true });
      }
    } catch (err: any) {
      message.error(err.response?.data?.error || '保存失败');
    }
  };

  const handleExport = () => {
    const exam = { id: crypto.randomUUID(), title: state.examTitle, visibility: state.visibility, questions: state.questions };
    const blob = new Blob([JSON.stringify(exam, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${state.examTitle || 'exam'}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleImport = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const exam = JSON.parse(reader.result as string);
        if (exam.questions) {
          dispatch({ type: 'LOAD_EXAM', payload: { id: null, title: exam.title || '', questions: exam.questions } });
          message.success('导入成功');
        }
      } catch {
        message.error('文件格式错误');
      }
    };
    reader.readAsText(file);
    e.target.value = '';
  };

  const openImport = async () => {
    try {
      const res = await listBankQuestions();
      setBankQuestions(res.content);
      setSelectedIds([]);
      setImportOpen(true);
    } catch { message.error('加载题库失败'); }
  };

  const confirmImport = () => {
    const selected = bankQuestions.filter(bq => selectedIds.includes(bq.id));
    const questions = selected.map(bankToEditorQuestion);
    dispatch({ type: 'ADD_QUESTIONS', payload: { questions } });
    message.success(`已导入 ${questions.length} 题`);
    setImportOpen(false);
  };

  const openExamImport = async () => {
    try {
      const res = await listExams({ size: 100 });
      setExamsList(res.content.filter(e => e.id !== state.examId));
      setSelectedExamId(null);
      setExamImportOpen(true);
    } catch { message.error('加载问卷列表失败'); }
  };

  const confirmExamImport = async () => {
    if (!selectedExamId) return;
    try {
      const exam = await getExam(selectedExamId);
      const questions = (exam.questions || []).map((q: any) => ({
        ...q,
        id: uuidv4(),
      }));
      dispatch({ type: 'ADD_QUESTIONS', payload: { questions } });
      message.success(`已导入 ${questions.length} 题`);
      setExamImportOpen(false);
    } catch { message.error('导入失败'); }
  };

  const handlePreview = useCallback(() => {
    const questionsHtml = renderQuestions(state.questions);
    const html = `<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><title>${state.examTitle} - 预览</title>
<style>body{font-family:system-ui,sans-serif;max-width:800px;margin:0 auto;padding:24px;background:#f5f5f5}h1{font-size:20px;text-align:center;margin-bottom:24px}</style>
</head><body><h1>${state.examTitle}</h1>${questionsHtml || '<p style="color:#999;text-align:center">暂无题目</p>'}</body></html>`;
    const blob = new Blob([html], { type: 'text/html;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    window.open(url, '_blank');
    setTimeout(() => URL.revokeObjectURL(url), 30000);
  }, [state]);

  return (<>
    <AntHeader style={{ display: 'flex', alignItems: 'center', gap: 16, background: '#fff', borderBottom: '1px solid #f0f0f0', padding: '0 24px', height: 64 }}>
      <Button type="text" icon={<ArrowLeftOutlined />} onClick={() => navigate('/dashboard')} />
      <Input
        variant="borderless"
        value={state.examTitle}
        onChange={e => dispatch({ type: 'SET_EXAM_TITLE', payload: { title: e.target.value } })}
        style={{ fontSize: 18, fontWeight: 600, maxWidth: 400 }}
        placeholder="问卷标题"
      />
      <Select
        value={state.visibility}
        onChange={v => dispatch({ type: 'SET_VISIBILITY', payload: { visibility: v } })}
        size="small"
        style={{ width: 100 }}
        options={[
          { value: 'PUBLIC', label: '公开' },
          { value: 'TENANT', label: '租户' },
          { value: 'PRIVATE', label: '私有' },
        ]}
      />
      <DatePicker
        showTime
        value={deadline ? dayjs(deadline) : null}
        onChange={(v) => setDeadline(v ? v.toISOString() : null)}
        placeholder="截止时间（选填）"
        size="small"
        style={{ width: 180 }}
      />
      <div style={{ flex: 1 }} />
      <Space>
        <input ref={fileInputRef} type="file" accept=".json" style={{ display: 'none' }} onChange={handleImport} />
        <Button icon={<CopyOutlined />} onClick={openExamImport}>从已有问卷导入</Button>
        <Button icon={<DatabaseOutlined />} onClick={openImport}>从题库导入</Button>
        <Button icon={<UploadOutlined />} onClick={() => fileInputRef.current?.click()}>导入</Button>
        <Button icon={<DownloadOutlined />} onClick={handleExport}>导出</Button>
        <Button type="primary" icon={<EyeOutlined />} onClick={handlePreview}>预览</Button>
        <Button type="primary" icon={<SaveOutlined />} onClick={handleSave}>保存</Button>
      </Space>
    </AntHeader>

    <Modal title="从题库导入" open={importOpen} onCancel={() => setImportOpen(false)}
      onOk={confirmImport} okText="导入选中" okButtonProps={{ disabled: selectedIds.length === 0 }}
    >
      <Table
        rowKey="id"
        size="small"
        dataSource={bankQuestions}
        rowSelection={{ type: 'checkbox', selectedRowKeys: selectedIds, onChange: (keys) => setSelectedIds(keys as number[]) }}
        columns={[
          { title: '题型', dataIndex: 'type', width: 70, render: (t: string) => <Tag>{TYPE_LABELS[t] || t}</Tag> },
          { title: '标题', dataIndex: 'title', ellipsis: true },
          { title: '分值', dataIndex: 'score', width: 50 },
          { title: '分类', dataIndex: 'category', width: 80, render: (v: string) => v || '-' },
        ]}
        pagination={false}
        scroll={{ y: 400 }}
      />
    </Modal>

    <Modal title="从已有问卷导入" open={examImportOpen} onCancel={() => setExamImportOpen(false)}
      onOk={confirmExamImport} okText="导入选中" okButtonProps={{ disabled: !selectedExamId }}
    >
      <Table
        rowKey="id"
        size="small"
        dataSource={examsList}
        rowSelection={{ type: 'radio', selectedRowKeys: selectedExamId ? [selectedExamId] : [], onChange: (keys) => setSelectedExamId(keys[0] as number) }}
        columns={[
          { title: '标题', dataIndex: 'title', ellipsis: true },
          { title: '类型', dataIndex: 'type', width: 80, render: (t: string) => <Tag>{EXAM_TYPE_LABELS[t] || t}</Tag> },
          { title: '题型数', dataIndex: 'questions', width: 70, render: (qs: any[]) => qs?.length || 0 },
        ]}
        pagination={false}
        scroll={{ y: 400 }}
      />
    </Modal>
  </>);
}
