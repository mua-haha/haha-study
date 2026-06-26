import api from './client';

export interface DictItem {
  id: number;
  category: string;
  code: string;
  label: string;
  sortOrder: number;
  enabled: boolean;
  remark?: string;
}

export async function listDictionaries(category?: string): Promise<Record<string, DictItem[]>> {
  const params: any = {};
  if (category) params.category = category;
  const res = await api.get('/sys/dictionaries', { params });
  return res.data;
}

export async function listDictCategories(): Promise<string[]> {
  const res = await api.get('/sys/dictionaries/categories');
  return res.data;
}
