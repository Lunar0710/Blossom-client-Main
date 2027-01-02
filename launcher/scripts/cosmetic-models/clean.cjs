'use strict'
/** The clean set: slim, one colour and one bright edge, made to go with armour and not to cover it. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
// a: the body, b: its edge, c: the glowing parts
const palettes = {
  default: { name: 'Schwarz', a: '#17171c', b: '#4b4b58', c: '#f4f4f8' },
  white: { name: 'Weiß', a: '#e9e9ef', b: '#ffffff', c: '#ffffff' },
  red: { name: 'Rot', a: '#8d1220', b: '#e8404f', c: '#ff5a66' },
  pink: { name: 'Pink', a: '#e0418f', b: '#ff9fd0', c: '#ff7cc0' },
  ice: { name: 'Eisblau', a: '#2f6fb8', b: '#9fdcff', c: '#a8e6ff' },
  violet: { name: 'Lila', a: '#4a2390', b: '#a77bff', c: '#b794ff' },
}

/** One colour, a touch darker towards the bottom, the topmost line in the edge colour. No grain. */
const solid = t => {
  if (t.face === 'py') return L.shade(t.P.b, 0.92)
  if (t.face === 'ny') return L.shade(t.P.a, 0.72)
  if (t.y === 0) return t.P.b
  return L.shade(t.P.a, 1.1 - (t.y / t.h) * 0.26)
}
const matte = t => L.shade(t.P.a, t.face === 'py' ? 1.2 : t.face === 'ny' ? 0.72 : 1.08 - (t.y / t.h) * 0.2)
const shine = t => (t.y === 0 ? L.shade(t.P.c, 1.1) : t.P.c)
const mats = { solid, matte, shine }

// ---------------------------------------------------------------- wings

/** Each blade: root, angle, length, width. Straight on top, stepping up to a point below. */
const BLADES = [
  [[1.2, 1.2], 58, 11.5, 2.3], [[2.2, 1.5], 38, 14, 2.7], [[2.4, 0.9], 17, 13.4, 2.6], [[2, 0.1], -5, 11, 2.4], [[1.4, -0.6], -28, 8, 2],
]
const TAPER = [[0, 0.16, 0.62], [0.16, 0.56, 1], [0.56, 0.74, 0.8], [0.74, 0.87, 0.56], [0.87, 0.95, 0.34], [0.95, 1, 0.16]]
const wings = {
  id: 'clean_wings', name: 'Klingenflügel', slot: 'wings', anchor: 'wing', density: 3, palettes, mats,
  bones: [
    { name: 'arm', pivot: [0, 0, 0], cubes: [c([-0.7, -0.6, -0.7], [3.4, 2, 1.4], 'solid'), c([2, 0.2, -0.55], [1.2, 1.3, 1.1], 'solid')] },
    ...BLADES.map(([p, angle, len, width], i) => ({
      name: `blade${i}`, parent: 'arm', pivot: [p[0], p[1], 0], rotation: [0, 4 + i * 2.5, angle], anim: 'swayz', amp: 1, speed: 0.5 + i * 0.06,
      cubes: TAPER.map(([u0, u1, w]) => c([p[0] + u0 * len, p[1] + width / 2 - width * w, (i - 2) * -0.32 - 0.25], [(u1 - u0) * len, width * w, 0.5], 'solid')),
    })),
  ],
}

// ---------------------------------------------------------------- head

