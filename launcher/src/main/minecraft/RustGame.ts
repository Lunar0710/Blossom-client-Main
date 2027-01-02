import crypto from 'crypto'
import fs from 'fs'
import path from 'path'
import { spawn } from 'child_process'
import type Store from 'electron-store'
import { SERVER } from '../auth/EarlyAccess'
import type { AuthProfile } from '../auth/AuthManager'
import { logger } from '../logs/Logger'
import { crystalPath } from '../paths'
import { safeExtract } from '../util/safeExtract'
import { prepareRustModules, rustFast } from './GameOptions'
import type { MinecraftManager } from './MinecraftManager'

/** The program this launcher starts, by its SHA-256: anything else that arrives is thrown away. */
const BUILD = '6a7a1a3311a01c16c9d2b4f2d68199c34253fdbf2f25715a12a2875cfe49fbad'
/** The Minecraft whose files it prepares itself from (research-lock.json). It joins servers from 1.20.2 to 26.4.1 and
 * asks each one for its version first. */
const GAME = '26.4.1'
/** Its version file at Mojang, byte for byte: the address holds the SHA-1 research-lock.json asks for. */
const MANIFEST = 'https://piston-meta.mojang.com/v1/packages/2e78ccd27d8b41f8450ba452a9d47689ee544578/26.4.1.json'

/** Which round of switched-on modules a game folder has had (blossomModules). */
const MODULES = '2'

type Emit = (event: string, data: unknown) => void
interface Start { instanceId: string; maxFps?: boolean; serverProtocol?: number; gameDir?: string; profile?: AuthProfile | null; extraGameArgs?: string[]; copy?: number }

/**
 * Blossom Rust (github.com/Lunar0710/Blossom-client, a fork of Horizon): Minecraft without Java.
 * The first start loads the program from our early access server and Minecraft's files from
 * Mojang, and turns those into the game's own format on this PC. Later starts go straight in.
 */
export class RustGame {
  constructor(private store: Store, private minecraft: MinecraftManager) {}

  async launch(opts: Start, emit: Emit): Promise<boolean> {
    const step = (text: string, percent: number) => emit('launch:progress', { step: text, percent })
    try {
      if (process.platform !== 'win32') throw new Error('Blossom Rust gibt es bisher nur für Windows.')
      if (opts.profile?.type !== 'microsoft') throw new Error('Melde dich mit deinem Microsoft-Konto an, dann startet Blossom Rust.')
      const root = await this.program(step)
      const prepared = crystalPath('rust', 'prepared')
      // Up to beta 6 these had the engine's name. Renamed they still count, and nobody prepares twice.
      for (const name of ['data.bin', 'prepare.json', 'resources.json']) {
        const old = path.join(prepared, 'horizon-' + name), now = path.join(prepared, 'blossom-' + name)
        if (fs.existsSync(old) && !fs.existsSync(now)) fs.renameSync(old, now)
      }
      if (await this.run(root, ['--check', '--root', root, '--output', prepared]) !== 0) await this.prepare(root, prepared, emit, step)

      step('Blossom Rust startet...', 98)
      const gameDir = opts.gameDir || crystalPath('instances', opts.instanceId)
      fs.mkdirSync(gameDir, { recursive: true })
      if ((opts.copy ?? 1) === 1) this.oldNames(gameDir)
      // The defaults (light, options) only where the player has no files of their own yet.
      if (fs.existsSync(path.join(root, 'defaults'))) fs.cpSync(path.join(root, 'defaults'), gameDir, { recursive: true, force: false })
      const copy = opts.copy ?? 1
      // Beside a running game its files stay as they are.
      if (copy === 1) {
        this.blossomModules(root, gameDir)
        prepareRustModules(this.store, opts.instanceId, gameDir)
        rustFast(this.store, opts.instanceId, gameDir, 'blossom-graphics.txt', opts.maxFps === true)
      }
      // Behind some proxies a server's answer names the wrong version: the player can name the right one.
      const env = { ...process.env, ...(opts.serverProtocol ? { HORIZON_SERVER_PROTOCOL: String(opts.serverProtocol) } : {}) }
      const args = ['--resources', prepared, '--game-dir', gameDir, '--home', gameDir, '--session-stdin', ...(opts.extraGameArgs ?? [])]
      // Into a file, not a pipe: the game goes on when the launcher is closed.
      const log = path.join(gameDir, copy > 1 ? `blossom-rust-${copy}.log` : 'blossom-rust.log'), out = fs.openSync(log, 'w')
      const child = spawn(path.join(root, 'Blossom Game.exe'), args, { cwd: gameDir, env, stdio: ['pipe', out, out] })
      fs.closeSync(out)
      child.stdin!.on('error', () => {})
      child.stdin!.end(JSON.stringify({ name: opts.profile.username, uuid: opts.profile.uuid, access_token: opts.profile.accessToken, user_type: 'msa' }))
      child.on('error', err => emit('launch:error', `Blossom Rust startet nicht: ${err.message}`))
      child.on('spawn', () => emit('launch:started', { pid: child.pid }))
      child.on('exit', code => {
        // Windows ends a window that stopped answering with this code: closed by hand while it was still loading.
        if (code === 0xCFFFFFFF) {
          emit('launch:error', 'Das Spiel wurde geschlossen, während es noch geladen hat. Der erste Start dauert länger, weil die Grafikkarte alles einmal vorbereitet. Starte es noch mal und warte kurz.')
        } else if (code) {
          const last = fs.readFileSync(log, 'utf8').slice(-3000)
          logger.error('client', `Blossom Rust beendet mit ${code}`, last)
          emit('launch:error', `Blossom Rust ist abgestürzt (${code}).\n\n${last.trim().split('\n').slice(-4).join('\n')}`)
        } else emit('launch:exit', { code: 0 })
      })
      return true
    } catch (err) {
      logger.error('client', 'Blossom Rust startet nicht', String(err))
      emit('launch:error', err instanceof Error ? err.message : String(err))
      return false
    }
  }

