<template>
  <div class="daily-practice-page">
    <van-nav-bar title="每日一练" left-arrow @click-left="router.back()" />

    <div class="daily-practice-content">
      <section class="subject-switcher">
        <van-tabs v-model:active="subject" shrink animated swipeable @change="handleSubjectChange">
          <van-tab v-for="item in subjectOptions" :key="item.value" :name="item.value" :title="item.label" />
        </van-tabs>
      </section>

      <van-notice-bar
        left-icon="info-o"
        text="任务按需生成：首次进入某天任务时由后端实时生成并保存题单；之后重复进入复用同一份任务。"
      />

      <section class="overview-section">
        <van-grid :column-num="3" clickable>
          <van-grid-item v-for="card in summaryCards" :key="card.label">
            <div class="stat-card">
              <p class="stat-card__label">{{ card.label }}</p>
              <p class="stat-card__value">{{ card.value }}</p>
              <p class="stat-card__sub">{{ card.sub }}</p>
            </div>
          </van-grid-item>
        </van-grid>
      </section>

      <section class="month-switcher">
        <van-icon name="arrow-left" @click="handleChangeMonth('prev')" />
        <span>{{ currentMonthLabel }}</span>
        <van-icon name="arrow" @click="handleChangeMonth('next')" />
      </section>

    <section class="calendar-section">
      <div class="calendar-week-header">
        <span v-for="w in weekLabels" :key="w">{{ w }}</span>
      </div>
      <div class="calendar-weeks">
        <div v-for="(week, rowIndex) in calendarMatrix" :key="rowIndex" class="calendar-week">
          <div
            v-for="day in week"
            :key="day.key"
            class="calendar-day"
            :class="[
              { 'calendar-day--placeholder': !day.date },
              { today: day.isToday },
              { active: day.date === selectedDate },
              day.statusClass
            ]"
            @click="day.date && handleDayClickWithStatus(day)"
          >
            <span class="calendar-day__label">{{ day.label || '' }}</span>
            <span v-if="day.statusDotClass" class="status-dot" :class="day.statusDotClass"></span>
          </div>
        </div>
      </div>
    </section>

      <section class="task-section">
        <div class="task-section__header">
          <div>
            <h3>任务详情</h3>
            <small>{{ selectedDate }}</small>
          </div>
          <van-button
            v-if="taskDetail"
            type="primary"
            size="small"
            round
            @click="goPractice"
          >
            立即作答
          </van-button>
        </div>
        <van-skeleton v-if="taskLoading" title :row="4" />
        <template v-else>
          <van-empty v-if="!taskDetail" description="该日期暂无每日一练任务" />
          <div v-else class="task-card">
            <div class="task-card__status">
              <van-tag :type="statusTagType(taskDetail.status)" size="large">{{ taskDetail.statusLabel }}</van-tag>
              <van-tag v-if="taskDetail.makeupAllowed" type="warning" plain size="large">已解锁补做</van-tag>
            </div>
            <p class="task-card__desc">
              本次任务共 {{ taskDetail.questions.length }} 题
              <span v-if="taskDetail.hasLevel5">，包含难度 5 题</span>
              <span v-else>，暂无难度 5 题</span>
            </p>
            <p v-if="taskDetail.difficultyFallbackReason" class="task-card__fallback">
              难度说明：{{ taskDetail.difficultyFallbackReason }}
            </p>
            <van-steps :active="currentStepIndex" direction="vertical">
              <van-step v-for="question in taskDetail.questions" :key="question.sequence">
                <template #title>
                  <div class="question-step">
                    <strong>#{{ question.sequence }}</strong>
                    <span>ID：{{ question.questionId }}</span>
                  </div>
                </template>
                <template #description>
                  <div class="question-step__desc">
                    <van-tag v-if="question.difficultyLevel" type="primary">
                      难度 {{ question.difficultyLevel }}
                    </van-tag>
                    <span v-if="question.chapterId || question.sectionId">
                      {{ question.chapterId || '' }}
                      <template v-if="question.sectionId"> - {{ question.sectionId }}</template>
                    </span>
                  </div>
                </template>
              </van-step>
            </van-steps>
            <van-divider v-if="taskDetail.chapterScope?.length">章节覆盖</van-divider>
            <van-cell-group v-if="taskDetail.chapterScope?.length" inset>
              <van-cell
                v-for="(scope, index) in taskDetail.chapterScope"
                :key="index"
                :title="scope.chapterName || scope.chapterId || '章节'"
                :label="scope.sectionName || scope.sectionId || '未指定节'"
              />
            </van-cell-group>
          </div>
        </template>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { showToast } from 'vant'

