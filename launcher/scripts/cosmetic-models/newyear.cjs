'use strict'
/** Beta 30: New Year's Eve and winter, and three pets that get around like no other. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const G = { glow: true }
const WHITE = [255, 255, 255, 255]
const edge = t => t.x === 0 || t.y === 0 || t.x === t.w - 1 || t.y === t.h - 1
const soft = (role, k = 0.06) => t => L.shade(t.P[role], (t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.72 : 1.04 - 0.16 * (t.y / t.h)) + (L.noise(t.seed, t.x, t.y) - 0.5) * k)
const glowing = role => t => L.shade(t.P[role], 1.08 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.12)
const STEPS = [[1, 0.42], [0.92, 0.62], [0.74, 0.74], [0.62, 0.92], [0.42, 1]]
const disc = (y, h, r, mat, x = 0, z = 0, extra = {}) => STEPS.map(([a, b], i) => c([x - r * a, y + i * 0.004, z - r * b], [2 * r * a, h - i * 0.008, 2 * r * b], mat, extra))
const wheel = (x, y, z, d, r, mat, extra = {}) => STEPS.map(([a, b], i) => c([x - r * a, y - r * b, z + i * 0.004], [2 * r * a, 2 * r * b, d - i * 0.008], mat, extra))
/** Drawn rows on one face; '.' is the base. */
const painted = (rows, colours, base, face = 'pz') => t => { const ch = t.face === face ? rows[t.y]?.[t.x] : '.'; return colours[ch]?.(t) ?? base(t) }
const straps = [-3.4, 2.3].flatMap(x => [c([x, -9, 2.05], [1.1, 9.1, 0.3], 'strap'), c([x, 0, -2.4], [1.1, 0.3, 4.7], 'strap')])

// ---------------------------------------------------------------- glasses in the shape of the new year

const DIGITS = { 2: ['###', '..#', '###', '#..', '###'], 0: ['###', '#.#', '#.#', '#.#', '###'], 7: ['###', '..#', '..#', '.#.', '.#.'] }
const glasses = {
  id: 'year_glasses', name: 'Silvesterbrille', slot: 'mask', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Gold', a: '#ffc63a', b: '#fff2b0', c: '#8a5a10' }, blossom: { name: 'Blüte', a: '#ff6fb0', b: '#ffe0ef', c: '#a02a64' },
    silver: { name: 'Silber', a: '#c8d2e4', b: '#ffffff', c: '#5a6480' }, neon: { name: 'Neon', a: '#36f0ff', b: '#ff5ae0', c: '#2a3a9a' },
  },
  mats: { digit: t => L.shade(L.noise(t.seed, t.x, t.y) > 0.86 ? WHITE : L.mix(t.P.a, t.P.b, 0.55 * (1 - t.y / t.h)), t.face === 'ny' ? 0.75 : 1.02), arm: soft('c'), star: glowing('b') },
  bones: [
    { name: 'year', pivot: [0, 1, 4.3], cubes: [
      ...[2, 0, 2, 7].flatMap((n, k) => DIGITS[n].flatMap((row, y) => [...row].map((ch, x) => ch === '#' && c([-5.2 + k * 2.78 + x * 0.69, 2.8 - y * 0.95, 4.3], [0.69, 0.95, 0.7], 'digit', G)).filter(Boolean))),
      c([-4.75, 0.9, 4.12], [9.5, 0.5, 0.25], 'arm'), c([-4.75, 1.1, -1.5], [0.4, 0.6, 5.8], 'arm'), c([4.35, 1.1, -1.5], [0.4, 0.6, 5.8], 'arm')] },
    ...[[-5.4, 4.6, 1.2], [5.2, 4.4, 0.8], [0.1, 4.9, 1.6]].map(([x, y, s], i) => ({ name: `star${i}`, pivot: [x, y, 4.7], anim: 'flicker', amp: 0.5, speed: s, cubes: [c([x - 0.7, y - 0.2, 4.6], [1.4, 0.4, 0.3], 'star', G), c([x - 0.2, y - 0.7, 4.59], [0.4, 1.4, 0.32], 'star', G)] })),
  ],
}

