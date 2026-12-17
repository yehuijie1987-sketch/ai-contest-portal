// 学校+赛事双层隔离端到端验收
const BASE = process.argv[2] || 'http://localhost:8080'
const suffix = Date.now().toString(36)
const schoolCode = 'b' + suffix
const contestCode = 'ai' + suffix
const contest2Code = 'ai2' + suffix
const T = {
  D: {}, B: { school: schoolCode, contest: contestCode }, B2: { school: schoolCode, contest: contest2Code }
}
let passed = 0, failed = 0
const failures = []
function ok(name, cond, extra = '') { if (cond) { passed++; console.log('  ✓ ' + name) } else { failed++; failures.push(name + ' ' + extra); console.log('  ✗ ' + name + ' ' + extra) } }
async function api(method, path, { token, body, params, tenant = 'D' } = {}) {
  let url = BASE + path; if (params) url += '?' + new URLSearchParams(params)
  const t = T[tenant]
  const headers = { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }
  if (t.school) headers['X-School-Code'] = t.school
  if (t.contest) headers['X-Contest-Code'] = t.contest
  const r = await fetch(url, { method, headers, body: body ? JSON.stringify(body) : undefined })
  return r.json()
}
const login = async (u, p) => (await api('POST', '/login', { body: { username: u, password: p } })).token
const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }
const activeSpan = { startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000)) }

