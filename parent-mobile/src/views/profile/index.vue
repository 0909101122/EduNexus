<template>
  <div class="profile">
    <van-nav-bar title="我的" fixed placeholder>
      <template #right>
        <van-icon name="setting" size="18" @click="$router.push('/settings')" />
      </template>
    </van-nav-bar>

    <!-- 头像昵称 -->
    <van-cell center :title="userInfo?.realName || '未登录'" :label="userInfo?.phone || ''">
      <template #icon>
        <van-image 
          round 
          width="60" 
          height="60" 
          :src="userInfo?.avatar || 'https://img01.yzcdn.cn/vant/cat.jpeg'" 
          style="margin-right:12px"
        />
      </template>
      <template #value>
        <van-tag type="success" size="medium" style="margin-right: 8px">家长</van-tag>
        <van-button size="small" plain type="primary" @click="editProfile">编辑</van-button>
      </template>
    </van-cell>

    <!-- 功能块 -->
    <van-cell-group inset>
      <van-cell title="资料编辑" is-link @click="editProfile" />
    </van-cell-group>

    <!-- 退出登录 -->
    <div class="logout-section">
      <van-button 
        type="danger" 
        block 
        round 
        @click="handleLogout"
        class="logout-btn"
      >
        退出登录
      </van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { useUserStore } from '@/store'

const router = useRouter()
const userStore = useUserStore()

// 使用真实的用户信息
const userInfo = computed(() => userStore.userInfo)

const editProfile = () => {
  // 预留资料编辑功能
}

const handleLogout = () => {
  showConfirmDialog({
    title: '提示',
    message: '确定要退出登录吗？',
  })
    .then(async () => {
      try {
        // 先调用后端 logout 接口（此时 token 还在，可以正常请求）
        await userStore.logout()
      } catch (error: any) {
        // 后端退出失败不影响本地退出流程
        console.warn('后端退出接口调用失败，继续执行本地退出:', error)
      } finally {
        // 无论后端接口是否成功，都清除本地数据
        // 清除所有可能的 token 和 userInfo（兼容不同的存储 key）
        localStorage.removeItem('business_mobile_token')
        localStorage.removeItem('business_mobile_userInfo')
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')
        
        // 清除 sessionStorage
        window.sessionStorage.clear()
        
        showToast({
          message: '退出成功',
          type: 'success'
        })
        
        // 跳转到登录页
        router.replace('/login')
      }
    })
    .catch(() => {
      // 取消退出
    })
}

</script>

<style scoped>
.profile {
  padding-bottom: 50px;
}

.logout-section {
  margin: 24px 16px;
}

.logout-btn {
  height: 44px;
  font-size: 15px;
}
</style>