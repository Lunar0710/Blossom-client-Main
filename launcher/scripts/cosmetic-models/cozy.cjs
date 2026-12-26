'use strict'
/** Beta 20: a snow globe and pancakes for the head, a guitar for the back, a shark and a red panda beside you. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const G = { glow: true }
const WHITE = [255, 255, 255, 255]
const soft = (role, k = 0.06) => t => L.shade(t.P[role], (t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.72 : 1.04 - 0.16 * (t.y / t.h)) + (L.noise(t.seed, t.x, t.y) - 0.5) * k)
/** A round slab: three crossed boxes, r its radius. */
const disc = (y, h, r, mat, x = 0, z = 0) => [[1, 0.42], [0.92, 0.62], [0.74, 0.74], [0.62, 0.92], [0.42, 1]].map(([a, b], i) => c([x - r * a, y + i * 0.004, z - r * b], [2 * r * a, h - i * 0.008, 2 * r * b], mat))
/** Painted rows for the front of a face; everything else in the base colour. */
const painted = (rows, colours, base, face = 'pz') => t => { const ch = t.face === face ? rows[t.y]?.[t.x] : '.'; return colours[ch]?.(t) ?? base(t) }

// ---------------------------------------------------------------- snow globe

const globe = {
  id: 'snow_globe', name: 'Schneekugel', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Winterwald', a: '#8a4f2c', b: '#e8b84a', c: '#d9f3ff', d: '#2f8a55' }, blossom: { name: 'Kirschblüte', a: '#b04a7c', b: '#ffe0a6', c: '#ffe6f3', d: '#ff8dc0' },
    night: { name: 'Nacht', a: '#262c4d', b: '#9fb4ff', c: '#b9c8ff', d: '#3f6fd8' }, gold: { name: 'Gold', a: '#7a2230', b: '#ffd05c', c: '#fff1cf', d: '#3a9a5c' },
  },
  mats: {
    wood: L.wood('a'), gold: L.metal('b'), snow: t => L.shade(WHITE, 0.97 - (t.face === 'py' ? 0 : 0.1) - L.noise(t.seed, t.x, t.y) * 0.06),
    // Glass: the rim and a shine, the rest is clear.
    glass: t => (t.face === 'ny' ? null : t.x === 0 || t.y === 0 || t.x === t.w - 1 ? L.shade(t.P.c, 1.15) : t.face !== 'py' && t.y > 2 && t.y < t.h * 0.6 && (t.x + t.y === Math.round(t.w * 0.42) || t.x + t.y === Math.round(t.w * 0.42) + 2) ? WHITE : null),
    leaf: t => (t.face === 'py' ? L.shade(WHITE, 0.97) : L.shade(t.P.d, t.y === 0 ? 1.45 : 1 - 0.22 * (t.y / t.h))), stem: L.wood('a'),
    star: t => L.shade(t.P.b, 1.25), flake: () => WHITE, coal: () => [32, 28, 40, 255], carrot: () => [255, 140, 50, 255], scarf: () => [226, 58, 84, 255],
  },
  bones: [
    { name: 'base', pivot: [0, 4, 0], rotation: [-2, 0, 3], anim: 'swayz', amp: 1.2, speed: 0.6, cubes: [
      ...disc(4, 1.3, 5, 'wood'), ...disc(5.3, 0.6, 4.5, 'gold'), ...disc(5.9, 0.5, 4, 'snow'),
      c([-1.7, 6.3, -1.6], [2.1, 0.5, 2], 'snow'), c([1, 6.3, -2.7], [1.9, 0.35, 1.8], 'snow'),
      // The tree
      c([-1.75, 6.4, -1.25], [0.7, 1.2, 0.7], 'stem'), c([-3, 7.2, -2.5], [3.2, 1.4, 3.2], 'leaf'), c([-2.6, 8.5, -2.1], [2.4, 1.3, 2.4], 'leaf'), c([-2.2, 9.7, -1.7], [1.6, 1.2, 1.6], 'leaf'), c([-1.75, 10.8, -1.25], [0.7, 0.8, 0.7], 'star', G),
      // The snowman
      c([0.7, 6.4, 0.1], [2, 1.7, 2], 'snow'), c([0.95, 8, 0.35], [1.5, 1.4, 1.5], 'snow'), c([0.8, 7.9, 0.2], [1.8, 0.4, 1.8], 'scarf'),
      c([1.2, 8.75, 1.8], [0.3, 0.3, 0.15], 'coal'), c([1.95, 8.75, 1.8], [0.3, 0.3, 0.15], 'coal'), c([1.55, 8.45, 1.8], [0.3, 0.25, 0.6], 'carrot'), c([0.9, 9.4, 0.3], [1.6, 0.25, 1.6], 'coal'), c([1.2, 9.6, 0.6], [1, 0.9, 1], 'coal'),
      c([-4, 6.3, -4], [8, 5.6, 8], 'glass'), c([-3.2, 11.9, -3.2], [6.4, 0.9, 6.4], 'glass'),
    ] },
    ...[0, 1, 2].map(r => ({ name: `snow${r}`, parent: 'base', pivot: [0, 9, 0], anim: 'spin', speed: [1.5, -1.1, 0.8][r], cubes: Array.from({ length: 5 }, (_, i) => {
      const a = i * 2.51 + r, d = 1.6 + ((i * 7 + r * 3) % 5) * 0.4
      return c([Math.sin(a) * d, 7.4 + ((i * 5 + r * 4) % 9) * 0.5, Math.cos(a) * d], [0.3, 0.3, 0.3], 'flake', G)
    }) })),
  ],
}

