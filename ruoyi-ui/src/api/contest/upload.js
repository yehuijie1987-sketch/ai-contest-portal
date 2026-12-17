import request from '@/utils/request'

// 上传模式与公开配置
export function uploadConfig() {
  return request({ url: '/portal/upload/config', method: 'get' })
}
// OSS 直传临时凭证（分片断点续传）
export function uploadSts() {
  return request({ url: '/portal/upload/sts', method: 'get' })
}
// OSS PostObject 政策签名（表单直传）
export function uploadPolicy() {
  return request({ url: '/portal/upload/policy', method: 'get' })
}
