// D1/D3 修复专项验证
const BASE = 'http://localhost:8080'
const R = []
const rec = (id, name, pass, note = '') => { R.push({ id, pass: !!pass }); console.log(`${id}|${pass ? 'PASS' : 'FAIL'}|${name}${note ? ' | ' + note : ''}`) }
async function api(m, p, { token, body, params } = {}) { let u = BASE + p; if (params) u += '?' + new URLSearchParams(params); return (await fetch(u, { method: m, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }, body: body ? JSON.stringify(body) : undefined })).json() }
const login = async (u, p) => (await api('POST', '/login', { body: { username: u, password: p } })).token
const suf = Date.now().toString(36)
const admin = await login('admin', process.env.ADMIN_PWD)
const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }
const stageInit = await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
const registerStage = stageInit.rows.find(s => s.stageCode === 'register'), reviewStage = stageInit.rows.find(s => s.stageCode === 'review')
for (const st of [registerStage, reviewStage]) await api('PUT', '/contest/stage', { token: admin, body: { ...st, startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000)) } })
await new Promise(r => setTimeout(r, 31000))
const mkUser = async n => { await api('POST', '/system/user', { token: admin, body: { userName: n, nickName: n, password: 'Test@12345', status: '0', roleIds: [2] } }); return login(n, 'Test@12345') }
const confirm = async (t, no) => api('POST', '/portal/user/confirm', { token: t, body: { realName: '修复验证', studentNo: no, college: '信息学院' } })
const schema = (await api('GET', '/portal/form/schema', { params: { track: 'A' } })).data
const fd = {}; schema.forEach(f => { if (f.required === '1') fd[f.fieldKey] = f.fieldType === 'checkbox' ? [(f.options[0] || {}).optionValue] : (f.options[0] || {}).optionValue || '测试' })
const cleanup = []

// D1
const t = await mkUser('d1_' + suf); await confirm(t, 'D1' + suf)
const js = await api('POST', '/portal/user/project', { token: t, body: { projectName: 'D1危险链接' + suf, track: 'A', demoUrl: 'javascript:alert(1)', formData: JSON.stringify(fd) } })
rec('D1-demoUrl', 'javascript:演示链接被拒', js.code !== 200, js.msg || '')
const data = await api('POST', '/portal/user/project', { token: t, body: { projectName: 'D1data链接' + suf, track: 'A', demoUrl: 'data:text/html,<script>alert(1)</script>', formData: JSON.stringify(fd) } })
rec('D1-dataUrl', 'data:链接被拒', data.code !== 200, data.msg || '')
const ok = await api('POST', '/portal/user/project', { token: t, body: { projectName: 'D1合法链接' + suf, track: 'A', demoUrl: 'https://example.com/demo', formData: JSON.stringify(fd) } })
rec('D1-https', '合法https链接放行', ok.code === 200, ok.msg || ''); if (ok.code === 200) cleanup.push(ok.data.projectId)
const mat = await api('POST', '/portal/user/material', { token: t, body: { projectId: ok.data.projectId, materialName: '危险材料', fileUrl: 'javascript:alert(1)', fileType: 'pdf' } })
rec('D1-material', 'javascript:材料链接被拒', mat.code !== 200, mat.msg || '')
const fdUrl = { ...fd, demo_video: 'javascript:alert(1)' }
const formUrl = await api('POST', '/portal/user/project', { token: t, body: { projectName: 'D1表单url' + suf, track: 'A', demoUrl: 'https://example.com/x', formData: JSON.stringify(fdUrl) } })
const subUrl = formUrl.code === 200 ? await api('POST', '/portal/user/project/submit/' + formUrl.data.projectId, { token: t }) : formUrl
rec('D1-formUrl', '表单url字段javascript:被拒', subUrl.code !== 200, subUrl.msg || ''); if (formUrl.code === 200) cleanup.push(formUrl.data.projectId)

// D3
const d3 = 'd3_' + suf; await mkUser(d3)
let locked = false
for (let i = 0; i < 6; i++) { const r = await api('POST', '/login', { body: { username: d3, password: 'PmydsPass' + i } }); if (/锁定/.test(r.msg || '')) locked = true }
const right = await api('POST', '/login', { body: { username: d3, password: 'Test@12345' } })
rec('D3', '合规密码6次错误锁定且正确密码被拒', locked && right.code !== 200, 'locked=' + locked + ' right=' + right.code)

// D4 字数上限
const fd501 = { ...fd, innovation: '字'.repeat(501) }
const w501 = await api('POST', '/portal/user/project', { token: t, body: { projectName: 'D4超字' + suf, track: 'A', demoUrl: 'https://example.com/x', formData: JSON.stringify(fd501) } })
const s501 = w501.code === 200 ? await api('POST', '/portal/user/project/submit/' + w501.data.projectId, { token: t }) : w501
rec('D4-501', '创新点501字被拒', s501.code !== 200, s501.msg || ''); if (w501.code === 200) cleanup.push(w501.data.projectId)
const fd500 = { ...fd, innovation: '字'.repeat(500) }
const w500 = await api('POST', '/portal/user/project', { token: t, body: { projectName: 'D4达限' + suf, track: 'A', demoUrl: 'https://example.com/x', formData: JSON.stringify(fd500) } })
const s500 = w500.code === 200 ? await api('POST', '/portal/user/project/submit/' + w500.data.projectId, { token: t }) : w500
rec('D4-500', '创新点500字放行', s500.code === 200, s500.msg || ''); if (w500.code === 200) cleanup.push(w500.data.projectId)

// D5 友好404
const dw = await api('POST', '/portal/user/project', { token: t, body: { projectName: 'D5待删' + suf, track: 'A', demoUrl: 'https://example.com/x', formData: JSON.stringify(fd) } })
const dpid = dw.data.projectId
await api('DELETE', '/contest/project/' + dpid, { token: admin })
const dd = await api('GET', '/portal/works/' + dpid)
rec('D5', '已删除作品详情友好404', dd.code === 404, 'code=' + dd.code + ' ' + (dd.msg || ''))

// 清理
for (const pid of cleanup) await api('DELETE', '/contest/project/' + pid, { token: admin })
const ul = (await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 300 } })).rows
for (const u of ul.filter(u => ['d1_' + suf, 'd3_' + suf].includes(u.userName))) await api('DELETE', '/system/user/' + u.userId, { token: admin })
for (const st of [registerStage, reviewStage]) await api('PUT', '/contest/stage', { token: admin, body: st })
console.log(`\n修复专项: ${R.filter(r => r.pass).length}/${R.length} 通过`)
process.exit(R.every(r => r.pass) ? 0 : 1)
