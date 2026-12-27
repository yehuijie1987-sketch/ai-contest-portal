<template>
  <div class="home">
    <section class="hero">
      <div class="wrap">
        <div class="copy">
          <h1><b class="year">2026<svg viewBox="0 0 50 50" aria-hidden="true"><g stroke="#ff6a20" stroke-width="4"><path d="M25 1v16" transform="rotate(0.0 25 25)"/><path d="M25 1v16" transform="rotate(22.5 25 25)"/><path d="M25 1v16" transform="rotate(45.0 25 25)"/><path d="M25 1v16" transform="rotate(67.5 25 25)"/><path d="M25 1v16" transform="rotate(90.0 25 25)"/><path d="M25 1v16" transform="rotate(112.5 25 25)"/><path d="M25 1v16" transform="rotate(135.0 25 25)"/><path d="M25 1v16" transform="rotate(157.5 25 25)"/><path d="M25 1v16" transform="rotate(180.0 25 25)"/><path d="M25 1v16" transform="rotate(202.5 25 25)"/><path d="M25 1v16" transform="rotate(225.0 25 25)"/><path d="M25 1v16" transform="rotate(247.5 25 25)"/><path d="M25 1v16" transform="rotate(270.0 25 25)"/><path d="M25 1v16" transform="rotate(292.5 25 25)"/><path d="M25 1v16" transform="rotate(315.0 25 25)"/><path d="M25 1v16" transform="rotate(337.5 25 25)"/></g></svg></b>高校<span>AI</span>创新大赛</h1>
          <div class="status">
            <b>{{ registrationLabel }}</b>
            <span>{{ registration.contestName }}</span>
          </div>
          <div class="hero-actions">
            <router-link v-if="isExpert" to="/portal/review" class="p-btn">进入专家评审</router-link>
            <template v-else>
              <router-link to="/portal/registration" class="p-btn">{{ $store.getters.token ? '立即参赛' : registration.open ? '立即报名' : '查看报名' }}</router-link>
            </template>
            <router-link v-if="registration.worksEnabled !== false" to="/portal/works" class="p-btn p-btn-ghost">作品广场</router-link>
          </div>
        </div>
        <div class="exhibit" aria-hidden="true"><div class="ribs"></div><i class="arch a"></i><i class="arch b"></i><i class="arch c"></i><i class="arch d"></i><i class="arch e"></i><i class="arch f"></i><div class="plinth base"></div><div class="plinth topside"></div><div class="trophy"><img width="1740" height="1357" alt="" src="/contest-cup.webp"><i class="glint" style="--x:32%;--y:23%;--w:11%;--delay:-0s"></i><i class="glint" style="--x:54%;--y:47%;--w:9%;--delay:-1s"></i><i class="glint" style="--x:75%;--y:16%;--w:8%;--delay:-2s"></i><i class="glint" style="--x:48%;--y:78%;--w:6%;--delay:-3s"></i></div></div>
      </div>
    </section>

    <section v-if="!isExpert" class="wrap participate-guide p-card" aria-label="参赛步骤">
      <router-link to="/portal/registration" class="guide-step">
        <span class="guide-index">01</span>
        <div><strong>报名与组队</strong><p>{{ teamStatus }}</p></div>
        <span class="guide-arrow">→</span>
      </router-link>
      <router-link to="/portal/my-works" class="guide-step">
        <span class="guide-index">02</span>
        <div><strong>提交作品</strong><p>{{ workStatus }}</p></div>
        <span class="guide-arrow">→</span>
      </router-link>
      <router-link to="/portal/progress" class="guide-step">
        <span class="guide-index">03</span>
        <div><strong>查看评审与公示</strong><p>{{ resultStatus }}</p></div>
        <span class="guide-arrow">→</span>
      </router-link>
    </section>

    <router-link to="/portal/progress" class="timeline wrap p-card" v-if="stages.length">
      <div v-for="(s,i) in stages" :key="s.stageId" class="step" :class="{ active: current && current.stageCode === s.stageCode }">
        <i :class="isDone(s) ? 'el-icon-check' : ''">{{ isDone(s) ? '' : i+1 }}</i>
        <div>{{ s.stageName }}<small>{{ fmt(s.startTime) }} – {{ fmt(s.endTime) }}</small></div>
      </div>
    </router-link>
    <div class="wrap stats" v-if="stats">
      <span v-for="(label,key) in {total:'参赛作品',submitted:'已提交',awarded:'获奖作品'}" :key="key">{{ label }} <count-to :start-val="0" :end-val="stats[key] || 0" :duration="900" /></span>
    </div>
    <div class="wrap two-col">
      <!-- 公告：终端日志 -->
      <section class="p-card p-panel p-reveal p-d3">
        <div class="p-section-head"><span class="p-index">02</span><h2>大赛公告</h2><span class="p-en">// bulletin</span></div>
        <ul class="notice-list">
          <li v-for="(n, i) in notices" :key="n.noticeId">
            <span class="notice-idx p-num">&gt;{{ String(i + 1).padStart(2, '0') }}</span>
            <span class="notice-title">{{ n.noticeTitle }}</span>
            <span class="notice-time p-num">{{ (n.createTime || '').slice(0, 10) }}</span>
          </li>
          <li v-if="!notices.length" class="p-empty">// 暂无公告</li>
        </ul>
      </section>
      <!-- 人气榜：排行榜 -->
      <section class="p-card p-panel p-reveal p-d4">
        <div class="p-section-head"><span class="p-index">03</span><h2>人气榜</h2><span class="p-en">// ranking</span></div>
        <ol class="rank-list">
          <li v-for="r in ranking" :key="r.projectId">
            <span class="rank-no p-num" :class="'top' + r.rank">{{ r.rank }}</span>
            <router-link :to="'/portal/works/' + r.projectId" class="rank-name">{{ r.projectName }}</router-link>
            <span class="rank-votes p-num">{{ r.voteCount }}<small>票</small></span>
          </li>
          <li v-if="!ranking.length" class="p-empty">暂无投票数据</li>
        </ol>
        <router-link to="/portal/vote" class="more-link p-mono">查看完整榜单 →</router-link>
      </section>
    </div>
  </div>
