'use strict'
/** Beta 19: a boombox that thumps on your back, a piece of sushi on your head and an octopus beside you. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const G = { glow: true }
const WHITE = [255, 255, 255, 255]
const soft = (role, k = 0.06) => t => L.shade(t.P[role], (t.face === 'py' ? 1.12 : t.face === 'ny' ? 0.72 : 1.04 - 0.16 * (t.y / t.h)) + (L.noise(t.seed, t.x, t.y) - 0.5) * k)
/** How far a texel is from the middle of its face, 0 to 1 at the edge. */
const far = t => Math.hypot((t.x + 0.5) / t.w - 0.5, (t.y + 0.5) / t.h - 0.5) * 2

// ---------------------------------------------------------------- boombox: worn on the back, the speakers face away from it

const speaker = (s, name) => ({ name, parent: 'box', pivot: [s * 3.7, -6.2, -5.4], anim: 'flicker', amp: 1, speed: 1.6, cubes: [
  c([s * 3.7 - 1.7, -7.9, -5.75], [3.4, 3.4, 0.5], 'cone'), c([s * 3.7 - 0.6, -6.8, -6.05], [1.2, 1.2, 0.4], 'cap')] })
const boombox = {
  id: 'boombox', name: 'Boombox', slot: 'backpack', anchor: 'body', density: D,
  palettes: {
    default: { name: 'Silber', a: '#b9c0cf', b: '#2a2d3a', c: '#ff4fab', d: '#5fe3ff' }, blossom: { name: 'Blüte', a: '#ff9cc8', b: '#5a1c40', c: '#fff0a8', d: '#ffffff' },
    black: { name: 'Schwarz & Rot', a: '#33343f', b: '#15151b', c: '#ff3b3b', d: '#ffb13b' }, retro: { name: 'Retro', a: '#f0e2bf', b: '#6b4630', c: '#e8752a', d: '#36c2a8' },
  },
  mats: {
    shell: soft('a', 0.04), dark: soft('b', 0.05), strap: L.leather('b'),
    trim: t => L.shade(t.P.a, t.face === 'py' ? 1.35 : 1.2),
    ring: t => (t.face === 'nz' ? (far(t) < 0.98 ? L.shade(t.P.c, far(t) > 0.86 ? 0.8 : 1.12) : L.shade(t.P.b, 1)) : L.shade(t.P.b, 0.9)),
    cone: t => (t.face !== 'nz' ? L.shade(t.P.b, 0.8) : far(t) > 1 ? null : L.shade(t.P.b, 1.7 - far(t) + (Math.round(far(t) * t.w / 2) % 3 === 0 ? 0.35 : 0))),
    cap: t => L.shade(t.P.c, t.face === 'nz' ? 1.5 - far(t) * 0.5 : 0.8),
    // The bars of an equaliser, lower to the sides.
    bars: t => { const bar = Math.floor(t.x / 2), high = 0.35 + 0.6 * Math.abs(Math.sin(bar * 1.9 + 0.7)); return t.face !== 'nz' ? t.P.b : t.x % 2 === 0 && 1 - t.y / t.h < high ? (1 - t.y / t.h > 0.62 ? L.shade(t.P.c, 1.15) : L.shade(t.P.d, 1.1)) : L.shade(t.P.b, 0.7) },
    tape: t => (t.face === 'nz' && t.y > 1 && t.y < t.h - 2 && Math.min(Math.abs(t.x - t.w * 0.28), Math.abs(t.x - t.w * 0.72)) < 1.6 ? WHITE : t.face === 'nz' && t.y === 0 ? L.shade(t.P.c, 1.1) : L.shade(t.P.b, 1.25)),
    key: t => L.shade(t.P.a, t.face === 'py' ? 1.45 : 1.15), light: t => L.shade(t.P.c, 1.25),
  },
  bones: [
    { name: 'straps', pivot: [0, 0, 0], cubes: [c([-3.6, -9.6, 2.05], [1, 9.7, 0.3], 'strap'), c([2.6, -9.6, 2.05], [1, 9.7, 0.3], 'strap'), c([-3.6, 0, -2.4], [1, 0.3, 4.7], 'strap'), c([2.6, 0, -2.4], [1, 0.3, 4.7], 'strap')] },
    { name: 'box', pivot: [0, -6, -2], anim: 'bounce', amp: 0.5, speed: 1, cubes: [
      c([-6.4, -9.4, -5.2], [12.8, 6.8, 3], 'shell'), c([-6.6, -9.6, -5], [13.2, 0.5, 2.6], 'trim'), c([-6.6, -2.8, -5], [13.2, 0.5, 2.6], 'trim'),
      c([-5.9, -8.4, -5.5], [4.4, 4.4, 0.4], 'ring'), c([1.5, -8.4, -5.5], [4.4, 4.4, 0.4], 'ring'),
      c([-1.3, -5.2, -5.4], [2.6, 1.7, 0.3], 'bars', G), c([-1.3, -8.3, -5.5], [2.6, 2.4, 0.4], 'tape'),
      ...[-5.4, -4.2, -3, 1.8, 3, 4.2].map(x => c([x, -2.3, -4.3], [0.8, 0.5, 1.2], 'key')), c([-0.4, -2.3, -4.1], [0.8, 0.4, 0.8], 'light', G),
      c([-5.6, -2.4, -3.2], [0.7, 2.6, 0.7], 'dark'), c([4.9, -2.4, -3.2], [0.7, 2.6, 0.7], 'dark'), c([-5.6, 0, -3.3], [11.2, 0.9, 0.9], 'dark')] },
    speaker(-1, 'speakerR'), speaker(1, 'speakerL'),
    { name: 'antenna', parent: 'box', pivot: [5.6, -2.4, -4], rotation: [0, 0, -24], anim: 'swayz', amp: 4, speed: 1.4, cubes: [c([5.4, -2.4, -4.2], [0.35, 6.4, 0.35], 'trim'), c([5.25, 3.9, -4.35], [0.65, 0.65, 0.65], 'light', G)] },
  ],
}

