// Capes of memes everybody knows (Blossom+). All of it is painted here, hair by hair: no photos,
// no faces of real people, no copied pictures. Everything is drawn in 160x256 space.

type Ctx = CanvasRenderingContext2D
type RGB = [number, number, number]
type Tint = (x: number, y: number) => RGB

const W = 160, H = 256, TAU = Math.PI * 2
let g: Ctx, seed = 1

function rnd() { seed = (seed * 1664525 + 1013904223) >>> 0; return seed / 4294967296 }
const hex = (c: string): RGB => [1, 3, 5].map(i => parseInt(c.slice(i, i + 2), 16)) as RGB
const mix = (a: RGB, b: RGB, t: number): RGB => a.map((v, i) => v + (b[i] - v) * Math.max(0, Math.min(1, t))) as RGB
const css = (c: RGB, light = 1, a = 1) => `rgba(${c.map(v => Math.max(0, Math.min(255, v * light)) | 0).join()},${a})`
const step = (a: number, b: number, x: number) => { const t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t) }
const inside = (x: number, y: number, cx: number, cy: number, rx: number, ry: number) => 1 - Math.hypot((x - cx) / rx, (y - cy) / ry)

// ---------------------------------------------------------------- pencils

function oval(x: number, y: number, rx: number, ry: number, c: string | CanvasGradient, rot = 0) { g.beginPath(); g.ellipse(x, y, rx, ry, rot, 0, TAU); g.fillStyle = c; g.fill() }
function shape(c: string | CanvasGradient, d: string) { g.fillStyle = c; g.fill(new Path2D(d)) }
function line(c: string, w: number, d: string) { g.strokeStyle = c; g.lineWidth = w; g.lineCap = g.lineJoin = 'round'; g.stroke(new Path2D(d)) }
function round(x: number, y: number, r0: number, r1: number, ...stops: string[]) { const f = g.createRadialGradient(x, y, r0, x, y, r1); stops.forEach((c, i) => f.addColorStop(i / (stops.length - 1), c)); return f }

/** One hair after another over an oval, lit from the upper left, combed away from (nx, ny). */
function fur(cx: number, cy: number, rx: number, ry: number, tint: Tint, o: { nx?: number; ny?: number; len?: number; thick?: number; square?: number } = {}) {
  const nx = o.nx ?? cx, ny = o.ny ?? cy - ry * 0.6, len = o.len ?? 6, pow = o.square ?? 2
  for (let i = 0, n = rx * ry * 1.5 * (o.thick ?? 1); i < n; i++) {
    const u = rnd() * 2 - 1, v = rnd() * 2 - 1, d = Math.abs(u) ** pow + Math.abs(v) ** pow
    if (d > 1) continue
    const x = cx + u * rx, y = cy + v * ry, a = Math.atan2(y - ny, x - nx) + (rnd() - 0.5) * 0.5, l = len * (0.6 + rnd() * 0.7)
    const light = (0.98 - u * 0.2 - v * 0.26) * (1 - d ** 3 * 0.3) * (0.82 + rnd() * 0.34)
    g.strokeStyle = css(tint(x, y), light, 0.85); g.lineWidth = 0.7 + rnd() * 0.7
    g.beginPath(); g.moveTo(x, y); g.lineTo(x + Math.cos(a) * l, y + Math.sin(a) * l); g.stroke()
  }
}
function base(cx: number, cy: number, rx: number, ry: number, c: RGB, square = 2) {
  g.beginPath()
  for (let i = 0; i < 60; i++) { const a = i / 60 * TAU, p = 2 / square; g.lineTo(cx + Math.sign(Math.cos(a)) * Math.abs(Math.cos(a)) ** p * rx, cy + Math.sign(Math.sin(a)) * Math.abs(Math.sin(a)) ** p * ry) }
  g.closePath(); g.fillStyle = css(c, 0.7); g.fill()
}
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
function words(text: string, y: number, size = 38, ink = '#fff', font = 'Impact, "Arial Black", sans-serif') {
  g.font = `${size}px ${font}`; const w = g.measureText(text).width; if (w > 146) g.font = `${size * 146 / w}px ${font}`
  g.textAlign = 'center'; g.textBaseline = 'middle'; g.lineJoin = 'round'; g.lineWidth = Math.max(3, size * 0.16); g.strokeStyle = '#08060a'; g.strokeText(text, 80, y); g.fillStyle = ink; g.fillText(text, 80, y)
}

// ---------------------------------------------------------------- coats

