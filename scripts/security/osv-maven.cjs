const fs = require('fs')

const treePath = process.argv[2]
if (!treePath || !fs.existsSync(treePath)) {
  console.error('用法: node scripts/security/osv-maven.cjs <maven-tree.txt>')
  process.exit(2)
}
const outputPath = process.argv[3] || 'target/osv-maven-report.json'
const packages = new Map()
for (const line of fs.readFileSync(treePath, 'utf8').split(/\r?\n/)) {
  const match = line.match(/([A-Za-z0-9_.-]+):([A-Za-z0-9_.-]+):([A-Za-z0-9_.-]+):([A-Za-z0-9_.-]+):(compile|runtime|provided|test|system)\b/)
  if (match && !match[1].startsWith('com.ruoyi')) {
    packages.set(`${match[1]}:${match[2]}:${match[4]}`, {
      name: `${match[1]}:${match[2]}`,
      version: match[4]
    })
  }
}

async function request(url, options) {
  const response = await fetch(url, { ...options, signal: AbortSignal.timeout(45000) })
  if (!response.ok) throw new Error(`OSV HTTP ${response.status}`)
  return response.json()
}

async function main() {
  const list = [...packages.values()]
  const matches = []
  for (let i = 0; i < list.length; i += 100) {
    const batch = list.slice(i, i + 100)
    const response = await request('https://api.osv.dev/v1/querybatch', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        queries: batch.map(item => ({
          package: { ecosystem: 'Maven', name: item.name },
          version: item.version
        }))
      })
    })
    response.results.forEach((result, index) => {
      if (result.vulns && result.vulns.length) {
        matches.push({ ...batch[index], ids: result.vulns.map(v => v.id) })
      }
    })
  }

  const ids = [...new Set(matches.flatMap(item => item.ids))]
  const details = new Map()
  for (const id of ids) {
    const detail = await request(`https://api.osv.dev/v1/vulns/${encodeURIComponent(id)}`)
    details.set(id, detail)
  }

  const vulnerabilities = matches.flatMap(item => item.ids.map(id => {
    const detail = details.get(id)
    return {
      package: item.name,
      version: item.version,
      id,
      aliases: detail.aliases || [],
      severity: detail.database_specific?.severity || 'UNKNOWN',
      summary: detail.summary
    }
  }))
  const report = {
    packageCount: list.length,
    vulnerabilityCount: vulnerabilities.length,
    criticalHighCount: vulnerabilities.filter(v => ['CRITICAL', 'HIGH'].includes(v.severity)).length,
    vulnerabilities
  }
  fs.mkdirSync(require('path').dirname(outputPath), { recursive: true })
  fs.writeFileSync(outputPath, JSON.stringify(report, null, 2))
  console.log(JSON.stringify({ packageCount: report.packageCount, vulnerabilityCount: report.vulnerabilityCount, criticalHighCount: report.criticalHighCount, outputPath }))
  for (const item of vulnerabilities.filter(v => ['CRITICAL', 'HIGH'].includes(v.severity))) {
    console.error(`${item.severity} ${item.package}@${item.version} ${item.id} ${item.aliases.join(',')}`)
  }
  if (report.criticalHighCount > 0) process.exit(1)
}

main().catch(error => {
  console.error(error)
  process.exit(2)
})
