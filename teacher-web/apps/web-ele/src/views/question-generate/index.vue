<script setup lang="ts">
import type { GeneratedQuestion } from '#/api/question-generate';

import { computed, onMounted, ref } from 'vue';

import { ElMessage, ElNotification } from 'element-plus';

import { knowledgePointApi } from '#/api/knowledge-point';
import { questionBankApi } from '#/api/question-bank';
import { questionGenerateApi } from '#/api/question-generate';

// 数据
const formRef = ref();
const formData = ref({
  grade: '',
  subject: '',
  edition: '',
  semester: '',
  knowledgePointId: '',
  knowledgePointName: '',
  exampleQuestionId: '',
  exampleQuestionContent: '',
  questionFormats: ['选择题'],
  count: 5,
  difficultyLevel: '简单' as '中等' | '困难' | '简单' | '随机', // 新增难度字段
});

const knowledgePoints = ref<Array<{ id: string; name: string }>>([]);
const exampleQuestions = ref<Array<any>>([]);
const generateResult = ref<GeneratedQuestion[]>([]);
const loading = ref(false);
const loadingKnowledgePoints = ref(false);
const loadingQuestions = ref(false);
const detailDialogVisible = ref(false);
const selectedQuestion = ref<GeneratedQuestion | null>(null);

// 计算属性
const selectedExample = computed(() => {
  if (!formData.value.exampleQuestionId) return null;
  return exampleQuestions.value.find(
    (q) => q.id === formData.value.exampleQuestionId,
  );
});

// 加载知识点列表
const loadKnowledgePoints = async () => {
  loadingKnowledgePoints.value = true;
  try {
    const response = await knowledgePointApi.getList({
      grade: formData.value.grade,
      subjectType: formData.value.subject,
      edition: formData.value.edition,
      semester: formData.value.semester,
    });
    // requestClient 已经自动提取 data 字段，所以 response 直接是数组
    if (response) {
      knowledgePoints.value = response as any; // 保留树形结构
    }
  } catch (error) {
    console.error('加载知识点失败:', error);
    ElMessage.error('加载知识点失败');
  } finally {
    loadingKnowledgePoints.value = false;
  }
};

// 年级变化事件
const onGradeChange = () => {
  formData.value.knowledgePointId = '';
  formData.value.knowledgePointName = '';
  exampleQuestions.value = [];
  generateResult.value = [];
  // 年级或学科变化后，加载新的知识点列表
  if (formData.value.grade && formData.value.subject) {
    loadKnowledgePoints();
  }
};

// 学科变化事件
const onSubjectChange = () => {
  formData.value.knowledgePointId = '';
  formData.value.knowledgePointName = '';
  exampleQuestions.value = [];
  generateResult.value = [];
  // 年级或学科变化后，加载新的知识点列表
  if (formData.value.grade && formData.value.subject) {
    loadKnowledgePoints();
  }
};

// 教材版本变化事件
const onEditionChange = () => {
  formData.value.knowledgePointId = '';
  formData.value.knowledgePointName = '';
  exampleQuestions.value = [];
  generateResult.value = [];
  // 教材版本变化后，加载新的知识点列表
  if (formData.value.grade && formData.value.subject) {
    loadKnowledgePoints();
  }
};

// 上下册变化事件
const onSemesterChange = () => {
  formData.value.knowledgePointId = '';
  formData.value.knowledgePointName = '';
  exampleQuestions.value = [];
  generateResult.value = [];
  // 上下册变化后，加载新的知识点列表
  if (formData.value.grade && formData.value.subject) {
    loadKnowledgePoints();
  }
};

