'use strict'
/**
 * What goes with the cherry blossom wings: the same petals, flowers and bark
 * (wings.cjs), in the same colours, for the head, the face and the back.
 */
const L = require('./lib.cjs')
const { cherry, flower, petal, D } = require('./wings.cjs')

const RAD = Math.PI / 180
const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const flat = { flat: true }

/** A material for a drawn plate: paint(x, y) in pixels from the plate's middle, x to the wearer's left on both sides. */
const drawn = paint => t => (t.face !== 'pz' && t.face !== 'nz' ? null
  : paint((t.face === 'pz' ? 1 : -1) * ((t.x + 0.5) / D - t.w / D / 2), t.h / D / 2 - (t.y + 0.5) / D, t.P, t.w / D / 2, t.h / D / 2))
const bloom = turn => drawn((x, y, P, half) => flower(P, x, y, half * 0.98, turn))
const loose = drawn((x, y, P, half, high) => { const h = petal(x, y, [0, -high], 90, high * 2, half * 1.9); return h && L.mix(P.b, P.a, h.u) })
const MATS = {
  bloom0: bloom(18), bloom1: bloom(54), bloom2: bloom(33), petal: loose,
  bark: L.wood('c'),
  leaf: drawn((x, y, P, half, high) => { // pointed, with a midrib and veins, a breath of the set's colour in the green
    const u = (y + high) / (high * 2), w = half * Math.sin(Math.PI * u ** 0.75) ** 0.8, green = L.mix(L.hex('#6fae58'), P.b, 0.12)
    if (Math.abs(x) > w) return null
    return L.shade(green, Math.abs(x) < 0.13 ? 1.3 : (u * 7 + Math.abs(x) * 1.6) % 1 < 0.22 ? 0.86 : 0.98 + u * 0.12)
  }),
}

/** A flower with a smaller one in front of it, turned against each other, at p and facing `yaw` (0 = forwards), tipped up by `tilt`. */
function bone(name, parent, p, size, yaw, tilt, i, more = {}) {
  const [x, y, z] = p, s = size / 2, k = s * 0.58, glow = more.glow ? { glow: true } : {}
  const { glow: _, ...rest } = more
  return { name, ...(parent ? { parent } : {}), pivot: p, rotation: [-tilt, yaw, 0], ...rest, cubes: [
    c([x - s, y - s, z - 0.05], [size, size, 0.1], `bloom${i % 3}`, { ...flat, ...glow }),
    c([x - k, y - k, z + 0.3], [k * 2, k * 2, 0.1], `bloom${(i + 1) % 3}`, { ...flat, ...glow }),
  ] }
}
/** Around the head: a square with round corners, `out` pixels from its middle. */
const around = (angle, out) => {
  const s = Math.sin(angle * RAD), k = Math.cos(angle * RAD), r = Math.min(out / Math.max(Math.abs(s), Math.abs(k)), out * 1.24)
  return [r * s, r * k]
}

// ---------------------------------------------------------------- head

const SIZES = [3.6, 2.5, 3.1, 2.3]
const wreath = {
  id: 'cherry_wreath', name: 'Kirschblütenkranz', slot: 'hat', anchor: 'head', density: D, palettes: cherry.palettes, mats: MATS,
  bones: [
    { name: 'twig', pivot: [0, 3.4, 0], cubes: [
      c([-4.9, 3, 4.5], [9.8, 0.8, 0.5], 'bark'), c([-4.9, 3, -5], [9.8, 0.8, 0.5], 'bark'),
      c([-5, 3, -4.5], [0.5, 0.8, 9], 'bark'), c([4.5, 3, -4.5], [0.5, 0.8, 9], 'bark'),
    ] },
    ...Array.from({ length: 16 }, (_, i) => {
      const angle = i * 22.5 + 8, [x, z] = around(angle, 5.25 + (i % 2) * 0.25)
      return bone(`f${i}`, 'twig', [x, 3.4 + [0.5, -0.3, 0.2, 0.7][i % 4], z], i === 1 ? 4.6 : SIZES[i % 4], angle, 16 + (i % 3) * 9, i)
    }),
    ...[-62, 40, 118, 200].map((angle, i) => {
      const [x, z] = around(angle, 5.2)
      return { name: `leaf${i}`, parent: 'twig', pivot: [x, 3.8, z], rotation: [-30, angle, i % 2 ? 28 : -28], cubes: [c([x - 0.8, 3.8, z - 0.05], [1.6, 3, 0.1], 'leaf', flat)] }
    }),
    // Two strings of small flowers beside the face.
    ...[[5.35, 1.6, 0], [5.35, -0.4, 1]].flatMap(([x, z, n]) => [0, 1, 2].map(k => (
      bone(`string${n}${k}`, k ? `string${n}${k - 1}` : 'twig', [x, 1.9 - k * 1.75 - n * 0.6, z], 1.8 - k * 0.3, k ? 0 : 90, 0, k + n, { anim: 'sway', amp: 5, speed: 0.9 + n * 0.2 })))),
  ],
}

