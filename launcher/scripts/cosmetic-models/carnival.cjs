'use strict'
/** Beta 17's mixed set: a saucer and a storm cloud over the head, a burger, a crystal, two big weapons for the back, a skull, a gold chain and a little robot. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const G = { glow: true }
const clamp = v => Math.max(0, Math.min(1, v))
const rough = (role, k = 0.1) => t => L.shade(t.P[role], (t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.74 : 1.02 - 0.12 * (t.y / t.h)) + (L.noise(t.seed, t.x, t.y) - 0.5) * k)

// ---------------------------------------------------------------- flying saucer

const LAMPS = 8
/** A noodle: pale lines running along the cube, so a block of them looks like many. */
const noodle = t => L.shade(t.P.b, (t.face === 'ny' ? 0.72 : 1.02) + ((t.face === 'py' ? t.x + Math.round(Math.sin(t.y * 0.5 + t.seed) * 1.3) : t.x) % 3 === 0 ? -0.24 : 0.03))
const strand = (i, x, z, len) => ({ name: `strand${i}`, parent: 'bowl', pivot: [x, 9.3, z], anim: i % 2 ? 'sway' : 'swayz', amp: 5, speed: 0.9 + i * 0.07, cubes: [
  c([x - 0.45, 9.2 - len, z - 0.45], [0.9, len + 0.6, 0.9], 'noodle'), c([x * 0.86 - 0.45, 9.4, z * 0.86 - 0.45], [0.9 + Math.abs(x) * 0.1, 0.6, 0.9 + Math.abs(z) * 0.1], 'noodle')] })
const ramen = {
  id: 'ramen_hat', name: 'Ramen-Schüssel', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Klassisch', a: '#c8282f', b: '#ffe08a', c: '#fbf4e8', d: '#5fae3c', e: '#b9702e' }, blossom: { name: 'Kirschblüte', a: '#ff7fb4', b: '#fff0b8', c: '#fff4fa', d: '#8fd46a', e: '#e39a6a' },
    night: { name: 'Nacht', a: '#262338', b: '#ffd75f', c: '#8f7bff', d: '#59b06a', e: '#8a4a2a' }, sea: { name: 'Blau & Weiß', a: '#2c5fb8', b: '#ffe6a0', c: '#f4f8ff', d: '#5fae3c', e: '#b9702e' },
  },
  mats: {
    // A band of the bowl pattern runs around under the rim.
    bowl: t => L.shade(t.face !== 'py' && t.face !== 'ny' && (t.y === 2 || t.y === 6 || (t.y > 2 && t.y < 6 && (t.x + (t.y === 4 ? 2 : 0)) % 6 < 2)) ? t.P.c : t.P.a, t.face === 'ny' ? 0.72 : 1.06 - 0.16 * (t.y / t.h)),
    rim: t => L.shade(t.P.c, t.face === 'py' ? 1.05 : 0.94), soup: t => L.shade(t.P.e, 1.05 + (L.noise(t.seed, t.x >> 1, t.y >> 1) > 0.82 ? 0.3 : 0)), noodle,
    egg: t => { const r = Math.hypot((t.x + 0.5) / t.w - 0.5, (t.y + 0.5) / t.h - 0.5); return t.face === 'pz' || t.face === 'py' ? (r < 0.27 ? [255, 172, 46, 255] : [255, 250, 240, 255]) : [236, 226, 212, 255] },
    fish: t => { const x = t.x - t.w / 2 + 0.5, y = t.y - t.h / 2 + 0.5, r = Math.hypot(x, y), a = Math.atan2(y, x); return (t.face === 'pz' || t.face === 'nz') && Math.abs(((a / Math.PI + r * 0.55 + 4) % 2) - 1) < 0.34 && r < t.w * 0.4 ? [255, 110, 160, 255] : [255, 250, 250, 255] },
    leek: rough('d', 0.12), nori: () => [28, 52, 40, 255], stick: L.wood('e'),
  },
  bones: [
    { name: 'bowl', pivot: [0, 4.4, 0], rotation: [-3, 0, 4], cubes: [
      c([-3.2, 4, -3.2], [6.4, 0.8, 6.4], 'rim'), c([-4.7, 4.7, -4.7], [9.4, 1.6, 9.4], 'bowl'), c([-5.6, 6.2, -5.6], [11.2, 2.4, 11.2], 'bowl'),
      c([-6, 8.5, -6], [12, 0.6, 0.8], 'rim'), c([-6, 8.5, 5.2], [12, 0.6, 0.8], 'rim'), c([-6, 8.5, -5.2], [0.8, 0.6, 10.4], 'rim'), c([5.2, 8.5, -5.2], [0.8, 0.6, 10.4], 'rim'),
      c([-5.2, 8.3, -5.2], [10.4, 0.4, 10.4], 'soup'), c([-4.2, 8.6, -3.4], [8.2, 0.9, 7.4], 'noodle'), c([-2.9, 9.4, -2.6], [5.4, 0.9, 5], 'noodle'), c([-1.6, 10.2, -1.7], [3.1, 0.7, 2.9], 'noodle'),
      c([2.4, 9.3, 1.9], [0.7, 0.7, 0.7], 'leek'), c([-0.4, 10.2, 2.2], [0.7, 0.6, 0.7], 'leek'), c([3.6, 9.2, -0.8], [0.7, 0.6, 0.7], 'leek'), c([-3.6, 9.4, -1.2], [0.7, 0.6, 0.7], 'leek'),
    ] },
    { name: 'egg', parent: 'bowl', pivot: [-2.6, 9.6, 2.6], rotation: [-28, -12, 6], cubes: [c([-4.1, 8.7, 2.2], [3, 3, 1.2], 'egg')] },
    { name: 'fish', parent: 'bowl', pivot: [2.4, 9.8, 2.8], rotation: [-24, 16, -8], cubes: [c([1, 8.8, 2.5], [2.9, 2.9, 0.6], 'fish')] },
    { name: 'nori', parent: 'bowl', pivot: [0, 9, -4], rotation: [-12, 0, 0], cubes: [c([-2.6, 8.6, -4.4], [3, 4.2, 0.25], 'nori'), c([-0.6, 8.6, -4], [3, 3.6, 0.25], 'nori')] },
    { name: 'stickA', parent: 'bowl', pivot: [3, 9.4, -2], rotation: [-10, 0, -38], cubes: [c([2.75, 8.4, -2.25], [0.5, 9, 0.5], 'stick')] },
    { name: 'stickB', parent: 'bowl', pivot: [3, 9.4, -1], rotation: [6, 0, -44], cubes: [c([2.75, 8.4, -1.25], [0.5, 9, 0.5], 'stick')] },
    strand(1, -5.9, 2.4, 5.6), strand(2, -5.9, 0.9, 3.8), strand(3, 5.9, 3, 4.6), strand(4, 3.6, 5.9, 2.8), strand(5, -4.6, 5.9, 3.6), strand(6, 5.9, -2.6, 3.4), strand(7, -1.6, -5.9, 5), strand(8, 1.2, -5.9, 3.6),
  ],
}

