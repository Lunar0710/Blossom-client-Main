'use strict'
/** The blade set: half mask of an oni, crossed katanas, a scarf in the wind, a straw hat, ember horns; and pixel shades. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const RAD = Math.PI / 180
const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const flat = { flat: true }
const clamp = v => Math.max(0, Math.min(1, v))

// ---------------------------------------------------------------- half mask of an oni

/** Lacquer over carved wood: deep in the grooves, a shine along the ridges. */
const lacquer = t => {
  const v = t.h <= 1 ? 0.5 : t.y / (t.h - 1)
  let k = 1.12 - v * 0.34 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.05
  if (t.face === 'py') k = 1.3
  if (t.face === 'ny') k = 0.62
  return L.shade(t.P.a, k)
}
/** The front: cheek ridges sweeping up, a wide mouth full of teeth, gold in the grooves. */
const jaw = t => {
  if (t.face !== 'pz') return lacquer(t)
  const x = Math.abs((t.x + 0.5) / t.w * 2 - 1), y = (t.y + 0.5) / t.h // 0 middle..1 cheek, 0 top..1 chin
  const lip = 0.36 - x * x * 0.3, low = 0.8 - x * x * 0.62 // the corners of the mouth pull upwards
  if (x < 0.8 && y > lip && y < low) {
    const n = Math.floor((t.x + 0.5 - t.w / 2) / 3 + 100), in3 = ((t.x + 0.5 - t.w / 2) / 3 + 100) % 1, half = (lip + low) / 2
    if (in3 < 0.3 || Math.abs(y - half) < 0.035) return L.shade(t.P.d, 0.55)
    return L.shade(t.P.c, 1.06 - Math.abs(y - half) * 0.7 - (n % 2) * 0.05)
  }
  if (x < 0.9 && (Math.abs(y - lip) < 0.075 || Math.abs(y - low) < 0.075)) return L.metal('b')(t)
  const ridge = Math.sin((y * 1.5 + x * 1.25) * 9)
  if (x > 0.45 && ridge > 0.86) return L.shade(t.P.b, 0.95)
  return L.shade(lacquer(t), 1 + ridge * 0.1)
}
const mask = {
  id: 'oni_mask', name: 'Oni-Halbmaske', slot: 'mask', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Rot & Gold', a: '#c21f2c', b: '#f0c04a', c: '#fff3dc', d: '#2a0b10' }, black: { name: 'Schwarz & Rot', a: '#26232c', b: '#e8323f', c: '#f3ede4', d: '#0d0b10' },
    white: { name: 'Weiß & Rot', a: '#f1ece6', b: '#d42a3a', c: '#ffffff', d: '#3a1016' }, blossom: { name: 'Blüte', a: '#ff86bb', b: '#fff0f7', c: '#ffffff', d: '#5a1238' }, night: { name: 'Nachtblau', a: '#27408f', b: '#8fe3ff', c: '#eef8ff', d: '#0b1433' },
  },
  mats: { lacquer, jaw, tooth: L.bone('c'), gold: L.metal('b'), cord: L.satin('d'), eye: L.bright(L.gem('b')) },
  bones: [
    { name: 'mask', pivot: [0, -2, 4.6], cubes: [
      c([-4.4, -4.5, 4.5], [8.8, 4.2, 0.7], 'jaw'), c([-3.2, -5.1, 4.1], [6.4, 0.8, 1.2], 'lacquer'), c([-1.9, -5.5, 4.3], [3.8, 0.5, 1], 'gold'),
      ...[-1, 1].flatMap(s => [
        c([s * 4.7 - 0.35, -4.3, 0.6], [0.7, 3.8, 4.4], 'lacquer'), c([s * 4.75 - 0.35, -2.6, -4.7], [0.7, 0.7, 5.4], 'cord'),
        c([s * 3.5 - 0.9, -0.7, 4.7], [1.8, 0.8, 0.8], 'lacquer'),
      ]),
      c([-4.9, -2.6, -4.95], [9.8, 0.7, 0.5], 'cord'),
      c([-0.9, -1.2, 4.9], [1.8, 1.3, 0.9], 'lacquer'), c([-0.55, 0.05, 4.8], [1.1, 0.9, 0.6], 'lacquer'), c([-0.75, -1.35, 5.55], [1.5, 0.35, 0.35], 'gold'),
    ] },
    // Fangs, curving outwards: two from below, two from above.
    ...[-1, 1].flatMap(s => [
      { name: `tusk${s}`, parent: 'mask', pivot: [s * 2.4, -3.4, 5.2], rotation: [0, 0, s * -14], cubes: [c([s * 2.4 - 0.4, -3.5, 5.05], [0.8, 1.2, 0.7], 'tooth'), c([s * 2.4 - 0.25, -2.4, 5.15], [0.5, 1.1, 0.5], 'tooth')] },
      { name: `fang${s}`, parent: 'mask', pivot: [s * 1.3, -1.6, 5.2], rotation: [0, 0, s * 8], cubes: [c([s * 1.3 - 0.3, -2.6, 5.1], [0.6, 1, 0.5], 'tooth')] },
      { name: `gem${s}`, parent: 'mask', pivot: [s * 5.1, -0.9, 2.4], cubes: [c([s * 5.15 - 0.2, -1.4, 1.9], [0.4, 1, 1], 'eye', { glow: true })] },
    ]),
    { name: 'knot', parent: 'mask', pivot: [0, -2.3, -5.1], cubes: [c([-0.7, -2.8, -5.5], [1.4, 1.1, 0.7], 'cord')] },
    ...[-1, 1].map(s => ({ name: `end${s}`, parent: 'knot', pivot: [s * 0.3, -2.6, -5.3], rotation: [10, 0, s * 14], anim: 'sway', amp: 9, speed: 0.9 + s * 0.1, cubes: [c([s * 0.4 - 0.3, -6.4, -5.45], [0.6, 3.9, 0.25], 'cord'), c([s * 0.4 - 0.4, -7.1, -5.5], [0.8, 0.8, 0.4], 'gold')] })),
  ],
}

