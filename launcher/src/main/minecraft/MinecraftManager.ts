import { execFile, spawnSync, ChildProcess } from 'child_process'
import { safeExtract } from '../util/safeExtract'
import { app } from 'electron'
import path from 'path'
import fs from 'fs'
import os from 'os'
import https from 'https'
import Store from 'electron-store'
import { AuthProfile } from '../auth/AuthManager'
import { LaunchPipeline, LaunchTimings } from './LaunchPipeline'
import { logger } from '../logs/Logger'
import { crystalPath, isPlainFileName } from '../paths'
import { jdkDownload, cleanJavaEnv, extractTarGz, javaCandidates, javaInJdk } from './platform'
import { compareVersions, downloadJavaMajor, fabricMetaFor, isSupportedVersion, javaFits, needsX64JavaOnArmMac } from './versions'

// Electron/Node 18+ ships a global fetch; not covered by this tsconfig's
// ES2020-only lib, so declared locally instead of pulling in a DOM lib.
declare function fetch(url: string, init?: { headers?: Record<string, string> }): Promise<{
  ok: boolean
  status: number
  json(): Promise<any>
  arrayBuffer(): Promise<ArrayBuffer>
}>

// Blossom's own jar is blossom-<mod>+<mc>.jar; before 1.9 it was nexora-…, before 1.6 crystal-client-…,
// which older instances and build folders may still hold.
const CRYSTAL_MOD_JAR = /^(?:blossom|nexora|crystal-client)-([\d.]+(?:-beta\.[\d.]*\d)?)(?:\+([\d.]+))?\.jar$/
const FABRIC_API_MARKER = 'fabric-api-'
const MODRINTH_HEADERS = { 'User-Agent': 'blossom-launcher (github.com/Lunar0710/Blossom-client-Main)' }

export interface LaunchOptions {
  version: string
  instanceId: string
  gameDir: string
  username: string
  maxRam: number
  /** See LaunchPipeline: off keeps exactly maxRam even when memory is short. */
  autoRam?: boolean
  lowStutterGc?: boolean
  loader?: 'vanilla' | 'fabric' | 'forge'
  profile?: AuthProfile | null
  // Whether to inject Blossom's own Fabric mod (HUD + QoL modules) into this
  // instance's mods folder before launching. false = plain "Vanilla + Mods"
  // launch using only whatever the user installed themselves (Modrinth/manual).
  injectCrystal?: boolean
  /** Test runs only, see LaunchPipelineOptions. */
  extraJvmArgs?: string[]
  env?: Record<string, string>
  /** Above 1: this instance already runs, its mods folder is in use and stays as it is. */
  copy?: number
  lowPriority?: boolean
  extraGameArgs?: string[]
}

export interface VersionInfo {
  id: string
  type: 'release' | 'snapshot' | 'old_beta' | 'old_alpha'
  releaseTime: string
  url: string
}

const VERSION_MANIFEST_URL = 'https://launchermeta.mojang.com/mc/game/version_manifest_v2.json'
/** The one Minecraft version the unsuffixed client jar (crystal-client-X.jar) is built for. */
const LEGACY_JAR_MC_VERSION = '1.21.11'

export class MinecraftManager {
  private store: Store
  private runningProcesses: Map<string, ChildProcess> = new Map()
  private versionCache: VersionInfo[] | null = null
  private pipeline = new LaunchPipeline()

  constructor(store: Store) {
    this.store = store
  }

  // Blossom's client mod is built against exactly one Minecraft version, so
  // the launcher only offers that one — anything else would load a mod jar
  // compiled against mismatched mappings.
  // Only ever returns versions Mojang actually publishes — if the manifest
  // can't be reached we return nothing rather than inventing an entry the
  // launcher would then fail to download.
  async fetchAllVersions(): Promise<VersionInfo[]> {
    if (this.versionCache) return this.versionCache

    const manifest = await this.httpGetJson<{ versions: VersionInfo[] }>(VERSION_MANIFEST_URL)
    // Every release from 1.8.9 to 26.2.
    const supported = manifest.versions.filter(v => v.type === 'release' && isSupportedVersion(v.id))

    this.versionCache = supported
    return supported
  }

