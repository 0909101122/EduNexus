<script setup lang="ts">
import type { ElTable } from 'element-plus';

import type {
  AnalyzeRelationshipsResponse,
  RelationshipDTO,
  SaveRelationshipsResponse,
} from '#/api/knowledge-point';

import { computed, nextTick, reactive, ref } from 'vue';

import { ElMessage, ElMessageBox } from 'element-plus';

import { knowledgePointApi } from '#/api/knowledge-point';

const tableRef = ref<InstanceType<typeof ElTable>>();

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

const form = reactive({
  subject: '',
  grade: '',
  semester: '',
  editionId: '',
  includeRelated: true,
  relatedGradeCount: 2,
});

const analyzing = ref(false);
const saving = ref(false);
const previewKnowledgePoints = ref<any[]>([]);
const previewLoading = ref(false);
const hasSearched = ref(false);
const analyzeElapsed = ref(0);
const analyzeTimer = ref<null | number>(null);
const pollingTimer = ref<null | number>(null);
const pollingCount = ref(0);
const analysisResult = ref<AnalyzeRelationshipsResponse | null>(null);
const selectedRelationships = ref<RelationshipDTO[]>([]);
const saveResult = ref<null | SaveRelationshipsResponse>(null);

const progressPercent = computed(() => {
  const t = analyzeElapsed.value;
  if (t >= 60) return 99;
  if (t >= 30) return 40 + ((t - 30) / 30) * 50;
  if (t >= 5) return 5 + ((t - 5) / 25) * 35;
  return (t / 5) * 5;
});

// 过滤后的关系列表
const filteredRelationships = computed(() => {
  if (!analysisResult.value?.relationships) return [];
  return analysisResult.value.relationships;
});

// 预览知识点
const handlePreview = async () => {
  if (!form.subject || !form.grade || !form.semester || !form.editionId) {
    ElMessage.warning('请填写完整的筛选条件');
    return;
  }

  previewLoading.value = true;
  hasSearched.value = true;
  try {
    const response = await knowledgePointApi.getListFromNeo4j({
      grade: form.grade,
      subjectType: form.subject,
      semester: form.semester,
      edition: form.editionId,
    });

    previewKnowledgePoints.value = response || [];
    ElMessage.success(`找到 ${previewKnowledgePoints.value.length} 个知识点`);
  } catch (error: any) {
    ElMessage.error(error.message || '查询失败');
    previewKnowledgePoints.value = [];
  } finally {
    previewLoading.value = false;
  }
};

// 开始分析
const handleAnalyze = async () => {
  if (!form.subject || !form.grade || !form.semester || !form.editionId) {
    ElMessage.warning('请填写完整的筛选条件');
    return;
  }

  // 如果没有预览过，先预览
  if (previewKnowledgePoints.value.length === 0) {
    await handlePreview();
    if (previewKnowledgePoints.value.length === 0) {
      ElMessage.warning('当前筛选条件下没有知识点，无法分析');
      return;
    }
  }

  analyzing.value = true;
  analyzeElapsed.value = 0;
  if (analyzeTimer.value) {
    clearInterval(analyzeTimer.value);
  }
  if (pollingTimer.value) {
    clearInterval(pollingTimer.value);
    pollingTimer.value = null;
  }
  analyzeTimer.value = window.setInterval(() => {
    analyzeElapsed.value += 1;
  }, 1000);
  try {
    const asyncResp = await knowledgePointApi.analyzeRelationshipsAsync({
      subject: form.subject,
      grade: form.grade,
      semester: form.semester,
      editionId: form.editionId,
      includeRelated: form.includeRelated,
      relatedGradeCount: form.relatedGradeCount,
    });
    const jobId = (asyncResp as any)?.data?.jobId ?? (asyncResp as any)?.jobId;
    if (!jobId) {
      throw new Error('未获取到 jobId');
    }
    ElMessage.success(`任务已提交，jobId=${jobId}，开始轮询...`);

    pollingCount.value = 0;
    const MAX_POLL = 30; // 约 5 分钟
    const poll = async () => {
      try {
        const resp = await knowledgePointApi.getAnalyzeJobStatus(jobId);
        const data = (resp as any)?.data ?? resp;
        if (data?.status === 'SUCCESS') {
          analysisResult.value = data.result;
          analyzing.value = false;
          ElMessage.success('分析完成');
          stopTimers();
          return;
        }
        if (data?.status === 'FAILED') {
          analyzing.value = false;
          stopTimers();
          ElMessage.error(data?.message || '分析失败');
          return;
        }
      } catch (error: any) {
        // 单次轮询失败，不立即中断，继续下一次
        console.error('轮询失败', error);
      }
      pollingCount.value += 1;
      if (pollingCount.value >= MAX_POLL) {
        analyzing.value = false;
        stopTimers();
        ElMessage.error('分析超时，请稍后重试');
      }
    };

    pollingTimer.value = window.setInterval(poll, 10_000);
    await poll(); // 立即 poll 一次
  } catch (error: any) {
    ElMessage.error(error.message || '分析失败');
  } finally {
    // 由轮询决定何时停止；此处不直接置 analyzing=false
  }
};

