import { execFile } from 'child_process'
import crypto from 'crypto'
import fs from 'fs'
import os from 'os'
import path from 'path'
import { logger } from '../logs/Logger'

/**
 * For PCs whose data folder lies on a hard disk while Windows runs from an SSD: copies of what a game
 * start reads (libraries, mods, Fabric's unpacked mods) are kept on the SSD, and the game starts from
 * those. The data folder stays the one that counts: a copy that is missing or no longer like its
 * original is simply not used.
 */
const MIN_FREE = 10e9, MAX_KEPT = 3
/** More than this is not copied while the player waits for the game; the copy is renewed after it ends. */
const MAX_WAIT = 40e6

const forced = process.env.BLOSSOM_FAST_START
const store = (): string => forced || path.join(process.env.LOCALAPPDATA || os.tmpdir(), 'Blossom Start')
const keyOf = (dir: string): string => crypto.createHash('sha1').update(path.resolve(dir).toLowerCase()).digest('hex').slice(0, 12)
const own = (gameDir: string): string => path.join(store(), 'instances', keyOf(gameDir))

let worth: { root: string; answer: Promise<boolean> } | null = null
/** Whether the data folder is on a slower disk than the copies would be. Asked once. */
function slowDisk(root: string): Promise<boolean> {
  if (worth?.root !== root) worth = { root, answer: ask(root) }
  return worth.answer
}

function ask(root: string): Promise<boolean> {
  if (forced) return Promise.resolve(true)
  const from = path.resolve(root)[0], to = path.resolve(store())[0]
  if (process.platform !== 'win32' || !/^[A-Z]$/i.test(from) || !/^[A-Z]$/i.test(to) || from.toLowerCase() === to.toLowerCase()) return Promise.resolve(false)
  const kind = (d: string) => `(Get-Partition -DriveLetter ${d} | Get-Disk | Get-PhysicalDisk).MediaType`
  return new Promise(done => execFile('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', `"$(${kind(from)}),$(${kind(to)})"`], { windowsHide: true, timeout: 20000 }, (err, out) => {
    const [slow, fast] = String(out).trim().split(',')
    // Old hard disks say "Unspecified".
    done(!err && fast === 'SSD' && !!slow && slow !== 'SSD')
  }))
}

interface Seen { size: number; mtimeMs: number }
const look = (file: string): Seen | null => { try { const s = fs.statSync(file); return s.isFile() ? s : null } catch { return null } }
const same = (a: Seen | null, b: Seen | null): boolean => !!a && !!b && a.size === b.size && Math.abs(a.mtimeMs - b.mtimeMs) < 2000
const isLink = (file: string): boolean => { try { return fs.lstatSync(file).isSymbolicLink() } catch { return false } }

/** Where a shared file (a library, the game itself) has its copy; null for files outside the data folder. */
function copyPlace(root: string, file: string): string | null {
  const inside = path.relative(root, file)
  return !inside || inside.startsWith('..') || path.isAbsolute(inside) ? null : path.join(store(), 'shared', inside)
}

/** The copy of a shared file where there is a good one, otherwise the file itself. */
export function fastFile(root: string, file: string): string {
  const copy = copyPlace(root, file)
  return copy && same(look(copy), look(file)) ? copy : file
}

/** Set when a game starts while copies are being made: the rest waits for the next time. */
let hurry = false
const keepGoing = (): true => { if (hurry) throw new Error('ein Spiel startet'); return true }

async function copyOver(from: string, to: string): Promise<void> {
  const was = await fs.promises.stat(from), part = `${to}.part`
  await fs.promises.mkdir(path.dirname(to), { recursive: true })
  await fs.promises.copyFile(from, part)
  await fs.promises.utimes(part, was.atime, was.mtime)
  await fs.promises.rename(part, to)
}

const jars = (dir: string): string[] => { try { return fs.readdirSync(dir).filter(f => f.endsWith('.jar')) } catch { return [] } }

/** The copied mods folder, when it holds exactly the instance's mods. */
export function fastMods(gameDir: string): string | null {
  const from = path.join(gameDir, 'mods'), to = path.join(own(gameDir), 'mods')
  const mods = jars(from), copies = jars(to)
  return mods.length > 0 && mods.length === copies.length && mods.every(f => same(look(path.join(from, f)), look(path.join(to, f)))) ? to : null
}

/** Makes the copied mods folder like the instance's. Mods are copied up to `limit` bytes; more, and it stays unfinished. */
async function syncMods(gameDir: string, limit: number, each?: () => void): Promise<void> {
  const from = path.join(gameDir, 'mods'), to = path.join(own(gameDir), 'mods'), mods = jars(from)
  const changed = mods.filter(f => !same(look(path.join(from, f)), look(path.join(to, f))))
  if (changed.reduce((n, f) => n + (look(path.join(from, f))?.size ?? 0), 0) > limit) return
  for (const f of jars(to)) if (!mods.includes(f)) await fs.promises.rm(path.join(to, f), { force: true })
  for (const f of changed) { each?.(); await copyOver(path.join(from, f), path.join(to, f)) }
}

