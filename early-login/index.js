// Blossom Helper, the Discord bot. Three jobs, both without storing or logging anything:
// - Early Access: sign in with Discord, and whoever has the role gets the installer (website)
//   or a ticket that opens the beta (launcher). The launcher asks again at every start.
// - /discord always leads to a working invite; if the old one is gone the bot makes a new one.
// - A new version is announced once in the news channel (scheduled, news.json).
const API = 'https://discord.com/api/v10', SITE = 'https://lunar0710.github.io/Blossom-client-Main/'
const MINUTES = 60e3, DAYS = 864e5
const headers = { 'cache-control': 'no-store', 'referrer-policy': 'no-referrer', 'content-security-policy': "default-src 'none'; style-src 'unsafe-inline'", 'x-content-type-options': 'nosniff' }
const cookie = (name, value, seconds) => `${name}=${value}; Max-Age=${seconds}; Path=/; HttpOnly; Secure; SameSite=Lax`
const read = (req, name) => new RegExp(`(?:^|;\\s*)${name}=([\\w.-]+)`).exec(req.headers.get('cookie') ?? '')?.[1]
const go = (location, ...cookies) => { const h = new Headers({ ...headers, location }); cookies.forEach(c => h.append('set-cookie', c)); return new Response(null, { status: 302, headers: h }) }

const page = (title, text, status, again = 'Anderes Konto anmelden') => new Response(`<!doctype html><html lang="de"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Blossom Early Access</title>
<style>body{margin:0;min-height:100vh;display:grid;place-items:center;background:#120812;color:#fbf3f8;font:18px/1.55 system-ui,sans-serif}main{max-width:440px;padding:24px}h1{font-size:34px;line-height:1.15;margin:0}p{color:#b9a3b2;margin:16px 0 28px}a{color:#fbf3f8}.go{display:inline-block;margin-right:20px;padding:13px 22px;border-radius:9px;background:#ff4fab;color:#1c0411;font-weight:650;text-decoration:none}</style>
<main><h1>${title}</h1><p>${text}</p><a class="go" href="/login">${again}</a><a href="${SITE}">Zur Website</a></main></html>`,
  { status, headers: { ...headers, 'content-type': 'text/html; charset=utf-8' } })

const agent = { 'user-agent': 'BlossomHelper/1' }
// What the bot sees or does on the server; null when the answer is a 404. Throws when Discord has trouble.
async function bot(env, path, body) {
  const r = await fetch(API + path, { headers: { ...agent, authorization: 'Bot ' + env.BOT_TOKEN, 'content-type': 'application/json' }, ...body && { method: 'POST', body: JSON.stringify(body) } })
  if (r.status === 404) return null
  if (!r.ok) throw new Error('discord ' + r.status)
  return r.json()
}
/** true, false (role missing) or null (not on the server). */
async function early(env, user) {
  const [member, roles] = await Promise.all([bot(env, `/guilds/${env.GUILD}/members/${user}`), bot(env, `/guilds/${env.GUILD}/roles`)])
  const role = roles.find(r => r.name.trim().toLowerCase() === env.ROLE_NAME.toLowerCase())
  return member && !!role && member.roles.includes(role.id)
}
let invite = { url: '', until: 0 }
async function inviteLink(env) {
  // unique: false hands back the invite the bot made before, as long as it still exists.
  if (invite.until < Date.now()) invite = { url: 'https://discord.gg/' + (await bot(env, `/channels/${env.CHANNEL}/invites`, { max_age: 0, max_uses: 0, unique: false })).code, until: Date.now() + 5 * MINUTES }
  return invite.url
}

