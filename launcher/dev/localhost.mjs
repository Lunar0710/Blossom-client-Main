// The launcher in a normal browser: node dev/localhost.mjs, then http://localhost:5199
// Reads this PC's real instances, mods, servers, statistics and screenshots through the
// launcher's own services. Nothing is written: every other call answers empty. Friends and chat are samples.
// Only reachable from this PC, and the account data in config.json is never handed out.
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'
import { createServer } from 'vite'

const here = path.dirname(fileURLToPath(import.meta.url)), root = path.join(here, '..'), main = path.join(root, 'src/main').replace(/\\/g, '/')
process.chdir(root)
const cfg = JSON.parse(fs.readFileSync(['Blossom Launcher', 'crystal-launcher'].map(d => path.join(process.env.APPDATA ?? '', d, 'config.json')).find(f => fs.existsSync(f)), 'utf8'))
const store = { get: k => ['stats', 'servers'].includes(k) ? cfg[k] : undefined, set() {} }
const instances = (cfg.instances ?? []).map(({ accountUuid, ...i }) => i)
// BEDROCK=1: a sample Bedrock instance in front
if (process.env.BEDROCK) instances.unshift({ id: 'bedrock', name: 'Bedrock', loader: 'bedrock', version: '26.71.1', useCrystalClient: false, gameDir: '' })
const find = id => instances.find(i => i.id === id)
const svc = { list: () => instances, get: find }

const api = {}
const settings = { theme: 'blossom', themeBlossomMoved: true, lastSeenVersion: JSON.parse(fs.readFileSync('package.json')).version, lastInstance: cfg.lastInstance, maxRam: cfg.maxRam, customTheme: cfg.customTheme }

