<template>
  <div class="text-home-page">
    <!-- 🆕 新桌面端界面 - 完全独立于原有样式 -->

    <header class="desktop-header">
      <h1 class="page-title">🎨 新桌面端学习界面</h1>
      <p class="subtitle">完全不受原有移动端样式影响</p>
    </header>

    <main class="desktop-main">
      <div class="welcome-card">
        <h2>欢迎来到新界面！</h2>
        <p>这个界面使用完全独立的样式系统，不受全局移动端样式影响。</p>

        <div class="feature-list">
          <div class="feature-item">
            <div class="feature-icon">🎯</div>
            <div>
              <h3>样式隔离</h3>
              <p>不受 Vant/global.scss/tablet.scss 影响</p>
            </div>
          </div>

          <div class="feature-item">
            <div class="feature-icon">📱</div>
            <div>
              <h3>桌面优先</h3>
              <p>专为桌面/平板优化的交互体验</p>
            </div>
          </div>

          <div class="feature-item">
            <div class="feature-icon">🔄</div>
            <div>
              <h3>渐进移植</h3>
              <p>逐步将原有功能移植到新界面</p>
            </div>
          </div>
        </div>
      </div>

      <div class="action-buttons">
        <button class="primary-btn" @click="goToDashboard">
          进入工作台
        </button>
        <button class="secondary-btn" @click="goBackToMobile">
          返回移动端
        </button>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

const goToDashboard = () => {
  // 暂时跳转到移动端页面，后续会创建桌面端页面
  router.push('/student/home')
}

const goBackToMobile = () => {
  router.push('/student/home')
}
</script>

<style scoped>
/* 🆕 完全独立的桌面端样式系统 */

/* 根容器 */
.text-home-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, sans-serif;
}

/* 头部 */
.desktop-header {
  padding: 2rem;
  text-align: center;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
}

.page-title {
  font-size: 2.5rem;
  font-weight: 700;
  margin-bottom: 0.5rem;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.subtitle {
  font-size: 1.2rem;
  opacity: 0.9;
  margin: 0;
}

/* 主内容区 */
.desktop-main {
  max-width: 1200px;
  margin: 0 auto;
  padding: 3rem 2rem;
  display: flex;
  flex-direction: column;
  gap: 3rem;
}

/* 欢迎卡片 */
.welcome-card {
  background: rgba(255, 255, 255, 0.95);
  color: #2d3748;
  border-radius: 24px;
  padding: 3rem;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.1);
  text-align: center;
}

.welcome-card h2 {
  font-size: 2rem;
  font-weight: 600;
  margin-bottom: 1rem;
  color: #1a202c;
}

.welcome-card p {
  font-size: 1.1rem;
  color: #4a5568;
  margin-bottom: 2rem;
  line-height: 1.6;
}

/* 功能列表 */
.feature-list {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 2rem;
  margin-top: 2rem;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 1.5rem;
  background: #f7fafc;
  border-radius: 16px;
  border: 1px solid #e2e8f0;
}

.feature-icon {
  font-size: 2rem;
  width: 60px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea, #764ba2);
  border-radius: 12px;
  color: white;
}

.feature-item h3 {
  font-size: 1.2rem;
  font-weight: 600;
  margin-bottom: 0.25rem;
  color: #2d3748;
}

.feature-item p {
  color: #718096;
  margin: 0;
  font-size: 0.9rem;
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  gap: 1rem;
  justify-content: center;
  flex-wrap: wrap;
}

.primary-btn, .secondary-btn {
  padding: 1rem 2rem;
  border-radius: 12px;
  font-size: 1rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  border: none;
  min-width: 160px;
}

.primary-btn {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
}

.primary-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(102, 126, 234, 0.6);
}

.secondary-btn {
  background: rgba(255, 255, 255, 0.9);
  color: #4a5568;
  border: 2px solid #e2e8f0;
}

.secondary-btn:hover {
  background: white;
  border-color: #667eea;
  color: #667eea;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .desktop-main {
    padding: 2rem 1rem;
  }

  .welcome-card {
    padding: 2rem 1.5rem;
  }

  .feature-list {
    grid-template-columns: 1fr;
  }

  .action-buttons {
    flex-direction: column;
    align-items: center;
  }

  .primary-btn, .secondary-btn {
    width: 100%;
    max-width: 300px;
  }
}
</style>
