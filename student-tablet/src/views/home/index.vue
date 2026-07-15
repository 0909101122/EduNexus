<template>
  <div class="page-container page-container--with-tabbar">
    <div class="home-header">
      <div class="user-info">
        <van-image
          round
          width="60"
          height="60"
          :src="userInfo?.avatar || defaultAvatar"
        />
        <div class="user-text">
          <div class="user-name">{{ userInfo?.realName || '未登录' }}</div>
          <div class="user-dept">{{ userInfo?.departmentName || '--' }}</div>
        </div>
      </div>
    </div>

    <div class="statistics-cards">
      <div class="stat-card" @click="router.push('/todo')">
        <div class="stat-number text-primary">{{ statistics.todoCount }}</div>
        <div class="stat-label">待办任务</div>
      </div>
      <div class="stat-card">
        <div class="stat-number text-warning">{{ statistics.processingCount }}</div>
        <div class="stat-label">处理中</div>
      </div>
      <div class="stat-card">
        <div class="stat-number text-success">{{ statistics.completedCount }}</div>
        <div class="stat-label">已完成</div>
      </div>
      <div class="stat-card">
        <div class="stat-number text-info">{{ statistics.todayProcessedCount }}</div>
        <div class="stat-label">今日处理</div>
      </div>
    </div>

    <div class="quick-actions">
      <div class="section-title">快捷操作</div>
      <div class="action-grid">
        <div class="action-item" @click="router.push('/todo')">
          <van-icon name="notes-o" size="24" color="#1890ff" />
          <span>待办任务</span>
        </div>
        <div class="action-item" @click="router.push('/process')">
          <van-icon name="orders-o" size="24" color="#52c41a" />
          <span>业务处理</span>
        </div>
        <div class="action-item">
          <van-icon name="bar-chart-o" size="24" color="#fa8c16" />
          <span>数据统计</span>
        </div>
        <div class="action-item">
          <van-icon name="search" size="24" color="#eb2f96" />
          <span>流程查询</span>
        </div>
      </div>
    </div>

    <div class="recent-tasks">
      <div class="section-title">最近任务</div>
      <van-empty v-if="recentTasks.length === 0" description="暂无数据" />
      <div v-else class="task-list">
        <div
          v-for="task in recentTasks"
          :key="task.id"
          class="task-item"
          @click="handleViewTask(task)"
        >
          <div class="task-header">
            <span class="task-title">{{ task.businessTitle }}</span>
            <span class="status-badge" :class="`status-badge--${task.businessType}`">
              {{ task.taskName }}
            </span>
          </div>
          <div class="task-info">
            <span>{{ task.businessCode }}</span>
            <span class="text-muted">{{ formatDate(task.taskCreateTime, 'MM-DD HH:mm') }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store'
import { taskApi } from '@/api'
import { formatDate } from '@/utils'
import type { TodoTask, StatisticsData } from '@/types'

const router = useRouter()
const userStore = useUserStore()

const userInfo = ref(userStore.userInfo)
const defaultAvatar = 'https://via.placeholder.com/80'

const statistics = ref<StatisticsData>({
  todoCount: 0,
  processingCount: 0,
  completedCount: 0,
  todayProcessedCount: 0
})

const recentTasks = ref<TodoTask[]>([])

const loadStatistics = async () => {
  try {
    const data = await taskApi.getStatistics()
    statistics.value = data
  } catch (error) {
    console.error('Load statistics error:', error)
  }
}

const loadRecentTasks = async () => {
  try {
    const data = await taskApi.getTodoList({ pageNum: 1, pageSize: 5 })
    recentTasks.value = data.list
  } catch (error) {
    console.error('Load recent tasks error:', error)
  }
}

const handleViewTask = (task: TodoTask) => {
  router.push(`/business/detail/${task.businessId}`)
}

onMounted(() => {
  loadStatistics()
  loadRecentTasks()
})
</script>

<style lang="scss" scoped>
.home-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
  color: #fff;

  .user-info {
    display: flex;
    align-items: center;
    gap: 12px;

    .user-text {
      flex: 1;

      .user-name {
        font-size: 18px;
        font-weight: bold;
        margin-bottom: 4px;
      }

      .user-dept {
        font-size: 12px;
        opacity: 0.9;
      }
    }
  }
}

.statistics-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  padding: 16px;
  margin-top: -30px;

  .stat-card {
    background: #fff;
    border-radius: 8px;
    padding: 16px 8px;
    text-align: center;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);

    .stat-number {
      font-size: 24px;
      font-weight: bold;
      margin-bottom: 4px;
    }

    .stat-label {
      font-size: 12px;
      color: #666;
    }
  }
}

.quick-actions,
.recent-tasks {
  padding: 0 16px;
  margin-top: 16px;

  .section-title {
    font-size: 16px;
    font-weight: bold;
    margin-bottom: 12px;
  }
}

.action-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;

  .action-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    padding: 16px 8px;
    background: #fff;
    border-radius: 8px;
    cursor: pointer;
    transition: transform 0.2s;

    &:active {
      transform: scale(0.95);
    }

    span {
      font-size: 12px;
      color: #666;
    }
  }
}

.task-list {
  .task-item {
    background: #fff;
    border-radius: 8px;
    padding: 12px;
    margin-bottom: 10px;
    cursor: pointer;

    .task-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 8px;

      .task-title {
        flex: 1;
        font-weight: 500;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }

    .task-info {
      display: flex;
      justify-content: space-between;
      font-size: 12px;
      color: #999;
    }
  }
}
</style>

