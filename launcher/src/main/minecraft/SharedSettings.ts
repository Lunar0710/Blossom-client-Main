import fs from 'fs'
import path from 'path'
import { logger } from '../logs/Logger'
import { modConfig, modDir } from '../paths'
import { PICTURE_KEYS } from './GameOptions'

/**
 * The same settings in every instance: Minecraft's own (options.txt), Blossom's modules, menu and
 * profiles, and Sodium's video settings.
 *
 * Before a start, what the player changed anywhere since the last time is collected, the oldest
 * first, and the instance about to start gets the result. "Changed" is measured against a copy of
 * what the instance had when it was last looked at (its base), so one that wasn't played for weeks
 * doesn't bring its old values back, and it doesn't matter whether the launcher saw the game end.
 */
export interface Sharer { id: string; version: string; loader: string; gameDir: string; blossom: boolean; lite: boolean; /** Blossom Rust with Max FPS. */ fast?: boolean }

type Values = Record<string, string>
/** Everything by group; a group is what may be shared with each other ("options/new", "picture/new/lite"). */
type Groups = Record<string, Values>
interface Part { group: string; values: Values; removable?: boolean }

/** Belongs to one instance: its version, packs that lie in its folder, its graphics system, window state. */
const OWN = new Set(['version', 'resourcePacks', 'incompatibleResourcePacks', 'lastServer', 'startedCleanly', 'overrideWidth', 'overrideHeight',
  'preferredGraphicsBackend', 'preferDXGIPresent', 'glDebugVerbosity'])
const PICTURE = new Set(PICTURE_KEYS)
/** Texture pack lists, also the ones mods keep under names of their own. */
const PACK_LIST = /resourcepacks$/i
const isOwn = (key: string) => OWN.has(key) || PACK_LIST.test(key)

/** What Minecraft starts with. The very first time these lose against anything the player set, even in an instance played long ago. */
const KEYS: Values = {
  attack: 'mouse.left', use: 'mouse.right', forward: 'w', left: 'a', back: 's', right: 'd', jump: 'space', sneak: 'left.shift', sprint: 'left.control', drop: 'q',
  inventory: 'e', chat: 't', playerlist: 'tab', pickItem: 'mouse.middle', command: 'slash', socialInteractions: 'p', screenshot: 'f2', togglePerspective: 'f5',
  smoothCamera: 'unknown', fullscreen: 'f11', spectatorOutlines: 'unknown', spectatorHotbar: 'mouse.middle', swapOffhand: 'f', saveToolbarActivator: 'c', loadToolbarActivator: 'x', advancements: 'l', quickActions: 'g',
  toggleGui: 'f1', toggleSpectatorShaderEffects: 'f4', ...Object.fromEntries(Array.from({ length: 9 }, (_, i) => [`hotbar.${i + 1}`, String(i + 1)])),
}
const STANDARD: Values = {
  ...Object.fromEntries(Object.entries(KEYS).map(([k, v]) => [`key_key.${k}`, v.startsWith('mouse.') ? `key.${v}` : `key.keyboard.${v}`])),
  fov: '0.0', mouseSensitivity: '0.5', guiScale: '0', bobView: 'true', autoJump: 'false', toggleCrouch: 'false', toggleSprint: 'false', fullscreen: 'false', gamma: '0.5', lang: 'en_us',
  fovEffectScale: '1.0', screenEffectScale: '1.0', darknessEffectScale: '1.0', damageTiltStrength: '1.0', chatScale: '1.0', chatWidth: '1.0', chatOpacity: '1.0', mainHand: '"right"', attackIndicator: '1',
  advancedItemTooltips: 'false', pauseOnLostFocus: 'true', showSubtitles: 'false', reducedDebugInfo: 'false', narrator: '0', tutorialStep: 'movement', renderDistance: '12', maxFps: '120', enableVsync: 'true', particles: '0', mipmapLevels: '4',
}
const isStandard = (key: string, value: string) => STANDARD[key] === value || (key.startsWith('soundCategory_') || key.startsWith('modelPart_')) && (value === '1.0' || value === 'true')
const SEP = '\u0001'

