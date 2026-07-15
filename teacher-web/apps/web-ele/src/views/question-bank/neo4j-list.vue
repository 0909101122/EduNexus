<script setup lang="ts">
import type { Neo4jQuestionVO } from '#/api/neo4j-question';

import { onMounted, reactive, ref } from 'vue';

import { Search, Star } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

import { neo4jQuestionApi } from '#/api/neo4j-question';

// 搜索表单
const searchForm = reactive({
  grade: '',
  subject: '',
  difficultyLevel: undefined as number | undefined,
  questionType: '',
  keyword: '',
  sortBy: 'createdAt' as
    | 'correctRate'
    | 'createdAt'
    | 'difficultyLevel'
    | 'useCount',
  sortOrder: 'desc' as 'asc' | 'desc',
});

// 分页
const pagination = reactive({
  current: 1,
  size: 20,
  total: 0,
});

// 题目列表
const loading = ref(false);
const questionList = ref<Neo4jQuestionVO[]>([]);

// 选项数据
const gradeOptions = ref<string[]>([]);
const subjectOptions = ref<string[]>([]);
const questionTypeOptions = ref<string[]>([]);
const difficultyOptions = ref<Record<number, string>>({});

// 查看对话框
const viewDialogVisible = ref(false);
const currentQuestion = ref<Neo4jQuestionVO | null>(null);

// 加载题目列表
const loadQuestionList = async () => {
  loading.value = true;
  try {
    const result = await neo4jQuestionApi.getList({
      grade: searchForm.grade || undefined,
      subject: searchForm.subject || undefined,
      difficultyLevel: searchForm.difficultyLevel,
      questionType: searchForm.questionType || undefined,
      keyword: searchForm.keyword || undefined,
      sortBy: searchForm.sortBy,
      sortOrder: searchForm.sortOrder,
      pageNum: pagination.current,
      pageSize: pagination.size,
    });

    questionList.value = result.records;
    pagination.total = result.total;
  } catch (error: any) {
    ElMessage.error(error.message || '加载失败');
  } finally {
    loading.value = false;
  }
};

// 加载选项数据
const loadOptions = async () => {
  try {
    const [grades, subjects, types, levels] = await Promise.all([
      neo4jQuestionApi.getGrades(),
      neo4jQuestionApi.getSubjects(),
      neo4jQuestionApi.getQuestionTypes(),
      neo4jQuestionApi.getDifficultyLevels(),
    ]);

    gradeOptions.value = grades;
    subjectOptions.value = subjects;
    questionTypeOptions.value = types;
    difficultyOptions.value = levels;
  } catch (error: any) {
    console.error('加载选项失败:', error);
  }
};

// 搜索
const handleSearch = () => {
  pagination.current = 1;
  loadQuestionList();
};

// 重置
const handleReset = () => {
  Object.assign(searchForm, {
    grade: '',
    subject: '',
    difficultyLevel: undefined,
    questionType: '',
    keyword: '',
    sortBy: 'createdAt',
    sortOrder: 'desc',
  });
  handleSearch();
};

// 查看详情
const handleView = (row: Neo4jQuestionVO) => {
  currentQuestion.value = row;
  viewDialogVisible.value = true;
};

onMounted(() => {
  loadOptions();
  loadQuestionList();
});
</script>

