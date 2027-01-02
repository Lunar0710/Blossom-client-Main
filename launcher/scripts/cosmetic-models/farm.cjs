'use strict'
/** Beta 35: things out of the world itself - sea pickles, TNT, a shulker box, sculk, an allay and a small creeper. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const G = { glow: true }
const WHITE = [255, 255, 255, 255]
const soft = (role, k = 0.06) => t => L.shade(t.P[role], (t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.72 : 1.04 - 0.16 * (t.y / t.h)) + (L.noise(t.seed, t.x, t.y) - 0.5) * k)
const glowing = role => t => L.shade(t.P[role], 1.08 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.12)
/** Drawn rows on one face; '.' is the base. */
const painted = (rows, colours, base, face = 'pz') => t => { const ch = t.face === face ? rows[t.y]?.[t.x] : '.'; return colours[ch]?.(t) ?? base(t) }
const both = (from, size, mat, extra) => [c(from, size, mat, extra), c([-from[0] - size[0], from[1], from[2]], size, mat, extra)]

// ---------------------------------------------------------------- sea pickles on a piece of coral

const PICKLES = [[-2.1, 1.3, 3.4, 1.15], [1.7, 1.9, 2.6, 1], [0.5, -1.5, 4.6, 1.3], [-2.6, -2.2, 2.2, 0.9], [3, -1.3, 1.8, 0.85]]
const pickles = {
  id: 'pickle_hat', name: 'Meeresgurken', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Riff', a: '#6f7a2c', b: '#a8b24a', c: '#f4ffb0', d: '#d8324a' }, blossom: { name: 'Blüte', a: '#c04a86', b: '#ff8fc4', c: '#fff0c8', d: '#ffc4de' },
    lime: { name: 'Limette', a: '#3f9a1e', b: '#8fe03a', c: '#f6ffd0', d: '#e8c64a' }, deep: { name: 'Tiefsee', a: '#1f5a7a', b: '#3fa8c0', c: '#b8fff4', d: '#6a3ac0' },
  },
  mats: {
    // Little knobs on the skin, a light ring where it opens.
    skin: t => L.shade(t.face !== 'py' && t.y < 2 ? t.P.b : (t.x * 3 + t.y * 2) % 7 === 0 ? t.P.b : t.P.a, t.face === 'ny' ? 0.7 : 1.06 - 0.22 * (t.y / t.h)),
    light: glowing('c'), coral: t => L.shade(t.P.d, 0.92 + L.noise(t.seed, t.x >> 1, t.y >> 1) * 0.26),
  },
  bones: [
    { name: 'coral', pivot: [0, 4, 0], cubes: [c([-4.3, 4, -3.4], [8.6, 0.8, 6.8], 'coral'), c([-3.4, 3.99, -4.3], [6.8, 0.78, 8.6], 'coral'), c([-4.9, 4.6, 0.6], [1.2, 1.5, 1.2], 'coral'), c([3.6, 4.6, 2.2], [1, 1.1, 1], 'coral'), c([0.6, 4.6, 3], [1.1, 1, 1.1], 'coral')] },
    ...PICKLES.flatMap(([x, z, h, r], i) => [
      { name: `p${i}`, parent: 'coral', pivot: [x, 4.7, z], rotation: [z * 2.4, 0, -x * 2.6], anim: 'swayz', amp: 3.5, speed: 0.8 + i * 0.13, cubes: [c([x - r, 4.7, z - r * 0.72], [2 * r, h, 1.44 * r], 'skin'), c([x - r * 0.72, 4.69, z - r], [1.44 * r, h - 0.02, 2 * r], 'skin')] },
      { name: `l${i}`, parent: `p${i}`, pivot: [x, 4.7 + h, z], anim: 'breath', amp: 0.14, speed: 0.9 + i * 0.17, cubes: [c([x - r * 0.5, 4.6 + h, z - r * 0.5], [r, 0.5, r], 'light', G), c([x - 0.15, 5 + h, z - 0.5], [0.3, 0.9, 0.3], 'light', G), c([x + 0.25, 5 + h, z + 0.1], [0.3, 0.6, 0.3], 'light', G), c([x - 0.55, 5 + h, z + 0.2], [0.3, 0.75, 0.3], 'light', G)] },
    ]),
  ],
}

