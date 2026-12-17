<template>
  <div class="vote-page">
    <div class="page-head p-reveal">
      <div>
        <p class="p-eyebrow">Vote · 大众投票</p>
        <h1 class="p-display">人气榜单</h1>
      </div>
      <div class="my-quota" v-if="loggedIn">
        今日剩余 <b class="p-num">{{ Math.max(0, (status.dailyLimit || 0) - (status.dailyUsed || 0)) }}</b> 票 ·
        总共剩余 <b class="p-num">{{ Math.max(0, (status.totalLimit || 0) - (status.totalUsed || 0)) }}</b> 票
      </div>
      <router-link v-else :to="'/login?redirect=' + enc($route.fullPath)" class="p-btn p-btn-sm">登录后参与投票</router-link>
    </div>

    <el-alert v-if="!status.voteStageActive" type="info" :closable="false" class="mb">投票尚未开始或已结束，先逛逛作品吧。</el-alert>

    <div class="rank-table p-card p-reveal p-d1" v-loading="loading">
      <div v-for="r in ranking" :key="r.projectId" class="rank-row">
        <span class="rank-no p-num" :class="'top' + r.rank">{{ r.rank }}</span>
        <div class="rank-info">
          <router-link :to="'/portal/works/' + r.projectId" class="rank-name">{{ r.projectName }}</router-link>
          <span class="rank-meta">{{ r.leaderName }} · {{ r.track }} 赛道</span>
        </div>
        <span class="rank-votes p-num">{{ r.voteCount }}<small>票</small></span>
        <el-button size="small" :type="isVoted(r.projectId) ? 'info' : 'primary'" :plain="isVoted(r.projectId)"
          :disabled="!loggedIn || !status.voteStageActive" @click="onVote(r)">
          {{ isVoted(r.projectId) ? '撤回' : '投票' }}
        </el-button>
      </div>
      <div v-if="!loading && !ranking.length" class="p-empty">暂无投票数据</div>
    </div>
  </div>
</template>

<script>
import { voteRanking, voteMyStatus, castVote, revokeVote } from '@/api/contest/portal'
import { getToken } from '@/utils/auth'

export default {
  name: 'PortalVote',
  data() {
    return { loading: false, ranking: [], status: {} }
  },
  computed: {
    loggedIn() { return !!getToken() }
  },
  created() {
    this.loadRank()
    if (this.loggedIn) this.loadStatus()
  },
  methods: {
    enc(p) { return encodeURIComponent(p) },
    loadRank() {
      this.loading = true
      voteRanking(100).then(res => { this.ranking = res.data || [] }).finally(() => { this.loading = false })
    },
    loadStatus() {
      voteMyStatus().then(res => { this.status = res.data || {} })
    },
    isVoted(pid) {
      return (this.status.votedProjectIds || []).map(String).includes(String(pid))
    },
    onVote(r) {
      const wasVoted = this.isVoted(r.projectId)
      const req = wasVoted ? revokeVote(r.projectId) : castVote(r.projectId)
      req.then(() => {
        this.$message.success(wasVoted ? '已撤回' : '投票成功')
        this.loadStatus()
        this.loadRank()
      })
    }
  }
}
</script>

<style scoped>
.page-head { display: flex; align-items: flex-end; justify-content: space-between; gap: var(--sp-5); margin-bottom: var(--sp-5); flex-wrap: wrap; }
.page-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0; }
.my-quota { color: var(--text-2); font-size: 14px; }
.my-quota b { color: var(--ink-2); font-size: 20px; font-weight: 600; }
.mb { margin-bottom: var(--sp-4); }
.rank-table { padding: var(--sp-2) var(--sp-5); }
.rank-row { display: flex; align-items: center; gap: var(--sp-4); padding: var(--sp-4) 0; border-bottom: 1px solid var(--line); }
.rank-row:last-child { border-bottom: 0; }
.rank-no { width: 34px; height: 34px; border-radius: 50%; background: var(--card-2); border: 1px solid var(--line-2); color: var(--text-3); display: inline-flex; align-items: center; justify-content: center; font-weight: 700; font-size: 15px; }
.rank-no.top1 { background: var(--neon-yellow); border-color: transparent; color: #fff; box-shadow: var(--glow-yellow); }
.rank-no.top2 { background: var(--neon-cyan); border-color: transparent; color: #fff; box-shadow: var(--glow-cyan); }
.rank-no.top3 { background: var(--neon-pink); border-color: transparent; color: #fff; box-shadow: var(--glow-pink); }
.rank-info { flex: 1; display: flex; flex-direction: column; gap: 4px; min-width: 0; }
.rank-name { font-family: var(--font-display); font-weight: 900; color: var(--ink); text-decoration: none; font-size: 16px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; transition: color var(--dur-fast); }
.rank-name:hover { color: var(--ink-2); }
.rank-meta { color: var(--text-3); font-size: 12px; }
.rank-votes { color: var(--ink); font-weight: 600; font-size: 20px; min-width: 76px; text-align: right; }
.rank-votes small { font-size: 11px; color: var(--text-3); font-weight: 400; margin-left: 2px; }
</style>