import { verifyProof } from './proof.js'
/**
 * Blossom server on Cloudflare: one Worker in front of one Durable Object
 * ("Hub") that holds every connection, the same job server.js does as a Node
 * process, plus friends and chat.
 *
 * What it does:
 *  - checks who a client is the way Minecraft servers do (Mojang hasJoined);
 *  - lets game clients on the same Minecraft server (a "room", only ever sent
 *    as a hash), or who have each other in sight there, see each other's emotes
 *    and cosmetics;
 *  - friends: requests by name, accept, decline, remove; both sides must agree;
 *  - chat between friends, kept (the last 200 messages per pair) so messages
 *    reach friends who are offline, with unread counts;
 *  - presence: whether a friend is offline, in the launcher, or in the game.
 *
 * The Hub uses the WebSocket hibernation API, so an idle server costs nothing:
 * what each connection needs is kept in its attachment, not in memory.
 *
 * Environment (wrangler.toml [vars] or secrets):
 *   OWNERS     comma separated Minecraft names with the owner rank
 *   RANKS_URL  published ranks.json (default: the Crystal repo)
 *   HELPER     address of the Discord bot, which reads linked Discord profiles
 *   FAKE_AUTH  "1" for tests only: skip the Mojang check
 */
import { cleanCape, cleanLoadout, cleanGifts, EMOTES } from '../../sanitize.js'
import { RankBook, cleanGrant, meetsRank, shownRank } from '../../ranks.js'
import { readCape, capeId, cleanCapeName, CAPE_ID, REASONS } from '../../capes.js'
import { cleanCombo, comboId, COMBO_ID } from '../../combos.js'
import { cleanProfile, cleanDiscord } from '../../profile.js'
import { cleanShare, shareCode, CODE, MAX_SHARE_BYTES } from '../../share.js'

const PROTOCOL = 2
const MAX_MESSAGE_BYTES = 16 * 1024
const MAX_CAPE_MESSAGE = 290 * 1024 // a cape picture as base64, only from a verified launcher
const CAPE_LIMIT = 20           // capes handed in per hour and connection
const MAX_WAITING = 3           // per player
const MAX_WAITING_ALL = 300
const COMBO_LIMIT = 10          // pack combos shared per hour and connection
const MAX_COMBOS = 10           // per player
const MAX_COMBOS_ALL = 500
const EMOTE_LIMIT = 12          // per 10 s
const LOADOUT_LIMIT = 20        // per minute
const NEAR_LIMIT = 40           // per minute
const MAX_NEAR = 80
const CHAT_LIMIT = 30           // per 10 s
const FRIEND_LIMIT = 20         // friend actions per minute
const MAX_FRIENDS = 200
const MAX_PENDING = 100
const KEEP_MESSAGES = 200
const MAX_CHAT_CHARS = 500
const AUTH_TIMEOUT_MS = 15000
const NAME = /^[A-Za-z0-9_]{1,16}$/
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/
/** A Minecraft server address as the game shows it: host with an optional port. */
const SERVER_ADDRESS = /^[A-Za-z0-9.-]{1,253}(:\d{1,5})?$/
/** Addresses only the player's own network knows; they say nothing to a friend. */
const HOME_ADDRESS = /^(localhost|127\.|10\.|192\.168\.|169\.254\.|172\.(1[6-9]|2\d|3[01])\.|[^.]+(:\d+)?$)|\.(local|lan|home|internal)(:\d+)?$/i
const INVITE_LIMIT = 10 // per minute
const PROFILE_LIMIT = 60        // profiles looked at per minute
const SHARE_LIMIT = 10          // shared instances per 10 minutes and address
const SHARE_READ_LIMIT = 60     // codes looked up per 10 minutes and address
const SHARE_DAYS = 30

export default {
  async fetch(request, env) {
    // A single hub: everyone who plays Blossom meets there.
    const hub = env.HUB.get(env.HUB.idFromName('hub'))
    return hub.fetch(request)
  },
}

/** Mojang's undashed id to the dashed form Java's UUID.toString() gives. */
function dashed(id) {
  return `${id.slice(0, 8)}-${id.slice(8, 12)}-${id.slice(12, 16)}-${id.slice(16, 20)}-${id.slice(20)}`.toLowerCase()
}

async function fakeId(name) {
  const bytes = await crypto.subtle.digest('SHA-256', new TextEncoder().encode('fake:' + name.toLowerCase()))
  return [...new Uint8Array(bytes)].slice(0, 16).map(b => b.toString(16).padStart(2, '0')).join('')
}

function randomHex(bytes) {
  return [...crypto.getRandomValues(new Uint8Array(bytes))].map(b => b.toString(16).padStart(2, '0')).join('')
}

const pairKey = (a, b) => (a < b ? `chat:${a}|${b}` : `chat:${b}|${a}`)

export class Hub {
  constructor(ctx, env) {
    this.ctx = ctx
    this.env = env
    this.fake = env.FAKE_AUTH === '1'
    this.ranks = new RankBook({
      url: env.RANKS_URL,
      owners: String(env.OWNERS || '').split(',').map(s => s.trim()).filter(Boolean),
    })
    this.ranksAt = 0
    /** Cosmetics given to single players, by name in lower case: { username, items }. */
    this.gifts = {}
    /** Community capes by id: { id, name, by, uuid, at, state: 'waiting' | 'ok' | 'no', reason }. Their pictures are stored apart. */
    this.capes = null
    /** Shared pack combos by id: { id, name, by, uuid, at, parts }. */
    this.combos = null
    /** Rate limit buckets per connection; lost when the hub sleeps, which is fine. */
    this.buckets = new WeakMap()
    /** The same per address, for the shared instances. */
    this.byAddress = new Map()
    /** One-time codes that tell the Discord bot which player is asking ("link"). */
    this.links = new Map()
  }

  // ------------------------------------------------------------ plumbing

  async rankOf(name) {
    await this.freshRanks()
    return this.ranks.rankOf(name)
  }

  async freshRanks() {
    if (!this.ownRead) {
      this.ranks.own = (await this.ctx.storage.get('ranks')) || {}
      this.gifts = (await this.ctx.storage.get('gifts')) || {}
      this.ownRead = true
    }
    if (Date.now() - this.ranksAt > 5 * 60 * 1000) {
      this.ranksAt = Date.now()
      await this.ranks.refresh()
      if (!this.ranks.loaded) this.ranksAt = 0
    }
  }

