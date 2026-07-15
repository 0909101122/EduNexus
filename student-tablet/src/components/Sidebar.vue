<template>
  <nav class="sidebar">
    <div class="brand"><i class="fas fa-cube"></i> &nbsp;MathMaster</div>

    <div class="nav-group">
      <router-link to="/dashboard" class="nav-item" active-class="active">
        <i class="fas fa-th-large"></i> 工作台
      </router-link>
      <router-link to="/chapter" class="nav-item" active-class="active">
        <i class="fas fa-book"></i> 同步章节
      </router-link>
      <router-link to="/review" class="nav-item" active-class="active">
        <i class="fas fa-history"></i> 复习中心
      </router-link>
      <router-link to="/exams" class="nav-item" active-class="active">
        <i class="fas fa-file-signature"></i> 全真模拟
      </router-link>
      <router-link to="/challenge" class="nav-item" active-class="active">
        <i class="fas fa-route"></i> 闯关模式
      </router-link>
      <router-link to="/arena" class="nav-item" active-class="active">
        <i class="fas fa-gamepad"></i> 竞技场
      </router-link>
      <router-link to="/settings" class="nav-item" active-class="active">
        <i class="fas fa-cog"></i> 账号设置
      </router-link>
    </div>

    <router-link to="/profile" class="user-area" active-class="active-user">
      <!-- 绑定 Store 中的头像 -->
      <div class="user-avatar-3d" :style="{ backgroundImage: `url(${userStore.avatarUrl})` }"></div>
      <div class="user-info">
        <div style="font-weight: bold; font-size: 14px;">{{ userStore.name }}</div>
        <div style="font-size: 10px; color: var(--accent);">形象中心 ></div>
      </div>
    </router-link>
  </nav>
</template>

<script setup>
import { useUserStore } from '@/store';
const userStore = useUserStore();
</script>

<style scoped>
.sidebar {
  width: var(--sidebar-w);
  background: rgba(255,255,255,0.9);
  backdrop-filter: blur(20px);
  display: flex; flex-direction: column;
  padding: 30px 20px;
  border-right: 1px solid white;
  z-index: 50;
}
.brand { font-size: 24px; font-weight: 900; color: var(--primary); margin-bottom: 40px; display: flex; align-items: center; gap: 10px; }

.nav-group { flex: 1; display: flex; flex-direction: column; gap: 8px; }

/* router-link 会渲染为 a 标签，我们要去除下划线 */
.nav-item {
  display: flex; align-items: center; gap: 15px; padding: 14px 20px; border-radius: 16px;
  color: var(--text-light); cursor: pointer; transition: 0.3s; font-weight: 600; text-decoration: none;
}
.nav-item:hover { background: white; color: var(--primary); }
.nav-item.active { background: var(--primary); color: white; box-shadow: 0 8px 20px rgba(108, 92, 231, 0.3); }

.user-area {
  margin-top: auto; background: white; border-radius: 20px; padding: 15px;
  display: flex; align-items: center; gap: 15px; cursor: pointer; transition: 0.3s;
  border: 2px solid transparent; box-shadow: 0 5px 15px rgba(0,0,0,0.05); text-decoration: none; color: var(--text-main);
}
.user-area:hover { border-color: var(--primary); transform: translateY(-3px); }
.user-avatar-3d {
  width: 50px; height: 50px; background-color: #eee; border-radius: 50%;
  background-size: cover; border: 2px solid var(--accent);
}
</style>
