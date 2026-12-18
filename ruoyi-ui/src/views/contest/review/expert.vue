<template>
  <div class="app-container">
    <el-form :inline="true" size="small">
      <el-form-item label="姓名"><el-input v-model="query.realName" placeholder="专家姓名" clearable style="width:160px" @keyup.enter.native="load" /></el-form-item>
      <el-form-item label="类别">
        <el-select v-model="query.category" placeholder="全部" clearable style="width:110px">
          <el-option label="校内" value="校内" /><el-option label="校外" value="校外" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" @click="load">查询</el-button></el-form-item>
      <el-form-item><el-button type="success" icon="el-icon-upload2" @click="importVisible=true" v-hasPermi="['contest:review:import']">导入专家</el-button></el-form-item>
      <el-form-item label="每组人数"><el-input-number v-model="groupSize" :min="1" :max="50" /></el-form-item>
      <el-form-item><el-button type="warning" icon="el-icon-s-operation" @click="autoForm" v-hasPermi="['contest:review:group']">自动分组</el-button></el-form-item>
    </el-form>

    <el-alert type="info" :closable="false" style="margin-bottom:12px">
      分组规则：按所选人数一组 · 校内外交叉混编 · 余数并入末组。导入专家后点「自动分组」，再到「作品分配」页分配作品。专家登录账号=姓名，初始密码 123456，首登强制改密。
    </el-alert>

    <el-table v-if="groups.length" :data="groups" size="mini" border style="margin-bottom:12px">
      <el-table-column label="评审组" prop="groupName" width="140" />
      <el-table-column label="组内专家" prop="memberCount" width="100" />
      <el-table-column label="分配作品" prop="workCount" width="100" />
      <el-table-column label="操作" width="100">
        <template slot-scope="s">
          <el-button size="mini" type="text" style="color:#F87171" @click="removeGroup(s.row)" v-hasPermi="['contest:review:group']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-table :data="rows" v-loading="loading" size="small">
      <el-table-column label="姓名" prop="realName" width="120" />
      <el-table-column label="登录账号" prop="userName" width="120" />
      <el-table-column label="类别" prop="category" width="80" />
      <el-table-column label="单位" prop="unit" min-width="160" />
      <el-table-column label="评审组" width="140">
        <template slot-scope="s">
          <el-select v-model="s.row.groupId" size="mini" placeholder="未分组" clearable @change="setGroup(s.row)">
            <el-option v-for="g in groups" :key="g.groupId" :label="g.groupName" :value="g.groupId" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template slot-scope="s">
          <el-button size="mini" type="text" @click="resetPwd(s.row)" v-hasPermi="['contest:review:reset']">重置密码</el-button>
          <el-button size="mini" type="text" style="color:#F87171" @click="remove(s.row)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total>0" :total="total" :page.sync="query.pageNum" :limit.sync="query.pageSize" @pagination="load" />

    <!-- 导入对话框 -->
    <el-dialog title="导入专家" :visible.sync="importVisible" width="640px" append-to-body>
      <el-alert type="warning" :closable="false" style="margin-bottom:12px">每行一个专家，格式：姓名,类别(校内/校外),单位。类别可省略默认校内。</el-alert>
      <el-input type="textarea" :rows="10" v-model="importText" placeholder="张三,校内,信息学院&#10;李四,校外,河北师范大学&#10;王五" />
      <div slot="footer">
        <el-button @click="importVisible=false">取消</el-button>
        <el-button type="primary" :loading="importing" @click="doImport">导入</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { expertList, importExperts, resetExpertPwd, removeExpert, groupList, autoFormGroups, setExpertGroup, removeGroup as removeGroupApi } from '@/api/contest/review'

export default {
  name: 'ContestReviewExpert',
  data() {
    return { groupSize:3, loading: false, rows: [], total: 0, query: { pageNum: 1, pageSize: 20, realName: '', category: '' }, groups: [], importVisible: false, importText: '', importing: false }
  },
  created() { this.load(); this.loadGroups() },
  methods: {
    load() { this.loading = true; expertList(this.query).then(r => { this.rows = r.rows; this.total = r.total }).finally(() => this.loading = false) },
    loadGroups() { groupList().then(r => this.groups = r.data || []) },
    autoForm() {
      this.$confirm('按 '+this.groupSize+' 人一组自动分组未分组专家？', '提示', { type: 'warning' }).then(() => {
        autoFormGroups(this.groupSize).then(r => { this.$message.success('新建 ' + (r.data || []).length + ' 个评审组'); this.load(); this.loadGroups() })
      }).catch(() => {})
    },
    setGroup(row) { setExpertGroup(row.expertId, row.groupId).then(() => { this.$message.success('已调整分组'); this.loadGroups() }) },
    removeGroup(g) {
      this.$confirm('删除评审组「' + g.groupName + '」？组内有专家或分配作品时不可删除。', '提示', { type: 'warning' }).then(() => {
        removeGroupApi(g.groupId).then(() => { this.$message.success('已删除'); this.loadGroups() })
      }).catch(() => {})
    },
    doImport() {
      const rows = this.importText.split('\n').map(l => l.trim()).filter(Boolean).map(l => {
        const p = l.split(/[,，]/).map(x => x.trim())
        return { name: p[0], category: p[1] || '校内', unit: p[2] || '' }
      })
      if (!rows.length) { this.$message.warning('请填写专家'); return }
      this.importing = true
      importExperts({ rows, password: '123456' }).then(r => {
        this.$message.success('导入 ' + r.data.created + ' 位，跳过 ' + r.data.skipped + ' 位')
        this.importVisible = false; this.importText = ''; this.load()
      }).finally(() => this.importing = false)
    },
    resetPwd(row) {
      this.$confirm('重置「' + row.realName + '」密码为 123456？', '提示', { type: 'warning' }).then(() => {
        resetExpertPwd(row.expertId, '123456').then(() => this.$message.success('已重置'))
      }).catch(() => {})
    },
    remove(row) {
      this.$confirm('移除专家「' + row.realName + '」？已有评分的专家不能移除。', '提示', { type: 'warning' }).then(() => {
        removeExpert(row.expertId).then(() => { this.$message.success('已移除'); this.load(); this.loadGroups() })
      }).catch(() => {})
    }
  }
}
</script>