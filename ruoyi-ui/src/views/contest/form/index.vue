<template>
  <div class="app-container">
    <el-alert type="info" :closable="false" class="mb8">投稿表单由这里的字段配置驱动，修改后门户投稿页即时生效，无需发版。</el-alert>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['contest:form:add']">新增字段</el-button>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="顺序" prop="sortOrder" width="70" />
      <el-table-column label="字段键" prop="fieldKey" width="140" />
      <el-table-column label="字段名称" prop="fieldLabel" width="140" />
      <el-table-column label="类型" prop="fieldType" width="100" />
      <el-table-column label="必填" width="70">
        <template slot-scope="s">{{ s.row.required === '1' ? '是' : '否' }}</template>
      </el-table-column>
      <el-table-column label="赛道" prop="track" width="80" />
      <el-table-column label="状态" width="80">
        <template slot-scope="s"><el-tag size="small" :type="s.row.status === '0' ? 'success' : 'info'">{{ s.row.status === '0' ? '启用' : '停用' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template slot-scope="s">
          <el-button size="mini" type="text" @click="handleOptions(s.row)" v-hasPermi="['contest:form:edit']">选项</el-button>
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(s.row)" v-hasPermi="['contest:form:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(s.row)" v-hasPermi="['contest:form:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" :visible.sync="open" width="560px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="字段键" prop="fieldKey"><el-input v-model="form.fieldKey" placeholder="英文键，如 work_type" /></el-form-item>
        <el-form-item label="字段名称" prop="fieldLabel"><el-input v-model="form.fieldLabel" /></el-form-item>
        <el-form-item label="类型" prop="fieldType">
          <el-select v-model="form.fieldType" style="width: 100%">
            <el-option v-for="t in types" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="必填"><el-radio-group v-model="form.required"><el-radio label="1">是</el-radio><el-radio label="0">否</el-radio></el-radio-group></el-form-item>
        <el-form-item label="占位提示"><el-input v-model="form.placeholder" /></el-form-item>
        <el-form-item label="字数上限"><el-input-number v-model="form.maxLength" :min="0" placeholder="0=不限" /><span style="margin-left:8px;color:#888;font-size:12px">0 或留空表示不限</span></el-form-item>
        <el-form-item label="适用赛道"><el-radio-group v-model="form.track"><el-radio label="ALL">全部</el-radio><el-radio v-for="(n,k) in tracks" :key="k" :label="k">{{ k }} · {{ n }}</el-radio></el-radio-group></el-form-item>
        <el-form-item label="顺序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio label="0">启用</el-radio><el-radio label="1">停用</el-radio></el-radio-group></el-form-item>
      </el-form>
      <div slot="footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="open = false">取 消</el-button>
      </div>
    </el-dialog>

    <el-dialog :title="'选项管理 - ' + (currentField.fieldLabel || '')" :visible.sync="optOpen" width="600px" append-to-body>
      <el-form :inline="true" size="small" @submit.native.prevent>
        <el-form-item><el-input v-model="optForm.optionLabel" placeholder="选项文本" style="width: 160px" /></el-form-item>
        <el-form-item><el-input v-model="optForm.optionValue" placeholder="选项值" style="width: 140px" /></el-form-item>
        <el-form-item><el-button type="primary" @click="addOpt">添加</el-button></el-form-item>
      </el-form>
      <el-table :data="options" size="small">
        <el-table-column label="文本" prop="optionLabel" />
        <el-table-column label="值" prop="optionValue" width="140" />
        <el-table-column label="顺序" prop="sortOrder" width="70" />
        <el-table-column label="操作" width="80">
          <template slot-scope="s"><el-button size="mini" type="text" @click="delOpt(s.row)">删除</el-button></template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script>
import { listField, getField, addField, updateField, delField, optionsByField, addOption, delOption } from '@/api/contest/admin'

import { trackOptions } from '@/api/contest/review'
export default {
  mixins: [trackOptions],
  name: 'ContestForm',
  data() {
    return {
      loading: true, list: [], total: 0, title: '', open: false,
      queryParams: { pageNum: 1, pageSize: 20 },
      types: ['text', 'textarea', 'number', 'select', 'radio', 'checkbox', 'url', 'file'],
      form: {},
      rules: {
        fieldKey: [{ required: true, message: '必填', trigger: 'blur' }],
        fieldLabel: [{ required: true, message: '必填', trigger: 'blur' }],
        fieldType: [{ required: true, message: '必选', trigger: 'change' }]
      },
      optOpen: false, currentField: {}, options: [],
      optForm: { optionLabel: '', optionValue: '' }
    }
  },
  created() { this.getList() },
  methods: {
    getList() {
      this.loading = true
      listField(this.queryParams).then(res => { this.list = res.rows; this.total = res.total; this.loading = false })
    },
    reset() {
      this.form = { fieldId: null, fieldKey: '', fieldLabel: '', fieldType: 'text', required: '0', placeholder: '', track: 'ALL', sortOrder: 0, status: '0', maxLength: null }
      this.resetForm('form')
    },
    handleAdd() { this.reset(); this.title = '新增字段'; this.open = true },
    handleUpdate(row) {
      this.reset()
      getField(row.fieldId).then(res => { this.form = res.data; this.title = '修改字段'; this.open = true })
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const req = this.form.fieldId ? updateField(this.form) : addField(this.form)
        req.then(() => { this.$modal.msgSuccess('保存成功'); this.open = false; this.getList() })
      })
    },
    handleDelete(row) {
      this.$modal.confirm('删除字段会同时删除其选项，确定？').then(() => delField(row.fieldId)).then(() => {
        this.getList(); this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    },
    handleOptions(row) {
      this.currentField = row
      this.optOpen = true
      this.loadOptions()
    },
    loadOptions() {
      optionsByField(this.currentField.fieldId).then(res => { this.options = res.data || [] })
    },
    addOpt() {
      if (!this.optForm.optionLabel || !this.optForm.optionValue) { this.$modal.msgWarning('请填写文本和值'); return }
      addOption({ fieldId: this.currentField.fieldId, ...this.optForm, sortOrder: this.options.length }).then(() => {
        this.optForm = { optionLabel: '', optionValue: '' }
        this.loadOptions()
      })
    },
    delOpt(row) {
      delOption(row.optionId).then(() => this.loadOptions())
    }
  }
}
</script>

<style scoped>
.mb8 { margin-bottom: 12px; }
</style>