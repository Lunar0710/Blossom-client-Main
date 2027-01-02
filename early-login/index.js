// Blossom Helper, the Discord bot. Six jobs, all without storing or logging anything:
// - Early Access: sign in with Discord, and whoever has the role gets the installer (website)
//   or a ticket that opens the beta (launcher). The launcher asks again at every start.
// - /discord always leads to a working invite; if the old one is gone the bot makes a new one.
// - Spam in the chat is stopped by Discord's own filter, which the bot switches on (spamFilter).
// - Whoever has a rank in the client gets the same role on Discord (syncRoles).
// - A player can show their Discord profile in Blossom (card): the bot reads what everybody there sees anyway.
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
async function bot(env, path, body, method = body ? 'POST' : 'GET') {
  const r = await fetch(API + path, { headers: { ...agent, authorization: 'Bot ' + env.BOT_TOKEN, 'content-type': 'application/json' }, method, ...body && { body: JSON.stringify(body) } })
  if (r.status === 404) return null
  if (!r.ok) throw new Error('discord ' + r.status)
  return r.status === 204 ? true : r.json()
}
/** What everybody sees of a member's Discord profile. Their text and profile effect are not open to bots. */
export async function card(env, id) {
  const [u, m] = await Promise.all([bot(env, `/users/${id}`), bot(env, `/guilds/${env.GUILD}/members/${id}`)])
  if (!u) return null
  const plate = u.collectibles?.nameplate, tag = u.primary_guild
  return {
    id, name: u.global_name ?? u.username, user: u.username, avatar: u.avatar, banner: u.banner, color: u.accent_color ?? null,
    deco: u.avatar_decoration_data?.asset ?? null, plate: plate?.asset ?? null, plateColor: plate?.palette ?? null,
    tag: tag?.identity_enabled && tag.tag ? { text: tag.tag, guild: tag.identity_guild_id, badge: tag.badge } : null,
    flags: u.public_flags ?? 0, boost: !!m?.premium_since, joined: Date.parse(m?.joined_at) || null,
  }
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
    embeds: [{ title: news.title, url: SITE, color: 0xff4fab, description: news.points.map(p => '- ' + p).join('\n') + `\n\n${news.note ?? 'Den Download gibt es hier:'} ${SITE}`, footer: { text: news.version } }],
    allowed_mentions: { parse: [] },
  })
}

/**
 * Discord's own spam filter, switched on for the whole server: spam is held back before anyone sees it, and
 * whoever pings many people at once is muted for ten minutes. Needs "Server verwalten" and "Mitglieder im Timeout".
 * To switch a rule off, turn it off in the server settings (AutoMod); one that is there is never touched again.
 */
export async function spamFilter(env) {
  const rules = await bot(env, `/guilds/${env.GUILD}/auto-moderation/rules`)
  if (!rules) return
  const block = { type: 1, metadata: { custom_message: 'Das sieht nach Spam aus. Schreib es bitte anders.' } }
  const wanted = [
    { name: 'Blossom: Spam', trigger_type: 3, actions: [block] },
    { name: 'Blossom: Massen-Pings', trigger_type: 5, trigger_metadata: { mention_total_limit: 6, mention_raid_protection_enabled: true }, actions: [block, { type: 3, metadata: { duration_seconds: 600 } }] },
  ]
  // Discord allows one rule of each of these kinds.
  for (const rule of wanted) if (!rules.some(r => r.trigger_type === rule.trigger_type)) await bot(env, `/guilds/${env.GUILD}/auto-moderation/rules`, { ...rule, event_type: 1, enabled: true })
}

/** The client's ranks as Discord roles: name and colour. The owner's is not the bot's to give. */
const ROLES = {
  co_owner: ['Co-Owner', 0xf5455b], admin: ['Admin', 0xf57c3d], staff: ['Staff', 0x34d399], developer: ['Developer', 0xa35bf5],
  media: ['Media', 0xf56ba0], crystal_plus: ['Blossom+', 0xff4fab], tester: ['Tester', 0x9b8cff],
}
/**
 * Gives a member the roles of their rank in the client. A missing role is made, without any rights of its own.
 * Only Blossom+ is taken away again, because it runs out; team roles somebody gave by hand stay.
 * Needs "Rollen verwalten", and the bot's own role above these.
 */
