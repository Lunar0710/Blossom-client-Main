// Switches a throwaway instance to Blossom Lite and back, then shares it and creates it again from the code,
// with the launcher's own code, Modrinth and the Blossom server. Starts no game.
// Usage: node scripts/check-lite-share.cjs [data folder with Minecraft's files, saves the downloads]
const path = require('path'), fs = require('fs'), os = require('os'), assert = require('assert'), Module = require('module')
const root = path.resolve(__dirname, '..'), load = Module._load
Module._load = function (request, ...rest) {
  if (request === 'electron') return { app: { isPackaged: false, getAppPath: () => root, getVersion: () => 'check', getPath: () => os.tmpdir() }, dialog: {}, BrowserWindow: { getFocusedWindow: () => null }, shell: {}, nativeImage: {} }
  return load.call(this, request, ...rest)
}
const main = f => require(path.join(root, 'dist/main', f))
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'blossom-lite-'))
main('paths.js').setCrystalRoot(process.argv[2] || path.join(tmp, 'data'))
const { MinecraftManager } = main('minecraft/MinecraftManager.js'), { ModrinthService } = main('minecraft/ModrinthService.js')
const { switchMode } = main('minecraft/LiteSwitch.js'), { ShareService } = main('minecraft/ShareService.js')

const kept = new Map(), store = { get: k => kept.get(k), set: (k, v) => kept.set(k, v), delete: k => kept.delete(k) }
const list = []
const instances = {
  get: id => list.find(i => i.id === id) ?? null,
  update: (id, patch) => Object.assign(instances.get(id), patch),
  create: data => { const i = { ...data, id: 'test' + list.length, gameDir: path.join(tmp, 'test' + list.length) }; fs.mkdirSync(i.gameDir, { recursive: true }); list.push(i); return i },
}
const modrinth = new ModrinthService(instances), ctx = { store, instances, modrinth, minecraft: new MinecraftManager(store) }
const mods = i => fs.readdirSync(path.join(i.gameDir, 'mods')).sort()

;(async () => {
  const one = instances.create({ name: 'Lite-Test', version: '1.21.11', loader: 'fabric', useCrystalClient: true })
  const options = path.join(one.gameDir, 'options.txt')
  fs.writeFileSync(options, 'renderDistance:24\nlastServer:geheim.example\nao:true\n')
  let last = -1, t = Date.now()
  const steps = []
  const result = await switchMode(ctx, one.id, 'lite', (step, percent) => { assert(percent >= last, `${step} ${percent} < ${last}`); last = percent; steps.push(percent) })
  console.log(`Lite: ${((Date.now() - t) / 1000).toFixed(1)} s, ${new Set(steps).size} Schritte, ${mods(one).length} Mods, fehlt: ${result.missing.join(', ') || 'nichts'}`)
  assert.strictEqual(last, 100); assert(one.lite && mods(one).some(m => /sodium/i.test(m))); assert(/renderDistance:8\n/.test(fs.readFileSync(options, 'utf8')))
  t = Date.now()
  await switchMode(ctx, one.id, 'nexora', () => {})
  assert(!one.lite && /renderDistance:24\n/.test(fs.readFileSync(options, 'utf8')) && /ao:true/.test(fs.readFileSync(options, 'utf8')))
  console.log(`Zurück: ${((Date.now() - t) / 1000).toFixed(1)} s, Grafik wie vorher`)

  fs.writeFileSync(path.join(one.gameDir, 'mods', 'eigene.jar'), 'nicht auf Modrinth')
  const shares = new ShareService(store, instances, modrinth), made = await shares.create(one.id)
  assert(made.ok, made.message); assert.deepStrictEqual(made.leftOut, ['eigene.jar'])
  const two = await shares.install(made.code, 'Von einem Freund', () => {})
  assert(two.ok, two.message)
  assert.deepStrictEqual(mods(two.instance), mods(one).filter(m => m !== 'eigene.jar'))
  console.log(`Teilen: Code mit ${made.count} Dateien, beim Freund ${mods(two.instance).length} Dateien, fehlt: ${two.missing.length}`)
  assert.strictEqual((await shares.look('nein')).ok, false); assert.strictEqual((await shares.look('22222222')).ok, false)
  console.log('alles bestanden')
})().catch(e => { console.error('FEHLER', e); process.exitCode = 1 }).finally(() => fs.rmSync(tmp, { recursive: true, force: true }))
