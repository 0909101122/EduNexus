import { requestClient } from '#/api/request';

export interface QuestionImportVO {
  id: number;
  fileName: string;
  filePath: string;
  fileSize: number;
  fileType: string;
  grade?: string;
  subjectType?: string;
  edition?: string;
  semester?: string;
  hasAnswer?: boolean;
  hasAnalysis?: boolean;
  needAiQuestionType?: boolean;
  needAiKnowledgePoint?: boolean;
  forceConvertBlankToChoice?: boolean;
  sourceQuestionType?: string;
  targetQuestionType?: string;
  status: string;
  progress: number;
  aiProviderId?: number;
  aiProviderName?: string;
  aiModelId?: number;
  aiModelName?: string;
  totalQuestions: number;
  successQuestions: number;
  failedQuestions: number;
  errorMessage?: string;
  createdTime: string;
  createdBy?: string;
  remark?: string;
}

export interface ImportListResult {
  list: QuestionImportVO[];
  total: number;
}

export const questionImportApi = {
  async uploadFile(
    file: File,
    grade: string,
    subjectType: string,
    semester?: string,
    edition?: string,
    remark?: string,
    sourceQuestionType?: string,
    targetQuestionType?: string,
    hasAnswer?: boolean,
    hasAnalysis?: boolean,
    needAiQuestionType?: boolean,
    needAiKnowledgePoint?: boolean,
    forceConvertBlankToChoice?: boolean,
  ) {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('grade', grade);
    formData.append('subjectType', subjectType);
    if (semester) formData.append('semester', semester);
    if (edition) formData.append('edition', edition);
    if (remark) formData.append('remark', remark);
    if (sourceQuestionType)
      formData.append('sourceQuestionType', sourceQuestionType);
    if (targetQuestionType)
      formData.append('targetQuestionType', targetQuestionType);
    formData.append('hasAnswer', String(Boolean(hasAnswer)));
    formData.append('hasAnalysis', String(Boolean(hasAnalysis)));
    formData.append('needAiQuestionType', String(Boolean(needAiQuestionType)));
    formData.append(
      'needAiKnowledgePoint',
      String(Boolean(needAiKnowledgePoint)),
    );
    formData.append(
      'forceConvertBlankToChoice',
      String(Boolean(forceConvertBlankToChoice)),
    );

    return requestClient.post<QuestionImportVO>(
      '/api/question-import/upload',
      formData,
      {
        headers: { 'Content-Type': 'multipart/form-data' },
      },
    );
  },
  async startAnalysis(id: number) {
    return requestClient.post<void>(`/api/question-import/analyze/${id}`);
  },
  async getImportList(page: number, pageSize: number, status?: string) {
    return requestClient.get<ImportListResult>('/api/question-import/list', {
      params: { page, pageSize, status },
    });
  },
  async getImportDetail(id: number) {
    return requestClient.get<QuestionImportVO>(`/api/question-import/${id}`);
  },
  async deleteImport(id: number) {
    return requestClient.delete<void>(`/api/question-import/${id}`);
  },
  async batchDelete(recordIds: number[]) {
    return requestClient.post<void>('/api/question-import/batch-delete', {
      recordIds,
    });
  },
};
