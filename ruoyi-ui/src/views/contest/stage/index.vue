<template>
  <div class="app-container">
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['contest:stage:add']">新增阶段</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="顺序" prop="sortOrder" width="70" />
      <el-table-column label="阶段名称" prop="stageName" />
      <el-table-column label="编码" prop="stageCode" width="110" />
      <el-table-column label="开始时间" prop="startTime" width="160" />
      <el-table-column label="结束时间" prop="endTime" width="160" />
      <el-table-column label="状态" width="80">
        <template slot-scope="s"><el-tag size="small" :type="s.row.status === '0' ? 'success' : 'info'">{{ s.row.status === '0' ? '启用' : '停用' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template slot-scope="s">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(s.row)" v-hasPermi="['contest:stage:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(s.row)" v-hasPermi="['contest:stage:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" :visible.sync="open" width="560px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="阶段名称" prop="stageName"><el-input v-model="form.stageName" /></el-form-item>
        <el-form-item label="阶段编码" prop="stageCode">
          <el-select v-model="form.stageCode" style="width: 100%">
            <el-option v-for="c in codes" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime"><el-date-picker v-model="form.startTime" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width: 100%" /></el-form-item>
        <el-form-item label="结束时间" prop="endTime"><el-date-picker v-model="form.endTime" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width: 100%" /></el-form-item>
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
import { listStage, getStage, addStage, updateStage, delStage } from '@/api/contest/admin'

export default {
  name: 'ContestStage',
  data() {
    return {
      loading: true, showSearch: true, list: [], total: 0, title: '', open: false,
      queryParams: { pageNum: 1, pageSize: 20 },
      codes: ['register', 'submit', 'vote', 'review', 'publicity'],
      form: {},
      rules: {
        stageName: [{ required: true, message: '必填', trigger: 'blur' }],
        stageCode: [{ required: true, message: '必填', trigger: 'change' }]
      }
    }
  },
  created() { this.getList() },
  methods: {
    getList() {
      this.loading = true
      listStage(this.queryParams).then(res => {
        this.list = res.rows
        this.total = res.total
        this.loading = false
      })
    },
    reset() {
      this.form = { stageId: null, stageName: '', stageCode: 'register', startTime: null, endTime: null, sortOrder: 0, status: '0', description: '' }
      this.resetForm('form')
    },
    handleAdd() { this.reset(); this.title = '新增赛程阶段'; this.open = true },
    handleUpdate(row) {
      this.reset()
      getStage(row.stageId).then(res => { this.form = res.data; this.title = '修改赛程阶段'; this.open = true })
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const req = this.form.stageId ? updateStage(this.form) : addStage(this.form)
        req.then(() => { this.$modal.msgSuccess('保存成功'); this.open = false; this.getList() })
      })
    },
    handleDelete(row) {
      this.$modal.confirm('确定删除阶段「' + row.stageName + '」？').then(() => delStage(row.stageId)).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    }
  }
}
</script>