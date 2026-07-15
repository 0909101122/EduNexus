<template>
  <div class="page-container">
    <van-nav-bar title="个人信息" left-arrow @click-left="router.back()" fixed />
    
    <div class="profile-content">
      <van-cell-group>
        <van-cell title="头像" is-link>
          <template #value>
            <van-image
              round
              width="40"
              height="40"
              :src="userInfo?.avatar || defaultAvatar"
            />
          </template>
        </van-cell>
        
        <van-cell title="姓名" :value="userInfo?.realName" />
        <van-cell title="用户名" :value="userInfo?.username" />
        <van-cell title="手机号" :value="userInfo?.phone" />
        <van-cell title="邮箱" :value="userInfo?.email || '-'" />
        <van-cell title="部门" :value="userInfo?.departmentName || '-'" />
      </van-cell-group>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store'

const router = useRouter()
const userStore = useUserStore()

const userInfo = ref(userStore.userInfo)
const defaultAvatar = 'https://via.placeholder.com/80'
</script>

<style lang="scss" scoped>
.profile-content {
  margin-top: 46px;
  padding: 12px;
}
</style>