/** An open ring of light, slightly tilted, that turns slowly. */
const halo = {
  id: 'clean_halo', name: 'Offener Ring', slot: 'hat', anchor: 'head', density: D, palettes, mats,
  bones: [
    { name: 'tilt', pivot: [0, 6.4, 0], rotation: [-9, 0, 5], anim: 'bob', amp: 0.25, speed: 0.6, cubes: [] },
    { name: 'ring', parent: 'tilt', pivot: [0, 6.4, 0], anim: 'spin', speed: 0.7, cubes: [] },
    ...Array.from({ length: 24 }, (_, i) => i).filter(i => i % 12 > 1).map(i => ({
      name: `s${i}`, parent: 'ring', pivot: [0, 6.4, 0], rotation: [0, i * 15, 0], cubes: [c([-0.62, 6.25, 4.5], [1.24, 0.3, 0.3], 'shine', { glow: true })],
    })),
  ],
}
const horns = {
  id: 'clean_horns', name: 'Kleine Hörner', slot: 'hat', anchor: 'head', density: D, palettes, mats,
  bones: [-1, 1].flatMap(s => [
    { name: `base${s}`, pivot: [s * 2.7, 3.7, 2.9], rotation: [-14, 0, s * -20], cubes: [c([s * 2.7 - 0.75, 3.6, 2.15], [1.5, 1.3, 1.5], 'solid')] },
    { name: `mid${s}`, parent: `base${s}`, pivot: [s * 2.7, 4.8, 2.9], rotation: [-16, 0, s * 13], cubes: [c([s * 2.7 - 0.55, 4.7, 2.35], [1.1, 1.3, 1.1], 'solid')] },
    { name: `tip${s}`, parent: `mid${s}`, pivot: [s * 2.7, 5.9, 2.9], rotation: [-14, 0, s * 15], cubes: [c([s * 2.7 - 0.34, 5.8, 2.56], [0.68, 1.1, 0.68], 'solid'), c([s * 2.7 - 0.17, 6.8, 2.73], [0.34, 0.6, 0.34], 'solid')] },
  ]),
}
const tail = (s, tilt) => [
  { name: `t${s}`, parent: 'band', pivot: [s * 0.5, 2, -4.9], rotation: [tilt, 0, s * 13], anim: 'sway', amp: 7, speed: 0.8, cubes: [c([s * 0.5 - 0.6, -2, -5.05], [1.2, 4, 0.3], 'matte')] },
  { name: `u${s}`, parent: `t${s}`, pivot: [s * 0.5, -2, -4.9], rotation: [tilt * 0.6, 0, s * 4], anim: 'sway', amp: 10, speed: 0.8, cubes: [
    c([s * 0.5 - 0.6, -5, -5.05], [1.2, 3, 0.3], 'matte'), c([s * 0.5 - (s > 0 ? 0.6 : 0), -6, -5.05], [0.6, 1, 0.3], 'matte')] },
]
const band = {
  id: 'clean_band', name: 'Kampfband', slot: 'bandana', anchor: 'head', density: D, palettes, mats,
  bones: [
    { name: 'band', pivot: [0, 2, 0], cubes: [
      c([-4.35, 1.3, 4], [8.7, 1.5, 0.35], 'solid'), c([-4.35, 1.3, -4.35], [8.7, 1.5, 0.35], 'solid'),
      c([-4.35, 1.3, -4], [0.35, 1.5, 8], 'solid'), c([4, 1.3, -4], [0.35, 1.5, 8], 'solid'),
      c([-0.8, 1.2, -5.1], [1.6, 1.6, 0.8], 'matte'),
    ] },
    ...tail(-1, 16), ...tail(1, 24),
  ],
}
const mask = {
  id: 'clean_mask', name: 'Slim-Maske', slot: 'mask', anchor: 'head', density: D, palettes, mats,
  bones: [{ name: 'mask', pivot: [0, -2, 4], cubes: [
    c([-4.3, -4.25, 4], [8.6, 3.05, 0.35], 'solid'), c([-2.4, -3.9, 4.35], [4.8, 2.3, 0.4], 'solid'), c([-1, -1.7, 4.35], [2, 0.9, 0.55], 'solid'),
    ...[-1, 1].flatMap(s => [c([s > 0 ? 4 : -4.35, -4.25, 0.6], [0.35, 3.05, 3.4], 'solid'), c([s > 0 ? 4 : -4.3, -2.6, -4], [0.3, 0.7, 4.6], 'matte')]),
    c([-4.3, -2.6, -4.3], [8.6, 0.7, 0.3], 'matte'),
  ] }],
}

// ---------------------------------------------------------------- back

const sword = (s, z) => ({
  name: `sword${s}`, pivot: [0, -5.4, z], rotation: [0, 0, s * 42], cubes: [
    c([-0.55, -13.4, z - 0.2], [1.1, 11.6, 0.4], 'solid'), c([s > 0 ? 0.3 : -0.55, -13.2, z - 0.24], [0.25, 11.2, 0.48], 'shine', { glow: true }),
    c([-0.3, -14.4, z - 0.15], [0.6, 1, 0.3], 'solid'),
    c([-1.6, -1.9, z - 0.4], [3.2, 0.55, 0.8], 'solid'), c([-0.38, -1.4, z - 0.38], [0.76, 3.1, 0.76], 'matte'), c([-0.55, 1.6, z - 0.5], [1.1, 0.7, 1], 'solid'),
  ],
})
const blades = {
  id: 'clean_blades', name: 'Zwillingsklingen', slot: 'backpack', anchor: 'body', density: D, palettes, mats,
  bones: [sword(-1, -2.6), sword(1, -3.2)],
}

// ---------------------------------------------------------------- second row