  info(ws) { return ws.deserializeAttachment() || {} }
  save(ws, info) { ws.serializeAttachment(info) }

  send(ws, message) {
    try { ws.send(JSON.stringify(message)) } catch { /* closed meanwhile */ }
  }

  /** Every verified connection of one player. */
  socketsOf(uuid) {
    return this.ctx.getWebSockets().filter(ws => this.info(ws).uuid === uuid)
  }

  sendTo(uuid, message) {
    for (const ws of this.socketsOf(uuid)) this.send(ws, message)
  }

  /** "game" when any of the player's connections is the game, "launcher" when only the launcher is, else "offline". */
  statusOf(uuid, except) {
    let status = 'offline'
    for (const ws of this.ctx.getWebSockets()) {
      if (ws === except) continue
      const i = this.info(ws)
      if (i.uuid !== uuid) continue
      if (i.client === 'game') return 'game'
      status = 'launcher'
    }
    return status
  }

  /** The server a player is on, if their game said that friends may see it; else null. */
  sharedServer(uuid, except) {
    for (const ws of this.ctx.getWebSockets()) {
      if (ws === except) continue
      const i = this.info(ws)
      if (i.uuid === uuid && i.client === 'game' && i.server && i.share) return i.server
    }
    return null
  }

  allow(ws, key, limit, windowMs) {
    let all = this.buckets.get(ws)
    if (!all) { all = {}; this.buckets.set(ws, all) }
    const bucket = all[key] || (all[key] = [])
    const now = Date.now()
    while (bucket.length && now - bucket[0] > windowMs) bucket.shift()
    if (bucket.length >= limit) return false
    bucket.push(now)
    return true
  }

  async hasJoined(name, serverId) {
    if (this.fake) return { id: await fakeId(name), name }
    const url = 'https://sessionserver.mojang.com/session/minecraft/hasJoined'
      + `?username=${encodeURIComponent(name)}&serverId=${encodeURIComponent(serverId)}`
    try {
      // Mojang turns away requests from Cloudflare without a User-Agent (403).
      const res = await fetch(url, { signal: AbortSignal.timeout(8000), headers: { 'User-Agent': 'BlossomServer/1.0 (+https://github.com/Lunar0710/Blossom-client-Main)', Accept: 'application/json' } })
      // 204 means Mojang has no join for this name and id; anything else is Mojang or the network.
      if (res.status !== 200) { console.log('hasJoined', name, res.status); return null }
      const body = await res.json()
      return body && typeof body.id === 'string' ? { id: body.id, name: body.name } : null
    } catch (err) {
      console.log('hasJoined failed', name, String(err))
      return null
    }
  }

  /** A Minecraft name to { uuid, name }: players seen here first, then Mojang. */
  async lookup(name) {
    const known = await this.ctx.storage.get(`name:${name.toLowerCase()}`)
    if (known) {
      const user = await this.ctx.storage.get(`user:${known}`)
      return { uuid: known, name: user?.name || name }
    }
    if (this.fake) return { uuid: dashed(await fakeId(name)), name }
    // Mojang turns Cloudflare away now and then, so there is a second way. Only a clear "no such name" counts as one.
    for (const at of ['https://api.minecraftservices.com/minecraft/profile/lookup/name/', 'https://api.mojang.com/users/profiles/minecraft/']) {
      try {
        const res = await fetch(at + encodeURIComponent(name), { signal: AbortSignal.timeout(6000) })
        if (res.status === 404 || res.status === 204) return null
        const body = res.status === 200 ? await res.json() : null
        if (body && typeof body.id === 'string') return { uuid: dashed(body.id), name: body.name }
        console.log('name lookup', res.status, at)
      } catch (err) {
        console.log('name lookup failed', String(err))
      }
    }
    return { unsure: true }
  }

  async user(uuid) {
    return (await this.ctx.storage.get(`user:${uuid}`)) || { uuid, name: null, friends: [], incoming: [], outgoing: [], unread: {} }
  }

  async putUser(user) {
    await this.ctx.storage.put(`user:${user.uuid}`, user)
  }

  async names(uuids) {
    const out = {}
    const keys = uuids.map(u => `user:${u}`)
    for (let i = 0; i < keys.length; i += 128) {
      const got = await this.ctx.storage.get(keys.slice(i, i + 128))
      for (const [key, user] of got) out[key.slice(5)] = user?.name || null
    }
    return out
  }

  /** What the friends list shows of each of these players' profiles. */
  async looks(uuids) {
    const out = {}
    for (let i = 0; i < uuids.length; i += 128) {
      for (const [key, p] of await this.ctx.storage.get(uuids.slice(i, i + 128).map(u => `profile:${u}`))) {
        if (!p) continue
        const d = p.discord, on = part => (d && p.show?.includes(part) ? d[{ frame: 'deco' }[part] ?? part] : null)
        const looks = { frame: p.frame, plate: p.plate, nameStyle: p.nameStyle, note: p.note, emoji: p.emoji, deco: on('frame'), dcPlate: on('plate'), tag: on('tag') }
        for (const k in looks) if (!looks[k]) delete looks[k]
        out[key.slice(8)] = looks
      }
    }
    return out
  }

  // ------------------------------------------------------------ community capes

  async loadCapes() {
    if (!this.capes) {
      const stored = await this.ctx.storage.list({ prefix: 'cape:' })
      this.capes ??= new Map([...stored.values()].map(c => [c.id, c]))
    }
    return this.capes
  }

  async putCape(cape) {
    await this.ctx.storage.put(`cape:${cape.id}`, cape)
    this.capes.set(cape.id, cape)
  }

  /** Everyone who may decide about capes: staff and above. Asked again each time, a rank can be gone. */
  isTeam(name) { return meetsRank(this.ranks.rankOf(name), 'staff') }

  waiting() { return [...this.capes.values()].filter(c => c.state === 'waiting').sort((a, b) => a.at - b.at) }

