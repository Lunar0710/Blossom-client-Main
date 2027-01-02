'use strict'
// Shared pack combos: which part of the game (crystal, totem, sword) comes from which Modrinth pack.
// Only ids travel, never files; the game fetches every pack from its creator's own page.
const { cleanCapeName } = require('./capes')

const SLOT = /^[a-z0-9_]{1,30}$/
const PROJECT = /^[A-Za-z0-9]{8}$/
const COMBO_ID = /^pk-[0-9a-f]{20}$/
const MAX_PARTS = 80
const MAX_PACKS = 12

/** { name, parts } from what a player sends, or null when it is no combo. */
function cleanCombo(name, parts) {
  const clean = cleanCapeName(name)
  if (!clean || !parts || typeof parts !== 'object' || Array.isArray(parts)) return null
  const all = Object.entries(parts)
  if (!all.length || all.length > MAX_PARTS) return null
  if (all.some(([slot, pack]) => !SLOT.test(slot) || typeof pack !== 'string' || !PROJECT.test(pack))) return null
  if (new Set(all.map(p => p[1])).size > MAX_PACKS) return null
  return { name: clean, parts: Object.fromEntries(all.sort((a, b) => (a[0] < b[0] ? -1 : 1))) }
}

/** The same parts are the same combo, whatever it is called. */
async function comboId(parts) {
  const hash = new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(JSON.stringify(parts))))
  return 'pk-' + Array.from(hash.slice(0, 10), b => b.toString(16).padStart(2, '0')).join('')
}

module.exports = { cleanCombo, comboId, COMBO_ID }