  // Mod loaders that exist for a version: Fabric from 1.14, Legacy Fabric on
  // 1.8.9, 1.9.4, 1.10.2, 1.11.2, 1.12.2 and 1.13.2. Forge isn't launched yet.
  getSupportedLoaders(version: string): Array<'vanilla' | 'fabric' | 'forge'> {
    const loaders: Array<'vanilla' | 'fabric' | 'forge'> = ['vanilla']
    if (fabricMetaFor(version)) loaders.push('fabric')
    return loaders
  }

  /** Whether a Blossom client build exists for this Minecraft version. */
  hasCrystalFor(version: string): boolean {
    return this.findBundledCrystalJar(version) !== null
  }

  private compareVersions(a: string, b: string): number {
    return compareVersions(a, b)
  }

  private httpGetJson<T>(url: string): Promise<T> {
    return new Promise((resolve, reject) => {
      https.get(url, res => {
        if (res.statusCode !== 200) {
          reject(new Error(`HTTP ${res.statusCode}`))
          return
        }
        let data = ''
        res.on('data', chunk => (data += chunk))
        res.on('end', () => {
          try {
            resolve(JSON.parse(data))
          } catch (e) {
            reject(e)
          }
        })
      }).on('error', reject)
    })
  }

  async launch(opts: LaunchOptions, emit: (event: string, data: unknown) => void): Promise<boolean> {
    const timings = new LaunchTimings()
    const javaPath = await this.ensureJava(opts.version, emit)
    timings.mark('java')
    if (!javaPath) {
      emit('launch:error',
        `Es konnte kein Java ${downloadJavaMajor(opts.version)} für Minecraft ${opts.version} gefunden oder heruntergeladen werden.\n\n` +
        (this.javaError ? `Grund: ${this.javaError}\n\n` : '') +
        `Prüfe deine Internetverbindung und deinen Virenscanner und starte noch einmal. Sonst installiere Java ${downloadJavaMajor(opts.version)} manuell (adoptium.net).`)
      return false
    }

    if (!opts.profile) {
      emit('launch:error', 'Not logged in. Please sign in with Microsoft or use offline mode.')
      return false
    }

    const gameDir = opts.gameDir || crystalPath('instances', opts.instanceId)
    fs.mkdirSync(gameDir, { recursive: true })

    const modsDir = path.join(gameDir, 'mods')
    fs.mkdirSync(modsDir, { recursive: true })

    if ((opts.copy ?? 1) > 1) {
      // The running game holds the jars: the same ones once more.
    } else if (opts.injectCrystal) {
      if (!this.hasCrystalFor(opts.version) && this.findBundledCrystalJar(LEGACY_JAR_MC_VERSION)) {
        emit('launch:error',
          `Blossom gibt es für Minecraft ${opts.version} noch nicht. Die Blossom-Module kommen Version für Version dazu.\n\n` +
          'Starte diese Instanz so lange ohne Blossom ("Vanilla + Mods"), oder nimm eine Version mit Blossom.')
        return false
      }
      if (!this.injectCrystalMod(modsDir, opts.version)) {
        emit('launch:error',
          'Blossom-Client-Mod nicht gefunden.\n\n' +
          `Gesucht in: ${this.resolveCrystalModSourceDir()}\n\n` +
          'Client bauen mit "gradlew build" im client-Ordner, oder "Vanilla + Mods" wählen.')
        return false
      }

      // Blossom's fabric.mod.json hard-requires fabric-api — without it Fabric
      // Loader refuses to start at all, so this has to succeed before we even
      // try to launch, not be left for the user to figure out from a crash log.
      // The 1.8.9 client needs none (and official Fabric API starts at 1.14).
      if (compareVersions(opts.version, '1.14') >= 0 && !(await this.ensureFabricApi(modsDir, opts.version, emit))) {
        emit('launch:error',
          'Fabric API (von Blossom benötigt) konnte nicht installiert werden.\n\n' +
          'Prüfe deine Internetverbindung oder installiere Fabric API manuell in den mods-Ordner.')
        return false
      }
    } else {
      // "Vanilla + Mods" launch: strip any previously injected Blossom jar so
      // switching modes on the same instance doesn't silently keep it active.
      this.removeCrystalMod(modsDir)
    }
    timings.mark('mods')
    const models = this.findBundledCrystalJar(LEGACY_JAR_MC_VERSION)

    try {
      return await this.pipeline.launch({
        version: opts.version,
        loader: opts.injectCrystal ? 'fabric' : this.resolveLoaderFor(opts),
        gameDir,
        javaPath,
        maxRam: opts.maxRam,
        autoRam: opts.autoRam,
        lowStutterGc: opts.lowStutterGc,
        profile: opts.profile,
        // The 1.8.9 client reads the cosmetics' models out of the big client's jar instead of bringing 25 MB of its own.
        extraJvmArgs: opts.injectCrystal && compareVersions(opts.version, '1.14') < 0 && models
          ? [...(opts.extraJvmArgs ?? []), `-Dblossom.cosmetics=${models}`] : opts.extraJvmArgs,
        env: opts.env,
        copy: opts.copy,
        lowPriority: opts.lowPriority,
        extraGameArgs: opts.extraGameArgs,
        timings,
      }, emit)
    } catch (err) {
      emit('launch:error', err instanceof Error ? (err.message || err.stack || err.name) : 'Unbekannter Fehler beim Starten')
      return false
    }
  }

