<template>
  <div class="import-confirm-container">
    <!-- 顶部标题栏 -->
    <div class="header">
      <el-page-header @back="goBack">
        <template #content>
          <div class="header-content">
            <el-icon size="24"><Document /></el-icon>
            <span class="title">知识点导入确认</span>
            <el-tag v-if="importRecord" :type="getStatusTagType(importRecord.status)">
              {{ getStatusText(importRecord.status) }}
            </el-tag>
          </div>
        </template>
        <template #extra>
          <el-button @click="goBack">返回列表</el-button>
        </template>
      </el-page-header>
    </div>

    <!-- 主内容区：分屏布局 -->
    <div v-if="!loading" class="split-container">
      <!-- 左侧：原文预览 -->
      <div class="left-panel">
        <div class="panel-header">
          <el-icon><DocumentCopy /></el-icon>
          <span>原文预览</span>
        </div>
        <div class="panel-body">
          <FileViewer
            v-if="importRecord?.originalFileUrl"
            :file-url="importRecord.originalFileUrl"
            :file-type="importRecord.fileType"
          />
          <el-empty v-else description="无原文件" />
        </div>
      </div>

      <!-- 右侧：知识点列表 -->
      <div class="right-panel">
        <div class="panel-header">
          <el-icon><List /></el-icon>
          <span>知识点列表</span>
          <div class="header-actions">
            <el-input
              v-model="searchText"
              placeholder="搜索知识点..."
              prefix-icon="Search"
              clearable
              style="width: 200px"
            />
            <el-radio-group v-model="filterStatus" size="small">
              <el-radio-button label="ALL">
                全部 ({{ tempKnowledgePoints.length }})
              </el-radio-button>
              <el-radio-button label="PENDING">
                待确认 ({{ pendingCount }})
              </el-radio-button>
              <el-radio-button label="CONFIRMED">
                已确认 ({{ confirmedCount }})
              </el-radio-button>
              <el-radio-button label="DELETED">
                已删除 ({{ deletedCount }})
              </el-radio-button>
            </el-radio-group>
          </div>
        </div>

        <div class="panel-body">
          <!-- 知识点卡片列表 -->
          <div class="knowledge-point-list">
            <el-card
              v-for="kp in filteredKnowledgePoints"
              :key="kp.id"
              class="kp-card"
              :class="{
                'kp-confirmed': kp.status === 'CONFIRMED',
                'kp-deleted': kp.status === 'DELETED',
              }"
              shadow="hover"
            >
              <template #header>
                <div class="kp-header">
                  <el-icon v-if="kp.status === 'CONFIRMED'" color="#67c23a">
                    <CircleCheckFilled />
                  </el-icon>
                  <el-icon v-else-if="kp.status === 'DELETED'" color="#f56c6c">
                    <CircleCloseFilled />
                  </el-icon>
                  <el-icon v-else color="#909399">
                    <CircleCheck />
                  </el-icon>

                  <span class="kp-name">{{ kp.name }}</span>

                  <div class="kp-actions">
                    <el-button
                      v-if="kp.status !== 'DELETED'"
                      link
                      type="primary"
                      size="small"
                      @click="editKnowledgePoint(kp)"
                    >
                      编辑
                    </el-button>
                    <el-button
                      v-if="kp.status !== 'DELETED'"
                      link
                      type="danger"
                      size="small"
                      @click="deleteKnowledgePoint(kp)"
                    >
                      删除
                    </el-button>
                    <el-button
                      v-if="kp.status === 'DELETED'"
                      link
                      type="success"
                      size="small"
                      @click="restoreKnowledgePoint(kp)"
                    >
                      恢复
                    </el-button>
                  </div>
                </div>
              </template>

              <div class="kp-content">
                <!-- 前置依赖展示 -->
                <div class="dependencies">
                  <span class="dep-label">前置：</span>
                  <template v-if="getPrerequisites(kp).length > 0">
                    <el-tag
                      v-for="(prereq, idx) in getPrerequisites(kp)"
                      :key="idx"
                      size="small"
                      type="info"
                      style="margin-right: 4px"
                    >
                      {{ prereq.targetName }}
                    </el-tag>
                  </template>
                  <span v-else class="no-data">无</span>
                </div>

                <!-- 关键词展示 -->
                <div v-if="getKeywords(kp).length > 0" class="keywords">
                  <span class="dep-label">关键词：</span>
                  <el-tag
                    v-for="(keyword, idx) in getKeywords(kp)"
                    :key="idx"
                    size="small"
                    style="margin-right: 4px"
                  >
                    {{ keyword }}
                  </el-tag>
                </div>
              </div>
            </el-card>
          </div>

          <el-empty
            v-if="filteredKnowledgePoints.length === 0"
            description="暂无知识点"
          />
        </div>
      </div>
    </div>

    <!-- Loading -->
    <div v-else class="loading-container">
      <el-skeleton :rows="8" animated />
    </div>

    <!-- 底部操作栏 -->
    <div v-if="!loading && !isReadOnly" class="footer">
      <div class="footer-stats">
        <span>总数: <strong>{{ totalCount }}</strong></span>
        <el-divider direction="vertical" />
        <span>已确认: <strong style="color: #67c23a">{{ confirmedCount }}</strong></span>
        <el-divider direction="vertical" />
        <span>待确认: <strong style="color: #e6a23c">{{ pendingCount }}</strong></span>
        <el-divider direction="vertical" />
        <span>已删除: <strong style="color: #f56c6c">{{ deletedCount }}</strong></span>
      </div>
      <div class="footer-actions">
        <el-button @click="saveDraft">保存草稿</el-button>
        <el-button type="warning" @click="batchConfirmAll">批量确认全部</el-button>
        <el-button type="primary" @click="confirmAll" :loading="saving">
          确认并保存
        </el-button>
      </div>
    </div>

    <!-- 编辑对话框 -->
    <el-dialog
      v-model="editDialogVisible"
      :title="`编辑知识点 - ${currentKp?.name || ''}`"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form v-if="currentKp" :model="currentKp" label-width="100px">
        <el-form-item label="知识点名称" required>
          <el-input v-model="currentKp.name" placeholder="如：平行四边形的性质" />
        </el-form-item>

        <el-form-item label="描述">
          <VditorEditor
            v-model="currentDescription"
            :height="'200px'"
            placeholder="输入知识点的详细描述..."
          />
        </el-form-item>

        <el-form-item label="关键词">
          <div class="keyword-input">
            <el-tag
              v-for="(keyword, index) in getKeywords(currentKp)"
              :key="index"
              closable
              @close="removeKeyword(index)"
              style="margin-right: 8px"
            >
              {{ keyword }}
            </el-tag>
            <el-input
              v-if="keywordInputVisible"
              ref="keywordInputRef"
              v-model="newKeyword"
              size="small"
              style="width: 120px"
              @keyup.enter="addKeyword"
              @blur="addKeyword"
            />
            <el-button v-else size="small" @click="showKeywordInput">
              + 添加关键词
            </el-button>
          </div>
        </el-form-item>

        <el-form-item label="前置依赖">
          <PrerequisiteEditor
            v-model="currentPrerequisites"
            :available-knowledge-points="availableKnowledgePoints"
            :current-kp-id="currentKp.id"
          />
        </el-form-item>

        <el-form-item label="重要性">
          <el-rate v-model="currentKp.importance" :max="5" />
        </el-form-item>

        <el-form-item label="难度">
          <el-rate v-model="currentKp.inherentDifficulty" :max="5" />
        </el-form-item>

      </el-form>

      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmDeleteInDialog">
          删除知识点
        </el-button>
        <el-button type="primary" @click="saveKnowledgePoint">
          保存修改
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  Document,
  DocumentCopy,
  List,
  CircleCheckFilled,
  CircleCloseFilled,
  CircleCheck,
} from '@element-plus/icons-vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import FileViewer from '#/components/FileViewer.vue';
import VditorEditor from '#/components/VditorEditor.vue';
import PrerequisiteEditor from '#/components/PrerequisiteEditor.vue';
import type {
  ImportConfirmData,
  TempKnowledgePoint,
} from '#/api/knowledge-point-import';
import {
  getImportConfirmData,
  updateTempKnowledgePoint,
  confirmAndSave,
} from '#/api/knowledge-point-import';