const halo = {
  id: 'cherry_halo', name: 'Blütenring', slot: 'hat', anchor: 'head', density: D, palettes: cherry.palettes, mats: MATS,
  bones: [
    { name: 'float', pivot: [0, 8.6, 0], anim: 'bob', amp: 0.5, cubes: [] },
    { name: 'ring', parent: 'float', pivot: [0, 8.6, 0], anim: 'spin', speed: 1.1, cubes: [] },
    ...Array.from({ length: 12 }, (_, i) => bone(`f${i}`, 'ring', [5.4 * Math.sin(i * 30 * RAD), 8.6 + (i % 2) * 0.45, 5.4 * Math.cos(i * 30 * RAD)], i % 2 ? 2.3 : 3.2, i * 30, 48, i, { glow: true })),
    // Petals circling the other way below it.
    { name: 'drift', parent: 'float', pivot: [0, 8.6, 0], anim: 'spin', speed: -1.7, cubes: [] },
    ...Array.from({ length: 7 }, (_, i) => {
      const a = i * 51.4, x = (6.6 + (i % 3) * 0.7) * Math.sin(a * RAD), z = (6.6 + (i % 3) * 0.7) * Math.cos(a * RAD), y = 7.2 - (i % 4) * 0.9
      return { name: `p${i}`, parent: 'drift', pivot: [x, y, z], rotation: [-40 + i * 13, a, i * 50], cubes: [c([x - 0.55, y - 0.65, z], [1.1, 1.3, 0.1], 'petal', { ...flat, glow: true })] }
    }),
  ],
}

/** Cloth with single petals strewn over it. */
const strewn = t => {
  const cell = 9, gx = Math.floor(t.x / cell), gy = Math.floor(t.y / cell), n = k => L.noise(t.seed + k, gx, gy)
  const h = petal((t.x + 0.5 - gx * cell) / D, (t.y + 0.5 - gy * cell) / D, [1.1 + (n(1) - 0.5) * 0.6, 1.1 + (n(2) - 0.5) * 0.6].map((v, i) => v - 0.8 * [Math.cos(n(3) * 6.28), Math.sin(n(3) * 6.28)][i]), n(3) * 360, 1.6, 1.5)
  return h ? L.mix(t.P.a, t.P.b, 0.25 * (1 - h.u)) : L.satin('b')(t)
}
const ribbon = {
  id: 'cherry_ribbon', name: 'Blütenband', slot: 'bandana', anchor: 'head', density: D, palettes: cherry.palettes, mats: { ...MATS, cloth: strewn, hem: L.satin('d') },
  bones: [
    { name: 'band', pivot: [0, 1.6, 0], cubes: [
      c([-4.75, 0.7, -4.75], [9.5, 1.9, 9.5], 'cloth'), c([-4.8, 0.55, -4.8], [9.6, 0.25, 9.6], 'hem'), c([-4.8, 2.5, -4.8], [9.6, 0.25, 9.6], 'hem'),
      c([-0.8, 0.8, -5.5], [1.6, 1.7, 0.8], 'cloth'),
    ] },
    bone('front', 'band', [3.1, 1.9, 5], 3.4, 12, 8, 0), bone('front2', 'band', [4.95, 0.9, 3.4], 2.2, 68, 6, 1),
    ...[[-1, 34], [1, -34]].map(([side, turn]) => ({ name: `loop${side}`, parent: 'band', pivot: [side * 0.6, 1.7, -5.3], rotation: [0, 0, turn * 0.6], anim: 'swayz', amp: 3, cubes: [c([side > 0 ? 0.6 : -3.6, 0.7, -5.6], [3, 2, 0.6], 'cloth')] })),
    ...[[-1, 14, 1], [1, -14, 1.25]].flatMap(([side, turn, speed]) => [
      { name: `tail${side}`, parent: 'band', pivot: [side * 0.5, 1, -5.3], rotation: [16, 0, turn], anim: 'sway', amp: 10, speed, cubes: [c([side * 0.5 - 0.75, -3.6, -5.4], [1.5, 4.8, 0.2], 'cloth')] },
      { name: `end${side}`, parent: `tail${side}`, pivot: [side * 0.5, -3.6, -5.3], anim: 'sway', amp: 14, speed, cubes: [c([side * 0.5 - 0.75, -7.8, -5.4], [1.5, 4.2, 0.2], 'cloth'), c([side * 0.5 - 0.8, -8, -5.45], [1.6, 0.3, 0.3], 'hem')] },
    ]),
  ],
}

