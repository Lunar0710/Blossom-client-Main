import { HD_ART } from './hdCapes'
import { MEME_CAPES } from './memeCapes'
import { ANIMATED_ART, ANIMATION_FRAMES, type AnimatedPainter } from './animatedCapes'
import { meetsRank, type RankId } from './ranks'

export type CapeCategory = 'animated' | 'art' | 'memes'

type Painter = (ctx: CanvasRenderingContext2D, w: number, h: number) => void

export interface CapeDef {
  id: string
  name: string
  category: CapeCategory
  paint: Painter
  glow?: string
  /** Omitted = free for everyone. */
  requiredRank?: RankId
  /** Only this exact rank (and the Owner) may use it, instead of this rank and everything above. */
  exactRank?: boolean
  /** Animated capes: draws the moment t (0..1) of a seamless loop, in 160x256 space. */
  animate?: AnimatedPainter
  /** Resolution multiplier for detailed (non-pixel) capes: the painter gets a 10*hd x 16*hd canvas. */
  hd?: number
}

// A Minecraft cape texture is 64x32, but only the 10x16 block at (1,1) is the
// face other players actually see. Painters therefore compose in a 10x16 space
// and the sheet is assembled around that — painting the full sheet directly
// would put most of a design outside the visible area.
const TEX_W = 64
const TEX_H = 32
const CAPE_W = 10
const CAPE_H = 16

const textureCache = new Map<string, string>()

export function capeTextureUrl(cape: CapeDef): string {
  const cached = textureCache.get(cape.id)
  if (cached) return cached
  const url = drawCapeTexture(cape, cape.hd ?? 1)
  textureCache.set(cape.id, url)
  return url
}

/**
 * The cape texture at most `maxK` times 64x32, not kept in memory. For the
 * picture cache other players' capes are shown from in game (capeCache.ts).
 */
export function renderCapeTexture(cape: CapeDef, maxK: number): string {
  return drawCapeTexture(cape, Math.min(cape.hd ?? 1, maxK))
}

function drawCapeTexture(cape: CapeDef, k: number): string {
  // Design pass at the cape's real resolution (times k for detailed capes).
  const design = document.createElement('canvas')
  design.width = CAPE_W * k
  design.height = CAPE_H * k
  const designCtx = design.getContext('2d')!
  designCtx.imageSmoothingEnabled = k > 1
  cape.paint(designCtx, CAPE_W * k, CAPE_H * k)
  return sheetFromDesign(design, k)
}

/**
 * Lays a finished cape face (10:16) out as a Minecraft cape texture: 64x32
 * times k. Shared by built-in capes and pictures turned into capes.
 */
function sheetFromDesign(design: HTMLCanvasElement, k: number): string {
  return sheetCanvas(design, k).toDataURL('image/png')
}

function sheetCanvas(design: HTMLCanvasElement, k: number): HTMLCanvasElement {

  const sheet = document.createElement('canvas')
  sheet.width = TEX_W * k
  sheet.height = TEX_H * k
  const ctx = sheet.getContext('2d')!
  ctx.imageSmoothingEnabled = k > 1

  // Stretch the design across the sheet first so the thin edge strips (top,
  // bottom and sides of the cape) pick up matching colours instead of showing
  // transparent pixels.
  ctx.drawImage(design, 0, 0, TEX_W * k, TEX_H * k)

  // Outside face — the one everyone sees.
  ctx.drawImage(design, k, k)

  // Inside face, mirrored so the design reads correctly from the back.
  ctx.save()
  ctx.translate((12 + CAPE_W) * k, k)
  ctx.scale(-1, 1)
  ctx.drawImage(design, 0, 0)
  ctx.restore()

  return sheet
}

/** One animation frame of an animated cape as a cape texture canvas (64x32 times k). */
function animatedFrame(cape: CapeDef, t: number, k: number): HTMLCanvasElement {
  const design = document.createElement('canvas')
  design.width = CAPE_W * k
  design.height = CAPE_H * k
  const ctx = design.getContext('2d')!
  ctx.imageSmoothingEnabled = true
  // The painters work in the 160x256 space of the HD capes.
  ctx.scale((CAPE_W * k) / 160, (CAPE_H * k) / 256)
  cape.animate!(ctx, 160, 256, t)
  return sheetCanvas(design, k)
}

const frameCache = new Map<string, string[]>()

/** Every frame as its own cape texture, for the launcher's 3D preview. */
export function capeFrameUrls(cape: CapeDef, k = 8): string[] {
  if (!cape.animate) return []
  const key = cape.id + '@' + k
  const cached = frameCache.get(key)
  if (cached) return cached
  const urls = Array.from({ length: ANIMATION_FRAMES }, (_, i) => animatedFrame(cape, i / ANIMATION_FRAMES, k).toDataURL('image/png'))
  frameCache.set(key, urls)
  return urls
}

