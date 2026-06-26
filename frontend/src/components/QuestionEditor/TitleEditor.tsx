import { Input, Upload, Image, Button, message } from 'antd';
import { PictureOutlined, DeleteOutlined, LoadingOutlined } from '@ant-design/icons';
import { useState } from 'react';
import { Question } from '../../types/question';
import { uploadImage } from '../../utils/image';

const { TextArea } = Input;

interface Props {
  question: Question;
  onChange: (changes: Partial<Question>) => void;
}

export default function TitleEditor({ question, onChange }: Props) {
  const [uploading, setUploading] = useState(false);

  const handleUpload = async (file: File) => {
    setUploading(true);
    try {
      const url = await uploadImage(file);
      onChange({ titleImage: url });
    } catch (e: any) {
      message.error(e.message);
    } finally {
      setUploading(false);
    }
    return false;
  };

  return (
    <div>
      <div style={{ marginBottom: 8, fontWeight: 500 }}>题干</div>
      <TextArea
        rows={3}
        value={question.title}
        onChange={e => onChange({ title: e.target.value })}
        placeholder="请输入题干"
      />
      <div style={{ marginTop: 8, display: 'flex', alignItems: 'center', gap: 8 }}>
        <Upload
          accept="image/*"
          showUploadList={false}
          beforeUpload={handleUpload}
          disabled={uploading}
        >
          <Button icon={uploading ? <LoadingOutlined /> : <PictureOutlined />} size="small">
            {uploading ? '上传中...' : '添加图片'}
          </Button>
        </Upload>
        {question.titleImage && (
          <div style={{ position: 'relative', display: 'inline-block' }}>
            <Image
              src={question.titleImage}
              width={60}
              height={60}
              style={{ objectFit: 'cover', borderRadius: 4 }}
              preview={{ mask: '查看' }}
            />
            <Button
              type="text"
              size="small"
              danger
              icon={<DeleteOutlined />}
              style={{ position: 'absolute', top: -8, right: -8 }}
              onClick={() => onChange({ titleImage: undefined })}
            />
          </div>
        )}
      </div>
    </div>
  );
}
