import request from '@/utils/request'

export type SimulationMode = 'midterm-simulation' | 'final-simulation'

export interface SimulationQuestion {
  questionId: string
  questionType: string
  questionContent: string
  options?: string
  answerUnit?: string
  answerAnalysis?: string
  difficultyLevel?: number
  knowledgePoint?: string
  supplement?: boolean
}

export interface SimulationPaperRequest {
  sessionId?: string
  studentId: string
  grade: string
  subject: string
  semester?: string
  edition?: string
  mode: SimulationMode
  simulationType?: 'midterm' | 'final'
  limitDurationMinutes?: number
  chapterScope?: string[]
  excludeQuestionIds?: string[]
  quotaByDifficulty?: Record<number, number>
  maxOverlapRatio?: number
}

export interface SimulationPaperResponse {
  sessionId: string
  limitDurationSeconds: number
  questions: SimulationQuestion[]
}

export interface SimulationStatusResponse {
  sessionId: string
  completed: boolean
  remainingSeconds: number
  answeredCount: number
  totalQuestions: number
  questions: SimulationQuestion[]
  answers: Array<{
    questionId: string
    selectedAnswer?: string
    correct?: boolean
    answerDuration?: number
  }>
}

export interface SimulationSubmitRequest {
  sessionId: string
  studentId: string
  remainingSeconds?: number
  chapterScope?: string[]
  answers: Array<{
    questionId: string
    answer?: string
    answerDuration?: number
  }>
}

export interface SimulationSubmitResponse {
  sessionId: string
  totalScore: number
  durationSeconds: number
  correctCount: number
  totalQuestions: number
  accuracyByDifficulty: Record<string, number>
}

export interface SimulationWeakPoint {
  knowledgePoint: string
  subjectCode?: string
  subjectDisplay?: string
  totalCount: number
  wrongCount: number
  accuracy: number
}

export interface SimulationTrendPoint {
  mode: SimulationMode
  simulationType?: 'midterm' | 'final'
  score: number
  durationSeconds: number
  submittedAt: string
}

export interface SimulationHistoryItem {
  sessionId: string
  mode: SimulationMode
  simulationType?: 'midterm' | 'final'
  score: number
  durationSeconds: number
  accuracyD2?: number
  accuracyD3?: number
  accuracyD4?: number
  accuracyD5?: number
  submittedAt: string
}

export interface SimulationHistoryResponse {
  records: SimulationHistoryItem[]
  total: number
  page: number
  pageSize: number
}

export function generateSimulationPaper(
  payload: SimulationPaperRequest
): Promise<SimulationPaperResponse> {
  return request.post('/api/simulation/paper', payload) as Promise<SimulationPaperResponse>
}

export function getSimulationStatus(sessionId: string): Promise<SimulationStatusResponse> {
  return request.get(`/api/simulation/status/${sessionId}`) as Promise<SimulationStatusResponse>
}

export function submitSimulation(
  payload: SimulationSubmitRequest
): Promise<SimulationSubmitResponse> {
  return request.post('/api/simulation/submit', payload) as Promise<SimulationSubmitResponse>
}

export function getSimulationWeakPoints(params: {
  studentId: string
  subject?: string
  mode?: SimulationMode
  limit?: number
}): Promise<SimulationWeakPoint[]> {
  return request.get('/api/simulation/reports/weak-points', { params }) as Promise<SimulationWeakPoint[]>
}

export function getSimulationTrend(params: {
  studentId: string
  mode?: SimulationMode
  limit?: number
}): Promise<SimulationTrendPoint[]> {
  return request.get('/api/simulation/reports/trend', { params }) as Promise<SimulationTrendPoint[]>
}

export function getSimulationHistory(params: {
  studentId: string
  mode?: SimulationMode
  page?: number
  pageSize?: number
}): Promise<SimulationHistoryResponse> {
  return request.get('/api/simulation/reports/history', { params }) as Promise<SimulationHistoryResponse>
}


