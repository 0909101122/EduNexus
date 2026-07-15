import { requestClient } from '#/api/request';

export type TermValue = '上学期' | '下学期';

export interface DailyPracticeQuestionPayload {
  questionId: string;
  chapterId?: string;
  sectionId?: string;
  sequence: number;
  difficultyLevel?: number;
}

export interface DailyPracticeChapterScopePayload {
  chapterId?: string;
  sectionId?: string;
  chapterName?: string;
  sectionName?: string;
}

export interface DailyPracticeTaskCreatePayload {
  studentId: string;
  subject: string;
  grade: string;
  term: TermValue;
  textbookVersion: string;
  taskDate: string;
  makeupTask?: boolean;
  makeupAllowed?: boolean;
  questions: DailyPracticeQuestionPayload[];
  chapterScope?: DailyPracticeChapterScopePayload[];
  difficultyFallbackReason?: string;
}

export interface DailyPracticeCalendarQuery {
  studentId: string;
  subject: string;
  month: string;
  grade?: string;
  term?: TermValue;
  textbookVersion?: string;
}

export interface DailyPracticeCalendarDay {
  date: string;
  status: string;
  statusLabel: string;
  hasSubmission: boolean;
  makeupAllowed: boolean;
  makeupTask: boolean;
}

export interface DailyPracticeCalendarResult {
  month: string;
  days: DailyPracticeCalendarDay[];
}

export interface DailyPracticeTaskDetail {
  id: string;
  studentId: string;
  subject: string;
  grade: string;
  term: TermValue;
  textbookVersion: string;
  taskDate: string;
  status: string;
  statusLabel: string;
  hasLevel5: boolean;
  makeupAllowed: boolean;
  makeupTask: boolean;
  difficultyFallbackReason?: string;
  questions: DailyPracticeQuestionPayload[];
  chapterScope?: DailyPracticeChapterScopePayload[];
}

export const dailyPracticeApi = {
  createTask(data: DailyPracticeTaskCreatePayload) {
    return requestClient.post<DailyPracticeTaskDetail>('/api/daily-practice/tasks/manual', data);
  },

  getCalendar(params: DailyPracticeCalendarQuery) {
    return requestClient.get<DailyPracticeCalendarResult>('/api/daily-practice/calendar', { params });
  },

  getTaskByDate(params: Omit<DailyPracticeCalendarQuery, 'month'> & { date: string }) {
    return requestClient.get<DailyPracticeTaskDetail>('/api/daily-practice/tasks/by-date', { params });
  },
};