const ufo = {
  id: 'ufo', name: 'UFO', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Silber & Grün', a: '#aeb7c8', b: '#7dff6a', c: '#bff4ff', d: '#6fd24f' }, blossom: { name: 'Blüte', a: '#f29cc4', b: '#fff0a8', c: '#ffe3f2', d: '#ff5fa8' },
    night: { name: 'Nacht', a: '#343a55', b: '#5fd0ff', c: '#a9b8ff', d: '#9b6bff' }, gold: { name: 'Gold', a: '#e2ad3a', b: '#ff6a4a', c: '#fff0c0', d: '#6fd24f' },
  },
  mats: {
    hull: t => {
      const ring = Math.hypot(t.x - t.w / 2 + 0.5, t.y - t.h / 2 + 0.5) / (t.w / 2)
      if (t.face === 'py' || t.face === 'ny') return L.shade(t.P.a, (t.face === 'ny' ? 0.68 : 1.06) + (Math.abs((ring * 3) % 1 - 0.5) < 0.09 ? -0.2 : 0.04))
      return L.shade(t.P.a, 1.3 - 0.5 * ((t.y + 0.5) / t.h))
    },
    // Glass: only its rim and the shine are painted.
    dome: t => { const rim = t.x === 0 || t.y === 0 || t.x === t.w - 1; return rim ? L.shade(t.P.c, 1.1) : t.face !== 'ny' && (t.x + t.y === 6 || t.x + t.y === 8) && t.y > 1 ? L.shade(t.P.c, 1.6) : null },
    lamp: t => L.shade(t.P.b, t.y === 0 ? 1.4 : 1.05), alien: rough('d', 0.06), eye: () => [18, 16, 26, 255],
    beam: t => (t.face === 'py' || t.face === 'ny' ? null : t.y % 4 === 0 || (t.y % 4 === 2 && t.x % 3 === 0) ? L.shade(t.P.b, 1.25) : null),
  },
  bones: [
    { name: 'ship', pivot: [0, 10, 0], rotation: [5, 0, -7], anim: 'bob', amp: 0.55, speed: 0.9, cubes: [
      c([-7, 9.2, -3], [14, 0.9, 6], 'hull'), c([-3, 9.2, -7], [6, 0.9, 14], 'hull'), c([-5.4, 9.15, -5.4], [10.8, 1, 10.8], 'hull'),
      c([-4.2, 8.6, -4.2], [8.4, 0.6, 8.4], 'hull'), c([-4.3, 10.1, -4.3], [8.6, 0.6, 8.6], 'hull'), c([-3, 10.7, -3], [6, 0.35, 6], 'hull'),
      c([-0.95, 11, -0.8], [1.9, 1.7, 1.6], 'alien'), c([-0.7, 11.7, 0.75], [0.5, 0.65, 0.2], 'eye'), c([0.2, 11.7, 0.75], [0.5, 0.65, 0.2], 'eye'),
      c([-2.4, 11, -2.4], [4.8, 2.4, 4.8], 'dome'), c([-1.6, 13.4, -1.6], [3.2, 0.5, 3.2], 'dome'),
      c([-1.6, 8.3, -1.6], [3.2, 0.35, 3.2], 'lamp', G),
      c([-2, 6.6, -2], [4, 1.7, 4], 'beam', G), c([-2.8, 4.9, -2.8], [5.6, 1.7, 5.6], 'beam', G),
    ] },
    { name: 'lamps', parent: 'ship', pivot: [0, 9.6, 0], anim: 'spin', speed: 2.6, cubes: [] },
    ...Array.from({ length: LAMPS }, (_, i) => ({ name: `lamp${i}`, parent: 'lamps', pivot: [0, 9.6, 0], rotation: [0, i * 360 / LAMPS, 0], cubes: [c([-0.45, 9.95, 5.1], [0.9, 0.5, 0.9], 'lamp', G)] })),
  ],
}