export async function syncRoles(env, user, { rank, tester }) {
  const [member, roles] = await Promise.all([bot(env, `/guilds/${env.GUILD}/members/${user}`), bot(env, `/guilds/${env.GUILD}/roles`)])
  if (!member) return
  const find = id => roles.find(r => r.name.trim().toLowerCase() === ROLES[id][0].toLowerCase())
  for (const id of [ROLES[rank] && rank, tester && 'tester'].filter(Boolean)) {
    const role = find(id) ?? await bot(env, `/guilds/${env.GUILD}/roles`, { name: ROLES[id][0], color: ROLES[id][1], permissions: '0' })
    if (!member.roles.includes(role.id)) await bot(env, `/guilds/${env.GUILD}/members/${user}/roles/${role.id}`, null, 'PUT')
  }
  const plus = find('crystal_plus')
  if (rank === 'member' && plus && member.roles.includes(plus.id)) await bot(env, `/guilds/${env.GUILD}/members/${user}/roles/${plus.id}`, null, 'DELETE')
}

/**
 * The launcher's CurseForge search. CurseForge wants a key with every question and that key must stay secret,
 * so the question goes through here: npx wrangler secret put CURSE_KEY. Only these two questions are passed on.
 */
const CURSE = 'https://api.curseforge.com/v1/mods/', CLASSES = { mod: 6, resourcepack: 12, shader: 6552 }, LOADERS = { forge: 1, fabric: 4, quilt: 5, neoforge: 6 }
export async function curse(env, what, q) {
  const type = q.get('type'), version = q.get('version') ?? ''
  if (!env.CURSE_KEY) return new Response(null, { status: 501, headers })
  if (!Object.hasOwn(CLASSES, type) || !/^[\w.-]{1,20}$/.test(version)) return new Response(null, { status: 400, headers })
  const ask = new URLSearchParams({ gameVersion: version }), loader = q.get('loader')
  if (type === 'mod' && Object.hasOwn(LOADERS, loader)) ask.set('modLoaderType', LOADERS[loader])
  let path
  if (what === 'search') {
    path = 'search'
    // Sorted by downloads; CurseForge gives out the first 10000.
    const set = { gameId: 432, classId: CLASSES[type], searchFilter: (q.get('q') ?? '').slice(0, 80), sortField: 6, sortOrder: 'desc', pageSize: 40, index: Math.min(9960, Math.max(0, parseInt(q.get('offset')) || 0)) }
    for (const k in set) ask.set(k, set[k])
  } else {
    if (!/^\d{1,10}$/.test(q.get('id') ?? '')) return new Response(null, { status: 400, headers })
    path = q.get('id') + '/files'
    ask.set('pageSize', 50)
  }
  const r = await fetch(CURSE + path + '?' + ask, { headers: { ...agent, accept: 'application/json', 'x-api-key': env.CURSE_KEY }, cf: { cacheTtl: 600, cacheEverything: true } }).catch(() => null)
  if (!r?.ok) return new Response(null, { status: 502, headers })
  const { data, pagination } = await r.json()
  return Response.json(what === 'search' ? {
    totalHits: Math.min(10000, pagination.totalCount),
    hits: data.map(m => ({ project_id: String(m.id), title: m.name, description: m.summary, icon_url: m.logo?.thumbnailUrl || null, downloads: m.downloadCount, author: m.authors?.[0]?.name ?? '', url: m.links?.websiteUrl ?? '' })),
  } : {
    files: data.sort((a, b) => b.fileDate.localeCompare(a.fileDate)).map(f => ({ id: String(f.id), version_number: f.displayName, game_versions: f.gameVersions, name: f.fileName, url: f.downloadUrl, sha1: f.hashes?.find(h => h.algo === 1)?.value ?? null })),
  }, { headers })
}

