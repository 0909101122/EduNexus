<template>
  <div class="page-container">
    <van-nav-bar :title="detail?.title || '业务详情'" left-arrow @click-left="router.back()" fixed />
    
    <div class="detail-content">
      <div class="detail-section">
        <div class="section-title">基本信息</div>
        <van-cell-group>
          <van-cell title="业务编号" :value="detail?.businessCode" />
          <van-cell title="业务类型" :value="detail?.businessTypeName" />
          <van-cell title="当前状态">
            <template #value>
              <span class="status-badge" :class="`status-badge--${detail?.status.toLowerCase()}`">
                {{ detail?.statusText }}
              </span>
            </template>
          </van-cell>
          <van-cell title="当前步骤" :value="detail?.currentStep || '-'" />
          <van-cell title="办理进度">
            <template #value>
              <van-progress :percentage="detail?.progress || 0" color="#52c41a" />
            </template>
          </van-cell>
        </van-cell-group>
      </div>

      <div class="detail-section">
        <div class="section-title">申请人信息</div>
        <van-cell-group>
          <van-cell title="申请人" :value="detail?.applicantName" />
          <van-cell title="联系电话" :value="detail?.applicantPhone" />
          <van-cell title="提交时间" :value="formatDate(detail?.submitTime)" />
        </van-cell-group>
      </div>

      <div v-if="detail?.attachments && detail.attachments.length > 0" class="detail-section">
        <div class="section-title">附件文件</div>
        <div class="attachment-list">
          <div
            v-for="file in detail.attachments"
            :key="file.id"
            class="attachment-item"
            @click="handlePreviewFile(file)"
          >
            <van-icon name="description-o" size="20" color="#1890ff" />
            <span class="file-name">{{ file.fileName }}</span>
            <span class="file-size text-muted">{{ formatFileSize(file.fileSize) }}</span>
          </div>
        </div>
      </div>

      <div class="action-bar safe-area-bottom">
        <van-button v-if="canAccept" type="success" @click="handleAccept">接受任务</van-button>
        <van-button v-if="canProcess" type="primary" @click="handleProcess">立即处理</van-button>
        <van-button v-if="canTransfer" plain @click="handleTransfer">转办</van-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast } from 'vant'
import { businessApi } from '@/api'
import { formatDate, formatFileSize } from '@/utils'
import type { BusinessDetail, FileAttachment } from '@/types'

const router = useRouter()
const route = useRoute()

const detail = ref<BusinessDetail>()
const loading = ref(false)

const canAccept = computed(() => detail.value?.status === 'SUBMITTED')
const canProcess = computed(() => detail.value?.status === 'PROCESSING')
const canTransfer = computed(() => detail.value?.status === 'PROCESSING')

const loadDetail = async () => {
  try {
    loading.value = true
    const data = await businessApi.getDetail(route.params.id as string)
    detail.value = data
  } catch (error) {
    console.error('Load detail error:', error)
  } finally {
    loading.value = false
  }
}

const handleAccept = async () => {
  try {
    await businessApi.accept(detail.value!.id, {})
    showToast({
      message: '接受成功',
      type: 'success'
    })
    loadDetail()
  } catch (error: any) {
    showToast({
      message: error.message || '接受失败',
      type: 'fail'
    })
  }
}

const handleProcess = () => {
  router.push(`/business/handle/${detail.value!.id}`)
}

const handleTransfer = () => {
  showToast('转办功能开发中')
}

const handlePreviewFile = (file: FileAttachment) => {
  window.open(file.fileUrl, '_blank')
}

onMounted(() => {
  loadDetail()
})
</script>

<style lang="scss" scoped>
.detail-content {
  margin-top: 46px;
  padding-bottom: 70px;
}

.detail-section {
  margin-bottom: 12px;

  .section-title {
    padding: 12px 16px;
    font-size: 14px;
    font-weight: bold;
    color: #333;
  }
}

.attachment-list {
  padding: 0 16px;

  .attachment-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px;
    background: #fff;
    border-radius: 8px;
    margin-bottom: 8px;
    cursor: pointer;

    .file-name {
      flex: 1;
      font-size: 14px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .file-size {
      font-size: 12px;
    }
  }
}

.action-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  gap: 12px;
  padding: 12px 16px;
  background: #fff;
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.05);

  :deep(.van-button) {
    flex: 1;
  }
}
</style>