const tabby = (light: string, dark: string, white = '#f4efe8', cy = 128): Tint => {
  const l = hex(light), d = hex(dark), w = hex(white)
  return (x, y) => {
    const dx = Math.abs(x - 80), up = cy - y
    let s = up > 14 ? step(0.35, 0.8, Math.sin(dx * 0.42 + 1.4)) * step(12, 24, up) : step(0.3, 0.8, Math.sin(y * 0.36 - dx * 0.12)) * step(26, 40, dx)
    if (y > cy + 48) s = step(0.2, 0.8, Math.sin(y * 0.3 + dx * 0.05)) * 0.8
    const c = mix(l, d, s)
    return mix(c, w, Math.max(step(0, 0.35, inside(x, y, 80, cy + 26, 27, 22)), step(0, 0.4, inside(x, y, 80, cy + 96, 34, 60))))
  }
}
const plain = (c: string): Tint => { const v = hex(c); return () => v }
const tuxedo = (cy = 128): Tint => { const b: RGB = [44, 42, 48], w: RGB = [246, 243, 238]; return (x, y) => mix(b, w, Math.max(step(0, 0.2, inside(x, y, 80, cy + 26, 25, 21)), step(0, 0.2, inside(x, y, 80, cy + 2, 6, 28)), step(0, 0.2, inside(x, y, 80, cy + 92, 30, 56)))) }

// ---------------------------------------------------------------- faces

interface Eyes { iris?: string; pupil?: number; look?: [number, number]; lid?: number; wet?: boolean; shut?: 'happy' | 'calm'; r?: number; gap?: number }
function eye(x: number, y: number, s: number, o: Eyes) {
  const r = o.r ?? 12
  if (o.shut) { line('#17110f', 2.6, o.shut === 'happy' ? `M${x - r} ${y + 4}Q${x} ${y - 10} ${x + r} ${y + 4}` : `M${x - r} ${y - 2}Q${x} ${y + 9} ${x + r} ${y - 2}`); return }
  soft(x, y, r * 1.9, 'rgba(10,6,6,.55)')
  g.save(); g.beginPath(); g.ellipse(x, y, r * 1.08, r, s * -0.16, 0, TAU); g.fillStyle = '#120d0d'; g.fill(); g.beginPath(); g.ellipse(x, y, r * 0.98, r * 0.9, s * -0.16, 0, TAU); g.clip()
  const iris = hex(o.iris ?? '#d9b23a'); g.fillStyle = round(x, y + r * 0.3, 0, r * 1.2, css(iris, 1.45), css(iris), css(iris, 0.45)); g.fillRect(x - r * 1.2, y - r * 1.2, r * 2.4, r * 2.4)
  const [lx, ly] = o.look ?? [0, 0], px = x + lx * r * 0.5, py = y + ly * r * 0.5
  oval(px, py, r * (o.pupil ?? 0.5), r * Math.max(0.72, o.pupil ?? 0), '#070506')
  g.fillStyle = 'rgba(0,0,0,.35)'; g.fillRect(x - r * 1.2, y - r * 1.1, r * 2.4, r * 0.55)
  if (o.lid) { g.fillStyle = 'rgba(20,14,12,.96)'; g.fillRect(x - r * 1.3, y - r * 1.3, r * 2.6, r * (0.3 + o.lid * 1.7)) }
  else { oval(px - r * 0.3, py - r * 0.36, r * 0.24, r * 0.2, '#fff'); oval(px + r * 0.3, py + r * 0.34, r * 0.11, r * 0.1, 'rgba(255,255,255,.8)') }
  if (o.wet) { oval(px + r * 0.26, py - r * 0.4, r * 0.15, r * 0.13, '#fff'); g.fillStyle = 'rgba(190,226,255,.75)'; g.beginPath(); g.ellipse(x, y + r * 0.86, r * 0.9, r * 0.32, 0, 0, TAU); g.fill() }
  g.restore()
}
type Mouth = 'calm' | 'pop' | 'huh' | 'sad' | 'cry' | 'smile'
function muzzle(y: number, mouth: Mouth, nose = '#d98a86', k = 1) {
  const m = 80
  if (mouth === 'pop') {
    oval(m, y + 31 * k, 24 * k, 30 * k, '#1d0709'); g.fillStyle = round(m, y + 48 * k, 2, 26 * k, '#ff9aa2', '#c94f5e', '#3a0d13'); g.beginPath(); g.ellipse(m, y + 48 * k, 16 * k, 13 * k, 0, 0, TAU); g.fill()
    for (const s of [-1, 1]) { shape('#fffdf6', `M${m + s * 14 * k} ${y + 7 * k}l${s * -5 * k} 1l${s * 3 * k} ${9 * k}z`); shape('#efe9dc', `M${m + s * 12 * k} ${y + 57 * k}l${s * -4 * k} 0l${s * 2 * k} ${-7 * k}z`) }
  } else if (mouth === 'huh') { oval(m + 3, y + 20, 11, 9, '#1d0709', -0.25); oval(m + 4, y + 24, 7, 4, '#d4606c', -0.25) }
  else if (mouth === 'cry') { shape('#1d0709', `M${m - 17} ${y + 30}Q${m - 12} ${y + 10} ${m} ${y + 11}Q${m + 12} ${y + 10} ${m + 17} ${y + 30}Q${m} ${y + 20} ${m - 17} ${y + 30}z`); oval(m, y + 20, 7, 3.4, '#d4606c') }
  else {
    line('rgba(50,24,22,.85)', 2, `M${m} ${y + 4}V${y + 11}`)
    line('rgba(50,24,22,.85)', 2.2, mouth === 'sad' ? `M${m - 15} ${y + 22}Q${m - 8} ${y + 11} ${m} ${y + 11}Q${m + 8} ${y + 11} ${m + 15} ${y + 22}` : mouth === 'smile' ? `M${m - 22} ${y + 8}Q${m - 10} ${y + 24} ${m} ${y + 11}Q${m + 10} ${y + 24} ${m + 22} ${y + 8}` : `M${m - 14} ${y + 14}Q${m - 6} ${y + 20} ${m} ${y + 11}Q${m + 6} ${y + 20} ${m + 14} ${y + 14}`)
  }
  shape(css(hex(nose), 0.7), `M${m - 8} ${y - 5}Q${m} ${y - 9} ${m + 8} ${y - 5}Q${m + 6} ${y + 3} ${m} ${y + 6}Q${m - 6} ${y + 3} ${m - 8} ${y - 5}z`)
  shape(nose, `M${m - 6.4} ${y - 5}Q${m} ${y - 8} ${m + 6.4} ${y - 5}Q${m + 4} ${y + 1} ${m} ${y + 3}Q${m - 4} ${y + 1} ${m - 6.4} ${y - 5}z`); oval(m - 2, y - 4.4, 2, 1, 'rgba(255,255,255,.55)')
}
function whiskers(y: number) { for (const s of [-1, 1]) for (let i = 0; i < 4; i++) line('rgba(255,255,255,.75)', 0.7, `M${80 + s * 20} ${y + i * 3.4}Q${80 + s * 46} ${y - 8 + i * 6} ${80 + s * (70 - i * 2)} ${y - 6 + i * 9}`) }
function tears(y: number, gap: number) { for (const s of [-1, 1]) { const x = 80 + s * gap; line('rgba(170,216,255,.75)', 5, `M${x} ${y}Q${x + s * 7} ${y + 20} ${x + s * 5} ${y + 46}`); line('rgba(255,255,255,.85)', 1.2, `M${x - 1} ${y + 3}Q${x + s * 6} ${y + 20} ${x + s * 4} ${y + 40}`); oval(x + s * 5, y + 48, 4.4, 5.6, 'rgba(190,228,255,.9)'); oval(x + s * 5 - 1.4, y + 46, 1.2, 1.6, '#fff') } }