/** All frames stacked top to bottom in one PNG: what the game reads for an animated cape. */
export function capeAnimationStrip(cape: CapeDef, k = 8): string {
  const strip = document.createElement('canvas')
  strip.width = TEX_W * k
  strip.height = TEX_H * k * ANIMATION_FRAMES
  const ctx = strip.getContext('2d')!
  for (let i = 0; i < ANIMATION_FRAMES; i++) {
    ctx.drawImage(animatedFrame(cape, i / ANIMATION_FRAMES, k), 0, TEX_H * k * i)
  }
  return strip.toDataURL('image/png')
}

/** Sheet width/height 2:1 means the file already is a cape texture. */
export function isCapeTexture(width: number, height: number): boolean {
  return Math.abs(width / height - 2) < 0.05
}

/**
 * Turns any picture into a detailed HD cape (1024x512 texture): the picture is
 * cropped to the cape's 10:16 shape around its centre, like a phone wallpaper.
 */
export function pictureToCapeTexture(img: HTMLImageElement): string {
  const k = 16
  const design = document.createElement('canvas')
  design.width = CAPE_W * k
  design.height = CAPE_H * k
  const ctx = design.getContext('2d')!
  ctx.imageSmoothingQuality = 'high'
  const targetRatio = CAPE_W / CAPE_H
  const ratio = img.naturalWidth / img.naturalHeight
  let sw = img.naturalWidth, sh = img.naturalHeight, sx = 0, sy = 0
  if (ratio > targetRatio) { sw = sh * targetRatio; sx = (img.naturalWidth - sw) / 2 }
  else { sh = sw / targetRatio; sy = (img.naturalHeight - sh) / 2 }
  ctx.drawImage(img, sx, sy, sw, sh, 0, 0, design.width, design.height)
  return sheetFromDesign(design, k)
}

/** What others see of an uploaded cape: the front, cut out of its texture. Other pictures stay as they are. */
export async function customCapeFront(url: string): Promise<string> {
  const img = new Image()
  img.src = url
  await img.decode()
  if (!isCapeTexture(img.naturalWidth, img.naturalHeight)) return url
  const k = img.naturalWidth / TEX_W, s = Math.max(1, Math.round(16 / k))
  const out = document.createElement('canvas')
  out.width = CAPE_W * k * s
  out.height = CAPE_H * k * s
  const ctx = out.getContext('2d')!
  ctx.imageSmoothingEnabled = false
  ctx.drawImage(img, k, k, CAPE_W * k, CAPE_H * k, 0, 0, out.width, out.height)
  return out.toDataURL('image/png')
}

/** Scaled-up preview of just the visible face, for the picker tiles. */
export function capePreviewUrl(cape: CapeDef, scale = 8): string {
  const key = `${cape.id}@${scale}`
  const cached = textureCache.get(key)
  if (cached) return cached

  const k = cape.hd ?? 1
  const design = document.createElement('canvas')
  design.width = CAPE_W * k
  design.height = CAPE_H * k
  const designCtx = design.getContext('2d')!
  designCtx.imageSmoothingEnabled = k > 1
  cape.paint(designCtx, CAPE_W * k, CAPE_H * k)

  const out = document.createElement('canvas')
  out.width = CAPE_W * scale
  out.height = CAPE_H * scale
  const ctx = out.getContext('2d')!
  ctx.imageSmoothingEnabled = k > 1
  ctx.drawImage(design, 0, 0, out.width, out.height)

  const url = out.toDataURL('image/png')
  textureCache.set(key, url)
  return url
}

export const BUILTIN_CAPES: CapeDef[] = [
  ...ANIMATED_ART.map((a, i): CapeDef => ({
    id: `animated-${i}`, name: a.name, category: 'animated', glow: a.glow, hd: 16, requiredRank: 'crystal_plus',
    animate: a.animate, paint: (ctx, w, h) => { ctx.save(); ctx.scale(w / 160, h / 256); a.animate(ctx, 160, 256, 0); ctx.restore() },
  })),
  ...HD_ART.map((a, i): CapeDef => ({
    id: `art-${i}`, name: a.name, category: 'art', paint: a.paint, glow: a.glow, hd: 16,
  })),
  ...MEME_CAPES.map((a): CapeDef => ({
    id: a.id, name: a.name, category: 'memes', paint: a.paint, animate: a.animate, glow: a.glow, hd: 16, requiredRank: 'crystal_plus',
  })),
]

/** Whether a player with `rank` may equip this cape. */
export function canUseCape(rank: RankId | null | undefined, cape: CapeDef): boolean {
  if (!cape.requiredRank) return true
  if (!rank) return false
  if (cape.exactRank) return rank === 'owner' || rank === cape.requiredRank
  return meetsRank(rank, cape.requiredRank)
}

export const CAPE_CATEGORIES: { id: CapeCategory; label: string }[] = [
  { id: 'animated', label: 'Animiert (Blossom+)' },
  { id: 'art', label: 'HD' },
  { id: 'memes', label: 'Memes (Blossom+)' },
]
