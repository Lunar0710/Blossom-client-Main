import { ipcMain } from 'electron'
import crypto from 'crypto'
import fs from 'fs'
import path from 'path'
import { NexoraNet } from '../friends/NexoraNet'
import { DEFAULT_CRYSTAL_SERVER } from './CrystalServer'
import { crystalPath } from '../paths'

/** Follows from the picture's bytes (server/capes.js). */
const ID = /^cc-[0-9a-f]{20}$/
const PNG = 'data:image/png;base64,'
const MAX_BYTES = 200 * 1024
const server = DEFAULT_CRYSTAL_SERVER.replace(/^ws/, 'http')

const isCape = (id: string, bytes: Buffer) => id === 'cc-' + crypto.createHash('sha256').update(bytes).digest('hex').slice(0, 20)

/** Capes players hand in: the team looks at them in the launcher, approved ones are there for everyone. */
export function registerCommunityCapes(net: NexoraNet): void {
  const file = (id: string) => crystalPath('cosmetics', 'community', `${id}.png`)

  /** An approved cape's picture: from this PC, else from the server. Null when it is gone or isn't the one the id names. */
  async function picture(id: unknown): Promise<string | null> {
    if (typeof id !== 'string' || !ID.test(id)) return null
    try {
      const kept = fs.readFileSync(file(id))
      if (isCape(id, kept)) return PNG + kept.toString('base64')
    } catch { /* not here yet */ }
    const res = await fetch(`${server}/cape/${id}`, { signal: AbortSignal.timeout(15000) }).catch(() => null)
    if (!res?.ok || Number(res.headers.get('content-length')) > MAX_BYTES) return null
    const bytes = Buffer.from(await res.arrayBuffer())
    if (!isCape(id, bytes)) return null
    fs.mkdirSync(path.dirname(file(id)), { recursive: true })
    fs.writeFileSync(file(id), bytes)
    return PNG + bytes.toString('base64')
  }

  ipcMain.handle('community:capes', async () => {
    const res = await fetch(`${server}/capes`, { signal: AbortSignal.timeout(10000) }).catch(() => null)
    const list = res?.ok ? (await res.json().catch(() => null) as any)?.capes : null
    return Array.isArray(list) ? list.filter(c => ID.test(c?.id) && typeof c.name === 'string' && typeof c.by === 'string') : null
  })
  ipcMain.handle('community:picture', (_e, id: unknown) => picture(id).catch(() => null))
  /** What waits for the team (empty for everyone else) and what this account handed in. */
  ipcMain.handle('community:desk', () => net.ask({ t: 'cape-list' }))
  /** A picture that isn't public yet: for the team and whoever handed it in. */
  ipcMain.handle('community:waitingPicture', async (_e, id: unknown) => {
    const answer = await net.ask({ t: 'cape-picture', cape: String(id) })
    return answer.ok && typeof answer.png === 'string' ? PNG + answer.png : null
  })
  ipcMain.handle('community:submit', (_e, name: unknown, dataUrl: unknown) => {
    if (typeof dataUrl !== 'string' || !dataUrl.startsWith(PNG)) return { ok: false, error: 'Dieses Bild lässt sich nicht einreichen.' }
    return net.ask({ t: 'cape-submit', name: String(name ?? ''), png: dataUrl.slice(PNG.length) })
  })
  ipcMain.handle('community:decide', (_e, id: unknown, yes: unknown, reason: unknown) => net.ask({ t: 'cape-decide', cape: String(id), yes: yes === true, reason }))
  ipcMain.handle('community:withdraw', (_e, id: unknown) => net.ask({ t: 'cape-withdraw', cape: String(id) }))
}
