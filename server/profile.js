'use strict'
/**
 * A player's profile: a line about them, their links, their play time and favourite version. Links are stored
 * as the name on that site, never as an address: the launcher builds the address, so nobody can lead
 * others somewhere else.
 */
const LINKS = {
  discord: /^[A-Za-z0-9-]{2,32}$/, // the code of an invite
  discord_name: /^[a-z0-9._]{2,32}$/,
  youtube: /^[A-Za-z0-9._-]{3,30}$/,
  tiktok: /^[A-Za-z0-9._]{2,24}$/,
  twitch: /^[A-Za-z0-9_]{3,25}$/,
  instagram: /^[A-Za-z0-9._]{1,30}$/,
  x: /^[A-Za-z0-9_]{1,15}$/,
  github: /^[A-Za-z0-9-]{1,39}$/,
}
const VERSION = /^[A-Za-z0-9][A-Za-z0-9. _-]{0,23}$/
const MAX_BIO = 160
// Frames and effects are drawn by the launcher: a new one there needs nothing here.
const LOOK = /^[a-z]{2,20}$/
const COLOR = /^#[0-9a-f]{6}$/
const EMOJI = /^(?:\p{RI}{2}|\p{Extended_Pictographic}[\p{Extended_Pictographic}\p{EMod}\uFE0F\u200D]*)$/u
/** Which parts of the linked Discord profile are shown. */
const PARTS = ['name', 'avatar', 'banner', 'frame', 'plate', 'tag', 'badges']
const line = (v, max) => (typeof v === 'string' ? v.replace(/[\u0000-\u001f\u007f\u200b-\u200f\u2028-\u202e\u2066-\u2069]/g, ' ').trim().slice(0, max) : '')
const look = v => (typeof v === 'string' && LOOK.test(v) ? v : null)
const amount = (v, max) => (Number.isFinite(v) && v >= 0 ? Math.min(max, Math.floor(v)) : 0)

const CARD_FACTS = ['playtime', 'sessions', 'version', 'friends', 'streak', 'longest', 'cape']
/** The profile card: design, pose, what it says. Designs and poses are drawn by the launcher. */
function cleanCard(raw) {
  if (!raw || typeof raw !== 'object' || !look(raw.style)) return null
  return { style: raw.style, pose: look(raw.pose), show: Array.isArray(raw.show) ? CARD_FACTS.filter(f => raw.show.includes(f)) : [], line: line(raw.line, 60) }
}

/** What may be stored of a profile a launcher sent; null when it isn't one. */
function cleanProfile(raw) {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null
  const links = {}
  for (const [kind, rule] of Object.entries(LINKS)) {
    const value = raw.links && Object.hasOwn(raw.links, kind) ? raw.links[kind] : null
    if (typeof value === 'string' && rule.test(value)) links[kind] = value
  }
  return {
    bio: line(raw.bio, MAX_BIO),
    pronouns: line(raw.pronouns, 24),
    note: line(raw.note, 60),
    emoji: typeof raw.emoji === 'string' && raw.emoji.length <= 16 && EMOJI.test(raw.emoji) ? raw.emoji : null,
    links,
    frame: look(raw.frame),
    effect: look(raw.effect),
    banner: look(raw.banner),
    plate: look(raw.plate),
    nameStyle: look(raw.nameStyle),
    show: Array.isArray(raw.show) ? PARTS.filter(p => raw.show.includes(p)) : [...PARTS],
    colors: Array.isArray(raw.colors) && raw.colors.length === 2 && raw.colors.every(c => typeof c === 'string' && COLOR.test(c)) ? [...raw.colors] : null,
    version: typeof raw.version === 'string' && VERSION.test(raw.version) ? raw.version : null,
    ownVersion: raw.ownVersion === true,
    showTime: raw.showTime !== false,
    playtimeMs: raw.showTime !== false ? amount(raw.playtimeMs, 20 * 365 * 86400000) : 0,
    sessions: raw.showTime !== false ? amount(raw.sessions, 1e6) : 0,
    open: raw.open === true,
    card: cleanCard(raw.card),
  }
}

const SNOW = /^\d{15,21}$/, PICTURE = /^(?:a_)?[0-9a-f]{32}$/, PLATE = /^nameplates\/[a-z0-9_/]{1,100}\/$/
const match = (v, rule) => (typeof v === 'string' && rule.test(v) ? v : null)
/** A Discord profile as our bot read it. Only names of pictures are kept: the launcher builds the addresses. */
function cleanDiscord(raw) {
  if (!raw || typeof raw !== 'object' || !match(raw.id, SNOW)) return null
  const tag = raw.tag && match(raw.tag.guild, SNOW) && match(raw.tag.badge, PICTURE) ? { text: line(raw.tag.text, 4), guild: raw.tag.guild, badge: raw.tag.badge } : null
  return {
    id: raw.id, name: line(raw.name, 32) || line(raw.user, 32), user: match(raw.user, /^[a-z0-9._]{2,32}$/),
    avatar: match(raw.avatar, PICTURE), banner: match(raw.banner, PICTURE),
    color: Number.isInteger(raw.color) && raw.color >= 0 && raw.color <= 0xffffff ? '#' + raw.color.toString(16).padStart(6, '0') : null,
    deco: match(raw.deco, PICTURE), plate: match(raw.plate, PLATE), plateColor: look(raw.plateColor),
    tag: tag?.text ? tag : null, flags: amount(raw.flags, 2 ** 31), boost: raw.boost === true, joined: amount(raw.joined, 1e14) || null,
  }
}

module.exports = { cleanProfile, cleanDiscord, LINKS }
