import request from '@/utils/request'

/**
 * 练习会话 API（新版智能推荐系统）
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */

/**
 * 练习会话
 */
export interface PracticeSession {
  id: string
  sessionId?: string // 兼容字段
  studentId: string
  grade?: string
  subject?: string
  startTime: string
  endTime?: string
  totalQuestions: number
  correctCount: number
  status: string
}

/**
 * 推荐的题目
 */
export interface RecommendedQuestion {
  questionId: string
  questionType: string
  questionContent: string
  options?: string
  difficultyLevel: number
  knowledgePoint?: string
  estimatedDuration?: number
  answerUnit?: string  // ⭐ 答案单位（元、米、秒等）
  recommendReason?: string
  
  // 兼容旧字段
  id?: string
  correctAnswer?: string
  answerAnalysis?: string
}

/**
 * 练习报告
 */
export interface PracticeReport {
  sessionId: string
  totalQuestions: number
  correctCount: number
  correctRate: number
  totalDuration: number
  avgDuration: number
}

/**
 * 开始练习会话
 */
export function startPractice(data: {
  studentId: string
  grade?: string
  subject?: string
  edition?: string
  semester?: string
}): Promise<PracticeSession> {
  return request.post('/api/practice/start', data) as Promise<PracticeSession>
}

/**
 * 获取下一题推荐
 */
export function getNextQuestion(sessionId: string): Promise<RecommendedQuestion | null> {
  return request.get('/api/practice/next-question', { params: { sessionId } }) as Promise<RecommendedQuestion | null>
}

/**
 * 提交答案
 */
export function submitAnswer(data: {
  sessionId: string
  questionId: string
  studentAnswer: string
  isCorrect: boolean
  answerDuration: number
}): Promise<void> {
  return request.post('/api/practice/submit-answer', data) as Promise<void>
}

/**
 * 结束练习
 */
export function endPractice(sessionId: string): Promise<PracticeReport> {
  return request.post('/api/practice/end', { sessionId }) as Promise<PracticeReport>
}

/**
 * 判卷结果
 */
export interface JudgeResult {
  judged: boolean  // 是否已判卷
  isCorrect?: boolean
  score?: number
  reason?: string
  suggestion?: string
  answerAnalysis?: string
  nextQuestion?: RecommendedQuestion
  message?: string
  answerDuration?: number  // 答题时长（秒）
}

/**
 * 提交答案并获取下一题（智能判卷版本）
 */
export function submitAndGetNext(data: {
  sessionId: string
  studentId: string
  questionId: string
  studentAnswer: string
  answerDuration: number
  grade?: string
  subject?: string
}): Promise<JudgeResult> {
  return request.post('/api/practice/submit-and-next', data) as Promise<JudgeResult>
}

