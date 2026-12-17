<template>
  <div class="app-container">
    <el-alert type="info" :closable="false" style="margin-bottom:14px">
      分配规则：按赛道聚类 + 组内均匀随机 + 负载最低优先 + 任课老师姓名回避。作品提交后进入评审池，点「自动分配」分到各评审组。
    </el-alert>

    <el-form :inline="true" size="small">
      <el-form-item><el-checkbox v-model="reassign">重新分配（覆盖已有分配）</el-checkbox></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-s-promotion" :loading="assigning" @click="doAssign" v-hasPermi="['contest:review:doassign']">自动分配</el-button></el-form-item>
      <el-form-item><el-button icon="el-icon-refresh" @click="loadGroups">刷新负载</el-button></el-form-item>
    </el-form>

    <el-row :gutter="14" style="margin-top:8px">
      <el-col :span="6" v-for="g in groups" :key="g.groupId" style="margin-bottom:14px">
        <el-card shadow="hover">
          <div class="g-name">{{ g.groupName }}</div>
          <div class="g-stat"><span>{{ g.memberCount || 0 }} 位专家</span><span class="g-work">{{ g.workCount || 0 }} 件作品</span></div>
        </el-card>
      </el-col>
      <el-col :span="24" v-if="!groups.length"><el-empty description="暂无评审组，请先在「专家与分组」页自动分组" /></el-col>
    </el-row>

    <el-card v-if="result" shadow="never" style="margin-top:8px">
      <div slot="header">分配结果</div>
      <p>成功分配 <b style="color:#147653">{{ result.assigned }}</b> 件作品。</p>
      <div v-if="result.unassigned && result.unassigned.length">
        <p style="color:#ad4a0c">以下 {{ result.unassigned.length }} 件因任课老师回避无法分配（需手动调组或补充专家）：</p>
        <el-tag v-for="(u,i) in result.unassigned" :key="i" size="small" type="warning" style="margin:3px">{{ u }}</el-tag>
      </div>
    </el-card>
  </div>
</template>

<script>
import { groupList, autoAssign } from '@/api/contest/review'

export default {
  name: 'ContestReviewAssign',
  data() { return { groups: [], reassign: false, assigning: false, result: null } },
  created() { this.loadGroups() },
  methods: {
    loadGroups() { groupList().then(r => this.groups = r.data || []) },
    doAssign() {
      this.assigning = true
      autoAssign(this.reassign).then(r => { this.result = r.data; this.$message.success('分配完成'); this.loadGroups() }).finally(() => this.assigning = false)
    }
  }
}
</script>

<style scoped>
.g-name { font-weight: 800; font-size: 16px; color: var(--text-1, #EAF0FA); margin-bottom: 8px; }
.g-stat { display: flex; justify-content: space-between; font-size: 13px; color: #71665d; }
.g-work { color: #c63d0b; font-weight: 700; }
</style>