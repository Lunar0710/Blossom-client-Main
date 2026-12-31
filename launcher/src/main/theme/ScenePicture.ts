import fs from 'fs'

/** A picture or a film found inside a scene wallpaper. */
export interface Found { kind: 'jpg' | 'png' | 'mp4'; data: Buffer; width: number; height: number }

const LARGEST = 80 * 1024 * 1024

/**
 * Wallpaper Engine scenes are one scene.pkg: a list of names, then the files. The textures in it
 * (.tex) often are an ordinary JPEG, PNG or MP4 behind a header; the biggest of those in a
 * desktop's shape is the background. Null when a scene is built from packed textures instead,
 * which shows in one of those being larger.
 * The files come from the workshop, so every number read is checked before it is used.
 */
export function scenePicture(file: string): Found | null {
  const fd = fs.openSync(file, 'r')
  try {
    const size = fs.fstatSync(fd).size
    const read = (at: number, length: number) => {
      if (at < 0 || length < 0 || at + length > size) throw new Error('outside the file')
      const out = Buffer.alloc(length)
      fs.readSync(fd, out, 0, length, at)
      return out
    }
    let at = 0
    const int = () => { const v = read(at, 4).readInt32LE(0); at += 4; return v }
    const text = () => {
      const length = int()
      if (length < 0 || length > 4096) throw new Error('no scene package')
      const v = read(at, length).toString('utf8'); at += length; return v
    }
    if (!text().startsWith('PKGV')) return null
    const count = int()
    if (count < 0 || count > 20000) return null
    const textures: { offset: number; length: number }[] = []
    for (let i = 0; i < count; i++) {
      const name = text(), offset = int(), length = int()
      if (name.endsWith('.tex')) textures.push({ offset, length })
    }
    let packed = 0
    let best: { at: number; length: number; kind: Found['kind']; width: number; height: number } | null = null
    for (const t of textures) {
      const head = read(at + t.offset, Math.min(t.length, 128)), found = header(head)
      if (!found) packed = Math.max(packed, colourArea(head))
      if (!found || found.start + found.length > t.length || found.length > LARGEST) continue
      const shape = found.width / found.height
      if (found.width < 1000 || shape < 1.3 || shape > 2.7) continue
      // Next to no bytes for its size is a plain colour, laid over the real thing.
      if (found.kind !== 'mp4' && found.length < found.width * found.height * 0.03) continue
      if (!best || found.length > best.length) best = { at: at + t.offset + found.start, length: found.length, kind: found.kind, width: found.width, height: found.height }
    }
    if (!best || best.width * best.height < packed) return null
    return { kind: best.kind, data: read(best.at, best.length), width: best.width, height: best.height }
  } catch {
    return null
  } finally {
    fs.closeSync(fd)
  }
}

/** The pixels of a packed texture with colours; masks have one or two channels (formats 8 and 9). */
function colourArea(b: Buffer): number {
  if (b.length < 100 || b.toString('latin1', 0, 4) !== 'TEXV' || b.readInt32LE(18) > 7) return 0
  const width = b.readInt32LE(34), height = b.readInt32LE(38)
  return width >= 1500 && width / height >= 1.3 ? width * height : 0
}

/** What a .tex holds when that is an ordinary file, and where it starts. */
function header(b: Buffer): { kind: Found['kind']; start: number; length: number; width: number; height: number } | null {
  if (b.length < 100 || b.toString('latin1', 0, 4) !== 'TEXV') return null
  const width = b.readInt32LE(34), height = b.readInt32LE(38), kind = b.toString('latin1', 46, 54)
  // Version 3 names the picture's format, version 4 says besides whether it is a film.
  let at = 55 + 4 + (kind === 'TEXB0003' ? 4 : kind === 'TEXB0004' ? 8 : 0)
  at += 20 // mipmaps, width, height, packed, unpacked size
  const length = b.readInt32LE(at), start = at + 4
  if (width <= 0 || height <= 0 || length <= 0 || start + 12 > b.length) return null
  const sign = b.toString('latin1', start, start + 8)
  const type = sign.startsWith('\xff\xd8\xff') ? 'jpg' : sign.startsWith('\x89PNG') ? 'png' : sign.endsWith('ftyp') ? 'mp4' : null
  return type && { kind: type, start, length, width, height }
}
