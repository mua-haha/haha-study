import { Radio } from 'antd';

interface Props {
  value: boolean;
  onChange: (value: boolean) => void;
}

export default function JudgeEditor({ value, onChange }: Props) {
  return (
    <div>
      <div style={{ marginBottom: 8, fontWeight: 500 }}>正确答案</div>
      <Radio.Group value={value} onChange={e => onChange(e.target.value)}>
        <Radio value={true}>对</Radio>
        <Radio value={false}>错</Radio>
      </Radio.Group>
    </div>
  );
}
