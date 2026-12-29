<template>
  <div class="workbench">
    <div class="wb-head p-reveal">
      <div>
        <p class="p-eyebrow">EXPERT CONSOLE · 专家评审工作台</p>
        <h1 class="p-display">你好，{{ expert.realName || '专家' }} <small v-if="expert.groupName">· {{ expert.groupName }}</small></h1>
      </div>
      <router-link to="/portal/account-security" class="p-btn p-btn-sm p-btn-ghost account-security-link">账号安全</router-link>
    </div>

    <div class="wb-grid">
      <!-- 作品列表 -->
      <div class="wb-list p-card p-panel">
        <div class="wb-list-head">待评作品 <span class="p-num">{{ works.length }}</span></div>
        <div v-for="w in works" :key="w.projectId" class="wb-item" :class="{active: current && current.projectId===w.projectId}" @click="select(w)">
          <div class="wb-item-name">{{ w.projectName }}</div>
          <div class="wb-item-meta"><span class="p-tag" :class="w.track==='A'?'p-tag-ink':'p-tag-gold'">{{ w.track }}</span><span class="wb-done" v-if="scoredMap[w.projectId]">✓ 已评</span></div>
        </div>
        <div v-if="!works.length" class="p-empty">// 暂无分配给您的作品</div>
      </div>

      <!-- 打分面板 -->
      <div class="wb-score p-card p-panel" v-if="current && subs.length">
        <div class="wb-work-head">
          <h2>{{ current.projectName }}</h2>
          <p class="wb-work-meta">{{ current.track }} 赛道 · {{ current.direction || '未分类' }} · {{ current.author || '盲评（身份已隐藏）' }}</p>
          <p class="wb-summary">{{ current.summary }}</p>
          <div class="wb-links">
            <a v-if="current.workUrl" :href="$safeUrl(current.workUrl)" target="_blank" rel="noopener noreferrer" class="p-btn p-btn-sm">访问作品 ↗</a>
            <a v-for="material in links" :key="material.materialId" :href="materialUrl(material)" target="_blank" rel="noopener noreferrer" class="p-btn p-btn-sm p-btn-ghost">{{ material.materialName || '过程材料' }}</a>
            <a v-if="current.demoUrl && !isLocalResource(current.demoUrl)" :href="$safeUrl(current.demoUrl)" target="_blank" rel="noopener noreferrer" class="p-btn p-btn-sm">观看外部演示 ↗</a>
            <a v-if="current.materialUrl" :href="resourceUrl('material')" target="_blank" rel="noopener noreferrer" class="p-btn p-btn-sm p-btn-ghost">在线预览材料 ↗</a>
          </div>
          <video v-if="isLocalResource(current.demoUrl)" class="expert-player" :src="resourceUrl('demo')" controls controlsList="nodownload" preload="metadata" @contextmenu.prevent />
        </div>

        <el-divider content-position="left">评分维度（{{ 100 }} 分制 · 折算百分制）</el-divider>
        <div v-for="(d,i) in config.dimensions" :key="i" class="dim-row">
          <div class="dim-info">
            <div class="dim-name">{{ d.name }} <span class="dim-max">/ {{ d.max }}</span> <span class="dim-ev">{{ evLabels[d.ev] }}</span></div>
            <div class="dim-desc">{{ d.desc }}</div>
            <div class="dim-bands" v-if="d.bands && d.bands.length">
              <button v-for="(b,bi) in d.bands" :key="bi" type="button" class="dim-band" :class="{active: bandActive(i,b)}" @click="applyBand(i,b)">
                {{ (config.bandLabels && config.bandLabels[bi]) || ['优秀','良好','合格','待改进'][bi] }} {{ b[0] }}–{{ b[1] }}
              </button>
            </div>
          </div>
          <div class="dim-input">
            <el-input-number v-model="subs[i].v" :min="0" :max="d.max" :precision="config.precision" :disabled="subs[i].miss" size="small" controls-position="right" />
            <el-checkbox v-model="subs[i].miss" @change="onMiss(i)">材料缺失</el-checkbox>
          </div>
        </div>

        <p>缺失材料按{{ {zero:'该项零分',scale:'其余项折算',return:'退回补充，请在评语中说明'}[config.missing] }}处理</p>
        <el-divider content-position="left">扣分项</el-divider>
        <el-checkbox-group v-model="deductions">
          <el-checkbox v-for="d in config.deductions" :key="d.key" :label="d.key" class="ded-item">{{ d.label }}（−{{ d.points }}）</el-checkbox>
        </el-checkbox-group>

        <el-divider content-position="left">一票否决（取消评奖资格，须填依据）</el-divider>
        <el-checkbox-group v-model="redlines">
          <el-checkbox v-for="(r,i) in config.redlines" :key="i" :label="i" class="ded-item redline">{{ r }}</el-checkbox>
        </el-checkbox-group>
        <el-input v-if="redlines.length" type="textarea" :rows="2" v-model="redlineNote" placeholder="否决依据（必填）" style="margin-top:8px" />

        <el-divider content-position="left">评语</el-divider>
        <el-input type="textarea" :rows="3" v-model="comment" :placeholder="config.requireComment?'评审意见（必填）':'评审意见（选填）'" />

        <div class="wb-total">
          <span>折算总分</span>
          <b class="p-num" :class="{warn: redlines.length}">{{ previewTotal }}</b>
          <span class="wb-total-sub">扣分 −{{ deductionTotal }}</span>
        </div>
        <div class="wb-actions">
          <el-button type="primary" :loading="submitting" :disabled="current.finalized" @click="submit">{{ current.finalized?'已定稿':'提交评分' }}</el-button>
        </div>
      </div>
      <div class="wb-score p-card wb-empty" v-else>
        <div class="wb-empty-icon">✎</div>
        <div class="wb-empty-title">选择一件作品开始评审</div>
        <div class="wb-empty-sub">从左侧待评列表点击作品，按维度打分并提交</div>
      </div>
    </div>
  </div>
