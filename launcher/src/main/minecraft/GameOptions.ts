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
  entityDistanceScaling: '0.5', particles: '2', renderClouds: '"false"', renderDistance: '6', simulationDistance: '5',
  menuBackgroundBlurriness: '0', textureFiltering: '0', maxAnisotropyBit: '1',
}
/** What the first Lite (up to 2.0 Beta 9) had set: an instance already in Lite moves on from exactly these values. */
const FIRST_LITE: Record<string, string> = { entityDistanceScaling: '0.75', renderDistance: '8' }
const LITE_STEP = 2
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
  // Smooth lighting costs frames in every mode: off once, whoever wants it back turns it on in the game.
  const smoothOff = !store.get(`smoothLightOff.${instanceId}`)
  if (lite && !before) {
    for (const [key, value] of Object.entries(LITE)) {
      if (!(CAPPED.includes(key) && Number(now.get(key) ?? Infinity) <= Number(value))) set[key] = value
    }
  } else if (lite && before && Number(store.get(`liteStep.${instanceId}`) ?? 1) < LITE_STEP) {
    for (const [key, value] of Object.entries(LITE)) if (key in before ? now.get(key) === FIRST_LITE[key] : !CAPPED.includes(key)) set[key] = value
  } else if (!lite && before) Object.assign(set, before)
  if (smoothOff) set.ao = 'false'

  if (Object.keys(set).length) {
    const old = Object.fromEntries(Object.keys(set).map(k => [k, now.get(k) ?? null]))
    for (const [key, value] of Object.entries(set)) value === null ? now.delete(key) : now.set(key, value)
    fs.mkdirSync(gameDir, { recursive: true })
    fs.writeFileSync(file, [...now].map(([k, v]) => `${k}:${v}`).join('\n') + '\n')
    logger.info('client', `options.txt angepasst: ${Object.keys(set).join(', ')}`)
    // The values from before Lite, whichever step changed them.
    if (lite) store.set(`liteBefore.${instanceId}`, { ...old, ...before })
  }
  if (!lite && before) store.delete(`liteBefore.${instanceId}` as never)
  if (lite) store.set(`liteStep.${instanceId}`, LITE_STEP)
  store.set(`fpsUnlimited.${instanceId}`, true)
  store.set(`smoothLightOff.${instanceId}`, true)
}

/** Blossom Rust starts with everything that costs frames turned down, once per instance: also the ones from before. */
export function prepareRust(store: Store, instanceId: string, gameDir: string): void {
  if (store.get(`rustFast.${instanceId}`)) return
  const file = path.join(gameDir, 'options.txt'), now = read(file)
  for (const [key, value] of Object.entries({ ...LITE, renderDistance: '8' })) {
    if (!(CAPPED.includes(key) && Number(now.get(key) ?? Infinity) <= Number(value))) now.set(key, value)
  }
  fs.writeFileSync(file, [...now].map(([k, v]) => `${k}:${v}`).join('\n') + '\n')
  // The game reads the last line of a name.
  fs.appendFileSync(path.join(gameDir, 'blossom-extras.txt'), '\nfullbright:true\ndynamicLights:false\nzoom:true\nzoomKey:key.keyboard.c\n')
  store.set(`rustFast.${instanceId}`, true)
}
