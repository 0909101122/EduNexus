<template>
  <Page title="每日一练配置" description="维护学生每日任务、查看日历状态并手动录入题单">
    <div class="daily-practice-page">
      <el-card>
        <template #header>
          <div class="card-header">
            <span>任务日历</span>
            <div class="card-header__actions">
              <el-button type="primary" :loading="calendarLoading" @click="fetchCalendar">刷新</el-button>
            </div>
          </div>
        </template>
        <el-form :model="calendarFilters" label-width="90px" inline class="calendar-form">
          <el-form-item label="学生ID">
            <el-input v-model="calendarFilters.studentId" placeholder="必填：学生ID" style="width: 220px" />
          </el-form-item>
          <el-form-item label="学科">
            <el-select v-model="calendarFilters.subject" style="width: 160px">
              <el-option label="数学" value="数学" />
              <el-option label="语文" value="语文" />
              <el-option label="英语" value="英语" />
            </el-select>
          </el-form-item>
          <el-form-item label="月份">
            <el-date-picker
              v-model="calendarFilters.month"
              type="month"
              value-format="YYYY-MM"
              placeholder="选择月份"
              style="width: 160px"
            />
          </el-form-item>
          <el-form-item label="年级">
            <el-input v-model="calendarFilters.grade" placeholder="可选" style="width: 160px" />
          </el-form-item>
          <el-form-item label="学期">
            <el-select v-model="calendarFilters.term" clearable style="width: 140px">
              <el-option label="上学期" value="上学期" />
              <el-option label="下学期" value="下学期" />
            </el-select>
          </el-form-item>
          <el-form-item label="教材版">
            <el-input v-model="calendarFilters.textbookVersion" placeholder="可选" style="width: 160px" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="calendarLoading" @click="fetchCalendar">查询</el-button>
          </el-form-item>
        </el-form>
        <el-table
          :data="calendarData"
          v-loading="calendarLoading"
          border
          size="small"
          style="width: 100%"
        >
          <el-table-column prop="date" label="日期" width="120" />
          <el-table-column label="状态">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)" size="small">
                {{ row.statusLabel }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="补做">
            <template #default="{ row }">
              <el-tag v-if="row.makeupAllowed" type="warning" size="small">已解锁</el-tag>
              <span v-else>--</span>
            </template>
          </el-table-column>
          <el-table-column label="补做任务">
            <template #default="{ row }">
              <el-tag v-if="row.makeupTask" size="small" type="info">补做</el-tag>
              <span v-else>--</span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-card>
        <template #header>
          <div class="card-header">
            <span>手动创建每日一练</span>
          </div>
        </template>
        <el-form ref="formRef" :model="formModel" :rules="formRules" label-width="120px">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="学生ID" prop="studentId">
                <el-input v-model="formModel.studentId" placeholder="请输入学生ID" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="任务日期" prop="taskDate">
                <el-date-picker
                  v-model="formModel.taskDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  placeholder="请选择日期"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="学科" prop="subject">
                <el-select v-model="formModel.subject">
                  <el-option label="数学" value="数学" />
                  <el-option label="语文" value="语文" />
                  <el-option label="英语" value="英语" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="年级" prop="grade">
                <el-input v-model="formModel.grade" placeholder="如：高一" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="学期" prop="term">
                <el-select v-model="formModel.term">
                  <el-option label="上学期" value="上学期" />
                  <el-option label="下学期" value="下学期" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span=12>
              <el-form-item label="教材版本" prop="textbookVersion">
                <el-input v-model="formModel.textbookVersion" placeholder="如：人教版" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="允许补做">
                <el-switch v-model="formModel.makeupAllowed" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="补做任务">
                <el-switch v-model="formModel.makeupTask" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="难度兜底原因">
            <el-input
              v-model="formModel.difficultyFallbackReason"
              type="textarea"
              :rows="2"
              placeholder="若高难度题不足，可填写说明"
            />
          </el-form-item>

          <el-divider content-position="left">题目列表（最多 10 题，至少 1 题）</el-divider>
          <el-table :data="questionList" border size="small" class="question-table">
            <el-table-column label="#" width="50">
              <template #default="{ $index }">
                {{ $index + 1 }}
              </template>
            </el-table-column>
            <el-table-column label="题目ID">
              <template #default="{ row }">
                <el-input v-model="row.questionId" placeholder="题目ID" />
              </template>
            </el-table-column>
            <el-table-column label="难度" width="120">
              <template #default="{ row }">
                <el-input-number v-model="row.difficultyLevel" :min="1" :max="5" />
              </template>
            </el-table-column>
            <el-table-column label="章/节" width="240">
              <template #default="{ row }">
                <div class="chapter-scope-input">
                  <el-input v-model="row.chapterId" placeholder="章ID" />
                  <el-input v-model="row.sectionId" placeholder="节ID" />
                </div>
              </template>
            </el-table-column>
            <el-table-column width="80">
              <template #default="{ $index }">
                <el-button
                  type="danger"
                  link
                  :disabled="questionList.length === 1"
                  @click="removeQuestion($index)"
                >
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button type="primary" text @click="addQuestion">新增题目</el-button>

          <el-divider content-position="left">章节范围（可选）</el-divider>
          <el-table :data="chapterScopeList" border size="small" class="question-table">
            <el-table-column label="章ID">
              <template #default="{ row }">
                <el-input v-model="row.chapterId" placeholder="章ID" />
              </template>
            </el-table-column>
            <el-table-column label="节ID">
              <template #default="{ row }">
                <el-input v-model="row.sectionId" placeholder="节ID" />
              </template>
            </el-table-column>
            <el-table-column label="章名称">
              <template #default="{ row }">
                <el-input v-model="row.chapterName" placeholder="章节名称" />
              </template>
            </el-table-column>
            <el-table-column label="节名称">
              <template #default="{ row }">
                <el-input v-model="row.sectionName" placeholder="节名称" />
              </template>
            </el-table-column>
            <el-table-column width="80">
              <template #default="{ $index }">
                <el-button
                  type="danger"
                  link
                  :disabled="chapterScopeList.length === 0"
                  @click="removeChapterScope($index)"
                >
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button type="primary" text @click="addChapterScope">新增章节</el-button>

          <div class="form-actions">
            <el-button type="primary" :loading="submitLoading" @click="handleCreate">保存任务</el-button>
            <el-button @click="resetForm">重置</el-button>
          </div>
        </el-form>
      </el-card>
    </div>
  </Page>
</template>

<script lang="ts" setup>
import { ElMessage } from 'element-plus';
import dayjs from 'dayjs';
import { Page } from '@vben/common-ui';
import { reactive, ref } from 'vue';

import {
  dailyPracticeApi,
  type DailyPracticeCalendarDay,
  type DailyPracticeChapterScopePayload,
  type DailyPracticeQuestionPayload,
  type DailyPracticeTaskCreatePayload,
  type TermValue,
} from '#/api/daily-practice';

const calendarFilters = reactive({
  studentId: '',
  subject: '数学',
  month: dayjs().format('YYYY-MM'),
  grade: '',
  term: '上学期' as TermValue | '',
  textbookVersion: '',
});

const calendarData = ref<DailyPracticeCalendarDay[]>([]);
const calendarLoading = ref(false);

const fetchCalendar = async () => {
  if (!calendarFilters.studentId) {
    ElMessage.warning('请输入学生ID后再查询日历');
    return;
  }
  try {
    calendarLoading.value = true;
    const params = {
      studentId: calendarFilters.studentId,
      subject: calendarFilters.subject,
      month: calendarFilters.month,
      grade: calendarFilters.grade || undefined,
      term: calendarFilters.term || undefined,
      textbookVersion: calendarFilters.textbookVersion || undefined,
    };
    const data = await dailyPracticeApi.getCalendar(params);
    calendarData.value = data.days;
  } finally {
    calendarLoading.value = false;
  }
};

const formRef = ref();
const formModel = reactive<DailyPracticeTaskCreatePayload>({
  studentId: '',
  subject: '数学',
  grade: '',
  term: '上学期',
  textbookVersion: '',
  taskDate: '',
  makeupAllowed: false,
  makeupTask: false,
  questions: [],
  chapterScope: [],
});

const formRules = {
  studentId: [{ required: true, message: '学生ID必填', trigger: 'blur' }],
  subject: [{ required: true, message: '请选择学科', trigger: 'change' }],
  grade: [{ required: true, message: '年级必填', trigger: 'blur' }],
  term: [{ required: true, message: '请选择学期', trigger: 'change' }],
  textbookVersion: [{ required: true, message: '教材版本必填', trigger: 'blur' }],
  taskDate: [{ required: true, message: '请选择任务日期', trigger: 'change' }],
};

const questionList = ref<DailyPracticeQuestionPayload[]>([
  { questionId: '', sequence: 1, difficultyLevel: 3 },
]);
const chapterScopeList = ref<DailyPracticeChapterScopePayload[]>([]);

const addQuestion = () => {
  questionList.value.push({
    questionId: '',
    sequence: questionList.value.length + 1,
    difficultyLevel: 3,
  });
};

const removeQuestion = (index: number) => {
  if (questionList.value.length === 1) {
    ElMessage.warning('至少保留一题');
    return;
  }
  questionList.value.splice(index, 1);
  questionList.value.forEach((item, idx) => {
    item.sequence = idx + 1;
  });
};

const addChapterScope = () => {
  chapterScopeList.value.push({
    chapterId: '',
    sectionId: '',
    chapterName: '',
    sectionName: '',
  });
};

const removeChapterScope = (index: number) => {
  chapterScopeList.value.splice(index, 1);
};

const resetForm = () => {
  formRef.value?.resetFields?.();
  formModel.taskDate = '';
  formModel.makeupTask = false;
  formModel.makeupAllowed = false;
  formModel.difficultyFallbackReason = '';
  questionList.value = [{ questionId: '', sequence: 1, difficultyLevel: 3 }];
  chapterScopeList.value = [];
};

const submitLoading = ref(false);

const handleCreate = async () => {
  await formRef.value?.validate?.();
  if (questionList.value.some((item) => !item.questionId)) {
    ElMessage.error('题目ID不能为空');
    return;
  }
  try {
    submitLoading.value = true;
    const payload: DailyPracticeTaskCreatePayload = {
      ...formModel,
      questions: questionList.value.map((item, index) => ({
        ...item,
        sequence: index + 1,
      })),
      chapterScope:
        chapterScopeList.value.length > 0
          ? chapterScopeList.value.filter(
              (item) => item.chapterId || item.sectionId || item.chapterName || item.sectionName,
            )
          : undefined,
    };
    await dailyPracticeApi.createTask(payload);
    ElMessage.success('任务创建成功');
    fetchCalendar();
    resetForm();
  } finally {
    submitLoading.value = false;
  }
};

const statusTagType = (status: string) => {
  if (status === 'DONE') return 'success';
  if (status === 'MAKEUP_DONE') return 'success';
  if (status === 'MAKEUP_PENDING') return 'warning';
  return 'info';
};
</script>

<style scoped>
.daily-practice-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chapter-scope-input {
  display: flex;
  gap: 8px;
}

.question-table {
  margin-bottom: 12px;
}

.form-actions {
  margin-top: 16px;
  display: flex;
  gap: 12px;
}
</style>

