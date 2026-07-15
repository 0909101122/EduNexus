<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';

import { ElMessage } from 'element-plus';

import { requestClient } from '#/api/request';

import questionEntryApi from '../../api/question-entry';
import VditorEditor from '../../components/VditorEditor.vue';

const formRef = ref();

const form = reactive({
  id: undefined as string | undefined,
  title: '',
  stem: '',
  options: [
    { label: 'A', content: '', image: '' },
    { label: 'B', content: '', image: '' },
  ] as Array<{ content: string; image?: string; label: string }>,
  answer: '',
  difficulty: 3,
  type: 'single',
  chapterId: '',
  knowledgePointIds: [] as string[],
  attachments: [] as string[],
});

const chapters = ref<Array<{ id: string; name: string }>>([]);
const knowledgePoints = ref<Array<{ id: string; name: string }>>([]);

const uploadAction = '/api/file/upload';
const suggestedKnowledgePoints = ref<
  Array<{ id: string; name: string; score?: number }>
>([]);
const selectedSuggestedIds = ref<string[]>([]);

function addOption() {
  const nextLabel = String.fromCharCode(65 + form.options.length);
  form.options.push({ label: nextLabel, content: '' });
}

function removeOption(idx: number) {
  form.options.splice(idx, 1);
}

async function loadChapters() {
  try {
    const res = await requestClient.get('/api/chapter/list');
    chapters.value = res || [];
  } catch {
    // ignore
  }
}

async function loadKnowledgePoints() {
  try {
    const res = await requestClient.get('/api/knowledge-point/list');
    knowledgePoints.value = res || [];
  } catch {
    // ignore
  }
}

function onUploadSuccess(res: any) {
  if (res && res.data) {
    form.attachments.push(res.data.url || res.data);
    ElMessage.success('上传成功');
  } else {
    ElMessage.error('上传失败');
  }
}

function beforeUpload(file: File) {
  const isLt10M = file.size / 1024 / 1024 < 10;
  if (!isLt10M) {
    ElMessage.error('上传文件大小不能超过 10MB');
  }
  return isLt10M;
}

async function uploadImageHandler(file: File) {
  const fd = new FormData();
  fd.append('file', file);
  try {
    const res = await questionEntryApi.uploadImage(fd);
    // 返回图片 URL（Vditor 期望）
    const url = res?.data?.url || res?.data || (res && res.url);
    return url;
  } catch {
    ElMessage.error('图片上传失败');
    return null;
  }
}

function onOptionUploadSuccess(res: any, idx: number) {
  const url = res?.data?.url || res?.data || (res && res.url);
  if (url) {
    if (form.options[idx]) {
      form.options[idx].image = url;
    } else {
      // 保底：若索引不存在则加入新选项
      form.options.push({
        label: String.fromCharCode(65 + form.options.length),
        content: '',
        image: url,
      });
    }
    ElMessage.success('选项图片上传成功');
  } else {
    ElMessage.error('选项图片上传失败');
  }
}

function makeOptionUploadHandler(idx: number) {
  return (res: any) => onOptionUploadSuccess(res, idx);
}

async function onSave() {
  try {
    if (formRef.value) {
      await formRef.value.validate();
    } else {
      throw new Error('表单引用未就绪');
    }
  } catch {
    ElMessage.error('请先修正表单错误');
    return;
  }
  const payload = {
    ...form,
    options: form.options,
  };
  try {
    await questionEntryApi.save(payload);
    ElMessage.success('保存成功');
  } catch {
    ElMessage.error('保存失败');
  }
}

async function onSaveDraft() {
  const payload = { ...form, draft: true };
  try {
    await questionEntryApi.saveDraft(payload);
    ElMessage.success('草稿保存成功');
  } catch {
    ElMessage.error('草稿保存失败');
  }
}

async function suggestKnowledgePoints() {
  try {
    const resp = await questionEntryApi.suggestKnowledgePoints(form.stem);
    const data = resp?.data || resp;
    if (Array.isArray(data) && data.length > 0) {
      suggestedKnowledgePoints.value = data;
      selectedSuggestedIds.value = data.slice(0, 3).map((d: any) => d.id);
      ElMessage.success('已获取 AI 建议，请在下方选择后应用');
    } else {
      suggestedKnowledgePoints.value = [];
      selectedSuggestedIds.value = [];
      ElMessage.info('未返回建议');
    }
  } catch {
    ElMessage.error('知识点建议请求失败');
  }
}

function applySelectedSuggestions() {
  if (selectedSuggestedIds.value.length === 0) {
    ElMessage.info('请先选择建议的知识点');
    return;
  }
  form.knowledgePointIds = [
    ...new Set([...form.knowledgePointIds, ...selectedSuggestedIds.value]),
  ];
  ElMessage.success('已应用所选建议的知识点');
  suggestedKnowledgePoints.value = [];
  selectedSuggestedIds.value = [];
}

