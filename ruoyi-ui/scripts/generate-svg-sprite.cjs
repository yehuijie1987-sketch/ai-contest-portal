const fs = require('fs')
const path = require('path')
const { XMLValidator } = require('fast-xml-parser')

const svgDir = path.join(__dirname, '..', 'src', 'assets', 'icons', 'svg')
const output = path.join(__dirname, '..', 'src', 'assets', 'icons', 'sprite.js')
const symbols = fs.readdirSync(svgDir).filter(file => file.endsWith('.svg')).sort().map(file => {
  const source = fs.readFileSync(path.join(svgDir, file), 'utf8')
  const match = source.match(/<svg\b([^>]*)>([\s\S]*?)<\/svg>/i)
  if (!match || /<script\b|\son[a-z]+\s*=/i.test(source)) {
    throw new Error(`SVG 内容不安全或格式无效: ${file}`)
  }
  const validation = XMLValidator.validate(source)
  if (validation !== true) {
    throw new Error(`SVG XML 格式无效: ${file}: ${validation.err.msg}`)
  }
  const viewBox = (match[1].match(/viewBox\s*=\s*["']([^"']+)["']/i) || [])[1] || '0 0 1024 1024'
  return `<symbol id="icon-${path.basename(file, '.svg')}" viewBox="${viewBox}">${match[2]}</symbol>`
})
const sprite = `<svg xmlns="http://www.w3.org/2000/svg">${symbols.join('')}</svg>`
fs.writeFileSync(output, `// 由 scripts/generate-svg-sprite.cjs 生成，请勿手工编辑\nexport default ${JSON.stringify(sprite)}\n`)
console.log(`已生成 ${symbols.length} 个 SVG 图标`)