// ---------------------------------------------------------------- disco ball turning over the head

const disco = {
  id: 'disco_ball', name: 'Discokugel', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Silber', a: '#aebcd6', b: '#ffffff', c: '#5fd8ff', d: '#ff6fd0' }, blossom: { name: 'Blüte', a: '#f29cc4', b: '#fff5fa', c: '#ff5fa8', d: '#ffe08a' },
    gold: { name: 'Gold', a: '#d89a2a', b: '#fff4c0', c: '#ff8a3a', d: '#fff06a' }, night: { name: 'Mitternacht', a: '#3a3a6a', b: '#c0c8ff', c: '#7a5aff', d: '#36f0ff' },
  },
  mats: {
    // Small mirrors with dark joints, each its own brightness, a few of them coloured.
    tile: t => {
      if (t.x % 3 === 2) return L.shade(t.P.a, 0.72)
      const n = L.noise(t.seed, Math.floor(t.x / 3), Math.floor(t.y / 3))
      return n > 0.9 ? t.P.c : n > 0.8 ? t.P.d : L.shade(L.mix(t.P.a, t.P.b, n), 1.08)
    },
    cap: L.metal('a'), ray1: glowing('c'), ray2: glowing('d'),
  },
  bones: [
    { name: 'ball', pivot: [0, 9.4, 0], anim: 'spin', speed: 0.8, cubes: Array.from({ length: 8 }, (_, i) => {
      // Layer by layer, each as wide as the ball is there.
      const y = -3.5 + i, r = Math.sqrt(16 - y * y)
      return disc(9.4 + y - 0.5, 0.94, r, 'tile')
    }).flat() },
    { name: 'cap', pivot: [0, 13, 0], cubes: [...disc(12.8, 0.8, 1.2, 'cap'), c([-0.2, 13.6, -0.2], [0.4, 1.8, 0.4], 'cap')] },
    // Points of light wandering around it.
    ...[0, 1].map(r => ({ name: `light${r}`, pivot: [0, 9.4, 0], rotation: [r ? 14 : -12, 0, r ? -10 : 8], anim: 'spin', speed: r ? -1.3 : 1, cubes: Array.from({ length: 5 }, (_, i) => {
      const a = i * Math.PI * 0.4, q = 5.8 + (i % 2) * 0.8, y = 7.6 + ((i * 2 + r) % 5) * 0.9
      return c([Math.sin(a) * q - 0.35, y, Math.cos(a) * q - 0.35], [0.7, 0.7, 0.7], i % 2 ? 'ray1' : 'ray2', G)
    }) })),
  ],
}

// ---------------------------------------------------------------- a clock that says midnight

