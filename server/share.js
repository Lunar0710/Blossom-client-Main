'use strict'
// Instances shared by code: what may be stored, and which code it gets. A share only names files by
// their hash; the launcher that opens it fetches them from Modrinth itself, so nobody can hand out a
// file of their own this way.

const MAX_SHARE_BYTES = 64 * 1024
const MAX_FILES = 400
const LOADERS = ['fabric', 'vanilla', 'rust']
const FILE = /^(?:mods|resourcepacks|shaderpacks)\/(?!\.)[^\/\\:*?"<>|\u0000-\u001f]{1,180}\.(?:jar|zip)$/i
const SHA1 = /^[0-9a-f]{40}$/
/** Without 0/O and 1/I/L, which look the same when someone reads a code out. */
const LETTERS = '23456789ABCDEFGHJKMNPQRSTUVWXYZ'
const CODE = new RegExp(`^[${LETTERS}]{8}$`)

/** The share as it is stored, or null when it isn't one. */
function cleanShare(raw) {
  if (!raw || typeof raw !== 'object') return null
  const name = typeof raw.name === 'string' ? raw.name.replace(/[\u0000-\u001f\u007f\u200b-\u200f\u202a-\u202e]/g, '').trim().slice(0, 60) : ''
  if (!name || typeof raw.version !== 'string' || !/^\d{1,2}\.\d{1,2}(?:\.\d{1,2})?$/.test(raw.version) || !LOADERS.includes(raw.loader)) return null
  if (!Array.isArray(raw.files) || raw.files.length > MAX_FILES) return null
  const files = []
  for (const f of raw.files) {
    if (!f || typeof f.path !== 'string' || !FILE.test(f.path) || typeof f.sha1 !== 'string' || !SHA1.test(f.sha1)) return null
    files.push({ path: f.path, sha1: f.sha1 })
  }
  files.sort((a, b) => (a.path < b.path ? -1 : 1))
  const icon = typeof raw.icon === 'string' && /^(?:pic:[a-z0-9_]{1,40}:\d{1,2}|letter:\d{1,2})$/.test(raw.icon) ? raw.icon : null
  return { name, version: raw.version, loader: raw.loader, blossom: raw.blossom === true, icon, files }
}

/** Follows from the content: sharing the same instance twice gives the same code. */
async function shareCode(share) {
  const bytes = new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(JSON.stringify(share))))
  return Array.from(bytes.slice(0, 8), b => LETTERS[b % LETTERS.length]).join('')
}

module.exports = { cleanShare, shareCode, CODE, MAX_SHARE_BYTES }
