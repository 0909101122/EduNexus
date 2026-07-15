/**
 * 导入确认 API
 */
import { requestClient } from '#/api/request';

export interface ImportRecordInfo {
  id: number;
  fileName: string;
  fileType: string;
  originalFileUrl: string;
  status: string;
  totalQuestions: number;
  confirmedQuestions: number;
  deletedQuestions: number;
  grade: string;
  subjectType: string;
  semester?: string;
  edition?: string;
  hasAnswer?: boolean;
  hasAnalysis?: boolean;
  createdTime: string;
}

export interface KnowledgePointTypePair {
  knowledgePointId: string;
  questionTypeId: string;
  knowledgePointName?: string;
  questionTypeName?: string;
}

export interface TempQuestionVO {
  id: string;
  questionContent: string;
  options: string[];
  correctAnswer: string;
  answerAnalysis: string;
  questionImagesPath: string[];
  optionsImagesPath: string[];
  grade: string;
  subjectType: string;
  semester?: string;
  edition?: string;
  unit?: string;
  chapter?: string;
  knowledgePoint: string;
  difficultyLevel: number;
  status: string;
  sortOrder: number;
  knowledgePointTypes: KnowledgePointTypePair[];
}

export interface ImportConfirmData {
  importRecord: ImportRecordInfo;
  questions: TempQuestionVO[];
}

export interface ImportConfirmResult {
  savedCount: number;
  deletedCount: number;
  updatedRecordId: number;
}

/**
 * 获取导入确认数据
 */
export async function getImportConfirmData(
  recordId: number,
): Promise<ImportConfirmData> {
  const response = await requestClient.get<ImportConfirmData>(
    `/api/question-import/${recordId}/confirm`,
  );
  return response;
}

/**
 * 更新单个临时题目
 */
export async function updateTempQuestion(
  recordId: number,
  questionId: string,
  data: TempQuestionVO,
): Promise<void> {
  await requestClient.put(
    `/api/question-import/${recordId}/questions/${questionId}`,
    data,
  );
}

/**
 * 批量确认并保存
 */
export async function confirmAndSave(
  recordId: number,
): Promise<ImportConfirmResult> {
  const response = await requestClient.post<ImportConfirmResult>(
    `/api/question-import/${recordId}/confirm`,
  );
  return response;
}

/**
 * 批量更新题型/知识点元数据
 */
export async function batchUpdateMeta(
  recordId: number,
  data: {
    knowledgePointIds?: string[];
    knowledgePointNames?: string[];
    questionTypeId?: string;
    questionTypeName?: string;
    tempQuestionIds?: string[];
  },
): Promise<void> {
  await requestClient.post(
    `/api/question-import/${recordId}/batch-update-meta`,
    {
      ...data,
      recordId,
    },
  );
}