// ---------------------------------------------------------------- pixel shades

/** One pixel of the shades on the head. X glass, W the glint, . nothing. */
const PX = 0.6
const SHADES = ['XXXXXXXXXXXXXXXXX', '.XWXWXXX.XWXWXXX.', '.XXWXWXX.XXWXWXX.', '..XXWXX...XXWXX..', '...XXX.....XXX...']
const glint = { X: 'glass', W: 'shine' }
const runs = SHADES.flatMap((row, j) => {
  const out = []
  for (let i = 0; i < row.length;) { let e = i; while (row[e] === row[i]) e++; if (row[i] !== '.') out.push(c([(i - row.length / 2) * PX, 1.9 - (j + 1) * PX, 4.7], [(e - i) * PX, PX, row[i] === 'W' ? 0.75 : 0.7], glint[row[i]], row[i] === 'W' ? { glow: true } : {})); i = e }
  return out
})
const shades = {
  id: 'pixel_shades', name: 'Pixelbrille', slot: 'mask', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Klassisch', a: '#141318', b: '#ffffff' }, pink: { name: 'Pink', a: '#2a0a1c', b: '#ff5fb0' }, gold: { name: 'Gold', a: '#e0a526', b: '#fff6cf' },
    ice: { name: 'Eis', a: '#123a6b', b: '#9be8ff' }, toxic: { name: 'Giftgrün', a: '#10240f', b: '#8dff4a' },
  },
  mats: { glass: t => L.shade(t.P.a, t.face === 'py' ? 1.18 : t.face === 'ny' ? 0.8 : 1.02), shine: t => t.P.b },
  bones: [{ name: 'shades', pivot: [0, 1, 4.7], cubes: [...runs, ...[-1, 1].map(s => c([s * 4.85 - 0.25, 1.3, -1.4], [0.5, PX, 6.4], 'glass'))] }],
}

// ---------------------------------------------------------------- scarf in the wind

