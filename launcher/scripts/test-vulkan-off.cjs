// Vulkan off: no mod is laid aside, Polydium stays with its libraries and draws with OpenGL.
// node scripts/test-vulkan-off.cjs (after npm run build:main)
const assert = require('assert'), fs = require('fs'), os = require('os'), path = require('path'), Module = require('module')
const load = Module._load
Module._load = function (name, ...rest) { return name === 'electron' ? { shell: {}, app: { getPath: () => os.tmpdir(), getVersion: () => '0', on() {} }, BrowserWindow: { getAllWindows: () => [] } } : load.call(this, name, ...rest) }
const { applyVulkan } = require('../dist/main/minecraft/Vulkan.js')
const zlib = require('zlib')

/** A zip with one stored file: as much of a mod as the launcher reads. */
function jar(file, json) {
  const name = Buffer.from('fabric.mod.json'), data = Buffer.from(JSON.stringify(json)), crc = zlib.crc32 ? zlib.crc32(data) : 0
  const l = Buffer.alloc(30); l.writeUInt32LE(0x04034b50, 0); l.writeUInt16LE(20, 4); l.writeUInt32LE(crc, 14); l.writeUInt32LE(data.length, 18); l.writeUInt32LE(data.length, 22); l.writeUInt16LE(name.length, 26)
  const c = Buffer.alloc(46); c.writeUInt32LE(0x02014b50, 0); c.writeUInt16LE(20, 4); c.writeUInt16LE(20, 6); c.writeUInt32LE(crc, 16); c.writeUInt32LE(data.length, 20); c.writeUInt32LE(data.length, 24); c.writeUInt16LE(name.length, 28)
  const e = Buffer.alloc(22), start = 30 + name.length + data.length; e.writeUInt32LE(0x06054b50, 0); e.writeUInt16LE(1, 8); e.writeUInt16LE(1, 10); e.writeUInt32LE(46 + name.length, 12); e.writeUInt32LE(start, 16)
  fs.writeFileSync(file, Buffer.concat([l, name, data, c, name, e]))
}
const store = values => ({ get: k => values[k], set: (k, v) => { values[k] = v }, delete: k => { delete values[k] } })

;(async () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'blossom-vulkan-')), mods = path.join(dir, 'mods')
  fs.mkdirSync(mods)
  const off = values => applyVulkan(store(values), {}, 'i', '1.21.11', dir, false)
  const files = () => fs.readdirSync(mods).sort()
  try {
    // Brought as 1.5.3, updated to 1.5.4 since.
    jar(path.join(mods, 'polydium-1.5.4.jar'), { id: 'polydium', depends: { oneconfigv1: '>=1.12.1' } })
    jar(path.join(mods, 'OneConfig.jar'), { id: 'oneconfig', provides: ['oneconfigv1'] })
    const ours = ['polydium-1.5.3.jar', 'OneConfig.jar']
    await off({ 'vulkanPort.i': ours, 'vulkanPort.iOff': false })
    assert.deepEqual(files(), ['OneConfig.jar', 'polydium-1.5.4.jar'])
    assert.equal(fs.readFileSync(path.join(dir, 'polydium', 'graphics-api'), 'utf8'), 'opengl')

    // An instance the old launcher already broke is put right; the old Polydium stays away beside the new one.
    fs.renameSync(path.join(mods, 'OneConfig.jar'), path.join(mods, 'OneConfig.jar.disabled'))
    jar(path.join(mods, 'polydium-1.5.3.jar.disabled'), { id: 'polydium' })
    await off({ 'vulkanPort.i': ours, 'vulkanPort.iOff': true })
    assert.deepEqual(files(), ['OneConfig.jar', 'polydium-1.5.3.jar.disabled', 'polydium-1.5.4.jar'])

    // Polydium switched off by the player: nothing comes back.
    fs.renameSync(path.join(mods, 'OneConfig.jar'), path.join(mods, 'OneConfig.jar.disabled'))
    fs.renameSync(path.join(mods, 'polydium-1.5.4.jar'), path.join(mods, 'polydium-1.5.4.jar.disabled'))
    await off({ 'vulkanPort.i': ours, 'vulkanPort.iOff': true })
    assert.ok(files().every(f => f.endsWith('.disabled')))
    console.log('PASS vulkan off')
  } finally { fs.rmSync(dir, { recursive: true, force: true }) }
})().catch(err => { console.error(err); process.exit(1) })
