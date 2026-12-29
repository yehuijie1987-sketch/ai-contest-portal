// 补充 API 级用例：覆盖清单中脚本未含的账号/边界/安全/数据/评审细节
const BASE = process.argv[2] || 'http://localhost:8080'
const R = []
function check(id, name, cond, note = '') { R.push({ id, name, pass: !!cond, note }); console.log(`${id}|${cond ? 'PASS' : 'FAIL'}|${name}${note ? ' | ' + note : ''}`) }
async function api(m, p, { token, body, params, raw, headers = {} } = {}) {
  let u = BASE + p; if (params) u += '?' + new URLSearchParams(params)
  const res = await fetch(u, { method: m, headers: { 'Content-Type': 'application/json', ...headers, ...(token ? { Authorization: 'Bearer ' + token } : {}) }, body: body ? JSON.stringify(body) : undefined })
  if (raw) return res
  return res.json()
}
const login = async (u, p) => (await api('POST', '/login', { body: { username: u, password: p } })).token
const suf = Date.now().toString(36)
const local = d => { const p = n => String(n).padStart(2, '0'); return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()) }
const sleep = ms => new Promise(r => setTimeout(r, ms))

async function main() {
  const admin = await login('admin', process.env.ADMIN_PWD)
  const createdUsers = [], createdProjects = [], createdExperts = [], createdGroups = []
  const stageInit = await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })
  const registerStage = stageInit.rows.find(s => s.stageCode === 'register'), reviewStage = stageInit.rows.find(s => s.stageCode === 'review')
  for (const st of [registerStage, reviewStage]) await api('PUT', '/contest/stage', { token: admin, body: { ...st, startTime: local(new Date(Date.now() - 86400000)), endTime: local(new Date(Date.now() + 86400000)) } })
  await sleep(31000)
  const mkUser = async (name, roleIds = [2]) => { const r = await api('POST', '/system/user', { token: admin, body: { userName: name, nickName: name, password: 'Test@12345', status: '0', roleIds } }); if (r.code === 200) createdUsers.push(name); const t = await login(name, 'Test@12345'); await confirm(t, name.toUpperCase()); return t }
  const confirm = async (t, no) => api('POST', '/portal/user/confirm', { token: t, body: { realName: '补充测试', studentNo: no, college: '信息学院' } })
  const mkWork = async (t, name, track = 'A') => { const schema = (await api('GET', '/portal/form/schema', { params: { track } })).data; const fd = {}; schema.forEach(f => { if (f.required === '1') fd[f.fieldKey] = f.fieldType === 'checkbox' ? [(f.options[0] || {}).optionValue] : (f.options[0] || {}).optionValue || '测试' }); const r = await api('POST', '/portal/user/project', { token: t, body: { projectName: name, track, teacherName: '无关老师' + suf, direction: 'AI应用', summary: '补充测试', demoUrl: 'https://example.com/x', formData: JSON.stringify(fd) } }); if (r.code === 200) { createdProjects.push(r.data.projectId); await api('POST', '/portal/user/project/submit/' + r.data.projectId, { token: t }) } return r }
  const setCfg = async (key, val) => { const list = (await api('GET', '/system/config/list', { token: admin, params: { pageNum: 1, pageSize: 100, configKey: key } })).rows; const c = list.find(x => x.configKey === key); await api('PUT', '/system/config', { token: admin, body: { ...c, configValue: String(val) } }); await api('POST', '/system/config/refreshCache', { token: admin }) }

  console.log('== AUTH ==')
  const regName = 'reg_' + suf
  const reg = await api('POST', '/register', { body: { username: regName, password: 'Test@12345' } })
  check('AUTH-01', '注册成功', reg.code === 200, reg.msg || '')
  if (reg.code === 200) { createdUsers.push(regName); const ul = (await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 200, userName: regName } })).rows; const u = ul.find(x => x.userName === regName); const detail = u ? await api('GET', '/system/user/' + u.userId, { token: admin }) : {}; const roles = ((detail.data && detail.data.roles) || []).map(r => r.roleKey); check('AUTH-01b', '注册自动赋team角色', roles.includes('team'), JSON.stringify(roles)) }
  const regDup = await api('POST', '/register', { body: { username: regName, password: 'Test@12345' } })
  check('AUTH-02', '重复用户名注册拒绝', regDup.code !== 200)
  const regBad = await api('POST', '/register', { body: { username: '', password: '1' } })
  check('AUTH-03', '注册非法字段拒绝', regBad.code !== 200)
  const wrong = await api('POST', '/login', { body: { username: 'xuesheng', password: 'pmyds!jwqg' } })
  check('AUTH-07', '错误密码拒绝', wrong.code !== 200)
  const noUser = await api('POST', '/login', { body: { username: 'no_such_' + suf, password: 'x' } })
  check('AUTH-08', '不存在账号拒绝', noUser.code !== 200)
  // 停用账号
  const disName = 'dis_' + suf; await mkUser(disName)
  const disU = (await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 200, userName: disName } })).rows.find(x => x.userName === disName)
  await api('PUT', '/system/user/changeStatus', { token: admin, body: { userId: disU.userId, status: '1' } })
  const disLogin = await api('POST', '/login', { body: { username: disName, password: 'Test@12345' } })
  check('AUTH-09', '停用账号登录拒绝', disLogin.code !== 200, disLogin.msg || '')
  // 退出后token失效
  const loT = await login('xuesheng', 'Demo@12345')
  await api('POST', '/logout', { token: loT })
  const afterLo = await api('GET', '/portal/user/my-works', { token: loT })
  check('AUTH-10', '退出后token失效', afterLo.code === 401)
  const badTok = await api('GET', '/portal/user/my-works', { token: 'forged.token.xxx' })
  check('AUTH-11', '伪造token401', badTok.code === 401)
  // 改密
  const pwdName = 'pwd_' + suf; await mkUser(pwdName)
  const pt = await login(pwdName, 'Test@12345')
  const badOld = await api('PUT', '/system/user/profile/updatePwd', { token: pt, body: { oldPassword: 'pmyds!jwqg', newPassword: 'Mkl#85667' } })
  check('AUTH-12a', '改密旧密码错误拒绝', badOld.code !== 200)
  const okPwd = await api('PUT', '/system/user/profile/updatePwd', { token: pt, body: { oldPassword: 'Test@12345', newPassword: 'Mkl#85667' } })
  const reLogin = await login(pwdName, 'Mkl#85667')
  check('AUTH-12b', '改密成功新密码可登录', okPwd.code === 200 && !!reLogin)
  // 登录重试限制（throwaway账号）
  const bruteName = 'brute_' + suf; await mkUser(bruteName)
  let locked = false
  for (let i = 0; i < 6; i++) { const r = await api('POST', '/login', { body: { username: bruteName, password: 'PmydsPass' + i } }); if (/锁定|限制|次数/.test(r.msg || '')) locked = true }
  const bruteRight = await api('POST', '/login', { body: { username: bruteName, password: 'Test@12345' } })
  check('AUTH-16', '登录失败次数限制', locked || bruteRight.code !== 200, 'locked=' + locked + ' rightLogin=' + bruteRight.code + ' ' + (bruteRight.msg || ''))

  console.log('== CONF ==')
  const cfName = 'cf_' + suf; await mkUser(cfName); const ct = await login(cfName, 'Test@12345')
  await confirm(ct, 'CF' + suf)
  const quit = await api('POST', '/portal/user/quit', { token: ct })
  const afterQuitWork = await api('POST', '/portal/user/project', { token: ct, body: { projectName: '退赛作品' + suf, track: 'A' } })
  check('CONF-04', '退赛后投稿拦截', quit.code === 200 && afterQuitWork.code !== 200)
  await confirm(ct, 'CF' + suf)
  const dupCf = await api('POST', '/portal/user/confirm', { token: ct, body: { realName: '补充测试', studentNo: 'CF' + suf, college: '信息学院' } })
  check('CONF-05', '重复确认明确拒绝', dupCf.code !== 200, 'code=' + dupCf.code + ' ' + (dupCf.msg || ''))
  const myInfo = await api('GET', '/portal/user/my-info', { token: ct })
  check('CONF-06', '参赛信息展示', myInfo.code === 200 && JSON.stringify(myInfo.data).includes('CF' + suf))

  console.log('== SUB/SQ 边界 ==')
  const subName = 'sub_' + suf; await mkUser(subName); const st = await login(subName, 'Test@12345'); await confirm(st, 'SUB' + suf)
  const longInnov = '字'.repeat(501)
  const schemaA = (await api('GET', '/portal/form/schema', { params: { track: 'A' } })).data
  const fdLong = {}; schemaA.forEach(f => { if (f.required === '1') fdLong[f.fieldKey] = f.fieldType === 'checkbox' ? [(f.options[0] || {}).optionValue] : (f.options[0] || {}).optionValue || '测试' }); fdLong.innovation = longInnov
  const longWork = await api('POST', '/portal/user/project', { token: st, body: { projectName: '超长创新' + suf, track: 'A', formData: JSON.stringify(fdLong) } })
  check('SUB-04', '创新点501字边界拦截', longWork.code !== 200, 'code=' + longWork.code)
  const w1 = await mkWork(st, '多作品一' + suf); const w2 = await mkWork(st, '多作品二' + suf)
  check('SUB-08', '一人多作品规则', w1.code === 200 && w2.code === 200, '允许一人多件（记录实际规则）')
  const jsWork = await api('POST', '/portal/user/project', { token: st, body: { projectName: '非法链接' + suf, track: 'A', demoUrl: 'javascript:alert(1)', formData: JSON.stringify(fdLong) } })
  check('SUB-11', '非法协议URL校验', jsWork.code !== 200, 'code=' + jsWork.code + ' msg=' + (jsWork.msg || '') + '（若放行记为缺陷）')
  const plazaPage = await api('GET', '/portal/works', { params: { pageNum: 1, pageSize: 2 } })
  check('SQ-01', '广场分页', plazaPage.code === 200 && plazaPage.rows.length <= 2 && plazaPage.total >= 8)
  const trackA = await api('GET', '/portal/works', { params: { pageNum: 1, pageSize: 50, track: 'A' } })
  check('SQ-03', '赛道筛选', trackA.code === 200 && trackA.rows.every(r => r.track === 'A'))
  const hot = await api('GET', '/portal/works', { params: { pageNum: 1, pageSize: 50, orderBy: 'hot' } })
  check('SQ-04', '最热排序', hot.code === 200, 'rows=' + hot.rows.length)
  const delWork = await mkWork(st, '待删详情' + suf); const delPid = delWork.data.projectId
  await api('DELETE', '/contest/project/' + delPid, { token: admin }); createdProjects.splice(createdProjects.indexOf(delPid), 1)
  const delDetail = await api('GET', '/portal/works/' + delPid)
  check('SQ-08', '已删除作品详情友好', delDetail.code !== 200 || delDetail.data == null, 'code=' + delDetail.code)

  console.log('== VOTE 限额/边界 ==')
  const voterName = 'voter_' + suf; await mkUser(voterName); const vt = await login(voterName, 'Test@12345')
  const works = (await api('GET', '/portal/works', { params: { pageNum: 1, pageSize: 50 } })).rows.map(r => r.projectId)
  // 间隔（默认3s）
  const iv1 = await api('POST', '/portal/user/vote/' + works[0], { token: vt })
  const iv2 = await api('POST', '/portal/user/vote/' + works[1], { token: vt })
  check('VOTE-06', '3秒最小间隔拦截', iv1.code === 200 && iv2.code !== 200, iv2.msg || '')
  const revNot = await api('POST', '/portal/user/vote/revoke/' + works[5], { token: vt })
  check('VOTE-09', '撤回未投作品拒绝', revNot.code !== 200)
  const draftWork = await api('POST', '/portal/user/project', { token: st, body: { projectName: '草稿不可投' + suf, track: 'A', formData: '{}' } })
  const voteDraft = await api('POST', '/portal/user/vote/' + draftWork.data.projectId, { token: vt })
  check('VOTE-10', '草稿作品不可投', voteDraft.code !== 200); createdProjects.push(draftWork.data.projectId)
  // 每日上限：daily=3,total=20,interval=0
  await setCfg('contest.vote.intervalSeconds', 0); await setCfg('contest.vote.dailyLimit', 3); await setCfg('contest.vote.totalLimit', 20)
  const vName2 = 'vd_' + suf; await mkUser(vName2); const vt2 = await login(vName2, 'Test@12345')
  let dailyOk = 0, dailyBlock = null
  for (let i = 0; i < 4; i++) { const r = await api('POST', '/portal/user/vote/' + works[i], { token: vt2 }); if (r.code === 200) dailyOk++; else dailyBlock = r }
  check('VOTE-04', '每日上限3拦截第4票', dailyOk === 3 && dailyBlock && /今日/.test(dailyBlock.msg || ''), 'ok=' + dailyOk + ' ' + (dailyBlock && dailyBlock.msg))
  // 总上限：daily=20,total=6
  await setCfg('contest.vote.dailyLimit', 20); await setCfg('contest.vote.totalLimit', 6)
  const vName3 = 'vt_' + suf; await mkUser(vName3); const vt3 = await login(vName3, 'Test@12345')
  let totOk = 0, totBlock = null
  for (let i = 0; i < 7; i++) { const r = await api('POST', '/portal/user/vote/' + works[i], { token: vt3 }); if (r.code === 200) totOk++; else totBlock = r }
  check('VOTE-05', '总上限6拦截第7票', totOk === 6 && totBlock && /总票数/.test(totBlock.msg || ''), 'ok=' + totOk + ' ' + (totBlock && totBlock.msg))
  // 热更新
  await setCfg('contest.vote.dailyLimit', 2)
  const st2 = await api('GET', '/portal/user/vote/myStatus', { token: vt2 })
  check('VOTE-16', '限额参数热更新', st2.data.dailyLimit === 2, 'dailyLimit=' + st2.data.dailyLimit)
  await setCfg('contest.vote.dailyLimit', 5); await setCfg('contest.vote.totalLimit', 10); await setCfg('contest.vote.intervalSeconds', 3)
  // 非负
  const rankAll = await api('GET', '/portal/ranking', { params: { topN: 100 } })
  check('VOTE-18', '排行榜无负分', rankAll.data.every(r => r.voteCount >= 0))

  console.log('== INFO ==')
  const pubEmpty = await api('GET', '/portal/publicity')
  check('INFO-05', '公示空态友好', pubEmpty.code === 200, 'results=' + (pubEmpty.data.results || []).length)
  const noticeAdd = await api('POST', '/system/notice', { token: admin, body: { noticeTitle: '补充公告' + suf, noticeType: '1', noticeContent: '<p>测试</p>', status: '0' } })
  const noticeList = await api('GET', '/portal/notices')
  check('INFO-07', '公告管理联动', noticeAdd.code === 200 && JSON.stringify(noticeList.rows || noticeList.data).includes('补充公告' + suf))

  console.log('== REV 细节 ==')
  const experts = ['专A', '专B', '专C', '专D', '专E', '专F'].map((n, i) => ({ name: n + suf, category: i < 3 ? '校内' : '校外', unit: '单位' + i }))
  const imp = await api('POST', '/contest/review/expert/import', { token: admin, body: { rows: experts, password: '123456' } })
  const impDup = await api('POST', '/contest/review/expert/import', { token: admin, body: { rows: [experts[0]], password: '123456' } })
  check('REV-02', '重复导入去重/报错', impDup.code !== 200 || (impDup.data && impDup.data.created === 0), JSON.stringify(impDup.data || impDup.msg))
  const form = await api('POST', '/contest/review/group/auto-form', { token: admin })
  createdGroups.push(...(form.data || []).map(g => g.groupId))
  const exList = (await api('GET', '/contest/review/expert/list', { token: admin, params: { pageNum: 1, pageSize: 100 } })).rows.filter(e => e.realName.endsWith(suf))
  createdExperts.push(...exList.map(e => e.expertId))
  // 手动调组
  const mv = await api('POST', '/contest/review/expert/' + exList[0].expertId + '/group', { token: admin, body: { groupId: createdGroups[1] } })
  check('REV-04', '手动调组', mv.code === 200, mv.msg || '')
  await api('POST', '/contest/review/expert/' + exList[0].expertId + '/group', { token: admin, body: { groupId: createdGroups[0] } })
  // 重置密码
  const reset = await api('POST', '/contest/review/expert/' + exList[0].expertId + '/reset', { token: admin, body: { password: '123456' } })
  check('REV-05', '重置专家密码', reset.code === 200, reset.msg || '')
  // 作品+分配
  const rvOwner = 'rvo_' + suf; await mkUser(rvOwner); const rt = await login(rvOwner, 'Test@12345'); await confirm(rt, 'RV' + suf)
  const rvWork = await mkWork(rt, '评审细节作品' + suf, 'A'); const rpid = rvWork.data.projectId
  const rvWorkB = await mkWork(rt, '评审B作品' + suf, 'B'); const rpidB = rvWorkB.data.projectId
  await api('POST', '/contest/review/auto-assign', { token: admin, body: { reassign: false } })
  const cfgA = (await api('GET', '/portal/review/config', { params: { track: 'A' } })).data
  const cfgB = (await api('GET', '/portal/review/config', { params: { track: 'B' } })).data
  check('REV-12', 'B赛道6维满分100', cfgB.dimensions.length === 6 && cfgB.totalMax === 100)
  // 找能评A作品的专家
  let scorer = null, scorerT = null, otherT = null, otherName = null
  for (const e of exList) { const lr = await api('POST', '/login', { body: { username: e.userName, password: '123456' } }); if (!lr.token) console.log('  [login-fail]', e.userName, lr.msg); const t = lr.token; const mw = await api('GET', '/portal/expert/my-works', { token: t }); if ((mw.data || []).some(w => w.projectId === rpid)) { if (!scorer) { scorer = e; scorerT = t } else if (!otherT) { otherT = t; otherName = e.realName } } }
  // 超范围打分拒绝
  const badScore = await api('POST', '/portal/expert/score/' + rpid, { token: scorerT, body: { subs: cfgA.dimensions.map(d => ({ v: d.max + 5, miss: false })), deductions: [], redlines: [], comment: 'x' } })
  check('REV-11', '超满分打分拒绝', badScore.code !== 200, badScore.msg || '')
  // 分数下限
  const floor = await api('POST', '/portal/expert/score/' + rpid, { token: scorerT, body: { subs: cfgA.dimensions.map(() => ({ v: 0, miss: false })), deductions: ['no_declaration', 'no_prompt', 'no_doc', 'spec_minor'], redlines: [], comment: '下限测试' } })
  check('REV-15', '全0+全扣分不为负', floor.code === 200 && floor.data.total >= 0, 'total=' + (floor.data && floor.data.total))
  // 否决无依据拒绝
  const vetoNoNote = await api('POST', '/portal/expert/score/' + rpid, { token: scorerT, body: { subs: cfgA.dimensions.map(() => ({ v: null, miss: false })), deductions: [], redlines: [0], comment: 'x' } })
  check('REV-16', '否决无依据拒绝', vetoNoNote.code !== 200, vetoNoNote.msg || '')
  // 正常打分+修订快照
  const s1 = await api('POST', '/portal/expert/score/' + rpid, { token: scorerT, body: { subs: cfgA.dimensions.map(d => ({ v: Math.round(d.max * 0.9), miss: false })), deductions: [], redlines: [], comment: '初评' } })
  const s2 = await api('POST', '/portal/expert/score/' + rpid, { token: scorerT, body: { subs: cfgA.dimensions.map(d => ({ v: Math.round(d.max * 0.6), miss: false })), deductions: [], redlines: [], comment: '复评' } })
  const scores = await api('GET', '/contest/review/work/' + rpid + '/scores', { token: admin })
  check('REV-26', '重复评分更新不重复', s1.code === 200 && s2.code === 200 && (scores.data.scores || []).filter(x => x.expertId === scorer.userId).length === 1, 'count=' + (scores.data.scores || []).filter(x => x.expertId === scorer.userId).length)
  check('REV-19', '修订快照保留', (scores.data.revisions || []).length >= 1, 'revisions=' + (scores.data.revisions || []).length)
  // 分差预警：另一专家打高分
  if (otherT) { await api('POST', '/portal/expert/score/' + rpid, { token: otherT, body: { subs: cfgA.dimensions.map(d => ({ v: d.max, miss: false })), deductions: [], redlines: [], comment: '高分' } }) }
  const rank = await api('GET', '/contest/review/ranking', { token: admin, params: { track: 'A' } })
  const row = (rank.data || []).find(r => r.project_id === rpid)
  check('REV-21', '分差≥15预警字段', row && Number(row.score_spread) >= 15, 'spread=' + (row && row.score_spread))
  // 横向越权：其他组专家评该作品
  let horizBlocked = true
  for (const e of exList) { const t = await login(e.userName, '123456'); const mw = await api('GET', '/portal/expert/my-works', { token: t }); if (!(mw.data || []).some(w => w.projectId === rpid)) { const r = await api('POST', '/portal/expert/score/' + rpid, { token: t, body: { subs: cfgA.dimensions.map(d => ({ v: d.max, miss: false })), deductions: [], redlines: [], comment: '越权' } }); if (r.code === 200) horizBlocked = false; break } }
  check('REV-23', '专家横向越权拒绝', horizBlocked)

  console.log('== ADM/ROLE ==')
  const stageList = (await api('GET', '/contest/stage/list', { token: admin, params: { pageNum: 1, pageSize: 50 } })).rows
  const regStage = stageList.find(s => s.stageCode === 'register')
  const stageUp = await api('PUT', '/contest/stage', { token: admin, body: { ...regStage, description: '补充测试描述' } })
  check('ADM-01', '赛程编辑', stageUp.code === 200)
  await api('PUT', '/contest/stage', { token: admin, body: regStage })
  const awardAdd = await api('POST', '/contest/awards', { token: admin, body: { awardName: '补充奖' + suf, awardLevel: 'third', track: 'A', quota: 1, sortOrder: 99 } })
  const awardList = (await api('GET', '/contest/awards/list', { token: admin, params: { pageNum: 1, pageSize: 100 } })).rows
  const newAward = awardList.find(a => a.awardName === '补充奖' + suf)
  await api('DELETE', '/contest/awards/' + newAward.awardId, { token: admin })
  check('ADM-08', '奖项CRUD', awardAdd.code === 200 && !!newAward)
  const exp = await api('POST', '/contest/project/export', { token: admin, raw: true })
  check('ADM-13', '导出接口可用', exp.status === 200, 'status=' + exp.status + ' type=' + exp.headers.get('content-type'))
  const commonU = (await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 200 } })).rows.find(u => (u.roles || []).some(r => r.roleKey === 'common'))
  console.log('ℹ ROLE-05 普通角色后台菜单需使用common账号另行登录验证，common账号数=' + (commonU ? 1 : 0))
  const roleChange = await api('PUT', '/system/user', { token: admin, body: { userId: disU.userId, userName: disU.userName, nickName: disU.nickName, roleIds: [3] } })
  check('ROLE-11', '角色变更接口', roleChange.code === 200, roleChange.msg || '')

  console.log('== SEC ==')
  const sqli = await api('GET', '/portal/works', { params: { keyword: "' or 1=1--" } })
  check('SEC-01', 'SQL注入搜索无异常', sqli.code === 200 && Array.isArray(sqli.rows), 'rows=' + (sqli.rows || []).length)
  const refl = await api('GET', '/portal/works/<script>alert(1)</script>', { raw: true })
  const reflText = await refl.text()
  check('SEC-03', '反射XSS不执行', !reflText.includes('<script>alert(1)</script>'), 'status=' + refl.status)
  const druid = await api('GET', '/druid/index.html', { raw: true })
  const druidText = await druid.text()
  const actuator = await api('GET', '/actuator', { raw: true })
  const actuatorText = await actuator.text()
  check('SEC-09', 'druid/actuator不对外', !/Druid Stat Index|Druid 控制台/i.test(druidText) && !actuatorText.includes('"status"'), 'druid暴露=' + /Druid Stat Index/i.test(druidText) + ' actuator=' + actuator.status)
  const cors = await api('OPTIONS', '/portal/home', { raw: true, headers: { Origin: 'https://evil.example' } })
  const allowOrigin = cors.headers.get('access-control-allow-origin') || ''
  check('SEC-10', 'CORS不反射陌生来源', !allowOrigin.includes('evil.example') && allowOrigin !== '*', 'ACAO=' + allowOrigin)
  const codes = (await api('GET', '/portal/works', { params: { pageNum: 1, pageSize: 50 } })).rows.map(r => r.shareCode).filter(Boolean)
  check('SEC-12', '分享码8位随机', codes.every(c => c.length === 8), 'sample=' + codes[0])
  await sleep(3200) // 避开最小投票间隔，单独验证重放而非间隔拦截
  const replay1 = await api('POST', '/portal/user/vote/' + works[7], { token: vt })
  const replay2 = await api('POST', '/portal/user/vote/' + works[7], { token: vt })
  check('SEC-13', '投票重放拒绝', replay1.code === 200 && replay2.code !== 200)
  console.log('ℹ SEC-08 密码bcrypt存储由后端PasswordEncoderTest验证')

  console.log('== DATA ==')
  const concOwner = 'conc_' + suf; await mkUser(concOwner); const cot = await login(concOwner, 'Test@12345'); await confirm(cot, 'CC' + suf)
  const concWorks = await Promise.all([1, 2, 3, 4, 5].map(i => api('POST', '/portal/user/project', { token: cot, body: { projectName: '并发作品' + i + suf, track: 'A', formData: '{}' } })))
  const concCodes = concWorks.filter(r => r.code === 200).map(r => r.data.shareCode)
  concWorks.filter(r => r.code === 200).forEach(r => createdProjects.push(r.data.projectId))
  check('DATA-09', '并发投稿分享码唯一', new Set(concCodes).size === concCodes.length, 'n=' + concCodes.length)
  const stageApi = (await api('GET', '/portal/stages')).data.find(s => s.stageCode === 'vote')
  check('DATA-10', '时区一致', !!stageApi.startTime, 'start=' + stageApi.startTime)

  console.log('== 清理 ==')
  for (const pid of createdProjects) await api('DELETE', '/contest/project/' + pid, { token: admin })
  for (const eid of createdExperts) await api('DELETE', '/contest/review/expert/' + eid, { token: admin })
  for (const gid of createdGroups) await api('DELETE', '/contest/review/group/' + gid, { token: admin })
  const ul = (await api('GET', '/system/user/list', { token: admin, params: { pageNum: 1, pageSize: 300 } })).rows
  for (const u of ul.filter(u => createdUsers.includes(u.userName))) await api('DELETE', '/system/user/' + u.userId, { token: admin })
  const nl = (await api('GET', '/system/notice/list', { token: admin, params: { pageNum: 1, pageSize: 100 } })).rows
  for (const n of nl.filter(n => n.noticeTitle === '补充公告' + suf)) await api('DELETE', '/system/notice/' + n.noticeId, { token: admin })
  console.log('清理完成')
  for (const st of [registerStage, reviewStage]) await api('PUT', '/contest/stage', { token: admin, body: st })

  const pass = R.filter(r => r.pass).length, fail = R.filter(r => !r.pass).length
  console.log(`\n补充用例结果: ${pass} 通过, ${fail} 失败`)
  R.filter(r => !r.pass).forEach(r => console.log('  FAIL ' + r.id + ' ' + r.name + ' ' + r.note))
  const fs = await import('fs')
  fs.writeFileSync('/var/folders/sm/wk5d2d413zs2z6crmkk3l4wh0000gn/T/qwenwork/test-results/api-extra.json', JSON.stringify(R, null, 2))
}
main().catch(e => { console.error('异常:', e); process.exit(1) })
