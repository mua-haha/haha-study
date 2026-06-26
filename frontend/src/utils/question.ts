import { Question, Option } from '../types/question';

const LABELS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';

export function relabelOptions(options: Option[]): Option[] {
  return options.map((opt, i) => ({ ...opt, label: LABELS[i] || String(i + 1) }));
}

export function relabelQuestionOptions(question: Question): Question {
  if (question.type === 'single' || question.type === 'multi') {
    return { ...question, options: relabelOptions(question.options) };
  }
  return question;
}