const clock = {
  id: 'midnight_clock', name: 'Mitternachtsuhr', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Messing', a: '#c98f35', b: '#fff6df', c: '#2a2230', d: '#e0353f' }, blossom: { name: 'Blüte', a: '#e0609a', b: '#fff5fa', c: '#6a2348', d: '#ff3f8f' },
    night: { name: 'Nacht', a: '#4a5488', b: '#141830', c: '#cfe0ff', d: '#7ff0ff' }, ivory: { name: 'Elfenbein', a: '#efe6d4', b: '#ffffff', c: '#7a6a58', d: '#c08a30' },
  },
  mats: { rim: L.metal('a'), dial: t => L.shade(t.P.b, 1.02 - 0.08 * (t.y / t.h)), mark: soft('c'), hand: soft('c', 0), second: glowing('d'), strap: L.leather('c'), bob: L.metal('a') },
  bones: [
    { name: 'straps', pivot: [0, 0, 0], cubes: straps },
    { name: 'clock', pivot: [0, -4, -3], cubes: [...wheel(0, -3.4, -4.2, 2, 4.8, 'rim'), ...wheel(0, -3.4, -4.45, 0.5, 4.1, 'dial'), ...disc(1.4, 0.9, 1.1, 'rim', 0, -3.2), c([-1, -10.6, -3.6], [2, 2.6, 1.3], 'rim')] },
    ...Array.from({ length: 12 }, (_, i) => ({ name: `m${i}`, parent: 'clock', pivot: [0, -3.4, -4.6], rotation: [0, 0, i * 30], cubes: [c([-0.2, -0.1 - (i % 3 ? 0.2 : 0), -4.62], [0.4, i % 3 ? 0.5 : 0.8, 0.3], 'mark')] })),
    { name: 'hour', parent: 'clock', pivot: [0, -3.4, -4.8], anim: 'swayz', amp: 4, speed: 0.5, cubes: [c([-0.35, -3.6, -4.8], [0.7, 2.4, 0.3], 'hand')] },
    { name: 'minute', parent: 'clock', pivot: [0, -3.4, -5], rotation: [0, 0, 8], anim: 'swayz', amp: 9, speed: 0.9, cubes: [c([-0.22, -3.6, -5], [0.45, 3.6, 0.25], 'hand')] },
    { name: 'second', parent: 'clock', pivot: [0, -3.4, -5.1], anim: 'swayz', amp: 80, speed: 0.6, cubes: [c([-0.12, -4.4, -5.15], [0.25, 4.6, 0.2], 'second', G), c([-0.45, -3.85, -5.25], [0.9, 0.9, 0.3], 'second', G)] },
    { name: 'pendulum', parent: 'clock', pivot: [0, -8, -3.4], anim: 'swayz', amp: 18, speed: 1.6, cubes: [c([-0.15, -12.4, -3.4], [0.3, 4, 0.3], 'bob'), ...wheel(0, -12.6, -3.6, 0.7, 1.2, 'bob')] },
  ],
}

// ---------------------------------------------------------------- rockets on the back, fuses burning

const rocket = (x, y, tilt, i) => [
  { name: `rocket${i}`, pivot: [x, y - 6, -4], rotation: [0, 0, tilt], cubes: [
    c([x - 1.25, y - 6, -5.2], [2.5, 7, 2.5], i % 2 ? 'tubeB' : 'tubeA'), c([x - 1.45, y + 0.8, -5.4], [2.9, 0.7, 2.9], 'band'), c([x - 1.45, y - 5.8, -5.4], [2.9, 0.6, 2.9], 'band'),
    c([x - 1.05, y + 1.5, -5], [2.1, 1, 2.1], 'nose'), c([x - 0.7, y + 2.5, -4.65], [1.4, 0.9, 1.4], 'nose'), c([x - 0.3, y + 3.4, -4.25], [0.6, 0.7, 0.6], 'nose'), c([x + 0.9, y - 11, -4.2], [0.4, 9, 0.4], 'stick')] },
  { name: `fuse${i}`, parent: `rocket${i}`, pivot: [x, y - 6, -4], anim: 'flicker', amp: 0.55, speed: 2 + i * 0.6, cubes: [c([x - 0.15, y - 7, -4.1], [0.3, 1, 0.3], 'stick'), c([x - 0.5, y - 7.9, -4.45], [1, 1, 1], 'spark', G), c([x - 0.95, y - 7.6, -4.15], [1.9, 0.35, 0.35], 'spark', G), c([x - 0.17, y - 8.4, -4.16], [0.35, 1.9, 0.35], 'spark', G)] },
]
const rockets = {
  id: 'rocket_pack', name: 'Raketenbündel', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Silvester', a: '#e02f45', b: '#2f56d8', c: '#ffd23f', d: '#a87a4a', e: '#ffb03a' }, blossom: { name: 'Blüte', a: '#ff6fb0', b: '#ffffff', c: '#ffc4de', d: '#9a5a78', e: '#ffe08a' },
    ice: { name: 'Winter', a: '#4aa8ff', b: '#eef6ff', c: '#bfe6ff', d: '#7a8aa8', e: '#8ff6ff' }, dark: { name: 'Mitternacht', a: '#23233a', b: '#5a2aa0', c: '#e8c04a', d: '#4a4458', e: '#ff6ad8' },
  },
  mats: {
    tubeA: t => L.shade((t.x + t.y) % 6 < 2 ? t.P.c : t.P.a, 1.05 - 0.15 * (t.y / t.h)), tubeB: t => L.shade(t.x % 5 === 2 && t.y % 5 === 2 ? t.P.c : t.P.b, 1.05 - 0.15 * (t.y / t.h)),
    nose: soft('a'), band: L.metal('c'), stick: L.wood('d'), spark: glowing('e'), strap: L.leather('d'),
  },
  bones: [{ name: 'straps', pivot: [0, 0, 0], cubes: [...straps, c([-4, -6.4, -5.5], [8, 0.9, 3.4], 'strap')] }, ...rocket(-2.7, 0.6, 9, 0), ...rocket(0, 2.4, 0, 1), ...rocket(2.7, 0.6, -9, 2)],
}

