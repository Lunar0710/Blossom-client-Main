import fs from 'fs'
import os from 'os'
import path from 'path'
import { logger } from '../logs/Logger'
import { fastFile, fastMods } from './FastStart'

/**
 * Reads what a game start needs into Windows' file cache, one file after the other. On a hard
 * disk the game itself jumps between hundreds of files, which takes minutes while its window
 * does not answer; read in a row, the same files take seconds. Already cached, it is over at once.
 */
const MAX_BYTES = 900 * 1024 * 1024
/** Left free, so reading ahead never pushes out what the PC is working with. */
const SPARE_BYTES = 1500 * 1024 * 1024

let running: { key: string; done: Promise<void> } | null = null

interface Known { last: string; files: Record<string, string[]> }

const known = (root: string): Known => {
  try {
    const k = JSON.parse(fs.readFileSync(path.join(root, 'read-ahead.json'), 'utf8'))
    if (typeof k.last === 'string' && k.files && typeof k.files === 'object') return k
  } catch { /* the first start */ }
  return { last: '', files: {} }
}

/** Remembers which files this instance's start needs; its mods are looked up anew each time. */
export function rememberFiles(root: string, gameDir: string, files: string[]): void {
  const k = known(root)
  delete k.files[gameDir]
  const kept = Object.entries(k.files).slice(-4)
  try { fs.writeFileSync(path.join(root, 'read-ahead.json'), JSON.stringify({ last: gameDir, files: { ...Object.fromEntries(kept), [gameDir]: files } })) } catch { /* only slower */ }
}

/** The files remembered for an instance. */
export const startFiles = (root: string, gameDir: string): string[] => known(root).files[gameDir] ?? []

/** Reads an instance's files, or those of the one played last. Never throws. */
export function readAhead(root: string, gameDir?: string): Promise<void> {
  const k = known(root), dir = gameDir ?? k.last
  if (!dir || !k.files[dir]) return Promise.resolve()
  if (running?.key === dir) return running.done
  const done = read([...k.files[dir].map(f => fastFile(root, f)), ...jars(fastMods(dir) ?? path.join(dir, 'mods')), ...unpacked(dir)]).catch(() => {}).finally(() => { if (running?.done === done) running = null })
  running = { key: dir, done }
  return done
}

function jars(dir: string): string[] {
  try { return fs.readdirSync(dir).filter(f => f.endsWith('.jar')).map(f => path.join(dir, f)) } catch { return [] }
}

/** What Fabric made of the game and of the mods inside mods at the last start; it reads that instead of the originals. */
function unpacked(dir: string): string[] {
  const fabric = path.join(dir, '.fabric')
  let games: string[] = []
  try { games = fs.readdirSync(path.join(fabric, 'remappedJars')).sort((a, b) => a.localeCompare(b, 'en', { numeric: true })) } catch { /* not started yet */ }
  return [...(games.length ? jars(path.join(fabric, 'remappedJars', games[games.length - 1])) : []), ...jars(path.join(fabric, 'processedMods'))]
}

async function read(files: string[]): Promise<void> {
  const from = Date.now(), buffer = Buffer.allocUnsafe(1024 * 1024)
  let bytes = 0
  for (const file of new Set(files)) {
    if (bytes > MAX_BYTES || os.freemem() < SPARE_BYTES) break
    const handle = await fs.promises.open(file, 'r').catch(() => null)
    if (!handle) continue
    try {
      for (let n; (n = (await handle.read(buffer, 0, buffer.length, null)).bytesRead) > 0;) bytes += n
    } catch { /* the game reads it itself */ } finally { await handle.close() }
  }
  logger.info('client', `Vorausgelesen: ${Math.round(bytes / 1048576)} MB in ${((Date.now() - from) / 1000).toFixed(1)} s`)
}
