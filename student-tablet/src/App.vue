<template>
  <!-- 🆕 统一平板端界面：使用新UI系统 -->
  <div id="app" class="app-layout">
    <div class="bg-mesh"></div>

    <Sidebar v-if="showSidebar" />

    <main class="main">
      <header class="header">
        <h1 class="page-title">{{ $route.meta.title }}</h1>
        <div class="coins">
          <i class="fas fa-coins" style="color: #f1c40f;"></i> {{ userStore.coins }}
        </div>
      </header>

      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup lang="ts">
import { onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAppStore } from './store'
import { useUserStore } from '@/store'
import Sidebar from '@/components/Sidebar.vue'

const appStore = useAppStore()
const userStore = useUserStore()
const route = useRoute()

// 在登录页隐藏侧边栏（可扩展为使用 route.meta.hideSidebar ）
const showSidebar = computed(() => route.path !== '/login')

onMounted(() => {
  appStore.init()
})
</script>

<style lang="scss">
// 🆕 统一平板端界面样式
.app-layout {
  display: flex;
  width: 100vw;
  height: 100vh;
  overflow: hidden;
}

.bg-mesh {
  position: absolute;
  width: 100%;
  height: 100%;
  z-index: -1;
  background: radial-gradient(circle at 10% 20%, rgb(239, 246, 249) 0%, rgb(206, 239, 253) 90%);
}

.main {
  flex: 1;
  padding: 30px 40px;
  overflow: hidden;
  position: relative;
  display: flex;
  flex-direction: column;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 25px;
  flex-shrink: 0;
}

.page-title {
  font-size: 24px;
  font-weight: 800;
  color: var(--text-main);
}

.coins {
  padding: 10px 20px;
  background: white;
  border-radius: 20px;
  font-weight: bold;
  font-size: 14px;
}

// 路由过渡动画
.fade-enter-active, .fade-leave-active {
  transition: opacity 0.3s ease;
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>

