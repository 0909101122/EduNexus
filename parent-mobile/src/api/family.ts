import { http } from '@/utils'

export interface ParentStudent {
  studentId: string
  studentName: string
  grade?: string
  relationType: 'FATHER' | 'MOTHER'
  bindTime?: string
}

export interface BindByCodeParams {
  bindCode: string
  relationType: 'FATHER' | 'MOTHER'
}

export interface BindByQrCodeParams {
  qrCodeContent: string
  relationType: 'FATHER' | 'MOTHER'
}

export interface StudentBindResult extends ParentStudent {}

/**
 * 家长获取已绑定学生列表
 */
export function getParentStudents() {
  return http.get<ParentStudent[]>('/api/parent/students')
}

/**
 * 家长通过绑定码绑定孩子
 */
export function bindChildByCode(data: BindByCodeParams) {
  return http.post<StudentBindResult>('/api/parent/bind/confirm', data)
}

/**
 * 家长通过二维码绑定孩子
 */
export function bindChildByQrCode(data: BindByQrCodeParams) {
  return http.post<StudentBindResult>('/api/parent/bind/confirm-by-qrcode', data)
}

/**
 * 家长解绑孩子
 */
export function unbindChild(studentId: string) {
  return http.delete<void>(`/api/parent/students/${studentId}`)
}

export interface TodayStats {
  done: number
  rate: string
  mastery: string
}

/**
 * 获取学生今日学习统计
 */
export function getTodayStats(studentId: string) {
  return http.get<TodayStats>(`/api/parent/students/${studentId}/today-stats`)
}

export interface WeakKnowledge {
  knowledgePointId: string
  knowledgePointName: string
  masteryLevel: number
  subjectCode: string
  subject: string
  practiceCount: number
}

/**
 * 获取学生薄弱知识点（掌握度<40%，Top 5）
 */
export function getWeakKnowledge(studentId: string) {
  return http.get<WeakKnowledge[]>(`/api/parent/students/${studentId}/weak-knowledge`)
}

export interface LearningSuggestion {
  subjectCode: string
  subject: string
  suggestedQuestionCount: number
  suggestedStudyMinutes: number
  weakKnowledgePointCount: number
}

/**
 * 获取学生今日学习建议（按学科）
 */
export function getLearningSuggestions(studentId: string) {
  return http.get<LearningSuggestion[]>(`/api/parent/students/${studentId}/learning-suggestions`)
}

export interface LearningInsightResponse {
  success: boolean
  message?: string
  reportText?: string
  keyMetrics?: {
    totalAnswers?: number
    correctRate?: number
    activeDays?: number
    dailyPracticeCompletionRate?: number
    sessions?: number
    sessionAvgCorrectRate?: number
    weakPoints?: Array<{
      kpId?: string
      kpName?: string
      mastery?: number
      confidence?: number
      practiceCount?: number
    }>
  }
  payload?: any
}

/**
 * 生成AI学习报告（复用学生端学习洞察能力）
 */
export function generateAiReport(params: {
  studentId: string
  range: 'today' | 'week' | 'month'
  subject?: string
}) {
  // AI 生成报告可能需要较长时间，设置超时时间为 120 秒
  return http.get<LearningInsightResponse>(
    `/api/parent/students/${params.studentId}/ai-report`,
    {
      params: {
        range: params.range,
        subject: params.subject
      },
      timeout: 120000
    }
  )
}


