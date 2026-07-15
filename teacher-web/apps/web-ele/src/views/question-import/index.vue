<script setup lang="ts">
import type { ElTable, UploadUserFile } from 'element-plus';

import type { QuestionImportVO } from '#/api/question-import';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { Refresh, UploadFilled } from '@element-plus/icons-vue';
import { ElMessage, ElMessageBox } from 'element-plus';

import { questionImportApi } from '#/api/question-import';

const editionOptions = [
  '人教版',
  '苏教版',
  '北师大版',
  '沪教版',
  '浙教版',
  '冀教版',
  '鲁教版',
  '湘教版',
  '粤教版',
  '华师大版',
];

// 上传
const router = useRouter();
const uploadRef = ref();
const uploading = ref(false);
const uploadForm = reactive({
  file: null as File | null,
  grade: '',
  subjectType: '', // ⭐ 学科
  semester: '', // ⭐ 学期（选填）
  edition: '',
  remark: '',
  enableQuestionTypeTransform: false,
  sourceQuestionType: 'UNKNOWN',
  targetQuestionType: 'KEEP_ORIGINAL',
  hasAnswer: false,
  hasAnalysis: false,
  needAiQuestionType: false,
  needAiKnowledgePoint: false,
  forceConvertBlankToChoice: false,
});

// 列表
const tableRef = ref<InstanceType<typeof ElTable> | null>(null);
const loading = ref(false);
const importList = ref<QuestionImportVO[]>([]);
const searchForm = reactive({
  status: undefined as string | undefined,
});
const pagination = reactive({
  page: 1,
  pageSize: 20,
  total: 0,
});

// 详情
const detailVisible = ref(false);
const currentRecord = ref<null | QuestionImportVO>(null);

// 处理文件变化
const handleFileChange = (file: UploadUserFile) => {
  uploadForm.file = file.raw as File;
};

// 处理文件超出限制
const handleExceed = () => {
  ElMessage.warning('只能上传一个文件');
};

// 清除文件
const handleClearFile = () => {
  uploadRef.value?.clearFiles();
  uploadForm.file = null;
  uploadForm.grade = '';
  uploadForm.subjectType = '';
  uploadForm.semester = '';
  uploadForm.edition = '';
  uploadForm.remark = '';
  uploadForm.enableQuestionTypeTransform = false;
  uploadForm.sourceQuestionType = 'UNKNOWN';
  uploadForm.targetQuestionType = 'KEEP_ORIGINAL';
  uploadForm.hasAnswer = false;
  uploadForm.hasAnalysis = false;
  uploadForm.needAiQuestionType = false;
  uploadForm.needAiKnowledgePoint = false;
  uploadForm.forceConvertBlankToChoice = false;
};

const handleAiQuestionTypeChange = (value: boolean) => {
  if (!value) {
    uploadForm.needAiKnowledgePoint = false;
  }
};

const handleAiKnowledgePointChange = (value: boolean) => {
  if (value && !uploadForm.needAiQuestionType) {
    ElMessage.warning('请先开启 AI 题型识别');
    uploadForm.needAiKnowledgePoint = false;
  }
};

