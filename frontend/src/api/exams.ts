import api from './client';

export interface ExamItem {
  id: number;
  title: string;
  description: string;
  type: 'survey' | 'exam' | 'vote' | 'assessment' | 'registration';
  status: 'draft' | 'published' | 'closed';
  visibility: 'PUBLIC' | 'TENANT' | 'PRIVATE';
  deadline: string | null;
  creatorId: number;
  creatorName: string;
  tenantId: number | null;
  tenantName: string | null;
  questions: any[];
  createdAt: string;
  updatedAt: string;
  submissionCount: number;
}

export const TYPE_LABELS: Record<string, string> = {
  survey: '问卷',
  exam: '考试',
  vote: '投票',
  assessment: '测评',
  registration: '报名',
};

export const TYPE_COLORS: Record<string, string> = {
  survey: 'blue',
  exam: 'red',
  vote: 'green',
  assessment: 'purple',
  registration: 'orange',
};

export interface ExamPage {
  content: ExamItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export async function listExams(params?: { page?: number; size?: number; search?: string; type?: string }) {
  const res = await api.get<ExamPage>('/exams', { params });
  return res.data;
}

export async function getExam(id: number) {
  const res = await api.get<ExamItem>(`/exams/${id}`);
  return res.data;
}

export async function createExam(data: { title: string; visibility?: string; type?: string }) {
  const res = await api.post<ExamItem>('/exams', data);
  return res.data;
}

export async function updateExam(id: number, data: { title: string; visibility?: string; questions?: any[] }) {
  const res = await api.put<ExamItem>(`/exams/${id}`, data);
  return res.data;
}

export async function deleteExam(id: number) {
  await api.delete(`/exams/${id}`);
}

export async function updateExamStatus(id: number, status: string) {
  const res = await api.put(`/exams/${id}/status`, { status });
  return res.data;
}

export async function copyExam(id: number) {
  const res = await api.post(`/exams/${id}/copy`);
  return res.data;
}
