import { Card, Typography, Tag, Space, Divider, Radio, Checkbox, Input } from 'antd';
import { Question } from '../types/question';

const { Text } = Typography;

const TYPE_LABELS: Record<string, string> = {
  single: '单选题', multi: '多选题', fill: '填空题', essay: '简答题', judge: '判断题', rank: '排序题',
};

interface Props {
  title: string;
  questions: Question[];
}

export default function LivePreview({ title, questions }: Props) {
  return (
    <div style={{ padding: 16, maxWidth: 400, margin: '0 auto' }}>
      <div style={{ textAlign: 'center', marginBottom: 16 }}>
        <Text strong style={{ fontSize: 16 }}>{title || '未命名问卷'}</Text>
      </div>
      <Divider style={{ margin: '8px 0 16px' }} />
      {questions.length === 0 ? (
        <Text type="secondary" style={{ display: 'block', textAlign: 'center', padding: 40 }}>
          暂无题目
        </Text>
      ) : (
        questions.map((q, i) => (
          <Card key={q.id} size="small" style={{ marginBottom: 12 }} bordered={false}>
            <div style={{ marginBottom: 8 }}>
              <Text strong>{i + 1}. {q.title || <Text type="secondary">（未填写题干）</Text>}</Text>
              {q.required && <Text type="danger"> *</Text>}
              <div><Tag style={{ marginTop: 4, fontSize: 11 }}>{TYPE_LABELS[q.type]}</Tag></div>
            </div>
            {q.type === 'single' && (
              <Radio.Group disabled>
                <Space direction="vertical" size={4}>
                  {q.options.map((o: any) => (
                    <Radio key={o.label} value={o.label}>{o.label}. {o.text}</Radio>
                  ))}
                </Space>
              </Radio.Group>
            )}
            {q.type === 'multi' && (
              <Checkbox.Group disabled>
                <Space direction="vertical" size={4}>
                  {q.options.map((o: any) => (
                    <Checkbox key={o.label} value={o.label}>{o.label}. {o.text}</Checkbox>
                  ))}
                </Space>
              </Checkbox.Group>
            )}
            {q.type === 'judge' && (
              <Radio.Group disabled>
                <Radio value="true">对</Radio>
                <Radio value="false">错</Radio>
              </Radio.Group>
            )}
            {q.type === 'fill' && (
              <Input disabled placeholder="填空答案" style={{ maxWidth: 240 }} />
            )}
            {q.type === 'essay' && (
              <Input.TextArea disabled rows={2} placeholder="简答内容" />
            )}
            {q.type === 'rank' && (
              <Space direction="vertical" size={4}>
                {q.options.map((o: any) => (
                  <div key={o.text} style={{ padding: '4px 8px', border: '1px solid #eee', borderRadius: 4, fontSize: 12 }}>
                    ↕ {o.text}
                  </div>
                ))}
              </Space>
            )}
          </Card>
        ))
      )}
    </div>
  );
}
