import { Question, QuestionType } from '../types/question';

export interface EditorState {
  examId: number | null;
  examTitle: string;
  visibility: 'PUBLIC' | 'TENANT' | 'PRIVATE';
  questions: Question[];
  selectedQuestionId: string | null;
}

export type EditorAction =
  | { type: 'ADD_QUESTION'; payload: { questionType: QuestionType; defaults?: Partial<Question> } }
  | { type: 'REMOVE_QUESTION'; payload: { id: string } }
  | { type: 'UPDATE_QUESTION'; payload: { id: string; changes: Partial<Question> } }
  | { type: 'REORDER_QUESTIONS'; payload: { fromIndex: number; toIndex: number } }
  | { type: 'SELECT_QUESTION'; payload: { id: string | null } }
  | { type: 'SET_EXAM_TITLE'; payload: { title: string } }
  | { type: 'SET_VISIBILITY'; payload: { visibility: 'PUBLIC' | 'TENANT' | 'PRIVATE' } }
  | { type: 'LOAD_EXAM'; payload: { id: number | null; title: string; visibility?: string; questions: Question[] } }
  | { type: 'SET_EXAM_ID'; payload: { id: number } }
  | { type: 'ADD_QUESTIONS'; payload: { questions: Question[] } }
  | { type: 'DUPLICATE_QUESTION'; payload: { id: string } }
  | { type: 'RESET' };