  private resolveLoaderFor(opts: LaunchOptions): 'vanilla' | 'fabric' | 'forge' {
    return opts.loader || 'vanilla'
  }

  // Locates the compiled Blossom Client Fabric jar, wherever this build ships it.
  // Anchored to the app root rather than __dirname: this file compiles into a
  // nested folder, so relative climbing silently resolves to the wrong place.
  private resolveCrystalModSourceDir(): string {
    return app.isPackaged
      ? path.join(process.resourcesPath, 'crystal-mod')
      : path.join(app.getAppPath(), '..', 'client', 'build', 'libs')
  }

  /** Version of the client mod jar that ships with this launcher, or null if none is bundled. */
  getBundledClientVersion(): string | null {
    const jar = this.findBundledCrystalJar(LEGACY_JAR_MC_VERSION)
    return jar ? this.parseJarName(path.basename(jar))?.mod ?? null : null
  }

  /**
   * The newest client jar built for this Minecraft version. Jars are named
   * blossom-<mod>+<mc>.jar (one per Minecraft version); the older
   * crystal-client-<mod>.jar without "+<mc>" is the 1.21.11 build.
   */
  private findBundledCrystalJar(mcVersion: string): string | null {
    const dir = this.resolveCrystalModSourceDir()
    if (!fs.existsSync(dir)) return null

    // A stale build (old gradle output, or a partial clean) can leave more than
    // one version sitting here — directory order isn't guaranteed, so always
    // pick the newest by version number rather than whichever readdir returns first.
    const jars = fs.readdirSync(dir)
      .map(f => ({ f, info: this.parseJarName(f) }))
      .filter((j): j is { f: string; info: { mod: string; mc: string } } => j.info !== null && j.info.mc === mcVersion)
      // Same version under both names (a build folder from before the rename): the new name wins.
      .sort((a, b) => this.compareVersions(a.info.mod, b.info.mod) || Number(a.f.startsWith('blossom-')) - Number(b.f.startsWith('blossom-')))

    const jar = jars[jars.length - 1]
    return jar ? path.join(dir, jar.f) : null
  }

  private parseJarName(fileName: string): { mod: string; mc: string } | null {
    const match = fileName.match(CRYSTAL_MOD_JAR)
    return match ? { mod: match[1], mc: match[2] ?? LEGACY_JAR_MC_VERSION } : null
  }

