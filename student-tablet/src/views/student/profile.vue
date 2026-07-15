<template>
  <div class="profile-page">
    <van-nav-bar title="我的" fixed placeholder />

    <div class="profile-content">
      <!-- 用户信息卡片 -->
      <div class="user-info-card">
        <van-image
          round
          width="80"
          height="80"
          :src="userInfo?.avatar || defaultAvatar"
          class="avatar"
        />
        <div class="user-name">{{ userInfo?.realName || userInfo?.username || '未登录' }}</div>
      </div>

      <!-- 学习设置 -->
      <van-cell-group inset title="学习设置">
        <van-cell title="年级" is-link @click="showGradePicker = true">
          <template #value>
            <span :class="{ 'placeholder': !userInfo?.grade }">
              {{ userInfo?.grade || '请选择年级' }}
            </span>
          </template>
        </van-cell>

        <van-cell title="教材版本" is-link @click="showTextbookPicker = true">
          <template #value>
            <span :class="{ 'placeholder': !userInfo?.textbook }">
              {{ userInfo?.textbook || '请选择教材' }}
            </span>
          </template>
        </van-cell>

        <van-cell title="学期" is-link @click="showSemesterPicker = true">
          <template #value>
            <span :class="{ 'placeholder': !userInfo?.semester }">
              {{ userInfo?.semester || '请选择学期' }}
            </span>
          </template>
        </van-cell>
      </van-cell-group>

      <!-- 功能菜单 -->
      <van-cell-group inset title="功能">
        <van-cell title="错题本" is-link icon="records-o" to="/student/mistakes" />
        <van-cell title="学习记录" is-link icon="chart-trending-o" to="/student/statistics" />
        <van-cell title="家长绑定" is-link icon="friends-o" @click="showFamilyDialog = true" />
      </van-cell-group>

      <!-- 其他 -->
      <van-cell-group inset title="其他">
        <van-cell title="关于" is-link icon="info-o" @click="showAbout" />
        <van-cell title="退出登录" is-link icon="arrow" @click="handleLogout" />
      </van-cell-group>

      <!-- 家长绑定弹窗 -->
      <van-popup v-model:show="showFamilyDialog" position="bottom" round>
        <div class="family-dialog">
          <h3 class="family-title">家长绑定</h3>
          <p class="family-desc">
            让家长使用家长端扫描二维码或输入绑定码，即可绑定你的账号，查看学习情况。
          </p>

          <div class="bind-code-card">
            <div class="bind-code-header">
              <span>当前绑定码</span>
              <van-button
                size="small"
                type="primary"
                plain
                @click="handleGenerateBindCode"
              >
                生成绑定码
              </van-button>
            </div>

            <div v-if="loadingBindCode" class="bind-code-loading">
              正在加载绑定码...
            </div>
            <div v-else-if="bindCodeInfo">
              <div class="bind-code-value">
                {{ bindCodeInfo.bindCode }}
              </div>
              <div class="bind-code-meta">
                <span>有效期剩余：{{ remainingSecondsText }}</span>
              </div>
            </div>
            <div v-else class="bind-code-empty">
              暂无有效绑定码，请点击上方按钮生成。
            </div>
          </div>

          <div class="parents-card">
            <div class="parents-header">
              <span>已绑定家长</span>
              <span class="parents-tip">最多可绑定 2 位家长</span>
            </div>
            <div v-if="loadingParents" class="parents-loading">
              正在加载家长信息...
            </div>
            <div v-else-if="parents.length === 0" class="parents-empty">
              暂无已绑定家长。
            </div>
            <div v-else class="parents-list">
              <div
                v-for="parent in parents"
                :key="parent.parentId"
                class="parent-item"
              >
                <div class="parent-main">
                  <div class="parent-name">{{ parent.parentName || '家长' }}</div>
                  <div class="parent-meta">
                    <span class="relation">
                      {{ parent.relationType === 'FATHER' ? '父亲' : '母亲' }}
                    </span>
                    <span v-if="parent.phone" class="phone">
                      {{ parent.phone }}
                    </span>
                  </div>
                </div>
                <div class="parent-time" v-if="parent.bindTime">
                  绑定于 {{ parent.bindTime }}
                </div>
              </div>
            </div>
          </div>

          <div class="family-footer">
            <van-button block type="primary" round @click="showFamilyDialog = false">
              完成
            </van-button>
          </div>
        </div>
      </van-popup>
    </div>

    <!-- 年级选择弹出层 -->
    <van-popup v-model:show="showGradePicker" position="bottom">
      <van-picker
        :columns="gradeOptions"
        @confirm="onGradeConfirm"
        @cancel="showGradePicker = false"
      />
    </van-popup>

    <!-- 教材选择弹出层 -->
    <van-popup v-model:show="showTextbookPicker" position="bottom">
      <van-picker
        :columns="textbookOptions"
        @confirm="onTextbookConfirm"
        @cancel="showTextbookPicker = false"
      />
    </van-popup>

    <!-- 学期选择弹出层 -->
    <van-popup v-model:show="showSemesterPicker" position="bottom">
      <van-picker
        :columns="semesterOptions"
        @confirm="onSemesterConfirm"
        @cancel="showSemesterPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { showDialog, showToast, showLoadingToast } from 'vant'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { updateStudentProfile } from '@/api/profile'
