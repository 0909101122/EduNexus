<script setup lang="ts">
import type { UploadFile } from 'element-plus';

import type { KnowledgePointImportRecord } from '#/api/knowledge-point-import';

import { onBeforeUnmount, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import {
  Clock,
  Connection,
  Document,
  Reading,
  Refresh,
  Search,
  Upload,
  View,
} from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

import { knowledgeGraphApi } from '#/api/knowledge-graph';
import {
  deleteImportRecord,
  getImportRecords,
  uploadFile,
} from '#/api/knowledge-point-import';

// 上传表单
const uploadForm = reactive({
  importMode: 'TEXTBOOK', // 默认教材解析模式
  subject: '',
  grade: '',
  semester: '',
  editionId: '',
});

// 文件相关
const uploadRef = ref();
const selectedFile = ref<File | null>(null);

// 导入状态
const importing = ref(false);
const progress = reactive({
  percentage: 0,
  status: 'success' as 'exception' | 'success' | 'warning',
  message: '',
});

// 导入结果
const resultDialogVisible = ref(false);
const importResult = reactive({
  success: false,
  message: '',
  knowledgePointCount: 0,
  dependencyCount: 0,
});

// 导入历史（旧版，已废弃）
const importHistory = ref<any[]>([]);

// 导入记录（新版）
const router = useRouter();
const importRecords = ref<KnowledgePointImportRecord[]>([]);

// 推荐表单
const recommendForm = reactive({
  studentId: 'STU_TEST',
  knowledgePointIds: [] as string[],
  minKpCount: 2,
  limit: 10,
});

// 可用知识点列表
const availableKnowledgePoints = ref<any[]>([]);

// 推荐状态
const recommending = ref(false);
const recommendResult = ref<any[]>([]);

// 文件选择
const handleFileChange = (file: UploadFile) => {
  selectedFile.value = file.raw || null;
};

// 文件移除
const handleFileRemove = () => {
  selectedFile.value = null;
};

// 开始导入
const handleImport = async () => {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择文件');
    return;
  }

  try {
    importing.value = true;
    progress.percentage = 10;
    progress.message = '正在上传文件...';

    // 使用新的导入确认接口（带 MineRu 预处理）
    const recordId = await uploadFile(
      selectedFile.value,
      uploadForm.subject,
      uploadForm.grade,
      uploadForm.semester,
      uploadForm.editionId || '通用',
      uploadForm.importMode,
      'default-provider', // TODO: 从配置中获取
      'default-model', // TODO: 从配置中获取
    );

    progress.percentage = 50;
    progress.message = '文件上传成功，正在后台解析...';

    ElMessage.success('文件上传成功，正在后台解析...');

    // 等待1秒后刷新导入记录列表
    setTimeout(() => {
      loadImportRecords();
      progress.percentage = 100;
      progress.message = '请在导入记录中查看解析进度';
    }, 1000);

    // 清空文件选择
    selectedFile.value = null;
    if (uploadRef.value) {
      uploadRef.value.clearFiles();
    }
  } catch (error: any) {
    progress.percentage = 100;
    progress.status = 'exception';
    progress.message = '导入失败';

    importResult.success = false;
    importResult.message = error.message || '未知错误';

    resultDialogVisible.value = true;

    ElMessage.error(`导入失败: ${error.message || '未知错误'}`);
  } finally {
    importing.value = false;
  }
};

// 读取文件内容（暂未使用，保留供未来可能需要）
// const readFileAsText = (file: File): Promise<string> => {
//   return new Promise((resolve, reject) => {
//     const reader = new FileReader()
//     reader.onload = (e) => resolve(e.target?.result as string)
//     reader.onerror = reject
//     reader.readAsText(file, 'UTF-8')
//   })
// }

// 加载可用知识点
const loadAvailableKnowledgePoints = async () => {
  try {
    // TODO: 调用 Neo4j 查询接口获取所有知识点
    // 暂时使用模拟数据
    availableKnowledgePoints.value = [
      { id: 'KP_001', name: '多位数乘一位数' },
      { id: 'KP_002', name: '两位数乘两位数' },
      { id: 'KP_003', name: '除法' },
      { id: 'KP_004', name: '面积计算' },
    ];
  } catch (error) {
    console.error('加载知识点失败:', error);
  }
};

