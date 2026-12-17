// 并发压测：500并发读 + 200并发投票（本地口径；生产5000并发需在云服务器复测）
// 用法: node test/load-test.mjs [baseUrl]
const BASE = process.argv[2] || 'http://localhost:8080'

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
const login = async (u, p) => (await api('POST', '/login', { body: { username: u, password: p } })).token

function stats(times) {
  times.sort((a, b) => a - b)
  const p = q => times[Math.min(times.length - 1, Math.floor(q * times.length))]
  return { n: times.length, p50: p(0.5), p95: p(0.95), p99: p(0.99), max: times[times.length - 1] }
}

async function concurrentReads(concurrency, rounds) {
  const paths = ['/portal/home', '/portal/works?pageNum=1&pageSize=12', '/portal/ranking?topN=50', '/portal/stages', '/portal/form/schema?track=A']
  const times = []
  let errors = 0
  const workers = Array.from({ length: concurrency }, async (_, w) => {
    for (let r = 0; r < rounds; r++) {
      const path = paths[(w + r) % paths.length]
      const t0 = performance.now()
      try {
        const res = await fetch(BASE + path)
        const j = await res.json()
        if (j.code !== 200) errors++
      } catch { errors++ }
      times.push(performance.now() - t0)
    }
  })
  await Promise.all(workers)
  return { errors, stats: stats(times) }
}

async function main() {
  const suffix = Date.now().toString(36)
  const admin = await login('admin', process.env.ADMIN_PWD || 'Contest@2026#Admin')

  console.log('== 准备压测数据：1个作品 + 200个投票用户 ==')
  // 报名/投票阶段先覆盖测试日，再进行参赛确认与投稿
  const stageList = await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
  const voteStage = stageList.rows.find(s => s.stageCode === 'vote')
  const registerStage = stageList.rows.find(s => s.stageCode === 'register')
  const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }
  await api('PUT', '/contest/stage', { token: admin, body: { ...voteStage, startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000)) } })
  await api('PUT', '/contest/stage', { token: admin, body: { ...registerStage, startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000)) } })
  await new Promise(r => setTimeout(r, 31000))
  const owner = 'load_owner_' + suffix
  await api('POST', '/system/user', { token: admin, body: { userName: owner, nickName: owner, password: 'Test@12345', status: '0', roleIds: [2] } })
  const ot = await login(owner, 'Test@12345')
  await api('POST', '/portal/user/confirm', { token: ot, body: { realName: '压测作者', studentNo: 'L' + suffix } })
  const proj = await api('POST', '/portal/user/project', { token: ot, body: { projectName: '压测作品' + suffix, track: 'B', demoUrl: 'https://example.com/load', formData: JSON.stringify({ work_type: 'app', ai_tools: ['qwen'], innovation: '压测' }) } })
  const pid = proj.data.projectId
  await api('POST', '/portal/user/project/submit/' + pid, { token: ot })

  // 每用户只投1票，投票限额保持默认
  const N = 200
  const users = []
  // 批量建用户（每批20并发）
  for (let b = 0; b < N / 20; b++) {
    await Promise.all(Array.from({ length: 20 }, async (_, i) => {
      const idx = b * 20 + i
      const u = 'load_u' + idx + '_' + suffix
      await api('POST', '/system/user', { token: admin, body: { userName: u, nickName: u, password: 'Test@12345', status: '0', roleIds: [2] } })
      users.push(u)
    }))
  }
  console.log('用户创建完成:', users.length)
  const tokens = []
  for (let b = 0; b < N / 40; b++) {
    const batch = users.slice(b * 40, (b + 1) * 40)
    const ts = await Promise.all(batch.map(u => login(u, 'Test@12345')))
    tokens.push(...ts)
  }
  console.log('登录完成:', tokens.length)
  // 新增：投票须已确认参赛，逐个确认（学号唯一）
  for (let b = 0; b < N / 40; b++) {
    const batch = users.slice(b * 40, (b + 1) * 40)
    await Promise.all(batch.map(u => api('POST', '/portal/user/confirm', { token: tokens[users.indexOf(u)], body: { realName: '压测用户', studentNo: u.toUpperCase() } })))
  }
  console.log('参赛确认完成:', N)

  console.log('\n== 阶段A：500并发混合读（每并发5轮，共2500请求） ==')
  const readResult = await concurrentReads(500, 5)
  console.log('错误数:', readResult.errors, ' 延迟ms:', JSON.stringify(readResult.stats))

  console.log('\n== 阶段B：200用户同时投票（同一作品，考验Redis原子性） ==')
  const voteTimes = []
  let voteOk = 0, voteFail = 0
  const t0 = performance.now()
  await Promise.all(tokens.map(async tk => {
    const s = performance.now()
    try {
      const r = await api('POST', '/portal/user/vote/' + pid, { token: tk })
      if (r.code === 200) voteOk++; else voteFail++
    } catch { voteFail++ }
    voteTimes.push(performance.now() - s)
  }))
  const wall = performance.now() - t0
  console.log('成功:', voteOk, ' 失败:', voteFail, ' 总耗时ms:', Math.round(wall), ' 延迟ms:', JSON.stringify(stats(voteTimes)))

  // 等异步落库
  await new Promise(r => setTimeout(r, 4000))
  const rank = await api('GET', '/portal/ranking', { params: { topN: 5 } })
  const row = rank.data.find(r => r.projectId === pid)
  const finalCount = row ? row.voteCount : -1
  console.log('Redis最终票数:', finalCount, '（期望', voteOk, '，无丢失更新）')
  const dbCheck = await api('GET', '/contest/vote/list', { token: admin, params: { projectId: pid, pageSize: 1 } })
  console.log('数据库落库票数:', dbCheck.total)

  console.log('\n== 阶段C：重复投票防刷（200并发重复投，应全部拒绝） ==')
  let dupRejected = 0
  await Promise.all(tokens.map(async tk => {
    const r = await api('POST', '/portal/user/vote/' + pid, { token: tk })
    if (r.code !== 200) dupRejected++
  }))
  console.log('拒绝数:', dupRejected, '/', N)

  console.log('\n== 清理 ==')
  await api('PUT', '/contest/stage', { token: admin, body: voteStage })
  await api('PUT', '/contest/stage', { token: admin, body: registerStage })
  await api('DELETE', '/contest/project/' + pid, { token: admin })
  const userList = await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 500 } })
  const testIds = userList.rows.filter(u => u.userName.endsWith(suffix)).map(u => u.userId)
  for (let i = 0; i < testIds.length; i += 50) {
    await api('DELETE', '/system/user/' + testIds.slice(i, i + 50).join(','), { token: admin })
  }
  console.log('已清理用户:', testIds.length)

  console.log('\n========== 压测结论 ==========')
  const pass = readResult.errors === 0 && voteOk === N && finalCount === N && dupRejected === N && dbCheck.total === N
  console.log('读并发零错误:', readResult.errors === 0)
  console.log('投票零丢失:', finalCount === N && voteOk === N)
  console.log('落库一致:', dbCheck.total === N)
  console.log('防刷全拒:', dupRejected === N)
  console.log(pass ? '全部通过' : '存在未通过项')
  process.exit(pass ? 0 : 1)
}

main().catch(e => { console.error('压测异常:', e); process.exit(1) })