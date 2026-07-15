<template>
  <div class="knowledge-statistics-page">
    <van-nav-bar title="知识点掌握统计" fixed placeholder>
      <template #right>
        <van-button size="small" type="primary" @click="changeSubject">
          {{ currentSubject }}
        </van-button>
      </template>
    </van-nav-bar>

    <!-- 加载状态 -->
    <van-loading v-if="loading" class="loading-center" size="32px">
      加载中...
    </van-loading>

    <!-- 错误状态 -->
    <van-empty v-else-if="error" description="加载失败，请重试">
      <van-button round type="primary" @click="loadData">刷新</van-button>
    </van-empty>

    <!-- 主内容 -->
    <div v-else class="statistics-scroll">
      <div class="statistics-content">
        
        <!-- 📊 总览卡片 -->
        <div class="overview-section">
          <div class="overview-cards">
            <div class="overview-card mastered" @click="filterByCategory('mastered')">
              <div class="card-icon">✅</div>
              <div class="card-value">{{ overview.masteredCount }}</div>
              <div class="card-label">已掌握</div>
              <div class="card-progress">
                <van-progress 
                  :percentage="getMasteredPercentage" 
                  stroke-width="4" 
                  color="#07c160" 
                  track-color="#e5e5e5"
                />
              </div>
            </div>

            <div class="overview-card learning" @click="filterByCategory('learning')">
              <div class="card-icon">📚</div>
              <div class="card-value">{{ overview.learningCount }}</div>
              <div class="card-label">学习中</div>
              <div class="card-progress">
                <van-progress 
                  :percentage="getLearningPercentage" 
                  stroke-width="4" 
                  color="#1989fa" 
                  track-color="#e5e5e5"
                />
              </div>
            </div>

            <div class="overview-card weak" @click="filterByCategory('weak')">
              <div class="card-icon">⚠️</div>
              <div class="card-value">{{ overview.weakCount }}</div>
              <div class="card-label">薄弱点</div>
              <div class="card-progress">
                <van-progress 
                  :percentage="getWeakPercentage" 
                  stroke-width="4" 
                  color="#ff976a" 
                  track-color="#e5e5e5"
                />
              </div>
            </div>

            <div class="overview-card untouched" @click="filterByCategory('untouched')">
              <div class="card-icon">🆕</div>
              <div class="card-value">{{ overview.untouchedCount }}</div>
              <div class="card-label">未接触</div>
              <div class="card-progress">
                <van-progress 
                  :percentage="getUntouchedPercentage" 
                  stroke-width="4" 
                  color="#c8c9cc" 
                  track-color="#e5e5e5"
                />
              </div>
            </div>
          </div>

          <!-- 平均掌握度 -->
          <div class="average-mastery">
            <div class="average-label">平均掌握度</div>
            <div class="average-value">{{ averageMasteryFormatted }}%</div>
          </div>

          <!-- 学生信息 -->
          <div class="student-info">
            <van-tag type="primary" size="large">{{ userGrade }}</van-tag>
            <van-tag type="success" size="large">{{ currentSubject }}</van-tag>
          </div>
        </div>

        <!-- 🗺️ 知识地图可视化 -->
        <van-cell-group inset class="section-card">
          <div class="section-header">
            <span class="section-title">🗺️ 知识地图</span>
            <van-button size="mini" plain type="primary" @click="resetGraph">
              重置视图
            </van-button>
          </div>
          <div class="knowledge-map-container">
            <div ref="graphContainer" class="graph-canvas"></div>
            <!-- 图例 -->
            <div class="graph-legend">
              <div class="legend-item">
                <span class="legend-dot mastered"></span>
                <span class="legend-text">已掌握</span>
              </div>
              <div class="legend-item">
                <span class="legend-dot learning"></span>
                <span class="legend-text">学习中</span>
              </div>
              <div class="legend-item">
                <span class="legend-dot weak"></span>
                <span class="legend-text">薄弱</span>
              </div>
              <div class="legend-item">
                <span class="legend-dot untouched"></span>
                <span class="legend-text">未接触</span>
              </div>
            </div>
          </div>
        </van-cell-group>

        <!-- ⚠️ 薄弱知识点预警 -->
        <van-cell-group inset class="section-card">
          <div class="section-header">
            <span class="section-title">⚠️ 薄弱知识点预警</span>
            <van-tag type="danger" size="medium">{{ weakPoints.length }} 个</van-tag>
          </div>
          
          <van-empty v-if="weakPoints.length === 0" description="太棒了！暂无薄弱知识点" />
          
          <div v-else class="weak-points-list">
            <div 
              v-for="(point, index) in weakPoints" 
              :key="point.id"
              class="weak-point-item"
              @click="showWeakPointDetail(point)"
            >
              <div class="weak-point-rank">{{ index + 1 }}</div>
              <div class="weak-point-content">
                <div class="weak-point-name">{{ point.name }}</div>
                <div class="weak-point-meta">
                  <van-tag type="warning">掌握度 {{ point.masteryLevel }}%</van-tag>
                  <van-tag>练习 {{ point.practiceCount }} 次</van-tag>
                  <van-tag :type="point.prerequisitesMet ? 'success' : 'danger'">
                    前置{{ point.prerequisitesMet ? '✓' : '✗' }}
                  </van-tag>
                </div>
                <div class="weak-point-urgency">
                  <span class="urgency-label">紧急度</span>
                  <van-progress 
                    :percentage="point.urgency" 
                    :color="getUrgencyColor(point.urgency)"
                    stroke-width="6"
                  />
                </div>
              </div>
            </div>
          </div>
        </van-cell-group>

        <!-- 📅 学习行为热力图 -->
        <van-cell-group inset class="section-card">
          <div class="section-header">
            <span class="section-title">📅 本周学习情况</span>
            <span class="section-stats">学习 {{ learningBehavior.weeklyStudyDays }} 天</span>
          </div>
          
          <div class="learning-summary">
            <div class="summary-item">
              <div class="summary-value">{{ learningBehavior.weeklyCompletedQuestions }}</div>
              <div class="summary-label">完成题数</div>
            </div>
            <div class="summary-item">
              <div class="summary-value">{{ learningBehavior.weeklyTotalMinutes }}</div>
              <div class="summary-label">学习分钟</div>
            </div>
            <div class="summary-item">
              <div class="summary-value">{{ learningBehavior.averageDailyMinutes }}</div>
              <div class="summary-label">日均分钟</div>
            </div>
          </div>

          <!-- 热力图 -->
          <div class="heatmap-container">
            <div 
              v-for="day in learningBehavior.weeklyHeatmap" 
              :key="day.date"
              class="heatmap-day"
              :class="getHeatmapClass(day.completed)"
              @click="showDayDetail(day)"
            >
              <div class="heatmap-day-label">{{ formatDayLabel(day.date) }}</div>
              <div class="heatmap-day-value">{{ day.completed }}</div>
            </div>
          </div>
        </van-cell-group>

        <!-- 🤖 AI学习建议（占位） -->
        <van-cell-group inset class="section-card ai-suggestions">
          <div class="section-header">
            <span class="section-title">🤖 AI学习建议</span>
            <van-tag type="primary" size="medium">即将推出</van-tag>
          </div>
          
          <!-- 骨架屏 -->
          <van-skeleton title :row="3" />
          
          <div class="ai-placeholder">
            <van-icon name="smile-o" size="48" color="#ccc" />
            <p>AI 正在分析你的学习数据...</p>
            <p>即将为你生成个性化学习建议</p>
          </div>
        </van-cell-group>

      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showDialog, ActionSheet } from 'vant'
