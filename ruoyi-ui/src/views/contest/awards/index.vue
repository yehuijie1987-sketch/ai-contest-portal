<template>
  <div class="app-container">
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['contest:awards:add']">新增奖项</el-button>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="顺序" prop="sortOrder" width="70" />
      <el-table-column label="奖项名称" prop="awardName" min-width="140" />
      <el-table-column label="等级" prop="awardLevel" width="100" />
      <el-table-column label="赛道" prop="track" width="80" />
      <el-table-column label="名额" width="80">
        <template slot-scope="s">{{ s.row.quota > 0 ? s.row.quota : '不限' }}</template>
      </el-table-column>
      <el-table-column label="说明" prop="description" min-width="160" show-overflow-tooltip />
      <el-table-column label="状态" width="80">
        <template slot-scope="s"><el-tag size="small" :type="s.row.status === '0' ? 'success' : 'info'">{{ s.row.status === '0' ? '启用' : '停用' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template slot-scope="s">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(s.row)" v-hasPermi="['contest:awards:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(s.row)" v-hasPermi="['contest:awards:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" :visible.sync="open" width="520px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="奖项名称" prop="awardName"><el-input v-model="form.awardName" /></el-form-item>
        <el-form-item label="等级">
          <el-select v-model="form.awardLevel" style="width: 100%">
            <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
          </el-select>
        </el-form-item>
        <el-form-item label="赛道"><el-radio-group v-model="form.track"><el-radio v-for="(n,k) in tracks" :key="k" :label="k">{{ k }} · {{ n }}</el-radio><el-radio label="ALL">全部</el-radio></el-radio-group></el-form-item>
        <el-form-item label="名额"><el-input-number v-model="form.quota" :min="0" /></el-form-item>
        <el-form-item label="顺序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio label="0">启用</el-radio><el-radio label="1">停用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <div slot="footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="open = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listAwards, getAwards, addAwards, updateAwards, delAwards } from '@/api/contest/admin'

import { trackOptions } from '@/api/contest/review'
export default {
  mixins: [trackOptions],
  name: 'ContestAwards',
  data() {
    return {
      loading: true, list: [], total: 0, title: '', open: false,
      queryParams: { pageNum: 1, pageSize: 20 },
      levels: ['special', 'first', 'second', 'third', 'excellent', 'popular'],
      form: {},
      rules: { awardName: [{ required: true, message: '必填', trigger: 'blur' }] }
    }
  },
  created() { this.getList() },
  methods: {
    getList() {
      this.loading = true
      listAwards(this.queryParams).then(res => { this.list = res.rows; this.total = res.total; this.loading = false })
    },
    reset() {
      this.form = { awardId: null, awardName: '', awardLevel: 'first', track: 'A', quota: 0, sortOrder: 0, status: '0', description: '' }
      this.resetForm('form')
    },
    handleAdd() { this.reset(); this.title = '新增奖项'; this.open = true },
    handleUpdate(row) {
      this.reset()
      getAwards(row.awardId).then(res => { this.form = res.data; this.title = '修改奖项'; this.open = true })
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const req = this.form.awardId ? updateAwards(this.form) : addAwards(this.form)
        req.then(() => { this.$modal.msgSuccess('保存成功'); this.open = false; this.getList() })
      })
    },
    handleDelete(row) {
      this.$modal.confirm('确定删除奖项「' + row.awardName + '」？').then(() => delAwards(row.awardId)).then(() => {
        this.getList(); this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    }
  }
}
</script>