// ---------------------------------------------------------------- TNT with a burning fuse

const LETTERS = ['###.#..#.###', '.#..##.#..#.', '.#..#.##..#.', '.#..#..#..#.']
const tnt = {
  id: 'tnt_hat', name: 'TNT-Hut', slot: 'hat', anchor: 'head', density: 2,
  palettes: {
    default: { name: 'Scharf', a: '#d8342c', b: '#f4efe6', c: '#20202a', d: '#ffb23a' }, blossom: { name: 'Blüte', a: '#ff6fb0', b: '#fff5fa', c: '#8a2454', d: '#ffe08a' },
    lime: { name: 'Limette', a: '#6cc62a', b: '#f6ffe8', c: '#1f4a12', d: '#f4ff6a' }, dark: { name: 'Mitternacht', a: '#2b2540', b: '#8a6aff', c: '#ffffff', d: '#ff5ae0' },
  },
  mats: {
    // Sticks side by side: a dark joint after every fourth pixel.
    stick: t => (t.face === 'py' ? L.shade(t.P.a, (t.x % 4 === 3 || t.y % 4 === 3) ? 0.6 : 1.12) : L.shade(t.P.a, (t.x % 4 === 3 ? 0.66 : t.x % 4 === 0 ? 1.16 : 1) * (1.04 - 0.1 * (t.y / t.h)))),
    paper: t => { const row = LETTERS[t.y - 1], left = (t.w - 12) >> 1; return t.face !== 'py' && t.face !== 'ny' && row?.[t.x - left] === '#' ? t.P.c : L.shade(t.P.b, t.y === 0 || t.y === t.h - 1 ? 0.86 : 1) },
    fuse: t => L.shade(t.P.b, t.y % 2 ? 0.7 : 0.9), spark: glowing('d'), hot: () => WHITE,
  },
  bones: [
    { name: 'block', pivot: [0, 4, 0], rotation: [0, 0, -7], anim: 'breath', amp: 0.025, speed: 2.2, cubes: [c([-3.5, 4, -3.5], [7, 7, 7], 'stick'), c([-3.7, 6, -3.7], [7.4, 3, 7.4], 'paper')] },
    { name: 'fuse', parent: 'block', pivot: [0, 11, 0], rotation: [0, 0, 14], anim: 'swayz', amp: 5, speed: 1.1, cubes: [c([-0.25, 10.9, -0.25], [0.5, 2, 0.5], 'fuse')] },
    { name: 'tip', parent: 'fuse', pivot: [0, 12.7, 0], rotation: [0, 0, 34], cubes: [c([-0.24, 12.6, -0.24], [0.48, 1.5, 0.48], 'fuse')] },
    { name: 'spark', parent: 'tip', pivot: [0, 14.3, 0], anim: 'flicker', amp: 0.6, speed: 3, cubes: [c([-0.5, 13.8, -0.5], [1, 1, 1], 'hot', G), c([-1.5, 14.1, -0.2], [3, 0.4, 0.4], 'spark', G), c([-0.2, 12.9, -0.21], [0.4, 2.9, 0.42], 'spark', G), c([-0.21, 14.09, -1.5], [0.42, 0.42, 3], 'spark', G)] },
  ],
}

// ---------------------------------------------------------------- a shulker box that somebody still lives in