</template>

<script>
import { portalHome, registrationInfo, submissionInfo } from '@/api/contest/portal'
import CountTo from 'vue-count-to'

export default {
  name: 'PortalHome',
  components: { CountTo },
  data() { return { registration: {}, submission: {}, stages: [], current: null, stats: null, notices: [], ranking: [] } },
  computed: {
    isExpert() {
      return (this.$store.getters.roles || []).includes('expert')
    },
    registrationLabel() {
      if (!this.registration.mode) return '赛事信息'
      if (this.registration.mode === 'import') return '名单导入报名'
      if (!this.registration.open && this.current) return this.current.stageName + '进行中'
      return this.registration.open ? '自主报名进行中' : '自主报名未开放'
    },
    teamStatus() {
      if (!this.$store.getters.token) return '登录后创建队伍或使用邀请码加入'
      if (!this.submission.teamName) return '完善报名信息，创建或加入队伍'
      return this.submission.ready ? `已就绪：${this.submission.teamName}` : `待完善：${this.submission.teamName}`
    },
    workStatus() {
      if (!this.$store.getters.token) return '报名完成后提交作品和材料'
      if (this.submission.canEdit) return '投稿进行中，可编辑并提交'
      return '查看我的作品与投稿状态'
    },
    resultStatus() {
      return this.current ? `当前阶段：${this.current.stageName}` : '查看赛程、评审进度与获奖公示'
    }
  },
  created() {
    registrationInfo().then(res => { this.registration = res.data || {} })
    if (this.$store.getters.token && !(this.$store.getters.roles || []).length) {
      this.$store.dispatch('GetInfo').catch(() => {}).finally(this.loadSubmissionWhenTeam)
    } else {
      this.loadSubmissionWhenTeam()
    }
    portalHome().then(res => {
      const d = res.data || {}
      this.stages = d.stages || []; this.current = d.currentStage; this.stats = d.stats
      this.notices = d.notices || []; this.ranking = d.ranking || []
    })
  },
  methods: {
    loadSubmissionWhenTeam() {
      const roles = this.$store.getters.roles || []
      if (!this.$store.getters.token || !roles.includes('team')) return
      submissionInfo().then(res => { this.submission = res.data || {} }).catch(() => {})
    },
    fmt(t) { return t ? String(t).slice(5, 10) : '' },
    isDone(s) { return s.endTime && new Date(s.endTime.replace(/-/g, '/')) < new Date() }
  }
}
</script>

