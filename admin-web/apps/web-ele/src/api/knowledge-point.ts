import { requestClient } from '#/api/request'

export interface KnowledgePointDTO {
  level: number
  parentId?: string
  code: string
  name: string
  subjectType: string
  gradeRange: string
  // ⭐ 新增字段：用于章节同步
  grade?: string          // 单个年级（用于精确匹配）
  subject?: string       // 学科（与 subjectType 保持一致）
  semester?: string       // 学期（上册、下册）
  editionId?: string      // 教材版本（人教版、苏教版、北师大版等）
  unit?: string          // 单元（第一单元、第二单元等）
  chapter?: string        // 章节（第一章、第二章等，或具体章节名称）
  description?: string
  exampleQuestion?: string
  sortOrder: number
  isEnabled?: boolean
}

/**
 * Neo4j 知识点 DTO（用于创建和更新）
 */
export interface Neo4jKnowledgePointDTO {
  name: string
  description?: string
  keywords?: string  // JSON 数组字符串
  subject: string   // 学科：数学、语文、英语
  grade: string     // 年级：一年级、二年级、三年级...
  semester?: string  // 学期：上册、下册
  editionId?: string // 教材版本：人教版、苏教版、北师大版...
  // ⭐ 注意：单元和章节不在知识点创建时录入，章节关联知识点在章节管理页面完成
  importance?: number  // 重要性（1-5，默认 3）
  inherentDifficulty?: number  // 固有难度（1-5，默认 3）
}

export interface KnowledgePointVO {
  id: string
  level?: number
  parentId?: string
  code?: string
  name: string
  subjectType?: string
  gradeRange?: string
  description?: string
  exampleQuestion?: string
  sortOrder?: number
  isEnabled?: boolean
  createdTime?: string
  updatedTime?: string
  deleted?: boolean
  children?: KnowledgePointVO[]
  questionCount?: number
  childrenCount?: number
  // ⭐ Neo4j 特有字段
  subject?: string  // 学科（与 subjectType 保持一致）
  grade?: string    // 年级
  semester?: string // 学期
  editionId?: string // 教材版本
  unit?: string     // 单元
  chapter?: string  // 章节
  importance?: number  // 重要性（1-5）
  inherentDifficulty?: number  // 固有难度（1-5）
  keywords?: string  // 关键词（JSON 字符串）
  prerequisites?: Array<{ id: string; name: string; strength?: string }>  // 前置依赖
  dependents?: Array<{ id: string; name: string }>  // 后续知识点
  chapterNames?: string[]  // 所属章节名称列表
  questionTypes?: KnowledgePointQuestionTypeVO[]
}

export interface QueryParams {
  grade?: string
  subjectType?: string
  edition?: string
  semester?: string
  keyword?: string
}

export interface KnowledgePointImportDTO {
  grade?: string
  subjectType?: string
  maxQuestions?: number
}

export interface ImportedKnowledgePoint {
  level: number
  code: string
  name: string
  subjectType: string
  gradeRange?: string
  description?: string
  questionIds?: string[]
  children?: ImportedKnowledgePoint[]
  isExisting?: boolean
  id?: string
}

export interface KnowledgePointImportResult {
  totalQuestions: number
  extractedCategories: number
  extractedLeafs: number
  newCategories: number
  newLeafs: number
  existingCount: number
  knowledgePoints: ImportedKnowledgePoint[]
  message: string
}

export interface KnowledgePointQuestionTypeDTO {
  knowledgePointId: string
  displayName: string
  typeCode?: string // 后端自动生成，无需填写
  description?: string
  evaluationStars: number
  sortOrder?: number
  enabled?: boolean
}

export interface KnowledgePointQuestionTypeVO {
  id: string
  knowledgePointId: string
  knowledgePointName?: string
  typeCode: string
  displayName: string
  description?: string
  evaluationStars?: number
  questionCount?: number
  sortOrder?: number
  enabled?: boolean
}

/**
 * 知识点管理 API
 */