  /** Nobody keeps wearing a cape that was taken down. */
  takeOff(id) {
    for (const ws of this.ctx.getWebSockets()) {
      const i = this.info(ws)
      if (i.cape !== id) continue
      const now = { ...i, cape: null }
      try { this.save(ws, now) } catch { continue /* just closing */ }
      this.broadcast(ws, { t: 'peer', ...this.publicState(now) })
    }
  }

  async cape(ws, i, m) {
    const answer = (error, more) => this.send(ws, { t: 'cape', id: m.id, ...(error ? { error } : { ok: true, ...more }) })
    if (i.client !== 'launcher') return
    await this.freshRanks()
    const capes = await this.loadCapes(), team = this.isTeam(i.name)
    const known = typeof m.cape === 'string' && CAPE_ID.test(m.cape) ? capes.get(m.cape) : undefined
    const open = c => ({ id: c.id, name: c.name, by: c.by, at: c.at, state: c.state, ...(c.reason ? { reason: c.reason } : {}) })

    switch (m.t) {
      case 'cape-list':
        return answer(null, {
          team, reasons: REASONS,
          waiting: team ? this.waiting().slice(0, 100).map(open) : [],
          mine: [...capes.values()].filter(c => c.uuid === i.uuid).sort((a, b) => b.at - a.at).slice(0, 20).map(open),
        })
      case 'cape-picture': {
        // Before it is approved, only the team and whoever handed it in see the picture.
        const bytes = known && (team || known.uuid === i.uuid) ? await this.ctx.storage.get(`cape-png:${known.id}`) : null
        if (!bytes) return answer('Dieses Bild gibt es nicht mehr.')
        let text = ''
        for (let at = 0; at < bytes.length; at += 8192) text += String.fromCharCode(...bytes.subarray(at, at + 8192))
        return answer(null, { png: btoa(text) })
      }
      case 'cape-submit': {
        if (!this.allow(ws, 'cape', CAPE_LIMIT, 60 * 60 * 1000)) return answer('Zu viele Capes hintereinander, warte eine Stunde.')
        const name = cleanCapeName(m.name), bytes = readCape(m.png)
        if (!name) return answer('Gib dem Cape einen Namen.')
        if (!bytes) return answer('Dieses Bild lässt sich nicht einreichen.')
        const id = await capeId(bytes), old = capes.get(id)
        if (old) return answer(old.state === 'ok' ? 'Dieses Cape gibt es schon im Community-Tab.' : old.state === 'no' ? 'Dieses Cape wurde schon abgelehnt.' : 'Dieses Cape wartet schon auf die Freigabe.')
        const waiting = this.waiting()
        if (waiting.filter(c => c.uuid === i.uuid).length >= MAX_WAITING) return answer(`Es warten schon ${MAX_WAITING} Capes von dir. Sobald das Team sie angesehen hat, geht es weiter.`)
        if (waiting.length >= MAX_WAITING_ALL) return answer('Gerade warten zu viele Capes auf die Freigabe. Versuch es morgen nochmal.')
        await this.ctx.storage.put(`cape-png:${id}`, bytes)
        await this.putCape({ id, name, by: i.name, uuid: i.uuid, at: Date.now(), state: 'waiting' })
        for (const other of this.ctx.getWebSockets()) {
          const o = this.info(other)
          if (o.uuid && o.client === 'launcher' && this.isTeam(o.name)) this.send(other, { t: 'capes-waiting', count: this.waiting().length, name, by: i.name })
        }
        return answer(null, { cape: id })
      }
      case 'cape-decide': {
        if (!team) return answer('Capes freigeben kann nur das Team.')
        // An approved cape can still be taken down; a rejected one stays out.
        if (!known || known.state === 'no' || (m.yes === true && known.state === 'ok')) return answer('Darüber hat schon jemand entschieden.')
        const { reason, ...rest } = known
        if (m.yes === true) await this.putCape({ ...rest, state: 'ok', decided: i.name })
        else {
          // What is left of it keeps the same picture from being handed in again.
          await this.putCape({ ...rest, state: 'no', decided: i.name, reason: REASONS.includes(m.reason) ? m.reason : REASONS.at(-1) })
          await this.ctx.storage.delete(`cape-png:${known.id}`)
          this.takeOff(known.id)
        }
        const now = capes.get(known.id)
        for (const other of this.socketsOf(known.uuid)) if (this.info(other).client === 'launcher') this.send(other, { t: 'cape-decided', cape: open(now) })
        return answer()
      }
      case 'cape-withdraw': {
        if (!known || known.uuid !== i.uuid || known.state === 'no') return answer('Dieses Cape gibt es nicht mehr.')
        await this.ctx.storage.delete([`cape:${known.id}`, `cape-png:${known.id}`])
        capes.delete(known.id)
        this.takeOff(known.id)
        return answer()
      }
    }
  }

  // ------------------------------------------------------------ pack combos

  async loadCombos() {
    if (!this.combos) {
      const stored = await this.ctx.storage.list({ prefix: 'combo:' })
      this.combos ??= new Map([...stored.values()].map(c => [c.id, c]))
    }
    return this.combos
  }

  async combo(ws, i, m) {
    const answer = (error, more) => this.send(ws, { t: 'combo', id: m.id, ...(error ? { error } : { ok: true, ...more }) })
    if (!this.allow(ws, 'combo', COMBO_LIMIT, 60 * 60 * 1000)) return answer('Zu viel auf einmal, warte eine Stunde.')
    const combos = await this.loadCombos()
    if (m.t === 'combo-share') {
      const clean = cleanCombo(m.name, m.parts)
      if (!clean) return answer('Diese Combo lässt sich nicht teilen.')
      const id = await comboId(clean.parts), old = combos.get(id)
      if (old) return answer(`Genau diese Combo gibt es schon: ${old.name} von ${old.by}`)
      if ([...combos.values()].filter(c => c.uuid === i.uuid).length >= MAX_COMBOS) return answer(`Du hast schon ${MAX_COMBOS} Combos geteilt. Lösch erst eine.`)
      if (combos.size >= MAX_COMBOS_ALL) return answer('Gerade sind zu viele Combos da.')
      const combo = { id, ...clean, by: i.name, uuid: i.uuid, at: Date.now() }
      await this.ctx.storage.put(`combo:${id}`, combo)
      combos.set(id, combo)
      return answer(null, { combo: id })
    }
    // Your own, or any of them for the team.
    const known = typeof m.combo === 'string' && COMBO_ID.test(m.combo) ? combos.get(m.combo) : undefined
    if (!known) return answer('Diese Combo gibt es nicht mehr.')
    await this.freshRanks()
    if (known.uuid !== i.uuid && !this.isTeam(i.name)) return answer('Löschen kannst du nur deine eigenen Combos.')
    await this.ctx.storage.delete(`combo:${known.id}`)
    combos.delete(known.id)
    return answer()
  }