// ---------------------------------------------------------------- storm cloud

const PUFFS = [[-5, 9, -3, 10, 3, 6.4], [-3.4, 10.4, -3.6, 6, 3.3, 6], [-6.4, 9.3, -2, 3, 2.4, 4.4], [3.2, 9.4, -2.4, 3.6, 2.7, 4.6], [-1.4, 12.6, -2.2, 4.2, 1.8, 3.8], [1.6, 11.2, -2.8, 3.4, 2.2, 4.6], [-4.6, 11, -2.2, 2.6, 1.9, 4], [-2.4, 8.4, -2.2, 5.4, 0.9, 4.6]]
const cloud = {
  id: 'storm_cloud', name: 'Gewitterwolke', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Gewitter', a: '#7d8496', b: '#ffe45c', c: '#5bb4ff' }, dark: { name: 'Unwetter', a: '#3e4152', b: '#b48aff', c: '#7f9dff' },
    blossom: { name: 'Zuckerwatte', a: '#ffb6d8', b: '#ff5fa8', c: '#ff8fc4' }, white: { name: 'Schönwetter', a: '#f2f6ff', b: '#ffc93c', c: '#8fdcff' },
  },
  mats: {
    puff: t => {
      const v = t.face === 'py' ? 0 : t.face === 'ny' ? 1 : (t.y + 0.5) / t.h, wave = Math.sin(t.x * 0.7 + t.seed) * 0.5 + Math.sin(t.y * 0.8 + t.x * 0.3 + t.seed * 2) * 0.5
      return L.shade(t.P.a, 1.26 - v * 0.42 + wave * 0.06)
    },
    bolt: t => L.shade(t.P.b, 1.05 + 0.3 * (1 - t.y / t.h)), drop: t => L.shade(t.P.c, t.y === 0 ? 1.4 : 1),
  },
  bones: [
    { name: 'cloud', pivot: [0, 10, 0], anim: 'bob', amp: 0.4, speed: 0.7, cubes: PUFFS.map(([x, y, z, w, h, d]) => c([x, y, z], [w, h, d], 'puff')) },
    { name: 'bolt', parent: 'cloud', pivot: [1.6, 8.6, 1.4], rotation: [0, 0, 10], anim: 'flicker', speed: 1.3, cubes: [c([0.9, 7, 1.1], [1.5, 1.8, 0.6], 'bolt', G), c([0.1, 5.9, 1.1], [1.7, 1.3, 0.6], 'bolt', G), c([0.4, 4.7, 1.1], [0.7, 1.4, 0.6], 'bolt', G)] },
    ...[[-3.6, 6.9, 1.2, 1.4], [-2, 5.7, -1.4, 1.1], [3.7, 6.4, -1.2, 1.7], [-4.6, 5.6, -0.6, 0.9], [4.4, 7.2, 1.6, 1.25]].map(([x, y, z, speed], i) => ({ name: `drop${i}`, parent: 'cloud', pivot: [x, y, z], anim: 'bob', amp: 1, speed: speed * 2, cubes: [c([x - 0.25, y, z - 0.25], [0.5, 1.1, 0.5], 'drop', G)] })),
  ],
}

// ---------------------------------------------------------------- burger

