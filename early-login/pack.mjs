// node pack.mjs <installer.exe>: cuts it into parts for Cloudflare, then npx wrangler deploy
import fs from 'fs'
import path from 'path'
const file = process.argv[2], data = fs.readFileSync(file), STEP = 20 * 1024 * 1024
fs.rmSync(new URL('files', import.meta.url), { recursive: true, force: true }); fs.mkdirSync(new URL('files', import.meta.url))
const parts = Math.ceil(data.length / STEP)
for (let i = 0; i < parts; i++) fs.writeFileSync(new URL('files/part' + i, import.meta.url), data.subarray(i * STEP, (i + 1) * STEP))
fs.writeFileSync(new URL('files/info.json', import.meta.url), JSON.stringify({ name: path.basename(file), size: data.length, parts }))
console.log(parts, 'parts')
