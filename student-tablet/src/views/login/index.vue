<template>
  <div class="login-page">
    <div class="login-header">
      <h1 class="login-title">学生端系统</h1>
      <p class="login-subtitle">欢迎使用 - 平板版</p>
    </div>

    <div class="login-form">
      <van-form ref="formRef">
        <van-field
          v-model="formData.username"
          name="username"
          label="账号"
          placeholder="请输入学生账号"
          clearable
          :rules="[{ required: true, message: '请输入账号' }]"
        >
          <template #left-icon>
            <van-icon name="friends" />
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
        <van-collapse v-model="activeNames" accordion>
          <van-collapse-item title="查看测试账号" name="1">
            <div class="test-accounts">
              <div class="account-group">
                <p><strong>学生账号：</strong></p>
                <p>账号：student01 密码：123456 (张小明)</p>
                <p>账号：student02 密码：123456 (李小红)</p>
              </div>
            </div>
          </van-collapse-item>
        </van-collapse>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { showToast } from 'vant'
import { useUserStore } from '@/store'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formData = reactive({
  username: '',
  password: '',
  userType: 'CONSUMER' as const,
  remember: false
})

const loading = ref(false)
const formRef = ref()
const activeNames = ref<string>('')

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
    console.log('开始登录...')
    const res = await userStore.login(formData)
    console.log('登录成功，响应数据:', res)
    console.log('userStore.userInfo:', userStore.userInfo)
    
    showToast({
      message: '登录成功',
      type: 'success'
    })
    
    console.log('准备跳转到 /student/home')
    const redirect = route.query.redirect as string
    console.log('redirect:', redirect)
    
    // 延迟一下再跳转，确保 Toast 显示
    setTimeout(() => {
      // 学生端登录后总是跳转到学生首页，不使用其他重定向
      router.replace('/student/home')
      console.log('已执行 router.replace')
    }, 500)
  } catch (error: any) {
    console.error('登录错误:', error)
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
// 强制横屏显示
@media screen and (orientation: portrait) {
  .login-page {
    transform: rotate(90deg);
    transform-origin: left top;
    width: 100vh;
    height: 100vw;
    overflow-x: hidden;
    position: absolute;
    top: 100%;
    left: 0;
  }
}

.login-page {
  min-height: 100vh;
  height: 100vh;
  padding: 3vh 5vw;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: center;
  gap: 5vw;
  box-sizing: border-box;
}

.login-header {
  flex: 0 0 auto;
  text-align: center;
  color: #fff;
  padding: 0 2vw;

  .login-title {
    font-size: 6vw;
    font-weight: bold;
    margin-bottom: 1vh;
    text-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
    white-space: nowrap;
  }

  .login-subtitle {
    font-size: 2.5vw;
    opacity: 0.95;
  }
}

.login-form {
  background: #fff;
  border-radius: 3vh;
  padding: 4vh 5vw;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  width: 50vw;
  max-width: 600px;
  flex: 0 0 auto;

  .login-btn {
    margin-top: 3vh;
    height: 6vh;
    font-size: 2.2vw;
    font-weight: 500;
  }
}

// 表单样式优化（平板横屏）
:deep(.van-field) {
  padding: 2vh 2vw;
  margin-bottom: 1vh;

  .van-field__label {
    width: 6vw;
    font-weight: 500;
    font-size: 2vw;
  }

  .van-icon {
    margin-right: 1vw;
    color: #9ca3af;
    font-size: 2.5vw;
  }
  
  input {
    font-size: 2vw;
  }
}

:deep(.van-cell) {
  padding: 2vh 2vw;

  .van-checkbox__label {
    font-size: 1.8vw;
    color: #6b7280;
  }
  
  .van-checkbox__icon {
    font-size: 2.5vw;
  }
}

// 测试账号提示
.test-account-tip {
  margin-top: 3vh;

  :deep(.van-collapse-item__title) {
    font-size: 1.8vw;
    color: #9ca3af;
    padding: 2vh 0;
  }

  :deep(.van-collapse-item__content) {
    padding: 2vh 0;
    background: #f9fafb;
    border-radius: 1.5vh;
  }

  .test-accounts {
    .account-group {
      padding: 1.5vh 2vw;

      p {
        margin: 1vh 0;
        font-size: 1.8vw;
        color: #6b7280;
        line-height: 1.8;

        strong {
          color: #374151;
        }
      }
    }
  }
}
</style>
