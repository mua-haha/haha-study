import api from './client';

export async function getSettings() {
  const res = await api.get<Record<string, string>>('/sys/settings');
  return res.data;
}

export async function saveSettings(settings: Record<string, string>) {
  const res = await api.put('/sys/settings', settings);
  return res.data;
}
