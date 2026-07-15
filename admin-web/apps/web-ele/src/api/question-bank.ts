import { requestClient } from '#/api/request'

export interface KnowledgePointTypePair {
  knowledgePointId: string
  questionTypeId: string
}

export interface QuestionDTO {
  grade: string
  semester?: string  // ⭐ 学期（上册、下册）
  subjectType: string
  knowledgePoint: string  // 知识点名称（用于兼容）
  questionTypeId?: string  // ⭐ 题型ID（已废弃，请使用 knowledgePointTypes）
  knowledgePointTypes?: KnowledgePointTypePair[]  // ⭐ 知识点-题型组合列表（支持多个知识点，不同教材版本）
  unit?: string  // 单元（从章节目录自动带出）
  chapter?: string  // 章节名称（从章节目录自动带出）
  difficultyLevel: number
  questionType: string
  questionContent: string
  options?: string[]
  correctAnswer: string
  answerAnalysis?: string
  isTemplate?: boolean
  source?: string
}

export interface QuestionVOKnowledgePointTypePair {
  knowledgePointId: string
  knowledgePointName?: string
  questionTypeId: string
  questionTypeName?: string
  editionId?: string
  editionName?: string
}

export interface QuestionVO {
  id: string
  grade: string
  semester?: string  // ⭐ 学期（上册、下册）
  subjectType: string
  knowledgePoint: string
  unit?: string
  chapter?: string
  difficultyLevel: number
  questionType: string
  questionContent: string
  options?: string[]
  correctAnswer: string
  answerAnalysis?: string
  isAiGenerated: boolean
  isTemplate: boolean
  source?: string
  useCount: number
  correctRate?: number
  estimatedDuration?: number
  answerUnit?: string
  questionImagesPath?: string  // ⭐ 题目图片路径（JSON 格式）
  optionsImagesPath?: string   // ⭐ 选项图片路径（JSON 格式）
  knowledgePointTypes?: QuestionVOKnowledgePointTypePair[]  // ⭐ 知识点-题型关联列表（支持多个知识点，不同教材版本）
  createdAt: string
  updatedAt: string
}

export interface QueryParams {
  grade?: string
  subjectType?: string
  knowledgePoint?: string
  difficultyLevel?: number
  questionType?: string
  isTemplate?: boolean
  source?: string
  keyword?: string
  pageNum?: number
  pageSize?: number
}

export interface AiGenerateRequest {
  sampleQuestionIds: string[]
  grade: string
  subjectType: string
  knowledgePoint: string
  difficultyRange: [number, number]
  count: number
  questionTypes: string[]       // 题型（多选：选择题、填空题、解答题）
  aiProviderId?: string
  aiModelId?: string
}

export interface AiGenerateResult {
  successCount: number
  failedCount: number
  questionIds: string[]
  aiResponse?: string
  errors?: string[]
}

/**
 * Question Management API
 */
export const questionBankApi = {
  /**
   * Get question list
   */
  getList(params: QueryParams) {
    return requestClient.get<{
      list: QuestionVO[]
      total: number
    }>('/api/question-bank/list', { params })
  },

  /**
   * Get question details
   */
  getById(id: string) {
    return requestClient.get<QuestionVO>(`/api/question-bank/${id}`)
  },

  /**
   * Add question
   */
  add(data: QuestionDTO) {
    return requestClient.post<string>('/api/question-bank', data)
  },

  /**
   * Update question
   */
  update(id: string, data: QuestionDTO) {
    return requestClient.put(`/api/question-bank/${id}`, data)
  },

  /**
   * Delete question
   */
  delete(id: string) {
    return requestClient.delete(`/api/question-bank/${id}`)
  },

  /**
   * Batch delete
   */
  batchDelete(ids: string[]) {
    return requestClient.delete('/api/question-bank/batch', { data: ids })
  },

  /**
   * 题目去重
   */
  deduplicate() {
    return requestClient.post<{ deletedCount: number }>('/api/question-bank/deduplicate')
  },


  /**
   * 获取知识点列表
   */
  getKnowledgePoints(subjectType?: string) {
    return requestClient.get<string[]>('/api/question-bank/knowledge-points', {
      params: { subjectType },
    })
  },

  /**
   * 获取统计信息
   */
  getStatistics() {
    return requestClient.get('/api/question-bank/statistics')
  },

  /**
   * AI 智能出题
   */
  aiGenerate(data: AiGenerateRequest) {
    return requestClient.post<AiGenerateResult>('/api/question-bank/ai-generate', data)
  },

  /**
   * 获取指定知识点的题目
   */
  queryByKnowledgePoint(knowledgePointId: string) {
    return requestClient.get<QuestionVO[]>('/api/question-bank/by-knowledge-point', {
      params: { knowledgePointId },
    })
  },

  /**
   * 上传题目图片
   */
  uploadQuestionImage(formData: FormData) {
    return requestClient.post<{ url: string, filename: string }>('/api/question-bank/upload-image', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    })
  },

  /**
   * 删除题目图片
   */
  deleteQuestionImage(imageUrl: string) {
    return requestClient.delete('/api/question-bank/delete-image', {
      params: { imageUrl },
    })
  },
}

