<template>
  <router-view />
  <van-tabbar v-model="active" active-color="#1989fa" route safe-area-inset-bottom>
    <!-- 首页：当前选中孩子学习概览 -->
    <van-tabbar-item to="/home" icon="home-o">首页</van-tabbar-item>
    <!-- 孩子：孩子管理 / 账号关联 -->
    <van-tabbar-item to="/parent/home" icon="friends-o">孩子</van-tabbar-item>
    <!-- 学习报告：复用学生端学习洞察能力，家长端手机布局 -->
    <van-tabbar-item to="/report" icon="bar-chart-o">学习报告</van-tabbar-item>
    <!-- 我的：家长个人中心 -->
    <van-tabbar-item to="/profile" icon="contact">我的</van-tabbar-item>
  </van-tabbar>
</template>

<script setup lang="ts">
import { ref } from 'vue'
const active = ref(0)
</script>

