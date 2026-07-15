<template>
  <van-tabbar v-model="active" @change="handleSwitch" safe-area-inset-bottom>
    <van-tabbar-item icon="wap-home-o">首页</van-tabbar-item>
    <van-tabbar-item icon="notes-o" :badge="todoCount || ''">待办</van-tabbar-item>
    <van-tabbar-item icon="orders-o">处理</van-tabbar-item>
    <van-tabbar-item icon="contact-o">我的</van-tabbar-item>
  </van-tabbar>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'

const router = useRouter()
const route = useRoute()

const primaryColor = '#fa2c19'
const active = ref(0)
const todoCount = ref(0) // TODO: Get from API

const tabMap = ['Home', 'Todo', 'Process', 'User']

watch(
  () => route.name,
  (name) => {
    const index = tabMap.indexOf(name as string)
    if (index !== -1) {
      active.value = index
    }
  },
  { immediate: true }
)

const handleSwitch = (item: any, index: number) => {
  router.push({ name: tabMap[index] })
}
</script>

<style lang="scss" scoped>
:deep(.van-tabbar) {
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.05);
}
</style>

