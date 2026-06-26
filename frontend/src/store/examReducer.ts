import { Question } from '../types/question';
import { EditorState, EditorAction } from './types';
import { createQuestion } from './questionFactory';

export function examReducer(state: EditorState, action: EditorAction): EditorState {
  switch (action.type) {
    case 'ADD_QUESTION': {
      const q = { ...createQuestion(action.payload.questionType), ...action.payload.defaults } as Question;
      return {
        ...state,
        questions: [...state.questions, q],
        selectedQuestionId: q.id,
      };
    }
    case 'REMOVE_QUESTION': {
      return {
        ...state,
        questions: state.questions.filter(q => q.id !== action.payload.id),
        selectedQuestionId: state.selectedQuestionId === action.payload.id
          ? null
          : state.selectedQuestionId,
      };
    }
    case 'UPDATE_QUESTION': {
      return {
        ...state,
        questions: state.questions.map(q =>
          q.id === action.payload.id
            ? { ...q, ...action.payload.changes } as Question
            : q
        ),
      };
    }
    case 'REORDER_QUESTIONS': {
      const { fromIndex, toIndex } = action.payload;
      const questions = [...state.questions];
      const [moved] = questions.splice(fromIndex, 1);
      questions.splice(toIndex, 0, moved);
      return { ...state, questions };
    }
    case 'SELECT_QUESTION': {
      return { ...state, selectedQuestionId: action.payload.id };
    }
    case 'SET_EXAM_TITLE': {
      return { ...state, examTitle: action.payload.title };
    }
    case 'SET_VISIBILITY': {
      return { ...state, visibility: action.payload.visibility };
    }
    case 'LOAD_EXAM': {
      return {
        ...state,
        examId: action.payload.id ?? state.examId,
        examTitle: action.payload.title,
        visibility: (action.payload.visibility as any) || state.visibility,
        questions: action.payload.questions,
        selectedQuestionId: null,
      };
    }
    case 'SET_EXAM_ID': {
      return { ...state, examId: action.payload.id };
    }
    case 'ADD_QUESTIONS': {
      return {
        ...state,
        questions: [...state.questions, ...action.payload.questions],
      };
    }
    case 'DUPLICATE_QUESTION': {
      const src = state.questions.find(q => q.id === action.payload.id);
      if (!src) return state;
      const dup = { ...src, id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}` };
      return {
        ...state,
        questions: [...state.questions, dup],
        selectedQuestionId: dup.id,
      };
    }
    case 'RESET': {
      return { examId: null, examTitle: '未命名问卷', visibility: 'PUBLIC', questions: [], selectedQuestionId: null };
    }
    default:
      return state;
  }
}
