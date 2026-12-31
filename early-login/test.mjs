// node test.mjs: sign-in, launcher ticket and invite, with Discord played by a fake fetch
import assert from 'assert'
import worker, { ticket, announce, spamFilter, syncRoles } from './index.js'
const file = { 'info.json': JSON.stringify({ name: 'B.exe', size: 6, parts: 2 }), part0: 'abc', part1: 'def', 'latest.yml': 'version: 9', 'update.json': JSON.stringify({ name: 'U.exe', size: 2, parts: 1, sha256: 'ab'.repeat(32) }), up0: 'up' }
globalThis.FixedLengthStream = class extends TransformStream { constructor() { super() } }
const env = { CLIENT_ID: 'id', CLIENT_SECRET: 'geheim', BOT_TOKEN: 'bot', GUILD: '1', CHANNEL: '2', ROLE_NAME: 'Early Access', ASSETS: { fetch: async u => new Response(file[u.split('/').pop()]) } }
const roles = [{ id: '1', name: '@everyone' }, { id: '77', name: 'early access' }]
let member, code = 200, list = roles, invites = 0, posts = [], rules = [], changes = []
globalThis.fetch = async (url, init) => {
  if (url.endsWith('/token')) return Response.json({ access_token: 'a' })
  if (url.endsWith('/users/@me')) return Response.json({ id: '42' })
  if (url.includes('/who?code=')) return url.endsWith('a'.repeat(32)) ? Response.json({ rank: 'staff', tester: true }) : new Response(null, { status: 404 })
  assert.equal(init.headers.authorization, 'Bot bot')
  if (url.endsWith('/users/42')) return Response.json({ id: '42', username: 'pia', global_name: 'Pia', avatar: 'ab', public_flags: 64, accent_color: 255, avatar_decoration_data: { asset: 'a_1' }, collectibles: { nameplate: { asset: 'nameplates/x/', palette: 'rose' } }, primary_guild: { identity_enabled: true, tag: 'LUCK', identity_guild_id: '7', badge: 'cd' }, email: 'geheim@x' })
  if (url.includes('/channels/5/messages')) { if (init.body) posts.push({ author: { id: 'id' }, ...JSON.parse(init.body) }); return Response.json(posts, { status: code }) }
  if (/members\/42\/roles\/\d+$/.test(url)) { changes.push(init.method + url.split('/').pop()); return new Response(null, { status: 204 }) }
  if (url.endsWith('/roles') && init.method === 'POST') { const r = { id: String(900 + list.length), ...JSON.parse(init.body) }; list.push(r); return Response.json(r) }
  if (url.endsWith('/auto-moderation/rules')) { if (init.body) rules.push(JSON.parse(init.body)); return Response.json(rules, { status: code }) }
  if (url.endsWith('/roles')) return Response.json(list)
  if (url.endsWith('/channels/2/invites')) { invites++; assert.equal(JSON.parse(init.body).max_age, 0); return Response.json({ code: 'neu' }, { status: code }) }
  assert(url.endsWith('/guilds/1/members/42'), url)
  return Response.json(member, { status: code })
}
const get = (path, cookie = '') => worker.fetch(new Request('https://early.test' + path, { headers: { cookie } }), env)
const back = (app = '0') => get('/callback?code=c&state=abc', `state=abc.${app}`)
const ok = async x => (await (await get('/check?ticket=' + x)).json()).ok

const start = await get('/login?app=5000'), to = new URL(start.headers.get('location'))
assert(start.headers.get('set-cookie').startsWith(`state=${to.searchParams.get('state')}.5000;`) && !to.href.includes('geheim'))
assert((await get('/login?app=5000@evil.com')).headers.get('set-cookie').includes('.0;'))

