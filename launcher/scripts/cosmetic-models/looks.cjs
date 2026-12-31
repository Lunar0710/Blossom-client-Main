'use strict'
/** Beta 26: pieces that go with the ready looks: polar night, galaxy, film, golden hour, storm, broken glass, cherry blossom. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const G = { glow: true }
const edge = t => t.x === 0 || t.y === 0 || t.x === t.w - 1 || t.y === t.h - 1
const WHITE = [255, 255, 255, 255]
const soft = (role, k = 0.06) => t => L.shade(t.P[role], (t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.72 : 1.04 - 0.16 * (t.y / t.h)) + (L.noise(t.seed, t.x, t.y) - 0.5) * k)
const glowing = role => t => L.shade(t.P[role], 1.08 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.12)
/** A round slab lying flat, r its radius. */
const disc = (y, h, r, mat, x = 0, z = 0, extra = {}) => [[1, 0.42], [0.92, 0.62], [0.74, 0.74], [0.62, 0.92], [0.42, 1]].map(([a, b], i) => c([x - r * a, y + i * 0.004, z - r * b], [2 * r * a, h - i * 0.008, 2 * r * b], mat, extra))
/** The same slab standing up, facing front and back. */
const wheel = (x, y, z, d, r, mat, extra = {}) => [[1, 0.42], [0.92, 0.62], [0.74, 0.74], [0.62, 0.92], [0.42, 1]].map(([a, b], i) => c([x - r * a, y - r * b, z + i * 0.004], [2 * r * a, 2 * r * b, d - i * 0.008], mat, extra))
/** A ball from three boxes. */
const ball = (x, y, z, r, mat, extra = {}) => [[1, 0.7, 0.7], [0.7, 1, 0.7], [0.7, 0.7, 1]].map(([a, b, e]) => c([x - r * a, y - r * b, z - r * e], [2 * r * a, 2 * r * b, 2 * r * e], mat, extra))
const painted = (rows, colours, base, face = 'pz') => t => { const ch = t.face === face ? rows[t.y]?.[t.x] : '.'; return colours[ch]?.(t) ?? base(t) }

// ---------------------------------------------------------------- moon crown

const moon = {
  id: 'moon_crown', name: 'Mondsichel', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Silber', a: '#dfe8ff', b: '#8fa6e8', c: '#fff3b8' }, blossom: { name: 'Kirschmond', a: '#ffd0e6', b: '#f07fb8', c: '#ffffff' },
    blood: { name: 'Blutmond', a: '#ff4a4a', b: '#8f1224', c: '#ffb04a' }, polar: { name: 'Polarlicht', a: '#8fffd8', b: '#3a9ad8', c: '#d8b8ff' },
  },
  mats: { moon: t => L.shade(L.noise(t.seed, t.x >> 1, t.y >> 1) > 0.8 ? t.P.b : t.P.a, 1.02 - 0.08 * (t.y / t.h)), rim: glowing('b'), star: glowing('c'), band: L.metal('b') },
  bones: [
    { name: 'band', pivot: [0, 4, 0], cubes: [c([-4.4, 2.6, -4.4], [8.8, 0.9, 8.8], 'band')] },
    { name: 'moon', pivot: [0, 10, 0], rotation: [0, 0, -18], anim: 'bob', amp: 0.35, speed: 0.6, cubes: [
      // Row by row: the outer circle minus a smaller one pushed to the side.
      ...Array.from({ length: 12 }, (_, i) => {
        const y = -4.4 + i * 0.8, left = -Math.sqrt(23.04 - y * y), right = Math.abs(y) < 3.9 ? 2.2 - Math.sqrt(15.21 - y * y) : 2.4
        return c([left, 10 + y - 0.4, -0.8 + (i % 2) * 0.01], [right - left, 0.8, 1.6 - (i % 2) * 0.02], 'moon', G)
      }),
    ] },
    ...[0, 1].map(r => ({ name: `stars${r}`, pivot: [0, 9, 0], anim: 'spin', speed: r ? -0.7 : 1, cubes: Array.from({ length: 4 }, (_, i) => {
      const a = i * Math.PI / 2 + r * 0.8, d = 5.6 + r, y = 7.5 + ((i * 3 + r * 2) % 4) * 1.4, x = Math.sin(a) * d, z = Math.cos(a) * d
      return [c([x - 0.7, y - 0.2, z - 0.2], [1.4, 0.4, 0.4], 'star', G), c([x - 0.2, y - 0.7, z - 0.21], [0.4, 1.4, 0.42], 'star', G)]
    }).flat() })),
  ],
}

// ---------------------------------------------------------------- planets

