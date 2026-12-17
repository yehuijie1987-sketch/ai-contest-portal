<template>
  <section v-loading="loading" class="registration">
    <h1 class="p-display">赛事报名</h1>
    <div v-if="info" class="p-card">
      <h2>{{ info.schoolName }} · {{ info.contestName }}</h2>
      <el-alert :type="active ? 'success' : 'info'" :title="message" :closable="false" show-icon />
      <el-form v-if="entry || editable" label-position="top" @submit.native.prevent="save">
        <el-form-item v-for="field in fields" :key="field.key" :label="field.label" :required="editable && field.required">
          <el-input v-if="editable" v-model="form[field.key]" :maxlength="field.limit" :placeholder="field.required ? '必填' : '选填'" />
          <span v-else>{{ form[field.key] || '未填写' }}</span>
        </el-form-item>
        <el-button v-if="editable" type="primary" native-type="submit" :loading="busy">{{ active ? '更新报名信息' : '确认报名' }}</el-button>
      </el-form>
      <div class="links">
        <router-link v-if="active && info.submitOpen" class="p-btn p-btn-sm" to="/portal/submit">去投稿</router-link>
        <router-link to="/portal/progress">查看赛程</router-link>
        <el-button v-if="active" type="text" :disabled="busy" @click="quit">退赛</el-button>
      </div>
    </div>
    <el-button v-else-if="!loading" @click="load">重新加载</el-button>
  </section>
</template>

<script>
import { myConfirm, saveConfirm, quitContest, registrationInfo } from '@/api/contest/portal'

export default {
  name: 'PortalRegistration',
  data() {
    return {
      info: null, entry: null, loading: false, busy: false,
      fields: [
        { key: 'realName', label: '真实姓名', required: true, limit: 64 },
        { key: 'studentNo', label: '学号 / 工号', required: true, limit: 32 },
        { key: 'college', label: '学院', limit: 128 },
        { key: 'phone', label: '手机号', limit: 20 }
      ],
      form: { realName: '', studentNo: '', college: '', phone: '' }
    }
  },
  computed: {
    active() { return this.entry && this.entry.confirmStatus === '0' },
    editable() { return this.info.open && (!this.entry || (this.active && this.entry.source !== 'import')) },
    message() {
      if (this.active) return this.entry.source === 'import' ? '已由管理员导入，无需重复报名。信息有误请联系管理员。' : '已报名，可在投稿期内提交作品。'
      if (this.entry) return '已退赛，如需重新报名请联系管理员。'
      if (this.info.mode === 'import') return '本场仅接受名单导入。当前账号不在名单内，请核对登录账号或联系管理员。'
      if (!this.info.open) return '当前不在自主报名时段，请查看赛程。'
      return '请核对姓名和学号。确认后即完成报名。'
    }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try {
        const [info, entry] = await Promise.all([registrationInfo(), myConfirm()])
        this.info = info.data
        this.entry = entry.data || null
        this.fields.forEach(f => { this.form[f.key] = (this.entry && this.entry[f.key]) || '' })
      } finally { this.loading = false }
    },
    async save() {
      if (!this.editable || this.busy) return
      if (!this.form.realName.trim() || !this.form.studentNo.trim()) return this.$message.warning('请填写真实姓名和学号 / 工号')
      this.busy = true
      try {
        const response = await saveConfirm(this.form)
        this.$message.success(this.active ? '报名信息已更新' : '报名成功')
        this.entry = response.data
      } finally { this.busy = false }
    },
    async quit() {
      const ok = await this.$confirm('退赛后不能投稿或投票，无法自行恢复。确定退赛？', '退赛确认', { type: 'warning' }).catch(() => false)
      if (!ok) return
      this.busy = true
      try { await quitContest(); await this.load() } finally { this.busy = false }
    }
  }
}
</script>

<style scoped>
.registration { max-width: 720px; margin: auto; }
h1 { font-size: 30px; }
h2 { margin: 0 0 20px; font-size: 20px; }
.el-form { margin-top: 20px; }
.el-form-item { margin-bottom: 12px; }
.links { display: flex; align-items: center; flex-wrap: wrap; gap: 20px; margin-top: 24px; }
.links a:not(.p-btn) { color: var(--ink); }
.links .el-button { margin-left: auto; color: var(--danger); }
@media (max-width: 600px) { .p-card { padding: 18px; } }
</style>