import { useUserStore } from '@/store/modules/user'
import { getKnowledgeMasteryStatistics } from '@/api/statistics'
import type {
  OverviewData,
  KnowledgeMapData,
  WeakKnowledgePoint,
  LearningBehaviorData,
  DailyHeatmap
} from '@/api/statistics'
import { Graph } from '@antv/g6'

// 状态数据
const loading = ref(true)
const error = ref(false)

// 统计数据
const overview = ref<OverviewData>({
  masteredCount: 0,
  learningCount: 0,
  weakCount: 0,
  untouchedCount: 0,
  totalKnowledgePoints: 0,
  averageMasteryLevel: 0
})

const knowledgeMap = ref<KnowledgeMapData>({
  nodes: [],
  edges: []
})

const weakPoints = ref<WeakKnowledgePoint[]>([])

const learningBehavior = ref<LearningBehaviorData>({
  weeklyStudyDays: 0,
  weeklyTotalMinutes: 0,
  weeklyCompletedQuestions: 0,
  averageDailyMinutes: 0,
  weeklyHeatmap: []
})

// G6 图表实例
const graphContainer = ref<HTMLElement>()
let graph: Graph | null = null

// 计算属性
const averageMasteryFormatted = computed(() => {
  return overview.value.averageMasteryLevel.toFixed(1)
})

