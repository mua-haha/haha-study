import { Typography, Empty, Divider, Checkbox, Select, Input, Space, Tag } from 'antd';
const { Title, Text } = Typography;
import { EyeOutlined } from '@ant-design/icons';
import { useExamContext } from '../../store/ExamContext';
import { Question, VisibleCondition } from '../../types/question';
import TitleEditor from './TitleEditor';
import OptionsEditor from './OptionsEditor';
import JudgeEditor from './JudgeEditor';
import FillEditor from './FillEditor';
import EssayEditor from './EssayEditor';
import QuestionSettings from './QuestionSettings';

export default function QuestionEditor() {
  const { state, dispatch } = useExamContext();
  const selected = state.questions.find(q => q.id === state.selectedQuestionId);
  const selectedIndex = state.questions.findIndex(q => q.id === state.selectedQuestionId);

  if (!selected || selectedIndex < 0) {
    return (
      <div style={{ marginTop: 80 }}>
        <Empty description="点击试卷中的题目进行编辑" />
      </div>
    );
  }

  const update = (changes: Partial<Question>) => {
    dispatch({ type: 'UPDATE_QUESTION', payload: { id: selected.id, changes } });
  };

  const previousQuestions = state.questions
    .filter((_, i) => i < selectedIndex)
    .map((q, i) => ({
      sortOrder: i,
      realSortOrder: state.questions.indexOf(q),
      title: q.title || `第${state.questions.indexOf(q) + 1}题`,
      type: q.type,
    }));

  const cond = selected.visibleCondition;

  return (
    <div>
      <Title level={5} style={{ marginBottom: 16 }}>编辑题目</Title>

      <TitleEditor question={selected} onChange={update} />

      <Divider style={{ margin: '12px 0' }} />

      {selected.type === 'single' && (
        <OptionsEditor
          options={selected.options}
          questionSortOrder={selectedIndex}
          onChange={options => update({ options } as any)}
        />
      )}
      {selected.type === 'multi' && (
        <OptionsEditor
          options={selected.options}
          maxSelect={selected.maxSelect}
          questionSortOrder={selectedIndex}
          onChange={(options, maxSelect) => update({ options, maxSelect } as any)}
        />
      )}
      {selected.type === 'judge' && (
        <JudgeEditor
          value={selected.correctAnswer}
          onChange={v => update({ correctAnswer: v } as any)}
        />
      )}
      {selected.type === 'fill' && (
        <FillEditor
          value={selected.answer}
          onChange={v => update({ answer: v } as any)}
        />
      )}
      {selected.type === 'essay' && (
        <EssayEditor
          value={selected.maxLength}
          onChange={v => update({ maxLength: v } as any)}
        />
      )}
      {selected.type === 'rank' && (
        <OptionsEditor
          options={selected.options}
          questionSortOrder={selectedIndex}
          onChange={options => update({ options } as any)}
        />
      )}

      <Divider style={{ margin: '12px 0' }} />

      <QuestionSettings
        score={selected.score}
        required={selected.required}
        onChange={update}
      />

      <Divider style={{ margin: '12px 0' }} />

      <div style={{ marginBottom: 12 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 6 }}>
          <EyeOutlined style={{ color: '#722ed1' }} />
          <Text strong style={{ fontSize: 13 }}>显示条件</Text>
          {cond && (
            <Tag color="purple" style={{ fontSize: 11 }}>已设置</Tag>
          )}
        </div>
        <div style={{ padding: '8px 10px', background: '#fafafa', borderRadius: 6, fontSize: 12 }}>
          {previousQuestions.length === 0 ? (
            <Text type="secondary" style={{ fontSize: 12 }}>无前置题目，始终显示</Text>
          ) : (
            <Space direction="vertical" style={{ width: '100%' }}>
              <Space>
                <Text style={{ fontSize: 12 }}>当</Text>
                <Select
                  size="small"
                  allowClear
                  placeholder="选择前置题目"
                  style={{ width: 180 }}
                  value={cond?.sourceQuestionSortOrder}
                  onChange={v => {
                    if (v === undefined) {
                      update({ visibleCondition: null } as any);
                    } else {
                      const sourceQ = state.questions[v];
                      const expected = cond?.expectedValue || '';
                      update({ visibleCondition: { sourceQuestionSortOrder: v, expectedValue: expected } } as any);
                    }
                  }}
                  options={previousQuestions.map(q => ({
                    label: `${q.sortOrder + 1}. ${q.title.slice(0, 15)}${q.title.length > 15 ? '...' : ''}`,
                    value: q.realSortOrder,
                  }))}
                />
                {cond?.sourceQuestionSortOrder !== undefined && (
                  <>
                    <Text style={{ fontSize: 12 }}>的回答等于</Text>
                    <Input
                      size="small"
                      style={{ width: 100 }}
                      placeholder="如 A"
                      value={cond?.expectedValue || ''}
                      onChange={e => {
                        update({ visibleCondition: { sourceQuestionSortOrder: cond!.sourceQuestionSortOrder, expectedValue: e.target.value } } as any);
                      }}
                    />
                  </>
                )}
              </Space>
              <Text type="secondary" style={{ fontSize: 11 }}>
                条件满足时显示此题，不满足则跳过
              </Text>
            </Space>
          )}
        </div>
      </div>

      <Divider style={{ margin: '12px 0' }} />

      <Checkbox
        checked={selected.saveToBank}
        onChange={e => update({ saveToBank: e.target.checked })}
      >
        同时加入题库
      </Checkbox>
    </div>
  );
}
