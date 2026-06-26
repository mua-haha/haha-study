import { Typography } from 'antd';

const { Text } = Typography;

export default function EmptyState() {
  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        minHeight: 400,
        border: '2px dashed #d9d9d9',
        borderRadius: 12,
        background: '#fff',
      }}
    >
      <Text type="secondary" style={{ fontSize: 16 }}>
        从左侧拖拽题型到此处
      </Text>
    </div>
  );
}