</template>

<script>
import request from '@/utils/request'
import { expertMe, expertMyWorks, expertMyScore, expertSubmitScore, reviewConfig } from '@/api/contest/review'
import { isLocalProjectResource, projectResourceUrl, materialResourceUrl } from '@/utils/projectResource'

export default {
  name: 'ExpertWorkbench',
  data() {
    return { links:[], expert: {}, works: [], scoredMap: {}, current: null, config: { dimensions: [], deductions: [], redlines: [], totalMax: 100 }, subs: [], deductions: [], redlines: [], redlineNote: '', comment: '', submitting: false, evLabels: { work: '看作品', material: '看材料', declare: '声明核验' } }
  },
  computed: {
    deductionTotal() { return (this.config.deductions || []).filter(d => this.deductions.includes(d.key)).reduce((a, d) => a + d.points, 0) },
    previewTotal() {
      let earned = 0, maxSum = 0, n = 0
      this.subs.forEach((s, i) => { if (!s.miss && s.v != null && this.config.dimensions[i]) { earned += Number(s.v); maxSum += this.config.dimensions[i].max; n++ } })
      if (this.config.missing==='zero') maxSum=100
      if (this.config.missing==='return' && this.subs.some(s=>s.miss)) return '待补充'
      if (!n) return '—'
      return Math.max(0, Math.round((earned / maxSum * 100 - this.deductionTotal) * 100) / 100).toFixed(2)
    }
  },
  created() {
    expertMe().then(r => { if (r.code === 200) this.expert = r.data; else this.$message.error(r.msg) })
    this.loadWorks()
  },
  methods: {
    isLocalResource: isLocalProjectResource,
    resourceUrl(type) {
      const url = this.current && this.current[type + 'Url']
      return isLocalProjectResource(url) ? projectResourceUrl(this.current.projectId, type) : this.$safeUrl(url)
    },
    materialUrl(material) {
      return isLocalProjectResource(material.fileUrl)
        ? materialResourceUrl(this.current.projectId, material.materialId)
        : this.$safeUrl(material.fileUrl)
    },
    loadWorks() { expertMyWorks().then(r => { this.works = r.data || []; this.works.forEach(w => { expertMyScore(w.projectId).then(sr => { if (sr.data) this.$set(this.scoredMap, w.projectId, true) }) }) }) },
    select(w) {
      this.current = w; this.subs=[]; this.links=[]
      request({url:'/portal/expert/materials/'+w.projectId}).then(r=>{ if(this.current===w) this.links=r.data })
      reviewConfig(w.track).then(r => {
        if (this.current!==w) return
        this.config = r.data
        const unit=10**(-this.config.precision)
        this.config.dimensions.forEach(d=>{
          const bounds=[d.max+unit,...this.config.thresholds.map(t=>Math.ceil(d.max*t/100/unit-1e-8)*unit),0]
          d.bands=bounds.slice(1).map((v,i)=>[+v.toFixed(2),+Math.max(v,bounds[i]-unit).toFixed(2)])
        })
        this.subs = this.config.dimensions.map(() => ({ v: null, miss: false }))
        this.deductions = []; this.redlines = []; this.redlineNote = ''; this.comment = ''
        expertMyScore(w.projectId).then(sr => {
          if (this.current!==w) return
          const s = sr.data
          if (s) {
            try { const arr = JSON.parse(s.subs || '[]'); arr.forEach((it, i) => { if (this.subs[i]) { this.subs[i].v = it.v; this.subs[i].miss = !!it.miss } }) } catch (e) { /* 历史评分格式不兼容时保持空评分 */ }
            this.deductions = (s.deductions || '').split(',').filter(Boolean)
            this.redlines = (s.redlines || '').split(',').filter(Boolean).map(Number)
            this.redlineNote = s.redlineNote || ''; this.comment = s.comment || ''
          }
        })
      })
    },
    onMiss(i) { if (this.subs[i].miss) this.subs[i].v = null },
    applyBand(i, b) { this.subs[i].miss = false; this.subs[i].v = +((b[0]+b[1])/2).toFixed(this.config.precision) },
    bandActive(i, b) { const s = this.subs[i]; return !!s && !s.miss && s.v != null && Number(s.v) >= b[0] && Number(s.v) <= b[1] },
    submit() {
      if (this.config.requireComment && !this.comment.trim()) return this.$message.warning("请填写评语")
      if (this.redlines.length && !this.redlineNote.trim()) { this.$message.warning('勾选一票否决须填写依据'); return }
      const anyEmpty = this.subs.some(s => !s.miss && s.v == null)
      const anyScored = this.subs.some(s => !s.miss && s.v != null)
      const returning=this.config.missing==='return' && this.subs.some(s=>s.miss)
      if (anyEmpty && !returning && !this.redlines.length) { this.$message.warning('每个维度须打分或勾选材料缺失'); return }
      if (anyEmpty && anyScored && this.redlines.length) { this.$message.warning('仅标红线时请全部留空，或全部打完'); return }
      this.submitting = true
      const projectId=this.current.projectId
      expertSubmitScore(projectId, { version:this.config.version, subs: this.subs, deductions: this.deductions, redlines: this.redlines, redline_note: this.redlineNote, comment: this.comment }).then(r => {
        if (r.code === 200) { this.$message.success('评分已提交'); this.$set(this.scoredMap, projectId, true) } else this.$message.error(r.msg)
      }).finally(() => this.submitting = false)
    }
  }
}
</script>

