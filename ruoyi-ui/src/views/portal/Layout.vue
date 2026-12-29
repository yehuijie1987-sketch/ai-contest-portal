<template>
  <div class="portal-shell">
    <header class="portal-nav">
      <div class="nav-inner">
        <router-link :to="homePath" class="brand">
          <img src="/logo.png?v=ai-contest-1" class="brand-logo" alt="高校 AI 创新大赛 Logo" />
          <span class="brand-text">高校 AI 创新大赛</span>
        </router-link>
        <nav class="nav-links">
          <router-link to="/portal/home">首页</router-link>
          <router-link v-if="event.worksEnabled !== false" to="/portal/works">作品广场</router-link>
          <router-link to="/portal/vote">大众投票</router-link>
          <router-link to="/portal/progress">赛程进度</router-link>
          <router-link to="/portal/podcast">大赛播客</router-link>
          <router-link to="/portal/result">成绩公示</router-link>
        </nav>
        <router-link v-if="isAdmin" to="/index" class="p-btn p-btn-sm admin-switch">
          <i class="el-icon-setting" aria-hidden="true"></i> 管理后台
        </router-link>
        <div class="nav-user">
          <template v-if="loggedIn">
            <router-link v-if="isExpert" to="/portal/review" class="p-btn p-btn-sm expert-entry">专家评审</router-link>
            <router-link v-if="isTeam && !isExpert" to="/portal/registration" class="nav-link-plain team-entry">报名与队伍</router-link>
            <router-link v-if="isTeam && !isExpert" to="/portal/my-works" class="nav-link-plain">作品投稿</router-link>
            <router-link to="/portal/my-info" class="nav-link-plain nickname">{{ nickName }}</router-link>
            <a href="javascript:;" class="nav-exit" @click="logout">退出</a>
          </template>
          <template v-else>
            <router-link :to="'/login?redirect=' + enc($route.fullPath)" class="p-btn p-btn-sm">登录 / 参赛</router-link>
          </template>
        </div>
      </div>
    </header>
    <main class="portal-main" :class="{ landing: $route.name === 'PortalHome' }">
      <router-view />
    </main>
    <footer class="portal-footer">
      <div class="footer-inner">
        <img src="/logo.png?v=ai-contest-1" class="footer-logo" alt="高校 AI 创新大赛 Logo" />
        <p>{{ event.contestName }}</p>
      </div>
    </footer>
  </div>
</template>

<script>
import { checkRole } from '@/utils/permission'
import { registrationInfo } from '@/api/contest/portal'
import store from '@/store'

export default {
  name: 'PortalLayout',
  data() { return { event: {} } },
  created() {
    registrationInfo().then(res => { this.event = res.data || {} })
    // 直接打开公开门户时路由守卫不会加载登录角色。
    if (this.loggedIn && !store.getters.roles.length) store.dispatch('GetInfo').catch(() => {})
  },
  computed: {
    loggedIn() {
      return !!store.getters.token
    },
    isAdmin() {
      return this.loggedIn && checkRole(['contest_admin'])
    },
    nickName() {
      return store.getters.nickName || store.getters.name || '个人中心'
    },
    isExpert() {
      return (store.getters.roles || []).includes('expert')
    },
    isTeam() {
      return (store.getters.roles || []).includes('team')
    },
    homePath() {
      return this.isExpert ? '/portal/review' : '/portal/home'
    }
  },
  methods: {
    logout() {
      this.$confirm('确定退出登录吗？', '提示', { type: 'warning' }).then(() => {
        store.dispatch('LogOut').then(() => {
          this.$router.push('/portal/home')
        })
      }).catch(() => {})
    },
    enc(p) {
      return encodeURIComponent(p)
    }
  }
}
</script>

