<template>
  <div class="result">
    <div class="page-head p-reveal">
      <p class="p-eyebrow">Results · 成绩公示</p>
      <h1 class="p-display">成绩与奖项公示</h1>
    </div>

    <div class="p-card block p-reveal p-d1">
      <div class="p-section-head"><h2>奖项设置</h2><span class="p-en">Awards</span></div>
      <div class="award-grid">
        <div v-for="a in awards" :key="a.awardId" class="award-item">
          <b>{{ a.awardName }}</b>
          <span>{{ a.track === 'ALL' ? '全赛道' : a.track + ' 赛道' }} · {{ a.quota > 0 ? a.quota + ' 名' : '不限名额' }}</span>
        </div>
        <div v-if="!awards.length" class="p-empty">奖项尚未配置</div>
      </div>
    </div>

    <div class="p-card block p-reveal p-d2">
      <div class="p-section-head"><h2>获奖公示</h2><span class="p-en">Honors</span></div>
      <el-table :data="results" v-loading="loading">
        <el-table-column label="奖项" prop="awardName" width="130" />
        <el-table-column label="作品" min-width="200">
          <template slot-scope="s">
            <router-link :to="'/portal/works/' + s.row.projectId" class="name-link">{{ s.row.projectName }}</router-link>
          </template>
        </el-table-column>
        <el-table-column label="负责人" prop="leaderName" width="110" />
        <el-table-column label="赛道" prop="track" width="70" />
        <el-table-column label="最终成绩" prop="finalScore" width="100" />
        <el-table-column label="名次" prop="rankNo" width="70" />
      </el-table>
      <div v-if="!loading && !results.length" class="p-empty">成绩尚未公示，请耐心等待</div>
    </div>
  </div>
</template>

<script>
import { portalPublicity } from '@/api/contest/portal'

export default {
  name: 'PortalResult',
  data() {
    return { loading: false, awards: [], results: [] }
  },
  created() {
    this.loading = true
    portalPublicity().then(res => {
      const d = res.data || {}
      this.awards = d.awards || []
      this.results = d.results || []
    }).finally(() => { this.loading = false })
  }
}
</script>

<style scoped>
.page-head { margin-bottom: var(--sp-5); }
.page-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0; }
.block { margin-bottom: var(--sp-5); }
.award-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: var(--sp-4); }
.award-item { background: var(--paper); border: 1px solid var(--line); border-top: 2px solid var(--gold); border-radius: var(--r-s); padding: var(--sp-4); display: flex; flex-direction: column; gap: 6px; }
.award-item b { font-family: var(--font-display); font-weight: 900; color: var(--ink); font-size: 17px; }
.award-item span { color: var(--text-2); font-size: 13px; }
.name-link { color: var(--ink); text-decoration: none; font-weight: 600; border-bottom: 1px solid var(--line-2); }
.name-link:hover { color: var(--gold-2); border-color: var(--gold); }
@media (max-width: 900px) { .award-grid { grid-template-columns: repeat(2, 1fr); } }
</style>