// 上传并分析
const handleUpload = async () => {
  if (!uploadForm.file) {
    ElMessage.warning('请选择要上传的文件');
    return;
  }

  if (!uploadForm.grade) {
    ElMessage.warning('请选择年级');
    return;
  }

  if (!uploadForm.subjectType) {
    ElMessage.warning('请选择学科');
    return;
  }

  if (uploadForm.needAiQuestionType && !uploadForm.edition) {
    ElMessage.warning('启用 AI 辅助时必须选择教材版本');
    return;
  }

  // 检查文件大小（30MB - 与后端配置 application.yml 中的 file.upload.max-file-size 保持一致）
  const maxSize = 200 * 1024 * 1024;
  if (uploadForm.file.size > maxSize) {
    ElMessage.error('文件大小不能超过 200MB');
    return;
  }

  try {
    uploading.value = true;

    const sourceQuestionTypeParam = uploadForm.enableQuestionTypeTransform
      ? uploadForm.sourceQuestionType || undefined
      : undefined;
    const targetQuestionTypeParam = uploadForm.enableQuestionTypeTransform
      ? uploadForm.targetQuestionType || undefined
      : undefined;

    // 上传文件
    const uploadResult = await questionImportApi.uploadFile(
      uploadForm.file,
      uploadForm.grade,
      uploadForm.subjectType,
      uploadForm.semester || undefined, // 学期选填
      uploadForm.edition || undefined,
      uploadForm.remark,
      sourceQuestionTypeParam,
      targetQuestionTypeParam,
      uploadForm.hasAnswer,
      uploadForm.hasAnalysis,
      uploadForm.needAiQuestionType,
      uploadForm.needAiKnowledgePoint,
      uploadForm.forceConvertBlankToChoice,
    );

    ElMessage.success('文件上传成功');

    // 自动开始分析
    if (uploadResult.id) {
      await questionImportApi.startAnalysis(uploadResult.id);
      ElMessage.success('分析任务已启动');
    }

    // 清空表单
    handleClearFile();

    // 刷新列表
    await loadImportList();
  } catch (error: any) {
    ElMessage.error(error.message || '上传失败');
  } finally {
    uploading.value = false;
  }
};

const selectedRecords = ref<QuestionImportVO[]>([]);
const selectedRecordIds = computed(() =>
  selectedRecords.value.map((item) => item.id),
);

const clearSelection = () => {
  selectedRecords.value = [];
  tableRef.value?.clearSelection();
};

const handleSelectionChange = (rows: QuestionImportVO[]) => {
  selectedRecords.value = rows;
};

// 加载导入记录列表
const loadImportList = async () => {
  try {
    loading.value = true;

    const result = await questionImportApi.getImportList(
      pagination.page,
      pagination.pageSize,
      searchForm.status,
    );

    importList.value = result.list || [];
    pagination.total = result.total || 0;
    clearSelection();
  } catch (error: any) {
    ElMessage.error(error.message || '加载失败');
    console.error('加载导入记录失败:', error);
  } finally {
    loading.value = false;
  }
};

// 开始分析
const handleStartAnalysis = async (row: QuestionImportVO) => {
  try {
    await questionImportApi.startAnalysis(row.id);
    ElMessage.success('分析任务已启动');
    await loadImportList();
  } catch (error: any) {
    ElMessage.error(error.message || '启动分析失败');
  }
};

// 确认导入
const handleConfirm = (row: QuestionImportVO) => {
  router.push(`/question-bank/import-confirm/${row.id}`);
};

// 查看已确认的导入记录（只读模式）
const handleView = (row: QuestionImportVO) => {
  router.push(`/question-bank/import-confirm/${row.id}`);
};

// 查看详情
const handleViewDetail = async (row: QuestionImportVO) => {
  try {
    currentRecord.value = await questionImportApi.getImportDetail(row.id);
    detailVisible.value = true;
  } catch (error: any) {
    ElMessage.error(error.message || '加载详情失败');
  }
};

// 删除
const handleDelete = async (row: QuestionImportVO) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除导入记录"${row.fileName}"吗？`,
      '提示',
      {
        type: 'warning',
      },
    );

    await questionImportApi.deleteImport(row.id);
    ElMessage.success('删除成功');
    await loadImportList();
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '删除失败');
    }
  }
};

// 批量删除
const handleBatchDelete = async () => {
  if (selectedRecordIds.value.length === 0) {
    ElMessage.warning('请选择要删除的导入记录');
    return;
  }
  try {
    await ElMessageBox.confirm(
      `已选择 ${selectedRecordIds.value.length} 条导入记录，确认删除并清理本地文件吗？`,
      '提示',
      {
        type: 'warning',
      },
    );
    await questionImportApi.batchDelete(selectedRecordIds.value);
    ElMessage.success('批量删除成功');
    await loadImportList();
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '批量删除失败');
    }
  }
};

// 格式化文件大小
const formatFileSize = (size: number): string => {
  if (!size) return '-';
  if (size < 1024) return `${size} B`;
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(2)} KB`;
  return `${(size / (1024 * 1024)).toFixed(2)} MB`;
};

