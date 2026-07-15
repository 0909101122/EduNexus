import { http } from '@/utils'
import type { BusinessItem, BusinessDetail, PageParams, PageData } from '@/types'

/**
 * Business API
 */
export const businessApi = {
  /**
   * Get business list
   */
  getList(params: PageParams & { status?: string; keyword?: string }) {
    return http.get<PageData<BusinessItem>>('/api/business/list', { params })
  },

  /**
   * Get business detail
   */
  getDetail(id: string) {
    return http.get<BusinessDetail>(`/api/business/${id}`)
  },

  /**
   * Accept business
   */
  accept(id: string, data: { remark?: string }) {
    return http.post(`/api/business/${id}/accept`, data)
  },

  /**
   * Process business
   */
  process(id: string, data: { taskId: string; approved: boolean; comment?: string; formData?: any }) {
    return http.post(`/api/business/${id}/process`, data)
  },

  /**
   * Complete business
   */
  complete(id: string, data: { result: any; remark?: string }) {
    return http.post(`/api/business/${id}/complete`, data)
  },

  /**
   * Transfer business
   */
  transfer(id: string, data: { targetUserId: string; reason: string }) {
    return http.post(`/api/business/${id}/transfer`, data)
  },

  /**
   * Upload attachment
   */
  uploadFile(businessId: string, file: File) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('businessId', businessId)
    return http.upload<{ id: string; url: string }>('/api/business/upload', formData)
  },

  /**
   * Add comment
   */
  addComment(id: string, data: { content: string }) {
    return http.post(`/api/business/${id}/comment`, data)
  }
}