// ---------------------------------------------------------------- pancakes

const drip = (x, z, y, h) => c([x - 0.55, y, z - 0.55], [1.1, h, 1.1], 'syrup')
const pancakes = {
  id: 'pancake_hat', name: 'Pancakes', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Ahornsirup', a: '#e9a653', b: '#b9672a', c: '#8a3f12', d: '#ff3d55' }, blossom: { name: 'Erdbeer', a: '#ffb3cf', b: '#e0719c', c: '#c72f68', d: '#ff3d55' },
    choco: { name: 'Schoko', a: '#9a6240', b: '#6b3d26', c: '#3b1d12', d: '#ffd15c' }, blue: { name: 'Blaubeere', a: '#eab45e', b: '#b9702f', c: '#4a3a9a', d: '#5a6fe0' },
  },
  mats: {
    plate: t => L.shade(WHITE, t.face === 'py' ? 1 : t.y === 0 ? 0.95 : 0.8),
    // Golden rim, browned top.
    cake: t => (t.face === 'py' || t.face === 'ny' ? L.shade(t.P.b, 1.04 + (L.noise(t.seed, t.x >> 1, t.y >> 1) - 0.5) * 0.18) : L.shade(t.y === 0 || t.y === t.h - 1 ? t.P.b : t.P.a, 1.06 + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.1)),
    syrup: t => L.shade(t.P.c, (t.face === 'py' ? 1.12 : 1.05) + (t.x === 1 && t.face !== 'py' ? 0.4 : 0) + (t.face === 'py' && (t.x + t.y * 2) % 11 === 0 ? 0.4 : 0)),
    butter: t => L.shade([255, 226, 110, 255], t.face === 'py' ? 1.25 : 1 - 0.12 * (t.y / t.h)),
    berry: t => ((t.x * 2 + t.y * 3) % 7 === 0 ? [255, 236, 170, 255] : L.shade(t.P.d, t.face === 'py' ? 1.15 : 1.05 - 0.25 * (t.y / t.h))), leaf: () => [74, 176, 82, 255],
  },
  bones: [
    { name: 'plate', pivot: [0, 4, 0], rotation: [-3, 0, -4], anim: 'swayz', amp: 1.4, speed: 0.7, cubes: [...disc(4, 0.5, 6.2, 'plate'), ...disc(4.5, 1.4, 4.9, 'cake')] },
    { name: 'two', parent: 'plate', pivot: [0, 6, 0], rotation: [0, 14, 1.5], cubes: disc(5.95, 1.4, 4.7, 'cake', 0.3, -0.2) },
    { name: 'three', parent: 'two', pivot: [0, 7.4, 0], rotation: [0, 11, -3], cubes: disc(7.4, 1.4, 4.8, 'cake', -0.3, 0.2) },
    { name: 'four', parent: 'three', pivot: [0, 8.8, 0], rotation: [0, 9, 2], anim: 'sway', amp: 1, speed: 0.8, cubes: [
      ...disc(8.85, 1.4, 4.5, 'cake', 0.1, 0.1), ...disc(10.2, 0.35, 3.6, 'syrup', 0.2, 0.2),
      drip(4.1, 1, 6.9, 3.6), drip(-3.9, 1.7, 7.8, 2.7), drip(1.6, 4.3, 6.2, 4.3), drip(-1.5, 4.3, 8.1, 2.4), drip(2.2, -4, 7.4, 3.1), drip(-3, -3.4, 8.2, 2.3)] },
    { name: 'butter', parent: 'four', pivot: [0, 10.5, 0], rotation: [0, 24, 0], cubes: [c([-1.4, 10.5, -1.4], [2.8, 1, 2.8], 'butter')] },
    { name: 'berry', parent: 'four', pivot: [2, 10.6, 1.8], rotation: [16, 0, -22], cubes: [c([1.3, 10.4, 1.2], [1.8, 1.5, 1.8], 'berry'), c([1.6, 9.9, 1.5], [1.2, 0.6, 1.2], 'berry'), c([1.5, 11.85, 1.4], [1.4, 0.3, 1.4], 'leaf')] },
  ],
}

