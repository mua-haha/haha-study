import {
  SortableContext,
  verticalListSortingStrategy,
} from '@dnd-kit/sortable';
import { useDroppable } from '@dnd-kit/core';
import { useExamContext } from '../../store/ExamContext';
import QuestionCard from './QuestionCard';
import EmptyState from './EmptyState';

export default function ExamCanvas() {
  const { state, dispatch } = useExamContext();
  const { setNodeRef } = useDroppable({ id: 'canvas' });

  return (
    <div ref={setNodeRef} style={{ minHeight: '100%' }}>
      {state.questions.length === 0 ? (
        <EmptyState />
      ) : (
        <SortableContext
          items={state.questions.map(q => q.id)}
          strategy={verticalListSortingStrategy}
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {state.questions.map((q, index) => (
              <QuestionCard
                key={q.id}
                question={q}
                index={index + 1}
                isSelected={q.id === state.selectedQuestionId}
                onClick={() => dispatch({ type: 'SELECT_QUESTION', payload: { id: q.id } })}
                onDelete={() => dispatch({ type: 'REMOVE_QUESTION', payload: { id: q.id } })}
                onCopy={() => dispatch({ type: 'DUPLICATE_QUESTION', payload: { id: q.id } })}
              />
            ))}
          </div>
        </SortableContext>
      )}
    </div>
  );
}
