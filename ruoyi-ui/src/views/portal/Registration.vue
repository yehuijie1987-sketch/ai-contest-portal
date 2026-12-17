<template>
  <section v-loading="loading" class="registration">
    <p class="p-eyebrow">{{ info.schoolName }} · {{ info.contestName }}</p>
    <h1 class="p-display">{{ active ? entry.teamName : '团队报名' }}</h1>
    <template v-if="active && team.members">
      <div class="p-card overview">
        <div class="line">
          <strong>TEAM {{ entry.teamId }} · {{ leader ? '我是队长' : '我是队员' }}</strong>
          <el-tag :type="ready ? 'success' : 'warning'">{{ ready ? '报名成功' : '待组队完成' }}</el-tag>
        </div>
        <p>已加入 {{ team.members.length }} 人 · 待确认 {{ team.pending }} 人 · 每队 {{ info.teamMin }} 至 {{ info.teamMax }} 人</p>
        <p v-if="!ready">全员确认且人数符合要求后可正式提交作品。</p>
        <p v-if="entry.source === 'import'">学校已导入本队，名单变更请联系管理员。</p>
        <div class="line">
          <router-link class="p-btn p-btn-sm" to="/portal/my-works">团队作品 · {{ team.works.length }}</router-link>
          <router-link to="/portal/progress">查看赛程 →</router-link>
        </div>
      </div>
      <div class="p-card">
        <div class="line"><h2>团队成员</h2><el-button v-if="manage" type="text" @click="rename">修改队名</el-button></div>
        <div v-for="m in team.members" :key="m.userId" class="line member">
          <span>{{ m.realName }} · {{ m.userId === entry.leaderId ? '队长' : '队员' }}</span>
          <span v-if="manage && m.userId !== entry.userId">
            <el-button type="text" @click="ask('transfer',m,'转让队长给')">转让队长</el-button>
            <el-button type="text" @click="ask('remove',m,'移除')">移除</el-button>
          </span>
          <span v-else>已确认</span>
        </div>
        <div v-for="m in team.invites" :key="m.token" class="member">
          <div class="line"><span>{{ m.realName }} · 待确认</span>
            <span><el-button type="text" @click="copy(m)">复制邀请链接</el-button>
            <el-button v-if="manage" type="text" @click="change('cancel',{invite:m.token})">取消</el-button></span>
          </div>
        </div>
        <template v-if="manage && team.members.length+team.pending < info.teamMax">
          <p>请将专属链接私发给本人，队员用自己的账号登录并确认加入。</p>
          <div class="line invite">
            <el-input v-model.trim="person.realName" placeholder="队员姓名" maxlength="64" />
            <el-input v-model.trim="person.studentNo" placeholder="学号 / 工号" maxlength="32" />
            <el-button type="primary" :loading="busy" @click="change('invite',person)">生成邀请</el-button>
          </div>
        </template>
      </div>
      <div class="p-card">
        <h2>团队作品</h2>
        <div v-for="w in team.works" :key="w.projectId" class="line member">
          <strong>{{ w.projectName }}</strong><router-link to="/portal/my-works">{{ ['draft','rejected'].includes(w.status) ? '查看草稿' : '查看进度' }} →</router-link>
        </div>
        <p v-if="!team.works.length">还没有作品。{{ info.memberEdit ? '全队可协作编辑草稿，由队长正式提交。' : '仅队长可编辑和提交。' }}</p>
        <router-link v-if="team.works.length < info.workMax && (leader || info.memberEdit)" class="p-btn p-btn-sm" to="/portal/submit">新建作品</router-link>
        <p v-for="log in team.recent" :key="log.log_id">{{ log.oper_name }} · {{ log.detail }} · {{ parseTime(log.oper_time) }}</p>
      </div>
      <el-collapse class="p-card">
        <el-collapse-item title="我的报名资料">
          <p>{{ entry.realName }} · {{ entry.studentNo }}</p>
          <el-form v-if="info.open && entry.source === 'self'" label-position="top" @submit.native.prevent="contact">
            <el-form-item label="学院"><el-input v-model.trim="entry.college" maxlength="128" /></el-form-item>
            <el-form-item label="手机"><el-input v-model.trim="entry.phone" maxlength="20" /></el-form-item>
            <el-button native-type="submit">更新联系方式</el-button>
          </el-form>
          <p v-else>{{ entry.college }} {{ entry.phone }}</p>
        </el-collapse-item>
      </el-collapse>
      <el-button v-if="manage" type="text" @click="ask('quit',entry,'确认整队退赛，无法自行恢复。队长')">整队退赛</el-button>
    </template>
    <div v-else-if="info.mode && !loading" class="p-card">
      <el-alert v-if="entry || !info.open" :closable="false" :title="entry ? '已退赛，请联系管理员。' : info.mode === 'import' ? '本场仅接受学校名单导入，请核对登录账号。' : '当前不在自主报名时段。'" />
      <template v-else>
        <el-radio-group v-model="joining">
          <el-radio-button :label="false">我是队长，创建团队</el-radio-button>
          <el-radio-button :label="true">加入团队</el-radio-button>
        </el-radio-group>
        <p>{{ joining ? '请输入队长发给你的专属邀请链接，并核对本人姓名与学号。' : '每队 ' + info.teamMin + ' 至 ' + info.teamMax + ' 人。创建后可邀请队员。' }}</p>
        <el-alert v-if="joining && target" :title="'即将加入 · ' + target" type="info" :closable="false" />
        <el-form label-position="top" @submit.native.prevent="save">
          <el-form-item v-if="joining" label="邀请链接或邀请码" required><el-input v-model.trim="invite" /></el-form-item>
          <el-form-item v-else label="团队名称" required><el-input v-model.trim="form.teamName" maxlength="80" /></el-form-item>
          <el-form-item label="本人姓名" required><el-input v-model.trim="form.realName" maxlength="64" /></el-form-item>
          <el-form-item label="学号 / 工号" required><el-input v-model.trim="form.studentNo" maxlength="32" /></el-form-item>
          <el-form-item label="学院"><el-input v-model.trim="form.college" maxlength="128" /></el-form-item>
          <el-form-item label="手机"><el-input v-model.trim="form.phone" maxlength="20" /></el-form-item>
          <el-button type="primary" native-type="submit" :loading="busy">{{ joining ? '确认加入' : '创建团队' }}</el-button>
        </el-form>
      </template>
    </div>
  </section>
