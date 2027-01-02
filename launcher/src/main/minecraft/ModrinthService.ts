import { actualPath, mustWait, pendingIn, pendingReplace } from './PendingContent'
import fs from 'fs'
import path from 'path'
import os from 'os'
import { createHash } from 'crypto'
import { InstanceManager, Instance } from './InstanceManager'
import { JarReader } from '../util/jarReader'
import { logger } from '../logs/Logger'
import { ZipWriter } from '../util/zipWriter'
import { crystalPath, isPlainFileName, resolveInside } from '../paths'

// Electron 31 ships a Node runtime with a native global fetch (Node 18+),
// but this tsconfig's "lib" is ES2020-only (no DOM), so it isn't typed —
// declared here instead of pulling in a DOM lib for one global.
declare function fetch(url: string, init?: { headers?: Record<string, string> }): Promise<{
  ok: boolean
  status: number
  json(): Promise<any>
  arrayBuffer(): Promise<ArrayBuffer>
}>

export interface ModrinthHit {
  project_id: string
  slug: string
  title: string
  description: string
  icon_url: string | null
  downloads: number
  categories: string[]
}

export interface ModrinthVersionFile {
  url: string
  filename: string
  primary: boolean
}

export interface ModrinthVersion {
  id: string
  version_number: string
  game_versions: string[]
  loaders: string[]
  files: ModrinthVersionFile[]
  dependencies?: { project_id: string | null; dependency_type: string; version_id?: string | null }[]
  version_type?: string
  date_published?: string
}

export interface ModInstallResult {
  success: boolean
  fileName?: string
  error?: string
}

export interface ModpackInstallResult {
  success: boolean
  name?: string
  filesInstalled?: number
  /** Files no source delivered (or only damaged). */
  missing?: string[]
  error?: string
}

/** One entry from a .mrpack's modrinth.index.json. */
interface MrpackFile {
  path: string
  downloads: string[]
  env?: { client?: 'required' | 'optional' | 'unsupported'; server?: 'required' | 'optional' | 'unsupported' }
  hashes?: { sha1: string; sha512: string }
  fileSize?: number
}

interface MrpackIndex {
  name: string
  files: MrpackFile[]
  dependencies?: Record<string, string>
}

const API_BASE = 'https://api.modrinth.com/v2'
// Modrinth asks for project/version (contact); a vague one gets blocked sooner.
const HEADERS = { 'User-Agent': 'Lunar0710/Blossom-Launcher (github.com/Lunar0710/Blossom-client-Main)' }

export interface KnownVersion { id: string; project_id: string; files: { url: string; size: number; hashes: { sha1: string; sha512: string } }[] }

/** Modrinth's answer per file hash, kept for the session: a jar's version doesn't change. */
const versionByHash = new Map<string, KnownVersion | null>()

/** Fabric API's project on Modrinth. */
const FABRIC_API = 'P7dR8mSH'

export type ContentType = 'mod' | 'resourcepack' | 'shader'

/**
 * The mods every Blossom instance starts with: OneClient's performance bundle
 * (Polyfrost/DataStorage, oneclient/mrpacks/1.21.11-fabric/Performance, read
 * 2026-12-23) without its Linux keyboard fix and its Hypixel SkyBlock library,
 * plus Remove Reloading Screen from its QoL bundle. Which ones exist differs
 * per Minecraft version; a mod without a build for the instance's version is
 * left out quietly, not counted as a failure. The libraries they need come
 * along by themselves (installPerformancePack).
 *
 * Config files are not written: their formats change between versions, so a
 * file written by the launcher could only break something.
 */
export const PERFORMANCE_PACK: { slug: string; title: string; purpose: string; later?: number }[] = [
  { slug: 'sodium', title: 'Sodium', purpose: 'Schnellere Chunk-Darstellung, meist der größte FPS-Gewinn' },
  { slug: 'sodium-extra', title: 'Sodium Extra', purpose: 'Mehr Grafik-Schalter für Sodium, zum Beispiel Partikel und Wetter aus' },
  { slug: 'iris', title: 'Iris', purpose: 'Shader, die mit Sodium laufen' },
  { slug: 'lithium', title: 'Lithium', purpose: 'Effizientere Spiellogik, weniger Laggs in Einzelspieler-Welten' },
  { slug: 'ferrite-core', title: 'FerriteCore', purpose: 'Deutlich weniger Arbeitsspeicher-Verbrauch' },
  { slug: 'entityculling', title: 'EntityCulling', purpose: 'Unsichtbare Mobs und Blöcke werden nicht gezeichnet' },
  { slug: 'immediatelyfast', title: 'ImmediatelyFast', purpose: 'Schnelleres HUD, Text und Partikel' },
  { slug: 'badoptimizations', title: 'BadOptimizations', purpose: 'Spart Arbeit bei Himmel, Licht und Farben' },
  { slug: 'better-block-entities', title: 'Better Block Entities', purpose: 'Kisten, Schilder und Betten kosten weniger FPS' },
  { slug: 'cull-fewer-leaves', title: 'Cull Fewer Leaves', purpose: 'Innere Blätter werden nicht gezeichnet' },
  { slug: 'better-mipmaps', title: 'Better Mipmaps', purpose: 'Hochauflösende Texture Packs flimmern in der Ferne weniger' },
  { slug: 'optipainting-reloaded', title: 'OptiPainting', purpose: 'Gemälde kosten weniger FPS' },
  { slug: 'rrls', title: 'Remove Reloading Screen', purpose: 'Texture Packs laden im Hintergrund, du kannst weiterspielen' },
  { slug: 'language-reload', title: 'Language Reload', purpose: 'Sprache wechseln ohne langes Neuladen' },
  { slug: 'c2me-fabric', title: 'C2ME', purpose: 'Chunks laden und entstehen auf mehreren Kernen' },
  { slug: 'scalablelux', title: 'ScalableLux', purpose: 'Schnellere Lichtberechnung' },
  { slug: 'modernfix', title: 'ModernFix', purpose: 'Schnellerer Start und weniger Arbeitsspeicher' },
  { slug: 'modernfix-mvus', title: 'ModernFix mVUS', purpose: 'Schnellerer Start und weniger Arbeitsspeicher' },
  { slug: 'ixeris', title: 'Ixeris', purpose: 'Mausbewegungen kosten keine FPS mehr' },
  { slug: 'dynamic-fps', title: 'Dynamic FPS', purpose: 'Spart Leistung, wenn Minecraft im Hintergrund ist' },
  { slug: 'forcecloseworldloadingscreen', title: 'Force Close Loading Screen', purpose: 'Der Ladebildschirm beim Weltwechsel verschwindet sofort' },
  { slug: 'fastquit', title: 'FastQuit', purpose: 'Zurück ins Menü, während die Welt noch speichert' },
  { slug: 'fastserverpings', title: 'Fast Server Pings', purpose: 'Die Serverliste lädt schneller' },
  { slug: 'debugify', title: 'Debugify', purpose: 'Behebt viele bekannte Minecraft-Fehler' },
  { slug: 'noxesium', title: 'Noxesium', purpose: 'Besseres Spielgefühl auf Servern, die es unterstützen' },
  { slug: 'sciophobia', title: 'Sciophobia', purpose: 'Textschatten einstellen' },
  { slug: 'log-cleaner', title: 'Log Cleaner', purpose: 'Löscht alte Log-Dateien' },
  // later: joined the pack afterwards (1 with Beta 11, 2 with Beta 16). Instances that have the pack get just the new ones, once.
  { slug: 'windows-priority-boost', title: 'Windows Priority Boost', purpose: 'Windows behandelt Minecraft als Spiel und gibt ihm Vorrang', later: 1 },
  { slug: 'faster-shadow-mapper', title: 'Faster Shadow Mapper', purpose: 'Schatten in Shadern werden schneller berechnet', later: 1 },
  { slug: 'zfastnoise', title: 'ZFastNoise', purpose: 'Neue Chunks entstehen schneller im Einzelspieler', later: 1 },
  { slug: 'structure-layout-optimizer', title: 'Structure Layout Optimizer', purpose: 'Dörfer und andere Bauwerke entstehen schneller im Einzelspieler', later: 1 },
  { slug: 'simple-voice-chat', title: 'Simple Voice Chat', purpose: 'Mit Leuten in der Nähe reden, auf Servern, die es unterstützen', later: 2 },
]