const stopTimers = () => {
  if (analyzeTimer.value) {
    clearInterval(analyzeTimer.value);
    analyzeTimer.value = null;
  }
  if (pollingTimer.value) {
    clearInterval(pollingTimer.value);
    pollingTimer.value = null;
  }
};

// 重置
const handleReset = () => {
  form.subject = '';
  form.grade = '';
  form.semester = '';
  form.editionId = '';
  form.includeRelated = true;
  form.relatedGradeCount = 2;
  analysisResult.value = null;
  selectedRelationships.value = [];
  saveResult.value = null;
  previewKnowledgePoints.value = [];
  hasSearched.value = false;
  analyzing.value = false;
  stopTimers();
};

// 选择变化
const handleSelectionChange = (selection: RelationshipDTO[]) => {
  selectedRelationships.value = selection;
};

// 检查是否可选择
const checkSelectable = (row: RelationshipDTO) => {
  return row.gradeOrderValid !== false;
};

// 确认有效关系
const handleSelectAllValid = async () => {
  if (!analysisResult.value?.relationships) return;

  const validRelationships = analysisResult.value.relationships.filter(
    (rel) => rel.gradeOrderValid,
  );
  selectedRelationships.value = validRelationships;

  // 更新表格选中状态
  await nextTick();
  if (tableRef.value) {
    tableRef.value.clearSelection();
    validRelationships.forEach((rel) => {
      const row = filteredRelationships.value.find((r) => r === rel);
      if (row) {
        tableRef.value?.toggleRowSelection(row, true);
      }
    });
  }

  ElMessage.success(`已选中 ${validRelationships.length} 条有效关系`);
};

// 全部确认
const handleSelectAll = async () => {
  if (!analysisResult.value?.relationships) return;
  selectedRelationships.value = analysisResult.value.relationships.filter(
    (rel) => rel.gradeOrderValid !== false,
  );

  // 更新表格选中状态
  await nextTick();
  if (tableRef.value) {
    tableRef.value.clearSelection();
    selectedRelationships.value.forEach((rel) => {
      const row = filteredRelationships.value.find((r) => r === rel);
      if (row) {
        tableRef.value?.toggleRowSelection(row, true);
      }
    });
  }

  ElMessage.success(`已选中 ${selectedRelationships.value.length} 条关系`);
};

// 全部取消
const handleClearSelection = async () => {
  selectedRelationships.value = [];
  await nextTick();
  if (tableRef.value) {
    tableRef.value.clearSelection();
  }
  ElMessage.info('已取消所有选择');
};

// 保存
const handleSave = async () => {
  if (selectedRelationships.value.length === 0) {
    ElMessage.warning('请至少选择一条关系');
    return;
  }

  try {
    await ElMessageBox.confirm(
      `确定要保存 ${selectedRelationships.value.length} 条依赖关系吗？`,
      '确认保存',
      {
        type: 'warning',
      },
    );

    saving.value = true;
    const response = await knowledgePointApi.saveRelationships(
      selectedRelationships.value,
      true,
    );

    const resultData = (response as any)?.data ?? response;
    saveResult.value = resultData as any;
    ElMessage.success('保存完成');
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '保存失败');
    }
  } finally {
    saving.value = false;
  }
};

// 返回重新分析
const handleBack = () => {
  analysisResult.value = null;
  selectedRelationships.value = [];
  saveResult.value = null;
};
</script>

