import api from './client';

export interface SysPermission {
  id: number;
  code: string;
  name: string;
  description: string;
}

export interface RolePermissions {
  [roleName: string]: string[];
}

export async function listPermissions() {
  const res = await api.get<SysPermission[]>('/sys/permissions');
  return res.data;
}

export async function listRolePermissions() {
  const res = await api.get<RolePermissions>('/sys/role-permissions');
  return res.data;
}

export async function updateRolePermissions(roleName: string, permissionCodes: string[]) {
  const res = await api.put('/sys/role-permissions', { roleName, permissionCodes });
  return res.data;
}