// 开始推荐
const handleRecommend = async () => {
  try {
    recommending.value = true;

    const result = await knowledgeGraphApi.recommendMultiKnowledge({
      studentId: recommendForm.studentId,
      masteredKnowledgePointIds: recommendForm.knowledgePointIds,
      minKnowledgePointCount: recommendForm.minKpCount,
      limit: recommendForm.limit,
    });

    recommendResult.value = result.questions || [];

    ElMessage.success(`找到 ${recommendResult.value.length} 道综合题`);
  } catch (error: any) {
    ElMessage.error(`推荐失败: ${error.message || '未知错误'}`);
  } finally {
    recommending.value = false;
  }
};

// 打开 Neo4j 浏览器
const openNeo4jBrowser = () => {
  window.open('http://localhost:7474', '_blank');
};

// 返回
const goBack = () => {
  window.history.back();
};

// ========== 导入记录相关方法 ==========

// 加载导入记录
const loadImportRecords = async () => {
  try {
    const records = await getImportRecords(uploadForm.subject || undefined);
    importRecords.value = records;
    console.log('✅ 导入记录加载成功:', records.length);
  } catch (error: any) {
    console.error('❌ 导入记录加载失败:', error);
    ElMessage.error(`加载失败: ${error.message || '未知错误'}`);
  }
};

// 获取导入状态文本
const getImportStatusText = (status: string) => {
  const map: Record<string, string> = {
    PENDING: '待处理',
    PROCESSING: '处理中',
    PARSED: '待确认',
    CONFIRMED: '已确认',
    FAILED: '失败',
  };
  return map[status] || status;
};

// 获取导入状态标签类型
const getImportStatusType = (status: string) => {
  const map: Record<string, any> = {
    PENDING: 'info',
    PROCESSING: 'warning',
    PARSED: 'warning',
    CONFIRMED: 'success',
    FAILED: 'danger',
  };
  return map[status] || 'info';
};

// 格式化时间
const formatTime = (timeStr: string) => {
  if (!timeStr) return '-';
  const date = new Date(timeStr);
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
};

// 确认导入
const handleConfirmImport = (record: KnowledgePointImportRecord) => {
  console.log('🔗 点击确认按钮, recordId:', record.id);
  console.log('📍 目标路由:', `/knowledge-graph/import-confirm/${record.id}`);

  // 确保 router 已初始化
  if (!router) {
    console.error('❌ Router 未初始化');
    ElMessage.error('路由未初始化，请刷新页面重试');
    return;
  }

  // 跳转
  router
    .push(`/knowledge-graph/import-confirm/${record.id}`)
    .then(() => {
      console.log('✅ 路由跳转成功');
    })
    .catch((error) => {
      console.error('❌ 路由跳转失败:', error);
      ElMessage.error(`页面跳转失败: ${error.message}`);
    });
};

// 查看导入
const handleViewImport = (record: KnowledgePointImportRecord) => {
  console.log('👀 点击查看按钮, recordId:', record.id);
  router
    .push(`/knowledge-graph/import-confirm/${record.id}`)
    .then(() => {
      console.log('✅ 路由跳转成功');
    })
    .catch((error) => {
      console.error('❌ 路由跳转失败:', error);
      ElMessage.error(`页面跳转失败: ${error.message}`);
    });
};

// 删除导入记录
const handleDeleteRecord = async (record: KnowledgePointImportRecord) => {
  try {
    console.log('🗑️ 删除导入记录, recordId:', record.id);
    await deleteImportRecord(record.id);
    ElMessage.success('删除成功');
    // 刷新列表
    await loadImportRecords();
  } catch (error: any) {
    console.error('❌ 删除失败:', error);
    ElMessage.error(error.message || '删除失败');
  }
};

// 轮询定时器
let pollingTimer: null | ReturnType<typeof setInterval> = null;

// 开始轮询
const startPolling = () => {
  // 清除已有定时器
  if (pollingTimer) {
    clearInterval(pollingTimer);
  }

  // 每5秒刷新一次导入记录
  pollingTimer = setInterval(() => {
    loadImportRecords();
  }, 5000);
};

// 停止轮询
const stopPolling = () => {
  if (pollingTimer) {
    clearInterval(pollingTimer);
    pollingTimer = null;
  }
};

// 初始化
onMounted(() => {
  console.log('📍 当前路由:', router.currentRoute.value.path);
  console.log('📍 当前路由名称:', router.currentRoute.value.name);
  loadAvailableKnowledgePoints();
  loadImportRecords();
  startPolling(); // 启动轮询
});

// 组件卸载时清理
onBeforeUnmount(() => {
  stopPolling();
});
</script>