// 格式化日期时间
const formatDateTime = (dateTime: string): string => {
  if (!dateTime) return '-';
  return dateTime.replace('T', ' ').slice(0, 19);
};

// 获取状态类型
const getStatusType = (status: string): string => {
  const types: Record<string, string> = {
    PENDING: 'info',
    PROCESSING: 'warning',
    PARSED: 'warning',
    CONFIRMED: 'success',
    FAILED: 'danger',
  };
  return types[status] || 'info';
};

// 获取状态文本
const getStatusText = (status: string): string => {
  const texts: Record<string, string> = {
    PENDING: '等待处理',
    PROCESSING: '处理中',
    PARSED: '成功—待确认',
    CONFIRMED: '成功—已确认',
    FAILED: '失败',
  };
  return texts[status] || status;
};

// 定时刷新（处理中的记录）
let refreshTimer: NodeJS.Timeout | null = null;
const startAutoRefresh = () => {
  if (refreshTimer) {
    clearInterval(refreshTimer);
  }

  refreshTimer = setInterval(async () => {
    const hasProcessing = importList.value.some(
      (item) => item.status === 'PROCESSING',
    );
    if (hasProcessing) {
      await loadImportList();
    }
  }, 3000); // 每3秒刷新一次
};

// 初始化
onMounted(async () => {
  await loadImportList();
  startAutoRefresh();
});
</script>