const readText = (file: string): string | null => { try { return fs.readFileSync(file, 'utf8') } catch { return null } }
function readJson(file: string): any {
  const text = readText(file)
  if (text === null) return null
  try { const v = JSON.parse(text.replace(/^\uFEFF/, '')); return v && typeof v === 'object' && !Array.isArray(v) ? v : null } catch { return null }
}
/** Whole or not at all: a game or a power cut in between must never leave half a file. */
function write(file: string, text: string): void {
  fs.mkdirSync(path.dirname(file), { recursive: true })
  const next = `${file}.neu`
  fs.writeFileSync(next, text)
  fs.renameSync(next, file)
}

/** Keys and values were written differently before 1.13 and before 1.19, so those keep to themselves. */
export function era(version: string): string {
  const m = /^1\.(\d+)/.exec(version)
  return !m ? 'new' : Number(m[1]) < 13 ? 'old' : Number(m[1]) < 19 ? 'mid' : 'new'
}

/** {a: {b: 1}} as {"a␁b": "1"}, down to `depth` levels; and back. */
function flatten(value: any, depth: number, at = '', out: Values = {}): Values {
  for (const [k, v] of Object.entries(value ?? {})) {
    const key = at ? at + SEP + k : k
    if (depth > 1 && v && typeof v === 'object' && !Array.isArray(v)) flatten(v, depth - 1, key, out)
    else out[key] = JSON.stringify(v)
  }
  return out
}
function unflatten(values: Values, into: any): any {
  for (const [key, text] of Object.entries(values)) {
    const parts = key.split(SEP), last = parts.pop()!
    if ([...parts, last].includes('__proto__')) continue
    let node = into
    for (const p of parts) node = node[p] && typeof node[p] === 'object' && !Array.isArray(node[p]) ? node[p] : (node[p] = {})
    node[last] = JSON.parse(text)
  }
  return into
}

const optionsFile = (s: Sharer) => path.join(s.gameDir, 'options.txt')
const configDir = (s: Sharer) => path.join(modDir(s.gameDir), 'config')
const sodiumFile = (s: Sharer) => path.join(s.gameDir, 'config', 'sodium-options.json')
const mode = (s: Sharer) => s.loader === 'rust' ? s.fast ? 'rust-fast' : 'rust' : s.lite ? 'lite' : 'normal'

function readOptions(file: string): Values {
  const out: Values = {}
  for (const line of (readText(file) ?? '').split(/\r?\n/)) {
    const i = line.indexOf(':')
    if (i > 0) out[line.slice(0, i)] = line.slice(i + 1)
  }
  return out
}

/** What an instance has right now. */
function look(s: Sharer): Part[] {
  const all = readOptions(optionsFile(s)), common: Values = {}, picture: Values = {}
  for (const [k, v] of Object.entries(all)) if (!isOwn(k)) (PICTURE.has(k) ? picture : common)[k] = v
  const parts: Part[] = [{ group: `options/${era(s.version)}`, values: common }, { group: `picture/${era(s.version)}/${mode(s)}`, values: picture }]
  if (s.loader === 'rust') return parts
  if (s.blossom) {
    const slots: Values = {}
    let names: string[] = []
    try { names = fs.readdirSync(path.join(configDir(s), 'profiles')) } catch { /* none saved */ }
    for (const n of names) if (/^slot\d+\.json$/.test(n) && readJson(path.join(configDir(s), 'profiles', n))) slots[n] = readText(path.join(configDir(s), 'profiles', n))!
    parts.push({ group: 'modules', values: flatten(readJson(modConfig(s.gameDir))?.modules, 3) },
      { group: 'menu', values: flatten(readJson(path.join(configDir(s), 'menu.json')), 1) }, { group: 'profiles', values: slots, removable: true })
  }
  // Sodium names its options anew every so often, so only within one Minecraft version.
  parts.push({ group: `sodium/${s.version}/${mode(s)}`, values: flatten(readJson(sodiumFile(s)), 2) })
  return parts
}