const seeds = t => {
  const base = L.shade(t.P.a, (t.face === 'py' ? 1.12 : 1.06 - 0.26 * (t.y / t.h)) + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.05)
  const gx = Math.floor(t.x / 5), gy = Math.floor(t.y / 4), ox = 1 + Math.floor(L.noise(t.seed + 3, gx, gy) * 3), oy = 1 + Math.floor(L.noise(t.seed + 5, gx, gy) * 2)
  return t.face !== 'ny' && t.x % 5 === ox && (t.y % 4 === oy || (t.face === 'py' && t.y % 4 === oy + 1)) ? [255, 240, 205, 255] : base
}
const frill = Array.from({ length: 12 }, (_, i) => i)
const burger = {
  id: 'burger_hat', name: 'Burger', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Klassisch', a: '#dd9340', b: '#6b3a22', c: '#ffc431', d: '#5fb83a', e: '#e2382f' }, blossom: { name: 'Kirschblüte', a: '#ff9ec8', b: '#8a3f5c', c: '#ffe27a', d: '#8fd46a', e: '#ff4f8f' },
    black: { name: 'Schwarz', a: '#3a343c', b: '#5a2f22', c: '#ffb02e', d: '#57a83a', e: '#d6342c' },
  },
  mats: {
    bun: rough('a', 0.06), top: seeds, tomato: rough('e', 0.08), cheese: t => L.shade(t.P.c, t.face === 'py' ? 1.12 : 1 - 0.1 * (t.y / t.h)), leaf: t => L.shade(t.P.d, 0.95 + Math.sin(t.x * 1.1 + t.seed) * 0.16),
    patty: t => L.shade(t.P.b, 0.95 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.42 + (t.y === 0 ? 0.12 : 0)), stick: L.wood('a'), flag: t => L.shade(t.P.e, t.y % 4 < 2 ? 1 : 1.75),
  },
  bones: [
    { name: 'bun', pivot: [0, 4.4, 0], rotation: [-4, 0, 5], cubes: [
      c([-5.2, 3.9, -5.2], [10.4, 1.7, 10.4], 'bun'), c([-5.7, 5.6, -5.7], [11.4, 0.45, 11.4], 'leaf'), c([-5.45, 6.05, -5.45], [10.9, 1.5, 10.9], 'patty'),
      c([-5.55, 7.55, -5.55], [11.1, 0.4, 11.1], 'cheese'), c([-5, 7.95, -5], [10, 0.7, 10], 'tomato'), c([-5.6, 8.6, -5.6], [11.2, 0.35, 11.2], 'leaf'),
      c([-5.5, 8.95, -5.5], [11, 1.9, 11], 'top'), c([-4.8, 10.85, -4.8], [9.6, 1.1, 9.6], 'top'), c([-3.5, 11.95, -3.5], [7, 0.7, 7], 'top'),
      // The cheese hangs over the patty.
      c([-3.4, 6.5, 5.45], [2.6, 1.1, 0.25], 'cheese'), c([1.2, 6, 5.45], [1.9, 1.6, 0.25], 'cheese'), c([5.45, 6.3, -2.4], [0.25, 1.3, 2.8], 'cheese'), c([-5.7, 6.2, -0.6], [0.25, 1.4, 2.2], 'cheese'), c([-1.6, 6.3, -5.7], [3, 1.3, 0.25], 'cheese'),
      c([-0.2, 12.4, -0.2], [0.4, 3.2, 0.4], 'stick'),
    ] },
    ...frill.map(i => ({ name: `frill${i}`, parent: 'bun', pivot: [0, 5.7, 0], rotation: [0, i * 30, 0], cubes: [c([-1.1, 5.1 + (i % 2) * 0.3, 5.75 + (i % 3 ? 0 : 0.5)], [2.2, 0.7, 0.5], 'leaf')] })),
    { name: 'flag', parent: 'bun', pivot: [0.2, 14.6, 0], anim: 'swayz', amp: 5, speed: 1.4, cubes: [c([0.2, 13.7, -0.1], [2.9, 1.8, 0.2], 'flag')] },
  ],
}

// ---------------------------------------------------------------- end crystal on the back

