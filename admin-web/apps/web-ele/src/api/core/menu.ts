import type { RouteRecordStringComponent } from '@vben/types';

import { requestClient } from '#/api/request';

/**
 * 获取用户所有菜单
 */
export async function getAllMenusApi() {
  // 开发模式：直接返回空数组
  return [] as RouteRecordStringComponent[];
}