// ---------------------------------------------------------------- guitar: hangs on the back, the strings face away from it

const Z = -3.4
const guitar = {
  id: 'guitar', name: 'E-Gitarre', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Flammen', a: '#1d1b24', b: '#ff5a1f', c: '#ffd24a', d: '#e9e3d6' }, blossom: { name: 'Blüte', a: '#ff7ab4', b: '#ffffff', c: '#ffd3e8', d: '#fff5fa' },
    ice: { name: 'Frost', a: '#2c5fc4', b: '#8fe6ff', c: '#ffffff', d: '#eef8ff' }, sun: { name: 'Sunburst', a: '#5a1f12', b: '#f08a24', c: '#ffce5a', d: '#2a1a16' },
  },
  mats: {
    paint: t => L.shade(t.P.a, t.face === 'nz' ? 1.12 + (t.y === 0 ? 0.12 : 0) : t.face === 'py' ? 1.25 : 0.9),
    // Flames climb from the lower edge, across the whole body.
    flame: t => {
      if (t.face !== 'nz') return L.shade(t.face === 'pz' ? t.P.a : t.P.b, 0.95)
      const x = (t.x - t.w / 2) / D, up = (t.h - 1 - t.y) / D, lick = 2 + 0.8 * Math.sin(x * 2.6 + 0.6) + 0.5 * Math.sin(x * 5.1)
      return up < lick * 0.45 ? L.shade(t.P.c, 1.05) : up < lick ? L.shade(t.P.b, 1.02) : L.shade(t.P.a, 1.12)
    },
    edge: t => L.shade(t.P.c, t.face === 'nz' ? 1.05 : 0.85),
    guard: t => L.shade(t.P.d, t.face === 'nz' ? 1 : 0.8), neck: L.wood('a'), chrome: L.metal('d'),
    board: t => (t.face !== 'nz' ? [92, 58, 38, 255] : t.y % 5 === 0 ? [214, 214, 224, 255] : t.y % 10 === 7 && Math.abs(t.x - (t.w - 1) / 2) < 1 ? WHITE : [58, 36, 26, 255]),
    pick: t => (t.face === 'nz' && t.y === Math.floor(t.h / 2) && t.x % 2 === 1 ? [235, 235, 245, 255] : [26, 24, 32, 255]),
    wire: () => [226, 230, 242, 255], strap: L.leather('a'), knob: t => L.shade(t.P.c, 1.1),
  },
  bones: [
    { name: 'strap', pivot: [0, -6, 2.2], rotation: [0, 0, -34], cubes: [c([-0.6, -13, 2.06], [1.2, 14, 0.3], 'strap')] },
    { name: 'shoulder', pivot: [0, 0, 0], cubes: [c([2.7, 0, -2.6], [1.4, 0.3, 4.9], 'strap')] },
    { name: 'guitar', pivot: [0, -7, Z], rotation: [0, 0, 34], anim: 'bounce', amp: 0.4, speed: 1, cubes: [
      // Body: wide below, a waist, two horns above.
      c([-3, -14.2, Z - 0.7], [6, 1, 1.4], 'edge'), c([-4, -13.4, Z - 0.72], [8, 3.6, 1.44], 'flame'), c([-3.2, -9.9, Z - 0.7], [6.4, 2.2, 1.4], 'paint'), c([-3.7, -7.8, Z - 0.71], [7.4, 1.9, 1.42], 'paint'),
      c([-3.6, -6, Z - 0.68], [1.9, 1.7, 1.36], 'paint'), c([1.9, -6, Z - 0.68], [1.7, 0.9, 1.36], 'paint'),
      c([0.8, -11.8, Z - 0.92], [2.3, 4.6, 0.25], 'guard'), c([-1.9, -8, Z - 0.92], [3.8, 1.3, 0.25], 'guard'),
      c([-1.4, -12.1, Z - 1.1], [2.8, 0.7, 0.4], 'chrome'), c([-1.3, -10.7, Z - 1.05], [2.6, 0.75, 0.35], 'pick'), c([-1.3, -8.6, Z - 1.05], [2.6, 0.75, 0.35], 'pick'),
      c([2.2, -11.4, Z - 1.25], [0.6, 0.6, 0.4], 'knob'), c([2.5, -12.5, Z - 1.25], [0.6, 0.6, 0.4], 'knob'),
      // Neck, head and pegs
      c([-0.8, -6.6, Z - 0.35], [1.6, 14, 0.7], 'neck'), c([-0.8, -7, Z - 0.6], [1.6, 14.4, 0.3], 'board'),
      c([-1.1, 7.4, Z - 0.45], [2, 3.4, 0.75], 'paint'), c([-0.6, 10.7, Z - 0.45], [1.8, 0.7, 0.75], 'paint'),
      ...[7.8, 8.8, 9.8].map(y => c([-1.7, y, Z - 0.3], [0.6, 0.45, 0.45], 'chrome')),
      ...[-0.55, -0.1, 0.35].map(x => c([x, -11.8, Z - 1.15], [0.12, 19.8, 0.1], 'wire')),
    ] },
  ],
}