/** The newest batch of `later` members. */
export const PACK_BATCH = 2

/** The batch an instance has, from what is stored for it: `true` is from when there was only one. */
export const packBatch = (stored: unknown): number => (stored === true ? 1 : typeof stored === 'number' ? stored : 0)

/** Whether a version is in one of Fabric's "<1.2.3" or "<=1.2.3" ranges; what follows the numbers doesn't count. */
export function inRange(version: string, ranges: string | string[] | undefined): boolean {
  const numbers = (v: string) => v.split(/[+-]/)[0].split('.').map(Number)
  return [ranges ?? []].flat().some(range => {
    const m = /^(<=?)\s*(\d[\d.]*)/.exec(range)
    if (!m) return range === '*'
    const a = numbers(version), b = numbers(m[2])
    for (let i = 0; i < Math.max(a.length, b.length); i++) if ((a[i] ?? 0) !== (b[i] ?? 0)) return (a[i] ?? 0) < (b[i] ?? 0)
    return m[1] === '<='
  })
}

/** Minecraft versions the performance pack is offered for: the ones Blossom runs on. */
export function performancePackFits(gameVersion: string): boolean {
  return /^1\.21(\.|$)/.test(gameVersion) || /^2\d\.\d/.test(gameVersion)
}

// Resourcepacks and shaders aren't loader-specific, so the loader facet is
// only applied to actual mods — adding it elsewhere returns zero results.
const LOADER_FILTERED: ContentType[] = ['mod']

const TARGET_FOLDER: Record<ContentType, string> = {
  mod: 'mods',
  resourcepack: 'resourcepacks',
  shader: 'shaderpacks',
}

export class ModrinthService {
  constructor(private instances?: InstanceManager) {}

  /** Imported instances live outside ~/.crystal, so the registered gameDir is the source of truth when we have one. */
  private gameDir(instanceId: string): string {
    const registered = this.instances?.get(instanceId)?.gameDir
    return registered || crystalPath('instances', instanceId)
  }

  async search(query: string, gameVersion: string, loader: string, type: ContentType = 'mod', offset = 0): Promise<{ hits: ModrinthHit[]; totalHits: number }> {
    const facets: string[][] = [
      [`project_type:${type}`],
      [`versions:${gameVersion}`],
    ]
    if (LOADER_FILTERED.includes(type)) facets.push([`categories:${loader}`])

    const url = `${API_BASE}/search?query=${encodeURIComponent(query)}&facets=${encodeURIComponent(JSON.stringify(facets))}&limit=40&offset=${offset}`

    try {
      const res = await fetch(url, { headers: HEADERS })
      if (!res.ok) return { hits: [], totalHits: 0 }
      const data = await res.json()
      return { hits: data.hits || [], totalHits: data.total_hits || 0 }
    } catch {
      return { hits: [], totalHits: 0 }
    }
  }

  async getVersions(projectId: string, gameVersion: string, loader: string, type: ContentType = 'mod'): Promise<ModrinthVersion[]> {
    let url = `${API_BASE}/project/${projectId}/version?game_versions=${encodeURIComponent(JSON.stringify([gameVersion]))}`
    if (LOADER_FILTERED.includes(type)) {
      url += `&loaders=${encodeURIComponent(JSON.stringify([loader]))}`
    }
    try {
      const res = await fetch(url, { headers: HEADERS })
      if (!res.ok) return []
      return await res.json()
    } catch {
      return []
    }
  }

