<script setup lang="ts">
import type { StatisticsDetail } from '#/api/statistics';

import { computed, onMounted, reactive, ref } from 'vue';

import { Refresh, Search } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

import { statisticsApi } from '#/api/statistics';

// 搜索表单
const searchForm = reactive({
  grade: '',
  subjectType: '',
});

// 数据
const loading = ref(false);
const statisticsList = ref<StatisticsDetail[]>([]);

// 统计数据
const totalCount = computed(() => {
  return statisticsList.value.reduce((sum, item) => sum + item.total_count, 0);
});

const templateCount = computed(() => {
  return statisticsList.value.reduce(
    (sum, item) => sum + item.template_count,
    0,
  );
});

const gradeCount = computed(() => {
  const grades = new Set(statisticsList.value.map((item) => item.grade));
  return grades.size;
});

const knowledgePointCount = computed(() => {
  const kps = new Set(statisticsList.value.map((item) => item.knowledge_point));
  return kps.size;
});

// 加载统计数据
const loadStatistics = async () => {
  loading.value = true;
  try {
    // ✅ 记住：requestClient 已经自动提取了 data，直接使用结果
    const result = await statisticsApi.getDetailedStatistics(searchForm);
    statisticsList.value = result || [];
  } catch (error) {
    console.error('加载统计数据失败:', error);
    ElMessage.error('加载失败');
  } finally {
    loading.value = false;
  }
};

// 重置
const handleReset = () => {
  searchForm.grade = '';
  searchForm.subjectType = '';
  loadStatistics();
};

// 初始化
onMounted(() => {
  loadStatistics();
});
</script>

<template>
  <div class="statistics-container">
    <!-- 筛选面板 -->
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="searchForm">
        <el-form-item label="年级">
          <el-select
            v-model="searchForm.grade"
            placeholder="全部年级"
            clearable
            style="width: 150px"
          >
            <el-option label="初一" value="初一" />
            <el-option label="初二" value="初二" />
            <el-option label="初三" value="初三" />
            <el-option label="高一" value="高一" />
            <el-option label="高二" value="高二" />
            <el-option label="高三" value="高三" />
          </el-select>
        </el-form-item>

        <el-form-item label="学科">
          <el-select
            v-model="searchForm.subjectType"
            placeholder="全部学科"
            clearable
            style="width: 150px"
          >
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="loadStatistics">
            查询
          </el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stats-cards">
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-item">
            <div class="stat-label">总题目数</div>
            <div class="stat-value">{{ totalCount }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-item">
            <div class="stat-label">示例题数</div>
            <div class="stat-value">{{ templateCount }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-item">
            <div class="stat-label">覆盖年级</div>
            <div class="stat-value">{{ gradeCount }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-item">
            <div class="stat-label">覆盖知识点</div>
            <div class="stat-value">{{ knowledgePointCount }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 详细统计表格 -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="card-header">
          <span>年级-知识点题目覆盖统计</span>
        </div>
      </template>

      <el-table v-loading="loading" :data="statisticsList" border stripe>
        <el-table-column prop="grade" label="年级" width="100" />
        <el-table-column prop="subject_type" label="学科" width="100" />
        <el-table-column
          prop="knowledge_point"
          label="知识点"
          min-width="200"
          show-overflow-tooltip
        />
        <el-table-column
          prop="total_count"
          label="题目总数"
          width="120"
          align="center"
        >
          <template #default="{ row }">
            <el-tag type="info">{{ row.total_count }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column
          prop="template_count"
          label="示例题数"
          width="120"
          align="center"
        >
          <template #default="{ row }">
            <el-tag type="success">{{ row.template_count }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="示例题比例" width="120" align="center">
          <template #default="{ row }">
            {{ ((row.template_count / row.total_count) * 100).toFixed(1) }}%
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<style lang="scss" scoped>
.statistics-container {
  padding: 20px;

  .filter-card {
    margin-bottom: 20px;
  }

  .stats-cards {
    margin-bottom: 20px;

    .stat-item {
      padding: 20px 0;
      text-align: center;

      .stat-label {
        margin-bottom: 10px;
        font-size: 14px;
        color: #909399;
      }

      .stat-value {
        font-size: 32px;
        font-weight: bold;
        color: #409eff;
      }
    }
  }

  .table-card {
    .card-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
    }
  }
}
</style>
