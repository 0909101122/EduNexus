import type { UserInfo } from '@vben/types';

import { requestClient } from '#/api/request';

/**
 * 获取用户信息
 */
export async function getUserInfoApi() {
  // 开发模式：直接返回 mock 数据
  return {
    id: '1',
    username: 'test',
    realName: '测试用户',
    userType: 'BUSINESS',
    homePath: '/',
  } as UserInfo;
}
