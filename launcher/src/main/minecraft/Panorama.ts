import fs from 'fs'
import path from 'path'
import crypto from 'crypto'
import { crystalRoot } from '../paths'
import { JarReader } from '../util/jarReader'

/**
 * The title-screen panorama of a Minecraft version, for the start banner:
 * all six faces of the cube around the camera (0 ahead, 1 right, 2 behind,
 * 3 left, 4 up, 5 down). Newer versions ship the real images as assets (the
 * jar only holds tiny placeholders), older ones inside the jar. Nothing is
 * downloaded: a version that was never started has no panorama yet.
 */

const FACES = [0, 1, 2, 3, 4, 5]
const ENTRY = (i: number) => `minecraft/textures/gui/title/background/panorama_${i}.png`
const cache = new Map<string, string[] | null>()

function fromAssets(versionId: string): Buffer[] | null {
  const root = crystalRoot()
  try {
    const versionJson = JSON.parse(fs.readFileSync(path.join(root, 'versions', versionId, `${versionId}.json`), 'utf8'))
    const indexId = versionJson.assetIndex?.id
    if (!indexId) return null
    const objects = JSON.parse(fs.readFileSync(path.join(root, 'assets', 'indexes', `${indexId}.json`), 'utf8')).objects || {}
    const faces = FACES.map(i => {
      const hash: string | undefined = objects[ENTRY(i)]?.hash
      if (!hash) return null
      const file = path.join(root, 'assets', 'objects', hash.slice(0, 2), hash)
      return fs.existsSync(file) ? fs.readFileSync(file) : null
    })
    return faces.every(Boolean) ? faces as Buffer[] : null
  } catch { return null }
}

function fromJar(versionId: string): Buffer[] | null {
  const jar = path.join(crystalRoot(), 'versions', versionId, `${versionId}.jar`)
  if (!fs.existsSync(jar)) return null
  try {
    const reader = new JarReader(jar)
    const faces = FACES.map(i => reader.read('assets/' + ENTRY(i)))
    // The placeholders in newer jars are a few dozen bytes.
    return faces.every(f => f && f.length > 1024) ? faces as Buffer[] : null
  } catch { return null }
}

/** Six data URLs (faces 0 to 5: ahead, right, behind, left, up, down), or null when the version has none on this PC. */
export function panoramaFor(versionId: string): string[] | null {
  if (!/^[\w.\-]+$/.test(versionId)) return null
  if (cache.has(versionId)) return cache.get(versionId)!
  const faces = fromAssets(versionId) || fromJar(versionId)
  const urls = faces ? faces.map(b => `data:image/png;base64,${b.toString('base64')}`) : null
  // Only a hit is kept: the version may be downloaded later in this session.
  if (urls) cache.set(versionId, urls)
  return urls
}

/** The cherry grove of 1.20's title screen, by content hash. The launcher shows it whatever version is chosen. */
const GROVE = [
  'f228a4964175f885b334033c5e5cf12bf62421d0', '28389e89137ba4ed2578c6748b23543759580b06',
  '28ed5175e545a92757ec60a2cc05e4599dd3e96a', '29ef924f1bb2a66ec35aa032ca8ab59431a2ebf6',
  'dbd2a426590ecbbbe2ee416d8fa00e1cac800008', '344a480830217004a601358cb2bdbb4ccccf88a9',
]
let grove: Promise<string[] | null> | null = null

/** Kept in the normal asset store, so it is fetched from Mojang once (2 MB). Null when offline on the first start. */
export function groveFaces(): Promise<string[] | null> {
  grove ??= Promise.all(GROVE.map(async hash => {
    const file = path.join(crystalRoot(), 'assets', 'objects', hash.slice(0, 2), hash)
    let data = fs.existsSync(file) ? fs.readFileSync(file) : null
    if (!data) {
      const res = await fetch(`https://resources.download.minecraft.net/${hash.slice(0, 2)}/${hash}`, { signal: AbortSignal.timeout(15000) })
      data = Buffer.from(await res.arrayBuffer())
      if (crypto.createHash('sha1').update(data).digest('hex') !== hash) throw new Error('panorama hash')
      fs.mkdirSync(path.dirname(file), { recursive: true })
      fs.writeFileSync(file, data)
    }
    return `data:image/png;base64,${data.toString('base64')}`
  })).catch(() => { grove = null; return null })
  return grove
}
