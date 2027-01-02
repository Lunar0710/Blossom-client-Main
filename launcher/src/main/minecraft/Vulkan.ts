import fs from 'fs'
import path from 'path'
import type Store from 'electron-store'
import { logger } from '../logs/Logger'
import { JarReader } from '../util/jarReader'
import { type ModrinthService, inRange } from './ModrinthService'

/** Mods that don't run beside VulkanMod (its own list of incompatible mods), besides everything that needs Sodium. */
const CLASHES = ['sodium', 'iris', 'immediatelyfast', 'rrls', 'dynamic_fps']

/** From 26.2 on the game has its own Vulkan renderer, and Sodium knows it. */
export const ownVulkan = (version: string) => {
  const [major, minor] = version.split('.').map(Number)
  return major > 26 || (major === 26 && minor >= 2)
}

function modId(file: string): { id: string; needsSodium: boolean; version?: string; needs?: string[] } | null {
  try {
    // Some mods put raw newlines inside strings.
    const json = JSON.parse((new JarReader(file).readText('fabric.mod.json') ?? '').replace(/[\r\n\t]+/g, ' '))
    return { id: String(json.id), needsSodium: 'sodium' in (json.depends ?? {}), version: String(json.version ?? ''), needs: Object.keys(json.depends ?? {}) }
  } catch { return null }
}

function setOption(gameDir: string, key: string, value: string, recent = true): void {
  const file = path.join(gameDir, 'options.txt')
  let lines: string[] = []
  try { lines = fs.readFileSync(file, 'utf8').split(/\r?\n/).filter(l => l && !l.startsWith(`${key}:`)) } catch { /* before the first start */ }
  // A file without its version counts as ancient, and bringing it up to date sets the renderer back
  // to the default (OptionsForceDefaultGraphicsApiFix). 4903 is 26.2, the first one past that step.
  // Older games would take that number for a file from the future.
  if (recent && !lines.some(l => l.startsWith('version:'))) lines.unshift('version:4903')
  fs.mkdirSync(gameDir, { recursive: true })
  fs.writeFileSync(file, [...lines, `${key}:${value}`].join('\n') + '\n')
}