// ---------------------------------------------------------------- shark: swims beside you

const shark = {
  id: 'pet_shark', name: 'Hai', slot: 'pet', anchor: 'pet', density: 2, crisp: true,
  palettes: {
    default: { name: 'Blau', a: '#5f8fb8', b: '#eef5fa', c: '#3f6b92', e: '#16202e' }, blossom: { name: 'Blüte', a: '#ff8fc0', b: '#fff2f8', c: '#e0609a', e: '#3a1428' }, grey: { name: 'Weißer Hai', a: '#8d97a5', b: '#ffffff', c: '#66707e', e: '#14161c' },
    tiger: { name: 'Tigerhai', a: '#6f8a78', b: '#f0f4e4', c: '#3c5446', e: '#131c16' }, neon: { name: 'Neon', a: '#6a4be8', b: '#b8fff0', c: '#36e0d0', e: '#120c30' },
  },
  mats: {
    skin: t => (t.face === 'ny' ? L.shade(t.P.b, 0.88) : t.face === 'py' ? (t.y % 5 === 1 && Math.abs(t.x - (t.w - 1) / 2) < t.w * 0.36 ? L.shade(t.P.c, 1) : L.shade(t.P.a, 1.08)) : t.y > t.h * 0.58 ? L.shade(t.P.b, 0.97) : L.shade(t.P.a, 1.02 - 0.05 * t.y)),
    // The sides carry the gills.
    gill: t => ((t.face === 'px' || t.face === 'nx') && t.y > 2 && t.y < 6 && t.x % 2 === 0 && t.x > 1 && t.x < 7 ? L.shade(t.P.c, 0.95) : t.face === 'ny' ? L.shade(t.P.b, 0.88) : t.face !== 'py' && t.y > t.h * 0.58 ? L.shade(t.P.b, 0.97) : L.shade(t.P.a, t.face === 'py' ? 1.08 : 1)),
    fin: t => L.shade(t.y > t.h - 2 || t.x === 0 ? t.P.a : t.P.c, 1.02),
    eye: t => (t.y === 0 && t.x === (t.face === 'nx' ? 0 : 1) ? WHITE : t.P.e), cheek: () => [255, 140, 165, 255],
    mouth: t => (t.face !== 'pz' ? L.shade(t.P.b, 0.9) : t.y === 0 ? (t.x % 2 ? WHITE : t.P.e) : t.y === 1 ? [214, 72, 96, 255] : L.shade(t.P.b, 0.95)),
  },
  bones: [
    { name: 'body', pivot: [0, 0, 0], rotation: [-4, 0, 0], anim: 'bob', amp: 0.9, speed: 0.8, cubes: [c([-2.5, -2.5, -3], [5, 5, 6], 'gill'), c([-1.5, 2.5, -2], [3, 0.5, 4], 'skin')] },
    { name: 'head', parent: 'body', pivot: [0, 0, 3], anim: 'swayz', amp: 1.5, speed: 0.6, cubes: [c([-2.5, -0.5, 3], [5, 2.5, 3.5], 'skin'), c([-2, 0, 6.5], [4, 1.5, 1], 'skin'), c([-2, -2.5, 3], [4, 2, 2.5], 'mouth'), c([-3, 0.3, 4], [0.5, 1, 1], 'eye'), c([2.5, 0.3, 4], [0.5, 1, 1], 'eye'), c([-2.75, -0.7, 5.2], [0.5, 0.5, 1], 'cheek'), c([2.25, -0.7, 5.2], [0.5, 0.5, 1], 'cheek')] },
    { name: 'back', parent: 'body', pivot: [0, 0, -3], anim: 'sway', amp: 0, speed: 1, cubes: [c([-2, -2, -6], [4, 4, 3], 'skin')] },
    { name: 'dorsal', parent: 'body', pivot: [0, 2.5, 0.5], rotation: [-28, 0, 0], cubes: [c([-0.5, 2.3, -1.4], [1, 2, 2.6], 'fin'), c([-0.5, 4.3, -1.4], [1, 1.4, 1.6], 'fin')] },
    { name: 'finR', parent: 'body', pivot: [-2.4, -1, 1], rotation: [0, 24, 26], anim: 'swayz', amp: 12, speed: 0.9, cubes: [c([-5.4, -1.3, -0.6], [3.2, 0.6, 2], 'fin')] },
    { name: 'finL', parent: 'body', pivot: [2.4, -1, 1], rotation: [0, -24, -26], anim: 'swayz', amp: -12, speed: 0.9, cubes: [c([2.2, -1.3, -0.6], [3.2, 0.6, 2], 'fin')] },
    { name: 'tail', parent: 'back', pivot: [0, 0, -6], rotation: [0, 0, 0], anim: 'swayz', amp: 10, speed: 1.6, cubes: [c([-1.2, -1.2, -8], [2.4, 2.4, 2], 'skin')] },
    { name: 'up', parent: 'tail', pivot: [0, 0, -7.6], rotation: [-34, 0, 0], cubes: [c([-0.4, 0, -8.6], [0.8, 4, 1.6], 'fin')] },
    { name: 'down', parent: 'tail', pivot: [0, 0, -7.6], rotation: [34, 0, 0], cubes: [c([-0.4, -2.8, -8.6], [0.8, 2.8, 1.5], 'fin')] },
  ],
}

