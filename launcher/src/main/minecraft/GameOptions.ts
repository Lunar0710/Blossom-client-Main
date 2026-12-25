import fs from 'fs'
import path from 'path'
import type Store from 'electron-store'
import { logger } from '../logs/Logger'

/** Minecraft's own first-start values that hold the frame rate back, and what they become. 260 is "unlimited". */
const UNLIMITED: Record<string, [from: string, to: string]> = { enableVsync: ['true', 'false'], maxFps: ['120', '260'] }

/**
 * Blossom Lite: every picture setting that costs frames, turned down. graphicsMode is for versions
 * before 1.21.11, the ones it was split into for later ones; Minecraft skips keys it doesn't know.
 */
const LITE: Record<string, string> = {
  enableVsync: 'false', maxFps: '260', graphicsMode: '0', graphicsPreset: '"custom"', improvedTransparency: 'false', cutoutLeaves: 'false',
  vignette: 'false', weatherRadius: '3', chunkSectionFadeInTime: '0.0', ao: 'false', biomeBlendRadius: '0', entityShadows: 'false',
  entityDistanceScaling: '0.75', particles: '2', renderClouds: '"false"', renderDistance: '8', simulationDistance: '5',
}
/** Distances only ever go down: someone who already plays on 6 chunks keeps them. */
const CAPPED = ['renderDistance', 'simulationDistance', 'entityDistanceScaling']

type Values = Record<string, string | null>

function read(file: string): Map<string, string> {
  let text = ''
  try { text = fs.readFileSync(file, 'utf8') } catch { /* before the first start */ }
  return new Map(text.split(/\r?\n/).filter(l => l.includes(':')).map(l => [l.slice(0, l.indexOf(':')), l.slice(l.indexOf(':') + 1)]))
}

/**
 * Prepares options.txt before a start. Each step runs once per instance, so whatever the player
 * changes in the game afterwards stays; leaving Lite puts the old picture settings back.
 */
export function prepareOptions(store: Store, instanceId: string, gameDir: string, lite: boolean): void {
  const file = path.join(gameDir, 'options.txt')
  const now = read(file)
  const set: Values = {}
  const before = store.get(`liteBefore.${instanceId}`) as Values | undefined
  if (!store.get(`fpsUnlimited.${instanceId}`)) {
    for (const [key, [from, to]] of Object.entries(UNLIMITED)) if ((now.get(key) ?? from) === from) set[key] = to
  }
  if (lite && !before) {
    for (const [key, value] of Object.entries(LITE)) {
      if (!(CAPPED.includes(key) && Number(now.get(key) ?? Infinity) <= Number(value))) set[key] = value
    }
  } else if (!lite && before) Object.assign(set, before)

  if (Object.keys(set).length) {
    const old = Object.fromEntries(Object.keys(set).map(k => [k, now.get(k) ?? null]))
    for (const [key, value] of Object.entries(set)) value === null ? now.delete(key) : now.set(key, value)
    fs.mkdirSync(gameDir, { recursive: true })
    fs.writeFileSync(file, [...now].map(([k, v]) => `${k}:${v}`).join('\n') + '\n')
    logger.info('client', `options.txt angepasst: ${Object.keys(set).join(', ')}`)
    if (lite && !before) store.set(`liteBefore.${instanceId}`, old)
  }
  if (!lite && before) store.delete(`liteBefore.${instanceId}` as never)
  store.set(`fpsUnlimited.${instanceId}`, true)
}
