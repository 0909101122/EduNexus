import request from '@/utils/request'

export interface QuizInfo {
  id: string
  title: string
  grade: string
  subject: string
  knowledgePoint: string
  questionCount: number
  avgDifficulty: number
  description: string
  isCompleted: boolean
  correctRate: number
}

export interface Question {
  id: string
  questionContent: string
  questionType: string
  options?: string
  correctAnswer: string
  answerAnalysis?: string
  difficultyLevel: number
  knowledgePoint: string
}

/**
 * 获取可用题库列表（根据年级动态生成）
 */
export function getAvailableQuizzes(): Promise<QuizInfo[]> {
  return request({
    url: '/student/quiz/available',
    method: 'GET'
  })
}

/**
 * 获取题库的所有题目
 */
export function getQuizQuestions(quizId: string): Promise<Question[]> {
  return request({
    url: `/student/quiz/${quizId}/questions`,
    method: 'GET'
  })
}

/**
 * 获取单个题目详情（用于智能推荐）
 */
export function getQuestionById(questionId: string): Promise<Question> {
  return request({
    url: `/student/question/${questionId}`,
    method: 'GET'
  }) as Promise<Question>
}

export interface SaveAnswerParams {
  quizId: string
  questionId: string
  selectedAnswer: string
  isCorrect: boolean
  timeTaken?: number
  questionType?: string
  knowledgePoint?: string
}

/**
 * 保存答题记录
 */
export function saveAnswer(data: SaveAnswerParams): Promise<any> {
  return request({
    url: '/student/quiz/answer',
    method: 'POST',
    data
  })
}

/**
 * 根据知识点ID获取题目列表（闯关模式使用）
 */
export function getQuestionsByKnowledgePoint(knowledgePointId: string): Promise<Question[]> {
  return request.get('/api/question-bank/by-knowledge-point', {
    params: { knowledgePointId }
  })
}