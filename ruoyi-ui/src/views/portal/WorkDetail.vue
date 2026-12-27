<template>
  <div class="detail" v-loading="loading">
    <template v-if="work">
      <div class="detail-nav">
        <el-button icon="el-icon-back" @click="$router.push('/portal/works')">返回作品广场</el-button>
      </div>
      <div class="detail-head p-reveal">
        <div class="head-main">
          <span class="p-tag" :class="work.track === 'A' ? 'p-tag-ink' : 'p-tag-gold'">{{ work.track }} 赛道</span>
          <h1 class="p-display">{{ work.projectName }}</h1>
          <p class="meta">{{ work.leaderName }} · {{ work.direction || '未分类' }} · 浏览 <span class="p-num">{{ work.viewCount || 0 }}</span></p>
        </div>
        <div class="head-actions">
          <el-button :type="voted ? 'info' : 'primary'" :disabled="!voteStatus.voteStageActive" @click="onVote">
            {{ voted ? '已投票（点击撤回）' : '投一票' }}
          </el-button>
          <el-button :type="work.favorited ? 'warning' : 'default'" @click="onFavorite">{{ work.favorited ? '已收藏' : '收藏' }}</el-button>
          <el-button @click="copyShare">复制分享链接</el-button>
        </div>
      </div>

      <div class="vote-bar p-card p-reveal p-d1">
        <span class="vote-count p-num">{{ voteCount }}</span><span class="vote-unit">票</span>
        <span class="vote-tip" v-if="voteStatus.voteStageActive">每人每作品限 1 票 · 今日剩余 <span class="p-num">{{ Math.max(0, (voteStatus.dailyLimit || 0) - (voteStatus.dailyUsed || 0)) }}</span> 票</span>
        <span class="vote-tip" v-else>投票尚未开始或已结束</span>
      </div>

      <section v-if="work.coverUrl" class="p-card block cover-block">
        <img class="work-cover" :src="isLocalResource(work.coverUrl) ? resourceUrl('cover') : $safeUrl(work.coverUrl)" alt="作品封面" @contextmenu.prevent>
      </section>

      <section class="p-card block p-reveal p-d2">
        <div class="p-section-head"><h2>作品简介</h2><span class="p-en">Overview</span></div>
        <p class="summary">{{ work.summary || '暂无简介' }}</p>
        <div class="links">
          <a v-if="work.workUrl" :href="$safeUrl(work.workUrl)" target="_blank" rel="noopener noreferrer" class="p-btn p-btn-sm">访问作品</a>
          <a v-if="work.demoUrl && !isLocalResource(work.demoUrl)" :href="$safeUrl(work.demoUrl)" target="_blank" rel="noopener noreferrer" class="p-btn p-btn-sm">观看外部演示</a>
          <a v-if="work.materialUrl" :href="isLocalResource(work.materialUrl) ? resourceUrl('material') : $safeUrl(work.materialUrl)" target="_blank" rel="noopener noreferrer" class="p-btn p-btn-sm p-btn-ghost">在线预览过程材料</a>
        </div>
        <video v-if="isLocalResource(work.demoUrl)" class="demo-player" :src="resourceUrl('demo')" controls controlsList="nodownload" preload="metadata" @contextmenu.prevent>当前浏览器不支持视频播放，请使用在线预览。</video>
        <p v-if="hasExternalResources" class="external-tip">第三方作品或视频由外部平台提供，其访问与下载规则不受本站控制。</p>
      </section>

      <section class="p-card block p-reveal p-d3">
        <div class="p-section-head"><h2>作品信息</h2><span class="p-en">Details</span></div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="作品方向">{{ work.direction || '—' }}</el-descriptions-item>
          <el-descriptions-item label="任课教师">{{ work.teacherName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ work.submitTime || '—' }}</el-descriptions-item>
          <el-descriptions-item label="团队负责人">{{ work.leaderName || '—' }}</el-descriptions-item>
          <el-descriptions-item v-for="f in formFields" :key="f.fieldKey" :label="f.fieldLabel">{{ displayForm(f) }}</el-descriptions-item>
        </el-descriptions>
      </section>

      <section class="p-card block p-reveal p-d4" v-if="work.teamMembers">
        <div class="p-section-head"><h2>成员分工</h2><span class="p-en">Team</span></div>
        <p class="summary">{{ work.teamMembers }}</p>
      </section>
    </template>
  </div>
</template>

<script>
import { workDetail, workByCode, formSchema, castVote, revokeVote, voteMyStatus, toggleFavorite } from '@/api/contest/portal'
import { getToken } from '@/utils/auth'
import { isLocalProjectResource, projectResourceUrl } from '@/utils/projectResource'