const getMasteredPercentage = computed(() => {
  const total = overview.value.totalKnowledgePoints
  return total > 0 ? Math.round((overview.value.masteredCount / total) * 100) : 0
})

const getLearningPercentage = computed(() => {
  const total = overview.value.totalKnowledgePoints
  return total > 0 ? Math.round((overview.value.learningCount / total) * 100) : 0
})

const getWeakPercentage = computed(() => {
  const total = overview.value.totalKnowledgePoints
  return total > 0 ? Math.round((overview.value.weakCount / total) * 100) : 0
})

const getUntouchedPercentage = computed(() => {
  const total = overview.value.totalKnowledgePoints
  return total > 0 ? Math.round((overview.value.untouchedCount / total) * 100) : 0
})

// Router
const router = useRouter()

// 用户信息
const userStore = useUserStore()
const studentId = computed(() => userStore.userInfo?.id || '')
const userGrade = computed(() => userStore.userInfo?.grade || '')

// 当前选择的学科
const currentSubject = ref<string>(localStorage.getItem('statistics_subject') || '数学')

// 学科列表（支持小学到初中）
const subjectOptions = [
  { label: '数学', value: '数学' },
  { label: '语文', value: '语文' },
  { label: '英语', value: '英语' },
  { label: '科学', value: '科学' },
]

// 切换学科
const changeSubject = () => {
  ActionSheet.show({
    actions: subjectOptions,
    title: '选择学科',
    onSelect: (action: any) => {
      currentSubject.value = action.value
      localStorage.setItem('statistics_subject', action.value)
      loadData()
    }
  })
}

// 加载数据
const loadData = async () => {
  loading.value = true
  error.value = false

  try {
    // 检查学生信息
    if (!studentId.value) {
      showToast('请先登录')
      error.value = true
      return
    }

    if (!userGrade.value) {
      showDialog({
        title: '提示',
        message: '请先在「我的」页面设置年级',
        confirmButtonText: '去设置',
      }).then(() => {
        router.push('/student/profile')
      })
      error.value = true
      return
    }

    // 动态获取学生数据
    const data = await getKnowledgeMasteryStatistics(
      studentId.value, 
      userGrade.value, 
      currentSubject.value
    )
    
    overview.value = data.overview
    knowledgeMap.value = data.knowledgeMap
    weakPoints.value = data.weakPoints
    learningBehavior.value = data.learningBehavior

    console.log('📊 统计数据加载成功:', data)

    // 渲染知识地图
    setTimeout(() => {
      renderKnowledgeMap()
    }, 300)

  } catch (err) {
    console.error('加载统计数据失败:', err)
    error.value = true
    showToast('加载数据失败')
  } finally {
    loading.value = false
  }
}