  async install(
    instanceId: string,
    projectId: string,
    gameVersion: string,
    loader: string,
    type: ContentType = 'mod',
    versionId?: string
  ): Promise<ModInstallResult> {
    let versions = await this.getVersions(projectId, gameVersion, loader, type)

    // Resourcepacks/shaders often tag only a broad version range, so fall back
    // to the project's newest release rather than reporting "not available".
    if (versions.length === 0 && !LOADER_FILTERED.includes(type)) {
      versions = await this.getVersions(projectId, gameVersion, loader, type).catch(() => [])
      if (versions.length === 0) {
        try {
          const res = await fetch(`${API_BASE}/project/${projectId}/version`, { headers: HEADERS })
          if (res.ok) versions = await res.json()
        } catch { /* fall through to the error below */ }
      }
    }

    if (versions.length === 0) {
      return { success: false, error: `Keine passende Version für Minecraft ${gameVersion} gefunden` }
    }

    // Modrinth returns versions newest-first; an explicit versionId (from the
    // version picker) overrides that default so the player can pick an older
    // release instead of always getting latest.
    const version = (versionId && versions.find(v => v.id === versionId)) || versions[0]
    const file = version.files.find(f => f.primary) || version.files[0]
    if (!file) return { success: false, error: 'Keine Datei zum Download gefunden' }
    if (!isPlainFileName(file.filename)) return { success: false, error: 'Ungültiger Dateiname in der Modrinth-Antwort' }

    try {
      const res = await fetch(file.url)
      if (!res.ok) return { success: false, error: `Download fehlgeschlagen (HTTP ${res.status})` }

      const targetDir = path.join(this.gameDir(instanceId), TARGET_FOLDER[type])
      fs.mkdirSync(targetDir, { recursive: true })

      const buffer = Buffer.from(await res.arrayBuffer())
      fs.writeFileSync(path.join(targetDir, file.filename), buffer)

      return { success: true, fileName: file.filename }
    } catch (err) {
      return { success: false, error: err instanceof Error ? err.message : 'Unbekannter Fehler' }
    }
  }

  /**
   * Works out which Modrinth project an already-installed jar belongs to by
   * its SHA-1, which is how Modrinth indexes files. Returns null for anything
   * it doesn't know (hand-built jars, files from elsewhere) — those simply
   * can't offer a version switch.
   */
  async identifyFile(instanceId: string, type: ContentType, fileName: string): Promise<{
    projectId: string
    versionId: string
    versionNumber: string
  } | null> {
    if (!isPlainFileName(fileName)) return null
    const filePath = actualPath(this.gameDir(instanceId), TARGET_FOLDER[type], fileName)
    if (!fs.existsSync(filePath)) return null

    const sha1 = createHash('sha1').update(fs.readFileSync(filePath)).digest('hex')

    try {
      const res = await fetch(`${API_BASE}/version_file/${sha1}?algorithm=sha1`, { headers: HEADERS })
      if (!res.ok) return null
      const version = await res.json() as ModrinthVersion & { project_id: string }
      return {
        projectId: version.project_id,
        versionId: version.id,
        versionNumber: version.version_number,
      }
    } catch {
      return null
    }
  }

  /**
   * Installs the performance pack into one instance, skipping every project
   * that is already there (matched by Modrinth project, not by file name, so a
   * manually installed Sodium isn't downloaded a second time). With `after`, only what joined the pack after that batch.
   */
  async installPerformancePack(instanceId: string, gameVersion: string, onProgress?: (title: string, part: number) => void, after?: number): Promise<{
    installed: string[]
    skipped: string[]
    /** Pack members without a build for this Minecraft version: left out, not an error. */
    unavailable: string[]
    failed: { title: string; error: string }[]
  }> {
    const present = new Set(Object.values(await this.identifyFolder(instanceId, 'mod')).map(i => i.projectId))
    const installed: string[] = []
    const skipped: string[] = []
    const unavailable: string[] = []
    const failed: { title: string; error: string }[] = []

    // Grows while it runs: the libraries a mod needs are added behind it.
    const queue: { slug: string; title: string; library?: boolean }[] = PERFORMANCE_PACK.filter(m => after === undefined || (m.later ?? 0) > after)
    for (const [i, mod] of queue.entries()) {
      onProgress?.(mod.title, i / queue.length)
      const found = await this.packVersions(mod.slug, gameVersion)
      if (found === null) {
        failed.push({ title: mod.title, error: 'Modrinth nicht erreichbar' })
        continue
      }
      if (present.has(found.projectId)) {
        if (!mod.library) skipped.push(mod.title)
        continue
      }
      // A stable build where there is one; a beta only when nothing else exists (Sodium for 1.21.5).
      const pick = found.versions.find(v => v.version_type === 'release') ?? found.versions[0]
      if (!pick) {
        unavailable.push(mod.title)
        continue
      }
      const result = await this.install(instanceId, mod.slug, gameVersion, 'fabric', 'mod', pick.id)
      if (result.success) {
        present.add(found.projectId)
        if (!mod.library) installed.push(mod.title)
        for (const d of pick.dependencies ?? []) {
          // The launcher puts Fabric API in itself, see MinecraftManager.
          if (d.dependency_type === 'required' && d.project_id && d.project_id !== FABRIC_API && !queue.some(m => m.slug === d.project_id)) {
            queue.push({ slug: d.project_id, title: `Bibliothek für ${mod.title}`, library: true })
          }
        }
      } else failed.push({ title: mod.title, error: result.error || 'unbekannter Fehler' })
    }

    await this.fixSodiumForIris(instanceId, gameVersion)
    logger.info('client', `Performance-Paket für ${gameVersion}: ${installed.length} installiert, ${skipped.length} vorhanden, `
      + `${unavailable.length} ohne passende Version, ${failed.length} fehlgeschlagen`)
    return { installed, skipped, unavailable, failed }
  }

  /**
   * One mod with the libraries it needs. Null when it has no build for this version. All or nothing: when a
   * library can't be had, what already came is taken out again, since the game wouldn't start with half of it.
   */
  async installWithLibraries(instanceId: string, slug: string, gameVersion: string): Promise<{ files: string[]; error?: string } | null> {
    const present = new Set(Object.values(await this.identifyFolder(instanceId, 'mod')).map(i => i.projectId))
    const files: string[] = [], queue = [slug]
    let error = ''
    for (const mod of queue) {
      const found = await this.packVersions(mod, gameVersion)
      if (!found) { error = 'Modrinth ist nicht erreichbar.'; break }
      if (present.has(found.projectId)) continue
      const pick = found.versions.find(v => v.version_type === 'release') ?? found.versions[0]
      if (!pick) {
        if (mod === slug) return null
        error = `Eine Bibliothek für ${slug} gibt es für ${gameVersion} nicht.`
        break
      }
      const result = await this.install(instanceId, mod, gameVersion, 'fabric', 'mod', pick.id)
      if (!result.success) { error = result.error || 'Download fehlgeschlagen'; break }
      present.add(found.projectId)
      files.push(result.fileName!)
      for (const d of pick.dependencies ?? []) {
        if (d.dependency_type === 'required' && d.project_id && d.project_id !== FABRIC_API && !queue.includes(d.project_id)) queue.push(d.project_id)
      }
    }
    if (!error) return { files }
    for (const file of files) fs.rmSync(path.join(this.gameDir(instanceId), 'mods', file), { force: true })
    return { files: [], error }
  }