  // ------------------------------------------------------------ HTTP

  async fetch(request) {
    const url = new URL(request.url)
    if (request.headers.get('Upgrade') === 'websocket') {
      const pair = new WebSocketPair()
      const [client, server] = Object.values(pair)
      this.ctx.acceptWebSocket(server)
      const serverId = randomHex(10)
      this.save(server, { serverId, opened: Date.now() })
      this.send(server, { t: 'challenge', serverId, protocol: PROTOCOL })
      // Unverified connections are dropped by the next alarm after the auth timeout.
      const alarm = await this.ctx.storage.getAlarm()
      if (!alarm) await this.ctx.storage.setAlarm(Date.now() + AUTH_TIMEOUT_MS)
      return new Response(null, { status: 101, webSocket: client })
    }
    if (url.pathname === '/presence') {
      // Which of up to 100 players (dashed uuids) are playing with Blossom right
      // now. Only that yes or no, never where: the room stays private.
      const asked = (url.searchParams.get('u') || '').split(',').map(u => u.toLowerCase()).filter(u => UUID.test(u)).slice(0, 100)
      const online = asked.filter(u => this.statusOf(u) !== 'offline')
      return Response.json({ online }, { headers: { 'access-control-allow-origin': '*' } })
    }
    if (url.pathname === '/share' || url.pathname.startsWith('/share/')) return this.share(request, url)
    if (url.pathname === '/combos') {
      const combos = [...(await this.loadCombos()).values()].sort((a, b) => b.at - a.at)
      return Response.json({ combos: combos.map(c => ({ id: c.id, name: c.name, by: c.by, at: c.at, parts: c.parts })) }, { headers: { 'cache-control': 'no-store' } })
    }
    if (url.pathname === '/capes') {
      const capes = [...(await this.loadCapes()).values()].filter(c => c.state === 'ok').sort((a, b) => b.at - a.at)
      return Response.json({ capes: capes.map(c => ({ id: c.id, name: c.name, by: c.by, at: c.at })) }, { headers: { 'cache-control': 'no-store' } })
    }
    if (url.pathname.startsWith('/cape/')) {
      const id = url.pathname.slice('/cape/'.length)
      const bytes = (await this.loadCapes()).get(id)?.state === 'ok' ? await this.ctx.storage.get(`cape-png:${id}`) : null
      return bytes ? new Response(bytes, { headers: { 'content-type': 'image/png', 'x-content-type-options': 'nosniff', 'cache-control': 'public, max-age=3600' } }) : new Response(null, { status: 404 })
    }
    if (url.pathname === '/who') {
      // The Discord bot asks which verified player got this code. It works once and for a minute.
      const code = url.searchParams.get('code') || '', link = this.links.get(code)
      this.links.delete(code)
      if (!link || link.until < Date.now()) return new Response(null, { status: 404 })
      await this.freshRanks()
      if (!this.ranks.loaded) return new Response(null, { status: 503 })
      const grant = this.ranks.all()[link.name.toLowerCase()]
      return Response.json({ rank: this.ranks.rankOf(link.name), tester: grant?.tester === true }, { headers: { 'cache-control': 'no-store' } })
    }
    if (url.pathname === '/ranks') {
      // The same public list as ranks.json, with what the owners changed since.
      await this.freshRanks()
      if (!this.ranks.loaded) return Response.json({ error: 'not loaded' }, { status: 503 })
      return Response.json({ grants: this.ranks.all(), cosmetics: this.gifts }, { headers: { 'cache-control': 'no-store' } })
    }
    const sockets = this.ctx.getWebSockets()
    const rooms = new Set(sockets.map(ws => this.info(ws).room).filter(Boolean))
    return Response.json({ ok: true, protocol: PROTOCOL, rooms: rooms.size, players: sockets.filter(ws => this.info(ws).room).length })
  }

  /** An instance to pass on by code (share.js): POST /share stores it, GET /share/CODE gives it back. */
  async share(request, url) {
    const no = (status, message) => Response.json({ error: message }, { status })
    const now = Date.now(), post = request.method === 'POST' && url.pathname === '/share'
    const key = `${post ? 'w' : 'r'}:${request.headers.get('CF-Connecting-IP') || ''}`
    if (this.byAddress.size > 5000) this.byAddress.clear()
    const recent = (this.byAddress.get(key) || []).filter(t => now - t < 10 * 60 * 1000)
    if (recent.length >= (post ? SHARE_LIMIT : SHARE_READ_LIMIT)) return no(429, 'Zu viele Versuche, warte ein paar Minuten.')
    this.byAddress.set(key, [...recent, now])

    if (!post) {
      const code = url.pathname.slice('/share/'.length).toUpperCase()
      const stored = request.method === 'GET' && CODE.test(code) ? await this.ctx.storage.get(`share:${code}`) : null
      if (!stored || stored.until < now) return no(404, 'Diesen Code gibt es nicht, oder er ist abgelaufen.')
      // Vulkan is each PC's own choice (ShareService.ts); launchers before 2.0 Beta 21 still hand its mod on.
      return Response.json({ ...stored.share, files: stored.share.files.filter(f => !/^mods\/polydium-/i.test(f.path)) })
    }
    if (Number(request.headers.get('content-length')) > MAX_SHARE_BYTES) return no(413, 'Die Instanz hat zu viele Dateien.')
    const text = await request.text()
    if (text.length > MAX_SHARE_BYTES) return no(413, 'Die Instanz hat zu viele Dateien.')
    let share = null
    try { share = cleanShare(JSON.parse(text)) } catch { /* not json */ }
    if (!share) return no(400, 'Diese Instanz lässt sich nicht teilen.')
    const code = await shareCode(share), until = now + SHARE_DAYS * 86400000
    await this.ctx.storage.put({ [`share:${code}`]: { until, share }, [`share-end:${String(until).padStart(15, '0')}:${code}`]: code })
    // A few that have run out go with every new one. Shared again in the meantime, a code has a later end.
    const old = await this.ctx.storage.list({ prefix: 'share-end:', end: `share-end:${String(now).padStart(15, '0')}`, limit: 20 })
    for (const [end, gone] of old) {
      const stored = await this.ctx.storage.get(`share:${gone}`)
      await this.ctx.storage.delete(!stored || stored.until < now ? [end, `share:${gone}`] : [end])
    }
    return Response.json({ code, days: SHARE_DAYS })
  }

