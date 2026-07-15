import { requestClient } from '#/api/request';

export interface SubjectVO {
  id: string;
  name: string;
  code: string;
  sortOrder: number;
}

/**
 * 获取所有科目列表
 */
export async function getAllSubjectsApi() {
  return requestClient.get<SubjectVO[]>('/api/subjects/list');
}
