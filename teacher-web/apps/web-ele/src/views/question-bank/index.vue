<script setup lang="ts">
import type { QuestionVO } from '#/api/question-bank';

import { onMounted, reactive, ref } from 'vue';

import {
  Calendar,
  CircleCheck,
  DataAnalysis,
  Delete,
  Picture,
  Plus,
  Remove,
  Search,
} from '@element-plus/icons-vue';
import { ElLoading, ElMessage, ElMessageBox } from 'element-plus';

import { questionBankApi } from '#/api/question-bank';
import ImageManager from '#/components/ImageManager.vue';
import VditorEditor from '#/components/VditorEditor.vue';

// 搜索表单
const searchForm = reactive({
  grade: '',
  subjectType: '',
  knowledgePoint: '',
  difficultyLevel: undefined as number | undefined,
  questionType: '',
  source: '', // 来源筛选
  keyword: '',
  createdTimeRange: null as [string, string] | null, // 录入时间范围
});

// 分页
const pagination = reactive({
  pageNum: 1,
  pageSize: 20,
  total: 0,
});

// 题目列表
const loading = ref(false);
const questionList = ref<QuestionVO[]>([]);
const knowledgePoints = ref<string[]>([]);
const selectedQuestions = ref<QuestionVO[]>([]);

// 对话框
const dialogVisible = ref(false);
const dialogTitle = ref('');
const isEdit = ref(false);
const formRef = ref();
const form = reactive({
  id: null,
  grade: '',
  subjectType: '',
  knowledgePoint: '',
  difficultyLevel: 3,
  questionType: '选择题',
  questionContent: '',
  options: ['', '', '', ''],
  correctAnswer: '',
  answerAnalysis: '',
  isTemplate: false,
  source: '人工录入',
  estimatedDuration: null, // 预估用时（秒）
  answerUnit: null as null | string, // 答案单位
});

// 表单验证规则
const rules = {
  grade: [{ required: true, message: '请选择年级', trigger: 'change' }],
  subjectType: [{ required: true, message: '请选择学科', trigger: 'change' }],
  knowledgePoint: [
    { required: true, message: '请输入知识点', trigger: 'blur' },
  ],
  difficultyLevel: [
    { required: true, message: '请选择难度', trigger: 'change' },
  ],
  questionType: [{ required: true, message: '请选择题型', trigger: 'change' }],
  questionContent: [
    { required: true, message: '请输入题目内容', trigger: 'blur' },
  ],
  correctAnswer: [
    { required: true, message: '请输入正确答案', trigger: 'blur' },
  ],
};

// 加载题目列表
const loadQuestionList = async () => {
  loading.value = true;
  try {
    console.log(
      '========== 发起翻页请求: pageNum=',
      pagination.pageNum,
      ', pageSize=',
      pagination.pageSize,
      '==========',
    );

    // 构建查询参数
    const params: any = {
      ...searchForm,
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
    };

    // 处理录入时间范围
    if (
      searchForm.createdTimeRange &&
      searchForm.createdTimeRange.length === 2
    ) {
      params.createdStartTime = `${searchForm.createdTimeRange[0]} 00:00:00`;
      params.createdEndTime = `${searchForm.createdTimeRange[1]} 23:59:59`;
      delete params.createdTimeRange; // 移除原始字段
    }

    console.log('查询参数:', params);

    // requestClient 已经自动提取了 data 字段，直接使用结果
    const result = await questionBankApi.getList(params);
    console.log('题目列表结果:', result);
    questionList.value = result.list || [];
    pagination.total = result.total || 0;
  } catch (error) {
    console.error('加载题目列表失败:', error);
    ElMessage.error('加载失败');
  } finally {
    loading.value = false;
  }
};

// 加载知识点列表
const loadKnowledgePoints = async () => {
  try {
    // requestClient 已经自动提取了 data 字段
    const result = await questionBankApi.getKnowledgePoints(
      searchForm.subjectType,
    );
    knowledgePoints.value = result || [];
  } catch (error) {
    console.error('加载知识点失败', error);
  }
};

// 搜索（点击搜索按钮时重置到第 1 页）
const handleSearch = () => {
  pagination.pageNum = 1;
  loadQuestionList();
};

// 翻页（直接加载，不重置页码）
const handlePageChange = () => {
  loadQuestionList();
};

