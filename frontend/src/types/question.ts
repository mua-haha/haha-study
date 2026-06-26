export type QuestionType = 'single' | 'multi' | 'fill' | 'essay' | 'judge' | 'rank';

export interface Option {
  id: string;
  label: string;
  text: string;
  image?: string;
  jumpTo?: number;
}

export interface RankOption {
  id: string;
  text: string;
}

export interface VisibleCondition {
  sourceQuestionSortOrder: number;
  expectedValue: string;
}

export interface BaseQuestion {
  id: string;
  type: QuestionType;
  title: string;
  titleImage?: string;
  required: boolean;
  score: number;
  saveToBank?: boolean;
  visibleCondition?: VisibleCondition | null;
}

export interface SingleQuestion extends BaseQuestion {
  type: 'single';
  options: Option[];
}

export interface MultiQuestion extends BaseQuestion {
  type: 'multi';
  options: Option[];
  maxSelect?: number;
}

export interface FillQuestion extends BaseQuestion {
  type: 'fill';
  answer?: string;
}

export interface EssayQuestion extends BaseQuestion {
  type: 'essay';
  maxLength?: number;
}

export interface JudgeQuestion extends BaseQuestion {
  type: 'judge';
  correctAnswer: boolean;
}

export interface RankQuestion extends BaseQuestion {
  type: 'rank';
  options: RankOption[];
}

export type Question = SingleQuestion | MultiQuestion | FillQuestion | EssayQuestion | JudgeQuestion | RankQuestion;

export interface Exam {
  id: string;
  title: string;
  description?: string;
  questions: Question[];
}
