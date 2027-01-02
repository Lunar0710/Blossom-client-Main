'use strict'
// End-to-end test of the Blossom Worker, run against `wrangler dev` with
// FAKE_AUTH=1 (the Mojang check skipped). Starts wrangler itself.
const { spawn, spawnSync } = require('child_process')
const assert = require('assert')
const WebSocket = require('ws')

const PORT = 8799
const BASE = `127.0.0.1:${PORT}`
const ROOM = 'a1b2c3d4e5f60718'
const wait = ms => new Promise(r => setTimeout(r, ms))

function connect(name, client = 'game') {
  return new Promise((resolve, reject) => {
    const ws = new WebSocket(`ws://${BASE}`)
    const c = { ws, name, inbox: [], uuid: null }
    ws.on('message', data => {
      const m = JSON.parse(data.toString())
      c.inbox.push(m)
      if (m.t === 'challenge') ws.send(JSON.stringify({ t: 'hello', name, client }))
      if (m.t === 'welcome') { c.uuid = m.uuid; c.rank = m.rank; resolve(c) }
    })
    ws.on('error', reject)
    ws.on('close', code => { c.closed = code })
  })
}
const send = (c, m) => c.ws.send(JSON.stringify(m))
const got = (c, t) => c.inbox.filter(m => m.t === t)
const last = (c, t) => got(c, t).at(-1)

let failures = 0
async function check(name, fn) {
  if (process.env.ONLY && !name.includes(process.env.ONLY)) return
  try { await fn(); console.log('PASS', name) } catch (e) { failures++; console.log('FAIL', name, '-', e.message) }
}

