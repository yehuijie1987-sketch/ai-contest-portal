<template>
  <div class="account-security">
    <div class="page-head p-reveal">
      <p class="p-eyebrow">ACCOUNT SECURITY · 账号安全</p>
      <h1 class="p-display">{{ initial ? '首次登录请修改密码' : '修改登录密码' }}</h1>
      <p class="page-desc">{{ initial ? '这是账号安全必需步骤，修改完成后才能使用团队、投稿和评审功能。' : '为保护团队作品、评审任务和个人信息，请定期更新密码。' }}</p>
    </div>

    <div class="p-card security-card p-reveal p-d1">
      <div class="p-section-head"><h2>账号安全</h2></div>
      <el-form ref="form" :model="form" :rules="rules" label-position="top" @submit.native.prevent>
        <el-form-item label="当前密码" prop="oldPassword">
          <el-input v-model="form.oldPassword" type="password" show-password autocomplete="current-password" placeholder="请输入当前使用的密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="form.newPassword" type="password" show-password autocomplete="new-password" placeholder="6至20个字符，不包含特殊限制字符" />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" show-password autocomplete="new-password" placeholder="请再次输入新密码" @keyup.enter.native="submit" />
        </el-form-item>
        <div class="security-actions">
          <el-button type="primary" :loading="submitting" @click="submit">确认修改</el-button>
          <router-link :to="backPath" class="p-btn p-btn-ghost">返回</router-link>
        </div>
      </el-form>
      <p class="security-note">修改成功后需要退出当前会话，并使用新密码重新登录。</p>
    </div>
  </div>
</template>

<script>
import { updateUserPwd } from '@/api/system/user'
import store from '@/store'

export default {
  name: 'PortalAccountSecurity',
  data() {
    const equalToPassword = (rule, value, callback) => {
      if (this.form.newPassword !== value) callback(new Error('两次输入的新密码不一致'))
      else callback()
    }
    return {
      submitting: false,
      form: { oldPassword: '', newPassword: '', confirmPassword: '' },
      rules: {
        oldPassword: [{ required: true, message: '当前密码不能为空', trigger: 'blur' }],
        newPassword: [
          { required: true, message: '新密码不能为空', trigger: 'blur' },
          { min: 6, max: 20, message: '长度在6到20个字符', trigger: 'blur' },
          { pattern: /^[^<>"'|\\]+$/, message: '不能包含非法字符：< > " \' \\ |', trigger: 'blur' }
        ],
        confirmPassword: [
          { required: true, message: '请再次输入新密码', trigger: 'blur' },
          { validator: equalToPassword, trigger: 'blur' }
        ]
      }
    }
  },
  computed: {
    initial() {
      return this.$route.query.initial === '1'
    },
    isExpert() {
      return (store.getters.roles || []).includes('expert')
    },
    backPath() {
      return this.isExpert ? '/portal/review' : '/portal/my-info'
    },
    returnPath() {
      return this.isExpert ? '/portal/review' : '/portal/home'
    }
  },
  methods: {
    submit() {
      if (this.submitting) return
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.submitting = true
        const returnPath = this.returnPath
        const loginQuery = { ...this.$route.query, redirect: returnPath }
        updateUserPwd(this.form.oldPassword, this.form.newPassword).then(() => {
          this.$modal.msgSuccess('密码修改成功，请使用新密码重新登录')
          return store.dispatch('LogOut').catch(() => store.dispatch('FedLogOut'))
        }).then(() => {
          this.$router.replace({ path: '/login', query: loginQuery }).catch(() => {})
        }).finally(() => {
          this.submitting = false
        })
      })
    }
  }
}
</script>

<style scoped>
.account-security { max-width: 720px; margin: 0 auto; }
.page-head { margin-bottom: var(--sp-5); }
.page-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0 0 var(--sp-3); }
.page-desc { color: var(--text-2); line-height: 1.7; margin: 0; }
.security-card { padding: var(--sp-6); }
.security-actions { display: flex; align-items: center; gap: 12px; margin-top: var(--sp-4); }
.security-note { margin: var(--sp-4) 0 0; color: var(--text-3); font-size: 13px; line-height: 1.6; }
@media (max-width: 640px) { .security-card { padding: var(--sp-4); } .page-head h1 { font-size: 28px; } }
</style>