/** Knitted cloth with soft folds; the ends carry stripes and a fringe. */
const wool = (end = false) => t => {
  const v = t.h <= 1 ? 0 : (t.y + 0.5) / t.h, across = t.face === 'pz' || t.face === 'nz'
  if (end && across && v > 0.84 && t.x % 3 === 2) return null
  let col = t.P.a
  if (end && ((v > 0.3 && v < 0.42) || (v > 0.52 && v < 0.64))) col = t.P.b
  const fold = Math.sin(t.x * 0.42 + t.y * 0.1 + t.seed) * 0.09, stitch = (t.x + (t.y >> 1)) % 2 ? 0.03 : -0.03
  return L.shade(col, (t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.78 : 1) + fold + stitch)
}
const wrap = t => {
  const s = Math.sin(t.y * 0.75 + t.x * 0.1 + t.seed) // turns of cloth lying on each other
  return L.shade(t.P.a, (t.face === 'py' ? 1.08 : 1) + s * 0.13 + ((t.x + t.y) % 2 ? 0.02 : -0.02))
}
/** One end: links that each swing a little more than the one before. */
const streamer = (n, x, turn, speed, links, width) => links.map((len, i) => {
  const y = -0.6 - links.slice(0, i).reduce((a, b) => a + b, 0), w = width + i * 0.12
  return { name: `${n}${i}`, parent: i ? `${n}${i - 1}` : 'wrap', pivot: [x, y, -3.4], rotation: i ? [i === 1 ? 10 : -8, 0, 0] : [40, 0, turn], anim: 'sway', amp: 6 + i * 3, speed, cubes: [c([x - w / 2, y - len, -3.55], [w, len + 0.15, 0.35], i === links.length - 1 ? 'end' : 'cloth')] }
})
const scarf = {
  id: 'wind_scarf', name: 'Windschal', slot: 'bandana', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Rot', a: '#d1263a', b: '#ffe9d2' }, black: { name: 'Schwarz & Rot', a: '#29262f', b: '#e8323f' }, blossom: { name: 'Rosa', a: '#ff7cb6', b: '#fff2f8' },
    green: { name: 'Grün', a: '#2f8f5b', b: '#f3e6b0' }, blue: { name: 'Blau', a: '#2f62d8', b: '#bfe6ff' },
  },
  mats: { wrap, cloth: wool(), end: wool(true) },
  bones: [
    { name: 'wrap', pivot: [0, 0, 0], cubes: [
      c([-4.6, -1.5, -3.1], [9.2, 1.5, 6.2], 'wrap'), c([-4.9, -0.7, -3.6], [9.8, 1.5, 1.6], 'wrap'), c([-4.7, -1.1, 2.3], [9.4, 1.6, 1.5], 'wrap'), c([-3.6, -2.1, 2.5], [7.2, 1.3, 1.1], 'wrap'),
      c([-5, -0.6, -2.4], [1.1, 1.3, 5.2], 'wrap'), c([3.9, -0.6, -2.4], [1.1, 1.3, 5.2], 'wrap'), c([-1.2, -1.2, -4.1], [2.4, 1.8, 1], 'wrap'),
    ] },
    ...streamer('long', 1.3, 13, 0.9, [4.2, 4, 3.8, 3.4], 2.3), ...streamer('short', -1.3, -15, 1.15, [3.8, 3.6, 3.2], 2.1),
  ],
}

// ---------------------------------------------------------------- crossed katanas

