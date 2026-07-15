import request from '@/utils/request'
import type { User } from '@/types'

export interface ParentInfo {
  parentId: string
  parentName?: string
  phone?: string
  relationType: 'FATHER' | 'MOTHER'
  bindTime?: string
}

export interface StudentBindCode {
  bindCode: string
  qrCodeContent: string
  expireTime: string
  remainingSeconds: number
}

/**
 * 生成学生绑定码（5分钟有效）
 */
export function generateStudentBindCode(): Promise<StudentBindCode> {
  return request({
    url: '/api/student/bind-code/generate',
    method: 'POST'
  })
}

/**
 * 获取当前有效绑定码
 */
export function getCurrentStudentBindCode(): Promise<StudentBindCode | null> {
  return request({
    url: '/api/student/bind-code/current',
    method: 'GET'
  })
}

/**
 * 学生端获取已绑定家长列表
 */
export function getStudentParents(): Promise<ParentInfo[]> {
  return request({
    url: '/api/student/parents',
    method: 'GET'
  })
}