  /**
   * Brings the performance mods an instance has to their newest stable build. Mods the player put in
   * stay as they are, and so do the ones put aside because the new build doesn't get along with Iris.
   * Returns how many changed, or null when Modrinth couldn't be asked.
   */
  async updatePerformancePack(instanceId: string, gameVersion: string): Promise<number | null> {
    const ids = await fetch(`${API_BASE}/projects?ids=${encodeURIComponent(JSON.stringify(PERFORMANCE_PACK.map(m => m.slug)))}`, { headers: HEADERS })
      .then(r => (r.ok ? r.json() : null)).catch(() => null) as { id: string }[] | null
    if (!ids) return null
    const pack = new Set(ids.map(p => p.id)), dir = path.join(this.gameDir(instanceId), 'mods')
    let changed = 0
    for (const [file, known] of Object.entries(await this.identifyFolder(instanceId, 'mod'))) {
      if (!pack.has(known.projectId) || !file.endsWith('.jar')) continue
      const builds = await this.getVersions(known.projectId, gameVersion, 'fabric')
      const now = builds.findIndex(v => v.id === known.versionId), newest = builds.findIndex(v => v.version_type === 'release')
      // Only ever forwards: someone on a beta newer than the last release keeps it.
      if (now < 1 || newest < 0 || newest >= now) continue
      const target = builds[newest].files.find(f => f.primary) ?? builds[newest].files[0]
      if (!target || fs.existsSync(path.join(dir, `${target.filename}.disabled`))) continue
      const done = await this.switchVersion(instanceId, 'mod', file, builds[newest].id)
      if (!done.success) return null
      changed++
      logger.info('client', `${file} aktualisiert auf ${done.fileName}`)
      for (const d of builds[newest].dependencies ?? []) {
        if (d.dependency_type === 'required' && d.project_id && d.project_id !== FABRIC_API) await this.installWithLibraries(instanceId, d.project_id, gameVersion)
      }
    }
    if (changed) {
      await this.fixSodiumForIris(instanceId, gameVersion)
      await this.fixSodiumExtra(instanceId, gameVersion)
    }
    return changed
  }

  /**
   * Sodium Extra before 0.9.4 has empty tooltips, and Sodium 0.8.15 stops the
   * whole game over them ("Tooltip must not be blank"). The old copy is put
   * aside and the newest one for this Minecraft version takes its place.
   */
  async fixSodiumExtra(instanceId: string, gameVersion: string): Promise<void> {
    try {
      const dir = path.join(this.gameDir(instanceId), 'mods')
      const files = fs.existsSync(dir) ? fs.readdirSync(dir) : []
      const old = files.find(f => /^sodium-extra-fabric-0\.[0-8]\..*\.jar$/.test(f))
      if (!old || !files.some(f => /^sodium-fabric-0\.(8\.1[5-9]|9)/.test(f))) return
      const pick = (await this.getVersions('sodium-extra', gameVersion, 'fabric')).find(v => (v as { version_type?: string }).version_type === 'release')
      if (!pick || pick.files.some(f => f.filename === old)) return
      const done = await this.install(instanceId, 'sodium-extra', gameVersion, 'fabric', 'mod', pick.id)
      if (!done.success) return
      fs.renameSync(path.join(dir, old), path.join(dir, old + '.disabled'))
      logger.info('client', `${old} durch ${done.fileName} ersetzt, die alte stürzt mit dem neuen Sodium ab`)
    } catch (err) {
      logger.warn('client', 'Sodium Extra konnte nicht geprüft werden', String(err))
    }
  }

  /**
   * ZFastNoise (in the pack) and Noisium change the same code, and with both Minecraft doesn't start.
   * Noisium was the player's own choice, so ours steps aside; switched off it also counts as present.
   */
  fixNoiseMods(instanceId: string): void {
    try {
      const dir = path.join(this.gameDir(instanceId), 'mods')
      const files = fs.existsSync(dir) ? fs.readdirSync(dir).filter(f => f.endsWith('.jar')) : []
      if (!files.some(f => /^noisium/i.test(f))) return
      for (const f of files.filter(f => /^zfastnoise/i.test(f))) {
        const off = path.join(dir, f + '.disabled')
        if (fs.existsSync(off)) fs.unlinkSync(path.join(dir, f))
        else fs.renameSync(path.join(dir, f), off)
        logger.info('client', `${f} ausgeschaltet: verträgt sich nicht mit Noisium`)
      }
    } catch (err) {
      logger.warn('client', 'ZFastNoise und Noisium konnten nicht geprüft werden', String(err))
    }
  }

  /**
   * A new Sodium often refuses the Iris of the day ("breaks" in its fabric.mod.json), and Minecraft
   * then doesn't start at all until Iris follows. Until it does, Sodium goes back to the build Iris
   * was made for, and the mods tied to Sodium to what was current then. The newer copies are put aside.
   */
  async fixSodiumForIris(instanceId: string, gameVersion: string): Promise<void> {
    try {
      const dir = path.join(this.gameDir(instanceId), 'mods')
      const files = fs.existsSync(dir) ? fs.readdirSync(dir).filter(f => f.endsWith('.jar')) : []
      const sodium = files.find(f => f.startsWith('sodium-fabric-')), iris = files.find(f => f.startsWith('iris-'))
      if (!sodium || !iris) return
      const meta = (f: string) => new JarReader(path.join(dir, f)).readJson<{ version: string; breaks?: Record<string, string | string[]> }>('fabric.mod.json')
      const irisVersion = meta(iris)?.version ?? ''
      if (!inRange(irisVersion, meta(sodium)?.breaks?.iris)) return

      const irisBuild = (await this.getVersions('iris', gameVersion, 'fabric')).find(v => v.version_number.startsWith(irisVersion.split('+')[0]))
      const wanted = irisBuild?.dependencies?.find(d => d.dependency_type === 'required' && d.version_id)?.version_id
      const builds = (await this.getVersions('sodium', gameVersion, 'fabric')).filter(v => v.version_type === 'release')
      const at = builds.findIndex(v => v.id === wanted)
      if (at < 1) return
      const until = builds[at - 1].date_published ?? ''
      for (const [slug, prefix] of [['sodium', 'sodium-fabric-'], ['sodium-extra', 'sodium-extra-'], ['better-block-entities', 'bbe-']]) {
        const old = files.find(f => f.startsWith(prefix))
        if (!old) continue
        const pick = slug === 'sodium' ? builds[at]
          : (await this.getVersions(slug, gameVersion, 'fabric')).find(v => v.version_type === 'release' && (v.date_published ?? '') < until)
        if (pick?.files.some(f => f.filename === old)) continue
        // Without a build from back then the mod only steps aside.
        if (pick && !(await this.install(instanceId, slug, gameVersion, 'fabric', 'mod', pick.id)).success) return
        fs.renameSync(path.join(dir, old), path.join(dir, old + '.disabled'))
        logger.info('client', `${old} passt nicht zu ${iris}, stattdessen: ${pick?.version_number ?? 'keine'}`)
      }
    } catch (err) {
      logger.warn('client', 'Sodium und Iris konnten nicht geprüft werden', String(err))
    }
  }

