import React, { createContext, useContext, useReducer, ReactNode, useEffect } from 'react';
import { EditorState, EditorAction } from './types';
import { examReducer } from './examReducer';
import { saveState, loadState } from './persistence';

interface ExamContextValue {
  state: EditorState;
  dispatch: React.Dispatch<EditorAction>;
}

const ExamContext = createContext<ExamContextValue | null>(null);

const persistedState = loadState();
const initialState: EditorState = persistedState ?? {
  examId: null,
  examTitle: '未命名问卷',
  visibility: 'PUBLIC',
  questions: [],
  selectedQuestionId: null,
};

export function ExamProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(examReducer, initialState);

  useEffect(() => {
    saveState(state);
  }, [state]);

  return (
    <ExamContext.Provider value={{ state, dispatch }}>
      {children}
    </ExamContext.Provider>
  );
}

export function useExamContext(): ExamContextValue {
  const ctx = useContext(ExamContext);
  if (!ctx) throw new Error('useExamContext must be used within ExamProvider');
  return ctx;
}