/** Wings of loose shards that hang in the air beside each other, a line of light in each. */
const SHARDS = [[3.4, 5.6, 52, 6.5, 1.5], [6.2, 3.4, 34, 8.5, 1.9], [6.8, 0.2, 14, 9, 2], [5.6, -2.8, -8, 7.5, 1.7], [3.8, -5, -32, 5.5, 1.4]]
const shards = {
  id: 'clean_shards', name: 'Schwebeklingen', slot: 'wings', anchor: 'wing', density: 3, palettes, mats,
  bones: SHARDS.flatMap(([x, y, angle, len, w], i) => [
    { name: `float${i}`, pivot: [x, y, 0], anim: 'bob', amp: 0.35, speed: 0.5 + i * 0.09, cubes: [] },
    { name: `shard${i}`, parent: `float${i}`, pivot: [x, y, 0], rotation: [0, 6 + i * 2, angle], anim: 'swayz', amp: 1.5, speed: 0.45 + i * 0.05, cubes: [
      ...[[0, 0.12, 0.4], [0.12, 0.6, 1], [0.6, 0.78, 0.72], [0.78, 0.91, 0.44], [0.91, 1, 0.2]].map(([a, b, k]) => c([x + a * len, y - (w * k) / 2, -0.25], [(b - a) * len, w * k, 0.5], 'solid')),
      c([x + len * 0.16, y - 0.14, -0.31], [len * 0.52, 0.28, 0.62], 'shine', { glow: true }),
    ] },
  ]),
}

/** A thin crown: a flat hoop with narrow spikes, the front one the tallest. */
const SPIKES = [[0, 3], [1, 2], [2, 1.4], [3, 2], [4, 1.4], [5, 2], [6, 2.4], [7, 2], [8, 1.4], [9, 2], [10, 1.4], [11, 2]]
const crown = {
  id: 'clean_crown', name: 'Zackenkrone', slot: 'hat', anchor: 'head', density: D, palettes, mats,
  bones: [
    { name: 'hoop', pivot: [0, 4, 0], rotation: [-6, 0, 0], cubes: [] },
    ...SPIKES.map(([i, h]) => ({ name: `k${i}`, parent: 'hoop', pivot: [0, 4, 0], rotation: [0, i * 30, 0], cubes: [
      c([-1.24, 4.1, 4.2], [2.48, 0.9, 0.35], 'solid'), c([-0.5, 5, 4.24], [1, h * 0.55, 0.27], 'solid'), c([-0.25, 5 + h * 0.55, 4.26], [0.5, h * 0.45, 0.23], 'solid'),
    ] })),
    { name: 'gem', parent: 'hoop', pivot: [0, 4.55, 4.6], rotation: [0, 0, 45], cubes: [c([-0.32, 4.23, 4.45], [0.64, 0.64, 0.3], 'shine', { glow: true })] },
  ],
}

/** Three small shards that circle above the head. */
const orbit = {
  id: 'clean_orbit', name: 'Kreisende Splitter', slot: 'hat', anchor: 'head', density: D, palettes, mats,
  bones: [
    { name: 'turn', pivot: [0, 7, 0], anim: 'spin', speed: 0.9, cubes: [] },
    ...[0, 1, 2].flatMap(i => [
      { name: `way${i}`, parent: 'turn', pivot: [0, 7, 0], rotation: [0, i * 120, 0], cubes: [] },
      { name: `bit${i}`, parent: `way${i}`, pivot: [0, 7, 5.6], rotation: [0, 0, 14], anim: 'bob', amp: 0.5, speed: 0.8 + i * 0.15, cubes: [
        c([-0.55, 6.2, 5.25], [1.1, 1.6, 0.7], 'solid'), c([-0.32, 7.8, 5.35], [0.64, 0.8, 0.5], 'solid'), c([-0.32, 5.2, 5.35], [0.64, 1, 0.5], 'solid'),
        c([-0.14, 5.9, 5.18], [0.28, 2.2, 0.84], 'shine', { glow: true }),
      ] },
    ]),
  ],
}

/** A flat quiver worn low and aslant, three arrows in it. */
const quiver = {
  id: 'clean_quiver', name: 'Schmaler Köcher', slot: 'backpack', anchor: 'body', density: D, palettes, mats,
  bones: [
    { name: 'case', pivot: [0, -6, -3], rotation: [0, 0, -32], cubes: [
      c([-1.5, -11, -3.7], [3, 9, 1.5], 'matte'), c([-1.7, -2.6, -3.85], [3.4, 0.8, 1.8], 'solid'), c([-1.7, -11.4, -3.85], [3.4, 0.8, 1.8], 'solid'),
      c([-0.2, -10.2, -3.78], [0.4, 7, 0.2], 'shine', { glow: true }),
    ] },
    ...[-1, 0, 1].map(i => ({ name: `arrow${i}`, parent: 'case', pivot: [i * 0.9, -2, -3], rotation: [0, 0, i * -4], cubes: [
      c([i * 0.9 - 0.14, -2, -3.1], [0.28, 3 + (i === 0 ? 0.7 : 0), 0.28], 'matte'),
      c([i * 0.9 - 0.5, 0.2 + (i === 0 ? 0.7 : 0), -3.05], [1, 1.5, 0.18], 'shine'),
    ] })),
  ],
}

module.exports = [wings, halo, horns, band, mask, blades, shards, crown, orbit, quiver]
