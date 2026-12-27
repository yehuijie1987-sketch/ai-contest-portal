<template>
  <div>
    <section v-if="active" class="p-card">
      <div class="bar">
        <strong>{{ leader ? '我是队长' : '我是队员' }} · {{ ready ? '已报名' : '待组队完成' }}</strong>
        <el-button type="text" @click="download">下载报名表</el-button>
      </div>
      <team-sheet :form="roster.form" />
      <p v-if="team.locked">作品已提交，队伍信息已锁定。如需更正请联系管理员。</p>
      <p v-else-if="!leader">队长已为你统一报名，无需再次报名。成员调整请联系队长。</p>
      <p v-else-if="!allowed">本场由管理员维护名单。如需更改，请联系赛事管理员。</p>
      <p v-else-if="approval">名单变更须经管理员审核，审核通过前保留现有报名。</p>
      <div class="bar">
        <el-button v-if="canEdit && !editing && !pending" type="primary" @click="start(false)">{{ approval ? '申请变更' : '修改队伍信息' }}</el-button>
        <router-link v-if="ready" to="/portal/my-works">前往作品投稿 →</router-link>
      </div>
      <div v-if="!leader && entry.source==='self' && info.open">
        <el-button type="text" @click="personal=!personal">修改本人联系方式</el-button>
        <div v-if="personal" class="grid">
          <label>学院<el-input v-model.trim="contact.college" :disabled="policy.sameCollege" maxlength="128" /></label>
          <label>手机<el-input v-model.trim="contact.phone" maxlength="20" /></label>
          <el-button @click="saveContact">保存个人信息</el-button>
        </div>
      </div>
    </section>
    <section v-if="application && (!active || leader)" class="p-card">
      <div class="bar"><b>{{ pending ? '申请待审核' : application.state==='returned' ? '申请已退回' : '已保存草稿' }}</b>
        <el-button v-if="pending" @click="withdraw">撤回申请</el-button>
        <el-button v-else-if="canEdit && !editing && !stale" @click="start(true)">继续填写</el-button>
      </div>
      <p v-if="application.note">{{ application.note }}</p>
      <p v-if="stale">原队伍已变更，请基于当前名单重新填写。</p>
      <team-sheet v-if="!editing" :form="application.form" />
    </section>
    <el-alert v-if="!active && !canEdit && !pending" :closable="false" :title="reason" />
    <template v-if="editing && canEdit && !pending">
      <section class="p-card">
        <h2>01　队伍信息</h2>
        <p>队长填写全队资料。队员无需重复报名，作品请到「作品投稿」单独提交。</p>
        <div class="grid">
          <label>队伍名称 *<el-input v-model.trim="form.teamName" maxlength="80" /></label>
          <label>所属学院<el-input v-model.trim="form.college" maxlength="128" /></label>
          <label>意向赛道<el-select v-model="form.track" clearable placeholder="以作品投稿时为准"><el-option v-for="(n,k) in tracks" :key="k" :label="k+' · '+n" :value="k" /></el-select></label>
          <label>团队简介<el-input v-model.trim="form.intro" maxlength="500" placeholder="选填" /></label>
        </div>
      </section>
      <section class="p-card">
        <h2>02　参赛成员 · {{ form.members.length }} 人</h2>
        <p>每队 {{ info.teamMin }} 至 {{ info.teamMax }} 人（含队长）。{{ policy.sameCollege ? '全员须与队伍所属学院一致。' : '' }}已有账号须由管理员核验。{{ policy.existingOnly ? '每名队员须提供已有账号。' : '未注册的队员请留空账号，系统将为新账号生成随机初始密码，由管理员在报名管理中一次性导出并分发；首次登录须修改密码。' }}</p>
        <p>忘记密码或无法登录时，请联系赛事运营人员或学校管理员，提供姓名、学号/工号及所属队伍，核验身份后协助处理。新建账号的初始密码遗失时，可由管理员重新生成新密码，再一次性导出；已导出的原密码不能重复查看。</p>
        <div v-for="(m,i) in form.members" :key="i" class="person">
          <div class="bar"><strong>{{ i ? '队员 '+i : '队长 · 本人' }}</strong>
            <el-button v-if="i" type="text" @click="form.members.splice(i,1)">移除</el-button>
          </div>
          <div class="grid">
            <label>姓名 *<el-input v-model.trim="m.realName" maxlength="64" /></label>
            <label>学号 / 工号 *<el-input v-model.trim="m.studentNo" maxlength="32" /></label>
            <label>学院<el-input v-model.trim="m.college" maxlength="128" /></label>
            <label>专业班级<el-input v-model.trim="m.className" maxlength="100" /></label>
            <label>手机号<el-input v-model.trim="m.phone" maxlength="20" /></label>
            <label>电子邮箱<el-input v-model.trim="m.email" maxlength="128" /></label>
            <label v-if="i && !m.userId">已有登录账号<el-input v-model.trim="m.userName" maxlength="30" placeholder="请勿填写密码" /></label>
          </div>
        </div>
        <el-button v-if="form.members.length<info.teamMax" icon="el-icon-plus" @click="form.members.push(person())">添加队员</el-button>
      </section>
      <section class="p-card">
        <h2>03　指导教师{{ policy.advisorRequired ? ' *' : '（选填）' }}</h2>
        <div v-for="(a,i) in form.advisors" :key="i" class="grid">
          <label>教师姓名 *<el-input v-model.trim="a.name" maxlength="64" /></label>
          <label>单位<el-input v-model.trim="a.unit" maxlength="128" /></label>
          <label>联系电话<el-input v-model.trim="a.phone" maxlength="20" /></label>
          <el-button type="text" @click="form.advisors.splice(i,1)">移除教师</el-button>
        </div>
        <el-button v-if="form.advisors.length<policy.advisorMax" icon="el-icon-plus" @click="form.advisors.push({name:'',unit:'',phone:''})">添加指导教师</el-button>
      </section>
      <p>修改已登记姓名、学号或关联已有账号需核验。提交后将以本表为准，请确认已取得成员同意。</p>
      <div class="bar">
        <el-button v-if="active || application" @click="editing=false">取消</el-button>
        <el-button :loading="busy" @click="save(true)">保存草稿</el-button>
        <el-button @click="preview=true">预览报名表</el-button>
        <el-button type="primary" :loading="busy" @click="submit">{{ active ? '提交变更' : '提交报名' }}</el-button>
      </div>
      <el-dialog title="报名表预览" :visible.sync="preview" width="min(92vw,620px)" append-to-body><team-sheet :form="form" /></el-dialog>
    </template>
    <div v-if="active && leader && entry.source==='self' && info.open && !team.locked && !editing && !pending" class="bar">
      <el-dropdown v-if="team.members.length>1" trigger="click" @command="m=>$emit('action','transfer',m,'转让队长给')">
        <el-button type="text">转让队长</el-button>
        <el-dropdown-menu slot="dropdown"><el-dropdown-item v-for="m in team.members.filter(x=>x.userId!==entry.userId)" :key="m.userId" :command="m">{{ m.realName }}</el-dropdown-item></el-dropdown-menu>
      </el-dropdown>
      <el-button type="text" @click="$emit('action','quit',entry,'整队退赛后无法自行恢复，确认退赛？队长')">整队退赛</el-button>
    </div>
  </div>
