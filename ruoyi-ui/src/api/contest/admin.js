import request from '@/utils/request'

// 赛程
export function listStage(query) { return request({ url: '/contest/stage/list', method: 'get', params: query }) }
export function getStage(id) { return request({ url: '/contest/stage/' + id, method: 'get' }) }
export function addStage(data) { return request({ url: '/contest/stage', method: 'post', data }) }
export function updateStage(data) { return request({ url: '/contest/stage', method: 'put', data }) }
export function delStage(ids) { return request({ url: '/contest/stage/' + ids, method: 'delete' }) }

// 作品
export function listProject(query) { return request({ url: '/contest/project/list', method: 'get', params: query }) }
export function getProject(id) { return request({ url: '/contest/project/' + id, method: 'get' }) }
export function updateProject(data) { return request({ url: '/contest/project', method: 'put', data }) }
export function shelfProject(projectId, shelfStatus) { return request({ url: '/contest/project/shelf', method: 'put', data: { projectId, shelfStatus } }) }
export function changeStatus(projectId, status) { return request({ url: '/contest/project/status', method: 'put', data: { projectId, status } }) }
export function returnProject(projectId, returnReason) { return request({ url: '/contest/project/return', method: 'put', data: { projectId, returnReason } }) }
export function syncProject(id) { return request({ url: '/contest/project/sync/' + id, method: 'post' }) }
export function delProject(ids) { return request({ url: '/contest/project/' + ids, method: 'delete' }) }

// 投票
export function listVote(query) { return request({ url: '/contest/vote/list', method: 'get', params: query }) }
export function voteStats(topN) { return request({ url: '/contest/vote/stats', method: 'get', params: { topN } }) }
export function adminRevoke(userId, projectId) { return request({ url: '/contest/vote/revoke', method: 'post', data: { userId, projectId } }) }
export function delVote(ids) { return request({ url: '/contest/vote/' + ids, method: 'delete' }) }

// 播客
export function listPodcast(query) { return request({ url: '/contest/podcast/list', method: 'get', params: query }) }
export function getPodcast(id) { return request({ url: '/contest/podcast/' + id, method: 'get' }) }
export function addPodcast(data) { return request({ url: '/contest/podcast', method: 'post', data }) }
export function updatePodcast(data) { return request({ url: '/contest/podcast', method: 'put', data }) }
export function delPodcast(ids) { return request({ url: '/contest/podcast/' + ids, method: 'delete' }) }

// 奖项
export function listAwards(query) { return request({ url: '/contest/awards/list', method: 'get', params: query }) }
export function getAwards(id) { return request({ url: '/contest/awards/' + id, method: 'get' }) }
export function addAwards(data) { return request({ url: '/contest/awards', method: 'post', data }) }
export function updateAwards(data) { return request({ url: '/contest/awards', method: 'put', data }) }
export function delAwards(ids) { return request({ url: '/contest/awards/' + ids, method: 'delete' }) }

// 获奖结果
export function listResult(query) { return request({ url: '/contest/result/list', method: 'get', params: query }) }
export function saveResult(data) { return request({ url: '/contest/result', method: 'post', data }) }
export function publicityResult(resultId, publicityStatus) { return request({ url: '/contest/result/publicity', method: 'put', data: { resultId, publicityStatus } }) }
export function delResult(ids) { return request({ url: '/contest/result/' + ids, method: 'delete' }) }

// 动态表单
export function listField(query) { return request({ url: '/contest/form/field/list', method: 'get', params: query }) }
export function getField(id) { return request({ url: '/contest/form/field/' + id, method: 'get' }) }
export function addField(data) { return request({ url: '/contest/form/field', method: 'post', data }) }
export function updateField(data) { return request({ url: '/contest/form/field', method: 'put', data }) }
export function delField(ids) { return request({ url: '/contest/form/field/' + ids, method: 'delete' }) }
export function optionsByField(fieldId) { return request({ url: '/contest/form/option/byField/' + fieldId, method: 'get' }) }
export function addOption(data) { return request({ url: '/contest/form/option', method: 'post', data }) }
export function updateOption(data) { return request({ url: '/contest/form/option', method: 'put', data }) }
export function delOption(ids) { return request({ url: '/contest/form/option/' + ids, method: 'delete' }) }
export function schemaAll() { return request({ url: '/contest/form/schema/all', method: 'get' }) }