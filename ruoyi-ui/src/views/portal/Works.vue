<template>
  <div class="works">
    <div class="page-head p-reveal">
      <div class="head-left">
        <p class="p-eyebrow">Gallery · 作品广场</p>
        <h1 class="p-display">每一件作品，都是一次创造</h1>
      </div>
      <div class="head-count p-num" v-if="total">{{ total }}<small>件作品</small></div>
    </div>

    <div class="filters p-reveal p-d1">
      <el-input v-model="query.keyword" placeholder="搜索作品 / 作者" clearable style="width: 240px" @keyup.enter.native="load" @clear="load" />
      <el-radio-group v-model="query.track" size="small" @change="load">
        <el-radio-button label="">全部</el-radio-button>
        <el-radio-button v-for="(n,k) in tracks" :key="k" :label="k">{{ k }} · {{ n }}</el-radio-button>
      </el-radio-group>
      <el-radio-group v-model="sort" size="small" @change="load">
        <el-radio-button label="new">最新</el-radio-button>
        <el-radio-button label="hot">最热</el-radio-button>
      </el-radio-group>
    </div>

    <div class="grid" v-loading="loading">
      <div v-for="(w, i) in rows" :key="w.projectId" class="work-card p-reveal" :class="'p-d' + Math.min((i % 4) + 2, 6)" @click="$router.push('/portal/works/' + w.projectId)">
        <div class="cover" :style="coverStyle(w)">
          <template v-if="!w.coverUrl">
            <span class="cov-shape cov-c1"></span>
            <span class="cov-shape cov-c2"></span>
            <span class="cov-shape cov-c3"></span>
            <svg class="cov-net" viewBox="0 0 120 80" fill="none"><path d="M10 60 L40 30 L75 50 L105 20" stroke="#3B82F6" stroke-width="1.5" opacity=".5"/><circle cx="10" cy="60" r="3" fill="#3B82F6" opacity=".7"/><circle cx="40" cy="30" r="3" fill="#34D399" opacity=".8"/><circle cx="75" cy="50" r="3" fill="#ad4a0c" opacity=".8"/><circle cx="105" cy="20" r="3" fill="#3B82F6" opacity=".7"/></svg>
            <span class="cover-ph">{{ w.projectName.slice(0, 1) }}</span>
          </template>
          <span class="track-tag p-tag" :class="w.track === 'A' ? 'p-tag-ink' : 'p-tag-gold'">{{ w.track }} 赛道</span>
        </div>
        <div class="work-body">
          <h3 class="work-name">{{ w.projectName }}</h3>
          <p class="work-summary">{{ w.summary || '暂无简介' }}</p>
          <div class="work-meta">
            <span class="meta-leader">{{ w.leaderName }}</span>
            <span class="meta-right p-num">♥ {{ w.favoriteCount || 0 }} · {{ w.voteCount || 0 }} 票</span>
          </div>
        </div>
      </div>
      <div v-if="!loading && !rows.length" class="p-empty">暂无作品，快来投出第一件作品吧</div>
    </div>

    <pagination v-show="total > 0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />
  </div>
</template>

<script>
import { plazaWorks } from '@/api/contest/portal'
import { isLocalProjectResource, projectResourceUrl } from '@/utils/projectResource'

import { trackOptions } from '@/api/contest/review'
export default {
  mixins: [trackOptions],
  name: 'PortalWorks',
  data() {
    return {
      loading: false,
      rows: [],
      total: 0,
      sort: 'new',
      query: { pageNum: 1, pageSize: 12, keyword: '', track: '' }
    }
  },
  created() { this.load() },
  methods: {
    coverStyle(work) {
      if (!work.coverUrl) return {}
      const url = isLocalProjectResource(work.coverUrl)
        ? projectResourceUrl(work.projectId, 'cover')
        : this.$safeUrl(work.coverUrl)
      return url === '#' ? {} : { backgroundImage: `url(${JSON.stringify(url)})` }
    },
    load() {
      this.loading = true
      const params = { ...this.query, orderByVote: this.sort === 'hot' || undefined }
      plazaWorks(params).then(res => {
        this.rows = res.rows || []
        this.total = res.total || 0
      }).finally(() => { this.loading = false })
    }
  }
}
</script>