const route = useRoute();
const router = useRouter();

const recordId = computed(() => {
  const idParam = route.params.recordId;
  if (typeof idParam === 'string' && idParam.trim() !== '') {
    const parsed = Number.parseInt(idParam, 10);
    return Number.isNaN(parsed) ? undefined : parsed;
  }
  return undefined;
});

const currentDescription = computed({
  get() {
    return (currentKp.value?.description as string) || '';
  },
  set(val: string) {
    if (currentKp.value) {
      currentKp.value.description = val;
    }
  },
});

// 数据
const loading = ref(true);
const saving = ref(false);
const importRecord = ref<ImportConfirmData['importRecord'] | null>(null);
const tempKnowledgePoints = ref<TempKnowledgePoint[]>([]);
const totalCount = ref(0);
const confirmedCount = ref(0);
const pendingCount = ref(0);
const deletedCount = ref(0);

// 筛选和搜索
const searchText = ref('');
const filterStatus = ref('ALL');

// 编辑
const editDialogVisible = ref(false);
const currentKp = ref<TempKnowledgePoint | null>(null);
const currentPrerequisites = ref<any[]>([]);
const keywordInputVisible = ref(false);
const keywordInputRef = ref();
const newKeyword = ref('');

// 只读模式
const isReadOnly = computed(() => {
  return importRecord.value?.status === 'CONFIRMED';
});