const planets = {
  id: 'planet_hat', name: 'Planetensystem', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Galaxie', a: '#ffc247', b: '#5f7dff', c: '#e07aff', d: '#5fe0c8', e: '#f2d8a0' }, blossom: { name: 'Blüte', a: '#ff9fcb', b: '#ffffff', c: '#e0609a', d: '#ffd0e4', e: '#fff0c0' },
    neon: { name: 'Neon', a: '#fff04a', b: '#36f0ff', c: '#ff3fd0', d: '#6aff5a', e: '#b48cff' }, dark: { name: 'Schwarzes Loch', a: '#1a1030', b: '#7a4ae0', c: '#ff7a3a', d: '#3f6fd8', e: '#ffb45a' },
  },
  mats: {
    sun: t => L.shade(t.P.a, 1.02 + (L.noise(t.seed, t.x >> 1, t.y >> 1) - 0.5) * 0.35), blue: soft('b', 0.3), pink: t => L.shade(t.P.c, t.y % 3 === 1 ? 0.78 : 1.05), green: soft('d', 0.35),
    ring: t => (t.face === 'py' || t.face === 'ny' ? ((t.x + t.y) % 3 ? t.P.e : L.shade(t.P.e, 0.75)) : t.P.e),
  },
  bones: [
    { name: 'sun', pivot: [0, 9.5, 0], anim: 'spin', speed: 0.5, cubes: ball(0, 9.5, 0, 2.3, 'sun', G) },
    { name: 'orbit1', pivot: [0, 9.5, 0], rotation: [10, 0, 6], anim: 'spin', speed: 1.4, cubes: ball(4.3, 9.5, 0, 0.8, 'blue') },
    { name: 'orbit2', pivot: [0, 9.5, 0], rotation: [-8, 0, -10], anim: 'spin', speed: -0.9, cubes: [...ball(-6.4, 9.5, 0, 1.2, 'pink'),
      c([-8.6, 9.4, -1.9], [4.4, 0.25, 0.5], 'ring', G), c([-8.6, 9.4, 1.4], [4.4, 0.25, 0.5], 'ring', G), c([-8.6, 9.41, -1.4], [0.5, 0.23, 2.8], 'ring', G), c([-4.7, 9.41, -1.4], [0.5, 0.23, 2.8], 'ring', G)] },
    { name: 'orbit3', pivot: [0, 9.5, 0], rotation: [4, 0, 14], anim: 'spin', speed: 0.6, cubes: [...ball(0, 9.5, 8, 1, 'green'), ...ball(1.6, 10.4, 8, 0.35, 'ring')] },
  ],
}

// ---------------------------------------------------------------- popcorn

const kernel = (x, y, z, r) => [c([x - r, y - r * 0.7, z - r * 0.7], [2 * r, 1.4 * r, 1.4 * r], 'corn'), c([x - r * 0.7, y - r, z - r * 0.8], [1.4 * r, 2 * r, 1.6 * r], 'corn')]
const popcorn = {
  id: 'popcorn_hat', name: 'Popcorn', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Kino', a: '#e02c3c', b: '#fff6e6', c: '#ffe9a0' }, blossom: { name: 'Blüte', a: '#ff7ab4', b: '#ffffff', c: '#ffe3ef' },
    caramel: { name: 'Karamell', a: '#3a2a5c', b: '#ffd27a', c: '#e8a04a' }, mint: { name: 'Minze', a: '#2aa88a', b: '#f2fff8', c: '#fff3b8' },
  },
  mats: {
    box: t => L.shade(t.face === 'ny' ? t.P.b : Math.floor(t.x / (D * 1.1)) % 2 ? t.P.b : t.P.a, 1.03 - 0.14 * (t.y / t.h)), rim: soft('b', 0.03),
    corn: t => (L.noise(t.seed, t.x, t.y) > 0.86 ? L.shade(t.P.c, 0.72) : L.shade(L.mix(WHITE, t.P.c, 0.35 + 0.5 * L.noise(t.seed + 3, t.x >> 1, t.y >> 1)), t.face === 'ny' ? 0.82 : 1.02)),
  },
  bones: [
    { name: 'box', pivot: [0, 4, 0], rotation: [-3, 8, 4], anim: 'swayz', amp: 1.2, speed: 0.7, cubes: [
      c([-3.3, 4, -3.3], [6.6, 2.2, 6.6], 'box'), c([-3.6, 6.2, -3.6], [7.2, 2.2, 7.2], 'box'), c([-3.9, 8.4, -3.9], [7.8, 1.9, 7.8], 'box'), c([-4.05, 10, -4.05], [8.1, 0.5, 8.1], 'rim'),
      ...[[-2.6, 0.2, -2.4], [0, 0.4, -2.7], [2.6, 0.1, -2.3], [-2.8, 0.3, 0.2], [2.7, 0.4, 0.3], [-2.4, 0.2, 2.6], [0.2, 0.3, 2.8], [2.5, 0.2, 2.6], [-1.2, 1.5, -1.2], [1.3, 1.6, -0.9], [-1, 1.7, 1.4], [1.4, 1.4, 1.5], [0.1, 2.8, 0.1]].flatMap(([x, y, z], i) => kernel(x, 10.6 + y, z, 1.25 + (i % 3) * 0.15)),
    ] },
    { name: 'pop1', parent: 'box', pivot: [-1.5, 14, 0], anim: 'bounce', amp: 1.6, speed: 1.5, cubes: kernel(-1.8, 13.8, 0.6, 0.8) },
    { name: 'pop2', parent: 'box', pivot: [1.7, 14, -1], anim: 'bounce', amp: 2.3, speed: 1.1, cubes: kernel(1.8, 13.6, -0.9, 0.75) },
  ],
}