// ---------------------------------------------------------------- red panda: sits on the shoulder

const panda = {
  id: 'pet_red_panda', name: 'Roter Panda', slot: 'pet', anchor: 'pet', density: 2, crisp: true,
  palettes: {
    default: { name: 'Rot', a: '#c8562a', b: '#fff3e2', c: '#3a2320', d: '#e88a4a', e: '#1c1214' }, blossom: { name: 'Blüte', a: '#f07fb0', b: '#fff5fa', c: '#6a2a4c', d: '#ffb6d4', e: '#3a1428' },
    snow: { name: 'Schnee', a: '#dfe5ee', b: '#ffffff', c: '#5a6478', d: '#b9c4d6', e: '#1a1e2a' }, night: { name: 'Nacht', a: '#4a4470', b: '#d8d4f8', c: '#211d38', d: '#7a70b4', e: '#0e0c1a' },
  },
  mats: {
    fur: t => L.shade(t.P.a, (t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.7 : 1.02 - 0.12 * (t.y / t.h)) + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.1),
    dark: soft('c', 0.08), belly: t => (t.face === 'ny' || t.y > t.h - 3 ? L.shade(t.P.c, 1) : L.shade(t.P.a, (t.face === 'py' ? 1.1 : 1) + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.1)),
    ear: painted(['bbb', 'bcb', 'bcb'], { b: t => t.P.b, c: t => t.P.c }, soft('b')),
    face: painted(['aaaaaaaaaaaa', 'abbaaaaaabba', 'abWEaaaaWEba', 'aaEEabbaEEaa', 'bdabbbbbbadb', 'bbabbccbbabb', 'aabbbbbbbbaa', 'aaaabbbbaaaa'],
      { b: t => L.shade(t.P.b, 1), d: t => t.P.d, E: t => t.P.e, W: () => WHITE, c: t => t.P.c }, t => L.shade(t.P.a, t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.75 : 1)),
    snout: painted(['.cc.', 'bccb', 'bbbb'], { c: t => t.P.e, b: t => t.P.b }, soft('b')),
    // Rings around the tail
    ring: t => { const along = t.face === 'py' || t.face === 'ny' ? t.y : t.x; return L.shade(Math.floor(along / 3) % 2 ? t.P.d : t.P.a, (t.face === 'py' ? 1.08 : 0.98) + (L.noise(t.seed, t.x, t.y) - 0.5) * 0.08) }, tip: soft('c', 0.08),
  },
  bones: [
    { name: 'body', pivot: [0, 0, 0], anim: 'bob', amp: 0.12, speed: 0.6, cubes: [c([-2.5, -3, -4], [5, 4, 7], 'belly')] },
    ...[[-2.4, 1.2, 0], [0.9, 1.2, 1], [-2.4, -3.8, 2], [0.9, -3.8, 3]].map(([x, z, i]) => ({ name: `leg${i}`, parent: 'body', pivot: [x + 0.75, -2.6, z + 0.75], anim: 'sway', amp: i % 3 ? 3 : -3, speed: 0.6, cubes: [c([x, -4.5, z], [1.5, 2, 1.5], 'dark')] })),
    { name: 'head', parent: 'body', pivot: [0, 0.5, 3], anim: 'swayz', amp: 4, speed: 0.5, cubes: [c([-3, -1, 2.5], [6, 4, 4], 'face'), c([-1, -0.8, 6.5], [2, 1.5, 0.75], 'snout'),
      c([-3.4, 2.4, 3.6], [1.5, 1.5, 1], 'ear'), c([1.9, 2.4, 3.6], [1.5, 1.5, 1], 'ear')] },
    { name: 'tail', parent: 'body', pivot: [0, 0, -4], rotation: [-24, 0, 0], anim: 'swayz', amp: 6, speed: 0.7, cubes: [c([-1.25, -1.2, -9], [2.5, 2.5, 5], 'ring')] },
    { name: 'tip', parent: 'tail', pivot: [0, 0, -9], rotation: [-26, 0, 0], anim: 'sway', amp: 8, speed: 0.8, cubes: [c([-1.5, -1.4, -12], [3, 3, 3], 'ring'), c([-1, -0.9, -13.5], [2, 2, 1.5], 'tip')] },
  ],
}

module.exports = [globe, pancakes, guitar, shark, panda]