import {
  getDailyPracticeCalendar,
  getDailyPracticeTaskByDate,
  type DailyPracticeCalendarDay,
  type DailyPracticeTaskDetail,
  type TermValue
} from '@/api/dailyPractice'
import { useUserStore } from '@/store'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const subjectOptions = [
  { label: '数学', value: '数学' },
  { label: '语文', value: '语文' },
  { label: '英语', value: '英语' }
]

const subject = ref<string>(
  (route.query.subject as string) ||
    userStore.userInfo?.subjectCode ||
    subjectOptions[0].value
)
const currentMonth = ref(dayjs().format('YYYY-MM'))
const selectedDate = ref(dayjs().format('YYYY-MM-DD'))
const todayStr = ref(dayjs().format('YYYY-MM-DD')) // 实时今天标识，午夜会更新
const calendarDays = ref<DailyPracticeCalendarDay[]>([])
const taskDetail = ref<DailyPracticeTaskDetail | null>(null)
const calendarLoading = ref(false)
const taskLoading = ref(false)

const studentId = computed(() => userStore.userInfo?.id)
const grade = computed(() => userStore.userInfo?.grade)
const term = computed(() => userStore.userInfo?.semester as TermValue)
const textbookVersion = computed(() => userStore.userInfo?.textbook)

const currentMonthLabel = computed(() => dayjs(currentMonth.value).format('YYYY 年 MM 月'))
const weekLabels = ['日', '一', '二', '三', '四', '五', '六']
const summaryCards = computed(() => {
  const total = calendarDays.value.length
  const done = calendarDays.value.filter((item) => item.status === 'DONE' || item.status === 'MAKEUP_DONE').length
  const makeup = calendarDays.value.filter((item) => item.status === 'MAKEUP_PENDING').length
  const pending = total - done - makeup
  return [
    {
      label: '本月完成',
      value: done,
      sub: total ? `${Math.round((done / total) * 100)}%` : '0%'
    },
    {
      label: '待作答',
      value: pending > 0 ? pending : 0,
      sub: '保持节奏'
    },
    {
      label: '补做待处理',
      value: makeup,
      sub: makeup > 0 ? '尽快补做' : '暂无'
    }
  ]
})

const currentStepIndex = computed(() => {
  if (!taskDetail.value) return 0
  if (taskDetail.value.status === 'DONE' || taskDetail.value.status === 'MAKEUP_DONE') {
    return taskDetail.value.questions.length
  }
  return 0
})

const calendarStatusMap = computed<Record<string, DailyPracticeCalendarDay>>(() => {
  const map: Record<string, DailyPracticeCalendarDay> = {}
  calendarDays.value.forEach((item) => {
    map[item.date] = item
  })
  return map
})

interface CalendarCell {
  key: string
  date?: string
  label?: string
  statusClass?: string
  statusDotClass?: string
  isToday?: boolean
}

const calendarMatrix = computed<CalendarCell[][]>(() => {
  const matrix: CalendarCell[][] = []
  const start = dayjs(currentMonth.value).startOf('month')
  const end = start.endOf('month')
  const today = todayStr.value
  const cells: CalendarCell[] = []
  const leading = start.day()
  for (let i = 0; i < leading; i++) {
    cells.push({ key: `placeholder-pre-${i}` })
  }
  for (let current = start, idx = 1; current.isBefore(end) || current.isSame(end); current = current.add(1, 'day'), idx++) {
    const dateStr = current.format('YYYY-MM-DD')
    const status = calendarStatusMap.value[dateStr]
    cells.push({
      key: dateStr,
      date: dateStr,
      label: String(idx),
      isToday: dateStr === today,
      statusClass: status ? statusClass(status) : undefined,
      statusDotClass: status ? statusDotClass(status) : undefined
    })
  }
  while (cells.length % 7 !== 0) {
    cells.push({ key: `placeholder-post-${cells.length}` })
  }
  for (let i = 0; i < cells.length; i += 7) {
    matrix.push(cells.slice(i, i + 7))
  }
  return matrix
})

