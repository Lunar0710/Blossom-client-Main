import fs from 'fs'
import path from 'path'
import crypto from 'crypto'
import type Store from 'electron-store'
import { SERVER } from '../auth/EarlyAccess'
import { isPlainFileName } from '../paths'
import type { ContentManager, ContentType } from './ContentManager'
import type { ModInstallResult } from './ModrinthService'

/** The same shape as Modrinth's, so the launcher shows both with one list. */
export interface CurseHit { project_id: string; title: string; description: string; icon_url: string | null; downloads: number; author: string; url: string; installed: boolean }
export interface CurseVersion { id: string; version_number: string; game_versions: string[]; name: string; url: string | null; sha1: string | null }

const SITE = 'https://www.curseforge.com/minecraft/'
const CLASSES: Record<ContentType, string> = { mod: 'mc-mods', resourcepack: 'texture-packs', shader: 'shaders' }
/** Which file came from which project, next to the instance's own files. */
const LIST = 'blossom-curseforge.json'

export const isCurseType = (type: unknown): type is ContentType => typeof type === 'string' && Object.keys(CLASSES).includes(type)

/** CurseForge's own search in the browser: it works without our server. */
export function curseSearchUrl(type: ContentType, query: string, version: string): string {
  return SITE + 'search?' + new URLSearchParams({ class: CLASSES[type], search: query.trim().slice(0, 80), version })
}

/** A page of a project on CurseForge, or null for any other address. */
export function curseProjectUrl(url: unknown): string | null {
  try { const u = new URL(String(url)); return u.href.startsWith(SITE) ? u.href : null } catch { return null }
}

/** Only CurseForge's own file servers. */
export function curseFileUrl(url: unknown): string | null {
  try { const u = new URL(String(url)); return u.protocol === 'https:' && u.hostname.endsWith('.forgecdn.net') ? u.href : null } catch { return null }
}

/**
 * CurseForge only answers with a key that must not be given away, so it stays on our server
 * (early-login/), which passes the questions on. Authors can forbid downloads outside the website;
 * those files have no address and the launcher opens their page instead.
 */
export class CurseForge {
  constructor(private store: Store, private content: ContentManager) {}

  private async ask(what: 'search' | 'files', params: Record<string, string>): Promise<any> {
    const r = await fetch(`${SERVER}/curse/${what}?${new URLSearchParams(params)}`, {
      headers: { authorization: 'Bearer ' + String(this.store.get('earlyTicket') ?? '') }, signal: AbortSignal.timeout(12000),
    })
    return r.ok ? r.json() : null
  }

  private listFile(instanceId: string): string {
    return path.join(path.dirname(this.content.contentDir(instanceId, 'mod')), LIST)
  }

  private known(instanceId: string): Record<string, string> {
    try { return JSON.parse(fs.readFileSync(this.listFile(instanceId), 'utf8')) ?? {} } catch { return {} }
  }

  /** null when the search is not reachable from here; the page then offers the website. */
  async search(instanceId: string, query: string, version: string, loader: string, type: ContentType, offset = 0): Promise<{ hits: CurseHit[]; totalHits: number } | null> {
    const data = await this.ask('search', { q: query.slice(0, 80), version, loader, type, offset: String(offset) }).catch(() => null)
    if (!Array.isArray(data?.hits)) return null
    const known = this.known(instanceId), files = new Set(this.content.list(instanceId, type).map(f => f.fileName.replace(/\.disabled$/, '')))
    return { hits: data.hits.map((h: CurseHit) => ({ ...h, installed: files.has(known[h.project_id]) })), totalHits: Number(data.totalHits) || 0 }
  }

  async versions(id: string, version: string, loader: string, type: ContentType): Promise<CurseVersion[]> {
    const data = await this.ask('files', { id, version, loader, type }).catch(() => null)
    return Array.isArray(data?.files) ? data.files : []
  }

  /** `website` means: the author only allows the download there. */
  async install(instanceId: string, id: string, version: string, loader: string, type: ContentType, fileId?: string): Promise<ModInstallResult & { website?: boolean }> {
    const files = await this.versions(id, version, loader, type)
    const file = files.find(f => f.id === fileId) ?? files[0]
    if (!file) return { success: false, error: `Keine passende Version für Minecraft ${version} gefunden` }
    if (!file.url) return { success: false, website: true }
    const url = curseFileUrl(file.url)
    if (!url || !isPlainFileName(file.name) || !file.name.toLowerCase().endsWith(type === 'mod' ? '.jar' : '.zip')) return { success: false, error: 'CurseForge hat eine ungültige Datei genannt' }
    try {
      const r = await fetch(url)
      if (!r.ok) return { success: false, error: `Download fehlgeschlagen (HTTP ${r.status})` }
      const data = Buffer.from(await r.arrayBuffer())
      if (file.sha1 && crypto.createHash('sha1').update(data).digest('hex') !== file.sha1) return { success: false, error: 'Die Datei kam beschädigt an. Versuch es noch mal.' }
      const dir = this.content.contentDir(instanceId, type)
      fs.mkdirSync(dir, { recursive: true })
      fs.writeFileSync(path.join(dir, file.name), data)
      fs.writeFileSync(this.listFile(instanceId), JSON.stringify({ ...this.known(instanceId), [id]: file.name }))
      return { success: true, fileName: file.name }
    } catch (err) {
      return { success: false, error: err instanceof Error ? err.message : 'Unbekannter Fehler' }
    }
  }
}
