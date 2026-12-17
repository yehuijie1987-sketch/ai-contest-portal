// 负载均衡就绪验收：健康检查、共享令牌、共享缓存、优雅摘流与恢复
import { execSync } from 'node:child_process'
const ARGS = process.argv.slice(2).filter(a => !a.startsWith('--'))
const A = ARGS[0] || 'http://localhost:8080'
const B = ARGS[1] || 'http://localhost:8081'
const AFTER = process.argv.includes('--after')
let passed = 0, failed = 0
function ok(name, cond, extra = '') { if (cond) { passed++; console.log('  ✓ ' + name) } else { failed++; console.log('  ✗ ' + name + ' ' + extra) } }
async function api(base, method, path, { token, body } = {}) {
  const r = await fetch(base + path, { method, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }, body: body ? JSON.stringify(body) : undefined })
  const j = await r.json().catch(() => ({})); return { httpStatus: r.status, ...j }
}
const login = async (base, u, p) => (await api(base, 'POST', '/login', { body: { username: u, password: p } })).token
const sleep = ms => new Promise(r => setTimeout(r, ms))

async function main() {
  const admin = await login(A, 'admin', process.env.ADMIN_PWD || 'Contest@2026#Admin')
  const readyA = await api(A, 'GET', '/healthz/ready')
  const readyB = await api(B, 'GET', '/healthz/ready')
  if (AFTER) {
    ok('实例恢复后就绪检查通过', readyB.httpStatus === 200 && readyB.status === 'UP' && readyB.checks?.database === 'UP' && readyB.checks?.redis === 'UP', JSON.stringify(readyB))
    const cross = await api(B, 'GET', '/contest/stage/list', { token: admin })
    ok('恢复后的实例仍接受另一实例签发的登录令牌', cross.code === 200, JSON.stringify(cross))
    console.log(`结果: ${passed} 通过, ${failed} 失败`); process.exit(failed ? 1 : 0)
  }

  ok('实例A存活与就绪检查通过', readyA.httpStatus === 200 && readyA.checks?.database === 'UP' && readyA.checks?.redis === 'UP', JSON.stringify(readyA))
  ok('实例B存活与就绪检查通过', readyB.httpStatus === 200 && readyB.checks?.database === 'UP' && readyB.checks?.redis === 'UP', JSON.stringify(readyB))
  ok('两个实例具有独立实例标识', readyA.instance !== readyB.instance, `${readyA.instance}/${readyB.instance}`)
  const cross = await api(B, 'GET', '/contest/stage/list', { token: admin })
  ok('实例A签发的登录令牌可在实例B使用', cross.code === 200, JSON.stringify(cross))

  const stages = (await api(A, 'GET', '/contest/stage/list', { token: admin })).rows
  const vote = stages.find(s => s.stageCode === 'vote')
  const originalName = vote.stageName
  const changedName = '双实例缓存验证' + Date.now().toString(36)
  try {
    const changed = await api(A, 'PUT', '/contest/stage', { token: admin, body: { ...vote, stageName: changedName } })
    ok('实例A修改赛程成功', changed.code === 200, changed.msg || '')
    const publicB = await api(B, 'GET', '/portal/stages')
    const seen = (publicB.data || []).find(s => s.stageCode === 'vote')
    ok('实例B立即可见最新赛程（共享缓存失效）', seen?.stageName === changedName, JSON.stringify(seen))
  } finally {
    await api(A, 'PUT', '/contest/stage', { token: admin, body: { ...vote, stageName: originalName } })
  }

  console.log('== 停止实例B，验证摘流且实例A不受影响 ==')
  const pid = execSync('pgrep -f "java.*server.port=8081"', { encoding: 'utf8' }).trim().split('\n')[0]
  execSync(`kill -TERM ${pid}`)
  let down = false
  for (let i = 0; i < 50; i++) {
    try {
      const r = await api(B, 'GET', '/healthz/ready')
      if (r.httpStatus === 503 || r.status === 'DOWN') { down = true; break }
    } catch { down = true; break }
    await sleep(100)
  }
  ok('实例B停止后不再接受新流量', down)
  const stillA = await api(A, 'GET', '/healthz/ready')
  ok('实例B停止不影响实例A就绪', stillA.httpStatus === 200 && stillA.checks?.database === 'UP', JSON.stringify(stillA))
  console.log(`结果: ${passed} 通过, ${failed} 失败`)
  process.exit(failed ? 1 : 0)
}
main().catch(e => { console.error(e); process.exit(1) })