// ---------------------------------------------------------------- film camera on the back, reels turning

const camera = {
  id: 'film_camera', name: 'Filmkamera', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Klassisch', a: '#2b2b34', b: '#b9bdc9', c: '#ff4040', d: '#5fb8ff' }, blossom: { name: 'Blüte', a: '#e0609a', b: '#fff0f7', c: '#ffffff', d: '#ffc4de' },
    gold: { name: 'Oscar', a: '#5a3a12', b: '#ffd05c', c: '#ff4040', d: '#fff1cf' }, retro: { name: 'Retro', a: '#8a5a34', b: '#e9dcc0', c: '#3ac07a', d: '#8fd8d0' },
  },
  mats: {
    body: L.leather('a'), metal: L.metal('b'), lens: t => (t.face === 'nz' && t.x > 0 && t.y > 0 && t.x < t.w - 1 && t.y < t.h - 1 ? (t.x + t.y < t.w * 0.7 ? WHITE : L.shade(t.P.d, 1 - 0.4 * (t.y / t.h))) : L.shade(t.P.a, 0.7)),
    reel: t => { if (t.face !== 'nz' && t.face !== 'pz') return L.shade(t.P.b, 0.8); return L.shade(t.P.b, edge(t) ? 1.15 : 0.95) }, hole: t => L.shade(t.P.a, 0.75), lamp: glowing('c'), strap: L.leather('a'),
  },
  bones: [
    { name: 'straps', pivot: [0, 0, 0], cubes: [c([-3.4, -9, 2.05], [1.1, 9.1, 0.3], 'strap'), c([2.3, -9, 2.05], [1.1, 9.1, 0.3], 'strap'), c([-3.4, 0, -2.4], [1.1, 0.3, 4.7], 'strap'), c([2.3, 0, -2.4], [1.1, 0.3, 4.7], 'strap')] },
    { name: 'body', pivot: [0, -6, -3], cubes: [c([-3.4, -10, -5.6], [6.8, 6.4, 3.5], 'body'), c([-3.6, -4.2, -5.7], [7.2, 0.7, 3.7], 'metal'), c([-3.6, -10.2, -5.7], [7.2, 0.7, 3.7], 'metal'),
      ...wheel(0, -7, -6.6, 1.1, 2.2, 'metal'), c([-1.3, -8.3, -7.4], [2.6, 2.6, 0.9], 'lens'), c([2.1, -5.4, -5.95], [0.8, 0.8, 0.5], 'lamp', G), c([-0.6, -3.6, -4.4], [1.2, 2.4, 1.2], 'metal')] },
    // Two reels above; the holes turn with a gentle swing.
    ...[[-2.7, 0.2, 2.6], [2.5, 0.7, 2.2]].map(([x, y, r], i) => ({ name: `reel${i}`, pivot: [x, y, -3.8], anim: 'swayz', amp: 40, speed: i ? -0.8 : 0.8, cubes: [...wheel(x, y, -4.4, 1.2, r, 'reel'),
      ...[0, 1, 2, 3, 4].map(k => { const a = k * Math.PI * 0.4, d = r * 0.58; return c([x + Math.sin(a) * d - 0.4, y + Math.cos(a) * d - 0.4, -4.5], [0.8, 0.8, 1.4], 'hole') }), c([x - 0.35, y - 0.35, -4.6], [0.7, 0.7, 1.6], 'lamp', G)] })),
  ],
}

// ---------------------------------------------------------------- a sun behind the shoulders