function newest(s: Sharer): number {
  let last = 0
  for (const f of [optionsFile(s), modConfig(s.gameDir)]) try { last = Math.max(last, fs.statSync(f).mtimeMs) } catch { /* not there */ }
  return last
}

const same = (a: Values, b: Values) => { const k = Object.keys(a); return k.length === Object.keys(b).length && k.every(x => a[x] === b[x]) }

/** Puts the shared values into the instance's files; what the shared copy doesn't know stays as it is. */
function put(s: Sharer, parts: Part[], keep: string): void {
  const now = look(s), of = (list: Part[], prefix: string) => list.filter(p => p.group.startsWith(prefix))
  const changed = (prefix: string) => of(parts, prefix).some(p => !same(p.values, now.find(n => n.group === p.group)?.values ?? {}))
  const values = (prefix: string): Values => Object.assign({}, ...of(parts, prefix).map(p => p.values))
  const save = (file: string) => {
    const copy = path.join(keep, path.basename(file))
    if (fs.existsSync(file) && !fs.existsSync(copy)) { fs.mkdirSync(keep, { recursive: true }); fs.copyFileSync(file, copy) }
  }
  if (changed('options/') || changed('picture/')) {
    const file = optionsFile(s), all = { ...readOptions(file), ...values('options/'), ...values('picture/') }
    save(file)
    write(file, Object.entries(all).map(([k, v]) => `${k}:${v}`).join('\n') + '\n')
  }
  const json = (file: string, change: (root: any) => any) => { save(file); write(file, JSON.stringify(change(readJson(file) ?? {}), null, 2)) }
  if (changed('modules')) json(modConfig(s.gameDir), root => ({ ...root, modules: unflatten(values('modules'), root.modules ?? {}) }))
  if (changed('menu')) json(path.join(configDir(s), 'menu.json'), root => unflatten(values('menu'), root))
  if (changed('sodium/')) json(sodiumFile(s), root => unflatten(values('sodium/'), root))
  if (changed('profiles')) {
    const dir = path.join(configDir(s), 'profiles'), want = values('profiles')
    for (const [name, text] of Object.entries(want)) write(path.join(dir, name), text)
    for (const name of Object.keys(now.find(p => p.group === 'profiles')?.values ?? {})) if (!(name in want)) { save(path.join(dir, name)); fs.rmSync(path.join(dir, name), { force: true }) }
  }
}

/**
 * The library: resource packs and shaders of one instance are there in the others too, and the server
 * list is the one changed last. A pack someone took out of an instance stays out of it (`had` remembers
 * what it has had), and nothing already there is replaced. Blossom Rust keeps to itself.
 */
function shareFiles(dir: string, all: Sharer[], target: Sharer): void {
  if (target.loader === 'rust') return
  const others = all.filter(s => s.loader !== 'rust'), file = path.join(dir, 'library.json')
  const had = (readJson(file) ?? {}) as Record<string, string[]>
  const list = (folder: string) => { try { return fs.readdirSync(folder, { withFileTypes: true }).filter(e => e.isFile() && /\.zip$/i.test(e.name)).map(e => e.name) } catch { return [] } }
  for (const kind of ['resourcepacks', 'shaderpacks']) {
    const mine = path.join(target.gameDir, kind), key = `${target.id}/${kind}`, seen = new Set(had[key] ?? [])
    for (const name of list(mine)) seen.add(name)
    for (const other of others) for (const name of list(path.join(other.gameDir, kind))) {
      if (seen.has(name)) continue
      seen.add(name)
      const from = path.join(other.gameDir, kind, name), to = path.join(mine, name)
      try {
        fs.mkdirSync(mine, { recursive: true })
        // A second name for the same file where the disk can, so a pack takes its room once.
        try { fs.linkSync(from, to) } catch { fs.copyFileSync(from, to, fs.constants.COPYFILE_EXCL) }
      } catch { seen.delete(name) }
    }
    had[key] = [...seen]
  }
  write(file, JSON.stringify(had))

  const stat = (s: Sharer) => { try { return fs.statSync(path.join(s.gameDir, 'servers.dat')) } catch { return null } }
  const newestList = others.map(s => ({ s, at: stat(s) })).filter(x => x.at && x.at.size > 20).sort((a, b) => b.at!.mtimeMs - a.at!.mtimeMs)[0]
  if (!newestList || newestList.s.id === target.id) return
  const from = path.join(newestList.s.gameDir, 'servers.dat'), to = path.join(target.gameDir, 'servers.dat'), now = stat(target)
  if (now && fs.readFileSync(to).equals(fs.readFileSync(from))) return
  const keep = path.join(dir, 'vorher', target.id.replace(/[^\w-]/g, '_'))
  if (now && !fs.existsSync(path.join(keep, 'servers.dat'))) { fs.mkdirSync(keep, { recursive: true }); fs.copyFileSync(to, path.join(keep, 'servers.dat')) }
  fs.mkdirSync(target.gameDir, { recursive: true })
  fs.copyFileSync(from, to)
  // Keeps its age: a copy is not a newer change.
  fs.utimesSync(to, newestList.at!.atime, newestList.at!.mtime)
}