  private injectCrystalMod(modsDir: string, mcVersion: string): boolean {
    const source = this.findBundledCrystalJar(mcVersion)
    if (!source) return false

    this.removeCrystalMod(modsDir)
    fs.copyFileSync(source, path.join(modsDir, path.basename(source)))
    return true
  }

  /** Downloads Fabric API from Modrinth into modsDir if it isn't already there. Cached under ~/.crystal so repeat launches don't re-download. */
  private async ensureFabricApi(modsDir: string, gameVersion: string, emit: (event: string, data: unknown) => void): Promise<boolean> {
    if (fs.readdirSync(modsDir).some(f => f.toLowerCase().startsWith(FABRIC_API_MARKER) && f.endsWith('.jar'))) {
      return true
    }

    const cacheDir = crystalPath('cache')
    fs.mkdirSync(cacheDir, { recursive: true })
    const cachedPath = path.join(cacheDir, `fabric-api-${gameVersion}.jar`)

    if (fs.existsSync(cachedPath)) {
      fs.copyFileSync(cachedPath, path.join(modsDir, path.basename(cachedPath)))
      return true
    }

    emit('launch:progress', { step: 'Installiere Fabric API (von Blossom benötigt)...', percent: 40 })

    try {
      const versionsUrl = `https://api.modrinth.com/v2/project/fabric-api/version` +
        `?game_versions=${encodeURIComponent(JSON.stringify([gameVersion]))}` +
        `&loaders=${encodeURIComponent(JSON.stringify(['fabric']))}`

      const versionsRes = await fetch(versionsUrl, { headers: MODRINTH_HEADERS })
      if (!versionsRes.ok) {
        logger.error('client', `Fabric-API-Versionsabfrage fehlgeschlagen: HTTP ${versionsRes.status}`)
        return false
      }

      const versions = await versionsRes.json() as { files: { url: string; filename: string; primary: boolean }[] }[]
      if (versions.length === 0) {
        logger.error('client', `Keine Fabric-API-Version für Minecraft ${gameVersion} gefunden`)
        return false
      }

      const file = versions[0].files.find(f => f.primary) || versions[0].files[0]
      if (!file || !isPlainFileName(file.filename)) {
        logger.error('client', 'Fabric-API-Version enthält keine gültige herunterladbare Datei')
        return false
      }

      const downloadRes = await fetch(file.url)
      if (!downloadRes.ok) {
        logger.error('client', `Fabric-API-Download fehlgeschlagen: HTTP ${downloadRes.status}`)
        return false
      }

      const buffer = Buffer.from(await downloadRes.arrayBuffer())
      fs.writeFileSync(cachedPath, buffer)
      fs.copyFileSync(cachedPath, path.join(modsDir, file.filename))
      logger.info('client', `Fabric API installiert: ${file.filename}`)
      return true
    } catch (err) {
      logger.error('client', 'Fabric-API-Installation fehlgeschlagen', err)
      return false
    }
  }

  private removeCrystalMod(modsDir: string): void {
    if (!fs.existsSync(modsDir)) return
    for (const file of fs.readdirSync(modsDir)) {
      if (CRYSTAL_MOD_JAR.test(file)) {
        fs.unlinkSync(path.join(modsDir, file))
      }
    }
  }

  /**
   * A friend's fresh Windows install almost never has Java, and telling them to
   * go install it themselves is exactly the kind of "fake installer" moment we
   * don't want. So: check what's already there first (fixed paths, JAVA_HOME,
   * PATH), and only if genuinely nothing is found, download a portable Temurin
   * JDK 21 (Eclipse Adoptium's public build API, no auth needed) into
   * ~/.crystal/jdk and use that from then on — cached, so this only ever
   * happens once per machine.
   */
  private javaError = ''

  /** Every file of a version without starting it, plus Mojang's own version file and the server jar (RustGame). */
  downloadGame(version: string, manifest: string, onProgress: (step: string, part: number) => void): Promise<void> {
    return this.pipeline.downloadGame(version, manifest, onProgress)
  }