import { generateStudentBindCode, getCurrentStudentBindCode, getStudentParents, type ParentInfo, type StudentBindCode } from '@/api/family'

const router = useRouter()
const userStore = useUserStore()

// 用户信息
const userInfo = computed(() => userStore.userInfo)

// 默认头像
const defaultAvatar = 'https://img.yzcdn.cn/vant/cat.jpeg'

// 年级选择
const showGradePicker = ref(false)
const gradeOptions = [
  // 小学
  { text: '一年级', value: '一年级' },
  { text: '二年级', value: '二年级' },
  { text: '三年级', value: '三年级' },
  { text: '四年级', value: '四年级' },
  { text: '五年级', value: '五年级' },
  { text: '六年级', value: '六年级' },
  // 初中
  { text: '初一', value: '初一' },
  { text: '初二', value: '初二' },
  { text: '初三', value: '初三' },
  // 高中
  { text: '高一', value: '高一' },
  { text: '高二', value: '高二' },
  { text: '高三', value: '高三' }
]

// 教材选择
const showTextbookPicker = ref(false)
const textbookOptions = [
  { text: '人教版', value: '人教版' },
  { text: '苏教版', value: '苏教版' },
  { text: '北师大版', value: '北师大版' }
]

// 学期选择
const showSemesterPicker = ref(false)
const semesterOptions = [
  { text: '上册', value: '上册' },
  { text: '下册', value: '下册' }
]

// 家长绑定弹窗
const showFamilyDialog = ref(false)
const loadingBindCode = ref(false)
const loadingParents = ref(false)
const bindCodeInfo = ref<StudentBindCode | null>(null)
const parents = ref<ParentInfo[]>([])

const remainingSecondsText = computed(() => {
  if (!bindCodeInfo.value) return ''
  const sec = bindCodeInfo.value.remainingSeconds
  if (sec <= 0) return '已过期'
  if (sec < 60) return `${sec} 秒`
  const m = Math.floor(sec / 60)
  const s = sec % 60
  return s > 0 ? `${m} 分 ${s} 秒` : `${m} 分`
})