  /**
   * A pack member's Modrinth project id and its Fabric builds for this
   * Minecraft version (empty when there are none), or null when Modrinth
   * could not be asked. Unlike getVersions, "none" and "no answer" differ here:
   * only the second is worth another try at the next start.
   */
  private async packVersions(slug: string, gameVersion: string): Promise<{ projectId: string; versions: (ModrinthVersion & { version_type?: string })[] } | null> {
    try {
      const project = await fetch(`${API_BASE}/project/${slug}`, { headers: HEADERS })
      if (!project.ok) return null
      const projectId = (await project.json()).id as string
      const url = `${API_BASE}/project/${slug}/version?game_versions=${encodeURIComponent(JSON.stringify([gameVersion]))}`
        + `&loaders=${encodeURIComponent(JSON.stringify(['fabric']))}`
      const res = await fetch(url, { headers: HEADERS })
      if (!res.ok) return null
      return { projectId, versions: await res.json() }
    } catch {
      return null
    }
  }

  /** Which pack members are already in the instance, and which exist for its Minecraft version, for the UI. */
  async performancePackStatus(instanceId: string, gameVersion?: string): Promise<{ slug: string; title: string; purpose: string; installed: boolean; available: boolean }[]> {
    const present = new Set(Object.values(await this.identifyFolder(instanceId, 'mod')).map(i => i.projectId))
    const found = await Promise.all(PERFORMANCE_PACK.map(mod => gameVersion
      ? this.packVersions(mod.slug, gameVersion)
      : fetch(`${API_BASE}/project/${mod.slug}`, { headers: HEADERS })
          .then(async res => res.ok ? { projectId: (await res.json()).id as string, versions: null } : null)
          .catch(() => null)))
    return PERFORMANCE_PACK.map((mod, i) => ({
      ...mod,
      installed: present.has(found[i]?.projectId ?? mod.slug),
      // Unknown (no version given, Modrinth unreachable) counts as available.
      available: !found[i]?.versions || found[i]!.versions!.length > 0,
    }))
  }

  /** sha1 per file, keyed by path + size + mtime so unchanged jars are never re-hashed. */
  private hashCache = new Map<string, string>()

  private sha1Of(filePath: string): string | null {
    try {
      const stat = fs.statSync(filePath)
      const key = `${filePath}|${stat.size}|${stat.mtimeMs}`
      const cached = this.hashCache.get(key)
      if (cached) return cached
      const hash = createHash('sha1').update(fs.readFileSync(filePath)).digest('hex')
      this.hashCache.set(key, hash)
      return hash
    } catch {
      return null
    }
  }

  /**
   * Identifies every file in one content folder with a single request
   * (Modrinth's bulk version_files endpoint), instead of one request per jar.
   * Returns fileName -> { projectId, versionId } for the files Modrinth knows.
   */
  async identifyFolder(instanceId: string, type: ContentType): Promise<Record<string, { projectId: string; versionId: string }>> {
    const dir = path.join(this.gameDir(instanceId), TARGET_FOLDER[type])
    if (!fs.existsSync(dir)) return {}

    const byHash = new Map<string, string>()
    for (const fileName of fs.readdirSync(dir)) {
      const hash = this.sha1Of(path.join(dir, fileName))
      if (hash) byHash.set(hash, fileName)
    }
    if (byHash.size === 0) return {}

    const result: Record<string, { projectId: string; versionId: string }> = {}
    for (const [hash, version] of Object.entries(await this.versionsByHash([...byHash.keys()]))) {
      const fileName = byHash.get(hash)
      if (fileName) result[fileName] = { projectId: version.project_id, versionId: version.id }
    }
    return result
  }

  /** The Modrinth version behind each sha1; hashes Modrinth doesn't know are left out, and all of them when it can't be reached. */
  async versionsByHash(hashes: string[]): Promise<Record<string, KnownVersion>> {
    if (hashes.length === 0) return {}
    try {
      const res = await (globalThis as any).fetch(`${API_BASE}/version_files`, {
        method: 'POST',
        headers: { ...HEADERS, 'Content-Type': 'application/json' },
        body: JSON.stringify({ hashes, algorithm: 'sha1' }),
      })
      // Modrinth's firewall sometimes refuses the bulk request (403 with a web
      // page); then each file is asked for on its own, which it lets through.
      return res.ok && /json/.test(res.headers.get('content-type') || '') ? await res.json() : await this.identifyOneByOne(hashes)
    } catch (err) {
      logger.warn('client', 'Modrinth-Sammelabfrage fehlgeschlagen', String(err))
      return {}
    }
  }

  /** A file by its hash, from Modrinth's own download server, or null unless exactly that file arrives. */
  async downloadKnown(version: KnownVersion | undefined, sha1: string): Promise<Buffer | null> {
    const url = version?.files?.find(f => f.hashes?.sha1 === sha1)?.url
    if (!url?.startsWith('https://cdn.modrinth.com/')) return null
    const data = await this.downloadFirstWorking([url])
    return data && createHash('sha1').update(data).digest('hex') === sha1 ? data : null
  }

