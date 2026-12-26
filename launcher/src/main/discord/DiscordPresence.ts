import fs from 'fs'
import { Client } from '@xhayper/discord-rpc'
import Store from 'electron-store'
import { logger } from '../logs/Logger'

/** Blossom Helper's application id (public, not a secret). The status itself is named "Blossom" below. */
const APPLICATION_ID = '1585407841894932612'
const SITE = 'https://lunar0710.github.io/Blossom-client-Main/'

/**
 * Servers named in the status. Any other address may be a friend's private server or somebody's
 * home connection, so for those the status only says "Multiplayer".
 */
const SERVERS: Record<string, string> = {
  'hypixel.net': 'Hypixel', 'gommehd.net': 'GommeHD', 'cubecraft.net': 'CubeCraft', 'hugosmp.net': 'HugoSMP', 'donutsmp.net': 'DonutSMP',
  'opsucht.net': 'OPSUCHT', 'minemen.club': 'Minemen Club', 'pvplegacy.net': 'PvP Legacy', 'mcpvp.club': 'MCPVP', 'stray.gg': 'Stray',
}

/** Where the game's log says the player went last, or null when it says nothing about it. */
export function placeIn(log: string): string | null {
  const last = [...log.matchAll(/Connecting to ([^,\s]+), \d+|Starting integrated minecraft server/g)].pop()
  if (!last) return null
  if (!last[1]) return 'Einzelspieler'
  const host = last[1].toLowerCase().replace(/\.$/, ''), known = Object.keys(SERVERS).find(d => host === d || host.endsWith('.' + d))
  return known ? `Auf ${SERVERS[known]}` : 'Multiplayer'
}

export interface PresenceState {
  /** Short line, e.g. "Spielt Minecraft 1.21.11". */
  details?: string
  /** Second line, e.g. the instance name. */
  state?: string
  /** When the current activity started, for Discord's elapsed timer. */
  startedAt?: number
}

/**
 * Rich Presence for the launcher.
 *
 * Discord being closed is the normal case, not an error: connecting simply
 * fails and everything here becomes a no-op, so a missing Discord must never
 * surface as a broken launcher. Reconnection is attempted lazily on the next
 * update rather than on a timer, to avoid hammering the socket forever on a
 * machine that has no Discord installed at all.
 */
export class DiscordPresence {
  private client: Client | null = null
  private connecting: Promise<boolean> | null = null
  private connected = false
  private lastState: PresenceState | null = null
  private store: Store
  private watcher: NodeJS.Timeout | null = null

  constructor(store: Store) {
    this.store = store
  }

  isEnabled(): boolean {
    // Defaults to on — it's a visible feature people expect to just work.
    return this.store.get('discord.enabled', true) as boolean
  }

  setEnabled(enabled: boolean): void {
    this.store.set('discord.enabled', enabled)
    if (!enabled) this.clear()
    else if (this.lastState) this.update(this.lastState)
  }

  /** False until a Discord application id is compiled in, in which case presence can never connect. */
  isConfigured(): boolean {
    return !!APPLICATION_ID
  }

  isConnected(): boolean {
    return this.connected
  }

  private async connect(): Promise<boolean> {
    if (this.connected) return true
    if (!APPLICATION_ID) return false
    if (this.connecting) return this.connecting

    this.connecting = (async () => {
      try {
        const client = new Client({ clientId: APPLICATION_ID })
        client.on('disconnected', () => {
          this.connected = false
          this.client = null
        })
        await client.login()
        this.client = client
        this.connected = true
        logger.info('launcher', 'Discord Rich Presence verbunden')
        return true
      } catch {
        // Discord not running / not installed — expected, stays quiet.
        this.connected = false
        this.client = null
        return false
      } finally {
        this.connecting = null
      }
    })()

    return this.connecting
  }

  async update(state: PresenceState): Promise<void> {
    this.lastState = state
    if (!this.isEnabled()) return
    if (!(await this.connect())) return

    try {
      await this.client?.user?.setActivity({
        name: 'Blossom',
        details: state.details,
        state: state.state,
        startTimestamp: state.startedAt,
        largeImageKey: SITE + 'icon.png',
        largeImageText: 'Blossom',
        buttons: [{ label: 'Blossom ansehen', url: SITE }],
        instance: false,
      })
    } catch (err) {
      logger.debug?.('launcher', `Discord-Presence-Update fehlgeschlagen: ${String(err)}`)
      this.connected = false
      this.client = null
    }
  }

  async clear(): Promise<void> {
    if (!this.connected) return
    try {
      await this.client?.user?.clearActivity()
    } catch {
      // Nothing to recover from — presence is cosmetic.
    }
  }

  /** Back to the default "sitting in the launcher" line. */
  idle(): Promise<void> {
    this.unwatch()
    return this.update({ details: 'Im Launcher', startedAt: Date.now() })
  }

  /** A game is running; its log tells which server the player is on. */
  playing(what: string, logFile: string): Promise<void> {
    this.unwatch()
    const startedAt = Date.now()
    let at = 0, place = ''
    this.watcher = setInterval(() => {
      const before = place
      try {
        const size = fs.statSync(logFile).size
        if (size < at) at = 0
        // Only what is new, with a little overlap for a line cut in half.
        const from = Math.max(0, at - 200), chunk = Buffer.alloc(size - from), fd = fs.openSync(logFile, 'r')
        try { fs.readSync(fd, chunk, 0, chunk.length, from) } finally { fs.closeSync(fd) }
        at = size
        place = placeIn(chunk.toString('utf8')) ?? place
      } catch { /* no log yet */ }
      // Also when Discord was opened after the game.
      if (place !== before || !this.connected) void this.update({ details: what, state: place || undefined, startedAt })
    }, 15_000)
    return this.update({ details: what, startedAt })
  }

  private unwatch(): void {
    if (this.watcher) clearInterval(this.watcher)
    this.watcher = null
  }
}
