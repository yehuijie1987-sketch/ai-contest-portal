<template>
  <div class="app-container registration">
    <div class="bar">
      <h2>报名管理</h2>
      <el-select v-if="info.events" :value="eventKey(info)" filterable @change="switchEvent">
        <el-option v-for="e in info.events" :key="eventKey(e)" :label="e.schoolName + ' · ' + e.contestName" :value="eventKey(e)" />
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
      <p>{{ info.mode === 'import' ? '学生仅能查看名单中的报名结果。' : info.open ? '自主报名已开放，学生确认后即生效。' : '自主报名未开放，请在赛程管理中设置报名确认时段。' }}
        切换方式保留已有报名记录。</p>
      <div class="bar counts">
        <span>累计报名 <b>{{ info.total }}</b></span><span>有效报名 <b>{{ info.active }}</b></span>
        <span>自主报名 {{ info.total - info.imported }}</span><span>名单导入 {{ info.imported }}</span>
        <span>已退赛 {{ info.total - info.active }}</span>
      </div>
    </el-card>
    <div class="bar tools">
      <el-input v-model.trim="query.keyword" placeholder="姓名、学号、登录账号或学院" clearable @clear="search" @keyup.enter.native="search" />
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
    </div>
    <el-table v-loading="loading" :data="rows" empty-text="暂无匹配的报名记录">
      <el-table-column label="姓名" prop="realName" min-width="105" />
      <el-table-column label="学号 / 工号" prop="studentNo" min-width="125" />
      <el-table-column label="登录账号" prop="userName" min-width="140" />
      <el-table-column label="学院" prop="college" min-width="120" />
      <el-table-column label="手机号" prop="phone" min-width="120" />
      <el-table-column label="来源" width="96"><template slot-scope="s">{{ s.row.source === 'import' ? '名单导入' : '自主报名' }}</template></el-table-column>
      <el-table-column label="状态" width="88"><template slot-scope="s"><el-tag :type="s.row.confirmStatus === '0' ? 'success' : 'info'">{{ s.row.confirmStatus === '0' ? '已报名' : '已退赛' }}</el-tag></template></el-table-column>
      <el-table-column label="报名时间" prop="confirmTime" width="170" />
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="list" />
    <el-dialog :visible.sync="visible" title="导入报名名单" width="min(600px,94vw)" append-to-body :show-close="!busy" :close-on-click-modal="false" :close-on-press-escape="!busy">
      <strong>{{ info.schoolName }} · {{ info.contestName }}</strong>
      <p>姓名和学号必填。已有学生请填写准确的登录账号，新学生留空自动建号。导入成功即完成报名，不受自主报名时段限制。</p>
      <p>每批最多 1,000 行、5 MB。重复及错误行会跳过，不覆盖已有记录。请导出名单核对新账号，初始密码按平台设置分发。</p>
      <el-button type="text" icon="el-icon-download" @click="download('contest/registration/template', {}, '报名导入模板.xlsx')">下载 Excel 模板</el-button>
      <input v-if="visible" type="file" accept=".xlsx,.xls" :disabled="busy" @change="choose" />
      <div v-if="result">
        <p>成功 {{ result.imported }} 人，其中新建账号 {{ result.created }} 个，失败 {{ result.errors.length }} 行。</p>
        <el-table v-if="result.errors.length" :data="result.errors" max-height="220">
          <el-table-column prop="row" label="行号" width="70" /><el-table-column prop="reason" label="失败原因" />
        </el-table>
      </div>
      <div slot="footer">
        <el-button :disabled="busy" @click="visible=false">关闭</el-button>
        <el-button type="primary" :disabled="!file || !!result" :loading="busy" @click="upload">确认导入</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import request from '@/utils/request'

const root = '/contest/registration'
export default {
  name: 'Registration',
  data() {
    return {
      info: {}, mode: '', busy: false, visible: false, file: null, result: null,
      modes: [{ label: '自主报名', value: 'self' }, { label: '仅名单导入', value: 'import' }, { label: '两者并用', value: 'both' }],
      rows: [], total: 0, loading: false,
      query: { pageNum: 1, pageSize: 20, keyword: '', source: '', status: '' }
    }
  },
  created() { this.summary(); this.list() },
  methods: {
    eventKey(e) { return new URLSearchParams({ schoolCode: e.schoolCode, contestCode: e.contestCode }).toString() },
    switchEvent(key) { window.location.assign('/contest/registration?' + key) },
    async summary() {
      const response = await request({ url: root + '/summary' })
      this.info = response.data
      this.mode = this.info.mode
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
        const response = await request({ url: root + '/list', params: { ...this.query } })
        this.rows = response.rows
        this.total = response.total
      } finally { this.loading = false }
    },
    openImport() { this.file = null; this.result = null; this.visible = true },
    choose(e) { this.file = e.target.files[0]; this.result = null },
    async upload() {
      const data = new FormData()
      data.append('file', this.file)
      this.busy = true
      try {
        const response = await request({ url: root + '/import', method: 'post', data, timeout: 300000,
          headers: { 'Content-Type': 'multipart/form-data', repeatSubmit: false } })
        this.result = response.data
        this.query = { pageNum: 1, pageSize: 20, keyword: '', source: '', status: '' }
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
.tools { margin-top: 22px; }
.tools .el-input { width: 240px; }
.tools .el-select { width: 122px; }
.tools .el-button { margin-left: 0; }
.registration ::v-deep .el-radio-button:not(.is-active) .el-radio-button__inner { background: var(--card-2); color: var(--text-1); }
.registration ::v-deep .el-radio-button.is-active .el-radio-button__inner { color: #fff; }
</style>
