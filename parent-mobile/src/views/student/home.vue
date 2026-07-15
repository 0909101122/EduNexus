<template>
  <div class="student-home">
    <!-- 头部个人信息 -->
    <div class="header-card">
      <div class="user-info">
        <van-image
          round
          width="60"
          height="60"
          :src="userInfo?.avatar || 'https://img01.yzcdn.cn/vant/cat.jpeg'"
        />
        <div class="info-content">
          <h2 class="user-name">{{ userInfo?.realName }}</h2>
          <div class="user-meta">
            <van-tag type="primary" size="medium">{{ userInfo?.grade }}</van-tag>
            <span class="gender">{{ userInfo?.gender === 'M' ? '男' : '女' }}</span>
          </div>
        </div>
      </div>
      <van-icon name="setting-o" class="setting-icon" @click="goToSettings" />
    </div>

    <!-- 功能菜单 -->
    <div class="menu-grid">
      <div class="menu-item" @click="showToast('功能开发中')">
        <van-icon name="records" class="menu-icon" color="#667eea" />
        <span class="menu-label">我的成绩</span>
      </div>
      <div class="menu-item" @click="showToast('功能开发中')">
        <van-icon name="todo-list-o" class="menu-icon" color="#f59e0b" />
        <span class="menu-label">我的作业</span>
      </div>
      <div class="menu-item" @click="showToast('功能开发中')">
        <van-icon name="calendar-o" class="menu-icon" color="#10b981" />
        <span class="menu-label">课程表</span>
      </div>
      <div class="menu-item" @click="showToast('功能开发中')">
        <van-icon name="medal-o" class="menu-icon" color="#ef4444" />
        <span class="menu-label">荣誉奖励</span>
      </div>
    </div>

    <!-- 个人信息卡片 -->
    <van-cell-group title="个人信息" inset class="info-card">
      <van-cell title="姓名" :value="userInfo?.realName" />
      <van-cell title="年级" :value="userInfo?.grade" />
      <van-cell title="性别" :value="userInfo?.gender === 'M' ? '男' : '女'" />
      <van-cell 
        title="出生日期" 
        :value="userInfo?.birthDate ? formatDate(userInfo.birthDate) : '-'" 
      />
      <van-cell title="手机号" :value="userInfo?.phone || '-'" />
    </van-cell-group>

    <!-- 退出登录 -->
    <div class="logout-section">
      <van-button 
        type="danger" 
        block 
        round 
        @click="handleLogout"
        class="logout-btn"
      >
        退出登录
      </van-button>
    </div>

    <!-- 底部导航 -->
    <TabBar active="home" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import { useUserStore } from '@/store'
import TabBar from '@/components/TabBar/index.vue'

const router = useRouter()
const userStore = useUserStore()

const userInfo = computed(() => userStore.userInfo)

const formatDate = (date: string) => {
  return new Date(date).toLocaleDateString('zh-CN')
}

const goToSettings = () => {
  router.push('/user/settings')
}

const handleLogout = () => {
  showConfirmDialog({
    title: '提示',
    message: '确定要退出登录吗？',
  })
    .then(async () => {
      await userStore.logout()
      showToast({
        message: '退出成功',
        type: 'success'
      })
      router.replace('/login')
    })
    .catch(() => {
      // 取消退出
    })
}
</script>

<style lang="scss" scoped>
.student-home {
  min-height: 100vh;
  background: #f5f7fa;
  padding-bottom: 60px;
}

.header-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 24px 20px;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;

  .user-info {
    display: flex;
    gap: 16px;

    .info-content {
      color: #fff;

      .user-name {
        font-size: 20px;
        font-weight: bold;
        margin: 0 0 8px 0;
      }

      .user-meta {
        display: flex;
        align-items: center;
        gap: 8px;

        .gender {
          font-size: 14px;
          opacity: 0.9;
        }
      }
    }
  }

  .setting-icon {
    font-size: 24px;
    color: #fff;
    cursor: pointer;
  }
}

.menu-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  padding: 20px;
  background: #fff;
  margin: -20px 16px 16px;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);

  .menu-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    padding: 12px 8px;
    cursor: pointer;
    transition: all 0.3s ease;

    &:active {
      transform: scale(0.95);
    }

    .menu-icon {
      font-size: 28px;
    }

    .menu-label {
      font-size: 13px;
      color: #646566;
    }
  }
}

.info-card {
  margin: 16px;

  :deep(.van-cell) {
    padding: 14px 16px;
  }
}

.logout-section {
  margin: 24px 16px 80px;

  .logout-btn {
    height: 44px;
    font-size: 15px;
  }
}
</style>

