<template>
  <Page title="章节日历配置" description="可视化配置章节的学习日期，结束日期自动从学期日程获取">
    <div class="chapter-schedule-page">
      <!-- 筛选条件 -->
      <el-card class="filter-card" shadow="never">
        <el-form :inline="true" :model="filters" label-width="80px">
          <el-form-item label="学年">
            <el-select
              v-model="filters.academicYear"
              placeholder="请选择学年"
              filterable
              allow-create
              clearable
              style="width: 160px"
              @change="handleFilterChange"
            >
              <el-option v-for="year in academicYearOptions" :key="year" :label="year" :value="year" />
            </el-select>
          </el-form-item>
          <el-form-item label="年级">
            <el-select
              v-model="filters.grade"
              placeholder="请选择年级"
              clearable
              style="width: 140px"
              @change="handleFilterChange"
            >
              <el-option v-for="grade in gradeOptions" :key="grade" :label="grade" :value="grade" />
            </el-select>
          </el-form-item>
          <el-form-item label="学科">
            <el-select
              v-model="filters.subjectType"
              placeholder="请选择学科"
              clearable
              style="width: 140px"
              @change="handleFilterChange"
            >
              <el-option v-for="subject in subjectOptions" :key="subject" :label="subject" :value="subject" />
            </el-select>
          </el-form-item>
          <el-form-item label="学期">
            <el-select
              v-model="filters.semester"
              placeholder="请选择学期"
              clearable
              style="width: 120px"
              @change="handleFilterChange"
            >
              <el-option label="上册" value="上册" />
              <el-option label="下册" value="下册" />
            </el-select>
          </el-form-item>
          <el-form-item label="教材版本">
            <el-select
              v-model="filters.edition"
              placeholder="请选择教材版本"
              filterable
              allow-create
              clearable
              style="width: 160px"
              @change="handleFilterChange"
            >
              <el-option v-for="version in editionOptions" :key="version" :label="version" :value="version" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="loadCalendar">加载日历</el-button>
            <el-button @click="handleReset">重置</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <!-- 主要内容区域 -->
      <div class="main-content" v-loading="loading">
        <!-- 左侧章节树 -->
        <el-card class="chapter-tree-card" shadow="never">
          <template #header>
            <div class="card-header">
              <span>章节列表</span>
              <el-input
                v-model="chapterKeyword"
                placeholder="搜索章节"
                clearable
                style="width: 200px"
                @input="handleChapterSearch"
              >
                <template #prefix>
                  <el-icon><Search /></el-icon>
                </template>
              </el-input>
            </div>
          </template>

          <el-scrollbar height="600px">
            <el-tree
              ref="chapterTreeRef"
              :data="filteredChapterList"
              :props="{ label: 'name', children: 'children' }"
              :expand-on-click-node="false"
              node-key="id"
              highlight-current
              @node-click="handleChapterSelect"
            >
              <template #default="{ data }">
                <div class="chapter-tree-node">
                  <el-tag v-if="data.parentId === null" type="primary" size="small" effect="plain">章</el-tag>
                  <el-tag v-else type="success" size="small" effect="plain">节</el-tag>
                  <span class="chapter-name">{{ data.name }}</span>
                  <el-tag
                    v-if="getScheduleByChapterId(data.id)"
                    type="info"
                    size="small"
                    effect="plain"
                    style="margin-left: 8px"
                  >
                    已配置
                  </el-tag>
                </div>
              </template>
            </el-tree>
          </el-scrollbar>
        </el-card>

        <!-- 右侧日历视图 -->
        <el-card class="calendar-card" shadow="never">
          <template #header>
            <div class="card-header">
              <span>学期日历</span>
              <div v-if="calendarData">
                <el-tag type="info" size="small">
                  {{ calendarData.termStartDate }} ~ {{ calendarData.termEndDate }}
                </el-tag>
              </div>
            </div>
          </template>

          <div v-if="!calendarData" class="empty-calendar">
            <el-empty description="请先选择筛选条件并加载日历" />
          </div>

          <div v-else class="calendar-container">
            <!-- Element Plus Calendar -->
            <el-calendar v-model="currentDate">
              <template #date-cell="{ data }">
                <div
                  class="calendar-day"
                  :class="getDayClass(data)"
                  @click="handleDateClick(data.day)"
                >
                  <div class="day-number">{{ data.day.split('-').slice(2).join('-') }}</div>
                  <div class="day-schedules">
                    <div
                      v-for="schedule in getSchedulesByDate(data.day)"
                      :key="schedule.id"
                      class="schedule-item"
                      :title="`${schedule.chapterName} (开始日期：${schedule.startDate})`"
                      @click.stop="handleScheduleClick(schedule)"
                    >
                      {{ schedule.chapterName }}
                    </div>
                  </div>
                </div>
              </template>
            </el-calendar>

            <!-- 操作提示 -->
            <div class="calendar-tips">
              <el-alert
                v-if="selectedChapter"
                type="info"
                :closable="false"
                show-icon
              >
                <template #title>
                  <span>已选择章节：<strong>{{ selectedChapter.name }}</strong></span>
                  <span style="margin-left: 16px">点击日历日期设置开始学习日期</span>
                </template>
              </el-alert>
              <el-alert
                v-else
                type="warning"
                :closable="false"
                show-icon
              >
                <template #title>
                  <span>请先在左侧选择章节，然后点击日历日期进行配置</span>
                </template>
              </el-alert>
            </div>
          </div>
        </el-card>
      </div>
    </div>
  </Page>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { chapterScheduleApi, type ChapterScheduleVO, type ChapterScheduleCalendarVO, type ChapterScheduleQueryDTO } from '#/api/chapter-schedule'
