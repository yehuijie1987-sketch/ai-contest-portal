<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch">
      <el-form-item label="关键词"><el-input v-model="queryParams.keyword" placeholder="作品/作者" clearable style="width: 180px" @keyup.enter.native="handleQuery" /></el-form-item>
      <el-form-item label="赛道">
        <el-select v-model="queryParams.track" clearable style="width: 100px">
          <el-option v-for="(n,k) in tracks" :key="k" :label="k+' · '+n" :value="k" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="queryParams.status" clearable style="width: 130px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v" :value="k" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="ID" prop="projectId" width="70" />
      <el-table-column label="作品名称" prop="projectName" min-width="180" show-overflow-tooltip />
      <el-table-column label="组长" prop="leaderName" width="90" />
      <el-table-column label="学号" prop="leaderNo" width="110" />
      <el-table-column label="编号" prop="projectId" width="80" />
      <el-table-column label="赛道" prop="track" width="60" />
      <el-table-column label="任课老师" prop="teacherName" width="90" />
      <el-table-column label="状态" width="90">
        <template slot-scope="s"><el-tag size="small">{{ statusMap[s.row.status] || s.row.status }}</el-tag></template>
      </el-table-column>
      <el-table-column label="票数" prop="voteCount" width="70" />
      <el-table-column label="广场" width="70">
        <template slot-scope="s">{{ s.row.shelfStatus === '1' ? '上架' : '下架' }}</template>
      </el-table-column>
      <el-table-column label="评审同步" width="90">
        <template slot-scope="s">
          <el-tag size="mini" :type="s.row.reviewSyncStatus === '1' ? 'success' : (s.row.reviewSyncStatus === '2' ? 'danger' : 'info')">
            {{ { '0': '未同步', '1': '已同步', '2': '失败' }[s.row.reviewSyncStatus] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="300" fixed="right">
        <template slot-scope="s">
          <el-button size="mini" type="text" @click="handleDetail(s.row)">详情</el-button>
          <el-button size="mini" type="text" @click="handleShelf(s.row)">{{ s.row.shelfStatus === '1' ? '下架' : '上架' }}</el-button>
          <el-button size="mini" type="text" @click="handleStatus(s.row)">状态</el-button>
          <el-button v-if="['submitted', 'reviewing'].includes(s.row.status) && s.row.finalScore == null" size="mini" type="text" @click="handleReturn(s.row)">退回</el-button>
          <el-button size="mini" type="text" @click="handleSync(s.row)" v-hasPermi="['contest:project:sync']">同步评审</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog title="作品详情" :visible.sync="detailOpen" width="760px" append-to-body>
      <el-descriptions :column="2" border size="small" v-if="detail.project">
        <el-descriptions-item label="作品名称">{{ detail.project.projectName }}</el-descriptions-item>
        <el-descriptions-item label="分享码">{{ detail.project.shareCode }}</el-descriptions-item>
        <el-descriptions-item label="组长">{{ detail.project.leaderName }}（{{ detail.project.leaderNo }}）</el-descriptions-item>
        <el-descriptions-item label="赛道/方向">{{ detail.project.track }} / {{ detail.project.direction }}</el-descriptions-item>
        <el-descriptions-item label="任课老师">{{ detail.project.teacherName }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ detail.project.submitTime }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.project.status === 'returned'" label="退回理由" :span="2">{{ detail.project.returnReason }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.project.workUrl" label="作品访问地址" :span="2"><a :href="$safeUrl(detail.project.workUrl)" target="_blank" rel="noopener noreferrer">访问作品</a></el-descriptions-item>
        <el-descriptions-item v-if="detail.project.demoUrl" label="演示视频" :span="2"><a :href="resourceUrl('demo')" target="_blank" rel="noopener noreferrer">在线预览</a></el-descriptions-item>
        <el-descriptions-item v-if="detail.project.materialUrl" label="过程材料" :span="2"><a :href="resourceUrl('material')" target="_blank" rel="noopener noreferrer">在线预览</a></el-descriptions-item>
        <el-descriptions-item label="简介" :span="2">{{ detail.project.summary }}</el-descriptions-item>
        <el-descriptions-item label="团队成员" :span="2">{{ detail.project.teamMembers }}</el-descriptions-item>
        <el-descriptions-item label="表单数据" :span="2"><pre class="form-json">{{ detail.project.formData }}</pre></el-descriptions-item>
      </el-descriptions>
      <h4>操作日志</h4>
      <el-table :data="detail.logs" size="mini" max-height="220">
        <el-table-column label="时间" prop="operTime" width="160" />
        <el-table-column label="操作人" prop="operName" width="100" />
        <el-table-column label="动作" prop="action" width="90" />
        <el-table-column label="详情" prop="detail" />
      </el-table>
    </el-dialog>

    <el-dialog title="变更状态" :visible.sync="statusOpen" width="400px" append-to-body>
      <el-select v-model="newStatus" style="width: 100%">
        <el-option v-for="(v, k) in statusOptions" :key="k" :label="v" :value="k" />
      </el-select>
      <div slot="footer">
        <el-button type="primary" @click="doStatus">确 定</el-button>
        <el-button @click="statusOpen = false">取 消</el-button>
      </div>
    </el-dialog>

    <el-dialog title="退回修改" :visible.sync="returnOpen" width="480px" append-to-body>
      <p>退回后参赛队伍可在投稿期修改并重新提交。现有评分将保存快照并退出当前有效成绩，重新提交后需重新评审。</p>
      <el-input v-model="returnReason" type="textarea" :rows="4" maxlength="1000" show-word-limit placeholder="请填写退回理由（必填）" />
      <div slot="footer">
        <el-button type="primary" @click="doReturn">确认退回</el-button>
        <el-button @click="returnOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listProject, getProject, shelfProject, changeStatus, returnProject, syncProject } from '@/api/contest/admin'
import { isLocalProjectResource, projectResourceUrl } from '@/utils/projectResource'

import { trackOptions } from '@/api/contest/review'
export default {
  mixins: [trackOptions],
  name: 'ContestProject',
  data() {
    return {
      loading: true, showSearch: true, list: [], total: 0,
      queryParams: { pageNum: 1, pageSize: 20, keyword: '', track: '', status: '' },
      statusMap: { draft: '草稿', submitted: '已提交', reviewing: '评审中', returned: '退回修改', shortlisted: '已入围', awarded: '获奖', rejected: '未入围' },
      statusOptions: { draft: '草稿', submitted: '已提交', reviewing: '评审中', shortlisted: '已入围', awarded: '获奖', rejected: '未入围' },
      detailOpen: false, detail: {},
      statusOpen: false, newStatus: '', currentRow: {},
      returnOpen: false, returnReason: ''
    }
  },
  created() { this.getList() },
  methods: {
    resourceUrl(type) {
      const project = this.detail.project
      const url = project && project[type + 'Url']
      return isLocalProjectResource(url) ? projectResourceUrl(project.projectId, type) : this.$safeUrl(url)
    },
    getList() {
      this.loading = true
      listProject(this.queryParams).then(res => {
        this.list = res.rows
        this.total = res.total
        this.loading = false
      })
    },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.resetForm('queryForm'); this.handleQuery() },
    handleDetail(row) {
      getProject(row.projectId).then(res => { this.detail = res.data; this.detailOpen = true })
    },
    handleShelf(row) {
      const target = row.shelfStatus === '1' ? '0' : '1'
      shelfProject(row.projectId, target).then(() => { this.$modal.msgSuccess('操作成功'); this.getList() })
    },
    handleStatus(row) { this.currentRow = row; this.newStatus = row.status; this.statusOpen = true },
    doStatus() {
      changeStatus(this.currentRow.projectId, this.newStatus).then(() => {
        this.$modal.msgSuccess('状态已变更'); this.statusOpen = false; this.getList()
      })
    },
    handleReturn(row) { this.currentRow = row; this.returnReason = ''; this.returnOpen = true },
    doReturn() {
      const reason = this.returnReason.trim()
      if (!reason) { this.$modal.msgWarning('请填写退回理由'); return }
      returnProject(this.currentRow.projectId, reason).then(() => {
        this.$modal.msgSuccess('已退回修改'); this.returnOpen = false; this.getList()
      })
    },
    handleSync(row) {
      syncProject(row.projectId).then(res => {
        if (res.data) this.$modal.msgSuccess('同步成功')
        else this.$modal.msgWarning('同步失败或未配置评审系统地址（系统管理-参数设置 contest.review.syncUrl）')
        this.getList()
      })
    }
  }
}
</script>

<style scoped>
.form-json { margin: 0; font-size: 12px; white-space: pre-wrap; }
</style>