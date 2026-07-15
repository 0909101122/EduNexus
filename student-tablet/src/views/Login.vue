<template>
  <div class="login-wrapper">

    <!-- 动态背景层 -->
    <div class="bg-mesh">
        <div class="blob blob-1"></div>
        <div class="blob blob-2"></div>
    </div>

    <!-- 主容器：左右分栏 -->
    <div class="login-container">

        <!-- 左侧：品牌视觉区 -->
        <div class="brand-side">
            <div class="brand-pattern"></div>

            <div class="brand-logo">
                <div class="logo-icon"><i class="fas fa-cube"></i></div>
                <span>MathMaster</span>
            </div>

            <div class="brand-text">
                <h1>探索数学的<br>无限可能</h1>
                <p>专为学生打造的沉浸式智能学习伴侣</p>
            </div>

            <!-- 装饰图标 -->
            <i class="fas fa-rocket hero-img"></i>
        </div>

        <!-- 右侧：登录表单区 -->
        <div class="form-side">
            <div class="welcome-text">
                <h2>欢迎回来 👋</h2>
                <p>请输入账号开始今天的学习</p>
            </div>

            <form @submit.prevent="handleLogin">
                <div class="input-group">
                    <label class="input-label">账号</label>
                    <input type="text" class="custom-input" placeholder="输入学号或手机号" v-model="formData.username" required>
                    <i class="fas fa-user input-icon"></i>
                </div>

                <div class="input-group">
                    <label class="input-label">密码</label>
                    <input type="password" class="custom-input" placeholder="输入密码" v-model="formData.password" required>
                    <i class="fas fa-lock input-icon"></i>
                </div>

                <button type="submit" class="btn-login" :class="{ loading: isLoading }">
                    <span v-if="!isLoading">立即登录 <i class="fas fa-arrow-right"></i></span>
                    <span v-else><i class="fas fa-spinner fa-spin"></i> 登录中...</span>
                </button>

                <div class="form-footer">
                    <label class="checkbox-label">
                        <input type="checkbox" v-model="formData.remember"> 记住我
                    </label>
                    <span class="link">忘记密码?</span>
                </div>
            </form>
        </div>

    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { showToast } from 'vant';
import { useUserStore } from '@/store';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();

const formData = reactive({
  username: '',
  password: '',
  remember: false
});

const isLoading = ref(false);

const handleLogin = async () => {
  if (!formData.username) {
    showToast('请输入账号');
    return;
  }
  if (!formData.password) {
    showToast('请输入密码');
    return;
  }

  isLoading.value = true;
  try {
    const res = await userStore.login({
      username: formData.username,
      password: formData.password
    } as any);

    showToast({ message: '登录成功', type: 'success' });

    // 登录后跳转到工作台（/dashboard）
    setTimeout(() => {
      router.replace('/dashboard');
    }, 300);
  } catch (error: any) {
    console.error('登录错误:', error);
    showToast({ message: error?.message || '登录失败，请检查账号密码', type: 'fail' });
  } finally {
    isLoading.value = false;
  }
};
</script>

<style scoped>
/* === 全局布局 === */
.login-wrapper {
  position: relative;
  width: 100vw; height: 100vh;
  display: flex; align-items: center; justify-content: center;
  overflow: hidden;
  background: #eef2f3;
}

/* 背景装饰 */
.bg-mesh { position: absolute; width: 100%; height: 100%; z-index: 0; }
.blob { position: absolute; border-radius: 50%; filter: blur(60px); opacity: 0.5; animation: float 20s infinite alternate; }
.blob-1 { top: -10%; right: -10%; width: 500px; height: 500px; background: rgba(108, 92, 231, 0.2); }
.blob-2 { bottom: -10%; left: -10%; width: 600px; height: 600px; background: rgba(0, 184, 148, 0.15); }
@keyframes float { 0% { transform: translate(0, 0); } 100% { transform: translate(30px, 30px); } }

