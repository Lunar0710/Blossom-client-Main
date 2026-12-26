// Brings the launcher preview on the website up to date with this source: node dev/refresh-preview.mjs
// 1. builds the clickable launcher (demo.mjs), 2. photographs its start page as blossom/launcher.webp,
// the picture that stands there until the clickable one has loaded. Fails loudly if the page doesn't come up.
import { spawnSync } from 'child_process'
import fs from 'fs'
import os from 'os'
import path from 'path'
import { createRequire } from 'module'
import { fileURLToPath } from 'url'

const here = path.dirname(fileURLToPath(import.meta.url)), web = path.join(here, '../../website/blossom')
await import('./demo.mjs')

const shot = path.join(os.tmpdir(), 'blossom-preview.cjs'), out = path.join(web, 'launcher.webp')
fs.writeFileSync(shot, `
const { app, BrowserWindow } = require('electron'), fs = require('fs'), http = require('http'), path = require('path')
const [web, out] = process.argv.slice(-2)
const TYPE = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.svg': 'image/svg+xml', '.webp': 'image/webp', '.png': 'image/png', '.woff2': 'font/woff2' }
app.setPath('userData', path.join(app.getPath('temp'), 'blossom-preview'))
app.commandLine.appendSwitch('force-device-scale-factor', '1.5')
app.whenReady().then(async () => {
  const srv = http.createServer((q, s) => { const f = path.join(web, 'launcher', path.normalize(decodeURIComponent(q.url.split('?')[0])))
    fs.readFile(f.endsWith(path.sep) ? f + 'index.html' : f, (e, d) => { s.writeHead(e ? 404 : 200, { 'content-type': TYPE[path.extname(f)] ?? 'text/html' }); s.end(d) }) })
  await new Promise(r => srv.listen(0, '127.0.0.1', r))
  const w = new BrowserWindow({ width: 1180, height: 740, show: false, frame: false, useContentSize: true, webPreferences: { offscreen: true } })
  await w.loadURL('http://127.0.0.1:' + srv.address().port + '/index.html#/dashboard')
  await new Promise(r => setTimeout(r, 6000))
  const ok = await w.webContents.executeJavaScript('document.body.innerText.includes("Spielen")')
  const png = (await w.webContents.capturePage()).toDataURL()
  const webp = await w.webContents.executeJavaScript('new Promise(r => { const i = new Image(); i.onload = () => { const c = document.createElement("canvas"); c.width = i.width; c.height = i.height; c.getContext("2d").drawImage(i, 0, 0); r(c.toDataURL("image/webp", .9)) }; i.src = ' + JSON.stringify(png) + ' })')
  if (ok && webp.length > 20000) fs.writeFileSync(out, Buffer.from(webp.split(',')[1], 'base64'))
  app.exit(ok && webp.length > 20000 ? 0 : 1)
})`)
const electron = createRequire(import.meta.url)('electron')
const run = spawnSync(electron, [shot, web, out], { stdio: 'inherit', timeout: 60000 })
fs.rmSync(shot, { force: true })
if (run.status !== 0) { console.error('Vorschau: Bild vom Launcher ist nicht gelungen'); process.exit(1) }
console.log('Vorschau aktuell:', JSON.parse(fs.readFileSync(path.join(here, '../package.json'), 'utf8')).version)
