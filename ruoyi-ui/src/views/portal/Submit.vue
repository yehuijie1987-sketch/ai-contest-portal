<template>
  <div class="submit">
    <div class="page-head p-reveal">
      <p class="p-eyebrow">Submit · 作品投稿</p>
      <h1 class="p-display">{{ form.projectId ? '编辑作品' : '提交你的创造' }}</h1>
    </div>
    <el-form v-if="confirmed" ref="form" :model="form" label-width="120px" class="p-card submit-card p-reveal p-d1" v-loading="loading">
      <el-form-item label="作品名称" required>
        <el-input v-model="form.projectName" maxlength="128" placeholder="给作品起个名字" @blur="checkName" />
      </el-form-item>
      <el-form-item label="赛道" required>
        <el-radio-group v-model="form.track" @change="loadSchema">
          <el-radio v-for="(n,k) in tracks" :key="k" :label="k">{{ k }} · {{ n }}</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="作品方向">
        <el-input v-model="form.direction" placeholder="如：AI应用 / AI视频 / AI设计（评审分组用）" />
      </el-form-item>
      <el-form-item label="任课老师" v-if="form.track === 'A'">
        <el-input v-model="form.teacherName" placeholder="A赛道必填，用于匹配初评老师" />
      </el-form-item>
      <el-form-item label="分工说明">
        <el-input v-model="form.teamMembers" type="textarea" :rows="2" placeholder="选填，报名成员以我的团队为准" />
      </el-form-item>
      <el-form-item label="作品简介">
        <el-input v-model="form.summary" type="textarea" :rows="4" maxlength="2000" show-word-limit placeholder="介绍作品做了什么、怎么做的" />
      </el-form-item>
      <el-form-item label="作品访问地址">
        <el-input v-model="form.workUrl" placeholder="选填，作品系统或可运行页面的访问地址，与演示视频不同" />
      </el-form-item>
      <el-form-item label="演示视频" required>
        <contest-upload v-model="form.demoUrl" accept="video/*,.mp4,.mov,.webm" :max-size="500" tip="上传演示视频（≤500MB），或粘贴视频地址；请勿填写作品系统首页" />
      </el-form-item>
      <el-form-item label="过程材料">
        <contest-upload v-model="form.materialUrl" :max-size="500" tip="上传设计文档、说明材料等，或粘贴材料链接" />
      </el-form-item>
      <el-form-item label="封面图">
        <contest-upload v-model="form.coverUrl" accept="image/*" :max-size="20" tip="上传作品封面图（≤20MB），或粘贴图片 URL" />
      </el-form-item>

      <el-divider content-position="left">作品补充信息</el-divider>
      <el-form-item v-for="f in schema" :key="f.fieldKey" :label="f.fieldLabel" :required="f.required === '1'">
        <el-input v-if="f.fieldType === 'text' || f.fieldType === 'url'" v-model="formData[f.fieldKey]" :placeholder="f.placeholder" />
        <el-input v-else-if="f.fieldType === 'textarea'" v-model="formData[f.fieldKey]" type="textarea" :rows="3" :maxlength="f.maxLength || undefined" :show-word-limit="!!f.maxLength" :placeholder="f.placeholder" />
        <el-input-number v-else-if="f.fieldType === 'number'" v-model="formData[f.fieldKey]" />
        <el-select v-else-if="f.fieldType === 'select'" v-model="formData[f.fieldKey]" :placeholder="f.placeholder" style="width: 100%">
          <el-option v-for="o in f.options" :key="o.optionValue" :label="o.optionLabel" :value="o.optionValue" />
        </el-select>
        <el-radio-group v-else-if="f.fieldType === 'radio'" v-model="formData[f.fieldKey]">
          <el-radio v-for="o in f.options" :key="o.optionValue" :label="o.optionValue">{{ o.optionLabel }}</el-radio>
        </el-radio-group>
        <el-checkbox-group v-else-if="f.fieldType === 'checkbox'" v-model="formData[f.fieldKey]">
          <el-checkbox v-for="o in f.options" :key="o.optionValue" :label="o.optionValue">{{ o.optionLabel }}</el-checkbox>
        </el-checkbox-group>
        <el-input v-else v-model="formData[f.fieldKey]" :placeholder="f.placeholder" />
      </el-form-item>

      <el-form-item>
        <el-button @click="save('draft')" :loading="saving">存为草稿</el-button>
        <el-button v-if="leader" type="primary" @click="saveAndSubmit" :loading="saving">保存并提交</el-button>
        <el-button @click="$router.push('/portal/my-works')">返回作品投稿</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script>
