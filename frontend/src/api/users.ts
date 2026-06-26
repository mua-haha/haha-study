import api from './client';

export interface UserItem {
  id: number;
  username: string;
  nickname: string;
  role: string;
  tenantId: number | null;
  tenantName: string | null;
  enabled: boolean;
}

export interface UserPage {
  content: UserItem[];
  totalElements: number;
  totalPages: number;
  page: number;
}

export async function searchUsers(params: { page?: number; size?: number; search?: string; role?: string }) {
  const res = await api.get<UserPage>('/users/search', { params });
  return res.data;
}

export async function resetPassword(id: number) {
  const res = await api.put<{ newPassword: string }>(`/users/${id}/reset-password`);
  return res.data;
}

export async function toggleUserEnabled(id: number, enabled: boolean) {
  const res = await api.put(`/users/${id}/enabled`, { enabled });
  return res.data;
}

export async function updateProfile(data: { nickname?: string; avatar?: string }) {
  const res = await api.put('/auth/profile', data);
  return res.data;
}

export async function getLoginLogs(params?: { page?: number; size?: number }) {
  const res = await api.get('/auth/login-logs', { params });
  return res.data;
}

export async function listTenantUsers(tenantId: number) {
  const res = await api.get<UserItem[]>(`/tenants/${tenantId}/users`);
  return res.data;
}

export async function listAllUsers() {
  const res = await api.get<UserItem[]>('/users');
  return res.data;
}

export async function createUser(data: { username: string; password: string; role?: string; nickname?: string }) {
  const res = await api.post('/users', data);
  return res.data;
}

export async function updateUserRole(id: number, role: string) {
  const res = await api.put(`/users/${id}/role`, { role });
  return res.data;
}

export async function updateUser(id: number, data: { nickname?: string; role?: string; tenantId?: number | null }) {
  const res = await api.put(`/users/${id}`, data);
  return res.data;
}

export async function deleteUser(id: number) {
  const res = await api.delete(`/users/${id}`);
  return res.data;
}
