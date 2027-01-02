'use strict'
/**
 * Wings with real depth: every feather, finger, shard and blade is a body of its own, not a line on a plate.
 * Same space, colours and outlines as the drawn ones (wings.cjs); the outer half folds at the wrist.
 */
const L = require('./lib.cjs')
const { angel, dragon, crystal, mecha, phoenix, cherry, petal, skin, KNUCKLE, FINGERS, SHARDS, BLADES, row, plate, D } = require('./wings.cjs')

const RAD = Math.PI / 180, WRIST = 7
const lerp = (a, b, t) => a + (b - a) * t

/** Collects the bones of one wing; everything that starts beyond the wrist hangs on the hand. */
function wing(id, name, of, density, build) {
  const mats = {}, bones = [{ name: 'arm', pivot: [0, 0, 0], cubes: [] }, { name: 'hand', parent: 'arm', pivot: [WRIST, 0, 0], anim: 'fold', cubes: [] }]
  let n = 0
  const mat = paint => { const key = `m${n++}`; mats[key] = paint; return key }
  /**
   * A body along x from p, turned by `angle` in the wing and `lean` to the back; parts: [from u, to u, width, depth, material, extra].
   * roll turns its cross-section.
   */
  const part = (p, angle, len, parts, { z = 0, lean = 0, roll = 0, outer = p[0] >= WRIST - 0.8, ...anim } = {}) => bones.push({
    name: `b${n++}`, parent: outer ? 'hand' : 'arm', pivot: [p[0], p[1], z], rotation: [roll, lean, angle], ...anim,
    cubes: parts.map(([u0, u1, w, d, m, extra]) => ({ from: [p[0] + u0 * len, p[1] - w / 2 + (extra?.up ?? 0), z - d / 2], size: [(u1 - u0) * len, w, d], mat: m, ...(extra?.glow ? { glow: true } : {}), ...(extra?.flat ? { flat: true } : {}) })),
  })
  build({ mat, part, bones })
  return { id, name, slot: 'wings', anchor: 'wing', density, palettes: of.palettes, mats, bones }
}
/** How far along its body (0..1) a texel lies, for the piece from u0 to u1. */
const along = (t, u0, u1) => (t.face === 'px' ? u1 : t.face === 'nx' ? u0 : lerp(u0, u1, ((t.face === 'nz' ? t.w - 1 - t.x : t.x) + 0.5) / t.w))
/** From one point to another: start, angle and length. */
const span = (a, b) => [a, Math.atan2(b[1] - a[1], b[0] - a[0]) / RAD, Math.hypot(b[0] - a[0], b[1] - a[1])]

// ---------------------------------------------------------------- feathers