// 重置
const handleReset = () => {
  Object.assign(searchForm, {
    grade: '',
    subjectType: '',
    knowledgePoint: '',
    difficultyLevel: null,
    questionType: '',
    source: '',
    keyword: '',
    createdTimeRange: null,
  });
  handleSearch();
};

// 查看今日录入
const handleSearchToday = () => {
  const today = new Date();
  const todayStr = today.toISOString().split('T')[0] as string; // YYYY-MM-DD 格式
  searchForm.createdTimeRange = [todayStr, todayStr];
  handleSearch();
};

// 格式化题型显示（英文 → 中文）
const formatQuestionType = (type: string): string => {
  const typeMap: Record<string, string> = {
    SINGLE_CHOICE: '选择题',
    MULTIPLE_CHOICE: '多选题',
    TRUE_FALSE: '判断题',
    FILL_BLANK: '填空题',
    SHORT_ANSWER: '简答题',
  };
  return typeMap[type] || type;
};

// 格式化时长显示（秒 → 分秒）
const formatDuration = (seconds: number): string => {
  if (!seconds) return '-';
  if (seconds < 60) {
    return `${seconds}秒`;
  }
  const minutes = Math.floor(seconds / 60);
  const remainingSeconds = seconds % 60;
  if (remainingSeconds === 0) {
    return `${minutes}分钟`;
  }
  return `${minutes}分${remainingSeconds}秒`;
};

// 新增
const handleAdd = () => {
  isEdit.value = false;
  dialogTitle.value = '新增题目';
  resetForm();
  dialogVisible.value = true;
};

// 编辑
const handleEdit = (row: any) => {
  console.log('=== 开始编辑题目 ===');
  console.log('原始数据:', row);

  isEdit.value = true;
  dialogTitle.value = '编辑题目';

  // 转换题型：数据库存储的是英文，前端显示中文
  const questionTypeMap: Record<string, string> = {
    SINGLE_CHOICE: '选择题',
    MULTIPLE_CHOICE: '多选题',
    TRUE_FALSE: '判断题',
    FILL_BLANK: '填空题',
    SHORT_ANSWER: '简答题',
  };

  // 深拷贝数据到表单
  Object.assign(form, {
    id: row.id,
    grade: row.grade || '',
    subjectType: row.subjectType || '',
    knowledgePoint: row.knowledgePoint || '',
    difficultyLevel: row.difficultyLevel || 3,
    questionType:
      questionTypeMap[row.questionType] || row.questionType || '选择题',
    questionContent: row.questionContent || '',
    correctAnswer: row.correctAnswer || '',
    answerAnalysis: row.answerAnalysis || '',
    isTemplate: row.isTemplate || false,
    source: row.source || '人工录入',
    estimatedDuration: row.estimatedDuration || null,
    answerUnit: row.answerUnit || null,
  });

  // 处理选项（确保是数组）
  // 选择题、多选题需要解析 options
  const needOptions = ['多选题', '选择题'].includes(form.questionType);
  if (needOptions) {
    if (Array.isArray(row.options)) {
      form.options = [...row.options];
    } else if (typeof row.options === 'string') {
      try {
        // 如果是 JSON 字符串，尝试解析
        form.options = JSON.parse(row.options);
      } catch {
        // 解析失败，按逗号分割
        form.options = row.options.split(',').map((opt: string) => opt.trim());
      }
    } else {
      form.options = ['', '', '', ''];
    }
  } else {
    form.options = ['', '', '', ''];
  }

  console.log('表单数据:', form);
  dialogVisible.value = true;
};

