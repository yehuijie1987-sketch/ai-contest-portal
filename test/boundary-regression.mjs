// P0/P1 边界回归：报名期外确认、下架投票、额度重建、定稿守卫、Druid/CORS暴露
import { execSync } from 'child_process'
import net from 'net'
const BASE = process.argv[2] || 'http://localhost:8080'
let passed = 0, failed = 0
const failures = []
const ok = (name, cond, extra = '') => { cond ? (passed++, console.log('  ✓ ' + name)) : (failed++, failures.push(name + ' ' + extra), console.log('  ✗ ' + name + ' ' + extra)) }
async function api(m, p, { token, body, params, raw } = {}) {
  let u = BASE + p; if (params) u += '?' + new URLSearchParams(params)
  const r = await fetch(u, { method: m, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }, body: body ? JSON.stringify(body) : undefined })
  return raw ? r : r.json()
}
const login = async (u, p) => (await api('POST', '/login', { body: { username: u, password: p } })).token
const suf = Date.now().toString(36)
const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }
const sleep = ms => new Promise(r => setTimeout(r, ms))
const users = [], projects = [], expertIds = [], groupIds = []
let admin, originals
const getStages = async () => (await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })).rows
const setStage = async (code, days) => { const s = (await getStages()).find(x => x.stageCode === code); await api('PUT', '/contest/stage', { token: admin, body: { ...s, startTime: local(new Date(Date.now() - days * 86400000)), endTime: local(new Date(Date.now() + days * 86400000)) } }); await sleep(31000) }
const mkUser = async (name, no) => { await api('POST', '/system/user', { token: admin, body: { userName: name, nickName: name, password: 'Test@12345', status: '0', roleIds: [5] } }); users.push(name); return login(name, 'Test@12345') }
const confirm = async (t, no) => api('POST', '/portal/user/confirm', { token: t, body: { realName: '边界测试', studentNo: no, college: '信息学院' } })
const mkWork = async (t, name) => {
  const schema = (await api('GET', '/portal/form/schema', { params: { track: 'A' } })).data
  const fd = {}; schema.forEach(f => { if (f.required === '1') fd[f.fieldKey] = f.fieldType === 'checkbox' ? [(f.options[0] || {}).optionValue] : (f.options[0] || {}).optionValue || '测试' })
  const r = await api('POST', '/portal/user/project', { token: t, body: { projectName: name, track: 'A', teacherName: '无关老师' + suf, direction: 'AI应用', summary: '边界回归', demoUrl: 'https://example.com/x', formData: JSON.stringify(fd) } })
  if (r.code !== 200) throw new Error('创建作品失败 ' + r.msg)
  projects.push(r.data.projectId)
  await api('POST', '/portal/user/project/submit/' + r.data.projectId, { token: t })
  return r.data.projectId
}
const mkExperts = async () => {
  const rows = ['边甲', '边乙', '边丙'].map((n, i) => ({ name: n + suf, category: i < 2 ? '校内' : '校外', unit: '单位' + i }))
  await api('POST', '/contest/review/expert/import', { token: admin, body: { rows, password: '123456' } })
  const form = await api('POST', '/contest/review/group/auto-form', { token: admin })
  groupIds.push(...(form.data || []).map(g => g.groupId))
  const list = (await api('GET', '/contest/review/expert/list', { token: admin, params: { pageNum: 1, pageSize: 100 } })).rows.filter(e => e.realName.endsWith(suf))
  expertIds.push(...list.map(e => e.expertId))
  return list
}
const findScorer = async (list, pid) => { for (const e of list) { const t = await login(e.userName, '123456'); const mw = await api('GET', '/portal/expert/my-works', { token: t }); if ((mw.data || []).some(w => w.projectId === pid)) return t } throw new Error('没有可评专家') }
const dimsA = async () => (await api('GET', '/portal/review/config', { params: { track: 'A' } })).data.dimensions
async function clearContestKeys() {
  await new Promise(resolve => {
    const s = net.connect(6379, '127.0.0.1'); let buf = ''
    s.on('connect', () => s.write('KEYS contest:*\r\n'))
    s.on('data', d => { buf += d })
    setTimeout(() => { const keys = buf.split('\r\n').filter(x => x.startsWith('contest:')); if (!keys.length) { s.end(); return resolve() }; s.write('DEL ' + keys.join(' ') + '\r\n'); setTimeout(() => { s.end(); resolve() }, 300) }, 500)
    setTimeout(resolve, 2500)
  })
}
async function restartBackend() {
  const home = '/Users/mike/Downloads/AI大赛作品管理系统/.tools/jdk-17.0.21.1+2/Contents/Home'
  execSync(`pkill -f "[r]uoyi-admin.jar" || true; sleep 2; TOKEN_SECRET='ha-local-test-shared-secret-2026' INSTANCE_ID='contest-a' nohup "${home}/bin/java" -jar "/Users/mike/Downloads/AI大赛作品管理系统/contest-portal/ruoyi-admin/target/ruoyi-admin.jar" > /var/folders/sm/wk5d2d413zs2z6crmkk3l4wh0000gn/T/qwenwork/backend.log 2>&1 &`, { shell: '/bin/bash' })
  for (let i = 0; i < 40; i++) {
    try { const r = await fetch(BASE + '/healthz/ready'); if (r.ok) return } catch (e) {}
    await sleep(1000)
  }
  throw new Error('后端重启后未就绪')
}
async function cleanup() {
  try {
    for (const pid of projects) await api('DELETE', '/contest/project/' + pid, { token: admin })
    for (const eid of expertIds) await api('DELETE', '/contest/review/expert/' + eid, { token: admin })
    for (const gid of groupIds) await api('DELETE', '/contest/review/group/' + gid, { token: admin })
    const ul = (await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 400 } })).rows
    for (const u of ul.filter(u => users.includes(u.userName))) await api('DELETE', '/system/user/' + u.userId, { token: admin })
    if (originals) for (const s of originals) await api('PUT', '/contest/stage', { token: admin, body: s })
  } catch (e) { console.log('清理异常', e.message) }
}

