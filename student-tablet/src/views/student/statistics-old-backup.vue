<template>
  <div class="statistics-page">
    <van-nav-bar title="学习统计" fixed placeholder />

    <!-- 滚动容器 -->
    <div class="statistics-scroll">
      <div class="statistics-content">
        <!-- 总体概览 -->
        <van-cell-group inset class="overview-card">
          <div class="overview-stats">
            <div class="stat-item">
              <div class="stat-value">{{ stats.totalQuestions }}</div>
              <div class="stat-label">已答题目</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ stats.correctRate }}%</div>
              <div class="stat-label">正确率</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ stats.totalTime }}</div>
              <div class="stat-label">累计时长(分)</div>
            </div>
          </div>
        </van-cell-group>

        <!-- 答题正确率 - 环形饼图 -->
        <van-cell-group inset class="chart-card">
          <van-cell title="答题正确率" />
          <div class="chart-container">
            <div ref="correctRateChartRef" class="chart" style="height: 300px;"></div>
          </div>
        </van-cell-group>

        <!-- 知识点分布 - 饼图 -->
        <van-cell-group inset class="chart-card">
          <van-cell title="知识点分布" />
          <div class="chart-container">
            <div ref="knowledgeChartRef" class="chart" style="height: 300px;"></div>
          </div>
        </van-cell-group>

        <!-- 答题趋势 - 折线图 -->
        <van-cell-group inset class="chart-card">
          <van-cell title="答题趋势（最近7天）" />
          <div class="chart-container">
            <div ref="trendChartRef" class="chart" style="height: 250px;"></div>
          </div>
        </van-cell-group>

        <!-- 题型分布 - 柱状图 -->
        <van-cell-group inset class="chart-card">
          <van-cell title="题型分布" />
          <div class="chart-container">
            <div ref="questionTypeChartRef" class="chart" style="height: 250px;"></div>
          </div>
        </van-cell-group>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { showToast } from 'vant'
import { getStudentStatistics } from '@/api/statistics'
import type { StudentStatistics } from '@/api/statistics'
import * as echarts from 'echarts/core'
import {
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent
} from 'echarts/components'
import { PieChart, LineChart, BarChart } from 'echarts/charts'
import { LabelLayout } from 'echarts/features'
import { CanvasRenderer } from 'echarts/renderers'

// 注册 ECharts 组件
echarts.use([
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent,
  PieChart,
  LineChart,
  BarChart,
  LabelLayout,
  CanvasRenderer
])

// 图表 DOM 引用
const correctRateChartRef = ref<HTMLElement>()
const knowledgeChartRef = ref<HTMLElement>()
const trendChartRef = ref<HTMLElement>()
const questionTypeChartRef = ref<HTMLElement>()

// 图表实例
let correctRateChart: echarts.ECharts | null = null
let knowledgeChart: echarts.ECharts | null = null
let trendChart: echarts.ECharts | null = null
let questionTypeChart: echarts.ECharts | null = null

// 统计数据
const statsData = ref<StudentStatistics | null>(null)

// 总体概览数据
const stats = computed(() => ({
  totalQuestions: statsData.value?.totalQuestions || 0,
  correctRate: Math.round((statsData.value?.correctRate || 0) * 10) / 10,
  totalTime: statsData.value?.totalTime || 0
}))

// 加载统计数据
const loadStatistics = async () => {
  try {
    const data = await getStudentStatistics()
    console.log('📊 统计数据:', data)
    statsData.value = data

    // 渲染图表
    renderCorrectRateChart()
    renderKnowledgeChart()
    renderTrendChart()
    renderQuestionTypeChart()
  } catch (error) {
    console.error('加载统计数据失败:', error)
    showToast('加载数据失败')
  }
}

// 渲染正确率饼图（环形）
const renderCorrectRateChart = () => {
  if (!correctRateChartRef.value || !statsData.value) return

  correctRateChart = echarts.init(correctRateChartRef.value)
  
  const correctCount = statsData.value.correctCount || 0
  const wrongCount = statsData.value.wrongCount || 0
  
  // 如果没有数据，显示空状态
  if (correctCount === 0 && wrongCount === 0) {
    const option = {
      title: {
        text: '暂无答题数据',
        left: 'center',
        top: 'center',
        textStyle: {
          color: '#999',
          fontSize: 14
        }
      }
    }
    correctRateChart.setOption(option)
    return
  }

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} 题 ({d}%)'
    },
    legend: {
      orient: 'vertical',
      right: '10%',
      top: 'center'
    },
    color: ['#07c160', '#ee0a24'],
    series: [
      {
        name: '答题统计',
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['35%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 24,
            fontWeight: 'bold'
          }
        },
        labelLine: {
          show: false
        },
        data: [
          { value: correctCount, name: '正确' },
          { value: wrongCount, name: '错误' }
        ]
      }
    ]
  }

  correctRateChart.setOption(option)
}