// 查看
const handleView = async (row: any) => {
  console.log('=== 查看题目详情（使用 Vditor 渲染）===');
  console.log('题目数据:', row);

  // 使用 Vditor 动态渲染 Markdown 内容
  const Vditor = (await import('vditor')).default;

  // 题目内容
  const questionContentDiv = document.createElement('div');
  await Vditor.preview(
    questionContentDiv,
    row.questionContent || '暂无题目内容',
    {
      mode: 'light',
      markdown: {
        toc: false,
        mark: false,
        footnotes: false,
        autoSpace: false,
      },
      math: {
        engine: 'KaTeX',
      },
    },
  );

  // 答案解析
  const answerAnalysisDiv = document.createElement('div');
  await Vditor.preview(answerAnalysisDiv, row.answerAnalysis || '暂无解析', {
    mode: 'light',
    markdown: {
      toc: false,
      mark: false,
      footnotes: false,
      autoSpace: false,
    },
    math: {
      engine: 'KaTeX',
    },
  });

  // 处理选项（如果有）
  let optionsHtml = '';
  const hasOptions =
    row.options && Array.isArray(row.options) && row.options.length > 0;

  if (hasOptions) {
    const optionDivs = await Promise.all(
      row.options.map(async (opt: string, index: number) => {
        const optDiv = document.createElement('div');
        const label = String.fromCharCode(65 + index); // A, B, C, D
        await Vditor.preview(optDiv, `**${label}.** ${opt || ''}`, {
          mode: 'light',
          markdown: {
            toc: false,
            mark: false,
            footnotes: false,
            autoSpace: false,
          },
          math: {
            engine: 'KaTeX',
          },
        });
        return optDiv.innerHTML;
      }),
    );

    optionsHtml = optionDivs.join('<div style="margin: 8px 0;"></div>');
  }

  // 显示对话框
  ElMessageBox.alert(
    `<div style="max-height: 700px; overflow-y: auto; line-height: 1.8; color: #303133;">
      <div style="margin-bottom: 20px;">
        <strong style="color: #409eff; font-size: 18px; display: block; margin-bottom: 10px;">📝 题目内容</strong>
        <div style="padding: 15px; background: #f5f7fa; border-radius: 8px; border-left: 4px solid #409eff; color: #303133;">
          ${questionContentDiv.innerHTML}
        </div>
      </div>
      ${
        hasOptions
          ? `
        <div style="margin-bottom: 20px;">
          <strong style="color: #409eff; font-size: 18px; display: block; margin-bottom: 10px;">📋 选项</strong>
          <div style="padding: 15px; background: #f5f7fa; border-radius: 8px; border-left: 4px solid #409eff; color: #303133;">
            ${optionsHtml}
          </div>
        </div>
      `
          : ''
      }
      <div style="margin-bottom: 20px;">
        <strong style="color: #67c23a; font-size: 18px; display: block; margin-bottom: 10px;">✅ 正确答案</strong>
        <div style="padding: 15px; background: #f0f9ff; border-radius: 8px; border-left: 4px solid #67c23a; color: #303133;">
          <span style="color: #67c23a; font-weight: bold; font-size: 16px;">${row.correctAnswer || '暂无答案'}</span>
        </div>
      </div>
      <div style="margin-bottom: 20px;">
        <strong style="color: #e6a23c; font-size: 18px; display: block; margin-bottom: 10px;">💡 答案解析</strong>
        <div style="padding: 15px; background: #fef5e7; border-radius: 8px; border-left: 4px solid #e6a23c; color: #303133;">
          ${answerAnalysisDiv.innerHTML}
        </div>
      </div>
    </div>`,
    '题目详情',
    {
      dangerouslyUseHTMLString: true,
      confirmButtonText: '关闭',
      customStyle: { width: '800px', maxHeight: '80vh' },
    },
  );
};

// 判断题目是否有图片
const hasQuestionImages = (row: any): boolean => {
  if (!row.questionImagesPath) return false;
  try {
    const imagesData = JSON.parse(row.questionImagesPath);
    return imagesData.images && imagesData.images.length > 0;
  } catch {
    return false;
  }
};

// 获取题目图片列表
const getQuestionImages = (row: any): any[] => {
  if (!row.questionImagesPath) return [];
  try {
    const imagesData = JSON.parse(row.questionImagesPath);
    return imagesData.images || [];
  } catch {
    return [];
  }
};

// 获取图片完整 URL
const getImageUrl = (relativePath: string): string => {
  // 后端已经返回了完整的访问路径（如 /uploads/questions/images/20251031/xxx.png）
  // 直接拼接后端地址
  const baseURL =
    import.meta.env.VITE_API_BASE_URL ||
    'http://localhost:8080';
  return `${baseURL}${relativePath}`;
};

// 删除
const handleDelete = (row: any) => {
  ElMessageBox.confirm(
    `确定删除题目"${row.questionContent.slice(0, 20)}..."吗？`,
    '提示',
    {
      type: 'warning',
    },
  )
    .then(async () => {
      await questionBankApi.delete(row.id);
      ElMessage.success('删除成功');
      loadQuestionList();
    })
    .catch(() => {});
};

// 多选变化
const handleSelectionChange = (selection: QuestionVO[]) => {
  selectedQuestions.value = selection;
};