  async alarm() {
    const now = Date.now()
    let pending = false
    for (const ws of this.ctx.getWebSockets()) {
      const i = this.info(ws)
      if (i.uuid) continue
      if (now - (i.opened || 0) >= AUTH_TIMEOUT_MS) { try { ws.close(4002, 'auth timeout') } catch { } } else pending = true
    }
    if (pending) await this.ctx.storage.setAlarm(now + AUTH_TIMEOUT_MS)
  }

  // ------------------------------------------------------------ WebSocket

  async webSocketMessage(ws, data) {
    if (typeof data !== 'string' || data.length > MAX_CAPE_MESSAGE) return ws.close(1009, 'too big')
    if (data.length > MAX_MESSAGE_BYTES && !(this.info(ws).uuid && this.info(ws).client === 'launcher')) return ws.close(1009, 'too big')
    let message
    try { message = JSON.parse(data) } catch { return ws.close(4000, 'not json') }
    if (!message || typeof message !== 'object') return
    try {
      await this.handle(ws, message)
    } catch (err) {
      console.error('message failed:', err && err.stack || err)
    }
  }

  async webSocketClose(ws) { await this.left(ws) }
  async webSocketError(ws) { await this.left(ws) }

  async left(ws) {
    const i = this.info(ws)
    if (i.uuid) this.broadcast(ws, { t: 'gone', uuid: i.uuid })
    if (i.uuid) await this.announce(i.uuid, ws)
  }

  /**
   * Whether two games show each other: the same server address, or each has the other in sight.
   * The address alone misses players who typed different ones for the same server. Both
   * must have the other in sight, so nobody finds out who plays by claiming to see them.
   */
  meet(a, b) {
    if (!a.uuid || !b.uuid || a.uuid === b.uuid) return false
    return !!a.room && a.room === b.room
      || !!a.near && !!b.near && a.near.includes(b.name.toLowerCase()) && b.near.includes(a.name.toLowerCase())
  }

  /** To everyone the player on this connection meets. */
  broadcast(ws, message) {
    const text = JSON.stringify(message), me = this.info(ws)
    for (const other of this.ctx.getWebSockets()) {
      if (other === ws || !this.meet(me, this.info(other))) continue
      try { other.send(text) } catch { }
    }
  }

  /** Where a player is has changed from `before`: whoever is new appears on both sides, whoever is gone disappears. */
  moved(ws, before) {
    const now = this.info(ws)
    for (const other of this.ctx.getWebSockets()) {
      if (other === ws) continue
      const o = this.info(other), was = this.meet(before, o), is = this.meet(now, o)
      if (was === is) continue
      this.send(other, is ? { t: 'peer', ...this.publicState(now) } : { t: 'gone', uuid: now.uuid })
      this.send(ws, is ? { t: 'peer', ...this.publicState(o) } : { t: 'gone', uuid: o.uuid })
    }
  }

  publicState(i) {
    return { uuid: i.uuid, name: i.name, cape: i.cape || null, items: i.items || {}, emote: i.emote || null, rank: shownRank(i.rank || 'member', i.look) }
  }

  /** Tells the player's friends how they are now (online, in game, gone). */
  async announce(uuid, except) {
    const user = await this.user(uuid)
    const status = this.statusOf(uuid, except)
    for (const friend of user.friends) this.sendTo(friend, { t: 'presence', uuid, status, server: this.sharedServer(uuid, except) })
  }

