import { useSortable } from '@dnd-kit/sortable';
import { CSS } from '@dnd-kit/utilities';
import { Card, Button, Tag, Typography, Space, Popconfirm, Tooltip } from 'antd';
import { DeleteOutlined, HolderOutlined, WarningOutlined, CopyOutlined } from '@ant-design/icons';
import { Question } from '../../types/question';

const { Text } = Typography;

const TYPE_LABELS: Record<string, string> = {
  single: '单选', multi: '多选', fill: '填空', essay: '简答', judge: '判断', rank: '排序',
};

function getQuestionPreview(q: Question): string {
  switch (q.type) {
    case 'single':
    case 'multi':
      return q.options.map(o => o.text || '(空)').join(' / ');
    case 'fill':
      return q.answer ? `答案: ${q.answer}` : '（文本输入）';
    case 'essay':
      return q.maxLength ? `字数限制: ${q.maxLength}` : '（长文本输入）';
    case 'judge':
      return `正确答案: ${q.correctAnswer ? '对' : '错'}`;
    case 'rank':
      return q.options.map(o => o.text || '(空)').join(' > ');
    default:
      return '';
  }
}

interface Props {
  question: Question;
  index: number;
  isSelected: boolean;
  onClick: () => void;
  onDelete: () => void;
  onCopy: () => void;
}

export default function QuestionCard({ question, index, isSelected, onClick, onDelete, onCopy }: Props) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({
    id: question.id,
  });

  const style: React.CSSProperties = {
    transform: CSS.Transform.toString(transform),
    transition,
    opacity: isDragging ? 0.4 : 1,
    cursor: 'pointer',
  };

  const hasError = !question.title;

  return (
    <div ref={setNodeRef} style={style} {...attributes}>
      <Card
        size="small"
        onClick={onClick}
        style={{
          borderColor: isSelected ? '#1677ff' : undefined,
          boxShadow: isSelected ? '0 0 0 2px rgba(22,119,255,0.1)' : undefined,
        }}
        extra={
          <Space size={0} onClick={e => e.stopPropagation()}>
            <Tooltip title="复制题目">
              <Button type="text" size="small" icon={<CopyOutlined />} onClick={onCopy} />
            </Tooltip>
            <Popconfirm
              title="确定删除这道题？"
              onConfirm={() => onDelete()}
              okText="删除"
              cancelText="取消"
            >
              <Button type="text" size="small" danger icon={<DeleteOutlined />} />
            </Popconfirm>
          </Space>
        }
      >
        <div style={{ display: 'flex', alignItems: 'flex-start', gap: 8 }}>
          <div {...listeners} style={{ cursor: 'grab', padding: '4px 0', color: '#999' }}>
            <HolderOutlined />
          </div>
          <div style={{ flex: 1, minWidth: 0 }}>
            <Space size={8} style={{ marginBottom: 4 }}>
              <Tag color="blue">{TYPE_LABELS[question.type]}</Tag>
              <Text strong>{index}.</Text>
              {hasError && <WarningOutlined style={{ color: '#faad14' }} />}
            </Space>
            <div>
              <Text ellipsis={{ tooltip: question.title }}>
                {question.title || <Text type="secondary">（未填写题干）</Text>}
              </Text>
            </div>
            <div style={{ marginTop: 4 }}>
              <Text type="secondary" style={{ fontSize: 12 }}>
                {getQuestionPreview(question)}
              </Text>
            </div>
          </div>
        </div>
      </Card>
    </div>
  );
}
