/**
 * 练习相关 API
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */

import { requestClient } from '#/api/request';

export namespace PracticeApi {
  /**
   * 开始练习请求
   */
  export interface StartPracticeRequest {
    studentId: string;
    grade?: string;
    subject?: string;
  }

  /**
   * 练习会话
   */
  export interface PracticeSession {
    sessionId: string;
    studentId: string;
    grade?: string;
    subject?: string;
    startTime: string;
    totalQuestions: number;
    correctCount: number;
    status: string;
  }

  /**
   * 推荐的题目
   */
  export interface RecommendedQuestion {
    questionId: string;
    questionType: string;
    questionContent: string;
    options?: string;
    difficultyLevel: number;
    knowledgePoint?: string;
    estimatedDuration?: number;
    recommendReason?: string;
  }

  /**
   * 提交答案请求
   */
  export interface SubmitAnswerRequest {
    sessionId: string;
    questionId: string;
    studentAnswer: string;
    isCorrect: boolean;
    answerDuration: number;
  }

  /**
   * 练习报告
   */
  export interface PracticeReport {
    sessionId: string;
    totalQuestions: number;
    correctCount: number;
    correctRate: number;
    totalDuration: number;
    avgDuration: number;
  }
}

/**
 * 开始练习会话
 */
export async function startPractice(data: PracticeApi.StartPracticeRequest) {
  return requestClient.post<PracticeApi.PracticeSession>(
    '/api/practice/start',
    data,
  );
}

/**
 * 获取下一题推荐
 */
export async function getNextQuestion(sessionId: string) {
  return requestClient.post<PracticeApi.RecommendedQuestion>(
    '/api/practice/next',
    { sessionId },
  );
}

/**
 * 提交答案
 */
export async function submitAnswer(data: PracticeApi.SubmitAnswerRequest) {
  return requestClient.post<void>('/api/practice/submit', data);
}

/**
 * 结束练习
 */
export async function endPractice(sessionId: string) {
  return requestClient.post<PracticeApi.PracticeReport>('/api/practice/end', {
    sessionId,
  });
}

