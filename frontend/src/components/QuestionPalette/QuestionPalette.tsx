import { useState, useEffect } from 'react';
import { Typography, Divider } from 'antd';
import {
  DotChartOutlined,
  CheckSquareOutlined,
  BorderInnerOutlined,
  FormOutlined,
  CheckCircleOutlined,
  OrderedListOutlined,
  UserOutlined,
} from '@ant-design/icons';
import { QuestionType } from '../../types/question';
import { PresetDef, PRESETS, buildPresetDefaults } from '../../store/questionFactory';
import { DictItem, listDictionaries } from '../../api/dictionaries';
import PaletteItem from './PaletteItem';

const { Text } = Typography;

export const QUESTION_TYPE_LABELS: Record<QuestionType, string> = {
  single: '单选题',
  multi: '多选题',
  fill: '填空题',
  essay: '简答题',
  judge: '判断题',
  rank: '排序题',
};

interface GroupDef {
  label: string;
  icon: React.ReactNode;
  children: ({ type: 'type'; id: QuestionType } | { type: 'preset'; preset: PresetDef })[];
}

const STATIC_GROUPS: Omit<GroupDef, 'children'>[] = [
  { label: '选择题', icon: <DotChartOutlined /> },
  { label: '填空题', icon: <BorderInnerOutlined /> },
  { label: '判断题', icon: <CheckCircleOutlined /> },
  { label: '排序题', icon: <OrderedListOutlined /> },
  { label: '个人信息', icon: <UserOutlined /> },
];

function PaletteGroup({ group, dictData }: { group: GroupDef; dictData: Record<string, DictItem[]> }) {
  return (
    <div style={{ marginBottom: 6 }}>
      <Text type="secondary" style={{ fontSize: 11, lineHeight: '22px', display: 'block', padding: '0 8px' }}>
        {group.icon} {group.label}
      </Text>
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 2, padding: '0 4px' }}>
        {group.children.map(child => {
          if (child.type === 'type') {
            return (
              <PaletteItem
                key={child.id}
                id={`palette-${child.id}`}
                label={QUESTION_TYPE_LABELS[child.id]}
                dragData={{ type: child.id }}
              />
            );
          }
          const p = child.preset;
          const defaults = buildPresetDefaults(p, dictData);
          return (
            <PaletteItem
              key={`preset-${p.id}`}
              id={`preset-${p.id}`}
              label={p.label}
              dragData={{ type: p.type, preset: p.id, defaults }}
            />
          );
        })}
      </div>
    </div>
  );
}

export default function QuestionPalette() {
  const [dictData, setDictData] = useState<Record<string, DictItem[]>>({});

  useEffect(() => {
    listDictionaries().then(setDictData).catch(() => {});
  }, []);

  const groups: GroupDef[] = [
    { ...STATIC_GROUPS[0], children: [{ type: 'type', id: 'single' }, { type: 'type', id: 'multi' }] },
    { ...STATIC_GROUPS[1], children: [{ type: 'type', id: 'fill' }, { type: 'type', id: 'essay' }] },
    { ...STATIC_GROUPS[2], children: [{ type: 'type', id: 'judge' }] },
    { ...STATIC_GROUPS[3], children: [{ type: 'type', id: 'rank' }] },
    { ...STATIC_GROUPS[4], children: PRESETS.map(p => ({ type: 'preset' as const, preset: p })) },
  ];

  return (
    <div style={{ width: 210, borderRight: '1px solid #f0f0f0', background: '#fff', padding: '8px 0', overflowY: 'auto', overflowX: 'hidden' }}>
      <Text strong style={{ fontSize: 13, padding: '0 8px', display: 'block', marginBottom: 4 }}>题型</Text>
      {groups.map((group, i) => (
        <div key={group.label}>
          {i > 0 && <Divider style={{ margin: '4px 0' }} />}
          <PaletteGroup group={group} dictData={dictData} />
        </div>
      ))}
    </div>
  );
}
