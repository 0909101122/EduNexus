import { http } from '@/utils/request'

export interface LearningInsightResponse {
  success: boolean
  message?: string
  reportText?: string
  keyMetrics?: Record<string, any>
  payload?: any
}

export function getLearningInsightReport(params: {
  studentId: string
  range: 'today' | 'week' | 'month'
  subject?: string
}) {
  // 学习洞察报告可能涉及较长时间的 AI 调用，这里单独放宽超时时间到 120 秒
  return http.get<LearningInsightResponse>('/api/learning-insights/report', {
    params,
    timeout: 120000
  })
}