// ---------------------------------------------------------------- face: a fox mask pushed to the side of the head

const fox = drawn((x, y, P) => {
  const X = Math.abs(x), ear = y > 1.6 ? 1.55 - (y - 1.6) * 0.42 : 0
  const face = y <= 2.4 && y > -3.9 && X < (y > -0.4 ? 3.75 - Math.max(0, y - 1.2) * 0.35 : 3.75 * Math.sqrt(Math.max(0, 1 - ((y + 0.4) / 3.7) ** 2)))
  const inEar = ear > 0 && Math.abs(X - 2.3 - (y - 1.6) * 0.12) < ear
  if (!face && !inEar) return null
  const white = L.shade(L.mix(P.a, [255, 255, 255, 255], 0.6), 1 - (3 - y) * 0.014), red = L.shade(P.b, 0.82)
  if (inEar && y > 2.4) return Math.abs(X - 2.3 - (y - 1.6) * 0.12) < ear - 0.55 && y < 4.4 ? red : white
  // Eyes: narrow, rising outwards, lined.
  const lid = 0.35 + (X - 1.9) * 0.32, eye = Math.abs(X - 1.9) < 1.25 ? Math.abs(y - lid) - 0.34 * Math.sqrt(1 - ((X - 1.9) / 1.25) ** 2) : 9
  if (eye < 0) return L.shade(P.c, 0.55)
  if (eye < 0.2) return red
  if (Math.abs(y - 1.75 - (X - 1.4) * 0.25) < 0.17 && X > 0.9 && X < 2.3) return red
  // Three strokes on each cheek, a drop between the eyes.
  for (const k of [0, 1, 2]) if (Math.abs(y + 1.15 + k * 0.62 - (X - 2.4) * 0.3) < 0.13 && X > 1.95 + k * 0.12 && X < 3.2 - k * 0.25) return red
  if (petal(x, y, [0, 0.9], 90, 1.4, 1.1)) return P.d
  return white
})
const mask = {
  id: 'cherry_fox', name: 'Blütenfuchs', slot: 'mask', anchor: 'head', density: D, palettes: cherry.palettes,
  mats: { ...MATS, fox, muzzle: t => L.shade(L.mix(t.P.a, [255, 255, 255, 255], 0.55), t.face === 'ny' ? 0.85 : 1), snout: t => (t.face === 'pz' && t.y < t.h * 0.38 && Math.abs(t.x + 0.5 - t.w / 2) < t.w * 0.24 ? L.shade(t.P.c, 0.7) : L.mix(t.P.a, [255, 255, 255, 255], t.face === 'ny' ? 0.35 : 0.6)), cord: L.satin('b') },
  bones: [
    { name: 'cord', pivot: [0, 1.5, 0], rotation: [0, 0, 10], cubes: [c([-4.7, 1.4, -4.7], [9.4, 0.6, 9.4], 'cord')] },
    { name: 'mask', pivot: [5.1, 2.4, 1.6], rotation: [-10, 68, 0], cubes: [
      c([1.1, -1.9, 1.7], [8, 9.6, 0.5], 'fox', flat),
      c([4.1, -1.2, 2], [2, 1.7, 0.6], 'muzzle'), c([4.4, -1, 2.6], [1.4, 1.2, 0.5], 'snout'),
    ] },
    bone('f0', 'mask', [8.2, 4.8, 2.6], 2.8, 0, 10, 0), bone('f1', 'mask', [8.7, 3, 2.5], 1.9, 14, 0, 1),
    { name: 'tassel', parent: 'mask', pivot: [8.3, 1.6, 2.2], anim: 'swayz', amp: 9, cubes: [c([8.1, -2.4, 2.1], [0.3, 4, 0.3], 'cord'), c([7.8, -4, 1.9], [0.9, 1.8, 0.7], 'cord')] },
  ],
}

