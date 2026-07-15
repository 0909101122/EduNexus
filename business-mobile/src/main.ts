import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import pinia from './store'

// Vant
import 'vant/lib/index.css'

// Vant Touch Emulator (for desktop browser touch simulation)
import '@vant/touch-emulator'

// Global styles
import './assets/styles/global.scss'

// VConsole for debugging
if (import.meta.env.VITE_ENABLE_VCONSOLE === 'true' && import.meta.env.DEV) {
  import('vconsole').then((module) => {
    new module.default()
  })
}

const app = createApp(App)

app.use(router)
app.use(pinia)

app.mount('#app')

