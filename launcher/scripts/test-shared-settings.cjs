// The same settings in every instance: who wins, what stays apart, what survives.
// node scripts/test-shared-settings.cjs (after npm run build:main)
const fs = require('fs'), os = require('os'), path = require('path'), assert = require('assert')
const Module = require('module'), load = Module._load
Module._load = function (r, ...rest) { return r === 'electron' ? { app: { isPackaged: false, getAppPath: () => __dirname, getVersion: () => 't', getPath: () => os.tmpdir() } } : load.call(this, r, ...rest) }
const { shareSettings, era } = require('../dist/main/minecraft/SharedSettings.js')
const root = fs.mkdtempSync(path.join(os.tmpdir(), 'shared-settings-'))
let clock = Date.now() / 1000 - 90000
const inst = (id, o = {}) => ({ id, version: '1.21.11', loader: 'fabric', gameDir: path.join(root, 'i', id), blossom: true, lite: false, ...o })
const put = (s, rel, v) => { const f = path.join(s.gameDir, rel); fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, typeof v === 'string' ? v : JSON.stringify(v)); clock += 60; fs.utimesSync(f, clock, clock) }
const opt = s => Object.fromEntries(fs.readFileSync(path.join(s.gameDir, 'options.txt'), 'utf8').trim().split('\n').map(l => [l.slice(0, l.indexOf(':')), l.slice(l.indexOf(':') + 1)]))
const json = (s, rel) => JSON.parse(fs.readFileSync(path.join(s.gameDir, rel), 'utf8'))
const setOpt = (s, change) => put(s, 'options.txt', Object.entries({ ...opt(s), ...change }).map(([k, v]) => `${k}:${v}`).join('\n') + '\n')
const C = '.blossom/config/blossom.json', mod = (enabled, settings) => ({ enabled, keybind: -1, ...(settings ? { settings } : {}) })

const a = inst('a'), b = inst('b', { version: '26.2' }), l = inst('l', { lite: true }), old = inst('old', { version: '1.8.9', blossom: false })
put(a, 'options.txt', 'version:4671\nfov:0.5\nkey_key.jump:key.keyboard.space\nrenderDistance:16\nresourcePacks:["a"]\nlang:de_de\n')
put(a, C, { modules: { Zoom: mod(true, { Faktor: 4, 'Weich: an': true }), OnlyA: mod(true) }, other: 1 })
put(b, 'options.txt', 'version:5141\nfov:0.0\nkey_key.jump:key.keyboard.x\nrenderDistance:12\nresourcePacks:["b"]\n')
put(b, C, { modules: { Zoom: mod(false, { Faktor: 8 }) } })
put(b, '.blossom/config/profiles/slot1.json', { name: 'PvP', modules: {} })
put(l, 'options.txt', 'version:4671\nfov:0.0\nrenderDistance:6\n')
put(old, 'options.txt', 'fov:0.9\nkey_key.jump:57\n')
const all = [a, b, l, old], share = s => { shareSettings(root, all, s.id); clock = Date.now() / 1000 + 5 }

// First time: the one played last wins (b over a), but Minecraft's standard values (fov 0.0) don't beat a set one.
share(a)
assert.equal(opt(a).fov, '0.5'); assert.equal(opt(a)['key_key.jump'], 'key.keyboard.x'); assert.equal(opt(a).lang, 'de_de')
assert.equal(opt(a).resourcePacks, '["a"]', 'packs stay with their instance'); assert.equal(opt(a).version, '4671')
assert.equal(opt(a).renderDistance, '16', 'standard picture loses, too')
assert.deepEqual(json(a, C).modules.Zoom, mod(false, { Faktor: 8, 'Weich: an': true })); assert.equal(json(a, C).other, 1); assert.equal(json(a, C).modules.OnlyA.enabled, true)
assert.equal(json(a, '.blossom/config/profiles/slot1.json').name, 'PvP')
assert.match(fs.readFileSync(path.join(root, 'shared/vorher/a/options.txt'), 'utf8'), /fov:0\.5/, 'the first state is kept')

// A change in a reaches b; b's untouched old values don't come back over it, though b is saved later.
setOpt(a, { fov: '1.0' }); put(a, C, { modules: { ...json(a, C).modules, Zoom: mod(true, { Faktor: 3, 'Weich: an': true }) } })
setOpt(b, { mouseSensitivity: '0.7' })
share(b)
assert.equal(opt(b).fov, '1.0'); assert.equal(opt(b).mouseSensitivity, '0.7'); assert.equal(json(b, C).modules.Zoom.settings.Faktor, 3); assert.equal(json(b, C).modules.OnlyA.enabled, true)
share(a); assert.equal(opt(a).mouseSensitivity, '0.7')