  async handle(ws, m) {
    const i = this.info(ws)
    if (!i.uuid) {
      // Older games ping while they are still signing in: no reason to throw them out.
      if (m.t !== 'hello' && typeof m.t === 'string') return
      if (m.t !== 'hello' || typeof m.name !== 'string' || !NAME.test(m.name)) return ws.close(4001, 'bad hello')
      if (i.checking) return
      i.checking = true
      this.save(ws, i)
      // Mojang's signatures first (works from Cloudflare, whose network Mojang's session
      // server refuses); the classic hasJoined check for clients without a proof.
      const profile = (m.proof ? await verifyProof(m.proof, i.serverId) : null) ?? await this.hasJoined(m.name, i.serverId)
      if (!profile) return ws.close(4003, 'not verified')
      const uuid = dashed(profile.id)
      const rank = await this.rankOf(profile.name)
      const client = m.client === 'launcher' ? 'launcher' : 'game'
      this.save(ws, { ...i, uuid, name: profile.name, rank, client, checking: false })
      // Remember the name, so friends can add this player by it.
      const user = await this.user(uuid)
      if (user.name !== profile.name) {
        if (user.name) await this.ctx.storage.delete(`name:${user.name.toLowerCase()}`)
        user.name = profile.name
        await this.putUser(user)
      }
      await this.ctx.storage.put(`name:${profile.name.toLowerCase()}`, uuid)
      this.send(ws, { t: 'welcome', uuid, rank, protocol: PROTOCOL })
      await this.announce(uuid)
      return
    }

    switch (m.t) {
      case 'combo-share': case 'combo-delete': return this.combo(ws, i, m)
      // ---------------------------------------------------- game: rooms, looks, emotes
      case 'where': {
        const room = typeof m.room === 'string' && /^[0-9a-f]{16,64}$/.test(m.room) ? m.room : null
        if (i.room === room) return
        this.save(ws, { ...i, room })
        // The whole list first: the game starts over with it.
        if (room) this.send(ws, { t: 'peers', peers: this.ctx.getWebSockets().map(o => this.info(o)).filter(o => this.meet({ ...i, room }, o)).map(o => this.publicState(o)) })
        this.moved(ws, i)
        return
      }
      case 'near': {
        // Who the player has in sight, by name: some servers give players ids of their own.
        if (!this.allow(ws, 'near', NEAR_LIMIT, 60000)) return
        const near = [...new Set((Array.isArray(m.names) ? m.names : []).filter(n => typeof n === 'string' && NAME.test(n)).map(n => n.toLowerCase()))].slice(0, MAX_NEAR)
        this.save(ws, { ...i, near })
        this.moved(ws, i)
        return
      }
      case 'loadout': {
        if (!this.allow(ws, 'loadout', LOADOUT_LIMIT, 60000)) return
        i.rank = await this.rankOf(i.name)
        i.look = shownRank(i.rank, m.look)
        i.cape = (await this.loadCapes()).get(m.cape)?.state === 'ok' ? m.cape : cleanCape(m.cape, i.rank, this.gifts[i.name.toLowerCase()]?.items)
        i.items = cleanLoadout(m.items, i.rank)
        // A connection keeps 16 KB at most: a very big outfit gives up the boxes that only games without its models draw.
        if (JSON.stringify(i.items).length > 9000) for (const item of Object.values(i.items)) if (item.model) item.boxes = []
        this.save(ws, i)
        this.broadcast(ws, { t: 'peer', ...this.publicState(i) })
        return
      }
      case 'emote': {
        if (!this.allow(ws, 'emote', EMOTE_LIMIT, 10000)) return
        const id = EMOTES.includes(m.id) ? m.id : null
        i.emote = id
        this.save(ws, i)
        this.broadcast(ws, { t: 'emote', uuid: i.uuid, id })
        return
      }
      case 'ping':
        return this.send(ws, { t: 'pong' })

      // ---------------------------------------------------- playing together
      case 'server': {
        // The game says which server it is on. Kept with the connection. Friends see it only when
        // the player's game asks for that (share); otherwise only an invite the player sends reveals it.
        const before = this.sharedServer(i.uuid)
        i.server = typeof m.address === 'string' && SERVER_ADDRESS.test(m.address) ? m.address.toLowerCase() : null
        i.share = m.share === true && i.server !== null && !HOME_ADDRESS.test(i.server)
        this.save(ws, i)
        const now = this.sharedServer(i.uuid)
        if (now !== before) for (const friend of (await this.user(i.uuid)).friends) this.sendTo(friend, { t: 'friend-server', uuid: i.uuid, server: now })
        return
      }
      case 'invite': {
        if (!this.allow(ws, 'invite', INVITE_LIMIT, 60000)) return this.send(ws, { t: 'error', code: 'slow', message: 'Zu viele Einladungen, warte kurz.' })
        const to = String(m.to || '').toLowerCase()
        const mine = await this.user(i.uuid)
        if (!mine.friends.includes(to)) return this.send(ws, { t: 'error', code: 'notfriend', message: 'Einladen kannst du nur Freunde.' })
        // The server of whichever game this player has open.
        const game = this.socketsOf(i.uuid).map(s => this.info(s)).find(x => x.client === 'game' && x.server)
        if (!game) return this.send(ws, { t: 'error', code: 'noserver', message: 'Du bist gerade auf keinem Server. Tritt erst einem bei, dann kannst du einladen.' })
        if (this.statusOf(to) === 'offline') return this.send(ws, { t: 'error', code: 'offline', message: 'Dein Freund ist gerade offline.' })
        this.sendTo(to, { t: 'invite', from: { uuid: i.uuid, name: i.name }, server: game.server, at: Date.now() })
        return this.send(ws, { t: 'invite-sent', to, server: game.server })
      }

      // ---------------------------------------------------- ranks (owners only)
      case 'rank-set': {
        const answer = error => this.send(ws, { t: 'rank-set', id: m.id, ...(error ? { error } : { ok: true }) })
        await this.freshRanks()
        // Asked again now, not taken from when the connection was made.
        if (this.ranks.rankOf(i.name) !== 'owner') return answer('Ränge vergeben kann nur der Owner.')
        if (typeof m.name !== 'string' || !NAME.test(m.name)) return answer('Das ist kein gültiger Minecraft-Name.')
        const grant = m.grant === null ? null : cleanGrant(m.name, m.grant)
        if (m.grant !== null && !grant) return answer('Diesen Rang gibt es nicht.')
        const key = m.name.toLowerCase()
        const own = { ...this.ranks.own, [key]: grant }
        await this.ctx.storage.put('ranks', own)
        this.ranks.own = own
        // Whoever is online has it at once.
        for (const other of this.ctx.getWebSockets()) {
          const o = this.info(other)
          if (!o.uuid || o.name.toLowerCase() !== key) continue
          try { this.save(other, { ...o, rank: this.ranks.rankOf(o.name) }) } catch { continue /* just closing */ }
          if (o.client === 'launcher') this.send(other, { t: 'rank' })
          else this.broadcast(other, { t: 'peer', ...this.publicState(this.info(other)) }) // the colour of the name
        }
        return answer()
      }

      // ---------------------------------------------------- single cosmetics (owners and co-owners)
      case 'gifts-set': {
        const answer = error => this.send(ws, { t: 'gifts-set', id: m.id, ...(error ? { error } : { ok: true }) })
        await this.freshRanks()
        if (!['owner', 'co_owner'].includes(this.ranks.rankOf(i.name))) return answer('Cosmetics vergeben können nur Owner und Co-Owner.')
        if (typeof m.name !== 'string' || !NAME.test(m.name)) return answer('Das ist kein gültiger Minecraft-Name.')
        const items = cleanGifts(m.items)
        if (!items) return answer('Diese Cosmetics lassen sich nicht vergeben.')
        const key = m.name.toLowerCase(), gifts = { ...this.gifts }
        if (items.length) gifts[key] = { username: m.name, items }
        else delete gifts[key]
        // ponytail: one stored value for everyone (limit 128 KB, some hundred players); one per player when that fills up.
        if (JSON.stringify(gifts).length > 100_000) return answer('Die Liste ist voll. Nimm zuerst jemandem etwas weg.')
        await this.ctx.storage.put('gifts', gifts)
        this.gifts = gifts
        for (const other of this.ctx.getWebSockets()) {
          const o = this.info(other)
          if (o.uuid && o.client === 'launcher' && o.name.toLowerCase() === key) this.send(other, { t: 'rank' })
        }
        return answer()
      }

      case 'cape-list': case 'cape-picture': case 'cape-submit': case 'cape-decide': case 'cape-withdraw':
        return this.cape(ws, i, m)

      // ---------------------------------------------------- profiles
      case 'profile-get': case 'profile-set': case 'profile-clear': case 'profile-discord':
        return this.profile(ws, i, m)

      // ---------------------------------------------------- Discord roles
      case 'link': {
        if (i.client !== 'launcher' || !this.allow(ws, 'link', 5, 60000)) return
        for (const [code, link] of this.links) if (link.until < Date.now()) this.links.delete(code)
        const code = randomHex(16)
        this.links.set(code, { name: i.name, until: Date.now() + 60000 })
        return this.send(ws, { t: 'link', code })
      }

      // ---------------------------------------------------- friends
      case 'friends':
        return this.send(ws, await this.friendList(i.uuid))
      case 'friend-add': {
        if (!this.allow(ws, 'friend', FRIEND_LIMIT, 60000)) return this.send(ws, { t: 'error', code: 'slow', message: 'Zu viele Anfragen, warte kurz.' })
        const name = typeof m.name === 'string' ? m.name.trim() : ''
        if (!NAME.test(name)) return this.send(ws, { t: 'error', code: 'name', message: 'Das ist kein gültiger Minecraft-Name.' })
        const target = await this.lookup(name)
        if (!target) return this.send(ws, { t: 'error', code: 'unknown', message: `Einen Spieler "${name}" gibt es nicht.` })
        if (target.unsure) return this.send(ws, { t: 'error', code: 'lookup', message: 'Mojang antwortet gerade nicht. Versuch es gleich nochmal.' })
        return this.request(ws, i.uuid, target)
      }
      case 'friend-accept': return this.accept(ws, i.uuid, m.uuid)
      case 'friend-decline': return this.decline(i.uuid, m.uuid)
      case 'friend-remove': return this.remove(i.uuid, m.uuid)

      // ---------------------------------------------------- chat
      case 'chat-send': return this.chatSend(ws, i, m)
      case 'chat-history': {
        const other = String(m.with || '').toLowerCase()
        if (!UUID.test(other)) return
        const messages = (await this.ctx.storage.get(pairKey(i.uuid, other))) || []
        return this.send(ws, { t: 'chat-history', with: other, messages })
      }
      case 'chat-read': {
        const other = String(m.with || '').toLowerCase()
        const user = await this.user(i.uuid)
        if (user.unread && user.unread[other]) {
          delete user.unread[other]
          await this.putUser(user)
        }
        return this.sendTo(i.uuid, { t: 'unread', unread: user.unread || {} })
      }
      default:
        return
    }
  }

