// La Piece and its family (Blossom+): one of the game's own items in front of coloured light, with a line below. Drawn in 160x256 space.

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
/** The game's own items, read out of the Minecraft files on this PC (ItemPictures.ts); without them lapis is drawn and the others show only their line. */
const items: Record<string, HTMLImageElement> = {}
/** An item sixteen pixels wide, each `p` big, turned by `turn`. */
function thing(image: HTMLImageElement, cx: number, cy: number, p: number, shade: string, turn = 0) {
  const size = 17.5 * p
  g.save(); g.translate(cx, cy); g.rotate(turn); g.imageSmoothingEnabled = false; g.shadowColor = shade; g.shadowBlur = p * 3; g.shadowOffsetX = g.shadowOffsetY = p
  g.drawImage(image, 0, 0, 16, 16, -size / 2, -size / 2, size, size); g.restore()
}
/** A block seen from its corner, from one texture for all three sides. */
function block(image: HTMLImageElement, cx: number, cy: number, r: number, shade: string) {
  const side = (a: number, b: number, c: number, d: number, dark: number) => {
    g.save(); g.transform(a, b, c, d, cx, cy); g.imageSmoothingEnabled = false; g.drawImage(image, 0, 0, 16, 16, 0, 0, 1.01, 1.01)
    g.fillStyle = `rgba(0,0,0,${dark})`; g.fillRect(0, 0, 1.01, 1.01); g.restore()
  }
  const x = r * 0.866, y = r * 0.5
  g.save(); g.shadowColor = shade; g.shadowBlur = 40; g.shadowOffsetY = 10; g.fillStyle = '#000'
  g.beginPath(); g.moveTo(cx, cy - r); g.lineTo(cx + x, cy - y); g.lineTo(cx + x, cy + y); g.lineTo(cx, cy + r); g.lineTo(cx - x, cy + y); g.lineTo(cx - x, cy - y); g.fill(); g.restore()
  side(x, -y, -x, -y, 0); side(-x, -y, 0, r, 0.22); side(x, -y, 0, r, 0.45)
}
function lapis(cx: number, cy: number, p: number) {
  if (items[LAPIS_ITEM]) return thing(items[LAPIS_ITEM], cx, cy, p, 'rgba(4,10,44,.9)')
  const ink: Record<string, string> = { '#': '#0a1547', 1: '#17309a', 2: '#2347cc', 3: '#3767ee', 4: '#6594ff', 5: '#b3ccff' }, x0 = cx - 8 * p, y0 = cy - 7.5 * p
  for (let z = p * 1.6; z > 0; z -= 0.6) LAPIS.forEach((r, j) => [...r].forEach((k, i) => { if (k !== '.') { g.fillStyle = z > p ? '#060d33' : '#0c1c66'; g.fillRect(x0 + i * p + z, y0 + j * p + z, p + 0.3, p + 0.3) } }))
  LAPIS.forEach((r, j) => [...r].forEach((k, i) => { if (k !== '.') { g.fillStyle = ink[k]; g.fillRect(x0 + i * p, y0 + j * p, p + 0.3, p + 0.3) } }))
}
function rays(x: number, y: number, c: string, n = 16) { g.save(); g.translate(x, y); for (let i = 0; i < n; i++) { g.rotate(TAU / n); const f = g.createLinearGradient(0, 0, 0, -210); f.addColorStop(0, c); f.addColorStop(1, 'transparent'); g.fillStyle = f; g.beginPath(); g.moveTo(0, 0); g.lineTo(-13, -210); g.lineTo(13, -210); g.fill() } g.restore() }

const LAPIS_ITEM = 'item/lapis_lazuli'

interface Meme {
  id: string; name: string; glow: string
  item: string; line: string; ink: string
  /** Background from top to bottom, then its spots of light. */
  room: [string, string]; spots: [string, string]
  /** Light behind the item, as "r,g,b". */
  light: string
  look?: 'block' | 'rain' | 'pair'
  turn?: number
}