// A ticket is "<until>.<Discord id>.<signature>"; use says what it is good for, so a download ticket never opens the launcher.
const key = env => crypto.subtle.importKey('raw', new TextEncoder().encode('ticket:' + env.CLIENT_SECRET), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign', 'verify'])
const bytes = (use, until, user) => new TextEncoder().encode([use, until, user].join(':'))
export async function ticket(env, use, user, ms) {
  const until = Date.now() + ms, sig = new Uint8Array(await crypto.subtle.sign('HMAC', await key(env), bytes(use, until, user)))
  return `${until}.${user}.` + [...sig].map(b => b.toString(16).padStart(2, '0')).join('')
}
/** The Discord id a ticket was made for, or null. */
async function holder(env, use, t) {
  const m = /^(\d{13})\.(\d{1,20})\.([0-9a-f]{64})$/.exec(t ?? '')
  if (!m || +m[1] < Date.now()) return null
  return await crypto.subtle.verify('HMAC', await key(env), Uint8Array.from(m[3].match(/../g), h => parseInt(h, 16)), bytes(use, m[1], m[2])) ? m[2] : null
}

async function download(env, info = 'info.json', prefix = 'part') {
  // Cloudflare takes files up to 25 MB, so pack.mjs cuts the installer into parts and they are joined here.
  const part = name => env.ASSETS.fetch('https://files/' + name)
  const { name, size, parts } = await (await part(info)).json()
  if (!parts) return page('Gleich geht es los', 'Der neue Installer wird gerade hochgeladen. Schau in ein paar Minuten noch mal vorbei.', 503, 'Noch mal versuchen')
  const { readable, writable } = new FixedLengthStream(size)
  const send = async () => {
    for (let i = 0; i < parts; i++) {
      const r = await part(prefix + i)
      if (!r.ok) throw new Error('part ' + i)
      await r.body.pipeTo(writable, { preventClose: true })
    }
    await writable.close()
  }
  send().catch(e => writable.abort(e).catch(() => {}))
  return new Response(readable, { headers: { ...headers, 'content-type': 'application/octet-stream', 'content-disposition': `attachment; filename="${name}"` } })
}

/** Posts news.json, unless the bot's own post about that version is already in the channel. That post is the only memory, so if it can't be read nothing is sent. */
export async function announce(env) {
  if (!env.NEWS) return
  const news = await (await env.ASSETS.fetch('https://files/news.json')).json().catch(() => null)
  // A day later it is no news any more, and the post may have scrolled out of the last 100.
  if (!news?.version || Date.now() - news.date > DAYS) return
  const posts = await bot(env, `/channels/${env.NEWS}/messages?limit=100`)
  if (!posts || posts.some(m => m.author.id === env.CLIENT_ID && m.embeds?.some(e => e.footer?.text === news.version))) return
  await bot(env, `/channels/${env.NEWS}/messages`, {
    embeds: [{ title: news.title, url: SITE, color: 0xff4fab, description: news.points.map(p => '- ' + p).join('\n') + `\n\n${news.note} ${SITE}`, footer: { text: news.version } }],
    allowed_mentions: { parse: [] },
  })
}

export default {
  scheduled: (_, env) => announce(env),
  async fetch(req, env) {
    const url = new URL(req.url), redirect_uri = url.origin + '/callback'
    if (req.method !== 'GET') return new Response(null, { status: 405 })

    if (url.pathname === '/login') {
      // The launcher waits on a port of its own PC and names it here.
      const app = /^\d{4,5}$/.test(url.searchParams.get('app') ?? '') ? url.searchParams.get('app') : '0'
      const state = crypto.randomUUID()
      return go('https://discord.com/oauth2/authorize?' + new URLSearchParams({ client_id: env.CLIENT_ID, response_type: 'code', redirect_uri, scope: 'identify', state }), cookie('state', state + '.' + app, 600))
    }

    if (url.pathname === '/callback') {
      const [state, app] = (read(req, 'state') ?? '').split('.'), code = url.searchParams.get('code')
      if (!code || !state || url.searchParams.get('state') !== state) return page('Anmeldung abgebrochen', 'Fang noch mal an, dann klappt es.', 400, 'Mit Discord anmelden')
      const token = await fetch(API + '/oauth2/token', { method: 'POST', headers: agent, body: new URLSearchParams({ client_id: env.CLIENT_ID, client_secret: env.CLIENT_SECRET, grant_type: 'authorization_code', code, redirect_uri }) }).then(r => r.ok ? r.json() : null).catch(() => null)
      const me = token && await fetch(API + '/users/@me', { headers: { ...agent, authorization: 'Bearer ' + token.access_token } }).then(r => r.ok ? r.json() : null).catch(() => null)
      const has = me?.id ? await early(env, me.id).catch(() => undefined) : undefined
      if (has === null) return page('Du bist nicht auf unserem Discord', 'Early Access bekommst du dort als Rolle. <a href="/discord">Zum Discord</a>', 403)
      if (has === undefined) return page('Das hat nicht geklappt', 'Discord hat nicht geantwortet. Versuch es gleich noch mal.', 502, 'Noch mal versuchen')
      if (!has) return page('Noch kein Early Access', 'Dir fehlt auf unserem Discord die Rolle für Early Access.', 403)
      if (app !== '0') return go(`http://127.0.0.1:${app}/?ticket=${await ticket(env, 'app', me.id, 30 * DAYS)}`, cookie('state', '', 0))
      return go('/download', cookie('state', '', 0), cookie('dl', await ticket(env, 'dl', me.id, 30 * MINUTES), 1800))
    }

    if (url.pathname === '/check') {
      const user = await holder(env, 'app', url.searchParams.get('ticket'))
      try { return Response.json({ ok: !!user && await early(env, user) === true }, { headers }) } catch { return new Response(null, { status: 503 }) }
    }
    // The launcher's updater: electron-updater reads latest.yml, then loads the file it names.
    if (url.pathname.startsWith('/update/')) {
      const user = await holder(env, 'app', /^Bearer (\S+)$/.exec(req.headers.get('authorization') ?? '')?.[1])
      try { if (!user || await early(env, user) !== true) return new Response(null, { status: 403, headers }) } catch { return new Response(null, { status: 503 }) }
      if (url.pathname === '/update/latest.yml') return new Response((await env.ASSETS.fetch('https://files/latest.yml')).body, { headers: { ...headers, 'content-type': 'text/yaml' } })
      if (url.pathname === '/update/rust.zip') return download(env, 'rust.json', 'rs')
      return url.pathname.endsWith('.exe') ? download(env, 'update.json', 'up') : new Response(null, { status: 404 })
    }
    if (url.pathname === '/discord') return go(await inviteLink(env).catch(() => SITE))
    if (url.pathname === '/download') return await holder(env, 'dl', read(req, 'dl')) ? download(env) : go('/login')
    return go(SITE)
  },
}
