import { applyPending, setRunningCheck } from './minecraft/PendingContent'
import { getLanguage, setLanguage, t } from './i18n/lang'
import { ipcMain, BrowserWindow, dialog, shell, nativeImage, app, clipboard, screen } from 'electron'
import path from 'path'
import fs from 'fs'
import os from 'os'
import Store from 'electron-store'
import { MinecraftManager } from './minecraft/MinecraftManager'
import { InstanceManager, cleanJvmArgs } from './minecraft/InstanceManager'
import { ContentManager, ContentType } from './minecraft/ContentManager'
import { RustGame } from './minecraft/RustGame'
import { BedrockGame } from './minecraft/BedrockGame'
import { searchUrl, watchDownloads } from './minecraft/BedrockPacks'
import { CurseForge, curseProjectUrl, curseSearchUrl, isCurseType } from './minecraft/CurseForge'
import { applyVulkan, changedInGame, takeGraphicsSwitch } from './minecraft/Vulkan'
import { prepareOptions, prepareRust, rustFast } from './minecraft/GameOptions'
import { shareSettings } from './minecraft/SharedSettings'
import { UpdateManager, isEarlyOnly } from './updater/UpdateManager'
import { AuthManager, RankGrant } from './auth/AuthManager'
import { RankSyncService } from './auth/RankSyncService'
import { EarlyAccess } from './auth/EarlyAccess'
import { DiscordPresence } from './discord/DiscordPresence'
import { syncThemeToClient, syncProfileToClient } from './theme/ThemeSync'
import { currentWallpaper } from './theme/Wallpaper'
import { tellGameWallpaper } from './theme/GameWallpaper'

/** Ranks that get pre-releases: the team, not Blossom+ or members. */
// Ranks that get pre-releases through the auto-updater: the team for test
// builds, and Blossom+ for early access (every release reaches them three days
// before everyone else, see .github/workflows/early-access.yml).
const PRERELEASE_RANKS = ['owner', 'co_owner', 'admin', 'staff', 'developer', 'media', 'crystal_plus']
import { ExternalClientManager } from './minecraft/ExternalClientManager'
import { ModrinthService, PACK_BATCH, packBatch, performancePackFits } from './minecraft/ModrinthService'
import { ShareService } from './minecraft/ShareService'
import { switchMode, perfPackKey, type StartMode, refreshLite } from './minecraft/LiteSwitch'
import { registerCommunityCapes } from './cosmetics/CommunityCapes'
import { CapeManager } from './cosmetics/CapeManager'
import { offerAccounts, takeAccountSwitch } from './auth/GameAccounts'
import { AccountGate } from './auth/AccountGate'
import { crystalServerAddress, writeEquippedCapeId } from './cosmetics/CrystalServer'
import { SkinService } from './cosmetics/SkinService'
import { SkinGallery } from './cosmetics/SkinGallery'
import { LogManager, setInstanceDirResolver, instanceDir } from './logs/LogManager'
import { FriendManager } from './friends/FriendManager'
import { NexoraNet } from './friends/NexoraNet'
import { profileAddress } from './friends/profileLinks'
import { scrubGameDir } from './util/secureStore'
import { bringGameToFront } from './util/foreground'
import { logger, LogCategory } from './logs/Logger'
import { CrashDoctor } from './minecraft/CrashDoctor'
import { ScreenshotService } from './screenshots/ScreenshotService'
import { ServerListService, isValidServerAddress } from './servers/ServerListService'
import { StatsService } from './stats/StatsService'
import { renewCopies } from './minecraft/FastStart'
import { startFiles } from './minecraft/ReadAhead'
import { RunningGames, gameKey, gameMarkers } from './minecraft/RunningGames'
import { MediaReader } from './minecraft/MediaReader'
import { PerfDoctor, type PerfFix } from './minecraft/PerfDoctor'
import { WorldBackups } from './minecraft/WorldBackups'
import { detectClients, previewImport, applyImport, ImportSource, IMPORT_SOURCES } from './import/ClientImport'
import { groveFaces, panoramaFor } from './minecraft/Panorama'
import { itemPictures } from './minecraft/ItemPictures'
import { modMetaIn } from './minecraft/ModMeta'
import { ROOT_NAME, launchLog, copyOf, crystalPath, crystalRoot, defaultCrystalRoot, setCrystalRoot, canUseAsRoot } from './paths'