const plume = (tint, u0, u1, glow) => t => {
  const u = along(t, u0, u1)
  let c = tint(t.P, u)
  if (t.face !== 'pz' && t.face !== 'nz') return L.shade(c, t.face === 'py' ? 1.08 : 0.84)
  const mid = Math.abs(t.y + 0.5 - t.h / 2)
  if (mid < 0.6 && u < 0.9) return L.shade(c, glow ? 1.25 : 0.87) // the shaft
  c = L.shade(c, 1.03 - (mid / t.h) * 0.12) // falling off to both sides
  return t.y === t.h - 1 ? L.shade(c, 0.8) : t.y === 0 ? L.shade(c, 1.1) : c
}
const feathered = (id, name, of, tint, glow, rows) => wing(id, name, of, 3, ({ mat, part }) => {
  const g = glow ? { glow: true } : {}
  const pieces = [[0, 0.18, 0.72], [0.18, 0.74, 1], [0.74, 0.87, 0.8], [0.87, 0.95, 0.56], [0.95, 1, 0.3]].map(([a, b, w]) => [a, b, w, mat(plume(tint, a, b, glow))])
  const short = [[0, 0.74, 1], [0.74, 0.91, 0.76], [0.91, 1, 0.44]].map(([a, b, w]) => [a, b, w, mat(plume(tint, a * 0.6, b * 0.6, glow))])
  rows.forEach(({ list, depth, lean, layer }) => list.forEach((f, i) => {
    const s = i - (list.length - 1) / 2
    part(f.p, f.angle, f.len, (layer ? short : pieces).map(([a, b, w, m]) => [a, b, w * f.width, depth, m, g]), {
      z: s * 0.1 * (layer ? 0.6 : 1), lean: lean + Math.abs(s) * 0.7, anim: 'swayz', amp: layer ? 0.5 : 1.2, speed: 0.6 + (i % 3) * 0.1,
    })
  }))
  // The arm the feathers grow from, in short overlapping coverts.
  const cover = mat(t => {
    const lx = (t.x + 0.5) % 5 / 5, bow = Math.sin(lx * Math.PI) // each covert bright in its middle, a soft line where the next begins
    return L.shade(tint(t.P, glow ? 0.1 : 0), 0.9 + bow * 0.13 + (t.face === 'py' ? 0.05 : t.face === 'ny' ? -0.08 : 0))
  })
  part(...span([-0.4, 0.2], [6.6, 5.3]), [[0, 1, 1.9, 2.3, cover, g], [0.06, 0.94, 2.4, 1.5, cover, g]])
  part(...span([6.2, 5], [10.8, 6.8]), [[0, 0.8, 1.7, 1.9, cover, g], [0.8, 1, 1.1, 1.2, cover, g]], { outer: true })
})
const white = (P, u) => L.mix(P.a, P.b, Math.max(0, (u - 0.5) / 0.5))
const seraph = feathered('seraph_wings_3d', 'Engel 3D', angel, white, false, [
  { list: row(9, t => (t < 0.5 ? lerp(7, 10.8, Math.min(1, t * 3)) : lerp(10.4, 4.8, t * 2 - 1)), () => 2.5), depth: 0.45, lean: 5, layer: 0 },
  { list: row(7, t => (t < 0.5 ? lerp(4, 6.4, t * 2) : lerp(6.4, 3.4, t * 2 - 1)), () => 2.6), depth: 1.15, lean: 2, layer: 1 },
  { list: row(6, t => (t < 0.5 ? lerp(2.2, 3.7, t * 2) : lerp(3.7, 2.2, t * 2 - 1)), () => 2.5), depth: 1.75, lean: 0, layer: 2 },
])
const fire = (P, u) => (u < 0.42 ? L.mix(P.a, P.b, u / 0.42) : L.mix(P.b, P.c, Math.min(1, (u - 0.42) / 0.5)))
const bird = feathered('phoenix_wings_3d', 'Phönix 3D', phoenix, fire, true, [
  { list: row(10, t => (t < 0.5 ? lerp(8.4, 11.6, t * 2) : lerp(10.8, 5.4, t * 2 - 1)) + Math.sin(t * 31) * 0.9, () => 1.9), depth: 0.45, lean: 7, layer: 0 },
  { list: row(8, t => lerp(4.4, 6.6, Math.sin(t * Math.PI)), () => 1.9), depth: 1.15, lean: 3, layer: 1 },
])

// ---------------------------------------------------------------- dragon