const [CX, CY, CZ] = [0, -5.2, -7.6]
/** The twelve edges and six panes of a cube standing around the centre. */
const cage = (h, w, edge, pane) => [
  ...[-1, 1].flatMap(a => [-1, 1].flatMap(b => [
    c([CX - h, CY + a * h - w / 2, CZ + b * h - w / 2], [h * 2, w, w], edge, G), c([CX + a * h - w / 2, CY - h, CZ + b * h - w / 2], [w, h * 2, w], edge, G), c([CX + a * h - w / 2, CY + b * h - w / 2, CZ - h], [w, w, h * 2], edge, G),
  ])),
  c([CX - h, CY - h, CZ - h], [h * 2, h * 2, h * 2], pane, G),
]
const crystal = {
  id: 'crystal_pack', name: 'End-Kristall', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Ende', a: '#d9a8ff', b: '#ff5fd0', c: '#241a33', d: '#8a5cff' }, blossom: { name: 'Blüte', a: '#ffc2dd', b: '#ff3f96', c: '#33182a', d: '#ff8fc0' }, ice: { name: 'Eis', a: '#c9f3ff', b: '#3fa9ff', c: '#16233c', d: '#6fe0ff' },
    ember: { name: 'Glut', a: '#ffd59a', b: '#ff4a1f', c: '#2b1512', d: '#ffa03c' }, emerald: { name: 'Smaragd', a: '#b9ffd6', b: '#1fcf74', c: '#10261d', d: '#5cf0a0' },
  },
  mats: {
    edge: t => L.shade(t.P.a, 1.15), pane: t => ((t.x + t.y) % 9 === 0 && t.x > 2 && t.y > 2 ? L.shade(t.P.a, 1.5) : null), inner: t => ((t.x + t.y) % 5 === 0 ? L.shade(t.P.d, 1.2) : null),
    core: t => L.mix(t.P.b, [255, 255, 255, 255], clamp(0.75 - Math.hypot(t.x - t.w / 2 + 0.5, t.y - t.h / 2 + 0.5) / t.w * 1.5)),
    stone: t => { const n = Math.sin(t.x * 0.9 + t.seed) + Math.sin(t.y * 1.1 + t.x * 0.4 + t.seed * 2); return n > 1.45 ? L.shade(t.P.d, 0.95) : L.shade(t.P.c, 1.05 + n * 0.07) },
    strap: L.leather('c'), rune: t => L.shade(t.P.d, 1.2),
  },
  bones: [
    { name: 'stand', pivot: [0, 0, 0], cubes: [
      c([-3, -11.6, -11], [6, 1.3, 8], 'stone'), c([-2.2, -10.4, -9.8], [4.4, 0.7, 4.4], 'stone'), c([-3, -11.6, -3.4], [6, 10.4, 1], 'stone'), c([-3.05, -7.4, -3.5], [6.1, 0.4, 0.3], 'rune', G),
      c([-3.05, -4.4, -3.5], [6.1, 0.4, 0.3], 'rune', G), c([-3.6, -11.2, 2.05], [1, 11.3, 0.3], 'strap'), c([2.6, -11.2, 2.05], [1, 11.3, 0.3], 'strap'), c([-3.6, 0, -3], [1, 0.3, 5.3], 'strap'), c([2.6, 0, -3], [1, 0.3, 5.3], 'strap'),
    ] },
    { name: 'float', pivot: [CX, CY, CZ], anim: 'bob', amp: 0.5, speed: 1.1, cubes: [] },
    { name: 'turn', parent: 'float', pivot: [CX, CY, CZ], anim: 'spin', speed: 2, cubes: [] },
    { name: 'outer', parent: 'turn', pivot: [CX, CY, CZ], rotation: [35, 0, 45], cubes: cage(2.3, 0.45, 'edge', 'pane') },
    { name: 'counter', parent: 'float', pivot: [CX, CY, CZ], anim: 'spin', speed: -3.4, cubes: [] },
    { name: 'inside', parent: 'counter', pivot: [CX, CY, CZ], rotation: [35, 0, 45], cubes: [...cage(1.45, 0.3, 'edge', 'inner'), c([CX - 0.95, CY - 0.95, CZ - 0.95], [1.9, 1.9, 1.9], 'core', G)] },
  ],
}

// ---------------------------------------------------------------- broad sword and scythe