// const formatDate = (date: string) => dayjs(date).format('MM/DD')

const statusClass = (day: DailyPracticeCalendarDay) => {
  if (day.status === 'DONE' || day.status === 'MAKEUP_DONE') return 'calendar-day--done'
  if (day.status === 'MAKEUP_PENDING') return 'calendar-day--warning'
  return 'calendar-day--pending'
}

const statusDotClass = (day: DailyPracticeCalendarDay) => {
  if (day.status === 'DONE' || day.status === 'MAKEUP_DONE') return 'status-dot--done'
  if (day.status === 'MAKEUP_PENDING') return 'status-dot--warning'
  if (day.status === 'PENDING') {
    // 未作：红点；未到（未来日期）：灰点
    const today = dayjs().startOf('day')
    const d = dayjs(day.date).startOf('day')
    return d.isAfter(today) ? 'status-dot--future' : 'status-dot--pending'
  }
  return undefined
}

const statusTagType = (status: string) => {
  if (status === 'DONE' || status === 'MAKEUP_DONE') return 'success'
  if (status === 'MAKEUP_PENDING') return 'warning'
  return 'primary'
}

const handleSubjectChange = (value: string) => {
  subject.value = value
  loadCalendar()
}

const handleChangeMonth = (direction: 'prev' | 'next') => {
  const updated = dayjs(currentMonth.value).add(direction === 'prev' ? -1 : 1, 'month')
  currentMonth.value = updated.format('YYYY-MM')
  loadCalendar()
}

const handleDayClick = (day: DailyPracticeCalendarDay) => {
  selectedDate.value = day.date
  loadTaskDetail(day.date)
}

const handleDayClickWithStatus = (cell: CalendarCell) => {
  if (!cell.date) return
  const status = calendarStatusMap.value[cell.date]
  if (status) {
    handleDayClick(status)
  } else {
    selectedDate.value = cell.date
    taskDetail.value = null
  }
}

const loadCalendar = async () => {
  if (!studentId.value) {
    showToast('请先登录')
    router.push('/login')
    return
  }

  // 检查用户信息是否完整
  if (!grade.value || !textbookVersion.value) {
    showToast({
      message: '请先在设置中完善年级和教材版本信息',
      type: 'fail'
    })
    router.push('/settings')
    return
  }
  try {
    calendarLoading.value = true
    const res = await getDailyPracticeCalendar({
      studentId: studentId.value,
      subject: subject.value,
      month: currentMonth.value,
      grade: grade.value,
      term: term.value,
      textbookVersion: textbookVersion.value
    })
    calendarDays.value = res.days
    if (!res.days.find((item) => item.date === selectedDate.value) && res.days.length) {
      selectedDate.value = res.days[0].date
    }
    await loadTaskDetail(selectedDate.value)
  } catch (error) {
    console.error('加载每日一练日历失败', error)
    calendarDays.value = []
    taskDetail.value = null
  } finally {
    calendarLoading.value = false
  }
}

const loadTaskDetail = async (date: string) => {
  if (!studentId.value) return
  try {
    taskLoading.value = true
    taskDetail.value = await getDailyPracticeTaskByDate({
      studentId: studentId.value,
      subject: subject.value,
      date,
      grade: grade.value,
      term: term.value,
      textbookVersion: textbookVersion.value
    })
    // 后端可能在并发更新题单时短时间内返回空题单，若为待开始状态则短延迟重试一次
    if (taskDetail.value && Array.isArray(taskDetail.value.questions) && taskDetail.value.questions.length === 0
      && taskDetail.value.status === 'PENDING') {
      console.log('检测到返回任务题单为空，短延迟重试一次: ', taskDetail.value.id)
      await new Promise((resolve) => setTimeout(resolve, 400))
      try {
        const fresh = await getDailyPracticeTaskByDate({
          studentId: studentId.value,
          subject: subject.value,
          date,
          grade: grade.value,
          term: term.value,
          textbookVersion: textbookVersion.value
        })
        if (fresh && Array.isArray(fresh.questions) && fresh.questions.length > 0) {
          taskDetail.value = fresh
          console.log('重试获取到题目，题数=', fresh.questions.length)
        } else {
          console.log('重试后仍未命中题目，保持原始返回', fresh)
        }
      } catch (e) {
        console.warn('重试获取每日一练任务出错', e)
      }
    }
  } catch (error) {
    console.warn('当天暂无每日一练任务', error)
    taskDetail.value = null
  } finally {
    taskLoading.value = false
  }
}

