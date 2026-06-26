import { useDraggable } from '@dnd-kit/core';

interface Props {
  id: string;
  label: string;
  dragData?: Record<string, unknown>;
}

export default function PaletteItem({ id, label, dragData }: Props) {
  const { attributes, listeners, setNodeRef, isDragging } = useDraggable({
    id,
    data: dragData,
  });

  return (
    <div
      ref={setNodeRef}
      {...listeners}
      {...attributes}
      style={{
        padding: '3px 6px',
        borderRadius: 4,
        cursor: 'grab',
        background: isDragging ? '#e6f4ff' : '#fafafa',
        border: '1px solid',
        borderColor: isDragging ? '#1677ff' : '#f0f0f0',
        color: isDragging ? '#1677ff' : '#333',
        fontSize: 12,
        lineHeight: '22px',
        textAlign: 'center',
        userSelect: 'none',
        opacity: isDragging ? 0.5 : 1,
        whiteSpace: 'nowrap',
        overflow: 'hidden',
        textOverflow: 'ellipsis',
        transition: 'all 0.1s',
      }}
      onMouseEnter={e => { if (!isDragging) { e.currentTarget.style.borderColor = '#1677ff'; e.currentTarget.style.color = '#1677ff'; } }}
      onMouseLeave={e => { if (!isDragging) { e.currentTarget.style.borderColor = '#f0f0f0'; e.currentTarget.style.color = '#333'; } }}
    >
      {label}
    </div>
  );
}