// ---------------------------------------------------------------- wings of firework trails

const TRAILS = [[74, 9.5], [54, 12.5], [34, 14.2], [14, 13.6], [-7, 11.6], [-28, 9], [-48, 6.4]]
const sparks = {
  id: 'firework_wings', name: 'Feuerwerksflügel', slot: 'wings', anchor: 'wing', density: 2,
  palettes: {
    default: { name: 'Goldregen', a: '#fff6d0', b: '#ffc23a', c: '#ff6a2a' }, blossom: { name: 'Blütenregen', a: '#ffffff', b: '#ff9fcb', c: '#e0418f' },
    ice: { name: 'Polar', a: '#f0ffff', b: '#5fe0ff', c: '#3a6aff' }, neon: { name: 'Neon', a: '#fff06a', b: '#ff4ad0', c: '#6a3aff' }, green: { name: 'Smaragd', a: '#f4ffd8', b: '#6af08a', c: '#1a9a7a' },
  },
  mats: { hot: glowing('a'), mid: glowing('b'), cool: glowing('c') },
  bones: [
    { name: 'heart', pivot: [0, 0, 0], anim: 'flicker', amp: 0.2, speed: 1.4, cubes: [c([-0.6, -0.9, -0.7], [2.2, 1.8, 1.4], 'hot', G), c([-0.2, -1.4, -0.5], [1.4, 2.8, 1], 'mid', G)] },
    ...TRAILS.flatMap(([angle, len], i) => [
      { name: `trail${i}`, pivot: [0.6, 0, 0], rotation: [0, 3 + i * 2, angle], anim: 'swayz', amp: 2.2, speed: 0.6 + i * 0.09, cubes: Array.from({ length: 11 }, (_, k) => {
        // Denser near the middle, a little hanging down on the way out, as sparks do.
        const u = (k + 1) / 11, s = 1.15 - 0.75 * u
        return c([0.6 + len * u * (0.35 + 0.65 * u) + 0.9, -s / 2 - u * u * 1.5, -s / 2 + ((k * 7 + i) % 3 - 1) * 0.25], [s * 1.5, s, s], k < 3 ? 'hot' : k < 7 ? 'mid' : 'cool', G)
      }) },
      { name: `end${i}`, parent: `trail${i}`, pivot: [len + 2, -1.6, 0], anim: 'flicker', amp: 0.6, speed: 1.1 + i * 0.35, cubes: [c([len + 1, -1.8, -0.2], [2, 0.4, 0.4], 'hot', G), c([len + 1.8, -2.6, -0.21], [0.4, 2, 0.42], 'hot', G), c([len + 1.55, -2.05, -0.45], [0.9, 0.9, 0.9], 'mid', G)] },
    ]),
  ],
}

// ---------------------------------------------------------------- ski goggles with the mountains in them