// 渲染知识地图（G6）
const renderKnowledgeMap = () => {
   console.log('🎨 开始渲染知识地图:', {
    hasContainer: !!graphContainer.value,
    nodeCount: knowledgeMap.value.nodes.length,
    edgeCount: knowledgeMap.value.edges.length
  })

  if (!graphContainer.value) {
    console.warn('⚠️ graphContainer 不存在，延迟渲染')
    // 使用 nextTick 确保 DOM 已渲染
    nextTick(() => {
      renderKnowledgeMap()
    })
    return
  }

  if (knowledgeMap.value.nodes.length === 0) {
    console.warn('⚠️ 没有知识点数据')
    return
  }

  // 销毁旧图表
  if (graph) {
    console.log('🗑️ 销毁旧图表')
    graph.destroy()
  }

  // 节点颜色映射
  const nodeColorMap = {
    mastered: '#07c160',
    learning: '#1989fa',
    weak: '#ff976a',
    untouched: '#c8c9cc'
  }

  // 转换数据格式
  const graphData = {
    nodes: knowledgeMap.value.nodes.map(node => ({
      id: node.id,
      data: {
        label: node.name,
        category: node.category,
        masteryLevel: node.masteryLevel,
        confidenceLevel: node.confidenceLevel,
        practiceCount: node.practiceCount,
      },
    })),
    edges: knowledgeMap.value.edges.map(edge => ({
      id: `${edge.source}-${edge.target}`,
      source: edge.source,
      target: edge.target,
    }))
  }

  console.log('📊 G6 数据格式:', {
    nodes: graphData.nodes.length,
    edges: graphData.edges.length,
    firstNode: graphData.nodes[0],
    firstEdge: graphData.edges[0]
  })

  try {
    // 创建图表
    graph = new Graph({
      container: graphContainer.value,
      width: graphContainer.value.offsetWidth,
      height: 400,
      data: graphData,
      layout: {
        type: 'force',
      },
    node: {
      style: {
        size: 30,
        fill: (d: any) => {
          const category = d.data?.category || 'untouched'
          return nodeColorMap[category as keyof typeof nodeColorMap]
        },
        stroke: '#fff',
        lineWidth: 2,
        labelText: (d: any) => d.data?.label || '',
        labelFontSize: 10,
      },
    },
    edge: {
      style: {
        stroke: '#ccc',
        lineWidth: 1,
        endArrow: true,
      },
    },
    behaviors: ['drag-canvas', 'zoom-canvas', 'drag-element'],
  })

    // 渲染并自适应视图
    try {
      // G6 v5 需要显式调用 render 才会真正渲染
      graph.render()
      graph.fitView()
    } catch (e) {
      console.warn('渲染视图时发生非致命错误:', e)
    }

    console.log('✅ G6 图表创建成功!')

    // 监听节点点击
    graph.on('node:click', (evt: any) => {
      const nodeId = evt.itemId || evt.target?.id
      const nodeData = knowledgeMap.value.nodes.find(n => n.id === nodeId)
      if (nodeData) {
        showNodeDetail(nodeData)
      }
    })
  } catch (error) {
    console.error('❌ G6 图表创建失败:', error)
    showToast('知识地图渲染失败')
  }
}

// 重置图表视图
const resetGraph = () => {
  if (graph) {
    try {
      graph.fitView()
      showToast('视图已重置')
    } catch (error) {
      console.error('重置视图失败:', error)
    }
  }
}

// 显示节点详情
const showNodeDetail = (node: any) => {
  showDialog({
    title: node.name,
    message: `
      掌握度：${node.masteryLevel}%
      置信度：${node.confidenceLevel}%
      练习次数：${node.practiceCount}
      分类：${getCategoryLabel(node.category)}
    `,
    confirmButtonText: '去练习',
    cancelButtonText: '关闭',
    showCancelButton: true,
  }).then(() => {
    // TODO: 跳转到练习页面
    showToast('功能开发中')
  })
}

