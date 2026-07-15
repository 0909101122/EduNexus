/**
 * 学习模块 API
 */

import { http } from '@/utils/request'
import type {
  LearningPathNode,
  Achievement,
  ReviewTask,
  LearningStats,
  LearningProgress,
  LearningRecommendation,
  MistakeRecord,
  LearningDailyReport,
  StudyPlan,
  KnowledgePointDetail,
  PracticeMockExam,
  MockExamResult
} from '@/types/learning'

/**
 * 学习路径相关 API
 */
export const learningPathApi = {
  /**
   * 获取学习路径（知识树）
   */
  getPathTree(grade: string, subject: string) {
    return http.get<LearningPathNode[]>('/learning/path/tree', {
      params: { grade, subject }
    })
  },

  /**
   * 获取节点详情
   */
  getNodeDetail(nodeId: string) {
    return http.get<LearningPathNode>(`/learning/path/node/${nodeId}`)
  },

  /**
   * 更新节点进度
   */
  updateNodeProgress(nodeId: string, mastery: number) {
    return http.post('/learning/path/node/progress', {
      nodeId,
      mastery
    })
  }
}

/**
 * 成就相关 API
 */
export const achievementApi = {
  /**
   * 获取成就列表
   */
  getAchievements() {
    return http.get<{
      achievements: Achievement[]
      streakDays: number
      totalHours: number
      totalPoints: number
    }>('/learning/achievements')
  },

  /**
   * 获取特定成就
   */
  getAchievementDetail(achievementId: string) {
    return http.get<Achievement>(`/learning/achievements/${achievementId}`)
  },

  /**
   * 解锁成就
   */
  unlockAchievement(achievementId: string) {
    return http.post(`/learning/achievements/${achievementId}/unlock`, {})
  }
}

/**
 * 复习相关 API
 */
export const reviewApi = {
  /**
   * 获取复习计划
   */
  getReviewPlan(days?: number) {
    return http.get<{
      tasks: ReviewTask[]
      summary: {
        todayCount: number
        weekCount: number
        monthCount: number
      }
    }>('/learning/review/plan', {
      params: { days: days || 7 }
    })
  },

  /**
   * 获取今日复习任务
   */
  getTodayReviewTasks() {
    return http.get<ReviewTask[]>('/learning/review/today')
  },

  /**
   * 完成复习任务
   */
  completeReviewTask(taskId: string, correct: boolean) {
    return http.post(`/learning/review/task/${taskId}/complete`, {
      correct
    })
  },

  /**
   * 跳过复习任务
   */
  skipReviewTask(taskId: string) {
    return http.post(`/learning/review/task/${taskId}/skip`, {})
  }
}

/**
 * 统计相关 API
 */
export const statisticsApi = {
  /**
   * 获取学习统计
   */
  getLearningStats() {
    return http.get<LearningStats>('/learning/statistics')
  },

  /**
   * 获取学习进度
   */
  getLearningProgress(subject?: string) {
    return http.get<LearningProgress[]>('/learning/progress', {
      params: { subject }
    })
  },

  /**
   * 获取学习建议
   */
  getRecommendations() {
    return http.get<LearningRecommendation[]>('/learning/recommendations')
  },

  /**
   * 获取日报
   */
  getDailyReport(date?: Date) {
    return http.get<LearningDailyReport>('/learning/report/daily', {
      params: { date }
    })
  }
}

/**
 * 错题相关 API
 */
export const mistakeApi = {
  /**
   * 获取错题本（分页）
   */
  getMistakeRecords(studentId: string, subject?: string, page = 1, pageSize = 20) {
    return http.get<{
      records: MistakeRecord[]
      total: number
      current: number
      size: number
      pages: number
    }>('/api/student/mistakes/list', {
      params: { studentId, subject, page, pageSize }
    })
  },

  /**
   * 获取错题统计
   */
  getMistakeStats(studentId: string) {
    return http.get<{
      totalMistakes: number
      reviewedCount: number
      masteredCount: number
      removedCount: number
      highFrequencyMistakes: MistakeRecord[]
      improvingMistakes: MistakeRecord[]
    }>('/api/student/mistakes/stats', {
      params: { studentId }
    })
  },

  /**
   * 标记错题已复习
   */
  markMistakeAsReviewed(mistakeId: string) {
    return http.post(`/api/student/mistakes/${mistakeId}/reviewed`, {})
  },

  /**
   * 添加错题笔记
   */
  addMistakeNote(mistakeId: string, note: string) {
    return http.post(`/api/student/mistakes/${mistakeId}/note`, { note })
  },

  /**
   * 获取错题复习推荐列表（智能排序）
   */
  getMistakeReviewList(studentId: string, subject?: string, limit = 20) {
    return http.get<MistakeRecord[]>('/api/student/mistakes/review/list', {
      params: { studentId, subject, limit }
    })
  },

  /**
   * 更新错题复习结果
   */
  updateMistakeReview(mistakeId: string, isCorrect: boolean, answerDuration = 0) {
    return http.post('/api/student/mistakes/review/update', null, {
      params: { mistakeId, isCorrect, answerDuration }
    })
  },

  /**
   * 记录一个新的错题
   */
  recordMistake(studentId: string, questionId: string) {
    return http.post('/api/student/mistakes/record', null, {
      params: { studentId, questionId }
    })
  }
  ,
  /**
   * 删除错题记录（物理删除）
   */
  deleteMistake(mistakeId: string) {
    return http.delete(`/api/student/mistakes/${mistakeId}`);
  }
}

