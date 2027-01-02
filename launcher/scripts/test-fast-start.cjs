// The game starts from copies on the SSD only while they are like the originals, and the originals are never lost.
const assert = require('assert'), fs = require('fs'), os = require('os'), path = require('path')
const Module = require('module'), load = Module._load
const said = []
Module._load = (id, ...rest) => /logs\/Logger$/.test(id) ? { logger: { info: (_, m) => said.push(m), warn: (_, m, e) => said.push(`${m} ${e}`) } } : load(id, ...rest)
const top = fs.mkdtempSync(path.join(os.tmpdir(), 'blossom-fs-'))
process.env.BLOSSOM_FAST_START = path.join(top, 'ssd')
const { beforeStart, renewCopies, fastFile, fastMods } = require('../dist/main/minecraft/FastStart.js')
const put = (file, text) => { fs.mkdirSync(path.dirname(file), { recursive: true }); fs.writeFileSync(file, text); return file }
;(async () => {
  const root = path.join(top, 'root'), dir = path.join(root, 'instances', 'a'), lib = put(path.join(root, 'libraries', 'a.jar'), 'lib')
  const one = put(path.join(dir, 'mods', 'one.jar'), 'one'), jar = put(path.join(dir, '.fabric', 'processedMods', 'x.jar'), 'x')
  put(path.join(dir, 'mods', 'two.jar'), 'two'); put(path.join(dir, 'mods', 'off.jar.disabled'), 'off')
  assert.strictEqual(await beforeStart(dir), null, 'no copies yet')
  assert.strictEqual(fastFile(root, lib), lib)

  const free = fs.promises.statfs
  fs.promises.statfs = async () => ({ bavail: 1, bsize: 1 })
  await renewCopies(root, dir, [lib])
  assert.strictEqual(fastFile(root, lib), lib, 'a full SSD is left alone')
  fs.promises.statfs = async () => ({ bavail: 1e9, bsize: 4096 })
  await renewCopies(root, dir, [lib, path.join(root, 'gone.jar'), path.join(top, 'outside.jar')])
  const mods = await beforeStart(dir)
  assert(mods && mods !== path.join(dir, 'mods'), said.join('\n'))
  assert.deepStrictEqual(fs.readdirSync(mods).sort(), ['one.jar', 'two.jar'])
  assert.notStrictEqual(fastFile(root, lib), lib)
  assert(fs.lstatSync(path.join(dir, '.fabric')).isSymbolicLink() && fs.readFileSync(jar, 'utf8') === 'x')

  // Changed, removed and added mods and libraries.
  fs.writeFileSync(lib, 'newer'); assert.strictEqual(fastFile(root, lib), lib, 'an old copy is not used')
  fs.writeFileSync(one, 'changed'); assert.strictEqual(fastMods(dir), null)
  fs.rmSync(path.join(dir, 'mods', 'two.jar')); put(path.join(dir, 'mods', 'three.jar'), '3')
  assert.strictEqual(await beforeStart(dir), mods)
  assert.deepStrictEqual(fs.readdirSync(mods).sort(), ['one.jar', 'three.jar'])
  assert.strictEqual(fs.readFileSync(path.join(mods, 'one.jar'), 'utf8'), 'changed')

  // A start while copies are being made stops the copying and is not harmed by it.
  for (let i = 0; i < 40; i++) put(path.join(root, 'libraries', `m${i}.jar`), 'm' + i)
  const copying = renewCopies(root, dir, [...Array(40).keys()].map(i => path.join(root, 'libraries', `m${i}.jar`)))
  assert.strictEqual(await beforeStart(dir), mods); await copying
  assert(said.some(s => /ein Spiel startet/.test(s)), 'copying stopped')

  // A moved instance: its link leads to someone else's copy, so it goes; the copy stays.
  const moved = path.join(root, 'instances', 'b')
  fs.renameSync(dir, moved)
  assert.strictEqual(await beforeStart(moved), null)
  assert(!fs.existsSync(path.join(moved, '.fabric')))
  fs.renameSync(moved, dir)

  // Copies gone: the link is removed, the game makes the folder anew.
  put(path.join(dir, '.fabric', 'processedMods', 'x.jar'), 'x'); await renewCopies(root, dir, [lib])
  assert(fs.lstatSync(path.join(dir, '.fabric')).isSymbolicLink())
  fs.rmSync(process.env.BLOSSOM_FAST_START, { recursive: true })
  assert.strictEqual(await beforeStart(dir), null)
  assert.throws(() => fs.lstatSync(path.join(dir, '.fabric')))

  // Deleting an instance does not reach through the link.
  put(path.join(dir, '.fabric', 'processedMods', 'x.jar'), 'x'); await renewCopies(root, dir, [lib])
  const behind = fs.realpathSync(path.join(dir, '.fabric'))
  fs.rmSync(dir, { recursive: true })
  assert(fs.existsSync(path.join(behind, 'processedMods', 'x.jar')))
  const other = path.join(root, 'instances', 'c'); put(path.join(other, 'mods', 'c.jar'), 'c')
  await renewCopies(root, other, [lib])
  assert(!fs.existsSync(behind), 'copies of deleted instances are removed')
  fs.promises.statfs = free
  fs.rmSync(top, { recursive: true })
  console.log('fast start: ok')
})().catch(err => { console.error(err); console.error(said); process.exit(1) })
