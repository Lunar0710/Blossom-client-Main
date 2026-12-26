import { BrowserWindow, dialog, nativeImage } from 'electron'
import Store from 'electron-store'
import fs from 'fs'
import path from 'path'
import { createHash } from 'crypto'
import { crystalPath } from '../paths'
import type { AuthManager } from '../auth/AuthManager'

interface Entry { id: string; name: string; slim: boolean }
type Result = { ok: boolean; message?: string; id?: string }

const API = 'https://api.minecraftservices.com/minecraft/profile/skins'

/** Skins the player collected. They are files on this PC; putting one on sends it to Minecraft, as minecraft.net does. */
export class SkinGallery {
  constructor(private store: Store, private auth: AuthManager) {}

  private file = (id: string) => crystalPath('cosmetics', 'skins', `${id}.png`)
  private entries = () => this.store.get('cosmetics.skins', []) as Entry[]

  list(): (Entry & { dataUrl: string })[] {
    return this.entries().filter(e => fs.existsSync(this.file(e.id)))
      .map(e => ({ ...e, dataUrl: `data:image/png;base64,${fs.readFileSync(this.file(e.id)).toString('base64')}` }))
  }

  async addFiles(): Promise<Result> {
    const win = BrowserWindow.getFocusedWindow()
    const r = await dialog.showOpenDialog(win!, { title: 'Skin auswählen', properties: ['openFile', 'multiSelections'], filters: [{ name: 'Minecraft-Skin', extensions: ['png'] }] })
    if (r.canceled) return { ok: false }
    let last: Result = { ok: false }
    const failed: string[] = []
    for (const f of r.filePaths) {
      const one = this.add(path.basename(f, path.extname(f)), fs.readFileSync(f))
      if (one.ok) last = one
      else failed.push(path.basename(f))
    }
    return failed.length ? { ok: last.ok, id: last.id, message: `Kein Minecraft-Skin (64 × 64 Pixel): ${failed.join(', ')}` } : last
  }

  add(name: string, png: Buffer | string, slim?: boolean): Result {
    const data = typeof png === 'string' ? Buffer.from(png.replace(/^data:image\/png;base64,/, ''), 'base64') : png
    const img = nativeImage.createFromBuffer(data), { width, height } = img.getSize()
    if (width !== 64 || (height !== 64 && height !== 32)) return { ok: false, message: 'Das ist kein Minecraft-Skin (64 × 64 Pixel).' }
    const id = createHash('sha256').update(data).digest('hex').slice(0, 20)
    const list = this.entries()
    if (!list.some(e => e.id === id) || !fs.existsSync(this.file(id))) {
      fs.mkdirSync(path.dirname(this.file(id)), { recursive: true })
      fs.writeFileSync(this.file(id), data)
    }
    if (!list.some(e => e.id === id)) {
      // Narrow arms leave the fourth column of the arm empty.
      const narrow = slim ?? (height === 64 && img.toBitmap()[(20 * 64 + 54) * 4 + 3] === 0)
      this.store.set('cosmetics.skins', [{ id, name: String(name).slice(0, 40) || 'Skin', slim: narrow }, ...list])
    }
    return { ok: true, id }
  }

  update(id: string, change: { name?: string; slim?: boolean }): void {
    this.store.set('cosmetics.skins', this.entries().map(e => e.id !== id ? e : {
      ...e, ...(typeof change.name === 'string' && change.name.trim() ? { name: change.name.trim().slice(0, 40) } : {}), ...(typeof change.slim === 'boolean' ? { slim: change.slim } : {}),
    }))
  }

  remove(id: string): void {
    if (!this.entries().some(e => e.id === id)) return
    fs.rmSync(this.file(id), { force: true })
    this.store.set('cosmetics.skins', this.entries().filter(e => e.id !== id))
  }

  async wear(id: string): Promise<Result & { username?: string }> {
    const e = this.entries().find(x => x.id === id)
    if (!e || !fs.existsSync(this.file(id))) return { ok: false, message: 'Den Skin gibt es nicht mehr.' }
    const { profile } = await this.auth.ensureFreshProfile()
    if (!profile || profile.accessToken === 'offline') return { ok: false, message: 'Dafür musst du mit deinem Microsoft-Konto angemeldet sein.' }
    try {
      const g = globalThis as any, form = new g.FormData()
      form.append('variant', e.slim ? 'slim' : 'classic')
      form.append('file', new g.Blob([fs.readFileSync(this.file(id))], { type: 'image/png' }), 'skin.png')
      const res = await g.fetch(API, { method: 'POST', headers: { Authorization: `Bearer ${profile.accessToken}` }, body: form })
      if (res.ok) return { ok: true, username: profile.username }
      return { ok: false, message: res.status === 429 ? 'Minecraft lässt gerade keinen weiteren Wechsel zu. Warte kurz und versuch es noch mal.' : res.status === 401 ? 'Deine Anmeldung ist abgelaufen. Melde dich neu an.' : `Minecraft hat den Skin nicht angenommen (Fehler ${res.status}).` }
    } catch { return { ok: false, message: 'Keine Verbindung zu Minecraft.' } }
  }
}