<style scoped>
.workbench { display: flex; flex-direction: column; gap: var(--sp-5); }
.wb-head { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: flex-start; gap: var(--sp-4); }
.wb-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.account-security-link { flex: none; text-decoration: none; }
.wb-head h1 { font-size: 26px; margin: 0; }
.wb-head small { font-size: 15px; color: var(--neon-cyan); font-weight: 600; }
.wb-grid { display: grid; grid-template-columns: 280px 1fr; gap: var(--sp-5); align-items: start; }
.wb-list { padding: var(--sp-4); max-height: 78vh; overflow-y: auto; position: sticky; top: 84px; }
.wb-list-head { font-family: var(--font-mono); font-size: 13px; color: var(--text-2); margin-bottom: var(--sp-3); display: flex; justify-content: space-between; }
.wb-item { padding: 12px; border: 1px solid var(--line); border-radius: var(--r-s); margin-bottom: 8px; cursor: pointer; transition: all var(--dur-fast); }
.wb-item:hover { border-color: var(--line-2); }
.wb-item.active { border-color: var(--neon-cyan); background: var(--ink-soft); }
.wb-item-name { font-size: 14px; color: var(--text-1); font-weight: 600; margin-bottom: 6px; }
.wb-item-meta { display: flex; align-items: center; gap: 8px; }
.wb-done { font-size: 11px; color: var(--neon-green); font-family: var(--font-mono); }
.wb-score { padding: var(--sp-6); }
.wb-work-head h2 { font-family: var(--font-display); font-weight: 900; font-size: 22px; color: var(--text-1); margin: 0 0 6px; }
.wb-work-meta { font-family: var(--font-mono); font-size: 12px; color: var(--text-3); margin: 0 0 8px; }
.wb-summary { font-size: 14px; color: var(--text-2); line-height: 1.7; margin: 0 0 12px; }
.wb-links { display: flex; gap: 10px; flex-wrap: wrap; }
.expert-player { display: block; width: 100%; max-height: 520px; margin: 14px 0; background: #111; }
.dim-row { display: flex; justify-content: space-between; gap: 16px; padding: 12px 0; border-bottom: 1px dashed var(--line); align-items: flex-start; }
.dim-info { flex: 1; }
.dim-name { font-size: 14px; font-weight: 700; color: var(--text-1); }
.dim-max { color: var(--neon-cyan); font-family: var(--font-mono); }
.dim-ev { font-size: 10px; color: var(--text-3); border: 1px solid var(--line-2); padding: 1px 6px; border-radius: 4px; margin-left: 6px; }
.dim-desc { font-size: 12px; color: var(--text-3); margin-top: 4px; line-height: 1.5; }
.dim-bands { display: flex; flex-wrap: wrap; gap: 5px; margin-top: 8px; }
.dim-band { appearance: none; border: 1px solid var(--line); background: var(--card-2); color: var(--text-3); border-radius: 4px; padding: 3px 7px; font-size: 11px; cursor: pointer; transition: all var(--dur-fast); }
.dim-band:hover { border-color: var(--neon-cyan); color: var(--text-1); }
.dim-band.active { border-color: var(--neon-cyan); color: var(--neon-cyan); background: var(--ink-soft); }
.dim-input { display: flex; flex-direction: column; align-items: flex-end; gap: 6px; min-width: 150px; }
.ded-item { display: block; margin: 6px 0; color: var(--text-2); }
.redline { color: var(--danger); }
.wb-total { display: flex; align-items: baseline; gap: 12px; margin-top: var(--sp-5); padding: var(--sp-4); background: var(--card-2); border-radius: var(--r-s); border: 1px solid var(--line-2); }
.wb-total span { font-size: 13px; color: var(--text-2); }
.wb-total b { font-size: 36px; color: var(--neon-cyan); }
.wb-total b.warn { color: var(--danger); }
.wb-total-sub { margin-left: auto; font-family: var(--font-mono); }
.wb-actions { margin-top: var(--sp-4); }
.wb-empty { display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 420px; text-align: center; gap: 10px; }
.wb-empty-icon { width: 64px; height: 64px; border-radius: 50%; border: 1px solid var(--line-2); background: var(--ink-soft); color: var(--neon-cyan); font-size: 28px; display: flex; align-items: center; justify-content: center; box-shadow: var(--glow-cyan); }
.wb-empty-title { font-family: var(--font-display); font-weight: 900; font-size: 18px; color: var(--text-1); }
.wb-empty-sub { font-family: var(--font-mono); font-size: 13px; color: var(--text-2); }
@media (max-width: 900px) { .wb-grid { grid-template-columns: 1fr; } .wb-list { max-height: none; position: static; } }
</style>