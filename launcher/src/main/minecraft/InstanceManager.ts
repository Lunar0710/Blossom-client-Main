import Store from 'electron-store'
import { randomUUID } from 'crypto'
import { dialog, BrowserWindow } from 'electron'
import path from 'path'
import { logger } from '../logs/Logger'
import os from 'os'
import fs from 'fs'
import { crystalPath, crystalRoot } from '../paths'
import { copySharedState } from './SharedSettings'

/** The servers Blossom Rust can speak with: 1.20.2 to 26.4.1. */
const SERVER_PROTOCOLS = Array.from({ length: 16 }, (_, i) => 764 + i)

export interface Instance {
  id: string
  name: string
  version: string
  loader: string
  gameDir: string
  createdAt: number
  /** Launch with Blossom's own mod (HUD + modules) or as a plain modded game. */
  useCrystalClient: boolean
  /** Blossom Lite: the FPS-first module set, no cosmetics or server connection (only with useCrystalClient). */
  lite?: boolean
  /** AFK instance: the game draws no world, little RAM, low priority (only with useCrystalClient). */
  afk?: boolean
  /** With afk: no pictures at all while no menu is in use. */
  afkFull?: boolean
  /** Vulkan in place of OpenGL (Vulkan.ts). */
  vulkan?: boolean
  /** Blossom Rust: everything that costs frames turned down (GameOptions.rustFast). */
  maxFps?: boolean
  /** Blossom Rust: the protocol its servers speak, when their answer can't be trusted (RustGame.ts). Unset: asks each server. */
  serverProtocol?: number
  /** The account this instance always starts with; unset means the active one. */
  accountUuid?: string
  /** Set when the folder lives outside ~/.crystal and must not be deleted. */
  imported?: boolean
  /** The tile: "pic:<picture>:<colour>", "letter:<colour>" or an own small picture as a data URL (InstanceTile.tsx). */
  icon?: string
  /** The player's own Java arguments for this instance (a mod that needs a -javaagent, say). */
  jvmArgs?: string[]
}

/**
 * Only what can safely go on the Java command line: options starting with "-",
 * at most 30 of them. Classpath and heap stay Blossom's (RAM is set in the
 * settings; a second -cp would drop the game's own classpath).
 */
export function cleanJvmArgs(input: unknown): string[] {
  if (!Array.isArray(input)) return []
  return input
    .filter((a): a is string => typeof a === 'string')
    .map(a => a.trim())
    .filter(a => a.startsWith('-') && a.length <= 512 && !/[\r\n\0]/.test(a))
    .filter(a => !/^(?:-cp|-classpath|--class-path|-Xmx|-Xms|-XX:MaxHeapSize|-XX:InitialHeapSize)(?:$|[=\d:])/i.test(a))
    .slice(0, 30)
}

const ICON = /^(?:pic:[a-z0-9-]+:\d|letter:\d|data:image\/(?:webp|png);base64,[A-Za-z0-9+/=]+)$/

// A fresh instance starts empty; these are created so the folders exist for
// drag-and-drop and for the content browser to write into.
const CONTENT_FOLDERS = ['mods', 'resourcepacks', 'shaderpacks']
/** What a copied instance leaves behind. */
const NOT_COPIED = new Set(['logs', 'crash-reports', 'backups', 'session.lock'])

export class InstanceManager {
  private store: Store

  constructor(store: Store) {
    this.store = store
  }

  list(): Instance[] {
    return (this.store.get('instances', []) as Instance[]).map(i => ({
      ...i,
      // Older entries predate these fields.
      useCrystalClient: i.useCrystalClient ?? true,
      loader: i.loader ?? 'fabric',
    }))
  }

  /**
   * A copy of an instance under a new name, with everything in it: mods, settings, packs, worlds,
   * screenshots, the Blossom config and what the launcher remembers about it. Only logs, crash
   * reports and the automatic world backups stay behind.
   *
   * It joins the list once it is complete. Started while files were still on their way, it blocked
   * them, the copy failed and was taken away again while somebody was playing in it.
   */
  async duplicate(id: string): Promise<Instance | null> {
    const source = this.get(id)
    if (!source) return null
    const { imported: _i, ...rest } = source
    const copy: Instance = { ...rest, id: randomUUID(), name: this.copyName(source.name), gameDir: '' }
    copy.gameDir = crystalPath('instances', copy.id)
    const from = source.gameDir || crystalPath('instances', id)
    try {
      for (const folder of CONTENT_FOLDERS) fs.mkdirSync(path.join(copy.gameDir, folder), { recursive: true })
      for (const entry of fs.readdirSync(from)) {
        if (NOT_COPIED.has(entry) || /^hs_err_pid\d+\.log$/.test(entry)) continue
        // A folder that lives elsewhere (see FastStart) is copied, not linked to.
        if (!fs.existsSync(path.join(from, entry))) continue
        await fs.promises.cp(fs.realpathSync(path.join(from, entry)), path.join(copy.gameDir, entry), {
          recursive: true,
          // Settings are shared between instances by age: a copy is not a newer change.
          preserveTimestamps: true,
          filter: src => path.basename(src) !== 'session.lock',
        })
      }
      copySharedState(crystalRoot(), id, copy.id)
    } catch (err) {
      // A half copy (disk full, a locked file) is taken away again; it was never in the list.
      logger.warn('launcher', `Kopie von ${source.name} fehlgeschlagen`, String(err))
      await fs.promises.rm(copy.gameDir, { recursive: true, force: true }).catch(() => {})
      return null
    }
    // Everything kept per instance (packs already set up, Lite, Vulkan, the settings from before), so
    // the first start doesn't set the copy up anew. The playtime stays with the original.
    for (const [key, value] of Object.entries(this.store.store as Record<string, unknown>)) {
      if (key === 'stats' || !value || typeof value !== 'object' || Array.isArray(value)) continue
      for (const [of, kept] of Object.entries(value)) if (of.startsWith(id)) this.store.set(`${key}.${copy.id}${of.slice(id.length)}`, kept)
    }
    copy.createdAt = Date.now()
    this.store.set('instances', [...this.list(), copy])
    return copy
  }