const straps = [c([-4.15, -7.1, -2.35], [8.3, 1, 0.3], 'strap'), c([-4.15, -7.1, 2.05], [8.3, 1, 0.3], 'strap'), c([-4.35, -7.1, -2.3], [0.3, 1, 4.6], 'strap'), c([4.05, -7.1, -2.3], [0.3, 1, 4.6], 'strap')]
/** Dark steel: a bright cutting edge on both sides, a groove down the middle and marks of use. */
const steel = t => {
  if (t.face !== 'pz' && t.face !== 'nz') return L.shade(t.P.a, 1.3)
  const x = Math.min(t.x, t.w - 1 - t.x), mid = Math.abs(t.x - (t.w - 1) / 2)
  if (x < 2) return L.shade(t.P.a, x === 0 ? 1.75 : 1.5)
  if (mid < 1.2) return L.shade(t.P.b, 0.9 + 0.35 * Math.abs(Math.sin(t.y * 0.35 + t.seed)))
  const scratch = L.noise(t.seed + 4, (t.x + t.y) >> 1, t.y >> 3) > 0.93 ? 0.3 : 0
  return L.shade(t.P.a, 0.95 + scratch + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.1)
}
const Z = -3.5
const sword = {
  id: 'great_sword', name: 'Breitschwert', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Eisen & Rot', a: '#5c6270', b: '#d02435', c: '#2a2026', d: '#c9a24a' }, black: { name: 'Schwarz', a: '#2d2c36', b: '#8f97ab', c: '#17151b', d: '#767c8c' }, blossom: { name: 'Kirschblüte', a: '#ef8cb8', b: '#fff2f8', c: '#7a1f4e', d: '#ffd9e8' },
    nether: { name: 'Nether', a: '#3b2226', b: '#ff7a1f', c: '#1c1012', d: '#e6b84a' }, ice: { name: 'Frost', a: '#7fb4dc', b: '#eafcff', c: '#22365c', d: '#cfe3f2' },
  },
  mats: { steel, gold: L.metal('d'), grip: L.leather('c'), gem: L.bright(L.gem('b')), strap: L.leather('c') },
  bones: [
    { name: 'strap', pivot: [0, 0, 0], cubes: straps },
    { name: 'sword', pivot: [0, -6, Z], rotation: [0, 0, 36], cubes: [
      c([-0.6, 4.6, Z - 0.6], [1.2, 5.6, 1.2], 'grip'), c([-0.95, 10.1, Z - 0.95], [1.9, 1.5, 1.9], 'gold'), c([-4, 3.2, Z - 0.8], [8, 1.4, 1.6], 'gold'), c([-4.7, 3.5, Z - 0.65], [0.9, 1.9, 1.3], 'gold'), c([3.8, 3.5, Z - 0.65], [0.9, 1.9, 1.3], 'gold'),
      c([-0.8, 3.1, Z - 1.05], [1.6, 1.6, 2.1], 'gem', G), c([-2.4, 1.8, Z - 0.5], [4.8, 1.5, 1], 'steel'), c([-1.95, -14.2, Z - 0.42], [3.9, 16.1, 0.84], 'steel'),
      c([-1.5, -15.3, Z - 0.4], [3, 1.2, 0.8], 'steel'), c([-1, -16.3, Z - 0.38], [2, 1.1, 0.76], 'steel'), c([-0.45, -17.2, Z - 0.35], [0.9, 1, 0.7], 'steel'),
    ] },
    { name: 'cloth', parent: 'sword', pivot: [0.8, 9.6, Z], rotation: [0, 0, -36], anim: 'swayz', amp: 9, speed: 0.9, cubes: [c([0.5, 5.6, Z - 0.1], [0.9, 4, 0.2], 'grip')] },
  ],
}
// The blade of the scythe: pieces that bend further and get narrower.
const BLADE = [[4.2, 3, -8], [4, 2.7, -14], [3.6, 2.1, -16], [3, 1.4, -17], [2.3, 0.7, -17]]
const scythe = {
  id: 'soul_scythe', name: 'Seelensense', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Seele', a: '#2b2c38', b: '#4fe3ff', c: '#3a2a22', d: '#8b93a6' }, void: { name: 'Leere', a: '#231c30', b: '#b05cff', c: '#1a1422', d: '#77698c' }, blossom: { name: 'Blüte', a: '#5a2a44', b: '#ff6fb4', c: '#7a4a3a', d: '#ffd0e4' }, blood: { name: 'Blut', a: '#2a1c20', b: '#ff2f42', c: '#1d1416', d: '#8c7a7c' },
  },
  mats: {
    blade: t => {
      if (t.face !== 'pz' && t.face !== 'nz') return L.shade(t.P.b, 1.1)
      const low = (t.h - 1 - t.y) / t.h
      return low < 0.2 ? L.shade(t.P.b, 1.35) : low < 0.36 ? L.mix(t.P.b, t.P.a, 0.55) : L.shade(t.P.a, 1 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.16 + (t.y === 0 ? 0.3 : 0))
    },
    pole: t => L.shade(t.P.c, 1 + ((t.y + t.x) % 9 < 2 ? 0.35 : 0) + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.12), iron: L.metal('d'), soul: t => L.shade(t.P.b, 1.25), strap: L.leather('c'),
  },
  bones: [
    { name: 'strap', pivot: [0, 0, 0], cubes: straps },
    { name: 'pole', pivot: [0, -6, Z], rotation: [0, 0, 28], cubes: [
      c([-0.45, -16.5, Z - 0.45], [0.9, 27.5, 0.9], 'pole'), c([-0.7, 9.4, Z - 0.7], [1.4, 2.4, 1.4], 'iron'), c([-0.65, 4.6, Z - 0.65], [1.3, 0.7, 1.3], 'iron'), c([-0.65, -9, Z - 0.65], [1.3, 0.7, 1.3], 'iron'),
      c([-0.6, -17.4, Z - 0.6], [1.2, 1.2, 1.2], 'iron'), c([-0.5, 11.8, Z - 0.5], [1, 1, 1], 'soul', G), c([0.6, 9.2, Z - 0.4], [1.8, 1.6, 0.8], 'iron'),
    ] },
    ...(() => { let x = -0.5; return BLADE.map(([len, w, bend], i) => { const b = { name: `blade${i}`, parent: i ? `blade${i - 1}` : 'pole', pivot: [x, 11.4, Z], rotation: [0, 0, -bend], cubes: [c([x - len, 11.4 - w, Z - 0.3], [len + 0.35, w, 0.6], 'blade', i > 2 ? G : {})] }; x -= len; return b }) })(),
    ...[[-3, 14, 1], [-6.4, 12.6, 1.35], [-8.8, 9.8, 0.8]].map(([x, y, speed], i) => ({ name: `soul${i}`, pivot: [x, y - 6, Z], rotation: [0, 0, 45], anim: 'bob', amp: 1, speed, cubes: [c([x - 0.3, y - 6.3, Z - 0.3], [0.6, 0.6, 0.6], 'soul', G)] })),
  ],
}

// ---------------------------------------------------------------- skull

