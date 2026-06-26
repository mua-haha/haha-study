import { uploadFile } from '../api/files';

export const MAX_IMAGE_SIZE = 2 * 1024 * 1024;

export function validateImage(file: File): string | null {
  if (file.size > MAX_IMAGE_SIZE) return '图片大小不能超过 2MB';
  if (!file.type.startsWith('image/')) return '请上传图片文件';
  return null;
}

export async function uploadImage(file: File): Promise<string> {
  const err = validateImage(file);
  if (err) throw new Error(err);
  return uploadFile(file);
}
