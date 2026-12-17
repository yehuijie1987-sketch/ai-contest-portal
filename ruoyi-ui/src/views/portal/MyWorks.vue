<template>
  <div class="my-works">
    <div class="page-head p-reveal">
      <div>
        <p class="p-eyebrow">My Works · 团队作品</p>
        <h1 class="p-display">团队参赛作品</h1>
      </div>
      <el-button v-if="canEdit && total < workMax" type="primary" @click="$router.push('/portal/submit')">新建投稿</el-button>
    </div>

    <el-table :data="rows" v-loading="loading" class="card-table p-reveal p-d1">
      <el-table-column label="作品名称" prop="projectName" min-width="180">
        <template slot-scope="s">
          <span v-if="['draft','rejected'].includes(s.row.status)">{{ s.row.projectName }}</span>
          <router-link v-else :to="'/portal/works/' + s.row.projectId" class="name-link">{{ s.row.projectName }}</router-link>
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
      <el-table-column label="操作" width="260">
        <template slot-scope="s">
          <el-button size="mini" @click="$router.push('/portal/submit?id=' + s.row.projectId)" :disabled="!editable(s.row)">编辑</el-button>
          <el-button size="mini" type="primary" v-if="leader" @click="doSubmit(s.row)" :disabled="!editable(s.row)">提交</el-button>
          <el-button size="mini" @click="openMaterials(s.row)">材料</el-button>
          <el-button size="mini" type="danger" v-if="leader" @click="doDelete(s.row)" :disabled="s.row.status !== 'draft'">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />

    <el-dialog :title="'过程材料 - ' + (current.projectName || '')" :visible.sync="matVisible" width="min(640px,94vw)">
      <el-form v-if="editable(current)" :inline="true" @submit.native.prevent>
        <el-form-item><el-input v-model="matForm.materialName" placeholder="材料名称" style="width: 180px" /></el-form-item>
        <el-form-item style="width: 100%"><contest-upload v-model="matForm.fileUrl" :max-size="500" tip="上传过程材料（≤500MB，分片直传可断点续传），或粘贴公开链接" /></el-form-item>
        <el-form-item><el-button type="primary" size="small" @click="addMat">添加</el-button></el-form-item>
      </el-form>
      <el-table :data="materials" size="small">
        <el-table-column label="名称" prop="materialName" />
        <el-table-column label="链接">
          <template slot-scope="s"><a :href="$safeUrl(s.row.fileUrl)" target="_blank">查看</a></template>
        </el-table-column>
        <el-table-column v-if="editable(current)" label="操作" width="80">
          <template slot-scope="s"><el-button size="mini" type="text" @click="delMat(s.row)">删除</el-button></template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script>
import { registrationInfo, myConfirm, myWorks, submitProject, deleteProject, projectMaterials, addMaterial, removeMaterial } from '@/api/contest/portal'
import ContestUpload from '@/components/ContestUpload'

export default {
  name: 'PortalMyWorks',
  components: { ContestUpload },
  data() {
    return {
      leader: false, canEdit: false, workMax: 0, loading: false, rows: [], total: 0,
      query: { pageNum: 1, pageSize: 10 },
      matVisible: false, current: {}, materials: [],
      matForm: { materialName: '', fileUrl: '' }
    }
  },
  async created() {
    const [me, info] = await Promise.all([myConfirm(), registrationInfo()])
    if (!me.data || me.data.confirmStatus !== '0') return this.$router.replace('/portal/registration')
    this.leader = me.data.userId === me.data.leaderId
    this.canEdit = this.leader || !!info.data.memberEdit
    this.workMax = info.data.workMax
    this.load()
  },
  methods: {
    load() {
      this.loading = true
      myWorks(this.query).then(res => {
        this.rows = res.rows || []
        this.total = res.total || 0
      }).finally(() => { this.loading = false })
    },
    editable(row) { return this.canEdit && ['draft', 'rejected'].includes(row.status) },
    statusText(s) {
      return { draft: '草稿', submitted: '已提交', reviewing: '评审中', shortlisted: '已入围', awarded: '获奖', rejected: '未入围' }[s] || s
    },
    statusType(s) {
      return { draft: 'info', submitted: '', reviewing: 'warning', shortlisted: 'success', awarded: 'success', rejected: 'danger' }[s] || 'info'
    },
    doSubmit(row) {
      this.$confirm('提交后作品将进入评审流程，确定提交「' + row.projectName + '」？', '提示', { type: 'warning' }).then(() => {
        submitProject(row.projectId).then(() => {
          this.$message.success('提交成功')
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
.page-head { display: flex; justify-content: space-between; align-items: flex-end; margin-bottom: var(--sp-5); gap: var(--sp-4); }
.page-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0; }
.card-table { background: var(--card); border: 1px solid var(--line); border-radius: var(--r-s); }
.name-link { color: var(--ink); text-decoration: none; font-weight: 600; border-bottom: 1px solid var(--line-2); }
.name-link:hover { color: var(--gold-2); border-color: var(--gold); }
</style>