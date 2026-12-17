// 真实双实例投票一致性验收：同一MySQL/Redis，跨实例去重、额度、撤回重投、同步落库
const BASES = [process.argv[2] || 'http://localhost:8080', process.argv[3] || 'http://localhost:8081']
let passed = 0, failed = 0; const failures = []
const suffix = Date.now().toString(36)
function ok(name, cond, extra = '') { if (cond) { passed++; console.log('  ✓ ' + name) } else { failed++; failures.push(name + ' ' + extra); console.log('  ✗ ' + name + ' ' + extra) } }
async function api(base, method, path, { token, body, params } = {}) {
  let url = base + path; if (params) url += '?' + new URLSearchParams(params)
  const r = await fetch(url, { method, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }, body: body ? JSON.stringify(body) : undefined })
  return r.json()
}
const login = async (base, u, p) => (await api(base, 'POST', '/login', { body: { username: u, password: p } })).token
const sleep = ms => new Promise(r => setTimeout(r, ms))
const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }

async function main() {
  const [a, b] = BASES
  const adminA = await login(a, 'admin', process.env.ADMIN_PWD || 'Contest@2026#Admin')
  const adminB = await login(b, 'admin', process.env.ADMIN_PWD || 'Contest@2026#Admin')
  ok('两个应用实例均可登录', !!adminA && !!adminB)
  const stageInit = await api(a, 'GET', '/contest/stage/list', { token: adminA, params: { pageNum: 1, pageSize: 50 } })
  const stages = ['register', 'submit', 'vote'].map(code => stageInit.rows.find(s => s.stageCode === code))
  for (const st of stages) await api(a, 'PUT', '/contest/stage', { token: adminA, body: { ...st, startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000)) } })
  await sleep(31000)

  const createdUsers = [], createdProjects = []
  const mkUser = async (name, studentNo) => {
    await api(a, 'POST', '/system/user', { token: adminA, body: { userName: name, nickName: name, password: 'Test@12345', status: '0', roleIds: [2] } })
    createdUsers.push(name)
    const t = await login(a, name, 'Test@12345')
    await api(a, 'POST', '/portal/user/confirm', { token: t, body: { realName: '双实例测试', studentNo } })
    return t
  }
  const owner = await mkUser('mi_owner_' + suffix, 'MIO' + suffix)
  const schema = (await api(a, 'GET', '/portal/form/schema', { params: { track: 'A' } })).data
  const projects = []
  for (let i = 0; i < 2; i++) {
    const fd = {}; schema.forEach(f => { if (f.required === '1') fd[f.fieldKey] = f.fieldType === 'checkbox' ? [(f.options[0] || {}).optionValue] : (f.options[0] || {}).optionValue || '测试' })
    const r = await api(a, 'POST', '/portal/user/project', { token: owner, body: { projectName: '双实例作品' + i + suffix, track: 'A', direction: 'AI应用', summary: '双实例测试', demoUrl: 'https://example.com/mi', formData: JSON.stringify(fd) } })
    const pid = r.data.projectId; createdProjects.push(pid); projects.push(pid)
    await api(a, 'POST', '/portal/user/project/submit/' + pid, { token: owner })
  }
  const voters = []
  for (let i = 0; i < 20; i++) voters.push(await mkUser('mi_v_' + i + '_' + suffix, 'MIV' + i + suffix))

  console.log('== 跨实例同票竞争与共享消费 ==')
  const duplicate = await Promise.all([
    api(a, 'POST', '/portal/user/vote/' + projects[0], { token: voters[0] }),
    api(b, 'POST', '/portal/user/vote/' + projects[0], { token: voters[0] })
  ])
  ok('同用户同作品跨实例并发仅成功一次', duplicate.filter(r => r.code === 200).length === 1, JSON.stringify(duplicate))
  const batch = await Promise.all(voters.slice(1).map((t, i) => api(i % 2 ? b : a, 'POST', '/portal/user/vote/' + projects[i % 2], { token: t })))
  ok('其余19个用户跨实例投票全部成功', batch.every(r => r.code === 200), JSON.stringify(batch.filter(r => r.code !== 200)))
  const crossDup = await api(b, 'POST', '/portal/user/vote/' + projects[1], { token: voters[1] })
  ok('跨实例重复投票被拒绝', crossDup.code !== 200, crossDup.msg || '')
  const statusA = await api(a, 'GET', '/portal/user/vote/myStatus', { token: voters[0] })
  const statusB = await api(b, 'GET', '/portal/user/vote/myStatus', { token: voters[0] })
  ok('两个实例读取同一用户额度一致', statusA.data.totalUsed === 1 && statusB.data.totalUsed === 1, JSON.stringify([statusA.data, statusB.data]))

  const voteLists = await Promise.all(projects.map(pid => api(a, 'GET', '/contest/vote/list', { token: adminA, params: { projectId: pid, status: '0', pageNum: 1, pageSize: 100 } })))
  const activeRows = voteLists.flatMap(r => r.rows)
  ok('投票同步落库且有效记录正好20条', activeRows.length === 20, 'rows=' + activeRows.length)
  ok('用户+作品唯一键无重复', new Set(activeRows.map(r => r.userId + ':' + r.projectId)).size === 20)
  const ranking = (await api(b, 'GET', '/portal/ranking', { params: { topN: 50 } })).data
  const rankTotal = ranking.filter(r => projects.includes(r.projectId)).reduce((n, r) => n + r.voteCount, 0)
  ok('跨实例读取排行榜总数一致为20', rankTotal === 20, 'total=' + rankTotal)

  console.log('== 跨实例撤回与重投 ==')
  const revoked = await api(b, 'POST', '/portal/user/vote/revoke/' + projects[0], { token: voters[0] })
  ok('另一实例撤回成功', revoked.code === 200, revoked.msg || '')
  const revoted = await api(a, 'POST', '/portal/user/vote/' + projects[0], { token: voters[0] })
  ok('跨实例撤回后可重投', revoted.code === 200, revoted.msg || '')
  const finalRows = (await api(a, 'GET', '/contest/vote/list', { token: adminA, params: { projectId: projects[0], pageNum: 1, pageSize: 100 } })).rows.filter(r => r.userName === 'mi_v_0_' + suffix || r.nickName === 'mi_v_0_' + suffix)
  ok('撤回重投后该用户只有一条记录', finalRows.length === 1, JSON.stringify(finalRows))
  ok('撤回重投后该记录为有效票', finalRows.length === 1 && finalRows[0].status === '0', JSON.stringify(finalRows))

  console.log('== 跨实例共享总额度 ==')
  const configRows = (await api(a, 'GET', '/system/config/list', { token: adminA, params: { pageNum: 1, pageSize: 100, configKey: 'contest.vote.totalLimit' } })).rows
  const totalCfg = configRows.find(x => x.configKey === 'contest.vote.totalLimit')
  await api(a, 'PUT', '/system/config', { token: adminA, body: { ...totalCfg, configValue: '1' } })
  await api(a, 'POST', '/system/config/refreshCache', { token: adminA })
  const quotaBlocked = await api(b, 'POST', '/portal/user/vote/' + projects[1], { token: voters[0] })
  ok('另一实例仍执行同一总额度', quotaBlocked.code !== 200, quotaBlocked.msg || '')
  await api(a, 'PUT', '/system/config', { token: adminA, body: totalCfg })
  await api(a, 'POST', '/system/config/refreshCache', { token: adminA })

  console.log('== 清理 ==')
  for (const pid of createdProjects) await api(a, 'DELETE', '/contest/project/' + pid, { token: adminA })
  const users = (await api(a, 'GET', '/system/user/list', { token: adminA, params: { pageNum: 1, pageSize: 500 } })).rows
  for (const u of users.filter(u => createdUsers.includes(u.userName))) await api(a, 'DELETE', '/system/user/' + u.userId, { token: adminA })
  for (const st of stages) await api(a, 'PUT', '/contest/stage', { token: adminA, body: st })
  console.log('\n结果: ' + passed + ' 通过, ' + failed + ' 失败')
  if (failures.length) failures.forEach(f => console.log('  - ' + f))
  process.exit(failed ? 1 : 0)
}
main().catch(e => { console.error(e); process.exit(1) })
