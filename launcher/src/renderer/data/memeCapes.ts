// The La Piece cape (Blossom+): the game's own lapis in front of blue light. Drawn in 160x256 space.

type Ctx = CanvasRenderingContext2D

const W = 160, H = 256, TAU = Math.PI * 2
let g: Ctx, seed = 1

function rnd() { seed = (seed * 1664525 + 1013904223) >>> 0; return seed / 4294967296 }
function round(x: number, y: number, r0: number, r1: number, ...stops: string[]) { const f = g.createRadialGradient(x, y, r0, x, y, r1); stops.forEach((c, i) => f.addColorStop(i / (stops.length - 1), c)); return f }
function soft(x: number, y: number, r: number, c: string) { g.fillStyle = round(x, y, 0, r, c, 'transparent'); g.fillRect(x - r, y - r, r * 2, r * 2) }
/** A room out of focus, like the background of a phone picture. */
function room(a: string, b: string, spots: string[]) {
  const f = g.createLinearGradient(0, 0, 40, H); f.addColorStop(0, a); f.addColorStop(1, b); g.fillStyle = f; g.fillRect(0, 0, W, H)
  spots.forEach((c, i) => { for (let k = 0; k < 3; k++) { g.globalAlpha = 0.35; soft(rnd() * W, rnd() * H * 0.8, 24 + rnd() * 46 + i * 4, c) } }); g.globalAlpha = 1
}
/** Dark corners and a little grain over everything. */
function lens() {
  g.fillStyle = round(80, 120, 60, 175, 'rgba(0,0,0,0)', 'rgba(0,0,0,.5)'); g.fillRect(0, 0, W, H)
  for (let i = 0; i < 2200; i++) { g.fillStyle = rnd() > 0.5 ? 'rgba(255,255,255,.045)' : 'rgba(0,0,0,.06)'; g.fillRect(rnd() * W, rnd() * H, 1.2, 1.2) }
}
function words(text: string, y: number, size: number, ink: string) {
  g.font = `${size}px Impact, "Arial Black", sans-serif`; const w = g.measureText(text).width; if (w > 146) g.font = `${size * 146 / w}px Impact, "Arial Black", sans-serif`
  g.textAlign = 'center'; g.textBaseline = 'middle'; g.lineJoin = 'round'; g.lineWidth = Math.max(3, size * 0.16); g.strokeStyle = '#08060a'; g.strokeText(text, 80, y); g.fillStyle = ink; g.fillText(text, 80, y)
}

const LAPIS = ['......####......', '....##5543##....', '...#55443322#...', '..#5544433221#..', '..#5443243221#..', '.#544332233211#.', '.#443322443211#.', '.#4332245432111#', '#43322344321131#', '#33221233221121#', '.#322112211211#.', '.#221131112111#.', '..#1111211111#..', '...##11111##....', '.....#####......']
/** The game's own item, read out of the Minecraft files on this PC (ItemPictures.ts); without them a drawn one. */
let item: HTMLImageElement | null = null
function lapis(cx: number, cy: number, p: number) {
  if (item) {
    const size = 17.5 * p
    g.save(); g.imageSmoothingEnabled = false; g.shadowColor = 'rgba(4,10,44,.9)'; g.shadowBlur = p * 3; g.shadowOffsetX = g.shadowOffsetY = p
    g.drawImage(item, cx - size / 2, cy - size / 2, size, size); g.restore()
    return
  }
  const ink: Record<string, string> = { '#': '#0a1547', 1: '#17309a', 2: '#2347cc', 3: '#3767ee', 4: '#6594ff', 5: '#b3ccff' }, x0 = cx - 8 * p, y0 = cy - 7.5 * p
  for (let z = p * 1.6; z > 0; z -= 0.6) LAPIS.forEach((r, j) => [...r].forEach((k, i) => { if (k !== '.') { g.fillStyle = z > p ? '#060d33' : '#0c1c66'; g.fillRect(x0 + i * p + z, y0 + j * p + z, p + 0.3, p + 0.3) } }))
  LAPIS.forEach((r, j) => [...r].forEach((k, i) => { if (k !== '.') { g.fillStyle = ink[k]; g.fillRect(x0 + i * p, y0 + j * p, p + 0.3, p + 0.3) } }))
}
function rays(x: number, y: number, c: string, n = 16) { g.save(); g.translate(x, y); for (let i = 0; i < n; i++) { g.rotate(TAU / n); const f = g.createLinearGradient(0, 0, 0, -210); f.addColorStop(0, c); f.addColorStop(1, 'transparent'); g.fillStyle = f; g.beginPath(); g.moveTo(0, 0); g.lineTo(-13, -210); g.lineTo(13, -210); g.fill() } g.restore() }

/** Capes are painted without waiting, so the item is read once before the first page shows. */
export async function loadCapeArt(): Promise<void> {
  const own: Record<string, string> = await Promise.resolve((window as any).crystal?.getItemPictures?.(['item/lapis_lazuli'])).catch(() => null) ?? {}
  const url = own['item/lapis_lazuli']
  if (!url) return
  const image = new Image()
  image.src = url
  await image.decode().then(() => { item = image }).catch(() => {})
}

/** Needed many times (tiles, frames), so it is painted once. */
let done: HTMLCanvasElement | null = null
function laPiece(): HTMLCanvasElement {
  if (done) return done
  done = document.createElement('canvas'); done.width = W * 2; done.height = H * 2; g = done.getContext('2d')!; g.scale(2, 2); seed = 7
  room('#071238', '#0b1f66', ['#2f5fff', '#6b9aff']); rays(80, 122, 'rgba(110,160,255,.42)'); soft(80, 122, 96, 'rgba(120,170,255,.85)'); lapis(78, 122, 7.4); lens(); words('LA PIECE', 222, 40, '#dfe9ff')
  return done
}

export const MEME_CAPES = [{
  id: 'meme-lapiece', name: 'La Piece', glow: '#3f7bff',
  paint: (ctx: Ctx, w: number, h: number) => { ctx.save(); ctx.imageSmoothingEnabled = true; ctx.imageSmoothingQuality = 'high'; ctx.drawImage(laPiece(), 0, 0, w, h); ctx.restore() },
}]
