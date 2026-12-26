// node scripts/rust-test.cjs <empty folder> <rust.zip>: the whole first start of Blossom Rust, with our server and the game's window left out.
const path = require('path'), fs = require('fs'), Module = require('module'), root = path.resolve(__dirname, '..')
const load = Module._load
Module._load = function (r, ...x) { return r === 'electron' ? { app: { isPackaged: false, getAppPath: () => root, getVersion: () => 'test', getPath: () => process.argv[2] }, shell: {}, dialog: {}, BrowserWindow: {} } : load.call(this, r, ...x) }
const d = path.join(root, 'dist/main')
require(path.join(d, 'paths.js')).setCrystalRoot(process.argv[2])
const { MinecraftManager } = require(path.join(d, 'minecraft/MinecraftManager.js')), { RustGame } = require(path.join(d, 'minecraft/RustGame.js'))
const Store = require(path.join(root, 'node_modules/electron-store')), store = new Store({ cwd: process.argv[2], name: 'test' })
const real = globalThis.fetch
globalThis.fetch = (u, o) => String(u).endsWith('/update/rust.zip') ? Promise.resolve(new Response(fs.readFileSync(process.argv[3]))) : real(u, o)
let last = '', t = Date.now()
new RustGame(store, new MinecraftManager(store)).launch({ instanceId: 'rust', gameDir: path.join(process.argv[2], 'game'), profile: { type: 'microsoft', username: 'BlossomTester', uuid: '0'.repeat(32), accessToken: 'x' }, extraGameArgs: ['--frames', '300', '--offscreen'] },
  (e, x) => { const s = e + ' ' + (x?.step ?? JSON.stringify(x)); if (s.replace(/\d+/g, '') !== last) console.log(Math.round((Date.now() - t) / 1000) + 's', s); last = s.replace(/\d+/g, '') })