// 知识点变化事件
const onKnowledgePointChange = async () => {
  console.log('知识点选择变化:', {
    selectedId: formData.value.knowledgePointId,
    allKnowledgePoints: knowledgePoints.value,
  });

  // 递归查找知识点（处理树形结构）
  const findKnowledgePoint = (nodes: any[], id: string): any => {
    for (const node of nodes) {
      if (node.id === id) {
        return node;
      }
      if (node.children && node.children.length > 0) {
        const found = findKnowledgePoint(node.children, id);
        if (found) return found;
      }
    }
    return null;
  };

  const kp = findKnowledgePoint(
    knowledgePoints.value,
    formData.value.knowledgePointId,
  );

  if (kp) {
    formData.value.knowledgePointName = kp.name;
    console.log('找到知识点:', kp.name);
  } else {
    console.warn('未找到知识点:', formData.value.knowledgePointId);
    ElMessage.warning('未找到该知识点');
    return;
  }

  // 加载该知识点的题目
  loadingQuestions.value = true;
  try {
    console.log('查询知识点题目:', formData.value.knowledgePointName);
    // ✅ 传递知识点名称给后端（精确查询）
    const response = await questionBankApi.queryByKnowledgePoint(
      formData.value.knowledgePointName,
    );
    console.log('获取到题目数:', response?.length || 0);
    if (response) {
      exampleQuestions.value = response as any; // requestClient 已提取 data
    }
  } catch (error) {
    console.error('加载题目失败:', error);
    ElMessage.error('加载题目失败');
  } finally {
    loadingQuestions.value = false;
  }
};

// 示例题目变化事件
const onExampleQuestionChange = () => {
  const example = selectedExample.value;
  if (example) {
    formData.value.exampleQuestionContent = example.questionContent;
    formData.value.exampleQuestionId = example.id;
  }
};

// 生成题目
const generateQuestions = async () => {
  if (!formData.value.knowledgePointId) {
    ElMessage.warning('请选择知识点');
    return;
  }

  if (!formData.value.exampleQuestionId) {
    ElMessage.warning('请选择示例题目');
    return;
  }

  if (formData.value.questionFormats.length === 0) {
    ElMessage.warning('请选择题目格式');
    return;
  }

  loading.value = true;
  try {
    // 显示正在处理的提示
    const loadingInstance = ElNotification({
      type: 'info',
      title: '✨ 正在生成题目',
      message: `正在调用 AI 生成 ${formData.value.count} 道题目，请稍候...（这可能需要数分钟时间）`,
      duration: 0, // 不自动关闭
      position: 'top-right',
    });

    // 🆕 根据难度选择转换为数值范围
    const difficultyMap: Record<string, [number, number]> = {
      简单: [1, 2],
      中等: [3, 3],
      困难: [4, 5],
      随机: [1, 5],
    };
    const [minDifficulty, maxDifficulty] = difficultyMap[
      formData.value.difficultyLevel
    ] || [1, 5];

    // 🆕 构建请求数据，排除 difficultyLevel 字符串，只发送数字范围
    const requestData = {
      grade: formData.value.grade,
      subject: formData.value.subject,
      edition: formData.value.edition,
      semester: formData.value.semester,
      knowledgePointId: formData.value.knowledgePointId,
      knowledgePointName: formData.value.knowledgePointName,
      exampleQuestionId: formData.value.exampleQuestionId,
      exampleQuestionContent: formData.value.exampleQuestionContent,
      questionFormats: formData.value.questionFormats,
      count: formData.value.count,
      minDifficulty, // ✅ 发送数字而不是字符串
      maxDifficulty, // ✅ 发送数字而不是字符串
      // ❌ 不发送 difficultyLevel 字符串
    };

    const response =
      await questionGenerateApi.generateByKnowledgePoint(requestData);

    // 关闭加载提示
    loadingInstance.close?.();

    if (response) {
      generateResult.value = response as any; // requestClient 已提取 data 和检查 code
      ElNotification({
        type: 'success',
        title: '✅ 生成成功',
        message: `成功生成 ${generateResult.value.length} 道题目，已保存到题库`,
        duration: 3000,
      });
    } else {
      ElMessage.error('生成失败：无响应数据');
    }
  } catch (error: any) {
    console.error('生成题目失败:', error);

    // 提供更详细的错误信息
    let errorMsg = '生成题目失败';
    if (error.message?.includes('timeout')) {
      errorMsg = 'AI 生成超时（超过 10 分钟），请稍后重试或减少生成数量';
    } else if (error.message?.includes('network')) {
      errorMsg = '网络连接失败，请检查网络并重试';
    } else if (error.message) {
      errorMsg = error.message;
    }

    ElMessage.error(errorMsg);
  } finally {
    loading.value = false;
  }
};

