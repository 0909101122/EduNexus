<template>
  <Page title="学期日程配置" description="集中维护学年/学期的默认起止日期与偏移，供章节和每日一练统一引用">
    <div class="term-config-page">
      <el-card class="filter-card">
        <el-form :inline="true" :model="filters" label-width="80px">
          <el-form-item label="学年">
            <el-select
              v-model="filters.academicYear"
              placeholder="全部"
              filterable
              allow-create
              clearable
              style="width: 160px"
            >
              <el-option v-for="year in academicYearOptions" :key="year" :label="year" :value="year" />
            </el-select>
          </el-form-item>
          <el-form-item label="学期">
            <el-select
              v-model="filters.term"
              placeholder="全部"
              clearable
              style="width: 140px"
            >
              <el-option label="上学期" value="上学期" />
              <el-option label="下学期" value="下学期" />
            </el-select>
          </el-form-item>
          <el-form-item label="学科">
            <el-select
              v-model="filters.subject"
              placeholder="全部"
              filterable
              allow-create
              clearable
              style="width: 140px"
            >
              <el-option v-for="subject in subjectOptions" :key="subject" :label="subject" :value="subject" />
            </el-select>
          </el-form-item>
          <el-form-item label="年级">
            <el-select
              v-model="filters.grade"
              placeholder="全部"
              filterable
              allow-create
              clearable
              style="width: 140px"
            >
              <el-option v-for="grade in gradeOptions" :key="grade" :label="grade" :value="grade" />
            </el-select>
          </el-form-item>
          <el-form-item label="教材版">
            <el-select
              v-model="filters.textbookVersion"
              placeholder="全部"
              filterable
              allow-create
              clearable
              style="width: 160px"
            >
              <el-option v-for="version in textbookOptions" :key="version" :label="version" :value="version" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="filters.enabled" placeholder="全部" clearable style="width: 120px">
              <el-option label="仅启用" :value="true" />
              <el-option label="仅禁用" :value="false" />
            </el-select>
          </el-form-item>
          <el-form-item class="filter-actions">
            <el-button type="primary" @click="handleSearch">
              查询
            </el-button>
            <el-button @click="handleReset">
              重置
            </el-button>
            <el-button type="success" @click="openCreate">
              <el-icon><Plus /></el-icon>
              新建配置
            </el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card>
        <el-table
          :data="tableData"
          v-loading="loading"
          border
          style="width: 100%"
        >
          <el-table-column label="学年 / 学期" min-width="180">
            <template #default="{ row }">
              <div class="cell-major">{{ row.academicYear }}</div>
              <small class="cell-minor">{{ row.term }}</small>
            </template>
          </el-table-column>
          <el-table-column label="学科 / 年级" min-width="180">
            <template #default="{ row }">
              <div class="cell-major">{{ row.subject }}</div>
              <small class="cell-minor">{{ row.grade }}</small>
            </template>
          </el-table-column>
          <el-table-column prop="textbookVersion" label="教材版本" min-width="140" />
          <el-table-column label="默认起止日期" min-width="210">
            <template #default="{ row }">
              <span>{{ row.defaultStartDate }} ~ {{ row.defaultEndDate }}</span>
            </template>
          </el-table-column>
          <el-table-column label="全局偏移" width="120">
            <template #default="{ row }">
              <el-tag size="small" type="info">
                {{ formatOffset(row.globalOffsetDays) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="row.isEnabled ? 'success' : 'warning'">
                {{ row.isEnabled ? '启用' : '禁用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="最后修改" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">
              <div>{{ row.updatedTime || '--' }}</div>
              <small class="cell-minor">{{ row.updatedBy || '系统' }}</small>
            </template>
          </el-table-column>
          <el-table-column label="备注" min-width="180" show-overflow-tooltip prop="remark" />
          <el-table-column label="操作" width="280" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="primary" link @click="openEdit(row)">
                编辑
              </el-button>
              <el-button size="small" type="success" link @click="copyToNextYear(row)">
                复制到下一学年
              </el-button>
              <el-button size="small" type="warning" link @click="toggleStatus(row)">
                {{ row.isEnabled ? '禁用' : '启用' }}
              </el-button>
              <el-button size="small" type="info" link @click="openLogDrawer(row)">
                操作日志
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          style="margin-top: 16px; justify-content: flex-end"
          @current-change="fetchConfigs"
          @size-change="handleSizeChange"
        />
      </el-card>

      <el-dialog
        v-model="dialogVisible"
        :title="dialogTitle"
        width="640px"
        destroy-on-close
        @close="resetForm"
      >
        <el-form :model="formModel" :rules="formRules" ref="formRef" label-width="100px">
          <el-form-item label="学年" prop="academicYear">
            <el-input v-model="formModel.academicYear" placeholder="如 2025-2026" />
          </el-form-item>
          <el-form-item label="学期" prop="term">
            <el-select v-model="formModel.term">
              <el-option label="上学期" value="上学期" />
              <el-option label="下学期" value="下学期" />
            </el-select>
          </el-form-item>
          <el-form-item label="学科" prop="subject">
            <el-select v-model="formModel.subject" filterable allow-create default-first-option>
              <el-option v-for="subject in subjectOptions" :key="subject" :label="subject" :value="subject" />
            </el-select>
          </el-form-item>
          <el-form-item label="年级" prop="grade">
            <el-select v-model="formModel.grade" filterable allow-create default-first-option>
              <el-option v-for="grade in gradeOptions" :key="grade" :label="grade" :value="grade" />
            </el-select>
          </el-form-item>
          <el-form-item label="教材版本" prop="textbookVersion">
            <el-select v-model="formModel.textbookVersion" filterable allow-create default-first-option>
              <el-option
                v-for="version in textbookOptions"
                :key="version"
                :label="version"
                :value="version"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="开始日期" prop="defaultStartDate">
            <el-date-picker
              v-model="formModel.defaultStartDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="结束日期" prop="defaultEndDate">
            <el-date-picker
              v-model="formModel.defaultEndDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="全局偏移">
            <el-input-number
              v-model="formModel.globalOffsetDays"
              :min="-30"
              :max="30"
              :step="1"
              controls-position="right"
              style="width: 100%"
            />
            <small class="form-tip">正数表示整体向后延迟，负数表示向前提早</small>
          </el-form-item>
          <el-form-item label="启用状态">
            <el-switch
              v-model="formModel.isEnabled"
              inline-prompt
              active-text="启用"
              inactive-text="禁用"
            />
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="formModel.remark" :rows="3" type="textarea" placeholder="可选填写" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit">
            {{ editingId ? '保存修改' : '立即创建' }}
          </el-button>
        </template>
      </el-dialog>

      <el-drawer
        v-model="logDrawerVisible"
        title="操作日志"
        direction="rtl"
        size="480px"
      >
        <div class="log-header">
          <div class="log-title">{{ currentLogTarget?.academicYear }} · {{ currentLogTarget?.term }}</div>
          <p class="log-subtitle">
            {{ currentLogTarget?.subject }} / {{ currentLogTarget?.grade }} / {{ currentLogTarget?.textbookVersion }}
          </p>
        </div>
        <el-timeline v-loading="logLoading" v-if="logList.length">
          <el-timeline-item
            v-for="item in logList"
            :key="item.id"
            :timestamp="item.createdTime"
            :type="timelineType(item.operationType)"
          >
            <div class="log-item">
              <div class="log-item__title">
                {{ operationLabel(item.operationType) }} · {{ item.operatorName || item.operatorId || '系统' }}
              </div>
              <div class="log-item__body">
                <div v-if="item.beforePayload" class="log-json">
                  <strong>Before:</strong>
                  <pre>{{ formatJson(item.beforePayload) }}</pre>
                </div>
                <div v-if="item.afterPayload" class="log-json">
                  <strong>After:</strong>
                  <pre>{{ formatJson(item.afterPayload) }}</pre>
                </div>
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无操作记录" />
      </el-drawer>
    </div>
  </Page>
</template>

<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus } from '@element-plus/icons-vue';
import { Page } from '@vben/common-ui';

import {
  academicTermConfigApi,
  type AcademicTermConfig,
  type AcademicTermConfigLog,
  type AcademicTermConfigQuery,
  type TermValue,
} from '#/api/academic-term-config';

const subjectOptions = ['数学', '语文', '英语', '物理', '化学', '生物'];
const gradeOptions = [
  '一年级',
  '二年级',
  '三年级',
  '四年级',
  '五年级',
  '六年级',
  '初一',
  '初二',
  '初三',
  '高一',
  '高二',
  '高三',
];
const textbookOptions = ['人教版', '苏教版', '北师大版', '沪教版', '粤教版'];

const filters = reactive<{
  academicYear: string;
  term: TermValue | '';
  subject: string;
  grade: string;
  textbookVersion: string;
  enabled: boolean | '';
}>({
  academicYear: '',
  term: '',
  subject: '',
  grade: '',
  textbookVersion: '',
  enabled: '',
});

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0,
});

const loading = ref(false);
const tableData = ref<AcademicTermConfig[]>([]);
const academicYearOptions = ref<string[]>([]);

const dialogVisible = ref(false);
const formRef = ref();
const editingId = ref<string | null>(null);
const isCopyMode = ref(false);
const formModel = reactive({
  academicYear: '',
  term: '上学期' as TermValue,
  subject: '',
  grade: '',
  textbookVersion: '',
  defaultStartDate: '',
  defaultEndDate: '',
  globalOffsetDays: 0,
  isEnabled: true,
  remark: '',
});

const dialogTitle = computed(() => {
  if (editingId.value) {
    return '编辑学期配置';
  }
  if (isCopyMode.value) {
    return '复制到下一学年';
  }
  return '新增学期配置';
});

const formRules = {
  academicYear: [{ required: true, message: '请输入学年', trigger: 'blur' }],
  term: [{ required: true, message: '请选择学期', trigger: 'change' }],
  subject: [{ required: true, message: '请选择学科', trigger: 'change' }],
  grade: [{ required: true, message: '请选择年级', trigger: 'change' }],
  textbookVersion: [{ required: true, message: '请选择教材版本', trigger: 'change' }],
  defaultStartDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  defaultEndDate: [
    { required: true, message: '请选择结束日期', trigger: 'change' },
    {
      validator: (_: unknown, value: string, callback: (err?: Error) => void) => {
        if (value && formModel.defaultStartDate && value < formModel.defaultStartDate) {
          callback(new Error('结束日期需大于或等于开始日期'));
          return;
        }
        callback();
      },
      trigger: 'change',
    },
  ],
};

const logDrawerVisible = ref(false);
const logLoading = ref(false);
const logList = ref<AcademicTermConfigLog[]>([]);
const currentLogTarget = ref<AcademicTermConfig | null>(null);

const fetchConfigs = async () => {
  try {
    loading.value = true;
    const params: AcademicTermConfigQuery = {
      current: pagination.current,
      size: pagination.size,
    };
    if (filters.academicYear) {
      params.academicYear = filters.academicYear;
    }
    if (filters.term) {
      params.term = filters.term;
    }
    if (filters.subject) {
      params.subject = filters.subject;
    }
    if (filters.grade) {
      params.grade = filters.grade;
    }
    if (filters.textbookVersion) {
      params.textbookVersion = filters.textbookVersion;
    }
    if (filters.enabled !== '') {
      params.enabled = filters.enabled as boolean;
    }
    const res = await academicTermConfigApi.getPage(params);
    tableData.value = res.records ?? [];
    pagination.total = res.total ?? 0;
    syncAcademicYears();
  } catch (error: any) {
    ElMessage.error(error?.message || '加载学期配置失败');
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  pagination.current = 1;
  fetchConfigs();
};

const handleReset = () => {
  filters.academicYear = '';
  filters.term = '';
  filters.subject = '';
  filters.grade = '';
  filters.textbookVersion = '';
  filters.enabled = '';
  handleSearch();
};

const handleSizeChange = () => {
  pagination.current = 1;
  fetchConfigs();
};

const formatOffset = (value: number) => {
  if (!value) return '0 天';
  return `${value > 0 ? '+' : ''}${value} 天`;
};

const openCreate = () => {
  editingId.value = null;
  isCopyMode.value = false;
  resetForm();
  dialogVisible.value = true;
};

const openEdit = (row: AcademicTermConfig) => {
  if (!row.id) return;
  editingId.value = row.id;
  isCopyMode.value = false;
  Object.assign(formModel, {
    academicYear: row.academicYear,
    term: row.term,
    subject: row.subject,
    grade: row.grade,
    textbookVersion: row.textbookVersion,
    defaultStartDate: row.defaultStartDate,
    defaultEndDate: row.defaultEndDate,
    globalOffsetDays: row.globalOffsetDays,
    isEnabled: row.isEnabled,
    remark: row.remark || '',
  });
  dialogVisible.value = true;
};

const copyToNextYear = (row: AcademicTermConfig) => {
  editingId.value = null;
  isCopyMode.value = true;
  const nextYear = calcNextAcademicYear(row.academicYear);
  Object.assign(formModel, {
    academicYear: nextYear,
    term: row.term,
    subject: row.subject,
    grade: row.grade,
    textbookVersion: row.textbookVersion,
    defaultStartDate: row.defaultStartDate,
    defaultEndDate: row.defaultEndDate,
    globalOffsetDays: row.globalOffsetDays,
    isEnabled: false,
    remark: row.remark || '',
  });
  dialogVisible.value = true;
};

const calcNextAcademicYear = (year: string) => {
  const parts = year.split('-').map((item) => Number(item));
  if (parts.length === 2 && parts.every((num) => !Number.isNaN(num))) {
    const [start, end] = parts as [number, number];
    return `${start + 1}-${end + 1}`;
  }
  return year;
};

const resetForm = () => {
  formRef.value?.resetFields?.();
  Object.assign(formModel, {
    academicYear: '',
    term: '上学期' as TermValue,
    subject: '',
    grade: '',
    textbookVersion: '',
    defaultStartDate: '',
    defaultEndDate: '',
    globalOffsetDays: 0,
    isEnabled: true,
    remark: '',
  });
};

const handleSubmit = async () => {
  try {
    await formRef.value?.validate();
    const payload = {
      ...formModel,
      globalOffsetDays: formModel.globalOffsetDays ?? 0,
    };
    if (editingId.value) {
      await academicTermConfigApi.update(editingId.value, payload);
      ElMessage.success('更新成功');
    } else {
      await academicTermConfigApi.create(payload);
      ElMessage.success('创建成功');
    }
    dialogVisible.value = false;
    fetchConfigs();
  } catch (error: any) {
    if (error?.message) {
      ElMessage.error(error.message);
    }
  }
};

const toggleStatus = async (row: AcademicTermConfig) => {
  if (!row.id) return;
  const target = row.isEnabled ? '禁用' : '启用';
  try {
    await ElMessageBox.confirm(`确定要${target}当前配置吗？`, '提示', {
      type: 'warning',
    });
    await academicTermConfigApi.updateStatus(row.id, !row.isEnabled);
    ElMessage.success(`${target}成功`);
    fetchConfigs();
  } catch (error: any) {
    if (error?.message && error?.message !== 'cancel') {
      ElMessage.error(error.message);
    }
  }
};

const openLogDrawer = async (row: AcademicTermConfig) => {
  currentLogTarget.value = row;
  logDrawerVisible.value = true;
  await loadLogs(row.id!);
};

const loadLogs = async (id: string) => {
  try {
    logLoading.value = true;
    logList.value = await academicTermConfigApi.getLogs(id, 50);
  } catch (error: any) {
    ElMessage.error(error?.message || '加载日志失败');
    logList.value = [];
  } finally {
    logLoading.value = false;
  }
};

const operationLabel = (type: AcademicTermConfigLog['operationType']) => {
  switch (type) {
    case 'CREATE':
      return '创建';
    case 'UPDATE':
      return '编辑';
    case 'ENABLE':
      return '启用';
    case 'DISABLE':
      return '禁用';
    default:
      return type;
  }
};

const timelineType = (type: AcademicTermConfigLog['operationType']) => {
  if (type === 'ENABLE') return 'success';
  if (type === 'DISABLE') return 'warning';
  if (type === 'UPDATE') return 'info';
  return 'primary';
};

const formatJson = (payload?: string) => {
  if (!payload) return '';
  try {
    return JSON.stringify(JSON.parse(payload), null, 2);
  } catch {
    return payload;
  }
};

const syncAcademicYears = () => {
  const years = new Set<string>();
  tableData.value.forEach((item) => years.add(item.academicYear));
  academicYearOptions.value = Array.from(years).sort();
};

onMounted(() => {
  fetchConfigs();
});
</script>

<style scoped>
.term-config-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.filter-card {
  margin-bottom: 0;
}

.filter-actions {
  margin-left: auto;
}

.cell-major {
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.cell-minor {
  color: var(--el-text-color-secondary);
}

.form-tip {
  margin-left: 12px;
  color: var(--el-text-color-secondary);
}

.log-header {
  margin-bottom: 16px;
}

.log-title {
  font-size: 18px;
  font-weight: 600;
}

.log-subtitle {
  margin: 4px 0 0;
  color: var(--el-text-color-secondary);
}

.log-item__title {
  font-weight: 600;
  margin-bottom: 4px;
}

.log-item__body {
  border-left: 2px solid var(--el-border-color-light);
  padding-left: 12px;
}

.log-json {
  margin-bottom: 8px;
}

.log-json pre {
  background: var(--el-fill-color-light);
  padding: 8px;
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-word;
}
</style>