interface Cat { coat: Tint; under?: string; y?: number; eyes?: Eyes; mouth?: Mouth; nose?: string; body?: boolean; tilt?: number; ear?: string; wide?: number; back?: boolean; crying?: boolean }
function cat(o: Cat) {
  const y = o.y ?? 128, c = hex(o.under ?? '#6b5a4c'), rx = o.wide ?? 55, gap = o.eyes?.gap ?? 24
  if (o.body !== false) { base(80, y + 108, 60, 76, c); fur(80, y + 108, 60, 76, o.coat, { ny: y - 40, len: 9, thick: 0.8 }) }
  g.save(); g.translate(80, y + 30); g.rotate(o.tilt ?? 0); g.translate(-80, -y - 30)
  if (o.body !== false) soft(80, y + 50, 50, 'rgba(0,0,0,.5)')
  for (const s of [-1, 1]) { // ears: skin, fluff, and hair along both edges
    const ax = 80 + s * (rx - 4), bx = 80 + s * 12, tx = 80 + s * (rx - 8), ty = y - 78
    shape(css(o.coat(ax, y - 40), 0.72), `M${ax} ${y - 14}Q${ax + s * 5} ${y - 52} ${tx} ${ty}Q${80 + s * 26} ${y - 62} ${bx} ${y - 38}z`)
    if (!o.back) shape(o.ear ?? '#d99a92', `M${ax - s * 7} ${y - 24}Q${ax - s * 3} ${y - 52} ${tx - s * 2} ${ty + 12}Q${80 + s * 32} ${y - 56} ${80 + s * 22} ${y - 38}z`)
    for (let i = 0; i < 260; i++) { const t = rnd(), edge = rnd() > 0.45, x0 = edge ? ax + (tx - ax) * t : bx + (tx - bx) * t, y0 = edge ? y - 14 + (ty - y + 14) * t : y - 38 + (ty - y + 38) * t; g.strokeStyle = css(o.coat(x0, y - 60), 0.8 + rnd() * 0.4, 0.9); g.lineWidth = 0.8; g.beginPath(); g.moveTo(x0 + (rnd() - 0.5) * 4, y0); g.lineTo(x0 + s * (edge ? 2 : -1) * rnd() * 2 + (rnd() - 0.5) * 3, y0 - 3 - rnd() * 4); g.stroke() }
  }
  base(80, y, rx, 48, c, 2.25); fur(80, y, rx, 48, o.coat, { ny: y + 14, square: 2.25 })
  if (!o.back) {
    for (const s of [-1, 1]) { fur(80 + s * 13, y + 25, 16, 13, (x, yy) => mix(o.coat(x, yy), [255, 252, 246], 0.18), { ny: y + 12, nx: 80, len: 5 }); eye(80 + s * gap, y - 2, s, o.eyes ?? {}) }
    muzzle(y + 17, o.mouth ?? 'calm', o.nose); whiskers(y + 24); if (o.crying) tears(y + 9, gap)
  }
  g.restore()
}
function paws(y: number, tint: Tint, c: RGB, d = 26) { for (const s of [-1, 1]) { base(80 + s * d, y, 17, 13, c); fur(80 + s * d, y, 17, 13, tint, { len: 4 }); for (const k of [-5, 1, 7]) line('rgba(30,18,14,.6)', 1.3, `M${80 + s * d + k - 1} ${y + 3}v7`) } }

