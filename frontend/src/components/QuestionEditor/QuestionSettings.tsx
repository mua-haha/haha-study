import { InputNumber, Switch, Space } from 'antd';
import { Question } from '../../types/question';

interface Props {
  score: number;
  required: boolean;
  onChange: (changes: Partial<Question>) => void;
}

export default function QuestionSettings({ score, required, onChange }: Props) {
  return (
    <div>
      <div style={{ marginBottom: 8, fontWeight: 500 }}>设置</div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <Space>
          <span style={{ width: 60 }}>分值</span>
          <InputNumber
            size="small"
            min={0}
            value={score}
            onChange={v => onChange({ score: v || 0 })}
          />
        </Space>
        <Space>
          <span style={{ width: 60 }}>必答</span>
          <Switch
            checked={required}
            onChange={v => onChange({ required: v })}
          />
        </Space>
      </div>
    </div>
  );
}
