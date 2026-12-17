<template>
  <div class="podcast">
    <div class="page-head p-reveal">
      <p class="p-eyebrow">Podcast · 大赛播客</p>
      <h1 class="p-display">听见创造的声音</h1>
    </div>
    <div class="pod-grid" v-loading="loading">
      <div v-for="(p, i) in list" :key="p.podcastId" class="pod-card p-reveal" :class="'p-d' + Math.min((i % 3) + 2, 6)">
        <div class="pod-cover" :style="p.coverUrl ? { backgroundImage: 'url(' + p.coverUrl + ')' } : {}">
          <el-button class="play-btn" circle icon="el-icon-video-play" @click="play(p)" />
        </div>
        <div class="pod-body">
          <h3>{{ p.title }}</h3>
          <p class="pod-desc">{{ p.description || '暂无简介' }}</p>
          <div class="pod-meta">
            <span class="p-num">{{ fmtDur(p.duration) }} · 播放 {{ p.playCount || 0 }}</span>
            <el-button size="mini" type="text" @click="fav(p)">{{ p.favorited ? '已收藏' : '收藏' }}</el-button>
          </div>
        </div>
      </div>
      <div v-if="!loading && !list.length" class="p-empty">播客内容筹备中</div>
    </div>

    <div class="player p-card" v-if="playing">
      <div class="player-title">正在播放 · {{ playing.title }}</div>
      <audio ref="audio" :src="playing.audioUrl" controls autoplay style="width: 100%" />
    </div>
  </div>
</template>

<script>
import { podcastList, podcastPlay, togglePodcastFavorite } from '@/api/contest/portal'
import { getToken } from '@/utils/auth'

export default {
  name: 'PortalPodcast',
  data() {
    return { loading: false, list: [], playing: null }
  },
  created() {
    this.loading = true
    podcastList().then(res => { this.list = res.data || [] }).finally(() => { this.loading = false })
  },
  methods: {
    fmtDur(s) {
      if (!s) return '--:--'
      const m = Math.floor(s / 60), sec = s % 60
      return m + ':' + String(sec).padStart(2, '0')
    },
    play(p) {
      this.playing = p
      podcastPlay(p.podcastId).then(() => { p.playCount = (p.playCount || 0) + 1 })
    },
    fav(p) {
      if (!getToken()) {
        this.$router.push('/login?redirect=' + encodeURIComponent(this.$route.fullPath))
        return
      }
      togglePodcastFavorite(p.podcastId).then(res => {
        this.$set(p, 'favorited', res.data)
        this.$message.success(res.data ? '已收藏' : '已取消收藏')
      })
    }
  }
}
</script>

<style scoped>
.page-head { margin-bottom: var(--sp-5); }
.page-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0; }
.pod-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: var(--sp-4); }
.pod-card { background: var(--card); border: 1px solid var(--line); border-radius: var(--r-s); overflow: hidden; transition: border-color var(--dur) var(--ease), transform var(--dur) var(--ease), box-shadow var(--dur) var(--ease); }
.pod-card:hover { border-color: var(--ink); transform: translateY(-4px); box-shadow: var(--shadow-2); }
.pod-cover { height: 150px; background: linear-gradient(135deg, #fff2e5, #ffe1bd); background-size: cover; background-position: center; display: flex; align-items: center; justify-content: center; position: relative; }
.pod-cover::before { content: ""; position: absolute; inset: 0; background: radial-gradient(120px 80px at 70% 30%, rgba(59,130,246,.25), transparent 70%); }
.play-btn { font-size: 22px; background: var(--ink); border-color: var(--ink); color: #fff; position: relative; box-shadow: var(--glow-blue); }
.play-btn:hover { background: var(--ink-2); border-color: var(--ink-2); color: #fff; }
.pod-body { padding: var(--sp-4) var(--sp-4); }
.pod-body h3 { font-family: var(--font-display); font-weight: 900; margin: 0 0 var(--sp-2); font-size: 17px; color: var(--ink); }
.pod-desc { font-size: 13px; color: var(--text-2); height: 38px; overflow: hidden; margin: 0 0 var(--sp-3); line-height: 1.5; }
.pod-meta { display: flex; justify-content: space-between; align-items: center; font-size: 12px; color: var(--text-3); border-top: 1px solid var(--line); padding-top: var(--sp-3); }
.player { margin-top: var(--sp-5); padding: var(--sp-4) var(--sp-5); border-left: 3px solid var(--gold); }
.player-title { font-size: 14px; color: var(--text-2); margin-bottom: var(--sp-3); font-weight: 600; }
@media (max-width: 900px) { .pod-grid { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 560px) { .pod-grid { grid-template-columns: 1fr; } }
</style>