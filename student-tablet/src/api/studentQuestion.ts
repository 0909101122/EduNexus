import request from '@/utils/request'

export interface StudentQuestion {
  id: string
  subjectType?: string
  grade?: string
  semester?: string
  edition?: string
  difficultyLevel?: number
  questionType?: string
  questionContent?: string
  options?: string
  correctAnswer?: string
  answerAnalysis?: string
  answerUnit?: string
}

export function getStudentQuestionById(questionId: string): Promise<StudentQuestion> {
  // 对应后端：StudentQuestionController GET /student/question/{questionId}
  return request.get(`/student/question/${questionId}`) as Promise<StudentQuestion>
}