// 获取分类标签
const getCategoryLabel = (category: string) => {
  const map: Record<string, string> = {
    mastered: '已掌握',
    learning: '学习中',
    weak: '薄弱',
    untouched: '未接触'
  }
  return map[category] || category
}

// 按分类筛选
const filterByCategory = (category: string) => {
  showToast(`筛选：${getCategoryLabel(category)}`)
  // TODO: 实现筛选逻辑
}

// 显示薄弱知识点详情
const showWeakPointDetail = (point: WeakKnowledgePoint) => {
  const prereqText = point.prerequisites.map(p => 
    `• ${p.name}：${p.masteryLevel}%`
  ).join('\n')

  showDialog({
    title: point.name,
    message: `
      掌握度：${point.masteryLevel}%
      紧急度：${point.urgency}/100
      练习次数：${point.practiceCount}
      最后练习：${point.lastPracticeTime || '未练习'}
      ${point.prerequisites.length > 0 ? '\n前置知识点：\n' + prereqText : ''}
    `,
    confirmButtonText: '立即练习',
    cancelButtonText: '关闭',
    showCancelButton: true,
  }).then(() => {
    showToast('功能开发中')
  })
}

// 获取紧急度颜色
const getUrgencyColor = (urgency: number) => {
  if (urgency >= 75) return '#ee0a24'
  if (urgency >= 50) return '#ff976a'
  return '#ffd21e'
}

// 获取热力图样式类
const getHeatmapClass = (completed: number) => {
  if (completed === 0) return 'level-0'
  if (completed < 5) return 'level-1'
  if (completed < 10) return 'level-2'
  if (completed < 20) return 'level-3'
  return 'level-4'
}

// 格式化日期标签
const formatDayLabel = (date: string) => {
  const weekDays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  const d = new Date(date)
  return weekDays[d.getDay()]
}

// 显示单天详情
const showDayDetail = (day: DailyHeatmap) => {
  showDialog({
    title: formatDayLabel(day.date),
    message: `
      日期：${day.date}
      完成题数：${day.completed}
      正确题数：${day.correct}
      学习时长：${day.minutes} 分钟
      正确率：${day.completed > 0 ? Math.round((day.correct / day.completed) * 100) : 0}%
    `,
  })
}

// 窗口大小改变
const handleResize = () => {
  if (graph && graphContainer.value) {
    try {
      // G6 v5的setSize接受width和height两个参数
      const width = graphContainer.value.offsetWidth
      const height = 400
      graph.setSize(width, height)
      graph.fitView()
    } catch (error) {
      console.error('调整图表大小失败:', error)
      // 如果调整失败，尝试重新渲染
      renderKnowledgeMap()
    }
  }
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (graph) {
    graph.destroy()
  }
})
</script>

<style lang="scss" scoped>
.knowledge-statistics-page {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  background: var(--van-background);
}

.loading-center {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}

.statistics-scroll {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  -webkit-overflow-scrolling: touch;
  padding-bottom: 60px;
}

.statistics-content {
  padding: 16px;
}

// 📊 总览卡片
.overview-section {
  margin-bottom: 16px;
}

.overview-cards {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-bottom: 16px;
}

.overview-card {
  background: white;
  border-radius: 12px;
  padding: 16px;
  text-align: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  cursor: pointer;
  transition: all 0.3s ease;

  &:active {
    transform: scale(0.98);
  }
}

.card-icon {
  font-size: 32px;
  margin-bottom: 8px;
}