const straps = [-3.4, 2.3].flatMap(x => [c([x, -9, 2.05], [1.1, 9.1, 0.3], 'strap'), c([x, 0, -2.4], [1.1, 0.3, 4.7], 'strap')])
const shell = (rim, dir) => t => {
  // Every face a plate: a light upper edge, a dark groove inside, darker corners.
  const e = Math.min(t.x, t.y, t.w - 1 - t.x, t.h - 1 - t.y)
  return L.shade(t.P[rim], (e === 0 ? 1.16 : e === 2 ? 0.74 : 1) * (t.face === 'ny' ? 0.72 : t.face === 'py' ? 1.1 : 1.02 - dir * 0.12 * (t.y / t.h)))
}
const shulker = {
  id: 'shulker_pack', name: 'Shulker-Rucksack', slot: 'backpack', anchor: 'body', density: 2,
  palettes: {
    default: { name: 'Lila', a: '#9a6a9c', b: '#8a5a8c', c: '#f0e08a', d: '#4a3048', e: '#2a1a2a' }, blossom: { name: 'Blüte', a: '#ff8fc4', b: '#e86aa8', c: '#fff0c8', d: '#8a2f60', e: '#4a1434' },
    lime: { name: 'Limette', a: '#7fd02a', b: '#64b41c', c: '#f4f0a0', d: '#2f5a12', e: '#1a3208' }, black: { name: 'Schwarz', a: '#2c2c36', b: '#202028', c: '#c8b8ff', d: '#101016', e: '#1a1030' },
  },
  mats: {
    lid: shell('a', 1), base: shell('b', -1), inside: t => L.shade(t.P.d, 0.9), strap: L.leather('d'),
    // Looks out to the back, toward whoever is behind you.
    head: painted(['..........', '.EE....EE.', '.WE....WE.', '..........', '..........'], { E: t => t.P.e, W: () => WHITE }, t => L.shade(t.P.c, t.face === 'py' ? 1.1 : 1.02 - 0.18 * (t.y / t.h)), 'nz'),
  },
  bones: [
    { name: 'straps', pivot: [0, 0, 0], cubes: straps },
    { name: 'box', pivot: [0, -9, -5.6], cubes: [c([-4, -9.4, -9.4], [8, 4, 7.2], 'base'), c([-3.4, -5.5, -8.8], [6.8, 0.3, 6], 'inside')] },
    // The lid stays a hand's width open and lifts now and then; it turns a little while doing so, as shulkers do.
    { name: 'head', parent: 'box', pivot: [0, -5.4, -5.8], anim: 'bob', amp: 0.5, speed: 0.7, cubes: [c([-2.5, -6, -8.3], [5, 2.6, 5], 'head')] },
    { name: 'lid', parent: 'box', pivot: [0, -3.6, -5.8], rotation: [0, 7, 0], anim: 'bob', amp: 0.9, speed: 0.7, cubes: [c([-4.1, -3.1, -9.5], [8.2, 4, 7.3], 'lid')] },
  ],
}

// ---------------------------------------------------------------- wings of sculk

const ARMS = [[68, 11.5], [44, 14], [20, 14.4], [-5, 12.6], [-31, 9.6]]
const sculk = {
  id: 'sculk_wings', name: 'Sculk-Flügel', slot: 'wings', anchor: 'wing', density: 2,
  palettes: {
    default: { name: 'Sculk', a: '#0d2a33', b: '#12505c', c: '#2fe0e6', d: '#d8f0d0' }, blossom: { name: 'Blüte', a: '#3a1030', b: '#7a2460', c: '#ff7ac0', d: '#ffe6f2' },
    lime: { name: 'Limette', a: '#16300c', b: '#2f6a18', c: '#a8ff3a', d: '#f4ffd8' }, ember: { name: 'Glut', a: '#2a0f0c', b: '#6a2214', c: '#ff8a2a', d: '#ffe6b0' },
  },
  mats: {
    // Dark skin with veins; single lights sit in it.
    skin: t => { const n = L.noise(t.seed, t.x, t.y); return n > 0.93 ? t.P.c : L.shade(n > 0.6 ? t.P.b : t.P.a, t.face === 'py' ? 1.2 : 1) },
    web: t => { const v = (t.x + Math.round(Math.sin(t.y * 0.9) * 1.6) + 12) % 6 === 0; return v ? t.P.b : t.y === t.h - 1 && t.x % 3 === 0 ? null : L.shade(t.P.a, 0.95 + L.noise(t.seed, t.x, t.y) * 0.3) },
    light: glowing('c'), bone: soft('d'),
  },
  bones: [
    { name: 'root', pivot: [0, 0, 0], anim: 'flicker', amp: 0.25, speed: 0.8, cubes: [c([-0.4, -1.2, -0.9], [2.4, 2.4, 1.8], 'skin'), c([0.2, -0.6, -1.1], [1.2, 1.2, 2.2], 'light', G)] },
    ...ARMS.flatMap(([angle, len], i) => {
      const turn = { rotation: [0, 4 + i * 2, angle], anim: 'swayz', amp: 2.4, speed: 0.55 + i * 0.07 }
      return [
        { name: `arm${i}`, pivot: [0.8, 0, 0], ...turn, cubes: [
          ...[0, 1, 2, 3].map(k => { const s = 1.5 - k * 0.3; return c([0.8 + len * k / 4, -s / 2 - k * k * 0.14, -s / 2], [len / 4 + 0.3, s, s], 'skin') }),
          ...[1, 2, 3].map(k => c([0.8 + len * k / 4 - 0.35, -0.4 - k * k * 0.14, -0.9 + k * 0.1], [0.7, 0.7, 1.8 - k * 0.2], 'light', G)),
          c([2.4, -3.6 + i * 0.3, -0.12], [len * 0.62, 3.3 - i * 0.3, 0.24], 'web'), c([2.4 + len * 0.62, -2.9 + i * 0.25, -0.1], [len * 0.16, 2.1 - i * 0.2, 0.2], 'web')] },
        // The tips curl upward and end in a pale claw.
        { name: `tip${i}`, parent: `arm${i}`, pivot: [0.8 + len, -1.3, 0], rotation: [0, 0, 24], anim: 'swayz', amp: 8, speed: 0.9 + i * 0.11, cubes: [c([0.7 + len, -1.6, -0.3], [1.8, 0.6, 0.6], 'skin'), c([2.4 + len, -1.5, -0.2], [1.2, 0.4, 0.4], 'bone')] },
      ]
    }),
  ],
}

