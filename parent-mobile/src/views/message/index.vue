<template>
  <div class="message">
    <van-nav-bar title="消息" fixed placeholder />
    <van-tabs v-model="activeTab">
      <van-tab title="班级群" name="class">
        <van-cell v-for="i in 3" :key="i" :title="`群聊消息 ${i}`" is-link />
      </van-tab>
      <van-tab title="老师" name="teacher">
        <van-cell v-for="i in 2" :key="i" :title="`老师 ${i}`" is-link />
      </van-tab>
    </van-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
const activeTab = ref('class')
</script>

<style scoped>
.message{padding-bottom: 50px;}
</style>