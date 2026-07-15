import { requestClient } from '#/api/request';

/**
 * Neo4j Question Query Parameters
 */
export interface Neo4jQuestionQueryParams {
  grade?: string;
  subject?: string;
  difficultyLevel?: number;
  questionType?: string;
  knowledgePointId?: string;
  keyword?: string;
  sortBy?: 'correctRate' | 'createdAt' | 'difficultyLevel' | 'useCount';
  sortOrder?: 'asc' | 'desc';
  pageNum?: number;
  pageSize?: number;
}

/**
 * Knowledge Point Info (from Neo4j relationship)
 */
export interface KnowledgePointInfo {
  id: string;
  name: string;
  isPrimary: boolean;
  weight: number;
  description?: string;
}

/**
 * Question VO (merged from Neo4j + PostgreSQL)
 */
export interface Neo4jQuestionVO {
  id: string;
  grade: string;
  subjectType: string;
  knowledgePoint?: string;
  difficultyLevel: number;
  questionType: string;
  questionContent: string;
  options?: string[];
  correctAnswer: string;
  answerAnalysis?: string;
  isAiGenerated: boolean;
  isActive: boolean;
  source?: string;
  useCount: number;
  correctRate: number;
  createdAt: string;
  updatedAt: string;
  knowledgePoints?: KnowledgePointInfo[]; // Neo4j 关系数据
}

/**
 * Paginated Response
 */
export interface PaginatedResponse<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages: number;
}

/**
 * Difficulty Level Map
 */
export interface DifficultyLevelMap {
  [key: number]: string;
}

/**
 * Neo4j Question API
 */
export const neo4jQuestionApi = {
  /**
   * 查询题目列表（双数据库查询）
   */
  getList(params: Neo4jQuestionQueryParams) {
    return requestClient.get<PaginatedResponse<Neo4jQuestionVO>>(
      '/api/neo4j/question/list',
      {
        params,
        timeout: 60_000, // 60秒超时（双数据库查询可能较慢）
      },
    );
  },

  /**
   * 获取题目详情
   */
  getById(id: string) {
    return requestClient.get<Neo4jQuestionVO>(`/api/neo4j/question/${id}`);
  },

  /**
   * 获取年级列表
   */
  getGrades() {
    return requestClient.get<string[]>('/api/neo4j/question/grades');
  },

  /**
   * 获取学科列表
   */
  getSubjects() {
    return requestClient.get<string[]>('/api/neo4j/question/subjects');
  },

  /**
   * 获取题型列表
   */
  getQuestionTypes() {
    return requestClient.get<string[]>('/api/neo4j/question/question-types');
  },

  /**
   * 获取难度等级列表
   */
  getDifficultyLevels() {
    return requestClient.get<DifficultyLevelMap>(
      '/api/neo4j/question/difficulty-levels',
    );
  },

  /**
   * 获取统计信息
   */
  getStatistics() {
    return requestClient.get('/api/neo4j/question/statistics');
  },
};