  /** Mods, resource packs and shaders of an instance without disabled ones and Blossom's own jar, which the launcher adds at start. */
  contentFiles(instanceId: string): { rel: string; file: string; sha1: string }[] {
    const content: { rel: string; file: string; sha1: string }[] = []
    for (const folder of ['mods', 'resourcepacks', 'shaderpacks']) {
      const dir = path.join(this.gameDir(instanceId), folder)
      if (!fs.existsSync(dir)) continue
      for (const name of fs.readdirSync(dir)) {
        const file = path.join(dir, name)
        if (name.endsWith('.disabled') || /^(?:blossom|nexora|crystal-client)-\d.*\.jar$/.test(name) || !fs.statSync(file).isFile()) continue
        const sha1 = this.sha1Of(file)
        if (sha1) content.push({ rel: `${folder}/${name}`, file, sha1 })
      }
    }
    return content
  }

  /** One request per file hash, six at a time, answers cached. */
  private async identifyOneByOne(hashes: string[]): Promise<Record<string, KnownVersion>> {
    const result: Record<string, KnownVersion> = {}
    const queue = hashes.filter(h => { const known = versionByHash.get(h); if (known) result[h] = known; return !versionByHash.has(h) })
    const worker = async () => {
      for (let hash = queue.shift(); hash; hash = queue.shift()) {
        try {
          const res = await (globalThis as any).fetch(`${API_BASE}/version_file/${hash}?algorithm=sha1`, { headers: HEADERS })
          const version = res.ok ? await res.json() as KnownVersion : null
          versionByHash.set(hash, version && version.id ? version : null)
          if (version && version.id) result[hash] = version
        } catch { /* left out, asked again next time */ }
      }
    }
    await Promise.all(Array.from({ length: 6 }, worker))
    return result
  }

  /**
   * Mods with a newer version for this Minecraft version and loader, found
   * with one request (Modrinth's bulk version_files/update endpoint). Files
   * Modrinth doesn't know (hand-made or from elsewhere) are left out.
   */
  async checkModUpdates(instanceId: string, gameVersion: string, loader: string): Promise<{ fileName: string; versionId: string; versionNumber: string; beta: boolean }[]> {
    const dir = path.join(this.gameDir(instanceId), TARGET_FOLDER.mod)
    if (!fs.existsSync(dir)) return []
    const byHash = new Map<string, string>(), changes = pendingIn(this.gameDir(instanceId), TARGET_FOLDER.mod)
    for (const fileName of fs.readdirSync(dir)) {
      if (!fileName.endsWith('.jar') || changes.has(fileName)) continue
      const hash = this.sha1Of(path.join(dir, fileName))
      if (hash) byHash.set(hash, fileName)
    }
    if (byHash.size === 0) return []
    try {
      const res = await (globalThis as any).fetch(`${API_BASE}/version_files/update`, {
        method: 'POST',
        headers: { ...HEADERS, 'Content-Type': 'application/json' },
        body: JSON.stringify({ hashes: [...byHash.keys()], algorithm: 'sha1', loaders: [loader], game_versions: [gameVersion] }),
      })
      type Latest = { id: string; version_number: string; version_type?: string; files: { hashes: { sha1: string } }[] }
      let data: Record<string, Latest>
      if (res.ok && /json/.test(res.headers.get('content-type') || '')) {
        data = await res.json()
      } else {
        // Bulk request refused by Modrinth's firewall: per project, newest version
        // for this game version and loader (six at a time).
        data = {}
        const known = await this.identifyOneByOne([...byHash.keys()])
        const queue = Object.entries(known)
        const params = `?loaders=${encodeURIComponent(JSON.stringify([loader]))}&game_versions=${encodeURIComponent(JSON.stringify([gameVersion]))}`
        const worker = async () => {
          for (let next = queue.shift(); next; next = queue.shift()) {
            const [hash, version] = next
            try {
              const r = await (globalThis as any).fetch(`${API_BASE}/project/${version.project_id}/version${params}`, { headers: HEADERS })
              const list = r.ok ? await r.json() as Latest[] : []
              if (list[0]) data[hash] = list[0]
            } catch { /* skipped */ }
          }
        }
        await Promise.all(Array.from({ length: 6 }, worker))
      }
      const updates: { fileName: string; versionId: string; versionNumber: string; beta: boolean }[] = []
      for (const [hash, latest] of Object.entries(data)) {
        const fileName = byHash.get(hash)
        // The newest version is the installed one when one of its files has the same hash.
        if (!fileName || latest.files.some(f => f.hashes?.sha1 === hash)) continue
        updates.push({ fileName, versionId: latest.id, versionNumber: latest.version_number, beta: !!latest.version_type && latest.version_type !== 'release' })
      }
      return updates
    } catch (err) {
      logger.warn('client', 'Mod-Update-Prüfung fehlgeschlagen', String(err))
      return []
    }
  }

  /**
   * Replaces an installed file with a different version of the same project.
   * The old file is only deleted once the new one is on disk, so a failed
   * download can't leave the instance with no mod at all.
   */
  async switchVersion(
    instanceId: string,
    type: ContentType,
    fileName: string,
    versionId: string
  ): Promise<ModInstallResult> {
    try {
      const res = await fetch(`${API_BASE}/version/${versionId}`, { headers: HEADERS })
      if (!res.ok) return { success: false, error: `Version konnte nicht geladen werden (HTTP ${res.status})` }

      const version = await res.json() as ModrinthVersion
      const file = version.files.find(f => f.primary) || version.files[0]
      if (!file) return { success: false, error: 'Diese Version hat keine herunterladbare Datei' }
      if (!isPlainFileName(file.filename) || !isPlainFileName(fileName)) {
        return { success: false, error: 'Ungültiger Dateiname' }
      }

      const download = await fetch(file.url)
      if (!download.ok) return { success: false, error: `Download fehlgeschlagen (HTTP ${download.status})` }

      const targetDir = path.join(this.gameDir(instanceId), TARGET_FOLDER[type])
      const data = Buffer.from(await download.arrayBuffer())
      if (mustWait(instanceId)) return { success: true, fileName: pendingReplace(this.gameDir(instanceId), TARGET_FOLDER[type], fileName, file.filename, data) }
      fs.mkdirSync(targetDir, { recursive: true })
      fs.writeFileSync(path.join(targetDir, file.filename), data)

      if (file.filename !== fileName) {
        const old = path.join(targetDir, fileName)
        if (fs.existsSync(old)) fs.unlinkSync(old)
      }

      return { success: true, fileName: file.filename }
    } catch (err) {
      return { success: false, error: err instanceof Error ? err.message : 'Unbekannter Fehler' }
    }
  }

