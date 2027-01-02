import { execFile } from 'child_process'
import fs from 'fs'
import path from 'path'
import { shell } from 'electron'
import type Store from 'electron-store'
import { logger } from '../logs/Logger'
import { BedrockRest } from './BedrockRest'
import { listPacks, packFolder, type BedrockPack } from './BedrockPacks'

const FAMILY = 'Microsoft.MinecraftUWP_8wekyb3d8bbwe'
const PROCESS = 'Minecraft.Windows.exe'
const DATA = () => path.join(process.env.APPDATA ?? '', 'Minecraft Bedrock')
const sleep = (ms: number) => new Promise(r => setTimeout(r, ms))
const run = (file: string, args: string[]) => new Promise<string>(done => execFile(file, args, { windowsHide: true }, (_err, out) => done(String(out ?? ''))))

type Emit = (event: string, data: unknown) => void
export interface BedrockServer { name: string; address: string }

/** "1.26.7101.0" is how the Store counts 26.71.1, and "1.21.12201.0" was 1.21.122.1. */
export function bedrockVersion(store: string): string | null {
  const m = store.trim().match(/^1\.(\d+)\.(\d+)\./)
  if (!m) return null
  const build = Number(m[2]), minor = Number(m[1])
  return `${minor >= 26 ? '' : '1.'}${minor}.${Math.floor(build / 100)}${build % 100 ? '.' + build % 100 : ''}`
}

/** One line of external_servers.txt: number:name:address:port:time. An IPv6 address is in brackets. */
export function bedrockServer(line: string): BedrockServer | null {
  const m = line.trim().match(/^\d+:(.*?):([a-z0-9.-]+):(\d+):\d+$/i)
  return m && { name: m[1].replace(/§./g, '').trim() || m[2], address: `${m[2]}:${m[3]}` }
}

/** The picture settings that hold frames back: V-Sync off, and 0 is the game's own "unlimited". */
export function unlockFps(options: string): string {
  return options.replace(/^(gfx_vsync|gfx_max_framerate):\d+/gm, '$1:0')
}

/** What AFK mode changes: silent, 30 frames, short view, bright, no extras. */
export const AFK_OPTIONS: Record<string, string> = {
  audio_main: '0', gfx_max_framerate: '30', gfx_viewdistance: '80', gfx_particleviewdistance: '0', gfx_gamma: '1',
  gfx_msaa: '1', gfx_transparentleaves: '0', gfx_smoothlighting: '0', gfx_fancyskies: '0', gfx_viewbobbing: '0',
}

/** Writes the given values into an options.txt and says what stood there before. Unknown keys are not added. */
export function setOptions(options: string, values: Record<string, string>): { text: string; before: Record<string, string> } {
  const before: Record<string, string> = {}
  const text = options.replace(/^([a-z0-9_]+):([^\r\n]*)/gim, (line, key: string, old: string) => {
    if (!Object.prototype.hasOwnProperty.call(values, key)) return line
    before[key] = old
    return `${key}:${values[key]}`
  })
  return { text, before }
}

/**
 * Minecraft Bedrock as the player has it from the Microsoft Store or the Xbox app. It is
 * Microsoft's own program and signs in by itself, so the launcher starts it, sets the frame
 * limit in its options, joins a server through its own links and keeps the play time.
 */
export class BedrockGame {
  private rest = new BedrockRest()
  constructor(private store: Store) {}

  /** 'full' rests on top of what AFK does; true is what older launchers saved. */
  private afkMode(): 'off' | 'afk' | 'full' {
    const saved = this.store.get('bedrockAfk')
    return saved === 'full' ? 'full' : saved ? 'afk' : 'off'
  }

  async info(): Promise<{ version: string | null; servers: BedrockServer[] }> {
    if (process.platform !== 'win32') return { version: null, servers: [] }
    const out = await run('powershell.exe', ['-NoProfile', '-Command', '(Get-AppxPackage Microsoft.MinecraftUWP).Version'])
    const servers = this.files('external_servers.txt').flatMap(f => fs.readFileSync(f, 'utf8').split('\n').map(bedrockServer))
    return { version: bedrockVersion(out), servers: servers.filter((s): s is BedrockServer => !!s) }
  }

  /** The folder with worlds and packs, the player's own one first. */
  folder(): string {
    const options = this.files('options.txt')[0]
    return options ? path.dirname(path.dirname(options)) : DATA()
  }

  packs(): BedrockPack[] { return listPacks(DATA()) }

  /** Into the recycle bin, so a wrong click is no loss. Not while the game has the files open. */
  async removePack(id: string): Promise<{ ok: boolean; message: string }> {
    const dir = packFolder(DATA(), id)
    if (!dir) return { ok: false, message: 'Dieses Pack gibt es nicht mehr.' }
    if (await this.pid()) return { ok: false, message: 'Schließ Bedrock erst, dann kann ich das Pack löschen.' }
    try { await shell.trashItem(dir) } catch (err) {
      logger.warn('client', 'Bedrock: Pack nicht gelöscht', String(err))
      return { ok: false, message: 'Das Pack ließ sich nicht löschen.' }
    }
    return { ok: true, message: '' }
  }

