import { http } from '@/utils'
import type { TodoTask, PageParams, PageData, StatisticsData } from '@/types'

/**
 * Task API
 */
export const taskApi = {
  /**
   * Get todo task list
   */
  getTodoList(params: PageParams & { priority?: number; keyword?: string }) {
    return http.get<PageData<TodoTask>>('/api/task/todo', { params })
  },

  /**
   * Get processing task list
   */
  getProcessingList(params: PageParams) {
    return http.get<PageData<TodoTask>>('/api/task/processing', { params })
  },

  /**
   * Get completed task list
   */
  getCompletedList(params: PageParams & { startDate?: string; endDate?: string }) {
    return http.get<PageData<TodoTask>>('/api/task/completed', { params })
  },

  /**
   * Get task statistics
   */
  getStatistics() {
    return http.get<StatisticsData>('/api/task/statistics')
  },

  /**
   * Claim task
   */
  claim(taskId: string) {
    return http.post(`/api/task/${taskId}/claim`)
  },

  /**
   * Complete task
   */
  complete(taskId: string, data: { variables?: Record<string, any>; comment?: string }) {
    return http.post(`/api/task/${taskId}/complete`, data)
  }
}