  /** Browsable "preset" list for Create Instance — finished Modrinth modpacks, not individual mods. */
  async searchModpacks(query: string, gameVersion?: string): Promise<ModrinthHit[]> {
    const facets: string[][] = [['project_type:modpack']]
    if (gameVersion) facets.push([`versions:${gameVersion}`])

    const url = `${API_BASE}/search?query=${encodeURIComponent(query)}&facets=${encodeURIComponent(JSON.stringify(facets))}&limit=40`

    try {
      const res = await fetch(url, { headers: HEADERS })
      if (!res.ok) return []
      const data = await res.json()
      return data.hits || []
    } catch (err) {
      logger.warn('client', 'Modrinth-Modpack-Suche fehlgeschlagen', String(err))
      return []
    }
  }

  /**
   * Installs a Modrinth modpack (.mrpack) into an instance: downloads every
   * client-required file the pack lists, then unpacks its "overrides" folder
   * (configs, resource packs, whatever the pack author bundled) on top.
   *
   * The instance must already exist and be otherwise empty-ish — this adds
   * files, it never removes what's already in the mods folder.
   */
  /** Versions of a modpack that target this Minecraft version, newest first. */
  async getModpackVersions(projectId: string, gameVersion: string): Promise<ModrinthVersion[]> {
    const url = `${API_BASE}/project/${projectId}/version?game_versions=${encodeURIComponent(JSON.stringify([gameVersion]))}`
      + `&loaders=${encodeURIComponent(JSON.stringify(['fabric']))}`
    try {
      const res = await fetch(url, { headers: HEADERS })
      return res.ok ? await res.json() : []
    } catch {
      return []
    }
  }

  async installModpack(instanceId: string, projectId: string, versionId?: string): Promise<ModpackInstallResult> {
    const instance = this.instances?.get(instanceId)
    if (!instance) return { success: false, error: 'Instanz nicht gefunden.' }

    let versions: ModrinthVersion[]
    try {
      const res = await fetch(`${API_BASE}/project/${projectId}/version`, { headers: HEADERS })
      if (!res.ok) return { success: false, error: `Modrinth antwortete mit HTTP ${res.status}` }
      versions = await res.json()
    } catch (err) {
      return { success: false, error: err instanceof Error ? err.message : 'Modpack-Versionen konnten nicht geladen werden' }
    }

    if (versions.length === 0) return { success: false, error: 'Dieses Modpack hat keine veröffentlichten Versionen.' }

    // The picked version, else the newest one for the instance's Minecraft
    // version. Blindly taking versions[0] could install a pack for another release.
    const version = (versionId && versions.find(v => v.id === versionId))
      || versions.find(v => v.game_versions?.includes(instance.version))
      || versions[0]
    const file = version.files.find(f => f.primary) || version.files[0]
    if (!file) return { success: false, error: 'Keine .mrpack-Datei in dieser Version gefunden.' }

    const tempPath = path.join(os.tmpdir(), `blossom-modpack-${Date.now()}.mrpack`)
    try {
      const res = await fetch(file.url)
      if (!res.ok) return { success: false, error: `Download fehlgeschlagen (HTTP ${res.status})` }
      fs.writeFileSync(tempPath, Buffer.from(await res.arrayBuffer()))

      return await this.installMrpackFile(instance, tempPath)
    } catch (err) {
      logger.error('client', 'Modpack-Installation fehlgeschlagen', err)
      return { success: false, error: err instanceof Error ? err.message : 'Unbekannter Fehler' }
    } finally {
      fs.rm(tempPath, { force: true }, () => {})
    }
  }

  /**
   * Packs an instance as a .mrpack a friend can import (here or in any
   * Modrinth-compatible launcher). Mods, resource packs and shaders Modrinth
   * knows go in as download links; anything else, plus config/ and
   * options.txt, is bundled as an override. Disabled files and Blossom's own
   * jar (the launcher adds it at start) are left out. Worlds are not included.
   */
  async exportModpack(instanceId: string, outPath: string): Promise<{ ok: boolean; message: string }> {
    const instance = this.instances?.get(instanceId)
    if (!instance) return { ok: false, message: 'Instanz nicht gefunden.' }
    const gameDir = this.gameDir(instance.id)
    const zip = new ZipWriter()

    const content = this.contentFiles(instance.id)
    const known = await this.versionsByHash(content.map(c => c.sha1))

    const files: MrpackFile[] = []
    let bundled = 0
    for (const c of content) {
      const match = known[c.sha1]?.files.find(f => f.hashes?.sha1 === c.sha1)
      if (match) {
        files.push({ path: c.rel, hashes: { sha1: c.sha1, sha512: match.hashes.sha512 }, env: { client: 'required', server: 'optional' }, downloads: [match.url], fileSize: match.size })
      } else {
        zip.add(`overrides/${c.rel}`, fs.readFileSync(c.file))
        bundled++
      }
    }

    // Settings: the config folder and the game options.
    const addTree = (dir: string, rel: string) => {
      for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
        const full = path.join(dir, entry.name)
        if (entry.isDirectory()) addTree(full, `${rel}/${entry.name}`)
        else if (entry.isFile()) zip.add(`overrides/${rel}/${entry.name}`, fs.readFileSync(full))
      }
    }
    if (fs.existsSync(path.join(gameDir, 'config'))) addTree(path.join(gameDir, 'config'), 'config')
    if (fs.existsSync(path.join(gameDir, 'options.txt'))) {
      // Without the server the player was on last: that is nobody else's business.
      zip.add('overrides/options.txt', Buffer.from(fs.readFileSync(path.join(gameDir, 'options.txt'), 'utf8').replace(/^lastServer:.*\r?\n?/m, '')))
    }