;(async () => {
  const dev = spawn('npx', ['wrangler', 'dev', '--port', String(PORT), '--var', 'FAKE_AUTH:1', '--var', `HELPER:http://127.0.0.1:${PORT + 1}`, '--persist-to', '.wrangler/test-state'], { cwd: __dirname, shell: true })
  // The Discord bot, played by a small server: one pass is good, one profile is nonsense.
  const helper = require('http').createServer((req, res) => {
    const pass = new URL(req.url, 'http://x').searchParams.get('pass')
    if (pass === '1'.repeat(80)) return res.end(JSON.stringify({ id: '1185978140741349407', name: 'Pia\u202e', user: 'pia', avatar: 'a'.repeat(32), banner: '../x', color: 255, deco: 'a_' + 'b'.repeat(32), plate: 'nameplates/x/', plateColor: 'rose', tag: { text: 'LUCK', guild: '1483524603484573856', badge: 'c'.repeat(32) }, flags: 64, boost: true, joined: 5, token: 'x' }))
    if (pass === '2'.repeat(80)) return res.end('{"id":"boese"}')
    res.writeHead(403).end()
  }).listen(PORT + 1, '127.0.0.1')
  let log = ''
  dev.stdout.on('data', d => { log += d })
  dev.stderr.on('data', d => { log += d })
  for (let i = 0; i < 60; i++) {
    await wait(1000)
    try { const r = await fetch(`http://${BASE}/`); if (r.ok) break } catch { }
    if (i === 59) { console.log(log); throw new Error('wrangler dev did not start') }
  }

  const stamp = Date.now().toString(36).slice(-5)

  const instance = { name: 'PvP mit Kai', version: '1.21.11', loader: 'fabric', blossom: true, icon: 'letter:2', secret: 'x', files: [{ path: 'mods/sodium.jar', sha1: 'a'.repeat(40), url: 'http://x' }] }
  const put = body => fetch(`http://${BASE}/share`, { method: 'POST', body: typeof body === 'string' ? body : JSON.stringify(body) })
  const made = await (await put(instance)).json()
  await check('Teilen: ein Code, der dieselbe Instanz zurückgibt', async () => {
    assert.match(made.code, /^[2-9A-HJKMNP-Z]{8}$/)
    const back = await (await fetch(`http://${BASE}/share/${made.code.toLowerCase()}`)).json()
    assert.deepStrictEqual(back, { name: 'PvP mit Kai', version: '1.21.11', loader: 'fabric', blossom: true, icon: 'letter:2', files: [{ path: 'mods/sodium.jar', sha1: 'a'.repeat(40) }] })
    assert.strictEqual((await (await put(instance)).json()).code, made.code)
    const vulkan = await (await put({ ...instance, files: [...instance.files, { path: 'mods/polydium-1.5.2+1.21.11.jar', sha1: 'b'.repeat(40) }] })).json()
    assert.deepStrictEqual((await (await fetch(`http://${BASE}/share/${vulkan.code}`)).json()).files.map(f => f.path), ['mods/sodium.jar'])
  })
  await check('Teilen: Pfade nach draußen, Unsinn und fremde Codes werden abgelehnt', async () => {
    for (const path of ['mods/../../x.jar', '../x.jar', 'config/x.jar', 'mods/x.exe', 'mods/a/b.jar', 'C:/x.jar']) assert.strictEqual((await put({ ...instance, files: [{ path, sha1: 'a'.repeat(40) }] })).status, 400, path)
    assert.strictEqual((await put('kein json')).status, 400)
    assert.strictEqual((await fetch(`http://${BASE}/share/22222222`)).status, 404)
  })
  await check('Teilen: zu viele hintereinander werden gebremst', async () => {
    let status = 200
    for (let n = 0; n < 12 && status !== 429; n++) status = (await put('x')).status
    assert.strictEqual(status, 429)
  })
  const a = await connect('Alice' + stamp)
  const b = await connect('Bob' + stamp)
  const bLauncher = await connect('Bob' + stamp, 'launcher')

  await check('Anmeldung', () => { assert.ok(a.uuid && b.uuid && a.uuid !== b.uuid) })

  await check('Räume: Peers sehen sich', async () => {
    send(a, { t: 'where', room: ROOM })
    await wait(200)
    send(b, { t: 'where', room: ROOM })
    await wait(400)
    assert.ok(got(a, 'peer').some(p => p.uuid === b.uuid), 'A sieht B nicht')
    assert.ok(last(b, 'peers').peers.some(p => p.uuid === a.uuid), 'B sieht A nicht')
  })

  await check('In Sicht: verschiedene Adressen, trotzdem sichtbar, aber nur gegenseitig', async () => {
    const c = await connect('Cleo' + stamp), d = await connect('Dora' + stamp)
    send(c, { t: 'where', room: 'cc'.repeat(8) }); send(d, { t: 'where', room: 'dd'.repeat(8) })
    send(c, { t: 'loadout', cape: 'art-2', items: {} })
    await wait(300)
    assert.strictEqual(last(d, 'peer'), undefined, 'andere Adresse, noch nicht in Sicht')
    send(c, { t: 'near', names: [d.name, 'x!', 5] })
    await wait(300)
    assert.strictEqual(last(d, 'peer'), undefined, 'einseitig reicht nicht')
    assert.strictEqual(last(c, 'peer'), undefined, 'niemand erfährt durch Behaupten, wer spielt')
    send(d, { t: 'near', names: [c.name.toUpperCase()] })
    await wait(300)
    assert.strictEqual(last(d, 'peer').cape, 'art-2')
    assert.strictEqual(last(c, 'peer').name, d.name)
    send(c, { t: 'loadout', cape: 'art-3', items: {} })
    await wait(300)
    assert.strictEqual(last(d, 'peer').cape, 'art-3')
    send(c, { t: 'where', room: null }) // another part of a network: still in sight
    await wait(300)
    assert.strictEqual(last(d, 'gone'), undefined)
    send(d, { t: 'near', names: [] })
    await wait(300)
    assert.strictEqual(last(c, 'gone').uuid, d.uuid)
    assert.strictEqual(last(d, 'gone').uuid, c.uuid)
    c.ws.close(); d.ws.close()
  })

  await check('Freundschaftsanfrage kommt an', async () => {
    send(a, { t: 'friend-add', name: b.name })
    await wait(600)
    const req = last(b, 'friend-request')
    assert.ok(req && req.from.uuid === a.uuid, 'keine Anfrage bei B')
    assert.ok(last(bLauncher, 'friend-request'), 'Launcher von B bekommt die Anfrage nicht')
    assert.deepStrictEqual(last(a, 'friends').outgoing.map(f => f.uuid), [b.uuid])
  })

  await check('Annehmen macht beide zu Freunden, Status stimmt', async () => {
    send(bLauncher, { t: 'friend-accept', uuid: a.uuid })
    await wait(600)
    assert.ok(last(a, 'friend-accepted'), 'A erfährt nichts')
    const la = last(a, 'friends'), lb = last(b, 'friends')
    assert.strictEqual(la.friends[0].uuid, b.uuid)
    assert.strictEqual(la.friends[0].status, 'game')
    assert.strictEqual(lb.friends[0].uuid, a.uuid)
    assert.strictEqual(la.outgoing.length, 0)
  })

  await check('Chat: Nachricht an alle Verbindungen, ungelesen gezählt', async () => {
    send(a, { t: 'chat-send', to: b.uuid, text: 'Hallo Bob' })
    await wait(600)
    assert.strictEqual(last(b, 'chat').message.text, 'Hallo Bob')
    assert.strictEqual(last(bLauncher, 'chat').message.text, 'Hallo Bob')
    assert.strictEqual(last(a, 'chat').message.from, a.uuid)
    assert.strictEqual(last(bLauncher, 'unread').unread[a.uuid], 1)
  })

  await check('Chat-Verlauf und gelesen', async () => {
    send(bLauncher, { t: 'chat-history', with: a.uuid })
    send(bLauncher, { t: 'chat-read', with: a.uuid })
    await wait(600)
    assert.strictEqual(last(bLauncher, 'chat-history').messages.at(-1).text, 'Hallo Bob')
    assert.strictEqual(last(bLauncher, 'unread').unread[a.uuid], undefined)
  })

  await check('Presence: Spiel zu, Launcher bleibt', async () => {
    b.ws.close()
    await wait(800)
    const p = got(a, 'presence').filter(x => x.uuid === b.uuid).at(-1)
    assert.strictEqual(p && p.status, 'launcher')
    const presence = await (await fetch(`http://${BASE}/presence?u=${b.uuid}`)).json()
    assert.deepStrictEqual(presence.online, [b.uuid])
  })

  await check('Nachrichten nur an Freunde', async () => {
    const c = await connect('Carol' + stamp)
    send(c, { t: 'chat-send', to: a.uuid, text: 'Spam' })
    await wait(500)
    assert.strictEqual(last(c, 'error').code, 'notfriend')
    assert.ok(!got(a, 'chat').some(x => x.message.text === 'Spam'))
    c.ws.close()
  })

  await check('Einladung: nur mit Server, kommt beim Freund an', async () => {
    send(a, { t: 'invite', to: b.uuid })
    await wait(400)
    assert.strictEqual(last(a, 'error').code, 'noserver')
    send(a, { t: 'server', address: 'play.example.net' })
    send(a, { t: 'invite', to: b.uuid })
    await wait(500)
    const inv = last(bLauncher, 'invite')
    assert.ok(inv && inv.server === 'play.example.net' && inv.from.uuid === a.uuid)
    send(a, { t: 'server', address: 'bad address; rm' })
    send(a, { t: 'invite', to: b.uuid })
    await wait(400)
    assert.strictEqual(last(a, 'error').code, 'noserver')
  })

  await check('Server: Freunde sehen ihn nur, wenn man es erlaubt', async () => {
    const servers = () => got(bLauncher, 'friend-server').filter(x => x.uuid === a.uuid)
    send(a, { t: 'server', address: 'play.example.net' })
    await wait(300)
    assert.strictEqual(servers().length, 0, 'ohne Erlaubnis erfährt niemand etwas')
    send(a, { t: 'server', address: 'Play.Example.net', share: true })
    await wait(300)
    assert.strictEqual(servers().at(-1).server, 'play.example.net')
    const d = await connect('Dora' + stamp)
    assert.strictEqual(last(d, 'friend-server'), undefined, 'Fremde erfahren nichts')
    d.ws.close()
    for (const home of ['192.168.0.5:25565', '172.20.1.1', 'localhost', 'mein-pc', 'nas.local']) {
      send(a, { t: 'server', address: 'play.example.net', share: true })
      send(a, { t: 'server', address: home, share: true })
      await wait(200)
      assert.strictEqual(servers().at(-1).server, null, home)
    }
    send(a, { t: 'server', address: 'play.example.net', share: true })
    send(a, { t: 'server', address: 'play.example.net', share: false })
    await wait(300)
    assert.strictEqual(servers().at(-1).server, null, 'Abschalten nimmt ihn zurück')
  })

  await check('Entfernen', async () => {
    send(a, { t: 'friend-remove', uuid: b.uuid })
    await wait(600)
    assert.strictEqual(last(a, 'friends').friends.length, 0)
    assert.strictEqual(last(bLauncher, 'friends').friends.length, 0)
  })

  await check('Unbekannter Name und sich selbst', async () => {
    send(a, { t: 'friend-add', name: 'x!' })
    await wait(300)
    assert.strictEqual(last(a, 'error').code, 'name')
    send(a, { t: 'friend-add', name: a.name })
    await wait(400)
    assert.strictEqual(last(a, 'error').code, 'self')
  })

  await check('Discord-Rollen: ein Code gilt einmal und nur für den, der ihn geholt hat', async () => {
    const who = async code => { const r = await fetch(`http://${BASE}/who?code=${code}`); return r.ok ? r.json() : r.status }
    const owner = await connect('Lunar_cpvp', 'launcher')
    send(owner, { t: 'link' }); send(a, { t: 'link' })
    await wait(400)
    const { code } = last(owner, 'link')
    assert.strictEqual(last(a, 'link'), undefined, 'das Spiel bekommt keinen Code')
    assert.deepStrictEqual(await who(code), { rank: 'owner', tester: false })
    assert.strictEqual(await who(code), 404)
    assert.strictEqual(await who(''), 404)
    owner.ws.close()
  })

  await check('Ränge: nur der Owner vergibt sie, sie gelten sofort und lassen sich entziehen', async () => {
    const owner = await connect('Lunar_cpvp', 'launcher')
    const set = async (who, name, grant) => { send(who, { t: 'rank-set', id: 1, name, grant }); await wait(400); return last(who, 'rank-set') }
    const list = async () => (await (await fetch(`http://${BASE}/ranks`)).json()).grants
    const key = b.name.toLowerCase()
    assert.ok((await set(a, a.name, { rank: 'staff' })).error, 'Alice darf nichts vergeben')
    assert.ok((await set(owner, b.name, { rank: 'owner' })).error, 'Owner ist nicht vergebbar')
    assert.ok((await set(owner, 'x!', { rank: 'staff' })).error)
    assert.ok((await set(owner, b.name, { rank: 'staff', tester: true, extra: 'x' })).ok)
    const { grantedAt, ...grant } = (await list())[key]
    assert.deepStrictEqual(grant, { username: b.name, rank: 'staff', tester: true })
    assert.strictEqual((await list())[a.name.toLowerCase()], undefined)
    assert.ok(last(bLauncher, 'rank'), 'der Launcher von B erfährt es nicht')
    const again = await connect(b.name)
    assert.strictEqual(again.rank, 'staff')
    assert.ok((await set(again, a.name, { rank: 'staff' })).error, 'Staff darf nichts vergeben')
    assert.ok((await set(owner, b.name, null)).ok)
    assert.strictEqual((await list())[key], undefined)
    again.ws.close(); owner.ws.close()
  })

  await check('Rang zeigen als: nur der Owner darf anders aussehen, als er ist', async () => {
    const owner = await connect('Lunar_cpvp')
    const seen = async (who, look) => {
      send(who, { t: 'loadout', items: [], cape: null, look }); send(who, { t: 'where', room: 'f'.repeat(32) })
      await wait(300)
      const viewer = await connect('Zuschauer')
      send(viewer, { t: 'where', room: 'f'.repeat(32) })
      for (let i = 0; i < 50 && !last(viewer, 'peers')?.peers.some(p => p.uuid === who.uuid); i++) await wait(100)
      const peer = last(viewer, 'peers').peers.find(p => p.uuid === who.uuid)
      viewer.ws.close(); await wait(100)
      return peer.rank
    }
    assert.strictEqual(await seen(owner, 'staff'), 'staff')
    assert.strictEqual(await seen(owner, 'quatsch'), 'owner')
    assert.strictEqual(await seen(owner, 'owner'), 'owner')
    owner.ws.close(); await wait(200)
    const member = await connect('Niemand1')
    assert.strictEqual(await seen(member, 'admin'), 'member')
    member.ws.close()
  })

  await check('Einzelne Cosmetics: Owner und Co-Owner vergeben sie, sonst niemand', async () => {
    const owner = await connect('Lunar_cpvp', 'launcher')
    const say = async (who, m, t = m.t) => { const had = got(who, t).length; send(who, { id: 1, ...m }); for (let n = 0; n < 60 && got(who, t).length === had; n++) await wait(50); await wait(100); return last(who, t) }
    const list = async () => (await (await fetch(`http://${BASE}/ranks`)).json()).cosmetics
    const key = b.name.toLowerCase(), capes = require('../cape-ranks.json')
    const plus = Object.keys(capes).find(c => capes[c].rank === 'crystal_plus' && !capes[c].exact), team = Object.keys(capes).find(c => capes[c].exact)
    const items = [`cape:${plus}`, 'pinguin']
    assert.ok((await say(a, { t: 'gifts-set', name: a.name, items })).error, 'Alice darf nichts vergeben')
    await say(owner, { t: 'rank-set', name: a.name, grant: { rank: 'admin' } })
    assert.ok((await say(a, { t: 'gifts-set', name: b.name, items })).error, 'Admin darf es nicht')
    await say(owner, { t: 'rank-set', name: a.name, grant: { rank: 'co_owner' } })
    assert.ok((await say(a, { t: 'rank-set', name: b.name, grant: { rank: 'staff' } })).error, 'Ränge bleiben beim Owner')
    assert.ok((await say(a, { t: 'gifts-set', name: b.name, items: [`cape:${team}`] })).error, 'Rang-Capes sind nicht vergebbar')
    assert.ok((await say(a, { t: 'gifts-set', name: b.name, items: ['../x'] })).error)
    assert.ok((await say(a, { t: 'gifts-set', name: b.name, items })).ok)
    assert.deepStrictEqual((await list())[key], { username: b.name, items })
    // B wears the cape, C sees it; once it is taken away, no longer.
    const game = await connect(b.name), other = await connect('Zuschauer1')
    const room = 'ab'.repeat(16)
    send(game, { t: 'where', room }); send(other, { t: 'where', room }); await wait(300)
    send(game, { t: 'loadout', cape: plus, items: {} }); await wait(400)
    assert.strictEqual(last(other, 'peer').cape, plus)
    assert.ok((await say(a, { t: 'gifts-set', name: b.name, items: [] })).ok)
    assert.strictEqual((await list())[key], undefined)
    send(game, { t: 'loadout', cape: plus, items: {} }); await wait(400)
    assert.strictEqual(last(other, 'peer').cape, null)
    await say(owner, { t: 'rank-set', name: a.name, grant: null })
    game.ws.close(); other.ws.close(); owner.ws.close()
  })

  await check('Pack-Combos: teilen, sehen, nur eigene löschen, das Team jede', async () => {
    const say = async (c, m) => {
      const id = Math.random(), before = got(c, 'combo').length
      send(c, { ...m, id })
      for (let k = 0; k < 40 && got(c, 'combo').length === before; k++) await wait(50)
      return last(c, 'combo')
    }
    const list = async () => (await (await fetch(`http://${BASE}/combos`)).json()).combos
    const ada = await connect('CoA' + stamp), bob = await connect('CoB' + stamp), boss = await connect('Lunar_cpvp')
    const pack = ('p' + stamp + 'AAAAAAAA').slice(0, 8), parts = { totem: pack, crystal: 'BBBBBBBB' }
    const made = await say(ada, { t: 'combo-share', name: '  Mein\u202e  PvP ', parts })
    assert.ok(made.ok, made.error)
    const seen = (await list()).find(c => c.id === made.combo)
    assert.deepStrictEqual([seen.name, seen.by, seen.parts, seen.uuid], ['Mein PvP', ada.name, parts, undefined])
    assert.match((await say(bob, { t: 'combo-share', name: 'Kopie', parts: { crystal: 'BBBBBBBB', totem: pack } })).error, /gibt es schon/)
    for (const bad of [{}, { totem: '../../x' }, { 'a/b': pack }, [pack], null]) assert.ok((await say(bob, { t: 'combo-share', name: 'x', parts: bad })).error)
    assert.ok((await say(bob, { t: 'combo-share', name: ' ', parts })).error)
    assert.match((await say(bob, { t: 'combo-delete', combo: made.combo })).error, /eigenen/)
    assert.ok((await say(ada, { t: 'combo-delete', combo: made.combo })).ok)
    const again = await say(ada, { t: 'combo-share', name: 'Zwei', parts })
    assert.ok((await say(boss, { t: 'combo-delete', combo: again.combo })).ok)
    assert.ok(!(await list()).some(c => c.id === made.combo))
    for (const c of [ada, bob, boss]) c.ws.close()
  })

  await check('Community-Capes: einreichen, Team gibt frei, alle sehen es, weg ist weg', async () => {
    const zlib = require('zlib'), crypto = require('crypto')
    const chunk = (type, d) => { const b = Buffer.concat([Buffer.from(type), d]), l = Buffer.alloc(4), s = Buffer.alloc(4); l.writeUInt32BE(d.length); s.writeUInt32BE(zlib.crc32(b)); return Buffer.concat([l, b, s]) }
    const png = (w, h, extra) => {
      const head = Buffer.alloc(13); head.writeUInt32BE(w, 0); head.writeUInt32BE(h, 4); head[8] = 8; head[9] = 2
      const raw = Buffer.alloc((w * 3 + 1) * h); for (let y = 0; y < h; y++) crypto.randomFillSync(raw, y * (w * 3 + 1) + 1, w * 3)
      return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', head), ...(extra ? [extra] : []), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]) // noise: as big as it gets
    }
    let asked = 0
    const say = async (who, m) => { const id = ++asked; send(who, { id, ...m }); for (let n = 0; n < 60; n++) { await wait(50); const r = got(who, 'cape').find(x => x.id === id); if (r) { await wait(100); return r } } throw new Error('keine Antwort auf ' + m.t) }
    const list = async () => (await (await fetch(`http://${BASE}/capes`)).json()).capes
    const owner = await connect('Lunar_cpvp', 'launcher'), artist = await connect('Mia' + stamp, 'launcher'), other = await connect('Noah' + stamp, 'launcher')
    const picture = png(160, 256)
    const submit = (p, name = 'Mein Cape') => say(artist, { t: 'cape-submit', name, png: p.toString('base64') })
    assert.ok((await submit(png(64, 32))).error, 'falsche Größe')
    assert.ok((await submit(png(160, 256, chunk('tEXt', Buffer.from('Author\0Mia'))))).error, 'Text im Bild')
    assert.ok((await submit(Buffer.concat([picture, Buffer.from('MZ')]))).error, 'Anhang hinter dem Bild')
    assert.ok((await submit(picture, ' \u200b ')).error, 'ohne Namen')
    const { ok, cape } = await submit(picture)
    assert.ok(ok); assert.match(cape, /^cc-[0-9a-f]{20}$/)
    assert.strictEqual(cape.slice(3), crypto.createHash('sha256').update(picture).digest('hex').slice(0, 20))
    assert.ok((await submit(picture)).error, 'zweimal dasselbe')
    assert.strictEqual(last(owner, 'capes-waiting').by, artist.name)
    assert.strictEqual(last(other, 'capes-waiting'), undefined)
    assert.ok(!(await list()).some(c => c.id === cape), 'vor der Freigabe nicht öffentlich')
    assert.strictEqual((await fetch(`http://${BASE}/cape/${cape}.png`)).status, 404)
    assert.strictEqual((await fetch(`http://${BASE}/cape/${cape}`)).status, 404)
    assert.deepStrictEqual((await say(other, { t: 'cape-list' })).waiting, [])
    assert.ok((await say(other, { t: 'cape-picture', cape })).error, 'Fremde sehen es nicht')
    assert.ok((await say(other, { t: 'cape-decide', cape, yes: true })).error)
    assert.ok((await say(artist, { t: 'cape-decide', cape, yes: true })).error, 'sich selbst freigeben')
    assert.ok((await say(other, { t: 'cape-withdraw', cape })).error)
    assert.strictEqual((await say(owner, { t: 'cape-picture', cape })).png, picture.toString('base64'))
    // A game can't wear it before it is approved.
    const g1 = await connect(artist.name), g2 = await connect(other.name), room = 'ef'.repeat(16)
    send(g1, { t: 'where', room }); send(g2, { t: 'where', room }); await wait(300)
    send(g1, { t: 'loadout', cape, items: {} }); await wait(300)
    assert.strictEqual(last(g2, 'peer').cape, null)
    assert.ok((await say(owner, { t: 'cape-list' })).waiting.some(c => c.id === cape))
    assert.ok((await say(owner, { t: 'cape-decide', cape, yes: true })).ok)
    assert.strictEqual(last(artist, 'cape-decided').cape.state, 'ok')
    assert.deepStrictEqual(Object.keys((await list()).find(c => c.id === cape)).sort(), ['at', 'by', 'id', 'name'])
    assert.ok(Buffer.from(await (await fetch(`http://${BASE}/cape/${cape}`)).arrayBuffer()).equals(picture))
    send(g1, { t: 'loadout', cape, items: {} }); await wait(300)
    assert.strictEqual(last(g2, 'peer').cape, cape)
    // Taken down again: nobody wears it any more, and it can't come back.
    assert.ok((await say(owner, { t: 'cape-decide', cape, yes: false, reason: 'Beleidigend' })).ok)
    await wait(200)
    assert.strictEqual(last(g2, 'peer').cape, null)
    assert.strictEqual((await fetch(`http://${BASE}/cape/${cape}`)).status, 404)
    assert.strictEqual((await say(artist, { t: 'cape-list' })).mine[0].reason, 'Beleidigend')
    assert.match((await submit(picture)).error, /abgelehnt/)
    for (let n = 0; n < 3; n++) assert.ok((await submit(png(160, 256))).ok)
    assert.match((await submit(png(160, 256))).error, /warten schon 3/)
    const mine = (await say(artist, { t: 'cape-list' })).mine.filter(c => c.state === 'waiting')
    assert.ok((await say(artist, { t: 'cape-withdraw', cape: mine[0].id })).ok)
    assert.strictEqual((await say(artist, { t: 'cape-list' })).mine.filter(c => c.state === 'waiting').length, 2)
    // Only a launcher that has signed in may send something this big.
    send(g1, { t: 'cape-submit', name: 'x', png: 'A'.repeat(40000) }); await wait(300)
    assert.strictEqual(g1.closed, 1009)
    for (const c of [owner, artist, other, g2]) c.ws.close()
  })

  await check('Profile: speichern, nur Freunde oder für alle, keine fremden Adressen', async () => {
    const [me, friend, stranger] = await Promise.all(['Pia', 'Paul', 'Pit'].map(n => connect(n + stamp, 'launcher')))
    let asked = 0
    const say = async (who, m) => { const id = ++asked; send(who, { id, ...m }); for (let n = 0; n < 60; n++) { await wait(50); const r = got(who, 'profile').find(x => x.id === id); if (r) return r } throw new Error('keine Antwort auf ' + m.t) }
    const profile = { bio: ' Crystal\nPvP ', links: { discord: 'abc123', youtube: 'https://boese.de', evil: 'x', twitch: 'pia_live' }, version: '1.21.11', playtimeMs: 7200000.5, sessions: 3, frame: 'petals', effect: 'Böse!', colors: ['#ff4fab', '#120008'] }
    const saved = (await say(me, { t: 'profile-set', profile })).profile
    assert.deepStrictEqual(saved, { bio: 'Crystal PvP', pronouns: '', note: '', emoji: null, links: { discord: 'abc123', twitch: 'pia_live' }, version: '1.21.11', ownVersion: false, showTime: true, playtimeMs: 7200000, sessions: 3, open: false, frame: 'petals', effect: null, banner: null, plate: null, nameStyle: null, show: ['name', 'avatar', 'banner', 'frame', 'plate', 'tag', 'badges'], colors: ['#ff4fab', '#120008'], card: null, discord: null })
    assert.deepStrictEqual((await say(me, { t: 'profile-get' })).profile, saved)
    const closed = await say(stranger, { t: 'profile-get', name: me.name })
    assert.ok(closed.hidden && !closed.profile && !closed.status)
    send(me, { t: 'friend-add', name: friend.name }); await wait(300)
    send(friend, { t: 'friend-accept', uuid: me.uuid }); await wait(300)
    const seen = await say(friend, { t: 'profile-get', uuid: me.uuid })
    assert.ok(seen.friend && seen.status === 'launcher' && seen.profile.bio === 'Crystal PvP')
    assert.deepStrictEqual([seen.profile.frame, seen.profile.effect, seen.profile.colors], ['petals', null, ['#ff4fab', '#120008']])
    await wait(200)
    assert.strictEqual(got(friend, 'friends').at(-1).friends.find(f => f.uuid === me.uuid).frame, 'petals')
    assert.match((await say(stranger, { t: 'profile-clear', uuid: me.uuid })).error, /Team/)
    // The card: cleaned, seen by friends, and kept when an older launcher saves without knowing it
    await say(me, { t: 'profile-set', profile: { ...profile, card: { style: 'neon', pose: '../x', show: ['cape', 'evil', 'playtime'], line: ' Hallo\nihr ', more: 1 } } })
    const card = { style: 'neon', pose: null, show: ['playtime', 'cape'], line: 'Hallo ihr' }
    assert.deepStrictEqual((await say(friend, { t: 'profile-get', uuid: me.uuid })).profile.card, card)
    assert.deepStrictEqual((await say(me, { t: 'profile-set', profile })).profile.card, card)
    // Discord: only what the bot says about a good pass, never what the launcher claims
    assert.strictEqual((await say(me, { t: 'profile-set', profile: { ...profile, discord: { id: '1'.repeat(18), name: 'Falsch' } } })).profile.discord, null)
    for (const pass of ['2'.repeat(80), '3'.repeat(80), 'x', 'http://boese.de']) assert.match((await say(me, { t: 'profile-discord', pass })).error, /Discord/)
    const linked = (await say(me, { t: 'profile-discord', pass: '1'.repeat(80) })).profile
    assert.deepStrictEqual(linked.discord, { id: '1185978140741349407', name: 'Pia', user: 'pia', avatar: 'a'.repeat(32), banner: null, color: '#0000ff', deco: 'a_' + 'b'.repeat(32), plate: 'nameplates/x/', plateColor: 'rose', tag: { text: 'LUCK', guild: '1483524603484573856', badge: 'c'.repeat(32) }, flags: 64, boost: true, joined: 5 })
    assert.strictEqual(linked.bio, 'Crystal PvP')
    await say(me, { t: 'profile-set', profile: { ...profile, note: 'Heute PvP', emoji: '🌸', plate: 'grove', show: ['tag', 'x'] } }); await wait(200)
    const row = got(friend, 'friends').at(-1).friends.find(f => f.uuid === me.uuid)
    assert.deepStrictEqual([row.note, row.emoji, row.plate, row.tag?.text, row.deco, row.dcPlate], ['Heute PvP', '🌸', 'grove', 'LUCK', undefined, undefined])
    assert.strictEqual((await say(me, { t: 'profile-set', profile: { ...profile, emoji: '<b>' } })).profile.emoji, null)
    assert.strictEqual((await say(me, { t: 'profile-discord', pass: null })).profile.discord, null)
    // friends you both have
    send(stranger, { t: 'friend-add', name: friend.name }); await wait(300)
    send(friend, { t: 'friend-accept', uuid: stranger.uuid }); await wait(300)
    assert.strictEqual((await say(stranger, { t: 'profile-get', name: me.name })).both, undefined)
    await say(me, { t: 'profile-set', profile: { ...profile, open: true } })
    assert.deepStrictEqual((await say(stranger, { t: 'profile-get', name: me.name })).both, [friend.name])
    await say(me, { t: 'profile-set', profile: { ...profile, open: true, showTime: false } })
    const open = await say(stranger, { t: 'profile-get', name: me.name.toUpperCase() })
    assert.strictEqual(open.profile.playtimeMs, 0)
    assert.match((await say(stranger, { t: 'profile-get', name: 'gibtsnicht' })).error, /kennt Blossom/)
    for (const c of [me, friend, stranger]) c.ws.close()
  })

  await check('Emotes: auch ohne Rang sehen andere sie', async () => {
    const [c, d] = [await connect('Emil' + stamp), await connect('Enno' + stamp)]
    for (const x of [c, d]) send(x, { t: 'where', room: 'ee'.repeat(8) })
    await wait(300); send(c, { t: 'emote', id: 'SPARKLER' }); await wait(300)
    assert.strictEqual(last(d, 'emote').id, 'SPARKLER')
    c.ws.close(); d.ws.close()
  })

  a.ws.close(); bLauncher.ws.close()
  // The whole tree first: once the shell on top is gone, wrangler and workerd under it stay for good.
  if (process.platform === 'win32') spawnSync('taskkill', ['/F', '/T', '/PID', String(dev.pid)])
  else dev.kill()
  console.log(failures ? `${failures} FAILED` : 'ALL PASS')
  process.exit(failures ? 1 : 0)
})().catch(err => { console.error(err); process.exit(1) })