const face = t => {
  const bone = L.shade(t.P.a, (t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.7 : 1.05 - 0.16 * (t.y / t.h)) + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.07)
  if (t.face !== 'pz') return bone
  const x = Math.abs((t.x + 0.5) / t.w * 2 - 1), y = (t.y + 0.5) / t.h
  const eye = ((x - 0.47) / 0.3) ** 2 + ((y - 0.43 - x * 0.06) / 0.165) ** 2
  if (eye < 1) return L.shade(t.P.c, 0.75 + eye * 0.3)
  if (eye < 1.4) return L.shade(bone, 0.78)
  if (y > 0.54 && y < 0.7 && x < (y - 0.5) * 0.75) return t.P.c
  if (y > 0.76) { // teeth
    if (Math.abs(y - 0.885) < 0.025) return L.shade(t.P.c, 1.1)
    if (t.x % 4 === 0 || y < 0.79) return L.shade(t.P.c, 1.35)
    return L.shade(t.P.a, 1.14)
  }
  const crack = Math.abs((t.x + 0.5) / t.w - 0.7 - Math.sin(y * 22) * 0.025)
  return y < 0.24 && crack < 0.02 ? L.shade(t.P.c, 1.2) : bone
}
const skull = {
  id: 'skull_mask', name: 'Totenkopf', slot: 'mask', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Knochen', a: '#ece3d0', b: '#ff3b3b', c: '#1d171c' }, black: { name: 'Wither', a: '#3a3a44', b: '#8fd8ff', c: '#0f0e13' }, blossom: { name: 'Blüte', a: '#ffd3e6', b: '#ff2f8e', c: '#4a1530' }, gold: { name: 'Gold', a: '#eab540', b: '#6affd8', c: '#3b2408' },
  },
  mats: { face, bone: rough('a', 0.07), eye: t => L.shade(t.P.b, 1.25), cord: L.leather('c') },
  bones: [
    { name: 'mask', pivot: [0, 0, 4.6], cubes: [
      c([-4.6, -4.7, 4.5], [9.2, 9.4, 0.7], 'face'), c([-4.3, 1.4, 5.1], [3.5, 0.8, 0.5], 'bone'), c([0.8, 1.4, 5.1], [3.5, 0.8, 0.5], 'bone'), c([-4.7, -1.8, 5], [1.8, 1, 0.7], 'bone'), c([2.9, -1.8, 5], [1.8, 1, 0.7], 'bone'),
      c([-0.45, -0.3, 5.1], [0.9, 1.5, 0.4], 'bone'), c([-4.8, 3.9, 0.8], [9.6, 1, 4.2], 'bone'), c([-4.9, -3, 1.8], [0.6, 7, 3], 'bone'), c([4.3, -3, 1.8], [0.6, 7, 3], 'bone'),
      c([-4.85, 0.5, -4.9], [0.4, 0.9, 6.8], 'cord'), c([4.45, 0.5, -4.9], [0.4, 0.9, 6.8], 'cord'), c([-4.85, 0.5, -5], [9.7, 0.9, 0.4], 'cord'),
      c([-2.55, 0.15, 5.12], [0.8, 0.8, 0.2], 'eye', G), c([1.75, 0.15, 5.12], [0.8, 0.8, 0.2], 'eye', G),
    ] },
  ],
}

// ---------------------------------------------------------------- gold chain

const LINKS = 15
const chain = {
  id: 'gold_chain', name: 'Goldkette', slot: 'bandana', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Gold', a: '#f2b92e', b: '#ff4f9a' }, silver: { name: 'Silber', a: '#c3cad8', b: '#58c4ff' }, rose: { name: 'Roségold', a: '#f0a58f', b: '#fff0f6' }, black: { name: 'Schwarz', a: '#383641', b: '#ff3148' },
  },
  mats: { link: L.metal('a'), petal: t => L.shade(t.P.a, t.x === 0 || t.y === 0 ? 1.6 : 1.12), gem: L.bright(L.gem('b')) },
  bones: [
    // Around the neck, then down over the chest in a curve.
    { name: 'neck', pivot: [0, 0, 0], cubes: [c([-3.9, -0.5, -2.9], [7.8, 0.9, 0.8], 'link'), c([-4.3, -0.1, -2.4], [0.9, 0.8, 5], 'link'), c([3.4, -0.1, -2.4], [0.9, 0.8, 5], 'link')] },
    ...Array.from({ length: LINKS }, (_, i) => {
      const u = i / (LINKS - 1) * 2 - 1, x = 3.85 * Math.sin(u * Math.PI / 2 * 1.04), y = -5.6 + 5.6 * u * u * (0.55 + 0.45 * u * u), dx = 3.85 * Math.cos(u * Math.PI / 2 * 1.04) * 1.63, dy = 5.6 * (1.1 * u + 1.8 * u ** 3)
      const flat = i % 2, h = flat ? 1.15 : 0.6, d = flat ? 0.5 : 1
      return { name: `link${i}`, pivot: [x, y, 2.8], rotation: [0, 0, Math.atan2(dy, dx) * 180 / Math.PI], cubes: [c([x - 0.62, y - h / 2, 2.85 - d / 2], [1.24, h, d], 'link')] }
    }),
    { name: 'pendant', pivot: [0, -5.8, 3], anim: 'swayz', amp: 6, speed: 0.9, cubes: [c([-0.35, -6.9, 2.8], [0.7, 1.1, 0.5], 'link'), c([-0.75, -9.35, 3.1], [1.5, 1.5, 0.75], 'gem', G)] },
    ...Array.from({ length: 5 }, (_, i) => ({ name: `petal${i}`, parent: 'pendant', pivot: [0, -8.6, 3], rotation: [0, 0, i * 72], cubes: [c([-0.8, -7.95, 2.85], [1.6, 1.6, 0.6], 'petal'), c([-0.5, -6.45, 2.85], [1, 0.35, 0.6], 'petal')] })),
  ],
}