// 可用知识点列表（用于前置依赖选择）
const availableKnowledgePoints = computed(() => {
  return tempKnowledgePoints.value
    .filter((kp) => kp.status !== 'DELETED')
    .map((kp) => ({ id: kp.id, name: kp.name }));
});

// 筛选后的知识点
const filteredKnowledgePoints = computed(() => {
  let list = tempKnowledgePoints.value;

  // 状态筛选
  if (filterStatus.value !== 'ALL') {
    list = list.filter((kp) => kp.status === filterStatus.value);
  }

  // 搜索筛选
  if (searchText.value) {
    const keyword = searchText.value.toLowerCase();
    list = list.filter((kp) => kp.name.toLowerCase().includes(keyword));
  }

  return list;
});

// 加载数据
const loadData = async () => {
  try {
    loading.value = true;
    console.log('🔍 开始加载数据, recordId:', recordId.value);

    if (!recordId.value) {
      throw new Error('无效的导入记录ID');
    }

    const data = await getImportConfirmData(recordId.value);
    
    console.log('📦 API 返回数据:', data);
    
    if (!data) {
      throw new Error('返回数据为空');
    }
    
    importRecord.value = data.importRecord;
    tempKnowledgePoints.value = data.tempKnowledgePoints || [];
    totalCount.value = data.totalCount || 0;
    confirmedCount.value = data.confirmedCount || 0;
    pendingCount.value = data.pendingCount || 0;
    deletedCount.value = data.deletedCount || 0;

    console.log('✅ 数据加载成功');
    console.log('  - 导入记录:', importRecord.value);
    console.log('  - 知识点数量:', tempKnowledgePoints.value.length);
  } catch (error: any) {
    console.error('❌ 数据加载失败:', error);
    console.error('  - recordId:', recordId.value);
    console.error('  - 错误详情:', error.response || error);
    ElMessage.error('加载失败: ' + (error.message || '未知错误'));
    
    // 如果加载失败，3秒后返回列表
    setTimeout(() => {
      router.push('/knowledge-graph/management');
    }, 3000);
  } finally {
    loading.value = false;
  }
};

// 解析 JSON 字段
const getPrerequisites = (kp: TempKnowledgePoint) => {
  if (!kp.prerequisites) {
    console.log('⚠️ 知识点无前置依赖:', kp.name);
    return [];
  }
  
  try {
    const parsed = JSON.parse(kp.prerequisites);
    console.log('✅ 解析前置依赖:', kp.name, '→', parsed);
    return parsed;
  } catch (error) {
    console.error('❌ 解析前置依赖失败:', kp.name, kp.prerequisites, error);
    return [];
  }
};

const getKeywords = (kp: TempKnowledgePoint) => {
  if (!kp.keywords) return [];
  try {
    const parsed = JSON.parse(kp.keywords);
    return parsed;
  } catch (error) {
    console.error('❌ 解析关键词失败:', kp.name, kp.keywords, error);
    return [];
  }
};

// 编辑知识点
const editKnowledgePoint = (kp: TempKnowledgePoint) => {
  currentKp.value = JSON.parse(JSON.stringify(kp)); // 深拷贝
  currentPrerequisites.value = getPrerequisites(kp);
  editDialogVisible.value = true;
};

// 保存知识点
const saveKnowledgePoint = async () => {
  if (!currentKp.value) return;

  try {
    // 更新 prerequisites
    currentKp.value.prerequisites = JSON.stringify(currentPrerequisites.value);
    
    // 更新状态为已确认
    if (currentKp.value.status === 'PENDING') {
      currentKp.value.status = 'CONFIRMED';
    }

    await updateTempKnowledgePoint(currentKp.value);

    // 更新本地数据
    const index = tempKnowledgePoints.value.findIndex(
      (kp) => kp.id === currentKp.value!.id
    );
    if (index !== -1) {
      tempKnowledgePoints.value[index] = { ...currentKp.value };
    }

    // 重新统计
    updateCounts();

    editDialogVisible.value = false;
    ElMessage.success('保存成功');
  } catch (error: any) {
    console.error('保存失败:', error);
    ElMessage.error('保存失败: ' + (error.message || '未知错误'));
  }
};

