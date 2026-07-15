<template>
  <div class="sync-chapter-page">
    <van-nav-bar title="同步章节模式" left-arrow @click-left="router.back()" />

    <div class="header">
      <div class="title">选择要练习的章节</div>
      <div class="meta">
        <span>学科：{{ subject || '未选择' }}</span>
        <span>年级：{{ grade || '未设置' }}</span>
        <span v-if="semester">学期：{{ semester }}</span>
        <span v-if="edition">教材：{{ edition }}</span>
      </div>
    </div>

    <div class="content" v-if="!loading && chapters.length">
      <van-swipe :loop="false" :show-indicators="chapters.length > 1" indicator-color="#005fb8">
        <van-swipe-item v-for="chapter in chapters" :key="chapter.id">
          <div class="chapter-card">
            <div class="chapter-header">
              <div class="chapter-name">{{ chapter.name }}</div>
              <div class="chapter-tags">
                <van-tag type="primary" v-if="chapter.chapterNumber">{{ chapter.chapterNumber }}</van-tag>
                <van-tag plain v-if="chapter.semester">{{ chapter.semester }}</van-tag>
                <van-tag plain v-if="chapter.edition">{{ chapter.edition }}</van-tag>
              </div>
            </div>

            <div class="section-grid">
              <div
                v-for="section in chapter.sections"
                :key="section.id"
                class="section-item"
              >
                <van-button
                  size="small"
                  type="primary"
                  block
                  :disabled="!section.hasQuestions"
                  @click="startSection(section)"
                >
                  {{ section.sectionNumber || '' }} {{ section.name }}
                </van-button>
                <div v-if="!section.hasQuestions" class="section-tip">暂时无题</div>
              </div>
            </div>
          </div>
        </van-swipe-item>
      </van-swipe>
    </div>

    <van-empty v-else-if="!loading" description="暂无章节数据" />
    <div v-else class="loading">
      <van-loading />
      <span>加载章节中...</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { fetchChapterTree, type ChapterTree, type SectionTree } from '@/api/chapter'
import { useUserStore } from '@/store'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loading = ref(false)
const chapters = ref<ChapterTree[]>([])
const subject = ref((route.query.subject as string) || 'math')
const grade = ref(userStore.userInfo?.grade || '')
const semester = ref(userStore.userInfo?.semester || '')
const edition = ref(userStore.userInfo?.textbook || '')

const loadChapters = async () => {
  try {
    loading.value = true
    chapters.value = await fetchChapterTree({
      subject: subject.value,
      grade: grade.value,
      semester: semester.value,
      edition: edition.value
    })
  } catch (error: any) {
    console.error('加载章节地图失败', error)
    showToast(error?.message || '加载章节失败')
  } finally {
    loading.value = false
  }
}

const startSection = (section: SectionTree) => {
  if (!section.hasQuestions) {
    showToast('该节暂时没有可练习的题目')
    return
  }
  router.push({
    path: '/student/sync-chapter/practice',
    query: {
      sectionId: section.id,
      sectionName: section.name,
      subject: subject.value,
      grade: grade.value
    }
  })
}

onMounted(() => {
  loadChapters()
})
</script>

<style scoped lang="scss">
.sync-chapter-page {
  min-height: 100vh;
  background: #f5f6f7;

  .header {
    padding: 16px;
    background: #fff;
    border-bottom: 1px solid #eee;

    .title {
      font-size: 16px;
      font-weight: 600;
      margin-bottom: 8px;
    }

    .meta {
      display: flex;
      flex-wrap: wrap;
      gap: 8px 12px;
      color: #666;
      font-size: 12px;
    }
  }

  .content {
    padding: 12px;
  }

  .chapter-card {
    background: #fff;
    border-radius: 12px;
    padding: 16px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
    min-height: 220px;
    display: flex;
    flex-direction: column;
    gap: 12px;

    .chapter-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 8px;

      .chapter-name {
        font-size: 16px;
        font-weight: 700;
        color: #222;
        flex: 1;
      }

      .chapter-tags {
        display: flex;
        gap: 6px;
        flex-wrap: wrap;
      }
    }

    .section-grid {
      display: grid;
      grid-template-columns: repeat(2, 1fr);
      gap: 10px;

      .section-item {
        display: flex;
        flex-direction: column;
        gap: 6px;

        .section-tip {
          font-size: 12px;
          color: #999;
          text-align: center;
        }
      }
    }
  }

  .loading {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
    padding: 40px 0;
    color: #666;
  }
}
</style>

