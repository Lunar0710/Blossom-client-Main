import fs from 'fs'
import os from 'os'
import path from 'path'
import { execFile } from 'child_process'
import { nativeImage } from 'electron'

/** The desktop picture right now, for the theme that takes its colours from it. */
export interface Wallpaper {
  /** Changes whenever the picture does. */
  key: string
  source: 'engine' | 'windows'
  title: string
  /** Data URL, small where it could be shrunk. */
  image: string
}

const MAX_BYTES = 12 * 1024 * 1024

function run(file: string, args: string[]): Promise<string> {
  return new Promise(resolve => {
    execFile(file, args, { windowsHide: true, timeout: 5000 }, (err, out) => resolve(err ? '' : String(out)))
  })
}

/** The wallpaper file chosen in Wallpaper Engine's config.json: this user's first monitor that has one. */
export function engineChoice(config: unknown, user: string): string | null {
  if (!config || typeof config !== 'object') return null
  const all = config as Record<string, any>
  const users = [all[user], ...Object.values(all)]
  for (const u of users) {
    const monitors = u?.general?.wallpaperconfig?.selectedwallpapers
    if (!monitors || typeof monitors !== 'object') continue
    const names = Object.keys(monitors).sort()
    for (const name of names) {
      const file = monitors[name]?.file
      if (typeof file === 'string' && file) return file
    }
  }
  return null
}

let enginePath: string | null | undefined

export async function engineFolder(): Promise<string | null> {
  if (enginePath !== undefined) return enginePath
  const out = await run('reg', ['query', 'HKCU\\Software\\WallpaperEngine', '/v', 'installPath'])
  const exe = /installPath\s+REG_SZ\s+(.+)/i.exec(out)?.[1]?.trim()
  enginePath = exe ? path.dirname(exe) : null
  return enginePath
}

/** Wallpaper Engine's picture: every wallpaper has a project.json with a preview beside it. */
async function fromEngine(): Promise<{ file: string; title: string; chosen: string } | null> {
  const folder = await engineFolder()
  if (!folder || !/wallpaper(32|64)\.exe/i.test(await run('tasklist', ['/FI', 'IMAGENAME eq wallpaper*', '/FO', 'CSV', '/NH']))) return null
  try {
    const chosen = engineChoice(JSON.parse(fs.readFileSync(path.join(folder, 'config.json'), 'utf8')), os.userInfo().username)
    if (!chosen) return null
    const dir = path.dirname(chosen)
    let title = path.basename(chosen), preview = ''
    try {
      const project = JSON.parse(fs.readFileSync(path.join(dir, 'project.json'), 'utf8'))
      if (typeof project.title === 'string') title = project.title
      // Only a file name: the project comes from the workshop, so it must not point anywhere else.
      if (typeof project.preview === 'string') preview = path.basename(project.preview)
    } catch { /* a plain picture without a project */ }
    for (const name of [preview, 'preview.jpg', 'preview.png', 'preview.gif', /\.(png|jpe?g|gif|webp)$/i.test(chosen) ? path.basename(chosen) : '']) {
      if (name && fs.existsSync(path.join(dir, name))) return { file: path.join(dir, name), title, chosen }
    }
  } catch { /* being written, or another format */ }
  return null
}

/** Windows keeps a copy of whatever is on the desktop, also from a slideshow. */
function fromWindows(): { file: string; title: string } | null {
  const file = path.join(process.env.APPDATA || '', 'Microsoft', 'Windows', 'Themes', 'TranscodedWallpaper')
  return fs.existsSync(file) ? { file, title: 'Windows-Hintergrund' } : null
}

/** The desktop's picture as a file; {@code chosen} is what Wallpaper Engine plays, of which it is only the preview. */
export async function currentFile(): Promise<{ file: string; title: string; chosen?: string } | null> {
  return await fromEngine() ?? fromWindows()
}

export function mimeOf(data: Buffer): string | null {
  const head = data.subarray(0, 12).toString('latin1')
  if (head.startsWith('\x89PNG')) return 'image/png'
  if (head.startsWith('\xff\xd8')) return 'image/jpeg'
  if (head.startsWith('GIF8')) return 'image/gif'
  if (head.startsWith('BM')) return 'image/bmp'
  if (head.startsWith('RIFF') && head.endsWith('WEBP')) return 'image/webp'
  return null
}

/** The picture, or null when there is none; 'same' when it is still the one {@code known} names. */
export async function currentWallpaper(known?: string): Promise<Wallpaper | 'same' | null> {
  if (process.platform !== 'win32') return null
  const engine = await fromEngine()
  const found = engine ?? fromWindows()
  if (!found) return null
  try {
    const stat = fs.statSync(found.file)
    if (stat.size > MAX_BYTES) return null
    const key = `${found.file}|${stat.mtimeMs}|${stat.size}`
    if (key === known) return 'same'
    const data = fs.readFileSync(found.file)
    const mime = mimeOf(data)
    if (!mime) return null
    // PNG and JPEG shrink here; Chromium reads the rest in the window.
    const small = nativeImage.createFromBuffer(data)
    const image = small.isEmpty() ? `data:${mime};base64,${data.toString('base64')}` : small.resize({ width: 320, quality: 'good' }).toDataURL()
    return { key, source: engine ? 'engine' : 'windows', title: found.title, image }
  } catch {
    return null
  }
}