  /** "Main (Kopie)", then "Main (Kopie 2)". */
  private copyName(name: string): string {
    const plain = name.replace(/ \(Kopie(?: \d+)?\)$/, ''), taken = new Set(this.list().map(i => i.name))
    for (let n = 1; ; n++) {
      const next = `${plain} (Kopie${n > 1 ? ` ${n}` : ''})`
      if (!taken.has(next)) return next
    }
  }

  get(id: string): Instance | null {
    return this.list().find(i => i.id === id) ?? null
  }

  create(data: Omit<Instance, 'id' | 'createdAt'>): Instance {
    const instance: Instance = {
      id: randomUUID(),
      createdAt: Date.now(),
      ...data,
    }

    const gameDir = crystalPath('instances', instance.id)
    fs.mkdirSync(gameDir, { recursive: true })
    for (const folder of CONTENT_FOLDERS) {
      fs.mkdirSync(path.join(gameDir, folder), { recursive: true })
    }
    instance.gameDir = gameDir

    const instances = this.list()
    instances.push(instance)
    this.store.set('instances', instances)
    return instance
  }

  /**
   * Registers an existing Minecraft folder (MultiMC, Prism, vanilla .minecraft
   * or any manual folder) without copying it — the files stay where they are.
   */
  async importFromDisk(version: string): Promise<Instance | null> {
    const win = BrowserWindow.getFocusedWindow()
    const result = await dialog.showOpenDialog(win!, {
      title: 'Instance-Ordner auswählen (der Ordner, der "mods" enthält)',
      properties: ['openDirectory'],
    })
    if (result.canceled || result.filePaths.length === 0) return null

    let gameDir = result.filePaths[0]

    // MultiMC/Prism keep the actual game files in a ".minecraft" subfolder.
    const nested = path.join(gameDir, '.minecraft')
    if (fs.existsSync(nested) && fs.statSync(nested).isDirectory()) {
      gameDir = nested
    }

    for (const folder of CONTENT_FOLDERS) {
      fs.mkdirSync(path.join(gameDir, folder), { recursive: true })
    }

    const instance: Instance = {
      id: randomUUID(),
      name: path.basename(result.filePaths[0]),
      version,
      loader: 'fabric',
      gameDir,
      createdAt: Date.now(),
      useCrystalClient: false,
      imported: true,
    }

    const instances = this.list()
    instances.push(instance)
    this.store.set('instances', instances)
    return instance
  }

  update(id: string, patch: Partial<Instance>): Instance | null {
    const instances = this.list()
    const index = instances.findIndex(i => i.id === id)
    if (index === -1) return null

    if ('jvmArgs' in patch) patch = { ...patch, jvmArgs: cleanJvmArgs(patch.jvmArgs) }
    if ('maxFps' in patch) patch = { ...patch, maxFps: patch.maxFps === true || undefined }
    if ('serverProtocol' in patch && !SERVER_PROTOCOLS.includes(Number(patch.serverProtocol))) patch = { ...patch, serverProtocol: undefined }
    if ('name' in patch) patch = { ...patch, name: String(patch.name ?? '').trim().slice(0, 60) || instances[index].name }
    if ('icon' in patch && !(typeof patch.icon === 'string' && patch.icon.length < 100_000 && ICON.test(patch.icon))) patch = { ...patch, icon: undefined }
    instances[index] = { ...instances[index], ...patch, id: instances[index].id }
    this.store.set('instances', instances)
    return instances[index]
  }

  /**
   * Removes an instance from Blossom. Its folder is never destroyed: it holds
   * the player's worlds, and a single mis-click used to rm -rf all of them.
   * The folder is moved into <data root>/trash instead, where it can be
   * restored by hand or cleared deliberately. Imported folders belong to the
   * user and are only unregistered.
   */
  delete(id: string): { movedTo: string | null } {
    const instance = this.get(id)
    let movedTo: string | null = null

    if (instance && !instance.imported && instance.gameDir && fs.existsSync(instance.gameDir)) {
      const safeName = instance.name.replace(/[^\w.-]+/g, '_').slice(0, 40) || 'instanz'
      const stamp = new Date().toISOString().replace(/[:.]/g, '-')
      const target = crystalPath('trash', `${safeName}-${stamp}`)
      fs.mkdirSync(path.dirname(target), { recursive: true })

      try {
        fs.renameSync(instance.gameDir, target)
      } catch (err) {
        // rename can't cross drives (EXDEV) once the data root lives elsewhere;
        // copy first and only remove the original after the copy succeeded.
        if ((err as NodeJS.ErrnoException).code !== 'EXDEV') throw err
        fs.cpSync(instance.gameDir, target, { recursive: true, filter: src => path.basename(src) !== '.fabric' })
        fs.rmSync(instance.gameDir, { recursive: true, force: true })
      }
      movedTo = target
    }

    this.store.set('instances', this.list().filter(i => i.id !== id))
    return { movedTo }
  }
}