<style scoped>
.page-head { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: flex-end; margin-bottom: var(--sp-5); gap: var(--sp-4); }
.head-left { min-width: 0; }
.head-left .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0; line-height: 1.2; }
.head-count { font-size: 40px; font-weight: 600; color: var(--ink); line-height: 1; white-space: nowrap; flex-shrink: 0; }
.head-count small { font-size: 13px; color: var(--text-3); font-weight: 400; margin-left: 6px; font-family: var(--font-body); }
.filters { display: flex; gap: var(--sp-3); align-items: center; flex-wrap: wrap; padding-bottom: var(--sp-5); border-bottom: 1px solid var(--line); margin-bottom: var(--sp-5); }
.grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: var(--sp-4); min-height: 200px; }
.work-card { background: var(--card); border: 1px solid var(--line); border-radius: var(--r-s); overflow: hidden; cursor: pointer; transition: border-color var(--dur) var(--ease), transform var(--dur) var(--ease), box-shadow var(--dur) var(--ease); }
.work-card:hover { border-color: var(--neon-cyan); transform: translateY(-4px); box-shadow: 0 0 22px rgba(212,73,9,.28), var(--shadow-2); }
.cover { height: 140px; background: linear-gradient(135deg, #fff2e5 0%, #ffe1bd 100%); background-size: cover; background-position: center; position: relative; display: flex; align-items: center; justify-content: center; overflow: hidden; }
.cov-shape { position: absolute; border-radius: 50%; }
.cov-c1 { width: 70px; height: 70px; background: rgba(212,73,9,.22); top: -20px; right: -10px; filter: blur(2px); }
.cov-c2 { width: 40px; height: 40px; background: rgba(235,137,35,.20); bottom: 12px; left: 14px; filter: blur(1px); }
.cov-c3 { width: 22px; height: 22px; background: rgba(26,126,84,.26); top: 20px; left: 30px; }
.cov-net { position: absolute; right: 8px; bottom: 6px; width: 96px; height: 64px; }
.work-card:nth-child(4n+2) .cover { filter: hue-rotate(45deg); }
.work-card:nth-child(4n+3) .cover { filter: hue-rotate(90deg); }
.work-card:nth-child(4n+4) .cover { filter: hue-rotate(160deg); }
.cover-ph { font-family: var(--font-display); font-size: 44px; font-weight: 900; color: var(--ink-2); opacity: .1; position: absolute; right: 12px; bottom: 2px; z-index: 0; }
.work-card:hover .cov-c1 { transform: scale(1.15); } .work-card:hover .cov-c2 { transform: translateY(-4px); }
.cov-shape { transition: transform var(--dur) var(--ease); }
.track-tag { position: absolute; top: 10px; left: 10px; }
.work-body { padding: var(--sp-4) var(--sp-4) var(--sp-4); }
.work-name { font-family: var(--font-display); font-weight: 900; font-size: 17px; margin: 0 0 var(--sp-2); color: var(--text-1); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; transition: color var(--dur-fast); }
.work-card:hover .work-name { color: var(--ink); }
.work-summary { font-size: 13px; color: var(--text-2); margin: 0 0 var(--sp-3); height: 38px; overflow: hidden; line-height: 1.5; }
.work-meta { display: flex; justify-content: space-between; align-items: center; font-size: 12px; color: var(--text-2); border-top: 1px solid var(--line); padding-top: var(--sp-3); }
.meta-leader { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.meta-right { color: var(--text-3); }
@media (max-width: 1100px) { .grid { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 800px) { .grid { grid-template-columns: repeat(2, 1fr); } .page-head h1 { font-size: 26px; } }
@media (max-width: 520px) {
  .grid { grid-template-columns: 1fr; }
  .page-head { align-items: center; gap: var(--sp-2); }
  .head-count { font-size: 28px; }
  .head-count small { font-size: 12px; }
}
</style>