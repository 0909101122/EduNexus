<template>
  <div class="parent-home">
    <!-- 头部个人信息 -->
    <div class="header-card">
      <div class="user-info">
        <van-image
          round
          width="60"
          height="60"
          :src="userInfo?.avatar || 'https://img01.yzcdn.cn/vant/cat.jpeg'"
        />
        <div class="info-content">
          <h2 class="user-name">{{ userInfo?.realName }}</h2>
          <div class="user-meta">
            <van-tag type="success" size="medium">家长</van-tag>
            <span class="phone">{{ userInfo?.phone }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 关联学生列表 -->
    <div class="students-section">
      <div class="section-title">
        <span>我的孩子</span>
        <van-button 
          type="primary" 
          size="small" 
          plain 
          @click="showAddChildDialog = true"
        >
          添加孩子
        </van-button>
      </div>

      <div class="student-cards">
        <div 
          v-for="student in students" 
          :key="student.studentId"
          class="student-card"
          @click="viewStudentDetail(student)"
        >
          <div class="student-info">
            <van-icon name="friends" class="student-icon" />
            <div class="student-content">
              <h3 class="student-name">{{ student.studentName }}</h3>
              <div class="student-meta">
                <van-tag>{{ student.grade || '未知年级' }}</van-tag>
                <span class="relation">
                  {{ student.relationType === 'FATHER' ? '父亲' : '母亲' }}
                </span>
              </div>
            </div>
          </div>
          <div class="card-actions" @click.stop>
            <van-button 
              size="mini" 
              type="danger" 
              plain 
              @click="handleUnbind(student)"
              class="unbind-btn"
            >
              解绑
            </van-button>
            <van-icon name="arrow" color="#c8c9cc" />
          </div>
        </div>

        <van-empty 
          v-if="students.length === 0"
          description="暂无关联学生"
          image="search"
        />
      </div>
    </div>

    <!-- 这里不再提供快捷功能和退出登录，避免与首页/学习报告/个人中心重复 -->

    <!-- 添加孩子弹窗 -->
    <van-popup v-model:show="showAddChildDialog" position="bottom" round>
      <div class="add-child-dialog">
        <h3 class="dialog-title">添加孩子</h3>
        <p class="dialog-desc">
          请让孩子在学生端「我的 - 家长绑定」中生成绑定码，然后在此输入绑定码完成绑定。
        </p>

        <van-tabs v-model:active="addMode" type="line">
          <van-tab title="绑定码" name="code">
            <div class="form-section">
              <van-field
                v-model="bindCode"
                label="绑定码"
                placeholder="请输入6位绑定码"
                maxlength="6"
                clearable
              />
              <van-field
                v-model="relationLabel"
                is-link
                readonly
                label="关系"
                placeholder="请选择与孩子的关系"
                @click="showRelationPicker = true"
              />
            </div>

            <div class="dialog-footer">
              <van-button block type="primary" round @click="handleBindByCode">
                绑定孩子
              </van-button>
            </div>
          </van-tab>
          <van-tab title="扫码绑定" name="qrcode">
            <div class="form-section">
              <p class="dialog-desc">
                在下方点击“开始扫码”，对准学生端展示的绑定二维码即可完成绑定。
              </p>
              <van-field
                v-model="relationLabel"
                is-link
                readonly
                label="关系"
                placeholder="请选择与孩子的关系"
                @click="showRelationPicker = true"
              />
              <div class="scan-area">
                <van-button type="primary" block round @click="handleScanQrCode">
                  开始扫码（待接入扫描组件）
                </van-button>
              </div>
            </div>
          </van-tab>
        </van-tabs>
      </div>
    </van-popup>

    <!-- 关系选择 -->
    <van-popup v-model:show="showRelationPicker" position="bottom">
      <van-picker
        :columns="relationOptions"
        @confirm="onRelationConfirm"
        @cancel="showRelationPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { showToast, showConfirmDialog } from 'vant'
import { useUserStore } from '@/store'
import { getParentStudents, bindChildByCode, unbindChild, type ParentStudent } from '@/api/family'

const userStore = useUserStore()

const userInfo = computed(() => userStore.userInfo)

// 学生列表
const students = ref<ParentStudent[]>([])

// 添加孩子弹窗与表单
const showAddChildDialog = ref(false)
const addMode = ref<'code' | 'qrcode'>('code')
const bindCode = ref('')
// 关系编码：FATHER/MOTHER，用于提交给后端
const relationType = ref<'FATHER' | 'MOTHER' | ''>('')
// 关系中文显示：父亲/母亲，用于前端展示
const relationLabel = ref('')
const showRelationPicker = ref(false)
const relationOptions = [
  { text: '父亲', value: 'FATHER' },
  { text: '母亲', value: 'MOTHER' }
]

onMounted(() => {
  loadStudents()
})

const loadStudents = async () => {
  try {
    const list = await getParentStudents()
    students.value = list || []
  } catch (e) {
    console.error('加载孩子列表失败:', e)
    showToast('加载孩子列表失败')
  }
}

const viewStudentDetail = (student: any) => {
  showToast(`查看 ${student.studentName} 的详细信息`)
  // 实际应该跳转到学生详情页
  // router.push(`/parent/student/${student.id}`)
}

const handleUnbind = (student: ParentStudent) => {
  showConfirmDialog({
    title: '确认解绑',
    message: `确定要解除与 ${student.studentName} 的绑定关系吗？解绑后您将无法查看该学生的学习情况。`,
  })
    .then(async () => {
      try {
        await unbindChild(student.studentId)
        
        // 立即从本地列表中移除该学生，实现即时删除效果
        students.value = students.value.filter(s => s.studentId !== student.studentId)
        
        showToast({
          message: '解绑成功',
          type: 'success'
        })
        
        // 然后刷新学生列表，确保数据同步
        await loadStudents()
      } catch (error: any) {
        console.error('解绑失败:', error)
        showToast({
          message: error?.message || '解绑失败，请稍后再试',
          type: 'fail'
        })
      }
    })
    .catch(() => {
      // 取消解绑
    })
}


const onRelationConfirm = ({ selectedOptions }: any) => {
  const option = selectedOptions[0] || selectedOptions[0]
  const value = option?.value ?? option
  const text = option?.text ?? option
  relationType.value = value
  relationLabel.value = text
  showRelationPicker.value = false
}

const handleBindByCode = async () => {
  if (!bindCode.value || bindCode.value.length < 4) {
    showToast('请填写正确的绑定码')
    return
  }
  if (!relationType.value) {
    showToast('请选择与孩子的关系')
    return
  }
  try {
    await bindChildByCode({
      bindCode: bindCode.value,
      relationType: relationType.value
    })
    showToast('绑定成功')
    showAddChildDialog.value = false
    bindCode.value = ''
    await loadStudents()
  } catch (e: any) {
    console.error('绑定失败:', e)
    showToast((e as any)?.message || '绑定失败，请稍后再试')
  }
}

const handleScanQrCode = () => {
  showToast('扫码绑定暂未接入，请先使用绑定码方式')
  // 预留接入 html5-qrcode 或原生扫码能力的扩展点
}
</script>

<style lang="scss" scoped>
.parent-home {
  min-height: 100vh;
  background: #f5f7fa;
  padding-bottom: 60px;
}

.header-card {
  background: linear-gradient(135deg, #10b981 0%, #059669 100%);
  padding: 24px 20px;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;

  .user-info {
    display: flex;
    gap: 16px;

    .info-content {
      color: #fff;

      .user-name {
        font-size: 20px;
        font-weight: bold;
        margin: 0 0 8px 0;
      }

      .user-meta {
        display: flex;
        align-items: center;
        gap: 8px;

        .phone {
          font-size: 14px;
          opacity: 0.9;
        }
      }
    }
  }

}

.students-section {
  padding: 20px;

  .section-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    font-size: 16px;
    font-weight: 500;
    color: #323233;
  }

  .student-cards {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .student-card {
      background: #fff;
      border-radius: 12px;
      padding: 16px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
      cursor: pointer;
      transition: all 0.3s ease;

      &:active {
        transform: scale(0.98);
      }

      .student-info {
        display: flex;
        gap: 12px;
        align-items: center;

        .student-icon {
          font-size: 36px;
          color: #667eea;
        }

        .student-content {
          .student-name {
            font-size: 16px;
            font-weight: 500;
            margin: 0 0 6px 0;
            color: #323233;
          }

          .student-meta {
            display: flex;
            align-items: center;
            gap: 8px;

            .relation {
              font-size: 13px;
              color: #969799;
            }
          }
        }
      }

      .card-actions {
        display: flex;
        align-items: center;
        gap: 8px;

        .unbind-btn {
          margin-right: 4px;
        }
      }
    }
  }
}

.add-child-dialog {
  padding: 16px 16px 20px;
}

.dialog-title {
  margin: 0 0 8px;
  font-size: 18px;
  font-weight: 600;
  text-align: center;
}

.dialog-desc {
  margin: 0 0 12px;
  font-size: 13px;
  color: #646566;
  text-align: center;
}

.form-section {
  margin-top: 8px;
}

.scan-area {
  margin-top: 16px;
}

.dialog-footer {
  margin-top: 16px;
}
</style>