  /** Your own profile, a friend's, or that of anyone who opened theirs to all. The team may empty one. */
  async profile(ws, i, m) {
    const answer = (error, more) => this.send(ws, { t: 'profile', id: m.id, ...(error ? { error } : { ok: true, ...more }) })
    if (i.client !== 'launcher') return
    if (!this.allow(ws, m.t === 'profile-get' ? 'profile' : 'profile-write', m.t === 'profile-get' ? PROFILE_LIMIT : 20, 60000)) return answer('Zu viele Anfragen, warte kurz.')
    await this.freshRanks()
    if (m.t === 'profile-set') {
      const profile = cleanProfile(m.profile)
      if (!profile) return answer('Dieses Profil lässt sich nicht speichern.')
      const before = await this.ctx.storage.get(`profile:${i.uuid}`)
      if (m.profile.card === undefined) profile.card = before?.card ?? null // launchers from before the card was part of it
      profile.discord = before?.discord ?? null // only the bot's word counts, see profile-discord
      await this.storeProfile(i.uuid, before, profile)
      return answer(null, { profile })
    }
    if (m.t === 'profile-discord') {
      // With a pass: ask the bot whose Discord it is and keep what it says. Without: forget it.
      let discord = null
      if (m.pass != null) {
        if (!/^[\d.a-f]{70,110}$/.test(String(m.pass))) return answer('Discord hat nicht geantwortet. Versuch es gleich noch mal.')
        discord = cleanDiscord(await fetch(`${this.env.HELPER}/card?pass=${m.pass}`, { signal: AbortSignal.timeout(8000) }).then(r => (r.ok ? r.json() : null)).catch(() => null))
        if (!discord) return answer('Discord hat nicht geantwortet. Versuch es gleich noch mal.')
      }
      const before = await this.ctx.storage.get(`profile:${i.uuid}`), profile = { ...cleanProfile(before ?? {}), discord }
      await this.storeProfile(i.uuid, before, profile)
      return answer(null, { profile })
    }
    const name = typeof m.name === 'string' ? m.name.trim() : ''
    // Only players Blossom knows: a name nobody has used here costs no question to Mojang.
    const who = m.uuid === undefined && !name ? i.uuid : NAME.test(name) ? await this.ctx.storage.get(`name:${name.toLowerCase()}`) : String(m.uuid || '').toLowerCase()
    if (!who || !UUID.test(who)) return answer('Diesen Spieler kennt Blossom noch nicht.')
    const user = await this.user(who)
    if (!user.name) return answer('Diesen Spieler kennt Blossom noch nicht.')
    const team = this.isTeam(i.name)
    if (m.t === 'profile-clear') {
      if (!team) return answer('Das darf nur das Team.')
      const before = await this.ctx.storage.get(`profile:${who}`)
      if (before) await this.storeProfile(who, before, { ...before, bio: '', links: {}, note: '', emoji: null, pronouns: '', discord: null, card: before.card ? { ...before.card, line: '' } : null })
      return answer()
    }
    const profile = (await this.ctx.storage.get(`profile:${who}`)) || null
    const mine = who === i.uuid ? [] : (await this.user(i.uuid)).friends, both = Object.values(await this.names(user.friends.filter(u => mine.includes(u)))).filter(Boolean)
    const friend = user.friends.includes(i.uuid), seen = who === i.uuid || friend || team || profile?.open === true
    return answer(null, {
      uuid: who, name: user.name, rank: this.ranks.rankOf(user.name), friend,
      ...(who === i.uuid || friend ? { status: this.statusOf(who) } : {}),
      ...(seen ? { profile } : { hidden: true }),
      ...(seen && both.length ? { both } : {}),
      ...(team && who !== i.uuid ? { team: true } : {}),
    })
  }

