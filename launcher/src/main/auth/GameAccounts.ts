import fs from 'fs'
import path from 'path'
import { logger } from '../logs/Logger'

/**
 * Switching the account from inside the game. The game only ever sees names:
 * it reads .blossom/accounts.json, writes the wanted id to
 * .blossom/switch-account.json and closes. The launcher, which keeps the
 * logins, then starts the same instance again on that account.
 */
const FOLDER = '.blossom', LIST = 'accounts.json', REQUEST = 'switch-account.json'

/** A request older than this belongs to an earlier session (the launcher was closed then). */
const FRESH_MS = 3 * 60 * 1000

type Account = { uuid: string; username: string; type: string }

export function offerAccounts(gameDir: string, accounts: Account[], active: string): void {
  try {
    const dir = path.join(gameDir, fs.existsSync(path.join(gameDir, FOLDER)) || !fs.existsSync(path.join(gameDir, '.crystal')) ? FOLDER : '.crystal')
    fs.mkdirSync(dir, { recursive: true })
    fs.rmSync(path.join(dir, REQUEST), { force: true })
    fs.writeFileSync(path.join(dir, LIST), JSON.stringify(accounts.map(a => ({ uuid: a.uuid, name: a.username, active: a.uuid === active }))))
  } catch (err) {
    logger.warn('launcher', 'Kontoliste fürs Spiel konnte nicht geschrieben werden', String(err))
  }
}

/** The account picked in the game and the server it was on; null when it closed for another reason. */
export function takeAccountSwitch(gameDir: string, accounts: Account[]): { uuid: string; server?: string } | null {
  for (const folder of [FOLDER, '.crystal']) {
    const file = path.join(gameDir, folder, REQUEST)
    try {
      if (!fs.existsSync(file)) continue
      const age = Date.now() - fs.statSync(file).mtimeMs
      const wish = JSON.parse(fs.readFileSync(file, 'utf8'))
      fs.rmSync(file, { force: true })
      const account = accounts.find(a => a.uuid === wish?.uuid)
      if (!account || age > FRESH_MS) return null
      logger.info('launcher', `Konto im Spiel gewechselt zu ${account.username}`)
      return { uuid: account.uuid, server: typeof wish.server === 'string' ? wish.server : undefined }
    } catch (err) {
      logger.warn('launcher', 'Kontowechsel aus dem Spiel nicht lesbar', String(err))
    }
  }
  return null
}
