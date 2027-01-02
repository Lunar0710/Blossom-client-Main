'use strict'
/** The dress-up set: long two-coloured hair, choker and earrings, a school bag with charms, a sewing machine. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const palettes = {
  default: { name: 'Blond & Pink', a: '#f6d58c', b: '#ff7fae', c: '#1d1a20', d: '#e9c25a' },
  black: { name: 'Schwarz & Lila', a: '#2f2a38', b: '#a566f0', c: '#15131a', d: '#d5d9e2' },
  white: { name: 'Weiß & Blau', a: '#eef0f7', b: '#7db8ff', c: '#23283a', d: '#d5d9e2' },
  rose: { name: 'Rosa & Weinrot', a: '#ffb3d1', b: '#a3214f', c: '#2a1420', d: '#e9c25a' },
}

// ---------------------------------------------------------------- hair

/** Where the second colour starts and has taken over, in pixels on the head. */
const FROM = -4.5, FULL = -9.5
/**
 * A lock of hair whose faces know how high they hang: fine strands, a band of light over the crown, the second
 * colour towards the tips. `fringe` cuts the lower edge into points of that many pixels.
 */
const strands = (y1, height, fringe = 0, points = 2.2) => t => {
  if (t.face === 'ny' && fringe) return null
  const side = t.face !== 'py' && t.face !== 'ny', y = t.face === 'py' ? y1 : t.face === 'ny' ? y1 - height : y1 - (t.y + 0.5) / D
  if (side && fringe) {
    const x = (t.x + 0.5) / D, u = (x / points + 0.2) % 1, tip = Math.abs(u - 0.62) / 0.62 // points lean to one side
    if ((t.h - t.y - 0.5) / D < fringe * tip ** 1.8) return null
  }
  // Broad clumps, each lit in the middle and dark where it meets the next, swinging a little on the way down.
  const bend = side ? Math.sin(y * 0.42 + t.seed) * 1.1 : 0, X = t.x + 0.5 + bend + 40, clump = 6.5
  const i = Math.floor(X / clump), u = X / clump - i, n = L.noise(t.seed, i, 7)
  const k = Math.max(0, Math.min(1, (FROM - y + (n - 0.5) * 2 + (u - 0.5) * 0.8) / (FROM - FULL)))
  let h = L.shade(L.mix(t.P.a, t.P.b, k * k * (3 - 2 * k)), 0.86 + Math.sin(u * Math.PI) * 0.2 + (n - 0.5) * 0.06)
  const ring = Math.abs(y - 3 - Math.sin(u * Math.PI) * 0.35)
  if (side && ring < 0.5) h = L.shade(h, 1.26 - ring * 0.5)
  return t.face === 'py' ? L.shade(h, 1.06) : h
}
const hairMats = {}
/** A cube of hair; its material is made to its height. */
const lock = (from, size, fringe = 0, points) => {
  const key = `h${Math.round((from[1] + size[1]) * 100)}_${Math.round(size[1] * 100)}_${fringe}_${points ?? 0}`
  hairMats[key] = strands(from[1] + size[1], size[1], fringe, points)
  return c(from, size, key)
}
const hair = {
  id: 'dressup_hair', name: 'Lange Haare', slot: 'hat', anchor: 'head', density: D, palettes, mats: hairMats,
  bones: [
    { name: 'cap', pivot: [0, 4, 0], cubes: [
      lock([-4.8, 2.6, -4.8], [9.6, 2.1, 9.6]), lock([-4.45, 4.7, -4.45], [8.9, 0.45, 8.9]), lock([-3.7, 5.15, -3.7], [7.4, 0.4, 7.4]),
      lock([-4.95, -4, -5], [9.9, 8.3, 1.6]), // the back of the head
      lock([-5.05, -4.4, -4.2], [0.6, 8.4, 6.4], 1.8, 2.1), lock([4.45, -4.4, -4.2], [0.6, 8.4, 6.4], 1.8, 2.1),
      lock([-5.3, -3, -5], [0.5, 6.4, 4.4], 1.6, 1.5), lock([4.8, -3, -5], [0.5, 6.4, 4.4], 1.6, 1.5),
      // The fringe: parted to the wearer's left, three layers of points.
      lock([-4.9, 0.5, 4.5], [6.6, 4, 0.5], 2.2, 2.2), lock([1.2, 0.8, 4.55], [3.7, 3.7, 0.5], 2, 1.85),
      lock([-4.4, 1.7, 4.95], [5.2, 2.8, 0.4], 1.9, 1.75), lock([1.7, 2, 4.95], [2.9, 2.5, 0.4], 1.6, 1.45),
    ] },
    // In front of the ears, falling over the shoulders.
    ...[-1, 1].flatMap(s => [
      { name: `front${s}`, parent: 'cap', pivot: [s * 4.6, 2.6, 3.4], anim: 'swayz', amp: 1.6, speed: 0.7, cubes: [lock([s * 4.65 - 0.65, -5.6, 2.5], [1.3, 9, 2.1])] },
      { name: `frontlow${s}`, parent: `front${s}`, pivot: [s * 4.5, -5.6, 3.4], anim: 'sway', amp: 4, speed: 0.8, cubes: [lock([s * 4.55 - 0.55, -10.6, 2.65], [1.1, 5, 1.7], 1.6, 1.1)] },
    ]),
    // The back in five locks of different length, each in two parts so it swings.
    ...[[-4, -11.6, 1], [-2, -13, 0.85], [0, -13.8, 0.95], [2, -12.8, 0.8], [4, -11.8, 1.05]].flatMap(([x, end, speed], i) => {
      const z = -5.4 - (i % 2) * 0.35
      return [
        { name: `back${i}`, parent: 'cap', pivot: [x, -2, -4.6], rotation: [0, 0, x * 0.7], anim: 'sway', amp: 3, speed, cubes: [lock([x - 1.15, -8, z], [2.3, 7, 1.5])] },
        { name: `backlow${i}`, parent: `back${i}`, pivot: [x, -8, -4.6], anim: 'sway', amp: 5, speed, cubes: [lock([x - 1.05, end, z + 0.12], [2.1, -8 - end, 1.25], 2, 1.05)] },
      ]
    }),
  ],
}

