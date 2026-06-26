import { useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Spin, App } from 'antd';
import { ExamProvider, useExamContext } from '../store/ExamContext';
import { getExam } from '../api/exams';
import Header from '../components/Header';
import EditorWithDrag from '../components/EditorWithDrag';
import { v4 as uuidv4 } from 'uuid';
import type { Question } from '../types/question';

function EditorContent() {
  const { examId } = useParams<{ examId: string }>();
  const { state, dispatch } = useExamContext();
  const navigate = useNavigate();
  const { message } = App.useApp();

  useEffect(() => {
    if (!examId || examId === 'new') return;
    const numId = Number(examId);
    if (isNaN(numId)) return;

    getExam(numId)
      .then((exam) => {
        const questions: Question[] = (exam.questions || []).map((q: any) => ({
          id: uuidv4(),
          type: q.type,
          title: q.title,
          titleImage: q.titleImage,
          required: q.required ?? true,
          score: q.score ?? 0,
          options: q.options?.map((o: any) => ({
            id: uuidv4(),
            label: o.label,
            text: o.text,
            image: o.image,
          })),
          ...(q.type === 'multi' ? { maxSelect: q.maxSelect } : {}),
          ...(q.type === 'fill' ? { answer: q.answer } : {}),
          ...(q.type === 'essay' ? { maxLength: q.maxLength } : {}),
          ...(q.type === 'judge' ? { correctAnswer: q.correctAnswer } : {}),
          ...(q.type === 'rank' ? {
            options: q.options?.map((o: any) => ({ id: uuidv4(), text: o.text }))
          } : {}),
        })) as Question[];
        dispatch({
          type: 'LOAD_EXAM',
          payload: { id: numId, title: exam.title, visibility: exam.visibility, questions },
        });
      })
      .catch(() => {
        message.error('加载问卷失败');
        navigate('/dashboard');
      });
  }, [examId, dispatch, navigate, message]);

  return (
    <>
      <Header />
      <EditorWithDrag />
    </>
  );
}

export default function ExamEditorPage() {
  return (
    <ExamProvider>
      <EditorContent />
    </ExamProvider>
  );
}
