import fs from 'fs'
import path from 'path'

export type BedrockPackKind = 'resource' | 'behavior' | 'skin'
export interface BedrockPack { id: string; kind: BedrockPackKind; name: string; description: string; version: string; icon: string | null; added: number }

const FOLDERS: Record<string, BedrockPackKind> = { resource_packs: 'resource', behavior_packs: 'behavior', skin_packs: 'skin' }
export const PACK_FILE = /\.(mcpack|mcaddon|mcworld|mctemplate)$/i
const SITES = {
  curseforge: 'https://www.curseforge.com/minecraft-bedrock/search?search=',
  mcpedl: 'https://mcpedl.com/?s=',
}

const plain = (v: unknown) => typeof v === 'string' ? v.replace(/§./g, '').replace(/\s+/g, ' ').trim() : ''

/** Bedrock's manifests may hold comments, and some start with a byte order mark. Text in quotes stays as it is. */
export function readManifest(text: string): any {
  return JSON.parse(text.replace(/^\uFEFF/, '').replace(/("(?:\\.|[^"\\])*")|\/\/[^\n]*|\/\*[\s\S]*?\*\//g, (_m, quoted) => quoted ?? ''))
}

/** Where to look for packs; null for a site that is not on the list. */
export function searchUrl(site: string, query: string): string | null {
  return Object.keys(SITES).includes(site) ? SITES[site as keyof typeof SITES] + encodeURIComponent(query.trim().slice(0, 80)) : null
}

/** A pack's own folder, or the one folder inside it: some packs are zipped with one folder too many. */
function root(dir: string): string | null {
  if (fs.existsSync(path.join(dir, 'manifest.json'))) return dir
  const inner = fs.readdirSync(dir, { withFileTypes: true }).filter(e => e.isDirectory())
  return inner.length === 1 && fs.existsSync(path.join(dir, inner[0].name, 'manifest.json')) ? path.join(dir, inner[0].name) : null
}

/** "pack.name" stands for a line in the pack's own texts, German before English. */
function translated(dir: string, key: string): string {
  for (const lang of ['de_DE', 'en_US', 'en_GB']) {
    try {
      const line = fs.readFileSync(path.join(dir, 'texts', lang + '.lang'), 'utf8').split('\n').find(l => l.startsWith(key + '='))
      if (line) return plain(line.slice(key.length + 1).split('\t#')[0])
    } catch { /* not in this language */ }
  }
  return ''
}

/** Every pack in the game's folders (`data`/Users/<account>/games/com.mojang), newest first. */
export function listPacks(data: string): BedrockPack[] {
  const users = path.join(data, 'Users'), found: BedrockPack[] = []
  if (!fs.existsSync(users)) return found
  for (const user of fs.readdirSync(users)) for (const [folder, kind] of Object.entries(FOLDERS)) {
    const base = path.join(users, user, 'games', 'com.mojang', folder)
    if (!fs.existsSync(base)) continue
    for (const entry of fs.readdirSync(base, { withFileTypes: true })) {
      if (!entry.isDirectory()) continue
      const dir = path.join(base, entry.name)
      let name = '', description = '', version = '', icon: string | null = null
      try {
        const at = root(dir)
        if (at) {
          const header = readManifest(fs.readFileSync(path.join(at, 'manifest.json'), 'utf8'))?.header ?? {}
          const text = (v: unknown) => { const t = plain(v); return /^[\w.-]+\.[\w.-]+$/.test(t) ? translated(at, t) || t : t }
          name = text(header.name); description = text(header.description)
          version = Array.isArray(header.version) ? header.version.join('.') : plain(header.version)
          const picture = path.join(at, 'pack_icon.png')
          if (fs.existsSync(picture) && fs.statSync(picture).size < 600_000) icon = 'data:image/png;base64,' + fs.readFileSync(picture).toString('base64')
        }
      } catch { /* a broken pack still shows, under its folder's name */ }
      found.push({ id: [user, folder, entry.name].join('/'), kind, name: (name || entry.name).slice(0, 120), description: description.slice(0, 300), version: version.slice(0, 20), icon, added: fs.statSync(dir).birthtimeMs })
    }
  }
  return found.sort((a, b) => b.added - a.added)
}

/** The folder of a pack from the list; null for anything else, so nothing outside can be named. */
export function packFolder(data: string, id: string): string | null {
  return listPacks(data).some(p => p.id === id) ? path.join(data, 'Users', id.split('/')[0], 'games', 'com.mojang', ...id.split('/').slice(1)) : null
}

/**
 * Tells about each pack that arrives in the download folder from now on, once it is complete.
 * Browsers write to another name first, so a file with the right ending whose size stands still is done.
 */
export function watchDownloads(folder: string, found: (file: string) => void, every = 1500, forMs = 30 * 60_000, wanted = PACK_FILE): () => void {
  const list = () => { try { return fs.readdirSync(folder).filter(f => wanted.test(f)) } catch { return [] } }
  const stamp = (f: string) => { try { const s = fs.statSync(path.join(folder, f)); return s.isFile() ? `${s.size}:${s.mtimeMs}` : '' } catch { return '' } }
  const known = new Map(list().map(f => [f, stamp(f)])), pending = new Map<string, string>(), until = Date.now() + forMs
  const timer = setInterval(() => {
    if (Date.now() > until) return clearInterval(timer)
    for (const f of list()) {
      const now = stamp(f)
      if (!now || now.startsWith('0:') || known.get(f) === now) continue
      if (pending.get(f) !== now) { pending.set(f, now); continue }
      pending.delete(f); known.set(f, now)
      found(path.join(folder, f))
    }
  }, every)
  return () => clearInterval(timer)
}
