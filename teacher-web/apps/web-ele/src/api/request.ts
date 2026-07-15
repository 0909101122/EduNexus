/**
 * 该文件可自行根据业务逻辑进行调整
 */
import type { RequestClientOptions } from '@vben/request';

import { useAppConfig } from '@vben/hooks';
import { preferences } from '@vben/preferences';
import {
  authenticateResponseInterceptor,
  defaultResponseInterceptor,
  errorMessageResponseInterceptor,
  RequestClient,
} from '@vben/request';
import { useAccessStore } from '@vben/stores';

import { ElMessage } from 'element-plus';

import { useAuthStore } from '#/store';

import { refreshTokenApi } from './core';

const { apiURL } = useAppConfig(import.meta.env, import.meta.env.PROD);

// 如果 apiURL 是 /api 或未设置，使用开发服务器代理路径（通过Vite代理）
// 注意：baseURL设置为空字符串，让API调用包含完整的路径
const finalApiURL = apiURL && apiURL !== '/api' ? apiURL : '';

function createRequestClient(baseURL: string, options?: RequestClientOptions) {
  const client = new RequestClient({
    ...options,
    baseURL,
    timeout: 60_000, // 设置超时时间为 60 秒（AI 出题可能需要较长时间）
  });

  /**
   * 重新认证逻辑
   */
  async function doReAuthenticate() {
    console.warn('❌ Token 过期或无效，准备跳转到登录页');

    try {
      const accessStore = useAccessStore();
      const authStore = useAuthStore();

      // 清除 Token
      accessStore.setAccessToken(null);

      // 显示提示消息
      ElMessage.warning('登录已过期，请重新登录');

      console.log('🔄 正在执行 logout...');

      // 强制跳转到登录页（不等待 logout API 调用完成）
      if (
        preferences.app.loginExpiredMode === 'modal' &&
        accessStore.isAccessChecked
      ) {
        accessStore.setLoginExpired(true);
      } else {
        // 使用 setTimeout 确保异步执行，避免阻塞当前请求
        setTimeout(async () => {
          try {
            await authStore.logout();
            console.log('✅ Logout 成功');
          } catch (error) {
            console.error(
              '❌ Logout 失败，使用 window.location 强制跳转:',
              error,
            );
            // 如果 logout 失败，直接使用 window.location 跳转
            window.location.href = '/auth/login';
          }
        }, 100);
      }
    } catch (error) {
      console.error('❌ doReAuthenticate 执行失败，强制跳转:', error);
      // 最后的兜底方案
      window.location.href = '/auth/login';
    }
  }

  /**
   * 刷新token逻辑
   */
  async function doRefreshToken() {
    const accessStore = useAccessStore();
    const resp = await refreshTokenApi();
    const newToken = resp.data;
    accessStore.setAccessToken(newToken);
    return newToken;
  }

  function formatToken(token: null | string) {
    return token ? `Bearer ${token}` : null;
  }

  // 请求头处理
  client.addRequestInterceptor({
    fulfilled: async (config) => {
      const accessStore = useAccessStore();

      config.headers.Authorization = formatToken(accessStore.accessToken);
      config.headers['Accept-Language'] = preferences.app.locale;
      return config;
    },
  });

  // 处理返回的响应数据格式
  client.addResponseInterceptor(
    defaultResponseInterceptor({
      codeField: 'code',
      dataField: 'data',
      successCode: 0,
    }),
  );

  // token过期的处理
  client.addResponseInterceptor(
    authenticateResponseInterceptor({
      client,
      doReAuthenticate,
      doRefreshToken,
      enableRefreshToken: preferences.app.enableRefreshToken,
      formatToken,
    }),
  );

  // 通用的错误处理,如果没有进入上面的错误处理逻辑，就会进入这里
  client.addResponseInterceptor(
    errorMessageResponseInterceptor((msg: string, error) => {
      // 这里可以根据业务进行定制,你可以拿到 error 内的信息进行定制化处理，根据不同的 code 做不同的提示，而不是直接使用 message.error 提示 msg
      // 当前mock接口返回的错误字段是 error 或者 message
      const responseData = error?.response?.data ?? {};
      const errorMessage = responseData?.error ?? responseData?.message ?? '';
      // 如果没有错误信息，则会根据状态码进行提示
      ElMessage.error(errorMessage || msg);
    }),
  );

  return client;
}

export const requestClient = createRequestClient(finalApiURL, {
  responseReturn: 'data',
});

export const baseRequestClient = new RequestClient({ baseURL: finalApiURL });
