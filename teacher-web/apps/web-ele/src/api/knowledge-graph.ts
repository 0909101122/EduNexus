import { requestClient } from '#/api/request';

export interface TestParseRequest {
  content: string;
  subject: string;
  grade: string;
  semester: string;
  editionId: string;
}

export interface ImportResult {
  success: boolean;
  message: string;
  knowledgePointCount: number;
  dependencyCount: number;
}

export interface RecommendRequest {
  studentId: string;
  masteredKnowledgePointIds: string[];
  minKnowledgePointCount: number;
  limit: number;
}

export interface RecommendedQuestion {
  questionId: string;
  difficulty: number;
  knowledgePoints: string[];
  knowledgePointCount: number;
  totalWeight: number;
  score: number;
}

export interface RecommendResponse {
  questions: RecommendedQuestion[];
  totalCount: number;
  message: string;
}

export const knowledgeGraphApi = {
  /**
   * 测试 AI 解析教材
   */
  testParse(data: TestParseRequest) {
    return requestClient.post<ImportResult>(
      '/api/knowledge-graph/test-parse',
      data,
      {
        timeout: 600_000, // OCR+AI解析需要较长时间，设置为10分钟
      },
    );
  },

  /**
   * ⭐ 新接口：上传文件并 AI 解析（支持多种格式和模式）
   */
  importFile(formData: FormData) {
    return requestClient.post<ImportResult>(
      '/api/knowledge-graph/import-file',
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
        timeout: 600_000, // OCR+AI解析需要较长时间，设置为10分钟
      },
    );
  },

  /**
   * 上传教材文件并 AI 解析（兼容旧接口）
   */
  importTextbook(formData: FormData) {
    return requestClient.post<ImportResult>(
      '/api/knowledge-graph/import-textbook',
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      },
    );
  },

  /**
   * 多知识点综合题推荐
   */
  recommendMultiKnowledge(data: RecommendRequest) {
    return requestClient.post<RecommendResponse>(
      '/api/recommend/multi-knowledge-questions',
      data,
    );
  },
};
