<template>
  <div class="app-container">
    <el-tabs v-model="tab">
      <el-tab-pane label="投票明细" name="list">
        <el-form :inline="true" size="small">
          <el-form-item label="作品ID"><el-input v-model="queryParams.projectId" style="width: 120px" /></el-form-item>
          <el-form-item label="用户ID"><el-input v-model="queryParams.userId" style="width: 120px" /></el-form-item>
          <el-form-item label="状态">
            <el-select v-model="queryParams.status" clearable style="width: 110px">
              <el-option label="有效" value="0" /><el-option label="已撤回" value="1" />
            </el-select>
          </el-form-item>
          <el-form-item><el-button type="primary" size="mini" @click="getList">查询</el-button></el-form-item>
          <el-form-item><el-button type="danger" size="mini" icon="el-icon-delete" :disabled="!selected.length" @click="handleDelete()" v-hasPermi="['contest:vote:remove']">批量删除</el-button></el-form-item>
        </el-form>
        <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="50" />
          <el-table-column label="ID" prop="voteId" width="80" />
          <el-table-column label="作品" prop="projectName" min-width="180" show-overflow-tooltip />
          <el-table-column label="投票人" prop="nickName" width="110" />
          <el-table-column label="用户ID" prop="userId" width="80" />
          <el-table-column label="状态" width="90">
            <template slot-scope="s"><el-tag size="small" :type="s.row.status === '0' ? 'success' : 'info'">{{ s.row.status === '0' ? '有效' : '已撤回' }}</el-tag></template>
          </el-table-column>
          <el-table-column label="IP" prop="ip" width="130" />
          <el-table-column label="投票时间" prop="voteTime" width="160" />
          <el-table-column label="操作" width="160">
            <template slot-scope="s">
              <el-button v-if="s.row.status === '0'" size="mini" type="text" @click="handleRevoke(s.row)" v-hasPermi="['contest:vote:revoke']">强制撤回</el-button>
              <el-button size="mini" type="text" style="color:#F87171" @click="handleDelete(s.row)" v-hasPermi="['contest:vote:remove']">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />
      </el-tab-pane>

      <el-tab-pane label="实时排行榜" name="rank">
        <el-button size="mini" type="primary" @click="getRank" style="margin-bottom: 12px">刷新</el-button>
        <el-table :data="ranking" v-loading="rankLoading">
          <el-table-column label="名次" prop="rank" width="70" />
          <el-table-column label="作品" prop="projectName" min-width="200" />
          <el-table-column label="负责人" prop="leaderName" width="110" />
          <el-table-column label="赛道" prop="track" width="70" />
          <el-table-column label="票数（Redis 实时）" prop="voteCount" width="160" />
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
import { listVote, voteStats, adminRevoke, delVote } from '@/api/contest/admin'

export default {
  name: 'ContestVote',
  data() {
    return {
      tab: 'list', loading: false, rankLoading: false,
      list: [], total: 0, ranking: [], selected: [],
      queryParams: { pageNum: 1, pageSize: 20, projectId: '', userId: '', status: '' }
    }
  },
  created() { this.getList(); this.getRank() },
  methods: {
    getList() {
      this.loading = true
      listVote(this.queryParams).then(res => {
        this.list = res.rows
        this.total = res.total
        this.loading = false
      })
    },
    getRank() {
      this.rankLoading = true
      voteStats(200).then(res => { this.ranking = res.data.ranking || [] }).finally(() => { this.rankLoading = false })
    },
    handleRevoke(row) {
      this.$modal.confirm('确定强制撤回该投票？').then(() => adminRevoke(row.userId, row.projectId)).then(() => {
        this.$modal.msgSuccess('已撤回'); this.getList(); this.getRank()
      }).catch(() => {})
    },
    handleSelectionChange(rows) { this.selected = rows },
    handleDelete(row) {
      const ids = row ? [row.voteId] : this.selected.map(r => r.voteId)
      if (!ids.length) return
      this.$modal.confirm('确定删除选中的 ' + ids.length + ' 条投票记录？有效票将同步扣减票数，不可恢复。').then(() => delVote(ids.join(','))).then(() => {
        this.$modal.msgSuccess('已删除'); this.getList(); this.getRank()
      }).catch(() => {})
    }
  }
}
</script>