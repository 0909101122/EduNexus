import request from '@/utils/request'

export interface ChallengeMap {
  id: string
  title: string
  grade: string
  term: string
  textbookVersion: string
  chapterId?: string
  difficultyMin?: number
  difficultyMax?: number
  coverUrl?: string
  sortOrder?: number
}

export interface ChallengeStage {
  id: string
  title: string
  description?: string
  difficultyLevel: number
  stageType: 'NORMAL' | 'ELITE' | 'BOSS'
  rewardPoints: number
  sortOrder: number
  prevStageId?: string
  status: 'LOCKED' | 'PENDING' | 'COMPLETED'
  stars: number
  locked: boolean
  completed: boolean
}

export interface ChallengeMapQuery {
  grade: string
  term: string
  textbookVersion: string
}

export function fetchChallengeMaps(params: ChallengeMapQuery) {
  return request.get('/api/challenge/maps', { params }) as Promise<ChallengeMap[]>
}

export function fetchChallengeStages(mapId: string, studentId: string) {
  return request.get(`/api/challenge/maps/${mapId}/stages`, {
    params: { studentId }
  }) as Promise<ChallengeStage[]>
}

export interface ChallengeStageStartResponse {
  stageId: string
  stageTitle: string
  stageType: 'NORMAL' | 'ELITE' | 'BOSS'
  questions: Array<{
    questionId: string
    questionType: string
    questionContent: string
    options: string
    answerAnalysis?: string
    answerUnit?: string
    difficultyLevel: number
    supplement?: boolean
    knowledgePoint?: string
    correctAnswer?: string
  }>
  limitDurationSeconds?: number
}

export function startChallengeStage(
  stageId: string,
  data: {
    studentId: string
    grade?: string
    semester?: string
    edition?: string
    subject?: string
  }
) {
  return request.post(
    `/api/challenge/stages/${stageId}/start`,
    data
  ) as Promise<ChallengeStageStartResponse>
}

export function submitChallengeStage(stageId: string, data: {
  studentId: string
  answers?: Array<{
    questionId: string
    answer: string
    answerDuration: number
  }>
  score?: number
  mode?: 'NORMAL' | 'ELITE'
  timeCostSec: number
}) {
  return request.post(`/api/challenge/stages/${stageId}/submit`, data)
}