// ---------------------------------------------------------------- choker, earrings, hair clips

const choker = {
  id: 'dressup_choker', name: 'Choker & Ohrringe', slot: 'bandana', anchor: 'head', density: D, palettes,
  mats: { band: L.satin('c'), metal: L.metal('d'), stone: L.bright(L.gem('b')), clip: L.plastic('b') },
  bones: [
    { name: 'choker', pivot: [0, -4.4, 0], cubes: [
      c([-3.2, -4.85, -3.1], [6.4, 0.9, 6.2], 'band'), c([-0.45, -5.1, 3.05], [0.9, 0.35, 0.3], 'metal'),
    ] },
    { name: 'pendant', parent: 'choker', pivot: [0, -5, 3.2], anim: 'swayz', amp: 8, cubes: [
      c([-0.55, -6.2, 3.05], [1.1, 1.1, 0.35], 'metal'), c([-0.3, -5.95, 3.3], [0.6, 0.6, 0.2], 'stone', { glow: true }),
    ] },
    ...[-1, 1].flatMap(s => [
      { name: `studs${s}`, pivot: [s * 5, -0.6, 0.2], cubes: [
        c([s * 5.1 - 0.15, 0.35, -0.25], [0.3, 0.45, 0.45], 'metal'), c([s * 5.1 - 0.15, -0.35, 0], [0.3, 0.45, 0.45], 'metal'), c([s * 5.1 - 0.15, -1.1, 0.2], [0.3, 0.5, 0.5], 'metal'),
      ] },
      { name: `drop${s}`, parent: `studs${s}`, pivot: [s * 5.1, -1.1, 0.45], anim: 'sway', amp: 12, cubes: [
        c([s * 5.1 - 0.08, -2.2, 0.37], [0.16, 1.2, 0.16], 'metal'), c([s * 5.1 - 0.25, -2.8, 0.2], [0.5, 0.65, 0.5], 'stone', { glow: true }),
      ] },
    ]),
    // Two crossed clips over the fringe.
    ...[28, -32].map((turn, i) => ({ name: `clip${i}`, pivot: [3.3, 2.6, 5.4], rotation: [0, 0, turn], cubes: [c([2.2, 2.4, 5.3], [2.2, 0.42, 0.25], 'clip')] })),
  ],
}

// ---------------------------------------------------------------- back

