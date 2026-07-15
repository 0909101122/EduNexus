// @ts-ignore - 忽略类型冲突
import vue from '@vitejs/plugin-vue';
import ElementPlus from 'unplugin-element-plus/vite';
import { defineConfig, loadEnv } from 'vite';

// https://vitejs.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');

  return {
      plugins: [
    // @ts-ignore - 忽略Vue插件类型问题
    vue({
      script: {
        defineModel: true,
      },
    }),
        ElementPlus({
          format: 'esm',
      // 只在包含Element Plus组件的文件中启用自动导入
      include: ['**/src/views/**/*.vue', '**/src/components/**/*.vue'],
      // 排除packages目录下的文件，这些通常不需要Element Plus
      exclude: ['**/packages/**'],
        }),
      ],
      server: {
    host: '0.0.0.0',
    port: 3005,
    open: true,
    // 允许所有 Host 访问（包含 nps 穿透域名等）
    // Vite 5: allowedHosts 为 true 表示不做 host 校验
    allowedHosts: true,
        proxy: {
          // 🆕 教师端专用代理，指向本地后端开发服务器
          '/api/teacher': {
            target: env.VITE_API_BASE_URL || 'http://localhost:8080',
            changeOrigin: true,
            rewrite: (path) => path,
          },
          '/api': {
            target: env.VITE_API_BASE_URL || 'http://localhost:8080',
            changeOrigin: true,
            rewrite: (path) => path.replace(/^\/api/, ''),
          },
          '/uploads': {
            target: env.VITE_API_BASE_URL || 'http://localhost:8080',
            changeOrigin: true,
            rewrite: (path) => path,
          },
        },
      },
}});