// 查看题目详情
const showQuestionDetail = (row: GeneratedQuestion) => {
  selectedQuestion.value = row;
  detailDialogVisible.value = true;
};

// 查看所有生成的题目
const viewGeneratedQuestions = () => {
  console.log('生成的题目列表:', generateResult.value);
  ElNotification({
    type: 'success',
    title: '生成完成',
    message: `${generateResult.value.length} 道题目已自动保存到题库`,
  });
};

// 重置表单
const resetForm = () => {
  formData.value = {
    grade: '三年级',
    subject: '数学',
    edition: '',
    semester: '',
    knowledgePointId: '',
    knowledgePointName: '',
    exampleQuestionId: '',
    exampleQuestionContent: '',
    questionFormats: ['选择题'],
    count: 5,
    difficultyLevel: '简单',
  };
  generateResult.value = [];
  exampleQuestions.value = [];
  knowledgePoints.value = [];
};

// 页面初始化
onMounted(() => {
  // 不再自动加载知识点，改为用户选择年级和学科后才加载
  console.log('AI 智能出题页面已加载');
});
</script>

<template>
  <div class="question-generate-container">
    <el-card class="generate-card">
      <template #header>
        <div class="card-header">
          <span class="title">✨ AI 智能出题</span>
          <el-button type="primary" @click="resetForm">重置</el-button>
        </div>
      </template>

      <el-form
        ref="formRef"
        :model="formData"
        label-width="120px"
        @submit.prevent
      >
        <!-- 第一步：选择年级、学科、教材版本、学期 -->
        <el-divider content-position="left">
          <span class="step-title">📚 第 1 步：选择基础信息</span>
        </el-divider>

        <el-form-item label="年级" required>
          <el-select
            v-model="formData.grade"
            placeholder="请选择年级"
            class="w-full"
            @change="onGradeChange"
          >
            <el-option label="一年级" value="一年级" />
            <el-option label="二年级" value="二年级" />
            <el-option label="三年级" value="三年级" />
            <el-option label="四年级" value="四年级" />
            <el-option label="五年级" value="五年级" />
            <el-option label="六年级" value="六年级" />
          </el-select>
        </el-form-item>

        <el-form-item label="学科" required>
          <el-select
            v-model="formData.subject"
            placeholder="请选择学科"
            class="w-full"
            @change="onSubjectChange"
          >
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
            <el-option label="科学" value="科学" />
          </el-select>
        </el-form-item>

        <el-form-item label="教材版本" required>
          <el-select
            v-model="formData.edition"
            placeholder="请选择教材版本"
            class="w-full"
            @change="onEditionChange"
          >
            <el-option label="人教版" value="人教版" />
            <el-option label="苏教版" value="苏教版" />
            <el-option label="北师大版" value="北师大版" />
            <el-option label="冀教版" value="冀教版" />
            <el-option label="浙教版" value="浙教版" />
            <el-option label="其他版本" value="其他版本" />
          </el-select>
        </el-form-item>

        <el-form-item label="上下册" required>
          <el-select
            v-model="formData.semester"
            placeholder="请选择上下册"
            class="w-full"
            @change="onSemesterChange"
          >
            <el-option label="上册" value="上册" />
            <el-option label="下册" value="下册" />
          </el-select>
        </el-form-item>

        <!-- 第二步：选择知识点 -->
        <el-divider content-position="left">
          <span class="step-title">🎯 第 2 步：选择知识点</span>
        </el-divider>

        <el-alert
          v-if="
            formData.grade &&
            formData.subject &&
            knowledgePoints.length === 0 &&
            !loadingKnowledgePoints
          "
          type="warning"
          :closable="false"
          class="mb-4"
        >
          该年级学科暂无知识点数据
        </el-alert>

        <el-form-item
          label="知识点"
          required
          v-if="formData.grade && formData.subject"
        >
          <el-tree-select
            v-model="formData.knowledgePointId"
            :data="knowledgePoints"
            node-key="id"
            :props="{ children: 'children', label: 'name' }"
            placeholder="请选择知识点"
            filterable
            class="w-full"
            @change="onKnowledgePointChange"
          />
        </el-form-item>

        <el-alert
          v-if="!formData.grade || !formData.subject"
          type="info"
          :closable="false"
          class="mb-4"
        >
          请先选择年级和学科以查询可用的知识点
        </el-alert>

        <!-- 第三步：选择示例题目 -->
        <el-divider content-position="left">
          <span class="step-title">📖 第 3 步：选择示例题目</span>
        </el-divider>

        <el-alert
          v-if="
            formData.knowledgePointId &&
            exampleQuestions.length === 0 &&
            !loadingQuestions
          "
          type="warning"
          :closable="false"
          class="mb-4"
        >
          该知识点暂无题目，请先上传题目
        </el-alert>

        <el-form-item
          label="示例题目"
          required
          v-if="formData.knowledgePointId && exampleQuestions.length > 0"
        >
          <el-select
            v-model="formData.exampleQuestionId"
            placeholder="请选择示例题目"
            filterable
            class="w-full"
            @change="onExampleQuestionChange"
          >
            <el-option
              v-for="q in exampleQuestions"
              :key="q.id"
              :label="`${q.questionType} - ${q.questionContent?.substring(0, 50)}...`"
              :value="q.id"
            />
          </el-select>

          <!-- 预览选中的示例题目 -->
          <div
            v-if="selectedExample"
            class="example-preview mt-3 rounded bg-blue-50 p-3"
          >
            <p class="font-semibold">📖 示例题目预览</p>
            <p class="mt-2">{{ selectedExample.questionContent }}</p>
            <p class="mt-1 text-sm text-gray-600">
              类型: {{ selectedExample.questionType }} | 难度:
              {{ selectedExample.difficultyLevel }}
            </p>
          </div>
        </el-form-item>

        <el-alert
          v-if="formData.knowledgePointId && exampleQuestions.length === 0"
          type="info"
          :closable="false"
          class="mb-4"
        >
          请先选择知识点以查询相关题目
        </el-alert>

        <!-- 第四步：选择题目格式和数量 -->
        <el-divider content-position="left">
          <span class="step-title">⚙️ 第 4 步：设置生成参数</span>
        </el-divider>

        <el-form-item label="题目格式" required>
          <el-checkbox-group v-model="formData.questionFormats">
            <el-checkbox label="选择题" />
            <el-checkbox label="判断题" />
            <el-checkbox label="填空题" />
            <el-checkbox label="计算题" />
            <el-checkbox label="应用题" />
            <el-checkbox label="简答题" />
          </el-checkbox-group>
        </el-form-item>

        <el-form-item label="题目难度" required>
          <el-select
            v-model="formData.difficultyLevel"
            placeholder="请选择题目难度"
            class="w-full"
          >
            <el-option label="简单（1-2）" value="简单" />
            <el-option label="中等（3）" value="中等" />
            <el-option label="困难（4-5）" value="困难" />
            <el-option label="随机混合（1-5）" value="随机" />
          </el-select>
        </el-form-item>

        <el-form-item label="生成数量" required>
          <el-input-number
            v-model="formData.count"
            :min="1"
            :max="20"
            placeholder="请输入生成数量"
          />
          <span class="ml-2 text-sm text-gray-600"
            >建议 3-10 道（数量越多耗时越长）</span
          >
        </el-form-item>

        <!-- 生成按钮 -->
        <el-form-item>
          <el-space>
            <el-button
              type="primary"
              @click="generateQuestions"
              :loading="loading"
              :disabled="
                !formData.knowledgePointId ||
                !formData.exampleQuestionId ||
                formData.questionFormats.length === 0
              "
            >
              🚀 生成题目
            </el-button>
            <el-button @click="resetForm">清除</el-button>
          </el-space>
        </el-form-item>
      </el-form>

      <!-- 生成结果 -->
      <div v-if="generateResult.length > 0" class="result-section mt-6">
        <div class="result-header">
          <h3>✅ 成功生成 {{ generateResult.length }} 道题目</h3>
          <el-button
            type="success"
            size="small"
            @click="viewGeneratedQuestions"
          >
            查看详情
          </el-button>
        </div>

        <el-table :data="generateResult" stripe class="mt-4" max-height="400">
          <el-table-column prop="questionType" label="类型" width="100" />
          <el-table-column
            prop="questionContent"
            label="题目内容"
            :show-overflow-tooltip="true"
          />
          <el-table-column prop="difficultyLevel" label="难度" width="60" />
          <el-table-column label="操作" width="100">
            <template #default="{ row }">
              <el-button
                type="primary"
                size="small"
                link
                @click="showQuestionDetail(row)"
              >
                查看
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>

    <!-- 题目详情弹窗 -->
    <el-dialog v-model="detailDialogVisible" title="题目详情" width="600px">
      <div v-if="selectedQuestion" class="question-detail">
        <div class="detail-item">
          <span class="label">题目内容:</span>
          <p>{{ selectedQuestion.questionContent }}</p>
        </div>

        <div class="detail-item">
          <span class="label">题目类型:</span>
          <span>{{ selectedQuestion.questionType }}</span>
        </div>

        <div
          v-if="selectedQuestion.options && selectedQuestion.options.length > 0"
          class="detail-item"
        >
          <span class="label">选项:</span>
          <div class="options-list">
            <div
              v-for="(opt, idx) in selectedQuestion.options"
              :key="idx"
              class="option-item"
            >
              {{ opt }}
            </div>
          </div>
        </div>

        <div class="detail-item">
          <span class="label">正确答案:</span>
          <span>{{ selectedQuestion.correctAnswer }}</span>
        </div>

        <div class="detail-item">
          <span class="label">答案解析:</span>
          <p>{{ selectedQuestion.answerAnalysis }}</p>
        </div>

        <div class="detail-item">
          <span class="label">难度等级:</span>
          <span>{{ selectedQuestion.difficultyLevel }}</span>
        </div>

        <div class="detail-item">
          <span class="label">知识点:</span>
          <span>{{ selectedQuestion.knowledgePointName }}</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.question-generate-container {
  min-height: 100vh;
  padding: 20px;
  background: #f5f7fa;

  .generate-card {
    max-width: 800px;
    margin: 0 auto;

    .card-header {
      display: flex;
      align-items: center;
      justify-content: space-between;

      .title {
        font-size: 18px;
        font-weight: 600;
      }
    }

    .example-preview {
      background: #f0f9ff;
      border-left: 3px solid #409eff;

      p {
        margin: 0;
        line-height: 1.6;
      }
    }

    .result-section {
      padding-top: 20px;
      border-top: 1px solid #ebeef5;

      .result-header {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 16px;

        h3 {
          margin: 0;
          color: #67c23a;
        }
      }
    }

    .question-detail {
      padding: 20px;

      .detail-item {
        display: flex;
        flex-direction: column;
        margin-bottom: 16px;

        .label {
          margin-bottom: 8px;
          font-weight: 600;
          color: #303133;
        }

        p {
          margin: 0;
          line-height: 1.6;
          color: #606266;
        }

        .options-list {
          display: flex;
          flex-direction: column;
          gap: 8px;

          .option-item {
            padding: 8px 12px;
            background: #f5f7fa;
            border-left: 3px solid #409eff;
            border-radius: 4px;
          }
        }
      }
    }
  }
}

:deep(.w-full) {
  width: 100%;
}

:deep(.mt-3) {
  margin-top: 12px;
}

:deep(.mt-4) {
  margin-top: 16px;
}

:deep(.p-3) {
  padding: 12px;
}

:deep(.bg-blue-50) {
  background-color: #f0f9ff;
}

:deep(.mb-4) {
  margin-bottom: 16px;
}

:deep(.rounded) {
  border-radius: 4px;
}

:deep(.mt-1) {
  margin-top: 4px;
}

:deep(.text-sm) {
  font-size: 12px;
}

:deep(.text-gray-600) {
  color: #909399;
}

:deep(.mt-6) {
  margin-top: 24px;
}

:deep(.font-semibold) {
  font-weight: 600;
}

:deep(.mt-2) {
  margin-top: 8px;
}

:deep(.step-title) {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
</style>
