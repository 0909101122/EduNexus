import request from '@/utils/request'
import type { User } from '@/types'

export interface UpdateProfileParams {
  grade?: string
  textbook?: string
  semester?: string
  realName?: string
  avatar?: string
}

/**
 * 获取当前学生信息
 */
export function getStudentProfile(): Promise<User> {
  return request({
    url: '/student/profile',
    method: 'GET'
  })
}

/**
 * 更新学生个人信息
 */
export function updateStudentProfile(data: UpdateProfileParams): Promise<User> {
  return request({
    url: '/student/profile',
    method: 'PUT',
    data
  })
}

