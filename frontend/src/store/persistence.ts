import { EditorState } from './types';

const STORAGE_KEY = 'haha-study-state';

export function saveState(state: EditorState): void {
  try {
    const data = JSON.stringify(state);
    localStorage.setItem(STORAGE_KEY, data);
  } catch {
    /* quota exceeded - ignore */
  }
}

export function loadState(): EditorState | null {
  try {
    const data = localStorage.getItem(STORAGE_KEY);
    if (!data) return null;
    return JSON.parse(data);
  } catch {
    return null;
  }
}

export function clearState(): void {
  localStorage.removeItem(STORAGE_KEY);
}
