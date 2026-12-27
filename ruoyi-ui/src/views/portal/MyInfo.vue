<template>
  <div class="my-info">
    <div class="page-head p-reveal">
      <p class="p-eyebrow">Profile · 个人中心</p>
      <h1 class="p-display">个人信息</h1>
    </div>

    <div v-if="!isExpert" class="p-card block p-reveal p-d1">
      <div class="p-section-head"><h2>赛事报名</h2></div>
      <p>{{ !confirm ? '尚未报名' : confirm.confirmStatus === '0' ? '已报名' : '已退赛' }}</p>
      <router-link to="/portal/registration" class="p-btn p-btn-sm">报名与队伍</router-link>
    </div>

    <div class="p-card block p-reveal p-d2">
      <div class="p-section-head"><h2>账号安全</h2></div>
      <p>定期修改登录密码，保护团队作品和个人信息。</p>
      <router-link to="/portal/account-security" class="p-btn p-btn-sm">修改密码</router-link>
    </div>

    <div class="p-card block p-reveal p-d2">
      <div class="p-section-head"><h2>我的收藏</h2><span class="p-en">Favorites</span></div>
      <el-table :data="favorites" size="small">
        <el-table-column label="作品">
          <template slot-scope="s">
            <router-link :to="'/portal/works/' + s.row.projectId" class="name-link">{{ s.row.projectName }}</router-link>
          </template>
        </el-table-column>
        <el-table-column label="赛道" prop="track" width="80" />
        <el-table-column label="收藏时间" prop="createTime" width="170" />
      </el-table>
      <div v-if="!favorites.length" class="empty">还没有收藏作品</div>
    </div>
  </div>
</template>

<script>
import { myInfo } from '@/api/contest/portal'

export default {
  name: 'PortalMyInfo',
  data() { return { confirm: null, favorites: [] } },
  computed: {
    isExpert() {
      return (this.$store.getters.roles || []).includes('expert')
    }
  },
  created() {
    myInfo().then(res => {
      this.confirm = res.data.confirm
      this.favorites = res.data.favorites || []
    })
  }
}
</script>

<style scoped>
.page-head { margin-bottom: var(--sp-5); }
.page-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0; }
.block { margin-bottom: var(--sp-5); }
.name-link { color: var(--ink); text-decoration: none; font-weight: 600; border-bottom: 1px solid var(--line-2); }
.name-link:hover { color: var(--gold-2); border-color: var(--gold); }
.empty { color: var(--text-3); padding: var(--sp-4) 0; text-align: center; font-size: 14px; }
</style>