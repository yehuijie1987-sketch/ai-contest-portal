const fs = require('fs')
const path = require('path')

const { chromium, firefox, webkit } = require(process.env.PLAYWRIGHT_MODULE || 'playwright')
const engine = process.argv[2] || 'chromium'
const type = { chromium, firefox, webkit }[engine]
if (!type) throw new Error(`不支持的浏览器: ${engine}`)
const base = (process.env.PORTAL_URL || 'http://127.0.0.1:29479').replace(/\/$/, '')
const output = process.env.BROWSER_EVIDENCE_DIR || path.join('target', 'browser-matrix', engine)
const routes = ['/portal/home', '/portal/works', '/portal/vote', '/portal/progress', '/portal/podcast', '/portal/result', '/login']
const viewports = [
  { name: 'desktop', width: 1440, height: 900, isMobile: false, hasTouch: false },
  { name: 'mobile-390', width: 390, height: 844, isMobile: true, hasTouch: true }
]
const results = []

;(async () => {
  fs.mkdirSync(output, { recursive: true })
  const browser = await type.launch({
    headless: true,
    ...(process.env.CHROMIUM_EXECUTABLE_PATH && engine === 'chromium' ? { executablePath: process.env.CHROMIUM_EXECUTABLE_PATH } : {})
  })
  for (const viewport of viewports) {
    const context = await browser.newContext({
      viewport: { width: viewport.width, height: viewport.height },
      isMobile: viewport.isMobile,
      hasTouch: viewport.hasTouch,
      deviceScaleFactor: 1
    })
    for (const route of routes) {
      const page = await context.newPage()
      const record = { engine, viewport: viewport.name, route, consoleErrors: [], pageErrors: [], failedRequests: [], httpErrors: [] }
      page.on('console', message => { if (message.type() === 'error') record.consoleErrors.push(message.text()) })
      page.on('pageerror', error => record.pageErrors.push(error.message))
      page.on('requestfailed', request => record.failedRequests.push({ url: request.url(), error: request.failure()?.errorText }))
      page.on('response', response => { if (response.status() >= 400) record.httpErrors.push({ url: response.url(), status: response.status() }) })
      try {
        const response = await page.goto(base + route, { waitUntil: 'domcontentloaded', timeout: 30000 })
        record.httpStatus = response ? response.status() : null
        await page.waitForTimeout(1500)
        record.metrics = await page.evaluate(() => {
          const navigation = performance.getEntriesByType('navigation')[0]
          return {
            title: document.title,
            failedImages: [...document.images].filter(image => image.complete && image.naturalWidth === 0).map(image => image.src),
            horizontalOverflow: document.documentElement.scrollWidth > innerWidth,
            documentWidth: document.documentElement.scrollWidth,
            viewportWidth: innerWidth,
            loadMs: navigation ? Math.round(navigation.loadEventEnd) : null,
            domContentLoadedMs: navigation ? Math.round(navigation.domContentLoadedEventEnd) : null
          }
        })
        record.screenshot = path.join(output, `${viewport.name}-${route.replace(/\//g, '_') || '_home'}.png`)
        await page.screenshot({ path: record.screenshot, fullPage: true })
      } catch (error) {
        record.fatal = error.message
      }
      record.pass = !record.fatal && !record.consoleErrors.length && !record.pageErrors.length &&
        !record.failedRequests.length && !record.httpErrors.length && record.httpStatus === 200 &&
        record.metrics && !record.metrics.horizontalOverflow && record.metrics.failedImages.length === 0
      results.push(record)
      await page.close()
    }
    await context.close()
  }
  await browser.close()
  const report = { base, engine, version: browser.version(), results }
  fs.writeFileSync(path.join(output, 'results.json'), JSON.stringify(report, null, 2))
  console.log(JSON.stringify({ engine, version: report.version, total: results.length, passed: results.filter(r => r.pass).length, failed: results.filter(r => !r.pass).map(r => ({ viewport: r.viewport, route: r.route, errors: [...r.consoleErrors, ...r.pageErrors, ...r.failedRequests.map(x => x.url)] })) }, null, 2))
  if (results.some(r => !r.pass)) process.exit(1)
})().catch(error => {
  console.error(error)
  process.exit(2)
})