// ---------------------------------------------------------------- sushi: rice, a slice of fish hanging over both ends, a strip of nori

const sushi = {
  id: 'sushi_hat', name: 'Sushi', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Lachs', a: '#ff8a4c', b: '#ffd9b8', c: '#fffaf0', d: '#1d3a2c' }, tuna: { name: 'Thunfisch', a: '#d4354a', b: '#f58a92', c: '#fffaf0', d: '#1d3a2c' },
    egg: { name: 'Tamago', a: '#ffd049', b: '#ffeaa0', c: '#fffaf0', d: '#1d3a2c' }, blossom: { name: 'Blüte', a: '#ff7fb8', b: '#ffd3e8', c: '#fff4fa', d: '#5a1c40' },
  },
  mats: {
    // Grains: short bright strokes with a soft shadow between them.
    rice: t => { const x = t.x + (Math.floor(t.y / 2) % 2) * 2, n = L.noise(t.seed, x >> 2, t.y >> 1); return L.shade(t.P.c, (t.face === 'ny' ? 0.78 : t.face === 'py' ? 1 : 0.98 - 0.08 * (t.y / t.h)) - (x % 4 === 3 ? 0.13 : 0) - (t.y % 2 ? 0.05 : 0) + (n - 0.5) * 0.07) },
    fish: t => { const line = Math.abs(((t.x + t.y * 0.7 + Math.sin(t.y * 0.4) * 1.6) % 9) - 4) < 1; return L.shade(line ? t.P.b : t.P.a, t.face === 'ny' ? 0.76 : t.face === 'py' ? 1.06 : 0.98 - 0.12 * (t.y / t.h)) },
    nori: t => L.shade(t.P.d, 1 + (L.noise(t.seed, t.x >> 1, t.y >> 1) - 0.5) * 0.4),
    eye: () => [40, 26, 34, 255], shine: () => WHITE, cheek: t => L.mix(t.P.a, [255, 120, 150, 255], 0.6),
  },
  bones: [
    { name: 'rice', pivot: [0, 4.2, 0], rotation: [-3, 0, 3], anim: 'swayz', amp: 1.5, speed: 0.6, cubes: [
      c([-4.4, 4, -5.6], [8.8, 4, 11.2], 'rice'), c([-4.9, 4.5, -5], [9.8, 2.9, 10], 'rice'), c([-3.8, 4.5, -6.1], [7.6, 2.9, 12.2], 'rice'),
      c([-5.15, 4.2, -1.3], [0.3, 5.4, 2.6], 'nori'), c([4.85, 4.2, -1.3], [0.3, 5.4, 2.6], 'nori'), c([-5.15, 9.4, -1.3], [10.3, 0.35, 2.6], 'nori'),
      // Its face looks forward from the rice.
      c([-2.3, 5.4, 6], [0.9, 1.2, 0.25], 'eye'), c([1.4, 5.4, 6], [0.9, 1.2, 0.25], 'eye'), c([-2.3, 6.2, 6.1], [0.4, 0.4, 0.25], 'shine'), c([1.4, 6.2, 6.1], [0.4, 0.4, 0.25], 'shine'),
      c([-0.5, 5, 6], [1, 0.4, 0.25], 'eye'), c([-3.4, 5, 5.95], [0.9, 0.5, 0.25], 'cheek'), c([2.5, 5, 5.95], [0.9, 0.5, 0.25], 'cheek')] },
    { name: 'fish', parent: 'rice', pivot: [0, 8, 0], cubes: [c([-4.8, 7.8, -5.8], [9.6, 1.5, 11.6], 'fish'), c([-4, 9, -5], [8, 0.4, 10], 'fish')] },
    { name: 'front', parent: 'fish', pivot: [0, 8.8, 5.6], rotation: [24, 0, 0], anim: 'sway', amp: 4, speed: 0.9, cubes: [c([-4.5, 7.7, 5.2], [9, 1.3, 2.4], 'fish')] },
    { name: 'back', parent: 'fish', pivot: [0, 8.8, -5.6], rotation: [-34, 0, 0], anim: 'sway', amp: 6, speed: 0.8, cubes: [c([-4.5, 7.7, -9.2], [9, 1.3, 4], 'fish'), c([-3.4, 7.8, -10.6], [6.8, 1.1, 1.6], 'fish')] },
  ],
}

