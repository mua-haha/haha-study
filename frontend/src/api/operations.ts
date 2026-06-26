import api from './client';

export interface OperationLogItem {
  id: number;
  userId: number;
  username: string;
  action: string;
  targetType: string;
  targetId: number | null;
  detail: string;
  ip: string;
  createdAt: string;
}

export interface OperationPage {
  content: OperationLogItem[];
  totalElements: number;
  totalPages: number;
  page: number;
}

export async function listOperations(params: { 
  page?: number; size?: number; 
  action?: string; username?: string;
  startDate?: string; endDate?: string;
}) {
  const res = await api.get<OperationPage>('/sys/operations', { params });
  return res.data;
}