// 批量删除
const handleBatchDelete = () => {
  if (selectedQuestions.value.length === 0) {
    ElMessage.warning('请先选择要删除的题目');
    return;
  }

  ElMessageBox.confirm(
    `确定删除选中的 ${selectedQuestions.value.length} 道题目吗？`,
    '批量删除',
    {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
    },
  )
    .then(async () => {
      const ids = selectedQuestions.value.map((q) => q.id);
      await questionBankApi.batchDelete(ids);
      ElMessage.success(`成功删除 ${ids.length} 道题目`);
      selectedQuestions.value = [];
      loadQuestionList();
    })
    .catch(() => {});
};

// 题目去重
const handleDeduplicate = () => {
  ElMessageBox.confirm(
    '将检测并删除重复题目（保留最早创建的题目），是否继续？',
    '题目去重',
    {
      type: 'warning',
      confirmButtonText: '开始去重',
      cancelButtonText: '取消',
    },
  )
    .then(async () => {
      const loading = ElLoading.service({
        lock: true,
        text: '正在检测重复题目...',
        background: 'rgba(0, 0, 0, 0.7)',
      });

      try {
        const result = await questionBankApi.deduplicate();
        loading.close();

        if (result.deletedCount > 0) {
          ElMessage.success(
            `去重完成！删除了 ${result.deletedCount} 道重复题目`,
          );
          loadQuestionList();
        } else {
          ElMessage.info('未发现重复题目');
        }
      } catch {
        loading.close();
        ElMessage.error('去重失败');
      }
    })
    .catch(() => {});
};

// Vditor 图片上传处理函数
const handleUploadQuestionImage = async (file: File): Promise<string> => {
  // 验证文件大小
  const maxSize = 10 * 1024 * 1024; // 10MB
  if (file.size > maxSize) {
    throw new Error(
      `图片大小不能超过 10MB（当前：${(file.size / 1024 / 1024).toFixed(2)}MB）`,
    );
  }

  // 验证文件类型
  if (!/image\/(jpeg|jpg|png|gif)/.test(file.type)) {
    throw new Error(`不支持的图片格式：${file.type}`);
  }

  // 上传图片
  const formData = new FormData();
  formData.append('file', file);

  const result = await questionBankApi.uploadQuestionImage(formData);

  // 返回图片 URL
  return result.url;
};

// 处理粘贴事件（支持粘贴图片）- 保留用于选项输入框
const handlePaste = async (
  event: ClipboardEvent,
  targetField: 'answerAnalysis' | 'questionContent' | number,
) => {
  const items = event.clipboardData?.items;
  if (!items) return;

  // 检查是否有图片
  const imageItems: DataTransferItem[] = [];
  for (const item of items) {
    if (item && item.type.startsWith('image/')) {
      imageItems.push(item);
    }
  }

  // 如果没有图片，允许正常粘贴文本
  if (imageItems.length === 0) return;

  // 阻止默认粘贴行为（避免粘贴图片的二进制数据）
  event.preventDefault();

  console.log(`📋 检测到粘贴 ${imageItems.length} 张图片`);

  // 上传所有图片
  for (const item of imageItems) {
    const file = item.getAsFile();
    if (!file) continue;

    // 验证文件大小
    const maxSize = 10 * 1024 * 1024; // 10MB
    if (file.size > maxSize) {
      ElMessage.error(
        `图片大小不能超过 10MB（当前：${(file.size / 1024 / 1024).toFixed(2)}MB）`,
      );
      continue;
    }

    // 验证文件类型
    if (!/image\/(jpeg|jpg|png)/.test(file.type)) {
      ElMessage.error(`只支持 JPG 和 PNG 格式的图片（当前：${file.type}）`);
      continue;
    }

    // 显示上传提示
    const loadingMsg = ElMessage.info({
      message: '正在上传图片...',
      duration: 0, // 不自动关闭
    });

    try {
      // 上传图片
      const formData = new FormData();
      formData.append('file', file);

      const result = await questionBankApi.uploadQuestionImage(formData);

      // 关闭加载提示
      loadingMsg.close();

      // 构建 Markdown 图片引用
      const markdown = `![](${result.url})`;

      // 获取当前输入框的值和光标位置
      const target = event.target as HTMLInputElement | HTMLTextAreaElement;
      const start = target.selectionStart || 0;
      const end = target.selectionEnd || 0;

      // 在光标位置插入 Markdown
      let currentValue = '';
      if (typeof targetField === 'number') {
        // 选项
        currentValue = form.options[targetField] || '';
        const newValue =
          currentValue.slice(0, Math.max(0, start)) +
          markdown +
          currentValue.slice(Math.max(0, end));
        form.options[targetField] = newValue;
        console.log(
          `✅ 图片已插入到选项 ${String.fromCharCode(65 + targetField)}`,
        );
      } else {
        // 题目内容或答案解析
        currentValue = form[targetField] || '';
        const newValue =
          currentValue.slice(0, Math.max(0, start)) +
          markdown +
          currentValue.slice(Math.max(0, end));
        form[targetField] = newValue;
        console.log(`✅ 图片已插入到 ${targetField}`);
      }

      // 显示成功提示
      ElMessage.success('图片上传成功');

      // 恢复光标位置（在插入的 Markdown 之后）
      setTimeout(() => {
        const newCursorPos = start + markdown.length;
        target.setSelectionRange(newCursorPos, newCursorPos);
        target.focus();
      }, 0);
    } catch (error) {
      loadingMsg.close();
      console.error('图片上传失败:', error);
      ElMessage.error('图片上传失败，请重试');
    }
  }
};