const goggles = {
  id: 'ski_goggles', name: 'Skibrille', slot: 'mask', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Sonnenaufgang', a: '#23232e', b: '#ff8a3a', c: '#ff4a8a', d: '#fff0d0' }, blossom: { name: 'Blüte', a: '#fff0f7', b: '#ff9fcb', c: '#c04a9a', d: '#ffffff' },
    ice: { name: 'Gletscher', a: '#eef4fb', b: '#6fe0ff', c: '#2a5ad8', d: '#ffffff' }, green: { name: 'Smaragd', a: '#2a2e34', b: '#a8f04a', c: '#1a8a6a', d: '#f0ffd8' },
  },
  mats: {
    frame: L.plastic('a'), band: t => L.shade(t.y > t.h * 0.3 && t.y < t.h * 0.7 ? t.P.b : t.P.a, 1),
    // Sky above, a range of mountains below, one streak of light across.
    lens: t => {
      if (t.face !== 'pz') return L.shade(t.P.c, 0.8)
      const v = t.y / t.h, ridge = 0.62 + 0.16 * Math.abs(((t.x * 1.7) % 7) / 3.5 - 1) - 0.1 * L.noise(3, t.x, 0)
      if (v > ridge) return L.shade(t.P.c, v < ridge + 0.14 ? 1.5 : 0.62)
      const col = L.mix(t.P.b, t.P.c, v), s = t.x + t.y - t.w * 0.45
      return s > 0 && s < 3 ? L.mix(col, t.P.d, 0.75) : L.shade(col, 1.08)
    },
  },
  bones: [
    { name: 'goggles', pivot: [0, 1, 4], cubes: [
      c([-4.6, -1.2, 4], [9.2, 4.4, 0.8], 'frame'), c([-4.2, -1.6, 4.05], [3.4, 0.6, 0.8], 'frame'), c([0.8, -1.6, 4.05], [3.4, 0.6, 0.8], 'frame'), c([-3.9, 3, 4.05], [7.8, 0.5, 0.7], 'frame'),
      c([-4.1, -0.8, 4.6], [8.2, 3.6, 0.6], 'lens'), c([-4.75, 0, -4.75], [9.5, 2, 8.9], 'band')] },
  ],
}

// ---------------------------------------------------------------- a garland of flowers around the neck

const lei = {
  id: 'flower_lei', name: 'Blumenkette', slot: 'bandana', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Hawaii', a: '#ff5a7a', b: '#ffb03a', c: '#ffffff', d: '#ffe04a', e: '#3a9a5a' }, blossom: { name: 'Kirschblüte', a: '#ff9fcb', b: '#ffd6e8', c: '#ffffff', d: '#ffd23f', e: '#7ab88a' },
    ocean: { name: 'Meer', a: '#3a8aff', b: '#5fe0d8', c: '#eafcff', d: '#fff06a', e: '#2a7a8a' }, night: { name: 'Orchidee', a: '#8a3ae0', b: '#d06aff', c: '#f4e0ff', d: '#ffc23a', e: '#3a5a4a' },
  },
  mats: { p0: soft('a', 0.12), p1: soft('b', 0.12), p2: soft('c', 0.06), eye: glowing('d'), leaf: soft('e', 0.15) },
  bones: Array.from({ length: 16 }, (_, i) => {
    const a = i / 16 * Math.PI * 2, front = Math.cos(a), x = Math.sin(a) * 4.5, z = front * 2.9, y = 0.1 - (front > 0 ? 3.6 * front * front : 0.8 * front * front), m = `p${i % 3}`
    return { name: `f${i}`, pivot: [x, y, z], rotation: [front > 0 ? -12 : 10, a * 180 / Math.PI, (i * 37) % 50 - 25], anim: 'sway', amp: 3, speed: 0.6 + (i % 4) * 0.1, cubes: [
      c([x - 1.25, y - 0.45, z - 0.3], [2.5, 0.9, 0.6], m), c([x - 0.45, y - 1.25, z - 0.31], [0.9, 2.5, 0.62], m), c([x - 0.85, y - 0.85, z - 0.25], [1.7, 1.7, 0.5], m), c([x - 0.35, y - 0.35, z + 0.2], [0.7, 0.7, 0.4], 'eye'), c([x + 0.5, y - 1.3, z - 0.4], [0.9, 0.7, 0.3], 'leaf')] }
  }),
}

// ---------------------------------------------------------------- pets

const NOBODY = { density: 2, crisp: true, slot: 'pet', anchor: 'pet' }
const both = (from, size, mat, extra) => [c(from, size, mat, extra), c([-from[0] - size[0], from[1], from[2]], size, mat, extra)]
const E = t => t.P.e, W = () => WHITE

