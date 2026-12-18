// 高校 AI 创新大赛门户 全链路用例测试
// 用法: node test/e2e-test.mjs [baseUrl]
const BASE = process.argv[2] || 'http://localhost:8080'
let passed = 0, failed = 0
const failures = []

function ok(name, cond, extra = '') {
  if (cond) { passed++; console.log('  ✓ ' + name) }
  else { failed++; failures.push(name + ' ' + extra); console.log('  ✗ ' + name + ' ' + extra) }
}

async function api(method, path, { token, body, params } = {}) {
  let url = BASE + path
  if (params) url += '?' + new URLSearchParams(params)
  const res = await fetch(url, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body ? JSON.stringify(body) : undefined
  })
  return res.json()
}

async function login(username, password) {
  const r = await api('POST', '/login', { body: { username, password } })
  if (r.code !== 200) throw new Error('登录失败 ' + username + ': ' + r.msg)
  return r.token
}

const suffix = Date.now().toString(36)
const stu1 = 'test_a_' + suffix, stu2 = 'test_b_' + suffix

async function main() {
  console.log('== 1. 管理端登录与基础数据 ==')
  const admin = await login('admin', process.env.ADMIN_PWD || 'Contest@2026#Admin')
  ok('admin 登录', !!admin)
  // 报名阶段需覆盖测试日（新增状态机校验）
  const stageInit = await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
  const registerStage = stageInit.rows.find(s => s.stageCode === 'register')
  const now0 = new Date(), day0 = 86400000
  const local0 = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }
  await api('PUT', '/contest/stage', { token: admin, body: { ...registerStage, startTime: local0(new Date(now0.getTime() - day0)), endTime: local0(new Date(now0.getTime() + day0)) } })
  await new Promise(r => setTimeout(r, 31000))

  const home = await api('GET', '/portal/home')
  ok('门户首页聚合', home.code === 200 && Array.isArray(home.data.stages) && home.data.stages.length >= 5)
  const stages = await api('GET', '/portal/stages')
  ok('公开赛程', stages.code === 200 && stages.data.length >= 5)
  const schema = await api('GET', '/portal/form/schema', { params: { track: 'A' } })
  ok('动态表单schema', schema.code === 200 && schema.data.length >= 4 && schema.data[0].options.length > 0)
  const awards = await api('GET', '/portal/awards')
  ok('奖项配置公开', awards.code === 200 && awards.data.length >= 8)

  console.log('== 2. 创建测试学生账号 ==')
  for (const u of [stu1, stu2]) {
    const r = await api('POST', '/system/user', { token: admin, body: { userName: u, nickName: u, password: 'Test@12345', status: '0', roleIds: [2] } })
    ok('创建用户 ' + u, r.code === 200, r.msg || '')
  }
  const t1 = await login(stu1, 'Test@12345')
  const t2 = await login(stu2, 'Test@12345')
  ok('学生登录（免验证码）', !!t1 && !!t2)

  console.log('== 3. 参赛确认 ==')
  const noConfirm = await api('POST', '/portal/user/project', { token: t1, body: { projectName: '未确认作品' + suffix, track: 'A' } })
  ok('未确认参赛禁止投稿', noConfirm.code !== 200)
  const cf = await api('POST', '/portal/user/confirm', { token: t1, body: { realName: '测试学生甲', studentNo: 'A' + suffix, college: '信息学院', phone: '13800000001' } })
  ok('参赛确认', cf.code === 200 && cf.data.confirmStatus === '0')
  await api('POST', '/portal/user/confirm', { token: t2, body: { realName: '测试学生乙', studentNo: 'B' + suffix, college: '信息学院' } })

  console.log('== 4. 投稿全流程 ==')
  const dupName = '测试作品' + suffix
  const p1 = await api('POST', '/portal/user/project', { token: t1, body: { projectName: dupName, track: 'A', teacherName: '张老师', direction: 'AI应用', summary: '全链路测试作品', demoUrl: 'https://example.com/demo', formData: JSON.stringify({ work_type: 'app', ai_tools: ['qwenwork'], innovation: '测试创新点' }) } })
  ok('创建草稿', p1.code === 200 && p1.data.status === 'draft' && p1.data.shareCode.length === 8)
  const pid = p1.data.projectId
  const shareCode = p1.data.shareCode
  const dup = await api('POST', '/portal/user/project', { token: t2, body: { projectName: dupName, track: 'B' } })
  ok('重名校验拦截', dup.code !== 200)
  const p2 = await api('POST', '/portal/user/project', { token: t2, body: { projectName: '缺项作品' + suffix, track: 'B', demoUrl: 'https://example.com/x', formData: '{}' } })
  const badSubmit2 = await api('POST', '/portal/user/project/submit/' + p2.data.projectId, { token: t2 })
  ok('必填表单校验拦截', badSubmit2.code !== 200, badSubmit2.msg || '')
  const sub = await api('POST', '/portal/user/project/submit/' + pid, { token: t1 })
  ok('提交作品', sub.code === 200, sub.msg || '')
  const othersEdit = await api('PUT', '/portal/user/project', { token: t2, body: { projectId: pid, summary: '恶意修改' } })
  ok('他人作品禁止修改', othersEdit.code !== 200)
  const lockedEdit = await api('PUT', '/portal/user/project', { token: t1, body: { projectId: pid, summary: '提交后修改' } })
  ok('已提交作品锁定', lockedEdit.code !== 200)

  console.log('== 5. 广场与分享 ==')
  const plaza = await api('GET', '/portal/works', { params: { pageNum: 1, pageSize: 10, keyword: '测试作品' + suffix } })
  ok('广场可搜到已提交作品', plaza.code === 200 && plaza.rows.some(r => r.projectId === pid))
  const byCode = await api('GET', '/portal/works/s/' + shareCode)
  ok('分享码直达', byCode.code === 200 && byCode.data.projectId === pid)
  const detail = await api('GET', '/portal/works/' + pid)
  ok('作品详情+浏览计数', detail.code === 200 && detail.data.viewCount >= 1)

  console.log('== 6. 过程材料 ==')
  const mat = await api('POST', '/portal/user/material', { token: t1, body: { projectId: pid, materialName: '过程记录', fileUrl: 'https://example.com/doc.pdf', fileType: 'pdf' } })
  ok('上传材料', mat.code === 200)
  const mats = await api('GET', '/portal/user/materials/' + pid, { token: t1 })
  ok('材料列表', mats.code === 200 && mats.data.length === 1)
  const matDel = await api('DELETE', '/portal/user/material/' + mats.data[0].materialId, { token: t2 })
  ok('他人材料禁止删除', matDel.code !== 200)

  console.log('== 7. 投票（调整投票期覆盖今天） ==')
  const stageList = await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
  const voteStage = stageList.rows.find(s => s.stageCode === 'vote')
  const now = new Date()
  const fmt = d => d.toISOString().slice(0, 19).replace('T', ' ')
  const start = new Date(now.getTime() - 86400000), end = new Date(now.getTime() + 86400000)
  // 用本地时区格式
  const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }
  const upStage = await api('PUT', '/contest/stage', { token: admin, body: { ...voteStage, startTime: local(start), endTime: local(end) } })
  ok('调整投票期', upStage.code === 200)
  await new Promise(r => setTimeout(r, 31000)) // 等赛程缓存过期(30s)

  const v1 = await api('POST', '/portal/user/vote/' + pid, { token: t2 })
  ok('投票成功', v1.code === 200 && v1.data.voteCount >= 1, v1.msg || '')
  const vDup = await api('POST', '/portal/user/vote/' + pid, { token: t2 })
  ok('重复投票拦截', vDup.code !== 200)
  const status = await api('GET', '/portal/user/vote/myStatus', { token: t2 })
  ok('我的投票状态', status.code === 200 && status.data.votedProjectIds.map(String).includes(String(pid)))
  const revoke = await api('POST', '/portal/user/vote/revoke/' + pid, { token: t2 })
  ok('撤回投票', revoke.code === 200)
  const vAgain = await api('POST', '/portal/user/vote/' + pid, { token: t2 })
  ok('撤回后可再投', vAgain.code === 200)
  const rank = await api('GET', '/portal/ranking', { params: { topN: 500 } })
  ok('排行榜含该作品', rank.code === 200 && rank.data.some(r => r.projectId === pid))

  console.log('== 8. 收藏 ==')
  const fav = await api('POST', '/portal/user/favorite/' + pid, { token: t2 })
  ok('收藏', fav.code === 200 && fav.data === true)
  const favs = await api('GET', '/portal/user/favorites', { token: t2 })
  ok('我的收藏列表', favs.code === 200 && favs.data.some(f => f.projectId === pid))
  const unfav = await api('POST', '/portal/user/favorite/' + pid, { token: t2 })
  ok('取消收藏', unfav.code === 200 && unfav.data === false)

  console.log('== 9. 播客 ==')
  const pod = await api('POST', '/contest/podcast', { token: admin, body: { title: '测试播客' + suffix, audioUrl: 'https://example.com/a.mp3', duration: 60, publishStatus: '1' } })
  ok('管理端新增播客', pod.code === 200)
  const podList = await api('GET', '/portal/podcast')
  const podItem = podList.data.find(p => p.title === '测试播客' + suffix)
  ok('门户播客列表', !!podItem)
  const play = await api('POST', '/portal/podcast/play/' + podItem.podcastId)
  ok('播放计数', play.code === 200)
  const podFav = await api('POST', '/portal/user/podcast/favorite/' + podItem.podcastId, { token: t1 })
  ok('播客收藏', podFav.code === 200 && podFav.data === true)

  console.log('== 10. 管理端作品/投票/公示 ==')
  const adminList = await api('GET', '/contest/project/list', { token: admin, params: { pageNum: 1, pageSize: 10, keyword: '测试作品' + suffix } })
  ok('管理端作品列表', adminList.code === 200 && adminList.rows.length >= 1)
  const shelf = await api('PUT', '/contest/project/shelf', { token: admin, body: { projectId: pid, shelfStatus: '0' } })
  ok('下架', shelf.code === 200)
  const plazaAfter = await api('GET', '/portal/works', { params: { keyword: '测试作品' + suffix } })
  ok('下架后广场不可见', !plazaAfter.rows.some(r => r.projectId === pid))
  await api('PUT', '/contest/project/shelf', { token: admin, body: { projectId: pid, shelfStatus: '1' } })
  const sync = await api('POST', '/contest/project/sync/' + pid, { token: admin })
  ok('评审同步（未配置时返回false不报错）', sync.code === 200 && sync.data === false)
  await new Promise(r => setTimeout(r, 2500)) // 等投票异步落库(2s刷盘)
  const voteList = await api('GET', '/contest/vote/list', { token: admin, params: { projectId: pid } })
  ok('投票明细', voteList.code === 200 && voteList.total >= 1)
  const awardList = await api('GET', '/contest/awards/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
  const awardId = awardList.rows[0].awardId
  const result = await api('POST', '/contest/result', { token: admin, body: { projectId: pid, awardId, finalScore: 92.5, rankNo: 1 } })
  ok('录入获奖结果', result.code === 200)
  const resultList = await api('GET', '/contest/result/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
  const resultRow = resultList.rows.find(r => r.projectId === pid)
  const pub = await api('PUT', '/contest/result/publicity', { token: admin, body: { resultId: resultRow.resultId, publicityStatus: '1' } })
  ok('开始公示', pub.code === 200)
  const publicity = await api('GET', '/portal/publicity')
  ok('门户公示可见', publicity.code === 200 && publicity.data.results.some(r => r.projectId === pid))

  console.log('== 10b. 管理员删除投票 + 作品删除级联清理 ==')
  const pc = await api('POST', '/portal/user/project', { token: t1, body: { projectName: '级联测试作品' + suffix, track: 'A', teacherName: '张老师', direction: 'AI应用', summary: '级联清理测试', demoUrl: 'https://example.com/cascade', formData: JSON.stringify({ work_type: 'app', ai_tools: ['qwenwork'], innovation: '级联测试' }) } })
  const cid = pc.data.projectId
  await api('POST', '/portal/user/project/submit/' + cid, { token: t1 })
  await new Promise(r => setTimeout(r, 3200)) // 避开投票最小间隔(3s)
  const cv = await api('POST', '/portal/user/vote/' + cid, { token: t2 })
  ok('级联作品投票', cv.code === 200 && cv.data.voteCount >= 1, cv.msg || '')
  await api('POST', '/portal/user/favorite/' + cid, { token: t2 })
  await api('POST', '/portal/user/material', { token: t1, body: { projectId: cid, materialName: '级联材料', fileUrl: 'https://example.com/c.pdf', fileType: 'pdf' } })
  await new Promise(r => setTimeout(r, 2500)) // 等投票异步落库
  const cvList = await api('GET', '/contest/vote/list', { token: admin, params: { projectId: cid } })
  const cvRow = cvList.rows.find(r => r.status === '0')
  const delVoteRes = await api('DELETE', '/contest/vote/' + cvRow.voteId, { token: admin })
  ok('管理员删除投票记录', delVoteRes.code === 200, delVoteRes.msg || '')
  const cvAfter = await api('GET', '/contest/vote/list', { token: admin, params: { projectId: cid } })
  ok('投票记录已物理删除', cvAfter.total === 0)
  const stAfter = await api('GET', '/portal/user/vote/myStatus', { token: t2 })
  ok('删除后投票资格恢复(Redis回退)', !stAfter.data.votedProjectIds.map(String).includes(String(cid)))
  const rankAfter = await api('GET', '/portal/ranking', { params: { topN: 50 } })
  ok('删除后排行榜同步扣减', !rankAfter.data.some(r => r.projectId === cid))
  const delProj = await api('DELETE', '/contest/project/' + cid, { token: admin })
  ok('删除级联测试作品', delProj.code === 200, delProj.msg || '')
  const matsAfter = await api('GET', '/portal/user/materials/' + cid, { token: t1 })
  ok('材料级联清理', matsAfter.code !== 200 || (matsAfter.data || []).length === 0)
  const favsAfter = await api('GET', '/portal/user/favorites', { token: t2 })
  ok('收藏级联清理', !favsAfter.data.some(f => f.projectId === cid))
  const voteAfterDel = await api('GET', '/contest/vote/list', { token: admin, params: { projectId: cid } })
  ok('投票级联清理', voteAfterDel.total === 0)

  console.log('== 11. 动态表单热配置 ==')
  const newField = await api('POST', '/contest/form/field', { token: admin, body: { fieldKey: 'test_field_' + suffix, fieldLabel: '测试字段', fieldType: 'text', required: '0', track: 'ALL', sortOrder: 99, status: '0' } })
  ok('新增表单字段', newField.code === 200)
  const schema2 = await api('GET', '/portal/form/schema', { params: { track: 'A' } })
  ok('门户schema即时生效', schema2.data.some(f => f.fieldKey === 'test_field_' + suffix))

  console.log('== 12. 权限边界 ==')
  const noAuth = await api('GET', '/portal/user/my-works')
  ok('未登录访问用户接口401', noAuth.code === 401)
  const stuAdmin = await api('GET', '/contest/project/list', { token: t1 })
  ok('学生访问管理端403', stuAdmin.code === 403)

  console.log('== 13. 清理测试数据 ==')
  await api('PUT', '/contest/result/publicity', { token: admin, body: { resultId: resultRow.resultId, publicityStatus: '0' } })
  await api('DELETE', '/contest/result/' + resultRow.resultId, { token: admin })
  await api('DELETE', '/contest/podcast/' + podItem.podcastId, { token: admin })
  const fieldList = await api('GET', '/contest/form/field/list', { token: admin, params: { pageNum: 1, pageSize: 200 } })
  const testField = fieldList.rows.find(f => f.fieldKey === 'test_field_' + suffix)
  if (testField) await api('DELETE', '/contest/form/field/' + testField.fieldId, { token: admin })
  await api('DELETE', '/contest/project/' + pid + ',' + p2.data.projectId, { token: admin })
  // 恢复投票期与报名期
  await api('PUT', '/contest/stage', { token: admin, body: voteStage })
  await api('PUT', '/contest/stage', { token: admin, body: registerStage })
  // 删除测试用户
  const userList = await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 200 } })
  for (const u of userList.rows.filter(u => [stu1, stu2].includes(u.userName))) {
    await api('DELETE', '/system/user/' + u.userId, { token: admin })
  }
  const check = await api('GET', '/contest/project/list', { token: admin, params: { keyword: suffix } })
  ok('测试作品已清理', check.total === 0)
  console.log('清理完成（测试用户/作品/播客/字段/获奖记录已删除，投票期已恢复）')

  console.log('\n========================================')
  console.log(`结果: ${passed} 通过, ${failed} 失败`)
  if (failures.length) { console.log('失败项:'); failures.forEach(f => console.log('  - ' + f)) }
  process.exit(failed ? 1 : 0)
}

main().catch(e => { console.error('测试异常:', e); process.exit(1) })