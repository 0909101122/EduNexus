/**
 * 学生统计 API
 * 知识点掌握度统计相关接口
 * 
 * @author Business Integration Team
 * @since 2025-11-10
 */

import request from '@/utils/request'

/**
 * 总览数据
 */
export interface OverviewData {
  masteredCount: number      // 已掌握数量（≥75%）
  learningCount: number       // 学习中数量（45-75%）
  weakCount: number           // 薄弱数量（<45%）
  untouchedCount: number      // 未接触数量
  totalKnowledgePoints: number // 总知识点数
  averageMasteryLevel: number  // 平均掌握度
}

/**
 * 知识点节点
 */
export interface KnowledgeNode {
  id: string                  // 知识点ID
  name: string                // 知识点名称
  grade: string               // 年级
  subject: string             // 学科
  masteryLevel: number        // 掌握度 0-100
  confidenceLevel: number     // 置信度 0-100
  practiceCount: number       // 练习次数
  lastPracticeTime?: string   // 最后练习时间
  category: 'mastered' | 'learning' | 'weak' | 'untouched' // 分类
}

/**
 * 知识点依赖关系（边）
 */
export interface KnowledgeEdge {
  source: string              // 源知识点ID
  target: string              // 目标知识点ID（前置知识点）
  strength: string            // 依赖强度：MUST/SHOULD/OPTIONAL
  suggestedMastery: number    // 建议掌握度
  reason?: string             // 依赖原因
}

/**
 * 知识地图数据
 */
export interface KnowledgeMapData {
  nodes: KnowledgeNode[]      // 节点列表
  edges: KnowledgeEdge[]      // 边列表
}

/**
 * 前置知识点
 */
export interface Prerequisite {
  id: string
  name: string
  masteryLevel: number
  required: boolean
  suggestedMastery: number
}

/**
 * 薄弱知识点
 */
export interface WeakKnowledgePoint {
  id: string
  name: string
  grade: string
  subject: string
  masteryLevel: number
  confidenceLevel: number
  practiceCount: number
  lastPracticeTime?: string
  daysSinceLastPractice: number
  trend: 'stable' | 'improving' | 'declining'
  urgency: number             // 紧急度 0-100
  prerequisitesMet: boolean   // 前置知识点是否满足
  prerequisites: Prerequisite[]
}

/**
 * 每日热力图数据
 */
export interface DailyHeatmap {
  date: string                // 日期（YYYY-MM-DD）
  completed: number           // 完成题数
  correct: number             // 正确题数
  minutes: number             // 学习分钟数
}

/**
 * 学习行为统计
 */
export interface LearningBehaviorData {
  weeklyStudyDays: number     // 本周学习天数
  weeklyTotalMinutes: number  // 本周总学习分钟数
  weeklyCompletedQuestions: number // 本周完成题数
  averageDailyMinutes: number // 平均每天学习分钟数
  weeklyHeatmap: DailyHeatmap[] // 本周热力图数据
}

/**
 * 知识点掌握度统计（完整响应）
 */
export interface KnowledgeMasteryStatistics {
  overview: OverviewData
  knowledgeMap: KnowledgeMapData
  weakPoints: WeakKnowledgePoint[]
  learningBehavior: LearningBehaviorData
}

/**
 * 获取知识点掌握度统计
 * 
 * @param studentId 学生ID
 * @param grade 年级
 * @param subject 学科
 * @returns 统计数据
 */
export function getKnowledgeMasteryStatistics(
  studentId: string,
  grade: string,
  subject: string
): Promise<KnowledgeMasteryStatistics> {
  return request({
    url: '/api/student/statistics/knowledge-mastery',
    method: 'get',
    params: {
      studentId,
      grade,
      subject
    }
  })
}

/**
 * 获取本周学习概况
 * 
 * @param studentId 学生ID
 * @returns 学习行为统计
 */
export function getWeeklyOverview(studentId: string): Promise<LearningBehaviorData> {
  return request({
    url: '/api/student/statistics/weekly-overview',
    method: 'get',
    params: {
      studentId
    }
  })
}