/** A drop of jelly with a blossom on top; squashes flat with every hop. */
const slime = {
  id: 'pet_slime', name: 'Glibber', ...NOBODY,
  palettes: {
    default: { name: 'Minze', a: '#7fe6a4', b: '#3fb878', c: '#d8ffe6', d: '#ff9fcb', e: '#174a34', f: '#ffd23f', k: '#ff9aa8' }, blossom: { name: 'Blüte', a: '#ffa6d2', b: '#e0609f', c: '#fff0f8', d: '#ffffff', e: '#5a1440', f: '#ffd23f', k: '#ff5f9a' },
    blue: { name: 'Blaubeere', a: '#7ab8ff', b: '#3f6fe0', c: '#e4f2ff', d: '#fff0a0', e: '#142a5a', f: '#ff9a3a', k: '#ff9ac0' }, honey: { name: 'Honig', a: '#ffc94a', b: '#e08a1a', c: '#fff4c8', d: '#ffffff', e: '#5a2a08', f: '#ff8a5a', k: '#ff8a5a' },
    grape: { name: 'Traube', a: '#b48cff', b: '#7a4ae0', c: '#f0e6ff', d: '#8ff0d0', e: '#2a1258', f: '#fff06a', k: '#ff8fd8' },
  },
  mats: {
    jelly: painted(['............', '............', '..WE....WE..', '..EE....EE..', '..EE....EE..', '.kk..EE..kk.', '............', '............'], { W, E, k: t => t.P.k },
      t => (t.face === 'ny' ? L.shade(t.P.b, 0.8) : t.face !== 'py' && t.y >= t.h - 2 ? t.P.b : (t.face === 'py' || t.y < 2) && t.x > 0 && t.x < 3 ? t.P.c : L.noise(t.seed, t.x, t.y) > 0.95 ? t.P.c : t.P.a)),
    side: t => (t.face === 'ny' ? L.shade(t.P.b, 0.8) : t.face !== 'py' && t.y >= t.h - 1 ? L.shade(t.P.b, 0.92) : t.P.b), top: t => (t.x < 2 && t.y < 2 ? t.P.c : L.shade(t.P.a, 1.06)), petal: soft('d', 0.05), eye: t => t.P.f, leaf: soft('b'),
  },
  bones: [
    { name: 'body', pivot: [0, -4.5, 0], anim: 'breath', amp: 0.06, speed: 1.2, cubes: [c([-3, -4.3, -3], [6, 4.2, 6], 'jelly'), c([-3.5, -4.5, -3.4], [7, 1.5, 6.3], 'side'), c([-2.2, -0.1, -2.2], [4.4, 0.8, 4.4], 'top')] },
    { name: 'blossom', parent: 'body', pivot: [0.8, 0.7, 0], rotation: [6, 20, -12], anim: 'swayz', amp: 12, speed: 1.4, cubes: [c([0.65, 0.6, -0.15], [0.3, 1.2, 0.3], 'leaf'), c([-0.7, 1.7, -0.5], [3, 0.5, 1], 'petal'), c([0.3, 1.71, -1.5], [1, 0.48, 3], 'petal'), c([0.4, 2.1, -0.4], [0.8, 0.4, 0.8], 'eye')] },
  ],
}