// 提交表单
const handleSubmit = async (continueAdd = false) => {
  await formRef.value.validate();

  try {
    // 转换题型：前端是中文，后端需要英文
    const questionTypeReverseMap: Record<string, string> = {
      选择题: 'SINGLE_CHOICE',
      多选题: 'MULTIPLE_CHOICE',
      判断题: 'TRUE_FALSE',
      填空题: 'FILL_BLANK',
      简答题: 'SHORT_ANSWER',
    };

    // 准备提交数据
    const submitData = {
      ...form,
      questionType:
        questionTypeReverseMap[form.questionType] || form.questionType,
    };

    if (isEdit.value && form.id !== null) {
      await questionBankApi.update(form.id, submitData);
      ElMessage.success('更新成功');
    } else {
      await questionBankApi.add(submitData);
      ElMessage.success('添加成功');
    }

    if (continueAdd) {
      resetForm();
    } else {
      dialogVisible.value = false;
    }

    loadQuestionList();
  } catch {
    ElMessage.error('操作失败');
  }
};

// 重置表单
const resetForm = () => {
  Object.assign(form, {
    id: null,
    grade: '',
    subjectType: '',
    knowledgePoint: '',
    difficultyLevel: 3,
    questionType: '选择题',
    questionContent: '',
    options: ['', '', '', ''],
    correctAnswer: '',
    answerAnalysis: '',
    isTemplate: false,
    source: '人工录入',
    estimatedDuration: null,
    answerUnit: null,
  });
  formRef.value?.resetFields();
};

// 对话框关闭
const handleDialogClose = () => {
  resetForm();
};

// 统计分析
const handleViewStatistics = async () => {
  // requestClient 已经自动提取了 data 字段
  const stats = await questionBankApi.getStatistics();
  ElMessageBox.alert(
    `<div>
      <p><strong>总题数：</strong>${stats.totalCount}</p>
      <p><strong>模板题：</strong>${stats.templateCount}</p>
      <p><strong>按学科：</strong>${JSON.stringify(stats.bySubject)}</p>
      <p><strong>按难度：</strong>${JSON.stringify(stats.byDifficulty)}</p>
    </div>`,
    '题库统计',
    {
      dangerouslyUseHTMLString: true,
    },
  );
};

onMounted(() => {
  loadQuestionList();
  loadKnowledgePoints();
});
</script>