    const dependencies: Record<string, string> = { minecraft: instance.version }
    if (instance.loader === 'fabric') {
      try {
        const res = await fetch(`https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(instance.version)}`)
        const loaders = res.ok ? await res.json() as { loader: { version: string } }[] : []
        if (!loaders[0]) return { ok: false, message: 'Die Fabric-Version konnte nicht ermittelt werden. Bist du online?' }
        dependencies['fabric-loader'] = loaders[0].loader.version
      } catch {
        return { ok: false, message: 'Die Fabric-Version konnte nicht ermittelt werden. Bist du online?' }
      }
    }
    const index = { formatVersion: 1, game: 'minecraft', versionId: '1.0.0', name: instance.name, summary: 'Exportiert aus Blossom', files, dependencies }
    zip.add('modrinth.index.json', Buffer.from(JSON.stringify(index, null, 2)))
    zip.writeTo(outPath)
    logger.info('client', `Instanz "${instance.name}" exportiert: ${files.length} von Modrinth, ${bundled} mitgepackt`)
    return { ok: true, message: `Gespeichert: ${path.basename(outPath)} (${files.length} Dateien von Modrinth, ${bundled} mitgepackt)` }
  }

  /** What a .mrpack says about itself, before an instance is made for it. */
  readMrpack(filePath: string): { name?: string; version?: string; error?: string } {
    try {
      const index = new JarReader(filePath).readJson<MrpackIndex>('modrinth.index.json')
      if (!index || !Array.isArray(index.files)) return { error: 'In diesem Modpack fehlt modrinth.index.json, die Datei ist beschädigt.' }
      if (index.dependencies?.neoforge) return { error: 'Dieses Modpack braucht NeoForge. Blossom-Instanzen laufen auf Fabric.' }
      return { name: index.name, version: index.dependencies?.minecraft }
    } catch (err) {
      logger.warn('client', '.mrpack nicht lesbar', String(err))
      return { error: 'Die .mrpack-Datei ist beschädigt.' }
    }
  }

  /** Same install as {@link installModpack}, but from a .mrpack file already on disk — used by the "Datei importieren" picker. */
  async installModpackFromFile(instanceId: string, filePath: string): Promise<ModpackInstallResult> {
    const instance = this.instances?.get(instanceId)
    if (!instance) return { success: false, error: 'Instanz nicht gefunden.' }
    if (!filePath.toLowerCase().endsWith('.mrpack')) {
      return { success: false, error: 'Das ist keine .mrpack-Datei.' }
    }
    if (!fs.existsSync(filePath)) {
      return { success: false, error: 'Die Datei existiert nicht (mehr).' }
    }

    try {
      return await this.installMrpackFile(instance, filePath)
    } catch (err) {
      logger.error('client', 'Modpack-Import aus Datei fehlgeschlagen', err)
      return { success: false, error: err instanceof Error ? err.message : 'Unbekannter Fehler' }
    }
  }

  /**
   * Shared core: reads a .mrpack file's index, downloads every client-required
   * mod it lists, then unpacks its "overrides" folder (configs, resource
   * packs, whatever the pack author bundled) on top.
   *
   * The instance must already exist and be otherwise empty-ish — this adds
   * files, it never removes what's already in the mods folder.
   */
  private async installMrpackFile(instance: Instance, mrpackPath: string): Promise<ModpackInstallResult> {
    let pack: JarReader
    try {
      pack = new JarReader(mrpackPath)
    } catch (err) {
      return { success: false, error: err instanceof Error ? err.message : 'Die .mrpack-Datei ist beschädigt.' }
    }

    const index = pack.readJson<MrpackIndex>('modrinth.index.json')
    if (!index) return { success: false, error: 'In diesem Modpack fehlt modrinth.index.json, die Datei ist beschädigt.' }

    const gameDir = this.gameDir(instance.id)
    fs.mkdirSync(gameDir, { recursive: true })

    let installed = 0
    const missing: string[] = []
    for (const entry of index.files) {
      if (entry.env?.client === 'unsupported') continue

      const destination = resolveInside(gameDir, entry.path)
      if (!destination) {
        logger.warn('client', `Modpack-Eintrag außerhalb der Instanz übersprungen: ${entry.path}`)
        continue
      }
      fs.mkdirSync(path.dirname(destination), { recursive: true })

      const downloaded = await this.downloadFirstWorking(entry.downloads, entry.hashes?.sha1)
      if (!downloaded) {
        logger.warn('client', `Modpack-Datei "${entry.path}" konnte von keiner Quelle geladen werden`)
        missing.push(path.basename(entry.path))
        continue
      }
      fs.writeFileSync(destination, downloaded)
      installed++
    }

    // Bundled configs/resourcepacks/etc. — "overrides" always, "client-overrides" takes priority when present.
    this.extractOverrides(pack, 'overrides/', gameDir)
    this.extractOverrides(pack, 'client-overrides/', gameDir)

    // A preset picks the Minecraft version and loader for you.
    const mcVersion = index.dependencies?.minecraft
    const loader = index.dependencies?.['fabric-loader'] ? 'fabric'
      : index.dependencies?.['forge'] ? 'forge'
      : index.dependencies?.['quilt-loader'] ? 'fabric'
      : instance.loader
    this.instances?.update(instance.id, {
      version: mcVersion || instance.version,
      loader,
    })

    logger.info('client', `Modpack "${index.name}" in "${instance.name}" installiert (${installed} Dateien)`)
    return { success: true, name: index.name, filesInstalled: installed, missing }
  }

  private async downloadFirstWorking(urls: string[], sha1?: string): Promise<Buffer | null> {
    for (const url of urls) {
      try {
        const res = await fetch(url)
        if (!res.ok) continue
        const data = Buffer.from(await res.arrayBuffer())
        if (!sha1 || createHash('sha1').update(data).digest('hex') === sha1.toLowerCase()) return data
      } catch {
        // try the next mirror
      }
    }
    return null
  }

  private extractOverrides(pack: JarReader, prefix: string, gameDir: string): void {
    for (const name of pack.names()) {
      if (!name.startsWith(prefix) || name.endsWith('/')) continue

      const relative = name.slice(prefix.length)
      if (!relative) continue

      const destination = resolveInside(gameDir, relative)
      if (!destination) {
        logger.warn('client', `Modpack-Datei außerhalb der Instanz übersprungen: ${name}`)
        continue
      }
      const data = pack.read(name)
      if (!data) continue

      fs.mkdirSync(path.dirname(destination), { recursive: true })
      fs.writeFileSync(destination, data)
    }
  }
}
