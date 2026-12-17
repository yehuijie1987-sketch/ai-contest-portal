<template>
  <div class="app-container">
    <el-form :inline="true" size="small">
      <el-form-item label="赛道">
        <el-select v-model="track" placeholder="全部" clearable style="width:120px" @change="load">
          <el-option label="A 赛道" value="A" /><el-option label="B 赛道" value="B" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-refresh" @click="load">刷新</el-button></el-form-item>
      <el-form-item><el-button type="success" icon="el-icon-trophy" @click="openAutoAward" v-hasPermi="['contest:review:finalize']">自动划奖</el-button></el-form-item>
    </el-form>

    <el-alert type="info" :closable="false" style="margin-bottom:12px">
      排名按专家平均分。分差≥15 预警需复核。「待复核」作品由专家勾选一票否决触发，管理员确认取消资格或驳回。定稿后成绩回写作品并置状态。
    </el-alert>

    <el-table :data="rows" v-loading="loading" size="small">
      <el-table-column label="排名" type="index" width="60" />
      <el-table-column label="作品" prop="project_name" min-width="200" />
      <el-table-column label="赛道" prop="track" width="70" />
      <el-table-column label="负责人" prop="leader_name" width="100" />
      <el-table-column label="平均分" width="100">
        <template slot-scope="s"><b style="color:#c63d0b;font-size:15px">{{ s.row.avg_score }}</b></template>
      </el-table-column>
      <el-table-column label="评分数" prop="score_count" width="80" />
      <el-table-column label="分差" width="90">
        <template slot-scope="s"><span :style="{color: s.row.score_spread>=15 ? '#ad4a0c' : '#71665d', fontWeight: s.row.score_spread>=15?700:400}">{{ s.row.score_spread }}</span></template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template slot-scope="s">
          <el-tag size="mini" :type="s.row.review_status==='dq'?'danger':(s.row.review_status==='pending'?'warning':'success')">{{ {normal:'正常',pending:'待复核',dq:'取消资格'}[s.row.review_status] }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230">
        <template slot-scope="s">
          <el-button size="mini" type="text" @click="openDetail(s.row)">评分详情</el-button>
          <el-button size="mini" type="text" style="color:#ad4a0c" v-if="s.row.review_status==='pending'" @click="dq(s.row)" v-hasPermi="['contest:review:dq']">复核</el-button>
          <el-button size="mini" type="text" style="color:#147653" @click="finalize(s.row)" v-hasPermi="['contest:review:finalize']">定稿</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 评分详情 -->
    <el-dialog title="评分详情" :visible.sync="detailVisible" width="760px" append-to-body>
      <div v-if="detail.work">
        <h3 style="margin:0 0 6px">{{ detail.work.projectName }}</h3>
        <p style="color:#71665d;font-size:13px;margin:0 0 12px">{{ detail.work.track }} 赛道 · 平均 <b style="color:#c63d0b">{{ detail.avgScore }}</b> 分</p>
        <el-table :data="detail.scores" size="mini">
          <el-table-column label="专家" prop="expertName" width="100" />
          <el-table-column label="总分" prop="total" width="80" />
          <el-table-column label="扣分" prop="deductionTotal" width="70" />
          <el-table-column label="红线" width="120">
            <template slot-scope="s"><span v-if="s.row.redlines" style="color:#F87171">{{ s.row.redlines }}</span><span v-else>—</span></template>
          </el-table-column>
          <el-table-column label="评语" prop="comment" min-width="180" />
        </el-table>
      </div>
    </el-dialog>

    <!-- 复核 -->
    <el-dialog title="一票否决复核" :visible.sync="dqVisible" width="520px" append-to-body>
      <p>作品：<b>{{ dqRow.project_name }}</b></p>
      <el-input type="textarea" :rows="3" v-model="dqReason" placeholder="复核依据（确认取消资格时必填）" />
      <div slot="footer">
        <el-button @click="dqVisible=false">取消</el-button>
        <el-button type="success" @click="doDq(false)">驳回（恢复正常）</el-button>
        <el-button type="danger" @click="doDq(true)">确认取消资格</el-button>
      </div>
    </el-dialog>

    <!-- 定稿 -->
    <el-dialog title="成绩定稿" :visible.sync="finVisible" width="460px" append-to-body>
      <el-form label-width="90px" size="small">
        <el-form-item label="作品">{{ finRow.project_name }}</el-form-item>
        <el-form-item label="最终成绩"><el-input-number v-model="finScore" :precision="2" :min="0" :max="100" /></el-form-item>
        <el-form-item label="置状态">
          <el-select v-model="finStatus">
            <el-option label="入围 shortlisted" value="shortlisted" />
            <el-option label="获奖 awarded" value="awarded" />
          </el-select>
        </el-form-item>
      </el-form>
      <div slot="footer"><el-button @click="finVisible=false">取消</el-button><el-button type="primary" @click="doFinalize">定稿回写</el-button></div>
    </el-dialog>

    <!-- 自动划奖 -->
    <el-dialog title="自动划奖预览" :visible.sync="awardVisible" width="900px" append-to-body>
      <el-alert type="info" :closable="false" style="margin-bottom:12px">{{ awardRule }}</el-alert>
      <el-alert v-for="(w,i) in awardWarnings" :key="i" type="warning" :closable="false" :title="w" style="margin-bottom:6px" />
      <el-table :data="awardRows" size="small" max-height="420" style="margin-top:12px">
        <el-table-column label="奖项" prop="awardName" min-width="140" />
        <el-table-column label="作品" prop="projectName" min-width="200" />
        <el-table-column label="赛道" prop="track" width="70" />
        <el-table-column label="成绩/票数" width="100"><template slot-scope="s">{{ s.row.finalScore == null ? '按票数' : s.row.finalScore }}</template></el-table-column>
        <el-table-column label="名次" prop="rankNo" width="70" />
      </el-table>
      <div slot="footer"><el-button @click="awardVisible=false">取消</el-button><el-button type="primary" :loading="awardApplying" :disabled="!awardRows.length" @click="applyAutoAward">应用结果（生成待公示记录）</el-button></div>
    </el-dialog>
  </div>
</template>

<script>
import { reviewRanking, workScores, confirmDq, finalizeWork, autoAwardPreview, autoAwardApply } from '@/api/contest/review'

export default {
  name: 'ContestReviewBoard',
  data() {
    return { loading: false, rows: [], track: '', detailVisible: false, detail: {}, dqVisible: false, dqRow: {}, dqReason: '', finVisible: false, finRow: {}, finScore: 0, finStatus: 'shortlisted', awardVisible: false, awardRows: [], awardWarnings: [], awardRule: '', awardApplying: false }
  },
  created() { this.load() },
  methods: {
    load() { this.loading = true; reviewRanking(this.track).then(r => this.rows = r.data || []).finally(() => this.loading = false) },
    openDetail(row) { workScores(row.project_id).then(r => { this.detail = r.data; this.detailVisible = true }) },
    dq(row) { this.dqRow = row; this.dqReason = ''; this.dqVisible = true },
    doDq(approve) {
      if (approve && !this.dqReason.trim()) { this.$message.warning('确认取消资格须填写依据'); return }
      confirmDq(this.dqRow.project_id, approve, this.dqReason).then(() => { this.$message.success(approve ? '已取消资格' : '已恢复'); this.dqVisible = false; this.load() })
    },
    finalize(row) { this.finRow = row; this.finScore = Number(row.avg_score) || 0; this.finStatus = 'shortlisted'; this.finVisible = true },
    doFinalize() {
      finalizeWork(this.finRow.project_id, { finalScore: this.finScore, status: this.finStatus }).then(() => { this.$message.success('已定稿回写'); this.finVisible = false; this.load() })
    },
    openAutoAward() {
      autoAwardPreview().then(r => {
        this.awardRows = r.data.rows || []
        this.awardWarnings = r.data.warnings || []
        this.awardRule = r.data.rule || ''
        this.awardVisible = true
        if (!this.awardRows.length) this.$message.warning('暂无符合划奖条件的定稿作品')
      })
    },
    applyAutoAward() {
      this.$confirm('将按当前预览生成/更新获奖记录，之后可在公示管理中发布。是否继续？', '确认应用', { type: 'warning' }).then(() => {
        this.awardApplying = true
        return autoAwardApply().then(r => {
          this.$message.success('已生成 ' + (r.data.count || 0) + ' 条获奖记录')
          this.awardVisible = false
          this.load()
        }).finally(() => { this.awardApplying = false })
      }).catch(() => {})
    }
  }
}
</script>