// ---------------------------------------------------------------- pets

const NOBODY = { density: 2, crisp: true, slot: 'pet', anchor: 'pet' }
const E = t => t.P.e, W = () => WHITE

/** Floats beside you and carries a sea pickle around as if it were a treasure. */
const allay = {
  id: 'pet_allay', name: 'Hilfsgeist', ...NOBODY,
  palettes: {
    default: { name: 'Himmel', a: '#5fd0ff', b: '#2f8fe0', c: '#c8f6ff', e: '#123a6a', f: '#8a9a34', g: '#f4ffb0' }, blossom: { name: 'Blüte', a: '#ff9fcb', b: '#e0609f', c: '#fff0f8', e: '#5a1440', f: '#c04a86', g: '#fff0c8' },
    lime: { name: 'Limette', a: '#a4ea4a', b: '#5fb41c', c: '#f2ffd0', e: '#1f4a12', f: '#6f7a2c', g: '#f4ffb0' }, vex: { name: 'Plagegeist', a: '#b4c0d0', b: '#7a8aa4', c: '#f0f6ff', e: '#a01a2a', f: '#8a94a8', g: '#ffe08a' },
  },
  mats: {
    face: painted(['........', '........', '.EE..EE.', '.WE..WE.', '........', '...EE...', '........'], { W, E }, t => (t.face === 'ny' ? t.P.b : t.face === 'py' || t.y < 2 ? t.P.c : t.P.a)),
    body: t => (t.face !== 'py' && t.y >= t.h - 2 ? t.P.b : t.P.a), fade: t => (t.y > 1 && (t.x + t.y) % 2 ? null : L.shade(t.P.b, 1.08)), arm: t => (t.y > t.h - 2 ? t.P.c : t.P.b),
    wing: t => (t.x === 0 || t.y === 0 || t.x === t.w - 1 || t.y === t.h - 1 ? t.P.c : (t.x + t.y) % 3 === 0 ? t.P.c : t.P.a), pickle: soft('f', 0.2), light: glowing('g'),
  },
  bones: [
    { name: 'body', pivot: [0, 0, 0], rotation: [8, 0, 0], anim: 'bob', amp: 0.7, speed: 1.3, cubes: [c([-1.5, -2.6, -1], [3, 2.8, 2], 'body')] },
    { name: 'skirt', parent: 'body', pivot: [0, -2.5, 0], rotation: [10, 0, 0], anim: 'sway', amp: 9, speed: 1.6, cubes: [c([-1.2, -4.4, -0.8], [2.4, 2, 1.6], 'fade')] },
    { name: 'head', parent: 'body', pivot: [0, 0.2, 0], rotation: [-6, 0, 0], anim: 'look', amp: 14, speed: 0.8, cubes: [c([-2, 0.1, -1.9], [4, 3.5, 3.8], 'face')] },
    ...[1, -1].map(s => ({ name: `arm${s}`, parent: 'body', pivot: [s * 1.8, -0.3, 0], rotation: [-62, s * -16, 0], anim: 'sway', amp: 5, speed: 1.3, cubes: [c([s * 1.8 - 0.5, -2.6, -0.5], [1, 2.6, 1], 'arm')] })),
    { name: 'pickle', parent: 'body', pivot: [0, -1.4, 2.8], rotation: [-8, 20, 6], anim: 'swayz', amp: 9, speed: 1.3, cubes: [c([-0.75, -2, 2.1], [1.5, 2, 1.5], 'pickle'), c([-0.35, -0.02, 2.5], [0.7, 0.5, 0.7], 'light', G), c([-0.1, 0.4, 2.75], [0.25, 0.6, 0.25], 'light', G)] },
    ...[1, -1].map(s => ({ name: `wing${s}`, parent: 'body', pivot: [s * 0.5, -0.3, -1], rotation: [0, s * 24, s * 14], anim: 'fold', amp: 34, speed: 6, cubes: [c([s > 0 ? 0.5 : -4.5, -1.9, -1.25], [4, 3.2, 0.25], 'wing', G)] })),
  ],
}

