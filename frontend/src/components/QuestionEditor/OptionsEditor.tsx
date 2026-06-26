import { Input, Button, InputNumber, Space, Upload, Select, message } from 'antd';
import { PlusOutlined, DeleteOutlined, PictureOutlined, LoadingOutlined, BranchesOutlined } from '@ant-design/icons';
import { v4 as uuid } from 'uuid';
import { useState } from 'react';
import { Option, RankOption } from '../../types/question';
import { uploadImage } from '../../utils/image';
import { relabelOptions } from '../../utils/question';
import { useExamContext } from '../../store/ExamContext';

interface Props {
  options: Option[] | RankOption[];
  maxSelect?: number;
  onChange: (options: Option[] | RankOption[], maxSelect?: number) => void;
  questionSortOrder: number;
}

function isOptionArray(opts: Option[] | RankOption[]): opts is Option[] {
  return (opts as Option[])[0]?.label !== undefined;
}

export default function OptionsEditor({ options, maxSelect, onChange, questionSortOrder }: Props) {
  const isFull = isOptionArray(options);
  const [uploadingId, setUploadingId] = useState<string | null>(null);
  const { state } = useExamContext();

  const allQuestions = state.questions.map((q, i) => ({
    sortOrder: i,
    title: q.title || `第${i + 1}题`,
    type: q.type,
  }));

  const addOption = () => {
    const newOpt = isFull
      ? { id: uuid(), label: '', text: '' }
      : { id: uuid(), text: '' };
    const updated = [...options, newOpt as any];
    onChange(isFull ? relabelOptions(updated as Option[]) : updated);
  };

  const removeOption = (id: string) => {
    if (options.length <= 2) return;
    const updated = options.filter(o => o.id !== id);
    onChange(isFull ? relabelOptions(updated as Option[]) : updated);
  };

  const updateOption = (id: string, field: string, value: any) => {
    const updated = options.map(o =>
      o.id === id ? { ...o, [field]: value } : o
    );
    if (isFull && field === 'text') {
      onChange(relabelOptions(updated as Option[]));
    } else {
      onChange(updated);
    }
  };

  const handleImageUpload = async (file: File, id: string) => {
    setUploadingId(id);
    try {
      const url = await uploadImage(file);
      updateOption(id, 'image', url);
    } catch (e: any) {
      message.error(e.message);
    } finally {
      setUploadingId(null);
    }
    return false;
  };

  const jumpOptions = allQuestions
    .filter(q => q.sortOrder > questionSortOrder)
    .map(q => ({
      label: `${q.sortOrder + 1}. ${q.title.slice(0, 20)}${q.title.length > 20 ? '...' : ''}`,
      value: q.sortOrder,
    }));

  return (
    <div>
      <div style={{ marginBottom: 8, fontWeight: 500 }}>
        {isFull ? '选项' : '排序项'}
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
        {options.map((opt) => (
          <div key={opt.id} style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
            {isFull && (
              <span style={{ width: 20, fontWeight: 600, color: '#1677ff' }}>
                {(opt as Option).label}
              </span>
            )}
            <Input
              size="small"
              value={opt.text}
              onChange={e => updateOption(opt.id, 'text', e.target.value)}
              placeholder={isFull ? `选项 ${(opt as Option).label}` : '排序项内容'}
              style={{ flex: 1 }}
            />
            {isFull && (
              <Upload
                accept="image/*"
                showUploadList={false}
                beforeUpload={file => handleImageUpload(file, opt.id)}
                disabled={uploadingId === opt.id}
              >
                <Button type="text" size="small" icon={uploadingId === opt.id ? <LoadingOutlined /> : <PictureOutlined />} />
              </Upload>
            )}
            {isFull && (opt as Option).image && (
              <span style={{ color: '#52c41a', fontSize: 12 }}>已传</span>
            )}
            <Button
              type="text"
              size="small"
              danger
              icon={<DeleteOutlined />}
              disabled={options.length <= 2}
              onClick={() => removeOption(opt.id)}
            />
          </div>
        ))}
        {isFull && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 4, marginTop: 4, padding: '8px', background: '#fafafa', borderRadius: 6 }}>
            <div style={{ fontSize: 12, color: '#8c8c8c', marginBottom: 2 }}>
              <BranchesOutlined /> 跳题设置（可选）
            </div>
            {options.map((opt) => (
              <div key={opt.id} style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <span style={{ width: 20, fontSize: 12, fontWeight: 600, color: '#1677ff' }}>
                  {(opt as Option).label}
                </span>
                <Select
                  size="small"
                  allowClear
                  placeholder="顺序下一题"
                  style={{ flex: 1 }}
                  value={(opt as Option).jumpTo}
                  onChange={v => updateOption(opt.id, 'jumpTo', v)}
                  options={jumpOptions}
                  optionLabelProp="label"
                />
              </div>
            ))}
          </div>
        )}
      </div>
      <Button
        type="dashed"
        size="small"
        icon={<PlusOutlined />}
        onClick={addOption}
        style={{ width: '100%', marginTop: 8 }}
      >
        添加{isFull ? '选项' : '排序项'}
      </Button>

      {maxSelect !== undefined && (
        <div style={{ marginTop: 8 }}>
          <Space>
            <span style={{ fontSize: 13 }}>最多可选：</span>
            <InputNumber
              size="small"
              min={0}
              value={maxSelect}
              onChange={v => onChange(options, v || 0)}
              style={{ width: 80 }}
            />
            <span style={{ fontSize: 12, color: '#999' }}>（0=不限）</span>
          </Space>
        </div>
      )}
    </div>
  );
}
