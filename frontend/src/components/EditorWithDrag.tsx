import { useState, useCallback } from 'react';
import {
  DndContext, DragOverlay, DragStartEvent, DragEndEvent,
  PointerSensor, useSensor, useSensors,
} from '@dnd-kit/core';
import { Card, Tag, Typography, Button, Drawer } from 'antd';
import { EyeOutlined } from '@ant-design/icons';
import { useExamContext } from '../store/ExamContext';
import { QuestionType, Question } from '../types/question';
import { PRESETS } from '../store/questionFactory';
import { QUESTION_TYPE_LABELS } from './QuestionPalette/QuestionPalette';
import QuestionPalette from './QuestionPalette/QuestionPalette';
import ExamCanvas from './ExamCanvas/ExamCanvas';
import QuestionEditor from './QuestionEditor/QuestionEditor';
import LivePreview from './LivePreview';

const { Text } = Typography;

export default function EditorWithDrag() {
  const { state, dispatch } = useExamContext();
  const [activeId, setActiveId] = useState<string | null>(null);
  const [previewOpen, setPreviewOpen] = useState(false);

  const sensors = useSensors(
    useSensor(PointerSensor)
  );

  const handleDragStart = useCallback((event: DragStartEvent) => {
    setActiveId(event.active.id as string);
  }, []);

  const handleDragEnd = useCallback((event: DragEndEvent) => {
    setActiveId(null);
    const { active, over } = event;
    if (!over) return;

    if (String(active.id).startsWith('palette-')) {
      const qType = active.data.current?.type as QuestionType;
      dispatch({ type: 'ADD_QUESTION', payload: { questionType: qType } });
      return;
    }

    if (String(active.id).startsWith('preset-')) {
      const data = active.data.current as { type: QuestionType; defaults: Partial<Question> } | undefined;
      if (data) {
        dispatch({ type: 'ADD_QUESTION', payload: { questionType: data.type, defaults: data.defaults } });
      }
      return;
    }

    if (active.id !== over.id) {
      const fromIndex = state.questions.findIndex(q => q.id === active.id);
      const toIndex = state.questions.findIndex(q => q.id === over.id);
      if (fromIndex !== -1 && toIndex !== -1) {
        dispatch({ type: 'REORDER_QUESTIONS', payload: { fromIndex, toIndex } });
      }
    }
  }, [state.questions, dispatch]);

  const handleDragCancel = useCallback(() => {
    setActiveId(null);
  }, []);

  return (
    <DndContext
      sensors={sensors}
      onDragStart={handleDragStart}
      onDragEnd={handleDragEnd}
      onDragCancel={handleDragCancel}
    >
      <div style={{ position: 'fixed', bottom: 24, right: 24, zIndex: 1000 }}>
        <Button type="primary" shape="circle" size="large" icon={<EyeOutlined />}
          onClick={() => setPreviewOpen(true)} style={{ width: 56, height: 56, boxShadow: '0 4px 12px rgba(0,0,0,0.3)' }} />
      </div>
      <Drawer title="实时预览" placement="right" width={440} open={previewOpen}
        onClose={() => setPreviewOpen(false)}>
        <LivePreview title={state.examTitle} questions={state.questions} />
      </Drawer>
      <div className="editor-layout">
        <QuestionPalette />
        <div className="editor-canvas">
          <ExamCanvas />
        </div>
        <div className="editor-sidebar-right">
          <QuestionEditor />
        </div>
      </div>
      <DragOverlay dropAnimation={null}>
        {activeId && String(activeId).startsWith('palette-') ? (
          <Tag color="blue" style={{ padding: '8px 16px', fontSize: 14, cursor: 'grabbing' }}>
            {QUESTION_TYPE_LABELS[activeId.replace('palette-', '') as QuestionType] || '题目'}
          </Tag>
        ) : activeId && String(activeId).startsWith('preset-') ? (
          <Tag style={{ padding: '8px 16px', fontSize: 14, cursor: 'grabbing' }}>
            {PRESETS.find(p => `preset-${p.id}` === activeId)?.label || '个人信息'}
          </Tag>
        ) : activeId ? (
          <Card size="small" style={{ boxShadow: '0 4px 12px rgba(0,0,0,0.15)', width: 400 }}>
            <Text>拖拽中...</Text>
          </Card>
        ) : null}
      </DragOverlay>
    </DndContext>
  );
}