// 删除知识点
const deleteKnowledgePoint = (kp: TempKnowledgePoint) => {
  ElMessageBox.confirm(
    `确定删除知识点"${kp.name}"吗？`,
    '删除确认',
    { type: 'warning' }
  ).then(async () => {
    try {
      kp.status = 'DELETED';
      await updateTempKnowledgePoint(kp);

    const index = tempKnowledgePoints.value.findIndex((k) => k.id === kp.id);
    if (index !== -1 && tempKnowledgePoints.value[index]) {
      tempKnowledgePoints.value[index]!.status = 'DELETED';
    }

      updateCounts();
      ElMessage.success('已删除');
    } catch (error: any) {
      ElMessage.error('删除失败: ' + (error.message || '未知错误'));
    }
  }).catch(() => {});
};

// 在对话框中删除
const confirmDeleteInDialog = () => {
  if (!currentKp.value) return;
  
  ElMessageBox.confirm(
    `确定删除知识点"${currentKp.value.name}"吗？`,
    '删除确认',
    { type: 'warning' }
  ).then(async () => {
    if (!currentKp.value) return;
    
    currentKp.value.status = 'DELETED';
    await updateTempKnowledgePoint(currentKp.value);

    const index = tempKnowledgePoints.value.findIndex(
      (kp) => currentKp.value && kp.id === currentKp.value.id
    );
    if (index !== -1 && tempKnowledgePoints.value[index]) {
      tempKnowledgePoints.value[index]!.status = 'DELETED';
    }

    updateCounts();
    editDialogVisible.value = false;
    ElMessage.success('已删除');
  }).catch(() => {});
};

// 恢复知识点
const restoreKnowledgePoint = async (kp: TempKnowledgePoint) => {
  try {
    kp.status = 'PENDING';
    await updateTempKnowledgePoint(kp);

    const index = tempKnowledgePoints.value.findIndex((k) => k.id === kp.id);
    if (index !== -1 && tempKnowledgePoints.value[index]) {
      tempKnowledgePoints.value[index]!.status = 'PENDING';
    }

    updateCounts();
    ElMessage.success('已恢复');
  } catch (error: any) {
    ElMessage.error('恢复失败: ' + (error.message || '未知错误'));
  }
};

// 关键词管理
const showKeywordInput = () => {
  keywordInputVisible.value = true;
  nextTick(() => {
    keywordInputRef.value?.focus();
  });
};

const addKeyword = () => {
  if (!currentKp.value || !newKeyword.value.trim()) {
    keywordInputVisible.value = false;
    return;
  }

  const keywords = getKeywords(currentKp.value);
  keywords.push(newKeyword.value.trim());
  currentKp.value.keywords = JSON.stringify(keywords);

  newKeyword.value = '';
  keywordInputVisible.value = false;
};

const removeKeyword = (index: number) => {
  if (!currentKp.value) return;
  const keywords = getKeywords(currentKp.value);
  keywords.splice(index, 1);
  currentKp.value.keywords = JSON.stringify(keywords);
};

// 批量确认
const batchConfirmAll = async () => {
  const pendingList = tempKnowledgePoints.value.filter(
    (kp) => kp.status === 'PENDING'
  );

  if (pendingList.length === 0) {
    ElMessage.info('没有待确认的知识点');
    return;
  }

  ElMessageBox.confirm(
    `将批量确认 ${pendingList.length} 个待确认知识点，是否继续？`,
    '批量确认',
    { type: 'warning' }
  ).then(async () => {
    try {
      for (const kp of pendingList) {
        kp.status = 'CONFIRMED';
        await updateTempKnowledgePoint(kp);
      }

      updateCounts();
      ElMessage.success(`已确认 ${pendingList.length} 个知识点`);
    } catch (error: any) {
      ElMessage.error('批量确认失败: ' + (error.message || '未知错误'));
    }
  }).catch(() => {});
};

// 保存草稿
const saveDraft = async () => {
  ElMessage.success('草稿已保存（所有修改已实时保存）');
};