// ---------------------------------------------------------------- back

const R = 10.4, LEAN = 17, SIDES = 12, HALF = 180 / SIDES
const ON_PAPER = [[4.6, 3.6, 2.9, 10], [-5.4, 1.4, 2.5, 40], [1.4, -6.1, 2.7, 25], [-3, 6.7, 1.7, 60], [7.4, -1.6, 1.7, 5], [-5.1, -5, 1.6, 50], [0.9, 7.2, 1.4, 30]]
/** Oiled paper on bamboo ribs. x, y from the middle, seen from outside. */
const paper = (x, y, P, rib) => {
  const r = Math.hypot(x, y)
  if (r < 1) return L.shade(P.c, 1.15)
  for (const [fx, fy, size, turn] of ON_PAPER) { const f = flower(P, x - fx, y - fy, size, turn); if (f) return f }
  if (r > R * 0.955) return P.d
  let k = r > 7.9 && r < 9.2 ? L.mix(P.a, P.b, 0.35) : L.mix(L.shade(P.b, 0.86), P.b, Math.min(1, r / R))
  if (r < 2.4) k = L.shade(P.b, 0.66)
  return L.shade(k, rib < 0.13 ? 0.74 : 1.02)
}
const wedge = turn => t => {
  if (t.face !== 'pz' && t.face !== 'nz') return null
  const x = (t.face === 'pz' ? 1 : -1) * ((t.x + 0.5) / D - t.w / D / 2) / Math.cos(LEAN * RAD), y = R - (t.y + 0.5) / D, edge = y * Math.tan(HALF * RAD)
  if (Math.abs(x) > edge + 0.16 || y < 0) return null
  const s = Math.sin(turn * RAD), k = Math.cos(turn * RAD)
  return paper(x * k - y * s, x * s + y * k, t.P, Math.min(Math.abs(x), edge - Math.abs(x)))
}
const turns = Array.from({ length: SIDES }, (_, i) => i * 360 / SIDES)
const WIDE = Math.ceil(2 * R * Math.tan(HALF * RAD) + 0.4)
const umbrella = {
  id: 'cherry_umbrella', name: 'Papierschirm', slot: 'backpack', anchor: 'body', density: D, palettes: cherry.palettes,
  mats: { ...MATS, knob: L.metal('d'), ...Object.fromEntries(turns.map((turn, i) => [`side${i}`, wedge(turn)])) },
  bones: [
    { name: 'pole', pivot: [0, -4.5, -3], rotation: [0, 0, -14], anim: 'swayz', amp: 2, speed: 0.6, cubes: [
      c([-0.35, -4.85, -6.6], [0.7, 0.7, 4.4], 'bark'), c([-0.7, -5.2, -7.3], [1.4, 1.4, 0.9], 'knob'),
    ] },
    ...turns.map((turn, i) => ({ name: `side${i}`, parent: 'pole', pivot: [0, -4.5, -6.6], rotation: [LEAN, 0, turn], cubes: [c([-WIDE / 2, -4.5, -6.65], [WIDE, R, 0.1], `side${i}`, flat)] })),
  ],
}