export function registerIpcHandlers(store: Store) {
  const minecraft = new MinecraftManager(store)
  const instances = new InstanceManager(store)
  // Old crash reports may still hold a login token: cleaned once a little after start.
  setTimeout(() => {
    for (const inst of instances.list()) {
      try { scrubGameDir(inst.gameDir || crystalPath('instances', inst.id)) } catch { /* next start */ }
    }
  }, 10000)
  const content = new ContentManager(instances)
  setRunningCheck(id => running.isInstanceRunning(id) || starting.has(id))
  const updater = new UpdateManager(store)
  const auth = new AuthManager(store)
  const rankSync = new RankSyncService(store)
  const discord = new DiscordPresence(store)
  // Pull the published ranks once at startup so a rank granted elsewhere is
  // already in place by the time the UI asks for it.
  rankSync.fetchRemoteGrants()
  rankSync.startAutoRefresh()
  const syncProfile = () => {
    try { syncProfileToClient(auth.getRank(), auth.isTester()) } catch (err) { logger.warn('launcher', 'Rang konnte nicht an den Client übergeben werden', String(err)) }
    // Team ranks get pre-releases too (UpdateManager); kept in the store because the
    // update check at start runs before the ranks are loaded.
    const early = auth.hasEarlyAccess()
    store.set('updater.early', early)
    store.set('updater.prerelease', early || PRERELEASE_RANKS.includes(auth.getRank()))
  }
  rankSync.ready().then(syncProfile)
  setInterval(syncProfile, 3 * 60 * 1000).unref?.()
  const externalClients = new ExternalClientManager(store)
  const modrinth = new ModrinthService(instances)
  const capes = new CapeManager(store)
  const skins = new SkinService()
  const logs = new LogManager()
  setInstanceDirResolver(id => instances.get(id)?.gameDir ?? null)
  const friends = new FriendManager(store)
  // Friends and chat through the Blossom server; idle while no server is set.
  const social = new NexoraNet(store, auth, friends)
  social.start()
  const crashDoctor = new CrashDoctor(instances)
  const stats = new StatsService(store)
  const screenshots = new ScreenshotService(instances)
  const servers = new ServerListService(store)

  // Window
  ipcMain.handle('window:minimize', () => BrowserWindow.getFocusedWindow()?.minimize())
  ipcMain.handle('window:maximize', () => {
    const win = BrowserWindow.getFocusedWindow()
    win?.isMaximized() ? win.unmaximize() : win?.maximize()
  })
  ipcMain.handle('window:close', () => BrowserWindow.getFocusedWindow()?.close())

  // Logs in a window of their own (the terminal button in the top bar), like Feather.
  let logsWindow: BrowserWindow | null = null
  ipcMain.handle('window:openLogs', () => {
    if (logsWindow && !logsWindow.isDestroyed()) { logsWindow.show(); logsWindow.focus(); return }
    logsWindow = new BrowserWindow({
      width: 960, height: 620, minWidth: 640, minHeight: 400,
      ...(process.platform === 'darwin' ? { titleBarStyle: 'hiddenInset' as const } : { frame: false }),
      backgroundColor: '#000000',
      title: 'Blossom Logs',
      webPreferences: { preload: path.join(__dirname, 'preload.js'), nodeIntegration: false, contextIsolation: true },
    })
    logsWindow.webContents.setWindowOpenHandler(() => ({ action: 'deny' }))
    if (!app.isPackaged && process.env.NODE_ENV === 'development') logsWindow.loadURL('http://localhost:5173/#/logs?popout=1')
    else logsWindow.loadFile(path.join(__dirname, '../renderer/index.html'), { hash: '/logs?popout=1' })
    logsWindow.webContents.on('did-finish-load', () => logsWindow?.webContents.setZoomFactor(0.88))
    logsWindow.on('closed', () => { logsWindow = null })
  })

  // The game reads its colours from theme.json; written at every start too, so a
  // theme the file doesn't know yet (or an older launcher's file) is replaced.
  const ownColors = (theme: string) => store.get(theme === 'wallpaper' ? 'wallpaperTheme' : 'customTheme')
  try { syncThemeToClient(String(store.get('theme') || 'blossom'), ownColors(String(store.get('theme')))) } catch { /* no config folder yet */ }

  // Settings
  ipcMain.handle('settings:get', (_e, key: string) => store.get(key))
  ipcMain.handle('settings:set', (_e, key: string, value: unknown) => {
    store.set(key, value)
    if (key === 'language') setLanguage(value)
    if (key === 'theme' && typeof value === 'string') {
      syncThemeToClient(value, ownColors(value))
    }
    // Changing a custom colour reaches the game while the custom theme is on.
    if (key === 'customTheme' && store.get('theme') === 'custom') syncThemeToClient('custom', value)
    if (key === 'wallpaperTheme' && store.get('theme') === 'wallpaper') syncThemeToClient('wallpaper', value)
  })
  const tellWallpaper = () => { tellGameWallpaper(() => running.list().length === 0).catch(err => logger.warn('launcher', 'Hintergrundbild nicht an das Spiel gegeben', String(err))) }
  setTimeout(tellWallpaper, 8_000)
  setInterval(() => { if (running.list().length) tellWallpaper() }, 20_000).unref()
  ipcMain.handle('theme:wallpaper', (_e, known?: string) => currentWallpaper(typeof known === 'string' ? known : undefined))

  // Auth
  ipcMain.handle('auth:loginMicrosoft', async () => {
    const win = BrowserWindow.getFocusedWindow()
    if (!win) return null
    const profile = await auth.loginMicrosoft(win)
    social.restart()
    return profile
  })
  ipcMain.handle('auth:loginOffline', async (_e, username: string) => {
    const profile = await auth.loginOffline(username)
    social.restart()
    return profile
  })
  ipcMain.handle('auth:autoLogin', () => auth.tryAutoLogin())
  ipcMain.handle('auth:getProfile', () => auth.getStoredProfile())
  ipcMain.handle('auth:logout', () => { auth.logout(); social.restart() })
  ipcMain.handle('auth:listAccounts', () => auth.listAccounts())
  ipcMain.handle('auth:switchAccount', async (_e, uuid: string) => {
    const result = await auth.switchAccount(uuid)
    syncProfile()
    social.restart()
    return result
  })
  ipcMain.handle('auth:removeAccount', (_e, uuid: string) => {
    auth.removeAccount(uuid)
    syncProfile()
  })
  // A version like 2.0.0-beta.1 is for Early Access only; normal versions are for everyone.
  const beta = app.getVersion().includes('-')
  const early = new EarlyAccess(store)
  const gate = new AccountGate()
  const rust = new RustGame(store, minecraft)
  const bedrock = new BedrockGame(store)
  ipcMain.handle('beta:access', async () => !beta || await early.check())
  ipcMain.handle('beta:login', () => early.login())
  // Read-only by design: a rank is something the Blossom team grants, so the
  // renderer can look it up but never assign one to itself.
  // Awaits the startup rank fetch so a first-ever launch reports the published
  // rank straight away instead of "member" until the next restart.
  ipcMain.handle('auth:getRank', async () => {
    await rankSync.ready()
    syncProfile()
    return auth.getRank()
  })

  // Rank management — every handler re-checks the CALLER's own current rank
  // server-side (never trusts a flag the renderer sends), so a compromised
  // renderer can't just claim to be the owner.
  // The grant itself goes to the Blossom server, which checks the account again.
  const isOwner = () => auth.getRank() === 'owner'
  const saveGrant = async (username: string, change: (now: Partial<RankGrant>) => Partial<RankGrant> | null) => {
    if (!isOwner()) return { ok: false, error: 'Ränge vergeben kann nur der Owner.' }
    const name = String(username ?? '').trim()
    if (!name) return { ok: false, error: 'Der Spielername fehlt.' }
    // From the newest list, so nothing given in the meantime is lost.
    const now = (await rankSync.fetchRemoteGrants())[name.toLowerCase()]
    const live = now && !(now.expiresAt && now.expiresAt <= Date.now()) ? now : { rank: 'member' as const }
    const result = await social.setGrant(name, change(live))
    if (result.ok) await rankSync.fetchRemoteGrants()
    return result
  }
  ipcMain.handle('ranks:list', async () => {
    if (!isOwner()) return []
    return Object.values(await rankSync.fetchRemoteGrants()).filter(g => !(g.expiresAt && g.expiresAt <= Date.now()))
  })
  ipcMain.handle('ranks:grant', (_e, username: string, rank: string, durationMs?: number) =>
    // A new rank keeps the marks.
    saveGrant(username, now => ({ tester: now.tester, early: now.early, rank: rank as RankGrant['rank'], ...(durationMs ? { expiresAt: Date.now() + durationMs } : {}) })))
  ipcMain.handle('ranks:setMark', (_e, username: string, mark: string, on: boolean) => {
    if (mark !== 'tester' && mark !== 'early') return { ok: false, error: 'Unbekannt.' }
    return saveGrant(username, now => {
      const next = { ...now, [mark]: !!on }
      // An entry without a rank has nothing left once its last mark goes.
      return next.rank === 'member' && !next.tester && !next.early ? null : next
    })
  })
  // Single cosmetics, whatever the rank: owner and co-owner give them. The server checks the account again.
  const mayGive = () => ['owner', 'co_owner'].includes(auth.getRank())
  const giftsChanged = () => { for (const w of BrowserWindow.getAllWindows()) if (!w.isDestroyed()) w.webContents.send('cosmetics:gifts') }
  ipcMain.handle('cosmetics:gifts', async () => {
    await rankSync.ready()
    return rankSync.gifts()[(auth.getStoredProfile()?.username ?? '').toLowerCase()]?.items ?? []
  })
  ipcMain.handle('cosmetics:allGifts', async () => {
    if (!mayGive()) return []
    await rankSync.fetchRemoteGrants()
    return Object.values(rankSync.gifts())
  })
  ipcMain.handle('cosmetics:setGifts', async (_e, username: string, items: string[]) => {
    if (!mayGive()) return { ok: false, error: 'Cosmetics vergeben können nur Owner und Co-Owner.' }
    const result = await social.setGifts(String(username ?? '').trim(), Array.isArray(items) ? items.map(String) : [])
    if (result.ok) { await rankSync.fetchRemoteGrants(); giftsChanged() }
    return result
  })
  ipcMain.handle('ranks:revoke', (_e, username: string) => saveGrant(username, () => null))
  // Up to Beta 10 a rank given without a GitHub token stayed on the owner's PC: those go out now, once.
  let movingGrants = false
  social.onOwner = async () => {
    if (movingGrants || !isOwner()) return
    movingGrants = true
    try {
      const published = await rankSync.fetchRemoteGrants()
      for (const [key, grant] of Object.entries(auth.getGrants())) {
        if (!(published[key]?.grantedAt >= grant.grantedAt) && !(await social.setGrant(grant.username, grant)).ok) continue
        auth.forgetLocalGrant(key)
      }
      await rankSync.fetchRemoteGrants()
    } finally { movingGrants = false }
  }
  social.onLink = code => { early.syncRoles(code) }
  social.onRank = () => { rankSync.fetchRemoteGrants().then(() => { syncProfile(); giftsChanged() }) }
  ipcMain.handle('ranks:refreshRemote', () => rankSync.fetchRemoteGrants())

  // Discord Rich Presence
  discord.idle()
  ipcMain.handle('discord:isEnabled', () => discord.isEnabled())
  ipcMain.handle('discord:isConnected', () => discord.isConnected())
  ipcMain.handle('discord:isConfigured', () => discord.isConfigured())
  ipcMain.handle('discord:setEnabled', (_e, enabled: boolean) => {
    discord.setEnabled(enabled)
    return discord.isEnabled()
  })

  // Suggested RAM for this machine: half the physical memory, capped to 8 GB
  // and never below 2 GB. Used as the default instead of a fixed 4 GB that is
  // too much for an 8 GB laptop and too little for nothing.
  ipcMain.handle('system:memory', () => {
    const totalMb = Math.round(os.totalmem() / 1024 / 1024)
    const suggested = Math.max(2048, Math.min(8192, Math.floor(totalMb / 2 / 512) * 512))
    return { totalMb, suggestedMb: suggested }
  })

  // Real versions, read from the build rather than typed into the UI — the
  // hardcoded "1.0.0" strings they replaced were still showing long after
  // several releases had shipped.
  ipcMain.handle('app:versions', () => ({
    launcher: app.getVersion(),
    client: minecraft.getBundledClientVersion(),
  }))

  // News = the project's real GitHub releases. Public endpoint, no token; on
  // failure the UI shows an honest "couldn't load" instead of placeholder posts.
  ipcMain.handle('news:list', async () => {
    try {
      const res = await (globalThis as any).fetch('https://api.github.com/repos/Lunar0710/Blossom-client-Main/releases?per_page=10', {
        headers: { Accept: 'application/vnd.github+json', 'User-Agent': 'blossom-launcher' },
      })
      if (!res.ok) return { ok: false, items: [] }
      const releases = await res.json() as any[]
      return {
        ok: true,
        items: releases
          // Pre-releases only for those who also get them as updates (UpdateManager).
          .filter(r => !r.draft && (!r.prerelease || store.get('updater.prerelease') === true))
          .filter(r => !r.prerelease || !isEarlyOnly(r.body) || store.get('updater.early') === true)
          .map(r => ({
            id: String(r.id),
            title: r.name || r.tag_name,
            tag: r.tag_name,
            body: r.body || '',
            publishedAt: r.published_at,
            url: r.html_url,
          })),
      }
    } catch (err) {
      logger.warn('launcher', 'News konnten nicht geladen werden', String(err))
      return { ok: false, items: [] }
    }
  })
  ipcMain.handle('shell:openExternal', (_e, url: string) => {
    // Only the project's own GitHub pages and uploaded crash logs — never an arbitrary URL from the renderer.
    if (typeof url !== 'string') return
    if (url.startsWith('https://github.com/Lunar0710/Blossom-client-Main') || /^https:\/\/mclo\.gs\/[A-Za-z0-9]+$/.test(url)) shell.openExternal(url)
  })

  // Data folder location. Existing instances keep their stored absolute path,
  // so switching never strands or moves anyone's worlds — only new instances,
  // downloads and caches go to the new folder.
  ipcMain.handle('dataRoot:get', () => ({ current: crystalRoot(), default: defaultCrystalRoot() }))
  ipcMain.handle('dataRoot:pick', async () => {
    const win = BrowserWindow.getFocusedWindow()
    const result = await dialog.showOpenDialog(win!, {
      title: 'Speicherort für Blossom-Dateien wählen',
      properties: ['openDirectory', 'createDirectory'],
    })
    if (result.canceled || result.filePaths.length === 0) return null

    const chosen = path.join(result.filePaths[0], ROOT_NAME)
    const check = canUseAsRoot(chosen)
    if (!check.ok) return { ok: false, error: check.error }

    store.set('dataRoot', chosen)
    setCrystalRoot(chosen)
    logger.info('launcher', `Datenordner geändert: ${chosen}`)
    return { ok: true, path: chosen }
  })
  ipcMain.handle('dataRoot:reset', () => {
    store.delete('dataRoot')
    setCrystalRoot(null)
    return crystalRoot()
  })

  // Autofix for a failed launch — analyses the log, then applies the one fix
  // the user picks. Nothing is changed without an explicit click.
  ipcMain.handle('autofix:analyze', (_e, instanceId: string, errorMessage: string) => {
    // The error message only carries the last ~1200 characters; Fabric prints
    // its dependency/incompatibility report well before that, so the full
    // launch log is what actually gets analysed.
    const gameDir = instances.get(instanceId)?.gameDir || crystalPath('instances', instanceId)
    const logPath = launchLog(gameDir, copyOf(errorMessage))
    let fullLog = ''
    try {
      if (fs.existsSync(logPath)) fullLog = fs.readFileSync(logPath, 'utf8')
    } catch (err) {
      logger.warn('launcher', 'Launch-Log für Autofix nicht lesbar', String(err))
    }
    return crashDoctor.analyze(instanceId, `${fullLog}\n${errorMessage || ''}`, (store.get('maxRam') as number) || 4096)
  })

  // The newest Modrinth version of an installed mod that fits this instance, or why there is none.
  const MODRINTH_PROJECT = /^[A-Za-z0-9_-]{1,64}$/
  // Fabric names the version from fabric.mod.json ("0.8.14+mc1.21.11"), Modrinth
  // lists the same release under its own name ("mc1.21.11-0.8.14-fabric"): a
  // match when the core number (build metadata dropped) stands on its own in both.
  function sameVersion(modrinthName: unknown, fabricName: string): boolean {
    if (typeof modrinthName !== 'string') return false
    const spaced = (s: string) => s.toLowerCase().replace(/[+_\-]/g, ' ')
    const core = spaced(fabricName.split('+')[0]).trim()
    if (!/\d/.test(core)) return false
    const escaped = core.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
    return new RegExp(`(^|[^\\w.])${escaped}($|[^\\w.])`).test(spaced(modrinthName))
  }
  async function replacementFor(instanceId: string, modFile: string, wanted?: string) {
    const known = await modrinth.identifyFile(instanceId, 'mod', modFile)
    if (!known) return { error: 'Nicht auf Modrinth gefunden' }
    const gameVersion = instances.get(instanceId)?.version ?? '1.21.11'
    const versions = await modrinth.getVersions(known.projectId, gameVersion, 'fabric', 'mod')
    // The exact version Fabric asked for, when it named one.
    if (typeof wanted === 'string' && wanted) {
      const exact = versions.find((v: any) => v.version_number === wanted) ?? versions.find((v: any) => sameVersion(v.version_number, wanted))
      if (!exact) return { error: `Version ${wanted} nicht auf Modrinth gefunden` }
      if (exact.id === known.versionId) return { error: `Version ${wanted} ist schon installiert` }
      return { versionId: exact.id, label: exact.version_number }
    }
    const newest = versions[0]
    if (!newest) return { error: `Keine Version für ${gameVersion}` }
    if (newest.id === known.versionId) return { error: 'Schon die neueste passende Version' }
    return { versionId: newest.id, label: newest.version_number }
  }

  ipcMain.handle('autofix:trustMod', (_e, instanceId: string, modFile: unknown) => crashDoctor.trustMod(instanceId, modFile))

  ipcMain.handle('autofix:preview', async (_e, instanceId: string, fix: any) => {
    if (fix?.kind !== 'update-mod' || typeof fix.modFile !== 'string') return null
    return replacementFor(instanceId, fix.modFile, fix.version)
  })

  ipcMain.handle('autofix:apply', async (_e, instanceId: string, fix: any) => {
    const gameVersion = instances.get(instanceId)?.version ?? '1.21.11'
    switch (fix?.kind) {
      case 'lower-ram':
      case 'raise-ram': {
        const ram = Math.round(Number(fix.ram))
        if (!Number.isFinite(ram) || ram < 512 || ram > 65536) return { ok: false, message: 'Ungültige RAM-Angabe.' }
        store.set('maxRam', ram)
        return { ok: true, message: `RAM auf ${ram} MB gesetzt.` }
      }
      case 'install-fabric-api':
      case 'install-mod': {
        const project = fix.kind === 'install-fabric-api' ? 'fabric-api' : fix.project
        if (typeof project !== 'string' || !MODRINTH_PROJECT.test(project)) return { ok: false, message: 'Ungültiges Projekt.' }
        const result = await modrinth.install(instanceId, project, gameVersion, 'fabric', 'mod')
        return result.success
          ? { ok: true, message: `${result.fileName} installiert.` }
          : { ok: false, message: result.error || 'Installation fehlgeschlagen.' }
      }
      case 'update-mod': {
        if (typeof fix.modFile !== 'string') return { ok: false, message: 'Keine Datei angegeben.' }
        const target = await replacementFor(instanceId, fix.modFile, fix.version)
        if (!target.versionId) return { ok: false, message: target.error }
        const result = await modrinth.switchVersion(instanceId, 'mod', fix.modFile, target.versionId)
        return result.success
          ? { ok: true, message: `Ersetzt durch ${result.fileName}.` }
          : { ok: false, message: result.error || 'Ersetzen fehlgeschlagen.' }
      }
      case 'disable-mod':
        return crashDoctor.disableMod(instanceId, fix.modFile)
      case 'disable-zgc':
        store.set('lowStutterGc', false)
        return { ok: true, message: '"Weniger Ruckler" (ZGC) ist aus. Starte das Spiel neu.' }
      default:
        return { ok: false, message: 'Unbekannter Fix.' }
    }
  })

  // Shares the launch log on mclo.gs (the usual Minecraft log paste site), only
  // when the player clicks it. Tokens and the Windows user name are removed first.
  ipcMain.handle('autofix:keepCrashLog', (_e, instanceId: string, id: string, errorMessage?: string) => crashDoctor.keepCrashLog(instanceId, id, copyOf(errorMessage)))
  ipcMain.handle('autofix:uploadLog', async (_e, instanceId: string, id?: string, errorMessage?: string) => {
    const content = crashDoctor.shareableLog(instanceId, id, copyOf(errorMessage))
    if (!content) return { ok: false, message: 'Kein Log gefunden.' }
    try {
      const res = await fetch('https://api.mclo.gs/1/log', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: new URLSearchParams({ content }).toString(),
      })
      const json = await res.json() as { success?: boolean; url?: string; error?: string }
      if (!json.success || !json.url) return { ok: false, message: json.error || `Upload fehlgeschlagen (HTTP ${res.status})` }
      clipboard.writeText(json.url)
      return { ok: true, url: json.url }
    } catch (err) {
      return { ok: false, message: err instanceof Error ? err.message : 'Upload fehlgeschlagen.' }
    }
  })

  // Minecraft
  ipcMain.handle('minecraft:getVersions', () => minecraft.fetchAllVersions())
  // Every supported release, newest first, with what exists for it.
  ipcMain.handle('minecraft:versionOptions', async () => {
    const list = await minecraft.fetchAllVersions().catch(() => [])
    return list.map(v => ({
      id: v.id,
      fabric: minecraft.getSupportedLoaders(v.id).includes('fabric'),
      crystal: minecraft.hasCrystalFor(v.id),
    }))
  })
  // Several games can run at once, also of one instance.
  const running = new RunningGames(games => {
    for (const w of BrowserWindow.getAllWindows()) if (!w.isDestroyed()) w.webContents.send('games:update', games)
  }, id => stats.finish(id, Date.now(), running.sessionUsage(id)))
  new MediaReader(() => running.list().length > 0)
  /** Instances between the Play click and a running game; a second click must not start them again. */
  const starting = new Set<string>()
  /** Lite instances get this version's performance mods as soon as the launcher is open, not only when they are played. */
  const refreshLiteInstances = async () => {
    if (!PRERELEASE_RANKS.includes(auth.getRank())) return
    for (const i of instances.list()) {
      if (i.lite && !running.isInstanceRunning(i.id) && !starting.has(i.id)) await refreshLite({ store, instances, modrinth }, i.id, app.getVersion())
    }
  }
  // Games that outlived an earlier launcher (they start detached) come back into the list.
  running.adoptRunning(id => {
    const instance = instances.get(id)
    return instance ? { name: instance.name, version: instance.version } : null
  }).catch(() => {}).then(() => {
    const games = running.list()
    stats.recover(games.map(g => g.key))
    for (const g of games) {
      if (g.adopted && !stats.has(g.key)) stats.begin({ copy: Number(g.key.split('#')[1]) || 1, start: g.startedAt, version: g.version, instanceId: g.instanceId, instanceName: g.instanceName, crystal: true, dir: instances.get(g.instanceId)?.gameDir || crystalPath('instances', g.instanceId) })
    }
  }).catch(err => logger.warn('launcher', 'Spielzeit nicht nachgetragen', String(err))).then(() => { setTimeout(() => { void refreshLiteInstances() }, 15000) })
  ipcMain.handle('games:list', () => running.list())
  ipcMain.handle('games:close', (_e, key: string) => running.close(String(key)))
  ipcMain.handle('games:show', (_e, key: string) => running.show(String(key)))

  // World backups per instance. Not while the instance runs: a copy taken
  // while the game writes its region files can be half old, half new.
  const worlds = new WorldBackups(id => instances.get(id)?.gameDir ?? null)
  const busy = { ok: false, message: 'Schließ die Instanz erst, sie läuft gerade.' }
  ipcMain.handle('worlds:list', (_e, id: string) => worlds.list(String(id)))
  ipcMain.handle('worlds:backup', (_e, id: string, world: string) =>
    running.isInstanceRunning(String(id)) ? busy : worlds.backup(String(id), String(world)))
  ipcMain.handle('worlds:restore', (_e, id: string, world: string, stamp: string) =>
    running.isInstanceRunning(String(id)) ? busy : worlds.restore(String(id), String(world), String(stamp)))

  // A picture of the Rückblick card, for sharing. The rect comes in page pixels;
  // the page is zoomed (UI_ZOOM), so it is scaled to window pixels first.
  ipcMain.handle('card:saveImage', async (e, rect: { x: number; y: number; width: number; height: number }, name: string) => {
    const win = BrowserWindow.fromWebContents(e.sender)
    if (!win || !rect) return { ok: false, message: 'Kein Fenster.' }
    const zoom = e.sender.getZoomFactor()
    const r = {
      x: Math.max(0, Math.round(Number(rect.x) * zoom)), y: Math.max(0, Math.round(Number(rect.y) * zoom)),
      width: Math.max(1, Math.round(Number(rect.width) * zoom)), height: Math.max(1, Math.round(Number(rect.height) * zoom)),
    }
    const image = await e.sender.capturePage(r)
    const safe = String(name || 'Blossom').replace(/[<>:"/\\|?*\x00-\x1f]/g, '').slice(0, 60) || 'Blossom'
    const { canceled, filePath } = await dialog.showSaveDialog(win, {
      defaultPath: path.join(app.getPath('pictures'), `${safe}.png`),
      filters: [{ name: 'PNG', extensions: ['png'] }],
    })
    if (canceled || !filePath) return { ok: false, message: '' }
    fs.writeFileSync(filePath, image.toPNG())
    return { ok: true, message: `Gespeichert: ${path.basename(filePath)}` }
  })

  // FPS-Doktor: what in an instance costs frames, and one-click fixes for it.
  const perfDoctor = new PerfDoctor(instances)
  ipcMain.handle('perfDoctor:analyze', (_e, instanceId: string) =>
    perfDoctor.analyze(String(instanceId), (store.get('maxRam') as number) || 4096))
  ipcMain.handle('perfDoctor:fix', async (_e, instanceId: string, fix: PerfFix) => {
    const id = String(instanceId)
    const instance = instances.get(id)
    if (!instance || !fix) return { ok: false, message: 'Instanz nicht gefunden.' }
    if (running.isInstanceRunning(id) && fix.kind !== 'set-ram') {
      return { ok: false, message: 'Schließ die Instanz erst, sie läuft gerade.' }
    }
    switch (fix.kind) {
      case 'disable-mod': return perfDoctor.disableMod(id, fix.modFile)
      case 'disable-module': return perfDoctor.disableModule(id, fix.module)
      case 'set-option': return perfDoctor.setOption(id, fix.option, fix.value)
      case 'enable-module': return perfDoctor.enableModule(id, fix.module)
      case 'set-ram': {
        const ram = Math.round(Number(fix.ram))
        if (!Number.isFinite(ram) || ram < 1024 || ram > 65536) return { ok: false, message: 'Ungültiger Wert.' }
        store.set('maxRam', ram)
        return { ok: true, message: 'Arbeitsspeicher auf ' + (ram / 1024).toFixed(1) + ' GB gesetzt.' }
      }
      case 'install-perf-pack': {
        const result = await modrinth.installPerformancePack(id, instance.version)
        return result.failed.length === 0
          ? { ok: true, message: 'Performance-Paket installiert.' }
          : { ok: false, message: 'Nicht alles ließ sich laden: ' + result.failed.map(f => f.title).join(', ') }
      }
      default: return { ok: false, message: 'Unbekannte Aktion.' }
    }
  })

  ipcMain.handle('minecraft:launch', async (e, rawOpts) => {
    // The window that asked, not the focused one: a group start or a desktop
    // shortcut runs while the launcher is minimised or in the background.
    const win = BrowserWindow.fromWebContents(e.sender)
    if (beta && !early.ok) {
      win?.webContents.send('launch:error', 'Diese Beta ist nur für Spieler mit Early Access.', String(rawOpts?.instanceId ?? ''))
      return false
    }
    const launchId = String(rawOpts?.instanceId ?? '')
    if (launchId && starting.has(launchId)) {
      // Not an error: the start that is under way goes on.
      win?.webContents.send('launch:notice', { title: 'Startet schon', message: 'Diese Instanz startet gerade schon. Warte, bis das Spiel da ist, dann kannst du sie noch mal starten.' })
      return true
    }
    // The same instance once more, beside the running one. Both use one folder, so this start changes
    // nothing in it (`fresh`): no mods, no settings, no backup. Minecraft itself keeps one world from being open twice.
    const copy = launchId ? running.nextCopy(launchId) : 1, key = gameKey(launchId, copy)
    const fresh = !running.isInstanceRunning(launchId)
    if (!fresh && instances.get(launchId)?.loader === 'bedrock') {
      win?.webContents.send('launch:error', 'Minecraft Bedrock läuft schon, Windows lässt es nur einmal laufen.', launchId)
      return false
    }
    // Mods changed while the last game ran (PendingContent.ts).
    const pendingDir = fresh && launchId && instances.get(launchId)?.gameDir
    if (pendingDir) applyPending(pendingDir)
    // Before the first wait below, or a fast second click would start the same copy twice.
    if (launchId) starting.add(launchId)
    // Extra JVM/game arguments are for the automated tests only; a page must
    // never be able to pass its own. Joining a server is the one supported
    // extra, and only with an address that is a plain host[:port].
    const { extraJvmArgs: _jvm, extraGameArgs: _game, joinServer, ...opts } = rawOpts ?? {}
    if (isValidServerAddress(joinServer)) opts.extraGameArgs = ['--quickPlayMultiplayer', joinServer]
    // The player's own switch, not something a page passes in.
    opts.autoRam = store.get('autoRam') !== false
    opts.lowStutterGc = store.get('lowStutterGc') === true
    const crystalServer = crystalServerAddress(store)
    if (crystalServer) opts.extraJvmArgs = [`-Dcrystal.server=${crystalServer}`]
    // Renews an expired Microsoft token first; a stale one gets every
    // multiplayer join rejected with "Invalid session".
    // An instance with its own account starts on that one, whatever is active.
    const instanceAccount = launchId ? instances.get(launchId)?.accountUuid : undefined
    // Bedrock signs in by itself, with its own Xbox account.
    const isBedrock = instances.get(launchId)?.loader === 'bedrock'
    if (isBedrock && isValidServerAddress(joinServer)) opts.joinServer = joinServer
    const { profile, error: sessionError } = isBedrock ? { profile: null, error: undefined } : await auth.ensureFreshProfile(instanceAccount).catch(err => { starting.delete(launchId); throw err })
    if (sessionError) {
      starting.delete(launchId)
      win?.webContents.send('launch:error', sessionError, launchId)
      return false
    }
    // A server lets an account on only once and kicks the first game. Two worlds or two servers are fine,
    // so the same instance again only gets a word about it.
    const busyWith = profile ? running.gameForAccount(profile.uuid) : undefined
    if (busyWith && !fresh) {
      win?.webContents.send('launch:notice', { title: 'Zweimal dasselbe Konto', message: `${profile!.username} spielt schon. Auf demselben Server fliegt das erste Spiel raus, dafür brauchst du ein zweites Konto.` })
    } else if (busyWith) {
      starting.delete(launchId)
      win?.webContents.send('launch:error',
        `Das Konto ${profile!.username} spielt schon in "${busyWith.instanceName}". Wechsle oben unter Konto auf einen anderen Account, um eine zweite Instanz zu starten.`, launchId)
      return false
    }
    // The player's switch: worlds played since their last backup are copied before the start.
    if (fresh && launchId && store.get('autoWorldBackup') === true) {
      win?.webContents.send('launch:progress', { step: 'Welten werden gesichert...', percent: 1 }, launchId)
      try {
        const saved = await worlds.autoBackup(launchId)
        if (saved > 0) logger.info('launcher', `Vor dem Start ${saved} Welt(en) gesichert`)
      } catch (err) {
        logger.warn('launcher', 'Automatisches Welt-Backup fehlgeschlagen', String(err))
      }
    }
    if (opts.injectCrystal) opts.extraJvmArgs = [...(opts.extraJvmArgs ?? []), `-Dblossom.language=${getLanguage()}`]
    // An AFK instance runs beside whatever else is open: a small heap, behind everything else.
    if (launchId && opts.injectCrystal && instances.get(launchId)?.afk) {
      opts.maxRam = Math.min(Number(opts.maxRam) || 1536, 1536)
      opts.lowPriority = true
      opts.extraJvmArgs = [...(opts.extraJvmArgs ?? []), `-Dblossom.afk=${instances.get(launchId)?.afkFull ? 'full' : 'true'}`]
    }
    // Marks that let a later launcher recognise this game (RunningGames.adoptRunning).
    if (launchId && profile) {
      opts.extraJvmArgs = [...(opts.extraJvmArgs ?? []), ...gameMarkers(launchId, profile.uuid, profile.username, Number(opts.maxRam) || 0, copy)]
    }
    // The player's own Java arguments for this instance, set on its page (checked again here).
    // Blossom Lite is a Blossom+ (and team) perk; without it the instance starts as full Blossom.
    const liteActive = !!(launchId && opts.injectCrystal && instances.get(launchId)?.lite && PRERELEASE_RANKS.includes(auth.getRank()))
    if (liteActive) {
      opts.extraJvmArgs = [...(opts.extraJvmArgs ?? []), '-Dnexora.lite=true']
    } else if (launchId && opts.injectCrystal && instances.get(launchId)?.lite) {
      logger.info('launcher', 'Blossom Lite braucht Blossom+, Start mit vollem Blossom')
    }
    const ownJvmArgs = launchId ? cleanJvmArgs(instances.get(launchId)?.jvmArgs) : []
    if (ownJvmArgs.length) {
      opts.extraJvmArgs = [...(opts.extraJvmArgs ?? []), ...ownJvmArgs]
      logger.info('launcher', 'Eigene Java-Argumente der Instanz', ownJvmArgs)
    }

    // A launch never waits on this — an update becomes a dismissible banner
    // (see UpdateBanner.tsx), never a blocker standing between the user and Play.
    updater.check()
      .then(info => {
        if (info.available) win?.webContents.send('update:available', info)
      })
      .catch(err => logger.warn('updater', 'Update-Pruefung vor dem Start fehlgeschlagen', String(err)))

    // Blossom alone keeps vanilla's chunk renderer, which falls far behind at
    // high render distance (worst underground, where vanilla's cave culling is
    // weak). Sodium and EntityCulling close that gap, so a Blossom instance gets
    // the performance pack once. Only once: a mod the player removes afterwards
    // stays removed. A failed download never blocks the launch.
    // The 2 in the key: 2.0 has a much longer list, which instances from before get once, too.
    // Blossom Lite gets the pack again once after switching to it, even if mods were removed before.
    // Which mods that is depends on the version (performancePackFits, PERFORMANCE_PACK); one
    // without a build for it is not a failure, so the check is not repeated at every start.
    if (fresh && liteActive) {
      win?.webContents.send('launch:progress', { step: 'Blossom Lite wird aufgefrischt...', percent: 1 })
      await refreshLite({ store, instances, modrinth }, launchId, app.getVersion())
    }
    const perfKey = perfPackKey(String(opts.instanceId), liteActive)
    if (fresh && opts.injectCrystal && typeof opts.version === 'string' && performancePackFits(opts.version) && opts.instanceId
        && store.get('autoPerformancePack') !== false && !store.get(perfKey)) {
      win?.webContents.send('launch:progress', { step: liteActive ? 'Performance-Mods für Blossom Lite werden installiert...' : 'Performance-Mods werden installiert...', percent: 2 })
      try {
        const result = await modrinth.installPerformancePack(opts.instanceId, opts.version)
        if (result.failed.length === 0) store.set(perfKey, true)
      } catch (err) {
        logger.warn('client', 'Performance-Paket beim Start fehlgeschlagen', String(err))
      }
    }

    // The members the pack got later on, once, for an instance that had it before. What the player removed stays removed.
    const laterKey = `perfPackLater.${opts.instanceId}`
    if (fresh && opts.injectCrystal && typeof opts.version === 'string' && opts.instanceId && store.get('autoPerformancePack') !== false
        && store.get(perfKey) && packBatch(store.get(laterKey)) < PACK_BATCH) {
      win?.webContents.send('launch:progress', { step: 'Neue Mods werden installiert...', percent: 2 })
      try {
        const result = await modrinth.installPerformancePack(opts.instanceId, opts.version, undefined, packBatch(store.get(laterKey)))
        if (result.failed.length === 0) store.set(laterKey, PACK_BATCH)
      } catch (err) {
        logger.warn('client', 'Neue Performance-Mods beim Start fehlgeschlagen', String(err))
      }
    }

    // Every start, not only with the pack: old copies come along with imported mods, too.
    if (fresh && launchId && typeof opts.version === 'string') {
      modrinth.fixNoiseMods(launchId)
      await modrinth.fixSodiumForIris(launchId, opts.version)
      await modrinth.fixSodiumExtra(launchId, opts.version)
    }

    // Vulkan or back to OpenGL, after everything that installs mods.
    const vulkanFor = launchId ? instances.get(launchId) : null
    if (vulkanFor && vulkanFor.loader !== 'rust' && typeof opts.version === 'string') {
      const dir = vulkanFor.gameDir || crystalPath('instances', launchId)
      if (fresh) takeGraphicsSwitch(dir) // One left over from an earlier session.
      let vulkan = vulkanFor.vulkan === true
      if (fresh && vulkan && changedInGame(store, launchId, opts.version, dir)) vulkan = false
      if (fresh && vulkan) win?.webContents.send('launch:progress', { step: 'Vulkan wird vorbereitet...', percent: 2 })
      try {
        const problem = fresh ? await applyVulkan(store, modrinth, launchId, opts.version, dir, vulkan) : null
        if (problem) {
          logger.warn('client', 'Start ohne Vulkan', problem)
          win?.webContents.send('launch:progress', { step: `Start mit OpenGL. ${problem}`, percent: 3 })
          vulkan = false
        }
      } catch (err) {
        logger.warn('client', 'Vulkan konnte nicht umgestellt werden', String(err))
      }
      if (vulkan !== (vulkanFor.vulkan === true)) instances.update(launchId, { vulkan })
      // The button in the game's video settings (GraphicsApi.java) only shows with this.
      if (opts.injectCrystal && vulkanFor.loader === 'fabric') opts.extraJvmArgs = [...(opts.extraJvmArgs ?? []), `-Dblossom.graphics=${vulkan ? 'vulkan' : 'opengl'}`]
    }

    // The accounts the in-game menu may offer: names only, never a login.
    const accountDir = launchId ? instances.get(launchId)?.gameDir || crystalPath('instances', launchId) : ''
    if (accountDir && profile) offerAccounts(accountDir, auth.listAccounts(), profile.uuid)

    // Another account in the running game, without a restart. The launcher follows: same account, rank and friends.
    let closeGate = () => {}
    if (accountDir && profile && opts.injectCrystal) {
      const opened = await gate.open(async uuid => {
        const next = await auth.ensureFreshProfile(uuid)
        if (next.profile && !next.error) setImmediate(async () => {
          try {
            if (instances.get(launchId)?.accountUuid) instances.update(launchId, { accountUuid: uuid })
            else await auth.switchAccount(uuid)
            syncProfile()
            social.restart()
            if (win && !win.isDestroyed()) win.webContents.reload()
          } catch (err) { logger.warn('launcher', 'Der Launcher ist dem Kontowechsel nicht gefolgt', String(err)) }
        })
        return next
      }).catch(err => { logger.warn('launcher', 'Kontowechsel im Spiel ist diesmal nicht möglich', String(err)); return null })
      if (opened) { opts.env = opened.env; closeGate = opened.close }
    }

    // V-Sync and the FPS limit off, and for Lite the picture settings that cost frames.
    if (fresh && launchId && opts.injectCrystal) {
      try { prepareOptions(store, launchId, instances.get(launchId)?.gameDir || crystalPath('instances', launchId), liteActive) }
      catch (err) { logger.warn('client', 'options.txt konnte nicht angepasst werden', String(err)) }
    }

    const rustInstance = instances.get(launchId)
    if (fresh && rustInstance?.loader === 'rust') {
      // Before the sharing, so what these steps change isn't taken for a change by the player.
      const dir = rustInstance.gameDir || crystalPath('instances', launchId)
      try {
        prepareRust(store, launchId, dir)
        rustFast(store, launchId, dir, 'options.txt', rustInstance.maxFps === true)
      } catch (err) { logger.warn('client', 'Max FPS konnte nicht umgestellt werden', String(err)) }
    }

    // The same settings in every instance, unless switched off. Folders of other launchers are left alone.
    if (fresh && launchId && !isBedrock && store.get('sharedSettings') !== false) {
      try {
        shareSettings(crystalRoot(), instances.list().filter(i => !i.imported && i.loader !== 'bedrock').map(i => ({
          id: i.id, version: i.version, loader: i.loader, gameDir: i.gameDir || crystalPath('instances', i.id),
          blossom: i.useCrystalClient, lite: i.id === launchId ? liteActive : i.lite === true, fast: i.maxFps === true,
        })), launchId)
      } catch (err) { logger.warn('client', 'Einstellungen konnten nicht abgeglichen werden', String(err)) }
    }

    const instanceName = instances.get(opts.instanceId)?.name || 'Minecraft'

    // Minimised windows are throttled by Chromium, which leaves more CPU/GPU for
    // the game. Only a window we minimised gets brought back afterwards.
    let minimizedByLaunch = false
    let playStartedAt = 0
    let sessionUsage: ReturnType<RunningGames['sessionUsage']> = null
    const game = isBedrock ? bedrock : instances.get(launchId)?.loader === 'rust' ? rust : minecraft
    return game.launch({ ...opts, copy, profile, maxFps: rustInstance?.maxFps, serverProtocol: rustInstance?.serverProtocol }, async (event, data) => {
      if (event === 'launch:started') {
        playStartedAt = Date.now()
        starting.delete(launchId)
        stats.begin({
          copy, start: playStartedAt, version: String(opts.version ?? '?'), instanceId: String(opts.instanceId ?? ''), instanceName: instances.get(opts.instanceId)?.name ?? '',
          crystal: !!opts.injectCrystal, dir: instances.get(opts.instanceId)?.gameDir || crystalPath('instances', String(opts.instanceId ?? '')),
        })
        const isRust = game === rust, dir = instances.get(launchId)?.gameDir || crystalPath('instances', launchId)
        void discord.playing(isBedrock ? 'Minecraft Bedrock' : isRust ? 'Blossom Rust' : `Minecraft ${opts.version}${liteActive ? ' Lite Edition' : ''}`, isRust ? path.join(dir, copy > 1 ? `blossom-rust-${copy}.log` : 'blossom-rust.log') : launchLog(dir, copy))
        const pid = (data as { pid?: number })?.pid
        // With the launcher minimised, Windows would open the game behind everything.
        if (pid) bringGameToFront(pid)
        if (launchId && pid && (profile || isBedrock)) {
          running.add({
            key,
            instanceId: launchId,
            instanceName,
            version: String(opts.version ?? '?'),
            username: profile?.username ?? 'Bedrock',
            accountUuid: profile?.uuid ?? '',
            pid,
            startedAt: playStartedAt,
            maxRamMb: Number(opts.maxRam) || 0,
          })
        }
      }
      if (event === 'launch:exit' || event === 'launch:error') {
        starting.delete(launchId)
        sessionUsage = running.sessionUsage(key)
        running.remove(key)
        closeGate()
        // Another account was picked in the game: the same instance again, on that one.
        const next = accountDir ? takeAccountSwitch(accountDir, auth.listAccounts()) : null
        if (next) {
          if (instances.get(launchId)?.accountUuid) instances.update(launchId, { accountUuid: next.uuid })
          else await auth.switchAccount(next.uuid)
          if (win && !win.isDestroyed()) win.webContents.send('app:quickLaunch', launchId, isValidServerAddress(next.server) ? next.server : undefined)
        }
        // The other graphics API was picked in the game: the same instance again, on that one.
        const graphics = !next && accountDir ? takeGraphicsSwitch(accountDir) : null
        if (graphics) {
          instances.update(launchId, { vulkan: graphics.vulkan })
          logger.info('launcher', `Grafik-API im Spiel gewechselt: ${graphics.vulkan ? 'Vulkan' : 'OpenGL'}`)
          if (win && !win.isDestroyed()) win.webContents.send('app:quickLaunch', launchId, isValidServerAddress(graphics.server) ? graphics.server : undefined)
        }
      }
      if (event === 'launch:started' && win && store.get('minimizeOnLaunch') === true && !win.isMinimized()) {
        win.minimize()
        minimizedByLaunch = true
      }
      // Back to the idle line once the game is gone, however it ended.
      if (event === 'launch:exit' || event === 'launch:error') {
        // Playtime statistics: only sessions that actually started count.
        if (playStartedAt > 0) {
          try {
            stats.finish(key, Date.now(), sessionUsage)
          } catch (err) {
            logger.warn('launcher', 'Spielzeit konnte nicht gespeichert werden', String(err))
          }
          playStartedAt = 0
        }
        // Crash reports copy the command line, login token included: take it out.
        const exitedDir = instances.get(opts.instanceId)?.gameDir || crystalPath('instances', String(opts.instanceId ?? ''))
        setTimeout(() => {
          // Another copy still writes its log in there; the last one to end tidies up.
          if (running.isInstanceRunning(String(opts.instanceId ?? '')) || starting.has(String(opts.instanceId ?? ''))) return
          try { scrubGameDir(exitedDir) } catch { /* next start */ }
          applyPending(exitedDir)
          // Nothing else may be playing: copying would make it stutter.
          if (running.list().length === 0 && starting.size === 0) void renewCopies(crystalRoot(), exitedDir, startFiles(crystalRoot(), exitedDir))
        }, 1500)
        // Another game may still run; the status only goes idle with the last one.
        if (running.list().length === 0) discord.idle()
        // After a crash this also puts the auto-fix panel in front of the user.
        if (minimizedByLaunch && win && !win.isDestroyed() && win.isMinimized()) win.restore()
        minimizedByLaunch = false
      }
      // The instance goes along, so the page can tell which of several games an event is about.
      if (win && !win.isDestroyed()) win.webContents.send(event, data, launchId)
    }).finally(() => starting.delete(launchId))
  })
  ipcMain.handle('minecraft:selectDir', async () => {
    const result = await dialog.showOpenDialog({ properties: ['openDirectory'] })
    return result.canceled ? null : result.filePaths[0]
  })

  // Bedrock: the version and servers it has, its folder, and a pack or world handed to it.
  ipcMain.handle('bedrock:info', () => bedrock.info())
  ipcMain.handle('bedrock:openFolder', () => shell.openPath(bedrock.folder()))
  ipcMain.handle('bedrock:addFile', async () => {
    const picked = await dialog.showOpenDialog({ properties: ['openFile'], filters: [{ name: 'Bedrock-Packs und Welten', extensions: ['mcpack', 'mcaddon', 'mcworld', 'mctemplate'] }] })
    if (!picked.canceled && picked.filePaths[0]) await shell.openPath(picked.filePaths[0])
  })
  ipcMain.handle('bedrock:packs', () => bedrock.packs())
  ipcMain.handle('bedrock:removePack', (_e, id: string) => bedrock.removePack(String(id)))
  // The search opens in the browser. What is downloaded there shows up in the launcher, and the
  // page only gets a number for it: it can install what arrived, not any file it names.
  const arrived: string[] = []
  let stopWatching = () => {}
  ipcMain.handle('bedrock:search', (e, site: string, query: string) => {
    const url = searchUrl(String(site), String(query))
    if (!url) return
    stopWatching()
    stopWatching = watchDownloads(app.getPath('downloads'), file => {
      const id = arrived.push(file) - 1
      if (!e.sender.isDestroyed()) e.sender.send('bedrock:arrived', { id, name: path.basename(file) })
    })
    return shell.openExternal(url)
  })
  ipcMain.handle('bedrock:install', async (_e, id: number) => {
    const file = arrived[Number(id)]
    return file ? !(await shell.openPath(file)) : false
  })

  // Instances
  ipcMain.handle('instances:list', () => instances.list())
  ipcMain.handle('instances:create', (_e, data) => instances.create(data))
  // Changing between Blossom, Lite and Vanilla; the page shows the percent (LiteSwitch.tsx).
  ipcMain.handle('instances:switchMode', async (e, rawId: string, mode: StartMode) => {
    const id = String(rawId)
    if (!['nexora', 'lite', 'vanilla'].includes(mode)) return { ok: false, message: 'Unbekannter Modus.' }
    if (mode === 'lite' && !PRERELEASE_RANKS.includes(auth.getRank())) return { ok: false, message: 'Blossom Lite gibt es mit Blossom+.' }
    if (running.isInstanceRunning(id) || starting.has(id)) return { ok: false, message: 'Schließ das Spiel erst, die Instanz läuft gerade.' }
    starting.add(id)
    try {
      const { missing } = await switchMode({ store, instances, minecraft, modrinth }, id, mode,
        (step, percent) => { if (!e.sender.isDestroyed()) e.sender.send('mode:progress', { step, percent }) })
      return { ok: true, message: missing.length ? `Diese Mods fehlen noch und kommen beim nächsten Start: ${missing.join(', ')}` : '' }
    } catch (err) {
      logger.warn('launcher', 'Wechsel des Startmodus fehlgeschlagen', String(err))
      return { ok: false, message: err instanceof Error ? err.message : 'Der Wechsel ging nicht.' }
    } finally { starting.delete(id) }
  })
  ipcMain.handle('instances:update', (_e, id: string, patch) => instances.update(id, patch))
  ipcMain.handle('instances:import', (_e, version: string) => instances.importFromDisk(version))
  ipcMain.handle('instances:delete', (_e, id: string) => instances.delete(id))
  // Not while it runs: worlds copied mid-save could be half old, half new.
  ipcMain.handle('instances:duplicate', async (_e, rawId: string) => {
    const id = String(rawId)
    if (running.isInstanceRunning(id) || starting.has(id)) return { ok: false, message: 'Schließ das Spiel erst, die Instanz läuft gerade.' }
    // Nor does it start meanwhile.
    starting.add(id)
    try {
      const copy = await instances.duplicate(id)
      return copy ? { ok: true, name: copy.name } : { ok: false, message: 'Das Kopieren ging nicht. Ist die Festplatte voll?' }
    } finally { starting.delete(id) }
  })
  // A desktop icon that starts the instance straight away (Windows).
  ipcMain.handle('instances:createShortcut', (_e, id: string) => {
    const instance = instances.get(String(id))
    if (!instance) return { ok: false, message: 'Instanz nicht gefunden.' }
    if (process.platform !== 'win32') return { ok: false, message: 'Verknüpfungen gibt es bisher nur unter Windows.' }
    const name = instance.name.replace(/[<>:"/\\|?*\x00-\x1f]/g, '').trim() || 'Minecraft'
    const file = path.join(app.getPath('desktop'), `${name} (Blossom).lnk`)
    // A development run is electron.exe with the app folder as its first argument.
    const args = [...(app.isPackaged ? [] : [`"${app.getAppPath()}"`]), `--launch-instance=${instance.id}`].join(' ')
    const ok = shell.writeShortcutLink(file, 'create', {
      target: process.execPath,
      args,
      description: t(`Startet ${instance.name} mit Blossom`),
      icon: process.execPath,
      iconIndex: 0,
    })
    return ok ? { ok: true, message: `"${name} (Blossom)" liegt jetzt auf dem Desktop.` } : { ok: false, message: 'Die Verknüpfung ließ sich nicht anlegen.' }
  })
  ipcMain.handle('trash:open', () => {
    const dir = crystalPath('trash')
    fs.mkdirSync(dir, { recursive: true })
    return shell.openPath(dir)
  })


  // Friends and chat on the Blossom server: the page reads the snapshot and
  // sends requests; everything the server says arrives as "social:event".
  ipcMain.handle('social:snapshot', () => social.snapshot())
  ipcMain.handle('social:send', (_e, message: Record<string, unknown>) => social.send(message))
  ipcMain.handle('social:reconnect', () => social.restart())

  // Profiles. Play time and the favourite version are filled in here, from this PC's own statistics;
  // nothing is sent before the player has saved a profile for the first time.
  const withStats = (p: any, before?: any) => {
    const all = stats.totals(), most = stats.summary().byVersion[0]?.name
    return {
      ...p,
      version: p.ownVersion ? p.version : most ?? before?.version ?? p.version ?? null,
      // Another PC may have more: the higher number stays.
      playtimeMs: Math.max(all.playtimeMs, Number(before?.playtimeMs) || 0), sessions: Math.max(all.sessions, Number(before?.sessions) || 0),
    }
  }
  const pushProfile = async () => {
    const own: any = await social.ask({ t: 'profile-get' })
    if (!own.ok || !own.profile) return own
    const next = withStats(own.profile, own.profile)
    if (next.version === own.profile.version && (!next.showTime || next.playtimeMs - own.profile.playtimeMs < 60000)) return own
    const saved: any = await social.ask({ t: 'profile-set', profile: next })
    return saved.ok ? { ...own, profile: saved.profile } : own
  }
  const linkDiscord = async (on: boolean) => {
    if (!on) return social.ask({ t: 'profile-discord', pass: null })
    const pass = await early.cardPass()
    return pass ? social.ask({ t: 'profile-discord', pass }) : { ok: false, error: 'Dafür brauchst du die Discord-Anmeldung von Early Access.' }
  }
  // A linked Discord profile is read anew once per start, so a new picture there shows up here too.
  let discordFresh = false
  social.onOnline = () => {
    pushProfile().then(async (own: any) => {
      if (discordFresh || !own?.profile?.discord) return
      discordFresh = ((await linkDiscord(true)) as any).ok === true
    }).catch(() => {})
  }
  ipcMain.handle('profile:discord', (_e, on: unknown) => linkDiscord(on === true))
  ipcMain.handle('profile:own', () => pushProfile())
  ipcMain.handle('profile:of', (_e, name: unknown) => social.ask({ t: 'profile-get', name: String(name ?? '') }))
  ipcMain.handle('profile:save', async (_e, profile: any) => {
    const before: any = await social.ask({ t: 'profile-get' })
    return before.ok ? social.ask({ t: 'profile-set', profile: withStats(profile ?? {}, before.profile) }) : before
  })
  // The card of someone who already has a profile; without one nothing is made public on its own.
  ipcMain.handle('profile:card', async (_e, card: unknown) => {
    const own: any = await social.ask({ t: 'profile-get' })
    return own.ok && own.profile ? social.ask({ t: 'profile-set', profile: withStats({ ...own.profile, card }, own.profile) }) : own
  })
  ipcMain.handle('profile:clear', (_e, uuid: unknown) => social.ask({ t: 'profile-clear', uuid: String(uuid ?? '') }))
  ipcMain.handle('profile:open', (_e, kind: unknown, name: unknown) => {
    const address = profileAddress(kind, name)
    if (address) shell.openExternal(address)
    return !!address
  })

  // Friends — local list, verified against Mojang so typos don't stick
  ipcMain.handle('friends:list', () => friends.list())
  ipcMain.handle('friends:add', (_e, username: string) => friends.add(username))
  ipcMain.handle('friends:remove', (_e, id: string) => friends.remove(id))
  // Which friends are playing with Blossom right now, asked from the Blossom
  // server; empty while no server is set or it can't be reached.
  ipcMain.handle('friends:presence', async () => {
    const address = crystalServerAddress(store)
    const list = friends.list().filter(f => f.uuid)
    if (!address || list.length === 0) return { available: !!address, online: [] }
    const dashed = (id: string) => id.includes('-') ? id.toLowerCase()
      : `${id.slice(0, 8)}-${id.slice(8, 12)}-${id.slice(12, 16)}-${id.slice(16, 20)}-${id.slice(20)}`.toLowerCase()
    const byUuid = new Map(list.map(f => [dashed(f.uuid!), f.id]))
    const url = address.replace(/^ws/, 'http').replace(/\/+$/, '') + '/presence?u=' + [...byUuid.keys()].join(',')
    try {
      const res = await fetch(url, { signal: AbortSignal.timeout(4000) })
      const data = await res.json() as { online?: string[] }
      return { available: true, online: (data.online ?? []).map(u => byUuid.get(u.toLowerCase())).filter(Boolean) }
    } catch {
      return { available: false, online: [] }
    }
  })

  // Instance content (mods / resourcepacks / shaderpacks) — read straight off disk
  ipcMain.handle('content:list', (_e, instanceId: string, type: ContentType) => content.list(instanceId, type))
  ipcMain.handle('content:modMeta', (_e, instanceId: string) => modMetaIn(content.contentDir(instanceId, 'mod')))
  ipcMain.handle('content:installFromDisk', (_e, instanceId: string, type: ContentType) => content.installFromDisk(instanceId, type))
  ipcMain.handle('content:remove', (_e, instanceId: string, type: ContentType, fileName: string) => content.remove(instanceId, type, fileName))
  ipcMain.handle('modProfiles:list', (_e, instanceId: string) => content.listProfiles(instanceId))
  ipcMain.handle('modProfiles:save', (_e, instanceId: string, name: string) => content.saveProfile(instanceId, name))
  ipcMain.handle('modProfiles:apply', (_e, instanceId: string, name: string) => content.applyProfile(instanceId, name))
  ipcMain.handle('modProfiles:delete', (_e, instanceId: string, name: string) => content.deleteProfile(instanceId, name))
  ipcMain.handle('content:toggle', (_e, instanceId: string, type: ContentType, fileName: string) => content.toggle(instanceId, type, fileName))
  ipcMain.handle('content:openFolder', (_e, instanceId: string, type: ContentType) => {
    const dir = content.contentDir(instanceId, type)
    require('fs').mkdirSync(dir, { recursive: true })
    shell.openPath(dir)
  })

  // Modrinth (search + one-click install into the right instance folder)
  ipcMain.handle('modrinth:search', (_e, query: string, gameVersion: string, loader: string, type: ContentType, offset?: number) =>
    modrinth.search(query, gameVersion, loader, type, offset))
  ipcMain.handle('modrinth:getVersions', (_e, projectId: string, gameVersion: string, loader: string, type: ContentType) =>
    modrinth.getVersions(projectId, gameVersion, loader, type))
  ipcMain.handle('modrinth:install', (_e, instanceId: string, projectId: string, gameVersion: string, loader: string, type: ContentType, versionId?: string) =>
    modrinth.install(instanceId, projectId, gameVersion, loader, type, versionId))

  // CurseForge: search and install through our server, and its website for everything that only works there.
  const curse = new CurseForge(store, content)
  ipcMain.handle('curse:search', (_e, instanceId: string, query: string, version: string, loader: string, type: string, offset?: number) =>
    isCurseType(type) ? curse.search(String(instanceId), String(query), String(version), String(loader), type, Number(offset) || 0) : null)
  ipcMain.handle('curse:versions', (_e, id: string, version: string, loader: string, type: string) =>
    isCurseType(type) ? curse.versions(String(id), String(version), String(loader), type) : [])
  ipcMain.handle('curse:install', (_e, instanceId: string, id: string, version: string, loader: string, type: string, fileId?: string) =>
    isCurseType(type) ? curse.install(String(instanceId), String(id), String(version), String(loader), type, fileId) : { success: false })
  // As with Bedrock's packs: what is downloaded in the browser shows up here, and the page only gets a number for it.
  const loaded: { file: string; instanceId: string; type: ContentType }[] = []
  let stopCurse = () => {}
  ipcMain.handle('curse:web', (e, instanceId: string, type: string, query: string, project?: string) => {
    if (!isCurseType(type) || !instances.get(String(instanceId))) return
    const url = project ? curseProjectUrl(project) : curseSearchUrl(type, String(query), String(instances.get(String(instanceId))!.version))
    if (!url) return
    stopCurse()
    stopCurse = watchDownloads(app.getPath('downloads'), file => {
      const id = loaded.push({ file, instanceId: String(instanceId), type }) - 1
      if (!e.sender.isDestroyed()) e.sender.send('curse:arrived', { id, name: path.basename(file), instanceId, type })
    }, 1500, 30 * 60_000, type === 'mod' ? /\.jar$/i : /\.zip$/i)
    return shell.openExternal(url)
  })
  ipcMain.handle('curse:take', (_e, id: number) => {
    const got = loaded[Number(id)]
    return got ? content.addFile(got.instanceId, got.type, got.file) : false
  })

  // Version switching for files that are already installed.
  ipcMain.handle('modrinth:identifyFile', (_e, instanceId: string, type: ContentType, fileName: string) =>
    modrinth.identifyFile(instanceId, type, fileName))
  ipcMain.handle('perfpack:status', (_e, instanceId: string) => modrinth.performancePackStatus(instanceId, instances.get(instanceId)?.version))
  ipcMain.handle('perfpack:install', (_e, instanceId: string) => modrinth.installPerformancePack(instanceId, instances.get(instanceId)?.version ?? '1.21.11'))
  ipcMain.handle('modrinth:checkModUpdates', (_e, instanceId: string) => {
    const instance = instances.get(String(instanceId))
    if (!instance || instance.loader === 'vanilla') return []
    return modrinth.checkModUpdates(instance.id, instance.version, instance.loader || 'fabric')
  })
  ipcMain.handle('modrinth:updateMods', async (_e, instanceId: string, updates: { fileName: string; versionId: string }[]) => {
    const id = String(instanceId)
    const later = running.isInstanceRunning(id)
    let updated = 0
    const failed: string[] = []
    for (const u of Array.isArray(updates) ? updates.slice(0, 500) : []) {
      const result = await modrinth.switchVersion(id, 'mod', String(u.fileName), String(u.versionId))
      if (result.success) updated++
      else failed.push(String(u.fileName))
    }
    return { updated, failed, later }
  })
  ipcMain.handle('modrinth:identifyFolder', (_e, instanceId: string, type: ContentType) =>
    modrinth.identifyFolder(instanceId, type))
  ipcMain.handle('modrinth:switchVersion', (_e, instanceId: string, type: ContentType, fileName: string, versionId: string) =>
    modrinth.switchVersion(instanceId, type, fileName, versionId))

  // Modpack presets for Create Instance — browse finished Modrinth modpacks and install one wholesale.
  ipcMain.handle('modrinth:searchModpacks', (_e, query: string, gameVersion?: string) =>
    modrinth.searchModpacks(query, gameVersion))
  ipcMain.handle('modrinth:getModpackVersions', (_e, projectId: string, gameVersion: string) =>
    modrinth.getModpackVersions(projectId, gameVersion))
  ipcMain.handle('modrinth:installModpack', (_e, instanceId: string, projectId: string, versionId?: string) =>
    modrinth.installModpack(instanceId, projectId, versionId))
  ipcMain.handle('modrinth:pickAndInstallModpackFile', async (_e, data) => {
    const win = BrowserWindow.getFocusedWindow()
    const result = await dialog.showOpenDialog(win!, {
      title: '.mrpack-Datei auswählen',
      filters: [{ name: 'Modrinth Modpack', extensions: ['mrpack'] }],
      properties: ['openFile'],
    })
    if (result.canceled || result.filePaths.length === 0) return null
    // The instance is only made once the file is known to be a pack: its name and version come from it.
    const file = result.filePaths[0]
    const pack = modrinth.readMrpack(file)
    if (pack.error) return { success: false, error: pack.error }
    const version = pack.version || data.version
    const instance = instances.create({
      ...data, version, name: String(data.name || pack.name || path.basename(file, '.mrpack')).trim() || 'Modpack',
      useCrystalClient: !!data.useCrystalClient && minecraft.hasCrystalFor(version),
    })
    return { ...await modrinth.installModpackFromFile(instance.id, file), instance: instances.get(instance.id) }
  })

  // Instances passed on with a code
  const shares = new ShareService(store, instances, modrinth)
  ipcMain.handle('share:create', (_e, id: string) => shares.create(String(id)))
  ipcMain.handle('share:look', (_e, code: string) => shares.look(String(code)))
  ipcMain.handle('share:install', (e, code: string, name: string) => shares.install(String(code), String(name),
    (done, total) => { if (!e.sender.isDestroyed()) e.sender.send('share:progress', { done, total }) }))

  ipcMain.handle('modrinth:exportModpack', async (e, instanceId: string) => {
    const inst = instances.get(String(instanceId))
    const win = BrowserWindow.fromWebContents(e.sender)
    if (!inst || !win) return { ok: false, message: 'Instanz nicht gefunden.' }
    const safe = inst.name.replace(/[<>:"/\\|?*\x00-\x1f]/g, '').slice(0, 60) || 'Instanz'
    const { canceled, filePath } = await dialog.showSaveDialog(win, {
      title: 'Instanz als .mrpack speichern',
      defaultPath: path.join(app.getPath('downloads'), `${safe}.mrpack`),
      filters: [{ name: 'Modrinth Modpack', extensions: ['mrpack'] }],
    })
    if (canceled || !filePath) return { ok: false, message: '' }
    try {
      return await modrinth.exportModpack(inst.id, filePath)
    } catch (err) {
      logger.error('client', 'Instanz-Export fehlgeschlagen', err)
      return { ok: false, message: err instanceof Error ? err.message : 'Der Export ist fehlgeschlagen.' }
    }
  })

  // External clients (Lunar/Badlion/custom jars or launchers)
  ipcMain.handle('externalClients:list', () => externalClients.list())
  ipcMain.handle('externalClients:add', () => externalClients.addViaFilePicker())
  ipcMain.handle('externalClients:remove', (_e, id: string) => externalClients.remove(id))
  ipcMain.handle('externalClients:rename', (_e, id: string, name: string) => externalClients.rename(id, name))
  ipcMain.handle('externalClients:launch', (_e, id: string) => externalClients.launch(id))

  // Skin preview (Mojang lookup happens in main to dodge CORS/CSP)
  ipcMain.handle('skin:fetch', (_e, username: string) => skins.fetchSkin(username))
  const gallery = new SkinGallery(store, auth)
  ipcMain.handle('skins:list', () => gallery.list())
  ipcMain.handle('skins:addFiles', () => gallery.addFiles())
  ipcMain.handle('skins:save', (_e, name: string, dataUrl: string, slim: boolean) => gallery.add(name, String(dataUrl), slim))
  ipcMain.handle('skins:update', (_e, id: string, change: { name?: string; slim?: boolean }) => gallery.update(id, change))
  ipcMain.handle('skins:remove', (_e, id: string) => gallery.remove(id))
  ipcMain.handle('skins:wear', async (_e, id: string) => {
    const r = await gallery.wear(id)
    if (r.username) skins.forget(r.username)
    return r
  })

  // Equipped cosmetics loadout (cape + headband + aura + wings)
  // Pets (pt-…) and wings (wg-…) from before 2.0 become the new one of the same kind, or none.
  const NEW_WINGS: Record<string, string> = {
    angel: 'seraph', raven: 'seraph', dusk: 'seraph', dragon: 'dragon', dragonwing: 'dragon', nightbat: 'dragon', phoenix: 'phoenix', phoenix2: 'phoenix',
    monarch: 'butterfly', sakura: 'butterfly', moth: 'butterfly', fae: 'fairy', fairy: 'fairy', frost: 'prism', ice: 'prism', crystal: 'prism', mecha: 'mecha',
  }
  ipcMain.handle('cosmetics:getLoadout', () => {
    const l = store.get('cosmetics.loadout', { cape: null, headband: null, aura: null, wings: null }) as Record<string, unknown>
    const next = { ...l }
    if (typeof l.pet === 'string' && l.pet.startsWith('pt-')) {
      const old = l.pet.slice(3).replace('blackcat', 'cat')
      next.pet = ['cat', 'fox', 'bee', 'dragon', 'axolotl'].includes(old) ? `md-pet-${old}` : null
    }
    if (typeof l.wings === 'string' && l.wings.startsWith('wg-')) {
      const kind = NEW_WINGS[l.wings.slice(3)]
      next.wings = kind ? `md-${kind}-wings` : null
    }
    if (next.pet !== l.pet || next.wings !== l.wings) store.set('cosmetics.loadout', next)
    return next
  })
  ipcMain.handle('cosmetics:setLoadout', (_e, loadout: unknown) => store.set('cosmetics.loadout', loadout))

  // Cosmetics / capes
  registerCommunityCapes(social)
  ipcMain.handle('capes:listCustom', () => capes.listCustom())
  ipcMain.handle('capes:upload', () => capes.upload())
  ipcMain.handle('capes:remove', (_e, id: string) => capes.remove(id))
  ipcMain.handle('capes:rename', (_e, id: string, name: unknown) => capes.rename(id, name))
  ipcMain.handle('capes:replaceImage', (_e, id: string, dataUrl: string) => capes.replaceImage(id, dataUrl))
  ipcMain.handle('capes:getDataUrl', (_e, id: string) => capes.getCapeDataUrl(id))
  ipcMain.handle('capes:getSelected', () => capes.getSelected())
  ipcMain.handle('capes:setSelected', (_e, id: string) => capes.setSelected(id))

  // Hats, masks, wings… for the in-game client (CosmeticLoadout.java). Only the
  // fields the Java renderer needs, and only content-changing writes, since the
  // client re-reads the file whenever its modification time changes.
  ipcMain.handle('cosmetics:syncLoadout', (_e, items: Record<string, { id?: string; color: string; secondary?: string; variant?: string; plusOnly?: boolean; anchor?: string; boxes?: unknown[]; model?: string; skin?: string; vid?: string } | null>) => {
    const dir = crystalPath('cosmetics')
    fs.mkdirSync(dir, { recursive: true })
    const target = path.join(dir, 'loadout.json')
    const isHex = (v: unknown): v is string => typeof v === 'string' && /^#[0-9a-fA-F]{6}$/.test(v)
    const isModelId = (v: unknown): v is string => typeof v === 'string' && /^[a-z0-9_]{1,40}$/.test(v)
    const num = (v: unknown, limit: number) => typeof v === 'number' && Number.isFinite(v) ? Math.max(-limit, Math.min(limit, v)) : 0
    const clean: Record<string, unknown> = {}
    for (const slot of ['hat', 'bandana', 'mask', 'wings', 'backpack', 'aura', 'pet']) {
      const item = items?.[slot]
      if (!item || !isHex(item.color)) continue
      // Shape boxes, bounded: a few dozen boxes of sane size around the player.
      const boxes = (Array.isArray(item.boxes) ? item.boxes : []).slice(0, 64).flatMap((raw: any) => {
        if (!raw || !isHex(raw.color)) return []
        return [{
          x: num(raw.x, 32), y: num(raw.y, 32), z: num(raw.z, 32),
          w: Math.abs(num(raw.w, 32)), h: Math.abs(num(raw.h, 32)), d: Math.abs(num(raw.d, 32)),
          rz: num(raw.rz, 7), color: raw.color, glow: !!raw.glow,
        }]
      })
      clean[slot] = {
        color: item.color,
        secondary: isHex(item.secondary) ? item.secondary : null,
        variant: typeof item.variant === 'string' ? item.variant : null,
        plusOnly: !!item.plusOnly,
        anchor: ['head', 'body', 'wing', 'pet'].includes(item.anchor as string) ? item.anchor : null,
        boxes,
        // 3D model cosmetics: the model and its colour variant (texture). The
        // boxes above stay as the fallback for older games.
        ...(isModelId(item.model) ? { model: item.model, skin: isModelId(item.skin) ? item.skin : 'default' } : {}),
        ...(typeof item.id === 'string' && /^[a-z0-9-]{1,40}$/.test(item.id) ? { id: item.id } : {}),
        ...(typeof item.vid === 'string' && /^[a-z0-9_-]{1,40}$/.test(item.vid) ? { vid: item.vid } : {}),
      }
    }
    const json = JSON.stringify(clean, null, 2)
    try {
      if (fs.existsSync(target) && fs.readFileSync(target, 'utf8') === json) return true
      fs.writeFileSync(target, json)
      return true
    } catch (err) {
      logger.warn('launcher', 'Cosmetics-Loadout konnte nicht geschrieben werden', String(err))
      return false
    }
  })

  // Everything the in-game Cosmetics menu offers (CosmeticsScreen.java):
  // items resolved to what the game draws, locked flags, capes, outfits.
  ipcMain.handle('cosmetics:syncCatalog', (_e, catalog: unknown) => {
    try {
      const json = JSON.stringify(catalog)
      if (!catalog || typeof catalog !== 'object' || json.length > 8_000_000) return false
      const dir = crystalPath('cosmetics')
      fs.mkdirSync(dir, { recursive: true })
      const target = path.join(dir, 'catalog.json')
      if (fs.existsSync(target) && fs.readFileSync(target, 'utf8') === json) return true
      fs.writeFileSync(target, json)
      return true
    } catch (err) {
      logger.warn('launcher', 'Cosmetics-Katalog konnte nicht geschrieben werden', String(err))
      return false
    }
  })

  // The emotes on the in-game wheel, in order (EmoteWheelScreen.java).
  ipcMain.handle('cosmetics:syncEmoteWheel', (_e, emotes: unknown) => {
    const list = (Array.isArray(emotes) ? emotes : []).filter((v): v is string => typeof v === 'string' && /^[A-Z_]{2,20}$/.test(v)).slice(0, 8)
    const dir = crystalPath('cosmetics')
    fs.mkdirSync(dir, { recursive: true })
    fs.writeFileSync(path.join(dir, 'emote-wheel.json'), JSON.stringify({ emotes: list }))
    return list
  })

  // What was put on in the in-game menu since the launcher last looked: the
  // game writes cosmetics/selection.json, the launcher takes it over into its
  // own loadout, colour variants and outfits. Returns true when anything changed.
  ipcMain.handle('cosmetics:adoptGameSelection', () => {
    const file = crystalPath('cosmetics', 'selection.json')
    try {
      if (!fs.existsSync(file)) return false
      const sel = JSON.parse(fs.readFileSync(file, 'utf8'))
      const savedAt = Number(sel?.savedAt) || 0
      if (savedAt <= (store.get('cosmetics.gameSelectionSeen', 0) as number)) return false
      store.set('cosmetics.gameSelectionSeen', savedAt)
      const idOk = (v: unknown) => v === null || (typeof v === 'string' && v.length <= 80)
      if (sel.loadout && typeof sel.loadout === 'object') {
        const current = (store.get('cosmetics.loadout', {}) as Record<string, unknown>) || {}
        const next: Record<string, unknown> = { ...current }
        for (const slot of ['cape', 'hat', 'bandana', 'mask', 'wings', 'backpack', 'aura', 'pet']) {
          if (slot in sel.loadout && idOk(sel.loadout[slot])) next[slot] = sel.loadout[slot]
        }
        store.set('cosmetics.loadout', next)
      }
      if (sel.variants && typeof sel.variants === 'object') {
        const current = (store.get('cosmeticVariants', {}) as Record<string, string>) || {}
        for (const [k, v] of Object.entries(sel.variants)) if (typeof v === 'string' && k.length <= 40 && v.length <= 40) current[k] = v
        store.set('cosmeticVariants', current)
      }
      if (Array.isArray(sel.outfits)) store.set('cosmeticOutfits', sel.outfits.slice(0, 10))
      if (Array.isArray(sel.favorites)) store.set('cosmeticFavorites', sel.favorites.filter((f: unknown) => typeof f === 'string' && f.length <= 80).slice(0, 500))
      return true
    } catch (err) {
      logger.warn('launcher', 'Auswahl aus dem Spiel nicht lesbar', String(err))
      return false
    }
  })

  // Pushes whichever cape is actually equipped (as a real PNG) to a fixed path
  // the Java client reads — capes.ts's built-in designs only ever exist as
  // canvas data URLs inside the renderer, so this is the one place they
  // become a real file the in-game mod can load.
  ipcMain.handle('cosmetics:syncCape', (_e, dataUrl: string | null, capeId?: string | null) => {
    const dir = crystalPath('cosmetics')
    fs.mkdirSync(dir, { recursive: true })
    writeEquippedCapeId(dir, capeId)
    const target = path.join(dir, 'equipped_cape.png')
    // A still cape: drop the animation description of a previous animated one.
    fs.rmSync(path.join(dir, 'equipped_cape.json'), { force: true })

    if (!dataUrl) {
      fs.rm(target, { force: true }, () => {})
      return true
    }

    // Always re-encode through nativeImage instead of dumping the data URL's
    // bytes straight to disk: an uploaded .jpg would otherwise land as JPEG
    // bytes in a .png file, and the Java client's NativeImage.read() only
    // decodes PNG — the cape then silently never appears. Minecraft also
    // requires a 64x32 cape texture, so anything else is scaled to fit.
    const image = nativeImage.createFromDataURL(dataUrl)
    if (image.isEmpty()) {
      logger.warn('launcher', 'Cape konnte nicht dekodiert werden — Datei nicht geschrieben')
      return false
    }

    // The cape layout is 64x32; HD capes use the same layout at 2x to 16x
    // (up to 1024x512). Minecraft's cape model uses relative texture
    // coordinates, so any of those sizes shows correctly in game.
    const { width, height } = image.getSize()
    const factor = Math.min(16, Math.max(1, 2 ** Math.round(Math.log2(Math.max(1, width / 64)))))
    const targetW = 64 * factor, targetH = 32 * factor
    const normalized = (width === targetW && height === targetH)
      ? image
      : image.resize({ width: targetW, height: targetH, quality: 'best' })

    fs.writeFileSync(target, normalized.toPNG())
    if (width !== targetW || height !== targetH) {
      logger.info('launcher', `Cape von ${width}x${height} auf ${targetW}x${targetH} skaliert`)
    }
    return true
  })

  // Animated cape: a vertical strip of cape textures plus how to play it.
  // The game reads equipped_cape.json to know it is a strip (CosmeticCapeLoader).
  ipcMain.handle('cosmetics:syncCapeAnimation', (_e, dataUrl: string, frames: number, fps: number, capeId?: string | null) => {
    if (typeof dataUrl !== 'string' || !dataUrl.startsWith('data:image/png;base64,')) return false
    const n = Math.floor(Number(frames)), speed = Math.floor(Number(fps))
    if (!(n > 1 && n <= 64 && speed >= 1 && speed <= 30)) return false
    const image = nativeImage.createFromDataURL(dataUrl)
    if (image.isEmpty()) return false
    const { width, height } = image.getSize()
    if (height % n !== 0 || width !== (height / n) * 2 || width > 1024) return false
    const dir = crystalPath('cosmetics')
    fs.mkdirSync(dir, { recursive: true })
    fs.writeFileSync(path.join(dir, 'equipped_cape.png'), image.toPNG())
    fs.writeFileSync(path.join(dir, 'equipped_cape.json'), JSON.stringify({ frames: n, fps: speed }))
    writeEquippedCapeId(dir, capeId)
    return true
  })

  // Pictures of every built-in cape, so the game can show other Blossom
  // players' capes from just an id (PeerCapes.java, capeCache.ts).
  const capeCacheDir = () => crystalPath('cosmetics', 'cape-cache')
  const capeCacheVersion = (count: number) => `${app.getVersion()}:${Math.floor(Number(count)) || 0}`
  ipcMain.handle('cosmetics:syncCapeId', (_e, capeId: string | null) => {
    const dir = crystalPath('cosmetics')
    fs.mkdirSync(dir, { recursive: true })
    writeEquippedCapeId(dir, capeId)
    return true
  })
  ipcMain.handle('cosmetics:capeCacheStatus', (_e, count: number) => {
    let version = ''
    try { version = fs.readFileSync(path.join(capeCacheDir(), '.version'), 'utf8') } catch { /* not filled yet */ }
    return { version, current: capeCacheVersion(count) }
  })
  ipcMain.handle('cosmetics:cacheCape', (_e, id: string, dataUrl: string) => {
    if (typeof id !== 'string' || !/^[a-z]+-[a-z0-9]{1,24}$/.test(id)) return false
    if (typeof dataUrl !== 'string' || !dataUrl.startsWith('data:image/png;base64,')) return false
    const image = nativeImage.createFromDataURL(dataUrl)
    const { width, height } = image.getSize()
    if (image.isEmpty() || width > 1024 || width !== height * 2) return false
    fs.mkdirSync(capeCacheDir(), { recursive: true })
    fs.writeFileSync(path.join(capeCacheDir(), `${id}.png`), image.toPNG())
    return true
  })
  ipcMain.handle('cosmetics:capeCacheDone', (_e, version: string) => {
    if (typeof version !== 'string' || version.length > 64) return false
    fs.writeFileSync(path.join(capeCacheDir(), '.version'), version)
    return true
  })

  // Launcher's own logs (separate from per-instance game logs)
  // Profile card
  ipcMain.handle('stats:summary', () => stats.summary())
  ipcMain.handle('stats:sessionsSince', (_e, since: number) => stats.sessionsSince(Number(since) || 0))

  // Moving over from another client (import/ClientImport.ts).
  const importSource = (s: unknown): ImportSource => IMPORT_SOURCES.find(x => x === s) ?? 'lunar'
  ipcMain.handle('import:detect', () => detectClients())
  ipcMain.handle('version:panorama', async (_e, versionId: string) => (await groveFaces()) ?? panoramaFor(String(versionId)))
  ipcMain.handle('items:pictures', (_e, names: unknown) => itemPictures(Array.isArray(names) ? names.slice(0, 100).map(String) : []))
  ipcMain.handle('import:preview', (_e, source: string, profile: string, instanceId?: string) =>
    previewImport(importSource(source), String(profile), instanceId ? instances.get(instanceId)?.gameDir : undefined))
  ipcMain.handle('import:apply', async (_e, source: string, profile: string, instanceId: string) => {
    const instance = instances.get(instanceId)
    if (!instance) throw new Error('Instanz nicht gefunden')
    // The game writes its config when it closes and would undo the import.
    if (running.isInstanceRunning(instanceId)) throw new Error('Schließ das Spiel dieser Instanz zuerst.')
    const display = screen.getPrimaryDisplay()
    const size = { width: Math.round(display.size.width * display.scaleFactor), height: Math.round(display.size.height * display.scaleFactor) }
    return applyImport(importSource(source), String(profile), instance.gameDir, size)
  })
  ipcMain.handle('stats:get', () => stats.totals())
  ipcMain.handle('profileCard:copy', (_e, dataUrl: string) => {
    if (typeof dataUrl !== 'string' || !dataUrl.startsWith('data:image/png;base64,')) return false
    const image = nativeImage.createFromDataURL(dataUrl)
    if (image.isEmpty()) return false
    require('electron').clipboard.writeImage(image)
    return true
  })
  ipcMain.handle('profileCard:save', async (_e, dataUrl: string) => {
    if (typeof dataUrl !== 'string' || !dataUrl.startsWith('data:image/png;base64,')) return false
    const win = BrowserWindow.getFocusedWindow()
    const result = await dialog.showSaveDialog(win!, {
      title: 'Profil-Karte speichern',
      defaultPath: 'blossom-profil.png',
      filters: [{ name: 'PNG', extensions: ['png'] }],
    })
    if (result.canceled || !result.filePath) return false
    fs.writeFileSync(result.filePath, Buffer.from(dataUrl.split(',')[1], 'base64'))
    return true
  })

  // Favourite servers
  ipcMain.handle('servers:list', () => servers.list())
  ipcMain.handle('servers:add', (_e, name: string, address: string) => servers.add(name, address))
  ipcMain.handle('servers:remove', (_e, id: string) => servers.remove(id))
  ipcMain.handle('servers:ping', (_e, address: string) => servers.ping(address))

  // Screenshots from every instance
  ipcMain.handle('screenshots:list', () => screenshots.list())
  ipcMain.handle('screenshots:thumb', (_e, instanceId: string, fileName: string) => screenshots.thumbnail(instanceId, fileName))
  ipcMain.handle('screenshots:full', (_e, instanceId: string, fileName: string) => screenshots.full(instanceId, fileName))
  ipcMain.handle('screenshots:copy', (_e, instanceId: string, fileName: string) => screenshots.copy(instanceId, fileName))
  ipcMain.handle('screenshots:show', (_e, instanceId: string, fileName: string) => screenshots.showInFolder(instanceId, fileName))
  ipcMain.handle('screenshots:remove', (_e, instanceId: string, fileName: string) => screenshots.remove(instanceId, fileName))

  ipcMain.handle('launcherLog:read', (_e, category: LogCategory) => logger.read(category))
  ipcMain.handle('launcherLog:clear', (_e, category?: LogCategory) => logger.clear(category))
  ipcMain.handle('launcherLog:openFolder', () => {
    require('fs').mkdirSync(logger.logDir(), { recursive: true })
    return shell.openPath(logger.logDir())
  })
  ipcMain.handle('launcherLog:setDebug', (_e, enabled: boolean) => {
    logger.setDebug(enabled)
    store.set('debugMode', enabled)
    logger.info('launcher', `Debug-Modus ${enabled ? 'aktiviert' : 'deaktiviert'}`)
  })
  ipcMain.handle('launcherLog:isDebug', () => logger.isDebug())

  // Reveal a specific instance log/crash file in the file manager
  ipcMain.handle('logs:openFolder', (_e, instanceId: string, kind: 'logs' | 'crash-reports') => {
    const dir = require('path').join(instanceDir(instanceId), kind)
    require('fs').mkdirSync(dir, { recursive: true })
    return shell.openPath(dir)
  })

  // Logs / crash reports
  ipcMain.handle('logs:list', (_e, instanceId: string) => logs.listLogs(instanceId))
  ipcMain.handle('logs:read', (_e, instanceId: string, fileName: string) => logs.readLog(instanceId, fileName))
  ipcMain.handle('crashes:list', (_e, instanceId: string) => logs.listCrashReports(instanceId))
  ipcMain.handle('crashes:read', (_e, instanceId: string, fileName: string) => logs.readCrashReport(instanceId, fileName))
  // Left over from the crash analysis and the server address field, both gone since beta 8.
  store.delete('claude.apiKey')
  store.delete('crystalServer')

  // Updates
  ipcMain.handle('update:check', () => updater.check())
  ipcMain.handle('update:install', async (_e) => {
    const win = BrowserWindow.getFocusedWindow()
    return updater.install((event, data) => win?.webContents.send(event, data))
  })
}
