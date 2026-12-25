// How long resource packs take to load, with and without the mods that promise to
// speed it up. Makes two packs (normal.zip: every block and item texture at 64x;
// server.zip: 40000 small files, like the packs of big servers), starts the main
// menu with them and prints the times PackBench logged.
// CRYSTAL_BENCH_MODS: Modrinth slugs, comma separated; "pack" is the performance pack.
const path = require('path')
const fs = require('fs')
const os = require('os')
const zlib = require('zlib')
const { execFileSync } = require('child_process')
const Module = require('module')

const launcherRoot = path.resolve(__dirname, '..')
const originalLoad = Module._load
Module._load = function (request, ...rest) {
  if (request === 'electron') {
    return {
      app: { isPackaged: false, getAppPath: () => launcherRoot, getVersion: () => 'smoke', getPath: () => os.tmpdir() },
      dialog: {}, BrowserWindow: { getFocusedWindow: () => null }, shell: {}, nativeImage: {},
    }
  }
  return originalLoad.call(this, request, ...rest)
}
const VERSION = process.env.CRYSTAL_SMOKE_VERSION || '1.21.11'
const dataRoot = process.env.CRYSTAL_SMOKE_ROOT || fs.mkdtempSync(path.join(os.tmpdir(), 'crystal-packs-'))
require(path.join(launcherRoot, 'dist/main/paths.js')).setCrystalRoot(dataRoot)
const Store = require(path.join(launcherRoot, 'node_modules/electron-store'))
const { MinecraftManager } = require(path.join(launcherRoot, 'dist/main/minecraft/MinecraftManager.js'))
const { ModrinthService } = require(path.join(launcherRoot, 'dist/main/minecraft/ModrinthService.js'))
const { prepareOptions } = require('./smoke-common.cjs')

const crcTable = Array.from({ length: 256 }, (_, n) => { for (let k = 0; k < 8; k++) n = n & 1 ? 0xedb88320 ^ (n >>> 1) : n >>> 1; return n >>> 0 })
const crc = b => { let c = 0xffffffff; for (const x of b) c = crcTable[(c ^ x) & 255] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0 }
/** A square PNG with soft noise, so it neither compresses to nothing nor stays raw. */
function png(size, seed) {
  const raw = Buffer.alloc((size * 4 + 1) * size)
  for (let y = 0, s = seed; y < size; y++) for (let x = 0; x < size; x++) {
    s = (s * 1103515245 + 12345) & 0x7fffffff
    const o = y * (size * 4 + 1) + 1 + x * 4
    raw[o] = (seed * 7 + (s >> 16) % 24) & 255; raw[o + 1] = (seed * 13 + (s >> 18) % 24) & 255; raw[o + 2] = (seed * 29) & 255; raw[o + 3] = 255
  }
  const chunk = (type, data) => { const body = Buffer.concat([Buffer.from(type), data]), out = Buffer.alloc(body.length + 8); out.writeUInt32BE(data.length); body.copy(out, 4); out.writeUInt32BE(crc(body), body.length + 4); return out }
  const head = Buffer.alloc(13); head.writeUInt32BE(size, 0); head.writeUInt32BE(size, 4); head[8] = 8; head[9] = 6
  return Buffer.concat([Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]), chunk('IHDR', head), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))])
}