const sun = {
  id: 'sun_disc', name: 'Sonnenscheibe', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Goldene Stunde', a: '#ffc23a', b: '#ff8a2a', c: '#fff0b0' }, blossom: { name: 'Blütensonne', a: '#ff9fcb', b: '#e0609a', c: '#fff0f7' },
    eclipse: { name: 'Finsternis', a: '#1c1430', b: '#ff5a3a', c: '#ffc27a' }, ice: { name: 'Eissonne', a: '#a8e8ff', b: '#4a90e8', c: '#ffffff' },
  },
  mats: { gold: L.metal('a'), ray: t => L.shade(L.mix(t.P.b, t.P.c, 1 - t.y / t.h), 1.05), core: glowing('a'), rim: glowing('c'), deep: glowing('b') },
  bones: [
    { name: 'disc', pivot: [0, -2, -4], anim: 'bob', amp: 0.3, speed: 0.6, cubes: [...wheel(0, -2, -4.4, 0.7, 5, 'gold'), ...wheel(0, -2, -4.7, 0.5, 3.9, 'deep', G), ...wheel(0, -2, -5, 0.5, 2.8, 'core', G), ...wheel(0, -2, -5.2, 0.4, 1.3, 'rim', G)] },
    ...Array.from({ length: 12 }, (_, i) => ({ name: `ray${i}`, parent: 'disc', pivot: [0, -2, -4], rotation: [0, 0, i * 30], cubes: i % 2 ? [c([-0.45, 3.6, -4.2], [0.9, 2, 0.4], 'ray', G)] : [c([-0.8, 3.4, -4.25], [1.6, 2, 0.5], 'ray', G), c([-0.4, 5.4, -4.2], [0.8, 2, 0.4], 'ray', G)] })),
  ],
}

// ---------------------------------------------------------------- storm hammer

const hammer = {
  id: 'storm_hammer', name: 'Gewitterhammer', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Sturm', a: '#7d8798', b: '#5a3a24', c: '#7fdcff', d: '#d8b45a' }, blossom: { name: 'Blüte', a: '#ffd0e4', b: '#a04a78', c: '#ff5fb0', d: '#ffffff' },
    blood: { name: 'Blutmond', a: '#3a2630', b: '#1c1218', c: '#ff2f3f', d: '#a07a4a' }, gold: { name: 'Gold', a: '#ffcf5a', b: '#5a2a18', c: '#fff6b0', d: '#ffffff' },
  },
  mats: { steel: L.metal('a'), trim: L.metal('d'), grip: t => L.shade(t.P.b, (Math.floor((t.y + t.x) / 2) % 2 ? 0.8 : 1.12)), rune: glowing('c'), strap: L.leather('b') },
  bones: [
    { name: 'strap', pivot: [0, -6, 2.2], rotation: [0, 0, 32], cubes: [c([-0.6, -13, 2.06], [1.2, 14, 0.3], 'strap')] },
    { name: 'hammer', pivot: [0, -5, -3.6], rotation: [0, 0, -32], cubes: [
      c([-0.6, -14, -4.2], [1.2, 14, 1.2], 'grip'), c([-0.9, -14.8, -4.5], [1.8, 1.1, 1.8], 'trim'),
      c([-4.2, 0, -5.5], [8.4, 4.4, 3.4], 'steel'), c([-4.8, -0.3, -5.8], [1.2, 5, 4], 'trim'), c([3.6, -0.3, -5.8], [1.2, 5, 4], 'trim'), c([-0.9, 4.3, -4.7], [1.8, 0.8, 1.8], 'trim'),
      // A bolt as the rune on the head
      c([0, 2.4, -5.75], [1.1, 1.3, 0.4], 'rune', G), c([-0.8, 1.7, -5.76], [2, 0.8, 0.4], 'rune', G), c([-1, 0.6, -5.75], [1, 1.2, 0.4], 'rune', G)] },
    ...[[-4.6, 5.6, 24], [0.6, 6.4, -14], [4.8, 4.8, -40]].map(([x, y, a], i) => ({ name: `bolt${i}`, parent: 'hammer', pivot: [x, y, -3.8], rotation: [0, 0, a], anim: 'flicker', amp: 0.5, speed: 1.4 + i * 0.5, cubes: [c([x - 0.2, y, -4], [0.45, 1.6, 0.45], 'rune', G), c([x - 0.7, y + 1.4, -4], [0.95, 0.45, 0.45], 'rune', G), c([x - 0.7, y + 1.7, -4], [0.45, 1.4, 0.45], 'rune', G)] })),
  ],
}

// ---------------------------------------------------------------- paper lanterns over the shoulders