const wyrm = wing('dragon_wings_3d', 'Drache 3D', dragon, D, ({ mat, part, bones }) => {
  // The skin stays thin, as skin does; the bones carry it.
  const box = [17, -9, 10]
  bones[0].cubes.push({ from: [0, box[1], -0.1], size: [WRIST, box[2] - box[1], 0.2], mat: mat(plate(skin, 0, box[2])), flat: true })
  bones[1].cubes.push({ from: [WRIST, box[1], -0.1], size: [box[0] - WRIST, box[2] - box[1], 0.2], mat: mat(plate(skin, WRIST, box[2])), flat: true })
  const hide = mat(t => {
    const c = L.mix(t.P.c, t.P.a, 0.3), ring = (t.x + 0.5) % 7 / 7 // rings along the bone, each a little raised
    const side = t.face === 'py' ? 1.22 : t.face === 'ny' ? 0.72 : 1.08 - (t.y + 0.5) / t.h * 0.28
    return L.shade(c, side * (ring < 0.16 ? 0.8 : 1.04 - ring * 0.08))
  })
  const horn = mat(L.horn('d'))
  part(...span([-0.6, -0.4], KNUCKLE), [[0, 0.5, 2.1, 2.4, hide], [0.42, 1, 1.7, 1.9, hide], [0.1, 0.4, 2.6, 1.6, hide]])
  part([KNUCKLE[0] - 1.1, KNUCKLE[1]], 0, 2.2, [[0, 1, 2.2, 2.4, hide]], { outer: false })
  FINGERS.slice(0, 4).forEach((f, i) => {
    const [p, angle, len] = span(KNUCKLE, f), thick = [1.25, 1.15, 1.05, 0.95][i]
    part(p, angle, len, [
      [0, 0.36, thick, thick * 1.15, hide], [0.33, 0.4, thick * 1.3, thick * 1.45, hide], // a joint
      [0.4, 0.7, thick * 0.76, thick * 0.9, hide], [0.68, 0.74, thick, thick * 1.12, hide],
      [0.74, 0.96, thick * 0.52, thick * 0.62, hide], [0.96, 1.08, thick * 0.32, thick * 0.36, horn],
    ], { outer: i < 3, z: 0.05 })
  })
  // The thumb's claw, bent in three steps, and spikes along the arm.
  part([6.5, 7.1], 104, 1.3, [[0, 1, 1.2, 1.3, horn]], { outer: false })
  part([6.2, 8.2], 82, 1.3, [[0, 1, 0.85, 0.95, horn]], { outer: false })
  part([6.35, 9.3], 58, 1.2, [[0, 0.7, 0.5, 0.6, horn], [0.7, 1, 0.26, 0.3, horn]], { outer: false })
  for (const [u, s] of [[0.2, 1], [0.42, 1.25], [0.64, 1.05]]) part([u * KNUCKLE[0] - 0.6, u * KNUCKLE[1] + 0.7], 118, 1.9 * s, [[0, 0.55, 0.9 * s, 0.8, horn], [0.55, 1, 0.45 * s, 0.4, horn]], { outer: false })
})

// ---------------------------------------------------------------- crystal

const prism = wing('prism_wings_3d', 'Kristall 3D', crystal, 3, ({ mat, part }) => {
  const cut = (u0, u1) => mat(t => {
    const u = along(t, u0, u1), light = { py: 1, pz: 0.72, nz: 0.4, ny: 0.12, px: 0.9, nx: 0.3 }[t.face]
    let c = L.mix(L.mix(t.P.c, t.P.a, Math.min(1, 0.25 + light * 0.9)), t.P.b, Math.max(0, light - 0.45) * 0.75 + u * 0.2)
    if (t.y === 0) c = L.shade(t.P.b, 1.15)                               // the lit edge
    else if (Math.abs(t.y - t.h * 0.6 + (t.x - t.w / 2) * 0.35) < 0.5 && t.w > 6) c = L.shade(c, 1.2) // one flaw running through
    return c
  })
  const steps = [[0.03, 0.14, 0.45], [0.14, 0.3, 0.74], [0.3, 0.64, 1], [0.64, 0.8, 0.72], [0.8, 0.92, 0.44], [0.92, 1, 0.2]].map(([a, b, w]) => [a, b, w, cut(a, b)])
  const shard = (p, angle, len, width, opt = {}) => part(p, angle, len, steps.map(([a, b, w, m]) => [a, b, width * w, width * w, m, { glow: true }]), { roll: 45, ...opt })
  SHARDS.forEach(([angle, len, width], i) => shard([0, 0], angle, len, width * 0.72, { z: (i % 2 ? 0.7 : -0.3), lean: 4 + i * 2, outer: false, anim: 'swayz', amp: 0.8, speed: 0.5 }))
  // Small ones between them, and splinters floating off the tips.
  for (const [angle, len] of [[45, 8.6], [22, 9.6], [-2, 8.4], [-28, 6]]) shard([0, 0], angle, len, 1.35, { z: -0.9, lean: 12, outer: false })
  for (const [angle, r, size, i] of [[60, 15.2, 2, 0], [43, 17.2, 1.7, 1], [20, 17, 2.1, 2], [-6, 14, 1.6, 3], [-30, 10.6, 1.5, 4]]) {
    shard([r * Math.cos(angle * RAD), r * Math.sin(angle * RAD)], angle + 12, size * 1.5, size * 0.42, { z: -0.6 + (i % 3) * 0.7, outer: false, anim: 'bob', amp: 0.5, speed: 0.8 + i * 0.13 })
  }
  shard([-1.2, 0.2], 14, 4, 2.2, { outer: false })
})

