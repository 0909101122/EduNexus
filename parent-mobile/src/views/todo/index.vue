 <template>
  <div class="page-container page-container--with-tabbar">
    <van-nav-bar title="待办任务" fixed />
    
    <div class="todo-content">
      <van-tabs v-model:active="activeTab" @change="handleTabChange">
        <van-tab title="待办" name="todo"></van-tab>
        <van-tab title="处理中" name="processing"></van-tab>
        <van-tab title="已完成" name="completed"></van-tab>
      </van-tabs>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <van-list
          v-model:loading="loading"
          :finished="finished"
          finished-text="没有更多了"
          @load="loadMore"
        >
          <div v-if="list.length === 0" class="empty-wrapper">
            <van-empty description="暂无数据" />
          </div>
          
          <div v-else class="task-list">
            <div
              v-for="task in list"
              :key="task.id"
              class="task-card"
              @click="handleViewTask(task)"
            >
              <div class="task-header">
                <span class="task-code">{{ task.businessCode }}</span>
                <span class="task-time text-muted">{{ formatRelativeTime(task.taskCreateTime) }}</span>
              </div>
              
              <div class="task-title">{{ task.businessTitle }}</div>
              
              <div class="task-footer">
                <span class="task-type">{{ task.businessType }}</span>
                <span class="task-step">{{ task.taskName }}</span>
              </div>
              
              <div v-if="task.taskDueDate" class="task-deadline">
                <van-icon name="clock-o" size="12" color="#f5222d" />
                <span class="text-danger">截止：{{ formatDate(task.taskDueDate, 'MM-DD HH:mm') }}</span>
              </div>
            </div>
          </div>
        </van-list>
      </van-pull-refresh>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { taskApi } from '@/api'
import { formatDate, formatRelativeTime } from '@/utils'
import type { TodoTask } from '@/types'

const router = useRouter()

const activeTab = ref('todo')
const refreshing = ref(false)
const loading = ref(false)
const finished = ref(false)
const page = ref(1)
const pageSize = 20
const list = ref<TodoTask[]>([])

const loadData = async (isRefresh = false) => {
  if (isRefresh) {
    page.value = 1
    finished.value = false
  }

  try {
    loading.value = true
    
    let apiMethod = taskApi.getTodoList
    if (activeTab.value === 'processing') {
      apiMethod = taskApi.getProcessingList
    } else if (activeTab.value === 'completed') {
      apiMethod = taskApi.getCompletedList
    }

    const data = await apiMethod({ pageNum: page.value, pageSize })
    const pages = typeof (data as any).pages === 'number' ? (data as any).pages : Math.ceil((((data as any).total || 0) as number) / pageSize)
    if (isRefresh) {
      list.value = data.list
    } else {
      list.value.push(...data.list)
    }
    finished.value = pages === 0 || page.value >= pages || data.list.length < pageSize
    page.value++
  } catch (error) {
    console.error('Load data error:', error)
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const handleTabChange = () => {
  list.value = []
  loadData(true)
}

const onRefresh = () => {
  loadData(true)
}

const loadMore = () => {
  loadData()
}

const handleViewTask = (task: TodoTask) => {
  router.push(`/business/detail/${task.businessId}`)
}

onMounted(() => {
  loadData(true)
})
</script>

<style lang="scss" scoped>
.todo-content {
  margin-top: 46px;
  padding: 0 12px;

  .empty-wrapper {
    padding: 40px 0;
  }
}

.task-list {
  .task-card {
    background: #fff;
    border-radius: 8px;
    padding: 12px;
    margin-bottom: 10px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
    cursor: pointer;
    transition: transform 0.2s;

    &:active {
      transform: scale(0.98);
    }

    .task-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 8px;

      .task-code {
        font-size: 12px;
        color: #1890ff;
        font-weight: 500;
      }

      .task-time {
        font-size: 12px;
      }
    }

    .task-title {
      font-size: 15px;
      font-weight: 500;
      margin-bottom: 8px;
      line-height: 1.4;
    }

    .task-footer {
      display: flex;
      gap: 8px;
      font-size: 12px;

      .task-type {
        padding: 2px 8px;
        background: #f0f5ff;
        color: #1890ff;
        border-radius: 4px;
      }

      .task-step {
        padding: 2px 8px;
        background: #fff7e6;
        color: #fa8c16;
        border-radius: 4px;
      }
    }

    .task-deadline {
      display: flex;
      align-items: center;
      gap: 4px;
      margin-top: 8px;
      padding-top: 8px;
      border-top: 1px solid #f0f0f0;
      font-size: 12px;
    }
  }
}
</style>

