<template>
  <div class="student-home">
    <!-- 顶部标题和学科选择 -->
    <van-nav-bar title="学生端功能测试" fixed placeholder>
      <template #right>
        <van-dropdown-menu>
          <van-dropdown-item
            v-model="selectedSubject"
            :options="subjectOptions"
            @change="handleSubjectChange"
          />
        </van-dropdown-menu>
      </template>
    </van-nav-bar>

    <!-- 功能模块方块 -->
    <div class="page-container--with-tabbar">
      <!-- 未实现学科提示 -->
      <van-empty
        v-if="!currentFunctionList.length"
        description="该学科功能正在开发中"
        image="network"
      />

      <!-- 功能模块网格 -->
      <div v-else class="function-grid">
        <div
          v-for="item in currentFunctionList"
          :key="item.path"
          class="function-card"
          :class="{ 'function-card--disabled': item.disabled }"
          @click="handleClick(item)"
        >
          <div class="function-icon">{{ item.icon }}</div>
          <div class="function-title">{{ item.title }}</div>
          <div class="function-desc">{{ item.desc }}</div>
          <div v-if="item.disabled" class="function-tag">开发中</div>
              </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'

const router = useRouter()

// 学科类型
type SubjectType = 'math' | 'chinese' | 'english'

// 当前选择的学科
const selectedSubject = ref<SubjectType>('math')

// 学科选项
const subjectOptions = [
  { text: '数学', value: 'math' },
  { text: '语文', value: 'chinese' },
  { text: '英语', value: 'english' }
]

// 功能模块接口
interface FunctionItem {
  title: string
  desc: string
  icon: string
  path: string
  query?: Record<string, any>
  disabled?: boolean
}

// 数学功能模块列表
const mathFunctions: FunctionItem[] = [
  {
    title: '智能推荐模式',
    desc: '实时调控难度，聚焦薄弱点',
    icon: '🧠',
    path: '/student/answer',
    query: { mode: 'smart-recommend', subject: 'math' }
  },
  {
    title: '同步章节模式',
    desc: '与教材章节一致',
    icon: '📚',
    path: '/student/sync-chapter',
    query: { subject: 'math' }
  },
  {
    title: '全真模拟模式',
    desc: '模拟考试结构',
    icon: '📝',
    path: '/student/simulation',
    query: { subject: 'math' }
  },
  {
    title: '错题/复习模式',
    desc: '针对性训练',
    icon: '❌',
    path: '/student/mistakes',
    query: { subject: 'math' }
  },
  {
    title: '竞技 PK 模式',
    desc: '1v1 或小组对战',
    icon: '⚔️',
    path: '/student/pk',
    query: { subject: 'math' },
    disabled: true
  },
  {
    title: '闯关模式',
    desc: '知识大陆式闯关',
    icon: '🎮',
    path: '/student/challenge-map',
    query: { subject: 'math' }
  },
  {
    title: '每日一练模式',
    desc: '碎片化练习',
    icon: '📅',
    path: '/student/daily-practice',
    query: { subject: 'math' }
  },
  {
    title: '学习统计',
    desc: '查看学习数据',
    icon: '📊',
    path: '/student/statistics',
    query: { subject: 'math' }
  },
  {
    title: '学习路径',
    desc: '查看学习路径',
    icon: '🗺️',
    path: '/student/learning-path',
    query: { subject: 'math' }
  },
  {
    title: '成就中心',
    desc: '查看成就',
    icon: '🏆',
    path: '/student/achievements',
    query: { subject: 'math' },
    disabled: true
  },
  {
    title: '复习计划',
    desc: '查看复习计划',
    icon: '📋',
    path: '/student/review-plan',
    query: { subject: 'math' },
    disabled: true
  },
  {
    title: '学习洞察',
    desc: '查看学习分析',
    icon: '💡',
    path: '/student/learning-insights',
    query: { subject: 'math' }
  },
  {
    title: 'Markdown 测试',
    desc: '测试公式渲染',
    icon: '🧪',
    path: '/student/vditor-test',
    query: {}
  },
  {
    title: '个人信息',
    desc: '查看个人资料',
    icon: '👤',
    path: '/student/profile',
    query: {}
  }
]

