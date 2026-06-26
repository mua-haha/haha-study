import { Input } from 'antd';

interface Props {
  value?: string;
  onChange: (value?: string) => void;
}

export default function FillEditor({ value, onChange }: Props) {
  return (
    <div>
      <div style={{ marginBottom: 8, fontWeight: 500 }}>预设答案（可选）</div>
      <Input
        value={value || ''}
        onChange={e => onChange(e.target.value || undefined)}
        placeholder="留空表示无预设答案"
      />
    </div>
  );
}
