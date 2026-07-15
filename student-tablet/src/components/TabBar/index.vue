<template>
  <van-tabbar v-model="active" @change="handleSwitch" safe-area-inset-bottom>
    <van-tabbar-item icon="wap-home-o" name="StudentHome">首页</van-tabbar-item>
    <van-tabbar-item icon="contact-o" name="StudentProfile">我的</van-tabbar-item>
  </van-tabbar>
</template>

<script setup lang="ts">
const router = useRouter()
const route = useRoute()

const active = ref('StudentHome')

watch(
  () => route.name,
  (name: any) => {
    if (name === 'StudentHome' || name === 'StudentProfile') {
      active.value = name as string
    }
  },
  { immediate: true }
)

const handleSwitch = (name: string | number) => {
  // van-tabbar 的 @change 事件传递的是 name 值（字符串）
  router.push({ name: name as string })
}
</script>

<style lang="scss" scoped>
:deep(.van-tabbar) {
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.05);
}
</style>

