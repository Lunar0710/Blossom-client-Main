'use strict'
// Community capes: what a player may hand in. Only the front of the cape travels, as a plain PNG of one
// size; launcher and game lay it out as a cape themselves. Its id follows from its bytes, so whoever
// downloads one can check that it is the picture the team approved.

const WIDTH = 160, HEIGHT = 256
/** 160x256 pixels with alpha are 164 KB before compression. */
const MAX_PNG_BYTES = 200 * 1024
const CAPE_ID = /^cc-[0-9a-f]{20}$/
/** Pixels and their colours. Text, comments and camera data have no place in a cape. */
const CHUNKS = ['IHDR', 'PLTE', 'tRNS', 'sRGB', 'gAMA', 'cHRM', 'pHYs', 'sBIT', 'IDAT', 'IEND']
const REASONS = ['Nicht jugendfrei', 'Beleidigend', 'Rechte am Bild unklar', 'Zu schlechte Qualität', 'Passt nicht zu Blossom']

/** The bytes of a cape picture from base64, or null when it isn't exactly one. */
function readCape(base64) {
  if (typeof base64 !== 'string' || base64.length > Math.ceil(MAX_PNG_BYTES / 3) * 4 || !/^[A-Za-z0-9+/]+={0,2}$/.test(base64)) return null
  let bytes
  try { bytes = Uint8Array.from(atob(base64), c => c.charCodeAt(0)) } catch { return null }
  if (bytes.length < 57 || [137, 80, 78, 71, 13, 10, 26, 10].some((b, i) => bytes[i] !== b)) return null
  const view = new DataView(bytes.buffer)
  let at = 8, first = true, pixels = false
  while (at + 12 <= bytes.length) {
    const length = view.getUint32(at), type = String.fromCharCode(...bytes.subarray(at + 4, at + 8))
    if (!CHUNKS.includes(type) || first !== (type === 'IHDR') || at + 12 + length > bytes.length) return null
    if (first && (length !== 13 || view.getUint32(at + 8) !== WIDTH || view.getUint32(at + 12) !== HEIGHT)) return null
    first = false
    pixels ||= type === 'IDAT'
    at += 12 + length
    if (type === 'IEND') return pixels && at === bytes.length ? bytes : null
  }
  return null
}

async function capeId(bytes) {
  const hash = new Uint8Array(await crypto.subtle.digest('SHA-256', bytes))
  return 'cc-' + Array.from(hash.slice(0, 10), b => b.toString(16).padStart(2, '0')).join('')
}

function cleanCapeName(raw) {
  return typeof raw === 'string' ? raw.replace(/[\u0000-\u001f\u007f\u200b-\u200f\u202a-\u202e\u2066-\u2069]/g, '').replace(/\s+/g, ' ').trim().slice(0, 24) : ''
}

module.exports = { readCape, capeId, cleanCapeName, CAPE_ID, MAX_PNG_BYTES, REASONS }
