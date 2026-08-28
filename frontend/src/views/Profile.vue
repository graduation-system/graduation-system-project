<template>
  <div class="profile-container">
    <el-card>
      <template #header>
        <span>个人信息</span>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" style="max-width: 500px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" disabled />
        </el-form-item>

        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="请输入姓名" />
        </el-form-item>

        <el-form-item label="角色" prop="roles">
          <el-tag>{{ roleNames }}</el-tag>
        </el-form-item>

        <el-form-item label="性别" prop="gender">
          <el-select v-model="form.gender" placeholder="请选择性别">
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
          </el-select>
        </el-form-item>

        <el-form-item label="电话" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入电话号码" />
        </el-form-item>

        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="请输入邮箱地址" />
        </el-form-item>

        <el-form-item v-if="isStudent && form.orgName" label="专业">
          <el-input v-model="form.orgName" disabled />
        </el-form-item>

        <el-form-item v-if="form.grade" label="年级">
          <el-input v-model="form.grade" disabled />
        </el-form-item>

        <el-form-item v-if="form.className" label="班级">
          <el-input v-model="form.className" disabled />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleUpdate">保存修改</el-button>
          <el-button @click="loadProfile">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card style="margin-top: 20px">
      <template #header>
        <span>修改密码</span>
      </template>

      <el-form :model="pwdForm" :rules="pwdRules" ref="pwdFormRef" label-width="120px" style="max-width: 500px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input
            v-model="pwdForm.oldPassword"
            type="password"
            show-password
            placeholder="请输入原密码"
          />
        </el-form-item>

        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="pwdForm.newPassword"
            type="password"
            show-password
            placeholder="请输入新密码（至少6位）"
          />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="pwdForm.confirmPassword"
            type="password"
            show-password
            placeholder="请再次输入新密码"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleChangePassword">修改密码</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { getProfile, updateProfile, changePassword } from '@/api/profile'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const formRef = ref(null)
const pwdFormRef = ref(null)

const roleMap = {
  COLLEGE_ADMIN: '学院管理员',
  DEPT_ADMIN: '部门管理员',
  TEACHER: '教师',
  STUDENT: '学生'
}

const isStudent = computed(() => userStore.roleList.includes('STUDENT'))

const roleNames = computed(() => {
  if (!userStore.roles) return ''
  return userStore.roles.split(',').map(r => roleMap[r.trim()] || r.trim()).join('、')
})

const form = reactive({
  username: '',
  realName: '',
  gender: '',
  phone: '',
  email: '',
  grade: '',
  className: '',
  orgName: ''
})

const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirm = (rule, value, callback) => {
  if (value !== pwdForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }]
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
}

async function loadProfile() {
  try {
    const res = await getProfile()
    console.log('[PROFILE] GET response:', res)
    form.username = res.username
    form.realName = res.realName
    form.gender = res.gender || ''
    form.phone = res.phone || ''
    form.email = res.email || ''
    form.grade = res.grade || ''
    form.className = res.className || ''
    form.orgName = res.orgName || ''
  } catch (e) {
    console.error('[PROFILE] GET error:', e)
    ElMessage.error('获取用户信息失败')
  }
}

async function handleUpdate() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  console.log('[PROFILE] Sending update data:', JSON.parse(JSON.stringify(form)))
  try {
    const result = await updateProfile(form)
    console.log('[PROFILE] Update response:', result)
    ElMessage.success('信息修改成功')
    // 更新 store 中的实时名称
    userStore.userInfo.realName = form.realName
    localStorage.setItem('userInfo', JSON.stringify(userStore.userInfo))
  } catch (e) {
    console.error('[PROFILE] Update error:', e)
    ElMessage.error('修改失败')
  }
}

async function handleChangePassword() {
  const valid = await pwdFormRef.value.validate().catch(() => false)
  if (!valid) return

  const pwdPayload = { oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword }
  console.log('[PROFILE] Sending password change payload:', pwdPayload)
  try {
    const result = await changePassword(pwdPayload)
    console.log('[PROFILE] Password change response:', result)
    ElMessage.success('密码修改成功，请重新登录')
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirmPassword = ''
    setTimeout(() => userStore.logout(), 1500)
  } catch (e) {
    console.error('[PROFILE] Password change error:', e)
    ElMessage.error('密码修改失败')
  }
}

onMounted(() => {
  loadProfile()
})
</script>

<style scoped>
.profile-container {
  max-width: 700px;
}

.el-card {
  width: 100%;
}
</style>
