<template>
  <div class="app-container registration">
    <div class="bar">
      <h2>报名管理</h2>
      <el-select v-if="info.events" :value="eventKey(info)" filterable @change="switchEvent">
        <el-option v-for="e in info.events" :key="eventKey(e)" :label="e.schoolCode + ' · ' + e.contestName" :value="eventKey(e)" />
      </el-select>
      <a v-if="info.mode" :href="'/portal/registration?' + eventKey(info)" target="_blank" rel="noopener">打开学生报名页 ↗</a>
    </div>
    <el-card v-if="info.mode" shadow="never">
      <div class="bar">
        <strong>报名方式</strong>
        <el-radio-group v-model="mode" :disabled="busy || !$auth.hasPermi('contest:registration:edit')">
          <el-radio-button v-for="m in modes" :key="m.value" :label="m.value">{{ m.label }}</el-radio-button>
        </el-radio-group>
        <el-button v-hasPermi="['contest:registration:edit']" type="primary" :disabled="mode === info.mode || busy" @click="saveMode">保存方式</el-button>
      </div>
      <p>{{ info.mode === 'import' ? '仅由学校导入新队伍。' : info.open ? '自主报名已开放。' : '自主报名未开放，请在赛程管理中设置报名确认时段。' }}
        切换方式保留已有报名记录。</p>
      <div class="bar counts">
        <span>在赛团队 <b>{{ info.teams }}</b> 支</span><span>累计报名 <b>{{ info.total }}</b></span><span>在队人数 <b>{{ info.active }}</b></span>
        <span>自主报名 {{ info.total - info.imported }}</span><span>名单导入 {{ info.imported }}</span>
        <span>已退赛 {{ info.total - info.active }}</span>
      </div>
    </el-card>
      <div v-hasPermi="['contest:registration:edit']" class="bar tools">
        每队 <el-input-number v-model="rules.min" :min="1" :max="50" size="mini" /> 至
        <el-input-number v-model="rules.max" :min="1" :max="50" size="mini" /> 人
        作品上限 <el-input-number v-model="rules.works" :min="1" :max="50" size="mini" />
        <el-checkbox v-model="rules.edit" :true-label="1" :false-label="0">队员可编辑草稿</el-checkbox>
        <template v-if="rules.policy">
          <el-divider>队伍报名规则</el-divider>
          <el-radio-group v-model="rules.policy.invitation" size="small">
            <el-radio-button :label="false">队长统一填报</el-radio-button>
            <el-radio-button :label="true">邀请队员确认</el-radio-button>
          </el-radio-group>
          <el-checkbox v-model="rules.policy.importEdit">允许队长维护导入队伍</el-checkbox>
          <div v-if="!rules.policy.invitation || rules.policy.importEdit" class="bar">
            <span>统一填报</span>
            <el-checkbox v-model="rules.policy.review">报名需审核</el-checkbox>
            <el-checkbox v-model="rules.policy.freezeAfterSubmit">报名后变更须审核</el-checkbox>
            <el-checkbox v-model="rules.policy.sameCollege">限同学院</el-checkbox>
            <el-checkbox v-model="rules.policy.existingOnly">仅关联已有学生账号</el-checkbox>
            <el-checkbox v-model="rules.policy.advisorRequired">指导教师必填</el-checkbox>
            教师上限 <el-input-number v-model="rules.policy.advisorMax" :min="1" :max="10" size="mini" />
          </div>
        </template>
        <el-button type="primary" @click="reviewList">报名审核与记录</el-button>
        <el-button @click="saveRules">保存团队规则</el-button>
      </div>
      <el-tabs v-model="tab" @tab-click="resetTab">
        <el-tab-pane label="团队管理" name="teams" />
        <el-tab-pane label="成员管理" name="list" />
        <el-tab-pane label="导入管理" name="import" />
      </el-tabs>
    <el-collapse v-if="tab === 'import'">
      <el-collapse-item title="最近 20 次导入记录">
        <el-table :data="history">
          <el-table-column label="时间" prop="importTime" />
          <el-table-column label="操作人" prop="operatorName" />
          <el-table-column label="成功人数" prop="imported" />
          <el-table-column label="新建账号" prop="created" />
          <el-table-column label="失败组数" prop="failed" />
        </el-table>
      </el-collapse-item>
    </el-collapse>
    <div class="bar tools">
      <el-input v-model.trim="query.keyword"  :placeholder="tab === 'teams' ? '团队名称或队长' : '团队、姓名、学号或账号'" clearable @clear="search" @keyup.enter.native="search" />
      <el-select v-model="query.source" clearable placeholder="报名来源" @change="search">
        <el-option label="自主报名" value="self" /><el-option label="名单导入" value="import" />
      </el-select>
      <el-select v-model="query.status" clearable placeholder="报名状态" @change="search">
        <el-option label="已报名" value="0" /><el-option label="已退赛" value="1" />
      </el-select>
      <el-button icon="el-icon-search" @click="search">查询</el-button>
      <el-button v-hasPermi="['contest:registration:import']" type="primary" icon="el-icon-upload2"
        :disabled="!info.mode || info.mode === 'self' || busy" @click="openImport">导入名单</el-button>
      <el-button v-hasPermi="['contest:registration:export']" icon="el-icon-download" @click="exportRows">导出名单</el-button>
      <el-button v-hasPermi="['contest:registration:export']" type="warning" icon="el-icon-key" :disabled="!info.pendingCredentials" @click="exportCredentials">
        导出初始密码（{{ info.pendingCredentials || 0 }}）
      </el-button>
    </div>
    <el-table v-if="tab === 'teams'" key="teams" v-loading="loading" :data="rows">
      <el-table-column label="团队名称" prop="teamName" min-width="140" />
      <el-table-column label="队长" prop="leader" />
      <el-table-column label="在册人数" prop="size" />
      <el-table-column label="待确认"><template slot-scope="s">{{ s.row.pending }}
        <el-button v-if="s.row.pending" v-hasPermi="['contest:registration:edit']" type="text" @click="manage(s.row,'clear','取消全部邀请')">清理</el-button>
      </template></el-table-column>
      <el-table-column label="作品数" prop="works" />
      <el-table-column label="报名状态"><template slot-scope="s">{{ s.row.status === '1' ? '已退赛' : s.row.pending || s.row.size &lt; info.teamMin || s.row.size &gt; info.teamMax ? '待组队完成' : '已报名' }}</template></el-table-column>
      <el-table-column label="操作" min-width="205"><template slot-scope="s">
        <el-button type="text" @click="members(s.row)">成员</el-button>
        <el-button v-if="s.row.status === '0' && info.mode !== 'self'" v-hasPermi="['contest:registration:import']" type="text" @click="extra = { ...s.row, realName: '', studentNo: '', userName: '' }; adding=true">补录</el-button>　
        <span v-if="s.row.status === '0'" v-hasPermi="['contest:registration:edit']">
          <el-button type="text" @click="manage(s.row,'rename','修改队名')">改名</el-button>
          <el-button type="text" @click="manage(s.row,'quit','整队退赛')">退赛</el-button>
        </span>
      </template></el-table-column>
    </el-table>
    <el-table v-else key="members" v-loading="loading" :data="rows" empty-text="暂无匹配的报名记录">
      <el-table-column label="团队名称" prop="teamName" min-width="140" />
      <el-table-column label="角色" width="78"><template slot-scope="s">{{ s.row.leaderId === s.row.userId ? '队长' : '队员' }}</template></el-table-column>
      <el-table-column label="姓名" prop="realName" min-width="105" />
      <el-table-column label="学号 / 工号" prop="studentNo" min-width="125" />
      <el-table-column label="登录账号" min-width="200"><template slot-scope="s">
        {{ s.row.userName }}
        <template v-if="canRegenerate(s.row)">
          <el-button v-hasPermi="['contest:registration:import']" type="text" @click="regenerate(s.row)">重新生成初始密码</el-button>
          <span v-if="!s.row.credentialPending" class="credential-state">已导出，待首次改密</span>
        </template>
        <el-button v-else-if="s.row.needsActivation && s.row.confirmStatus==='0'" v-hasPermi="['contest:registration:import']" type="text" @click="issue(s.row)">旧版激活码</el-button>
      </template></el-table-column>
      <el-table-column label="学院" prop="college" min-width="120" />
      <el-table-column label="手机号" prop="phone" min-width="120" />
      <el-table-column label="来源" width="96"><template slot-scope="s">{{ s.row.source === 'import' ? '名单导入' : '自主报名' }}</template></el-table-column>
      <el-table-column label="状态" width="88"><template slot-scope="s"><el-tag :type="s.row.confirmStatus === '0' ? 'success' : 'info'">{{ s.row.confirmStatus === '0' ? '已报名' : '已退赛' }}</el-tag></template></el-table-column>
      <el-table-column label="调整" width="135"><template slot-scope="s">
        <span v-if="s.row.userId !== s.row.leaderId && s.row.confirmStatus === '0'" v-hasPermi="['contest:registration:edit']">
          <el-button type="text" @click="manage(s.row,'transfer','设为队长')">设为队长</el-button>
          <el-button type="text" @click="manage(s.row,'remove','移除队员')">移除</el-button>
        </span>
      </template></el-table-column>
      <el-table-column label="报名时间" prop="confirmTime" width="170" />
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="list" />
    <el-dialog title="报名审核与记录" :visible.sync="reviewing" width="min(94vw,820px)" append-to-body>
      <p>审核前请核对成员身份、学号和登录账号。变更通过后将替换原有名单。</p>
      <el-empty v-if="!applications.length" description="暂无队长提交的报名或变更" />
      <el-collapse accordion>
        <el-collapse-item v-for="a in applications" :key="a.id" :name="a.id" :title="states[a.state]+' · '+a.form.teamName+' · '+(a.form.teamId ? '队伍 '+a.form.teamId : '首次报名')+' · '+a.updated">
          <team-sheet :form="a.form" />
          <p v-if="a.note">退回理由　{{ a.note }}</p>
          <div v-if="a.state==='pending'" class="bar">
            <el-button type="primary" @click="decide(a,true)">核验通过</el-button>
            <el-button @click="decide(a,false)">退回修改</el-button>
          </div>
        </el-collapse-item>
      </el-collapse>
    </el-dialog>
    <el-dialog :visible.sync="adding" :title="'补录队员 · ' + extra.teamName" width="min(460px,94vw)" append-to-body>
      <el-form label-position="top">
        <el-form-item label="姓名" required><el-input v-model.trim="extra.realName" maxlength="64" /></el-form-item>
        <el-form-item label="学号 / 工号" required><el-input v-model.trim="extra.studentNo" maxlength="32" /></el-form-item>
        <el-form-item label="登录账号"><el-input v-model.trim="extra.userName" placeholder="已有账号准确填写，新建时留空" /></el-form-item>
      </el-form>
      <el-button type="primary" :loading="busy" @click="supplement">确认补录</el-button>
    </el-dialog>
    <el-dialog :visible.sync="visible" title="导入报名名单" width="min(600px,94vw)" append-to-body :show-close="!busy" :close-on-click-modal="false" :close-on-press-escape="!busy">
      <strong>{{ info.schoolCode }} · {{ info.contestName }}</strong>
      <p>每人一行，队名可向下留空，每队一名组长（是 / 否）。已有学生请填写准确的登录账号，新学生留空自动建号。导入成功即完成报名，不受自主报名时段限制。</p>
      <p>每批最多 1,000 行、5 MB。任一成员错误会跳过整队，不覆盖已有记录。新账号由系统生成独立随机初始密码，请在成员管理中批量导出；已有账号保持原密码。</p>
      <el-button type="text" icon="el-icon-download" @click="download('contest/registration/template', {}, '报名导入模板.xlsx')">下载 Excel 模板</el-button>
      <input v-if="visible" type="file" accept=".xlsx,.xls" :disabled="busy" @change="choose" />
      <div v-if="result">
        <strong>{{ preview ? '预检结果 · 尚未写入，确认后仅导入通过的队伍' : '实际导入结果' }}</strong>
        <p>成功 {{ result.teams == null ? "" : result.teams + " 队，" }}{{ result.imported }} 人，其中新建账号 {{ result.created }} 个，失败 {{ result.errors.length }} 组。</p>
        <el-table v-if="result.errors.length" :data="result.errors" max-height="220">
          <el-table-column prop="row" label="行号" width="70" /><el-table-column prop="reason" label="失败原因" />
        </el-table>
      </div>
      <div slot="footer">
        <el-button :disabled="busy" @click="visible=false">关闭</el-button>
        <el-button type="primary" :disabled="!file || (!!result && (!preview || !result.imported))" :loading="busy" @click="upload">{{ preview ? '确认导入' : '预检名单' }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import request, { eventQuery } from '@/utils/request'
import TeamSheet from '@/views/portal/TeamSheet'

const root = '/contest/registration'
export default {
  name: 'Registration',
  components: { TeamSheet },
  data() {
    return {
      reviewing:false, applications:[], states:{ pending:'待审核', returned:'已退回', accepted:'已生效' },
      tab: 'teams', adding: false, extra: {}, rules: {}, history: [], preview: false, info: {}, mode: '', busy: false, visible: false, file: null, result: null,
      modes: [{ label: '自主报名', value: 'self' }, { label: '仅名单导入', value: 'import' }, { label: '两者并用', value: 'both' }],
      rows: [], total: 0, loading: false,
      query: { pageNum: 1, pageSize: 20, keyword: '', source: '', status: '' }
    }
  },
  created() { this.summary(); this.list() },
  methods: {
    canRegenerate(row) {
      return row.confirmStatus === '0' && row.initialAccount && !row.activated
    },
    eventKey(e) { return new URLSearchParams({ schoolCode: e.schoolCode, contestCode: e.contestCode }).toString() },
    switchEvent(key) { window.location.assign('/contest/registration?' + key) },
    async summary() {
      const response = await request({ url: root + '/summary' })
      this.info = response.data
      this.rules = { min: this.info.teamMin, max: this.info.teamMax, works: this.info.workMax, edit: this.info.memberEdit, policy: this.info.policy }
      this.mode = this.info.mode
    },
    async reviewList() {
      this.applications=(await request({url:root+'/applications'})).data
      this.reviewing=true
    },
    async decide(a,accept) {
      let note=''
      if (accept) await this.$confirm('确认核实全员身份并使本次名单生效？','审核报名')
      else note=(await this.$prompt('请填写退回理由','退回报名')).value
      await request({url:root+'/applications/'+a.id,method:'post',data:{accept,note}})
      await Promise.all([this.reviewList(),this.summary(),this.list()])
    },
    async issue(row) {
      await this.$confirm('请先核验本人身份。重新生成后旧码失效，仅可私发本人。','生成一次性激活码')
      const r=await request({url:root+'/activation/'+row.userId,method:'post'})
      const link=location.origin+'/login?'+new URLSearchParams({...eventQuery,activate:'1'})
      this.$alert('登录账号 '+row.userName+'　激活码 '+r.key+'　激活地址 '+link,'24 小时内有效，仅发送给本人')
    },
    async regenerate(row) {
      await this.$confirm('重新生成后，此前导出的初始密码立即失效，需要重新导出。确认继续？','账号安全')
      await request({url:root+'/credentials/'+row.userId,method:'post'})
      await Promise.all([this.summary(),this.list()])
      this.$message.success('已重新生成，请重新导出初始密码')
    },
    async exportCredentials() {
      await this.$confirm('文件包含新建未激活账号的随机初始密码。导出后系统不再保留可导出的密文，请加密保管并仅通过学校受控渠道分发。','敏感信息导出')
      await this.download('contest/registration/credentials/export', {}, this.info.contestName + '-新建账号初始密码.xlsx')
      await Promise.all([this.summary(),this.list()])
    },
    async saveRules() {
      await request({ url: root + '/rules', method: 'put', data: this.rules })
      await this.summary()
      this.$message.success('团队规则已保存')
    },
    async loadHistory() {
      this.history = (await request({ url: root + '/history' })).data
    },
    resetTab() {
      if (this.tab === 'import') this.loadHistory()
      this.query.keyword = ''
      this.query.source = this.tab === 'import' ? 'import' : ''
      this.query.status = ''
      this.search()
    },
    members(row) {
      this.tab = 'list'
      this.query.keyword = row.teamName
      this.search()
    },
    async supplement() {
      this.busy = true
      try {
        const { teamId, realName, studentNo, userName } = this.extra
        await request({ url: root + '/supplement/' + teamId, method: 'post', data: { realName, studentNo, userName } })
        this.adding = false
        await Promise.all([this.list(), this.summary()])
        this.$message.success('已补录，请在成员管理核对登录账号')
      } finally { this.busy = false }
    },
    async manage(row, action, label) {
      const data = { userId: row.userId }
      if (action === 'rename') data.teamName = (await this.$prompt('团队名称', label, { inputValue: row.teamName })).value
      else await this.$confirm(row.teamName + ' ' + (row.realName || '') + ' · 确定' + label + '？', '团队变更')
      await request({ url: root + '/team/' + row.teamId + '/' + action, method: 'post', data })
      await Promise.all([this.summary(), this.list()])
    },
    async saveMode() {
      this.busy = true
      try {
        await request({ url: root + '/mode', method: 'put', data: { mode: this.mode } })
        await this.summary()
        this.$message.success('报名方式已保存')
      } finally { this.busy = false }
    },
    search() { this.query.pageNum = 1; this.list() },
    async list() {
      this.loading = true
      try {
        const response = await request({ url: root + (this.tab === 'teams' ? '/teams' : '/list'), params: { ...this.query } })
        this.rows = response.rows
        this.total = response.total
      } finally { this.loading = false }
    },
    openImport() { this.file = null; this.preview = false; this.result = null; this.visible = true },
    choose(e) { this.file = e.target.files[0]; this.preview = false; this.result = null },
    async upload() {
      const data = new FormData()
      data.append('file', this.file)
      this.busy = true
      try {
        const response = await request({ url: root + (this.preview ? '/import' : '/preview'), method: 'post', data, timeout: 300000,
          headers: { 'Content-Type': 'multipart/form-data', repeatSubmit: false } })
        this.result = response.data
        this.preview = !this.preview
        if (this.preview) return
        if (this.tab === 'import') this.loadHistory()
        this.query = { pageNum: 1, pageSize: 20, keyword: '', source: this.tab === 'import' ? 'import' : '', status: '' }
        await Promise.all([this.list(), this.summary()])
      } finally { this.busy = false }
    },
    exportRows() {
      const { keyword, source, status } = this.query
      this.download('contest/registration/export', { keyword, source, status }, this.info.contestName + '-报名名单.xlsx')
    }
  }
}
</script>

<style scoped>
.registration { background:var(--paper); }
.bar { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; margin-bottom: 16px; }
.bar h2 { margin: 0; }
.bar a { color: var(--ink); }
.counts { margin-bottom: 0; gap: 24px; }
.counts b { font-size: 22px; color: var(--ink); }
.credential-state { color: var(--text-3); font-size: 12px; margin-left: 8px; }
.tools { margin-top: 22px; }
.tools > .el-input { width: 240px; }
.tools .el-select { width: 122px; }
.tools .el-button { margin-left: 0; }
.registration ::v-deep .el-radio-button:not(.is-active) .el-radio-button__inner { background: var(--card-2); color: var(--text-1); }
.registration ::v-deep .el-radio-button.is-active .el-radio-button__inner { color: #fff; }
</style>