<style scoped>
.wrap { width:min(1200px,92%); margin:0 auto; }
.hero{position:relative;isolation:isolate;overflow:hidden;background:linear-gradient(126deg,#ece6de 0,#fffcf8 15%,#fffdfa 37%,#f7eee4 62%,#f6d7b8 94%)}
.hero:before{content:"";position:absolute;inset:0;background:linear-gradient(128deg,#fff0 3%,#a9947b0e 7%,#fff9 8%,#fff9 12%,#d6c7b73d 13%,transparent 21% 38%,#e1cbb422 40%,#fff9 41%,#fff8 50%,#ffe8c900 53%);filter:blur(7px);z-index:-2}
.hero:after{content:"";position:absolute;bottom:0;left:0;right:0;height:26%;mask-image:linear-gradient(transparent,black 52%);z-index:-1;background:linear-gradient(180deg,#fff8ef96,#fcfaf7),linear-gradient(95deg,#fcfaf7 7%,#fff8ef26 50%,#f2d6bd 96%)}
.hero .wrap{position:relative;display:flex;align-items:center;min-height:clamp(505px,39.7vw,585px);padding:42px 0 113px}
.copy{position:relative;z-index:3}
.hero h1{font-size:clamp(43px,5.1vw,73px);line-height:1.16;letter-spacing:-.035em;margin:0 0 26px;font-weight:900}
.hero h1 span{font-family:"Avenir Next",Arial,sans-serif;display:inline-block;margin:0 .14em;letter-spacing:-.026em;font-size:1.05em;font-weight:900;color:inherit}
.year{display:flex;align-items:center;gap:.135em;color:#ef4c11;font:800 1.52em/.98 "Avenir Next",Arial,sans-serif;letter-spacing:-.048em;margin:0 0 .10em -.045em}
.year svg{width:.49em;height:.49em;margin-top:-.08em}
.status{gap:16px}.status b{border-radius:30px;background:#ffebd9;border:1px solid #ffdbbc;color:#a83406;font-size:15px;padding:6px 14px;gap:10px}
.status b:before{background:#f45217;box-shadow:0 0 0 4px #ff601d18}.status time{color:#564538;font-size:16px}
.exhibit{position:absolute;height:100%;aspect-ratio:1.25;left:74%;top:0;transform:translateX(-50%);pointer-events:none}
.ribs{position:absolute;inset:0 -100vw 22% 65%;background:linear-gradient(158deg,#e1b78c47 0 14%,#fff9 23%,transparent 24%),repeating-linear-gradient(90deg,#fff7ef,#f9ecda 4px,#e5ccb5 11px,#d4b294 13px,#f9e9d5 15px);box-shadow:0 7px 20px #aa622520}
.arch{position:absolute;bottom:22%;left:50%;border-radius:50% 50% 0 0 / var(--radius) var(--radius) 0 0;transform:translateX(-50%);box-shadow:inset 10px 6px 14px #fff9,11px 7px 22px #995b2f30,1px -1px 1px white;background:linear-gradient(115deg,#fffcf6 4%,#f4ebdf 43%,#fffbf5 60%,#f9e4d1)}
.arch.a{width:137%;height:115%;--radius:74.5%;box-shadow:26px 3px 42px #92440f29,-33px -8px 72px #be90531c}
.arch.b{width:123%;height:106.25%;--radius:72.4%;box-shadow:inset 10px 11px 38px #af754833,0 0 2px #fff, -1px -1px 3px #b8997a2b}
.arch.c{width:109%;height:97.5%;--radius:69.9%}
.arch.d{width:95%;height:88.75%;--radius:66.9%;box-shadow:inset 15px 6px 26px #9d5b303d,1px 0 2px white}
.arch.e{width:81%;height:80%;--radius:63.3%}
.arch.f{width:67%;height:71.25%;--radius:58.8%;background:radial-gradient(ellipse 95% 90% at 73% 101%,#fff6d7,transparent),linear-gradient(146deg,#ff6d28 2%,#ff9b52 39%,#ffcd89 74%);box-shadow:inset 18px 9px 39px #be42064a,0 0 2px white}
.arch.f:before{content:"";position:absolute;inset:0;border-radius:inherit;background:repeating-linear-gradient(90deg,#fff4 0px,transparent 3px,#dc54142b 7px,transparent 8px);opacity:.65}
.exhibit:before{content:"";position:absolute;inset:-25% 0 0 -57%;background:linear-gradient(90deg,transparent 0%,#fffcf8ed 22%,#fffcf8a6 32%,transparent 47%);z-index:1;mask-image:linear-gradient(0deg,transparent 10%,black 24%)}
.exhibit:after{content:"";position:absolute;inset:-19% -40% 22% -20%;background:linear-gradient(137deg,transparent 52%,#fff4 56%,#fff6 62%,transparent 64%,#fffcf244 69%,transparent 71%);filter:blur(4px)}
.plinth{position:absolute;left:50%;transform:translateX(-50%);border-radius:50% / 30%;background:linear-gradient(95deg,#eee2d5,#fff 14%,#fcf4ed 47%,#deb995 92%,#ffe7cd);box-shadow:inset 0 1px #fff,0 6px 16px #9c541637,0 2px 4px #bd7d3733}
.plinth:before{content:"";position:absolute;width:100%;height:60%;border-radius:50%;background:linear-gradient(177deg,#f0d1af,#fff3e5 53%,white);box-shadow:inset 0 2px 3px white}
.plinth.base{width:88%;height:22%;bottom:6%}
.plinth.topside{width:65%;height:19%;bottom:13%}
.plinth.topside:after{content:"";position:absolute;inset:10% 12% 47%;border-radius:50%;background:radial-gradient(ellipse,#d6641891,transparent 67%);filter:blur(6px)}
.trophy{position:absolute;width:87%;left:6.5%;top:-4.2%;z-index:2;pointer-events:none}
.trophy img{position:relative;width:100%;height:auto;display:block;filter:drop-shadow(4px 15px 10px #953e062e) saturate(1.14) contrast(1.05)}
.glint{position:absolute;left:var(--x);top:var(--y);transform:translate(-50%,-50%);width:var(--w);aspect-ratio:1;filter:drop-shadow(0 0 4px #fff) drop-shadow(0 0 10px #fff)}
.glint:after,.glint:before{position:absolute;content:"";inset:0;background:white;clip-path:polygon(50% 0,54% 41%,60% 46%,100% 50%,60% 54%,54% 60%,50% 100%,46% 60%,40% 54%,0 50%,40% 46%,46% 40%)}
.glint:after{transform:rotate(45deg) scale(.46);opacity:.8}

.status, .hero-actions, .stats, .step, .timeline { display:flex; align-items:center; gap:14px; }
.status b { display:flex; align-items:center; }
.status b:before { content:""; width:7px; height:7px; border-radius:50%; }
.hero-actions { margin-top:26px; flex-wrap:wrap; }
.hero-actions .p-btn { font-size:16px; min-height:48px; }
.hero-actions .p-btn-ghost { background:#ffffffce; color:var(--text-1); }
.participate-guide { position: relative; z-index: 4; display: grid; grid-template-columns: repeat(3, 1fr); gap: 0; margin-top: -52px; padding: 0; overflow: hidden; }
.guide-step { display: flex; align-items: center; gap: 14px; min-height: 94px; padding: 20px; color: var(--text-1); text-decoration: none; border-right: 1px solid var(--line); background: #ffffffdf; transition: background var(--dur-fast); }
.guide-step:last-child { border-right: 0; }
.guide-step:hover { background: var(--ink-soft); }
.guide-index { color: var(--gold-2); font: 700 22px var(--font-mono); }
.guide-step strong { font-size: 16px; }
.guide-step p { margin: 6px 0 0; color: var(--text-3); font-size: 12px; line-height: 1.5; }
.guide-arrow { margin-left: auto; color: var(--text-3); }
.timeline { position:relative; justify-content:space-around; margin-top:18px; background:#ffffffce; backdrop-filter:blur(24px); }
.step { font-size:16px; font-weight:600; }
.step i { display:grid; place-items:center; border-radius:50%; width:42px; height:42px; background:var(--ink-soft); color:var(--ink); font-style:normal; }
.step.active i { background:var(--ink); color:white; }
.step small { display:block; margin-top:5px; font-size:13px; color:var(--text-3); font-weight:400; }
.stats { justify-content:center; gap:6%; margin:24px auto; color:var(--text-2); }
.stats span span { color:var(--ink); font-weight:700; }
@media(prefers-reduced-motion:no-preference) {
 .trophy { animation:floatCup 6s ease-in-out infinite; }
 @keyframes floatCup { 50% { transform:translateY(-7px); } }
}
.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: var(--sp-5); }
.notice-list, .rank-list { list-style: none; margin: 0; padding: 0; }
.notice-list li { display: flex; align-items: center; gap: var(--sp-3); padding: 12px 4px 12px 0; border-bottom: 1px dashed var(--line); }
.notice-list li:last-child { border-bottom: 0; }
.notice-idx { color: var(--neon-cyan); font-size: 12px; }
.notice-title { flex: 1; min-width: 0; color: var(--text-1); font-size: 14px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.notice-time { color: var(--text-3); font-size: 12px; flex-shrink: 0; }
.rank-list li { display: flex; align-items: center; gap: var(--sp-3); padding: 10px 0; }
.rank-no { width: 30px; height: 30px; border-radius: var(--r-s); background: var(--card-2); border: 1px solid var(--line-2); color: var(--text-3); font-size: 14px; font-weight: 700; display: inline-flex; align-items: center; justify-content: center; }
.rank-no.top1 { background: var(--neon-yellow); border-color: transparent; color: #fff; box-shadow: var(--glow-yellow); }
.rank-no.top2 { background: var(--neon-cyan); border-color: transparent; color: #fff; box-shadow: var(--glow-cyan); }
.rank-no.top3 { background: var(--neon-pink); border-color: transparent; color: #fff; box-shadow: var(--glow-pink); }
.rank-name { flex: 1; min-width: 0; color: var(--text-1); text-decoration: none; font-size: 14px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; transition: color var(--dur-fast); }
.rank-name:hover { color: var(--neon-cyan); }
.rank-votes { color: var(--neon-green); font-size: 16px; font-weight: 700; flex-shrink: 0; }
.rank-votes small { font-size: 11px; color: var(--text-3); font-weight: 400; margin-left: 2px; }
.more-link { display: inline-block; margin-top: var(--sp-4); color: var(--neon-cyan); text-decoration: none; font-size: 13px; }
.more-link:hover { text-shadow: var(--glow-cyan); }

@media(max-width:1100px) {
 .hero .wrap { min-height:440px; }
 .hero h1 { font-size:5vw; }
 .exhibit { height:44vw; top:44%; transform:translate(-50%,-43%); left:76%; }
 .hero-actions .p-btn { padding:10px 14px; font-size:14px; }
 .timeline { padding:20px 4px; }
 .step { flex-direction:column; gap:6px; text-align:center; font-size:14px; }
 .two-col { grid-template-columns:minmax(0,1fr); }
}
@media(max-width:760px) {
 .hero .wrap { min-height:0; flex-direction:column; padding:0 0 78px; }
 .hero:after,.exhibit:before,.ribs { display:none; }
 .exhibit { position:relative; inset:auto; order:-1; transform:none; height:auto; width:min(108vw,510px); margin:0 0 -15px; mask-image:linear-gradient(black 76%,transparent 97%); }
 .hero { background:linear-gradient(#f8ebdb,#fffcf8 68%,var(--paper)); }
 .hero h1 { display:flex; align-items:center; justify-content:center; font-size:min(8vw,42px); margin:0 0 15px; }
 .year { font-size:1.1em; margin:0 .2em 0 0; }
 .year svg { display:none; }
 .status,.hero-actions { justify-content:center; font-size:13px; gap:8px; }
 .status b { font-size:13px; }
 .hero-actions { margin-top:18px; }
 .hero-actions .p-btn { min-height:42px; padding:9px; }
 .participate-guide { grid-template-columns: 1fr; margin-top: -36px; }
 .guide-step { min-height: 76px; border-right: 0; border-bottom: 1px solid var(--line); }
 .guide-step:last-child { border-bottom: 0; }
 .timeline { margin-top:14px; padding:16px 3px; gap:1px; flex-wrap:wrap; }
 .step { font-size:12px; }
 .step small { font-size:10px; }
 .step i { width:30px; height:30px; }
 .stats { font-size:13px; }
 .p-section-head .p-en { display:none; }
}
</style>