const grip = t => { // cord wound crosswise over ray skin
  const k = (t.x + t.y) % 6, m = (t.x - t.y + 600) % 6
  return k < 2 || m < 2 ? L.shade(t.P.b, k < 2 && m < 2 ? 1.15 : 0.95) : L.shade(t.P.c, 0.95)
}
const sheath = t => {
  const side = t.face === 'pz' || t.face === 'nz', shine = side ? Math.max(0, 1 - Math.abs(t.x - t.w * 0.3) / 1.2) : 0
  if (side) { const x = t.x - t.w / 2 + 0.5, y = (t.y + t.seed * 5) % 26 - 13; if (Math.hypot(x, y) < 1.7 && Math.hypot(x, y) > 0.6) return L.shade(t.P.d, 1.05) } // small rings of gold
  return L.shade(t.P.a, 0.94 + shine * 0.45)
}
/** Seen from behind, handle up. s: which shoulder. */
const katana = (n, s, z) => [
  { name: n, pivot: [0, -6, z], rotation: [0, 0, s * 42], cubes: [
    c([-0.55, 2.2, z - 0.55], [1.1, 0.6, 1.1], 'gold'), c([-1.35, 2.8, z - 1.1], [2.7, 0.4, 2.2], 'gold'), c([-0.95, 2.72, z - 1.35], [1.9, 0.56, 2.7], 'gold'),
    c([-0.5, 3.2, z - 0.5], [1, 5, 1], 'grip'), c([-0.6, 8.2, z - 0.6], [1.2, 0.6, 1.2], 'gold'), c([-0.62, -2.8, z - 0.62], [1.24, 5, 1.24], 'sheath'), c([-0.72, 0.6, z - 0.72], [1.44, 0.9, 1.44], 'cord'),
  ] },
  { name: `${n}mid`, parent: n, pivot: [0, -2.8, z], rotation: [0, 0, s * 4], cubes: [c([-0.6, -7.8, z - 0.6], [1.2, 5.1, 1.2], 'sheath')] },
  { name: `${n}low`, parent: `${n}mid`, pivot: [0, -7.8, z], rotation: [0, 0, s * 4], cubes: [c([-0.58, -12.2, z - 0.58], [1.16, 4.5, 1.16], 'sheath'), c([-0.68, -13, z - 0.68], [1.36, 1, 1.36], 'gold')] },
  { name: `${n}cord`, parent: n, pivot: [s * 0.8, 0.9, z - 0.8], rotation: [0, 0, s * -42], anim: 'swayz', amp: 9, speed: 0.9, cubes: [c([s * 0.8 - 0.2, -2.6, z - 1], [0.4, 3.6, 0.3], 'cord'), c([s * 0.8 - 0.45, -4.4, z - 1.15], [0.9, 1.9, 0.6], 'tassel')] },
]
const katanas = {
  id: 'twin_katanas', name: 'Zwei Katanas', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Schwarz & Rot', a: '#1d1b23', b: '#c8283a', c: '#efe6d4', d: '#e6b84a' }, white: { name: 'Weiß & Gold', a: '#f2eee8', b: '#3a3640', c: '#ffffff', d: '#e6b84a' },
    blossom: { name: 'Kirschblüte', a: '#ff8dc0', b: '#7a1f4e', c: '#fff3f8', d: '#ffd9e8' }, night: { name: 'Mitternacht', a: '#25377f', b: '#57c8f0', c: '#eaf7ff', d: '#cfd8e6' }, jade: { name: 'Jade', a: '#1f6f57', b: '#1c2a26', c: '#f0ead2', d: '#e6b84a' },
  },
  mats: { sheath, grip, gold: L.metal('d'), cord: L.satin('b'), tassel: L.hair('b'), strap: L.leather('b') },
  bones: [
    { name: 'strap', pivot: [0, 0, 0], cubes: [c([-4.15, -7.1, -2.35], [8.3, 1, 0.3], 'strap'), c([-4.15, -7.1, 2.05], [8.3, 1, 0.3], 'strap'), c([-4.35, -7.1, -2.3], [0.3, 1, 4.6], 'strap'), c([4.05, -7.1, -2.3], [0.3, 1, 4.6], 'strap'), c([-0.8, -7.4, 2.2], [1.6, 1.6, 0.35], 'gold')] },
    ...katana('a', 1, -3), ...katana('b', -1, -4.4),
  ],
}

// ---------------------------------------------------------------- straw hat of a wanderer

