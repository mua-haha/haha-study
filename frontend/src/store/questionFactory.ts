import { v4 as uuid } from 'uuid';
import { Question, QuestionType, SingleQuestion, MultiQuestion, FillQuestion, EssayQuestion, JudgeQuestion, RankQuestion, Option } from '../types/question';
import { DictItem } from '../api/dictionaries';

export function createQuestion(type: QuestionType): Question {
  const id = uuid();

  const emptyOptions = (labels: string[]): Option[] =>
    labels.map(label => ({ id: uuid(), label, text: '' }));

  switch (type) {
    case 'single':
      return { id, type: 'single', title: '', required: false, score: 0, options: emptyOptions(['A', 'B']), visibleCondition: null } as SingleQuestion;
    case 'multi':
      return { id, type: 'multi', title: '', required: false, score: 0, options: emptyOptions(['A', 'B']), visibleCondition: null } as MultiQuestion;
    case 'fill':
      return { id, type: 'fill', title: '', required: false, score: 0, visibleCondition: null } as FillQuestion;
    case 'essay':
      return { id, type: 'essay', title: '', required: false, score: 0, visibleCondition: null } as EssayQuestion;
    case 'judge':
      return { id, type: 'judge', title: '', required: false, score: 0, correctAnswer: true, visibleCondition: null } as JudgeQuestion;
    case 'rank':
      return { id, type: 'rank', title: '', required: false, score: 0, options: [{ id: uuid(), text: '' }, { id: uuid(), text: '' }], visibleCondition: null } as RankQuestion;
  }
}

const dictOptions = (items: DictItem[]): Option[] =>
  items.map((item, i) => ({ id: uuid(), label: String.fromCharCode(65 + i), text: item.label }));

export type PresetId =
  | 'name' | 'gender' | 'phone' | 'email' | 'birthday' | 'education'
  | 'idNumber' | 'ageRange' | 'nationality' | 'marriage' | 'region'
  | 'city' | 'district' | 'occupation' | 'industry' | 'address'
  | 'cityLevel' | 'university' | 'password' | 'device' | 'company';

export interface PresetDef {
  id: PresetId;
  label: string;
  type: QuestionType;
  dictCategory?: string;
  defaults: Partial<Question>;
}

export const PRESETS: PresetDef[] = [
  { id: 'name',      label: '姓名',     type: 'fill',  defaults: { title: '姓名' } },
  { id: 'gender',    label: '性别',     type: 'single', dictCategory: 'gender', defaults: { title: '性别' } },
  { id: 'phone',     label: '手机号',   type: 'fill',  defaults: { title: '手机号' } },
  { id: 'email',     label: '邮箱',     type: 'fill',  defaults: { title: '邮箱' } },
  { id: 'birthday',  label: '出生日期', type: 'fill',  defaults: { title: '出生日期' } },
  { id: 'education', label: '学历',     type: 'single', dictCategory: 'education', defaults: { title: '学历' } },
  { id: 'idNumber',  label: '身份证号', type: 'fill',  defaults: { title: '身份证号' } },
  { id: 'ageRange',  label: '年龄段',   type: 'single', dictCategory: 'age_range', defaults: { title: '年龄段' } },
  { id: 'nationality', label: '民族',   type: 'single', dictCategory: 'ethnicity', defaults: { title: '民族' } },
  { id: 'marriage',  label: '婚姻状况', type: 'single', dictCategory: 'marriage', defaults: { title: '婚姻状况' } },
  { id: 'region',    label: '国家及地区', type: 'fill', defaults: { title: '国家及地区' } },
  { id: 'city',      label: '省市',     type: 'fill',  defaults: { title: '省市' } },
  { id: 'district',  label: '省市区',   type: 'fill',  defaults: { title: '省市区' } },
  { id: 'occupation', label: '职业',    type: 'single', dictCategory: 'occupation', defaults: { title: '职业' } },
  { id: 'industry',  label: '行业',     type: 'single', dictCategory: 'industry', defaults: { title: '行业' } },
  { id: 'address',   label: '邮寄地址', type: 'fill',  defaults: { title: '邮寄地址' } },
  { id: 'cityLevel', label: '城市级别', type: 'single', dictCategory: 'city_level', defaults: { title: '城市级别' } },
  { id: 'university', label: '高校',    type: 'fill',  defaults: { title: '高校' } },
  { id: 'password',  label: '密码',     type: 'fill',  defaults: { title: '密码' } },
  { id: 'device',    label: '设备信息', type: 'fill',  defaults: { title: '设备信息' } },
  { id: 'company',   label: '企业信息', type: 'fill',  defaults: { title: '企业信息' } },
];

export function buildPresetDefaults(preset: PresetDef, dictData: Record<string, DictItem[]>): Partial<Question> {
  const defaults = { ...preset.defaults };
  if (preset.dictCategory && dictData[preset.dictCategory]) {
    const items = dictData[preset.dictCategory].filter(d => d.enabled);
    (defaults as any).options = dictOptions(items);
  }
  return defaults;
}