const lantern = (x, i) => [
  { name: `string${i}`, pivot: [x, 5, -3.6], anim: 'swayz', amp: 5, speed: 0.6 + i * 0.12, cubes: [c([x - 0.1, 0.6, -3.7], [0.2, 4.4, 0.2], 'cord'), ...disc(0.2, 0.5, 1.1, 'wood', x, -3.6)] },
  { name: `lamp${i}`, parent: `string${i}`, pivot: [x, 0.4, -3.6], anim: 'sway', amp: 4, speed: 0.7, cubes: [...disc(-0.6, 0.8, 1.7, 'paper', x, -3.6, G), ...disc(-3.2, 2.6, 2.2, 'paper', x, -3.6, G), ...disc(-4, 0.8, 1.7, 'paper', x, -3.6, G), ...disc(-4.5, 0.5, 1.1, 'wood', x, -3.6), c([x - 0.25, -6.6, -3.85], [0.5, 2.1, 0.5], 'tassel')] },
]
const lanterns = {
  id: 'paper_lanterns', name: 'Papierlaternen', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Festival', a: '#ff5a3a', b: '#ffd98a', c: '#5a2a1a' }, blossom: { name: 'Kirschblüte', a: '#ff8fc4', b: '#fff0f7', c: '#7a3a58' },
    moon: { name: 'Mondlicht', a: '#8fb4ff', b: '#f2f6ff', c: '#2a3358' }, jade: { name: 'Jade', a: '#4ad89a', b: '#eafff2', c: '#1f4a3a' },
  },
  // Paper ribs, brightest in the middle where the candle is.
  mats: { paper: t => (t.face === 'py' || t.face === 'ny' ? t.P.a : L.shade(L.mix(t.P.a, t.P.b, 0.75 * Math.sin(Math.PI * (t.x + 0.5) / t.w)), t.y % 4 === 0 ? 0.86 : 1.06)), cord: L.wood('c'), wood: L.wood('c'), tassel: soft('a', 0.2) },
  bones: [
    { name: 'pole', pivot: [0, 5, -3.2], cubes: [c([-0.5, -9, -3.4], [1, 14, 1], 'wood'), c([-7, 4.8, -3.9], [14, 0.8, 0.8], 'wood'), c([-3.2, -1, -2.6], [6.4, 0.7, 0.6], 'wood'), c([-3.2, -7.5, -2.6], [6.4, 0.7, 0.6], 'wood')] },
    ...lantern(-6, 0), ...lantern(6, 1),
  ],
}

// ---------------------------------------------------------------- mask of broken glass

const shards = {
  id: 'glass_mask', name: 'Splittermaske', slot: 'mask', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Glasbruch', a: '#66e6ff', b: '#2f6fff', c: '#ffffff' }, blossom: { name: 'Rosenglas', a: '#ffa0d0', b: '#e0508f', c: '#ffffff' },
    amethyst: { name: 'Amethyst', a: '#d08aff', b: '#6a3ae0', c: '#fff0ff' }, ruby: { name: 'Rubin', a: '#ff6a6a', b: '#a0142a', c: '#ffe0d0' },
  },
  mats: { shard: t => { const s = (t.x * 2 + t.y) % 9; return s === 0 ? t.P.c : edge(t) ? L.shade(t.P.a, 1.2) : L.shade(L.mix(t.P.a, t.P.b, (t.x + t.y) / (t.w + t.h)), 1.02) }, eye: glowing('c') },
  bones: [
    { name: 'half', pivot: [2, 0, 4], cubes: [
      c([0.2, 1.7, 4.1], [4, 2.2, 0.7], 'shard'), c([3.1, -0.4, 4.1], [1.2, 2.1, 0.7], 'shard'), c([0.2, -0.4, 4.1], [0.8, 2.1, 0.7], 'shard'), c([0.5, -2.2, 4.1], [3.8, 1.8, 0.7], 'shard'), c([1.6, -3.7, 4.1], [2.4, 1.5, 0.6], 'shard'),
      c([1, 0, 4.05], [2.1, 1.1, 0.35], 'eye', G), c([4.05, -2, 1.2], [0.6, 5.4, 3.2], 'shard')] },
    // Pieces that came off and float in front.
    ...[[-0.9, 2.6, 5.2, 1.1, 1.5, 28], [-2.3, 0.9, 5.6, 0.8, 1.1, -20], [-1, -1.6, 5.5, 0.9, 1.3, 40], [-3.1, 3.3, 5.3, 0.6, 0.8, 12], [4.9, 4.1, 4.4, 1, 1.5, -30], [5.5, 1.6, 4.8, 0.7, 1, 22]].map(([x, y, z, w, h, a], i) => ({ name: `bit${i}`, pivot: [x, y, z], rotation: [0, i * 11 - 20, a], anim: 'bob', amp: 0.35, speed: 0.6 + (i % 3) * 0.25, cubes: [c([x - w / 2, y - h / 2, z - 0.2], [w, h, 0.4], 'shard', G)] })),
  ],
}

// ---------------------------------------------------------------- penguin

