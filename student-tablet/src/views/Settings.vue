<template>
  <div class="settings-layout">
    <div class="settings-menu">
      <h3 style="margin-bottom: 20px;">设置</h3>
      <!-- 模拟菜单项，实际应用中会用 router-link 或组件 -->
      <div class="settings-item active">账号与安全</div>
      <div class="settings-item">消息通知</div>
      <div class="settings-item">隐私政策</div>
      <div class="settings-item logout-item" @click="handleLogout">退出登录</div>
    </div>
    <div class="settings-form">
      <h2 style="margin-bottom: 30px;">账号资料</h2>
      <div class="form-group">
        <label class="form-label">昵称</label>
        <input type="text" class="form-input" v-model="form.nickname" @input="onNicknameChange">
      </div>
      <div class="form-group">
        <label class="form-label">年级</label>
        <select class="form-input" v-model="form.grade">
          <option value="">请选择年级</option>
          <option v-for="g in gradeOptions" :key="g" :value="g">{{ g }}</option>
        </select>
      </div>
      <div class="form-group">
        <label class="form-label">教材版本</label>
        <select class="form-input" v-model="form.textbookVersion">
          <option value="">请选择教材版本</option>
          <option v-for="t in textbookOptions" :key="t.value" :value="t.value">{{ t.label }}</option>
        </select>
      </div>
      <div class="form-group">
        <label class="form-label">绑定手机</label>
        <input type="text" class="form-input" :value="phoneMask" readonly>
      </div>
      <button class="save-button" @click="saveProfile">保存修改</button>
    </div>
  </div>
</template>

<script setup>
import { useUserStore } from '@/store';
import { ref, reactive, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { showToast } from 'vant';
import { updateStudentProfile, getStudentProfile } from '@/api/profile';

const userStore = useUserStore();
const router = useRouter();

// 本地表单数据（昵称、年级、教材版本）
const form = reactive({
  nickname: userStore.userInfo?.nickname || userStore.userInfo?.name || '',
  grade: userStore.userInfo?.grade || '',
  textbookVersion: userStore.userInfo?.textbookVersion || ''
});

// 页面加载时获取完整的学生资料
const loadStudentProfile = async () => {
  try {
    console.log('📤 获取学生资料请求');
    const profile = await getStudentProfile();
    console.log('📥 收到学生资料:', profile);

    // 更新表单数据
    form.nickname = profile.realName || profile.name || '';
    form.grade = profile.grade || '';
    form.textbookVersion = profile.textbook || '';

    console.log('📝 表单已更新:', form);

    // 更新 store 中的用户信息
    userStore.updateUserInfo({
      nickname: profile.realName || profile.name || '',
      grade: profile.grade,
      textbookVersion: profile.textbook
    });

    console.log('💾 Store已更新:', userStore.userInfo);
  } catch (error) {
    console.error('❌ 获取学生资料失败:', error);
    showToast({ message: error.message || '获取资料失败', type: 'fail' });
  }
};

onMounted(() => {
  loadStudentProfile();
});

const gradeOptions = ['一年级', '二年级', '三年级', '四年级', '五年级', '六年级', '初一', '初二', '初三', '高一', '高二', '高三'];
const textbookOptions = [
  { value: '人教版', label: '人教版' },
  { value: '北师大版', label: '北师大版' },
  { value: '地理版', label: '地理版' },
  { value: '其他', label: '其他' }
];

const phoneMask = computed(() => {
  const phone = userStore.userInfo?.mobile || userStore.userInfo?.phone || '';
  if (!phone) return '';
  return phone.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2');
});

// 同步昵称到 store（即时预览）
const onNicknameChange = (e) => {
  userStore.updateUserInfo({ nickname: form.nickname });
};

// 保存表单（年级与教材版本）
const saveProfile = async () => {
  try {
    console.log('📤 发送更新请求:', {
      grade: form.grade || null,
      textbook: form.textbookVersion || null,
      realName: form.nickname || null
    });

    const payload = {
      grade: form.grade || null,
      textbook: form.textbookVersion || null,
      realName: form.nickname || null
    };
    const updated = await updateStudentProfile(payload);

    console.log('📥 收到更新响应:', updated);

    // 更新本地 store
    userStore.updateUserInfo({
      nickname: updated.realName || updated.username || form.nickname,
      grade: updated.grade,
      textbook: updated.textbook
    });

    console.log('💾 Store已更新:', userStore.userInfo);

    showToast({ message: '保存成功', type: 'success' });
  } catch (e) {
    console.error('❌ 保存失败', e);
    showToast({ message: e.message || '保存失败', type: 'fail' });
  }
};

// 退出登录：调用 store.logout 并跳转到登录页
const handleLogout = async () => {
  try {
    await userStore.logout();
  } catch (e) {
    console.error('Logout failed:', e);
  } finally {
    router.replace('/login');
  }
};

</script>

<style scoped>
/* 复制 HTML V5 中 View 6 的样式 */
.settings-layout {
  display: flex;
  gap: 40px;
  background: white;
  border-radius: 30px;
  padding: 40px;
  height: 100%; /* 确保填满父容器 */
  box-shadow: 0 10px 30px rgba(0,0,0,0.05); /* 添加玻璃卡片阴影 */
  border: 1px solid rgba(255,255,255,0.8); /* 添加玻璃卡片边框 */
}

.settings-menu {
  width: 200px;
  border-right: 1px solid #eee;
  flex-shrink: 0; /* 防止菜单被压缩 */
  padding-right: 20px; /* 给右边框和内容留出空间 */
}
.settings-item {
  padding: 15px;
  margin-bottom: 10px;
  cursor: pointer;
  color: var(--text-light);
  border-radius: 10px;
  transition: 0.2s;
}
.settings-item:hover {
  background: #f8f8f8;
  color: var(--text-main);
}
.settings-item.active {
  background: #f0f0f0;
  color: var(--text-main);
  font-weight: bold;
}
.logout-item {
  color: var(--danger);
  margin-top: 30px;
  font-weight: bold;
}
.logout-item:hover {
    background: rgba(255, 118, 117, 0.1);
}

.settings-form {
  flex: 1; /* 占据剩余空间 */
  padding-left: 20px;
  display: flex;
  flex-direction: column;
}
.form-group { margin-bottom: 25px; }
.form-label { display: block; margin-bottom: 10px; font-weight: bold; color: var(--text-light); font-size: 14px; }
.form-input {
  width: 100%;
  padding: 15px;
  border-radius: 12px;
  border: 1px solid #ddd;
  font-size: 16px;
  background: #fafafa;
  color: var(--text-main);
}
.form-input:focus {
  outline: none;
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(108, 92, 231, 0.2);
}

.save-button {
  padding: 12px 30px;
  background: var(--primary);
  color: white;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: bold;
  font-size: 16px;
  transition: 0.2s;
  align-self: flex-start; /* 按钮靠左对齐 */
  margin-top: auto; /* 推到最底部 */
}
.save-button:hover {
  background: var(--primary-dark);
}
</style>
