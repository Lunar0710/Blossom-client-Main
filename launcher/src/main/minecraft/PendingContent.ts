import fs from 'fs'
import path from 'path'

/**
 * Changes to an instance's mods, packs and shaders while its game is running. The game holds its
 * files open, so they are only written down here (new files wait in .blossom-next) and carried out
 * once the game is closed. The lists already show what the next start will have.
 */
const FOLDER = '.blossom-next'

/** What becomes of one file in a content folder: its new name, or null when it goes. */
interface Change { becomes: string | null; staged?: boolean }
/** "mods/file.jar" → its change. */
type Changes = Record<string, Change>

let isRunning: (instanceId: string) => boolean = () => false
export function setRunningCheck(check: (instanceId: string) => boolean): void { isRunning = check }
export function mustWait(instanceId: string): boolean { return isRunning(instanceId) }

const listFile = (gameDir: string) => path.join(gameDir, FOLDER, 'changes.json')
const key = (folder: string, file: string) => `${folder}/${file}`

function read(gameDir: string): Changes {
  try { return JSON.parse(fs.readFileSync(listFile(gameDir), 'utf8')) as Changes } catch { return {} }
}

function write(gameDir: string, changes: Changes): void {
  if (!Object.keys(changes).length) { fs.rmSync(path.join(gameDir, FOLDER), { recursive: true, force: true }); return }
  fs.mkdirSync(path.join(gameDir, FOLDER), { recursive: true })
  fs.writeFileSync(listFile(gameDir), JSON.stringify(changes, null, 1))
}

/** The file on disk behind a name from the list: the changes may have given it another one. */
function original(changes: Changes, folder: string, name: string): string {
  for (const [k, c] of Object.entries(changes)) if (c.becomes === name && k.startsWith(folder + '/')) return k.slice(folder.length + 1)
  return name
}

const stagedPath = (gameDir: string, folder: string, file: string) => path.join(gameDir, FOLDER, folder, file)

export function pendingRename(gameDir: string, folder: string, name: string, next: string): void {
  const changes = read(gameDir), real = original(changes, folder, name), old = changes[key(folder, real)]
  if (!old?.staged && next === real) delete changes[key(folder, real)]
  else {
    if (old?.staged) fs.renameSync(stagedPath(gameDir, folder, old.becomes!), stagedPath(gameDir, folder, next))
    changes[key(folder, real)] = { ...old, becomes: next }
  }
  write(gameDir, changes)
}

export function pendingRemove(gameDir: string, folder: string, name: string): void {
  const changes = read(gameDir), real = original(changes, folder, name), old = changes[key(folder, real)]
  if (old?.staged) fs.rmSync(stagedPath(gameDir, folder, old.becomes!), { force: true })
  changes[key(folder, real)] = { becomes: null }
  write(gameDir, changes)
}

/** Puts a new version in place of a file at the next start; a switched-off file stays off. Returns its name. */
export function pendingReplace(gameDir: string, folder: string, name: string, newName: string, data: Buffer): string {
  const changes = read(gameDir), real = original(changes, folder, name), old = changes[key(folder, real)]
  const next = (old?.becomes ?? real).endsWith('.disabled') ? newName + '.disabled' : newName
  if (old?.staged) fs.rmSync(stagedPath(gameDir, folder, old.becomes!), { force: true })
  fs.mkdirSync(path.join(gameDir, FOLDER, folder), { recursive: true })
  fs.writeFileSync(stagedPath(gameDir, folder, next), data)
  changes[key(folder, real)] = { becomes: next, staged: true }
  write(gameDir, changes)
  return next
}

/** The path a listed name stands for right now. */
export function actualPath(gameDir: string, folder: string, name: string): string {
  const changes = read(gameDir), real = original(changes, folder, name)
  const file = path.join(gameDir, folder, real)
  return changes[key(folder, real)]?.staged ? stagedPath(gameDir, folder, name) : file
}

/** For each file in a folder that will change: its name after the next start (null: gone) and where its content is now. */
export function pendingIn(gameDir: string, folder: string): Map<string, { becomes: string | null; file: string }> {
  const out = new Map<string, { becomes: string | null; file: string }>()
  for (const [k, c] of Object.entries(read(gameDir))) {
    if (!k.startsWith(folder + '/')) continue
    const real = k.slice(folder.length + 1)
    out.set(real, { becomes: c.becomes, file: c.staged ? stagedPath(gameDir, folder, c.becomes!) : path.join(gameDir, folder, real) })
  }
  return out
}

/** Carries the changes out. What is still locked stays on the list for the next try. Returns how many are done. */
export function applyPending(gameDir: string): number {
  const changes = read(gameDir)
  let done = 0
  for (const [k, c] of Object.entries(changes)) {
    const [folder, real] = [k.slice(0, k.indexOf('/')), k.slice(k.indexOf('/') + 1)]
    // The list lies in the instance's folder: only plain names inside a content folder are touched.
    if (!/^(mods|resourcepacks|shaderpacks)$/.test(folder) || [real, c.becomes ?? 'x'].some(n => n !== path.basename(n) || n === '..')) { delete changes[k]; continue }
    const from = path.join(gameDir, folder, real), to = c.becomes === null ? null : path.join(gameDir, folder, c.becomes)
    try {
      if (c.staged && to) {
        const staged = stagedPath(gameDir, folder, c.becomes!)
        // The new one first: if the old one can't go yet, nothing is lost and it is tried again.
        if (fs.existsSync(staged)) fs.copyFileSync(staged, to)
        if (from !== to) fs.rmSync(from, { force: true })
        fs.rmSync(staged, { force: true })
      } else if (to === null) fs.rmSync(from, { force: true })
      else if (fs.existsSync(from)) fs.renameSync(from, to)
      delete changes[k]
      done++
    } catch { /* still open in the game */ }
  }
  if (done || !Object.keys(changes).length) write(gameDir, changes)
  return done
}
