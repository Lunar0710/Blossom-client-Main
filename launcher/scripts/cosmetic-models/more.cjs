'use strict'
/** The second set of model cosmetics (2.0 beta 11): hats, masks and things for the back. Same rules as defs.cjs. */
const L = require('./lib.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })
const glow = { glow: true }
const flip = q => ({ ...q, from: [-q.from[0] - q.size[0], q.from[1], q.from[2]] })
const both = (...a) => { const q = c(...a); return [q, flip(q)] }
/** Bones on both sides; a parent inside the group gets the same ending. */
const pair = bones => {
  const own = new Set(bones.map(b => b.name))
  const side = (b, e, m) => ({ ...b, name: b.name + e, ...(b.parent ? { parent: own.has(b.parent) ? b.parent + e : b.parent } : {}),
    ...(m ? { pivot: [-b.pivot[0], b.pivot[1], b.pivot[2]], cubes: b.cubes.map(flip), ...(b.amp ? { amp: -b.amp } : {}),
      ...(b.rotation ? { rotation: [b.rotation[0], -b.rotation[1], -b.rotation[2]] } : {}) } : {}) })
  return [...bones.map(b => side(b, '_r', false)), ...bones.map(b => side(b, '_l', true))]
}
const candy = t => L.shade(t.P[(t.x + t.y) % 6 < 3 ? 'a' : 'b'], t.face === 'ny' ? 0.82 : 1)

/** A small lamp: its colour, one bright spot. */
const bulb = role => t => (t.x === 0 && t.y === 0 && t.face !== 'ny' ? L.mix(t.P[role], [255, 255, 255, 255], 0.65) : t.P[role])
/** Soft cloth with small stars, no dark rims, so stacked parts read as one piece. */
const starCloth = (a, b) => t => {
  const gx = Math.floor(t.x / 6), gy = Math.floor(t.y / 6), ox = 1 + Math.floor(L.noise(t.seed, gx, gy) * 4), oy = 1 + Math.floor(L.noise(t.seed + 1, gx, gy) * 4)
  const dx = Math.abs(t.x % 6 - ox), dy = Math.abs(t.y % 6 - oy)
  if (L.noise(t.seed + 2, gx, gy) > 0.45 && dx + dy <= 1 && t.w > 5 && t.h > 4) return t.P[b]
  return L.shade(t.P[a], (t.face === 'py' ? 1.1 : t.face === 'ny' ? 0.8 : 1.04 - (t.y / t.h) * 0.12) + (L.noise(t.seed + 3, t.x, t.y) - 0.5) * 0.05)
}

// ---------------------------------------------------------------- hats

const lightAntlers = {
  id: 'light_antlers', name: 'Lichtergeweih', slot: 'hat', anchor: 'head',
  palettes: {
    default: { name: 'Bunt', a: '#7b5232', b: '#ff5a5a', c: '#ffd45a', d: '#5ad1ff', e: '#b3202c' },
    pink: { name: 'Blossom', a: '#4a3340', b: '#ff4fab', c: '#ffc2e2', d: '#ff8fcb', e: '#ff4fab' },
    ice: { name: 'Eis', a: '#dfe8f2', b: '#8fe3ff', c: '#ffffff', d: '#63b8ff', e: '#2e5b88' },
  },
  mats: { horn: L.horn('a'), band: L.satin('e'), red: bulb('b'), yellow: bulb('c'), blue: bulb('d') },
  bones: [
    { name: 'band', pivot: [0, 4, 0], cubes: [
      c([-4.8, 4.5, -0.7], [9.6, 0.6, 1.4], 'band'),
      ...both([4.6, 0.2, -0.6], [0.5, 4.5, 1.2], 'band'),
    ] },
    ...pair([
      { name: 'stem', parent: 'band', pivot: [2.4, 4.9, 0], rotation: [-6, 0, -22], cubes: [
        c([1.8, 4.9, -0.6], [1.2, 4.2, 1.2], 'horn'),
        c([2.9, 6.4, -0.35], [0.8, 0.8, 0.8], 'red', glow),
      ] },
      { name: 'low', parent: 'stem', pivot: [2.4, 6.2, 0.3], rotation: [52, 0, -10], cubes: [
        c([2, 6.2, -0.1], [0.8, 2.9, 0.8], 'horn'),
        c([1.95, 9, -0.15], [0.9, 0.9, 0.9], 'yellow', glow),
      ] },
      { name: 'outer', parent: 'stem', pivot: [2.4, 8.4, 0], rotation: [0, 0, -44], cubes: [
        c([1.95, 8.2, -0.45], [0.9, 3.8, 0.9], 'horn'),
        c([1.9, 11.9, -0.5], [1, 1, 1], 'blue', glow),
      ] },
      { name: 'inner', parent: 'stem', pivot: [2.4, 8.8, 0], rotation: [0, 0, 24], cubes: [
        c([1.95, 8.6, -0.45], [0.9, 4.6, 0.9], 'horn'),
        c([1.2, 10.4, -0.35], [0.8, 0.8, 0.8], 'yellow', glow),
        c([1.9, 13.1, -0.5], [1, 1, 1], 'red', glow),
      ] },
      { name: 'twig', parent: 'inner', pivot: [2.4, 11, 0], rotation: [0, 0, -58], cubes: [
        c([2.05, 11, -0.35], [0.7, 2.4, 0.7], 'horn'),
      ] },
    ]),
  ],
}

const nightcap = {
  id: 'nightcap', name: 'Schlafmütze', slot: 'hat', anchor: 'head',
  palettes: {
    default: { name: 'Sternennacht', a: '#33418f', b: '#ffe08a', c: '#f6f1ff' },
    pink: { name: 'Zuckerwatte', a: '#ff8fc4', b: '#ffffff', c: '#fff4fa' },
    mint: { name: 'Minze', a: '#4bb79b', b: '#fff6d6', c: '#f4fffb' },
    black: { name: 'Schwarz', a: '#24222b', b: '#ff4fab', c: '#eceaf0' },
  },
  mats: { cloth: starCloth('a', 'b'), fluff: L.fur('c') },
  bones: [
    { name: 'cap', pivot: [0, 4, 0], cubes: [
      c([-4.9, 2.3, -4.9], [9.8, 1.9, 9.8], 'fluff'),
      c([-4.4, 4.2, -4.4], [8.8, 1.7, 8.8], 'cloth'),
    ] },
    { name: 'fold_a', parent: 'cap', pivot: [0, 5.6, 0], rotation: [-4, 0, -7], cubes: [c([-3.8, 4.5, -3.8], [7.6, 3.5, 7.6], 'cloth')] },
    { name: 'fold_b', parent: 'fold_a', pivot: [0, 8.0, 0], rotation: [0, 0, -14], cubes: [c([-3.2, 6.9, -3.2], [6.4, 3.4, 6.4], 'cloth')] },
    { name: 'fold_c', parent: 'fold_b', pivot: [0, 10.3, 0], rotation: [0, 0, -24], cubes: [c([-2.6, 9.2, -2.6], [5.2, 3.4, 5.2], 'cloth')] },
    { name: 'fold_d', parent: 'fold_c', pivot: [0, 12.6, 0], rotation: [0, 0, -34], cubes: [c([-2.05, 11.5, -2.05], [4.1, 3.5, 4.1], 'cloth')] },
    { name: 'fold_e', parent: 'fold_d', pivot: [0, 15.0, 0], rotation: [0, 0, -38], anim: 'swayz', amp: 4, cubes: [c([-1.55, 13.9, -1.55], [3.1, 3.7, 3.1], 'cloth')] },
    { name: 'pom', parent: 'fold_e', pivot: [0, 17.6, 0], rotation: [0, 0, -16], anim: 'swayz', amp: 9, speed: 1.2, cubes: [
      c([-1.6, 17.4, -1.6], [3.2, 2.6, 3.2], 'fluff'), c([-1.2, 17.0, -1.2], [2.4, 3.4, 2.4], 'fluff'),
    ] },
  ],
}

const rubberDuck = {
  id: 'rubber_duck', name: 'Quietscheente', slot: 'hat', anchor: 'head',
  palettes: {
    default: { name: 'Gelb', a: '#ffd22e', b: '#ff8a1f', c: '#1b1a22' },
    pink: { name: 'Pink', a: '#ff86c3', b: '#ffd04a', c: '#1b1a22' },
    black: { name: 'Schwarz', a: '#2b2933', b: '#ff4fab', c: '#ffffff' },
    white: { name: 'Weiß', a: '#fbf8f2', b: '#ffa13d', c: '#1b1a22' },
  },
  mats: {
    duck: L.plastic('a'), beak: L.plastic('b'),
    head: L.onFace('pz', t => {
      const l = t.x === 1 || t.x === 2, r = t.x === t.w - 2 || t.x === t.w - 3
      if ((l || r) && (t.y === 2 || t.y === 3)) return t.y === 2 && (t.x === 1 || t.x === t.w - 3) ? [255, 255, 255, 255] : t.P.c
      return L.plastic('a')(t)
    }, L.plastic('a')),
  },
  bones: [
    { name: 'body', pivot: [0, 4.5, 0], anim: 'bounce', amp: 0.3, cubes: [
      c([-2.9, 4.6, -3.2], [5.8, 2.7, 6.2], 'duck'),
      c([-2.3, 4.6, 2.6], [4.6, 2.2, 1.1], 'duck'),
      c([-1.5, 6.4, -4.1], [3, 1.5, 1.6], 'duck'),
      c([-0.9, 7.6, -4.5], [1.8, 0.9, 1.2], 'duck'),
      ...both([2.8, 5.3, -2.2], [0.6, 1.6, 3.6], 'duck'),
      ...both([2.8, 6.5, -2.9], [0.55, 0.8, 1.6], 'duck'),
    ] },
    { name: 'head', parent: 'body', pivot: [0, 7.2, 1.2], anim: 'swayz', amp: 5, speed: 0.7, cubes: [
      c([-2.1, 7.1, -0.8], [4.2, 3.8, 4], 'head'),
      c([-1.2, 7.9, 3.1], [2.4, 0.7, 1.5], 'beak'),
      c([-0.9, 7.5, 3.1], [1.8, 0.45, 1], 'beak'),
      c([-0.5, 10.8, 0.4], [1, 0.7, 1.4], 'duck'),
    ] },
  ],
}

/** A gear lying flat around y, 8 teeth; its mount tips it up. */
const gear = ([x, y, z], r, mat, hub) => [
  c([x - r * 0.72, y - 0.3, z - r * 0.72], [r * 1.44, 0.6, r * 1.44], mat),
  c([x - r, y - 0.26, z - r * 0.22], [r * 2, 0.52, r * 0.44], mat),
  c([x - r * 0.22, y - 0.24, z - r], [r * 0.44, 0.48, r * 2], mat),
  c([x - r * 0.3, y - 0.45, z - r * 0.3], [r * 0.6, 0.9, r * 0.6], hub),
]
const teeth = ([x, y, z], r, mat) => [
  c([x - r, y - 0.22, z - r * 0.22], [r * 2, 0.44, r * 0.44], mat),
  c([x - r * 0.22, y - 0.2, z - r], [r * 0.44, 0.4, r * 2], mat),
]
const gearBones = (n, at, r, mat, speed) => [
  { name: `mount_${n}`, parent: 'hat', pivot: at, rotation: [90, 0, 0], cubes: [] },
  { name: `gear_${n}`, parent: `mount_${n}`, pivot: at, anim: 'spin', speed, cubes: gear(at, r, mat, 'dark') },
  { name: `teeth_${n}`, parent: `gear_${n}`, pivot: at, rotation: [0, 45, 0], cubes: teeth(at, r, mat) },
]
const gearHat = {
  id: 'gear_hat', name: 'Zahnradzylinder', slot: 'hat', anchor: 'head',
  palettes: {
    default: { name: 'Messing', a: '#4a3226', b: '#d9a441', c: '#b8663a', d: '#2a1d16', e: '#8f3b2b' },
    black: { name: 'Schwarz & Pink', a: '#24212b', b: '#ff5fb2', c: '#d8d4df', d: '#121016', e: '#5b2442' },
    navy: { name: 'Nachtblau', a: '#24345c', b: '#e3c069', c: '#9db4d6', d: '#141d36', e: '#7a2f3f' },
  },
  mats: { felt: L.felt('a'), band: L.leather('e', 'b'), brass: L.metal('b'), copper: L.metal('c'), dark: L.metal('d') },
  bones: [
    { name: 'hat', pivot: [0, 4, 0], rotation: [-3, 0, 4], cubes: [
      c([-6.2, 4.2, -6.2], [12.4, 0.7, 12.4], 'felt'),
      c([-4.4, 4.9, -4.4], [8.8, 5.6, 8.8], 'felt'),
      c([-4.8, 10.5, -4.8], [9.6, 1, 9.6], 'felt'),
      c([-4.6, 4.9, -4.6], [9.2, 1.5, 9.2], 'band'),
      // A brass pipe up the side.
      c([4.5, 5.4, -1], [0.9, 5.8, 0.9], 'brass'), c([4.3, 6.3, -1.2], [1.3, 0.6, 1.3], 'copper'), c([4.3, 11.2, -1.2], [1.3, 1.4, 1.3], 'copper'),
    ] },
    ...gearBones('a', [-1.5, 7.4, 4.9], 2.3, 'brass', 2.4),
    ...gearBones('b', [2, 9, 4.9], 1.5, 'copper', -3.7),
  ],
}

// ---------------------------------------------------------------- masks

const knightHelm = {
  id: 'knight_helm', name: 'Ritterhelm', slot: 'mask', anchor: 'head',
  palettes: {
    default: { name: 'Stahl', a: '#aeb6c2', b: '#d8a63c', c: '#b3202c', d: '#15161b' },
    black: { name: 'Schwarzer Ritter', a: '#3a3942', b: '#ff4fab', c: '#ff4fab', d: '#08080b' },
    gold: { name: 'Königlich', a: '#e0b354', b: '#f6ead0', c: '#2f4fae', d: '#1d1508' },
  },
  mats: {
    steel: L.metal('a'), trim: L.metal('b'), plume: L.hair('c'), dark: L.plain('d', { grain: 0.02, rim: 0 }),
    // Breathing holes in the lower half.
    visor: L.onFace('pz', t => (t.y > t.h * 0.55 && t.y < t.h - 1 && t.y % 2 === 0 && t.x % 3 === 1 && Math.abs(t.x + 0.5 - t.w / 2) > 1.5 ? t.P.d : L.metal('a')(t)), L.metal('a')),
  },
  bones: [
    { name: 'helm', pivot: [0, 0, 0], cubes: [
      c([-4.8, -4.2, -4.8], [9.6, 9.1, 9.6], 'steel'),
      c([-4.2, 4.9, -4.2], [8.4, 0.7, 8.4], 'steel'),
      c([-5, -4.7, -5], [10, 0.9, 10], 'trim'),
      c([-3.9, -3.5, 4.7], [7.8, 4, 1.1], 'visor'),
      c([-4.2, 1.6, 4.7], [8.4, 0.9, 1.2], 'trim'),
      c([-3.9, 0.5, 4.6], [7.8, 1.1, 0.5], 'dark'),
      c([-0.45, -3.8, 5.2], [0.9, 5.6, 0.9], 'trim'),
      ...both([4.7, 0.3, 0.6], [0.6, 1.8, 1.8], 'trim'),
    ] },
    { name: 'plume', parent: 'helm', pivot: [0, 5.6, -1], cubes: [
      c([-0.8, 5.5, -4.4], [1.6, 2.4, 6.6], 'plume'),
      c([-0.7, 7.8, -4], [1.4, 1, 4.6], 'plume'),
    ] },
    { name: 'plume_end', parent: 'plume', pivot: [0, 7.2, -4.2], rotation: [16, 0, 0], anim: 'sway', amp: 9, cubes: [
      c([-0.75, 0.6, -6.2], [1.5, 6.8, 2.2], 'plume'),
      c([-0.55, -0.9, -5.9], [1.1, 1.6, 1.5], 'plume'),
    ] },
  ],
}

const candyCane = {
  id: 'candy_cane', name: 'Zuckerstange', slot: 'mask', anchor: 'head',
  palettes: {
    default: { name: 'Rot', a: '#e02b3c', b: '#fff8f4' },
    pink: { name: 'Pink', a: '#ff4fab', b: '#fff3fa' },
    mint: { name: 'Minze', a: '#2fb58a', b: '#f2fff9' },
  },
  mats: { cane: candy },
  bones: [
    { name: 'cane', pivot: [0.8, -2.3, 4], rotation: [0, 78, -14], anim: 'swayz', amp: 3, cubes: [
      c([0.5, -2.6, 3.4], [0.7, 0.7, 5.6], 'cane'),
      c([0.5, -2.2, 8.7], [0.7, 2.7, 0.7], 'cane'),
      c([0.5, -0.2, 6.2], [0.7, 0.7, 2.8], 'cane'),
      c([0.5, -0.9, 6.2], [0.7, 0.8, 0.7], 'cane'),
    ] },
  ],
}

// ---------------------------------------------------------------- on the back

const snowboard = {
  id: 'snowboard', name: 'Snowboard', slot: 'backpack', anchor: 'body',
  palettes: {
    default: { name: 'Abendrot', a: '#ff7a59', b: '#5b2a86', c: '#ffd27a', d: '#22202a', e: '#fff6ee' },
    pink: { name: 'Blossom', a: '#1c1420', b: '#ff4fab', c: '#ffb9dc', d: '#141017', e: '#ffffff' },
    ice: { name: 'Gletscher', a: '#8fd8ff', b: '#1f4f8f', c: '#ffffff', d: '#1c2430', e: '#ffffff' },
  },
  mats: {
    // A mountain at dusk: sky running from c to a, a sun, two ridges with snow on top.
    deck: L.onFace('nz', t => {
      const u = t.x / (t.w - 1), v = t.y / (t.h - 1)
      const ridge = 0.5 + Math.abs(u - 0.35) * 0.35, near = 0.66 + Math.abs(u - 0.75) * 0.3
      if (t.x === 0 || t.x === t.w - 1) return t.P.d
      if (v > near) return v < near + 0.05 ? t.P.e : L.shade(t.P.b, 0.8)
      if (v > ridge) return v < ridge + 0.05 ? t.P.e : t.P.b
      if (Math.hypot((u - 0.62) * t.w, (v - 0.3) * t.h) < 2.1) return t.P.e
      return L.mix(t.P.a, t.P.c, Math.min(1, v * 1.9))
    }, L.plain('d', { grain: 0.03 })),
    tip: L.plastic('a'), tail: L.plastic('b'), bind: L.plastic('d'), strap: L.canvas('d'), buckle: L.metal('e'),
  },
  bones: [
    { name: 'strap', pivot: [0, 0, 0], cubes: [c([-4.15, -5.6, -2.45], [8.3, 1, 4.9], 'strap'), c([-0.7, -5.75, 2.4], [1.4, 1.3, 0.3], 'buckle')] },
    { name: 'board', pivot: [0, -6, -3], rotation: [0, 0, -24], anim: 'bounce', amp: 0.2, cubes: [
      c([-2.3, -14.5, -3.3], [4.6, 17, 0.6], 'deck'),
      c([-1.9, 2.5, -3.25], [3.8, 0.9, 0.5], 'tip'), c([-1.2, 3.4, -3.2], [2.4, 0.6, 0.4], 'tip'),
      c([-1.9, -15.4, -3.25], [3.8, 0.9, 0.5], 'tail'), c([-1.2, -16, -3.2], [2.4, 0.6, 0.4], 'tail'),
      ...[-2.6, -10.6].flatMap(y => [
        c([-2, y, -4], [4, 1.8, 0.7], 'bind'), c([-1.9, y + 1.7, -5.2], [3.8, 0.6, 1.9], 'bind'),
        c([-2.2, y + 0.4, -5], [0.4, 0.9, 1.6], 'bind'), c([1.8, y + 0.4, -5], [0.4, 0.9, 1.6], 'bind'), c([-2.05, y + 0.5, -5.15], [4.1, 0.7, 0.4], 'buckle'),
      ]),
    ] },
  ],
}

const cactusPack = {
  id: 'cactus_pack', name: 'Kaktus im Topf', slot: 'backpack', anchor: 'body',
  palettes: {
    default: { name: 'Terrakotta', a: '#58a648', b: '#c9693a', c: '#ff7ab8', d: '#e9f3c8', e: '#1d1a22' },
    pink: { name: 'Rosa', a: '#f08cbc', b: '#fbf4f7', c: '#ffd34d', d: '#fff2f8', e: '#1d1a22' },
    night: { name: 'Nacht', a: '#2f6f63', b: '#2a2833', c: '#ff4fab', d: '#a5e8d2', e: '#0f0e13' },
  },
  mats: {
    // Ribs with small needles.
    cactus: t => { const k = L.plain('a', { rim: 0.12 })(t); return t.x % 4 === 1 ? (t.y % 3 === 1 ? t.P.d : L.shade(k, 1.14)) : t.x % 4 === 3 ? L.shade(k, 0.82) : k },
    // The stem looks backwards with a sleepy face.
    face: L.onFace('nz', t => {
      const m = t.w / 2, d = Math.abs(t.x + 0.5 - m)
      if (t.y === 5 && d > 1 && d < 3) return t.P.e
      if (t.y === 7 && d < 1) return t.P.e
      if (t.y === 6 && d > 2) return t.P.c
      return L.plain('a', { rim: 0.12 })(t)
    }, L.plain('a', { rim: 0.12 })),
    clay: L.plain('b', { grain: 0.09, rim: 0.2 }), soil: L.plain('e', { grain: 0.3 }), flower: L.leaf('c'), strap: L.leather('b'),
  },
  bones: [
    { name: 'pot', pivot: [0, -6, -2], anim: 'bounce', amp: 0.3, cubes: [
      c([-2.5, -11, -6.7], [5, 3.6, 4.4], 'clay'),
      c([-3, -7.6, -7.2], [6, 1.3, 5.2], 'clay'),
      c([-2.5, -6.5, -6.7], [5, 0.3, 4.2], 'soil'),
      c([-1.7, -6.3, -6.3], [3.4, 7.2, 3.4], 'face'),
      c([-1.2, 0.9, -5.8], [2.4, 0.6, 2.4], 'cactus'),
    ] },
    { name: 'arm_r', parent: 'pot', pivot: [1.7, -3.2, -4.6], anim: 'swayz', amp: 3, cubes: [c([1.6, -3.9, -5.3], [1.8, 1.4, 1.4], 'cactus'), c([2.3, -2.6, -5.3], [1.4, 2.8, 1.4], 'cactus')] },
    { name: 'arm_l', parent: 'pot', pivot: [-1.7, -2, -4.6], anim: 'swayz', amp: -3, cubes: [c([-3.2, -2.6, -5.2], [1.6, 1.2, 1.2], 'cactus'), c([-3.2, -1.5, -5.2], [1.2, 1.9, 1.2], 'cactus')] },
    { name: 'flower', parent: 'pot', pivot: [0, 1.4, -4.6], rotation: [0, 22, 0], cubes: [
      c([-1.5, 1.5, -5.1], [3, 0.6, 1], 'flower'), c([-0.5, 1.52, -6.1], [1, 0.6, 3], 'flower'), c([-0.5, 1.9, -5.1], [1, 0.8, 1], 'flower'),
    ] },
    { name: 'straps', pivot: [0, 0, 0], cubes: [
      ...both([2.1, -9, 1.95], [1, 9.1, 0.4], 'strap'), ...both([2.1, 0, -2.4], [1, 0.4, 4.75], 'strap'),
    ] },
  ],
}

const foxTail = {
  id: 'fox_tail', name: 'Fuchsschweif', slot: 'backpack', anchor: 'body',
  palettes: {
    default: { name: 'Rotfuchs', a: '#e8762c', b: '#fff4e4', c: '#5a2f1c' },
    snow: { name: 'Polarfuchs', a: '#f3f5fa', b: '#c9d6ea', c: '#dfe5f0' },
    black: { name: 'Silberfuchs', a: '#35343e', b: '#e4e4ec', c: '#1d1c23' },
    pink: { name: 'Blossom', a: '#ff6db8', b: '#fff0f8', c: '#c02f7c' },
  },
  mats: {
    root: L.fur('c'), fur: L.fur('a'), tip: L.fur('b'),
    // The orange runs into the white tip in uneven strands.
    fade: t => L.fur(t.face === 'py' || (t.face !== 'ny' && t.y < t.h * 0.3 + (L.noise(t.seed, t.x, 3) - 0.5) * 5) ? 'b' : 'a')(t),
  },
  bones: [
    { name: 'root', pivot: [0, -10.2, -1.8], rotation: [-128, 0, 0], cubes: [c([-0.9, -10.4, -2.7], [1.8, 3.2, 1.8], 'root')] },
    { name: 'low', parent: 'root', pivot: [0, -7.6, -1.8], rotation: [16, 0, 0], anim: 'swayz', amp: 9, speed: 0.8, cubes: [c([-1.7, -8, -3.5], [3.4, 5, 3.4], 'fur')] },
    { name: 'mid', parent: 'low', pivot: [0, -3.6, -1.8], rotation: [26, 0, 0], anim: 'swayz', amp: 8, speed: 0.8, cubes: [c([-2.4, -4.2, -4.2], [4.8, 6, 4.8], 'fur')] },
    { name: 'high', parent: 'mid', pivot: [0, 1.2, -1.8], rotation: [32, 0, 0], anim: 'swayz', amp: 8, speed: 0.8, cubes: [c([-2.2, 0.4, -4], [4.4, 5.8, 4.4], 'fade')] },
    { name: 'end', parent: 'high', pivot: [0, 5.8, -1.8], rotation: [20, 0, 0], anim: 'swayz', amp: 8, speed: 0.8, cubes: [
      c([-1.6, 5.4, -3.4], [3.2, 2.8, 3.2], 'tip'), c([-0.9, 8, -2.7], [1.8, 1.6, 1.8], 'tip'),
    ] },
  ],
}

module.exports = [foxTail, lightAntlers, nightcap, rubberDuck, gearHat, knightHelm, candyCane, snowboard, cactusPack]