  /** Up to beta 6 the player's own files had the engine's name: the settings move, the cache is made again. */
  private oldNames(gameDir: string): void {
    for (const name of ['extras.txt', 'graphics.txt', 'graphics-api.txt', 'controller.txt', 'player.txt', 'touch.json']) {
      const old = path.join(gameDir, 'horizon-' + name), now = path.join(gameDir, 'blossom-' + name)
      if (fs.existsSync(old) && !fs.existsSync(now)) fs.renameSync(old, now)
    }
    fs.rmSync(path.join(gameDir, '.horizon-cache'), { recursive: true, force: true })
    // The light pack's own description file has a new name, so the pack is copied again.
    if (fs.existsSync(path.join(gameDir, 'shaderpacks', 'blossom_light', 'horizon-shaders.toml'))) fs.rmSync(path.join(gameDir, 'shaderpacks', 'blossom_light'), { recursive: true, force: true })
  }

  /** The modules Blossom switches on, once per game folder: later the player's own choice stays. */
  private blossomModules(root: string, gameDir: string): void {
    const mark = path.join(gameDir, '.blossom-modules'), file = path.join(gameDir, 'blossom-extras.txt'), own = path.join(root, 'defaults', 'blossom-extras.txt')
    const had = fs.existsSync(mark) ? fs.readFileSync(mark, 'utf8') : null
    if (had === MODULES || !fs.existsSync(own)) return
    // A folder from before beta 12 only gets what is new since: zoom and freelook. The keys stay the player's.
    const lines = fs.readFileSync(own, 'utf8').split(/\r?\n/).filter(l => had === null || /^(zoom|zoomScroll|freelook):/.test(l))
    // The game reads the last line of a name.
    fs.appendFileSync(file, '\n' + lines.join('\n') + '\n')
    fs.writeFileSync(mark, MODULES)
  }