const SIDES = 16, RIM = 9.4, TOP = 9.2, DROP = 4.4, SLANT = Math.hypot(RIM, DROP), TILT = Math.atan2(RIM, DROP) / RAD, HALF = Math.tan(Math.PI / SIDES), SW = 2 * RIM * HALF + 0.3
/** A slice of the cone: straw laid in rings, sewn down along the ribs. */
const slice = t => {
  if (t.face !== 'pz' && t.face !== 'nz') return null
  const d = (t.y + 0.5) / D, x = Math.abs((t.x + 0.5) / D - SW / 2), edge = d / SLANT * RIM * HALF
  if (x > edge + 0.16) return null
  if (d > SLANT - 0.7) return L.shade(t.P.b, t.x % 3 ? 1 : 0.8)
  const ring = (d * 1.6) % 1, k = 0.86 + clamp(ring * 1.4) * 0.24 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.14
  let col = L.shade(t.P.a, k * (edge - x < 0.14 ? 0.84 : 1))
  if (d > 6.1 && d < 6.6) col = L.shade(t.P.b, 0.95)
  return t.face === 'nz' ? L.shade(col, 0.6) : col
}
const veil = t => { // thin cloth hanging from the rim at the back
  const v = (t.y + 0.5) / t.h
  if (v > 0.9 && Math.sin(t.x * 0.9 + t.seed) > 0.2) return null
  return L.shade(t.P.c, 0.94 + Math.sin(t.x * 0.55 + t.seed) * 0.09 + ((t.x + t.y) % 2 ? 0.015 : -0.015))
}
const hat = {
  id: 'wander_hat', name: 'Wanderhut', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Stroh & Rot', a: '#dcb568', b: '#a8242f', c: '#d1364a', d: '#e6b84a' }, black: { name: 'Schwarz & Gold', a: '#36323d', b: '#d9a93c', c: '#26232c', d: '#e6b84a' },
    blossom: { name: 'Kirschblüte', a: '#f3d6b0', b: '#ff5f9f', c: '#ffb3d3', d: '#fff0f6' }, blue: { name: 'Indigo', a: '#cdb684', b: '#2a3f8f', c: '#3b57bd', d: '#cfd8e6' },
  },
  mats: { slice, veil, band: L.satin('b'), knob: L.metal('d'), bell: L.bright(L.metal('d'), 1.1), inner: L.straw('a') },
  bones: [
    { name: 'hat', pivot: [0, 4, 0], rotation: [-3, 0, 0], cubes: [c([-0.7, TOP - 0.6, -0.7], [1.4, 0.8, 1.4], 'band'), c([-0.4, TOP, -0.4], [0.8, 0.8, 0.8], 'knob'), c([-4.3, 4.2, -4.3], [8.6, 0.8, 8.6], 'inner')] },
    ...Array.from({ length: SIDES }, (_, i) => [
      { name: `turn${i}`, parent: 'hat', pivot: [0, TOP, 0], rotation: [0, i * 360 / SIDES, 0], cubes: [] },
      { name: `side${i}`, parent: `turn${i}`, pivot: [0, TOP, 0], rotation: [-TILT, 0, 0], cubes: [c([-SW / 2, TOP - SLANT, -0.05], [SW, SLANT, 0.1], 'slice', flat)] },
    ]).flat(),
    // Ribbons under the chin and a small bell at each side.
    ...[-1, 1].flatMap(s => [
      { name: `cord${s}`, parent: 'hat', pivot: [s * 6.6, 5.7, 1], anim: 'swayz', amp: 5, speed: 0.8, cubes: [c([s * 6.6 - 0.15, 2.2, 0.85], [0.3, 3.8, 0.3], 'band')] },
      { name: `bell${s}`, parent: `cord${s}`, pivot: [s * 6.6, 2.2, 1], anim: 'swayz', amp: 10, speed: 0.8, cubes: [c([s * 6.6 - 0.5, 1.2, 0.5], [1, 1, 1], 'bell'), c([s * 6.6 - 0.25, -1.4, 0.95], [0.5, 2.7, 0.15], 'band')] },
    ]),
    ...[-3.4, 0, 3.4].map((x, i) => ({ name: `veil${i}`, parent: 'hat', pivot: [x, 5.4, -7.2 + Math.abs(x) * 0.2], rotation: [4, x * -5, 0], anim: 'sway', amp: 5, speed: 0.6 + i * 0.09, cubes: [c([x - 1.85, -4.2 - (i === 1 ? 1 : 0), -7.3 + Math.abs(x) * 0.2], [3.7, 9.7 + (i === 1 ? 1 : 0), 0.2], 'veil')] })),
  ],
}

