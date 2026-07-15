import { requestClient } from '#/api/request';

/**
 * 学校接口
 */

export interface SchoolVO {
  id: string;
  name: string;
  code: string;
  address?: string;
  contactPhone?: string;
}

/**
 * 获取所有学校列表
 */
export async function getAllSchoolsApi() {
  return requestClient.get<SchoolVO[]>('/api/schools/list');
}