// 渲染知识点分布饼图
const renderKnowledgeChart = () => {
  if (!knowledgeChartRef.value || !statsData.value) return

  knowledgeChart = echarts.init(knowledgeChartRef.value)

  // 使用真实数据
  const knowledgeData = (statsData.value.knowledgePointStats || []).map(stat => ({
    value: stat.count,
    name: stat.name
  }))
  
  // 如果没有数据，显示空状态
  if (knowledgeData.length === 0) {
    const option = {
      title: {
        text: '暂无知识点数据',
        left: 'center',
        top: 'center',
        textStyle: {
          color: '#999',
          fontSize: 14
        }
      }
    }
    knowledgeChart.setOption(option)
    return
  }

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} 题 ({d}%)'
    },
    legend: {
      orient: 'vertical',
      right: '5%',
      top: 'center',
      textStyle: {
        fontSize: 12
      }
    },
    color: ['#1989fa', '#07c160', '#ff976a', '#ee0a24', '#c8c9cc'],
    series: [
      {
        name: '知识点',
        type: 'pie',
        radius: '60%',
        center: ['35%', '50%'],
        data: knowledgeData,
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          }
        }
      }
    ]
  }

  knowledgeChart.setOption(option)
}

// 渲染答题趋势折线图
const renderTrendChart = () => {
  if (!trendChartRef.value || !statsData.value) return

  trendChart = echarts.init(trendChartRef.value)

  // 使用真实数据
  const dailyTrends = statsData.value.dailyTrends || []
  
  // 如果没有数据，显示空状态
  if (dailyTrends.length === 0) {
    const option = {
      title: {
        text: '暂无趋势数据',
        left: 'center',
        top: 'center',
        textStyle: {
          color: '#999',
          fontSize: 14
        }
      }
    }
    trendChart.setOption(option)
    return
  }
  
  const dates = dailyTrends.map(trend => trend.date)
  const correctRates = dailyTrends.map(trend => trend.correctRate)

  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}<br/>正确率: {c}%'
    },
    grid: {
      left: '10%',
      right: '10%',
      bottom: '15%',
      top: '10%'
    },
    xAxis: {
      type: 'category',
      data: dates,
      axisLabel: {
        fontSize: 11
      }
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: 100,
      axisLabel: {
        formatter: '{value}%'
      }
    },
    series: [
      {
        name: '正确率',
        type: 'line',
        data: correctRates,
        smooth: true,
        lineStyle: {
          width: 3,
          color: '#1989fa'
        },
        itemStyle: {
          color: '#1989fa'
        },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(25, 137, 250, 0.3)' },
              { offset: 1, color: 'rgba(25, 137, 250, 0.05)' }
            ]
          }
        }
      }
    ]
  }

  trendChart.setOption(option)
}

// 渲染题型分布柱状图
const renderQuestionTypeChart = () => {
  if (!questionTypeChartRef.value || !statsData.value) return

  questionTypeChart = echarts.init(questionTypeChartRef.value)

  // 使用真实数据
  const questionTypeStats = statsData.value.questionTypeStats || []
  
  // 如果没有数据，显示空状态
  if (questionTypeStats.length === 0) {
    const option = {
      title: {
        text: '暂无题型数据',
        left: 'center',
        top: 'center',
        textStyle: {
          color: '#999',
          fontSize: 14
        }
      }
    }
    questionTypeChart.setOption(option)
    return
  }
  
  const questionTypes = questionTypeStats.map(stat => stat.name)
  const counts = questionTypeStats.map(stat => stat.count)

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      },
      formatter: '{b}<br/>已答: {c} 题'
    },
    grid: {
      left: '15%',
      right: '10%',
      bottom: '15%',
      top: '10%'
    },
    xAxis: {
      type: 'category',
      data: questionTypes,
      axisLabel: {
        fontSize: 12
      }
    },
    yAxis: {
      type: 'value'
    },
    series: [
      {
        name: '题目数量',
        type: 'bar',
        data: counts,
        itemStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: '#1989fa' },
              { offset: 1, color: '#5cadff' }
            ]
          },
          borderRadius: [8, 8, 0, 0]
        },
        barWidth: '50%',
        label: {
          show: true,
          position: 'top',
          formatter: '{c} 题'
        }
      }
    ]
  }

  questionTypeChart.setOption(option)
}

// 窗口大小改变时重新渲染图表
const handleResize = () => {
  correctRateChart?.resize()
  knowledgeChart?.resize()
  trendChart?.resize()
  questionTypeChart?.resize()
}

onMounted(() => {
  loadStatistics()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  correctRateChart?.dispose()
  knowledgeChart?.dispose()
  trendChart?.dispose()
  questionTypeChart?.dispose()
})
</script>

<style lang="scss" scoped>
.statistics-page {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  background: var(--van-background);
}

.statistics-scroll {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  -webkit-overflow-scrolling: touch; /* iOS 滑动优化 */
  padding-bottom: 60px; /* 为底部导航栏留空间 */
  
  /* 自定义滚动条样式（仅 PC 端可见） */
  &::-webkit-scrollbar {
    width: 6px;
  }
  
  &::-webkit-scrollbar-track {
    background: transparent;
  }
  
  &::-webkit-scrollbar-thumb {
    background: rgba(0, 0, 0, 0.2);
    border-radius: 3px;
    
    &:hover {
      background: rgba(0, 0, 0, 0.3);
    }
  }
}

.statistics-content {
  padding: 16px;
  min-height: 100%;
}

.overview-card {
  margin-bottom: 16px;
}

.overview-stats {
  display: flex;
  justify-content: space-around;
  padding: 20px 0;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  margin: 12px;
}

.stat-item {
  text-align: center;
  color: white;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 12px;
  opacity: 0.9;
}

.chart-card {
  margin-bottom: 16px;
}

.chart-container {
  padding: 12px;
  
  /* 防止图表区域触摸滚动冲突 */
  touch-action: pan-y;
}

.chart {
  width: 100%;
  /* 确保图表不会超出容器 */
  max-width: 100%;
}
</style>