onMounted(() => {
  loadCalendar()

  // 实时更新 today（在午夜自动切换日期）——每分钟检查一次
  const interval = setInterval(() => {
    const now = dayjs().format('YYYY-MM-DD')
    if (now !== todayStr.value) {
      const prevToday = todayStr.value
      todayStr.value = now
      // 如果用户尚未选择非今日日期（selectedDate 等于昨日），则自动切换到新今天
      if (selectedDate.value === prevToday) {
        selectedDate.value = now
      }
      // 如果当前视图为当前月或新月，则刷新日历（保持实时性）
      const currentViewMonth = currentMonth.value
      const nowMonth = dayjs().format('YYYY-MM')
      if (currentViewMonth === nowMonth) {
        loadCalendar()
      } else {
        // 可选：自动切换到当月以显示今日（若需求需要）
        // 暂不自动切换以免打断用户操作
      }
    }
  }, 60 * 1000) // 每分钟检查一次

  onUnmounted(() => {
    clearInterval(interval)
  })
})

const goPractice = () => {
  router.push({
    path: '/student/daily-practice/practice',
    query: {
      subject: subject.value,
      date: selectedDate.value
    }
  })
}
</script>

<style scoped>
.daily-practice-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f5f5;
}

.daily-practice-content {
  flex: 1;
  overflow-y: auto;
  padding-bottom: 24px;
  -webkit-overflow-scrolling: touch;
}

.subject-switcher {
  background: #fff;
}

.month-switcher {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  padding: 12px 0;
  background: #fff;
  border-bottom: 1px solid #f0f0f0;
}

.overview-section {
  background: #fff;
}

.stat-card {
  text-align: center;
}

.stat-card__label {
  color: #64748b;
  font-size: 12px;
}

.stat-card__value {
  font-size: 20px;
  font-weight: 600;
  margin: 4px 0;
}

.stat-card__sub {
  color: #94a3b8;
  font-size: 12px;
}

.calendar-section {
  padding: 12px;
  background: #fff;
}

.calendar-week-header {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4px;
  margin-bottom: 8px;
  text-align: center;
  font-size: 12px;
  color: #94a3b8;
}

.calendar-weeks {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.calendar-week {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4px;
}

.calendar-day {
  height: 48px;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #f8fafc;
  color: #475569;
  font-size: 14px;
  position: relative;
  cursor: pointer;
}

.calendar-day--placeholder {
  background: transparent;
  cursor: default;
}

.calendar-day.active {
  border: 1px solid #2563eb;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.15);
}

.calendar-day.today {
  border: 1px dashed #2563eb;
}

.calendar-day--done {
  background: #ecfdf3;
  color: #15803d;
}

.calendar-day--warning {
  background: #fff7ed;
  color: #ea580c;
}

.calendar-day__label {
  font-weight: 600;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  margin-top: 4px;
}

.status-dot--done {
  background: #16a34a;
}

.status-dot--warning {
  background: #f97316;
}

.status-dot--pending {
  background: #ef4444;
}

.status-dot--future {
  background: #94a3b8;
}

.task-section {
  margin-top: 12px;
  padding: 16px;
  background: #fff;
}

.task-section__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.task-card {
  padding: 12px;
  border: 1px solid #f0f0f0;
  border-radius: 12px;
}

.task-card__status {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}

.task-card__desc {
  margin: 4px 0;
  color: #475569;
  font-size: 14px;
}

.task-card__fallback {
  font-size: 12px;
  color: #ea580c;
}

.question-list {
  margin-top: 12px;
  border-top: 1px dashed #e2e8f0;
  padding-top: 8px;
}

.question-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f1f5f9;
}

.question-item:last-child {
  border-bottom: none;
}

.question-item__left {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 13px;
  color: #475569;
}

.chapter-scope {
  margin-top: 12px;
  font-size: 13px;
  color: #475569;
}

.chapter-scope ul {
  margin-top: 4px;
  padding-left: 16px;
}
</style>