// ---------------------------------------------------------------- mecha

const titan = wing('mecha_wings_3d', 'Mecha 3D', mecha, 3, ({ mat, part }) => {
  /** Brushed metal: bright along the top edge, darker down the plate, a dark seam at its end. */
  const metal = role => mat(t => {
    if (t.face === 'py') return L.shade(t.P[role], 1.32)
    if (t.face === 'ny') return L.shade(t.P[role], 0.66)
    if (t.face === 'px' || t.face === 'nx') return L.shade(t.P[role], 0.8)
    if (t.y === 0) return L.shade(t.P[role], 1.42)
    return L.shade(t.P[role], 1.12 - (t.y / t.h) * 0.34)
  })
  const main = metal('a'), dark = metal('c'), light = mat(t => L.shade(t.P.b, t.face === 'py' ? 1.35 : 1.15)), on = { glow: true }
  BLADES.forEach(([angle, len], i) => part([0.9, 0.4], angle, len, [
    [0.04, 0.9, 1, 1.5, dark],                                                   // the boom all plates sit on
    [0.2, 0.47, 4.3, 0.8, main, { up: 0.1 }], [0.44, 0.7, 3.7, 1, main, { up: 0.3 }], [0.67, 0.87, 2.9, 0.8, main, { up: 0.5 }],
    [0.87, 0.95, 1.9, 0.6, main, { up: 0.75 }], [0.95, 1.02, 0.9, 0.4, main, { up: 1.05 }], // stepping up to a point
    [0.24, 0.84, 0.34, 1.75, light, { up: 0.35, glow: true }],                    // one seam of light, through to both sides
  ], { z: (i - 2) * -0.45, lean: 3 + i * 2, outer: false, anim: 'swayz', amp: 0.7, speed: 0.5 + i * 0.05 }))
  // The hub: an octagon of two blocks with a core of light.
  part([-0.9, 0.4], 0, 3.6, [[0, 1, 3.6, 2.4, dark]], { outer: false })
  part([0.9, 0.4], 45, 1, [[-1.75, 1.75, 3.5, 2.8, main], [-0.8, 0.8, 1.6, 3.4, light, on]], { outer: false })
})

// ---------------------------------------------------------------- half of a giant cherry blossom

