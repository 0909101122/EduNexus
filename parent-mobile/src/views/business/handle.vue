<template>
  <div class="page-container">
    <van-nav-bar title="业务处理" left-arrow @click-left="router.back()" fixed />
    
    <div class="handle-content">
      <div class="handle-form">
        <van-form ref="formRef">
          <van-field
            v-model="formData.comment"
            label="处理意见"
            type="textarea"
            placeholder="请输入处理意见（必填）"
            :rows="4"
            maxlength="500"
            show-word-limit
            :rules="[{ required: true, message: '请输入处理意见' }]"
          />

          <van-field label="处理结果">
            <template #input>
              <van-radio-group v-model="formData.approved" direction="horizontal">
                <van-radio :name="true">通过</van-radio>
                <van-radio :name="false">退回</van-radio>
              </van-radio-group>
            </template>
          </van-field>
        </van-form>

        <div class="form-actions">
          <van-button block type="primary" size="large" :loading="loading" @click="handleSubmit">
            提交
          </van-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast, showDialog } from 'vant'
import { businessApi } from '@/api'

const router = useRouter()
const route = useRoute()

const formData = reactive({
  comment: '',
  approved: true
})

const loading = ref(false)
const formRef = ref()

const handleSubmit = () => {
  if (!formData.comment) {
    showToast('请输入处理意见')
    return
  }

  showDialog({
    title: '确认提交',
    message: `确认${formData.approved ? '通过' : '退回'}该业务吗？`
  }).then(async () => {
    await submitProcess()
  })
}

const submitProcess = async () => {
  try {
    loading.value = true
    
    await businessApi.process(route.params.id as string, {
      taskId: '', // TODO: Get from route or detail
      approved: formData.approved,
      comment: formData.comment
    })
    
    showToast({
      message: '提交成功',
      type: 'success'
    })
    router.back()
  } catch (error: any) {
    showToast({
      message: error.message || '提交失败',
      type: 'fail'
    })
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.handle-content {
  margin-top: 46px;
  padding: 16px;
}

.handle-form {
  background: #fff;
  border-radius: 8px;
  padding: 16px;

  .form-actions {
    margin-top: 24px;
  }
}
</style>

