<template>
  <div class="conversion-progress">
    <!-- 进度条 -->
    <van-progress
      :percentage="progress"
      :show-pivot="true"
      :color="getProgressColor()"
      stroke-width="8"
    />

    <!-- 状态信息 -->
    <div class="progress-info">
      <div class="status">
        <span v-if="status === 'RUNNING'" class="badge running">
          ⏳ 处理中
        </span>
        <span v-else-if="status === 'COMPLETED'" class="badge completed">
          ✅ 完成
        </span>
        <span v-else-if="status === 'FAILED'" class="badge failed">
          ❌ 失败
        </span>
      </div>

      <div class="message">{{ message }}</div>

      <div class="elapsed-time">
        耗时: {{ formatTime(elapsedSeconds) }}
      </div>
    </div>

    <!-- 任务列表 -->
    <div v-if="showTaskList" class="task-list">
      <div class="task-item" v-for="task in runningTasks" :key="task.taskId">
        <div class="task-header">
          <span class="task-id">任务 ID: {{ task.taskId.substring(0, 8) }}...</span>
          <span class="task-progress">{{ task.progressPercentage }}%</span>
        </div>
        <van-progress
          :percentage="task.progressPercentage"
          :color="getProgressColor(task.progressPercentage)"
          stroke-width="6"
        />
        <div class="task-message">{{ task.message }}</div>
      </div>
    </div>

    <!-- 错误信息 -->
    <van-notice-bar
      v-if="error"
      type="warning"
      closeable
    >
      ❌ {{ error }}
    </van-notice-bar>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'

interface Task {
  taskId: string
  status: string
  progressPercentage: number
  message: string
  elapsedSeconds: number
}

interface Props {
  progress?: number
  status?: string
  message?: string
  elapsedSeconds?: number
  error?: string | null
  showTaskList?: boolean
  runningTasks?: Task[]
}

const props = withDefaults(defineProps<Props>(), {
  progress: 0,
  status: 'RUNNING',
  message: '处理中...',
  elapsedSeconds: 0,
  error: null,
  showTaskList: false,
  runningTasks: () => []
})

const progress = ref(props.progress)
const status = ref(props.status)
const message = ref(props.message)
const elapsedSeconds = ref(props.elapsedSeconds)
const error = ref(props.error)
const showTaskList = ref(props.showTaskList)
const runningTasks = ref(props.runningTasks)

/**
 * 根据进度获取对应的颜色
 */
const getProgressColor = (p?: number): string => {
  const percentage = p ?? progress.value

  if (status.value === 'COMPLETED') {
    return '#07c160'  // 绿色（成功）
  }
  if (status.value === 'FAILED') {
    return '#f85149'  // 红色（失败）
  }

  // 根据进度调整颜色
  if (percentage < 33) {
    return '#0084f4'  // 蓝色（开始）
  } else if (percentage < 66) {
    return '#ff9800'  // 橙色（进行中）
  } else {
    return '#4caf50'  // 绿色（快完成）
  }
}

/**
 * 格式化时间
 */
const formatTime = (seconds: number): string => {
  if (seconds < 60) {
    return `${seconds}s`
  }
  const minutes = Math.floor(seconds / 60)
  const secs = seconds % 60
  return `${minutes}m ${secs}s`
}

// 侦听属性更新
watch(() => props.progress, (newVal) => {
  progress.value = newVal
})

watch(() => props.status, (newVal) => {
  status.value = newVal
})

watch(() => props.message, (newVal) => {
  message.value = newVal
})

watch(() => props.elapsedSeconds, (newVal) => {
  elapsedSeconds.value = newVal
})

watch(() => props.error, (newVal) => {
  error.value = newVal
})

watch(() => props.runningTasks, (newVal) => {
  runningTasks.value = newVal
})
</script>

<style scoped lang="scss">
.conversion-progress {
  padding: 16px;
  background: var(--vscode-bg);
  border-radius: 8px;

  .progress-info {
    margin-top: 16px;

    .status {
      display: flex;
      align-items: center;
      margin-bottom: 8px;

      .badge {
        padding: 4px 12px;
        border-radius: 12px;
        font-size: 12px;
        font-weight: 600;

        &.running {
          background: rgba(0, 132, 244, 0.2);
          color: #0084f4;
        }

        &.completed {
          background: rgba(7, 193, 96, 0.2);
          color: #07c160;
        }

        &.failed {
          background: rgba(248, 81, 73, 0.2);
          color: #f85149;
        }
      }
    }

    .message {
      font-size: 14px;
      color: var(--vscode-fg-muted);
      margin-bottom: 8px;
      min-height: 20px;
    }

    .elapsed-time {
      font-size: 12px;
      color: var(--vscode-fg-muted);
    }
  }

  .task-list {
    margin-top: 16px;
    border-top: 1px solid var(--vscode-border);
    padding-top: 16px;

    .task-item {
      margin-bottom: 16px;
      padding: 12px;
      background: var(--vscode-bg-lighter);
      border-radius: 6px;

      .task-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 8px;

        .task-id {
          font-size: 12px;
          color: var(--vscode-fg-muted);
          font-family: 'Courier New', monospace;
        }

        .task-progress {
          font-size: 12px;
          font-weight: 600;
          color: var(--vscode-accent);
        }
      }

      .task-message {
        font-size: 12px;
        color: var(--vscode-fg-muted);
        margin-top: 8px;
      }
    }
  }
}
</style>