// ---------------------------------------------------------------- octopus: floats beside you, eight arms that never agree

const arms = Array.from({ length: 8 }, (_, i) => {
  const a = (i + 0.5) * Math.PI / 4, x = Math.sin(a) * 2.4, z = Math.cos(a) * 2.4
  return [
    { name: `arm${i}`, parent: 'body', pivot: [x, -1.6, z], rotation: [-Math.cos(a) * 26, 0, Math.sin(a) * 26], anim: i % 2 ? 'sway' : 'swayz', amp: 9, speed: 0.8 + i * 0.06, cubes: [c([x - 0.75, -4, z - 0.75], [1.5, 2.6, 1.5], 'arm')] },
    { name: `tip${i}`, parent: `arm${i}`, pivot: [x, -4, z], rotation: [Math.cos(a) * 48, 0, -Math.sin(a) * 48], anim: i % 2 ? 'swayz' : 'sway', amp: 14, speed: 1 + i * 0.05, cubes: [c([x - 0.5, -6, z - 0.5], [1, 2.2, 1], 'arm')] },
  ]
}).flat()
const octopus = {
  id: 'pet_octopus', name: 'Oktopus', slot: 'pet', anchor: 'pet', density: 2, crisp: true,
  palettes: {
    default: { name: 'Pink', a: '#ff7ab2', b: '#ffc4dc', c: '#ff4f94', e: '#2a1626' }, blue: { name: 'Blau', a: '#5aa8ff', b: '#c2e2ff', c: '#2f78e0', e: '#14203a' }, red: { name: 'Rot', a: '#f0573f', b: '#ffc0a0', c: '#c2331f', e: '#2a1212' },
    violet: { name: 'Violett', a: '#a583f5', b: '#e2d4ff', c: '#7a55d8', e: '#1e1636' }, mint: { name: 'Minze', a: '#63d6ae', b: '#cdf8e4', c: '#35a884', e: '#12302a' },
  },
  mats: {
    skin: t => (t.face !== 'pz' && t.face !== 'ny' && L.noise(t.seed, t.x >> 1, t.y >> 1) > 0.84 ? L.shade(t.P.c, 1) : L.shade(t.P.a, t.face === 'py' ? 1.12 : t.face === 'ny' ? 0.72 : t.y < 2 ? 1.05 : t.y > t.h - 3 ? 0.86 : 0.97)),
    // Pale underneath, where the suckers are.
    arm: t => (t.face === 'ny' ? L.shade(t.P.b, 0.9) : L.shade(t.P.a, 1.02 - 0.16 * (t.y / t.h))),
    face: t => { const rows = ['..........', '.WE....WE.', '.EE....EE.', '.EE....EE.', 'k...EE...k', '..........'], ch = t.face === 'pz' ? rows[t.y]?.[t.x] : '.'; return ch === 'W' ? WHITE : ch === 'E' ? t.P.e : ch === 'k' ? L.shade(t.P.c, 1.05) : L.shade(t.P.a, t.face === 'ny' ? 0.72 : 1) },
  },
  bones: [
    { name: 'body', pivot: [0, 0, 0], anim: 'bob', amp: 0.8, speed: 0.9, cubes: [c([-3, -2, -3], [6, 3, 6], 'skin'), c([-2.5, -2, 3], [5, 3, 0.5], 'face')] },
    { name: 'head', parent: 'body', pivot: [0, 1, 0], rotation: [-3, 0, 0], anim: 'swayz', amp: 1.5, speed: 0.7, cubes: [c([-3, 1, -3], [6, 3.5, 6], 'skin'), c([-2.5, 4.5, -2.5], [5, 1, 5], 'skin'), c([-2, 5.5, -2], [4, 0.5, 4], 'skin')] },
    ...arms,
  ],
}

module.exports = [boombox, sushi, octopus]
