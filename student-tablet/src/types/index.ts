// Common Types

export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  timestamp: number
}

export interface PageParams {
  pageNum: number
  pageSize: number
}

export interface PageData<T> {
  list: T[]
  total: number
  pageNum: number
  pageSize: number
  pages: number
}

// User Types
export type UserType = 'STUDENT' | 'PARENT' | 'TEACHER' | 'ADMIN' | 'CONSUMER'

export interface User {
  id: string
  username: string
  realName: string
  userType: UserType
  phone: string
  email?: string
  avatar?: string
  // 学生专属字段
  birthDate?: string
  grade?: string
  subjectCode?: string
  semester?: string
  gender?: 'M' | 'F'
  textbook?: string  // 教材版本（人教版、苏教版、北师大版）
  // 角色权限
  roles: string[]
  permissions: string[]
}

export interface LoginParams {
  username: string
  password: string
  userType: UserType  // 新增：用户身份选择
  remember?: boolean
}

export interface LoginResult {
  token: string
  userInfo: User
}

// 学生家长关联信息
export interface ParentStudent {
  studentId: string
  studentName: string
  grade: string
  relationType: 'FATHER' | 'MOTHER' | 'GUARDIAN'
  isPrimary: boolean
}

// Business Types
export interface BusinessItem {
  id: string
  businessCode: string
  businessType: string
  businessTypeName: string
  businessSubType?: string
  businessSubTypeName?: string
  title: string
  status: 'DRAFT' | 'SUBMITTED' | 'PROCESSING' | 'APPROVED' | 'REJECTED' | 'COMPLETED' | 'CANCELLED'
  statusText: string
  applicantName: string
  applicantPhone: string
  currentStep?: string
  handlerUserId?: string
  handlerUserName?: string
  progress: number
  submitTime?: string
  acceptTime?: string
  completeTime?: string
  deadlineTime?: string
  createdAt: string
  updatedAt: string
}

export interface BusinessDetail extends BusinessItem {
  businessData: Record<string, any>
  workflowInstanceId?: string
  attachments?: FileAttachment[]
  logs?: BusinessLog[]
}

export interface FileAttachment {
  id: string
  fileName: string
  fileSize: number
  fileType: string
  fileUrl: string
  uploadTime: string
}

export interface BusinessLog {
  id: string
  businessId: string
  operationType: string
  operationDesc: string
  operatorId: string
  operatorName: string
  operationTime: string
  remark?: string
}

// Task Types
export interface TodoTask {
  id: string
  taskId: string
  taskName: string
  businessId: string
  businessCode: string
  businessTitle: string
  businessType: string
  processInstanceId: string
  processDefinitionId: string
  taskCreateTime: string
  taskDueDate?: string
  priority: number
  assignee: string
  candidateUsers?: string[]
  candidateGroups?: string[]
}

// Statistics Types
export interface StatisticsData {
  todoCount: number
  processingCount: number
  completedCount: number
  todayProcessedCount: number
}

// Dictionary Types
export interface DictItem {
  code: string
  name: string
  value: string
  sort: number
  enabled: boolean
}