const inject = {
  name: 'browser-api',
  transformIndexHtml: () => [{ tag: 'script', injectTo: 'head-prepend', children: `
    const over = {}
    const call = (name, args) => fetch('/__api/' + name, { method: 'POST', body: JSON.stringify(args) }).then(r => r.json())
    window.crystal = new Proxy({ platform: 'win32' }, { get: (t, k) => k in t ? t[k]
      : k === 'on' ? () => () => {}
      : k === 'getSetting' ? async n => n in over ? over[n] : call('getSetting', [n])
      : k === 'setSetting' ? async (n, v) => { over[n] = v }
      : (...a) => call(String(k), a) })` }],
  configureServer(server) {
    // dev/ideen: eight other layouts to compare, http://localhost:5199/ideen/
    server.middlewares.use('/ideen', (req, res, next) => {
      const name = path.basename(req.url.split(/[?#]/)[0]) || 'index.html', file = path.join(here, 'ideen', name)
      if (!fs.existsSync(file) || !fs.statSync(file).isFile()) return next()
      res.setHeader('content-type', { '.html': 'text/html; charset=utf-8', '.css': 'text/css', '.js': 'text/javascript', '.png': 'image/png', '.svg': 'image/svg+xml', '.jpg': 'image/jpeg', '.woff2': 'font/woff2' }[path.extname(name)] ?? 'application/octet-stream')
      res.end(fs.readFileSync(file))
    })
    server.middlewares.use('/__api/', (req, res) => {
      let body = ''
      req.on('data', d => { body += d })
      req.on('end', async () => {
        const name = req.url.replace(/\W/g, '')
        let out = null
        try { out = Object.hasOwn(api, name) ? await api[name](...JSON.parse(body || '[]')) : /^(list|search)/.test(name) ? [] : null } catch (e) { console.log(name, e.message) }
        res.setHeader('content-type', 'application/json')
        res.end(JSON.stringify(out ?? null))
      })
    })
  },
}

const server = await createServer({
  configFile: path.join(root, 'vite.config.ts'),
  plugins: [inject],
  server: { port: +(process.env.PORT ?? 5199), strictPort: true, host: 'localhost', fs: { strict: false } },
})
const load = f => server.ssrLoadModule(`${main}/${f}.ts`)
const [paths, { StatsService }, { ServerListService }, { modMetaIn }, { groveFaces }, { itemPictures }] = await Promise.all(
  ['paths', 'stats/StatsService', 'servers/ServerListService', 'minecraft/ModMeta', 'minecraft/Panorama', 'minecraft/ItemPictures'].map(load))
paths.setCrystalRoot(cfg.dataRoot)
const stats = new StatsService(store), servers = new ServerListService(store)

const DIR = { mod: 'mods', resourcepack: 'resourcepacks', shader: 'shaderpacks' }
const dirOf = (id, type) => path.join(find(id).gameDir, DIR[type] ?? 'mods')
const files = dir => fs.existsSync(dir) ? fs.readdirSync(dir, { withFileTypes: true }).filter(f => f.isFile()) : []
const png = f => 'data:image/png;base64,' + fs.readFileSync(f).toString('base64')
const shot = (id, file) => paths.isPlainFileName(file) ? png(path.join(find(id).gameDir, 'screenshots', file)) : null
const skin = path.join(here, 'skin.png')
const ago = min => Date.now() - min * 60000
const me = { uuid: '0', name: 'Spieler' }

Object.assign(api, {
  getSetting: k => settings[k],
  getInstances: () => instances,
  getProfile: () => ({ username: me.name, uuid: me.uuid }),
  getRank: () => 'owner',
  // GATE=1: how a beta looks without Early Access
  betaAccess: () => !process.env.GATE,
  getSystemMemory: () => ({ suggestedMb: 4096, totalMb: 16384 }),
  getVersionInfo: () => ({ current: settings.lastSeenVersion, version: settings.lastSeenVersion }),
  getDataRoot: () => ({ current: cfg.dataRoot, default: cfg.dataRoot }),
  checkUpdate: () => ({ available: false }),
  getLoadout: () => ({ cape: 'builtin:art-2' }),
  getPanorama: () => groveFaces(),
  getItemPictures: names => itemPictures(names),
  fetchSkin: () => fs.existsSync(skin) ? { success: true, slim: false, dataUrl: png(skin) } : { success: false },
  getStatsSummary: () => stats.summary(),
  statsSessionsSince: since => stats.sessionsSince(since),
  listServers: () => servers.list(),
  pingServer: address => servers.list().some(s => s.address === address) ? servers.ping(address) : null,
  listContent: (id, type) => files(dirOf(id, type)).filter(f => /\.(jar|zip)(\.disabled)?$/.test(f.name)).map(f => {
    const st = fs.statSync(path.join(dirOf(id, type), f.name))
    return { fileName: f.name, sizeBytes: st.size, enabled: !f.name.endsWith('.disabled'), installedAt: st.mtimeMs }
  }),
  bedrockInfo: () => ({ version: '26.71.1', servers: [{ name: 'The Hive', address: 'geo.hivebedrock.network:19132' }] }),
  getModMeta: id => modMetaIn(dirOf(id, 'mod')),
  listScreenshots: () => instances.flatMap(i => files(path.join(i.gameDir, 'screenshots')).filter(f => f.name.endsWith('.png')).map(f => {
    const st = fs.statSync(path.join(i.gameDir, 'screenshots', f.name))
    return { instanceId: i.id, instanceName: i.name, fileName: f.name, takenAt: st.mtimeMs, sizeBytes: st.size }
  })),
  screenshotThumb: shot,
  screenshotFull: shot,
  listNews: () => ({ ok: true, items: [
    { id: '3', title: 'Blossom 2.0', tag: 'v2.0.0', body: 'Neuer Name, neuer Look in Schwarz und Pink und ein neuer Launcher.', publishedAt: new Date(ago(1440)).toISOString(), url: '' },
    { id: '2', title: 'Nexora 1.7: Zusammen', tag: 'v1.7.1', body: 'Freunde einladen und gemeinsam auf einen Server starten.', publishedAt: '2026-09-28T10:00:00Z', url: '' },
  ] }),
  socialSnapshot: () => ({ state: 'online', me, incoming: [], outgoing: [], unread: { 2: 1 },
    friends: [{ uuid: '1', name: 'Alex', status: 'game' }, { uuid: '2', name: 'Kai', status: 'launcher' }, { uuid: '3', name: 'Noor', status: 'launcher' }, { uuid: '4', name: 'Efe', status: 'offline' }] }),
})

await server.listen()
console.log('http://localhost:5199')
