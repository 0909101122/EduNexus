<template>
  <div class="parent-home">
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
            <van-tag type="success" size="medium">家长</van-tag>
            <span class="phone">{{ userInfo?.phone }}</span>
          </div>
        </div>
      </div>
      <van-icon name="setting-o" class="setting-icon" @click="goToSettings" />
    </div>

    <!-- 关联学生列表 -->
    <div class="students-section">
      <div class="section-title">
        <span>我的孩子</span>
        <van-button 
          type="primary" 
          size="small" 
          plain 
          @click="showToast('功能开发中')"
        >
          添加学生
        </van-button>
      </div>

      <div class="student-cards">
        <div 
          v-for="student in mockStudents" 
          :key="student.id"
          class="student-card"
          @click="viewStudentDetail(student)"
        >
          <div class="student-info">
            <van-icon name="friends" class="student-icon" />
            <div class="student-content">
              <h3 class="student-name">{{ student.name }}</h3>
              <div class="student-meta">
                <van-tag size="small">{{ student.grade }}</van-tag>
                <span class="relation">{{ student.relation }}</span>
              </div>
            </div>
          </div>
          <van-icon name="arrow" color="#c8c9cc" />
        </div>

        <van-empty 
          v-if="mockStudents.length === 0"
          description="暂无关联学生"
          image="search"
        />
      </div>
    </div>

    <!-- 功能菜单 -->
    <van-cell-group title="快捷功能" inset class="menu-section">
      <van-cell 
        title="学生成绩" 
        icon="records" 
        is-link 
        @click="showToast('功能开发中')"
      />
      <van-cell 
        title="作业情况" 
        icon="todo-list-o" 
        is-link 
        @click="showToast('功能开发中')"
      />
      <van-cell 
        title="课程表" 
        icon="calendar-o" 
        is-link 
        @click="showToast('功能开发中')"
      />
      <van-cell 
        title="班级通知" 
        icon="bell" 
        is-link 
        @click="showToast('功能开发中')"
      />
      <van-cell 
        title="教师沟通" 
        icon="chat-o" 
        is-link 
        @click="showToast('功能开发中')"
      />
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
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import { useUserStore } from '@/store'
import TabBar from '@/components/TabBar/index.vue'

const router = useRouter()
const userStore = useUserStore()

const userInfo = computed(() => userStore.userInfo)

// Mock 数据 - 实际应该从后端API获取
const mockStudents = ref([
  {
    id: 1,
    name: '张小明',
    grade: '一年级',
    relation: '父亲',
    isPrimary: true
  }
])

const viewStudentDetail = (student: any) => {
  showToast(`查看 ${student.name} 的详细信息`)
  // 实际应该跳转到学生详情页
  // router.push(`/parent/student/${student.id}`)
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
.parent-home {
  min-height: 100vh;
  background: #f5f7fa;
  padding-bottom: 60px;
}

.header-card {
  background: linear-gradient(135deg, #10b981 0%, #059669 100%);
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

        .phone {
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

.students-section {
  padding: 20px;

  .section-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    font-size: 16px;
    font-weight: 500;
    color: #323233;
  }

  .student-cards {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .student-card {
      background: #fff;
      border-radius: 12px;
      padding: 16px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
      cursor: pointer;
      transition: all 0.3s ease;

      &:active {
        transform: scale(0.98);
      }

      .student-info {
        display: flex;
        gap: 12px;
        align-items: center;

        .student-icon {
          font-size: 36px;
          color: #667eea;
        }

        .student-content {
          .student-name {
            font-size: 16px;
            font-weight: 500;
            margin: 0 0 6px 0;
            color: #323233;
          }

          .student-meta {
            display: flex;
            align-items: center;
            gap: 8px;

            .relation {
              font-size: 13px;
              color: #969799;
            }
          }
        }
      }
    }
  }
}

.menu-section {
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