/**
 * 学习计划相关 API
 */
export const studyPlanApi = {
  /**
   * 获取学习计划列表
   */
  getStudyPlans(status?: string) {
    return http.get<StudyPlan[]>('/learning/plans', {
      params: { status }
    })
  },

  /**
   * 获取学习计划详情
   */
  getPlanDetail(planId: string) {
    return http.get<StudyPlan>(`/learning/plans/${planId}`)
  },

  /**
   * 创建学习计划
   */
  createStudyPlan(data: Omit<StudyPlan, 'id' | 'progress' | 'status'>) {
    return http.post<StudyPlan>('/learning/plans', data)
  },

  /**
   * 更新学习计划
   */
  updateStudyPlan(planId: string, data: Partial<StudyPlan>) {
    return http.put<StudyPlan>(`/learning/plans/${planId}`, data)
  },

  /**
   * 删除学习计划
   */
  deleteStudyPlan(planId: string) {
    return http.delete(`/learning/plans/${planId}`)
  }
}

/**
 * 知识点相关 API
 */
export const knowledgePointApi = {
  /**
   * 获取知识点详情
   */
  getDetailDetail(pointId: string) {
    return http.get<KnowledgePointDetail>(`/learning/knowledge-points/${pointId}`)
  },

  /**
   * 获取知识点列表
   */
  getKnowledgePoints(subject: string, grade?: string) {
    return http.get<KnowledgePointDetail[]>('/learning/knowledge-points', {
      params: { subject, grade }
    })
  },

  /**
   * 标记知识点为掌握
   */
  markAsMastered(pointId: string) {
    return http.post(`/learning/knowledge-points/${pointId}/mastered`, {})
  }
}

/**
 * 模拟考试相关 API
 */
export const mockExamApi = {
  /**
   * 获取模拟考试列表
   */
  getMockExams(subject?: string) {
    return http.get<PracticeMockExam[]>('/learning/mock-exams', {
      params: { subject }
    })
  },

  /**
   * 获取模拟考试详情
   */
  getExamDetail(examId: string) {
    return http.get<PracticeMockExam>(`/learning/mock-exams/${examId}`)
  },

  /**
   * 开始模拟考试
   */
  startMockExam(examId: string) {
    return http.post<{ sessionId: string; startTime: Date }>(
      `/learning/mock-exams/${examId}/start`,
      {}
    )
  },

  /**
   * 提交模拟考试
   */
  submitMockExam(sessionId: string, answers: Record<string, any>) {
    return http.post<MockExamResult>('/learning/mock-exams/submit', {
      sessionId,
      answers
    })
  },

  /**
   * 获取考试结果
   */
  getExamResult(resultId: string) {
    return http.get<MockExamResult>(`/learning/mock-exams/results/${resultId}`)
  }
}

/**
 * 学习排行相关 API
 */
export const rankingApi = {
  /**
   * 获取班级排行
   */
  getClassRanking(subject?: string, limit = 10) {
    return http.get('/learning/ranking/class', {
      params: { subject, limit }
    })
  },

  /**
   * 获取年级排行
   */
  getGradeRanking(subject?: string, limit = 10) {
    return http.get('/learning/ranking/grade', {
      params: { subject, limit }
    })
  },

  /**
   * 获取用户排名
   */
  getUserRank() {
    return http.get('/learning/ranking/me')
  }
}

/**
 * 综合学习 API
 */
export const learningApi = {
  // 学习路径
  ...learningPathApi,
  // 成就
  ...achievementApi,
  // 复习
  ...reviewApi,
  // 统计
  ...statisticsApi,
  // 错题
  ...mistakeApi,
  // 学习计划
  ...studyPlanApi,
  // 知识点
  ...knowledgePointApi,
  // 模拟考试
  ...mockExamApi,
  // 排行
  ...rankingApi,

  /**
   * 记录学习会话
   */
  recordSession(data: {
    subject: string
    totalQuestions: number
    correctAnswers: number
    duration: number
  }) {
    return http.post('/learning/sessions', data)
  },

  /**
   * 获取今日推荐
   */
  getTodayRecommendation() {
    return http.get('/learning/today-recommendation')
  }
}
