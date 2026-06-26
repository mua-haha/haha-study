import { InputNumber, Switch, Space } from 'antd';
import { useState, useEffect } from 'react';

interface Props {
  value?: number;
  onChange: (value?: number) => void;
}

export default function EssayEditor({ value, onChange }: Props) {
  const [enabled, setEnabled] = useState(value !== undefined && value > 0);

  useEffect(() => {
    setEnabled(value !== undefined && value > 0);
  }, [value]);

  return (
    <div>
      <div style={{ marginBottom: 8, fontWeight: 500 }}>字数限制</div>
      <Space>
        <Switch
          checked={enabled}
          onChange={v => {
            setEnabled(v);
            if (!v) onChange(undefined);
          }}
        />
        {enabled && (
          <InputNumber
            size="small"
            min={1}
            max={10000}
            value={value}
            onChange={v => onChange(v || undefined)}
            style={{ width: 100 }}
            placeholder="字数"
          />
        )}
        {enabled && <span style={{ fontSize: 12, color: '#999' }}>字</span>}
      </Space>
    </div>
  );
}
