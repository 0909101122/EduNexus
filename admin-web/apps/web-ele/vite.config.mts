import { defineConfig } from '@vben/vite-config';

import ElementPlus from 'unplugin-element-plus/vite';

export default defineConfig(async () => {
  return {
    application: {},
    vite: {
      plugins: [
        ElementPlus({
          format: 'esm',
        }),
      ],
      server: {
        proxy: {
          '/api': {
            changeOrigin: true,
            rewrite: (path) => path,
            target: 'http://localhost:8080',
            ws: true,
          },
          '/uploads': {
            changeOrigin: true,
            target: 'http://localhost:8080',
            rewrite: (path) => path,
          },
        },
      },
    },
  };
});