/** Three balls of snow with a crooked hat on a small sledge; its nose never stays straight. */
const snowman = {
  id: 'pet_snowman', name: 'Schneemann', ...NOBODY,
  palettes: {
    default: { name: 'Klassisch', a: '#f8fbff', b: '#c4d4ee', c: '#e2364a', d: '#24242e', e: '#1d1a26', f: '#ff8a2a', g: '#9a6238' }, blossom: { name: 'Blüte', a: '#fff5fa', b: '#f4c2dc', c: '#ff6fb0', d: '#8a2f60', e: '#4a1434', f: '#ffb03a', g: '#c07a9a' },
    ice: { name: 'Eis', a: '#dff4ff', b: '#8fc4ee', c: '#2f7fe0', d: '#1c3a6a', e: '#0f1c3a', f: '#5fe8ff', g: '#5a7aa8' }, night: { name: 'Nachts', a: '#c9cdf0', b: '#8a8ec8', c: '#ffc23a', d: '#2a2050', e: '#120e28', f: '#ff7a3a', g: '#5a4a80' },
  },
  mats: {
    snow: t => (t.face === 'ny' || (t.face !== 'py' && t.y >= t.h - 2) ? t.P.b : L.noise(t.seed, t.x, t.y) > 0.9 ? WHITE : t.P.a),
    belly: painted(['..........', '....EE....', '..........', '..........', '....EE....', '..........'], { E }, t => (t.face === 'ny' || (t.face !== 'py' && t.y >= t.h - 2) ? t.P.b : t.P.a)),
    face: painted(['........', '.WE..WE.', '.EE..EE.', '........', 'E......E', '.EEEEEE.'], { W, E }, t => (t.face !== 'py' && t.y >= t.h - 1 ? t.P.b : t.P.a)),
    hat: soft('d', 0.05), band: soft('c'), scarf: t => L.shade(t.x % 4 < 2 ? t.P.c : t.P.a, 1), nose: soft('f'), wood: L.wood('g'), stick: L.wood('g'), iron: L.metal('d'),
  },
  bones: [
    { name: 'sled', pivot: [0, -4.6, 0], cubes: [c([-2.6, -4, -3.4], [5.2, 0.6, 6.8], 'wood'), ...both([1.7, -5, -3.8], [0.5, 1, 7.6], 'iron'), ...both([1.7, -4.4, 3.4], [0.5, 1.3, 0.6], 'iron')] },
    { name: 'body', pivot: [0, -3.4, 0], anim: 'swayz', amp: 3, speed: 1.1, cubes: [c([-2.5, -3.4, -2.4], [5, 3, 4.6], 'belly')] },
    { name: 'scarf', parent: 'body', pivot: [0, -0.4, 0], cubes: [c([-2, -0.6, -1.9], [4, 0.8, 3.9], 'scarf')] },
    { name: 'end', parent: 'scarf', pivot: [1.2, -0.3, -1.8], rotation: [24, 0, 0], anim: 'sway', amp: 16, speed: 1.8, cubes: [c([0.6, -2.6, -2.2], [1.2, 2.5, 0.4], 'scarf')] },
    { name: 'head', parent: 'body', pivot: [0, 0.1, 0], rotation: [0, 0, -4], anim: 'look', amp: 20, speed: 0.9, cubes: [c([-2, 0.1, -1.8], [4, 3, 3.7], 'face')] },
    { name: 'nose', parent: 'head', pivot: [0, 1.6, 1.9], anim: 'look', amp: 14, speed: 2.2, cubes: [c([-0.4, 1.2, 1.8], [0.8, 0.8, 1.2], 'nose'), c([-0.2, 1.4, 3], [0.4, 0.4, 0.9], 'nose')] },
    { name: 'hat', parent: 'head', pivot: [0, 3, 0], rotation: [-5, 0, 11], anim: 'bob', amp: 0.18, speed: 1.6, cubes: [c([-2.3, 3, -2.2], [4.6, 0.5, 4.5], 'hat'), c([-1.5, 3.5, -1.4], [3, 2.6, 2.9], 'hat'), c([-1.6, 3.5, -1.5], [3.2, 0.7, 3.1], 'band')] },
    { name: 'armR', parent: 'body', pivot: [2.4, -1.4, 0], rotation: [0, 0, 28], anim: 'swayz', amp: 20, speed: 2.6, cubes: [c([2.3, -1.6, -0.2], [2.8, 0.4, 0.4], 'stick'), c([4.2, -1.3, -0.2], [0.4, 1, 0.4], 'stick')] },
    { name: 'armL', parent: 'body', pivot: [-2.4, -1.4, 0], rotation: [0, 0, 16], anim: 'swayz', amp: 6, speed: 1, cubes: [c([-5.1, -1.6, -0.2], [2.8, 0.4, 0.4], 'stick'), c([-4.6, -2.4, -0.2], [0.4, 0.9, 0.4], 'stick')] },
  ],
}