// ---------------------------------------------------------------- lapis

const LAPIS = ['......####......', '....##5543##....', '...#55443322#...', '..#5544433221#..', '..#5443243221#..', '.#544332233211#.', '.#443322443211#.', '.#4332245432111#', '#43322344321131#', '#33221233221121#', '.#322112211211#.', '.#221131112111#.', '..#1111211111#..', '...##11111##....', '.....#####......']
function lapis(cx: number, cy: number, p: number) {
  const ink: Record<string, string> = { '#': '#0a1547', 1: '#17309a', 2: '#2347cc', 3: '#3767ee', 4: '#6594ff', 5: '#b3ccff' }, x0 = cx - 8 * p, y0 = cy - 7.5 * p
  for (let z = p * 1.6; z > 0; z -= 0.6) LAPIS.forEach((r, j) => [...r].forEach((k, i) => { if (k !== '.') { g.fillStyle = z > p ? '#060d33' : '#0c1c66'; g.fillRect(x0 + i * p + z, y0 + j * p + z, p + 0.3, p + 0.3) } }))
  LAPIS.forEach((r, j) => [...r].forEach((k, i) => { if (k !== '.') { g.fillStyle = ink[k]; g.fillRect(x0 + i * p, y0 + j * p, p + 0.3, p + 0.3) } }))
}
function rays(x: number, y: number, c: string, n = 16) { g.save(); g.translate(x, y); for (let i = 0; i < n; i++) { g.rotate(TAU / n); const f = g.createLinearGradient(0, 0, 0, -210); f.addColorStop(0, c); f.addColorStop(1, 'transparent'); g.fillStyle = f; g.beginPath(); g.moveTo(0, 0); g.lineTo(-13, -210); g.lineTo(13, -210); g.fill() } g.restore() }

// ---------------------------------------------------------------- the memes

const GREY = tabby('#a59a8c', '#4b423a'), kitten = tabby('#c9b79f', '#6e5a47')
const BANANA = 'M66 14Q80 6 92 14L94 34Q138 70 136 146Q134 226 92 248Q78 254 66 248Q24 224 24 146Q24 70 66 34z'
const popcat = (mouth: Mouth) => { room('#c8b8a4', '#6b5747', ['#fff1d8', '#8a7663']); cat({ coat: tabby('#c4a98a', '#6e4f38', '#f7f1e6', 118), under: '#6e553f', y: 118, eyes: { iris: '#8fae4e', pupil: 0.45, r: 11 }, mouth, wide: 58 }) }

