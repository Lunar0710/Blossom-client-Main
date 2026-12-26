// node scripts/test-curseforge.cjs (after build:main): search, install and the refusals, with CurseForge played by a fake fetch
const assert = require('assert'), fs = require('fs'), os = require('os'), path = require('path'), crypto = require('crypto')
const C = require('../dist/main/minecraft/CurseForge.js'), { ContentManager } = require('../dist/main/minecraft/ContentManager.js')
const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'curse-'))
const content = new ContentManager({ get: () => ({ gameDir: dir }) }), curse = new C.CurseForge({ get: () => 'karte' }, content)
const jar = Buffer.from('jar'), sha1 = crypto.createHash('sha1').update(jar).digest('hex')
let file = { id: '1', name: 'a.jar', url: 'https://edge.forgecdn.net/files/a.jar', sha1 }, up = true
globalThis.fetch = async (url, init) => {
  url = String(url)
  if (url.startsWith('https://edge.forgecdn.net/')) return new Response(jar)
  assert.equal(init.headers.authorization, 'Bearer karte')
  if (!up) return new Response(null, { status: 501 })
  return Response.json(url.includes('/curse/search') ? { totalHits: 1, hits: [{ project_id: '7', title: 'A' }] } : { files: [file] })
}
const install = () => curse.install('i', '7', '1.21.11', 'fabric', 'mod')
;(async () => {
  try {
    assert.equal((await curse.search('i', 'a', '1.21.11', 'fabric', 'mod')).hits[0].installed, false)
    assert.equal((await install()).success, true)
    assert.equal(fs.readFileSync(path.join(dir, 'mods', 'a.jar'), 'utf8'), 'jar')
    assert.equal((await curse.search('i', 'a', '1.21.11', 'fabric', 'mod')).hits[0].installed, true)
    const good = file
    for (const bad of [{ name: '../b.jar' }, { name: 'b.exe' }, { url: 'https://evil.test/b.jar' }, { url: 'https://forgecdn.net.evil.test/b.jar' }, { sha1: 'x' }]) {
      file = { ...good, name: 'b.jar', ...bad }
      assert.equal((await install()).success, false, JSON.stringify(bad))
    }
    file = { ...good, url: null }; assert.deepEqual(await install(), { success: false, website: true })
    assert.deepEqual(fs.readdirSync(path.join(dir, 'mods')), ['a.jar'])
    up = false; assert.equal(await curse.search('i', 'a', '1.21.11', 'fabric', 'mod'), null)
    assert.equal(C.curseProjectUrl('https://www.curseforge.com.evil.test/minecraft/x'), null)
    assert(C.curseProjectUrl('https://www.curseforge.com/minecraft/mc-mods/jei'))
    assert(C.curseSearchUrl('shader', 'a&b', '1.21.11').includes('class=shaders&search=a%26b'))
    fs.writeFileSync(path.join(dir, 'neu.jar'), 'x'); assert(content.addFile('i', 'mod', path.join(dir, 'neu.jar')) && fs.existsSync(path.join(dir, 'mods', 'neu.jar')))
    assert.equal(content.addFile('i', 'mod', path.join(dir, 'weg.jar')), false)
    console.log('curseforge ok')
  } finally { fs.rmSync(dir, { recursive: true, force: true }) }
})().catch(e => { console.error(e); process.exit(1) })