<template>
  <div class="question-bank-page">
    <!-- 搜索栏 -->
    <el-card class="search-card" shadow="never">
      <el-form :model="searchForm" inline>
        <el-form-item label="年级">
          <el-select
            v-model="searchForm.grade"
            placeholder="请选择"
            clearable
            style="width: 150px"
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

        <el-form-item label="学科">
          <el-select
            v-model="searchForm.subjectType"
            placeholder="请选择"
            clearable
            style="width: 150px"
          >
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
            <el-option label="物理" value="物理" />
            <el-option label="化学" value="化学" />
          </el-select>
        </el-form-item>

        <el-form-item label="知识点">
          <el-select
            v-model="searchForm.knowledgePoint"
            placeholder="请选择"
            clearable
            filterable
            style="width: 200px"
          >
            <el-option
              v-for="item in knowledgePoints"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="难度">
          <el-select
            v-model="searchForm.difficultyLevel"
            placeholder="请选择"
            clearable
            style="width: 120px"
          >
            <el-option label="1级（简单）" :value="1" />
            <el-option label="2级（较易）" :value="2" />
            <el-option label="3级（中等）" :value="3" />
            <el-option label="4级（较难）" :value="4" />
            <el-option label="5级（困难）" :value="5" />
          </el-select>
        </el-form-item>

        <el-form-item label="题型">
          <el-select
            v-model="searchForm.questionType"
            placeholder="请选择"
            clearable
            style="width: 120px"
          >
            <el-option label="选择题" value="选择题" />
            <el-option label="填空题" value="填空题" />
            <el-option label="判断题" value="判断题" />
            <el-option label="解答题" value="解答题" />
            <el-option label="简答题" value="简答题" />
            <el-option label="计算题" value="计算题" />
            <el-option label="应用题" value="应用题" />
          </el-select>
        </el-form-item>

        <el-form-item label="来源">
          <el-select
            v-model="searchForm.source"
            placeholder="请选择"
            clearable
            style="width: 140px"
          >
            <el-option label="AI 生成" value="AI生成" />
            <el-option label="人工录入" value="人工录入" />
            <el-option label="试卷导入" value="试卷导入" />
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

        <el-form-item label="录入时间">
          <el-date-picker
            v-model="searchForm.createdTimeRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            clearable
            style="width: 240px"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="handleReset">重置</el-button>
          <el-button type="success" @click="handleSearchToday">
            <el-icon><Calendar /></el-icon>
            查看今日录入
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 操作栏 -->
    <el-card class="toolbar-card" shadow="never">
      <el-button type="primary" @click="handleAdd">
        <el-icon><Plus /></el-icon>
        新增题目
      </el-button>
      <el-button
        type="danger"
        :disabled="selectedQuestions.length === 0"
        @click="handleBatchDelete"
      >
        <el-icon><Delete /></el-icon>
        批量删除 ({{ selectedQuestions.length }})
      </el-button>
      <el-button type="warning" @click="handleDeduplicate">
        <el-icon><Remove /></el-icon>
        题目去重
      </el-button>
      <el-button @click="handleViewStatistics">
        <el-icon><DataAnalysis /></el-icon>
        统计分析
      </el-button>
    </el-card>

    <!-- 题目列表 -->
    <el-card class="table-card" shadow="never">
      <el-table
        v-loading="loading"
        :data="questionList"
        border
        stripe
        style="width: 100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" />

        <el-table-column prop="grade" label="年级" width="100" />

        <el-table-column prop="subjectType" label="学科" width="80" />

        <el-table-column prop="knowledgePoint" label="知识点" width="150" />

        <el-table-column
          prop="difficultyLevel"
          label="难度"
          width="100"
          align="center"
        >
          <template #default="{ row }">
            <el-rate
              v-model="row.difficultyLevel"
              disabled
              show-score
              text-color="#ff9900"
            />
          </template>
        </el-table-column>

        <el-table-column prop="questionType" label="题型" width="100">
          <template #default="{ row }">
            {{ formatQuestionType(row.questionType) }}
          </template>
        </el-table-column>

        <el-table-column
          prop="questionContent"
          label="题目内容"
          min-width="350"
        >
          <template #default="{ row }">
            <div class="question-content-cell">
              <!-- 题目文字 -->
              <div class="question-text" :title="row.questionContent">
                {{ row.questionContent }}
              </div>
              <!-- 题目图片（如果有）- 只显示第1张作为代表 -->
              <div v-if="hasQuestionImages(row)" class="question-images">
                <el-image
                  :src="getImageUrl(getQuestionImages(row)[0].path)"
                  :preview-src-list="
                    getQuestionImages(row).map((i) => getImageUrl(i.path))
                  "
                  :initial-index="0"
                  fit="cover"
                  class="question-image-thumb"
                  :title="`点击查看 ${getQuestionImages(row).length} 张图片`"
                >
                  <template #error>
                    <div class="image-error">
                      <el-icon><Picture /></el-icon>
                    </div>
                  </template>
                </el-image>
                <el-tag size="small" type="success" class="image-count-tag">
                  <el-icon style="margin-right: 2px"><Picture /></el-icon>
                  {{ getQuestionImages(row).length }} 张
                </el-tag>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="source" label="来源" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.isAiGenerated" type="success">AI生成</el-tag>
            <el-tag v-else type="info">{{ row.source || '人工录入' }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column
          prop="isTemplate"
          label="模板题"
          width="80"
          align="center"
        >
          <template #default="{ row }">
            <el-icon v-if="row.isTemplate" color="#67C23A" size="20">
              <CircleCheck />
            </el-icon>
          </template>
        </el-table-column>

        <el-table-column
          prop="useCount"
          label="使用次数"
          width="100"
          align="center"
        />

        <el-table-column
          prop="correctRate"
          label="正确率"
          width="100"
          align="center"
        >
          <template #default="{ row }">
            <span v-if="row.correctRate != null"
              >{{ row.correctRate.toFixed(1) }}%</span
            >
            <span v-else>-</span>
          </template>
        </el-table-column>

        <el-table-column
          prop="estimatedDuration"
          label="预估用时"
          width="100"
          align="center"
        >
          <template #default="{ row }">
            <span v-if="row.estimatedDuration != null">{{
              formatDuration(row.estimatedDuration)
            }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>

        <!-- ⭐ 新增：答案单位列 -->
        <el-table-column
          prop="answerUnit"
          label="答案单位"
          width="80"
          align="center"
        >
          <template #default="{ row }">
            <el-tag v-if="row.answerUnit" type="info">
              {{ row.answerUnit }}
            </el-tag>
            <span v-else style="color: #909399">-</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              size="small"
              @click="handleView(row)"
            >
              查看
            </el-button>
            <el-button
              link
              type="primary"
              size="small"
              @click="handleEdit(row)"
            >
              编辑
            </el-button>
            <el-button
              link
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
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :total="pagination.total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSearch"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="800px"
      @close="handleDialogClose"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="年级" prop="grade">
          <el-select
            v-model="form.grade"
            placeholder="请选择"
            style="width: 100%"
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

        <el-form-item label="学科" prop="subjectType">
          <el-select
            v-model="form.subjectType"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option label="数学" value="数学" />
            <el-option label="语文" value="语文" />
            <el-option label="英语" value="英语" />
            <el-option label="物理" value="物理" />
            <el-option label="化学" value="化学" />
          </el-select>
        </el-form-item>

        <el-form-item label="知识点" prop="knowledgePoint">
          <el-input
            v-model="form.knowledgePoint"
            placeholder="如：一元二次方程"
          />
        </el-form-item>

        <el-form-item label="难度等级" prop="difficultyLevel">
          <el-rate
            v-model="form.difficultyLevel"
            show-text
            :texts="['极简', '简单', '中等', '较难', '困难']"
          />
        </el-form-item>

        <el-form-item label="题型" prop="questionType">
          <el-radio-group v-model="form.questionType">
            <el-radio label="选择题" />
            <el-radio label="填空题" />
            <el-radio label="判断题" />
            <el-radio label="解答题" />
            <el-radio label="简答题" />
            <el-radio label="计算题" />
            <el-radio label="应用题" />
          </el-radio-group>
        </el-form-item>

        <el-form-item label="题目内容" prop="questionContent">
          <!-- Vditor Markdown 编辑器 -->
          <VditorEditor
            v-model="form.questionContent"
            placeholder="请输入题目内容，支持 Markdown 语法和数学公式..."
            height="300px"
            :upload-image="handleUploadQuestionImage"
          />
          <div
            class="form-tip"
            style="margin-top: 8px; font-size: 12px; color: #909399"
          >
            💡 提示：支持 Markdown 语法、数学公式（如
            $x^2$）、图片上传（点击工具栏或粘贴）
          </div>
        </el-form-item>

        <!-- 选择题选项 -->
        <template v-if="form.questionType === '选择题'">
          <el-form-item
            v-for="(_option, index) in form.options"
            :key="index"
            :label="`选项 ${String.fromCharCode(65 + index)}`"
            :prop="`options.${index}`"
          >
            <el-input
              v-model="form.options[index]"
              placeholder="请输入选项内容（支持插入图片、支持 Ctrl+V 粘贴图片）"
              @paste="(e: any) => handlePaste(e, index)"
            />
            <!-- 每个选项独立的图片管理 -->
            <ImageManager
              v-model="form.options[index]"
              v-if="form.options[index] !== undefined"
            />
          </el-form-item>
        </template>

        <el-form-item label="正确答案" prop="correctAnswer">
          <el-input v-model="form.correctAnswer" placeholder="如：C 或 x=2" />
        </el-form-item>

        <el-form-item label="答案解析" prop="answerAnalysis">
          <!-- Vditor Markdown 编辑器 -->
          <VditorEditor
            v-model="form.answerAnalysis"
            placeholder="请输入详细解析，包括解题思路、知识点、易错点等..."
            height="400px"
            :upload-image="handleUploadQuestionImage"
          />
          <div
            class="form-tip"
            style="margin-top: 8px; font-size: 12px; color: #909399"
          >
            💡 提示：支持 Markdown 语法、数学公式、步骤分解等
          </div>
        </el-form-item>

        <el-form-item label="标记为模板题">
          <el-switch v-model="form.isTemplate" />
          <span class="form-tip">（供 AI 学习参考的示例题）</span>
        </el-form-item>

        <el-form-item label="来源">
          <el-input
            v-model="form.source"
            placeholder="如：中考真题、教材例题"
          />
        </el-form-item>

        <el-form-item label="预估用时（秒）">
          <el-input-number
            v-model="form.estimatedDuration"
            :min="10"
            :max="3600"
            :step="10"
            placeholder="预估答题时间"
          />
          <span class="form-tip">（AI 会自动预估，也可手动修改）</span>
        </el-form-item>

        <!-- ⭐ 新增：答案单位字段 -->
        <el-form-item label="答案单位">
          <el-select
            v-model="form.answerUnit"
            placeholder="请选择或输入答案单位"
            clearable
            filterable
            allow-create
            style="width: 200px"
          >
            <!-- 常见数学单位 -->
            <el-option-group label="长度单位">
              <el-option label="米" value="米" />
              <el-option label="分米" value="分米" />
              <el-option label="厘米" value="厘米" />
              <el-option label="毫米" value="毫米" />
              <el-option label="千米" value="千米" />
            </el-option-group>

            <el-option-group label="质量单位">
              <el-option label="克" value="克" />
              <el-option label="千克" value="千克" />
              <el-option label="吨" value="吨" />
            </el-option-group>

            <el-option-group label="时间单位">
              <el-option label="秒" value="秒" />
              <el-option label="分钟" value="分钟" />
              <el-option label="小时" value="小时" />
              <el-option label="天" value="天" />
            </el-option-group>

            <el-option-group label="货币单位">
              <el-option label="元" value="元" />
              <el-option label="角" value="角" />
              <el-option label="分" value="分" />
            </el-option-group>

            <el-option-group label="其他单位">
              <el-option label="个" value="个" />
              <el-option label="只" value="只" />
              <el-option label="条" value="条" />
              <el-option label="°C" value="°C" />
              <el-option label="°F" value="°F" />
              <el-option label="平方米" value="平方米" />
              <el-option label="立方米" value="立方米" />
            </el-option-group>
          </el-select>
          <span class="form-tip">（学生在答题时，输入框右侧会显示该单位）</span>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">保存</el-button>
        <el-button v-if="!isEdit" type="success" @click="handleSubmit(true)">
          保存并继续添加
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.question-bank-page {
  padding: 20px;

  .search-card,
  .toolbar-card,
  .table-card {
    margin-bottom: 20px;
  }

  .pagination-container {
    margin-top: 20px;
    text-align: right;
  }

  .form-tip {
    margin-left: 10px;
    font-size: 12px;
    color: #999;
  }

  // ⭐ 题目内容单元格样式
  .question-content-cell {
    .question-text {
      display: -webkit-box;
      margin-bottom: 8px;
      overflow: hidden;
      text-overflow: ellipsis;
      -webkit-line-clamp: 2;
      line-height: 1.6;
      -webkit-box-orient: vertical;
    }

    .question-images {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      align-items: center;
      margin-top: 8px;

      .question-image-thumb {
        width: 60px;
        height: 60px;
        cursor: pointer;
        border: 1px solid #e0e0e0;
        border-radius: 4px;
        transition: all 0.3s;

        &:hover {
          border-color: #409eff;
          box-shadow: 0 2px 8px rgb(64 158 255 / 30%);
          transform: scale(1.05);
        }

        :deep(.el-image__inner) {
          border-radius: 4px;
        }

        .image-error {
          display: flex;
          align-items: center;
          justify-content: center;
          width: 100%;
          height: 100%;
          font-size: 24px;
          color: #909399;
          background-color: #f5f7fa;
        }
      }

      .image-count-tag {
        height: 20px;
        font-size: 12px;
        line-height: 20px;
      }
    }
  }
}
</style>