const bag = {
  id: 'dressup_bag', name: 'Schultasche', slot: 'backpack', anchor: 'body', density: D,
  palettes: { default: { ...palettes.default, name: 'Dunkelblau & Pink', a: '#2b3556' }, black: { ...palettes.black, name: 'Schwarz & Lila' }, white: { ...palettes.white, name: 'Weiß & Blau', a: '#dfe4f0' }, rose: { ...palettes.rose, name: 'Rosa & Weinrot', a: '#f092b6' } },
  mats: {
    body: L.leather('a', 'd'), flap: L.leather('a'), strap: L.leather('c'), metal: L.metal('d'), bow: L.satin('b'), fluff: L.fur('b'), plush: L.felt('b'), dark: L.plain('c'), pin: L.plastic('b'), white: () => L.hex('#fff4f8'),
  },
  bones: [
    { name: 'bag', pivot: [0, -1, -2], rotation: [0, 0, -5], anim: 'bounce', amp: 0.5, cubes: [
      c([-4.2, -9.4, -5.2], [8.4, 6.6, 2.7], 'body'), c([-4.35, -6, -5.45], [8.7, 3.4, 3.1], 'flap'), c([-4.4, -6.2, -5.5], [8.8, 0.3, 3.2], 'strap'),
      c([-2.9, -7.3, -5.65], [0.8, 4.6, 0.3], 'strap'), c([2.1, -7.3, -5.65], [0.8, 4.6, 0.3], 'strap'),
      c([-3, -7.5, -5.8], [1, 0.8, 0.3], 'metal'), c([2, -7.5, -5.8], [1, 0.8, 0.3], 'metal'),
      c([-1.7, -2.6, -4.2], [0.5, 1.3, 0.7], 'strap'), c([1.2, -2.6, -4.2], [0.5, 1.3, 0.7], 'strap'), c([-1.7, -1.4, -4.2], [3.4, 0.5, 0.7], 'strap'),
      c([-0.9, -5, -5.75], [1.2, 1.2, 0.3], 'pin'), c([-0.6, -4.7, -5.85], [0.6, 0.6, 0.2], 'white'), c([0.7, -5.5, -5.75], [0.9, 0.9, 0.3], 'metal'),
    ] },
    { name: 'strap', pivot: [0, 0, 0], cubes: [
      c([-3.4, -11, 2], [1, 11, 0.3], 'strap'), c([2.4, -11, 2], [1, 11, 0.3], 'strap'), c([-3.4, -0.05, -2.4], [1, 0.3, 4.7], 'strap'), c([2.4, -0.05, -2.4], [1, 0.3, 4.7], 'strap'),
    ] },
    { name: 'bow', parent: 'bag', pivot: [3.3, -3.2, -5.8], rotation: [0, 0, 14], cubes: [
      c([1.5, -4, -6.1], [1.6, 1.7, 0.6], 'bow'), c([3.5, -4, -6.1], [1.6, 1.7, 0.6], 'bow'), c([3, -3.6, -6.25], [0.6, 0.9, 0.8], 'dark'),
      c([2.5, -5.4, -5.95], [0.6, 1.8, 0.3], 'bow'), c([3.5, -5.4, -5.95], [0.6, 1.8, 0.3], 'bow'),
    ] },
    // Charms on the side: a pompom and a small plush bunny.
    { name: 'pompom', parent: 'bag', pivot: [-4.6, -5.6, -4.6], anim: 'swayz', amp: 9, cubes: [c([-4.7, -7.4, -4.7], [0.2, 1.8, 0.2], 'metal'), c([-5.5, -9, -5.5], [1.8, 1.8, 1.8], 'fluff'), c([-5.3, -9.2, -5.3], [1.4, 2.2, 1.4], 'fluff')] },
    { name: 'plush', parent: 'bag', pivot: [-2, -7.2, -5.9], anim: 'swayz', amp: 12, speed: 1.2, cubes: [
      c([-1.35, -8.3, -6.3], [0.15, 1, 0.15], 'metal'), c([-2, -9.8, -6.8], [1.6, 1.4, 1.2], 'white'), c([-1.85, -11.4, -6.7], [1.3, 1.6, 1], 'plush'),
      c([-1.9, -8.5, -6.4], [0.45, 1.4, 0.35], 'white'), c([-0.95, -8.5, -6.4], [0.45, 1.4, 0.35], 'white'),
      c([-1.75, -9.2, -6.9], [0.25, 0.35, 0.15], 'dark'), c([-0.9, -9.2, -6.9], [0.25, 0.35, 0.15], 'dark'),
    ] },
  ],
}