import { getChapterList, type ChapterVO } from '#/api/chapter'
import dayjs from 'dayjs'
import isSameOrAfter from 'dayjs/plugin/isSameOrAfter'
import isSameOrBefore from 'dayjs/plugin/isSameOrBefore'

dayjs.extend(isSameOrAfter)
dayjs.extend(isSameOrBefore)

// 筛选条件
const filters = ref<ChapterScheduleQueryDTO>({
  academicYear: '',
  grade: '',
  subjectType: '',
  semester: '',
  edition: ''
})

// 学年选项（生成最近5年）
const academicYearOptions = computed(() => {
  const currentYear = new Date().getFullYear()
  const years: string[] = []
  for (let i = -2; i <= 2; i++) {
    const year = currentYear + i
    years.push(`${year}-${year + 1}`)
  }
  return years
})

// 年级选项
const gradeOptions = ['一年级', '二年级', '三年级', '四年级', '五年级', '六年级', '初一', '初二', '初三', '高一', '高二', '高三']

// 学科选项
const subjectOptions = ['数学', '语文', '英语', '物理', '化学', '生物', '历史', '地理', '政治']

// 教材版本选项（可以从后端获取，这里先写死）
const editionOptions = ['人教版', '苏教版', '北师大版', '浙教版', '沪教版']

// 章节列表
const chapterList = ref<ChapterVO[]>([])
const chapterKeyword = ref('')
const filteredChapterList = computed(() => {
  if (!chapterKeyword.value) {
    return chapterList.value
  }
  const keyword = chapterKeyword.value.toLowerCase()
  const filter = (chapters: ChapterVO[]): ChapterVO[] => {
    return chapters
      .map(chapter => {
        const match = chapter.name?.toLowerCase().includes(keyword)
        const children = chapter.children ? filter(chapter.children) : []
        if (match || children.length > 0) {
          return { ...chapter, children: children.length > 0 ? children : chapter.children }
        }
        return null
      })
      .filter(Boolean) as ChapterVO[]
  }
  return filter(chapterList.value)
})

// 选中的章节
const selectedChapter = ref<ChapterVO | null>(null)
const chapterTreeRef = ref()

// 日历数据
const calendarData = ref<ChapterScheduleCalendarVO | null>(null)
const currentDate = ref(new Date())
const hasLoadedCalendar = ref(false)
const loading = ref(false)

