import { t } from '../i18n/lang'
import http from 'http'
import { shell } from 'electron'
import type Store from 'electron-store'

/** Address of early-login/ on Cloudflare. Empty means nobody can open a beta. */
export const SERVER = 'https://blossom-helper.blossomclient.workers.dev'

/**
 * A beta only opens for players with the Early Access role on our Discord. The
 * sign-in happens in the browser; early-login/ checks the role and sends a
 * ticket back. At every start the bot looks whether the role is still there.
 */
export class EarlyAccess {
  ok = false
  private waiting: http.Server | null = null

  constructor(private store: Store) {}

  /** The server's answer, or null when it can't be reached. */
  private async ask(ticket: string): Promise<boolean | null> {
    try {
      const r = await fetch(`${SERVER}/check?ticket=${encodeURIComponent(ticket)}`, { signal: AbortSignal.timeout(8000) })
      return r.ok ? (await r.json() as { ok?: boolean }).ok === true : null
    } catch { return null }
  }

  /** Checks the saved ticket. Without internet, one that hasn't run out is enough. */
  async check(): Promise<boolean> {
    const ticket = String(this.store.get('earlyTicket') ?? '')
    this.ok = !!SERVER && parseInt(ticket) > Date.now() && (await this.ask(ticket)) !== false
    return this.ok
  }

  /** Discord roles like the ranks in the client: the bot checks both proofs and gives them. */
  async syncRoles(code: string): Promise<void> {
    const ticket = String(this.store.get('earlyTicket') ?? '')
    if (!SERVER || !(parseInt(ticket) > Date.now())) return
    await fetch(`${SERVER}/roles?ticket=${encodeURIComponent(ticket)}&code=${encodeURIComponent(code)}`, { signal: AbortSignal.timeout(15000) }).catch(() => null)
  }

  /** A pass for five minutes with which our server may read this player's public Discord profile. */
  async cardPass(): Promise<string | null> {
    const ticket = String(this.store.get('earlyTicket') ?? '')
    if (!SERVER || !(parseInt(ticket) > Date.now())) return null
    try {
      const r = await fetch(`${SERVER}/card-pass`, { headers: { authorization: 'Bearer ' + ticket }, signal: AbortSignal.timeout(8000) })
      return r.ok ? String((await r.json() as { pass?: string }).pass ?? '') || null : null
    } catch { return null }
  }

  /** Opens the browser and answers once the ticket is there, or false after ten minutes. */
  login(): Promise<boolean> {
    this.waiting?.close()
    if (!SERVER) return Promise.resolve(false)
    return new Promise(resolve => {
      const server = this.waiting = http.createServer(async (req, res) => {
        const ticket = new URL(req.url ?? '/', 'http://127.0.0.1').searchParams.get('ticket')
        if (!ticket) { res.writeHead(404).end(); return }
        const ok = await this.ask(ticket) === true
        if (ok) { this.store.set('earlyTicket', ticket); this.ok = true }
        res.writeHead(200, { 'content-type': 'text/html; charset=utf-8', connection: 'close' })
        res.end(`<!doctype html><title>Blossom</title><body style="margin:0;min-height:100vh;display:grid;place-items:center;background:#120812;color:#fbf3f8;font:22px system-ui">${t(ok ? 'Fertig. Du kannst zurück zum Launcher.' : 'Das hat nicht geklappt. Versuch es im Launcher noch mal.')}`)
        resolve(ok)
        server.close()
      })
      const late = setTimeout(() => server.close(), 10 * 60_000)
      server.on('close', () => { clearTimeout(late); resolve(false) })
      server.on('error', () => resolve(false))
      server.listen(0, '127.0.0.1', () => shell.openExternal(`${SERVER}/login?app=${(server.address() as { port: number }).port}`))
    })
  }
}
