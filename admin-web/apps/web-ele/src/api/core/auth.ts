import { baseRequestClient, requestClient } from '#/api/request';

export namespace AuthApi {
  /** 登录接口参数 */
  export interface LoginParams {
    password?: string;
    username?: string;
  }

  /** 登录接口返回值 */
  export interface LoginResult {
    accessToken: string;
  }

  export interface RefreshTokenResult {
    data: string;
    status: number;
  }
}

/**
 * 登录
 */
export async function loginApi(data: AuthApi.LoginParams) {
  // 统一走后端 /api 前缀，匹配 AuthController @RequestMapping(\"/api/auth\")
  return requestClient.post<AuthApi.LoginResult>('/api/auth/login', data);
}

/**
 * 刷新accessToken
 */
export async function refreshTokenApi() {
  return 'mock-token' as any;
}

/**
 * 退出登录
 */
export async function logoutApi() {
  // 开发模式：不调用真实 API
}

/**
 * 获取用户权限码
 */
export async function getAccessCodesApi() {
  return [] as string[];
}
