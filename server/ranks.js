'use strict'
/**
 * Ranks, read from the published ranks.json the launcher already uses
 * (RankSyncService.ts), refreshed every few minutes. The owner's rank lives
 * only in their own launcher, so owners come from the OWNERS setting.
 * What an owner grants or takes away through the server itself (worker,
 * "rank-set") is kept in `own` and counts before the file.
 */
const RANK_ORDER = ['owner', 'co_owner', 'admin', 'staff', 'developer', 'media', 'crystal_plus', 'member']
const DEFAULT_URL = 'https://raw.githubusercontent.com/Lunar0710/Blossom-client-Main/main/ranks.json'
const REFRESH_MS = 5 * 60 * 1000

/** Same rule as the launcher's meetsRank: at or above the required rank. */
function meetsRank(rank, required) {
  const have = RANK_ORDER.indexOf(rank), need = RANK_ORDER.indexOf(required)
  return have >= 0 && need >= 0 && have <= need
}

/** Crystal+ perks: every rank above member has them. */
function hasPerks(rank) {
  return meetsRank(rank, 'crystal_plus')
}

/** The rank others see: an owner may show another one than their own. */
function shownRank(rank, look) {
  return rank === 'owner' && RANK_ORDER.includes(look) ? look : rank
}

/** A grant from an owner's launcher, reduced to what may be stored; null when it isn't one. */
function cleanGrant(username, raw) {
  if (!raw || typeof raw !== 'object' || raw.rank === 'owner' || !RANK_ORDER.includes(raw.rank)) return null
  if (raw.expiresAt !== undefined && !(Number.isFinite(raw.expiresAt) && raw.expiresAt > Date.now())) return null
  return {
    username, rank: raw.rank, grantedAt: Date.now(),
    ...(raw.expiresAt ? { expiresAt: raw.expiresAt } : {}),
    ...(raw.tester === true ? { tester: true } : {}),
    ...(raw.early === true ? { early: true } : {}),
  }
}

class RankBook {
  constructor({ url, owners = [] } = {}) {
    this.url = url || DEFAULT_URL
    this.owners = new Set(owners.map(n => n.toLowerCase()))
    this.grants = {}
    /** By name in lower case: a grant, or null for one taken away. */
    this.own = {}
    /** The file has been read at least once. */
    this.loaded = false
    this.timer = null
  }

  rankOf(name) {
    const key = String(name || '').toLowerCase()
    if (this.owners.has(key)) return 'owner'
    const grant = Object.hasOwn(this.own, key) ? this.own[key] : this.grants[key]
    if (!grant || !RANK_ORDER.includes(grant.rank)) return 'member'
    if (typeof grant.expiresAt === 'number' && grant.expiresAt < Date.now()) return 'member'
    return grant.rank
  }

  hasPerks(rank) {
    return hasPerks(rank)
  }

  /** Every grant that counts right now. */
  all() {
    return Object.fromEntries(Object.entries({ ...this.grants, ...this.own })
      .filter(([, g]) => g && !(typeof g.expiresAt === 'number' && g.expiresAt < Date.now())))
  }

  async refresh() {
    try {
      const res = await fetch(`${this.url}?t=${Date.now()}`, { signal: AbortSignal.timeout(10000) })
      if (!res.ok) throw new Error(`HTTP ${res.status}`)
      const body = await res.json()
      if (body && typeof body.grants === 'object') { this.grants = body.grants; this.loaded = true }
    } catch (err) {
      // Keep the last list; a short GitHub outage must not strip everyone's rank.
      console.warn('ranks.json not refreshed:', err.message)
    }
  }

  start() {
    this.refresh()
    this.timer = setInterval(() => this.refresh(), REFRESH_MS)
  }

  stop() {
    clearInterval(this.timer)
  }
}

module.exports = { RankBook, cleanGrant, meetsRank, hasPerks, shownRank, RANK_ORDER }
