import fs from 'fs'
import path from 'path'
import { BrowserWindow, nativeImage } from 'electron'
import { pathToFileURL } from 'url'
import { crystalPath } from '../paths'
import { currentFile, engineFolder } from './Wallpaper'
import { scenePicture } from './ScenePicture'

const WIDTH = 1600, HEIGHT = 900

interface Picture { file: string; thumb: string; title: string }

/** The folder a wallpaper lies in, as the name of its picture in the cache. */
const cacheName = (dir: string) => path.basename(dir).replace(/[^\w-]/g, '_').slice(0, 60)

/** One still out of a film, drawn by Chromium in a window nobody sees. */
async function still(film: string): Promise<Buffer | null> {
  const win = new BrowserWindow({ width: WIDTH, height: HEIGHT, show: false, frame: false, webPreferences: { offscreen: true, sandbox: true, partition: 'wallpaper-still' } })
  const page = path.join(crystalPath('cache', 'wallpapers'), 'still.html')
  try {
    win.webContents.setAudioMuted(true)
    fs.writeFileSync(page, `<style>*{margin:0;background:#000}video{width:100vw;height:100vh;object-fit:cover}</style><video muted preload="auto" src="${pathToFileURL(film).href.replace(/"/g, '%22')}"></video>`)
    await win.loadFile(page)
    const ready = await Promise.race([
      win.webContents.executeJavaScript(`new Promise(done => { const v = document.querySelector('video'); v.onerror = () => done(false)
        const seek = () => { v.onseeked = () => setTimeout(() => done(true), 250); v.currentTime = Math.min(20, v.duration * 0.4) }
        v.readyState > 0 ? seek() : v.onloadedmetadata = seek })`),
      new Promise<boolean>(done => setTimeout(() => done(false), 10_000)),
    ])
    return ready ? (await win.webContents.capturePage()).toJPEG(88) : null
  } catch {
    return null
  } finally {
    win.destroy()
    fs.rmSync(page, { force: true })
  }
}

/** What gave no picture, as it was then: trying again would only cost time. */
const hopeless = new Map<string, number>()

/** The picture as large as it can be had, kept in the cache; the preview when there is nothing better. */
async function sharp(dir: string, chosen: string, preview: string, make: boolean): Promise<string> {
  let at = 0
  try {
    const cached = path.join(crystalPath('cache', 'wallpapers'), `${cacheName(dir)}.jpg`)
    at = fs.statSync(chosen).mtimeMs
    if (fs.existsSync(cached) && fs.statSync(cached).mtimeMs >= at) return cached
    if (!make || hopeless.get(chosen) === at) return preview
    fs.mkdirSync(path.dirname(cached), { recursive: true })
    let out: Buffer | null = null
    if (/\.(mp4|webm|m4v)$/i.test(chosen)) out = await still(chosen)
    else if (/\.pkg$/i.test(chosen)) {
      const found = scenePicture(chosen)
      if (found?.kind === 'mp4') {
        const film = path.join(path.dirname(cached), 'still.mp4')
        fs.writeFileSync(film, found.data)
        out = await still(film)
        fs.rmSync(film, { force: true })
      } else if (found) out = shrink(found.data)
    } else if (/\.(png|jpe?g)$/i.test(chosen)) out = shrink(fs.readFileSync(chosen))
    if (!out) { hopeless.set(chosen, at); return preview }
    fs.writeFileSync(cached, out)
    return cached
  } catch {
    if (at && make) hopeless.set(chosen, at)
    return preview
  }
}

function shrink(data: Buffer): Buffer | null {
  const image = nativeImage.createFromBuffer(data)
  if (image.isEmpty()) return null
  return (image.getSize().width > WIDTH ? image.resize({ width: WIDTH, quality: 'best' }) : image).toJPEG(88)
}

/** The wallpapers Wallpaper Engine has, the newest first: subscribed ones and the user's own. */
async function installed(): Promise<{ dir: string; chosen: string; preview: string; title: string }[]> {
  const engine = await engineFolder()
  if (!engine) return []
  const out: { dir: string; chosen: string; preview: string; title: string; at: number }[] = []
  for (const root of [path.join(engine, '..', '..', 'workshop', 'content', '431960'), path.join(engine, 'projects', 'myprojects')]) {
    let names: string[] = []
    try { names = fs.readdirSync(root) } catch { continue }
    for (const name of names) {
      const dir = path.join(root, name)
      try {
        const project = JSON.parse(fs.readFileSync(path.join(dir, 'project.json'), 'utf8'))
        // Only file names: a project comes from the workshop, so it must not point anywhere else.
        const preview = path.join(dir, path.basename(String(project.preview || 'preview.jpg')))
        if (!project.file || !fs.existsSync(preview)) continue
        const scene = String(project.type).toLowerCase() === 'scene'
        out.push({ dir, chosen: path.join(dir, scene ? 'scene.pkg' : path.basename(String(project.file))), preview, title: String(project.title || name).slice(0, 80), at: fs.statSync(dir).mtimeMs })
      } catch { /* being downloaded, or not a wallpaper */ }
    }
  }
  return out.sort((a, b) => b.at - a.at).slice(0, 40)
}

let busy = false, told = ''

/**
 * Names the desktop's picture and the ones to choose from for the game (config/wallpaper.json):
 * the Blossom menu shows them behind itself and takes its accent from them. While {@code idle}
 * the sharp pictures still missing are made, one after the other; they stay in the cache. Never during a game.
 */
export async function tellGameWallpaper(idle: () => boolean): Promise<void> {
  if (process.platform !== 'win32' || busy) return
  busy = true
  try {
    const desktop = await currentFile(), pictures: Picture[] = []
    let file = desktop?.file ?? ''
    if (desktop?.chosen) file = await sharp(path.dirname(desktop.chosen), desktop.chosen, desktop.file, idle())
    write(file, desktop?.title ?? '', null)
    for (const w of await installed()) {
      pictures.push({ file: await sharp(w.dir, w.chosen, w.preview, idle()), thumb: w.preview, title: w.title })
    }
    write(file, desktop?.title ?? '', pictures)
  } finally {
    busy = false
  }
}

function write(file: string, title: string, pictures: Picture[] | null) {
  const target = path.join(crystalPath('config'), 'wallpaper.json')
  let list = pictures
  if (!list) try { list = JSON.parse(fs.readFileSync(target, 'utf8')).pictures ?? [] } catch { list = [] }
  const next = JSON.stringify({ file, title, pictures: list })
  if (next === told) return
  fs.mkdirSync(path.dirname(target), { recursive: true })
  // Whole or not at all: the game may be reading it.
  fs.writeFileSync(`${target}.new`, next)
  fs.renameSync(`${target}.new`, target)
  told = next
}
