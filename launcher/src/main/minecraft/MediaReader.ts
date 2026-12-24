import { spawn, execFile, ChildProcess } from 'child_process'
import { app } from 'electron'
import fs from 'fs'
import path from 'path'
import { crystalPath } from '../paths'
import { logger } from '../logs/Logger'

/**
 * What is playing on this PC, for the media player in the game's HUD.
 *
 * The mod starts no programs, so the launcher reads the player and hands it
 * over in files, in the folder "nowplaying" of the Blossom folder:
 *   ask.txt    from the mod, renewed every five seconds while the player is shown;
 *              holds the last button pressed ("3 NEXT") or nothing
 *   state.txt  from here, one line a second (the format is in nowplaying.ps1)
 *   cover.png  the song's picture
 * Windows: a PowerShell script on the media controls; Linux: playerctl; macOS:
 * Spotify through AppleScript.
 */
const WANTED_MS = 30_000
const ACTIONS = ['PLAY_PAUSE', 'NEXT', 'PREVIOUS']

export class MediaReader {
  private script: ChildProcess | null = null
  private retryAt = 0
  private lastWish: string | null = null
  private busy = false

  constructor(private playing: () => boolean) {
    setInterval(() => this.tick(), 1000).unref()
    app.on('will-quit', () => this.stop())
  }

  private file(name: string) { return crystalPath('nowplaying', name) }

  private tick(): void {
    let wanted = false
    if (this.playing()) {
      try {
        const ask = this.file('ask.txt')
        wanted = Date.now() - fs.statSync(ask).mtimeMs < WANTED_MS
        if (wanted) this.obey(fs.readFileSync(ask, 'utf8').trim())
      } catch { /* nobody has asked yet */ }
    }
    if (!wanted) { this.stop(); return }
    if (process.platform === 'win32') { if (!this.script && Date.now() > this.retryAt) this.startScript() }
    else void this.readOnce()
  }

  /** A button pressed in the game; the one found when the launcher starts is an old one. */
  private obey(wish: string): void {
    const before = this.lastWish
    this.lastWish = wish
    const action = wish.split(' ')[1]
    if (before === null || wish === before || !ACTIONS.includes(action)) return
    if (process.platform === 'win32') spawn('powershell.exe', this.scriptArgs('-Action', action), { windowsHide: true, stdio: 'ignore' }).on('error', () => {})
    else if (process.platform === 'darwin') execFile('osascript', ['-e', `tell application "Spotify" to ${{ PLAY_PAUSE: 'playpause', NEXT: 'next track', PREVIOUS: 'previous track' }[action]}`], () => {})
    else execFile('playerctl', [{ PLAY_PAUSE: 'play-pause', NEXT: 'next', PREVIOUS: 'previous' }[action]!], () => {})
  }

  private scriptArgs(...more: string[]): string[] {
    const script = app.isPackaged ? path.join(process.resourcesPath, 'nowplaying.ps1') : path.join(__dirname, '../../../src/main/nowplaying.ps1')
    return ['-NoProfile', '-NonInteractive', '-ExecutionPolicy', 'Bypass', '-File', script, ...more]
  }

  private startScript(): void {
    const script = spawn('powershell.exe', this.scriptArgs('-OwnerPid', String(process.pid), '-Out', path.dirname(this.file('x'))), { windowsHide: true, stdio: ['ignore', 'pipe', 'ignore'] })
    this.script = script
    let rest = ''
    script.stdout!.setEncoding('utf8').on('data', (chunk: string) => {
      const lines = (rest + chunk).split(/\r?\n/)
      rest = lines.pop() ?? ''
      const last = lines.filter(l => l === 'none' || l.startsWith('np\t')).pop()
      if (last) this.write(last)
    })
    const ended = (why: unknown) => {
      if (this.script !== script) return
      this.script = null
      this.retryAt = Date.now() + 5000
      logger.debug('launcher', 'Media-Player-Skript beendet', String(why))
    }
    script.on('error', ended).on('exit', ended)
  }

  /** Linux and macOS: one question a second, answered in the script's format. */
  private async readOnce(): Promise<void> {
    if (this.busy) return
    this.busy = true
    const run = (cmd: string, args: string[]) => new Promise<string[]>(done => execFile(cmd, args, { timeout: 8000 }, (err, out) => done(err ? [] : out.trim().split('\t'))))
    try {
      if (process.platform === 'darwin') {
        const p = await run('osascript', ['-e', 'if application "Spotify" is running then\ntell application "Spotify"\nreturn (player state as string) & "\\t" & (name of current track) & "\\t" & (artist of current track) & "\\t" & ((player position * 1000) as integer) & "\\t" & (duration of current track)\nend tell\nend if'])
        this.write(p.length >= 5 ? ['np', p[0], p[1], p[2], p[3], p[4], Date.now(), 'Spotify', ''].join('\t') : 'none')
      } else {
        const p = await run('playerctl', ['metadata', '--format', '{{status}}\t{{title}}\t{{artist}}\t{{position}}\t{{mpris:length}}\t{{playerName}}'])
        // playerctl counts in microseconds.
        this.write(p.length >= 6 ? ['np', p[0], p[1], p[2], Number(p[3]) / 1000, Number(p[4]) / 1000, Date.now(), p[5], ''].join('\t') : 'none')
      }
    } finally { this.busy = false }
  }

  private write(line: string): void {
    try {
      const file = this.file('state.txt')
      fs.writeFileSync(file + '.new', line)
      fs.renameSync(file + '.new', file)
    } catch (err) { logger.debug('launcher', 'Media-Player nicht geschrieben', String(err)) }
  }

  private stop(): void {
    this.script?.kill()
    this.script = null
  }
}
