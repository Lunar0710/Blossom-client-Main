import fs from 'fs'
import path from 'path'
import { crystalRoot } from '../paths'
import { JarReader } from '../util/jarReader'

/**
 * Minecraft's own item pictures for the instance tiles. They come out of the game
 * files on this PC and are never part of the launcher; before the first download
 * there are none, and a tile shows its letter.
 */
let found: Record<string, string> | null = null

export function itemPictures(names: string[]): Record<string, string> {
  if (found) return found
  const root = path.join(crystalRoot(), 'versions')
  let jars: string[] = []
  try { jars = fs.readdirSync(root).map(v => path.join(root, v, `${v}.jar`)).filter(f => fs.existsSync(f)) } catch { return {} }
  // The newest download first: old versions lack some of the items.
  jars.sort((a, b) => fs.statSync(b).mtimeMs - fs.statSync(a).mtimeMs)
  const out: Record<string, string> = {}
  for (const jar of jars) {
    const missing = names.filter(n => !out[n] && /^(item|block)\/[a-z_]+$/.test(n))
    if (!missing.length) break
    try {
      const reader = new JarReader(jar)
      for (const n of missing) {
        const png = reader.read(`assets/minecraft/textures/${n}.png`)
        if (png) out[n] = `data:image/png;base64,${png.toString('base64')}`
      }
    } catch { /* half downloaded; the next one */ }
  }
  if (Object.keys(out).length) found = out
  return out
}
