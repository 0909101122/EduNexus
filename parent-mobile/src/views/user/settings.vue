<template>
  <div class="page-container">
    <van-nav-bar title="设置" left-arrow @click-left="router.back()" fixed />
    
    <div class="settings-content">
      <van-cell-group>
        <van-cell title="修改密码" is-link />
        <van-cell title="清除缓存" is-link @click="handleClearCache" />
        <van-cell title="版本号" value="1.0.0" />
      </van-cell-group>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { showToast } from 'vant'

const router = useRouter()

const handleClearCache = () => {
  showToast({
    message: '缓存已清除',
    type: 'success'
  })
}
</script>

<style lang="scss" scoped>
.settings-content {
  margin-top: 46px;
  padding: 12px;
}
</style>

