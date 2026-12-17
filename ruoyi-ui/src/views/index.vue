<template>
  <div class="app-container dash">
    <div class="dash-hero">
      <div>
        <p class="dash-eyebrow">CONTEST CONSOLE · 2026</p>
        <h1 class="dash-title">河北农大 AI 大赛 · 管理工作台</h1>
        <p class="dash-sub">赛程、作品、投票、评审、公示，一站式管理。</p>
      </div>
      <div class="dash-live"><span class="dot"></span>系统运行中</div>
    </div>

    <div class="stat-grid">
      <div class="stat-card" v-for="s in statCards" :key="s.label">
        <b class="num" :style="{ color: s.color }">{{ s.value }}</b>
        <span>{{ s.label }}</span>
      </div>
    </div>

    <div class="quick">
      <h2 class="quick-title">快捷入口</h2>
      <div class="quick-grid">
        <router-link v-for="q in quickLinks" :key="q.path" :to="q.path" class="quick-item">
          <span class="q-idx">{{ q.idx }}</span>
          <div><b>{{ q.name }}</b><small>{{ q.desc }}</small></div>
          <span class="q-arrow">→</span>
        </router-link>
      </div>
    </div>
  </div>
</template>

<script>
import { portalHome } from '@/api/contest/portal'

export default {
  name: 'Index',
  data() {
    return {
      stats: {},
      quickLinks: [
        { idx: '01', name: '赛程管理', desc: '阶段与时间', path: '/contest/stage' },
        { idx: '02', name: '作品管理', desc: '审核 / 上下架 / 同步评审', path: '/contest/project' },
        { idx: '03', name: '投票管理', desc: '明细 / 榜单 / 防刷', path: '/contest/vote' },
        { idx: '04', name: '播客管理', desc: '音频内容', path: '/contest/podcast' },
        { idx: '05', name: '奖项配置', desc: '奖项与名额', path: '/contest/awards' },
        { idx: '06', name: '获奖公示', desc: '成绩发布', path: '/contest/result' },
        { idx: '07', name: '表单配置', desc: '动态投稿字段', path: '/contest/form' },
        ...(this.$auth.hasPermi('contest:registration:list') ? [{ idx: '08', name: '报名管理', desc: '报名方式 / 名单导入 / 参赛人员', path: '/contest/registration' }] : [])
      ]
    }
  },
  computed: {
    statCards() {
      const s = this.stats || {}
      return [
        { label: '参赛作品', value: s.total || 0, color: '#ad3606' },
        { label: '已提交', value: s.submitted || 0, color: '#c63d0b' },
        { label: '已入围', value: s.shortlisted || 0, color: '#995900' },
        { label: '获奖作品', value: s.awarded || 0, color: '#ad3606' }
      ]
    }
  },
  created() {
    portalHome().then(res => { this.stats = (res.data || {}).stats || {} }).catch(() => {})
  }
}
</script>

<style scoped>
.dash { padding: 24px; }
.dash-hero { display: flex; justify-content: space-between; align-items: flex-start; gap: 20px; padding: 28px 30px; border-radius: 8px; border: 1px solid #e9e1d8; background: linear-gradient(135deg, #ffffff, #fffdfa); position: relative; overflow: hidden; margin-bottom: 22px; }
.dash-hero::before { content: ""; position: absolute; right: -60px; top: -60px; width: 240px; height: 240px; border-radius: 50%; background: radial-gradient(circle, rgba(212,73,9,.22), transparent 70%); }
.dash-eyebrow { font-family: "JetBrains Mono", monospace; font-size: 12px; letter-spacing: .2em; color: #c63d0b; margin: 0 0 10px; }
.dash-title { font-size: 26px; font-weight: 900; color: #201d1c; margin: 0 0 8px; }
.dash-sub { font-size: 14px; color: #514841; margin: 0; }
.dash-live { display: inline-flex; align-items: center; gap: 8px; font-size: 12px; color: #147653; border: 1px solid #d6c9bd; padding: 6px 14px; border-radius: 999px; white-space: nowrap; position: relative; }
.dash-live .dot { width: 7px; height: 7px; border-radius: 50%; background: #147653; box-shadow: 0 0 12px rgba(26,126,84,.6); }
.stat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 26px; }
.stat-card { background: #ffffff; border: 1px solid #e9e1d8; border-top: 2px solid rgba(212,73,9,.5); border-radius: 6px; padding: 22px 24px; }
.stat-card .num { font-family: "JetBrains Mono", monospace; font-size: 40px; font-weight: 700; display: block; line-height: 1; font-variant-numeric: tabular-nums; }
.stat-card span { font-size: 13px; color: #514841; display: block; margin-top: 10px; }
.quick-title { font-size: 16px; font-weight: 800; color: #201d1c; margin: 0 0 14px; }
.quick-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
.quick-item { display: flex; align-items: center; gap: 16px; background: #ffffff; border: 1px solid #e9e1d8; border-radius: 6px; padding: 16px 20px; text-decoration: none; transition: all .2s; }
.quick-item:hover { border-color: #c63d0b; transform: translateY(-2px); box-shadow: 0 8px 24px rgba(0,0,0,.4); }
.q-idx { font-family: "JetBrains Mono", monospace; font-size: 18px; font-weight: 700; color: #c63d0b; }
.quick-item b { display: block; font-size: 15px; color: #201d1c; }
.quick-item small { display: block; font-size: 12px; color: #8E9DB8; margin-top: 2px; }
.q-arrow { margin-left: auto; color: #8E9DB8; transition: transform .2s; }
.quick-item:hover .q-arrow { color: #c63d0b; transform: translateX(4px); }
@media (max-width: 900px) { .stat-grid { grid-template-columns: repeat(2, 1fr); } .quick-grid { grid-template-columns: 1fr; } }
</style>