try {
  admin = await login('admin', process.env.ADMIN_PWD)
  originals = await getStages()
  await setStage('register', 1); await setStage('review', 1); await setStage('vote', 1)

  console.log('== 1. 报名期外确认 + 学号唯一 ==')
  const regUser = 'br_reg_' + suf, regNo = 'BR' + suf
  const rt = await mkUser(regUser, regNo)
  const past = originals.find(s => s.stageCode === 'register')
  await api('PUT', '/contest/stage', { token: admin, body: { ...past, startTime: local(new Date(Date.now() - 10 * 86400000)), endTime: local(new Date(Date.now() - 86400000)) } })
  await sleep(31000)
  const out = await confirm(rt, regNo)
  ok('报名期外确认被拒绝', out.code !== 200, out.msg || '')
  await setStage('register', 1)
  const inside = await confirm(rt, regNo)
  ok('报名期内确认允许', inside.code === 200, inside.msg || '')
  const dupT = await mkUser('br_dup_' + suf, regNo)
  const dup = await confirm(dupT, regNo)
  ok('相同学号重复确认被拒绝', dup.code !== 200, dup.msg || '')

  console.log('== 2. 下架投票缓存失效 ==')
  const owner = await mkUser('br_owner_' + suf, 'BO' + suf); await confirm(owner, 'BO' + suf)
  const voterA = await mkUser('br_va_' + suf, 'BA' + suf); await confirm(voterA, 'BA' + suf)
  const voterB = await mkUser('br_vb_' + suf, 'BB' + suf); await confirm(voterB, 'BB' + suf)
  const pid = await mkWork(owner, '下架边界' + suf)
  const v1 = await api('POST', '/portal/user/vote/' + pid, { token: voterA })
  ok('下架前投票成功', v1.code === 200, v1.msg || '')
  await api('PUT', '/contest/project/shelf', { token: admin, body: { projectId: pid, shelfStatus: '0' } })
  const down = await api('POST', '/portal/user/vote/' + pid, { token: voterB })
  ok('下架后立即投票被拒绝', down.code !== 200, down.msg || '')
  await api('PUT', '/contest/project/shelf', { token: admin, body: { projectId: pid, shelfStatus: '1' } })
  const up = await api('POST', '/portal/user/vote/' + pid, { token: voterB })
  ok('重新上架后投票恢复', up.code === 200, up.msg || '')

  console.log('== 3. 清缓存重启后额度重建 ==')
  const voter = await mkUser('br_quota_' + suf, 'BQ' + suf); await confirm(voter, 'BQ' + suf)
  const p2 = await mkWork(owner, '额度作品2' + suf), p3 = await mkWork(owner, '额度作品3' + suf), p4 = await mkWork(owner, '额度作品4' + suf)
  await api('POST', '/portal/user/vote/' + p2, { token: voter }); await sleep(3200)
  await api('POST', '/portal/user/vote/' + p3, { token: voter }); await sleep(2500)
  const before = await api('GET', '/portal/user/vote/myStatus', { token: voter })
  ok('重建前已投2票', before.data.totalUsed === 2 && before.data.dailyUsed === 2, JSON.stringify(before.data))
  await clearContestKeys(); await restartBackend()
  const after = await api('GET', '/portal/user/vote/myStatus', { token: voter })
  ok('重启后额度仍为2票', after.data.totalUsed === 2 && after.data.dailyUsed === 2, JSON.stringify(after.data))
  const immediate = await api('POST', '/portal/user/vote/' + p4, { token: voter })
  ok('重启后最小投票间隔仍生效', immediate.code !== 200, immediate.msg || '')
  await sleep(3200)
  const third = await api('POST', '/portal/user/vote/' + p4, { token: voter })
  ok('重启后继续投票累计不重置', third.code === 200 && third.data.totalUsed === 3, JSON.stringify(third.data || third.msg))

  console.log('== 4. 定稿守卫 ==')
  const ex = await mkExperts()
  const rp = await mkWork(owner, '定稿待复核' + suf)
  await api('POST', '/contest/review/auto-assign', { token: admin, body: { reassign: false } })
  const st = await findScorer(ex, rp)
  const dims = await dimsA()
  const red = await api('POST', '/portal/expert/score/' + rp, { token: st, body: { subs: dims.map(() => ({ v: null, miss: false })), deductions: [], redlines: [0], redline_note: '涉嫌抄袭测试', comment: '红线' } })
  ok('红线作品置待复核', red.code === 200, red.msg || '')
  const finPending = await api('POST', '/contest/review/work/' + rp + '/finalize', { token: admin, body: { status: 'awarded' } })
  ok('待复核禁止定稿', finPending.code !== 200, finPending.msg || '')
  await api('POST', '/contest/review/work/' + rp + '/dq', { token: admin, body: { approve: true, reason: '确认抄袭' } })
  const finDq = await api('POST', '/contest/review/work/' + rp + '/finalize', { token: admin, body: { status: 'awarded' } })
  ok('取消资格禁止定稿', finDq.code !== 200, finDq.msg || '')
  const rp2 = await mkWork(owner, '定稿正常' + suf)
  await api('POST', '/contest/review/auto-assign', { token: admin, body: { reassign: false } })
  const st2 = await findScorer(ex, rp2)
  const score = await api('POST', '/portal/expert/score/' + rp2, { token: st2, body: { subs: dims.map(d => ({ v: Math.round(d.max * 0.8 * 10) / 10, miss: false })), deductions: [], redlines: [], comment: '正常' } })
  ok('正常评分成功', score.code === 200, score.msg || '')
  const badStatus = await api('POST', '/contest/review/work/' + rp2 + '/finalize', { token: admin, body: { status: 'invalid' } })
  ok('非法定稿状态被拒绝', badStatus.code !== 200, badStatus.msg || '')
  const good = await api('POST', '/contest/review/work/' + rp2 + '/finalize', { token: admin, body: { status: 'awarded' } })
  ok('正常定稿允许', good.code === 200, good.msg || '')
  await setStage('review', -10)
  const outReview = await api('POST', '/contest/review/work/' + rp2 + '/finalize', { token: admin, body: { status: 'awarded' } })
  ok('非评审阶段定稿被拒绝', outReview.code !== 200, outReview.msg || '')
  await setStage('review', 1)

  console.log('== 5. Druid / Swagger / CORS 暴露 ==')
  const dr = await api('GET', '/druid/index.html', { raw: true }); const dt = await dr.text()
  ok('Druid 控制台不公开', dr.status !== 200 || !/Druid Stat Index|Druid 控制台|login-username/i.test(dt), 'HTTP ' + dr.status)
  const sw = await api('GET', '/v3/api-docs', { raw: true }); const stx = await sw.text()
  ok('Swagger 文档不公开', !stx.includes('"openapi"'), 'HTTP ' + sw.status)
  const cr = await fetch(BASE + '/portal/home', { method: 'OPTIONS', headers: { Origin: 'https://evil.example.com', 'Access-Control-Request-Method': 'GET' } })
  ok('恶意跨域不返回允许头', !cr.headers.get('access-control-allow-origin'), 'ACAO=' + cr.headers.get('access-control-allow-origin'))
} catch (e) {
  failed++; failures.push('执行异常 ' + e.message); console.error(e)
} finally {
  await cleanup()
}
console.log(`\n边界回归: ${passed} 通过, ${failed} 失败`)
if (failures.length) failures.forEach(f => console.log('  - ' + f))
process.exit(failed ? 1 : 0)
