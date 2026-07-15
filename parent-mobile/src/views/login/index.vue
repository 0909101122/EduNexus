<template>
  <div class="login-page">
    <div class="login-header">
      <h1 class="login-title">家长端系统</h1>
      <p class="login-subtitle">欢迎使用</p>
    </div>

    <div class="login-form">
      <van-form ref="formRef">
        <van-field
          v-model="formData.username"
          name="username"
          label="账号"
          placeholder="请输入家长账号"
          clearable
          :rules="[{ required: true, message: '请输入账号' }]"
        >
          <template #left-icon>
            <van-icon name="contact" />
          </template>
        </van-field>

        <van-field
          v-model="formData.password"
          type="password"
          name="password"
          label="密码"
          placeholder="请输入密码"
          clearable
          :rules="[{ required: true, message: '请输入密码' }]"
        >
          <template #left-icon>
            <van-icon name="lock" />
          </template>
        </van-field>

        <van-cell center>
          <van-checkbox v-model="formData.remember" icon-size="18px">
            记住密码
          </van-checkbox>
        </van-cell>
      </van-form>

      <van-button 
        type="primary" 
        block 
        round
        size="large" 
        :loading="loading" 
        @click="handleLogin"
        class="login-btn"
      >
        登录
      </van-button>

      <!-- 测试账号提示 -->
      <div class="test-account-tip">
        <van-collapse v-model="activeName" accordion>
          <van-collapse-item title="查看测试账号" name="1">
            <div class="test-accounts">
              <div class="account-group">
                <p><strong>家长账号：</strong></p>
                <p>账号：parent01 密码：123456 (张大伟)</p>
                <p>账号：parent02 密码：123456 (王美丽)</p>
              </div>
            </div>
          </van-collapse-item>
        </van-collapse>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast } from 'vant'
import { useUserStore } from '@/store'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formData = reactive({
  username: '',
  password: '',
  userType: 'PARENT' as const,
  remember: false
})

const loading = ref(false)
const formRef = ref()
const activeName = ref<string | number>('')

const handleLogin = async () => {
  if (!formData.username) {
    showToast('请输入账号')
    return
  }
  if (!formData.password) {
    showToast('请输入密码')
    return
  }

  loading.value = true
  try {
    await userStore.login(formData)
    
    showToast({
      message: '登录成功',
      type: 'success'
    })
    
    const redirect = route.query.redirect as string
    router.replace(redirect || '/parent/home')
  } catch (error: any) {
    showToast({
      message: error.message || '登录失败，请检查账号密码',
      type: 'fail'
    })
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  flex-direction: column;
}

.login-header {
  margin-top: 40px;
  margin-bottom: 40px;
  text-align: center;
  color: #fff;

  .login-title {
    font-size: 32px;
    font-weight: bold;
    margin-bottom: 8px;
    text-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  }

  .login-subtitle {
    font-size: 16px;
    opacity: 0.95;
  }
}

.login-form {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);

  .login-btn {
    margin-top: 24px;
    height: 48px;
    font-size: 16px;
    font-weight: 500;
  }
}

// 表单样式优化
:deep(.van-field) {
  padding: 14px 16px;
  margin-bottom: 4px;

  .van-field__label {
    width: 60px;
    font-weight: 500;
  }

  .van-icon {
    margin-right: 8px;
    color: #9ca3af;
  }
}

:deep(.van-cell) {
  padding: 12px 16px;

  .van-checkbox__label {
    font-size: 14px;
    color: #6b7280;
  }
}

// 测试账号提示
.test-account-tip {
  margin-top: 24px;

  :deep(.van-collapse-item__title) {
    font-size: 13px;
    color: #9ca3af;
    padding: 12px 0;
  }

  :deep(.van-collapse-item__content) {
    padding: 12px 0;
    background: #f9fafb;
    border-radius: 8px;
  }

  .test-accounts {
    .account-group {
      padding: 8px 12px;

      p {
        margin: 6px 0;
        font-size: 13px;
        color: #6b7280;
        line-height: 1.6;

        strong {
          color: #374151;
        }
      }
    }
  }
}
</style>
