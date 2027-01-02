import fs from 'fs'
import path from 'path'
import type Store from 'electron-store'
import { SHARE_SERVER } from '../cosmetics/CrystalServer'
import { logger } from '../logs/Logger'
import { crystalPath, resolveInside } from '../paths'
import type { Instance, InstanceManager } from './InstanceManager'
import type { ModrinthService } from './ModrinthService'

// The same rules as server/share.js: what comes back is checked again before anything is written.
const FILE = /^(?:mods|resourcepacks|shaderpacks)\/(?!\.)[^/\\:*?"<>|\u0000-\u001f]{1,180}\.(?:jar|zip)$/i
/**
 * Vulkan belongs to a PC and its graphics card, not to the instance: each player switches it on there, and the
 * launcher fetches this then. Handed on by itself it drew with Vulkan while the switch said OpenGL.
 */
const OWN_CHOICE = /^mods\/polydium-/i
const CODE = /^[2-9A-HJKMNP-Z]{8}$/

export interface SharedInstance {
  name: string; version: string; loader: string; blossom: boolean; icon: string | null
  files: { path: string; sha1: string }[]
}
type Answer<T> = ({ ok: true } & T) | { ok: false; message: string }

/** Passing an instance on with a short code (server/share.js): the server only keeps names and hashes, the files come from Modrinth. */
export class ShareService {
  constructor(private store: Store, private instances: InstanceManager, private modrinth: ModrinthService) {}

  private async ask(route: string, body?: unknown): Promise<any> {
    let res: any
    try {
      res = await (globalThis as any).fetch(SHARE_SERVER + route, {
        ...(body ? { method: 'POST', body: JSON.stringify(body) } : {}), signal: (AbortSignal as any).timeout(12000),
      })
    } catch { throw new Error('Der Blossom-Server antwortet nicht. Bist du online?') }
    const data = await res.json().catch(() => null)
    if (!res.ok || !data) throw new Error(data?.error || 'Der Blossom-Server antwortet nicht richtig.')
    return data
  }

  /** leftOut: files Modrinth doesn't know, which a friend has to get another way. */
  async create(instanceId: string): Promise<Answer<{ code: string; days: number; count: number; leftOut: string[] }>> {
    const instance = this.instances.get(instanceId)
    if (!instance) return { ok: false, message: 'Instanz nicht gefunden.' }
    try {
      const content = this.modrinth.contentFiles(instance.id).filter(c => !OWN_CHOICE.test(c.rel))
      const known = await this.modrinth.versionsByHash(content.map(c => c.sha1))
      if (content.length > 0 && Object.keys(known).length === 0) throw new Error('Modrinth antwortet gerade nicht. Versuch es gleich noch einmal.')
      const files = content.filter(c => known[c.sha1] && FILE.test(c.rel)).map(c => ({ path: c.rel, sha1: c.sha1 }))
      const { code, days } = await this.ask('/share', {
        name: instance.name, version: instance.version, loader: instance.loader, blossom: instance.useCrystalClient,
        // An own picture stays here, it can be anything.
        icon: instance.icon?.startsWith('data:') ? null : instance.icon, files,
      })
      if (!CODE.test(code)) throw new Error('Der Blossom-Server antwortet nicht richtig.')
      return { ok: true, code, days, count: files.length, leftOut: content.filter(c => !files.some(f => f.path === c.rel)).map(c => path.basename(c.rel)) }
    } catch (err) {
      return { ok: false, message: err instanceof Error ? err.message : 'Das Teilen ging nicht.' }
    }
  }

  async look(rawCode: string): Promise<Answer<{ share: SharedInstance }>> {
    const code = String(rawCode).toUpperCase().replace(/[^A-Z0-9]/g, '')
    if (!CODE.test(code)) return { ok: false, message: 'Das ist kein gültiger Code.' }
    try {
      const share = await this.ask(`/share/${code}`) as SharedInstance
      const fine = share && typeof share.name === 'string' && /^[\d.]{3,10}$/.test(share.version) && ['fabric', 'vanilla', 'rust'].includes(share.loader)
        && Array.isArray(share.files) && share.files.every(f => FILE.test(f?.path) && /^[0-9a-f]{40}$/.test(f?.sha1))
      return fine ? { ok: true, share } : { ok: false, message: 'Diese Instanz ist beschädigt.' }
    } catch (err) {
      return { ok: false, message: err instanceof Error ? err.message : 'Der Code ließ sich nicht öffnen.' }
    }
  }

  /** Creates the instance and fetches its files; missing: the ones that didn't come. */
  async install(rawCode: string, name: string, onProgress: (done: number, total: number) => void): Promise<Answer<{ instance: Instance; missing: string[] }>> {
    const found = await this.look(rawCode)
    if (!found.ok) return found
    // Codes made before 2.0 Beta 21 can still hold it.
    const share = { ...found.share, files: found.share.files.filter(f => !OWN_CHOICE.test(f.path)) }
    const instance = this.instances.create({
      name: name.trim().slice(0, 60) || share.name, version: share.version, loader: share.loader, gameDir: '',
      useCrystalClient: share.blossom === true && share.loader === 'fabric', ...(share.icon ? { icon: share.icon } : {}),
    } as Omit<Instance, 'id' | 'createdAt'>)
    // The friend's setup as it is: the performance mods are not added on top at the first start.
    if (share.files.some(f => f.path.startsWith('mods/'))) this.store.set(`perfPackAuto2.${instance.id}`, true)

    const gameDir = instance.gameDir || crystalPath('instances', instance.id)
    const known = await this.modrinth.versionsByHash(share.files.map(f => f.sha1))
    const missing: string[] = [], queue = [...share.files]
    let done = 0
    const worker = async () => {
      for (let f = queue.shift(); f; f = queue.shift()) {
        const target = resolveInside(gameDir, f.path)
        const data = target ? await this.modrinth.downloadKnown(known[f.sha1], f.sha1) : null
        if (target && data) {
          fs.mkdirSync(path.dirname(target), { recursive: true })
          fs.writeFileSync(target, data)
        } else missing.push(path.basename(f.path))
        onProgress(++done, share.files.length)
      }
    }
    await Promise.all(Array.from({ length: 4 }, worker))
    logger.info('client', `Geteilte Instanz "${share.name}" angelegt: ${share.files.length - missing.length} Dateien, ${missing.length} fehlen`)
    return { ok: true, instance, missing }
  }
}
