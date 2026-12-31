import { getLanguage, setLanguage, t } from './i18n/lang'
import { translateDialogs } from './i18n/dialogs'
import { app, BrowserWindow, ipcMain, dialog, shell } from 'electron'
import fs from 'fs'
import path from 'path'
import Store from 'electron-store'
import { MinecraftManager } from './minecraft/MinecraftManager'
import { UpdateManager, type UpdateInfo } from './updater/UpdateManager'
import { UpdateGuard } from './updater/UpdateGuard'
import { registerIpcHandlers } from './ipc'
import { applyIcon } from './branding/BrandingManager'
import { logger } from './logs/Logger'
import { crystalRoot, renameOldRoot, setCrystalRoot } from './paths'
import { readAhead } from './minecraft/ReadAhead'

// The settings folder in AppData had the old name too. Renamed before anything in it is opened.
const settingsDir = path.join(app.getPath('appData'), 'Blossom Launcher'), oldSettingsDir = path.join(app.getPath('appData'), 'crystal-launcher')
if (!fs.existsSync(path.join(settingsDir, 'config.json')) && fs.existsSync(oldSettingsDir)) {
  try { if (fs.existsSync(settingsDir)) fs.rmdirSync(settingsDir); fs.renameSync(oldSettingsDir, settingsDir) } catch { /* in use; next start */ }
}
app.setPath('userData', fs.existsSync(path.join(settingsDir, 'config.json')) || !fs.existsSync(oldSettingsDir) ? settingsDir : oldSettingsDir)
const store = new Store()
renameOldRoot(store)
// Applied before anything touches the data folder (logs are written from the first lines below).
setCrystalRoot(store.get('dataRoot') as string | undefined)
const isDev = process.env.NODE_ENV === 'development'

let mainWindow: BrowserWindow | null = null
let splashWindow: BrowserWindow | null = null

function createSplash(): BrowserWindow {
  const splashPath = app.isPackaged
    ? path.join(process.resourcesPath, 'splash.html')
    : path.join(__dirname, '../../src/main/splash.html')

  // Without a title a window is called "crystal-launcher" (the package) until its page is there.
  const win = new BrowserWindow({
    title: 'Blossom Launcher',
    icon: path.join(__dirname, '../../src/renderer/assets/icons/crystal.png'),
    width: 340,
    height: 300,
    frame: false,
    resizable: false,
    transparent: false,
    backgroundColor: '#000000',
    show: true,
    webPreferences: {
      preload: path.join(__dirname, 'splashPreload.js'),
      nodeIntegration: false,
      contextIsolation: true,
      sandbox: true,
    },
  })
  win.loadFile(splashPath, { query: { lang: getLanguage() } })
  return win
}

function setSplashStatus(text: string, percent?: number) {
  if (splashWindow && !splashWindow.isDestroyed() && !splashWindow.webContents.isDestroyed()) splashWindow.webContents.send('splash:status', { text: t(text), percent })
}

const UI_ZOOM = 1

function createMainWindow() {
  mainWindow = new BrowserWindow({
    title: 'Blossom Launcher',
    // The page is drawn at UI_ZOOM, so this
    // window still holds the ~1100px layout the pages were built for.
    width: 1280,
    height: 800,
    minWidth: 1040,
    minHeight: 680,
    // macOS keeps its native traffic lights, inset into our own title bar;
    // Windows and Linux get a frameless window with the custom caption buttons.
    ...(process.platform === 'darwin'
      ? { titleBarStyle: 'hiddenInset' as const, trafficLightPosition: { x: 14, y: 11 } }
      : { frame: false }),
    transparent: false,
    backgroundColor: '#000000',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      nodeIntegration: false,
      contextIsolation: true,
    },
    icon: path.join(__dirname, '../../src/renderer/assets/icons/crystal.png'),
    show: false,
  })

  // The window only ever shows the launcher's own page. A link dropped onto it
  // or a stray window.open would otherwise load a foreign site with the
  // preload bridge (window.crystal) attached.
  mainWindow.webContents.setWindowOpenHandler(() => ({ action: 'deny' }))
  mainWindow.webContents.on('will-navigate', (event, url) => {
    const ownPage = isDev ? url.startsWith('http://localhost:5173') : url.startsWith('file://')
    if (!ownPage) event.preventDefault()
  })

  if (isDev) {
    mainWindow.loadURL('http://localhost:5173')
    mainWindow.webContents.openDevTools()
  } else {
    mainWindow.loadFile(path.join(__dirname, '../renderer/index.html'))
  }

  // Set on every load: Electron remembers the smaller zoom older versions used.
  mainWindow.webContents.on('did-finish-load', () => mainWindow?.webContents.setZoomFactor(UI_ZOOM))

  const win = mainWindow
  mainDrawn = new Promise(resolve => win.once('ready-to-show', () => resolve()))

  mainWindow.on('closed', () => {
    mainWindow = null
  })
}