// 加载章节列表
const loadChapters = async () => {
  if (!filters.value.grade || !filters.value.subjectType || !filters.value.semester) {
    chapterList.value = []
    return
  }

  try {
    loading.value = true
    const list = await getChapterList({
      grade: filters.value.grade,
      subjectType: filters.value.subjectType,
      semester: filters.value.semester,
      edition: filters.value.edition,
      keyword: ''
    })
    chapterList.value = list || []
  } catch (error: any) {
    ElMessage.error('加载章节列表失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

// 加载日历数据
const loadCalendar = async () => {
  if (!filters.value.academicYear || !filters.value.grade || !filters.value.subjectType || !filters.value.semester) {
    ElMessage.warning('请先选择学年、年级、学科、学期')
    return
  }

  try {
    loading.value = true
    const data = await chapterScheduleApi.getCalendar(filters.value as ChapterScheduleQueryDTO)
    calendarData.value = data
    // 仅首次加载时重置视图到学期开始，避免用户在日历中切换月份后被强制跳回
    if (!hasLoadedCalendar.value && data.termStartDate) {
      currentDate.value = new Date(data.termStartDate)
    }
    hasLoadedCalendar.value = true
  } catch (error: any) {
    ElMessage.error('加载日历数据失败：' + (error.message || '未知错误'))
    calendarData.value = null
  } finally {
    loading.value = false
  }
}

// 筛选条件变化
const handleFilterChange = () => {
  loadChapters()
  calendarData.value = null
  selectedChapter.value = null
  hasLoadedCalendar.value = false
}

// 重置筛选条件
const handleReset = () => {
  filters.value = {
    academicYear: '',
    grade: '',
    subjectType: '',
    semester: '',
    edition: ''
  }
  chapterList.value = []
  calendarData.value = null
  selectedChapter.value = null
  chapterKeyword.value = ''
  hasLoadedCalendar.value = false
}

// 章节搜索
const handleChapterSearch = () => {
  // 搜索逻辑已在 computed 中实现
}

// 选择章节
const handleChapterSelect = (data: ChapterVO) => {
  selectedChapter.value = data
}

// 获取日期样式类
const getDayClass = (data: any) => {
  const date = dayjs(data.day)
  const termStart = calendarData.value ? dayjs(calendarData.value.termStartDate) : null
  const termEnd = calendarData.value ? dayjs(calendarData.value.termEndDate) : null

  const classes: string[] = []
  if (termStart && termEnd) {
    if (date.isBefore(termStart) || date.isAfter(termEnd)) {
      classes.push('out-of-term')
    } else {
      classes.push('in-term')
    }
  }

  // 如果该日期是某个章节的开始日期，添加样式
  const schedules = getSchedulesByDate(data.day)
  if (schedules.length > 0) {
    classes.push('has-schedule')
  }

  return classes.join(' ')
}

// 获取指定日期的章节配置（只显示开始日期）
const getSchedulesByDate = (date: string) => {
  if (!calendarData.value) return []
  return calendarData.value.schedules.filter(schedule => {
    const start = dayjs(schedule.startDate)
    const current = dayjs(date)
    return current.isSame(start, 'day')
  })
}

// 根据章节ID获取配置
const getScheduleByChapterId = (chapterId: string) => {
  if (!calendarData.value) return null
  return calendarData.value.schedules.find(s => s.chapterId === chapterId)
}

// 点击日历日期
const handleDateClick = async (date: string) => {
  if (!selectedChapter.value) {
    ElMessage.warning('请先选择章节')
    return
  }

  // 检查是否在学期范围内
  if (calendarData.value) {
    const current = dayjs(date)
    const termStart = dayjs(calendarData.value.termStartDate)
    const termEnd = dayjs(calendarData.value.termEndDate)
    if (current.isBefore(termStart) || current.isAfter(termEnd)) {
      ElMessage.warning('选择的日期不在学期范围内')
      return
    }
  }

  // 检查是否已存在配置
  const existingSchedule = getScheduleByChapterId(selectedChapter.value.id)
  if (existingSchedule) {
    ElMessageBox.confirm(
      `章节"${selectedChapter.value.name}"已配置开始日期为 ${existingSchedule.startDate}，是否更新为 ${date}？`,
      '确认更新',
      {
        confirmButtonText: '更新',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
      .then(async () => {
        await updateSchedule(existingSchedule.id, date)
      })
      .catch(() => {})
  } else {
    ElMessageBox.confirm(
      `确定将章节"${selectedChapter.value.name}"的开始日期设置为 ${date} 吗？`,
      '确认配置',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )
      .then(async () => {
        await createSchedule(date)
      })
      .catch(() => {})
  }
}

// 点击已配置的章节
const handleScheduleClick = (schedule: ChapterScheduleVO) => {
  ElMessageBox.confirm(
    `章节：${schedule.chapterName}\n开始日期：${schedule.startDate}\n\n是否删除该配置？`,
    '章节配置详情',
    {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
      distinguishCancelAndClose: true
    }
  )
    .then(async () => {
      await deleteSchedule(schedule.id)
    })
    .catch(() => {})
}

// 创建章节配置
const createSchedule = async (startDate: string) => {
  if (!selectedChapter.value || !filters.value.academicYear) {
    return
  }

  try {
    loading.value = true
    await chapterScheduleApi.create({
      chapterId: selectedChapter.value.id,
      grade: filters.value.grade!,
      subjectType: filters.value.subjectType!,
      semester: filters.value.semester!,
      edition: filters.value.edition,
      academicYear: filters.value.academicYear,
      startDate: startDate
    })
    ElMessage.success('配置成功')
    await loadCalendar()
  } catch (error: any) {
    ElMessage.error('配置失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

// 更新章节配置
const updateSchedule = async (scheduleId: string, startDate: string) => {
  try {
    loading.value = true
    await chapterScheduleApi.update(scheduleId, { startDate })
    ElMessage.success('更新成功')
    await loadCalendar()
  } catch (error: any) {
    ElMessage.error('更新失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

// 删除章节配置
const deleteSchedule = async (scheduleId: string) => {
  try {
    loading.value = true
    await chapterScheduleApi.delete(scheduleId)
    ElMessage.success('删除成功')
    await loadCalendar()
  } catch (error: any) {
    ElMessage.error('删除失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  // 默认设置当前学年
  const currentYear = new Date().getFullYear()
  filters.value.academicYear = `${currentYear}-${currentYear + 1}`
})
</script>

<style lang="scss" scoped>
.chapter-schedule-page {
  .filter-card {
    margin-bottom: 16px;
  }

  .main-content {
    display: flex;
    gap: 16px;
    min-height: 600px;

    .chapter-tree-card {
      flex: 0 0 350px;

      .card-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
      }

      .chapter-tree-node {
        display: flex;
        align-items: center;
        gap: 8px;
        flex: 1;

        .chapter-name {
          flex: 1;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
      }
    }

    .calendar-card {
      flex: 1;

      .card-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
      }

      .empty-calendar {
        padding: 40px;
        text-align: center;
      }

      .calendar-container {
        .calendar-day {
          min-height: 80px;
          padding: 4px;
          border: 1px solid #e4e7ed;
          border-radius: 4px;

          &.out-of-term {
            background-color: #f5f7fa;
            opacity: 0.5;
          }

          &.in-term {
            background-color: #ffffff;
          }

          &.has-schedule {
            background-color: #ecf5ff;
            border-color: #409eff;
          }

          .day-number {
            font-weight: bold;
            margin-bottom: 4px;
          }

          .day-schedules {
            .schedule-item {
              font-size: 12px;
              padding: 2px 4px;
              margin-bottom: 2px;
              background-color: #409eff;
              color: white;
              border-radius: 2px;
              overflow: hidden;
              text-overflow: ellipsis;
              white-space: nowrap;
              cursor: pointer;

              &:hover {
                background-color: #66b1ff;
              }
            }
          }

          &:hover {
            background-color: #f0f9ff;
            cursor: pointer;
          }
        }

        .calendar-tips {
          margin-top: 16px;
        }
      }
    }
  }
}
</style>

