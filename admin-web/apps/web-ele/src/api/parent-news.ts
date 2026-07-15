import { requestClient } from '#/api/request';

export type ParentNewsCategory = 'EDUCATION_POLICY' | 'GROWTH_MENTAL' | 'LEARNING_METHOD';
export type ParentNewsStatus = 'DRAFT' | 'PUBLISHED' | 'OFFLINE';

export interface ParentNewsItem {
  id: string;
  title: string;
  subTitle?: string;
  keywords?: string;
  author: string;
  coverImage?: string;
  category: ParentNewsCategory | string;
  content: string;
  isTop: boolean;
  publishStatus: ParentNewsStatus | string;
  publishTime?: string;
  viewCount: number;
  createdTime?: string;
}

export interface ParentNewsPageQuery {
  current?: number;
  size?: number;
  title?: string;
  category?: string;
  publishStatus?: string;
}

export interface PageResult<T> {
  records: T[];
  total: number;
  current: number;
  size: number;
}

export interface ParentNewsForm {
  id?: string;
  title: string;
  subTitle?: string;
  keywords?: string;
  author: string;
  coverImage?: string;
  category: ParentNewsCategory | string;
  content: string;
  isTop: boolean;
}

export const parentNewsApi = {
  // 后台分页查询
  page(query: ParentNewsPageQuery) {
    return requestClient.get<PageResult<ParentNewsItem>>('/api/teaching/parent-news/page', {
      params: query,
    });
  },

  // 获取详情
  getDetail(id: string) {
    return requestClient.get<ParentNewsItem>(`/api/teaching/parent-news/${id}`);
  },

  // 创建资讯（草稿）
  create(data: Omit<ParentNewsForm, 'id'>) {
    return requestClient.post<ParentNewsItem>('/api/teaching/parent-news', data);
  },

  // 更新资讯
  update(id: string, data: Omit<ParentNewsForm, 'id'>) {
    return requestClient.put<ParentNewsItem>(`/api/teaching/parent-news/${id}`, data);
  },

  // 删除资讯（逻辑删除）
  remove(id: string) {
    return requestClient.delete<void>(`/api/teaching/parent-news/${id}`);
  },

  // 更新发布状态
  updateStatus(id: string, publishStatus: ParentNewsStatus) {
    return requestClient.request<void>(`/api/teaching/parent-news/${id}/status`, {
      method: 'PATCH',
      data: {
        publishStatus,
      },
    });
  },

  // 更新置顶状态
  updateTop(id: string, isTop: boolean) {
    return requestClient.request<void>(`/api/teaching/parent-news/${id}/top`, {
      method: 'PATCH',
      data: {
        isTop,
      },
    });
  },

  // 上传资讯图片（封面或正文粘贴）
  uploadImage(formData: FormData) {
    return requestClient.post<{ url: string; filename: string }>(
      '/api/teaching/parent-news/upload-image',
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      },
    );
  },
};