const M: Record<string, () => void> = {
  lapiece() { room('#071238', '#0b1f66', ['#2f5fff', '#6b9aff']); rays(80, 122, 'rgba(110,160,255,.42)'); soft(80, 122, 96, 'rgba(120,170,255,.85)'); lapis(78, 122, 7.4); lens(); words('LA PIECE', 222, 40, '#dfe9ff') },
  monk() {
    room('#f3c98b', '#6d4a6e', ['#fff3cf', '#ff9e6b']); rays(80, 58, 'rgba(255,246,206,.5)'); soft(80, 60, 74, 'rgba(255,246,214,.95)'); lapis(79, 40, 3.5)
    base(80, 214, 62, 46, [150, 70, 20]); fur(80, 214, 62, 46, (x, y) => mix([214, 104, 30], [250, 170, 60], step(0.2, 0.9, Math.sin(x * 0.16 + y * 0.1))), { ny: 60, len: 12, thick: 0.7 })
    cat({ coat: tabby('#eab06a', '#b8702f', '#fff6ea', 138), under: '#9a6330', y: 138, body: false, eyes: { shut: 'calm' }, mouth: 'smile' }); line('#7d3410', 6, 'M44 186Q80 214 116 186'); for (let i = 0; i < 9; i++) oval(44 + i * 9, 187 + Math.sin(i / 8 * Math.PI) * 14, 5, 5, round(43 + i * 9, 185 + Math.sin(i / 8 * Math.PI) * 14, 0, 6, '#ffb36b', '#6e2f10')); paws(228, plain('#fff2e2'), [190, 160, 130], 14); lens(); words('la piece', 241, 27)
  },
  pop() { popcat('pop'); lens(); words('POP', 224, 52) },
  huh() { room('#8d99a5', '#3f4750', ['#dfe9f2', '#5b6b7a']); cat({ coat: tabby('#eba661', '#bd6d2c', '#fffaf2', 122), under: '#a06735', y: 122, tilt: 0.24, eyes: { iris: '#c98d2e', pupil: 0.62, r: 13 }, mouth: 'huh' }); lens(); words('huh?', 226, 46) },
  oiia() { room('#5ee06a', '#25b13c', ['#8dff92']); cat({ coat: GREY, under: '#5a5047', eyes: { iris: '#9fb75a', pupil: 0.4 } }) },
  oiiaBack() { room('#5ee06a', '#25b13c', ['#8dff92']); cat({ coat: tabby('#a59a8c', '#4b423a', '#8a7f72'), under: '#5a5047', back: true }) },
  crying() { room('#6f7f96', '#262e3c', ['#a7bbd6', '#44546c']); cat({ coat: tabby('#b9b2a9', '#6b645d', '#fbf8f3', 116), under: '#6b645d', y: 116, eyes: { iris: '#4a4038', pupil: 0.86, r: 16, gap: 25, wet: true }, mouth: 'sad', crying: true }); lens(); words('alles gut', 226, 36) },
  banana() {
    room('#dfe6ee', '#8d9aa9', ['#ffffff', '#bfcbd8']); g.save(); g.shadowColor = 'rgba(0,0,0,.5)'; g.shadowBlur = 14; shape('#f2c81e', BANANA); g.restore()
    const f = g.createLinearGradient(24, 0, 136, 0); f.addColorStop(0, '#ffe768'); f.addColorStop(0.4, '#ffd92e'); f.addColorStop(1, '#c9930c'); shape(f, BANANA); shape('#6b4a16', 'M66 14Q80 6 92 14L93 26Q80 20 67 26z')
    for (const d of ['M66 34Q40 90 44 150Q46 212 74 248', 'M94 34Q122 90 118 150Q114 212 88 248']) line('rgba(150,100,8,.5)', 2, d); for (let i = 0; i < 26; i++) oval(32 + rnd() * 96, 176 + rnd() * 62, 0.8 + rnd() * 2, 0.6 + rnd(), 'rgba(110,72,14,.55)', rnd() * 3)
    oval(80, 116, 47, 45, '#8a6208'); g.save(); g.beginPath(); g.ellipse(80, 117, 44, 42, 0, 0, TAU); g.clip(); base(80, 116, 55, 48, hex('#7a6550')); const k = tabby('#c9b79f', '#6e5a47', '#fbf5ec', 112); fur(80, 112, 56, 54, k, { ny: 126 })
    for (const s of [-1, 1]) { fur(80 + s * 13, 137, 16, 12, plain('#fbf5ec'), { nx: 80, ny: 126, len: 5 }); eye(80 + s * 21, 110, s, { iris: '#3f3a4a', pupil: 0.84, r: 13, wet: true }) } muzzle(127, 'cry'); g.restore(); tears(120, 21); lens()
  },
  maxwell() {
    room('#3f6fb8', '#1a2c55', ['#8fbcff']); oval(80, 238, 62, 11, 'rgba(0,0,0,.45)'); const c = tuxedo(112)
    base(134, 214, 10, 30, [40, 38, 44]); fur(134, 214, 10, 30, plain('#38363e'), { len: 5 }); base(80, 184, 54, 56, [40, 38, 44]); fur(80, 184, 54, 56, (x, y) => mix([50, 48, 56], [250, 247, 242], step(0, 0.18, inside(x, y, 80, 176, 26, 40))), { ny: 100, len: 7 }); paws(232, plain('#fbf8f3'), [180, 176, 172])
    cat({ coat: c, under: '#2c2a30', y: 112, body: false, ear: '#7d5f66', eyes: { iris: '#c9d65a', pupil: 0.66, r: 13 }, mouth: 'calm' })
  },
  sideeye() { room('#b9a78f', '#4e3f33', ['#f3e3c8', '#7d6650']); cat({ coat: plain('#f3ede4'), under: '#e0d8cc', y: 118, eyes: { iris: '#7fc4e6', pupil: 0.42, look: [1.25, 0.05], lid: 0.32, r: 14 }, mouth: 'sad', nose: '#e79c9c' }); lens(); words('aha.', 226, 42) },
  salad() {
    room('#d8cfc0', '#8f8272', ['#ffffff', '#b8a68e']); cat({ coat: plain('#f8f4ec'), under: '#e4ddd1', y: 98, eyes: { iris: '#a8b45a', pupil: 0.34, lid: 0.18, r: 12 }, mouth: 'cry', nose: '#e79c9c' })
    const t = g.createLinearGradient(0, 196, 0, H); t.addColorStop(0, '#a5713f'); t.addColorStop(1, '#5e3a1c'); g.fillStyle = t; g.fillRect(0, 196, W, 60); oval(80, 216, 56, 15, 'rgba(0,0,0,.35)'); oval(80, 211, 55, 15, '#e9edf2'); oval(80, 209, 45, 11, '#c9d0d8')
    for (let i = 0; i < 90; i++) { const a = rnd() * TAU, d = rnd() ** 0.6; oval(80 + Math.cos(a) * d * 40, 203 + Math.sin(a) * d * 8 - (1 - d) * 11, 4 + rnd() * 5, 2 + rnd() * 3, css(mix([48, 122, 38], [156, 208, 84], rnd()), 0.85 + rnd() * 0.3), rnd() * 3) } for (const [x, y] of [[62, 198], [92, 195], [104, 204]]) oval(x, y, 6, 5, round(x - 2, y - 2, 0, 7, '#ff8a72', '#c4261d')); lens(); words('ICH?', 26, 38)
  },
  long() {
    room('#8fb3cf', '#4e6c84', ['#dff0ff', '#6f93ae']); const w = plain('#f6f3ee'); base(80, 170, 27, 118, [224, 220, 214], 3); fur(80, 170, 27, 118, w, { thick: 1.3, ny: -200, len: 9, square: 3 })
    for (const s of [-1, 1]) { g.save(); g.translate(80 + s * 27, 84); g.rotate(s * -0.75); base(0, 22, 9, 30, [224, 220, 214]); fur(0, 22, 9, 30, w, { ny: -60, len: 5 }); g.restore() }
    g.save(); g.translate(80, 48); g.scale(0.6, 0.6); g.translate(-80, -128); cat({ coat: w, under: '#e2ddd6', body: false, eyes: { iris: '#8fae5a', pupil: 0.5 }, nose: '#e79c9c' }); g.restore(); lens(); words('LAAANG', 230, 40)
  },
  braincell() { room('#6b4a8a', '#26173a', ['#b48ae0', '#4b2f70']); cat({ coat: tabby('#f0a24c', '#c56a1e', '#fff3e0', 118), under: '#a8642a', y: 118, eyes: { iris: '#d8b23c', pupil: 0.5, r: 13, look: [0, 0] }, mouth: 'smile' }); oval(80, 34, 7, 6, round(78, 32, 0, 8, '#ffe0ea', '#e8779a')); soft(80, 34, 22, 'rgba(255,190,214,.55)'); lens(); words('1 Hirnzelle', 226, 34) },
  doge() {
    room('#8f9a6a', '#4c5537', ['#e8edb5', '#6e7a48']); const tan = hex('#dda458'), cream = hex('#fbf0da'), t: Tint = (x, y) => mix(tan, cream, Math.max(step(0, 0.35, inside(x, y, 80, 158, 40, 36)), step(0, 0.5, inside(x, y, 58, 104, 11, 6)), step(0, 0.5, inside(x, y, 102, 104, 11, 6)), step(0, 0.3, inside(x, y, 80, 236, 40, 50))))
    base(80, 236, 66, 60, [150, 100, 50]); fur(80, 236, 66, 60, t, { ny: 80, len: 10 }); for (const s of [-1, 1]) { shape('#a8713a', `M${80 + s * 52} 112Q${80 + s * 60} 72 ${80 + s * 50} 52Q${80 + s * 26} 62 ${80 + s * 14} 88z`); shape('#e9c3a4', `M${80 + s * 46} 102Q${80 + s * 52} 78 ${80 + s * 46} 64Q${80 + s * 32} 72 ${80 + s * 24} 88z`) }
    base(80, 130, 56, 50, [150, 100, 50]); fur(80, 130, 56, 50, t, { ny: 150, len: 7 }); fur(80, 156, 27, 24, plain('#fdf5e4'), { ny: 144, len: 5 }); for (const s of [-1, 1]) eye(80 + s * 23, 122, s, { iris: '#4a2a14', pupil: 0.62, r: 8.5, look: [0.75, 0.1] })
    shape('#1b1415', 'M66 144Q80 136 94 144Q92 156 80 158Q68 156 66 144z'); oval(75, 145, 4, 2, 'rgba(255,255,255,.4)'); line('#3a201a', 2.4, 'M80 158V165M60 164Q70 174 80 165Q90 174 100 164'); lens()
    const say = (s: string, x: number, y: number, c: string, z: number) => { g.save(); g.translate(x - 80, 0); words(s, y, z, c, '"Comic Sans MS", cursive'); g.restore() }; say('wow', 40, 30, '#ff5fd0', 22); say('viel cape', 104, 208, '#ffe74a', 21); say('so pvp', 46, 236, '#5ef0ff', 21)
  },
  hamster() {
    room('#7b8794', '#2d343d', ['#c5d2df', '#525e6b']); const t: Tint = (x, y) => mix(hex('#d6a56c'), hex('#fdf6ea'), Math.max(step(0, 0.3, inside(x, y, 80, 158, 46, 44)), step(0, 0.3, inside(x, y, 80, 110, 9, 34)), step(0, 0.3, inside(x, y, 80, 230, 46, 50))))
    base(80, 224, 64, 60, [150, 116, 80]); fur(80, 224, 64, 60, t, { ny: 90, len: 8 }); for (const s of [-1, 1]) { oval(80 + s * 44, 78, 17, 18, '#a9794a'); oval(80 + s * 44, 80, 11, 12, '#e2a89a') } base(80, 126, 62, 54, [150, 116, 80], 2.3); fur(80, 126, 62, 54, t, { ny: 140, square: 2.3 })
    for (const s of [-1, 1]) { const x = 80 + s * 31; soft(x, 122, 30, 'rgba(60,30,20,.4)'); oval(x, 120, 17, 18, round(x - 4, 112, 0, 26, '#4a3a38', '#0b0808', '#000')); oval(x - 6, 112, 5.5, 5, '#fff'); oval(x + 6, 126, 2.6, 2.4, 'rgba(255,255,255,.8)'); oval(x, 133, 10, 2.6, 'rgba(190,220,255,.55)') }
    oval(80, 143, 5, 3.6, '#e58f92'); line('rgba(80,40,36,.8)', 2, 'M80 147V151M71 157Q75 150 80 151Q85 150 89 157'); whiskers(146); paws(200, plain('#f7cdbd'), [200, 150, 136], 13); lens(); words('ok.', 236, 34)
  },
  capybara() {
    room('#8fc3a2', '#2f6f63', ['#e2ffe6', '#4b9a84']); const t: Tint = (x, y) => mix(hex('#a8723f'), hex('#6d4424'), step(0.1, 0.9, (y - 90) / 90) * 0.8); base(80, 226, 70, 62, [90, 56, 30]); fur(80, 226, 70, 62, t, { ny: 60, len: 10 })
    for (const s of [-1, 1]) { base(80 + s * 40, 78, 12, 13, [80, 50, 28]); fur(80 + s * 40, 78, 12, 13, t, { len: 4 }) } base(80, 126, 48, 60, [96, 60, 32], 2.7); fur(80, 126, 48, 60, t, { ny: 60, len: 8, square: 2.7 }); fur(80, 162, 38, 28, plain('#7d5230'), { ny: 130, len: 5, square: 2.6 })
    for (const s of [-1, 1]) { eye(80 + s * 36, 104, s, { iris: '#2a1a10', pupil: 0.8, r: 7.5, lid: 0.3 }); oval(80 + s * 11, 152, 5.4, 4, '#1c100a', s * 0.5) } line('#2c190e', 2.6, 'M80 160V172M58 178Q70 184 80 172Q90 184 102 178')
    oval(80, 48, 23, 21, round(72, 40, 0, 32, '#ffd08a', '#ff9a2b', '#c95f0a')); for (let i = 0; i < 40; i++) oval(62 + rnd() * 36, 34 + rnd() * 28, 0.7, 0.7, 'rgba(150,70,0,.35)'); shape('#3f8f3a', 'M80 30Q92 14 104 22Q98 34 80 30z'); lens(); words('ok, komm rein', 230, 30)
  },
  moai() {
    room('#f0a766', '#5a3a5c', ['#ffe3a8', '#c96a5a']); const s = hex('#8e8a84'), all = 'M50 62Q80 44 110 62L116 104Q112 118 118 140Q122 196 104 214Q80 226 56 214Q38 196 42 140Q48 118 44 104z'
    shape(css(s, 0.75), 'M22 256Q28 210 60 206H100Q132 210 138 256z'); shape('#8e8a84', all); g.save(); g.clip(new Path2D(all)); for (let i = 0; i < 5200; i++) { const x = 38 + rnd() * 84, y = 46 + rnd() * 176; g.fillStyle = css(s, 1.24 - (x - 38) / 84 * 0.66 + (rnd() - 0.5) * 0.3, 0.7); g.fillRect(x, y, 1 + rnd() * 2.4, 1 + rnd() * 1.8) }
    shape('rgba(30,24,26,.82)', 'M46 106Q80 96 114 106L110 124Q96 128 88 116H72Q64 128 50 124z'); shape(css(s, 1.2), 'M72 104L66 158Q80 168 94 158L88 104z'); shape(css(s, 0.62), 'M84 104L94 158Q88 164 80 164L82 104z'); shape('rgba(30,24,26,.75)', 'M66 158Q80 172 94 158Q80 164 66 158z'); line('rgba(30,24,26,.85)', 5, 'M58 182Q80 174 102 182'); line(css(s, 1.25), 3, 'M60 190Q80 186 100 190'); g.restore()
    for (const x of [40, 120]) line(css(s, x < 80 ? 1.1 : 0.55), 9, `M${x} 112V152`); lens()
  },
  sixseven() {
    room('#1a1030', '#5a1440', ['#ff4fab', '#5a6bff']); rays(80, 128, 'rgba(255,120,200,.3)', 12); const n = (t: string, x: number, y: number, r: number) => { g.save(); g.translate(x, y); g.rotate(r); g.font = '150px Impact, "Arial Black", sans-serif'; g.textAlign = 'center'; g.textBaseline = 'middle'; for (let z = 12; z > 0; z--) { g.fillStyle = z > 6 ? '#3d0628' : '#8c1257'; g.fillText(t, z * 0.7, z) } const f = g.createLinearGradient(0, -60, 0, 60); f.addColorStop(0, '#fff'); f.addColorStop(0.48, '#ffc0e2'); f.addColorStop(0.52, '#ff4fab'); f.addColorStop(1, '#ffa6d6'); g.fillStyle = f; g.fillText(t, 0, 0); g.restore() }
    n('6', 48, 92, -0.12); n('7', 110, 166, 0.12); lens()
  },
}

