import http from 'http'
import crypto from 'crypto'
import type { AuthProfile } from './AuthManager'
import { logger } from '../logs/Logger'

/**
 * Switching the account while the game keeps running. The launcher holds the logins; when a player picks
 * another of their accounts in the game, the game asks here and gets that one session.
 *
 * Only this PC can ask (127.0.0.1), and only a game this launcher started: each start gets a key of its
 * own, handed over in the game's environment, never in the command line, a file or a log. It ends with the game.
 */
type Pick = (uuid: string) => Promise<{ profile: AuthProfile | null; error?: string }>

export class AccountGate {
  private games = new Map<string, Pick>()
  private server: http.Server | null = null
  private port = 0

  /** The environment for one start of the game, and how to end it. */
  async open(pick: Pick): Promise<{ env: Record<string, string>; close: () => void }> {
    await this.listen()
    const key = crypto.randomBytes(32).toString('hex')
    this.games.set(key, pick)
    return {
      env: { BLOSSOM_ACCOUNT_PORT: String(this.port), BLOSSOM_ACCOUNT_KEY: key },
      close: () => {
        this.games.delete(key)
        if (!this.games.size) { this.server?.close(); this.server = null }
      },
    }
  }

  private listen(): Promise<void> {
    if (this.server) return Promise.resolve()
    const server = this.server = http.createServer((req, res) => { void this.answer(req, res) })
    return new Promise((resolve, reject) => {
      server.once('error', reject)
      server.listen(0, '127.0.0.1', () => { this.port = (server.address() as { port: number }).port; server.unref(); resolve() })
    })
  }

  private async answer(req: http.IncomingMessage, res: http.ServerResponse): Promise<void> {
    const end = (status: number, body: object) => { res.writeHead(status, { 'content-type': 'application/json', 'cache-control': 'no-store', connection: 'close' }); res.end(JSON.stringify(body)) }
    const pick = this.games.get(String(req.headers['x-blossom-key'] ?? ''))
    // A web page can reach this port too: it has no key, sends an Origin, or comes by another host name.
    if (!pick || req.method !== 'POST' || req.url !== '/switch' || req.headers.origin || req.headers.host !== `127.0.0.1:${this.port}`) return end(403, {})
    let body = ''
    for await (const chunk of req) { body += chunk; if (body.length > 200) return end(413, {}) }
    if (!/^[0-9a-fA-F-]{32,36}$/.test(body)) return end(400, {})
    try {
      const { profile, error } = await pick(body)
      if (!profile || error) return end(409, { error: error ?? 'Dieses Konto gibt es im Launcher nicht mehr.' })
      logger.info('launcher', `Konto im laufenden Spiel gewechselt zu ${profile.username}`)
      end(200, { name: profile.username, uuid: profile.uuid, session: profile.type === 'microsoft' ? profile.accessToken : '' })
    } catch (err) {
      logger.warn('launcher', 'Kontowechsel im Spiel fehlgeschlagen', String(err))
      end(500, { error: 'Der Launcher konnte das Konto nicht anmelden.' })
    }
  }
}
