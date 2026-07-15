<template>
  <div class="settings">
    <van-nav-bar title="设置" left-arrow @click-left="$router.back()" />
    <van-cell-group inset>
      <van-cell title="账号管理" is-link />
      <van-cell title="关于" is-link />
      <van-cell title="意见反馈" is-link />
      <van-cell title="清除缓存" is-link @click="clearCache" />
    </van-cell-group>
  </div>
</template>

<script setup lang="ts">
const clearCache = () => {}
</script>

<style scoped>
.settings{padding-bottom: 50px;}
</style>