<template>
  <div class="knowledge-graph-container">
    <!-- 页面标题 -->
    <el-page-header class="page-header" @back="goBack">
      <template #content>
        <div class="header-content">
          <el-icon size="28" color="#409EFF"><Connection /></el-icon>
          <span class="title">AI知识图谱管理</span>
          <el-tag type="success" effect="dark">Neo4j 驱动</el-tag>
        </div>
      </template>
      <template #extra>
        <el-button type="primary" :icon="View" @click="openNeo4jBrowser">
          打开 Neo4j 浏览器
        </el-button>
      </template>
    </el-page-header>

    <el-row :gutter="20" style="margin-top: 20px">
      <!-- 左侧：AI解析教材 -->
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <el-icon><Upload /></el-icon>
              <span>AI 解析教材</span>
            </div>
          </template>

          <el-alert
            title="功能说明"
            type="success"
            :closable="false"
            style="margin-bottom: 20px"
          >
            <template #default>
              <div style="font-size: 13px; line-height: 1.8">
                <p>🤖 <strong>AI 自动提取知识点</strong>，无需手动录入！</p>
                <ul style="padding-left: 20px; margin: 10px 0">
                  <li>上传教材文件（TXT格式）</li>
                  <li>AI 自动提取知识点</li>
                  <li>AI 自动分析依赖关系</li>
                  <li>直接导入 Neo4j 图数据库</li>
                </ul>
              </div>
            </template>
          </el-alert>

          <el-form :model="uploadForm" label-width="100px">
            <el-form-item label="导入模式">
              <el-radio-group v-model="uploadForm.importMode">
                <el-radio value="TEXTBOOK">
                  <el-icon><Reading /></el-icon>
                  教材解析
                </el-radio>
                <el-radio value="SUMMARY">
                  <el-icon><Document /></el-icon>
                  知识点总结
                </el-radio>
              </el-radio-group>
              <div style="margin-top: 8px; font-size: 12px; color: #909399">
                <span v-if="uploadForm.importMode === 'TEXTBOOK'">
                  从教材文本中自动提取知识点和依赖关系
                </span>
                <span v-else-if="uploadForm.importMode === 'SUMMARY'">
                  从已整理的知识点总结中提取（支持表格、列表等格式）
                </span>
              </div>
            </el-form-item>

            <el-form-item label="学科">
              <el-select v-model="uploadForm.subject" placeholder="请选择学科">
                <el-option label="数学" value="数学" />
                <el-option label="语文" value="语文" />
                <el-option label="英语" value="英语" />
                <el-option label="物理" value="物理" />
                <el-option label="化学" value="化学" />
              </el-select>
            </el-form-item>

            <el-form-item label="年级">
              <el-select v-model="uploadForm.grade" placeholder="请选择年级">
                <el-option label="一年级" value="一年级" />
                <el-option label="二年级" value="二年级" />
                <el-option label="三年级" value="三年级" />
                <el-option label="四年级" value="四年级" />
                <el-option label="五年级" value="五年级" />
                <el-option label="六年级" value="六年级" />
              </el-select>
            </el-form-item>

            <el-form-item label="学期">
              <el-select v-model="uploadForm.semester" placeholder="请选择学期">
                <el-option label="上册" value="上册" />
                <el-option label="下册" value="下册" />
              </el-select>
            </el-form-item>

            <el-form-item label="教材版本">
              <el-select
                v-model="uploadForm.editionId"
                placeholder="请选择教材版本"
                clearable
              >
                <el-option label="人教版" value="人教版" />
                <el-option label="苏教版" value="苏教版" />
                <el-option label="北师大版" value="北师大版" />
                <el-option label="沪教版" value="沪教版" />
                <el-option label="浙教版" value="浙教版" />
                <el-option label="冀教版" value="冀教版" />
                <el-option label="鲁教版" value="鲁教版" />
                <el-option label="湘教版" value="湘教版" />
                <el-option label="粤教版" value="粤教版" />
                <el-option label="华师大版" value="华师大版" />
              </el-select>
            </el-form-item>

            <el-form-item label="上传文件">
              <el-upload
                ref="uploadRef"
                :auto-upload="false"
                :limit="1"
                accept=".txt,.pdf,.docx,.xlsx,.md"
                :on-change="handleFileChange"
                :on-remove="handleFileRemove"
              >
                <template #trigger>
                  <el-button type="primary" :icon="Upload">选择文件</el-button>
                </template>
                <template #tip>
                  <div class="el-upload__tip">
                    支持格式：TXT, PDF, DOCX, XLSX, MD（最大 50MB）
                  </div>
                </template>
              </el-upload>
            </el-form-item>

            <el-form-item v-if="importing">
              <el-progress
                :percentage="progress.percentage"
                :status="progress.status"
              />
              <div style="margin-top: 10px; color: #606266">
                {{ progress.message }}
              </div>
            </el-form-item>

            <el-form-item>
              <el-button
                type="success"
                size="large"
                :loading="importing"
                :disabled="
                  !selectedFile || !uploadForm.subject || !uploadForm.grade
                "
                @click="handleImport"
              >
                <el-icon v-if="!importing"><Upload /></el-icon>
                {{ importing ? 'AI 正在分析...' : '开始 AI 解析' }}
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <!-- 右侧：多知识点推荐测试 -->
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <el-icon><Connection /></el-icon>
              <span>多知识点推荐测试</span>
            </div>
          </template>

          <el-alert
            title="测试说明"
            type="info"
            :closable="false"
            style="margin-bottom: 20px"
          >
            <template #default>
              <div style="font-size: 13px; line-height: 1.8">
                <p>🎯 <strong>测试多知识点综合题推荐</strong></p>
                <p style="margin-top: 8px">
                  选择学生已掌握的知识点，系统将推荐同时考察这些知识点的综合题。
                </p>
              </div>
            </template>
          </el-alert>

          <el-form :model="recommendForm" label-width="120px">
            <el-form-item label="学生ID">
              <el-input
                v-model="recommendForm.studentId"
                placeholder="输入学生ID（如: STU_001）"
              />
            </el-form-item>

            <el-form-item label="已掌握知识点">
              <el-select
                v-model="recommendForm.knowledgePointIds"
                multiple
                filterable
                placeholder="选择已掌握的知识点"
                style="width: 100%"
              >
                <el-option
                  v-for="kp in availableKnowledgePoints"
                  :key="kp.id"
                  :label="kp.name"
                  :value="kp.id"
                />
              </el-select>
              <div style="margin-top: 8px; font-size: 12px; color: #909399">
                已选择: {{ recommendForm.knowledgePointIds.length }} 个知识点
              </div>
            </el-form-item>

            <el-form-item label="最少知识点数">
              <el-input-number
                v-model="recommendForm.minKpCount"
                :min="2"
                :max="10"
                controls-position="right"
              />
              <span style="margin-left: 10px; font-size: 12px; color: #909399">
                推荐至少考察几个知识点的题目
              </span>
            </el-form-item>

            <el-form-item label="推荐数量">
              <el-input-number
                v-model="recommendForm.limit"
                :min="1"
                :max="50"
                controls-position="right"
              />
            </el-form-item>

            <el-form-item>
              <el-button
                type="primary"
                size="large"
                :loading="recommending"
                :disabled="recommendForm.knowledgePointIds.length < 2"
                @click="handleRecommend"
              >
                <el-icon v-if="!recommending"><Search /></el-icon>
                {{ recommending ? '查询中...' : '开始推荐' }}
              </el-button>
            </el-form-item>
          </el-form>

          <!-- 推荐结果 -->
          <div v-if="recommendResult.length > 0" style="margin-top: 20px">
            <el-divider content-position="left">推荐结果</el-divider>

            <el-alert
              :title="`找到 ${recommendResult.length} 道综合题`"
              type="success"
              :closable="false"
              style="margin-bottom: 16px"
            />

            <el-card
              v-for="(item, index) in recommendResult"
              :key="item.questionId"
              shadow="hover"
              style="margin-bottom: 12px"
            >
              <div class="recommend-item">
                <div class="item-header">
                  <el-tag type="warning" size="large">
                    #{{ index + 1 }}
                  </el-tag>
                  <span class="question-id">{{ item.questionId }}</span>
                  <el-rate
                    v-model="item.difficulty"
                    disabled
                    show-score
                    text-color="#ff9900"
                  />
                </div>

                <div class="item-content">
                  <div class="knowledge-points">
                    <el-tag
                      v-for="kp in item.knowledgePoints"
                      :key="kp"
                      type="success"
                      effect="plain"
                      size="small"
                    >
                      {{ kp }}
                    </el-tag>
                  </div>

                  <div class="metrics">
                    <el-statistic
                      title="考察知识点数"
                      :value="item.knowledgePointCount"
                    >
                      <template #suffix>个</template>
                    </el-statistic>
                    <el-statistic
                      title="综合权重"
                      :value="item.totalWeight"
                      :precision="2"
                    />
                    <el-statistic
                      title="推荐得分"
                      :value="item.score"
                      :precision="1"
                    >
                      <template #suffix>分</template>
                    </el-statistic>
                  </div>
                </div>
              </div>
            </el-card>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 导入记录表格（独立一行） -->
    <el-card shadow="hover" style="margin-top: 20px">
      <template #header>
        <div class="card-header">
          <el-icon><Clock /></el-icon>
          <span>最近导入记录</span>
          <el-button
            type="primary"
            size="small"
            :icon="Refresh"
            @click="loadImportRecords"
            style="margin-left: auto"
          >
            刷新
          </el-button>
        </div>
      </template>

      <el-table :data="importRecords" stripe style="width: 100%">
        <el-table-column
          label="文件名"
          prop="fileName"
          min-width="200"
          show-overflow-tooltip
        />
        <el-table-column label="模式" width="120">
          <template #default="{ row }">
            <el-tag
              v-if="row.importMode === 'TEXTBOOK'"
              type="primary"
              size="small"
            >
              教材解析
            </el-tag>
            <el-tag v-else type="success" size="small"> 知识点总结 </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="学科" prop="subjectType" width="100" />
        <el-table-column label="年级" prop="grade" width="100" />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getImportStatusType(row.status)" size="small">
              {{ getImportStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column
          label="知识点数"
          prop="totalKnowledgePoints"
          width="100"
          align="center"
        />
        <el-table-column label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.createdTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="150">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PARSED'"
              type="primary"
              size="small"
              @click="handleConfirmImport(row)"
            >
              确认
            </el-button>
            <el-button
              v-if="row.status === 'CONFIRMED'"
              type="success"
              size="small"
              @click="handleViewImport(row)"
            >
              查看
            </el-button>
            <el-progress
              v-if="row.status === 'PROCESSING'"
              :percentage="row.progress"
              :stroke-width="6"
              style="width: 80px"
            />
            <el-tooltip
              v-if="row.status === 'FAILED'"
              :content="row.errorMessage"
              placement="top"
            >
              <el-tag type="danger" size="small">失败</el-tag>
            </el-tooltip>
            <el-popconfirm
              title="确定要删除这条导入记录吗？删除后将无法恢复！"
              confirm-button-text="确定"
              cancel-button-text="取消"
              @confirm="handleDeleteRecord(row)"
            >
              <template #reference>
                <el-button
                  type="danger"
                  size="small"
                  text
                  style="margin-left: 8px"
                >
                  删除
                </el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="importRecords.length === 0" description="暂无导入记录" />
    </el-card>

    <!-- 导入结果对话框 -->
    <el-dialog v-model="resultDialogVisible" title="AI 解析结果" width="600px">
      <el-result
        :icon="importResult.success ? 'success' : 'error'"
        :title="importResult.success ? '导入成功！' : '导入失败'"
      >
        <template #sub-title>
          <div style="font-size: 14px; color: #606266">
            {{ importResult.message }}
          </div>
        </template>
        <template #extra>
          <el-descriptions :column="2" border style="margin-top: 20px">
            <el-descriptions-item label="提取知识点">
              <el-tag type="success">
                {{ importResult.knowledgePointCount }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="依赖关系">
              <el-tag type="info">{{ importResult.dependencyCount }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>

          <div style="margin-top: 20px">
            <el-button type="primary" @click="resultDialogVisible = false">
              确定
            </el-button>
            <el-button @click="openNeo4jBrowser"> 查看图谱 </el-button>
          </div>
        </template>
      </el-result>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
.knowledge-graph-container {
  padding: 20px;

  .page-header {
    padding: 16px 24px;
    margin-bottom: 20px;
    background: white;
    border-radius: 8px;

    .header-content {
      display: flex;
      gap: 12px;
      align-items: center;

      .title {
        font-size: 20px;
        font-weight: 600;
        color: #303133;
      }
    }
  }

  .card-header {
    display: flex;
    gap: 8px;
    align-items: center;
    font-weight: 600;
  }

  .recommend-item {
    .item-header {
      display: flex;
      gap: 12px;
      align-items: center;
      margin-bottom: 16px;

      .question-id {
        flex: 1;
        font-size: 16px;
        font-weight: 600;
        color: #303133;
      }
    }

    .item-content {
      .knowledge-points {
        display: flex;
        flex-wrap: wrap;
        gap: 8px;
        margin-bottom: 16px;
      }

      .metrics {
        display: flex;
        justify-content: space-around;
        padding: 16px 0;
        background: #f5f7fa;
        border-radius: 4px;
      }
    }
  }
}
</style>