const penguin = {
  id: 'pet_penguin', name: 'Pinguin', slot: 'pet', anchor: 'pet', density: 2, crisp: true,
  palettes: {
    default: { name: 'Polar', a: '#2a3348', b: '#ffffff', c: '#ff9f2e', d: '#e23a54', e: '#0e1220' }, blossom: { name: 'Blüte', a: '#f07fb0', b: '#fff5fa', c: '#ffb84a', d: '#ffffff', e: '#3a1428' },
    ice: { name: 'Eis', a: '#4a90d8', b: '#f0faff', c: '#ffc04a', d: '#36e0d0', e: '#0e1a30' }, king: { name: 'Königspinguin', a: '#1c1c24', b: '#fff3cf', c: '#ffb020', d: '#7a3ae0', e: '#08080c' },
  },
  mats: {
    coat: soft('a'), feet: soft('c', 0.04), scarf: t => L.shade(t.P.d, t.x % 4 < 2 ? 1.08 : 0.88),
    front: t => (t.face === 'pz' && t.x > 0 && t.x < t.w - 1 && t.y > 0 ? L.shade(t.P.b, 1.02 - 0.1 * (t.y / t.h)) : soft('a')(t)),
    face: painted(['aaaaaaaaaa', 'aabbaabbaa', 'abWEbbWEba', 'abEEbbEEba', 'abbbbbbbba', 'apbbbbbbpa', 'aabbbbbbaa'], { b: t => t.P.b, E: t => t.P.e, W: () => WHITE, p: () => [255, 150, 175, 255] }, soft('a')),
  },
  bones: [
    { name: 'body', pivot: [0, -4, 0], anim: 'swayz', amp: 5, speed: 0.9, cubes: [c([-2.5, -4, -2], [5, 5, 4], 'front'), c([-2, 0.6, -1.75], [4, 0.5, 3.5], 'coat'), c([-1, -3.9, -3], [2, 1, 1], 'coat')] },
    { name: 'scarf', parent: 'body', pivot: [0, 1, 0], cubes: [c([-2.75, 0.5, -2.25], [5.5, 1, 4.5], 'scarf'), c([1, -1.5, 2.05], [1, 2, 0.5], 'scarf')] },
    { name: 'head', parent: 'body', pivot: [0, 1.4, 0], anim: 'swayz', amp: -4, speed: 0.9, cubes: [c([-2.5, 1.5, -2], [5, 3.5, 4], 'face'), c([-0.75, 2.2, 2], [1.5, 0.75, 1.25], 'feet')] },
    { name: 'wingR', parent: 'body', pivot: [-2.5, 0.4, 0], rotation: [0, 0, -16], anim: 'swayz', amp: 12, speed: 1.4, cubes: [c([-3.1, -3, -1], [0.6, 3.5, 2], 'coat')] },
    { name: 'wingL', parent: 'body', pivot: [2.5, 0.4, 0], rotation: [0, 0, 16], anim: 'swayz', amp: -12, speed: 1.4, cubes: [c([2.5, -3, -1], [0.6, 3.5, 2], 'coat')] },
    { name: 'feet', pivot: [0, -4.4, 0], cubes: [c([-2.2, -4.6, -0.8], [1.7, 0.6, 3], 'feet'), c([0.5, -4.6, -0.8], [1.7, 0.6, 3], 'feet')] },
  ],
}

// ---------------------------------------------------------------- little dragon