export const knowledgePointApi = {
  /**
   * 获取知识点列表（从 Neo4j 图数据库查询）
   */
  getList(params: QueryParams) {
    return requestClient.get<KnowledgePointVO[]>('/api/neo4j/knowledge-point/list', { params })
  },

  /**
   * 获取知识点列表（Neo4j 图数据库）
   */
  getListFromNeo4j(params: QueryParams) {
    return requestClient.get<KnowledgePointVO[]>('/api/neo4j/knowledge-point/list', { params })
  },

  /**
   * 删除 Neo4j 知识点
   */
  deleteFromNeo4j(id: string) {
    return requestClient.delete(`/api/neo4j/knowledge-point/${id}`)
  },

  /**
   * 批量删除 Neo4j 知识点
   */
  batchDeleteFromNeo4j(ids: string[]) {
    return requestClient.delete('/api/neo4j/knowledge-point/batch', { data: ids })
  },

  /**
   * 清空所有 Neo4j 知识点（危险操作！）
   */
  clearAllFromNeo4j() {
    return requestClient.delete('/api/neo4j/knowledge-point/clear-all')
  },

  // Neo4j 知识点去重
  deduplicateFromNeo4j() {
    return requestClient.post<{ deletedCount: number; duplicateGroupCount: number }>('/api/neo4j/knowledge-point/deduplicate')
  },

  /**
   * 获取知识点详情
   */
  getById(id: string) {
    return requestClient.get<KnowledgePointVO>(`/api/knowledge-point/${id}`)
  },

  /**
   * 新增知识点
   */
  add(data: KnowledgePointDTO) {
    return requestClient.post<string>('/api/knowledge-point', data)
  },

  /**
   * 更新知识点
   */
  update(id: string, data: KnowledgePointDTO) {
    return requestClient.put(`/api/knowledge-point/${id}`, data)
  },

  /**
   * 删除知识点
   */
  delete(id: string) {
    return requestClient.delete(`/api/knowledge-point/${id}`)
  },

  /**
   * 批量删除
   */
  batchDelete(ids: string[]) {
    return requestClient.delete('/api/knowledge-point/batch', { data: ids })
  },

  /**
   * 获取所有年级（PostgreSQL）
   */
  getGrades() {
    return requestClient.get<string[]>('/api/knowledge-point/grades')
  },

  /**
   * 获取所有年级（Neo4j）
   */
  getGradesFromNeo4j() {
    return requestClient.get<string[]>('/api/neo4j/knowledge-point/grades')
  },

  /**
   * 获取统计信息
   */
  getStatistics(params?: { grade?: string; subjectType?: string }) {
    return requestClient.get('/api/knowledge-point/statistics', { params })
  },

  /**
   * 从题库导入知识点
   */
  importFromQuestions(data: KnowledgePointImportDTO) {
    return requestClient.post<KnowledgePointImportResult>(
      '/api/knowledge-point/import/from-questions',
      data,
    )
  },

  /**
   * 获取 Neo4j 知识点详情（用于编辑）
   */
  getByIdFromNeo4j(id: string) {
    return requestClient.get<KnowledgePointVO>(`/api/neo4j/knowledge-point/${id}`)
  },

  /**
   * 创建 Neo4j 知识点
   */
  addToNeo4j(data: Neo4jKnowledgePointDTO) {
    return requestClient.post<string>('/api/neo4j/knowledge-point', data)
  },

  /**
   * 更新 Neo4j 知识点
   */
  updateInNeo4j(id: string, data: Neo4jKnowledgePointDTO) {
    return requestClient.put(`/api/neo4j/knowledge-point/${id}`, data)
  },

  /**
   * 获取知识点题型列表
   */
  getQuestionTypes(knowledgePointId: string) {
    return requestClient.get<KnowledgePointQuestionTypeVO[]>(`/api/knowledge-point/question-types/${knowledgePointId}`)
  },

  /**
   * 创建题型
   */
  createQuestionType(data: KnowledgePointQuestionTypeDTO) {
    return requestClient.post<string>('/api/knowledge-point/question-types', data)
  },

  /**
   * 更新题型
   */
  updateQuestionType(id: string, data: KnowledgePointQuestionTypeDTO) {
    return requestClient.put(`/api/knowledge-point/question-types/${id}`, data)
  },

  /**
   * 删除题型
   */
  deleteQuestionType(id: string) {
    return requestClient.delete(`/api/knowledge-point/question-types/${id}`)
  },

  /**
   * 统计所有关联题目的总数（基于 PostgreSQL）
   */
  getTotalQuestions() {
    return requestClient.get<number>('/api/knowledge-point/total-questions')
  },

  /**
   * 分析知识点依赖关系
   */
  analyzeRelationships(params: {
    subject: string
    grade: string
    semester: string
    editionId: string
    includeRelated?: boolean
    relatedGradeCount?: number
  }) {
    // 长耗时请求，单次调用加长超时（默认60s不够）
    return requestClient.post<AnalyzeRelationshipsResponse>(
      '/api/neo4j/knowledge-point/analyze-relationships',
      params,
      { timeout: 300000 }, // 5分钟
    )
  },

  /**
   * 异步分析知识点依赖关系，返回 jobId
   */
  analyzeRelationshipsAsync(params: {
    subject: string
    grade: string
    semester: string
    editionId: string
    includeRelated?: boolean
    relatedGradeCount?: number
  }) {
    return requestClient.post<{ jobId: string }>(
      '/api/neo4j/knowledge-point/analyze-relationships/async',
      params,
      { timeout: 300000 },
    )
  },

  /**
   * 查询异步分析状态
   */
  getAnalyzeJobStatus(jobId: string) {
    return requestClient.get<AnalyzeJobStatusResponse>(
      '/api/neo4j/knowledge-point/analyze-relationships/status',
      { params: { jobId }, timeout: 300000 },
    )
  },

  /**
   * 保存知识点依赖关系
   */
  saveRelationships(
    relationships: RelationshipDTO[],
    skipInvalidGradeOrder: boolean = true,
  ) {
    return requestClient.post<SaveRelationshipsResponse>(
      '/api/neo4j/knowledge-point/save-relationships',
      {
        relationships,
        skipInvalidGradeOrder,
      },
      { timeout: 300000 }, // 5分钟
    )
  },
}