onMounted(() => {
  loadChapters();
  loadKnowledgePoints();
});
</script>

<template>
  <div class="question-entry-page">
    <el-card>
      <div class="header">
        <h2>题库录入</h2>
      </div>

      <el-form :model="form" ref="formRef" label-width="120px">
        <el-form-item
          label="题目标题"
          prop="title"
          :rules="[
            { required: true, message: '请输入题目标题', trigger: 'blur' },
          ]"
        >
          <el-input v-model="form.title" placeholder="请输入题目标题" />
        </el-form-item>

        <el-form-item
          label="题干"
          prop="stem"
          :rules="[{ required: true, message: '请输入题干', trigger: 'blur' }]"
        >
          <!-- 富文本编辑器：使用 VditorEditor 组件 -->
          <VditorEditor
            v-model="form.stem"
            :upload-image="uploadImageHandler"
          />
        </el-form-item>

        <el-form-item label="选项">
          <div
            v-for="(opt, idx) in form.options"
            :key="idx"
            style="
              display: flex;
              gap: 8px;
              align-items: flex-start;
              margin-bottom: 8px;
            "
          >
            <el-input v-model="opt.content" placeholder="选项内容" />
            <el-upload
              :action="uploadAction"
              :on-success="makeOptionUploadHandler(idx)"
              :show-file-list="false"
              :before-upload="beforeUpload"
            >
              <el-button size="mini">上传图片</el-button>
            </el-upload>
            <img
              v-if="opt.image"
              :src="opt.image"
              style="
                max-width: 80px;
                max-height: 60px;
                padding: 4px;
                border: 1px solid #eee;
              "
            />
            <el-button type="danger" @click="removeOption(idx)" size="small">
              删除
            </el-button>
          </div>
          <el-button type="primary" plain @click="addOption">
            添加选项
          </el-button>
        </el-form-item>

        <el-form-item label="正确答案">
          <el-input
            v-model="form.answer"
            placeholder="填写答案（单选填 A/B/C，多选可用逗号分隔）"
          />
        </el-form-item>

        <el-form-item label="题型">
          <el-select v-model="form.type" placeholder="选择题型">
            <el-option label="单选" value="single" />
            <el-option label="多选" value="multiple" />
            <el-option label="判断" value="judge" />
            <el-option label="填空/主观" value="subjective" />
          </el-select>
        </el-form-item>

        <el-form-item label="难度">
          <el-select v-model="form.difficulty" placeholder="选择难度">
            <el-option label="1" :value="1" />
            <el-option label="2" :value="2" />
            <el-option label="3" :value="3" />
            <el-option label="4" :value="4" />
            <el-option label="5" :value="5" />
          </el-select>
        </el-form-item>

        <el-form-item label="章节">
          <el-select
            v-model="form.chapterId"
            placeholder="请选择章节"
            filterable
          >
            <el-option
              v-for="c in chapters"
              :key="c.id"
              :label="c.name"
              :value="c.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="知识点">
          <el-select
            v-model="form.knowledgePointIds"
            multiple
            filterable
            placeholder="请选择知识点"
          >
            <el-option
              v-for="k in knowledgePoints"
              :key="k.id"
              :label="k.name"
              :value="k.id"
            />
          </el-select>
          <div style="margin-top: 8px">
            <el-button size="small" @click="suggestKnowledgePoints">
              AI 自动链接知识点
            </el-button>
          </div>
        </el-form-item>

        <el-form-item
          label="AI 建议"
          v-if="suggestedKnowledgePoints.length > 0"
        >
          <el-checkbox-group v-model="selectedSuggestedIds">
            <el-tag
              v-for="s in suggestedKnowledgePoints"
              :key="s.id"
              style="margin: 4px"
            >
              <el-checkbox :label="s.id">
                {{ s.name }}
                <small v-if="s.score">({{ s.score }})</small>
              </el-checkbox>
            </el-tag>
          </el-checkbox-group>
          <div style="margin-top: 8px">
            <el-button
              size="small"
              type="primary"
              @click="applySelectedSuggestions"
            >
              应用所选建议
            </el-button>
            <el-button
              size="small"
              plain
              @click="() => (suggestedKnowledgePoints = [])"
            >
              忽略建议
            </el-button>
          </div>
        </el-form-item>

        <el-form-item label="题目附件">
          <el-upload
            :action="uploadAction"
            :on-success="onUploadSuccess"
            :show-file-list="false"
            :before-upload="beforeUpload"
          >
            <el-button size="small" type="primary">上传图片/附件</el-button>
          </el-upload>
          <div v-if="form.attachments.length > 0" style="margin-top: 8px">
            <div v-for="(att, i) in form.attachments" :key="i">{{ att }}</div>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="onSave">保存</el-button>
          <el-button @click="onSaveDraft">保存为草稿</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.question-entry-page {
  padding: 16px;
}

.header {
  margin-bottom: 12px;
}
</style>