  async launch(opts: { joinServer?: string }, emit: Emit): Promise<boolean> {
    const fail = (text: string) => { emit('launch:error', text); return false }
    if (process.platform !== 'win32') return fail('Minecraft Bedrock gibt es nur für Windows.')
    emit('launch:progress', { step: 'Minecraft Bedrock wird gestartet...', percent: 30 })
    if (!(await this.info()).version) {
      void shell.openExternal('ms-windows-store://pdp/?ProductId=9NBLGGH2JHXJ')
      return fail('Minecraft Bedrock ist auf diesem PC nicht installiert. Ich habe dir die Seite im Microsoft Store geöffnet.')
    }
    let pid = await this.pid()
    const fresh = !pid
    const afk = fresh && this.afkMode() !== 'off'
    if (fresh) {
      this.restoreAfk() // left over when the launcher was closed during an AFK game
      if (afk) this.startAfk()
      else if (this.store.get('bedrockFps') !== false) this.unlock()
    }

    // A link joins the server directly, also when the game is already open.
    const [host, port] = (opts.joinServer ?? '').split(':')
    if (host) await shell.openExternal(`minecraft://connect/?serverUrl=${encodeURIComponent(host)}&serverPort=${Number(port) || 19132}`)
    else await run('explorer.exe', [`shell:AppsFolder\\${FAMILY}!Game`])

    for (let i = 0; !pid && i < 60; i++) { await sleep(1000); pid = await this.pid() }
    if (!pid) return fail('Minecraft Bedrock ist nicht aufgegangen. Öffne es einmal über das Startmenü, dort steht dann, was fehlt.')
    // Below normal, so whatever else runs on the PC goes first.
    if (afk) void run('powershell.exe', ['-NoProfile', '-Command', `(Get-Process -Id ${pid}).PriorityClass = 'BelowNormal'`])
    emit('launch:started', { pid })
    void this.watch(pid, emit)
    return true
  }

  /** Not our child process, so there is no exit event. */
  private async watch(pid: number, emit: Emit): Promise<void> {
    while (await this.pid() === pid) {
      this.rest.follow(pid, this.afkMode() === 'full')
      await sleep(5000)
    }
    this.rest.stop()
    this.restoreAfk()
    emit('launch:exit', { code: 0 })
  }

  private async pid(): Promise<number | null> {
    const m = (await run('tasklist.exe', ['/FI', `IMAGENAME eq ${PROCESS}`, '/FO', 'CSV', '/NH'])).match(/^"[^"]+","(\d+)"/m)
    return m ? Number(m[1]) : null
  }

  private startAfk(): void {
    const backup: Record<string, Record<string, string>> = {}
    for (const file of this.files('options.txt')) {
      try {
        const { text, before } = setOptions(fs.readFileSync(file, 'utf8'), AFK_OPTIONS)
        // The old values are kept first, so a crash in between loses nothing.
        backup[file] = before
        this.store.set('bedrockAfkBackup', backup)
        fs.writeFileSync(file, text)
      } catch (err) { logger.warn('client', 'Bedrock: AFK-Einstellungen nicht gesetzt', String(err)) }
    }
  }

  private restoreAfk(): void {
    const backup = this.store.get('bedrockAfkBackup') as Record<string, Record<string, string>> | undefined
    if (!backup) return
    for (const [file, values] of Object.entries(backup)) {
      try {
        if (fs.existsSync(file)) fs.writeFileSync(file, setOptions(fs.readFileSync(file, 'utf8'), values).text)
      } catch (err) { logger.warn('client', 'Bedrock: alte Einstellungen nicht zurückgesetzt', String(err)); return }
    }
    this.store.delete('bedrockAfkBackup')
  }

  private unlock(): void {
    for (const file of this.files('options.txt')) {
      try {
        const old = fs.readFileSync(file, 'utf8'), now = unlockFps(old)
        if (now !== old) fs.writeFileSync(file, now)
      } catch (err) { logger.warn('client', 'Bedrock: options.txt nicht geändert', String(err)) }
    }
  }

  /** A file of the game from every account on this PC, last used first. */
  private files(name: string): string[] {
    const users = path.join(DATA(), 'Users')
    if (!fs.existsSync(users)) return []
    return fs.readdirSync(users).map(u => path.join(users, u, 'games', 'com.mojang', 'minecraftpe', name)).filter(f => fs.existsSync(f))
      .sort((a, b) => fs.statSync(b).mtimeMs - fs.statSync(a).mtimeMs)
  }
}