</template>

<script>
import { myConfirm, saveConfirm, registrationInfo } from '@/api/contest/portal'
import request, { eventQuery } from '@/utils/request'

const url = '/portal/user/team'
export default {
  name: 'PortalRegistration',
  data() {
    return {
      info: {}, entry: null, team: {}, loading: false, busy: false,
      target: '', joining: !!this.$route.query.invite, invite: this.$route.query.invite || '',
      form: { teamName: '', realName: '', studentNo: '', college: '', phone: '' },
      person: { realName: '', studentNo: '' }
    }
  },
  computed: {
    active() { return this.entry && this.entry.confirmStatus === '0' },
    leader() { return this.entry.userId === this.entry.leaderId },
    ready() { return !this.team.pending && this.team.members.length >= this.info.teamMin && this.team.members.length <= this.info.teamMax },
    manage() { return this.leader && this.info.open && this.entry.source === 'self' && this.team.works.every(w => ['draft', 'rejected'].includes(w.status)) }
  },
  watch: {
    invite() { this.target = '' }
  },
  async created() {
    await this.load()
    if (this.joining && !this.entry && this.info.open) await this.preview()
  },
  methods: {
    async load() {
      this.loading = true
      try {
        const [info, entry, team] = await Promise.all([registrationInfo(), myConfirm(), request({ url })])
        this.info = info.data
        this.team = team.data
        this.entry = entry.data
      } finally { this.loading = false }
    },
    async preview() {
      const invite = this.invite.split('invite=').pop().split('&')[0]
      const result = await request({ url: url + '/preview', method: 'post', data: { invite } })
      if (this.invite.includes(invite)) this.target = result.data
    },
    async save() {
      const invite = this.joining ? this.invite.split('invite=').pop().split('&')[0] : ''
      if (this.joining && !/^[a-f0-9]{32}$/.test(invite)) return this.$message.warning('请填写有效邀请链接')
      if (this.joining && !this.target) {
        await this.preview()
        return this.$message.info('请核对团队名称后再次确认')
      }
      this.busy = true
      try {
        await saveConfirm({ ...this.form, invite })
        if (this.joining) this.$router.replace({ path: '/portal/registration', query: eventQuery })
        await this.load()
      } finally { this.busy = false }
    },
    async contact() {
      const { college, phone } = this.entry
      await request({ url: url + '/contact', method: 'put', data: { college, phone } })
      this.$message.success('联系方式已更新')
    },
    async copy(m) {
      const link = location.origin + '/portal/registration?' + new URLSearchParams({ ...eventQuery, invite: m.token })
      try { await navigator.clipboard.writeText(link); this.$message.success('邀请链接已复制') }
      catch (e) { this.$prompt('请复制下方链接', '专属邀请', { inputValue: link }).catch(() => {}) }
    },
    rename() {
      this.$prompt('团队名称', '修改队名', { inputValue: this.entry.teamName }).then(({ value }) => this.change('rename', { teamName: value })).catch(() => {})
    },
    ask(action, m, text) {
      this.$confirm(text + '「' + m.realName + '」？', '团队变更').then(() => this.change(action, { userId: m.userId })).catch(() => {})
    },
    async change(action, data) {
      this.busy = true
      try {
        await request({ url: url + '/' + action, method: 'post', data })
        this.person = { realName: '', studentNo: '' }
        await this.load()
      } finally { this.busy = false }
    }
  }
}
</script>

<style scoped>
.registration { max-width: 760px; margin: auto; overflow-wrap: anywhere; }
h1 { font-size: 32px; margin: 10px 0 24px; }
h2 { margin: 0; font-size: 19px; }
.p-card { padding: 26px; margin-bottom: 18px; }
.overview { background: linear-gradient(115deg,#fff1de,#fffdfa); }
.line { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 10px; }
.member { border-top: 1px solid var(--line); margin-top: 14px; padding-top: 14px; }
.invite .el-input { flex: 1 1 140px; }
p:not(.p-eyebrow) { color: var(--text-2); font-size: 14px; line-height: 1.65; }
a:not(.p-btn) { color: var(--ink); }
.el-form-item { margin-bottom: 12px; }
@media(max-width:600px) { .p-card { padding: 16px; } .registration >>> .el-radio-button__inner { padding: 12px 9px; } }
</style>
