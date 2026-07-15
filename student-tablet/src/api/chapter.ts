import request from '@/utils/request'

export interface SectionTree {
  id: string
  name: string
  sectionNumber?: string
  hasQuestions: boolean
}

export interface ChapterTree {
  id: string
  name: string
  chapterNumber?: string
  orderIndex?: number
  grade?: string
  subject?: string
  semester?: string
  edition?: string
  sections: SectionTree[]
}

export interface SectionQuestion {
  questionId: string
  id?: string
  questionType: string
  questionContent: string
  options?: string
  correctAnswer?: string
  answerAnalysis?: string
  difficultyLevel: number
  estimatedDuration?: number
  knowledgePointId?: string
}

export interface SectionPracticeResponse {
  sectionId: string
  sectionName: string
  totalQuestions: number
  questions: SectionQuestion[]
}

export function fetchChapterTree(params: {
  subject?: string
  grade?: string
  semester?: string
  edition?: string
}) {
  return request.get('/api/student/chapters/tree', { params }) as Promise<ChapterTree[]>
}

export function fetchSectionQuestions(sectionId: string, limit = 20) {
  return request.get(`/api/student/chapters/${sectionId}/questions`, {
    params: { limit }
  }) as Promise<SectionPracticeResponse>
}

