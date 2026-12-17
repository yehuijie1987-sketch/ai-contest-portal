// 播种示例大赛数据：8 件作品 + 投票，用于门户展示（非测试残留，是演示内容）
const BASE = process.argv[2] || 'http://localhost:8080'
async function api(m, p, { token, body, params } = {}) {
  let u = BASE + p; if (params) u += '?' + new URLSearchParams(params)
  const r = await fetch(u, { method: m, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }, body: body ? JSON.stringify(body) : undefined })
  return r.json()
}
const login = async (u, p) => (await api('POST', '/login', { body: { username: u, password: p } })).token
const suffix = 'demo'
const works = [
  ['基于大模型的校园智能问答助手', 'A', 'AI应用', '李老师'],
  ['农田病虫害图像识别系统', 'B', '智慧农业', '王老师'],
  ['AI 辅助的个性化学习规划平台', 'A', 'AI应用', '张老师'],
  ['智能温室环境监控与预警', 'B', '智慧农业', '赵老师'],
  ['面向校园的二手书智能推荐', 'A', 'AI应用', '李老师'],
  ['作物生长态势遥感分析', 'B', '智慧农业', '王老师'],
  ['AI 心理健康陪伴机器人', 'A', 'AI应用', '陈老师'],
  ['智能灌溉决策支持系统', 'B', '智慧农业', '赵老师'],
]
function fillSchema(schema, name) {
  const fd = {}
  for (const f of schema) {
    if (f.required !== '1') continue
    if (f.fieldType === 'select' || f.fieldType === 'radio') fd[f.fieldKey] = (f.options[0] || {}).optionValue || 'opt1'
    else if (f.fieldType === 'checkbox') fd[f.fieldKey] = [(f.options[0] || {}).optionValue || 'opt1']
    else if (f.fieldType === 'textarea') fd[f.fieldKey] = name + '：以人工智能技术解决真实场景问题，具备创新性与实用价值。'
    else fd[f.fieldKey] = name
  }
  return fd
}
async function main() {
  const admin = await login('admin', process.env.ADMIN_PWD || 'Contest@2026#Admin')
  const schemaA = (await api('GET', '/portal/form/schema', { params: { track: 'A' } })).data
  const schemaB = (await api('GET', '/portal/form/schema', { params: { track: 'B' } })).data
  const pids = []
  for (let i = 0; i < works.length; i++) {
    const [name, track, dir, teacher] = works[i]
    const u = 'seed_s' + i + '_' + suffix
    await api('POST', '/system/user', { token: admin, body: { userName: u, nickName: '参赛队伍' + (i + 1), password: 'Test@12345', status: '0', roleIds: [2] } })
    const t = await login(u, 'Test@12345')
    await api('POST', '/portal/user/confirm', { token: t, body: { realName: '队长' + (i + 1), studentNo: '2026' + String(100 + i), college: '信息科学与技术学院', phone: '138000000' + String(10 + i) } })
    const fd = fillSchema(track === 'A' ? schemaA : schemaB, name)
    const p = await api('POST', '/portal/user/project', { token: t, body: { projectName: name, track, teacherName: teacher, direction: dir, summary: name + '，聚焦真实场景的 AI 创新实践。', demoUrl: 'https://example.com/demo' + i, formData: JSON.stringify(fd) } })
    if (p.code !== 200) { console.log('创建失败', name, p.msg); continue }
    const pid = p.data.projectId
    const sub = await api('POST', '/portal/user/project/submit/' + pid, { token: t })
    if (sub.code !== 200) console.log('提交失败', name, sub.msg)
    pids.push(pid)
  }
  console.log('作品创建:', pids.length)
  // 投票期覆盖今天
  const stageList = await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
  const vs = stageList.rows.find(s => s.stageCode === 'vote')
  const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }
  await api('PUT', '/contest/stage', { token: admin, body: { ...vs, startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000 * 20)) } })
  console.log('等待赛程缓存(31s)...'); await new Promise(r => setTimeout(r, 31000))
  // 20 位投票人
  const voters = []
  for (let i = 0; i < 20; i++) {
    const u = 'seed_v' + i + '_' + suffix
    await api('POST', '/system/user', { token: admin, body: { userName: u, nickName: '投票师生' + (i + 1), password: 'Test@12345', status: '0', roleIds: [2] } })
    voters.push(await login(u, 'Test@12345'))
  }
  let votes = 0
  for (let i = 0; i < voters.length; i++) {
    // 每人投 3 件（偏好前几件，制造榜单差异）
    const picks = [pids[i % pids.length], pids[(i + 1) % pids.length], pids[(i + 3) % pids.length]]
    for (const pid of [...new Set(picks)]) {
      const r = await api('POST', '/portal/user/vote/' + pid, { token: voters[i] })
      if (r.code === 200) votes++
    }
  }
  console.log('投票成功:', votes)
  await new Promise(r => setTimeout(r, 3000))
  const rank = await api('GET', '/portal/ranking', { params: { topN: 10 } })
  console.log('榜单:', rank.data.map(r => r.projectName + '=' + r.voteCount).join(' | '))
  console.log('播种完成（保留投票期覆盖以便展示）')
}
main().catch(e => { console.error('异常', e); process.exit(1) })