  /** Java and every file of a Fabric version, without starting it; part: 0 to 1. Throws with the reason. */
  async prepareGame(version: string, gameDir: string, onProgress: (step: string, part: number) => void): Promise<void> {
    let reason = ''
    const emit = (event: string, data: unknown) => {
      if (event === 'launch:error') reason = String(data)
      else if (event === 'launch:progress') {
        const { step, percent } = data as { step: string; percent: number }
        onProgress(step.replace(/\.\.\.$/, ''), Math.min(1, percent / 85))
      }
    }
    const javaPath = await this.ensureJava(version, emit)
    if (!javaPath) throw new Error(this.javaError || 'Java ließ sich nicht laden.')
    const profile = { uuid: '', username: '', accessToken: '' } as AuthProfile
    const ok = await this.pipeline.launch({ version, loader: 'fabric', gameDir, javaPath, maxRam: 4096, profile, prepareOnly: true }, emit)
    if (!ok) throw new Error(reason || 'Die Spieldateien ließen sich nicht laden.')
  }

  async ensureJava(version: string, emit: (event: string, data: unknown) => void): Promise<string | null> {
    const major = downloadJavaMajor(version)
    const forceX64 = needsX64JavaOnArmMac(version)
    const bundledDir = crystalPath('jdk', forceX64 ? `${major}-x64` : String(major))
    // Check our own previously-downloaded copy first — no point re-validating
    // it every launch, and it can't be some unrelated stale Java 8 install.
    // It has to answer with its version: a virus scanner can leave half of it behind.
    this.javaError = ''
    if (this.getJavaMajorVersion(javaInJdk(bundledDir)) === major) return javaInJdk(bundledDir)

    // An installed Java only counts on the matching architecture; on Apple
    // Silicon old versions need the x64 one, so those always use our own copy.
    const existing = forceX64 ? null : this.findJava(version, major)
    if (existing) return existing
    // Without a download a newer one still beats not starting at all.
    const instead = (reason: string): string | null => {
      logger.error('client', `Java ${major}: ${reason}`)
      this.javaError = reason
      return forceX64 ? null : this.findJava(version)
    }

    const download = jdkDownload(major, forceX64)
    if (!download) {
      return instead(`Kein Java-Download für ${process.platform}/${process.arch} verfügbar`)
    }

    emit('launch:progress', { step: `Lade Java ${major} herunter (einmalig)...`, percent: 5 })

    try {
      let res: Awaited<ReturnType<typeof fetch>> | null = null, problem = ''
      for (const url of download.urls) {
        try {
          const answer = await fetch(url)
          if (answer.ok) { res = answer; break }
          problem = `HTTP ${answer.status}`
        } catch (err) { problem = String(err) }
        logger.warn('client', `Java ${major} von ${new URL(url).host}: ${problem}`)
      }
      if (!res) return instead(`Download fehlgeschlagen (${problem})`)

      const cacheDir = crystalPath('cache')
      fs.mkdirSync(cacheDir, { recursive: true })
      const archivePath = path.join(cacheDir, `temurin-${major}-${process.platform}-${forceX64 ? 'x64' : process.arch}.${download.archive}`)
      fs.writeFileSync(archivePath, Buffer.from(await res.arrayBuffer()))

      emit('launch:progress', { step: `Installiere Java ${major}...`, percent: 15 })

      const extractDir = crystalPath('jdk', `${major}-extract`)
      fs.rmSync(extractDir, { recursive: true, force: true })
      fs.mkdirSync(extractDir, { recursive: true })
      if (download.archive === 'zip') await safeExtract(archivePath, extractDir)
      else extractTarGz(archivePath, extractDir)

      // The archive contains one top-level "jdk-21.x.y+z" folder — move its
      // contents up so the final path is always <data>/jdk/21/bin/java
      // (…/Contents/Home/bin/java on macOS) whatever patch version Adoptium serves.
      const inner = fs.readdirSync(extractDir).find(f => fs.statSync(path.join(extractDir, f)).isDirectory())
      if (!inner) {
        return instead('Das heruntergeladene Archiv ist unvollständig')
      }

      fs.rmSync(bundledDir, { recursive: true, force: true, maxRetries: 5, retryDelay: 400 })
      // A virus scanner often still holds the fresh files, and Windows then refuses to move the folder.
      try { fs.renameSync(path.join(extractDir, inner), bundledDir) } catch { fs.cpSync(path.join(extractDir, inner), bundledDir, { recursive: true }) }
      try {
        fs.rmSync(extractDir, { recursive: true, force: true, maxRetries: 5, retryDelay: 400 })
        fs.rmSync(archivePath, { force: true })
      } catch { /* left over, replaced next time */ }

      const bundledJava = javaInJdk(bundledDir)
      if (this.getJavaMajorVersion(bundledJava) !== major) {
        return instead(`Java startet nicht (${bundledJava}), vielleicht blockiert es der Virenscanner`)
      }

      logger.info('client', `Java ${major} automatisch installiert unter ${bundledDir}`)
      return bundledJava
    } catch (err) {
      return instead(err instanceof Error ? err.message : String(err))
    }
  }