member = { roles: ['5', '77'] }
const web = await back(), dl = /dl=([^;]+)/.exec(web.headers.get('set-cookie'))[1]
assert.equal(await (await get('/download', 'dl=' + dl)).text(), 'abcdef')
{ const full = file['info.json']; file['info.json'] = '{}'; assert.equal((await get('/download', 'dl=' + dl)).status, 503); file['info.json'] = full }
const app = new URL((await back('5000')).headers.get('location')), t = app.searchParams.get('ticket')
assert.equal(app.host, '127.0.0.1:5000')
assert(await ok(t))
for (const bad of [dl, '', 'x', t.replace('.42.', '.43.'), '9' + t.slice(1), await ticket(env, 'app', '42', -1), await ticket({ CLIENT_SECRET: 'anders' }, 'app', '42', 1e6)]) assert.equal(await ok(bad), false, bad)
const update = (file, x) => worker.fetch(new Request('https://early.test/update/' + file, { headers: { authorization: 'Bearer ' + x } }), env)
assert.equal(await (await update('latest.yml', t)).text(), 'version: 9')
assert.equal(await (await update('U.exe', t)).text(), 'up')
assert.equal((await update('part0', t)).status, 404)
for (const bad of [dl, '', 'x']) assert.equal((await update('U.exe', bad)).status, 403)
// the small installer loads the big one by its checksum
assert.equal(await (await get(`/get/${'ab'.repeat(32)}/0`)).text(), 'up')
assert.equal((await get(`/get/${'ab'.repeat(32)}/1`)).status, 404)
assert.equal((await get(`/get/${'cd'.repeat(32)}/0`)).status, 410)
assert.equal((await get('/get/x/0')).status, 302)
for (const bad of [t, 'x']) assert.equal((await get('/download', 'dl=' + bad)).headers.get('location'), '/login')

// a Discord profile: only with a pass, and a pass opens nothing else
{ const ask = x => worker.fetch(new Request('https://early.test/card-pass', { headers: { authorization: 'Bearer ' + x } }), env)
  const { pass } = await (await ask(t)).json(), c = await (await get('/card?pass=' + pass)).json()
  assert.deepEqual([c.id, c.name, c.user, c.deco, c.plate, c.tag, c.flags, c.color, c.boost], ['42', 'Pia', 'pia', 'a_1', 'nameplates/x/', { text: 'LUCK', guild: '7', badge: 'cd' }, 64, 255, false])
  assert(!JSON.stringify(c).includes('geheim'))
  for (const bad of [t, dl, '', pass.replace('.42.', '.43.')]) assert.equal((await get('/card?pass=' + bad)).status, 403)
  assert.equal((await ask(pass)).status, 403); assert.equal(await ok(pass), false) }

