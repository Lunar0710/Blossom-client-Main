// node scripts/check-packed.cjs <app folder>: every module the packed main process loads is really there.
const fs = require('fs'), path = require('path'), { builtinModules, createRequire } = require('module')
const app = path.resolve(process.argv[2]), seen = new Set(), missing = []
const inside = f => !path.relative(app, f).startsWith('..')
function visit(file) {
  if (seen.has(file)) return
  seen.add(file)
  if (!/\.[cm]?js$/.test(file)) return
  const need = createRequire(file), text = fs.readFileSync(file, 'utf8')
  for (const [, a, b] of text.matchAll(/\brequire\(\s*["']([^"'\n]+)["']\s*\)|^\s*(?:import|export)\b[^;'"\n]*["']([^"'\n]+)["']/gm)) {
    const name = a ?? b
    if (name === 'electron' || name.startsWith('node:') || builtinModules.includes(name.split('/')[0])) continue
    let to = null
    try { to = need.resolve(name) } catch {}
    // Found in the source tree beside it doesn't count.
    if (to && inside(to)) visit(to)
    else missing.push(`${name}  <-  ${path.relative(app, file)}`)
  }
}
const walk = d => fs.readdirSync(d, { withFileTypes: true }).forEach(e => e.isDirectory() ? walk(path.join(d, e.name)) : visit(path.join(d, e.name)))
walk(path.join(app, 'dist/main'))
const optional = ['encoding', 'bufferutil', 'utf-8-validate', 'supports-color']
const own = missing.filter(m => !optional.includes(m.split(' ')[0])), rest = missing.filter(m => !own.includes(m))
console.log(`${seen.size} files${rest.length ? '; optional in packages: ' + rest.join(', ') : ''}`)
if (own.length) { console.error('MISSING: ' + own.join('\n')); process.exit(1) }