// ---------------------------------------------------------------- the list

/** The same drawing is needed many times (tiles, frames), so each is painted once. */
const done = new Map<string, HTMLCanvasElement>()
function picture(id: string): HTMLCanvasElement {
  let c = done.get(id)
  if (!c) { c = document.createElement('canvas'); c.width = W * 2; c.height = H * 2; g = c.getContext('2d')!; g.scale(2, 2); seed = 7; M[id](); done.set(id, c) }
  return c
}
const show = (id: string) => (ctx: Ctx, w: number, h: number) => { ctx.save(); ctx.imageSmoothingEnabled = true; ctx.imageSmoothingQuality = 'high'; ctx.drawImage(picture(id), 0, 0, w, h); ctx.restore() }
/** Something standing in the picture that turns once around itself; `back` is what you see from behind. */
const spin = (front: string, back: string, turns: number, text: string) => (ctx: Ctx, w: number, h: number, t: number) => {
  const c = Math.cos(t * TAU * turns), k = Math.max(0.12, Math.abs(c))
  show(front)(ctx, w, h) // the room stays, the cat in front of it turns
  ctx.drawImage(picture(front), 0, 0, 6, H * 2, 0, 0, w, h)
  ctx.save(); ctx.translate(w / 2, 0); ctx.scale(k, 1); ctx.drawImage(picture(c >= 0 ? front : back), -w / 2, 0, w, h); ctx.restore()
  ctx.save(); ctx.scale(w / W, h / H); g = ctx; words(text, 28, 32); ctx.restore()
}

