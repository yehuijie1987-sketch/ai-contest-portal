<template>
  <div class="app-container">
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['contest:result:add']">录入获奖结果</el-button>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="奖项" prop="awardName" width="120" />
      <el-table-column label="作品" prop="projectName" min-width="180" show-overflow-tooltip />
      <el-table-column label="负责人" prop="leaderName" width="100" />
      <el-table-column label="赛道" prop="track" width="70" />
      <el-table-column label="最终成绩" prop="finalScore" width="100" />
      <el-table-column label="名次" prop="rankNo" width="70" />
      <el-table-column label="公示状态" width="100">
        <template slot-scope="s">
          <el-tag size="small" :type="s.row.publicityStatus === '1' ? 'success' : 'info'">
            {{ { '0': '待公示', '1': '公示中', '2': '已结束' }[s.row.publicityStatus] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template slot-scope="s">
          <el-button size="mini" type="text" @click="handlePublicity(s.row, '1')" v-if="s.row.publicityStatus !== '1'" v-hasPermi="['contest:result:edit']">开始公示</el-button>
          <el-button size="mini" type="text" @click="handlePublicity(s.row, '2')" v-if="s.row.publicityStatus === '1'" v-hasPermi="['contest:result:edit']">结束公示</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(s.row)" v-hasPermi="['contest:result:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog title="录入获奖结果" :visible.sync="open" width="520px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="作品ID" prop="projectId"><el-input v-model.number="form.projectId" placeholder="作品管理页可查ID" /></el-form-item>
        <el-form-item label="奖项" prop="awardId">
          <el-select v-model="form.awardId" style="width: 100%">
            <el-option v-for="a in awards" :key="a.awardId" :label="a.awardName + '（' + a.track + '）'" :value="a.awardId" />
          </el-select>
        </el-form-item>
        <el-form-item label="最终成绩"><el-input-number v-model="form.finalScore" :precision="2" :min="0" :max="100" /></el-form-item>
        <el-form-item label="名次"><el-input-number v-model="form.rankNo" :min="0" /></el-form-item>
      </el-form>
      <div slot="footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="open = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listResult, saveResult, publicityResult, delResult, listAwards } from '@/api/contest/admin'

export default {
  name: 'ContestResult',
  data() {
    return {
      loading: true, list: [], total: 0, open: false, awards: [],
      queryParams: { pageNum: 1, pageSize: 20 },
      form: {},
      rules: {
        projectId: [{ required: true, message: '必填', trigger: 'blur' }],
        awardId: [{ required: true, message: '必选', trigger: 'change' }]
      }
    }
  },
  created() {
    this.getList()
    listAwards({ pageNum: 1, pageSize: 100 }).then(res => { this.awards = res.rows || [] })
  },
  methods: {
    getList() {
      this.loading = true
      listResult(this.queryParams).then(res => { this.list = res.rows; this.total = res.total; this.loading = false })
    },
    handleAdd() {
      this.form = { projectId: null, awardId: null, finalScore: null, rankNo: 0 }
      this.open = true
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        saveResult(this.form).then(() => { this.$modal.msgSuccess('已保存'); this.open = false; this.getList() })
      })
    },
    handlePublicity(row, status) {
      publicityResult(row.resultId, status).then(() => { this.$modal.msgSuccess('操作成功'); this.getList() })
    },
    handleDelete(row) {
      this.$modal.confirm('确定删除该获奖记录？').then(() => delResult(row.resultId)).then(() => {
        this.getList(); this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    }
  }
}
</script>