// Lite keeps its own picture, shares the rest; 1.8 keeps its own way of writing keys.
share(l); assert.equal(opt(l).renderDistance, '6'); assert.equal(opt(l).fov, '1.0')
setOpt(l, { renderDistance: '4', fov: '0.25' }); share(a); assert.equal(opt(a).renderDistance, '16'); assert.equal(opt(a).fov, '0.25')
share(old); assert.equal(opt(old)['key_key.jump'], '57'); assert.equal(opt(old).fov, '0.9'); assert.ok(!fs.existsSync(path.join(old.gameDir, '.blossom')))

// Out of Lite: the normal picture, not Lite's.
all[2] = { ...l, lite: false }; share(all[2]); assert.equal(opt(l).renderDistance, '16')
// Later on, going back to a standard value counts like any other change.
setOpt(a, { fov: '0.0' }); share(b); assert.equal(opt(b).fov, '0.0'); setOpt(a, { fov: '0.25' }); share(b)

// New ones take everything and bring nothing; deleted profiles are gone everywhere, new ones arrive.
const fresh = inst('fresh'), pack = inst('pack'); all.push(fresh, pack)
put(pack, 'options.txt', 'fov:-1.0\nkey_key.pack:key.keyboard.p\n')
share(fresh); assert.equal(opt(fresh).fov, '0.25'); assert.equal(json(fresh, C).modules.Zoom.settings.Faktor, 3)
share(pack); assert.equal(opt(pack).fov, '0.25'); assert.equal(opt(pack)['key_key.pack'], 'key.keyboard.p')
fs.rmSync(path.join(a.gameDir, '.blossom/config/profiles/slot1.json')); put(a, '.blossom/config/profiles/slot2.json', { name: 'Neu', modules: {} })
share(b); assert.ok(!fs.existsSync(path.join(b.gameDir, '.blossom/config/profiles/slot1.json'))); assert.equal(json(b, '.blossom/config/profiles/slot2.json').name, 'Neu')

// Broken files don't stop it or spread; nothing changed means no file is touched.
put(a, C, '{ broken'); share(b); assert.equal(json(b, C).modules.Zoom.settings.Faktor, 3)
share(a); assert.equal(json(a, C).modules.Zoom.settings.Faktor, 3)
const at = fs.statSync(path.join(a.gameDir, 'options.txt')).mtimeMs; share(a); assert.equal(fs.statSync(path.join(a.gameDir, 'options.txt')).mtimeMs, at)
fs.writeFileSync(path.join(root, 'shared/settings.json'), 'xx'); share(b); assert.equal(opt(b).fov, '0.25')
assert.deepEqual(['1.8.9', '1.16.5', '1.21.4', '26.2'].map(era), ['old', 'mid', 'new', 'new'])
// The library: packs and the server list are there everywhere; what someone took out stays out; nothing is replaced.
put(a, 'resourcepacks/eins.zip', 'PK-a'); put(b, 'shaderpacks/glanz.zip', 'PK-s'); put(b, 'resourcepacks/gleich.zip', 'von b'); put(a, 'resourcepacks/gleich.zip', 'von a')
put(a, 'servers.dat', 'alte Liste, lang genug zum Zaehlen'); put(b, 'servers.dat', 'neue Liste, lang genug zum Zaehlen')
const has = (s, rel) => fs.existsSync(path.join(s.gameDir, rel)), read = (s, rel) => fs.readFileSync(path.join(s.gameDir, rel), 'utf8')
share(a)
assert.ok(has(a, 'shaderpacks/glanz.zip')); assert.equal(read(a, 'resourcepacks/gleich.zip'), 'von a'); assert.match(read(a, 'servers.dat'), /^neue/)
assert.match(fs.readFileSync(path.join(root, 'shared/vorher/a/servers.dat'), 'utf8'), /^alte/)
share(b); assert.ok(has(b, 'resourcepacks/eins.zip'))
fs.rmSync(path.join(b.gameDir, 'resourcepacks/eins.zip')); share(b); assert.ok(!has(b, 'resourcepacks/eins.zip'), 'taken out stays out')
assert.ok(has(a, 'resourcepacks/eins.zip'))
fs.rmSync(root, { recursive: true, force: true })
console.log('PASS: shared settings')
