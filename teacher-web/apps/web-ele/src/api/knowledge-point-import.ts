import { requestClient } from '#/api/request';

export interface KnowledgePointImportRecord {
  id: number;
  fileName: string;
  fileType: string;
  originalFileUrl: string;
  grade: string;
  subjectType: string;
  edition: string;
  semester: string;
  importMode: string; // TEXTBOOK/SUMMARY
  status: string; // PENDING/PROCESSING/PARSED/CONFIRMED/FAILED
  progress: number;
  totalKnowledgePoints: number;
  confirmedPoints: number;
  deletedPoints: number;
  createdTime: string;
  errorMessage?: string;
}

export interface TempKnowledgePoint {
  id: string;
  name: string;
  description: string;
  keywords: string;
  prerequisites: string;
  subject: string;
  grade: string;
  semester: string;
  editionId: string;
  importance: number;
  inherentDifficulty: number;
  status: string; // PENDING/CONFIRMED/DELETED
  sortOrder: number;
}

export interface ImportConfirmData {
  importRecord: {
    confirmedPoints: number;
    createdTime: string;
    deletedPoints: number;
    edition: string;
    fileName: string;
    fileType: string;
    grade: string;
    id: number;
    importMode: string;
    originalFileUrl: string;
    semester: string;
    status: string;
    subjectType: string;
    totalKnowledgePoints: number;
  };
  tempKnowledgePoints: TempKnowledgePoint[];
  totalCount: number;
  confirmedCount: number;
  pendingCount: number;
  deletedCount: number;
}

export interface ImportConfirmResult {
  success: boolean;
  message: string;
  savedCount: number;
  deletedCount: number;
}

/**
 * 上传文件并创建导入记录
 */
export async function uploadFile(
  file: File,
  subject: string,
  grade: string,
  semester: string,
  edition: string,
  importMode: string,
  aiProviderId: string,
  aiModelId: string,
) {
  const formData = new FormData();
  formData.append('file', file);
  formData.append('subject', subject);
  formData.append('grade', grade);
  formData.append('semester', semester);
  formData.append('edition', edition);
  formData.append('importMode', importMode);
  formData.append('aiProviderId', aiProviderId);
  formData.append('aiModelId', aiModelId);

  return requestClient.post<number>(
    '/api/knowledge-point-import/upload',
    formData,
    {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    },
  );
}

/**
 * 获取导入记录列表
 */
export async function getImportRecords(subjectType?: string) {
  return requestClient.get<KnowledgePointImportRecord[]>(
    '/api/knowledge-point-import/records',
    {
      params: { subjectType },
    },
  );
}

/**
 * 获取导入确认数据
 */
export async function getImportConfirmData(recordId: number) {
  return requestClient.get<ImportConfirmData>(
    `/api/knowledge-point-import/confirm/${recordId}`,
  );
}

/**
 * 更新临时知识点
 */
export async function updateTempKnowledgePoint(temp: TempKnowledgePoint) {
  return requestClient.put('/api/knowledge-point-import/confirm/temp', temp);
}

/**
 * 确认并保存
 */
export async function confirmAndSave(recordId: number) {
  return requestClient.post<ImportConfirmResult>(
    `/api/knowledge-point-import/confirm/${recordId}`,
  );
}

/**
 * 删除导入记录
 */
export async function deleteImportRecord(recordId: number) {
  return requestClient.delete(`/api/knowledge-point-import/record/${recordId}`);
}
