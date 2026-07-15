import request from '@/utils/request'

export type TermValue = '上学期' | '下学期'

export interface DailyPracticeQuestion {
  questionId: string
  chapterId?: string
  sectionId?: string
  sequence: number
  difficultyLevel?: number
}

export interface DailyPracticeChapterScope {
  chapterId?: string
  sectionId?: string
  chapterName?: string
  sectionName?: string
}

export interface DailyPracticeTaskDetail {
  id: string
  studentId: string
  subject: string
  grade?: string
  term?: TermValue
  textbookVersion?: string
  taskDate: string
  status: string
  statusLabel: string
  hasLevel5: boolean
  makeupAllowed: boolean
  makeupTask: boolean
  difficultyFallbackReason?: string
  questions: DailyPracticeQuestion[]
  chapterScope?: DailyPracticeChapterScope[]
}

export interface DailyPracticeCalendarDay {
  date: string
  status: string
  statusLabel: string
  hasSubmission: boolean
  makeupAllowed: boolean
  makeupTask: boolean
}

export interface DailyPracticeCalendarResult {
  month: string
  days: DailyPracticeCalendarDay[]
}

export interface DailyPracticeCalendarQuery {
  studentId: string
  subject: string
  month: string
  grade?: string
  term?: TermValue
  textbookVersion?: string
}

export function getDailyPracticeCalendar(params: DailyPracticeCalendarQuery) {
  return request.get('/api/daily-practice/calendar', { params }) as Promise<DailyPracticeCalendarResult>
}

export function getDailyPracticeTaskByDate(params: {
  studentId: string
  subject: string
  date: string
  grade?: string
  term?: TermValue
  textbookVersion?: string
}) {
  return request.get('/api/daily-practice/tasks/by-date', { params }) as Promise<DailyPracticeTaskDetail>
}

