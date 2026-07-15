<template>
  <div class="learning-path-page">
    <van-nav-bar title="学习路径" fixed placeholder @click-left="goBack" left-arrow />
    
    <div class="content page-container--with-tabbar">
      <van-empty description="功能开发中...">
        <template #description>
          <div>
            <p>学习路径（知识树）展示</p>
            <p style="font-size: 12px; color: #999; margin-top: 8px;">敬请期待</p>
          </div>
        </template>
      </van-empty>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

const goBack = () => {
  router.back()
}
</script>

<style lang="scss" scoped>
.learning-path-page {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}

.content {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
