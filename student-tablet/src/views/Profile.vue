<template>
  <div class="profile-layout">
    <div class="avatar-stage">
      <h2>我的形象</h2>
      <img :src="userStore.avatarUrl" style="width: 250px; height: 250px; margin-top: 20px;">
      <div style="background: var(--accent); color: white; padding: 5px 15px; border-radius: 15px; margin-top: 20px;">{{ userStore.title }}</div>
    </div>
    <div class="glass-card">
      <h3>衣橱 (积分: {{ userStore.coins }})</h3>
      <div style="display: grid; grid-template-columns: repeat(3, 1fr); gap: 15px; margin-top: 20px;">
        <div @click="change('Felix')" class="outfit-item">
           <img src="https://api.dicebear.com/7.x/notionists/svg?seed=Felix" width="50">
           <div>默认</div>
        </div>
        <div @click="change('Aneka')" class="outfit-item">
           <img src="https://api.dicebear.com/7.x/notionists/svg?seed=Aneka" width="50">
           <div>学霸</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useUserStore } from '@/store';
const userStore = useUserStore();
const change = (seed) => userStore.changeAvatar(seed);
</script>

<style scoped>
.profile-layout { display: grid; grid-template-columns: 400px 1fr; gap: 40px; height: 100%; }
.avatar-stage { background: white; border-radius: 30px; display: flex; flex-direction: column; align-items: center; justify-content: center; position: relative; box-shadow: 0 20px 40px rgba(0,0,0,0.05); }
.outfit-item { text-align: center; border: 2px solid transparent; padding: 10px; border-radius: 10px; cursor: pointer; transition: 0.2s; }
.outfit-item:hover { border-color: var(--primary); background: #f0f0f0; }
</style>