<style scoped>
.portal-shell { min-height: 100vh; display: flex; flex-direction: column; }
.portal-nav { background: rgba(255,254,251,.94); backdrop-filter: saturate(1.3) blur(10px); border-bottom: 1px solid var(--line); position: sticky; top: 0; z-index: 100; }
.nav-inner { flex-wrap: wrap; min-height: 72px; max-width: var(--shell); margin: 0 auto; display: flex; align-items: center; padding: 10px 24px; gap: 16px; }
.brand { display: flex; align-items: center; gap: 12px; text-decoration: none; }
.brand-logo { width: 42px; height: 42px; border-radius: 10px; object-fit: cover;  }
.footer-logo { width: 26px; height: 26px; border-radius: 6px; object-fit: cover; opacity: .85; }
.brand-text { font-family: var(--font-display); font-weight: 900; font-size: 20px; color: var(--text-1); line-height: 1.1; display: flex; flex-direction: column; }
.nav-links { display: flex; gap: 16px; flex: 1; white-space: nowrap; }
.nav-links a { position: relative; color: var(--text-2); text-decoration: none; font-family: var(--font-mono); font-size: 14px; padding: 8px 0; transition: color var(--dur-fast) var(--ease); }
.nav-links a::after { content: ""; position: absolute; left: 0; bottom: 0; width: 100%; height: 2px; background: var(--neon-cyan); box-shadow: var(--glow-cyan); transform: scaleX(0); transform-origin: left; transition: transform var(--dur) var(--ease); }
.nav-links a:hover { color: var(--text-1); }
.nav-links a:hover::after, .nav-links a.router-link-active::after { transform: scaleX(1); }
.nav-links a.router-link-active { color: var(--neon-cyan); font-weight: 700; }
.nav-user { display: flex; align-items: center; gap: 18px; }
.nav-link-plain { color: var(--text-2); text-decoration: none; font-family: var(--font-mono); font-size: 14px; transition: color var(--dur-fast); }
.nav-link-plain.router-link-active { color: var(--ink); font-weight: 700; }
.nav-link-plain:hover { color: var(--neon-cyan); }
.team-entry { color: #ae390a; font-weight: 700; }
.expert-entry { white-space: nowrap; }
.nav-exit { color: var(--text-3); font-family: var(--font-mono); font-size: 12px; text-decoration: none; }
.nav-exit:hover { color: var(--danger); }
.portal-main { flex: 1; width: 100%; max-width: var(--shell); margin: 0 auto; padding: var(--sp-7) 24px var(--sp-9); box-sizing: border-box; overflow-x: hidden; }
.portal-main.landing { padding: 0 0 48px; max-width: none; }
.portal-footer { border-top: 1px solid var(--line); background: var(--card); }
.footer-inner { max-width: var(--shell); margin: 0 auto; padding: 26px 24px; display: flex; align-items: center; gap: 14px; color: var(--text-3); font-family: var(--font-mono); font-size: 12px; }
.footer-inner p { margin: 0; flex: 1; }
.admin-switch { white-space: nowrap; margin-left: auto; }
.nav-link-plain.nickname { max-width: 90px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
@media (max-width: 900px) {
  .nav-inner { height: auto; justify-content: space-between; padding: 12px 16px; gap: 12px; flex-wrap: wrap; }
  .admin-switch { padding: 8px 10px; font-size: 13px; }
  .admin-switch + .nav-user { width: 100%; justify-content: space-between; }
  .nav-user { max-width: 100%; gap: 8px; white-space: nowrap; }
  .nav-link-plain { font-size: 13px; }
  .nav-link-plain.nickname { max-width: 70px; overflow: hidden; text-overflow: ellipsis; }
  .nav-user .p-btn { padding: 8px 10px; }
  .nav-links { display: none; }
  .portal-main:not(.landing) { padding: 24px 14px; }
}
@media (max-width: 520px) {
  .nav-inner { gap: 10px; }
  .brand-logo { width: 34px; height: 34px; }
  .brand-text { font-size: 16px; }
  .nav-user { flex-wrap: wrap; row-gap: 6px; white-space: normal; }
  .nav-user .p-btn, .admin-switch { font-size: 12px; }
  .nav-link-plain.nickname { display: none; }
  .admin-switch + .nav-user { justify-content: flex-start; }
  .nav-exit { margin-left: auto; }
}
</style>