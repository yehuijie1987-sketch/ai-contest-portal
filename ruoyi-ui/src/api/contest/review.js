import request from '@/utils/request'

// ===== 公开评分配置 =====
export function reviewConfig(track) {
  return request({ url: '/portal/review/config', method: 'get', params: { track } })
}

// ===== 管理端 =====
export function expertList(query) {
  return request({ url: '/contest/review/expert/list', method: 'get', params: query })
}
export function importExperts(data) {
  return request({ url: '/contest/review/expert/import', method: 'post', data })
}
export function resetExpertPwd(id, password) {
  return request({ url: '/contest/review/expert/' + id + '/reset', method: 'post', data: { password } })
}
export function removeExpert(id) {
  return request({ url: '/contest/review/expert/' + id, method: 'delete' })
}
export function groupList() {
  return request({ url: '/contest/review/group/list', method: 'get' })
}
export function autoFormGroups(size) {
  return request({ url: '/contest/review/group/auto-form', params:{size}, method: 'post' })
}
export function removeGroup(id) {
  return request({ url: '/contest/review/group/' + id, method: 'delete' })
}
export function setExpertGroup(id, groupId) {
  return request({ url: '/contest/review/expert/' + id + '/group', method: 'post', data: { groupId } })
}
export function autoAssign(reassign) {
  return request({ url: '/contest/review/auto-assign', method: 'post', data: { reassign } })
}
export function reviewRanking(track) {
  return request({ url: '/contest/review/ranking', method: 'get', params: { track } })
}
export function workScores(id) {
  return request({ url: '/contest/review/work/' + id + '/scores', method: 'get' })
}
export function confirmDq(id, approve, reason) {
  return request({ url: '/contest/review/work/' + id + '/dq', method: 'post', data: { approve, reason } })
}
export function finalizeWork(id, data) {
  return request({ url: '/contest/review/work/' + id + '/finalize', method: 'post', data })
}
export function autoAwardPreview() {
  return request({ url: '/contest/review/auto-award/preview', method: 'post' })
}
export function autoAwardApply() {
  return request({ url: '/contest/review/auto-award/apply', method: 'post' })
}

// ===== 专家工作台 =====
export function expertMe() {
  return request({ url: '/portal/expert/me', method: 'get' })
}
export function expertMyWorks() {
  return request({ url: '/portal/expert/my-works', method: 'get' })
}
export function expertMyScore(projectId) {
  return request({ url: '/portal/expert/score/' + projectId, method: 'get' })
}
export function expertWork(projectId) {
  return request({ url: '/portal/expert/work/' + projectId, method: 'get' })
}
export function expertSubmitScore(projectId, data) {
  return request({ url: '/portal/expert/score/' + projectId, method: 'post', data })
}
export const trackOptions = {
  data() { return { tracks: {} } },
  created() { request({ url: '/portal/review/tracks' }).then(r => { this.tracks = r.data }) }
}
export const reviewAction = (id, action, data) => request({ url: '/contest/review/work/' + id + '/' + action, method: 'post', data })