.card-value {
  font-size: 28px;
  font-weight: bold;
  margin-bottom: 4px;

  .mastered & { color: #07c160; }
  .learning & { color: #1989fa; }
  .weak & { color: #ff976a; }
  .untouched & { color: #969799; }
}

.card-label {
  font-size: 13px;
  color: #646566;
  margin-bottom: 8px;
}

.card-progress {
  margin-top: 8px;
}

.average-mastery {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  padding: 20px;
  text-align: center;
  color: white;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.average-label {
  font-size: 14px;
  opacity: 0.9;
  margin-bottom: 8px;
}

.average-value {
  font-size: 36px;
  font-weight: bold;
}

.student-info {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 16px;
}

// 📦 区块卡片
.section-card {
  margin-bottom: 16px;
  
  :deep(.van-cell-group__title) {
    padding: 0;
  }
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid #ebedf0;
}

.section-title {
  font-size: 16px;
  font-weight: bold;
  color: #323233;
}

.section-stats {
  font-size: 13px;
  color: #969799;
}

// 🗺️ 知识地图
.knowledge-map-container {
  padding: 16px;
}

.graph-canvas {
  width: 100%;
  height: 400px;
  border-radius: 8px;
  overflow: hidden;
  background: #f7f8fa;
}

.graph-legend {
  display: flex;
  justify-content: space-around;
  padding: 12px 0;
  margin-top: 12px;
}

.legend-item {
  display: flex;
  align-items: center;
  font-size: 12px;
  color: #646566;
}

.legend-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  margin-right: 6px;

  &.mastered { background: #07c160; }
  &.learning { background: #1989fa; }
  &.weak { background: #ff976a; }
  &.untouched { background: #c8c9cc; }
}

// ⚠️ 薄弱知识点
.weak-points-list {
  padding: 8px 16px 16px;
}

.weak-point-item {
  display: flex;
  align-items: flex-start;
  padding: 12px;
  margin-bottom: 12px;
  background: #fff7e6;
  border-left: 4px solid #ff976a;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;

  &:active {
    background: #ffe7ba;
  }
}

.weak-point-rank {
  width: 24px;
  height: 24px;
  line-height: 24px;
  text-align: center;
  background: #ff976a;
  color: white;
  border-radius: 50%;
  font-size: 12px;
  font-weight: bold;
  margin-right: 12px;
  flex-shrink: 0;
}

.weak-point-content {
  flex: 1;
}

.weak-point-name {
  font-size: 15px;
  font-weight: bold;
  color: #323233;
  margin-bottom: 8px;
}

.weak-point-meta {
  display: flex;
  gap: 6px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.weak-point-urgency {
  display: flex;
  align-items: center;
  gap: 8px;
}

.urgency-label {
  font-size: 12px;
  color: #969799;
  flex-shrink: 0;
}

// 📅 学习行为
.learning-summary {
  display: flex;
  justify-content: space-around;
  padding: 16px;
  border-bottom: 1px solid #ebedf0;
}

.summary-item {
  text-align: center;
}

.summary-value {
  font-size: 24px;
  font-weight: bold;
  color: #1989fa;
  margin-bottom: 4px;
}

.summary-label {
  font-size: 12px;
  color: #646566;
}

.heatmap-container {
  display: flex;
  justify-content: space-between;
  padding: 16px;
  gap: 8px;
}

.heatmap-day {
  flex: 1;
  text-align: center;
  padding: 12px 4px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;

  &.level-0 { background: #f7f8fa; }
  &.level-1 { background: #c6e48b; }
  &.level-2 { background: #7bc96f; }
  &.level-3 { background: #239a3b; }
  &.level-4 { background: #196127; color: white; }

  &:active {
    transform: scale(0.95);
  }
}

.heatmap-day-label {
  font-size: 11px;
  margin-bottom: 4px;
}

.heatmap-day-value {
  font-size: 16px;
  font-weight: bold;
}

// 🤖 AI建议（占位）
.ai-suggestions {
  .ai-placeholder {
    text-align: center;
    padding: 24px;
    color: #969799;

    p {
      margin: 8px 0;
      font-size: 13px;
    }
  }
}

// 横屏适配
@media (orientation: landscape) {
  .overview-cards {
    grid-template-columns: repeat(4, 1fr);
  }

  .graph-canvas {
    height: 50vh;
  }
}
</style>