/* === 登录卡片容器 === */
.login-container {
  width: 90%; max-width: 1100px; height: 80vh; max-height: 700px;
  background: white;
  border-radius: 40px;
  box-shadow: 0 30px 80px rgba(0,0,0,0.08), 0 0 0 1px rgba(255,255,255,0.8);
  display: flex;
  overflow: hidden;
  position: relative;
  z-index: 10;
}

/* === 左侧：品牌区 === */
.brand-side {
  flex: 1.2;
  background: linear-gradient(135deg, #6c5ce7 0%, #a29bfe 100%);
  position: relative;
  padding: 60px;
  display: flex; flex-direction: column; justify-content: space-between;
  color: white; overflow: hidden;
}

.brand-pattern {
  position: absolute; top: 0; left: 0; width: 100%; height: 100%;
  background-image: radial-gradient(rgba(255,255,255,0.1) 2px, transparent 2px);
  background-size: 30px 30px; opacity: 0.5;
}

.brand-logo {
  font-size: 32px; font-weight: 900; letter-spacing: 1px;
  display: flex; align-items: center; gap: 15px; position: relative; z-index: 2;
}
.logo-icon {
  width: 48px; height: 48px; background: white; border-radius: 14px;
  color: var(--primary); display: flex; align-items: center; justify-content: center;
  font-size: 24px; box-shadow: 0 10px 20px rgba(0,0,0,0.1);
}

.brand-text { position: relative; z-index: 2; margin-bottom: 40px; }
.brand-text h1 { font-size: 48px; margin: 0 0 15px 0; line-height: 1.2; }
.brand-text p { font-size: 18px; opacity: 0.9; font-weight: 300; }

.hero-img {
  position: absolute; bottom: -50px; right: -50px;
  font-size: 250px; opacity: 0.15; transform: rotate(-15deg);
  color: white; pointer-events: none;
}

/* === 右侧：表单区 === */
.form-side {
  flex: 1; padding: 60px;
  display: flex; flex-direction: column; justify-content: center;
  background: white;
}

.welcome-text { margin-bottom: 50px; } /* 增加了间距 */
.welcome-text h2 { font-size: 32px; color: var(--text-main); margin: 0 0 10px 0; }
.welcome-text p { color: var(--text-light); }

.input-group { margin-bottom: 30px; position: relative; }
.input-label { display: block; font-size: 14px; font-weight: 600; color: var(--text-main); margin-bottom: 8px; margin-left: 5px; }

.custom-input {
  width: 100%; height: 60px;
  background: #f8f9fa; border: 2px solid transparent; border-radius: 18px;
  padding: 0 20px 0 55px; font-size: 16px; color: var(--text-main);
  outline: none; transition: 0.3s;
}
.custom-input:focus { background: white; border-color: var(--primary); box-shadow: 0 0 0 4px rgba(108, 92, 231, 0.1); }

.input-icon {
  position: absolute; left: 20px; top: 48px;
  color: #b2bec3; font-size: 20px; transition: 0.3s;
}
.custom-input:focus + .input-icon { color: var(--primary); }

.btn-login {
  width: 100%; height: 64px;
  background: var(--primary); color: white;
  border: none; border-radius: 20px;
  font-size: 18px; font-weight: bold; letter-spacing: 1px;
  cursor: pointer;
  box-shadow: 0 10px 25px rgba(108, 92, 231, 0.3);
  transition: 0.2s; margin-top: 20px;
  display: flex; align-items: center; justify-content: center; gap: 10px;
}
.btn-login:active { transform: scale(0.98); background: var(--primary-dark); }
.btn-login.loading { opacity: 0.7; pointer-events: none; }

.form-footer {
  margin-top: 30px; display: flex; justify-content: space-between; align-items: center; font-size: 14px; color: var(--text-light);
}
.checkbox-label { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.checkbox-label input { width: 18px; height: 18px; accent-color: var(--primary); }
.link { color: var(--primary); text-decoration: none; font-weight: 600; cursor: pointer; }
</style>