import { formSchema, createProject, updateProject, submitProject, myProject, checkProjectName, submissionInfo } from '@/api/contest/portal'
import ContestUpload from '@/components/ContestUpload'

import { trackOptions } from '@/api/contest/review'
export default {
  mixins: [trackOptions],
  name: 'PortalSubmit',
  components: { ContestUpload },
  data() {
    return {
      leader: false, loading: false, saving: false, confirmed: false,
      schema: [], formData: {},
      form: { projectId: null, revision: 0, projectName: '', track: 'A', direction: '', teacherName: '', teamMembers: '', summary: '', workUrl: '', demoUrl: '', materialUrl: '', coverUrl: '' }
    }
  },
  watch: {
    tracks(v) { if (!this.$route.query.id && !v[this.form.track]) { this.form.track=Object.keys(v)[0]; this.loadSchema() } }
  },
  async created() {
    const { data } = await submissionInfo()
    if (!data.canEdit) return this.$router.replace('/portal/my-works')
    this.leader = data.leader
    this.confirmed = true
    const id = this.$route.query.id
    if (id) {
      this.loading = true
      myProject(id).then(res => {
        const p = res.data.project
        Object.keys(this.form).forEach(k => { if (p[k] != null) this.form[k] = p[k] })
        try { this.formData = JSON.parse(p.formData || '{}') } catch (e) { this.formData = {} }
        this.loadSchema()
      }).finally(() => { this.loading = false })
    } else {
      this.loadSchema()
    }
  },
  methods: {
    loadSchema() {
      formSchema(this.form.track).then(res => {
        this.schema = res.data || []
        this.schema.forEach(f => {
          if (f.fieldType === 'checkbox' && !Array.isArray(this.formData[f.fieldKey])) {
            this.$set(this.formData, f.fieldKey, [])
          }
        })
      })
    },
    checkName() {
      if (!this.form.projectName) return
      checkProjectName(this.form.projectName, this.form.projectId).then(res => {
        if (!res.data) this.$message.warning('作品名称已存在，请换一个')
      })
    },
    buildPayload() {
      return { ...this.form, formData: JSON.stringify(this.formData) }
    },
    save(status) {
      if (!this.form.projectName) { this.$message.warning('请填写作品名称'); return Promise.reject() }
      this.saving = true
      const payload = this.buildPayload()
      const req = this.form.projectId ? updateProject(payload) : createProject(payload)
      return req.then(res => {
        if (this.form.projectId) this.form.revision++
        else this.form.projectId = res.data.projectId
        this.$message.success('已保存草稿')
        return this.form.projectId
      }).finally(() => { this.saving = false })
    },
    saveAndSubmit() {
      if (this.form.track === 'A' && !this.form.teacherName) {
        this.$message.warning('A赛道请填写任课老师')
        return
      }
      this.save().then(id => {
        this.saving = true
        submitProject(id).then(() => {
          this.$message.success('提交成功，作品已进入评审流程')
          this.$router.push('/portal/my-works')
        }).finally(() => { this.saving = false })
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.page-head { margin-bottom: var(--sp-5); }
.page-head .p-eyebrow { margin: 0 0 var(--sp-3); }
.page-head h1 { font-size: 34px; margin: 0; }
.submit-card { padding: var(--sp-6) var(--sp-7); }
.mb { margin-bottom: var(--sp-4); }
.submit-card >>> .el-divider__text { font-family: var(--font-display); font-weight: 900; color: var(--ink); font-size: 16px; background: var(--card); }
.submit-card >>> .el-divider { background: var(--line); }
.submit-card >>> .el-form-item__label { color: var(--text-1); font-weight: 600; }
@media (max-width: 640px) {
  .submit-card { padding: 18px; }
  .submit-card >>> .el-form-item__label { width: 100% !important; text-align: left; float: none; display: block; }
  .submit-card >>> .el-form-item__content { margin-left: 0 !important; }
  .submit-card >>> .el-radio-group { display: flex; flex-wrap: wrap; gap: 10px; }
  .submit-card >>> .el-button { margin: 4px 6px 4px 0; }
}
</style>