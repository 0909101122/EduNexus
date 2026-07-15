import { http } from '@/utils'

export interface ParentNewsItem {
  id: string
  title: string
  subTitle?: string
  keywords?: string
  author: string
  coverImage?: string
  category: string
  content: string
  isTop: boolean
  publishStatus: string
  publishTime?: string
  viewCount: number
  createdTime?: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

/**
 * 家长端获取资讯列表（不含置顶）
 */
export function getParentNews(
  pageNum = 1,
  pageSize = 10,
  category?: string,
  includeTop = false
) {
  return http.get<PageResult<ParentNewsItem>>('/api/parent/news', {
    params: { pageNum, pageSize, category, includeTop }
  })
}

/**
 * 家长端获取首页轮播资讯（置顶）
 */
export function getParentNewsCarousel(limit = 5) {
  return http.get<ParentNewsItem[]>('/api/parent/news/carousel', {
    params: { limit }
  })
}

/**
 * 家长端获取资讯详情
 */
export function getParentNewsDetail(id: string) {
  return http.get<ParentNewsItem>(`/api/parent/news/${id}`)
}


