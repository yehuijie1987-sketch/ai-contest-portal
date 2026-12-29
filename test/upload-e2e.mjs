// 作品真实上传端到端测试（local 模式：上传→URL→投稿→详情）
const BASE = process.argv[2] || 'http://localhost:8080'
let pass = 0, fail = 0
const ok = (n, c, x = '') => { c ? (pass++, console.log('  ✓ ' + n)) : (fail++, console.log('  ✗ ' + n + ' ' + x)) }
async function api(m, p, { token, body, params } = {}) { let u = BASE + p; if (params) u += '?' + new URLSearchParams(params); return (await fetch(u, { method: m, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }, body: body ? JSON.stringify(body) : undefined })).json() }
const login = async (u, p) => (await api('POST', '/login', { body: { username: u, password: p } })).token
const suf = Date.now().toString(36)

const admin = await login('admin', process.env.ADMIN_PWD)
const stageInit = await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
const registerStage = stageInit.rows.find(s => s.stageCode === 'register')
const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }
await api('PUT', '/contest/stage', { token: admin, body: { ...registerStage, startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000)) } })
await new Promise(r => setTimeout(r, 31000))
const cfg = await api('GET', '/portal/upload/config')
ok('上传配置接口', cfg.code === 200 && cfg.data.mode, 'mode=' + cfg.data.mode)

const u = 'up_' + suf
await api('POST', '/system/user', { token: admin, body: { userName: u, nickName: u, password: 'Test@12345', status: '0', roleIds: [5] } })
const t = await login(u, 'Test@12345')
await api('POST', '/portal/user/confirm', { token: t, body: { realName: '上传测试', studentNo: 'UP' + suf, college: '信息学院' } })

// 上传一个测试文件（multipart）
const content = Buffer.from('fake-video-content-' + suf)
const fd = new FormData()
fd.append('file', new Blob([content], { type: 'video/mp4' }), 'demo_' + suf + '.mp4')
const upRes = await fetch(BASE + '/common/upload', { method: 'POST', headers: { Authorization: 'Bearer ' + t }, body: fd })
const up = await upRes.json()
ok('文件上传成功', up.code === 200 && up.url, up.msg || up.url || '')
const fileUrl = up.url

// 用上传URL投稿
const schema = (await api('GET', '/portal/form/schema', { params: { track: 'A' } })).data
const formData = {}; schema.forEach(f => { if (f.required === '1') formData[f.fieldKey] = f.fieldType === 'checkbox' ? [(f.options[0] || {}).optionValue] : (f.options[0] || {}).optionValue || '测试' })
const proj = await api('POST', '/portal/user/project', { token: t, body: { projectName: '上传作品' + suf, track: 'A', teacherName: '张老师', direction: 'AI视频', summary: '真实上传测试', demoUrl: fileUrl, formData: JSON.stringify(formData) } })
ok('用上传URL创建作品', proj.code === 200, proj.msg || '')
const pid = proj.data.projectId
const sub = await api('POST', '/portal/user/project/submit/' + pid, { token: t })
ok('提交作品', sub.code === 200, sub.msg || '')
const detail = await api('GET', '/portal/works/' + pid)
ok('详情含上传URL', detail.code === 200 && detail.data.demoUrl === fileUrl, detail.data && detail.data.demoUrl)

// 危险协议仍被拒（D1回归）
const bad = await api('POST', '/portal/user/project', { token: t, body: { projectName: '危险' + suf, track: 'A', demoUrl: 'javascript:alert(1)', formData: JSON.stringify(formData) } })
ok('危险协议仍拒绝', bad.code !== 200)

// 清理
await api('DELETE', '/contest/project/' + pid, { token: admin })
const ul = (await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 300 } })).rows
for (const x of ul.filter(x => x.userName === u)) await api('DELETE', '/system/user/' + x.userId, { token: admin })
await api('PUT', '/contest/stage', { token: admin, body: registerStage })
console.log(`\n上传端到端: ${pass} 通过, ${fail} 失败`)
process.exit(fail ? 1 : 0)