const dragon = {
  id: 'pet_dragon', name: 'Mini-Drache', slot: 'pet', anchor: 'pet', density: 2, crisp: true,
  palettes: {
    default: { name: 'Ender', a: '#3a3048', b: '#6a5a88', c: '#e07aff', d: '#241c30', e: '#ff8aff' }, blossom: { name: 'Kirschdrache', a: '#ff8fc0', b: '#fff0f7', c: '#e0508f', d: '#d0457f', e: '#3a1428' },
    fire: { name: 'Feuer', a: '#d8402a', b: '#ffc86a', c: '#ffb03a', d: '#8a1c18', e: '#fff0a0' }, storm: { name: 'Sturm', a: '#4a6a98', b: '#d8e8f8', c: '#7fdcff', d: '#2a3f60', e: '#e8ffff' }, jade: { name: 'Jade', a: '#3aa870', b: '#e8f8c8', c: '#ffd05c', d: '#1f6a48', e: '#14281c' },
  },
  mats: {
    skin: t => (t.face === 'ny' ? L.shade(t.P.b, 0.9) : L.shade((t.x * 2 + t.y * 3) % 7 === 0 ? t.P.d : t.P.a, t.face === 'py' ? 1.12 : 1.02 - 0.12 * (t.y / t.h))),
    belly: t => (t.face === 'pz' || t.face === 'ny' ? L.shade(t.P.b, t.y % 2 ? 1 : 0.86) : soft('a')(t)),
    face: t => (t.face === 'pz' && t.y >= 2 && t.y <= 3 && (t.x <= 1 || t.x >= t.w - 2) ? (t.y === 2 && (t.x === 0 || t.x === t.w - 2) ? WHITE : t.P.e) : soft('a')(t)),
    snout: t => (t.face === 'pz' && t.y === 0 && (t.x === 0 || t.x === t.w - 1) ? t.P.d : t.y === t.h - 1 ? L.shade(t.P.b, 0.95) : soft('a')(t)),
    horn: soft('c', 0.05), spike: soft('c', 0.05), web: t => (t.y === 0 || t.x % 4 === 0 ? L.shade(t.P.d, 1.1) : L.shade(t.P.c, 1 - 0.25 * (t.y / t.h))), claw: soft('b'),
  },
  bones: [
    { name: 'body', pivot: [0, 0, 0], rotation: [-14, 0, 0], anim: 'bob', amp: 0.7, speed: 1, cubes: [c([-2, -2, -2.5], [4, 4, 5], 'belly'), c([-0.5, 2, -2], [1, 1, 1], 'spike'), c([-0.5, 2, 0], [1, 1, 1], 'spike'), c([-2.3, -3, 1], [1.2, 1.5, 1.5], 'claw'), c([1.1, -3, 1], [1.2, 1.5, 1.5], 'claw'), c([-2.4, -3, -2], [1.4, 1.5, 1.5], 'claw'), c([1, -3, -2], [1.4, 1.5, 1.5], 'claw')] },
    { name: 'head', parent: 'body', pivot: [0, 1.5, 2], rotation: [12, 0, 0], anim: 'swayz', amp: 5, speed: 0.6, cubes: [c([-2.5, 1, 1.5], [5, 4, 4], 'face'), c([-1.5, 1, 5.5], [3, 1.5, 1.5], 'snout'), c([-2, 5, 1.8], [1, 2, 1], 'horn'), c([1, 5, 1.8], [1, 2, 1], 'horn'), c([-0.5, 5, 3], [1, 0.75, 1], 'spike')] },
    { name: 'wingR', parent: 'body', pivot: [-1.8, 1.8, -0.5], rotation: [0, 14, -24], anim: 'swayz', amp: 24, speed: 2.2, cubes: [c([-7.8, -1.2, -0.6], [6, 3.5, 0.5], 'web')] },
    { name: 'wingL', parent: 'body', pivot: [1.8, 1.8, -0.5], rotation: [0, -14, 24], anim: 'swayz', amp: -24, speed: 2.2, cubes: [c([1.8, -1.2, -0.6], [6, 3.5, 0.5], 'web')] },
    { name: 'tail', parent: 'body', pivot: [0, -0.5, -2.5], rotation: [18, 0, 0], anim: 'sway', amp: 9, speed: 0.8, cubes: [c([-1.25, -1.6, -5.5], [2.5, 2.5, 3], 'skin'), c([-0.5, 0.9, -4.5], [1, 0.75, 1], 'spike')] },
    { name: 'tip', parent: 'tail', pivot: [0, -0.4, -5.5], rotation: [22, 0, 0], anim: 'sway', amp: 12, speed: 0.9, cubes: [c([-0.75, -1.2, -8.5], [1.5, 1.5, 3], 'skin'), c([-1.5, -0.9, -10], [3, 1, 1.5], 'horn')] },
  ],
}

// ---------------------------------------------------------------- Tonni: a raccoon living in a bin, the lid is his hat

