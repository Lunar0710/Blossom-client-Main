import fs from 'fs'
import path from 'path'
import Store from 'electron-store'
import { logger } from '../logs/Logger'

/**
 * The Blossom server the game connects to for other players' emotes and
 * cosmetics, and the launcher for friends, chat and invites (server/worker,
 * on Cloudflare Workers).
 */
export const DEFAULT_CRYSTAL_SERVER = 'wss://nexora-server.nexora-server-worker.workers.dev'

/** Instances shared by code (server/share.js) are kept in the same Cloudflare account as Blossom Helper. */
export const SHARE_SERVER = 'https://nexora-server.blossomclient.workers.dev'

/**
 * Only ws:// or wss:// with a plain host, port and path: the value ends up
 * as a JVM option, so anything else could smuggle in options of its own.
 */
const ADDRESS = /^wss?:\/\/[A-Za-z0-9.-]+(:\d{1,5})?(\/[A-Za-z0-9._~/-]*)?$/

export function isValidCrystalServer(value: unknown): value is string {
  return typeof value === 'string' && ADDRESS.test(value.trim())
}

export function crystalServerAddress(_store?: Store): string | null {
  return isValidCrystalServer(DEFAULT_CRYSTAL_SERVER) ? DEFAULT_CRYSTAL_SERVER : null
}

/**
 * cosmetics/equipped.json: which built-in cape is worn, as an id. The game
 * sends that id to the Blossom server; an uploaded cape is null and stays private.
 */
export function writeEquippedCapeId(dir: string, capeId: unknown): void {
  const id = typeof capeId === 'string' && /^[a-z]+-[a-z0-9]{1,24}$/.test(capeId) ? capeId : null
  const target = path.join(dir, 'equipped.json')
  const json = JSON.stringify({ cape: id })
  try {
    if (fs.existsSync(target) && fs.readFileSync(target, 'utf8') === json) return
    fs.writeFileSync(target, json)
  } catch (err) {
    logger.warn('launcher', 'equipped.json konnte nicht geschrieben werden', String(err))
  }
}