// ---------------------------------------------------------------- a small robot beside you

const SCREEN = ['..........', '.xx....xx.', '.xx....xx.', '.xx....xx.', '..........', '...x..x...', '....xx....']
const robot = {
  id: 'pet_robot', name: 'Robo', slot: 'pet', anchor: 'pet', density: 2, crisp: true,
  palettes: {
    default: { name: 'Weiß & Blau', a: '#e9eef6', b: '#4a92ff', c: '#1a2338', d: '#6df0ff' }, blossom: { name: 'Blüte', a: '#ffd6e8', b: '#ff5fa8', c: '#3a1630', d: '#ffb8f0' }, black: { name: 'Schwarz & Rot', a: '#3a3b48', b: '#e8323f', c: '#14131a', d: '#ff6a5c' },
    gold: { name: 'Gold', a: '#f0c14e', b: '#8a5a22', c: '#2a1c0c', d: '#fff0a0' }, green: { name: 'Retro', a: '#9fb59a', b: '#46604a', c: '#12200f', d: '#8dff6a' },
  },
  mats: {
    shell: t => L.shade(t.P.a, t.face === 'py' ? 1.14 : t.face === 'ny' ? 0.7 : t.y < 2 ? 1.05 : t.y > t.h - 3 ? 0.84 : 0.96), trim: t => L.shade(t.P.b, t.face === 'py' ? 1.2 : t.y === 0 ? 1.1 : 0.94), dark: t => L.shade(t.P.c, t.face === 'py' ? 1.25 : 1),
    screen: t => (t.face === 'pz' && SCREEN[t.y]?.[t.x] === 'x' ? L.shade(t.P.d, 1.2) : t.P.c), light: t => L.shade(t.P.d, 1.1),
    fire: t => L.mix([255, 255, 230, 255], t.P.d, clamp(t.y / t.h * 1.3)),
  },
  bones: [
    { name: 'root', pivot: [0, 0, 0], anim: 'bob', amp: 0.5, speed: 1.2, cubes: [c([-2, -3, -1.5], [4, 3, 3], 'shell'), c([-2.5, -1, -2], [5, 0.5, 4], 'trim'), c([-1, -2.5, 1.5], [2, 1, 0.5], 'light', G), c([-1.5, -3.5, -1], [3, 0.5, 2], 'dark'), c([-1.5, -2.5, -2.5], [3, 2, 1], 'trim')] },
    { name: 'head', parent: 'root', pivot: [0, 0, 0], anim: 'swayz', amp: 5, speed: 0.6, cubes: [c([-3, 0.5, -2.5], [6, 4.5, 5], 'shell'), c([-2.5, 1, 2.5], [5, 3.5, 0.5], 'screen', G), c([-3.5, 1.5, -1], [0.5, 2, 2], 'trim'), c([3, 1.5, -1], [0.5, 2, 2], 'trim'), c([-1, 0, -1], [2, 0.5, 2], 'dark'), c([-2, 5, -1.5], [4, 0.5, 3], 'trim')] },
    { name: 'antenna', parent: 'head', pivot: [0, 5.5, 0], anim: 'sway', amp: 10, speed: 1.6, cubes: [c([-0.25, 5.5, -0.25], [0.5, 1.5, 0.5], 'dark'), c([-0.5, 7, -0.5], [1, 1, 1], 'light', G)] },
    ...[-1, 1].map(s => ({ name: `arm${s}`, parent: 'root', pivot: [s * 2.5, -0.5, 0], rotation: [0, 0, s * 22], anim: 'sway', amp: 14 * s, speed: 1.1, cubes: [c([s * 2.75 - 0.5, -2.5, -0.5], [1, 2, 1], 'dark'), c([s * 2.75 - 1, -4, -1], [2, 1.5, 2], 'trim')] })),
    { name: 'jet', parent: 'root', pivot: [0, -3.5, 0], anim: 'flicker', speed: 1.4, cubes: [c([-1, -5, -1], [2, 1.5, 2], 'fire', G), c([-0.5, -6.5, -0.5], [1, 1.5, 1], 'fire', G)] },
  ],
}

/** The whole model moved up or down. */
const moved = (def, dy) => ({ ...def, bones: def.bones.map(b => ({ ...b, pivot: [b.pivot[0], b.pivot[1] + dy, b.pivot[2]], cubes: b.cubes.map(q => ({ ...q, from: [q.from[0], q.from[1] + dy, q.from[2]] })) })) })

module.exports = [ramen, moved(ufo, -1), moved(cloud, -1.2), burger, crystal, sword, scythe, skull, chain, robot]