/** Resolved once the main window has drawn its first picture; it loads hidden behind the splash. */
let mainDrawn: Promise<void> = Promise.resolve()

function showMainWindow() {
  // Shown first, so there is no moment without any window of ours.
  if (mainWindow && !mainWindow.isDestroyed()) {
    try { applyIcon(mainWindow) } catch (err) { logger.warn('launcher', 'Branding nicht angewendet', String(err)) }
    mainWindow.show()
    // Made it to a real, rendering window — this build is confirmed good.
    new UpdateGuard(store).confirmStartupSuccess()
  }
  // The splash can already be gone (closed by hand); closing it again would throw.
  if (splashWindow && !splashWindow.isDestroyed()) splashWindow.close()
  splashWindow = null
}

/** So long the start waits for the answer about updates. A later one comes as the banner in the launcher. */
const UPDATE_WAIT_MS = 1500

/** The instance a desktop shortcut asks for: "--launch-instance=<id>". */
function quickLaunchArg(argv: string[]): string | null {
  return validInstanceId(argv.find(a => a.startsWith('--launch-instance='))?.slice('--launch-instance='.length))
}

/** Instance ids are UUIDs; anything else from outside is ignored. */
function validInstanceId(id: unknown): string | null {
  return typeof id === 'string' && /^[\w-]{1,64}$/.test(id) ? id : null
}
let pendingQuickLaunch = quickLaunchArg(process.argv)

// One launcher at a time. A shortcut clicked while it is open hands its
// instance to the open window instead of starting a second launcher.
// The instance also travels as additionalData: Chromium may rewrite the
// command line it hands to the running launcher.
if (!app.requestSingleInstanceLock({ quickLaunch: pendingQuickLaunch })) {
  app.exit(0)
} else {
  app.on('second-instance', (_e, argv, _cwd, data) => {
    const id = validInstanceId((data as { quickLaunch?: unknown } | null)?.quickLaunch) ?? quickLaunchArg(argv)
    logger.info('launcher', 'Zweiter Start: Fenster nach vorne' + (id ? ', Instanz ' + id : ''))
    if (!mainWindow) return
    if (mainWindow.isMinimized()) mainWindow.restore()
    mainWindow.focus()
    if (id) mainWindow.webContents.send('app:quickLaunch', id)
  })
}

// Anything that escapes a handler still ends up on disk instead of vanishing.
process.on('uncaughtException', err => logger.error('launcher', 'Uncaught exception', err))
process.on('unhandledRejection', reason => logger.error('launcher', 'Unhandled rejection', reason))

