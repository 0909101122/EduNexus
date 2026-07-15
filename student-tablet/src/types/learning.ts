// ==========================================
// 📚 学习相关类型定义
// ==========================================

/**
 * 学习路径节点（知识树）
 */
export interface LearningPathNode {
  id: string
  name: string
  description: string
  knowledgePoints: string[]
  difficulty: 'easy' | 'medium' | 'hard'
  mastery: number // 0-100
  completedQuizzes: number
  totalQuizzes: number
  children?: LearningPathNode[]
  level?: number // 节点层级
}

/**
 * 成就勋章
 */
export interface Achievement {
  id: string
  title: string
  description: string
  icon: string // emoji 或图标名称
  category: 'learning' | 'practice' | 'consistency' | 'milestone'
  unlockedAt?: Date
  progress: number // 0-100
  requirement: number // 解锁需要的条件数
  current: number // 当前进度
}

/**
 * 复习任务
 */
export interface ReviewTask {
  id: string
  knowledgePointId: string
  knowledgePointName: string
  nextReviewDate: Date
  masteryLevel: number // 0-100
  mistakeCount: number
  reviewCount: number
  lastReviewDate?: Date
  difficulty: 'easy' | 'medium' | 'hard'
}

/**
 * 学习统计
 */
export interface LearningStats {
  totalStudyTime: number // 分钟
  dailyStudyHours: number[] // 最近 7 天的学习时长
  correctRateByDay: number[] // 最近 7 天的正确率
  masteryBySubject: Record<string, number> // 各科目掌握度
  weakPoints: string[] // 弱项知识点
  strengths: string[] // 优势知识点
  totalQuestionsAnswered: number // 总答题数
  correctQuestionsCount: number // 正确答题数
  averageCorrectRate: number // 平均正确率
}

/**
 * 学习进度
 */
export interface LearningProgress {
  subjectId: string
  subjectName: string
  totalKnowledgePoints: number
  masteredKnowledgePoints: number
  currentMastery: number // 0-100
  lastUpdated: Date
  upcomingReviews: number // 待复习数量
}

/**
 * 学习建议
 */
export interface LearningRecommendation {
  id: string
  type: 'practice' | 'review' | 'rest' | 'milestone'
  title: string
  description: string
  action: string // 操作名称
  actionPath?: string // 跳转路径
  priority: 'high' | 'medium' | 'low'
  createdAt: Date
}

/**
 * 学习会话（答题记录）
 */
export interface LearningSession {
  id: string
  studentId: string
  startTime: Date
  endTime?: Date
  subject: string
  totalQuestions: number
  answeredQuestions: number
  correctAnswers: number
  duration: number // 分钟
  correctRate: number // 百分比
  knowledgePointsReviewed: string[]
  mistakesRecorded: string[] // 错题 ID
}

/**
 * 错题记录
 */
export interface MistakeRecord {
  id: string
  questionId: string
  studentId: string
  knowledgePointId: string
  knowledgePointName?: string
  subject: string
  questionContent?: string
  difficulty: 'easy' | 'medium' | 'hard' | string
  firstMistakeDate: Date | string
  totalMistakes: number
  lastMistakeDate: Date | string
  reviewed: boolean
  reviewDate?: Date | string
  note?: string // 学生笔记
  // 新增字段（错题复习模式优化）
  consecutiveCorrect?: number // 连续答对次数
  mastered?: boolean // 是否已掌握
  removed?: boolean // 是否已移除
  removedDate?: Date | string // 移除时间
  lastReviewDate?: Date | string // 最后复习时间
  reviewCount?: number // 复习次数
  createdAt?: Date | string
}

/**
 * 错题统计
 */
export interface MistakeStats {
  totalMistakes: number
  reviewedCount: number
  masteredCount: number
  removedCount: number
  highFrequencyMistakes: MistakeRecord[]
  improvingMistakes: MistakeRecord[]
}

/**
 * 学习目标
 */
export interface LearningGoal {
  id: string
  title: string
  description: string
  category: 'mastery' | 'practice' | 'time' | 'achievement'
  targetValue: number
  currentValue: number
  unit: string // '%', '题', '小时' 等
  startDate: Date
  endDate: Date
  completed: boolean
  completedDate?: Date
}

/**
 * 学习排行
 */
export interface LearningRanking {
  studentId: string
  studentName: string
  rank: number
  totalPoints: number
  correctRate: number
  consecutiveDays: number // 连续学习天数
  questionsAnswered: number
  avatar?: string
}

/**
 * 学习日报
 */
export interface LearningDailyReport {
  date: Date
  studyTime: number // 分钟
  questionsAnswered: number
  correctRate: number
  newKnowledgePointsMastered: number
  achievementsUnlocked: string[] // 成就 ID
  nextDayGoal?: string
  motivation: string // 激励语
}

/**
 * 学习计划
 */
export interface StudyPlan {
  id: string
  title: string
  description: string
  subject: string
  knowledgePoints: string[]
  duration: number // 天数
  dailyGoal: string
  difficulty: 'easy' | 'medium' | 'hard'
  startDate: Date
  endDate?: Date
  progress: number // 0-100
  status: 'not_started' | 'in_progress' | 'completed' | 'abandoned'
}

/**
 * 知识点详情
 */
export interface KnowledgePointDetail {
  id: string
  name: string
  description: string
  subject: string
  difficulty: 'easy' | 'medium' | 'hard'
  relatedPoints: string[] // 关联知识点
  relatedQuestions: number // 相关题目数
  masteryLevel: number // 0-100
  lastStudiedDate?: Date
  practiceCount: number
  correctRate: number
  commonMistakes: string[]
  studyResources: StudyResource[]
}

/**
 * 学习资源
 */
export interface StudyResource {
  id: string
  title: string
  type: 'video' | 'article' | 'interactive' | 'quiz'
  url: string
  duration?: number // 分钟
  difficulty: 'easy' | 'medium' | 'hard'
  rating?: number
  views?: number
}

/**
 * 考试模拟
 */
export interface PracticeMockExam {
  id: string
  title: string
  description: string
  subject: string
  totalQuestions: number
  timeLimit: number // 分钟
  passingScore: number
  difficulty: 'easy' | 'medium' | 'hard'
  createdDate: Date
  studentResults?: MockExamResult[]
}

/**
 * 模拟考试结果
 */
export interface MockExamResult {
  id: string
  examId: string
  studentId: string
  startTime: Date
  endTime: Date
  correctAnswers: number
  totalQuestions: number
  score: number // 百分比
  passed: boolean
  timeSpent: number // 分钟
  mistakesAnalysis: {
    knowledgePoint: string
    mistakeCount: number
  }[]
}

/**
 * 学习数据统计（用于图表展示）
 */
export interface LearningChartData {
  labels: string[]
  datasets: {
    label: string
    data: number[]
    borderColor?: string
    backgroundColor?: string
    fill?: boolean
  }[]
}
