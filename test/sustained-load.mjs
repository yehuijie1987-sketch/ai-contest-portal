// 口径B：持续在线混合负载逐级爬坡
// 模拟 N 个用户「同时在线持续浏览」：每个并发worker在持续时间内循环混合拉取公开页面，
// 逐级提升并发数（100→200→500→800→1000），测每级吞吐(req/s)、延迟分位、错误率。
const BASE = process.argv[2] || 'http://localhost:8080'
const LEVELS = (process.argv[3] || '100,200,500,800,1000').split(',').map(Number)
const DURATION = Number(process.argv[4] || 6000) // 每级持续毫秒
const PATHS = ['/portal/home', '/portal/works?pageNum=1&pageSize=12', '/portal/ranking?topN=50', '/portal/stages', '/portal/podcast', '/portal/awards']

function pct(arr, q) { if (!arr.length) return 0; const s = [...arr].sort((a, b) => a - b); return s[Math.min(s.length - 1, Math.floor(q * s.length))] }

async function runLevel(C, dur) {
  const lat = []; let errors = 0, total = 0
  const deadline = Date.now() + dur
  const workers = Array.from({ length: C }, async (_, w) => {
    let i = 0
    while (Date.now() < deadline) {
      const path = PATHS[(w + i) % PATHS.length]; i++
      const t0 = performance.now()
      try {
        const r = await fetch(BASE + path)
        const j = await r.json()
        if (j.code !== 200) errors++
      } catch { errors++ }
      lat.push(performance.now() - t0); total++
    }
  })
  const start = Date.now()
  await Promise.all(workers)
  const elapsed = (Date.now() - start) / 1000
  return { C, total, errors, errRate: (100 * errors / total).toFixed(2), rps: Math.round(total / elapsed), p50: Math.round(pct(lat, .5)), p95: Math.round(pct(lat, .95)), p99: Math.round(pct(lat, .99)), max: Math.round(pct(lat, 1)) }
}

console.log('口径B · 持续在线混合拉取逐级爬坡（每级持续 ' + DURATION + 'ms）')
console.log('并发\t请求数\t错误率%\t吞吐req/s\tp50ms\tp95ms\tp99ms\tmax ms')
const results = []
for (const C of LEVELS) {
  const r = await runLevel(C, DURATION)
  results.push(r)
  console.log(`${r.C}\t${r.total}\t${r.errRate}\t${r.rps}\t${r.p50}\t${r.p95}\t${r.p99}\t${r.max}`)
}
const bad = results.filter(r => Number(r.errRate) > 1)
console.log('\n结论：' + (bad.length ? '以下并发级错误率>1%: ' + bad.map(r => r.C).join(',') : '各级错误率≤1%，持续在线负载稳定'))
const maxOk = [...results].reverse().find(r => Number(r.errRate) <= 1 && r.p95 < 1000)
console.log('建议可持续承载并发（错误≤1% 且 p95<1s）：约 ' + (maxOk ? maxOk.C : '—') + ' 在线')
process.exit(bad.length ? 1 : 0)