/** Cloth on its way through the machine: small dots, a stitched seam down the middle. */
const cloth = t => {
  const mid = Math.abs(t.x + 0.5 - t.w / 2)
  if ((t.face === 'pz' || t.face === 'nz') && mid < 0.6) return t.y % 4 < 2 ? t.P.d : L.shade(t.P.b, 0.8)
  return (t.x + (Math.floor(t.y / 4) % 2) * 3) % 6 < 2 && t.y % 4 < 2 ? L.hex('#fff4f8') : L.satin('b')(t)
}
const machine = {
  id: 'dressup_sewing', name: 'Nähmaschine', slot: 'backpack', anchor: 'body', density: D,
  palettes: { default: { ...palettes.default, name: 'Creme & Pink', a: '#fff1e2' }, black: { ...palettes.black, name: 'Schwarz & Lila' }, white: { ...palettes.white, name: 'Weiß & Blau' }, rose: { ...palettes.rose, name: 'Rosa & Weinrot' } },
  mats: { shell: L.plastic('a'), trim: L.plastic('b'), metal: L.metal('d'), dark: L.leather('c'), wood: L.wood('d'), cloth, thread: L.stripes('b', 'd', 2, 'y', 1), needle: () => L.hex('#dfe4ee'), lamp: () => L.hex('#fff2b8') },
  bones: [
    { name: 'base', pivot: [0, -9, -2], anim: 'bounce', amp: 0.4, cubes: [
      c([-4.8, -10.4, -6.6], [9.6, 1.2, 4.4], 'wood'), c([-4.4, -9.2, -6.2], [8.8, 1.3, 3.6], 'shell'), c([-4.45, -8.7, -6.25], [8.9, 0.35, 3.7], 'trim'),
      c([2, -8, -5.8], [2.2, 5.4, 2.8], 'shell'), c([-4.2, -4.4, -5.8], [8.4, 2.3, 2.8], 'shell'), c([-4.2, -5.6, -5.6], [1.9, 1.3, 2.4], 'shell'), c([-4.25, -3.5, -5.85], [8.5, 0.4, 2.9], 'trim'),
      c([-3.4, -7.4, -4.5], [0.25, 1.9, 0.25], 'needle'), c([-3.75, -7.8, -4.9], [0.95, 0.25, 1], 'metal'), c([-2.6, -5.75, -5], [0.6, 0.2, 0.8], 'lamp', { glow: true }),
      c([2.5, -6.9, -6], [1.2, 1.2, 0.3], 'metal'), c([0.3, -4, -6], [0.8, 0.8, 0.3], 'metal'), c([-1.1, -4, -6], [0.8, 0.8, 0.3], 'metal'),
      c([-3.6, -11, -2.35], [0.9, 11, 0.3], 'dark'), c([2.7, -11, -2.35], [0.9, 11, 0.3], 'dark'),
    ] },
    { name: 'wheel', parent: 'base', pivot: [4.6, -3.3, -4.4], cubes: [c([4.2, -4.5, -5.6], [0.7, 2.4, 2.4], 'metal'), c([4.15, -4.1, -6], [0.6, 1.6, 3.2], 'trim'), c([4.15, -4.9, -5.2], [0.6, 3.2, 1.6], 'trim')] },
    ...[[-1.6, 0], [1.4, 1]].map(([x, i]) => ({ name: `spool${i}`, parent: 'base', pivot: [x, -2, -4.4], anim: 'spin', speed: 5 + i * 2, cubes: [
      c([x - 0.7, -2.1, -5.1], [1.4, 0.25, 1.4], 'wood'), c([x - 0.55, -1.85, -4.95], [1.1, 1.4, 1.1], 'thread'), c([x - 0.7, -0.45, -5.1], [1.4, 0.25, 1.4], 'wood'),
    ] })),
    { name: 'cloth', parent: 'base', pivot: [-2.4, -7.7, -6.2], cubes: [c([-4.3, -7.95, -6.7], [3.9, 0.2, 3.6], 'cloth')] },
    { name: 'fall', parent: 'cloth', pivot: [-2.4, -7.9, -6.6], rotation: [6, 0, 0], anim: 'sway', amp: 5, cubes: [c([-4.3, -12, -6.8], [3.9, 4.2, 0.2], 'cloth')] },
    { name: 'end', parent: 'fall', pivot: [-2.4, -12, -6.7], anim: 'sway', amp: 9, cubes: [c([-4.3, -15, -6.8], [3.9, 3, 0.2], 'cloth')] },
  ],
}

module.exports = [hair, choker, bag, machine]