  async storeProfile(uuid, before, profile) {
    await this.ctx.storage.put(`profile:${uuid}`, profile)
    const listed = p => JSON.stringify([p?.frame, p?.plate, p?.nameStyle, p?.note, p?.emoji, p?.show, p?.discord?.deco, p?.discord?.plate, p?.discord?.tag].map(v => v || null))
    if (listed(before) !== listed(profile)) await this.pushLists(...(await this.user(uuid)).friends)
  }

  async friendList(uuid) {
    const user = await this.user(uuid)
    const names = await this.names([...user.friends, ...user.incoming, ...user.outgoing])
    const looks = await this.looks(user.friends)
    await this.freshRanks()
    const row = u => ({ uuid: u, name: names[u] || null, status: this.statusOf(u), server: this.sharedServer(u), rank: names[u] ? this.ranks.rankOf(names[u]) : 'member', ...looks[u] })
    return {
      t: 'friends',
      friends: user.friends.map(row),
      incoming: user.incoming.map(u => ({ uuid: u, name: names[u] || null })),
      outgoing: user.outgoing.map(u => ({ uuid: u, name: names[u] || null })),
      unread: user.unread || {},
    }
  }

  async pushLists(...uuids) {
    for (const u of uuids) if (this.socketsOf(u).length) this.sendTo(u, await this.friendList(u))
  }

  async request(ws, me, target) {
    if (target.uuid === me) return this.send(ws, { t: 'error', code: 'self', message: 'Du kannst dich nicht selbst hinzufügen.' })
    const mine = await this.user(me)
    const theirs = await this.user(target.uuid)
    if (!theirs.name) theirs.name = target.name
    if (mine.friends.includes(target.uuid)) return this.send(ws, { t: 'error', code: 'already', message: `${target.name} ist schon dein Freund.` })
    // They already asked us: that is a yes from both sides.
    if (mine.incoming.includes(target.uuid)) return this.accept(ws, me, target.uuid)
    if (mine.outgoing.includes(target.uuid)) return this.send(ws, { t: 'error', code: 'pending', message: `Die Anfrage an ${target.name} ist schon unterwegs.` })
    if (mine.friends.length >= MAX_FRIENDS || mine.outgoing.length >= MAX_PENDING || theirs.incoming.length >= MAX_PENDING) {
      return this.send(ws, { t: 'error', code: 'full', message: 'Die Freundesliste ist voll.' })
    }
    mine.outgoing.push(target.uuid)
    theirs.incoming.push(me)
    await this.putUser(mine)
    await this.putUser(theirs)
    await this.ctx.storage.put(`name:${target.name.toLowerCase()}`, target.uuid)
    this.sendTo(target.uuid, { t: 'friend-request', from: { uuid: me, name: mine.name } })
    await this.pushLists(me, target.uuid)
  }

  async accept(ws, me, other) {
    other = String(other || '').toLowerCase()
    const mine = await this.user(me)
    if (!mine.incoming.includes(other)) return
    const theirs = await this.user(other)
    mine.incoming = mine.incoming.filter(u => u !== other)
    theirs.outgoing = theirs.outgoing.filter(u => u !== me)
    if (!mine.friends.includes(other)) mine.friends.push(other)
    if (!theirs.friends.includes(me)) theirs.friends.push(me)
    await this.putUser(mine)
    await this.putUser(theirs)
    this.sendTo(other, { t: 'friend-accepted', by: { uuid: me, name: mine.name } })
    await this.pushLists(me, other)
  }

  async decline(me, other) {
    other = String(other || '').toLowerCase()
    const mine = await this.user(me)
    const theirs = await this.user(other)
    // Also withdraws a request of our own.
    mine.incoming = mine.incoming.filter(u => u !== other)
    mine.outgoing = mine.outgoing.filter(u => u !== other)
    theirs.outgoing = theirs.outgoing.filter(u => u !== me)
    theirs.incoming = theirs.incoming.filter(u => u !== me)
    await this.putUser(mine)
    await this.putUser(theirs)
    await this.pushLists(me, other)
  }

  async remove(me, other) {
    other = String(other || '').toLowerCase()
    const mine = await this.user(me)
    const theirs = await this.user(other)
    mine.friends = mine.friends.filter(u => u !== other)
    theirs.friends = theirs.friends.filter(u => u !== me)
    if (mine.unread) delete mine.unread[other]
    if (theirs.unread) delete theirs.unread[me]
    await this.putUser(mine)
    await this.putUser(theirs)
    await this.pushLists(me, other)
  }

  async chatSend(ws, i, m) {
    const to = String(m.to || '').toLowerCase()
    const text = typeof m.text === 'string' ? m.text.replace(/[\u0000-\u001f\u007f]/g, ' ').trim().slice(0, MAX_CHAT_CHARS) : ''
    if (!UUID.test(to) || !text) return
    if (!this.allow(ws, 'chat', CHAT_LIMIT, 10000)) return this.send(ws, { t: 'error', code: 'slow', message: 'Du schreibst zu schnell.' })
    const mine = await this.user(i.uuid)
    if (!mine.friends.includes(to)) return this.send(ws, { t: 'error', code: 'notfriend', message: 'Nachrichten gehen nur an Freunde.' })
    const message = { id: randomHex(8), from: i.uuid, to, name: i.name, text, at: Date.now() }
    const key = pairKey(i.uuid, to)
    const history = (await this.ctx.storage.get(key)) || []
    history.push(message)
    await this.ctx.storage.put(key, history.slice(-KEEP_MESSAGES))
    const theirs = await this.user(to)
    theirs.unread = theirs.unread || {}
    theirs.unread[i.uuid] = (theirs.unread[i.uuid] || 0) + 1
    await this.putUser(theirs)
    this.sendTo(i.uuid, { t: 'chat', message })
    this.sendTo(to, { t: 'chat', message })
    this.sendTo(to, { t: 'unread', unread: theirs.unread })
  }
}