<template>
  <div class="neo4j-question-list">
    <!-- 筛选条件 -->
    <el-card shadow="never">
      <el-form :model="searchForm" inline>
        <el-form-item label="年级">
          <el-select
            v-model="searchForm.grade"
            placeholder="请选择"
            clearable
            style="width: 150px"
          >
            <el-option
              v-for="grade in gradeOptions"
              :key="grade"
              :label="grade"
              :value="grade"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="学科">
          <el-select
            v-model="searchForm.subject"
            placeholder="请选择"
            clearable
            style="width: 150px"
          >
            <el-option
              v-for="subject in subjectOptions"
              :key="subject"
              :label="subject"
              :value="subject"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="难度">
          <el-select
            v-model="searchForm.difficultyLevel"
            placeholder="请选择"
            clearable
            style="width: 150px"
          >
            <el-option
              v-for="(label, level) in difficultyOptions"
              :key="level"
              :label="label"
              :value="parseInt(level as string)"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="题型">
          <el-select
            v-model="searchForm.questionType"
            placeholder="请选择"
            clearable
            style="width: 150px"
          >
            <el-option
              v-for="type in questionTypeOptions"
              :key="type"
              :label="type"
              :value="type"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="关键词">
          <el-input
            v-model="searchForm.keyword"
            placeholder="搜索题目内容"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>

        <el-form-item label="排序">
          <el-select
            v-model="searchForm.sortBy"
            placeholder="请选择"
            style="width: 150px"
          >
            <el-option label="创建时间" value="createdAt" />
            <el-option label="难度等级" value="difficultyLevel" />
            <el-option label="使用次数" value="useCount" />
            <el-option label="正确率" value="correctRate" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-radio-group v-model="searchForm.sortOrder">
            <el-radio-button value="desc">降序</el-radio-button>
            <el-radio-button value="asc">升序</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">
            搜索
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 题目列表 -->
    <el-card shadow="never" style="margin-top: 20px">
      <el-table
        v-loading="loading"
        :data="questionList"
        border
        stripe
        style="width: 100%"
      >
        <el-table-column prop="grade" label="年级" width="100" />

        <el-table-column prop="subjectType" label="学科" width="80" />

        <el-table-column
          prop="difficultyLevel"
          label="难度"
          width="120"
          align="center"
        >
          <template #default="{ row }">
            <el-rate
              :model-value="row.difficultyLevel"
              disabled
              show-score
              text-color="#ff9900"
            />
          </template>
        </el-table-column>

        <el-table-column prop="questionType" label="题型" width="100" />

        <el-table-column label="知识点" width="200">
          <template #default="{ row }">
            <div
              v-if="row.knowledgePoints && row.knowledgePoints.length > 0"
              class="knowledge-points-wrapper"
            >
              <el-tag
                v-for="kp in row.knowledgePoints"
                :key="kp.id"
                :type="kp.isPrimary ? 'primary' : ''"
                size="small"
                style="margin-right: 5px; margin-bottom: 5px"
              >
                {{ kp.name }}
                <el-icon v-if="kp.isPrimary" style="margin-left: 3px">
                  <Star />
                </el-icon>
              </el-tag>
            </div>
            <span v-else style="color: #999">-</span>
          </template>
        </el-table-column>

        <el-table-column
          prop="questionContent"
          label="题目内容"
          min-width="300"
          show-overflow-tooltip
        />

        <el-table-column label="来源" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.isAiGenerated" type="success">AI生成</el-tag>
            <el-tag v-else type="info">{{ row.source || '人工录入' }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column
          prop="useCount"
          label="使用次数"
          width="100"
          align="center"
          sortable
        />

        <el-table-column
          prop="correctRate"
          label="正确率"
          width="100"
          align="center"
          sortable
        >
          <template #default="{ row }">
            <span v-if="row.correctRate != null"
              >{{ row.correctRate.toFixed(1) }}%</span
            >
            <span v-else>-</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              size="small"
              @click="handleView(row)"
            >
              查看
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSearch"
          @current-change="handleSearch"
        />
      </div>
    </el-card>

    <!-- 查看对话框 -->
    <el-dialog v-model="viewDialogVisible" title="题目详情" width="800px">
      <el-descriptions v-if="currentQuestion" :column="2" border>
        <el-descriptions-item label="年级">
          {{ currentQuestion.grade }}
        </el-descriptions-item>
        <el-descriptions-item label="学科">
          {{ currentQuestion.subjectType }}
        </el-descriptions-item>
        <el-descriptions-item label="难度">
          <el-rate
            :model-value="currentQuestion.difficultyLevel"
            disabled
            show-score
          />
        </el-descriptions-item>
        <el-descriptions-item label="题型">
          {{ currentQuestion.questionType }}
        </el-descriptions-item>
        <el-descriptions-item label="使用次数">
          {{ currentQuestion.useCount }}
        </el-descriptions-item>
        <el-descriptions-item label="正确率">
          {{
            currentQuestion.correctRate
              ? `${currentQuestion.correctRate.toFixed(1)}%`
              : '-'
          }}
        </el-descriptions-item>
        <el-descriptions-item label="知识点" :span="2">
          <el-tag
            v-for="kp in currentQuestion.knowledgePoints"
            :key="kp.id"
            :type="kp.isPrimary ? 'primary' : ''"
            size="small"
            style="margin-right: 5px"
          >
            {{ kp.name }}
            <el-icon v-if="kp.isPrimary"><Star /></el-icon>
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="题目内容" :span="2">
          <div style="white-space: pre-wrap">
            {{ currentQuestion.questionContent }}
          </div>
        </el-descriptions-item>
        <el-descriptions-item
          v-if="currentQuestion.options && currentQuestion.options.length > 0"
          label="选项"
          :span="2"
        >
          <div v-for="(option, index) in currentQuestion.options" :key="index">
            {{ option }}
          </div>
        </el-descriptions-item>
        <el-descriptions-item label="正确答案" :span="2">
          <el-tag type="success">{{ currentQuestion.correctAnswer }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item
          v-if="currentQuestion.answerAnalysis"
          label="答案解析"
          :span="2"
        >
          <div style="white-space: pre-wrap">
            {{ currentQuestion.answerAnalysis }}
          </div>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.neo4j-question-list {
  padding: 20px;

  .pagination-container {
    margin-top: 20px;
    text-align: right;
  }

  .knowledge-points-wrapper {
    display: flex;
    flex-wrap: wrap;
    gap: 5px;
  }
}
</style>