app.whenReady().then(async () => {
  setLanguage(store.get('language'))
  translateDialogs()
  logger.info('launcher', `Blossom Launcher ${app.getVersion()} gestartet`, {
    electron: process.versions.electron,
    node: process.versions.node,
    platform: process.platform,
    packaged: app.isPackaged,
  })

  // Before anything else: was this build installed by an update that never
  // made it to a working window last time? If so, this run doesn't get to try
  // again — put the last known-good version back instead.
  const updateGuard = new UpdateGuard(store)
  const updateCheck = updateGuard.checkForBrokenUpdate()
  if (updateCheck.broken) {
    dialog.showMessageBoxSync({
      type: 'error',
      title: 'Blossom Update fehlgeschlagen',
      message: `Das Update auf Version ${updateCheck.pendingVersion} konnte nicht gestartet werden.`,
      detail: updateCheck.lastGoodVersion
        ? `Version ${updateCheck.lastGoodVersion} wird jetzt wiederhergestellt. Blossom startet danach neu.`
        : 'Es ist keine vorherige funktionierende Version bekannt. Lade Blossom bitte neu herunter.',
    })
    const rolledBack = await updateGuard.rollback(updateCheck.lastGoodVersion)
    if (rolledBack) {
      app.quit()
      return
    }
    // Rollback itself failed (offline, no repo configured, …) — fall through
    // and let the user use whatever is currently installed rather than
    // leaving them with nothing.
    logger.error('launcher', 'Rollback fehlgeschlagen — Start wird trotzdem versucht')
  }

  const splashShownAt = Date.now()
  splashWindow = createSplash()

  registerIpcHandlers(store)

  setSplashStatus('Suche nach Updates...', 40)

  // The launcher's page loads while the splash is up and the update check runs. When an
  // update is known in time, the splash asks: install now (downloads, installs silently
  // and restarts) or later (the launcher opens and shows the update banner).
  const splashLoaded = new Promise<void>(resolve => splashWindow?.webContents.once('did-finish-load', () => resolve()))
  createMainWindow()
  const updater = new UpdateManager(store)
  const none: UpdateInfo = { available: false, version: app.getVersion() }
  const check = updater.check().catch(() => none)
  const updateInfo = await Promise.race([check, new Promise<UpdateInfo>(resolve => setTimeout(() => resolve(none), UPDATE_WAIT_MS))])
  if (updateInfo.available) await Promise.race([splashLoaded, new Promise(resolve => setTimeout(resolve, 3000))])

  if (updateInfo.available && splashWindow && !splashWindow.isDestroyed()) {
    splashWindow.webContents.send('splash:update', {
      current: app.getVersion(),
      version: updateInfo.version,
      manual: process.platform === 'darwin',
    })
    const choice = await new Promise<string>(resolve => {
      ipcMain.once('splash:choice', (_e, value: string) => resolve(value))
      splashWindow?.once('closed', () => resolve('later'))
    })
    if (choice === 'update') {
      const installed = await updater.install((event, data) => {
        if (event === 'update:progress') {
          const p = data as { step: string; percent: number }
          setSplashStatus(p.percent >= 95 ? 'Update wird installiert...' : `Update wird geladen... ${p.percent}%`, p.percent)
        } else if (event === 'update:error') {
          setSplashStatus(String(data), 100)
        }
      })
      // On success the app is already quitting into the installer.
      if (installed) return
      await new Promise(resolve => setTimeout(resolve, 2500))
    }
  }

  setSplashStatus('Blossom wird gestartet...', 100)
  await mainDrawn
  showMainWindow()
  logger.info('launcher', `Fenster nach ${((Date.now() - splashShownAt) / 1000).toFixed(1)} s da`)
  // The game played last is likely the next one: its files are read before anyone clicks.
  setTimeout(() => void readAhead(crystalRoot()), 4000)

  // A skipped update still shows as the dismissible banner inside the launcher.
  // Sent only once the page has loaded and subscribed: a result that arrived
  // before the renderer was listening used to vanish.
  const rendererReady = new Promise<void>(resolve => {
    const wc = mainWindow?.webContents
    if (!wc || !wc.isLoading()) resolve()
    else wc.once('did-finish-load', () => resolve())
  })
  rendererReady.then(() => {
    if (pendingQuickLaunch) mainWindow?.webContents.send('app:quickLaunch', pendingQuickLaunch)
    pendingQuickLaunch = null
    void check.then(info => { if (info.available) mainWindow?.webContents.send('update:available', info) })
  })

  ipcMain.handle('update:downloadAndRestart', async () => {
    return updater.install((event, data) => mainWindow?.webContents.send(event, data))
  })

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) { createMainWindow(); void mainDrawn.then(showMainWindow) }
  })
})

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit()
})
