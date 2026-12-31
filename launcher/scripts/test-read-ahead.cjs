// What a start needs is remembered per instance and read before the next one; missing files never stop it.
const assert = require('assert'), fs = require('fs'), os = require('os'), path = require('path')
const Module = require('module'), load = Module._load
let said = ''
Module._load = (id, ...rest) => /logs\/Logger$/.test(id) ? { logger: { info: (_, m) => { said = m } } } : load(id, ...rest)
const { readAhead, rememberFiles } = require('../dist/main/minecraft/ReadAhead.js')
;(async () => {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), 'blossom-ra-')), dir = path.join(root, 'instance')
  await readAhead(root)
  assert.strictEqual(said, '', 'nothing is known before the first start')
  fs.mkdirSync(path.join(dir, 'mods'), { recursive: true })
  fs.writeFileSync(path.join(root, 'lib.jar'), Buffer.alloc(3 << 20))
  fs.writeFileSync(path.join(dir, 'mods', 'mod.jar'), Buffer.alloc(2 << 20))
  for (const at of ['remappedJars/game-0.9.0', 'remappedJars/game-0.20.1', 'processedMods']) {
    fs.mkdirSync(path.join(dir, '.fabric', at), { recursive: true })
    fs.writeFileSync(path.join(dir, '.fabric', at, 'a.jar'), Buffer.alloc(1 << 20))
  }
  rememberFiles(root, dir, [path.join(root, 'lib.jar'), path.join(root, 'gone.jar')])
  await readAhead(root)
  if (os.freemem() > 1600 * 1048576) assert.match(said, /^Vorausgelesen: 7 MB/)
  for (let i = 0; i < 8; i++) rememberFiles(root, path.join(root, 'i' + i), [])
  assert.strictEqual(Object.keys(JSON.parse(fs.readFileSync(path.join(root, 'read-ahead.json'), 'utf8')).files).length, 5)
  fs.rmSync(root, { recursive: true })
  console.log('read ahead: ok', said)
})()
