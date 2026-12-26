// Max FPS in Blossom Rust: on, off, together with the shared settings, and a fresh instance.
// node scripts/test-rust-fast.cjs (after npm run build:main)
const fs = require('fs'), os = require('os'), path = require('path'), assert = require('assert')
const Module = require('module'), load = Module._load
Module._load = function (r, ...rest) { return r === 'electron' ? { app: { isPackaged: false, getAppPath: () => __dirname, getVersion: () => 't', getPath: () => os.tmpdir() } } : load.call(this, r, ...rest) }
const { rustFast, prepareRust, prepareRustModules } = require('../dist/main/minecraft/GameOptions.js')
const { shareSettings } = require('../dist/main/minecraft/SharedSettings.js')
const root = fs.mkdtempSync(path.join(os.tmpdir(), 'rust-fast-')), data = {}
const store = { get: k => data[k], set: (k, v) => { data[k] = v }, delete: k => { delete data[k] } }
const file = (id, n) => path.join(root, id, n)
const vals = (id, n) => Object.fromEntries(fs.readFileSync(file(id, n), 'utf8').trim().split('\n').map(l => [l.slice(0, l.indexOf(':')), l.slice(l.indexOf(':') + 1)]))
const edit = (id, n, o) => { fs.mkdirSync(path.join(root, id), { recursive: true }); fs.writeFileSync(file(id, n), Object.entries(o).map(([k, v]) => `${k}:${v}`).join('\n') + '\n') }
const on = {}
/** One start, in the launcher's order (ipc.ts, then RustGame.ts). */
const start = id => {
  const dir = path.join(root, id)
  prepareRust(store, id, dir)
  rustFast(store, id, dir, 'options.txt', !!on[id])
  shareSettings(root, ['a', 'b'].filter(i => fs.existsSync(path.join(root, i))).map(i => ({ id: i, version: '1.21.11', loader: 'rust', gameDir: path.join(root, i), blossom: false, lite: false, fast: !!on[i] })), id)
  if (!fs.existsSync(file(id, 'blossom-graphics.txt'))) edit(id, 'blossom-graphics.txt', { greedyMeshing: 'true', blossomDefaults: '2' })
  prepareRustModules(store, id, dir)
  rustFast(store, id, dir, 'blossom-graphics.txt', !!on[id])
}
const O = 'options.txt', G = 'blossom-graphics.txt'
data['rustFast.a'] = true
edit('a', O, { fov: '0.6', renderDistance: '128', simulationDistance: '32', particles: '0', renderClouds: '"true"', lang: 'en_us' })
edit('a', G, { preset: 'custom', lodDistance: '4096', farDetail: 'full', animatedTextures: 'true', upscaling: 'native' })
const o = vals('a', O), g = vals('a', G)

start('a'); assert.deepEqual([vals('a', O), vals('a', G)], [o, g], 'off: nothing is touched')
assert.ok(!fs.existsSync(file('a', 'blossom-extras.txt')), 'an instance from before beta 19 keeps its modules')
on.a = true; start('a')
assert.equal(vals('a', O).renderDistance, '6'); assert.equal(vals('a', O).simulationDistance, '5'); assert.equal(vals('a', O).fov, '0.6')
assert.equal(vals('a', G).lodDistance, '0'); assert.equal(vals('a', G).upscaling, 'native')
// The player's own changes while it is on stay through more starts.
edit('a', O, { ...vals('a', O), renderDistance: '10', fov: '0.8' }); start('a'); start('a')
assert.equal(vals('a', O).renderDistance, '10')

// Another Rust instance without it keeps the normal picture, but shares the rest.
on.b = false; start('b')
assert.equal(vals('b', O).renderDistance, '128', 'the normal Rust picture, not the fast one'); assert.equal(vals('b', O).fov, '0.8')

on.a = false; start('a')
for (const k of Object.keys(o)) if (k !== 'fov') assert.equal(vals('a', O)[k], o[k], k)
assert.equal(vals('a', O).fov, '0.8'); for (const k of Object.keys(g)) assert.equal(vals('a', G)[k], g[k], k)
start('a'); start('b'); assert.equal(vals('b', O).renderDistance, '128', 'nothing of it leaks later')

// Switched on before the very first start.
fs.rmSync(path.join(root, 'shared'), { recursive: true }); for (const i of ['a', 'b']) fs.rmSync(path.join(root, i), { recursive: true }); for (const k of Object.keys(data)) delete data[k]
on.b = true; start('b'); assert.equal(vals('b', O).renderDistance, '6'); assert.equal(vals('b', G).blossomDefaults, '2'); assert.equal(vals('b', 'blossom-extras.txt').fullbright, 'true')
on.b = false; start('b'); assert.equal(vals('b', O).renderDistance, '8'); assert.equal(vals('b', O).enableVsync, 'false')
fs.rmSync(root, { recursive: true, force: true })
console.log('PASS')
