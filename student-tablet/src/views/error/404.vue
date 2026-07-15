<template>
  <div class="page-container">
    <van-empty description="页面不存在" image-size="200">
      <template #image>
        <img src="https://via.placeholder.com/200" alt="404" />
      </template>
      <template #description>
        <div class="error-text">
          <h3>404</h3>
          <p>抱歉，页面不存在</p>
        </div>
      </template>
    </van-empty>
    
    <div class="error-actions">
      <van-button type="primary" @click="router.back()">返回上一页</van-button>
      <van-button @click="router.push('/home')">回到首页</van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<style lang="scss" scoped>
.page-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 40px 20px;
}

.error-text {
  text-align: center;

  h3 {
    font-size: 48px;
    color: #999;
    margin-bottom: 10px;
  }

  p {
    font-size: 16px;
    color: #666;
  }
}

.error-actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}
</style>