/** The API picked in the game's own video settings, "default" when nobody did. */
function pickedInGame(gameDir: string): string {
  try { return /^preferredGraphicsBackend:"?(\w+)/m.exec(fs.readFileSync(path.join(gameDir, 'options.txt'), 'utf8'))?.[1] ?? 'default' } catch { return 'default' }
}

const REQUEST = path.join('.blossom', 'graphics-api.json')
/** A request older than this belongs to an earlier session (the launcher was closed then). */
const FRESH_MS = 3 * 60 * 1000

/** What was picked on the button in the game (GraphicsApi.java) and the server it was on; null when it closed for another reason. */
export function takeGraphicsSwitch(gameDir: string): { vulkan: boolean; server?: string } | null {
  for (const file of [path.join(gameDir, REQUEST), path.join(gameDir, '.crystal', 'graphics-api.json')]) {
    try {
      if (!fs.existsSync(file)) continue
      const age = Date.now() - fs.statSync(file).mtimeMs
      const wish = JSON.parse(fs.readFileSync(file, 'utf8'))
      fs.rmSync(file, { force: true })
      if (age > FRESH_MS || typeof wish?.vulkan !== 'boolean') return null
      return { vulkan: wish.vulkan, server: typeof wish.server === 'string' ? wish.server : undefined }
    } catch (err) { logger.warn('launcher', 'Wunsch nach anderer Grafik-API nicht lesbar', String(err)) }
  }
  return null
}

/**
 * Polydium brings the game's own Vulkan renderer to versions before 26.2, and Sodium keeps running on it.
 * Returns why it can't be used, or null; undefined when there is no build for this version.
 */
async function applyPort(store: Store, modrinth: ModrinthService, id: string, version: string, gameDir: string, on: boolean): Promise<string | null | undefined> {
  const key = `vulkanPort.${id}`
  const ours = (store.get(key) as string[] | undefined) ?? []
  const mods = path.join(gameDir, 'mods')
  const at = (f: string) => path.join(mods, f)
  const choose = (api: 'vulkan' | 'opengl') => {
    setOption(gameDir, 'preferredGraphicsBackend', `"${api}"`, false)
    const dir = path.join(gameDir, 'polydium')
    fs.mkdirSync(dir, { recursive: true })
    fs.writeFileSync(path.join(dir, 'graphics-api'), api)
    // Its question whether to try Vulkan was just answered.
    fs.writeFileSync(path.join(dir, 'vulkan-prompt'), '')
  }

  if (!on) {
    // Everything stays in: Polydium draws with OpenGL as well. Laying its libraries aside while an updated
    // Polydium (other file name) stayed kept the game from starting.
    bringBack(mods, ours)
    choose('opengl')
    store.set(`${key}Off`, true)
    return null
  }

  const jars = () => (fs.existsSync(mods) ? fs.readdirSync(mods) : []).filter(f => f.endsWith('.jar'))
  const sodium = jars().map(f => (f.startsWith('sodium-fabric-') ? modId(at(f)) : null)).find(m => m?.id === 'sodium')
  if (sodium?.version && inRange(sodium.version, '<0.8.12')) return `Vulkan braucht Sodium ab 0.8.12, die Instanz hat ${sodium.version}.`
  bringBack(mods, ours)
  if (!jars().some(f => modId(at(f))?.id === 'polydium')) {
    const got = await modrinth.installWithLibraries(id, 'polydium', version)
    if (got === null) return undefined
    if (got.error) return got.error
    store.set(key, [...new Set([...ours, ...got.files])])
    logger.info('client', `Vulkan mit Polydium: ${got.files.join(', ')}`)
  }
  // A first try after OpenGL is a new one, whatever went wrong before.
  if (store.get(`${key}Off`) !== false) fs.rmSync(path.join(gameDir, 'polydium', 'auto-vulkan'), { force: true })
  store.set(`${key}Off`, false)
  choose('vulkan')
  return null
}

/** Switches these mods on again, unless another version of the same one is there by now. */
function bringBack(mods: string, files: string[]): void {
  const at = (f: string) => path.join(mods, f)
  const parked = files.filter(f => !fs.existsSync(at(f)) && fs.existsSync(at(`${f}.disabled`)))
  if (!parked.length) return
  const there = new Set(fs.readdirSync(mods).filter(f => f.endsWith('.jar')).map(f => modId(at(f))?.id))
  for (const f of parked) {
    const mod = modId(at(`${f}.disabled`))?.id
    if (mod && there.has(mod)) continue
    fs.renameSync(at(`${f}.disabled`), at(f))
    there.add(mod)
  }
}

function hasPolydium(gameDir: string): boolean {
  const mods = path.join(gameDir, 'mods')
  return fs.existsSync(mods) && fs.readdirSync(mods).some(f => /^polydium-.*\.jar$/i.test(f))
}

/**
 * Puts an instance on Vulkan or back on OpenGL before a start. 26.2 and later: the game's own setting.
 * Before that Polydium, where it has a build. Otherwise VulkanMod in place of Sodium and Iris; what
 * steps aside is remembered and comes back when Vulkan is off. Returns why Vulkan isn't possible, or null.
 */
export async function applyVulkan(store: Store, modrinth: ModrinthService, id: string, version: string, gameDir: string, on: boolean): Promise<string | null> {
  if (ownVulkan(version)) return applyVulkanMod(store, modrinth, id, version, gameDir, on)
  const state = store.get(`vulkanPort.${id}Off`), ported = state === false
  if (!on) {
    // Also once for a Polydium the launcher didn't bring (a shared instance): the switch says OpenGL.
    if (ported || (state === undefined && hasPolydium(gameDir))) await applyPort(store, modrinth, id, version, gameDir, false)
    // Switched off before this was fixed: Polydium is there, its libraries still lie aside.
    else if (hasPolydium(gameDir)) bringBack(path.join(gameDir, 'mods'), (store.get(`vulkanPort.${id}`) as string[] | undefined) ?? [])
    return applyVulkanMod(store, modrinth, id, version, gameDir, false)
  }
  // An instance still on VulkanMod gets its Sodium back first.
  const before = store.get(`vulkan.${id}`)
  const exists = (await modrinth.getVersions('polydium', version, 'fabric')).length > 0
  if (ported || exists) {
    if (before) await applyVulkanMod(store, modrinth, id, version, gameDir, false)
    const problem = await applyPort(store, modrinth, id, version, gameDir, true)
    if (problem !== undefined) return problem
  }
  return applyVulkanMod(store, modrinth, id, version, gameDir, true)
}

/** The player changed it in Minecraft's own video settings since the last start: that counts. */
export function changedInGame(store: Store, id: string, version: string, gameDir: string): boolean {
  if (!ownVulkan(version) && store.get(`vulkanPort.${id}Off`) !== false) return false
  return !!(store.get(`vulkan.${id}`) || store.get(`vulkanPort.${id}Off`) === false) && pickedInGame(gameDir) === 'opengl'
}

async function applyVulkanMod(store: Store, modrinth: ModrinthService, id: string, version: string, gameDir: string, on: boolean): Promise<string | null> {
  const key = `vulkan.${id}`
  const before = store.get(key) as string[] | undefined
  if (!on && !before) return null

  if (ownVulkan(version)) {
    // At every start while it is on: the game goes back to the default by itself after an update or a crash.
    setOption(gameDir, 'preferredGraphicsBackend', on ? '"vulkan"' : '"default"')
    on ? store.set(key, []) : store.delete(key as never)
    return null
  }

  const mods = path.join(gameDir, 'mods')
  const list = () => (fs.existsSync(mods) ? fs.readdirSync(mods) : [])
  const jars = () => list().filter(f => f.endsWith('.jar')).map(f => ({ file: f, ...(modId(path.join(mods, f)) ?? { id: '', needsSodium: false }) }))
  // Bringing a mod back never replaces one that is there; putting one aside replaces its older copy.
  const rename = (from: string, to: string) => {
    if (fs.existsSync(path.join(mods, from)) && !fs.existsSync(path.join(mods, to))) fs.renameSync(path.join(mods, from), path.join(mods, to))
  }

  if (!on) {
    for (const m of jars()) if (m.id === 'vulkanmod') fs.renameSync(path.join(mods, m.file), path.join(mods, `${m.file}.disabled`))
    for (const file of before!) rename(`${file}.disabled`, file)
    store.delete(key as never)
    logger.info('client', `Vulkan aus, ${before!.length} Mods zurück`)
    return null
  }

  // VulkanMod first: if it can't be had, nothing else changes and the game starts as before.
  if (!jars().some(m => m.id === 'vulkanmod')) {
    const parked = list().find(f => f.endsWith('.jar.disabled') && modId(path.join(mods, f))?.id === 'vulkanmod')
    if (parked) rename(parked, parked.replace(/\.disabled$/, ''))
    else {
      const pick = (await modrinth.getVersions('vulkanmod', version, 'fabric'))[0]
      if (!pick) return `VulkanMod gibt es für ${version} nicht.`
      const done = await modrinth.install(id, 'vulkanmod', version, 'fabric', 'mod', pick.id)
      if (!done.success) return done.error || 'VulkanMod konnte nicht geladen werden.'
    }
  }
  const aside = jars().filter(m => CLASHES.includes(m.id) || m.needsSodium).map(m => m.file)
  // Remembered before the first one moves, so a start that breaks off can still be undone.
  store.set(key, [...new Set([...(before ?? []), ...aside])])
  for (const file of aside) fs.renameSync(path.join(mods, file), path.join(mods, `${file}.disabled`))
  if (aside.length) logger.info('client', `Vulkan an, zur Seite gelegt: ${aside.join(', ')}`)
  return null
}
