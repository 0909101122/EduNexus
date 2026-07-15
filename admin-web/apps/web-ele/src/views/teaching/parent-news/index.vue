<template>
  <Page title="家长端资讯管理" description="管理家长端首页展示的教育资讯（置顶轮播 + 列表）">
    <div class="parent-news-page">
      <el-card>
        <template #header>
          <div class="card-header">
            <span>资讯列表</span>
            <div class="card-header__actions">
              <el-button type="primary" @click="handleCreate">
                <el-icon><Plus /></el-icon>
                新建资讯
              </el-button>
            </div>
          </div>
        </template>

        <!-- 搜索表单 -->
        <el-form :inline="true" :model="searchForm" class="search-form">
          <el-form-item label="标题">
            <el-input
              v-model="searchForm.title"
              placeholder="请输入标题关键字"
              clearable
              style="width: 220px"
              @keyup.enter="loadData"
            />
          </el-form-item>
          <el-form-item label="类型">
            <el-select
              v-model="searchForm.category"
              placeholder="全部类型"
              clearable
              style="width: 160px"
            >
              <el-option label="教育政策" value="EDUCATION_POLICY" />
              <el-option label="身心成长" value="GROWTH_MENTAL" />
              <el-option label="学习方法" value="LEARNING_METHOD" />
            </el-select>
          </el-form-item>
          <el-form-item label="发布状态">
            <el-select
              v-model="searchForm.publishStatus"
              placeholder="全部状态"
              clearable
              style="width: 160px"
            >
              <el-option label="草稿" value="DRAFT" />
              <el-option label="已发布" value="PUBLISHED" />
              <el-option label="已下架" value="OFFLINE" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="resetSearch">重置</el-button>
          </el-form-item>
        </el-form>

        <!-- 列表 -->
        <el-table
          :data="tableData"
          v-loading="loading"
          border
          style="width: 100%"
        >
          <el-table-column prop="title" label="标题" min-width="220" />
          <el-table-column prop="category" label="类型" width="120">
            <template #default="{ row }">
              <el-tag size="small" type="info">
                {{ categoryLabel(row.category) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="author" label="作者" width="120" />
          <el-table-column prop="isTop" label="置顶" width="80">
            <template #default="{ row }">
              <el-tag v-if="row.isTop" size="small" type="warning">是</el-tag>
              <span v-else>否</span>
            </template>
          </el-table-column>
          <el-table-column prop="publishStatus" label="发布状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.publishStatus)" size="small">
                {{ statusLabel(row.publishStatus) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="publishTime" label="发布时间" width="180" />
          <el-table-column prop="viewCount" label="浏览量" width="90" />
          <el-table-column label="操作" width="260" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="primary" link @click="handleEdit(row)">
                编辑
              </el-button>
              <el-button
                size="small"
                type="warning"
                link
                @click="toggleTop(row)"
              >
                {{ row.isTop ? '取消置顶' : '设为置顶' }}
              </el-button>
              <el-button
                v-if="row.publishStatus !== 'PUBLISHED'"
                size="small"
                type="success"
                link
                @click="publish(row)"
              >
                发布
              </el-button>
              <el-button
                v-else
                size="small"
                type="info"
                link
                @click="offline(row)"
              >
                下架
              </el-button>
              <el-popconfirm
                title="确定要删除该资讯吗？"
                @confirm="handleDelete(row.id)"
              >
                <template #reference>
                  <el-button size="small" type="danger" link>删除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>

        <!-- 分页 -->
        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="loadData"
          @size-change="loadData"
          style="margin-top: 16px; justify-content: flex-end"
        />
      </el-card>

      <!-- 新建/编辑对话框：左侧编辑，右侧手机预览 -->
      <el-dialog
        v-model="dialogVisible"
        :title="dialogTitle"
        width="960px"
        top="5vh"
        destroy-on-close
      >
        <el-form
          ref="formRef"
          :model="formModel"
          :rules="formRules"
          label-width="90px"
          class="news-form"
        >
          <el-row :gutter="16">
            <el-col :span="12">
              <!-- 左侧：基础信息 + 正文编辑 -->
              <div class="news-form__left">
                <el-form-item label="大标题" prop="title">
                  <el-input
                    v-model="formModel.title"
                    placeholder="请输入大标题"
                    maxlength="200"
                    show-word-limit
                  />
                </el-form-item>
                <el-form-item label="小标题" prop="subTitle">
                  <el-input
                    v-model="formModel.subTitle"
                    placeholder="可选，用于补充说明"
                    maxlength="255"
                    show-word-limit
                  />
                </el-form-item>
                <el-form-item label="关键词" prop="keywords">
                  <el-input
                    v-model="formModel.keywords"
                    placeholder="多个关键词用逗号分隔"
                    maxlength="255"
                    show-word-limit
                  />
                </el-form-item>
                <el-form-item label="作者" prop="author">
                  <el-input
                    v-model="formModel.author"
                    placeholder="请输入作者"
                    maxlength="100"
                  />
                </el-form-item>
                <el-form-item label="类型" prop="category">
                  <el-select
                    v-model="formModel.category"
                    placeholder="请选择资讯类型"
                    style="width: 100%"
                  >
                    <el-option label="教育政策" value="EDUCATION_POLICY" />
                    <el-option label="身心成长" value="GROWTH_MENTAL" />
                    <el-option label="学习方法" value="LEARNING_METHOD" />
                  </el-select>
                </el-form-item>
                <el-form-item label="封面图" prop="coverImage">
                  <el-input
                    v-model="formModel.coverImage"
                    placeholder="可填图片 URL，或直接粘贴图片自动上传"
                    @paste="handleCoverPaste"
                  />
                </el-form-item>
                <el-form-item label="是否置顶" prop="isTop">
                  <el-switch v-model="formModel.isTop" />
                </el-form-item>
                <el-form-item label="正文" prop="content">
                  <el-input
                    v-model="formModel.content"
                    type="textarea"
                    :rows="12"
                    placeholder="请输入资讯正文内容，支持直接粘贴图片自动上传并插入"
                    @paste="handleContentPaste"
                  />
                </el-form-item>
              </div>
            </el-col>
            <el-col :span="12">
              <!-- 右侧：封面预览 + 手机详情预览 -->
              <div class="news-form__preview">
                <!-- 封面预览：根据是否置顶切换样式 -->
                <div class="preview-header">
                  封面预览（{{ formModel.isTop ? '置顶轮播样式' : '普通资讯样式' }}）
                </div>
                <div v-if="formModel.isTop" class="cover-preview cover-preview--top">
                  <div v-if="formModel.coverImage" class="cover-top-image">
                    <img :src="formModel.coverImage" alt="封面图" />
                  </div>
                  <div v-else class="cover-top-placeholder">
                    置顶封面图预览（粘贴图片或填写封面 URL 后可预览）
                  </div>
                  <div class="cover-top-title">
                    {{ formModel.title || '大标题预览' }}
                  </div>
                  <div v-if="formModel.subTitle" class="cover-top-subtitle">
                    {{ formModel.subTitle }}
                  </div>
                </div>
                <div v-else class="cover-preview cover-preview--normal">
                  <div class="cover-normal-main">
                    <div class="cover-normal-image-wrapper">
                      <template v-if="formModel.coverImage">
                        <img :src="formModel.coverImage" alt="封面图" />
                      </template>
                      <div v-else class="cover-normal-placeholder">
                        普通资讯封面预览
                      </div>
                    </div>
                    <div class="cover-normal-body">
                      <div class="cover-normal-title">
                        {{ formModel.title || '大标题预览' }}
                      </div>
                      <div v-if="formModel.subTitle" class="cover-normal-subtitle">
                        {{ formModel.subTitle }}
                      </div>
                      <div class="cover-normal-meta">
                        {{ formModel.author || '作者' }} ·
                        {{ categoryLabel(formModel.category) }}
                      </div>
                    </div>
                  </div>
                </div>

                <div class="preview-header" style="margin-top: 16px;">手机详情预览</div>
                <div class="preview-phone">
                  <div class="preview-phone__status-bar">家长端 · 资讯详情</div>
                  <div class="preview-phone__content">
                    <h3 class="preview-title">
                      {{ formModel.title || '大标题预览' }}
                    </h3>
                    <p class="preview-subtitle" v-if="formModel.subTitle">
                      {{ formModel.subTitle }}
                    </p>
                    <p class="preview-meta">
                      <span>{{ formModel.author || '作者' }}</span>
                      <span> · </span>
                      <span>{{ categoryLabel(formModel.category) }}</span>
                    </p>
                    <div
                      v-if="formModel.coverImage"
                      class="preview-phone-cover"
                    >
                      <img :src="formModel.coverImage" alt="封面图" />
                    </div>
                    <div class="preview-content" v-html="renderPreviewContent" />
                  </div>
                </div>
              </div>
            </el-col>
          </el-row>
        </el-form>

        <template #footer>
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
            保存草稿
          </el-button>
        </template>
      </el-dialog>
    </div>
  </Page>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { Plus } from '@element-plus/icons-vue';
import {
  parentNewsApi,
  type ParentNewsItem,
  type ParentNewsForm,
  type ParentNewsStatus,
} from '#/api/parent-news';

const loading = ref(false);
const tableData = ref<ParentNewsItem[]>([]);
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0,
});

const searchForm = reactive({
  title: '',
  category: '',
  publishStatus: '',
});

const dialogVisible = ref(false);
const dialogTitle = ref('新建资讯');
const submitLoading = ref(false);
const formRef = ref();

const formModel = reactive<ParentNewsForm>({
  title: '',
  subTitle: '',
  keywords: '',
  author: '',
  coverImage: '',
  category: 'EDUCATION_POLICY',
  content: '',
  isTop: false,
});

const formRules = {
  title: [{ required: true, message: '请输入大标题', trigger: 'blur' }],
  author: [{ required: true, message: '请输入作者', trigger: 'blur' }],
  category: [{ required: true, message: '请选择资讯类型', trigger: 'change' }],
  content: [{ required: true, message: '请输入正文内容', trigger: 'blur' }],
};

const renderPreviewContent = computed(() => {
  if (!formModel.content) {
    return '<p style="color:#999;">这里显示正文预览内容...</p>';
  }
  // 简单处理换行 -> <br>，后续可替换为 Markdown 渲染
  return formModel.content.replace(/\n/g, '<br />');
});

function statusLabel(status?: string) {
  if (status === 'PUBLISHED') return '已发布';
  if (status === 'OFFLINE') return '已下架';
  return '草稿';
}

function statusTagType(status?: string) {
  if (status === 'PUBLISHED') return 'success';
  if (status === 'OFFLINE') return 'info';
  return 'warning';
}

function categoryLabel(category?: string) {
  switch (category) {
    case 'EDUCATION_POLICY':
      return '教育政策';
    case 'GROWTH_MENTAL':
      return '身心成长';
    case 'LEARNING_METHOD':
      return '学习方法';
    default:
      return category || '-';
  }
}

async function loadData() {
  loading.value = true;
  try {
    const res = await parentNewsApi.page({
      current: pagination.current,
      size: pagination.size,
      title: searchForm.title || undefined,
      category: searchForm.category || undefined,
      publishStatus: searchForm.publishStatus || undefined,
    });
    tableData.value = res.records || [];
    pagination.total = res.total || 0;
  } catch (error: any) {
    console.error('加载资讯列表失败', error);
    ElMessage.error(error?.message || '加载资讯列表失败');
  } finally {
    loading.value = false;
  }
}

function resetSearch() {
  searchForm.title = '';
  searchForm.category = '';
  searchForm.publishStatus = '';
  pagination.current = 1;
  loadData();
}

function resetForm() {
  formModel.title = '';
  formModel.subTitle = '';
  formModel.keywords = '';
  formModel.author = '';
  formModel.coverImage = '';
  formModel.category = 'EDUCATION_POLICY';
  formModel.content = '';
  formModel.isTop = false;
}

function handleCreate() {
  dialogTitle.value = '新建资讯';
  (formModel as any).id = undefined;
  resetForm();
  dialogVisible.value = true;
}

function handleEdit(row: ParentNewsItem) {
  dialogTitle.value = '编辑资讯';
  (formModel as any).id = row.id;
  formModel.title = row.title;
  formModel.subTitle = row.subTitle || '';
  formModel.keywords = row.keywords || '';
  formModel.author = row.author;
  formModel.coverImage = row.coverImage || '';
  formModel.category = row.category;
  formModel.content = row.content;
  formModel.isTop = row.isTop;
  dialogVisible.value = true;
}

async function handleSubmit() {
  if (!formRef.value) return;
  await formRef.value.validate();
  submitLoading.value = true;
  try {
    const hasId = (formModel as any).id;
    const payload = {
      title: formModel.title,
      subTitle: formModel.subTitle,
      keywords: formModel.keywords,
      author: formModel.author,
      coverImage: formModel.coverImage,
      category: formModel.category,
      content: formModel.content,
      isTop: formModel.isTop,
    };
    if (hasId) {
      await parentNewsApi.update((formModel as any).id, payload);
      ElMessage.success('更新成功');
    } else {
      await parentNewsApi.create(payload);
      ElMessage.success('创建成功');
    }
    dialogVisible.value = false;
    loadData();
  } catch (error: any) {
    console.error('保存资讯失败', error);
    ElMessage.error(error?.message || '保存资讯失败');
  } finally {
    submitLoading.value = false;
  }
}

function extractImageFromClipboard(event: ClipboardEvent): File | null {
  const data = event.clipboardData;
  if (!data) return null;
  const { items } = data;
  if (!items || items.length === 0) return null;
  for (let i = 0; i < items.length; i += 1) {
    const item = items[i];
    if (item && item.type && item.type.startsWith('image/')) {
      const file = item.getAsFile();
      if (file) return file;
    }
  }
  return null;
}

async function uploadPastedImage(file: File): Promise<string | null> {
  try {
    const formData = new FormData();
    formData.append('file', file);
    const res = await parentNewsApi.uploadImage(formData);
    // 后端返回 { url, filename }
    return res.url;
  } catch (error: any) {
    console.error('上传图片失败', error);
    ElMessage.error(error?.message || '上传图片失败，请稍后重试');
    return null;
  }
}

async function handleCoverPaste(event: ClipboardEvent) {
  const file = extractImageFromClipboard(event);
  if (!file) {
    return;
  }
  event.preventDefault();
  const url = await uploadPastedImage(file);
  if (url) {
    formModel.coverImage = url;
    ElMessage.success('封面图已上传并填入地址');
  }
}

async function handleContentPaste(event: ClipboardEvent) {
  const file = extractImageFromClipboard(event);
  if (!file) {
    return;
  }
  event.preventDefault();
  const url = await uploadPastedImage(file);
  if (url) {
    const imgTag = `<img src="${url}" alt="图片" />`;
    formModel.content = formModel.content
      ? `${formModel.content}\n${imgTag}\n`
      : `${imgTag}\n`;
    ElMessage.success('图片已上传并插入正文');
  }
}

async function handleDelete(id: string) {
  try {
    await parentNewsApi.remove(id);
    ElMessage.success('删除成功');
    loadData();
  } catch (error: any) {
    console.error('删除资讯失败', error);
    ElMessage.error(error?.message || '删除资讯失败');
  }
}

async function toggleTop(row: ParentNewsItem) {
  try {
    await parentNewsApi.updateTop(row.id, !row.isTop);
    ElMessage.success(!row.isTop ? '已设为置顶' : '已取消置顶');
    loadData();
  } catch (error: any) {
    console.error('更新置顶状态失败', error);
    ElMessage.error(error?.message || '更新置顶状态失败');
  }
}

async function publish(row: ParentNewsItem) {
  await updateStatus(row.id, 'PUBLISHED');
}

async function offline(row: ParentNewsItem) {
  await updateStatus(row.id, 'OFFLINE');
}

async function updateStatus(id: string, status: ParentNewsStatus) {
  try {
    await parentNewsApi.updateStatus(id, status);
    ElMessage.success(status === 'PUBLISHED' ? '发布成功' : '已下架');
    loadData();
  } catch (error: any) {
    console.error('更新发布状态失败', error);
    ElMessage.error(error?.message || '更新发布状态失败');
  }
}

onMounted(() => {
  loadData();
});
</script>

<style scoped>
.parent-news-page {
  padding-bottom: 12px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.search-form {
  margin-bottom: 12px;
}

.news-form {
  margin-top: 8px;
}

.news-form__left {
  padding-right: 8px;
  border-right: 1px solid var(--el-border-color-lighter);
}

.news-form__preview {
  padding-left: 16px;
}

.preview-header {
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 8px;
}

.cover-preview {
  width: 320px;
  margin: 0 auto 12px;
}

.cover-preview--top {
  border-radius: 16px;
  overflow: hidden;
  background: #111827;
  color: #f9fafb;
}

.cover-top-image img {
  width: 100%;
  height: 140px;
  object-fit: cover;
  display: block;
}

.cover-top-placeholder {
  height: 140px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #1f2937;
  color: #9ca3af;
  font-size: 12px;
}

.cover-top-title {
  padding: 8px 10px 4px;
  font-size: 15px;
  font-weight: 600;
}

.cover-top-subtitle {
  padding: 0 10px 10px;
  font-size: 13px;
  color: #d1d5db;
}

.cover-preview--normal {
  border-radius: 12px;
  border: 1px solid var(--el-border-color);
  background: #ffffff;
  padding: 8px;
}

.cover-normal-main {
  display: flex;
  gap: 8px;
}

.cover-normal-image-wrapper {
  width: 96px;
  height: 72px;
  border-radius: 8px;
  overflow: hidden;
  background: #f3f4f6;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #9ca3af;
}

.cover-normal-image-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-normal-body {
  flex: 1;
  min-width: 0;
}

.cover-normal-title {
  font-size: 14px;
  font-weight: 600;
  color: #111827;
  margin-bottom: 2px;
}

.cover-normal-subtitle {
  font-size: 12px;
  color: #4b5563;
  margin-bottom: 4px;
}

.cover-normal-meta {
  font-size: 12px;
  color: #6b7280;
}

.preview-phone {
  width: 320px;
  margin: 0 auto;
  border-radius: 24px;
  border: 1px solid var(--el-border-color);
  background: #000;
  padding: 8px;
}

.preview-phone__status-bar {
  height: 26px;
  border-radius: 16px 16px 0 0;
  background: #111827;
  color: #e5e7eb;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.preview-phone__content {
  border-radius: 0 0 16px 16px;
  background: #f9fafb;
  padding: 12px 12px 16px;
  max-height: 420px;
  overflow-y: auto;
}

.preview-phone-cover {
  border-radius: 10px;
  overflow: hidden;
  background: #e5e7eb;
  margin-bottom: 10px;
}

.preview-phone-cover img {
  width: 100%;
  height: 140px;
  object-fit: cover;
  display: block;
}

.preview-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 6px;
  color: #111827;
}

.preview-subtitle {
  font-size: 13px;
  margin: 0 0 6px;
  color: #4b5563;
}

.preview-meta {
  font-size: 12px;
  color: #6b7280;
  margin-bottom: 8px;
}

.preview-content {
  font-size: 13px;
  color: #111827;
  line-height: 1.55;
}
</style>