// 确认年级选择
const onGradeConfirm = async ({ selectedOptions }: any) => {
  const grade = selectedOptions[0]?.value || selectedOptions[0]
  console.log('选择的年级:', grade, '完整数据:', selectedOptions)
  
  const loading = showLoadingToast({
    message: '保存中...',
    forbidClick: true,
    duration: 0
  })

  try {
    console.log('========== 开始更新年级 ==========')
    console.log('选择的年级:', grade)
    console.log('更新前的 userInfo:', userStore.userInfo)
    
    // 调用后端 API 更新用户信息
    const updatedUser = await updateStudentProfile({ grade })
    
    console.log('========== 后端返回的用户信息 ==========')
    console.log('完整响应:', updatedUser)
    console.log('grade 字段:', updatedUser.grade)
    console.log('textbook 字段:', updatedUser.textbook)
    
    // 更新本地状态
    userStore.updateUserInfo(updatedUser)
    
    console.log('========== 更新后的 userInfo ==========')
    console.log('userStore.userInfo:', userStore.userInfo)
    console.log('userStore.userInfo.grade:', userStore.userInfo?.grade)
    
    showGradePicker.value = false
    loading.close()
    
    // 显示成功提示并引导用户返回首页
    showDialog({
      title: '设置成功',
      message: `年级已设置为：${grade}\n请返回首页查看题库`,
      confirmButtonText: '返回首页',
      cancelButtonText: '稍后',
      showCancelButton: true
    }).then(() => {
      router.push('/student/home')
    }).catch(() => {
      // 用户选择稍后
    })
  } catch (error) {
    loading.close()
    console.error('更新年级失败:', error)
    showToast('设置失败，请重试')
  }
}

// 确认教材选择
const onTextbookConfirm = async ({ selectedOptions }: any) => {
  const textbook = selectedOptions[0]?.value || selectedOptions[0]
  console.log('选择的教材:', textbook, '完整数据:', selectedOptions)
  
  const loading = showLoadingToast({
    message: '保存中...',
    forbidClick: true,
    duration: 0
  })

  try {
    // 调用后端 API 更新用户信息
    const updatedUser = await updateStudentProfile({ textbook })
    
    console.log('后端返回的用户信息:', updatedUser)
    
    // 更新本地状态
    userStore.updateUserInfo(updatedUser)
    
    showTextbookPicker.value = false
    loading.close()
    showToast('教材设置成功')
    
    console.log('教材已更新为:', textbook, '当前userInfo:', userStore.userInfo)
  } catch (error) {
    loading.close()
    console.error('更新教材失败:', error)
    showToast('设置失败，请重试')
  }
}

// 确认学期选择
const onSemesterConfirm = async ({ selectedOptions }: any) => {
  const semester = selectedOptions[0]?.value || selectedOptions[0]
  console.log('选择的学期:', semester, '完整数据:', selectedOptions)
  
  const loading = showLoadingToast({
    message: '保存中...',
    forbidClick: true,
    duration: 0
  })

  try {
    // 调用后端 API 更新用户信息
    const updatedUser = await updateStudentProfile({ semester })
    
    console.log('后端返回的用户信息:', updatedUser)
    
    // 更新本地状态
    userStore.updateUserInfo(updatedUser)
    
    showSemesterPicker.value = false
    loading.close()
    showToast('学期设置成功')
    
    console.log('学期已更新为:', semester, '当前userInfo:', userStore.userInfo)
  } catch (error) {
    loading.close()
    console.error('更新学期失败:', error)
    showToast('设置失败，请重试')
  }
}

// 显示关于信息
const showAbout = () => {
  showDialog({
    title: '关于',
    message: '智能学习助手 v1.0\n帮助学生高效学习，智能出题，科学统计。',
    confirmButtonText: '知道了'
  })
}

// 退出登录
const handleLogout = () => {
  showDialog({
    title: '提示',
    message: '确定要退出登录吗？',
    showCancelButton: true,
    confirmButtonText: '退出',
    cancelButtonText: '取消'
  }).then(() => {
    userStore.logout()
    router.replace('/login')
    showToast('已退出登录')
  }).catch(() => {
    // 用户取消
  })
}

onMounted(() => {
  console.log('用户信息:', userInfo.value)
  // 打开页面时预加载一次当前绑定码和家长信息（静默）
  preloadFamilyData()
})

