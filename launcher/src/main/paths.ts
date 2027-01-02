import path from 'path'
import os from 'os'
import fs from 'fs'

/**
 * Where Blossom keeps everything that isn't the app itself: instances, the
 * downloaded JDK, caches, logs, cosmetics.
 *
 * Configurable because the default sits on the system drive, and a large
 * modpack collection is exactly the thing people want on another disk. It is
 * read from a module-level variable rather than the store on every call, since
 * this is used deep inside path helpers that have no store reference.
 */
const DEFAULT_ROOT = path.join(os.homedir(), '.blossom')
/** The folder made inside a drive or folder the player picks. */
export const ROOT_NAME = 'BlossomClient'

let dataRoot = DEFAULT_ROOT

export function crystalRoot(): string {
  return dataRoot
}

export function defaultCrystalRoot(): string {
  return DEFAULT_ROOT
}

/** Called once at startup with the stored value, and again whenever the user changes it. */
export function setCrystalRoot(root: string | undefined | null): void {
  dataRoot = root && root.trim() ? root : DEFAULT_ROOT
}

/** Renames a folder on the same drive. False while something in it is open; the next start tries again. */
function renamed(from: string, to: string): boolean {
  if (!fs.existsSync(from)) return fs.existsSync(to)
  if (fs.existsSync(to)) return false
  try { fs.renameSync(from, to); return true } catch { return false }
}

/**
 * The data folder used to be called ~/.crystal or <picked>/Nexora. Renames it and
 * points the saved paths of the instances at the new name. A rename keeps every
 * world and setting in place; if it does not work, everything stays as it was.
 */
export function renameOldRoot(store: { get(key: string): unknown; set(key: string, value: unknown): void }): void {
  const stored = store.get('dataRoot') as string | undefined
  const old = stored?.trim() ? stored : path.join(os.homedir(), '.crystal')
  const base = path.basename(old).toLowerCase()
  if (base !== 'nexora' && base !== '.crystal') return
  const next = stored?.trim() ? path.join(path.dirname(old), ROOT_NAME) : DEFAULT_ROOT
  const had = fs.existsSync(old)
  if (!renamed(old, next)) {
    // Still in use: go on with the old folder for now. Without one there is nothing to keep.
    if (had) store.set('dataRoot', old)
    return
  }
  const moved = (v: unknown): unknown => typeof v === 'string'
    ? (v === old || v.startsWith(old + path.sep) ? next + v.slice(old.length) : v)
    : Array.isArray(v) ? v.map(moved)
    : v && typeof v === 'object' ? Object.fromEntries(Object.entries(v).map(([k, x]) => [k, moved(x)])) : v
  const instances = store.get('instances')
  if (instances) store.set('instances', moved(instances))
  store.set('dataRoot', next)
}

/** Settings of the Blossom mod inside a game folder; older versions called it .crystal. */
export function modDir(gameDir: string): string {
  const next = path.join(gameDir, '.blossom'), old = path.join(gameDir, '.crystal')
  return fs.existsSync(old) && !renamed(old, next) && !fs.existsSync(next) ? old : next
}

/** A file that used to have another name: renamed once. While the old one is in use it stays the one to use. */
function movedFile(dir: string, old: string, next: string): string {
  const from = path.join(dir, old), to = path.join(dir, next)
  return fs.existsSync(from) && !renamed(from, to) && !fs.existsSync(to) ? from : to
}

/** The launcher's own log of an instance's last start. */
export const launchLog = (gameDir: string, copy = 1): string =>
  copy > 1 ? path.join(gameDir, `blossom-launch-${copy}.log`) : movedFile(gameDir, 'crystal-launch.log', 'blossom-launch.log')
/** Which copy of an instance an error is about: its message names that copy's log. */
export const copyOf = (errorMessage?: string): number =>
  Number(String(errorMessage ?? '').match(/blossom-launch-(\d+)\.log/)?.[1]) || 1
/** The settings of the Blossom modules inside a game folder. */
export const modConfig = (gameDir: string): string => movedFile(path.join(modDir(gameDir), 'config'), 'crystal.json', 'blossom.json')
/** Mod profiles, trusted mods and kept client jars of an instance. */
export const modProfilesFile = (gameDir: string): string => movedFile(gameDir, 'crystal-mod-profiles.json', 'blossom-mod-profiles.json')
export const trustedModsFile = (gameDir: string): string => movedFile(gameDir, '.nexora-trusted-mods.json', '.blossom-trusted-mods.json')

/** crystalRoot()/<segments>, with the directory created. */
export function crystalPath(...segments: string[]): string {
  return path.join(dataRoot, ...segments)
}

/**
 * True for a bare file name that stays inside the folder it is joined onto.
 * File names reach the main process from the renderer (mods list, auto-fix) and
 * from download APIs (Modrinth's "filename"); without this, a name like
 * "../../x" would let path.join step outside the instance folder.
 */
export function isPlainFileName(name: unknown): name is string {
  return typeof name === 'string'
    && name.length > 0
    && name !== '.' && name !== '..'
    && !/[\\/]/.test(name)
    && path.basename(name) === name
}

/**
 * The joined path, or null if it would land outside `base`. For relative paths
 * that come from archives (modpack entries and overrides), where a crafted
 * "../" or absolute path could otherwise write anywhere on disk.
 */
export function resolveInside(base: string, relative: string): string | null {
  const root = path.resolve(base)
  const target = path.resolve(root, relative)
  return target === root || target.startsWith(root + path.sep) ? target : null
}

/** True if the folder can be used as a data root — i.e. it exists (or can be made) and is writable. */
export function canUseAsRoot(root: string): { ok: boolean; error?: string } {
  try {
    fs.mkdirSync(root, { recursive: true })
    fs.accessSync(root, fs.constants.W_OK)
    return { ok: true }
  } catch (err) {
    return { ok: false, error: err instanceof Error ? err.message : 'Ordner nicht beschreibbar' }
  }
}