// 确认并保存
const confirmAll = async () => {
  // 先批量确认待确认的
  const pendingList = tempKnowledgePoints.value.filter(
    (kp) => kp.status === 'PENDING'
  );

  if (pendingList.length > 0) {
    try {
      for (const kp of pendingList) {
        kp.status = 'CONFIRMED';
        await updateTempKnowledgePoint(kp);
      }
    } catch (error: any) {
      ElMessage.error('确认失败: ' + (error.message || '未知错误'));
      return;
    }
  }

  ElMessageBox.confirm(
    '确认后将保存到数据库，无法撤销，是否继续？',
    '最终确认',
    { type: 'warning' }
  ).then(async () => {
    try {
      if (!recordId.value) {
        throw new Error('无效的导入记录ID');
      }
      saving.value = true;
      const result = await confirmAndSave(recordId.value);
      
      ElMessage.success(result.message || '保存成功');
      
      // 刷新数据
      await loadData();
    } catch (error: any) {
      ElMessage.error('保存失败: ' + (error.message || '未知错误'));
    } finally {
      saving.value = false;
    }
  }).catch(() => {});
};

// 更新统计
const updateCounts = () => {
  confirmedCount.value = tempKnowledgePoints.value.filter(
    (kp) => kp.status === 'CONFIRMED'
  ).length;
  pendingCount.value = tempKnowledgePoints.value.filter(
    (kp) => kp.status === 'PENDING'
  ).length;
  deletedCount.value = tempKnowledgePoints.value.filter(
    (kp) => kp.status === 'DELETED'
  ).length;
};

// 状态文本
const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    PENDING: '待处理',
    PROCESSING: '处理中',
    PARSED: '待确认',
    CONFIRMED: '已确认',
    FAILED: '失败',
  };
  return map[status] || status;
};

const getStatusTagType = (status: string) => {
  const map: Record<string, any> = {
    PENDING: 'info',
    PROCESSING: 'warning',
    PARSED: 'warning',
    CONFIRMED: 'success',
    FAILED: 'danger',
  };
  return map[status] || 'info';
};

// 返回
const goBack = () => {
  router.push('/knowledge-graph');
};

onMounted(() => {
  loadData();
});
</script>

<style lang="scss" scoped>
.import-confirm-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;

  .header {
    background: white;
    padding: 16px 24px;
    border-bottom: 1px solid #ebeef5;

    .header-content {
      display: flex;
      align-items: center;
      gap: 12px;

      .title {
        font-size: 18px;
        font-weight: 600;
        color: #303133;
      }
    }
  }

  .split-container {
    flex: 1;
    display: flex;
    gap: 16px;
    padding: 16px;
    overflow: hidden;

    .left-panel,
    .right-panel {
      display: flex;
      flex-direction: column;
      background: white;
      border-radius: 8px;
      overflow: hidden;
    }

    .left-panel {
      width: 40%;
      min-width: 450px;
    }

    .right-panel {
      flex: 1;
      min-width: 600px;
    }

    .panel-header {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 16px 20px;
      border-bottom: 1px solid #ebeef5;
      font-weight: 600;
      color: #303133;

      .header-actions {
        flex: 1;
        display: flex;
        justify-content: flex-end;
        gap: 12px;
      }
    }

    .panel-body {
      flex: 1;
      overflow-y: auto;
      padding: 16px;
    }
  }

  .knowledge-point-list {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .kp-card {
      &.kp-confirmed {
        border-color: #67c23a;
      }

      &.kp-deleted {
        opacity: 0.6;
        border-color: #f56c6c;
      }

      .kp-header {
        display: flex;
        align-items: center;
        gap: 8px;

        .kp-name {
          flex: 1;
          font-size: 15px;
          font-weight: 500;
          color: #303133;
        }

        .kp-actions {
          display: flex;
          gap: 4px;
        }
      }

      .kp-content {
        margin-top: 12px;

        .dependencies,
        .keywords {
          display: flex;
          align-items: center;
          gap: 8px;
          margin-bottom: 8px;

          .dep-label {
            font-size: 13px;
            color: #909399;
            min-width: 60px;
          }

          .no-data {
            font-size: 13px;
            color: #c0c4cc;
          }
        }
      }
    }
  }

  .footer {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 16px 24px;
    background: white;
    border-top: 1px solid #ebeef5;

    .footer-stats {
      display: flex;
      align-items: center;
      gap: 16px;
      font-size: 14px;
      color: #606266;
    }

    .footer-actions {
      display: flex;
      gap: 12px;
    }
  }

  .loading-container {
    padding: 40px;
  }

  .keyword-input {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    align-items: center;
  }
}
</style>

