<template>
  <div class="prerequisite-editor">
    <div class="header">
      <span class="title">前置依赖关系</span>
      <el-button type="primary" size="small" @click="showAddDialog">
        + 添加前置依赖
      </el-button>
    </div>

    <!-- 已添加的前置依赖列表 -->
    <div v-if="prerequisites.length > 0" class="prerequisite-list">
      <el-card
        v-for="(prereq, index) in prerequisites"
        :key="index"
        class="prerequisite-card"
        shadow="hover"
      >
        <div class="prereq-header">
          <el-icon color="#409EFF"><Link /></el-icon>
          <span class="prereq-name">{{ prereq.targetName }}</span>
          <el-button
            link
            type="danger"
            size="small"
            @click="removePrerequisite(index)"
          >
            删除
          </el-button>
        </div>

        <el-form label-width="100px" size="small">
          <el-form-item label="依赖强度">
            <el-select v-model="prereq.strength" @change="emitChange">
              <el-option label="必须掌握 (MUST)" value="MUST" />
              <el-option label="建议掌握 (SHOULD)" value="SHOULD" />
              <el-option label="可选掌握 (OPTIONAL)" value="OPTIONAL" />
            </el-select>
          </el-form-item>

          <el-form-item label="建议掌握度">
            <el-slider
              v-model="prereq.suggestedMastery"
              :min="0"
              :max="100"
              :marks="{ 0: '0%', 50: '50%', 100: '100%' }"
              @change="emitChange"
            />
          </el-form-item>

          <el-form-item label="依赖原因">
            <el-input
              v-model="prereq.reason"
              type="textarea"
              :rows="2"
              placeholder="说明为什么需要先掌握这个知识点"
              @input="emitChange"
            />
          </el-form-item>
        </el-form>
      </el-card>
    </div>

    <el-empty
      v-else
      description="暂无前置依赖"
      :image-size="80"
    />

    <!-- 添加前置依赖对话框 -->
    <el-dialog
      v-model="addDialogVisible"
      title="添加前置依赖"
      width="600px"
    >
      <el-form label-width="100px">
        <el-form-item label="选择知识点">
          <el-select
            v-model="selectedKpId"
            filterable
            placeholder="搜索知识点名称"
            style="width: 100%"
          >
            <el-option
              v-for="kp in availableKnowledgePoints"
              :key="kp.id"
              :label="kp.name"
              :value="kp.id"
              :disabled="isAlreadyAdded(kp.id)"
            >
              <div style="display: flex; justify-content: space-between">
                <span>{{ kp.name }}</span>
                <el-tag v-if="isAlreadyAdded(kp.id)" size="small" type="info">
                  已添加
                </el-tag>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :disabled="!selectedKpId"
          @click="confirmAdd"
        >
          添加
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import { Link } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

interface Prerequisite {
  targetId: string;
  targetName: string;
  strength: string;
  suggestedMastery: number;
  reason: string;
}

interface KnowledgePoint {
  id: string;
  name: string;
}

const props = defineProps<{
  modelValue: Prerequisite[];
  availableKnowledgePoints: KnowledgePoint[];
  currentKpId?: string;
}>();

const emit = defineEmits<{
  'update:modelValue': [value: Prerequisite[]];
}>();

const prerequisites = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val),
});

const addDialogVisible = ref(false);
const selectedKpId = ref('');

const showAddDialog = () => {
  selectedKpId.value = '';
  addDialogVisible.value = true;
};

const isAlreadyAdded = (kpId: string) => {
  return prerequisites.value.some((p) => p.targetId === kpId);
};

const confirmAdd = () => {
  const selectedKp = props.availableKnowledgePoints.find(
    (kp) => kp.id === selectedKpId.value
  );

  if (!selectedKp) {
    ElMessage.error('请选择知识点');
    return;
  }

  if (props.currentKpId && selectedKp.id === props.currentKpId) {
    ElMessage.error('不能添加自己作为前置依赖');
    return;
  }

  const newPrereq: Prerequisite = {
    targetId: selectedKp.id,
    targetName: selectedKp.name,
    strength: 'SHOULD',
    suggestedMastery: 60,
    reason: '',
  };

  prerequisites.value = [...prerequisites.value, newPrereq];
  addDialogVisible.value = false;
  ElMessage.success('添加成功');
};

const removePrerequisite = (index: number) => {
  prerequisites.value = prerequisites.value.filter((_, i) => i !== index);
  ElMessage.success('已删除');
};

const emitChange = () => {
  emit('update:modelValue', prerequisites.value);
};
</script>

<style lang="scss" scoped>
.prerequisite-editor {
  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;

    .title {
      font-size: 14px;
      font-weight: 600;
      color: #303133;
    }
  }

  .prerequisite-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .prerequisite-card {
    .prereq-header {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 12px;
      padding-bottom: 12px;
      border-bottom: 1px solid #ebeef5;

      .prereq-name {
        flex: 1;
        font-size: 14px;
        font-weight: 500;
        color: #303133;
      }
    }

    :deep(.el-form-item) {
      margin-bottom: 12px;
    }

    :deep(.el-form-item:last-child) {
      margin-bottom: 0;
    }
  }
}
</style>

