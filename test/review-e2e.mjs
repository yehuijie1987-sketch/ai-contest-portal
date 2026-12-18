// 专家评审模块 全链路用例：导入专家→分组→投稿→分配→专家打分→排名→定稿回写
const BASE = process.argv[2] || 'http://localhost:8080'
let passed = 0, failed = 0; const failures = []
function ok(name, cond, extra = '') { if (cond) { passed++; console.log('  ✓ ' + name) } else { failed++; failures.push(name + ' ' + extra); console.log('  ✗ ' + name + ' ' + extra) } }
async function api(m, p, { token, body, params } = {}) {
  let u = BASE + p; if (params) u += '?' + new URLSearchParams(params)
  const r = await fetch(u, { method: m, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }, body: body ? JSON.stringify(body) : undefined })
  return r.json()
}
const login = async (u, p) => (await api('POST', '/login', { body: { username: u, password: p } })).token
const suffix = Date.now().toString(36)
const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }

async function main() {
  console.log('== 1. 管理员导入专家 + 自动分组 ==')
  const admin = await login('admin', process.env.ADMIN_PWD || 'Contest@2026#Admin')
  // 评审阶段需覆盖测试日（新增定稿/打分状态机校验）
  const stageInit = await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
  const reviewStage = stageInit.rows.find(s => s.stageCode === 'review')
  const registerStage = stageInit.rows.find(s => s.stageCode === 'register')
  for (const st of [reviewStage, registerStage]) await api('PUT', '/contest/stage', { token: admin, body: { ...st, startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000)) } })
  await new Promise(r => setTimeout(r, 31000))
  const experts = [
    { name: '评审甲' + suffix, category: '校内', unit: '信息学院' },
    { name: '评审乙' + suffix, category: '校内', unit: '农学院' },
    { name: '评审丙' + suffix, category: '校内', unit: '理学院' },
    { name: '评审丁' + suffix, category: '校外', unit: '校外单位一' },
    { name: '评审戊' + suffix, category: '校外', unit: '校外单位二' },
    { name: '评审己' + suffix, category: '校外', unit: '燕山大学' },
  ]
  const imp = await api('POST', '/contest/review/expert/import', { token: admin, body: { rows: experts, password: '123456' } })
  ok('导入6位专家', imp.code === 200 && imp.data.created === 6, JSON.stringify(imp.data || imp.msg))
  const form = await api('POST', '/contest/review/group/auto-form', { token: admin })
  ok('自动分组(3人校内外混编)', form.code === 200 && form.data.length === 2, JSON.stringify(form.data || form.msg))
  const groups = (await api('GET', '/contest/review/group/list', { token: admin })).data
  ok('本次新建两组各3人', form.data.every(g => g.memberCount === 3), JSON.stringify(form.data.map(g => g.memberCount)))

  console.log('== 2. 投稿一件作品进入评审池 ==')
  // 开放投稿赛程
  const stages = (await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })).rows
  const submitStage = stages.find(s => s.stageCode === 'submit')
  await api('PUT', '/contest/stage', { token: admin, body: { ...submitStage, startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000)) } })
  await new Promise(r => setTimeout(r, 31000))
  const owner = 'rv_owner_' + suffix
  await api('POST', '/system/user', { token: admin, body: { userName: owner, nickName: owner, password: 'Test@12345', status: '0', roleIds: [2] } })
  const ot = await login(owner, 'Test@12345')
  await api('POST', '/portal/user/confirm', { token: ot, body: { realName: '测试作者', studentNo: 'RV' + suffix } })
  const schema = (await api('GET', '/portal/form/schema', { params: { track: 'A' } })).data
  const fd = {}; schema.forEach(f => { if (f.required === '1') fd[f.fieldKey] = f.fieldType === 'checkbox' ? [(f.options[0] || {}).optionValue] : (f.options[0] || {}).optionValue || '测试' })
  const proj = await api('POST', '/portal/user/project', { token: ot, body: { projectName: '评审测试作品' + suffix, track: 'A', teacherName: '无关老师' + suffix, direction: 'AI应用', summary: '评审流程测试', demoUrl: 'https://example.com/rv', formData: JSON.stringify(fd) } })
  ok('创建作品', proj.code === 200, proj.msg)
  const pid = proj.data.projectId
  const sub = await api('POST', '/portal/user/project/submit/' + pid, { token: ot })
  ok('提交作品', sub.code === 200, sub.msg)

  console.log('== 3. 自动分配（老师回避）==')
  const assign = await api('POST', '/contest/review/auto-assign', { token: admin, body: { reassign: false } })
  ok('自动分配≥1件', assign.code === 200 && assign.data.assigned >= 1, JSON.stringify(assign.data || assign.msg))

  console.log('== 4. 专家打分 ==')
  // 找到被分配组的专家
  const expertList = (await api('GET', '/contest/review/expert/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })).rows
  const myExpert = expertList.find(e => e.realName === '评审甲' + suffix)
  // 逐专家登录尝试，找到能评该作品的（同组）
  let scored = false, scorerToken = null, scorerName = null
  for (const e of expertList.filter(x => x.realName.endsWith(suffix))) {
    const t = await login(e.userName, '123456')
    const mw = await api('GET', '/portal/expert/my-works', { token: t })
    if (mw.code === 200 && (mw.data || []).some(w => w.projectId === pid)) {
      const cfg = (await api('GET', '/portal/review/config', { params: { track: 'A' } })).data
      const subs = cfg.dimensions.map(d => ({ v: Math.round(d.max * 0.85 * 10) / 10, miss: false }))
      const sr = await api('POST', '/portal/expert/score/' + pid, { token: t, body: { subs, deductions: ['no_prompt'], redlines: [], comment: '评审意见测试' } })
      ok('专家「' + e.realName + '」打分', sr.code === 200, sr.msg)
      if (sr.code === 200) { scored = true; scorerToken = t; scorerName = e.realName;
        // 折算：0.85*100 - 3(缺提示词) = 82
        ok('折算总分≈82.1(每维85%折算-3扣分)', Math.abs(sr.data.total - 82.1) < 0.01, 'total=' + sr.data.total)
      }
      break
    }
  }
  ok('有专家可评该作品', scored)

  console.log('== 4b. 真盲评 + 四档评分配置 ==')
  if (scorerToken) {
    const mine = (await api('GET', '/portal/expert/my-works', { token: scorerToken })).data || []
    const blind = mine.find(w => w.projectId === pid)
    const sensitive = ['leaderName', 'leaderNo', 'leaderCollege', 'leaderPhone', 'members', 'teacherName', 'ownerId']
    ok('列表不下发学生/团队/教师身份字段', !!blind && sensitive.every(k => !(k in blind)), JSON.stringify(Object.keys(blind || {})))
    const detail = await api('GET', '/portal/expert/work/' + pid, { token: scorerToken })
    ok('作品详情同样脱敏', detail.code === 200 && sensitive.every(k => !(k in detail.data)), JSON.stringify(Object.keys(detail.data || {})))
    const fd = JSON.parse(detail.data.formData || '{}')
    ok('动态表单身份字段被过滤', !Object.keys(fd).some(k => /name|姓名|学号|学院|手机|leader|member|college|student|contact|team/i.test(k)), JSON.stringify(Object.keys(fd)))
    const cfg = (await api('GET', '/portal/review/config', { params: { track: 'A' } })).data
    ok('每个维度提供四档分数区间', cfg.bandLabels.length === 4 && cfg.dimensions.every(d => d.bands && d.bands.length === 4), JSON.stringify(cfg.bandLabels))
    let outsider = null
    for (const e of expertList.filter(x => x.realName.endsWith(suffix))) {
      const t = await login(e.userName, '123456')
      const works = (await api('GET', '/portal/expert/my-works', { token: t })).data || []
      if (!works.some(w => w.projectId === pid)) { outsider = t; break }
    }
    if (outsider) {
      const denied = await api('GET', '/portal/expert/work/' + pid, { token: outsider })
      ok('跨评审组作品详情被拒绝', denied.code !== 200, denied.msg || '')
    }
  }

  console.log('== 5. 排名 + 定稿回写 ==')
  const rank = await api('GET', '/contest/review/ranking', { token: admin, params: { track: 'A' } })
  const row = (rank.data || []).find(r => r.project_id === pid)
  ok('排名含该作品', !!row, JSON.stringify(rank.data || rank.msg))
  const fin = await api('POST', '/contest/review/work/' + pid + '/finalize', { token: admin, body: { status: 'shortlisted' } })
  ok('定稿回写', fin.code === 200, fin.msg)
  const workAfter = (await api('GET', '/contest/project/' + pid, { token: admin })).data.project
  ok('作品状态置入围', workAfter.status === 'shortlisted', workAfter.status)
  ok('最终分回写', workAfter.finalScore != null, 'finalScore=' + workAfter.finalScore)

  console.log('== 5b. 自动划奖预览 + 应用 ==')
  const awardConfigs = (await api('GET', '/contest/awards/list', { token: admin, params: { pageNum: 1, pageSize: 100 } })).rows.filter(a => a.status === '0')
  const preview = await api('POST', '/contest/review/auto-award/preview', { token: admin })
  const previewRows = preview.data.rows || []
  ok('划奖预览成功', preview.code === 200 && Array.isArray(previewRows), preview.msg || '')
  ok('同一作品最多获一个奖项', new Set(previewRows.map(r => r.projectId)).size === previewRows.length)
  ok('各奖项不超名额', awardConfigs.every(a => previewRows.filter(r => r.awardId === a.awardId).length <= a.quota))
  ok('分榜作品赛道匹配奖项', previewRows.every(r => {
    const a = awardConfigs.find(x => x.awardId === r.awardId)
    return a && (a.awardLevel === 'popular' || a.track === 'ALL' || a.track === r.track)
  }))
  const applied = await api('POST', '/contest/review/auto-award/apply', { token: admin })
  ok('一键应用划奖结果', applied.code === 200 && applied.data.count === previewRows.length, JSON.stringify(applied.data || applied.msg))
  const results = (await api('GET', '/contest/result/list', { token: admin, params: { pageNum: 1, pageSize: 500 } })).rows
  ok('预览作品均生成待公示记录', previewRows.every(r => results.some(x => x.projectId === r.projectId && x.awardId === r.awardId && x.publicityStatus === '0')))

  console.log('== 6. 一票否决复核 ==')
  // 另一专家标红线
  let vetoDone = false
  for (const e of expertList.filter(x => x.realName.endsWith(suffix) && x.realName !== scorerName)) {
    const t = await login(e.userName, '123456')
    const mw = await api('GET', '/portal/expert/my-works', { token: t })
    if (mw.code === 200 && (mw.data || []).some(w => w.projectId === pid)) {
      const cfg = (await api('GET', '/portal/review/config', { params: { track: 'A' } })).data
      const subs = cfg.dimensions.map(() => ({ v: null, miss: false }))
      const sr = await api('POST', '/portal/expert/score/' + pid, { token: t, body: { subs, deductions: [], redlines: [0], redline_note: '涉嫌抄袭测试' } })
      if (sr.code === 200) { vetoDone = true; break }
    }
  }
  ok('专家标记一票否决', vetoDone)
  const workPending = (await api('GET', '/contest/project/' + pid, { token: admin })).data.project
  ok('作品置待复核', workPending.reviewStatus === 'pending', workPending.reviewStatus)
  const dq = await api('POST', '/contest/review/work/' + pid + '/dq', { token: admin, body: { approve: true, reason: '复核确认抄袭' } })
  ok('管理员确认取消资格', dq.code === 200, dq.msg)
  const workDq = (await api('GET', '/contest/project/' + pid, { token: admin })).data.project
  ok('作品取消资格+状态驳回', workDq.reviewStatus === 'dq' && workDq.status === 'rejected', workDq.reviewStatus + '/' + workDq.status)
  const afterDq = await api('POST', '/contest/review/auto-award/preview', { token: admin })
  ok('dq作品不进入自动划奖', !(afterDq.data.rows || []).some(r => r.projectId === pid))

  console.log('== 6b. 评审组删除守卫 ==')
  const groupsNow = (await api('GET', '/contest/review/group/list', { token: admin })).data
  const gWithWork = groupsNow.find(g => (g.workCount || 0) > 0)
  const blocked1 = await api('DELETE', '/contest/review/group/' + gWithWork.groupId, { token: admin })
  ok('有分配作品的组禁止删除', blocked1.code !== 200, blocked1.msg || '')

  console.log('== 7. 清理测试数据 ==')
  const ownResults = (await api('GET', '/contest/result/list', { token: admin, params: { pageNum: 1, pageSize: 100, projectId: pid } })).rows
  for (const r of ownResults) await api('DELETE', '/contest/result/' + r.resultId, { token: admin })
  await api('DELETE', '/contest/project/' + pid, { token: admin })
  const blocked2 = await api('DELETE', '/contest/review/group/' + form.data[0].groupId, { token: admin })
  ok('有专家的组禁止删除', blocked2.code !== 200, blocked2.msg || '')
  for (const e of expertList.filter(x => x.realName.endsWith(suffix))) await api('DELETE', '/contest/review/expert/' + e.expertId, { token: admin })
  for (const g of form.data) {
    const r = await api('DELETE', '/contest/review/group/' + g.groupId, { token: admin })
    ok('空组可删除(' + g.groupName + ')', r.code === 200, r.msg || '')
  }
  const groupsFinal = (await api('GET', '/contest/review/group/list', { token: admin })).data
  ok('测试评审组已清理', !groupsFinal.some(g => form.data.some(f => f.groupId === g.groupId)))
  const userList = (await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 200 } })).rows
  for (const u of userList.filter(u => u.userName === owner)) await api('DELETE', '/system/user/' + u.userId, { token: admin })
  await api('PUT', '/contest/stage', { token: admin, body: submitStage })
  await api('PUT', '/contest/stage', { token: admin, body: reviewStage })
  await api('PUT', '/contest/stage', { token: admin, body: registerStage })
  console.log('清理完成')

  console.log('\n========================================')
  console.log(`结果: ${passed} 通过, ${failed} 失败`)
  if (failures.length) { console.log('失败项:'); failures.forEach(f => console.log('  - ' + f)) }
  process.exit(failed ? 1 : 0)
}
main().catch(e => { console.error('异常:', e); process.exit(1) })