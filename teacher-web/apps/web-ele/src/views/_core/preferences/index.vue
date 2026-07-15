<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus';

import { onMounted, reactive, ref } from 'vue';

import { useUserStore } from '@vben/stores';

import { ElMessage } from 'element-plus';

import { changePasswordApi, updateProfileApi } from '#/api/core/profile';

const userStore = useUserStore();

// 个人信息表单
const profileFormRef = ref<FormInstance>();
const profileForm = reactive({
  username: '',
  realName: '',
  email: '',
  phone: '',
  gender: 'UNKNOWN',
});
const profileLoading = ref(false);

const profileRules: FormRules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  email: [{ type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }],
  phone: [
    {
      pattern: /^1[3-9]\d{9}$/,
      message: '请输入正确的手机号',
      trigger: 'blur',
    },
  ],
};

// 密码表单
const passwordFormRef = ref<FormInstance>();
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
});
const passwordLoading = ref(false);

const validateConfirmPassword = (rule: any, value: any, callback: any) => {
  if (value === passwordForm.newPassword) {
    callback();
  } else {
    callback(new Error('两次输入的密码不一致'));
  }
};

const passwordRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' },
  ],
};

// 加载用户信息
const loadUserInfo = () => {
  const userInfo = userStore.userInfo;
  if (userInfo) {
    profileForm.username = userInfo.username || '';
    profileForm.realName = userInfo.realName || '';
    profileForm.email = userInfo.email || '';
    profileForm.phone = userInfo.phone || '';
    profileForm.gender = userInfo.gender || 'UNKNOWN';
  }
};

// 更新个人信息
const handleUpdateProfile = async () => {
  if (!profileFormRef.value) return;

  await profileFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        profileLoading.value = true;
        const result = await updateProfileApi({
          realName: profileForm.realName,
          email: profileForm.email,
          phone: profileForm.phone,
          gender: profileForm.gender,
        });

        // 更新store中的用户信息
        userStore.setUserInfo(result);

        ElMessage.success('个人信息更新成功');
      } catch (error: any) {
        ElMessage.error(error.message || '更新失败');
      } finally {
        profileLoading.value = false;
      }
    }
  });
};

// 修改密码
const handleChangePassword = async () => {
  if (!passwordFormRef.value) return;

  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        passwordLoading.value = true;
        await changePasswordApi({
          oldPassword: passwordForm.oldPassword,
          newPassword: passwordForm.newPassword,
          confirmPassword: passwordForm.confirmPassword,
        });

        ElMessage.success('密码修改成功，请重新登录');

        // 清空表单
        resetPasswordForm();

        // 延迟跳转到登录页
        setTimeout(() => {
          // 退出登录
          window.location.href = '/auth/login';
        }, 1500);
      } catch (error: any) {
        ElMessage.error(error.message || '修改密码失败');
      } finally {
        passwordLoading.value = false;
      }
    }
  });
};

// 重置密码表单
const resetPasswordForm = () => {
  passwordForm.oldPassword = '';
  passwordForm.newPassword = '';
  passwordForm.confirmPassword = '';
  passwordFormRef.value?.clearValidate();
};

onMounted(() => {
  loadUserInfo();
});
</script>

<template>
  <div class="preferences-container">
    <el-card class="profile-card">
      <template #header>
        <div class="card-header">
          <span>个人信息</span>
        </div>
      </template>

      <el-form
        ref="profileFormRef"
        :model="profileForm"
        :rules="profileRules"
        label-width="100px"
      >
        <el-form-item label="用户名">
          <el-input v-model="profileForm.username" disabled />
        </el-form-item>

        <el-form-item label="真实姓名" prop="realName">
          <el-input
            v-model="profileForm.realName"
            placeholder="请输入真实姓名"
          />
        </el-form-item>

        <el-form-item label="邮箱" prop="email">
          <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
        </el-form-item>

        <el-form-item label="手机号" prop="phone">
          <el-input v-model="profileForm.phone" placeholder="请输入手机号" />
        </el-form-item>

        <el-form-item label="性别" prop="gender">
          <el-radio-group v-model="profileForm.gender">
            <el-radio value="MALE">男</el-radio>
            <el-radio value="FEMALE">女</el-radio>
            <el-radio value="UNKNOWN">未知</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            @click="handleUpdateProfile"
            :loading="profileLoading"
          >
            保存修改
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="password-card">
      <template #header>
        <div class="card-header">
          <span>修改密码</span>
        </div>
      </template>

      <el-form
        ref="passwordFormRef"
        :model="passwordForm"
        :rules="passwordRules"
        label-width="100px"
      >
        <el-form-item label="原密码" prop="oldPassword">
          <el-input
            v-model="passwordForm.oldPassword"
            type="password"
            placeholder="请输入原密码"
            show-password
          />
        </el-form-item>

        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="passwordForm.newPassword"
            type="password"
            placeholder="请输入新密码"
            show-password
          />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            placeholder="请再次输入新密码"
            show-password
          />
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            @click="handleChangePassword"
            :loading="passwordLoading"
          >
            修改密码
          </el-button>
          <el-button @click="resetPasswordForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style lang="scss" scoped>
.preferences-container {
  padding: 20px;

  .profile-card,
  .password-card {
    margin-bottom: 20px;

    .card-header {
      font-size: 16px;
      font-weight: bold;
    }
  }

  :deep(.el-form) {
    max-width: 600px;
  }
}
</style>
