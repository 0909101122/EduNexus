<template>
  <div class="challenge-page">
    <van-nav-bar title="闯关地图" left-arrow @click-left="handleBack" />
    <div class="challenge-content">
      <section class="filter-card">
        <van-field label="年级">
          <template #input>
            <van-dropdown-menu>
              <van-dropdown-item v-model="filters.grade" :options="gradeOptions" />
            </van-dropdown-menu>
          </template>
        </van-field>
        <van-field label="学期">
          <template #input>
            <van-dropdown-menu>
              <van-dropdown-item v-model="filters.term" :options="termOptions" />
            </van-dropdown-menu>
          </template>
        </van-field>
        <van-field v-model="filters.textbookVersion" label="教材版" placeholder="如：人教版" />
        <van-button block type="primary" :loading="loading.maps" @click="loadMaps">加载地图</van-button>
      </section>

      <section v-if="maps.length" class="map-section">
        <van-collapse v-model="activeMapId">
          <van-collapse-item v-for="map in maps" :key="map.id" :name="map.id">
            <template #title>
              <div class="map-title">
                <span>{{ map.title }}</span>
                <small>{{ map.grade }} · {{ map.term }}</small>
              </div>
            </template>
            <div class="map-body">
              <van-button size="small" type="primary" @click.stop="selectMap(map.id)">查看路线</van-button>
            </div>
          </van-collapse-item>
        </van-collapse>
      </section>

      <section v-if="stages.length" class="stage-section">
        <div class="stage-header">
          <h3>路线</h3>
          <span>{{ stages.length }} 个关卡</span>
        </div>
        <div class="stage-roadmap">
          <div
            v-for="(stage, index) in stages"
            :key="stage.id"
          :class="['stage-node', stageStatusClass(stage)]"
          >
            <div
              class="stage-node__dot"
              :class="{
                completed: stage.completed,
                locked: stage.locked,
                boss: stage.stageType === 'BOSS',
                elite: stage.stageType === 'ELITE'
              }"
              @click="selectStage(stage)"
            >
              <span>{{ index + 1 }}</span>
            </div>
            <p class="stage-node__title">{{ stage.title }}</p>
            <div v-if="index < stages.length - 1" class="stage-node__line"></div>
          </div>
        </div>
      </section>

      <section v-if="currentStage" class="stage-detail">
        <h3>{{ currentStage.title }}</h3>
        <p class="stage-desc">{{ currentStage.description || '暂无描述' }}</p>
        <div class="stage-meta">
          <span>难度：{{ currentStage.difficultyLevel }}</span>
          <span>类型：{{ stageTypeLabel(currentStage.stageType) }}</span>
          <span>奖励：{{ currentStage.rewardPoints }} 积分</span>
        </div>
        <div class="stage-actions">
          <van-button
            type="primary"
            round
            block
            :disabled="currentStage.locked"
            @click="handleStart"
          >
            {{ currentStage.locked ? '尚未解锁' : '开始挑战' }}
          </van-button>
          <van-button
            v-if="!currentStage.locked"
            type="success"
            round
            block
            plain
            @click="handleComplete"
          >
            标记完成
          </van-button>
        </div>
      </section>

      <van-empty 
        v-if="!maps.length && !loading.maps" 
        description="暂无闯关地图"
        image="search"
      >
        <template #description>
          <div>
            <p>当前条件下暂无闯关地图</p>
            <p style="font-size: 12px; color: #999; margin-top: 8px;">
              请尝试更换年级/学期/教材版本，或联系管理员创建地图
            </p>
          </div>
        </template>
      </van-empty>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'

import {
  fetchChallengeMaps,
  fetchChallengeStages,
  startChallengeStage,
  submitChallengeStage,
  type ChallengeMap,
  type ChallengeStage
} from '@/api'
import { useUserStore } from '@/store'

const router = useRouter()
const userStore = useUserStore()

const gradeOptions = [
  { text: '一年级', value: '一年级' },
  { text: '二年级', value: '二年级' },
  { text: '三年级', value: '三年级' },
  { text: '四年级', value: '四年级' },
  { text: '五年级', value: '五年级' },
  { text: '六年级', value: '六年级' },
  { text: '初一', value: '初一' },
  { text: '初二', value: '初二' },
  { text: '初三', value: '初三' },
  { text: '高一', value: '高一' },
  { text: '高二', value: '高二' },
  { text: '高三', value: '高三' }
]

const termOptions = [
  { text: '上学期', value: '上学期' },
  { text: '下学期', value: '下学期' }
]

const filters = reactive({
  grade: userStore.userInfo?.grade || gradeOptions[0].value,
  term: userStore.userInfo?.semester || termOptions[0].value,
  textbookVersion: userStore.userInfo?.textbook || '人教版'
})

const loading = reactive({
  maps: false,
  stages: false
})

const maps = ref<ChallengeMap[]>([])
const stages = ref<ChallengeStage[]>([])
const activeMapId = ref<string[]>([])
const currentStage = ref<ChallengeStage | null>(null)

const studentId = computed(() => userStore.userInfo?.id || '')

const loadMaps = async () => {
  if (!filters.grade || !filters.term || !filters.textbookVersion) {
    showToast('请先填写年级/学期/教材版')
    return
  }
  try {
    loading.maps = true
    maps.value = await fetchChallengeMaps({
      grade: filters.grade,
      term: filters.term,
      textbookVersion: filters.textbookVersion
    })
    if (maps.value.length) {
      activeMapId.value = [maps.value[0].id]
      await selectMap(maps.value[0].id)
    } else {
      stages.value = []
      currentStage.value = null
      showToast('暂无该条件下的闯关地图，请联系管理员创建')
    }
  } catch (error: any) {
    console.error('加载地图失败:', error)
    showToast(error?.message || '加载地图失败，请稍后重试')
    maps.value = []
    stages.value = []
    currentStage.value = null
  } finally {
    loading.maps = false
  }
}

