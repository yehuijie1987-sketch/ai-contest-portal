<template>
  <div class="app-container">
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['contest:podcast:add']">新增播客</el-button>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="ID" prop="podcastId" width="70" />
      <el-table-column label="标题" prop="title" min-width="180" show-overflow-tooltip />
      <el-table-column label="时长(秒)" prop="duration" width="90" />
      <el-table-column label="播放" prop="playCount" width="80" />
      <el-table-column label="收藏" prop="favoriteCount" width="80" />
      <el-table-column label="发布" width="90">
        <template slot-scope="s"><el-tag size="small" :type="s.row.publishStatus === '1' ? 'success' : 'info'">{{ s.row.publishStatus === '1' ? '已发布' : '草稿' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="发布时间" prop="publishTime" width="160" />
      <el-table-column label="操作" width="160">
        <template slot-scope="s">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(s.row)" v-hasPermi="['contest:podcast:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(s.row)" v-hasPermi="['contest:podcast:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="简介"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="音频URL" prop="audioUrl"><el-input v-model="form.audioUrl" placeholder="https://...mp3" /></el-form-item>
        <el-form-item label="封面URL"><el-input v-model="form.coverUrl" /></el-form-item>
        <el-form-item label="时长(秒)"><el-input-number v-model="form.duration" :min="0" /></el-form-item>
        <el-form-item label="顺序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="发布状态"><el-radio-group v-model="form.publishStatus"><el-radio label="0">草稿</el-radio><el-radio label="1">发布</el-radio></el-radio-group></el-form-item>
      </el-form>
      <div slot="footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="open = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listPodcast, getPodcast, addPodcast, updatePodcast, delPodcast } from '@/api/contest/admin'

export default {
  name: 'ContestPodcast',
  data() {
    return {
      loading: true, list: [], total: 0, title: '', open: false,
      queryParams: { pageNum: 1, pageSize: 20 },
      form: {},
      rules: {
        title: [{ required: true, message: '必填', trigger: 'blur' }],
        audioUrl: [{ required: true, message: '必填', trigger: 'blur' }]
      }
    }
  },
  created() { this.getList() },
  methods: {
    getList() {
      this.loading = true
      listPodcast(this.queryParams).then(res => {
        this.list = res.rows; this.total = res.total; this.loading = false
      })
    },
    reset() {
      this.form = { podcastId: null, title: '', description: '', audioUrl: '', coverUrl: '', duration: 0, sortOrder: 0, publishStatus: '0' }
      this.resetForm('form')
    },
    handleAdd() { this.reset(); this.title = '新增播客'; this.open = true },
    handleUpdate(row) {
      this.reset()
      getPodcast(row.podcastId).then(res => { this.form = res.data; this.title = '修改播客'; this.open = true })
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const req = this.form.podcastId ? updatePodcast(this.form) : addPodcast(this.form)
        req.then(() => { this.$modal.msgSuccess('保存成功'); this.open = false; this.getList() })
      })
    },
    handleDelete(row) {
      this.$modal.confirm('确定删除播客「' + row.title + '」？').then(() => delPodcast(row.podcastId)).then(() => {
        this.getList(); this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    }
  }
}
</script>