/** Too small to blow anything up, and it keeps trying. */
const creeper = {
  id: 'pet_creeper', name: 'Mini-Creeper', ...NOBODY,
  palettes: {
    default: { name: 'Grün', a: '#5fc24a', b: '#3a8a34', c: '#a8e88a', e: '#101a10', d: '#8a6a4a' }, blossom: { name: 'Blüte', a: '#ff9fcb', b: '#e0609f', c: '#ffe0ef', e: '#4a1434', d: '#c07a9a' },
    charged: { name: 'Geladen', a: '#4ab0e8', b: '#2a6ac0', c: '#c8f8ff', e: '#0a1c3a', d: '#2a4a7a' }, gold: { name: 'Gold', a: '#ffc94a', b: '#d8902a', c: '#fff0b0', e: '#4a2a08', d: '#8a5a1a' },
  },
  mats: {
    skin: t => { const n = L.noise(t.seed, t.x, t.y); return n > 0.8 ? t.P.c : n < 0.28 ? t.P.b : t.P.a },
    face: painted(['..........', '.EEE..EEE.', '.EWE..EWE.', '...EEEE...', '..EEEEEE..', '..EEEEEE..', '..EE..EE..', '..........'], { W, E }, t => { const n = L.noise(t.seed, t.x, t.y); return n > 0.8 ? t.P.c : n < 0.25 ? t.P.b : t.P.a }),
    foot: t => (t.y >= t.h - 1 && t.face === 'pz' ? (t.x % 2 ? t.P.e : t.P.b) : t.P.b), leaf: soft('c'), stem: soft('d'),
  },
  bones: [
    { name: 'body', pivot: [0, -3.2, 0], anim: 'breath', amp: 0.07, speed: 1.5, cubes: [c([-1.7, -3.4, -1.1], [3.4, 3.6, 2.2], 'skin')] },
    { name: 'head', parent: 'body', pivot: [0, 0.1, 0], anim: 'look', amp: 18, speed: 0.9, cubes: [c([-2.5, 0.1, -2.3], [5, 4, 4.6], 'face')] },
    // A sprout on the head, so that nobody is afraid of it.
    { name: 'sprout', parent: 'head', pivot: [0.3, 4, 0], anim: 'swayz', amp: 14, speed: 1.9, cubes: [c([0.15, 4, -0.15], [0.3, 1.3, 0.3], 'stem'), c([0.3, 5, -0.5], [1.6, 0.4, 1], 'leaf'), c([-1.3, 5.3, -0.4], [1.6, 0.4, 0.8], 'leaf')] },
    ...[[0.15, 0.7], [-1.75, 0.7], [0.15, -2.2], [-1.75, -2.2]].map(([x, z], i) => ({ name: `foot${i}`, pivot: [x + 0.8, -3.2, z + 0.75], anim: 'walk', amp: i % 3 ? -28 : 28, cubes: [c([x, -4.8, z], [1.6, 1.8, 1.5], 'foot')] })),
  ],
}

module.exports = [pickles, tnt, shulker, sculk, allay, creeper]
