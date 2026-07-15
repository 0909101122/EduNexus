import { requestClient } from '#/api/request';

export interface QuestionGenerateRequest {
  knowledgePointId: string;
  knowledgePointName: string;
  exampleQuestionId: string;
  exampleQuestionContent: string;
  questionFormats: string[];
  grade: string;
  subject: string;
  edition?: string;
  count: number;
}

export interface GeneratedQuestion {
  id: string;
  questionContent: string;
  questionType: string;
  options: string[];
  correctAnswer: string;
  answerAnalysis: string;
  knowledgePointId: string;
  knowledgePointName: string;
  difficultyLevel: number;
  source: string;
}

/**
 * AI 智能出题 API
 */
export const questionGenerateApi = {
  /**
   * 根据知识点生成题目
   */
  generateByKnowledgePoint(data: QuestionGenerateRequest) {
    // 注意：10分钟超时在后端已配置，前端使用默认超时（60秒）
    // 后端的 request-timeout 配置为 10 分钟，足以支持长时间的 AI 处理
    return requestClient.post<GeneratedQuestion[]>(
      '/api/question-generate/by-knowledge-point',
      data,
    );
  },
};
