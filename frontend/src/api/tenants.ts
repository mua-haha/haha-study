import api from './client';

export interface TenantItem {
  id: number;
  name: string;
  code: string;
  enabled: boolean;
  createdAt: string;
  userCount?: number;
}

export async function listTenants(): Promise<TenantItem[]> {
  const res = await api.get('/tenants');
  return Array.isArray(res.data) ? res.data : res.data.content || [];
}

export async function createTenant(data: { name: string; code: string }) {
  const res = await api.post('/tenants', data);
  return res.data;
}

export async function updateTenant(id: number, data: { name: string }) {
  const res = await api.put(`/tenants/${id}`, data);
  return res.data;
}

export async function deleteTenant(id: number) {
  const res = await api.delete(`/tenants/${id}`);
  return res.data;
}

export async function toggleTenantEnabled(id: number, enabled: boolean) {
  const res = await api.put(`/tenants/${id}/enabled`, { enabled });
  return res.data;
}
