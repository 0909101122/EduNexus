<template>
  <div class="page-container page-container--with-tabbar">
    <div class="user-header">
      <div class="user-info">
        <van-image
          round
          width="60"
          height="60"
          :src="userInfo?.avatar || defaultAvatar"
        />
        <div class="user-text">
          <div class="user-name">{{ userInfo?.realName || '未登录' }}</div>
          <div class="user-phone">{{ formatPhone(userInfo?.phone || '') }}</div>
        </div>
        <van-icon name="arrow" color="#999" />
      </div>
    </div>

    <div class="menu-section">
      <van-cell-group>
        <van-cell title="个人信息" is-link @click="router.push('/user/profile')">
          <template #icon>
            <van-icon name="contact" size="20" color="#1890ff" />
          </template>
        </van-cell>
        
        <van-cell title="设置" is-link @click="router.push('/user/settings')">
          <template #icon>
            <van-icon name="setting-o" size="20" color="#52c41a" />
          </template>
        </van-cell>
      </van-cell-group>
    </div>

    <div class="menu-section">
      <van-cell-group>
        <van-cell title="消息通知" is-link>
          <template #icon>
            <van-icon name="bell" size="20" color="#fa8c16" />
          </template>
        </van-cell>
        
        <van-cell title="帮助与反馈" is-link>
          <template #icon>
            <van-icon name="service-o" size="20" color="#13c2c2" />
          </template>
        </van-cell>
        
        <van-cell title="关于我们" is-link>
          <template #icon>
            <van-icon name="info-o" size="20" color="#722ed1" />
          </template>
        </van-cell>
      </van-cell-group>
    </div>

    <div class="logout-btn">
      <van-button block type="danger" @click="handleLogout">退出登录</van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showDialog } from 'vant'
import { useUserStore } from '@/store'
import { formatPhone } from '@/utils'

const router = useRouter()
const userStore = useUserStore()

const userInfo = ref(userStore.userInfo)
const defaultAvatar = 'https://via.placeholder.com/80'

const handleLogout = () => {
  showDialog({
    title: '提示',
    content: '确定要退出登录吗？',
    onOk: async () => {
      await userStore.logout()
      router.replace('/login')
    }
  })
}
</script>

<style lang="scss" scoped>
.user-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 30px 20px;

  .user-info {
    display: flex;
    align-items: center;
    gap: 12px;
    color: #fff;
    cursor: pointer;

    .user-text {
      flex: 1;

      .user-name {
        font-size: 18px;
        font-weight: bold;
        margin-bottom: 4px;
      }

      .user-phone {
        font-size: 13px;
        opacity: 0.9;
      }
    }
  }
}

.menu-section {
  margin: 12px;

  :deep(.van-cell) {
    padding-left: 12px;
  }

  :deep(.van-cell__left-icon) {
    margin-right: 12px;
  }
}

.logout-btn {
  padding: 40px 20px 20px;
}
</style>