  /** The program's folder, loaded once per build. */
  private async program(step: (text: string, percent: number) => void): Promise<string> {
    const dir = crystalPath('rust', BUILD.slice(0, 12))
    if (fs.existsSync(path.join(dir, 'done'))) return dir
    step('Blossom Rust wird geladen (75 MB)...', 3)
    const r = await fetch(SERVER + '/update/rust.zip', { headers: { authorization: 'Bearer ' + String(this.store.get('earlyTicket') ?? '') } })
    if (r.status === 403) throw new Error('Blossom Rust ist gerade nur für Spieler mit Early Access.')
    if (!r.ok) throw new Error(`Blossom Rust konnte nicht geladen werden (${r.status}). Versuch es gleich noch mal.`)
    const data = Buffer.from(await r.arrayBuffer())
    if (crypto.createHash('sha256').update(data).digest('hex') !== BUILD) throw new Error('Der Download von Blossom Rust ist beschädigt. Versuch es noch mal, oder aktualisiere den Launcher.')
    fs.rmSync(dir, { recursive: true, force: true })
    fs.mkdirSync(dir, { recursive: true })
    const zip = path.join(dir, 'rust.zip')
    fs.writeFileSync(zip, data)
    await safeExtract(zip, dir)
    fs.rmSync(zip, { force: true })
    fs.writeFileSync(path.join(dir, 'done'), '')
    // Earlier builds (about 300 MB each) and what they left beside the prepared files.
    const all = crystalPath('rust'), prepared = path.join(all, 'prepared')
    try {
      for (const name of fs.readdirSync(all)) if (/^[0-9a-f]{12}$/.test(name) && name !== path.basename(dir)) fs.rmSync(path.join(all, name), { recursive: true, force: true })
      if (fs.existsSync(prepared)) for (const name of fs.readdirSync(prepared)) if (/^\.?horizon-/.test(name)) fs.rmSync(path.join(prepared, name), { force: true })
    } catch (err) { logger.info('client', 'Ein alter Stand von Blossom Rust ist noch offen: ' + err) }
    return dir
  }

  /** Once, some minutes: Minecraft's own files from Mojang, then the program reads them. */
  private async prepare(root: string, prepared: string, emit: Emit, step: (text: string, percent: number) => void): Promise<void> {
    const java = await this.minecraft.ensureJava(GAME, emit)
    if (!java) throw new Error('Java 25 wird für die Einrichtung gebraucht und konnte nicht geladen werden.')
    await this.minecraft.downloadGame(GAME, MANIFEST, (text, part) => step(text, 10 + Math.round(part * 35)))
    const versions = crystalPath('versions', GAME)
    const args = ['--prepare', '--complete', '--progress', 'json', '--root', root, '--output', prepared, '--java-home', path.dirname(path.dirname(java)),
      '--server-jar', path.join(versions, 'server.jar'), '--version-json', path.join(versions, 'mojang.json'), '--client-jar', path.join(versions, `${GAME}.jar`),
      '--libraries-dir', crystalPath('libraries'), '--assets-dir', crystalPath('assets')]
    let error = ''
    const code = await this.run(root, args, line => {
      if (typeof line.fraction === 'number') step('Blossom Rust wird eingerichtet (nur beim ersten Mal)...', 45 + Math.round(line.fraction * 52))
      if (typeof line.message === 'string') {
        logger.info('client', 'Blossom Rust: ' + line.message)
        // The last and longest part: thousands of sound files, counted by the program.
        const sounds = /assets: (\d+) of (\d+)/.exec(line.message)
        if (sounds) step(`Sounds werden kopiert (${sounds[1]} von ${sounds[2]})...`, 92 + Math.round(5 * Number(sounds[1]) / Number(sounds[2])))
        else if (line.message.startsWith('Done')) step('Sounds werden kopiert...', 92)
      }
      if (typeof line.error === 'string') error = line.error
    })
    if (code !== 0) throw new Error('Die Einrichtung von Blossom Rust hat nicht geklappt.\n\n' + error)
  }

  private run(root: string, args: string[], onLine?: (line: Record<string, unknown>) => void): Promise<number | null> {
    return new Promise((resolve, reject) => {
      const child = spawn(path.join(root, 'Blossom Setup.exe'), args, { cwd: root, windowsHide: true, stdio: ['ignore', 'pipe', 'ignore'] })
      let rest = ''
      child.stdout.on('data', d => {
        const lines = (rest + d).split('\n')
        rest = lines.pop() ?? ''
        if (onLine) for (const l of lines) try { onLine(JSON.parse(l)) } catch { /* not for us */ }
      })
      child.on('error', reject)
      child.on('close', resolve)
    })
  }
}