// ---------------------------------------------------------------- ember horns

/** Dark horn that breaks open towards the tip, light in the cracks. from/to: how far along the horn. */
const hot = (from, to) => t => {
  const at = from + (to - from) * (t.face === 'py' ? 1 : t.face === 'ny' ? 0 : 1 - (t.y + 0.5) / t.h)
  const crack = Math.abs(Math.sin(t.x * 0.8 + Math.sin(t.y * 0.6 + t.seed) * 1.7 + t.seed)), glow = clamp((at - 0.42) / 0.5)
  let col = L.shade(L.mix(t.P.a, t.P.b, glow), 0.92 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.16 + (t.y % 5 === 0 ? -0.12 : 0))
  if (crack < 0.16 + at * 0.12) col = L.mix(t.P.b, t.P.c, clamp(at * 1.2))
  return at > 0.82 ? L.mix(col, t.P.c, (at - 0.82) * 4) : col
}
const PARTS = [[2.4, 1.6, 0], [2.1, 1.7, 24], [1.7, 1.8, -14], [1.25, 1.9, -30], [0.75, 1.8, -26]] // width, length, bend against the one below
const total = PARTS.reduce((a, p) => a + p[1], 0)
const hornMats = {}
const horn = s => {
  let y = 3.7, done = 0
  return PARTS.map(([w, len, bend], i) => {
    hornMats[`h${i}`] = hot(done / total, (done + len) / total)
    const b = { name: `horn${s}_${i}`, ...(i ? { parent: `horn${s}_${i - 1}` } : {}), pivot: [s * 3, y, 0.6], rotation: i ? [i > 2 ? 9 : -7, 0, s * -bend] : [-6, 0, s * -26], cubes: [c([s * 3 - w / 2, y - 0.2, 0.6 - w / 2], [w, len + 0.35, w], `h${i}`, i > 2 ? { glow: true } : {})] }
    y += len; done += len
    return b
  })
}
const horns = {
  id: 'ember_horns', name: 'Gluthörner', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Glut', a: '#2a2228', b: '#e8451c', c: '#ffe27a' }, blossom: { name: 'Blüte', a: '#2c1a28', b: '#f0408f', c: '#ffd3ea' }, frost: { name: 'Frost', a: '#1f2638', b: '#2f8fe8', c: '#d4f8ff' },
    void: { name: 'Leere', a: '#1b1524', b: '#8a3df0', c: '#eccbff' }, toxic: { name: 'Gift', a: '#1b2419', b: '#4fc22a', c: '#eaffa0' },
  },
  mats: { spark: t => L.mix(t.P.b, t.P.c, 0.6), ring: L.metal('a') },
  bones: [
    ...horn(1), ...horn(-1),
    ...[-1, 1].map(s => ({ name: `ring${s}`, parent: `horn${s}_0`, pivot: [s * 3, 4.4, 0.6], cubes: [c([s * 3 - 1.35, 4.2, -0.75], [2.7, 0.6, 2.7], 'ring')] })),
    // Sparks rising around the tips.
    ...[[6.4, 11.6, 1.4, 0.45], [4.2, 13, -0.6, 0.32], [8, 8.4, -0.8, 0.32], [-6.2, 12.2, -0.4, 0.4], [-4, 13.2, 1.2, 0.32], [-8, 8.8, 1.2, 0.36]].map(([x, y, z, w], i) => ({ name: `spark${i}`, pivot: [x, y, z], rotation: [0, 45, 20 * (i % 3)], anim: 'bob', amp: 0.9, speed: 0.8 + i * 0.17, cubes: [c([x - w / 2, y - w / 2, z - w / 2], [w, w, w], 'spark', { glow: true })] })),
  ],
}
horns.mats = { ...hornMats, spark: horns.mats.spark, ring: horns.mats.ring }

module.exports = [mask, shades, scarf, katanas, hat, horns]
