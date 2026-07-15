<template>
  <div class="page-container page-container--with-tabbar">
    <van-nav-bar title="业务处理" fixed />
    
    <div class="process-content">
      <div class="search-bar">
        <van-search v-model="keyword" placeholder="搜索业务编号或标题" @search="handleSearch" />
      </div>

      <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
        <van-list
          v-model:loading="loading"
          :finished="finished"
          finished-text="没有更多了"
          @load="loadMore"
        >
          <div v-if="list.length === 0" class="empty-wrapper">
            <van-empty description="暂无数据" />
          </div>
          
          <div v-else class="business-list">
            <div
              v-for="item in list"
              :key="item.id"
              class="business-card"
              @click="handleViewBusiness(item)"
            >
              <div class="card-header">
                <span class="business-code">{{ item.businessCode }}</span>
                <span class="status-badge" :class="`status-badge--${item.status.toLowerCase()}`">
                  {{ item.statusText }}
                </span>
              </div>
              
              <div class="business-title">{{ item.title }}</div>
              
              <div class="business-info">
                <div class="info-item">
                  <span class="label">类型：</span>
                  <span>{{ item.businessTypeName }}</span>
                </div>
                <div class="info-item">
                  <span class="label">申请人：</span>
                  <span>{{ item.applicantName }}</span>
                </div>
                <div v-if="item.currentStep" class="info-item">
                  <span class="label">当前步骤：</span>
                  <span class="text-primary">{{ item.currentStep }}</span>
                </div>
              </div>
              
              <div class="business-footer">
                <span class="text-muted">提交时间：{{ formatDate(item.submitTime, 'YYYY-MM-DD HH:mm') }}</span>
                <van-progress :percentage="item.progress" color="#52c41a" />
              </div>
            </div>
          </div>
        </van-list>
      </van-pull-refresh>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { businessApi } from '@/api'
import { formatDate } from '@/utils'
import type { BusinessItem } from '@/types'

const router = useRouter()

const keyword = ref('')
const refreshing = ref(false)
const loading = ref(false)
const finished = ref(false)
const page = ref(1)
const pageSize = 20
const list = ref<BusinessItem[]>([])

const loadData = async (isRefresh = false) => {
  if (isRefresh) {
    page.value = 1
    finished.value = false
  }

  try {
    loading.value = true
    
    const data = await businessApi.getList({
      pageNum: page.value,
      pageSize,
      status: 'PROCESSING',
      keyword: keyword.value
    })
    
    if (isRefresh) {
      list.value = data.list
    } else {
      list.value.push(...data.list)
    }

    finished.value = page.value >= data.pages
    page.value++
  } catch (error) {
    console.error('Load data error:', error)
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const handleSearch = () => {
  loadData(true)
}

const onRefresh = () => {
  loadData(true)
}

const loadMore = () => {
  loadData()
}

const handleViewBusiness = (item: BusinessItem) => {
  router.push(`/business/detail/${item.id}`)
}

onMounted(() => {
  loadData(true)
})
</script>

<style lang="scss" scoped>
.process-content {
  margin-top: 46px;

  .search-bar {
    padding: 12px;
    background: #fff;
    border-bottom: 1px solid #f0f0f0;
  }

  .empty-wrapper {
    padding: 40px 0;
  }
}

.business-list {
  padding: 12px;

  .business-card {
    background: #fff;
    border-radius: 8px;
    padding: 12px;
    margin-bottom: 10px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
    cursor: pointer;
    transition: transform 0.2s;

    &:active {
      transform: scale(0.98);
    }

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 8px;

      .business-code {
        font-size: 13px;
        color: #1890ff;
        font-weight: 500;
      }
    }

    .business-title {
      font-size: 15px;
      font-weight: 500;
      margin-bottom: 10px;
      line-height: 1.4;
    }

    .business-info {
      font-size: 13px;
      color: #666;
      margin-bottom: 10px;

      .info-item {
        margin-bottom: 4px;

        .label {
          color: #999;
        }
      }
    }

    .business-footer {
      padding-top: 10px;
      border-top: 1px solid #f0f0f0;
      font-size: 12px;

      :deep(.van-progress) {
        margin-top: 8px;
      }
    }
  }
}
</style>

