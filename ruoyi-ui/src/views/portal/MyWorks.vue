<template>
  <div class="my-works">
    <div class="page-head p-reveal">
      <div>
        <p class="p-eyebrow"><router-link to="/portal/registration">{{ info.teamName || '报名与队伍' }} ↗</router-link> · Submission</p>
        <h1 class="p-display">作品投稿</h1>
      </div>
      <el-button v-if="info.canEdit && total < info.workMax" type="primary" @click="$router.push('/portal/submit')">新建投稿</el-button>
    </div>

    <section v-if="info.phase" class="p-card period">
      <strong>{{ phaseText }}</strong>
      <p v-if="info.start">{{ parseTime(info.start) }} 至 {{ parseTime(info.end) }}</p>
      <p v-if="!info.teamName">请先完成团队报名。<router-link to="/portal/registration">查看报名</router-link></p>
      <p v-else-if="!info.ready">团队报名尚未完成，请核对人数和待确认邀请。<router-link to="/portal/registration">我的团队</router-link></p>
      <p v-else-if="info.phase === 'open'">{{ info.canEdit ? '可编辑草稿，由队长正式提交。' : '本场仅队长可编辑和提交。' }}每队最多 {{ info.workMax }} 件作品。</p>
      <p v-else-if="info.phase === 'upcoming'">团队报名已完成，开放后即可创建和编辑作品。</p>
      <p v-else>当前仅可查看已有作品和材料。</p>
    </section>
    <div class="p-card period" v-for="(r,i) in info.requests" :key="i">
      <strong>{{ r.projectName }} · 待补充材料</strong><p>{{ r.note }}</p>
      <el-button v-if="info.leader" type="text" @click="supplement(r)">补交材料链接</el-button>
    </div>
    <el-table v-if="total || info.canEdit" :data="rows" empty-text="暂无作品，点击「新建投稿」开始创作" v-loading="loading" class="card-table p-reveal p-d1">
      <el-table-column label="作品名称" prop="projectName" min-width="180">
        <template slot-scope="s">
          <el-button type="text" class="name-link" @click="openDetail(s.row)">{{ s.row.projectName }}</el-button>
        </template>
      </el-table-column>
      <el-table-column label="赛道" prop="track" width="70" />
      <el-table-column label="状态" width="110">
        <template slot-scope="s">
          <el-tag size="small" :type="statusType(s.row.status)">{{ statusText(s.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="票数" prop="voteCount" width="70" />
      <el-table-column label="提交时间" prop="submitTime" width="160" />
      <el-table-column label="操作" width="330">
        <template slot-scope="s">
          <el-button v-if="editable(s.row)" size="mini" @click="$router.push('/portal/submit?id=' + s.row.projectId)">编辑</el-button>
          <el-button size="mini" type="primary" v-if="info.leader && editable(s.row)" @click="doSubmit(s.row)">提交</el-button>
          <el-button size="mini" type="warning" v-if="canWithdraw(s.row)" @click="doWithdraw(s.row)">撤回</el-button>
          <el-button size="mini" @click="openMaterials(s.row)">材料</el-button>
          <el-button size="mini" type="danger" v-if="info.leader && info.canEdit && s.row.status === 'draft'" @click="doDelete(s.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />

    <section v-if="info.recent && info.recent.length" class="p-card period">
      <strong>投稿动态</strong>
      <p v-for="log in info.recent" :key="log.log_id">{{ log.oper_name }} · {{ log.detail }} · {{ parseTime(log.oper_time) }}</p>
    </section>
    <el-dialog :visible="!!detail" title="作品详情" width="min(580px,94vw)" @close="detail = null">
      <div v-if="detail" class="detail">
        <h3>{{ detail.projectName }}</h3>
        <p>{{ detail.track }} 赛道 · {{ statusText(detail.status) }}</p>
        <p v-if="detail.status === 'returned' && detail.returnReason"><strong>退回理由：</strong>{{ detail.returnReason }}</p>
        <img v-if="detail.coverUrl" class="detail-cover" :src="isLocalResource(detail.coverUrl) ? resourceUrl('cover') : $safeUrl(detail.coverUrl)" alt="作品封面" @contextmenu.prevent>
        <p>{{ detail.summary || '尚未填写作品简介' }}</p>
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="作品方向">{{ detail.direction || '—' }}</el-descriptions-item>
          <el-descriptions-item label="任课教师">{{ detail.teacherName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ detail.submitTime || '—' }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.workUrl" label="作品访问地址"><a :href="$safeUrl(detail.workUrl)" target="_blank" rel="noopener noreferrer">访问作品</a></el-descriptions-item>
          <el-descriptions-item v-for="f in formFields" :key="f.fieldKey" :label="f.fieldLabel">{{ displayForm(f) }}</el-descriptions-item>
        </el-descriptions>
        <p v-if="detail.teamMembers"><strong>分工说明：</strong>{{ detail.teamMembers }}</p>
        <video v-if="isLocalResource(detail.demoUrl)" class="detail-player" :src="resourceUrl('demo')" controls controlsList="nodownload" preload="metadata" @contextmenu.prevent />
        <p v-else-if="detail.demoUrl"><a :href="$safeUrl(detail.demoUrl)" target="_blank" rel="noopener noreferrer">观看外部演示</a></p>
        <p v-if="detail.materialUrl"><a :href="isLocalResource(detail.materialUrl) ? resourceUrl('material') : $safeUrl(detail.materialUrl)" target="_blank" rel="noopener noreferrer">在线预览过程材料</a></p>
      </div>
    </el-dialog>
    <el-dialog :title="'过程材料 - ' + (current.projectName || '')" :visible.sync="matVisible" width="min(640px,94vw)">
      <el-form v-if="editable(current)" :inline="true" @submit.native.prevent>
        <el-form-item><el-input v-model="matForm.materialName" placeholder="材料名称" style="width: 180px" /></el-form-item>
        <el-form-item style="width: 100%"><contest-upload v-model="matForm.fileUrl" :max-size="500" tip="上传过程材料（≤500MB，分片直传可断点续传），或粘贴公开链接" /></el-form-item>
        <el-form-item><el-button type="primary" size="small" @click="addMat">添加</el-button></el-form-item>
      </el-form>
      <el-table :data="materials" size="small">
        <el-table-column label="名称" prop="materialName" />
        <el-table-column label="链接">
          <template slot-scope="s"><a :href="isLocalResource(s.row.fileUrl) ? materialUrl(s.row.materialId) : $safeUrl(s.row.fileUrl)" target="_blank" rel="noopener noreferrer">在线预览</a></template>
        </el-table-column>
        <el-table-column v-if="editable(current)" label="操作" width="80">
          <template slot-scope="s"><el-button size="mini" type="text" @click="delMat(s.row)">删除</el-button></template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script>
import { submissionInfo, myWorks, submitProject, withdrawProject, deleteProject, projectMaterials, addMaterial, removeMaterial, formSchema } from '@/api/contest/portal'
import request from '@/utils/request'
import ContestUpload from '@/components/ContestUpload'
import { isLocalProjectResource, projectResourceUrl, materialResourceUrl } from '@/utils/projectResource'

export default {
  name: 'PortalMyWorks',
  components: { ContestUpload },
  data() {
    return {
      info: {}, detail: null, loading: false, rows: [], total: 0, formFields: [], formData: {},
      query: { pageNum: 1, pageSize: 10 },
      matVisible: false, current: {}, materials: [],
      matForm: { materialName: '', fileUrl: '' }
    }
  },
  computed: {
    phaseText() {
      return { upcoming: '投稿尚未开始', open: '投稿进行中', ended: '投稿已截止', closed: '投稿暂未开放' }[this.info.phase]
    }
  },
  async created() {
    this.info = (await submissionInfo()).data
    if (this.info.teamName) this.load()
  },
  methods: {
    isLocalResource: isLocalProjectResource,
    resourceUrl(type) {
      return projectResourceUrl(this.detail.projectId, type)
    },
    materialUrl(materialId) {
      return materialResourceUrl(this.current.projectId, materialId)
    },
    openDetail(row) {
      this.detail = row
      try { this.formData = JSON.parse(row.formData || '{}') } catch (e) { this.formData = {} }
      formSchema(row.track).then(res => { this.formFields = res.data || [] })
    },
    displayForm(field) {
      const value = this.formData[field.fieldKey]
      if (value == null || value === '') return '—'
      if (Array.isArray(value)) {
        return value.map(item => ((field.options || []).find(o => o.optionValue === item) || {}).optionLabel || item).join('、')
      }
      const option = (field.options || []).find(o => o.optionValue === String(value))
      return option ? option.optionLabel : value
    },
    async supplement(r) {
      const answer=await this.$prompt('请提供已去除身份信息的材料链接','补交材料').catch(()=>null)
      if (!answer) return
      await request({url:'/portal/user/supplement/'+r.projectId,method:'post',data:{url:answer.value}})
      this.$message.success('已提交，请等待专家复评')
    },
    load() {
      this.loading = true
      myWorks(this.query).then(res => {
        this.rows = res.rows || []
        this.total = res.total || 0
      }).finally(() => { this.loading = false })
    },
    editable(row) { return this.info.canEdit && ['draft', 'returned'].includes(row.status) },
    canWithdraw(row) {
      return this.info.leader && this.info.phase === 'open' && row.status === 'submitted' && !row.reviewGroupId && row.finalScore == null
    },
    statusText(s) {
      return { draft: '草稿', submitted: '已提交', reviewing: '评审中', returned: '退回修改', shortlisted: '已入围', awarded: '获奖', rejected: '未入围' }[s] || s
    },
    statusType(s) {
      return { draft: 'info', submitted: '', reviewing: 'warning', returned: 'warning', shortlisted: 'success', awarded: 'success', rejected: 'danger' }[s] || 'info'
    },
    doSubmit(row) {
      this.$confirm('提交后作品将进入评审流程，确定提交「' + row.projectName + '」？', '提示', { type: 'warning' }).then(() => {
        submitProject(row.projectId).then(() => {
          this.$message.success('提交成功')
          this.load()
        })
      }).catch(() => {})
    },
    doWithdraw(row) {
      this.$confirm('撤回后作品将恢复为草稿，可编辑后重新提交。确定撤回「' + row.projectName + '」？', '撤回投稿', { type: 'warning' }).then(() => {
        withdrawProject(row.projectId).then(() => {
          this.$message.success('已撤回，可编辑后重新提交')
          this.load()
        })
      }).catch(() => {})
    },
    doDelete(row) {
      this.$confirm('确定删除草稿「' + row.projectName + '」？', '提示', { type: 'warning' }).then(() => {
        deleteProject(row.projectId).then(() => { this.$message.success('已删除'); this.load() })
      }).catch(() => {})
    },
    openMaterials(row) {
      this.current = row
      this.matVisible = true
      projectMaterials(row.projectId).then(res => { this.materials = res.data || [] })
    },
    addMat() {
      if (!this.matForm.fileUrl) { this.$message.warning('请填写文件链接'); return }
      addMaterial({ projectId: this.current.projectId, ...this.matForm }).then(() => {
        this.matForm = { materialName: '', fileUrl: '' }
        projectMaterials(this.current.projectId).then(res => { this.materials = res.data || [] })
      })
    },
    delMat(row) {
      removeMaterial(row.materialId).then(() => {
        projectMaterials(this.current.projectId).then(res => { this.materials = res.data || [] })
      })
    }
  }
}
</script>

<style scoped>
.period { margin: 18px 0; padding: 20px; }
.period strong, .period a { color: var(--ink); }
.period p { margin: 10px 0 0; font-size: 14px; line-height: 1.65; color: var(--text-2); }
.page-head { flex-wrap: wrap; display: flex; justify-content: space-between; align-items: flex-end; margin-bottom: var(--sp-5); gap: var(--sp-4); }
.page-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0; }
.card-table { background: var(--card); border: 1px solid var(--line); border-radius: var(--r-s); }
.detail, .name-link { white-space: pre-wrap; overflow-wrap: anywhere; }
.detail .el-descriptions { margin: 16px 0; }
.detail-cover { display: block; max-width: 100%; max-height: 360px; margin: 12px auto; object-fit: contain; }
.detail-player { display: block; width: 100%; max-height: 480px; margin-top: 16px; background: #111; }
.name-link { color: var(--ink); text-decoration: none; font-weight: 600; border-bottom: 1px solid var(--line-2); }
.name-link:hover { color: var(--gold-2); border-color: var(--gold); }
</style>