/** A copied instance counts as known, with its original's state: its settings are its own, and packs taken out stay out. */
export function copySharedState(root: string, from: string, to: string): void {
  const dir = path.join(root, 'shared'), name = (id: string) => path.join(dir, 'bases', `${id.replace(/[^\w-]/g, '_')}.json`)
  const base = readText(name(from)), file = path.join(dir, 'library.json'), had = readJson(file) as Record<string, string[]> | null
  if (base !== null) write(name(to), base)
  if (!had) return
  for (const kind of ['resourcepacks', 'shaderpacks']) if (had[`${from}/${kind}`]) had[`${to}/${kind}`] = had[`${from}/${kind}`]
  write(file, JSON.stringify(had))
}

/**
 * Brings the instance `id` to what the player last set anywhere. `all` are the instances that take
 * part, the starting one with the mode it really starts in. The files from before the very first
 * time stay in shared/vorher.
 */
export function shareSettings(root: string, all: Sharer[], id: string): void {
  const dir = path.join(root, 'shared'), sharedFile = path.join(dir, 'settings.json')
  const target = all.find(s => s.id === id)
  if (!target) return
  shareFiles(dir, all, target)
  const known = readJson(sharedFile) as Groups | null, shared: Groups = known ?? {}
  const baseFile = (s: Sharer) => path.join(dir, 'bases', `${s.id.replace(/[^\w-]/g, '_')}.json`)

  // The very first time Blossom Rust goes first, so everything else goes over it: it has its own standard values.
  const early = (s: Sharer) => !known && s.loader === 'rust' ? 0 : newest(s)
  for (const s of [...all].sort((a, b) => early(a) - early(b))) {
    const base = readJson(baseFile(s)) as Groups | null
    // Joined later (new or imported): takes the shared settings, doesn't bring its own.
    if (!base && known) continue
    const parts = look(s), next: Groups = { ...base }
    for (const part of parts) {
      const before = base?.[part.group]
      // Switched to Lite or back since: that group starts from what the others have.
      if (base && !before) continue
      const group = (shared[part.group] ??= {})
      for (const [k, v] of Object.entries(part.values)) if (before ? before[k] !== v : !(k in group) || !/^(options|picture)/.test(part.group) || !isStandard(k, v)) group[k] = v
      if (part.removable && before) for (const k of Object.keys(before)) if (!(k in part.values)) delete group[k]
      next[part.group] = part.values
    }
    write(baseFile(s), JSON.stringify(next))
  }

  const parts = look(target).map(part => {
    // What only this instance has (a mod's key) goes along for the others.
    const values = part.removable ? { ...(shared[part.group] ?? part.values) } : { ...part.values, ...shared[part.group] }
    shared[part.group] = values
    return { ...part, values }
  })
  put(target, parts, path.join(dir, 'vorher', target.id.replace(/[^\w-]/g, '_')))
  write(sharedFile, JSON.stringify(shared))
  write(baseFile(target), JSON.stringify({ ...readJson(baseFile(target)), ...Object.fromEntries(parts.map(p => [p.group, p.values])) }))
  logger.info('client', 'Einstellungen mit den anderen Instanzen abgeglichen')
}
