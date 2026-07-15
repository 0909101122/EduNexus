import { requestClient } from '#/api/request';

export interface StatisticsDetail {
  grade: string;
  knowledge_point: string;
  subject_type: string;
  total_count: number;
  template_count: number;
}

/**
 * 统计分析 API
 */
export const statisticsApi = {
  /**
   * 获取详细统计信息（按年级和知识点）
   */
  getDetailedStatistics(params?: { grade?: string; subjectType?: string }) {
    return requestClient.get<StatisticsDetail[]>(
      '/api/question-bank/statistics/detailed',
      {
        params,
      },
    );
  },

  /**
   * 获取题库基础统计信息
   */
  getBasicStatistics() {
    return requestClient.get('/api/question-bank/statistics');
  },
};