/** Fabric's folder of unpacked mods must be a real one or lead to this instance's own copy, or the game would not start. */
function checkLink(gameDir: string): void {
  const fabric = path.join(gameDir, '.fabric'), target = path.join(own(gameDir), 'fabric')
  if (!isLink(fabric)) return
  let good = false
  try { good = path.resolve(fs.realpathSync(fabric)) === path.resolve(fs.realpathSync(target)) } catch { /* the copy is gone */ }
  if (!good) fs.unlinkSync(fabric)
}

/** Right before a start: the folder to take the mods from, or null for the instance's own. Never throws. */
export async function beforeStart(gameDir: string): Promise<string | null> {
  hurry = true
  await renewing
  hurry = false
  try { checkLink(gameDir) } catch (err) { logger.warn('client', 'Schnellstart: .fabric nicht prüfbar', String(err)) }
  try {
    if (!fs.existsSync(path.join(own(gameDir), 'mods'))) return null
    await syncMods(gameDir, MAX_WAIT)
    return fastMods(gameDir)
  } catch (err) {
    logger.warn('client', 'Schnellstart: Kopie nicht nutzbar, das Original wird genommen', String(err))
    return null
  }
}

let renewing: Promise<void> | null = null
/** After a game, while Windows still has its files in memory: brings the copies up to date. Never throws. */
export function renewCopies(root: string, gameDir: string, files: string[]): Promise<void> {
  renewing ??= renew(root, gameDir, files).finally(() => { renewing = null })
  return renewing
}

async function renew(root: string, gameDir: string, files: string[]): Promise<void> {
  if (!files.length || !fs.existsSync(path.join(gameDir, 'mods'))) return
  const from = Date.now()
  try {
    if (!(await slowDisk(root))) return
    await fs.promises.mkdir(own(gameDir), { recursive: true })
    tidy(gameDir)
    const disk = await fs.promises.statfs(store())
    if (disk.bavail * disk.bsize < MIN_FREE) { logger.info('client', 'Schnellstart: zu wenig Platz auf der SSD'); return }
    let copied = 0
    for (const file of files) {
      const copy = copyPlace(root, file)
      if (!copy || !look(file) || same(look(copy), look(file))) continue
      keepGoing()
      await copyOver(file, copy); copied++
    }
    await syncMods(gameDir, Infinity, keepGoing)
    keepGoing()
    await moveFabric(gameDir)
    await fs.promises.writeFile(path.join(own(gameDir), 'from.txt'), gameDir)
    logger.info('client', `Schnellstart: Kopien auf der SSD sind aktuell (${copied} neu, ${((Date.now() - from) / 1000).toFixed(1)} s)`)
  } catch (err) {
    logger.warn('client', 'Schnellstart: Kopien nicht aktualisiert', String(err))
  }
}

/** Fabric looks for its unpacked mods only inside the game folder: that folder becomes a link to the SSD. */
async function moveFabric(gameDir: string): Promise<void> {
  const fabric = path.join(gameDir, '.fabric'), target = path.join(own(gameDir), 'fabric'), old = path.join(gameDir, '.fabric-old')
  checkLink(gameDir)
  if (isLink(fabric) || !fs.existsSync(fabric)) return
  await fs.promises.rm(target, { recursive: true, force: true })
  await fs.promises.cp(fabric, target, { recursive: true, preserveTimestamps: true, filter: keepGoing })
  await fs.promises.rm(old, { recursive: true, force: true })
  await fs.promises.rename(fabric, old)
  try { await fs.promises.symlink(target, fabric, 'junction') } catch (err) { await fs.promises.rename(old, fabric); throw err }
  await fs.promises.rm(old, { recursive: true, force: true })
}

/** Keeps the copies of the few instances played last, and none of deleted ones. */
function tidy(current: string): void {
  const dir = path.join(store(), 'instances'), at = (k: string) => { try { return fs.statSync(path.join(dir, k, 'from.txt')).mtimeMs } catch { return 0 } }
  const gone = (k: string) => { try { return !fs.existsSync(fs.readFileSync(path.join(dir, k, 'from.txt'), 'utf8')) } catch { return true } }
  const drop = (k: string) => fs.rmSync(path.join(dir, k), { recursive: true, force: true })
  const all = fs.readdirSync(dir).filter(k => k !== keyOf(current))
  all.filter(gone).forEach(drop)
  const others = all.filter(k => !gone(k)).sort((a, b) => at(b) - at(a))
  others.slice(MAX_KEPT - 1).forEach(drop)
}