type Row = { id: string; name: string; glow: string; paint: string; animate?: (ctx: Ctx, w: number, h: number, t: number) => void }
const ROWS: Row[] = [
  { id: 'lapiece', name: 'La Piece', glow: '#3f7bff', paint: 'lapiece' },
  { id: 'monk', name: 'La Piece Mönch', glow: '#f3c98b', paint: 'monk' },
  { id: 'pop', name: 'Pop Cat', glow: '#c8b8a4', paint: 'pop', animate: (ctx, w, h, t) => show(t * 4 % 1 < 0.5 ? 'popShut' : 'pop')(ctx, w, h) },
  { id: 'oiia', name: 'OIIA', glow: '#5ee06a', paint: 'oiia', animate: spin('oiia', 'oiiaBack', 2, 'OIIA OIIA') },
  { id: 'huh', name: 'Huh Cat', glow: '#8d99a5', paint: 'huh' },
  { id: 'crying', name: 'Crying Cat', glow: '#6f7f96', paint: 'crying' },
  { id: 'banana', name: 'Banana Cat', glow: '#ffd92e', paint: 'banana' },
  { id: 'maxwell', name: 'Maxwell', glow: '#3f6fb8', paint: 'maxwell' },
  { id: 'sideeye', name: 'Side Eye', glow: '#b9a78f', paint: 'sideeye' },
  { id: 'salad', name: 'Salat-Katze', glow: '#d8cfc0', paint: 'salad' },
  { id: 'long', name: 'Longcat', glow: '#8fb3cf', paint: 'long' },
  { id: 'braincell', name: 'Orange Cat', glow: '#f0a24c', paint: 'braincell' },
  { id: 'doge', name: 'Doge', glow: '#dda458', paint: 'doge' },
  { id: 'hamster', name: 'Sad Hamster', glow: '#7b8794', paint: 'hamster' },
  { id: 'capybara', name: 'Capybara', glow: '#8fc3a2', paint: 'capybara' },
  { id: 'moai', name: 'Moai', glow: '#f0a766', paint: 'moai' },
  { id: 'sixseven', name: '6 7', glow: '#ff4fab', paint: 'sixseven' },
]
M.popShut = () => { popcat('calm'); lens() }

export const MEME_CAPES = ROWS.map(r => ({ id: `meme-${r.id}`, name: r.name, glow: r.glow, paint: r.id === 'oiia' ? (ctx: Ctx, w: number, h: number) => r.animate!(ctx, w, h, 0) : show(r.paint), animate: r.animate }))