const MEMES: Meme[] = [
  { id: 'meme-lapiece', name: 'La Piece', glow: '#3f7bff', item: LAPIS_ITEM, line: 'LA PIECE', ink: '#dfe9ff', room: ['#071238', '#0b1f66'], spots: ['#2f5fff', '#6b9aff'], light: '120,170,255' },
  { id: 'meme-tuff', name: 'Tuff', glow: '#9fb3a6', item: 'block/tuff', line: 'TUFF', ink: '#eef4ee', room: ['#0f1413', '#2b3632'], spots: ['#6f8a7e', '#a9c2b4'], light: '190,220,205', look: 'block' },
  { id: 'meme-totem', name: 'Nicht heute', glow: '#ffd23f', item: 'item/totem_of_undying', line: 'NICHT HEUTE', ink: '#fff3c2', room: ['#17300d', '#4a3a05'], spots: ['#59c135', '#ffd23f'], light: '255,220,90' },
  { id: 'meme-pearl', name: 'Und weg', glow: '#2fd6b0', item: 'item/ender_pearl', line: 'UND WEG', ink: '#d3fff3', room: ['#04161a', '#1b0a33'], spots: ['#14b89a', '#8b3ff0'], light: '70,230,190', look: 'rain' },
  { id: 'meme-gapple', name: 'Gapple', glow: '#ffb52e', item: 'item/golden_apple', line: 'GAPPLE', ink: '#fff0b8', room: ['#3a1503', '#6b3a05'], spots: ['#ff8a1f', '#ffd65c'], light: '255,205,90' },
  { id: 'meme-cook', name: 'Lass kochen', glow: '#ff6a2b', item: 'item/cooked_beef', line: 'LASS KOCHEN', ink: '#ffe3d0', room: ['#2b0703', '#6b1c06'], spots: ['#ff4d1f', '#ff9a3d'], light: '255,130,60', turn: -0.12 },
  { id: 'meme-bucket', name: 'MLG', glow: '#38b6ff', item: 'item/water_bucket', line: 'MLG', ink: '#e0f5ff', room: ['#032238', '#0a5a8c'], spots: ['#1f9dff', '#8fe0ff'], light: '140,215,255', turn: 0.3 },
  { id: 'meme-fish', name: 'Dicker Fisch', glow: '#ffcf3f', item: 'item/pufferfish', line: 'BLUB', ink: '#fff6c9', room: ['#04294a', '#0a7d8c'], spots: ['#19b5c9', '#ffd84a'], light: '255,225,110', look: 'rain' },
  { id: 'meme-sword', name: 'GG EZ', glow: '#c46bff', item: 'item/diamond_sword', line: 'GG EZ', ink: '#f1dcff', room: ['#14051f', '#3d0a3a'], spots: ['#8a2be2', '#ff4d8d'], light: '205,130,255', look: 'pair' },
]

/** Capes are painted without waiting, so the items are read once before the first page shows. */
export async function loadCapeArt(): Promise<void> {
  const names = MEMES.map(m => m.item)
  const own: Record<string, string> = await Promise.resolve((window as any).crystal?.getItemPictures?.(names)).catch(() => null) ?? {}
  await Promise.all(names.filter(n => own[n]).map(async n => {
    const image = new Image()
    image.src = own[n]
    await image.decode().then(() => { items[n] = image }).catch(() => {})
  }))
}

/** Needed many times (tiles, frames), so each is painted once. */
const done: Record<string, HTMLCanvasElement> = {}
function picture(m: Meme): HTMLCanvasElement {
  if (done[m.id]) return done[m.id]
  const canvas = done[m.id] = document.createElement('canvas'); canvas.width = W * 2; canvas.height = H * 2; g = canvas.getContext('2d')!; g.scale(2, 2); seed = 7
  const image = items[m.item], shade = 'rgba(0,0,0,.75)'
  room(m.room[0], m.room[1], m.spots); rays(80, 122, `rgba(${m.light},.42)`); soft(80, 122, 96, `rgba(${m.light},.85)`)
  if (m.item === LAPIS_ITEM) lapis(78, 122, 7.4)
  else if (image) {
    if (m.look === 'rain') [[26, 34, 1.7, -0.5], [128, 28, 2.2, 0.4], [140, 78, 1.4, -0.2], [18, 84, 1.3, 0.7], [30, 184, 2, 0.3], [134, 178, 1.7, -0.6]].forEach(([x, y, p, turn]) => { g.globalAlpha = 0.6; thing(image, x, y, p, shade, turn); g.globalAlpha = 1 })
    if (m.look === 'block') block(image, 80, 116, 66, shade)
    else if (m.look === 'pair') { g.save(); g.translate(160, 0); g.scale(-1, 1); thing(image, 80, 116, 7.2, shade); g.restore(); thing(image, 80, 116, 7.2, shade) }
    else thing(image, 80, 118, 7.4, shade, m.turn)
  }
  lens(); words(m.line, 222, 40, m.ink)
  return canvas
}

export const MEME_CAPES = MEMES.map(m => ({
  id: m.id, name: m.name, glow: m.glow,
  paint: (ctx: Ctx, w: number, h: number) => { ctx.save(); ctx.imageSmoothingEnabled = true; ctx.imageSmoothingQuality = 'high'; ctx.drawImage(picture(m), 0, 0, w, h); ctx.restore() },
}))