/** The crown of a cherry tree: tufts of petals, light on top, flowers here and there. */
const canopy = t => {
  let best = 9, tone = 0
  const cell = 5, cx = Math.floor(t.x / cell), cy = Math.floor(t.y / cell)
  for (let gx = cx - 1; gx <= cx + 1; gx++) for (let gy = cy - 1; gy <= cy + 1; gy++) {
    const d = Math.hypot(t.x - (gx + L.noise(t.seed, gx, gy)) * cell, t.y - (gy + L.noise(t.seed + 1, gx, gy)) * cell)
    if (d < best) { best = d; tone = L.noise(t.seed + 2, gx, gy) }
  }
  if (best < 0.75) return tone > 0.6 ? t.P.d : L.shade(t.P.a, 1.25)
  const low = t.face === 'ny' ? 0.72 : t.face === 'py' ? 1.08 : 1.06 - t.y / t.h * 0.2
  return L.shade(L.mix(t.P.b, t.P.a, 0.2 + tone * 0.6), low * (best > 3.1 ? 0.84 : 1))
}
const tuft = (x, y, z, w, h, d) => [
  c([x - w / 2, y, z - d / 2], [w, h, d], 'canopy'), c([x - w / 2 + 0.6, y - 0.6, z - d / 2 + 0.6], [w - 1.2, h + 1.2, d - 1.2], 'canopy'),
]
const bonsai = {
  id: 'cherry_bonsai', name: 'Kirschbaum', slot: 'backpack', anchor: 'body', density: D, palettes: cherry.palettes,
  mats: { ...MATS, canopy, pot: L.plastic('d'), rim: L.metal('d'), soil: L.fur('c'), strap: L.leather('c') },
  bones: [
    { name: 'pot', pivot: [0, -9, -2], anim: 'bounce', amp: 0.4, cubes: [
      c([-3, -11.2, -6.6], [6, 2.2, 4.4], 'pot'), c([-3.4, -9.2, -7], [6.8, 0.8, 5], 'rim'), c([-2.9, -8.7, -6.5], [5.8, 0.5, 4], 'soil'),
      c([-3.2, -12, -2.35], [0.9, 12, 0.3], 'strap'), c([2.3, -12, -2.35], [0.9, 12, 0.3], 'strap'),
    ] },
    { name: 'trunk', parent: 'pot', pivot: [0.6, -8.4, -4.6], rotation: [0, 0, 16], cubes: [c([-0.4, -8.6, -5.5], [2, 3.6, 2], 'bark')] },
    { name: 'stem', parent: 'trunk', pivot: [0.6, -5.2, -4.6], rotation: [0, 0, -36], anim: 'swayz', amp: 1.5, speed: 0.6, cubes: [c([-0.2, -5.6, -5.3], [1.6, 5, 1.6], 'bark')] },
    { name: 'arm', parent: 'stem', pivot: [0.4, -3.4, -4.6], rotation: [0, 0, 62], cubes: [c([-0.1, -3.4, -5.1], [1, 4.2, 1], 'bark')] },
    { name: 'crown', parent: 'stem', pivot: [0.6, -0.6, -4.8], rotation: [0, 0, 20], anim: 'swayz', amp: 2, speed: 0.6, cubes: [...tuft(0.8, -1.4, -5.6, 7.2, 3.2, 5), ...tuft(0.2, 1.4, -5.6, 4.6, 2.4, 4)] },
    { name: 'side', parent: 'arm', pivot: [0.4, 0.6, -4.8], rotation: [0, 0, -46], anim: 'swayz', amp: 2.5, speed: 0.8, cubes: tuft(0, 0, -5.4, 4.6, 2.4, 4) },
    bone('f0', 'crown', [2.2, 0.6, -8.3], 2.6, 180, 10, 0), bone('f1', 'crown', [-1.4, 0.2, -8.25], 2, 180, 0, 1), bone('f2', 'crown', [0.4, 3, -7.8], 1.9, 180, 22, 2),
    bone('f3', 'side', [0.6, 1.4, -7.6], 2, 180, 8, 1), bone('f4', 'crown', [4.6, 0.4, -5.6], 2.2, 90, 6, 2),
    ...[[2.6, -3.6, -7.4], [-2.8, -5.4, -7.6], [3.4, -7, -6.6], [-0.8, -6.6, -8]].map(([x, y, z], i) => (
      { name: `p${i}`, parent: 'pot', pivot: [x, y, z], rotation: [20 * i, 40 * i, 70 * i], anim: 'bob', amp: 0.9, speed: 0.6 + i * 0.15, cubes: [c([x - 0.5, y - 0.6, z], [1, 1.2, 0.1], 'petal', flat)] })),
  ],
}

module.exports = [wreath, halo, ribbon, mask, umbrella, bonsai]
