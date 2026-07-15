<template>
  <div class="teacher-account-stats">
    <div class="mb-6">
      <h2 class="mb-1 text-2xl font-semibold">教师账号统计</h2>
      <p class="text-gray-500">查看各教师账号的题库录入统计信息</p>
    </div>

    <div class="rounded-lg bg-white p-6 shadow-sm">
      <!-- 操作栏：搜索 + 刷新 -->
      <div class="flex items-center justify-between mb-6 gap-4">
        <div class="flex items-center gap-4">
          <el-input
            v-model="keyword"
            placeholder="按用户名或显示名搜索"
            clearable
            @clear="loadStats"
            @keyup.enter="loadStats"
            style="width: 320px"
          >
            <template #append>
              <el-button icon="el-icon-search" @click="loadStats" type="primary" />
            </template>
          </el-input>
        </div>

        <div class="flex items-center gap-3">
          <el-button type="primary" @click="loadStats" :loading="loading">
            <template #icon>
              <Refresh v-if="loading" class="animate-spin" />
              <Histogram v-else />
            </template>
            刷新统计
          </el-button>
        </div>
      </div>

      <!-- KPI 卡片 -->
      <div class="grid grid-cols-3 gap-4 mb-6">
        <el-card shadow="hover" class="p-4">
          <div class="text-sm text-gray-500">教师帐号数</div>
          <div class="mt-2 text-2xl font-semibold">{{ statsCount }}</div>
          <div class="mt-1 text-xs text-gray-400">当前系统已登记的教师账户</div>
        </el-card>
        <el-card shadow="hover" class="p-4">
          <div class="text-sm text-gray-500">导入任务总数</div>
          <div class="mt-2 text-2xl font-semibold text-blue-600">{{ totalImportTasks }}</div>
          <div class="mt-1 text-xs text-gray-400">由教师账号发起的导入任务总数</div>
        </el-card>
        <el-card shadow="hover" class="p-4">
          <div class="text-sm text-gray-500">入库题目总数</div>
          <div class="mt-2 text-2xl font-semibold text-green-600">{{ totalImportedQuestions }}</div>
          <div class="mt-1 text-xs text-gray-400">已成功入库的题目总数</div>
        </el-card>
      </div>

      <!-- 表格 -->
      <div style="overflow:auto">
        <el-table
          v-loading="loading"
          :data="filteredData"
          border
          stripe
          size="small"
          style="min-width:900px"
          :empty-text="loading ? '加载中...' : '暂无数据'"
        >
          <el-table-column prop="username" label="用户名" width="120" />
          <el-table-column prop="displayName" label="显示名" width="180" />
          <el-table-column prop="userType" label="用户类型" width="120">
            <template #default="scope">
              <el-tag :type="scope.row.userType === 'ADMIN' ? 'danger' : 'primary'">
                {{ scope.row.userType === 'ADMIN' ? '管理员' : '普通用户' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="importTaskCount" label="导入任务数" width="120" align="center">
            <template #default="scope">
              <span class="font-medium text-blue-600">{{ scope.row.importTaskCount || 0 }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="importedQuestionCount" label="入库题目数" width="120" align="center">
            <template #default="scope">
              <span class="font-medium text-green-600">{{ scope.row.importedQuestionCount || 0 }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" align="center">
            <template #default="scope">
              <el-button size="small" type="primary" text @click="viewDetail(scope.row)">查看详情</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="mt-4 text-sm text-gray-500">
        <p>数据说明：</p>
        <ul class="ml-4 list-inside list-disc">
          <li>导入任务数：该账号发起的文件导入任务总数</li>
          <li>入库题目数：该账号成功导入到题库的题目总数</li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
import { ElMessage } from 'element-plus';
import { Histogram, Refresh } from '@element-plus/icons-vue';

import { teacherAccountApi } from '#/api/system/teacher-account';

interface TeacherAccountStats {
  id: string;
  username: string;
  displayName: string;
  userType: string;
  importTaskCount: number;
  importedQuestionCount: number;
}

const loading = ref(false);
const statsData = ref<TeacherAccountStats[]>([]);
const keyword = ref('');

const statsCount = computed(() => statsData.value.length);
const totalImportTasks = computed(() =>
  statsData.value.reduce((acc, cur) => acc + (cur.importTaskCount || 0), 0),
);
const totalImportedQuestions = computed(() =>
  statsData.value.reduce((acc, cur) => acc + (cur.importedQuestionCount || 0), 0),
);

const filteredData = computed(() => {
  if (!keyword.value) return statsData.value;
  const kw = keyword.value.toLowerCase();
  return statsData.value.filter(
    (s) =>
      (s.username || '').toLowerCase().includes(kw) ||
      (s.displayName || '').toLowerCase().includes(kw),
  );
});

const loadStats = async () => {
  loading.value = true;
  try {
    const response = await teacherAccountApi.getStats();
    // 支持两种返回格式：1) { code, message, data }  2) 直接 data 数组
    if (response && typeof response === 'object' && 'data' in response) {
      statsData.value = (response as any).data || [];
    } else {
      statsData.value = (response as any) || [];
    }
  } catch (error) {
    console.error('加载统计数据失败:', error);
    ElMessage.error('加载统计数据失败');
  } finally {
    loading.value = false;
  }
};

const viewDetail = (row: TeacherAccountStats) => {
  ElMessage.info(`查看 ${row.displayName} 的详细统计信息`);
  // TODO: 可以扩展为打开详情对话框或跳转到详细统计页面
};

onMounted(() => {
  loadStats();
});
</script>

<style scoped>
.teacher-account-stats {
  padding: 20px;
}
.el-card {
  border-radius: 8px;
}
.el-table .el-table__header th {
  background: #fafafa;
}
</style>
