import request from '@/utils/request'

/**
 * 推荐题目响应
 */
export interface RecommendedQuestion {
  id: string
  questionContent: string
  questionType: string
  difficultyLevel: number // 1-5
  knowledgePoint: string
  options: string
  correctAnswer: string
  answerAnalysis: string
  grade: string
  subjectType: string
}

/**
 * 学生能力信息
 */
export interface StudentAbility {
  studentId: string
  subjectType: string
  theta: number
  level: string
  weakKnowledgePoints: string[]
}

/**
 * 获取推荐题目
 */
export function getRecommendedQuestions(subjectType: string = '数学', count: number = 10): Promise<RecommendedQuestion[]> {
  return request.get('/student/recommendation/questions', {
    params: { subjectType, count }
  }) as Promise<RecommendedQuestion[]>
}

/**
 * 获取学生能力值
 */
export function getStudentAbility(subjectType: string = '数学'): Promise<StudentAbility> {
  return request.get('/student/recommendation/ability', {
    params: { subjectType }
  }) as Promise<StudentAbility>
}

/**
 * 🆕 获取下一题推荐（自适应连续答题）
 * @param subjectType 学科类型
 * @param excludeIds 已答题目ID数组
 */
export function getNextQuestion(
  subjectType: string = '数学',
  excludeIds: string[] = []
): Promise<RecommendedQuestion> {
  return request.get('/student/recommendation/next-question', {
    params: {
      subjectType,
      excludeIds: excludeIds.join(',')
    }
  }) as Promise<RecommendedQuestion>
}

