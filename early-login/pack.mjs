// node pack.mjs <installer.exe> <nsis.exe> <latest.yml> <rust.zip>: cuts them into parts for Cloudflare, then npx wrangler deploy.
// The first is the small download on the website, the second what it and the launcher's updater install, the last what RustGame.ts loads.
import fs from 'fs'
import path from 'path'
import crypto from 'crypto'
const [setup, update, yml, rust] = process.argv.slice(2), STEP = 20 * 1024 * 1024
const here = name => new URL('files/' + name, import.meta.url), data = fs.readFileSync(update), text = fs.readFileSync(yml, 'utf8')
if (!text.includes(crypto.createHash('sha512').update(data).digest('base64')) || !text.includes(path.basename(update))) throw new Error('latest.yml belongs to another file')
fs.rmSync(here(''), { recursive: true, force: true }); fs.mkdirSync(here(''))
for (const [file, info, prefix] of [[setup, 'info.json', 'part'], [update, 'update.json', 'up'], [rust, 'rust.json', 'rs']]) {
  const all = fs.readFileSync(file), parts = Math.ceil(all.length / STEP)
  for (let i = 0; i < parts; i++) fs.writeFileSync(here(prefix + i), all.subarray(i * STEP, (i + 1) * STEP))
  fs.writeFileSync(here(info), JSON.stringify({ name: path.basename(file), size: all.length, parts, sha256: crypto.createHash('sha256').update(all).digest('hex') }))
  console.log(path.basename(file), parts, 'parts')
}
fs.copyFileSync(yml, here('latest.yml'))
// What the bot posts about it; the text is written by hand for every version.
const news = JSON.parse(fs.readFileSync(new URL('news.json', import.meta.url), 'utf8'))
if (!text.includes(`version: ${news.version}\n`) && !text.includes(`version: ${news.version}\r`)) throw new Error('news.json is about another version')
fs.writeFileSync(here('news.json'), JSON.stringify({ ...news, date: Date.now() }))
