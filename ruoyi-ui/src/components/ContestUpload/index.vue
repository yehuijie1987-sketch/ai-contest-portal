<template>
  <div class="contest-upload">
    <el-upload
      drag
      :accept="accept"
      :show-file-list="false"
      :before-upload="beforeUpload"
      :http-request="customUpload"
      :disabled="uploading"
      class="cu-drop"
    >
      <div v-if="!uploading" class="cu-inner">
        <i class="el-icon-upload"></i>
        <div class="cu-text">将文件拖到此处，或<em>点击上传</em></div>
        <div class="cu-tip">{{ tip || ('支持 ' + (accept || '文件') + '，单文件 ≤ ' + maxSize + 'MB') }}</div>
      </div>
      <div v-else class="cu-inner">
        <el-progress type="circle" :percentage="progress" :width="80" color="#c63d0b"></el-progress>
        <div class="cu-text">上传中 {{ progress }}%（大文件分片直传，可断点续传）</div>
      </div>
    </el-upload>

    <div v-if="value && !uploading" class="cu-done">
      <a :href="$safeUrl(value)" target="_blank" class="cu-link">{{ fileName || '已上传文件' }} ↗</a>
      <span class="cu-url">{{ value }}</span>
    </div>

    <div class="cu-manual">
      <el-input v-model="manualUrl" size="small" placeholder="或手动粘贴已有链接（https://...）" @keyup.enter.native="useManual">
        <el-button slot="append" @click="useManual">使用链接</el-button>
      </el-input>
    </div>
  </div>
</template>

<script>
import { uploadFile } from '@/utils/uploader'

export default {
  name: 'ContestUpload',
  props: {
    value: { type: String, default: '' },
    accept: { type: String, default: '' },
    maxSize: { type: Number, default: 500 },
    tip: { type: String, default: '' }
  },
  data() { return { uploading: false, progress: 0, fileName: '', manualUrl: '' } },
  methods: {
    beforeUpload(file) {
      if (file.size > this.maxSize * 1024 * 1024) {
        this.$message.error('文件超过 ' + this.maxSize + 'MB 上限')
        return false
      }
      return true
    },
    customUpload(option) {
      this.uploading = true
      this.progress = 0
      this.fileName = option.file.name
      uploadFile(option.file, { onProgress: p => { this.progress = p } })
        .then(r => {
          this.$emit('input', r.url)
          this.$emit('uploaded', r)
          this.uploading = false
          this.progress = 100
          this.$message.success('上传成功')
        })
        .catch(e => {
          this.uploading = false
          this.$message.error((e && e.message) || '上传失败，请重试')
        })
    },
    useManual() {
      const u = (this.manualUrl || '').trim()
      if (!/^https?:\/\//i.test(u)) { this.$message.warning('请输入 http/https 链接'); return }
      this.$emit('input', u)
      this.fileName = '手动链接'
      this.$message.success('已使用链接')
    }
  }
}
</script>

<style scoped>
.contest-upload { width: 100%; }
.cu-drop ::v-deep .el-upload { width: 100%; }
.cu-drop ::v-deep .el-upload-dragger { width: 100%; background: var(--card-2); border: 1px dashed var(--line-2); border-radius: 6px; }
.cu-drop ::v-deep .el-upload-dragger:hover { border-color: var(--neon-cyan); }
.cu-inner { padding: 18px 0; }
.cu-inner .el-icon-upload { font-size: 40px; color: var(--neon-cyan); margin: 0; }
.cu-text { color: var(--text-2); font-size: 14px; margin-top: 8px; }
.cu-text em { color: var(--neon-cyan); font-style: normal; }
.cu-tip { color: var(--text-3); font-size: 12px; margin-top: 6px; }
.cu-done { margin-top: 10px; display: flex; flex-direction: column; gap: 4px; }
.cu-link { color: var(--neon-cyan); font-weight: 700; text-decoration: none; }
.cu-url { color: var(--text-3); font-size: 12px; word-break: break-all; }
.cu-manual { margin-top: 10px; }
</style>
