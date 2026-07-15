import { requestClient } from '#/api/request';

export interface QuestionImportVO {
  id: number;
  fileName: string;
  filePath: string;
  fileSize: number;
  fileType: string;
  grade?: string;           // ⭐ 年级
  subjectType?: string;     // ⭐ 学科
  edition?: string;         // ⭐ 教材版本
  semester?: string;        // ⭐ 学期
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

/**
 * 题库录入 API
 */
export const questionImportApi = {
  /**
   * 上传文件
   */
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
    formData.append('subjectType', subjectType);     // ⭐ 学科
    if (semester) {
      formData.append('semester', semester);         // ⭐ 学期（选填）
    }
    if (edition) {
      formData.append('edition', edition);
    }
    if (remark) {
      formData.append('remark', remark);
    }
    if (sourceQuestionType) {
      formData.append('sourceQuestionType', sourceQuestionType);
    }
    if (targetQuestionType) {
      formData.append('targetQuestionType', targetQuestionType);
    }
    formData.append('hasAnswer', String(Boolean(hasAnswer)));
    formData.append('hasAnalysis', String(Boolean(hasAnalysis)));
    formData.append('needAiQuestionType', String(Boolean(needAiQuestionType)));
    formData.append('needAiKnowledgePoint', String(Boolean(needAiKnowledgePoint)));
    formData.append('forceConvertBlankToChoice', String(Boolean(forceConvertBlankToChoice)));

    return requestClient.post<QuestionImportVO>('/api/question-import/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    });
  },

  /**
   * 开始分析
   */
  async startAnalysis(id: number) {
    return requestClient.post<void>(`/api/question-import/analyze/${id}`);
  },

  /**
   * 获取导入记录列表
   */
  async getImportList(page: number, pageSize: number, status?: string) {
    return requestClient.get<ImportListResult>('/api/question-import/list', {
      params: { page, pageSize, status },
    });
  },

  /**
   * 获取导入记录详情
   */
  async getImportDetail(id: number) {
    return requestClient.get<QuestionImportVO>(`/api/question-import/${id}`);
  },

  /**
   * 删除导入记录
   */
  async deleteImport(id: number) {
    return requestClient.delete<void>(`/api/question-import/${id}`);
  },

  /**
   * 批量删除导入记录
   */
  async batchDelete(recordIds: number[]) {
    return requestClient.post<void>('/api/question-import/batch-delete', {
      recordIds,
    });
  },
};

