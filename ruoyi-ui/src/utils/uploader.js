// 作品文件上传器 · 高并发直传架构
// oss 模式：前端用 STS 临时凭证直传阿里云 OSS（分片+断点续传），大流量不经应用服务器
// local 模式：经参赛者专用接口中转（无 OSS 时本地联调），保留投稿期与资格校验
import request from '@/utils/request'
import { uploadConfig, uploadSts } from '@/api/contest/upload'
import OSS from 'ali-oss'

let cachedConfig = null
export async function getUploadConfig() {
  if (!cachedConfig) {
    const r = await uploadConfig()
    cachedConfig = r.data || { mode: 'local' }
  }
  return cachedConfig
}

// 统一上传入口，返回 { url, name }
export async function uploadFile(file, { onProgress } = {}) {
  const cfg = await getUploadConfig()
  if (cfg.mode === 'oss') return ossUpload(file, onProgress)
  return localUpload(file, onProgress)
}

async function localUpload(file, onProgress) {
  const fd = new FormData()
  fd.append('file', file)
  const r = await request({
    url: '/portal/upload/local', method: 'post', data: fd,
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: e => { if (onProgress && e.total) onProgress(Math.round(e.loaded / e.total * 100)) }
  })
  if (r.code !== 200) throw new Error(r.msg || '上传失败')
  return { url: r.url, name: file.name }
}

async function ossUpload(file, onProgress) {
  const sts = (await uploadSts()).data
  const client = new OSS({
    region: sts.region,
    accessKeyId: sts.accessKeyId,
    accessKeySecret: sts.accessKeySecret,
    stsToken: sts.securityToken,
    bucket: sts.bucket,
    endpoint: sts.endpoint,
    secure: true
  })
  const key = sts.dir + Date.now() + '_' + Math.random().toString(36).slice(2, 8) + '_' + file.name
  const cpKey = 'oss_cp_' + key
  let checkpoint = null
  try { checkpoint = JSON.parse(localStorage.getItem(cpKey)) } catch (e) { checkpoint = null }
  await client.multipartUpload(key, file, {
    partSize: 1024 * 1024,
    parallel: 4,
    progress: (p, cpt) => {
      if (onProgress) onProgress(Math.round(p * 100))
      try { localStorage.setItem(cpKey, JSON.stringify(cpt)) } catch (e) { /* 存储已满时继续上传 */ }
    },
    checkpoint
  })
  try { localStorage.removeItem(cpKey) } catch (e) { /* 清理失败不影响上传结果 */ }
  const prefix = sts.cdnPrefix || ('https://' + sts.bucket + '.' + sts.endpoint)
  return { url: prefix.replace(/\/$/, '') + '/' + key, name: file.name, key }
}
