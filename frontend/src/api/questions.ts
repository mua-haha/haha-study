import api from './client';

export interface BankQuestion {
  id: number;
  type: string;
  title: string;
  titleImage: string | null;
  required: boolean;
  score: number;
  category: string | null;
  creatorId: number | null;
  creatorName: string | null;
  options: { label: string; text: string; image: string | null }[];
  maxSelect?: number;
  correctAnswer?: boolean;
  maxLength?: number;
  createdAt: string;
}

export async function listBankQuestions(params?: { page?: number; size?: number; search?: string; category?: string }) {
  const res = await api.get<{ content: BankQuestion[]; totalElements: number; totalPages: number; page: number }>('/questions', { params });
  return res.data;
}

export async function listQuestionCategories(): Promise<string[]> {
  const res = await api.get<string[]>('/questions/categories');
  return res.data;
}

export async function importQuestionsCSV(file: File) {
  const formData = new FormData();
  formData.append('file', file);
  const res = await api.post('/questions/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return res.data;
}

export async function getBankQuestion(id: number) {
  const res = await api.get<BankQuestion>(`/questions/${id}`);
  return res.data;
}

export async function createBankQuestion(data: Partial<BankQuestion>) {
  const res = await api.post<BankQuestion>('/questions', data);
  return res.data;
}

export async function updateBankQuestion(id: number, data: Partial<BankQuestion>) {
  const res = await api.put<BankQuestion>(`/questions/${id}`, data);
  return res.data;
}

export async function deleteBankQuestion(id: number) {
  await api.delete(`/questions/${id}`);
}