// the role is taken away, or doesn't exist: the ticket stops working at once
for (const r of [['7'], []]) { member = { roles: r }; assert.equal((await back()).status, 403); assert.equal(await ok(t), false); assert.equal((await update('U.exe', t)).status, 403) }
member = { roles: ['77'] }; list = [roles[0]]; assert.equal((await back()).status, 403); list = roles
code = 404; assert.equal((await back()).status, 403); assert.equal(await ok(t), false)
code = 500; assert.equal((await back()).status, 502); assert.equal((await get('/check?ticket=' + t)).status, 503)
assert.equal((await get('/discord')).headers.get('location'), 'https://lunar0710.github.io/Blossom-client-Main/')
code = 200
for (let i = 0; i < 3; i++) assert.equal((await get('/discord')).headers.get('location'), 'https://discord.gg/neu')
assert.equal(invites, 2)
for (const c of ['', 'state=other.0', 'xstate=abc.0']) assert.equal((await get('/callback?code=c&state=abc', c)).status, 400)
// news: once per version, never when the channel can't be read or the version is old
const news = (version, date = Date.now()) => { file['news.json'] = JSON.stringify({ version, date, title: 'T', points: ['a'], note: 'n' }) }
news('1'); await announce(env); assert.equal(posts.length, 0); env.NEWS = '5'
for (let i = 0; i < 3; i++) await announce(env); assert.equal(posts.length, 1)
news('2'); code = 403; await assert.rejects(announce(env)); code = 200; assert.equal(posts.length, 1)
await announce(env); await announce(env); assert.equal(posts.length, 2)
news('3', Date.now() - 2 * 864e5); await announce(env); assert.equal(posts.length, 2)
// spam filter: each kind is made once, and one that is already there stays as it is
rules = [{ trigger_type: 3, enabled: false }]; await spamFilter(env); await spamFilter(env)
assert.deepEqual(rules.map(r => r.trigger_type), [3, 5]); assert.equal(rules[0].enabled, false)
code = 403; await assert.rejects(spamFilter(env)); code = 200
// roles: made when missing and without rights, given once, only Blossom+ is taken away, nothing without both proofs
{
  const kept = member; list = [...roles, { id: '50', name: 'staff ' }, { id: '51', name: 'Blossom+' }]; member = { roles: ['77', '51'] }
  const app2 = await ticket(env, 'app', '42', 1e6), ask = (t, c) => worker.fetch(new Request(`https://early.test/roles?ticket=${t}&code=${c}`), { ...env, SERVER: 'https://server.test' })
  for (const [t, c] of [[app2, 'b'.repeat(32)], [app2, 'x'], ['x', 'a'.repeat(32)], [dl, 'a'.repeat(32)]]) assert.equal((await ask(t, c)).status, 403)
  assert.deepEqual(changes, [])
  assert.equal((await ask(app2, 'a'.repeat(32))).status, 200)
  const tester = list.find(r => r.name === 'Tester'); assert.equal(tester.permissions, '0')
  assert.deepEqual(changes, ['PUT50', 'PUT' + tester.id])
  changes = []; member = { roles: ['50', '51'] }; await syncRoles(env, '42', { rank: 'member' }); assert.deepEqual(changes, ['DELETE51'])
  changes = []; await syncRoles(env, '42', { rank: 'owner' }); assert.deepEqual(changes, [])
  member = kept; list = roles
}
{ // CurseForge: only with a ticket, only the two questions, and the key never leaves
  const app3 = await ticket(env, 'app', '42', 1e6), before = globalThis.fetch, asked = []
  const q = (path, t = app3, key = 'schluessel') => worker.fetch(new Request('https://early.test/curse/' + path, { headers: { authorization: 'Bearer ' + t } }), { ...env, CURSE_KEY: key })
  globalThis.fetch = async (url, init) => {
    asked.push(new URL(url)); assert.equal(init.headers['x-api-key'], 'schluessel')
    return Response.json(url.includes('/files') ? { data: [
      { id: 1, displayName: 'alt', fileName: 'a.jar', gameVersions: [], fileDate: '2025', downloadUrl: null, hashes: [] },
      { id: 2, displayName: 'neu', fileName: 'b.jar', gameVersions: [], fileDate: '2026', downloadUrl: 'https://edge.forgecdn.net/b.jar', hashes: [{ algo: 1, value: 'ab' }, { algo: 2, value: 'cd' }] }] }
      : { data: [{ id: 7, name: 'JEI', summary: 's', logo: null, downloadCount: 5, authors: [{ name: 'mezz' }], links: { websiteUrl: 'https://www.curseforge.com/minecraft/mc-mods/jei' } }], pagination: { totalCount: 99999 } })
  }
  assert.equal((await q('search?type=mod&version=1.21.11', 'x')).status, 403)
  assert.equal((await q('search?type=mod&version=1.21.11', app3, '')).status, 501)
  for (const bad of ['search?type=toString&version=1.21.11', 'search?type=mod', 'files?type=mod&version=1.21.11&id=../games']) assert.equal((await q(bad)).status, 400)
  assert.equal(asked.length, 0)
  const found = await (await q('search?type=mod&version=1.21.11&loader=fabric&q=jei&offset=40')).json()
  assert(found.totalHits === 10000 && found.hits[0].project_id === '7' && found.hits[0].author === 'mezz')
  const p = asked[0].searchParams; assert(p.get('classId') === '6' && p.get('modLoaderType') === '4' && p.get('index') === '40' && p.get('searchFilter') === 'jei')
  const { files } = await (await q('files?type=shader&version=1.21.11&loader=fabric&id=7')).json()
  assert(files[0].id === '2' && files[0].sha1 === 'ab' && files[1].url === null && !asked[1].searchParams.has('modLoaderType') && asked[1].pathname === '/v1/mods/7/files')
  globalThis.fetch = before
}
console.log('ok')