const tonni = {
  id: 'pet_tonni', name: 'Tonni der Waschbär', slot: 'pet', anchor: 'pet', density: 2, crisp: true,
  palettes: {
    default: { name: 'Hinterhof', a: '#8c8794', b: '#f4efe6', c: '#2e2a38', d: '#5f9a78', e: '#0e0c14', f: '#e0a050' }, blossom: { name: 'Blüte', a: '#f29cc4', b: '#fff5fa', c: '#8a3a64', d: '#ff6fae', e: '#3a1428', f: '#fff0c0' },
    caramel: { name: 'Karamell', a: '#c98a4e', b: '#fff0d8', c: '#5a3018', d: '#4a78c0', e: '#1c1008', f: '#7a4a28' }, night: { name: 'Nachtschicht', a: '#4c4a78', b: '#d8dcff', c: '#1c1a34', d: '#e0b040', e: '#7fffe0', f: '#ffd98a' },
    snow: { name: 'Schnee', a: '#e4e8f2', b: '#ffffff', c: '#7a86a4', d: '#c04a5a', e: '#1a2030', f: '#d89a58' },
  },
  mats: {
    fur: soft('a', 0.1), dark: soft('c', 0.08), light: soft('b'),
    chest: t => (t.face === 'pz' && t.x > 1 && t.x < t.w - 2 ? L.shade(t.P.b, 1) : soft('a', 0.1)(t)),
    // Pale brows, the dark mask running down to the cheeks, a pale muzzle.
    face: painted(['aaaaaccaaaaa', 'abbbaccabbba', 'bcccbccbcccb', 'ccWEcaacWEcc', 'ccEEcbbcEEcc', 'bccccbbccccb', 'abbcbbbbcbba', 'aabbbbbbbbaa'],
      { b: t => L.shade(t.P.b, 1), c: t => t.P.c, E: t => t.P.e, W: () => WHITE }, soft('a', 0.1)),
    snout: painted(['.cc.', 'bccb', 'bbbb'], { c: t => t.P.e, b: t => t.P.b }, soft('b')),
    ear: painted(['.bb.', 'bccb', 'bccb', 'aaaa', 'aaaa'], { b: t => t.P.b, c: t => t.P.c }, soft('a')),
    ring: t => { const v = t.face === 'py' || t.face === 'ny' ? 0 : t.y; return L.shade(Math.floor(v / 2) % 2 ? t.P.c : t.P.a, 1.02 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.08) },
    // Ribbed tin with two bands.
    bin: t => (t.face === 'py' || t.face === 'ny' ? L.shade(t.P.d, 0.5) : L.shade(t.P.d, t.y === 2 || t.y === t.h - 3 ? 1.22 : (t.x % 3 === 0 ? 0.82 : 1.02) - 0.14 * (t.y / t.h))),
    rim: t => L.shade(t.P.d, t.face === 'py' ? 1.25 : 1.12), lid: t => L.shade(t.P.d, (t.face === 'py' ? 1.18 : 0.95) - ((t.x + t.y) % 5 === 0 ? 0.12 : 0)),
    cookie: t => ((t.x * 3 + t.y * 2) % 5 === 0 ? L.shade(t.P.c, 0.9) : L.shade(t.P.f, 1.04)),
  },
  bones: [
    { name: 'bin', pivot: [0, -5, 0], anim: 'swayz', amp: 2.5, speed: 0.8, cubes: [c([-3, -5.5, -3], [6, 5.5, 6], 'bin'), c([-3.5, -0.5, -3.5], [7, 1, 7], 'rim'), c([-4, -3, -0.75], [1, 1, 1.5], 'rim'), c([3, -3, -0.75], [1, 1, 1.5], 'rim')] },
    { name: 'body', parent: 'bin', pivot: [0, 0, 0], anim: 'bounce', amp: 0.5, speed: 0.7, cubes: [c([-2, -0.5, -1.75], [4, 3, 3.5], 'chest')] },
    { name: 'head', parent: 'body', pivot: [0, 2.5, 0], anim: 'swayz', amp: 5, speed: 0.55, cubes: [c([-3, 2, -2], [6, 4, 4], 'face'), c([-1, 2, 2], [2, 1.5, 1], 'snout'), c([-4, 5, 0.25], [2, 2.5, 1], 'ear'), c([2, 5, 0.25], [2, 2.5, 1], 'ear')] },
    { name: 'lid', parent: 'head', pivot: [0, 6, 0], rotation: [-6, 0, 14], anim: 'sway', amp: 3, speed: 0.9, cubes: [c([-2, 6.2, -2.5], [4, 0.75, 4], 'lid'), c([-1.25, 6.9, -1.75], [2.5, 0.5, 2.5], 'lid'), c([-0.75, 7.4, -0.75], [1.5, 0.75, 0.5], 'rim')] },
    // One paw on the rim, the other lifts the cookie.
    { name: 'paw', parent: 'body', pivot: [2, 1, 1], cubes: [c([1.25, 0.25, 1.5], [1.5, 1, 2.25], 'dark')] },
    { name: 'snack', parent: 'body', pivot: [-2.2, 1.2, 0.5], rotation: [-10, 0, -12], anim: 'sway', amp: 14, speed: 1.1, cubes: [c([-3.75, 0.5, 0.5], [1.5, 1.25, 2.5], 'dark'), c([-4.25, 0.75, 3], [2.5, 2.5, 0.75], 'cookie')] },
    { name: 'tail', parent: 'bin', pivot: [1, 0.5, -2.4], rotation: [-22, 0, -14], anim: 'swayz', amp: 10, speed: 0.8, cubes: [c([-0.25, 0.3, -4], [2.5, 5, 2.5], 'ring'), c([0.25, 5.2, -3.5], [1.5, 1, 1.5], 'dark')] },
  ],
}

module.exports = [moon, planets, popcorn, camera, sun, hammer, lanterns, shards, penguin, dragon, tonni]