</template>
<script>
import request from '@/utils/request'
import { trackOptions } from '@/api/contest/review'
import TeamSheet from './TeamSheet'
const url = '/portal/user/roster'
export default {
  components: { TeamSheet },
  mixins: [trackOptions],
  props: ['info', 'entry', 'team', 'roster', 'ready'],
  data() { return { form: null, editing: false, preview: false, personal: false, contact: {}, busy: false } },
  computed: {
    policy() { return this.roster.policy },
    application() { return this.roster.application },
    pending() { return this.application && this.application.state === 'pending' },
    stale() { return this.active && this.application && this.application.form.version !== this.roster.form.version },
    active() { return !!this.roster.form },
    leader() { return this.active && this.entry.userId === this.entry.leaderId },
    allowed() { return this.entry.source === 'import' ? this.policy.importEdit : this.info.mode !== 'import' },
    approval() { return !this.roster.inPeriod || this.policy.freezeAfterSubmit },
    canEdit() {
      if (!this.$store.getters.roles.includes('team')) return false
      return this.active ? this.leader && !this.team.locked && this.allowed : !this.entry && this.info.open
    },
    reason() {
      if (this.entry) return '已退赛，请联系管理员。'
      if (!this.$store.getters.roles.includes('team')) return '请使用学生账号报名。'
      return this.info.mode === 'import' ? '本场仅接受名单导入，请联系管理员。' : '当前不在自主报名时段。'
    }
  },
  created() {
    if (this.entry) this.contact = { college: this.entry.college, phone: this.entry.phone }
    if (!this.active && this.canEdit && !this.pending) this.start(!!this.application)
  },
  methods: {
    person() { return { realName:'', studentNo:'', college:this.form ? this.form.college : '', className:'', email:'', phone:'', userName:'' } },
    start(resume) {
      this.form = JSON.parse(JSON.stringify((resume ? this.application.form : this.roster.form) ||
        { teamName:'', intro:'', college:'', track:'', members:[this.person()], advisors:[] }))
      this.editing = true
    },
    async save(draft) {
      this.busy=true
      try {
        const r=await request({ url, method:'post', params:{ draft }, data:this.form, headers:{ repeatSubmit:false } })
        this.$message.success({ draft:'草稿已保存', pending:'申请已提交，请等待审核', accepted:'队伍报名信息已保存' }[r.state])
        this.$emit('reload')
      } finally { this.busy=false }
    },
    async submit() {
      if (!this.form.teamName || this.form.members.some(m=>!m.realName || !m.studentNo)) return this.$message.warning('请填写队伍名称及全员姓名、学号')
      if (!await this.$confirm('请核对成员名单，确认提交整队资料？','确认提交').catch(()=>false)) return
      await this.save(false)
    },
    async withdraw() {
      await request({url:url+'/withdraw',method:'post'})
      this.$emit('reload')
    },
    async saveContact() {
      await request({url:'/portal/user/team/contact',method:'put',data:this.contact})
      this.$emit('reload')
    },
    download() {
      const f=this.roster.form
      const lines=[this.info.contestName, f.teamName, f.college, f.track, f.intro,
        ...f.members.map((m,i)=>[i?'队员':'队长',m.realName,m.studentNo,m.college,m.className,m.phone,m.email].filter(Boolean).join('　')),
        ...f.advisors.map(a=>['指导教师',a.name,a.unit,a.phone].join('　'))]
      const a=document.createElement('a')
      a.href=URL.createObjectURL(new Blob([lines.join('\n')],{type:'text/plain;charset=utf-8'}))
      a.download=f.teamName+'-报名表.txt'
      a.click()
      setTimeout(()=>URL.revokeObjectURL(a.href),1000)
    }
  }
}
</script>
<style scoped>
.p-card { padding: 24px; margin-bottom: 18px; }
.bar { display:flex; align-items:center; flex-wrap:wrap; justify-content:space-between; gap:10px; margin:10px 0; }
.bar .el-button { margin:0; }
.grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(min(245px,100%),1fr)); align-items:end; gap:14px; margin:14px 0 20px; }
label { font-size:14px; font-weight:500; line-height:2; }
.el-select { display:block; }
h2 { font-size:19px; margin:0 0 14px; }
p { font-size:14px; color:var(--text-2); line-height:1.7; }
.person { border-top:1px solid var(--line); padding-top:4px; }
a { color:#a73b0b; font-weight:600; }
@media(max-width:600px){.p-card{padding:16px}}
</style>