/** Curls up and rolls instead of walking. */
const hedgehog = {
  id: 'pet_hedgehog', name: 'Igel', ...NOBODY,
  palettes: {
    default: { name: 'Haselnuss', a: '#7a5238', b: '#c49a6c', c: '#f6dfbf', e: '#1c120c', n: '#2a1a16', k: '#ff9a9a' }, blossom: { name: 'Blüte', a: '#e0609a', b: '#ffb0d4', c: '#fff2f8', e: '#4a1434', n: '#8a2454', k: '#ff7ab0' },
    grey: { name: 'Silber', a: '#5a6078', b: '#aab2c8', c: '#f2f4fa', e: '#16161f', n: '#22222e', k: '#ffa0b0' }, blue: { name: 'Blau', a: '#2f56c8', b: '#6f9cff', c: '#ffe6cc', e: '#101a3a', n: '#1a1a2a', k: '#ffa08a' },
  },
  mats: {
    // Light tips in rows, each row shifted, dark between them.
    spikes: t => { const s = (t.x + (t.y >> 1) % 2 * 2) % 4; return s === 0 ? (t.y % 2 ? t.P.a : t.P.b) : L.shade(t.P.a, s === 2 ? 0.82 : 1) },
    quill: t => (t.y === 0 ? t.P.b : t.P.a), belly: soft('c', 0.05),
    face: painted(['..cccc..', '.WE..WE.', '.EE..EE.', 'kccccccc', 'cccccccc'].map(r => r.replace('kccccccc', 'kcccccck')), { W, E, c: t => t.P.c, k: t => t.P.k }, soft('c', 0.05)),
    snout: painted(['.nn.', '.nn.', '....'], { n: t => t.P.n }, soft('c', 0.04)), foot: soft('b'), ear: soft('b'),
  },
  bones: [
    { name: 'body', pivot: [0, -1.5, 0], anim: 'breath', amp: 0.03, speed: 1.1, cubes: [c([-2.7, -3.6, -3], [5.4, 4.6, 5.2], 'spikes'), c([-2.2, 1, -2.4], [4.4, 0.8, 4], 'spikes'), c([-2.2, -3.2, -3.7], [4.4, 3.6, 0.8], 'spikes'), c([-2.3, -4, -2.4], [4.6, 0.6, 5], 'belly')] },
    // Rows of single spikes standing up along the back.
    ...[-2.2, -0.9, 0.4, 1.6].map((z, r) => ({ name: `row${r}`, parent: 'body', pivot: [0, 1.6, z], rotation: [-34 + r * 6, 0, 0], anim: 'sway', amp: 4, speed: 1.2 + r * 0.2, cubes: [-1.8, -0.6, 0.6, 1.8].map((x, k) => c([x - 0.3 + (r % 2) * 0.3 - 0.15, 1.4, z - 0.3], [0.6, 1.3 + (k + r) % 2 * 0.4, 0.6], 'quill')) })),
    ...[1, -1].map(s => ({ name: `sides${s}`, parent: 'body', pivot: [s * 2.7, -1, 0], rotation: [0, 0, s * -58], cubes: [-2, -0.6, 0.8].map(z => c([s * 2.7 - 0.3, -1, z - 0.3], [0.6, 1.4, 0.6], 'quill')) })),
    { name: 'head', parent: 'body', pivot: [0, -2, 2], anim: 'swayz', amp: 6, speed: 0.8, cubes: [c([-2, -3.7, 2], [4, 2.6, 1.4], 'face'), ...both([1.4, -1.5, 2.1], [0.9, 0.9, 0.6], 'ear')] },
    { name: 'snout', parent: 'head', pivot: [0, -3, 3.4], anim: 'sway', amp: 9, speed: 3, cubes: [c([-1, -3.6, 3.4], [2, 1.4, 1.1], 'snout')] },
    ...[[1.2, 1.2], [-1.2, 1.2], [1.2, -1.8], [-1.2, -1.8]].map(([x, z], i) => ({ name: `foot${i}`, pivot: [x, -3.8, z], anim: 'walk', amp: i % 3 ? -26 : 26, cubes: [c([x - 0.6, -4.8, z - 0.5], [1.2, 1, 1.5], 'foot')] })),
  ],
}

module.exports = [glasses, disco, clock, rockets, sparks, goggles, lei, slime, snowman, hedgehog]