  /**
   * Parses "java -version"'s stderr output for the major version.
   * Handles both formats: `java version "1.8.0_411"` (old, major = 8) and
   * `openjdk version "21.0.12" ...` (new, major = 21).
   */
  private getJavaMajorVersion(javaPath: string): number | null {
    // Asking a Java for its version starts a whole JVM (a few hundred ms per
    // candidate, every launch). The answer only changes when the file does,
    // so it is remembered per path, size and modification time.
    let key: string | null = null
    try {
      const stat = fs.statSync(javaPath)
      key = `${javaPath}|${stat.size}|${stat.mtimeMs}|64`
    } catch { /* "java" from PATH: nothing to stat, always asked */ }
    const cacheFile = crystalPath('cache', 'java-versions.json')
    let cache: Record<string, number> = {}
    if (key) {
      try { cache = JSON.parse(fs.readFileSync(cacheFile, 'utf8')) } catch { /* first time */ }
      if (typeof cache[key] === 'number') return cache[key]
    }
    const major = this.askJavaMajorVersion(javaPath)
    if (key && major !== null) {
      try {
        cache[key] = major
        fs.mkdirSync(path.dirname(cacheFile), { recursive: true })
        fs.writeFileSync(cacheFile, JSON.stringify(cache))
      } catch { /* only a cache */ }
    }
    return major
  }

  private askJavaMajorVersion(javaPath: string): number | null {
    // "java -version" writes its output to stderr, not stdout, and exits 0 —
    // execFileSync only returns stdout, so it looked like empty output no
    // matter what Java was actually installed. spawnSync captures both.
    const result = spawnSync(javaPath, ['-version'], { encoding: 'utf8', timeout: 30000, env: cleanJavaEnv() })
    const text = (result.stderr || '') + (result.stdout || '')
    const match = text.match(/version "(\d+)(?:\.(\d+))?/)
    // A 32-bit Java cannot hold the memory Minecraft gets.
    if (!match || !/64-bit/i.test(text)) return null
    const first = parseInt(match[1], 10)
    // "1.8.0_411" -> major is the SECOND number; "21.0.12" -> major is the first.
    return first === 1 ? parseInt(match[2] || '0', 10) : first
  }

  /** An installed Java: exactly this major version, or without `exact` any that is new enough. */
  private findJava(version: string, exact?: number): string | null {
    const candidates = javaCandidates()

    // Existence alone isn't enough — a stale Java 8 on JAVA_HOME/PATH would
    // otherwise "win" over actually downloading the version Minecraft needs,
    // which is exactly the bug that let a Java-8 machine slip through before.
    for (const candidate of candidates) {
      if (candidate !== 'java' && !fs.existsSync(candidate)) continue
      const major = this.getJavaMajorVersion(candidate)
      if (major !== null && (exact ? major === exact : javaFits(version, major))) return candidate
    }
    return null
  }
}