export default {
  scheduled: (_, env) => Promise.all([announce(env), spamFilter(env).catch(e => console.log('spam filter:', e.message))]),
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
    // The launcher shows who it is on both sides: its ticket for Discord, and for Minecraft a one-time code from our server.
    if (url.pathname === '/roles') {
      const user = await holder(env, 'app', url.searchParams.get('ticket')), code = url.searchParams.get('code') ?? ''
      if (!user || !/^[0-9a-f]{32}$/.test(code)) return new Response(null, { status: 403, headers })
      try {
        const who = await fetch(`${env.SERVER}/who?code=${code}`, { headers: agent })
        if (!who.ok) return new Response(null, { status: 403, headers })
        await syncRoles(env, user, await who.json())
        return Response.json({ ok: true }, { headers })
      } catch (e) { console.log('roles:', e.message); return new Response(null, { status: 503, headers }) }
    }
    // Your Discord profile for Blossom: the launcher gets a pass for five minutes, our server reads the profile with it.
    // So nobody can claim somebody else's, and the launcher's own ticket never leaves it for our server.
    if (url.pathname === '/card-pass') {
      const user = await holder(env, 'app', /^Bearer (\S+)$/.exec(req.headers.get('authorization') ?? '')?.[1])
      return user ? Response.json({ pass: await ticket(env, 'card', user, 5 * MINUTES) }, { headers }) : new Response(null, { status: 403, headers })
    }
    if (url.pathname === '/card') {
      const user = await holder(env, 'card', url.searchParams.get('pass'))
      if (!user) return new Response(null, { status: 403, headers })
      try { const c = await card(env, user); return c ? Response.json(c, { headers }) : new Response(null, { status: 404, headers }) } catch { return new Response(null, { status: 503, headers }) }
    }
    if (url.pathname === '/curse/search' || url.pathname === '/curse/files') {
      if (!await holder(env, 'app', /^Bearer (\S+)$/.exec(req.headers.get('authorization') ?? '')?.[1])) return new Response(null, { status: 403, headers })
      return curse(env, url.pathname.slice(7), url.searchParams)
    }
    // The launcher's updater: electron-updater reads latest.yml, then loads the file it names.
    if (url.pathname.startsWith('/update/')) {
      const user = await holder(env, 'app', /^Bearer (\S+)$/.exec(req.headers.get('authorization') ?? '')?.[1])
      try { if (!user || await early(env, user) !== true) return new Response(null, { status: 403, headers }) } catch { return new Response(null, { status: 503 }) }
      if (url.pathname === '/update/latest.yml') return new Response((await env.ASSETS.fetch('https://files/latest.yml')).body, { headers: { ...headers, 'content-type': 'text/yaml' } })
      if (url.pathname === '/update/rust.zip') return download(env, 'rust.json', 'rs')
      return url.pathname.endsWith('.exe') ? download(env, 'update.json', 'up') : new Response(null, { status: 404 })
    }
    // The small installer loads the rest itself: whoever has it knows the checksum, which stands nowhere public.
    const wanted = /^\/get\/([0-9a-f]{64})\/(\d{1,2})$/.exec(url.pathname)
    if (wanted) {
      const now = await (await env.ASSETS.fetch('https://files/update.json')).json()
      if (now.sha256 !== wanted[1]) return new Response(null, { status: 410, headers })
      if (+wanted[2] >= now.parts) return new Response(null, { status: 404, headers })
      const part = await env.ASSETS.fetch('https://files/up' + +wanted[2])
      return new Response(part.body, { status: part.status, headers: { ...headers, 'content-type': 'application/octet-stream', ...part.headers.has('content-length') && { 'content-length': part.headers.get('content-length') } } })
    }
    if (url.pathname === '/discord') return go(await inviteLink(env).catch(() => SITE))
    if (url.pathname === '/download') return await holder(env, 'dl', read(req, 'dl')) ? download(env) : go('/login')
    return go(SITE)
  },
}
