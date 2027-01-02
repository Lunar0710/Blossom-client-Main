// A copied instance has everything, and is only in the list once it is complete.
// node scripts/test-copy-instance.cjs (after npm run build:main)
const fs = require('fs'), os = require('os'), path = require('path'), assert = require('assert')
const root = fs.mkdtempSync(path.join(os.tmpdir(), 'copy-instance-'))
const Module = require('module'), load = Module._load
Module._load = function (r, ...rest) {
  if (r === 'electron') return { app: { isPackaged: false, getAppPath: () => __dirname, getVersion: () => 't', getPath: () => root }, dialog: {}, BrowserWindow: {} }
  if (r === 'electron-store') return class {}
  return load.call(this, r, ...rest)
}
const paths = require('../dist/main/paths.js')
paths.crystalRoot = () => root; paths.crystalPath = (...p) => path.join(root, ...p)
const { InstanceManager } = require('../dist/main/minecraft/InstanceManager.js')
const store = { store: {}, get(k, d) { return k.split('.').reduce((o, p) => o?.[p], this.store) ?? d }, set(k, v) { const p = k.split('.'), last = p.pop(); let o = this.store; for (const x of p) o = o[x] ??= {}; o[last] = v } }
;(async () => {
  const m = new InstanceManager(store), a = m.create({ name: 'Main', version: '1.21.11', loader: 'fabric', useCrystalClient: true, lite: true, icon: 'letter:1', jvmArgs: ['-Dx=1'], gameDir: '' })
  const files = ['options.txt', 'servers.dat', 'mods/a.jar', 'config/sodium-options.json', '.blossom/config/blossom.json', '.blossom/config/menu.json', '.blossom/config/profiles/slot1.json', 'resourcepacks/p.zip', 'shaderpacks/s.zip', 'shaderpacks/s.zip.txt', 'saves/Welt/level.dat', 'screenshots/1.png', 'schematics/base.litematic']
  const old = new Date(Date.now() - 86400e3)
  for (const f of [...files, 'logs/latest.log', 'saves/Welt/session.lock']) { const at = path.join(a.gameDir, f); fs.mkdirSync(path.dirname(at), { recursive: true }); fs.writeFileSync(at, f); fs.utimesSync(at, old, old) }
  Object.assign(store.store, { perfPackLite2: { [a.id]: true }, liteFresh: { [a.id]: 'x' }, vulkanPort: { [`${a.id}Off`]: false }, stats: { [a.id]: 5 } })
  fs.mkdirSync(path.join(root, 'shared/bases'), { recursive: true })
  fs.writeFileSync(path.join(root, `shared/bases/${a.id}.json`), '{"g":{"k":"v"}}'); fs.writeFileSync(path.join(root, 'shared/library.json'), JSON.stringify({ [`${a.id}/resourcepacks`]: ['gone.zip'] }))

  const going = m.duplicate(a.id)
  assert.equal(m.list().length, 1, 'not in the list before it is complete')
  const b = await going
  assert.equal(m.list().length, 2); assert.notEqual(b.id, a.id); assert.notEqual(b.gameDir, a.gameDir)
  assert.deepEqual([b.name, b.lite, b.icon, b.jvmArgs, b.version], ['Main (Kopie)', true, 'letter:1', ['-Dx=1'], '1.21.11'])
  for (const f of files) { assert.equal(fs.readFileSync(path.join(b.gameDir, f), 'utf8'), f); assert.ok(Math.abs(fs.statSync(path.join(b.gameDir, f)).mtimeMs - old) < 2000, 'keeps its age: ' + f) }
  assert.ok(!fs.existsSync(path.join(b.gameDir, 'logs'))); assert.ok(!fs.existsSync(path.join(b.gameDir, 'saves/Welt/session.lock')))
  assert.equal(store.get(`perfPackLite2.${b.id}`), true); assert.equal(store.get(`liteFresh.${b.id}`), 'x'); assert.equal(store.store.vulkanPort[`${b.id}Off`], false); assert.equal(store.store.stats[b.id], undefined)
  assert.equal(fs.readFileSync(path.join(root, `shared/bases/${b.id}.json`), 'utf8'), '{"g":{"k":"v"}}')
  assert.deepEqual(JSON.parse(fs.readFileSync(path.join(root, 'shared/library.json'), 'utf8'))[`${b.id}/resourcepacks`], ['gone.zip'])
  assert.equal((await m.duplicate(b.id)).name, 'Main (Kopie 2)')

  // A copy that fails leaves nothing behind, neither in the list nor on the disk.
  const cp = fs.promises.cp; fs.promises.cp = async () => { throw new Error('EBUSY') }
  const before = fs.readdirSync(path.join(root, 'instances')).length
  assert.equal(await m.duplicate(a.id), null); fs.promises.cp = cp
  assert.equal(m.list().length, 3); assert.equal(fs.readdirSync(path.join(root, 'instances')).length, before)
  console.log('PASS: copying an instance')
})().catch(e => { console.error(e); process.exitCode = 1 }).finally(() => fs.rmSync(root, { recursive: true, force: true }))
