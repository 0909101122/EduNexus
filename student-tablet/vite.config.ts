import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'
import Components from 'unplugin-vue-components/vite'
import AutoImport from 'unplugin-auto-import/vite'
import { VantResolver } from '@vant/auto-import-resolver'
import compression from 'vite-plugin-compression'
import { visualizer } from 'rollup-plugin-visualizer'

// https://vitejs.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  
  return {
    plugins: [
      vue(),
      // Auto import Vue APIs
      AutoImport({
        imports: [
          'vue',
          'vue-router',
          'pinia',
          '@vueuse/core'
        ],
        dts: 'src/types/auto-imports.d.ts',
        eslintrc: {
          enabled: true
        }
      }),
      // Auto import Vant components
      Components({
        resolvers: [VantResolver()],
        dts: 'src/types/components.d.ts'
      }),
      // Gzip compression
      compression({
        verbose: true,
        disable: false,
        threshold: 10240,
        algorithm: 'gzip',
        ext: '.gz'
      }),
      // Bundle analyzer
      visualizer({
        open: false,
        gzipSize: true,
        brotliSize: true
      })
    ],
    resolve: {
      alias: {
        '@': resolve(__dirname, 'src'),
        '~': resolve(__dirname, 'src')
      }
    },
    css: {
      preprocessorOptions: {
      scss: {
        additionalData: `@use "@/assets/styles/variables.scss" as *;`,
        javascriptEnabled: true,
        api: 'modern-compiler'
      }
      },
      postcss: {
        plugins: []
      }
    },
    server: {
      host: '0.0.0.0',
      port: 3002,
      open: true,
      // 允许所有 Host 访问（包含 nps 穿透域名等）
      // Vite 5: allowedHosts 为 true 表示不做 host 校验
      allowedHosts: true,
      proxy: {
        '/api': {
          target: env.VITE_API_BASE_URL || 'http://localhost:8080',
          changeOrigin: true,
          // 不重写路径，保持 /api 前缀，因为后端路径包含 /api
          // rewrite: (path) => path.replace(/^\/api/, '')
        },
        // 🆕 代理 /uploads 路径到后端服务器
        '/uploads': {
          target: env.VITE_API_BASE_URL || 'http://localhost:8080',
          changeOrigin: true,
          rewrite: (path) => path
        }
      }
    },
    build: {
      outDir: 'dist',
      assetsDir: 'assets',
      sourcemap: false,
      minify: 'terser',
      terserOptions: {
        compress: {
          drop_console: true,
          drop_debugger: true
        }
      },
      rollupOptions: {
        output: {
          chunkFileNames: 'js/[name]-[hash].js',
          entryFileNames: 'js/[name]-[hash].js',
          assetFileNames: '[ext]/[name]-[hash].[ext]',
          manualChunks(id) {
            if (id.includes('node_modules')) {
              if (id.includes('vant')) {
                return 'vant'
              }
              if (id.includes('echarts')) {
                return 'echarts'
              }
              return 'vendor'
            }
          }
        }
      },
      chunkSizeWarningLimit: 2000
    }
  }
})