export default {
  name: 'PortalWorkDetail',
  data() {
    return { loading: true, work: null, formFields: [], formData: {}, voteStatus: {}, voteCount: 0 }
  },
  computed: {
    voted() {
      return this.work && (this.voteStatus.votedProjectIds || []).map(String).includes(String(this.work.projectId))
    },
    hasExternalResources() {
      if (!this.work) return false
      return Boolean(this.work.workUrl) || [this.work.demoUrl, this.work.materialUrl, this.work.coverUrl]
        .some(url => url && !isLocalProjectResource(url))
    }
  },
  watch: {
    '$route.params': { handler() { this.load() }, immediate: false }
  },
  created() { this.load() },
  methods: {
    isLocalResource: isLocalProjectResource,
    resourceUrl(type) {
      return projectResourceUrl(this.work.projectId, type)
    },
    load() {
      this.loading = true
      const p = this.$route.params
      const req = p.code ? workByCode(p.code) : workDetail(p.id)
      req.then(res => {
        this.work = res.data
        this.voteCount = this.work.voteCount || 0
        try { this.formData = JSON.parse(this.work.formData || '{}') } catch (e) { this.formData = {} }
        formSchema(this.work.track).then(r => { this.formFields = r.data || [] })
        if (getToken()) voteMyStatus().then(r => { this.voteStatus = r.data || {} })
      }).finally(() => { this.loading = false })
    },
    displayForm(f) {
      const v = this.formData[f.fieldKey]
      if (v == null || v === '') return '—'
      if (Array.isArray(v)) {
        return v.map(x => ((f.options || []).find(o => o.optionValue === x) || {}).optionLabel || x).join('、')
      }
      const opt = (f.options || []).find(o => o.optionValue === String(v))
      return opt ? opt.optionLabel : v
    },
    requireLogin() {
      if (!getToken()) {
        this.$router.push('/login?redirect=' + encodeURIComponent(this.$route.fullPath))
        return false
      }
      return true
    },
    onVote() {
      if (!this.requireLogin()) return
      const action = this.voted ? revokeVote(this.work.projectId) : castVote(this.work.projectId)
      action.then(res => {
        if (this.voted) {
          this.voteCount = Math.max(0, this.voteCount - 1)
          this.$message.success('已撤回投票')
        } else {
          this.voteCount = res.data.voteCount
          this.$message.success('投票成功')
        }
        voteMyStatus().then(r => { this.voteStatus = r.data || {} })
      })
    },
    onFavorite() {
      if (!this.requireLogin()) return
      toggleFavorite(this.work.projectId).then(res => {
        this.work.favorited = res.data
        this.$message.success(res.data ? '已收藏' : '已取消收藏')
      })
    },
    copyShare() {
      const url = location.origin + '/portal/works/s/' + this.work.shareCode
      if (navigator.clipboard) {
        navigator.clipboard.writeText(url).then(() => this.$message.success('分享链接已复制'))
      } else {
        this.$prompt('复制以下链接分享', '分享', { inputValue: url })
      }
    }
  }
}
</script>

<style scoped>
.detail-nav { margin-bottom: var(--sp-4); }
.detail-head { display: flex; justify-content: space-between; align-items: flex-start; gap: var(--sp-5); margin-bottom: var(--sp-5); flex-wrap: wrap; }
.head-main h1 { font-size: 38px; margin: var(--sp-3) 0 var(--sp-3); line-height: 1.2; }
.meta { color: var(--text-2); font-size: 14px; margin: 0; }
.head-actions { display: flex; gap: var(--sp-3); padding-top: var(--sp-6); }
.vote-bar { display: flex; align-items: baseline; gap: var(--sp-2); padding: var(--sp-4) var(--sp-5); margin-bottom: var(--sp-5); border-left: 3px solid var(--gold); }
.vote-count { font-size: 40px; font-weight: 600; color: var(--ink); line-height: 1; }
.vote-unit { font-size: 15px; color: var(--text-2); }
.vote-tip { margin-left: var(--sp-4); color: var(--text-3); font-size: 13px; }
.block { margin-bottom: var(--sp-5); }
.summary { color: var(--text-1); line-height: 1.9; white-space: pre-wrap; margin: 0; font-size: 15px; }
.links { margin-top: var(--sp-5); display: flex; gap: var(--sp-3); flex-wrap: wrap; }
.cover-block { padding: 0; overflow: hidden; }
.work-cover { display: block; width: 100%; max-height: 540px; object-fit: contain; background: var(--card-2); }
.demo-player { display: block; width: 100%; max-height: 640px; margin-top: var(--sp-5); background: #111; border-radius: var(--r-s); }
.external-tip { margin: var(--sp-3) 0 0; color: var(--text-3); font-size: 13px; line-height: 1.6; }
@media (max-width: 800px) { .head-main h1 { font-size: 28px; } .head-actions { padding-top: 0; } }
</style>