import request from '@/utils/request'

// ---- 公开接口 ----
export function registrationInfo() {
  return request({ url: '/portal/registration', method: 'get' })
}
export function portalHome() {
  return request({ url: '/portal/home', method: 'get' })
}
export function portalStages() {
  return request({ url: '/portal/stages', method: 'get' })
}
export function portalNotices(query) {
  return request({ url: '/portal/notices', method: 'get', params: query })
}
export function plazaWorks(query) {
  return request({ url: '/portal/works', method: 'get', params: query })
}
export function workDetail(id) {
  return request({ url: '/portal/works/' + id, method: 'get' })
}
export function workByCode(code) {
  return request({ url: '/portal/works/s/' + code, method: 'get' })
}
export function voteRanking(topN) {
  return request({ url: '/portal/ranking', method: 'get', params: { topN } })
}
export function formSchema(track) {
  return request({ url: '/portal/form/schema', method: 'get', params: { track } })
}
export function podcastList() {
  return request({ url: '/portal/podcast', method: 'get' })
}
export function podcastDetail(id) {
  return request({ url: '/portal/podcast/' + id, method: 'get' })
}
export function podcastPlay(id) {
  return request({ url: '/portal/podcast/play/' + id, method: 'post' })
}
export function portalAwards() {
  return request({ url: '/portal/awards', method: 'get' })
}
export function portalPublicity() {
  return request({ url: '/portal/publicity', method: 'get' })
}

// ---- 登录用户接口 ----
export function myConfirm() {
  return request({ url: '/portal/user/confirm', method: 'get' })
}
export function saveConfirm(data) {
  return request({ url: '/portal/user/confirm', method: 'post', data })
}
export function quitContest() {
  return request({ url: '/portal/user/quit', method: 'post' })
}
export function myWorks(query) {
  return request({ url: '/portal/user/my-works', method: 'get', params: query })
}
export function myProject(id) {
  return request({ url: '/portal/user/project/' + id, method: 'get' })
}
export function checkProjectName(name, excludeId) {
  return request({ url: '/portal/user/project/checkName', method: 'get', params: { name, excludeId } })
}
export function createProject(data) {
  return request({ url: '/portal/user/project', method: 'post', data })
}
export function updateProject(data) {
  return request({ url: '/portal/user/project', method: 'put', data })
}
export function submitProject(id) {
  return request({ url: '/portal/user/project/submit/' + id, method: 'post' })
}
export function withdrawProject(id) {
  return request({ url: '/portal/user/project/withdraw/' + id, method: 'post' })
}
export function deleteProject(id) {
  return request({ url: '/portal/user/project/' + id, method: 'delete' })
}
export function projectMaterials(projectId) {
  return request({ url: '/portal/user/materials/' + projectId, method: 'get' })
}
export function addMaterial(data) {
  return request({ url: '/portal/user/material', method: 'post', data })
}
export function removeMaterial(id) {
  return request({ url: '/portal/user/material/' + id, method: 'delete' })
}
export function toggleFavorite(projectId) {
  return request({ url: '/portal/user/favorite/' + projectId, method: 'post' })
}
export function myFavorites() {
  return request({ url: '/portal/user/favorites', method: 'get' })
}
export function castVote(projectId) {
  return request({ url: '/portal/user/vote/' + projectId, method: 'post', headers: { 'X-Device-Id': deviceId() } })
}
export function revokeVote(projectId) {
  return request({ url: '/portal/user/vote/revoke/' + projectId, method: 'post' })
}
export function voteMyStatus() {
  return request({ url: '/portal/user/vote/myStatus', method: 'get' })
}
export function togglePodcastFavorite(podcastId) {
  return request({ url: '/portal/user/podcast/favorite/' + podcastId, method: 'post' })
}
export function myInfo() {
  return request({ url: '/portal/user/my-info', method: 'get' })
}

function deviceId() {
  let id = localStorage.getItem('contest-device-id')
  if (!id) {
    id = 'd-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 10)
    localStorage.setItem('contest-device-id', id)
  }
  return id
}
export function submissionInfo() {
  return request({ url: '/portal/user/submission', method: 'get' })
}