/**
 * 分析知识点依赖关系请求
 */
export interface AnalyzeRelationshipsRequest {
  subject: string
  grade: string
  semester: string
  editionId: string
  includeRelated?: boolean
  relatedGradeCount?: number
}

/**
 * 知识点依赖关系DTO
 */
export interface RelationshipDTO {
  sourceId?: string
  sourceIdentifier?: string
  sourceName?: string
  sourceGrade?: string
  targetId?: string
  targetIdentifier?: string
  targetName?: string
  targetGrade?: string
  strength?: string
  reason?: string
  suggestedMastery?: number
  gradeOrderValid?: boolean
  gradeOrderWarning?: string
}

/**
 * 分析知识点依赖关系响应
 */
export interface AnalyzeRelationshipsResponse {
  selectedKnowledgePoints?: Array<{
    id: string
    name: string
    grade: string
    subject: string
  }>
  selectedCount?: number
  relatedCount?: number
  relationships?: RelationshipDTO[]
  relationshipCount?: number
  validRelationshipCount?: number
  invalidRelationshipCount?: number
  analysisTime?: string
  jobId?: string
}

/**
 * 保存知识点依赖关系请求
 */
export interface SaveRelationshipsRequest {
  relationships: RelationshipDTO[]
  skipInvalidGradeOrder?: boolean
}

/**
 * 保存知识点依赖关系响应
 */
export interface SaveRelationshipsResponse {
  savedCount?: number
  failedCount?: number
  skippedCount?: number
  details?: Array<{
    sourceId: string
    targetId: string
    status: 'success' | 'failed' | 'skipped'
    message: string
    skipReason?: string
  }>
}

export interface AnalyzeJobStatusResponse {
  jobId: string
  status: 'PENDING' | 'RUNNING' | 'SUCCESS' | 'FAILED'
  message?: string
  result?: AnalyzeRelationshipsResponse
}

