// node scripts/test-share.cjs (after build:main): Vulkan stays out of a shared instance, and one that got it anyway starts on OpenGL
const assert = require('assert'), fs = require('fs'), os = require('os'), path = require('path')
const { ShareService } = require('../dist/main/minecraft/ShareService.js'), { applyVulkan } = require('../dist/main/minecraft/Vulkan.js')
const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'share-')), values = {}
const store = { get: k => values[k], set: (k, v) => { values[k] = v }, delete: k => { delete values[k] } }
const file = (n, c) => ({ path: 'mods/' + n, rel: 'mods/' + n, sha1: c.repeat(40) }), both = [file('sodium.jar', 'a'), file('polydium-1.5.3+1.21.11.jar', 'b')]
const instance = { id: 'x', name: 'T', version: '1.21.11', loader: 'fabric', gameDir: dir, useCrystalClient: true }
const modrinth = { contentFiles: () => both, versionsByHash: async h => Object.fromEntries(h.map(x => [x, {}])), downloadKnown: async () => Buffer.from('x') }
let sent
globalThis.fetch = async (url, init) => init?.method === 'POST' ? (sent = JSON.parse(init.body), Response.json({ code: 'ABCDEFGH', days: 30 })) : Response.json({ name: 'T', version: '1.21.11', loader: 'fabric', blossom: true, icon: null, files: both })
;(async () => {
  try {
    const share = new ShareService(store, { get: () => instance, create: () => instance }, modrinth), mods = path.join(dir, 'mods'), api = path.join(dir, 'polydium/graphics-api')
    const made = await share.create('x'); assert(made.ok, made.message)
    assert.deepEqual(sent.files.map(f => f.path), ['mods/sodium.jar']); assert.deepEqual(made.leftOut, [])
    assert((await share.install('ABCDEFGH', 'T', () => {})).ok); assert.deepEqual(fs.readdirSync(mods), ['sodium.jar'])
    await applyVulkan(store, modrinth, 'x', '1.21.11', dir, false); assert(!fs.existsSync(api))
    fs.writeFileSync(path.join(mods, 'polydium-1.5.3+1.21.11.jar'), 'x')
    await applyVulkan(store, modrinth, 'x', '1.21.11', dir, false); assert.equal(fs.readFileSync(api, 'utf8'), 'opengl')
    fs.writeFileSync(api, 'vulkan'); await applyVulkan(store, modrinth, 'x', '1.21.11', dir, false); assert.equal(fs.readFileSync(api, 'utf8'), 'vulkan', 'only once')
    console.log('share ok')
  } finally { fs.rmSync(dir, { recursive: true, force: true }) }
})().catch(e => { console.error(e); process.exit(1) })
