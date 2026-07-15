<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus';

import type { ClassVO } from '#/api/core/class';

import { computed, ref, watch } from 'vue';

import { ElMessage } from 'element-plus';

import { createClassApi, updateClassApi } from '#/api/core/class';

interface Props {
  visible: boolean;
  isEdit: boolean;
  formData: Partial<ClassVO>;
}

interface Emits {
  (e: 'update:visible', value: boolean): void;
  (e: 'success'): void;
}

const props = defineProps<Props>();
const emit = defineEmits<Emits>();

const formRef = ref<FormInstance>();
const submitting = ref(false);

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val),
});

// 年级选项
const gradeOptions = [
  { label: '一年级', value: '一年级' },
  { label: '二年级', value: '二年级' },
  { label: '三年级', value: '三年级' },
  { label: '四年级', value: '四年级' },
  { label: '五年级', value: '五年级' },
  { label: '六年级', value: '六年级' },
  { label: '七年级', value: '七年级' },
  { label: '八年级', value: '八年级' },
  { label: '九年级', value: '九年级' },
];

// 学年选项(动态生成最近5年)
const schoolYearOptions = computed(() => {
  const currentYear = new Date().getFullYear();
  const options = [];
  for (let i = -1; i <= 3; i++) {
    const startYear = currentYear + i;
    const endYear = startYear + 1;
    options.push({
      label: `${startYear}-${endYear}学年`,
      value: `${startYear}-${endYear}`,
    });
  }
  return options;
});

// 生成班级名称
const generatedClassName = computed(() => {
  if (
    props.formData.academicYear &&
    props.formData.grade &&
    props.formData.classNumber
  ) {
    return `${props.formData.academicYear}学年${props.formData.grade}${props.formData.classNumber}班`;
  }
  return '';
});

// 监听生成的班级名称,自动更新到 formData.name
watch(generatedClassName, (newName) => {
  if (newName) {
    props.formData.name = newName;
  }
});

// 表单验证规则
const rules: FormRules = {
  academicYear: [{ required: true, message: '请选择学年', trigger: 'change' }],
  grade: [{ required: true, message: '请选择年级', trigger: 'change' }],
  classNumber: [{ required: true, message: '请输入班级编号', trigger: 'blur' }],
  name: [{ required: true, message: '班级名称不能为空', trigger: 'blur' }],
};

// 关闭对话框
const handleClose = () => {
  dialogVisible.value = false;
  formRef.value?.resetFields();
};

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) return;

  try {
    await formRef.value.validate();

    submitting.value = true;

    if (props.isEdit && props.formData.id) {
      await updateClassApi(props.formData.id, props.formData);
      ElMessage.success('更新成功');
    } else {
      await createClassApi(props.formData);
      ElMessage.success('创建成功');
    }

    emit('success');
    handleClose();
  } catch (error) {
    if (error !== false) {
      ElMessage.error(props.isEdit ? '更新失败' : '创建失败');
      console.error(error);
    }
  } finally {
    submitting.value = false;
  }
};
</script>

<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? '编辑班级' : '新建班级'"
    width="600px"
    @close="handleClose"
  >
    <el-form ref="formRef" :model="formData" :rules="rules" label-width="100px">
      <el-form-item label="学年" prop="academicYear">
        <el-select
          v-model="formData.academicYear"
          placeholder="请选择学年"
          style="width: 100%"
        >
          <el-option
            v-for="year in schoolYearOptions"
            :key="year.value"
            :label="year.label"
            :value="year.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="年级" prop="grade">
        <el-select
          v-model="formData.grade"
          placeholder="请选择年级"
          style="width: 100%"
        >
          <el-option
            v-for="grade in gradeOptions"
            :key="grade.value"
            :label="grade.label"
            :value="grade.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="班级编号" prop="classNumber">
        <el-input
          v-model="formData.classNumber"
          placeholder="请输入班级编号，如：1、2、3"
          type="number"
        />
      </el-form-item>

      <el-form-item label="班级名称" prop="name">
        <el-input
          v-model="formData.name"
          placeholder="将根据学年、年级、班级编号自动生成"
          disabled
        />
        <div
          v-if="generatedClassName"
          style="margin-top: 8px; font-size: 12px; color: #909399"
        >
          预览：{{ generatedClassName }}
        </div>
      </el-form-item>

      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          placeholder="请输入备注信息（可选）"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          保存
        </el-button>
      </span>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
.dialog-footer {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}
</style>
