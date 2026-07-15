import { createApp } from 'vue'
import App from './App.vue'
import router from './router/index'
import { createPinia } from 'pinia'

// Vant
import 'vant/lib/index.css'

// Vant Touch Emulator (for desktop browser touch simulation)
import '@vant/touch-emulator'

// Global styles
import './assets/styles/global.scss'
import './assets/styles/tablet.scss'

// 新样式覆盖（配色 / 毛玻璃等）
import './assets/main.css'

// VConsole for debugging
if (import.meta.env.VITE_ENABLE_VCONSOLE === 'true' && import.meta.env.DEV) {
  import('vconsole').then((module) => {
    new module.default()
  })
}

const app = createApp(App)
const pinia = createPinia()

app.use(router)
app.use(pinia)

app.mount('#app')