const preloadFamilyData = async () => {
  try {
    loadingBindCode.value = true
    loadingParents.value = true
    const [code, parentList] = await Promise.all([
      getCurrentStudentBindCode(),
      getStudentParents()
    ])
    bindCodeInfo.value = code
    parents.value = parentList || []
  } catch (e) {
    console.warn('预加载家长绑定信息失败:', e)
  } finally {
    loadingBindCode.value = false
    loadingParents.value = false
  }
}

const handleGenerateBindCode = async () => {
  loadingBindCode.value = true
  try {
    const code = await generateStudentBindCode()
    bindCodeInfo.value = code
    showToast('绑定码已生成，请在5分钟内完成绑定')
  } catch (e) {
    console.error('生成绑定码失败:', e)
    showToast('生成绑定码失败，请稍后再试')
  } finally {
    loadingBindCode.value = false
  }
}
</script>

<style lang="scss" scoped>
.profile-page {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  background: var(--van-background);
  overflow-y: auto;
  overflow-x: hidden;
  -webkit-overflow-scrolling: touch; /* iOS 滑动优化 */
  padding-bottom: 60px; /* 为底部导航栏留空间 */
  
  /* 自定义滚动条样式（仅 PC 端可见） */
  &::-webkit-scrollbar {
    width: 6px;
  }
  
  &::-webkit-scrollbar-track {
    background: transparent;
  }
  
  &::-webkit-scrollbar-thumb {
    background: rgba(0, 0, 0, 0.2);
    border-radius: 3px;
    
    &:hover {
      background: rgba(0, 0, 0, 0.3);
    }
  }
}

.profile-content {
  flex: 1;
  padding: 16px;
}

.user-info-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  padding: 32px 20px;
  text-align: center;
  margin-bottom: 16px;
  color: white;
}

.avatar {
  margin-bottom: 16px;
  border: 3px solid rgba(255, 255, 255, 0.3);
}

.user-name {
  font-size: 20px;
  font-weight: bold;
  margin-bottom: 4px;
}

.placeholder {
  color: var(--van-gray-6);
  font-size: 14px;
}

.family-dialog {
  padding: 20px 16px 16px;
}

.family-title {
  margin: 0 0 8px;
  font-size: 18px;
  font-weight: 600;
  text-align: center;
}

.family-desc {
  margin: 0 0 16px;
  font-size: 14px;
  color: #646566;
  text-align: center;
}

.bind-code-card {
  background: #fff;
  border-radius: 12px;
  padding: 12px 14px;
  margin-bottom: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.bind-code-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  font-size: 14px;
  color: #323233;
}

.bind-code-loading,
.bind-code-empty {
  font-size: 13px;
  color: #969799;
}

.bind-code-value {
  font-size: 24px;
  font-weight: 600;
  letter-spacing: 4px;
  text-align: center;
  margin: 8px 0;
  color: #323233;
}

.bind-code-meta {
  font-size: 12px;
  color: #969799;
  text-align: center;
}

.parents-card {
  background: #fff;
  border-radius: 12px;
  padding: 12px 14px;
  margin-top: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.parents-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  font-size: 14px;
  color: #323233;
}

.parents-tip {
  font-size: 12px;
  color: #969799;
}

.parents-loading,
.parents-empty {
  font-size: 13px;
  color: #969799;
}

.parents-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.parent-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f5f5f5;

  &:last-child {
    border-bottom: none;
  }
}

.parent-main {
  display: flex;
  flex-direction: column;
}

.parent-name {
  font-size: 14px;
  font-weight: 500;
  color: #323233;
}

.parent-meta {
  margin-top: 2px;
  display: flex;
  gap: 8px;
  font-size: 12px;
  color: #969799;
}

.parent-meta .relation {
  color: #1989fa;
}

.parent-time {
  font-size: 12px;
  color: #c8c9cc;
  text-align: right;
}

.family-footer {
  margin-top: 16px;
}

:deep(.van-cell-group__title) {
  padding-left: 16px;
  color: var(--van-gray-7);
  font-weight: 500;
}

:deep(.van-cell) {
  font-size: 15px;
}
</style>
