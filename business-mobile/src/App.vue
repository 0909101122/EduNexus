<template>
  <div id="app">
    <router-view />
    <TabBar v-if="appStore.tabBarVisible && showTabBar" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useAppStore } from './store'
import TabBar from './components/TabBar/index.vue'

const route = useRoute()
const appStore = useAppStore()

const showTabBar = computed(() => route.meta.showTabBar === true)

onMounted(() => {
  appStore.init()
})
</script>

<style lang="scss">
// Global styles are already imported in main.ts
</style>