const BD = 4
const bloom = (() => {
  const mats = {}, bones = [{ name: 'arm', pivot: [0, 0, 0], cubes: [] }]
  const SEG = 6
  /** One petal, bent back along its length: every piece hangs on the one before it. */
  const leaf = (name, [px, py], angle, len, width, { z = 0, lean = 4, curl = 5, deep = 0, ...anim }) => {
    for (let k = 0; k < SEG; k++) {
      const u0 = k / SEG, x = px + u0 * len, mat = `${name}m${k}`, w = len / SEG + (k < SEG - 1 ? 0.5 : 0) // each reaches under the next, or a gap shows at the bend
      mats[mat] = t => {
        if (t.face !== 'pz' && t.face !== 'nz') return null
        const lx = ((t.face === 'pz' ? t.x : t.w - 1 - t.x) + 0.5) / t.w * w + u0 * len, ly = width / 2 - (t.y + 0.5) / t.h * width
        const h = petal(lx, ly, [0, 0], 0, len, width)
        if (!h) return null
        const P = t.P, v = Math.abs(h.v)
        let c = L.mix(L.shade(P.b, 0.86 - deep * 0.1), L.mix(P.b, P.a, 0.92), Math.min(1, h.u * 1.05))
        // Veins that fan out from the base, a fold down the middle, a thin bright rim.
        const vein = Math.abs((v * 4.2 + 0.5) % 1 - 0.5)
        if (v < 0.035 && h.u < 0.86) c = L.mix(c, L.shade(P.b, 0.8), 0.6)
        else if (vein < 0.07 && h.u > 0.12 && h.u < 0.8) c = L.mix(c, P.b, 0.42 * (1 - h.u))
        c = L.shade(c, (deep ? 0.93 : 1.02) - v * v * 0.12)
        if (h.rim < 0.22) c = L.mix(P.a, [255, 255, 255, 255], 0.55)
        return c
      }
      bones.push({
        name: `${name}${k}`, parent: k ? `${name}${k - 1}` : 'arm', pivot: [x, py, z], rotation: k ? [0, curl, 0] : [0, lean, angle], ...(k ? {} : anim),
        cubes: [{ from: [x, py - width / 2, z - 0.1], size: [w, width, 0.2], mat, flat: true, glow: true }],
      })
    }
  }
  const sway = (amp, speed) => ({ anim: 'swayz', amp, speed })
  leaf('a', [0.4, 0.6], 66, 12.5, 9.4, { z: -0.5, lean: 2, curl: 5, deep: 1, ...sway(1.1, 0.55) })
  leaf('b', [0.8, 0.2], 21, 16.5, 11.6, { z: 0.1, lean: 1, curl: 5, ...sway(1.3, 0.6) })
  leaf('c', [0.6, -0.4], -24, 14.4, 10.4, { z: -0.7, lean: 3, curl: 6, deep: 1, ...sway(1.3, 0.65) })
  leaf('d', [0.2, -0.8], -64, 10.4, 8, { z: 0.3, lean: 5, curl: 6, ...sway(1.5, 0.7) })
  // A second, smaller ring in front, turned into the gaps.
  leaf('e', [0.4, 0.4], 43, 8.6, 6.2, { z: -1.6, lean: 9, curl: 7, ...sway(1.6, 0.75) })
  leaf('f', [0.4, 0], -2, 9.4, 6.6, { z: -1.9, lean: 9, curl: 7, ...sway(1.6, 0.8) })
  leaf('g', [0.3, -0.4], -45, 8, 6, { z: -1.6, lean: 10, curl: 7, ...sway(1.6, 0.85) })
  // Stamens: a stalk with a glowing dot at its end.
  mats.stalk = t => L.mix(t.P.b, t.P.a, 0.7)
  mats.tip = t => L.shade(t.P.d, t.face === 'py' ? 1.15 : 1)
  for (const [i, [angle, len]] of [[74, 4.2], [54, 5.4], [33, 6], [12, 6.4], [-9, 6.2], [-29, 5.6], [-52, 4.6], [-76, 3.6]].entries()) {
    bones.push({ name: `s${i}`, parent: 'arm', pivot: [0.3, 0, -2.2], rotation: [0, 26 + (i % 3) * 7, angle], anim: 'swayz', amp: 2.4, speed: 0.9 + (i % 4) * 0.12, cubes: [
      { from: [0.3, -0.14, -2.34], size: [len, 0.28, 0.28], mat: 'stalk' }, { from: [0.3 + len - 0.2, -0.42, -2.62], size: [0.84, 0.84, 0.84], mat: 'tip', glow: true }] })
  }
  mats.heart = t => L.shade(L.mix(t.P.b, t.P.c, 0.12), t.face === 'py' ? 1.15 : 0.85)
  bones.push({ name: 'heart', parent: 'arm', pivot: [0, 0, 0], cubes: [{ from: [-1, -1.6, -2.6], size: [2.4, 3.2, 3], mat: 'heart' }] })
  // Petals that have come off and hang around the wing.
  mats.loose = t => {
    if (t.face !== 'pz' && t.face !== 'nz') return null
    const h = petal((t.x + 0.5) / t.w * 2, ((t.y + 0.5) / t.h - 0.5) * 1.9, [0, 0], 0, 2, 1.9)
    return h && L.mix(t.P.b, t.P.a, h.u)
  }
  for (const [i, [x, y, z, turn]] of [[16.4, -3.4, -2, 40], [11.4, -9.4, 1.6, 200], [18, 4.6, 1.4, 110], [6.6, -11, -1.6, 300], [13.2, 12, -1.4, 20]].entries()) {
    bones.push({ name: `l${i}`, parent: 'arm', pivot: [x, y, z], rotation: [30 - i * 14, i * 25, turn], anim: 'bob', amp: 1, speed: 0.5 + i * 0.12, cubes: [{ from: [x - 1, y - 0.95, z - 0.05], size: [2, 1.9, 0.1], mat: 'loose', flat: true, glow: true }] })
  }
  return { id: 'bloom_wings_3d', name: 'Riesenblüte 3D', slot: 'wings', anchor: 'wing', density: BD, palettes: cherry.palettes, mats, bones }
})()

module.exports = [seraph, wyrm, prism, titan, bird, bloom]
