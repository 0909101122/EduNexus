import { http } from '@/utils'
import type { LoginParams, LoginResult, User } from '@/types'

/**
 * User API
 */
export const userApi = {
  /**
   * Login
   */
  login(data: LoginParams) {
    return http.post<LoginResult>('/api/auth/login', data)
  },

  /**
   * Logout
   */
  logout() {
    return http.post('/api/auth/logout')
  },

  /**
   * Get user info
   */
  getUserInfo() {
    return http.get<User>('/api/auth/user/info')
  },

  /**
   * Update user info
   */
  updateUserInfo(data: Partial<User>) {
    return http.put<User>('/api/user/info', data)
  },

  /**
   * Change password
   */
  changePassword(data: { oldPassword: string; newPassword: string }) {
    return http.post('/api/user/change-password', data)
  },

  /**
   * Upload avatar
   */
  uploadAvatar(file: File) {
    const formData = new FormData()
    formData.append('file', file)
    return http.upload<{ url: string }>('/api/user/avatar', formData)
  }
}