// 语文功能模块列表（暂未实现）
const chineseFunctions: FunctionItem[] = [
  {
    title: '文本理解模式',
    desc: '文章精读、主旨概括',
    icon: '📖',
    path: '/student/answer',
    query: { mode: 'text-comprehension', subject: 'chinese' },
    disabled: true
  },
  {
    title: '文化积累模式',
    desc: '诗词名句、文学常识',
    icon: '📜',
    path: '/student/answer',
    query: { mode: 'culture-accumulation', subject: 'chinese' },
    disabled: true
  },
  {
    title: '作文工坊模式',
    desc: '题目解构、AI 批改',
    icon: '✍️',
    path: '/student/essay-workshop',
    query: { subject: 'chinese' },
    disabled: true
  },
  {
    title: '同步章节模式',
    desc: '匹配教材篇目',
    icon: '📚',
    path: '/student/sync-chapter',
    query: { subject: 'chinese' },
    disabled: true
  },
  {
    title: '每日一练模式',
    desc: '字词、名句打卡',
    icon: '📅',
    path: '/student/daily-practice',
    query: { subject: 'chinese' }
  },
  {
    title: '错题/复习模式',
    desc: '针对性训练',
    icon: '❌',
    path: '/student/mistakes',
    query: { subject: 'chinese' },
    disabled: true
  }
]

// 英语功能模块列表（暂未实现）
const englishFunctions: FunctionItem[] = [
  {
    title: '听力/口语互动模式',
    desc: '听写、跟读评分',
    icon: '🎧',
    path: '/student/answer',
    query: { mode: 'listening-speaking', subject: 'english' },
    disabled: true
  },
  {
    title: '卡片式单词记忆',
    desc: '翻转卡片记忆',
    icon: '🃏',
    path: '/student/vocabulary',
    query: { subject: 'english' },
    disabled: true
  },
  {
    title: '词汇语法模式',
    desc: '词根词缀闯关',
    icon: '🔤',
    path: '/student/answer',
    query: { mode: 'vocabulary-grammar', subject: 'english' },
    disabled: true
  },
  {
    title: '阅读理解模式',
    desc: '短篇文章阅读',
    icon: '📄',
    path: '/student/answer',
    query: { mode: 'reading-comprehension', subject: 'english' },
    disabled: true
  },
  {
    title: '同步章节模式',
    desc: '与教材单元同步',
    icon: '📚',
    path: '/student/sync-chapter',
    query: { subject: 'english' },
    disabled: true
  },
  {
    title: '每日一练模式',
    desc: '听-说-读-写组合',
    icon: '📅',
    path: '/student/daily-practice',
    query: { subject: 'english' }
  },
  {
    title: '错题/复习模式',
    desc: '针对性训练',
    icon: '❌',
    path: '/student/mistakes',
    query: { subject: 'english' },
    disabled: true
  }
]

// 根据选择的学科获取功能列表
const currentFunctionList = computed(() => {
  switch (selectedSubject.value) {
    case 'math':
      return mathFunctions
    case 'chinese':
      return chineseFunctions
    case 'english':
      return englishFunctions
    default:
      return []
  }
})

// 学科切换
const handleSubjectChange = (value: SubjectType) => {
  selectedSubject.value = value
  // 可以在这里添加其他逻辑，比如保存到本地存储
}

// 点击功能卡片
const handleClick = (item: FunctionItem) => {
  if (item.disabled) {
    showToast('该功能正在开发中')
    return
  }

  try {
    router.push({
      path: item.path,
      query: item.query
    })
  } catch (error) {
    console.error('导航失败:', error)
    showToast('页面跳转失败')
  }
}
</script>

<style lang="scss" scoped>
.student-home {
  height: 100vh;
  background: #f5f5f5;
  display: flex;
  flex-direction: column;
  overflow: hidden; // 保持外层不滚动
}

:deep(.van-nav-bar__right) {
  padding-right: 16px;
}

:deep(.van-dropdown-menu) {
  background: transparent;
  box-shadow: none;
}

:deep(.van-dropdown-item) {
  position: relative;
}

.page-container--with-tabbar {
  flex: 1;
  height: 0; // 关键：配合 flex: 1 触发滚动
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
  padding-bottom: 80px; // 为底部 tabbar 留出空间
}

.function-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  padding: 16px;
  // 移除 min-height，让内容自然撑开，触发滚动
}

.function-card {
  position: relative;
  background: white;
  border-radius: 8px;
  padding: 20px;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid #e0e0e0;

  &:active:not(.function-card--disabled) {
    transform: scale(0.95);
    background: #f0f0f0;
  }

  &--disabled {
    opacity: 0.6;
    cursor: not-allowed;
    background: #fafafa;
  }

  .function-icon {
    font-size: 40px;
    margin-bottom: 12px;
  }

  .function-title {
    font-size: 16px;
    font-weight: 500;
    color: #333;
    margin-bottom: 8px;
  }

  .function-desc {
    font-size: 12px;
    color: #999;
  }

  .function-tag {
    position: absolute;
    top: 8px;
    right: 8px;
    padding: 2px 8px;
    background: #ff9800;
    color: white;
    font-size: 10px;
    border-radius: 10px;
  }
}
</style>
