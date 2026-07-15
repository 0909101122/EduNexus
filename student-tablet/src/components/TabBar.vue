<template>
  <van-tabbar v-model="active" route fixed placeholder>
    <van-tabbar-item to="/student/home" icon="home-o">
      首页
    </van-tabbar-item>
    <van-tabbar-item to="/student/statistics" icon="chart-trending-o">
      统计
    </van-tabbar-item>
    <van-tabbar-item to="/student/profile" icon="user-o">
      我的
    </van-tabbar-item>
  </van-tabbar>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const active = ref(0)

// 根据当前路由设置激活的 tab
watch(() => route.path, (path) => {
  if (path === '/student/home') active.value = 0
  else if (path === '/student/statistics') active.value = 1
  else if (path === '/student/profile') active.value = 2
}, { immediate: true })
</script>

<style scoped>
.van-tabbar {
  background: var(--van-background-2);
  border-top: 1px solid var(--van-border-color);
}
</style>

