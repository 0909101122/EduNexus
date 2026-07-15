import { requestClient } from '#/api/request';

/**
 * 更新个人信息请求参数
 */
export interface UpdateProfileParams {
  realName?: string;
  email?: string;
  phone?: string;
  gender?: string;
}

/**
 * 修改密码请求参数
 */
export interface ChangePasswordParams {
  oldPassword: string;
  newPassword: string;
  confirmPassword: string;
}

/**
 * 更新个人信息
 */
export async function updateProfileApi(data: UpdateProfileParams) {
  return requestClient.put<any>('/api/teacher/auth/profile', data);
}

/**
 * 修改密码
 */
export async function changePasswordApi(data: ChangePasswordParams) {
  return requestClient.post<void>('/api/teacher/auth/change-password', data);
}