<template>
  <div class="question-import-container">
    <!-- 上传区域 -->
    <el-card class="upload-card">
      <template #header>
        <div class="card-header">
          <span>上传试卷</span>
        </div>
      </template>

      <el-upload
        ref="uploadRef"
        class="upload-area"
        drag
        :auto-upload="false"
        :limit="1"
        :on-change="handleFileChange"
        :on-exceed="handleExceed"
        accept=".txt,.pdf,.doc,.docx,.jpg,.jpeg,.png"
      >
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">拖拽文件到此处或<em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip">
            支持 txt、pdf、doc、docx、jpg、png 格式，文件大小不超过 200MB
          </div>
        </template>
      </el-upload>

      <el-form :model="uploadForm" label-width="100px" style="margin-top: 20px">
        <el-form-item label="年级" required>
          <el-select
            v-model="uploadForm.grade"
            placeholder="请选择年级"
            style="width: 200px"
          >
            <el-option label="一年级" value="一年级" />
            <el-option label="二年级" value="二年级" />
            <el-option label="三年级" value="三年级" />
            <el-option label="四年级" value="四年级" />
            <el-option label="五年级" value="五年级" />
            <el-option label="六年级" value="六年级" />
            <el-option label="初一" value="初一" />
            <el-option label="初二" value="初二" />
            <el-option label="初三" value="初三" />
            <el-option label="高一" value="高一" />
            <el-option label="高二" value="高二" />
            <el-option label="高三" value="高三" />
          </el-select>
        </el-form-item>

        <el-form-item label="学科" required>
          <el-select
            v-model="uploadForm.subjectType"
            placeholder="请选择学科"
            style="width: 200px"
          >
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
            <el-option label="物理" value="物理" />
            <el-option label="化学" value="化学" />
            <el-option label="生物" value="生物" />
            <el-option label="历史" value="历史" />
            <el-option label="地理" value="地理" />
            <el-option label="政治" value="政治" />
          </el-select>
        </el-form-item>

        <el-form-item label="学期">
          <el-select
            v-model="uploadForm.semester"
            placeholder="请选择学期（选填）"
            clearable
            style="width: 200px"
          >
            <el-option label="上册" value="上册" />
            <el-option label="下册" value="下册" />
          </el-select>
        </el-form-item>

        <el-form-item
          label="教材版本"
          :required="uploadForm.needAiQuestionType"
        >
          <el-select
            v-model="uploadForm.edition"
            placeholder="请选择教材版本"
            clearable
            style="width: 200px"
          >
            <el-option
              v-for="item in editionOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
          <div class="form-tip">
            启用 AI 辅助时请务必选择教材版本，便于题型/知识点自动定位。
          </div>
        </el-form-item>

        <el-form-item label="包含答案">
          <el-radio-group v-model="uploadForm.hasAnswer">
            <el-radio :value="true">是</el-radio>
            <el-radio :value="false">否</el-radio>
          </el-radio-group>
          <div class="form-tip">
            如果选择"是"，系统只会提取文件中的答案，不会调用 AI 重新生成。
          </div>
        </el-form-item>

        <el-form-item label="包含解析">
          <el-radio-group v-model="uploadForm.hasAnalysis">
            <el-radio :value="true">是</el-radio>
            <el-radio :value="false">否</el-radio>
          </el-radio-group>
          <div class="form-tip">
            如果选择"是"，系统只会提取文件中的解析，不会调用 AI 重新生成。
          </div>
        </el-form-item>

        <el-form-item label="AI 辅助">
          <el-checkbox
            v-model="uploadForm.needAiQuestionType"
            @change="handleAiQuestionTypeChange"
          >
            需要 AI 识别题型 / 难度 / 预估用时
          </el-checkbox>
          <el-checkbox
            v-model="uploadForm.needAiKnowledgePoint"
            :disabled="!uploadForm.needAiQuestionType"
            @change="handleAiKnowledgePointChange"
          >
            需要 AI 推荐知识点
          </el-checkbox>
          <div class="form-tip">
            AI
            题型会结合教材版本自动匹配知识点-题型链路；关闭后所有信息需在确认界面手动补全。
          </div>
        </el-form-item>

        <el-form-item label="题型转换">
          <el-switch
            v-model="uploadForm.enableQuestionTypeTransform"
            active-text="启用"
            inactive-text="关闭"
          />
          <div class="form-tip">
            如果这批题已经是普通选择题，可以关闭；只有在需要把"计算题/解答题/填空题"批量改成选择题时再打开。
          </div>
        </el-form-item>

        <el-form-item
          v-if="uploadForm.enableQuestionTypeTransform"
          label="原始题型"
        >
          <el-select
            v-model="uploadForm.sourceQuestionType"
            placeholder="请选择原始题型（选填）"
            clearable
            style="width: 220px"
          >
            <el-option label="不确定/混合试卷" value="UNKNOWN" />
            <el-option label="计算题为主" value="CALCULATION" />
            <el-option label="解答题为主" value="SOLVING" />
            <el-option label="填空题为主" value="FILL_IN_BLANK" />
            <el-option label="混合试卷（多种题型）" value="MIXED" />
          </el-select>
          <div class="form-tip">
            可选：帮助 AI 理解这批题原来的主要题型，比如"这份卷子主要是计算题"。
          </div>
        </el-form-item>

        <el-form-item
          v-if="uploadForm.enableQuestionTypeTransform"
          label="目标题型"
        >
          <el-select
            v-model="uploadForm.targetQuestionType"
            placeholder="请选择期望转换的题型"
            clearable
            style="width: 220px"
          >
            <el-option label="保持原题型" value="KEEP_ORIGINAL" />
            <el-option label="统一转换为单选题" value="SINGLE_CHOICE" />
            <el-option label="统一转换为多选题" value="MULTIPLE_CHOICE" />
            <el-option label="统一转换为判断题" value="TRUE_FALSE" />
          </el-select>
          <div class="form-tip">
            例如：选择"计算题为主" + "统一转换为单选题"，AI
            会按计算结果生成四选一选择题。
          </div>
        </el-form-item>

        <el-alert type="info" :closable="false" style="margin-bottom: 12px">
          <template #title>提示</template>
          <p>上传后，系统会自动解析题目内容。</p>
          <p>
            在确认界面中，您可以像手动录题一样完善每道题目的知识点、题型、章节等信息。
          </p>
        </el-alert>

        <el-form-item label="备注">
          <el-input
            v-model="uploadForm.remark"
            type="textarea"
            :rows="2"
            placeholder="请输入备注信息（选填）"
          />
        </el-form-item>
      </el-form>

      <div class="upload-actions">
        <el-button type="primary" :loading="uploading" @click="handleUpload">
          上传并分析
        </el-button>
        <el-button @click="handleClearFile">清除</el-button>
      </div>
    </el-card>

    <!-- 导入记录列表 -->
    <el-card class="records-card">
      <template #header>
        <div class="card-header">
          <span>导入记录</span>
          <div class="card-actions">
            <el-button
              type="danger"
              text
              :disabled="selectedRecordIds.length === 0"
              @click="handleBatchDelete"
            >
              批量删除
            </el-button>
            <el-button text type="primary" @click="loadImportList">
              <el-icon><Refresh /></el-icon>
              刷新
            </el-button>
          </div>
        </div>
      </template>

      <!-- 筛选 -->
      <el-form :inline="true" class="filter-form">
        <el-form-item label="状态">
          <el-select
            v-model="searchForm.status"
            placeholder="全部状态"
            clearable
            @change="loadImportList"
          >
            <el-option label="等待处理" value="PENDING" />
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="成功—待确认" value="PARSED" />
            <el-option label="成功—已确认" value="CONFIRMED" />
            <el-option label="失败" value="FAILED" />
          </el-select>
        </el-form-item>
      </el-form>

      <!-- 已选提示 -->
      <div v-if="selectedRecordIds.length > 0" class="selection-tip">
        已选择 {{ selectedRecordIds.length }} 条导入记录
      </div>

      <!-- 表格 -->
      <el-table
        ref="tableRef"
        v-loading="loading"
        :data="importList"
        style="width: 100%"
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" fixed="left" />
        <el-table-column prop="fileName" label="文件名" width="200">
          <template #default="{ row }">
            <el-tooltip :content="row.fileName" placement="top">
              <span class="text-ellipsis">{{ row.fileName }}</span>
            </el-tooltip>
          </template>
        </el-table-column>

        <el-table-column prop="fileSize" label="文件大小" width="100">
          <template #default="{ row }">
            {{ formatFileSize(row.fileSize) }}
          </template>
        </el-table-column>

        <el-table-column prop="grade" label="年级" width="90" />

        <el-table-column prop="subjectType" label="学科" width="90" />

        <el-table-column prop="edition" label="教材版本" width="110" />

        <el-table-column label="答案/解析" width="150">
          <template #default="{ row }">
            <el-tag :type="row.hasAnswer ? 'success' : 'info'" size="small">
              {{ row.hasAnswer ? '有答案' : '无答案' }}
            </el-tag>
            <el-tag
              :type="row.hasAnalysis ? 'success' : 'info'"
              size="small"
              style="margin-left: 4px"
            >
              {{ row.hasAnalysis ? '有解析' : '无解析' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="AI 辅助" width="220">
          <template #default="{ row }">
            <el-tag
              :type="row.needAiQuestionType ? 'success' : 'info'"
              size="small"
            >
              {{ row.needAiQuestionType ? 'AI 题型' : '手动题型' }}
            </el-tag>
            <el-tag
              :type="row.needAiKnowledgePoint ? 'success' : 'info'"
              size="small"
              style="margin-left: 4px"
            >
              {{ row.needAiKnowledgePoint ? 'AI 知识点' : '手动知识点' }}
            </el-tag>
            <el-tag
              v-if="row.forceConvertBlankToChoice"
              type="warning"
              size="small"
              style="margin-left: 4px"
            >
              填空→单选
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="progress" label="进度" width="150">
          <template #default="{ row }">
            <el-progress
              :percentage="row.progress"
              :status="row.status === 'FAILED' ? 'exception' : undefined"
            />
          </template>
        </el-table-column>

        <el-table-column prop="totalQuestions" label="题目统计" width="200">
          <template #default="{ row }">
            <span v-if="row.status === 'SUCCESS'">
              总数: {{ row.totalQuestions }} / 成功:
              {{ row.successQuestions }} / 失败: {{ row.failedQuestions }}
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>

        <el-table-column prop="createdTime" label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatDateTime(row.createdTime) }}
          </template>
        </el-table-column>

        <el-table-column prop="remark" label="备注" min-width="150">
          <template #default="{ row }">
            {{ row.remark || '-' }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PENDING'"
              text
              type="primary"
              size="small"
              @click="handleStartAnalysis(row)"
            >
              开始分析
            </el-button>
            <el-button
              v-if="row.status === 'PARSED'"
              text
              type="success"
              size="small"
              @click="handleConfirm(row)"
            >
              确认
            </el-button>
            <el-button
              v-if="row.status === 'CONFIRMED'"
              text
              type="primary"
              size="small"
              @click="handleView(row)"
            >
              查看
            </el-button>
            <el-button
              text
              type="info"
              size="small"
              @click="handleViewDetail(row)"
            >
              详情
            </el-button>
            <el-button
              text
              type="danger"
              size="small"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.pageSize"
        :total="pagination.total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="loadImportList"
        @size-change="loadImportList"
      />
    </el-card>

    <!-- 详情对话框 -->
    <el-dialog v-model="detailVisible" title="导入详情" width="60%">
      <el-descriptions v-if="currentRecord" :column="2" border>
        <el-descriptions-item label="文件名">
          {{ currentRecord.fileName }}
        </el-descriptions-item>
        <el-descriptions-item label="文件大小">
          {{ formatFileSize(currentRecord.fileSize) }}
        </el-descriptions-item>
        <el-descriptions-item label="年级">
          {{ currentRecord.grade || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="学科">
          {{ currentRecord.subjectType || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="教材版本">
          {{ currentRecord.edition || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="学期">
          {{ currentRecord.semester || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="包含答案">
          <el-tag :type="currentRecord.hasAnswer ? 'success' : 'info'">
            {{ currentRecord.hasAnswer ? '是' : '否' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="包含解析">
          <el-tag :type="currentRecord.hasAnalysis ? 'success' : 'info'">
            {{ currentRecord.hasAnalysis ? '是' : '否' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="AI 题型识别">
          <el-tag :type="currentRecord.needAiQuestionType ? 'success' : 'info'">
            {{ currentRecord.needAiQuestionType ? '开启' : '关闭' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="AI 知识点推荐">
          <el-tag
            :type="currentRecord.needAiKnowledgePoint ? 'success' : 'info'"
          >
            {{ currentRecord.needAiKnowledgePoint ? '开启' : '关闭' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="填空题转换">
          <el-tag
            :type="currentRecord.forceConvertBlankToChoice ? 'warning' : 'info'"
          >
            {{
              currentRecord.forceConvertBlankToChoice
                ? '填空→单选'
                : '保持原格式'
            }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(currentRecord.status)">
            {{ getStatusText(currentRecord.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="进度">
          {{ currentRecord.progress }}%
        </el-descriptions-item>
        <el-descriptions-item label="AI 服务商">
          {{ currentRecord.aiProviderName || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="AI 模型">
          {{ currentRecord.aiModelName || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="总题目数">
          {{ currentRecord.totalQuestions }}
        </el-descriptions-item>
        <el-descriptions-item label="成功导入">
          {{ currentRecord.successQuestions }}
        </el-descriptions-item>
        <el-descriptions-item label="失败数量">
          {{ currentRecord.failedQuestions }}
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">
          {{ formatDateTime(currentRecord.createdTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="错误信息" :span="2">
          {{ currentRecord.errorMessage || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">
          {{ currentRecord.remark || '-' }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
.question-import-container {
  padding: 20px;

  .upload-card,
  .records-card {
    margin-bottom: 20px;
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;

    .card-actions {
      display: flex;
      gap: 8px;
      align-items: center;
    }
  }

  .upload-area {
    width: 100%;

    :deep(.el-upload) {
      width: 100%;
    }

    :deep(.el-upload-dragger) {
      width: 100%;
    }
  }

  .upload-actions {
    display: flex;
    gap: 10px;
    justify-content: center;
    margin-top: 20px;
  }

  .filter-form {
    margin-bottom: 16px;
  }

  .selection-tip {
    margin-bottom: 12px;
    color: #606266;
  }

  .text-ellipsis {
    display: inline-block;
    max-width: 180px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .el-pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 16px;
  }
}
</style>