<template>
  <div class="relationship-analyze-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>知识点AI自动链接</span>
          <el-space>
            <el-button
              type="primary"
              @click="handleAnalyze"
              :loading="analyzing"
            >
              开始分析
            </el-button>
            <el-tag v-if="analyzing" type="warning" effect="plain">
              分析中… 已耗时 {{ analyzeElapsed }}s
            </el-tag>
            <el-tag v-else type="info" effect="plain">
              预计用时 10-300s
            </el-tag>
          </el-space>
        </div>
      </template>

      <!-- 筛选条件 -->
      <el-form :model="form" label-width="120px" class="filter-form">
        <el-row :gutter="20">
          <el-col :span="6">
            <el-form-item label="学科" required>
              <el-select
                v-model="form.subject"
                placeholder="请选择学科"
                clearable
              >
                <el-option label="数学" value="数学" />
                <el-option label="语文" value="语文" />
                <el-option label="英语" value="英语" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="年级" required>
              <el-select
                v-model="form.grade"
                placeholder="请选择年级"
                clearable
              >
                <el-option
                  v-for="grade in gradeOptions"
                  :key="grade"
                  :label="grade"
                  :value="grade"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="学期" required>
              <el-select
                v-model="form.semester"
                placeholder="请选择学期"
                clearable
              >
                <el-option label="上册" value="上册" />
                <el-option label="下册" value="下册" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="教材版本" required>
              <el-select
                v-model="form.editionId"
                placeholder="请选择教材版本"
                clearable
              >
                <el-option label="人教版" value="人教版" />
                <el-option label="苏教版" value="苏教版" />
                <el-option label="北师大版" value="北师大版" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="分析选项">
              <el-checkbox v-model="form.includeRelated">
                包含相关知识点（同年级、同学科、前几个年级）
              </el-checkbox>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.includeRelated">
            <el-form-item label="包含前几个年级">
              <el-input-number
                v-model="form.relatedGradeCount"
                :min="1"
                :max="5"
                :precision="0"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item>
          <el-button @click="handleReset">重置</el-button>
          <el-button
            type="primary"
            @click="handlePreview"
            :loading="previewLoading"
          >
            预览知识点
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 知识点预览 -->
      <div v-if="previewKnowledgePoints.length > 0" style="margin-top: 20px">
        <el-alert
          :title="`当前筛选条件下匹配 ${previewKnowledgePoints.length} 个知识点`"
          type="info"
          :closable="false"
          style="margin-bottom: 20px"
        />

        <el-table
          :data="previewKnowledgePoints"
          style="width: 100%"
          max-height="400"
          border
        >
          <el-table-column type="index" label="序号" width="60" />
          <el-table-column prop="name" label="知识点名称" min-width="200" />
          <el-table-column prop="grade" label="年级" width="100" />
          <el-table-column prop="semester" label="学期" width="100" />
          <el-table-column prop="editionId" label="教材版本" width="120" />
          <el-table-column prop="chapter" label="章节" width="150" />
          <el-table-column prop="subject" label="学科" width="100" />
          <el-table-column prop="importance" label="重要性" width="100">
            <template #default="{ row }">
              <el-rate
                v-model="row.importance"
                disabled
                show-score
                text-color="#ff9900"
              />
            </template>
          </el-table-column>
          <el-table-column
            prop="description"
            label="描述"
            min-width="200"
            show-overflow-tooltip
          />
        </el-table>

        <div class="preview-statistics" style="margin-top: 15px">
          <el-descriptions :column="4" border size="small">
            <el-descriptions-item label="总数量">
              <el-tag type="primary">
                {{ previewKnowledgePoints.length }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="学科">
              {{ form.subject || '未选择' }}
            </el-descriptions-item>
            <el-descriptions-item label="年级">
              {{ form.grade || '未选择' }}
            </el-descriptions-item>
            <el-descriptions-item label="学期">
              {{ form.semester || '未选择' }}
            </el-descriptions-item>
          </el-descriptions>
          <el-progress
            v-if="analyzing"
            :percentage="progressPercent"
            :text-inside="true"
            :stroke-width="20"
            status="active"
            style="margin-top: 12px"
          />
        </div>
      </div>

      <el-empty
        v-else-if="hasSearched && previewKnowledgePoints.length === 0"
        description="当前筛选条件下没有找到知识点"
        style="margin-top: 20px"
      />
    </el-card>

    <!-- 分析结果 -->
    <el-card v-if="analysisResult" style="margin-top: 20px">
      <template #header>
        <div class="card-header">
          <span>分析结果</span>
          <div>
            <el-tag type="success">
              总关系数: {{ analysisResult.relationshipCount }}
            </el-tag>
            <el-tag type="success" style="margin-left: 10px">
              有效: {{ analysisResult.validRelationshipCount }}
            </el-tag>
            <el-tag
              v-if="
                analysisResult.invalidRelationshipCount &&
                analysisResult.invalidRelationshipCount > 0
              "
              type="warning"
              style="margin-left: 10px"
            >
              无效: {{ analysisResult.invalidRelationshipCount }}
            </el-tag>
          </div>
        </div>
      </template>

      <!-- 统计信息 -->
      <div class="statistics" style="margin-bottom: 20px">
        <el-descriptions :column="4" border>
          <el-descriptions-item label="选中知识点">
            {{ analysisResult.selectedCount }}
          </el-descriptions-item>
          <el-descriptions-item label="相关知识点">
            {{ analysisResult.relatedCount }}
          </el-descriptions-item>
          <el-descriptions-item label="分析时间">
            {{ analysisResult.analysisTime }}
          </el-descriptions-item>
          <el-descriptions-item label="分析状态">
            <el-tag
              v-if="analysisResult.invalidRelationshipCount === 0"
              type="success"
            >
              全部有效
            </el-tag>
            <el-tag v-else type="warning">存在无效关系</el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 关系列表 -->
      <div class="relationship-table">
        <el-table
          ref="tableRef"
          :data="filteredRelationships"
          style="width: 100%"
          @selection-change="handleSelectionChange"
        >
          <el-table-column
            type="selection"
            width="55"
            :selectable="checkSelectable"
          />
          <el-table-column
            prop="sourceIdentifier"
            label="源知识点标识"
            width="300"
          />
          <el-table-column prop="sourceName" label="源知识点名称" width="150" />
          <el-table-column prop="sourceGrade" label="源年级" width="100" />
          <el-table-column
            prop="targetIdentifier"
            label="依赖知识点标识"
            width="300"
          />
          <el-table-column
            prop="targetName"
            label="依赖知识点名称"
            width="150"
          />
          <el-table-column prop="targetGrade" label="依赖年级" width="100" />
          <el-table-column prop="strength" label="依赖强度" width="120">
            <template #default="{ row }">
              <el-tag
                :type="
                  row.strength === 'MUST'
                    ? 'danger'
                    : row.strength === 'SHOULD'
                      ? 'warning'
                      : 'info'
                "
              >
                {{ row.strength }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column
            prop="reason"
            label="依赖原因"
            min-width="200"
            show-overflow-tooltip
          />
          <el-table-column
            prop="suggestedMastery"
            label="建议掌握度"
            width="120"
          />
          <el-table-column label="年级顺序验证" width="150">
            <template #default="{ row }">
              <el-tag v-if="row.gradeOrderValid" type="success">✅ 有效</el-tag>
              <el-tooltip
                v-else
                :content="row.gradeOrderWarning"
                placement="top"
              >
                <el-tag type="warning">⚠️ 无效</el-tag>
              </el-tooltip>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 操作按钮 -->
      <div class="action-buttons" style="margin-top: 20px">
        <el-button @click="handleSelectAllValid">确认有效关系</el-button>
        <el-button @click="handleSelectAll">全部确认</el-button>
        <el-button @click="handleClearSelection">全部取消</el-button>
        <el-button
          type="primary"
          @click="handleSave"
          :loading="saving"
          :disabled="selectedRelationships.length === 0"
        >
          保存选中 ({{ selectedRelationships.length }})
        </el-button>
        <el-button @click="handleBack">返回重新分析</el-button>
      </div>
    </el-card>

    <!-- 保存结果 -->
    <el-card v-if="saveResult" style="margin-top: 20px">
      <template #header>
        <span>保存结果</span>
      </template>

      <el-alert
        :title="`保存完成：成功 ${saveResult.savedCount} 条，失败 ${saveResult.failedCount} 条，跳过 ${saveResult.skippedCount} 条`"
        :type="saveResult.failedCount === 0 ? 'success' : 'warning'"
        :closable="false"
        style="margin-bottom: 20px"
      />

      <el-table :data="saveResult.details" style="width: 100%">
        <el-table-column prop="sourceId" label="源知识点ID" width="200" />
        <el-table-column prop="targetId" label="依赖知识点ID" width="200" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag
              :type="
                row.status === 'success'
                  ? 'success'
                  : row.status === 'failed'
                    ? 'danger'
                    : 'warning'
              "
            >
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="message" label="消息" />
        <el-table-column
          prop="skipReason"
          label="跳过原因"
          v-if="saveResult.skippedCount && saveResult.skippedCount > 0"
        />
      </el-table>
    </el-card>
  </div>
</template>

<style lang="scss" scoped>
.relationship-analyze-container {
  padding: 20px;

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .filter-form {
    margin-top: 20px;
  }

  .statistics {
    margin-bottom: 20px;
  }

  .relationship-table {
    margin-top: 20px;
  }

  .action-buttons {
    display: flex;
    gap: 10px;
    margin-top: 20px;
  }
}
</style>
