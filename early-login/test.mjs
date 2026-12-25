// node test.mjs: sign-in, launcher ticket and invite, with Discord played by a fake fetch
import assert from 'assert'
import worker, { ticket, announce } from './index.js'
const file = { 'info.json': JSON.stringify({ name: 'B.exe', size: 6, parts: 2 }), part0: 'abc', part1: 'def', 'latest.yml': 'version: 9', 'update.json': JSON.stringify({ name: 'U.exe', size: 2, parts: 1 }), up0: 'up' }
globalThis.FixedLengthStream = class extends TransformStream { constructor() { super() } }
const env = { CLIENT_ID: 'id', CLIENT_SECRET: 'geheim', BOT_TOKEN: 'bot', GUILD: '1', CHANNEL: '2', ROLE_NAME: 'Early Access', ASSETS: { fetch: async u => new Response(file[u.split('/').pop()]) } }
const roles = [{ id: '1', name: '@everyone' }, { id: '77', name: 'early access' }]
let member, code = 200, list = roles, invites = 0, posts = []
globalThis.fetch = async (url, init) => {
  if (url.endsWith('/token')) return Response.json({ access_token: 'a' })
  if (url.endsWith('/users/@me')) return Response.json({ id: '42' })
  assert.equal(init.headers.authorization, 'Bot bot')
  if (url.includes('/channels/5/messages')) { if (init.body) posts.push({ author: { id: 'id' }, ...JSON.parse(init.body) }); return Response.json(posts, { status: code }) }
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
for (const bad of [t, 'x']) assert.equal((await get('/download', 'dl=' + bad)).headers.get('location'), '/login')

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
console.log('ok')