async function main() {
  const admin = await login('admin', process.env.ADMIN_PWD || 'Contest@2026#Admin')
  const createdUsers = [], createdProjects = [], createdExperts = [], createdGroups = [], createdStages = []
  let schoolId, eventId, event2Id, studentId, managerId
  try {
    console.log('== 建立学校B与两个赛事 ==')
    const school = await api('POST', '/contest/school', { token: admin, body: { schoolCode, schoolName: '隔离测试学校' + suffix } })
    ok('创建第二所学校', school.code === 200, school.msg)
    schoolId = school.data.schoolId
    const event = await api('POST', '/contest/event', { token: admin, body: { schoolId, contestCode, contestName: '隔离赛事一' } })
    const event2 = await api('POST', '/contest/event', { token: admin, body: { schoolId, contestCode: contest2Code, contestName: '隔离赛事二' } })
    ok('同校创建两个独立赛事', event.code === 200 && event2.code === 200, JSON.stringify([event, event2]))
    eventId = event.data.contestId; event2Id = event2.data.contestId

    const defaultStages = (await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })).rows
    for (const st of defaultStages) await api('PUT', '/contest/stage', { token: admin, body: { ...st, ...activeSpan } })
    for (const tenant of ['B', 'B2']) {
      for (const st of defaultStages) {
        const body = { ...st, stageId: null, stageName: tenant === 'B' ? 'B专属' + st.stageName : st.stageName, ...activeSpan }
        const r = await api('POST', '/contest/stage', { token: admin, body, tenant })
        if (r.code === 200) createdStages.push({ tenant, id: r.data?.stageId })
      }
    }
    const publicB = await api('GET', '/portal/stages', { tenant: 'B' })
    const publicD = await api('GET', '/portal/stages')
    ok('赛程按赛事隔离且默认赛程不被覆盖', publicB.data.every(s => s.stageName.startsWith('B专属')) && publicD.data.every(s => !s.stageName.startsWith('B专属')))

    const mkUser = async (name, roleIds) => {
      await api('POST', '/system/user', { token: admin, body: { userName: name, nickName: name, password: 'Wwta@11203', status: '0', roleIds } })
      createdUsers.push(name)
      const token = await login(name, 'Wwta@11203')
      const list = (await api('GET', '/system/user/list', { token: admin, params: { userName: name, pageNum: 1, pageSize: 5 } })).rows
      return { token, userId: list[0].userId }
    }
    const student = await mkUser('ts_' + suffix, [2]); studentId = student.userId
    const manager = await mkUser('tm_' + suffix, [4]); managerId = manager.userId
    for (const tenant of ['D', 'B', 'B2']) {
      const c = await api('POST', '/portal/user/confirm', { token: student.token, body: { realName: '隔离学生', studentNo: 'TENANT' + suffix }, tenant })
      ok('同一学号可在不同赛事确认(' + tenant + ')', c.code === 200, c.msg)
    }
    await api('POST', '/contest/event/' + eventId + '/admins/' + managerId, { token: admin, tenant: 'B' })

    console.log('== 同名作品与公共数据隔离 ==')
    const createWork = async tenant => {
      const schema = (await api('GET', '/portal/form/schema', { params: { track: 'A' }, tenant })).data
      const fd = {}; schema.forEach(f => { if (f.required === '1') fd[f.fieldKey] = f.fieldType === 'checkbox' ? [(f.options[0] || {}).optionValue] : (f.options[0] || {}).optionValue || '测试' })
      const r = await api('POST', '/portal/user/project', { token: student.token, body: { projectName: '同名隔离作品' + suffix, track: 'A', direction: 'AI应用', summary: '多租户测试', demoUrl: 'https://example.com/tenant', formData: JSON.stringify(fd) }, tenant })
      ok('不同赛事允许同名作品(' + tenant + ')', r.code === 200, r.msg)
      const pid = r.data.projectId; createdProjects.push({ tenant, pid })
      await api('POST', '/portal/user/project/submit/' + pid, { token: student.token, tenant })
      return pid
    }
    const defaultPid = await createWork('D'), bPid = await createWork('B'), b2Pid = await createWork('B2')
    const listD = (await api('GET', '/portal/works')).rows.map(x => x.projectId)
    const listB = (await api('GET', '/portal/works', { tenant: 'B' })).rows.map(x => x.projectId)
    const listB2 = (await api('GET', '/portal/works', { tenant: 'B2' })).rows.map(x => x.projectId)
    ok('默认赛事不含其他赛事作品', listD.includes(defaultPid) && !listD.includes(bPid) && !listD.includes(b2Pid))
    ok('赛事B仅含B作品', listB.includes(bPid) && !listB.includes(defaultPid) && !listB.includes(b2Pid))
    ok('赛事B2仅含B2作品', listB2.includes(b2Pid) && !listB2.includes(defaultPid) && !listB2.includes(bPid))
    const cross = await api('GET', '/portal/works/' + bPid)
    ok('默认赛事访问B作品详情被拒绝', cross.code !== 200, cross.msg || '')

    console.log('== 投票与Redis隔离 ==')
    const vote = await api('POST', '/portal/user/vote/' + bPid, { token: student.token, tenant: 'B' })
    ok('赛事B投票成功', vote.code === 200, vote.msg)
    const statusD = await api('GET', '/portal/user/vote/myStatus', { token: student.token })
    const statusB = await api('GET', '/portal/user/vote/myStatus', { token: student.token, tenant: 'B' })
    const statusB2 = await api('GET', '/portal/user/vote/myStatus', { token: student.token, tenant: 'B2' })
    ok('同一用户在三个赛事额度独立', statusD.data.totalUsed === 0 && statusB.data.totalUsed === 1 && statusB2.data.totalUsed === 0, JSON.stringify([statusD.data, statusB.data, statusB2.data]))
    const duplicate = await api('POST', '/portal/user/vote/' + bPid, { token: student.token, tenant: 'B' })
    ok('赛事B重复投票仍被拒绝', duplicate.code !== 200, duplicate.msg || '')
    const rankB = (await api('GET', '/portal/ranking', { tenant: 'B' })).data
    const rankD = (await api('GET', '/portal/ranking')).data
    ok('排行榜按赛事隔离', rankB.some(r => r.projectId === bPid && r.voteCount === 1) && !rankD.some(r => r.projectId === bPid))

    console.log('== 学校/赛事管理员越权 ==')
    const adminB = await api('GET', '/contest/project/list', { token: manager.token, tenant: 'B', params: { pageNum: 1, pageSize: 10 } })
    const adminB2 = await api('GET', '/contest/project/list', { token: manager.token, tenant: 'B2', params: { pageNum: 1, pageSize: 10 } })
    const adminD = await api('GET', '/contest/project/list', { token: manager.token, params: { pageNum: 1, pageSize: 10 } })
    ok('赛事B授权管理员可管理B', adminB.code === 200, adminB.msg || '')
    ok('赛事B管理员不能管理B2', adminB2.code !== 200, adminB2.msg || '')
    ok('赛事B管理员不能管理默认赛事', adminD.code !== 200, adminD.msg || '')

    console.log('== 专家与评审隔离 ==')
    const experts = Array.from({ length: 6 }, (_, i) => ({ name: '租户专家' + i + suffix, category: i < 3 ? '校内' : '校外', unit: '测试单位' }))
    const imp = await api('POST', '/contest/review/expert/import', { token: admin, body: { rows: experts, password: '123456' }, tenant: 'B' })
    ok('赛事B导入6位专家', imp.code === 200 && imp.data.created === 6, JSON.stringify(imp.data || imp.msg))
    const form = await api('POST', '/contest/review/group/auto-form', { token: admin, tenant: 'B' })
    createdGroups.push(...(form.data || []).map(g => g.groupId))
    const listBExperts = (await api('GET', '/contest/review/expert/list', { token: admin, tenant: 'B', params: { pageNum: 1, pageSize: 50 } })).rows
    createdExperts.push(...listBExperts.map(e => e.expertId))
    const listB2Experts = (await api('GET', '/contest/review/expert/list', { token: admin, tenant: 'B2', params: { pageNum: 1, pageSize: 50 } })).rows
    ok('专家只存在于被导入赛事', listBExperts.length === 6 && listB2Experts.length === 0)
    await api('POST', '/contest/review/auto-assign', { token: admin, body: { reassign: false }, tenant: 'B' })
    const assignedB = (await api('GET', '/contest/project/' + bPid, { token: admin, tenant: 'B' })).data.project.reviewGroupId
    const assignedB2 = (await api('GET', '/contest/project/' + b2Pid, { token: admin, tenant: 'B2' })).data.project.reviewGroupId
    ok('作品分配不跨赛事', assignedB != null && assignedB2 == null, `${assignedB}/${assignedB2}`)
    let scorer = null
    for (const e of listBExperts) {
      const t = await login(e.userName, '123456')
      const mw = await api('GET', '/portal/expert/my-works', { token: t, tenant: 'B' })
      if ((mw.data || []).some(w => w.projectId === bPid)) { scorer = t; break }
    }
    ok('赛事B专家可评B作品', !!scorer)
    if (scorer) {
      const crossWorks = await api('GET', '/portal/expert/my-works', { token: scorer, tenant: 'B2' })
      ok('同一专家在B2无B作品权限', (crossWorks.data || []).length === 0)
      const cfg = (await api('GET', '/portal/review/config', { params: { track: 'A' }, tenant: 'B' })).data
      const score = await api('POST', '/portal/expert/score/' + bPid, { token: scorer, body: { subs: cfg.dimensions.map(d => ({ v: Math.round(d.max * .85 * 10) / 10, miss: false })), deductions: [], redlines: [] }, tenant: 'B' })
      ok('赛事B评分成功', score.code === 200, score.msg)
      const fin = await api('POST', '/contest/review/work/' + bPid + '/finalize', { token: admin, body: { status: 'shortlisted' }, tenant: 'B' })
      ok('赛事B定稿成功', fin.code === 200, fin.msg)
    }

    console.log('== 划奖与上传目录隔离 ==')
    const award = await api('POST', '/contest/awards', { token: admin, body: { awardName: 'B一等奖', awardLevel: 'first', track: 'A', quota: 1, sortOrder: 1, status: '0' }, tenant: 'B' })
    const previewB = await api('POST', '/contest/review/auto-award/preview', { token: admin, tenant: 'B' })
    const previewB2 = await api('POST', '/contest/review/auto-award/preview', { token: admin, tenant: 'B2' })
    ok('划奖候选仅取当前赛事', (previewB.data.rows || []).some(r => r.projectId === bPid) && !(previewB2.data.rows || []).some(r => r.projectId === bPid))
    const ossB = await api('GET', '/portal/upload/config', { tenant: 'B' })
    const ossB2 = await api('GET', '/portal/upload/config', { tenant: 'B2' })
    ok('上传目录包含学校和赛事', ossB.data.dir === `contest/${schoolCode}/${contestCode}/` && ossB2.data.dir === `contest/${schoolCode}/${contest2Code}/`, `${ossB.data.dir} / ${ossB2.data.dir}`)
    const blockedDelete = await api('DELETE', '/contest/event/' + eventId, { token: admin })
    ok('有业务数据的赛事禁止删除', blockedDelete.code !== 200, blockedDelete.msg || '')

    console.log('== 清理测试数据 ==')
    for (const item of createdProjects) await api('DELETE', '/contest/project/' + item.pid, { token: admin, tenant: item.tenant })
    const awardConfigs = (await api('GET', '/contest/awards/list', { token: admin, tenant: 'B', params: { pageNum: 1, pageSize: 100 } })).rows
    for (const a of awardConfigs) await api('DELETE', '/contest/awards/' + a.awardId, { token: admin, tenant: 'B' })
    for (const id of createdExperts) await api('DELETE', '/contest/review/expert/' + id, { token: admin, tenant: 'B' })
    for (const id of createdGroups) await api('DELETE', '/contest/review/group/' + id, { token: admin, tenant: 'B' })
    const stageB = (await api('GET', '/contest/stage/list', { token: admin, tenant: 'B', params: { pageNum: 1, pageSize: 50 } })).rows
    for (const st of stageB) await api('DELETE', '/contest/stage/' + st.stageId, { token: admin, tenant: 'B' })
    const stageB2 = (await api('GET', '/contest/stage/list', { token: admin, tenant: 'B2', params: { pageNum: 1, pageSize: 50 } })).rows
    for (const st of stageB2) await api('DELETE', '/contest/stage/' + st.stageId, { token: admin, tenant: 'B2' })
    for (const tenant of ['D', 'B', 'B2']) await api('DELETE', '/contest/participant/' + studentId, { token: admin, tenant })
    await api('DELETE', '/contest/event/' + eventId + '/admins/' + managerId, { token: admin })
    for (const u of (await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 500 } })).rows.filter(u => createdUsers.includes(u.userName))) await api('DELETE', '/system/user/' + u.userId, { token: admin })
    const delEvent = await api('DELETE', '/contest/event/' + eventId, { token: admin })
    const delEvent2 = await api('DELETE', '/contest/event/' + event2Id, { token: admin })
    ok('清空业务数据后赛事可删除', delEvent.code === 200 && delEvent2.code === 200, JSON.stringify([delEvent, delEvent2]))
    const delSchool = await api('DELETE', '/contest/school/' + schoolId, { token: admin })
    ok('空学校可删除', delSchool.code === 200, delSchool.msg || '')
    for (const st of defaultStages) await api('PUT', '/contest/stage', { token: admin, body: st })
  } finally {
    // 已成功路径已清理；失败时保留错误证据，避免重复写入
  }
  console.log(`\n结果: ${passed} 通过, ${failed} 失败`)
  if (failures.length) failures.forEach(f => console.log('  - ' + f))
  process.exit(failed ? 1 : 0)
}
main().catch(e => { console.error(e); process.exit(1) })
