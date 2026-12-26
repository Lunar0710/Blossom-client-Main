import Store from 'electron-store'
import { DEFAULT_CRYSTAL_SERVER } from '../cosmetics/CrystalServer'
import { logger } from '../logs/Logger'
import type { RankGrant } from './AuthManager'

// Electron ships Node 18+'s global fetch, but this tsconfig's lib is ES2020
// only (no DOM), so it's declared locally rather than pulling in a DOM lib.
declare function fetch(url: string, init?: {
  method?: string
  headers?: Record<string, string>
  body?: string
}): Promise<{ ok: boolean; status: number; json(): Promise<any>; text(): Promise<string> }>

/** Only read when the Blossom server can't be asked and nothing is cached yet. */
const RAW_URL = 'https://raw.githubusercontent.com/Lunar0710/Blossom-client-Main/main/ranks.json'

/** Raw ranks.json shape. Keys are lowercased Minecraft usernames. */
interface RanksFile {
  updatedAt: number
  grants: Record<string, RankGrant>
  /** Cosmetics given to single players; only the server's list has them. */
  cosmetics?: Gifts
}

export type Gifts = Record<string, { username: string; items: string[] }>

/**
 * The ranks everyone sees, from the Blossom server (GET /ranks: ranks.json in
 * the public repo plus what the owner granted since). Granting goes through
 * NexoraNet.setGrant: the server knows the owner by the Minecraft account.
 *
 * This is cosmetic-only: nothing here is an authorization boundary, it just
 * decides which badge someone sees.
 */
export class RankSyncService {
  private store: Store
  private inFlight: Promise<unknown> | null = null

  constructor(store: Store) {
    this.store = store
  }

  /**
   * Resolves once the startup fetch has finished. On a brand new install the
   * cache is empty, so answering getRank() before the first fetch lands would
   * report "member" to someone who actually has a published rank — they'd only
   * see it after restarting the launcher.
   */
  async ready(): Promise<void> {
    if (this.inFlight) await this.inFlight.catch(() => {})
  }

  /**
   * Re-reads the published ranks periodically. Without this a rank stays in
   * place for the whole session after the owner revokes it — the launcher
   * would only notice on its next start.
   */
  startAutoRefresh(intervalMs = 3 * 60 * 1000): void {
    setInterval(() => { this.fetchRemoteGrants() }, intervalMs).unref?.()
  }

  // --- reading (every launcher) -------------------------------------------

  /** Last successfully fetched remote grants — used when offline so ranks don't flicker away. */
  getCachedRemoteGrants(): Record<string, RankGrant> {
    return (this.store.get('ranks.remoteCache') as Record<string, RankGrant>) || {}
  }

  /** Cosmetics given to single players, by name in lower case. */
  gifts(): Gifts { return (this.store.get('ranks.gifts') as Gifts) || {} }

  /**
   * Fetches the published ranks. Falls back to the last cached copy on any
   * failure (offline, rate limit, file not created yet) rather than wiping
   * everyone's rank because a request failed.
   */
  fetchRemoteGrants(): Promise<Record<string, RankGrant>> {
    const promise = this.doFetch()
    this.inFlight = promise
    return promise
  }

  private async doFetch(): Promise<Record<string, RankGrant>> {
    try {
      const own = await fetch(DEFAULT_CRYSTAL_SERVER.replace(/^ws/, 'http') + '/ranks').catch(() => null)
      let res = own
      if (!own?.ok) {
        // ranks.json alone lacks the newer grants, so the last full list is better.
        if (Object.keys(this.getCachedRemoteGrants()).length) return this.getCachedRemoteGrants()
        // Cache-busting query: raw.githubusercontent.com caches for ~5 minutes.
        res = await fetch(`${RAW_URL}?t=${Date.now()}`)
      }
      if (!res?.ok) {
        logger.warn('launcher', `Rang-Sync: HTTP ${res?.status}`)
        return this.getCachedRemoteGrants()
      }

      const data = JSON.parse(await res.text()) as RanksFile
      const grants = data?.grants || {}
      this.store.set('ranks.remoteCache', grants)
      if (data?.cosmetics) this.store.set('ranks.gifts', data.cosmetics)
      return grants
    } catch (err) {
      logger.warn('launcher', 'Rang-Sync fehlgeschlagen, nutze lokalen Cache', String(err))
      return this.getCachedRemoteGrants()
    }
  }
}