function makePacks(clientJar, target) {
  fs.mkdirSync(target, { recursive: true })
  const meta = JSON.stringify({ pack: { description: 'bench', pack_format: 75, min_format: 1, max_format: 999, supported_formats: [1, 999] } })
  const build = (name, files) => {
    const dir = path.join(dataRoot, 'pack-' + name)
    fs.mkdirSync(dir, { recursive: true }); fs.writeFileSync(path.join(dir, 'pack.mcmeta'), meta)
    for (const [file, data] of files) { const p = path.join(dir, file); fs.mkdirSync(path.dirname(p), { recursive: true }); fs.writeFileSync(p, data) }
    execFileSync('zip', ['-qr', path.join(target, name + '.zip'), '.'], { cwd: dir })
  }
  const names = execFileSync('unzip', ['-Z1', clientJar], { encoding: 'utf8', maxBuffer: 1 << 28 }).split('\n')
    .filter(n => /^assets\/minecraft\/textures\/(block|item)\/.+\.png$/.test(n))
  const animated = new Set(execFileSync('unzip', ['-Z1', clientJar, '*.mcmeta'], { encoding: 'utf8', maxBuffer: 1 << 28 }).split('\n').map(n => n.replace(/\.mcmeta$/, '')))
  build('normal', names.filter(n => !animated.has(n)).map((n, i) => [n, png(64, i + 1)]))
  const small = png(16, 5)
  build('server', Array.from({ length: 20000 }, (_, i) => [
    [`assets/bench/textures/item/d${i % 200}/t${i}.png`, small],
    [`assets/bench/models/item/d${i % 200}/t${i}.json`, JSON.stringify({ parent: 'minecraft:item/generated', textures: { layer0: `bench:item/d${i % 200}/t${i}` } })],
  ]).flat())
  console.log(`packs: ${names.length} vanilla names, sizes`, fs.readdirSync(target).map(f => `${f} ${(fs.statSync(path.join(target, f)).size / 1e6).toFixed(1)} MB`).join(', '))
}

;(async () => {
  const gameDir = path.join(dataRoot, 'instances', 'packs')
  prepareOptions(gameDir)
  const meta = await (await fetch('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json')).json()
  const info = await (await fetch(meta.versions.find(v => v.id === VERSION).url)).json()
  const jar = path.join(dataRoot, 'client.jar')
  fs.writeFileSync(jar, Buffer.from(await (await fetch(info.downloads.client.url)).arrayBuffer()))
  makePacks(jar, path.join(gameDir, 'resourcepacks'))

  const modrinth = new ModrinthService()
  for (const slug of (process.env.CRYSTAL_BENCH_MODS || '').split(',').filter(Boolean)) {
    const r = slug === 'pack' ? await modrinth.installPerformancePack('packs', VERSION) : await modrinth.install('packs', slug, VERSION, 'fabric')
    console.log(slug, JSON.stringify(r))
    if (r.success === false || r.failed?.length) throw new Error(`${slug} not installed`)
  }
  let pid = null
  const profile = { username: 'BlossomTester', uuid: '00196142-0019-3019-8001-00196142c1a5', accessToken: 'offline', type: 'offline' }
  const ok = await new MinecraftManager(new Store({ cwd: dataRoot, name: 'smoke-store' })).launch({
    version: VERSION, instanceId: 'packs', gameDir, username: profile.username, profile, maxRam: 4096, loader: 'fabric', injectCrystal: true,
    extraJvmArgs: ['-Dcrystal.smoke.screenshot=packs.png', '-Dcrystal.smoke.menu=1', '-Dcrystal.smoke.packs=normal.zip,server.zip'],
  }, (event, data) => { if (event === 'launch:started') pid = data.pid; else if (event === 'launch:error') console.log(String(data).slice(0, 2000)) })
  if (!ok) throw new Error('launch failed')
  const logPath = path.join(gameDir, 'crystal-launch.log')
  const read = () => fs.existsSync(logPath) ? fs.readFileSync(logPath, 'utf8') : ''
  for (const end = Date.now() + 15 * 60000; Date.now() < end && !/CRYSTAL_SMOKE_WORLD_DONE|Crash report saved/.test(read());) await new Promise(r => setTimeout(r, 2000))
  if (pid) { try { process.kill(pid) } catch {} }
  const text = read(), times = {}
  for (const m of text.matchAll(/Pack bench (\S+)\.zip (\d+) ms selected=(\w+) error=(.*)/g)) { (times[m[1]] ??= []).push(Number(m[2])); if (m[3] !== 'true' || !m[4].startsWith('null')) console.log('BAD', m[0]) }
  console.log(`RESULT mods=[${process.env.CRYSTAL_BENCH_MODS || ''}] ${JSON.stringify(times)} done=${/CRYSTAL_SMOKE_WORLD_DONE/.test(text)}`)
  if (!/CRYSTAL_SMOKE_WORLD_DONE/.test(text)) { console.log(text.slice(-3000)); process.exit(1) }
  process.exit(0)
})().catch(err => { console.log('FAIL:', err.message); process.exit(1) })
