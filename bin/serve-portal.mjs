// 本地门户预览：静态服务 ruoyi-ui/dist + 将 /prod-api 代理到后端 8080
// 用法: node bin/serve-portal.mjs [port]
import http from 'node:http'
import { readFile, stat } from 'node:fs/promises'
import { extname, join, normalize } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = join(fileURLToPath(new URL('.', import.meta.url)), '..', 'ruoyi-ui', 'dist')
const PORT = Number(process.argv[2] || 8090)
const BACKEND = 'http://localhost:8080'
const MIME = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.css': 'text/css', '.json': 'application/json', '.png': 'image/png', '.jpg': 'image/jpeg', '.svg': 'image/svg+xml', '.ico': 'image/x-icon', '.woff': 'font/woff', '.woff2': 'font/woff2', '.ttf': 'font/ttf', '.gif': 'image/gif', '.map': 'application/json' }

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, 'http://x')
  // 代理后端 API
  if (url.pathname.startsWith('/prod-api')) {
    const target = BACKEND + url.pathname.replace(/^\/prod-api/, '') + url.search
    try {
      const headers = { ...req.headers, host: 'localhost:8080' }
      delete headers['accept-encoding']
      const upstream = await fetch(target, { method: req.method, headers, body: ['GET', 'HEAD'].includes(req.method) ? undefined : req, duplex: 'half' })
      res.writeHead(upstream.status, Object.fromEntries(upstream.headers))
      const buf = Buffer.from(await upstream.arrayBuffer())
      res.end(buf)
    } catch (e) {
      res.writeHead(502, { 'Content-Type': 'application/json' }); res.end(JSON.stringify({ code: 502, msg: '后端不可达: ' + e.message }))
    }
    return
  }
  // 静态文件
  let path = normalize(url.pathname).replace(/^(\.\.[\/\\])+/, '')
  let file = join(ROOT, path)
  try {
    const st = await stat(file)
    if (st.isDirectory()) file = join(file, 'index.html')
  } catch {
    file = join(ROOT, 'index.html') // SPA 回退
  }
  try {
    const data = await readFile(file)
    res.writeHead(200, { 'Content-Type': MIME[extname(file)] || 'application/octet-stream' })
    res.end(data)
  } catch {
    res.writeHead(404); res.end('Not Found')
  }
})
server.listen(PORT, () => console.log(`门户预览: http://localhost:${PORT}  (API 代理 -> ${BACKEND})`))