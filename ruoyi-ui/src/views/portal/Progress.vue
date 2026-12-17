<template>
  <div class="progress">
    <div class="page-head p-reveal">
      <p class="p-eyebrow">Schedule · 赛程进度</p>
      <h1 class="p-display">大赛日程</h1>
    </div>
    <div class="p-card steps-card p-reveal p-d1">
      <el-steps :active="activeIndex" finish-status="success" align-center>
        <el-step v-for="s in stages" :key="s.stageId" :title="s.stageName" :description="fmt(s.startTime) + ' ~ ' + fmt(s.endTime)" />
      </el-steps>
    </div>
    <div class="stage-list">
      <div class="p-card stage-card p-reveal" :class="'p-d' + Math.min(i + 2, 6)" v-for="(s, i) in stages" :key="'d' + s.stageId" :class="{ active: current && current.stageCode === s.stageCode }">
        <span class="stage-index p-num">{{ String(i + 1).padStart(2, '0') }}</span>
        <div class="stage-body">
          <h2>{{ s.stageName }}
            <span v-if="current && current.stageCode === s.stageCode" class="p-tag p-tag-green cur-tag">进行中</span>
          </h2>
          <p class="desc">{{ s.description || '暂无说明' }}</p>
          <p class="time p-num">{{ s.startTime }} 至 {{ s.endTime }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { portalHome } from '@/api/contest/portal'

export default {
  name: 'PortalProgress',
  data() {
    return { stages: [], current: null }
  },
  computed: {
    activeIndex() {
      if (!this.current) return 0
      const i = this.stages.findIndex(s => s.stageCode === this.current.stageCode)
      return i < 0 ? 0 : i
    }
  },
  created() {
    portalHome().then(res => {
      const d = res.data || {}
      this.stages = d.stages || []
      this.current = d.currentStage
    })
  },
  methods: {
    fmt(t) { return t ? String(t).slice(0, 10) : '' }
  }
}
</script>

<style scoped>
.page-head { margin-bottom: var(--sp-5); }
.page-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0; }
.steps-card { padding: var(--sp-6); margin-bottom: var(--sp-5); }
.stage-list { display: flex; flex-direction: column; gap: var(--sp-4); }
.stage-card { display: flex; gap: var(--sp-5); align-items: flex-start; padding: var(--sp-5) var(--sp-6); }
.stage-card.active { border-left: 3px solid var(--green); }
.stage-index { font-size: 32px; font-weight: 700; color: var(--text-3); line-height: 1; min-width: 52px; font-family: var(--font-num); }
.stage-card.active .stage-index { color: var(--green); }
.stage-body { flex: 1; }
.stage-body h2 { font-family: var(--font-display); font-weight: 900; font-size: 20px; margin: 0 0 var(--sp-2); color: var(--ink); display: flex; align-items: center; gap: var(--sp-3); }
.cur-tag { font-family: var(--font-body); }
.desc { color: var(--text-2); margin: 0 0 var(--sp-2); line-height: 1.7; }
.time { color: var(--text-3); font-size: 13px; margin: 0; }
.steps-card >>> .el-step__title.is-success { color: var(--ink); }
.steps-card >>> .el-step__head.is-success { color: var(--green); border-color: var(--green); }
.steps-card >>> .el-step__head.is-process { color: var(--ink); border-color: var(--ink); }
</style>