const selectMap = async (mapId: string) => {
  if (!studentId.value) {
    showToast('请先登录')
    return
  }
  try {
    loading.stages = true
    stages.value = await fetchChallengeStages(mapId, studentId.value)
    currentStage.value = stages.value[0] || null
    if (stages.value.length === 0) {
      showToast('该地图暂无关卡')
    }
  } catch (error: any) {
    console.error('加载关卡失败:', error)
    showToast(error?.message || '加载关卡失败，请稍后重试')
    stages.value = []
    currentStage.value = null
  } finally {
    loading.stages = false
  }
}

const selectStage = (stage: ChallengeStage) => {
  currentStage.value = stage
}

const handleStart = async () => {
  if (!currentStage.value || currentStage.value.locked) return
  
  try {
    // 学期格式转换：上学期 -> 上册，下学期 -> 下册
    const semester = filters.term.includes('上') ? '上册' : filters.term.includes('下') ? '下册' : filters.term
    
    // 调用开始关卡接口，获取题目列表
    const response = await startChallengeStage(currentStage.value.id, {
      studentId: studentId.value,
      grade: filters.grade,
      semester: semester,
      edition: filters.textbookVersion,
      subject: '数学' // 默认数学，后续可以从用户信息获取
    })
    
    // 将题目数据存储到 sessionStorage，供答题页面使用
    sessionStorage.setItem('challenge-stage-data', JSON.stringify({
      stageId: response.stageId,
      stageTitle: response.stageTitle,
      stageType: response.stageType,
      questions: response.questions,
      limitDurationSeconds: response.limitDurationSeconds
    }))
    
    // 跳转到闯关答题页面
    router.push({
      path: '/student/challenge-stage',
      query: {
        stageId: response.stageId,
        studentId: studentId.value
      }
    })
  } catch (error: any) {
    console.error('开始挑战失败:', error)
    showToast(error?.message || '开始挑战失败，请稍后重试')
  }
}

const handleComplete = async () => {
  if (!currentStage.value) return
  await submitChallengeStage(currentStage.value.id, {
    studentId: studentId.value,
    timeCostSec: 60,
    mode: currentStage.value.stageType === 'ELITE' ? 'ELITE' : 'NORMAL'
  })
  showToast('恭喜通关，奖励已到账！')
  if (activeMapId.value[0]) {
    await selectMap(activeMapId.value[0])
  }
}

const stageTypeLabel = (type: string) => {
  if (type === 'BOSS') return 'Boss 关卡'
  if (type === 'ELITE') return '精英关'
  return '普通关'
}

const stageStatusClass = (stage: ChallengeStage) => {
  // 已完成且满星 -> 绿色；已完成但非满星 -> 红色；其他默认
  if (stage.completed) {
    if (stage.stars >= 3) return 'stage-done-full'
    return 'stage-done-partial'
  }
  return ''
}

const handleBack = () => {
  // 从闯关地图返回时，统一回到学生首页，避免在闯关地图和答题页面之间来回跳转
  router.push('/student/home')
}

onMounted(() => {
  loadMaps()
})
</script>

<style scoped>
.challenge-page {
  height: 100vh;
  background: #f5f5f5;
  display: flex;
  flex-direction: column;
}

.challenge-content {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  padding-bottom: 24px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  -webkit-overflow-scrolling: touch;
}

.filter-card,
.map-section,
.stage-section,
.stage-detail {
  background: #fff;
  border-radius: 12px;
  padding: 12px;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}

.map-title {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.map-title small {
  color: #94a3b8;
  font-size: 12px;
}

.stage-section {
  margin-top: 4px;
}

.stage-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.stage-roadmap {
  display: flex;
  align-items: center;
  overflow-x: auto;
  padding-bottom: 8px;
}

.stage-node {
  display: flex;
  flex-direction: column;
  align-items: center;
  position: relative;
  min-width: 72px;

  &.stage-done-full .stage-node__dot {
    background: #16a34a;
    color: #fff;
    box-shadow: 0 4px 10px rgba(22, 163, 74, 0.35);
  }

  &.stage-done-partial .stage-node__dot {
    background: #ef4444;
    color: #fff;
    box-shadow: 0 4px 10px rgba(239, 68, 68, 0.35);
  }
}

.stage-node__dot {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: #e2e8f0;
  color: #475569;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  cursor: pointer;
  border: 2px solid transparent;
  transition: all 0.2s;
}

.stage-node__dot.completed {
  background: #16a34a;
  color: #fff;
  box-shadow: 0 4px 10px rgba(22, 163, 74, 0.35);
}

.stage-node__dot.locked {
  background: #cbd5f5;
  color: #94a3b8;
}

.stage-node__dot.boss {
  border-color: #f97316;
}

.stage-node__dot.elite {
  border-color: #0ea5e9;
}

.stage-node__title {
  margin-top: 6px;
  font-size: 12px;
  text-align: center;
  color: #475569;
}

.stage-node__line {
  width: 60px;
  height: 2px;
  background: #cbd5f5;
  position: absolute;
  top: 20px;
  left: calc(100% - 10px);
}

.stage-detail .stage-meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #64748b;
  margin: 8px 0;
}

.stage-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
}
</style>

