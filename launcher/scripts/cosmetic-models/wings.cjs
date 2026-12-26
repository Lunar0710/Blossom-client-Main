'use strict'
/**
 * The wings. Each is drawn, not built: a thin plate whose texture is cut out
 * along the outline of real feathers, membranes or shards, with a second,
 * slightly thicker plate for what lies on top (coverts, bones).
 *
 * Space: the right wing seen from behind, x out from the spine, y up. The
 * plate is split at the wrist so the outer half can fold.
 */
const L = require('./lib.cjs')

const D = 4 // texels per pixel
const RAD = Math.PI / 180
const lerp = (a, b, t) => a + (b - a) * t
const at = (a, b, t) => [lerp(a[0], b[0], t), lerp(a[1], b[1], t)]

/** Along (0..1) and across (-1..1) a blade from p, or null outside it. round: 1 round tip, 0 pointed. */
function blade(x, y, [px, py], angle, len, width, round = 1) {
  const s = Math.sin(angle * RAD), c = Math.cos(angle * RAD), dx = x - px, dy = y - py
  const u = (dx * c + dy * s) / len, v = -dx * s + dy * c
  if (u < 0 || u > 1) return null
  const grow = Math.min(1, 0.45 + u * 1.6)
  const tip = round ? Math.sqrt(Math.max(0, 1 - Math.max(0, (u - 0.72) / 0.28) ** 2)) : Math.min(1, (1 - u) / 0.6) ** 0.8
  const half = width / 2 * grow * tip
  return half > 0.05 && Math.abs(v) <= half ? { u, v: v / half, half } : null
}
/** Distance to the line from a to b, and how far along it. */
function near(x, y, a, b) {
  const dx = b[0] - a[0], dy = b[1] - a[1], u = Math.max(0, Math.min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy)))
  return { d: Math.hypot(x - a[0] - dx * u, y - a[1] - dy * u), u }
}

/** paint(x, y, P) => colour or null, as a material for a plate that starts at x0 and ends at the top edge y1. */
const plate = (paint, x0, y1) => t => {
  if (t.face !== 'pz' && t.face !== 'nz') return null
  const i = t.face === 'pz' ? t.x : t.w - 1 - t.x
  return paint(x0 + (i + 0.5) / D, y1 - (t.y + 0.5) / D, t.P)
}

/** layers: [paint, thickness, glow]. box: [width, bottom, top]; wrist: where it folds. */
function wings(id, name, palettes, layers, { box: [w, y0, y1] = [17, -9, 11], wrist = 7 } = {}) {
  const mats = {}, inner = [], outer = []
  layers.forEach(([paint, d, glow], i) => {
    mats[`in${i}`] = plate(paint, 0, y1)
    mats[`out${i}`] = plate(paint, wrist, y1)
    const more = glow ? { flat: true, glow } : { flat: true }
    inner.push({ from: [0, y0, -d / 2], size: [wrist, y1 - y0, d], mat: `in${i}`, ...more })
    outer.push({ from: [wrist, y0, -d / 2], size: [w - wrist, y1 - y0, d], mat: `out${i}`, ...more })
  })
  return { id, name, slot: 'wings', anchor: 'wing', density: D, palettes, mats, bones: [
    { name: 'arm', pivot: [0, 0, 0], cubes: inner },
    { name: 'hand', parent: 'arm', pivot: [wrist, 0, 0], anim: 'fold', cubes: outer },
  ] }
}

// ---------------------------------------------------------------- feathers

const SHOULDER = [0, 0.4], WRIST = [6.4, 5.2], TIP = [10.6, 6.6]
/** One row of feathers from the wing tip in to the body: the inner ones lie on top. */
function row(n, len, width) {
  const out = []
  for (let i = 0; i < n; i++) {
    const t = i / (n - 1), hand = t < 0.5
    const p = hand ? at(TIP, WRIST, t * 2) : at(WRIST, SHOULDER, t * 2 - 1)
    out.push({ p, angle: hand ? lerp(28, -58, (t * 2) ** 0.85) : lerp(-58, -86, t * 2 - 1), len: len(t), width: width(t) })
  }
  return out
}
const LONG = row(10, t => (t < 0.5 ? lerp(6.8, 10.4, Math.min(1, t * 3)) : lerp(10, 4.6, t * 2 - 1)), () => 2.7)
const MID = row(8, t => (t < 0.5 ? lerp(3.4, 5.6, t * 2) : lerp(5.6, 2.8, t * 2 - 1)), () => 2.8)

const feathers = (rows, ink) => (x, y, P) => {
  for (let r = rows.length - 1; r >= 0; r--) {
    for (let i = rows[r].length - 1; i >= 0; i--) {
      const f = rows[r][i], hit = blade(x, y, f.p, f.angle, f.len, f.width)
      if (hit) return ink(P, hit, r, rows.length)
    }
  }
  return null
}
const plume = (P, { u, v, half }, r, n) => {
  let c = n === 1 && r > 0 ? P.a : L.mix(P.a, P.b, Math.max(0, (u - 0.55) / 0.45))
  const rim = (1 - Math.abs(v)) * half
  if (rim < 0.26 || u > 0.97) c = L.mix(c, L.shade(P.b, 0.72), 0.55) // the line between two feathers
  else if (Math.abs(v) < 0.1 && u < 0.8) c = L.shade(c, 0.93)
  return L.shade(c, 0.94 + u * 0.08)
}
const armLine = (P, x, y, thick) => {
  const a = near(x, y, SHOULDER, WRIST), b = near(x, y, WRIST, TIP), d = Math.min(a.d, b.d)
  return d < thick ? L.shade(P.c, 1.2 - d / thick * 0.35) : null
}
const angel = wings('seraph_wings', 'Engel', {
  default: { name: 'Weiß', a: '#fbfaf7', b: '#d9e2ee', c: '#e8e4da' }, gold: { name: 'Gold', a: '#fff8e6', b: '#e9b84a', c: '#d9a63a' },
  raven: { name: 'Rabe', a: '#2c2c36', b: '#141419', c: '#3d3d4b' }, dusk: { name: 'Dämmerung', a: '#efe3ff', b: '#8f63e8', c: '#c6adf2' }, sakura: { name: 'Sakura', a: '#fff1f7', b: '#ff7fb8', c: '#ffc3dc' },
}, [
  [feathers([LONG], plume), 0.2],
  [(x, y, P) => armLine(P, x, y, 0.75) ?? feathers([MID], plume)(x, y, P), 0.7],
])

// Fire: the same bird, its feathers burning out into points.
const FIRE = row(11, t => (t < 0.5 ? lerp(8, 11, t * 2) : lerp(10, 5, t * 2 - 1)), () => 2.3), FIRE2 = row(9, t => lerp(4, 6, Math.sin(t * Math.PI)), () => 2)
const burning = rows => (x, y, P) => {
  const wave = Math.sin(y * 1.3 + x * 0.7) * 0.28
  for (let r = rows.length - 1; r >= 0; r--) {
    for (let i = rows[r].length - 1; i >= 0; i--) {
      const f = rows[r][i], hit = blade(x + wave, y + wave * 0.6, f.p, f.angle, f.len, f.width, 0)
      if (!hit) continue
      const heat = hit.u + Math.abs(hit.v) * 0.25
      const c = heat < 0.4 ? L.mix(P.a, P.b, heat / 0.4) : L.mix(P.b, P.c, Math.min(1, (heat - 0.4) / 0.55))
      return hit.v < -0.7 ? L.shade(c, 0.85) : c
    }
  }
  return null
}
const phoenix = wings('phoenix_wings', 'Phönix', {
  default: { name: 'Feuer', a: '#fff3b0', b: '#ff9a1f', c: '#d92a12' }, blue: { name: 'Blaues Feuer', a: '#eafcff', b: '#3fb4ff', c: '#1b3fd1' },
  soul: { name: 'Seelenfeuer', a: '#e6fff9', b: '#2fd9c4', c: '#0b6b78' }, pink: { name: 'Pink', a: '#fff0f8', b: '#ff5fb0', c: '#a3156a' },
}, [[burning([FIRE]), 0.2, true], [burning([FIRE2]), 0.7, true]])

// ---------------------------------------------------------------- dragon

const KNUCKLE = [6.6, 6.4], FINGERS = [[16.2, 8.4], [16, 0.4], [11.4, -6], [5.4, -7.6], [0.2, -4.6], [0, 0]]
const skin = (x, y, P) => {
  for (let i = 0; i < FINGERS.length - 1; i++) {
    const [ax, ay] = [FINGERS[i][0] - KNUCKLE[0], FINGERS[i][1] - KNUCKLE[1]], [bx, by] = [FINGERS[i + 1][0] - KNUCKLE[0], FINGERS[i + 1][1] - KNUCKLE[1]]
    const det = ax * by - ay * bx, dx = x - KNUCKLE[0], dy = y - KNUCKLE[1], a = (dx * by - dy * bx) / det, b = (ax * dy - ay * dx) / det
    if (a < 0 || b < 0) continue
    const s = a + b, p = s ? b / s : 0, sag = i === FINGERS.length - 2 ? 0 : 0.95 * p * (1 - p)
    if (s > 1 - sag) return null
    let c = L.mix(L.shade(P.a, 0.72), P.a, Math.min(1, s * 1.15))
    c = L.shade(c, 1 + (p - 0.5) * 0.16)
    if (Math.abs(p - 0.5) < 0.025 / Math.max(0.2, s) || Math.abs((s * 7 + p * 2) % 2 - 1) < 0.07) c = L.shade(c, 0.86)
    return s > 1 - sag - 0.05 ? L.shade(c, 0.7) : c
  }
  return null
}
const fingers = (x, y, P) => {
  const claw = blade(x, y, [6.4, 6.6], 100, 2.6, 1.1, 0)
  if (claw) return L.shade(P.d, 1.1 - claw.u * 0.2)
  let best = null
  const arm = near(x, y, [0, 0], KNUCKLE)
  if (arm.d < 0.75) best = arm.d / 0.75
  for (const f of FINGERS.slice(0, 4)) {
    const n = near(x, y, KNUCKLE, f), thick = lerp(0.55, 0.22, n.u)
    if (n.d < thick) best = Math.min(best ?? 1, n.d / thick)
  }
  return best === null ? null : L.shade(P.c, 1.25 - best * 0.4)
}
const dragon = wings('dragon_wings', 'Drache', {
  default: { name: 'Rot', a: '#a8281f', c: '#3a1512', d: '#e8d3ad', b: '#3a1512' }, emerald: { name: 'Smaragd', a: '#2f8f55', c: '#143822', d: '#e6e0c0', b: '#143822' },
  abyss: { name: 'Ender', a: '#5b3a9e', c: '#17141f', d: '#c9b3f5', b: '#17141f' }, bat: { name: 'Fledermaus', a: '#4a3f47', c: '#211c21', d: '#b8a9a0', b: '#211c21' }, frost: { name: 'Frost', a: '#8fd0ee', c: '#2f5f80', d: '#f4fbff', b: '#2f5f80' },
}, [[skin, 0.15], [fingers, 0.9]], { box: [17, -9, 10] })

// ---------------------------------------------------------------- butterfly and fairy

/** A lobe out of the body between two angles: how far out (0..1) and where across (0..1), or null. */
function lobe(x, y, from, to, reach, [ox, oy] = [0, 0]) {
  const deg = Math.atan2(y - oy, x - ox) / RAD, p = (deg - from) / (to - from)
  if (p <= 0 || p >= 1) return null
  const r = Math.hypot(x - ox, y - oy), R = reach(p) * Math.sin(p * Math.PI) ** 0.42
  return r <= R ? { r: r / R, p, left: R - r } : null
}
const butterflyInk = (x, y, P) => {
  const top = lobe(x, y, -6, 74, p => 12.4 + 2.6 * Math.sin(p * 2.4)), low = top ? null : lobe(x, y, -88, 2, p => 10.4 - 1.6 * p)
  const h = top ?? low
  if (!h) return null
  const edge = Math.min(h.left, h.r * 9 * Math.min(h.p, 1 - h.p) * 1.4)
  const dots = h.left > 0.5 && h.left < 1.15 && Math.abs((h.p * 9) % 1 - 0.5) < 0.2
  if (dots) return L.shade(P.d, 1)
  if (h.left < 1.7 || edge < 0.35) return P.c
  const vein = (h.p * (top ? 5 : 4)) % 1
  if (h.r > 0.3 && Math.abs(vein - 0.5) < 0.05 / h.r) return P.c
  if (Math.abs(h.r - 0.34) < 0.03) return P.c
  return L.mix(P.b, P.a, Math.min(1, h.r * 1.15))
}
const butterfly = wings('butterfly_wings', 'Schmetterling', {
  default: { name: 'Monarch', a: '#f07818', b: '#ffc04a', c: '#1d1512', d: '#fff6e6' }, morpho: { name: 'Morpho', a: '#1f6fe8', b: '#7fdcff', c: '#0d1730', d: '#e6f6ff' },
  sakura: { name: 'Sakura', a: '#ff8fc4', b: '#fff0f7', c: '#8f2560', d: '#ffffff' }, lime: { name: 'Limette', a: '#6fbf3a', b: '#e4f58a', c: '#1f3a1c', d: '#f7ffe0' }, moth: { name: 'Motte', a: '#a8906e', b: '#efe2c6', c: '#4a3a2c', d: '#e8d5ae' },
}, [[butterflyInk, 0.2]], { box: [16, -11, 13] })

const PANES = [[50, 16.4, 4.6], [22, 15.6, 4.4], [-24, 10.6, 3.8]]
const pane = (x, y, P) => {
  for (const [angle, len, width] of PANES) {
    const h = blade(x, y, [0, 0], angle, len, width)
    if (!h) continue
    const rim = (1 - Math.abs(h.v)) * h.half
    if (rim < 0.32 || h.u > 0.985) return P.c
    if (Math.abs(h.v - 0.25) < 0.09 || (h.u > 0.25 && Math.abs((h.u * len + Math.abs(h.v) * 1.6) % 2.6 - 1.3) < 0.13)) return L.mix(P.c, P.a, 0.25)
    return L.mix(P.a, P.b, Math.min(1, h.u * 1.1))
  }
  return null
}
const fairy = wings('fairy_wings', 'Fee', {
  default: { name: 'Morgentau', a: '#d6fbff', b: '#8fb8ff', c: '#ffffff' }, rose: { name: 'Rosa', a: '#ffe6f3', b: '#ff8cc6', c: '#ffffff' },
  mint: { name: 'Minze', a: '#e6fff2', b: '#6fdcae', c: '#ffffff' }, night: { name: 'Nacht', a: '#6f5bd0', b: '#231b4d', c: '#c9b8ff' },
}, [[pane, 0.2, true]], { box: [16, -7, 15] })

// ---------------------------------------------------------------- crystal and mecha

const SHARDS = [[56, 13.4, 3.2], [34, 16.6, 3.6], [10, 14, 3.2], [-15, 10.6, 2.8], [-42, 7.4, 2.4]]
const facet = (x, y, P) => {
  for (const [angle, len, width] of SHARDS) {
    const s = Math.sin(angle * RAD), c = Math.cos(angle * RAD), u = (x * c + y * s) / len, v = -x * s + y * c
    if (u < 0.09 || u > 1) continue
    const half = width / 2 * (u < 0.62 ? 0.45 + u * 0.887 : (1 - u) / 0.38)
    if (Math.abs(v) > half) continue
    const ridge = half * 0.18
    let col = v > ridge ? L.mix(P.b, P.a, 0.25 + u * 0.35) : L.mix(P.a, P.c, 0.3 + (1 - u) * 0.4)
    if (Math.abs(v - ridge) < 0.14) col = L.shade(P.b, 1.2)
    if (half - Math.abs(v) < 0.2) col = v > 0 ? L.shade(P.b, 1.1) : L.shade(P.c, 1.05)
    if (v < ridge && Math.abs((u * 9 + v) % 3 - 1.5) < 0.12) col = L.shade(col, 1.18)
    return col
  }
  return null
}
const crystal = wings('prism_wings', 'Kristall', {
  default: { name: 'Eis', a: '#7fd8f7', b: '#eefcff', c: '#2f7fb8' }, rose: { name: 'Rosenquarz', a: '#ff8fc0', b: '#fff0f7', c: '#b03a78' },
  amber: { name: 'Bernstein', a: '#ffb02e', b: '#fff2c4', c: '#a85a08' }, void: { name: 'Amethyst', a: '#9a63f5', b: '#efe2ff', c: '#4a2296' }, emerald: { name: 'Smaragd', a: '#35cf82', b: '#dcffec', c: '#0f6b42' },
}, [[facet, 0.5, true]], { box: [16, -7, 13] })

const BLADES = [[48, 13.4], [27, 15.8], [5, 13.8], [-18, 11], [-42, 8]]
const armour = lights => (x, y, P) => {
  const hub = Math.hypot(x - 0.9, y - 0.4)
  if (hub < 1.9) return lights ? (hub < 0.8 ? P.b : null) : L.shade(P.c, hub > 1.45 ? 1.5 : 1)
  for (const [angle, len] of BLADES) {
    const s = Math.sin(angle * RAD), c = Math.cos(angle * RAD), u = x * c + y * s, v = -x * s + y * c, k = u / len
    if (u < 1.4 || k > 1 || v < -1.05 || v > 1.35 || u - len > -Math.max(0, 1.35 - v) * 1.1) continue
    if (v < -0.62 && k > 0.22) return lights ? P.b : L.shade(P.b, 0.8)
    if (lights) return null
    if (u % 3.4 < 0.24 || Math.abs(v + 0.5) < 0.13) return L.shade(P.a, 0.5)
    if (v > 1.05) return L.shade(P.a, 1.5)
    if (u % 3.4 > 0.6 && u % 3.4 < 0.9 && v > 0.55 && v < 0.85) return P.c
    return L.shade(Math.floor(u / 3.4) % 2 ? P.a : L.mix(P.a, P.c, 0.3), 1.12 - (1.35 - v) * 0.1)
  }
  return null
}
const mecha = wings('mecha_wings', 'Mecha', {
  default: { name: 'Stahl', a: '#aab4c4', b: '#4fe6ff', c: '#3a4252' }, black: { name: 'Schwarz-pink', a: '#34343e', b: '#ff4fab', c: '#17171d' },
  white: { name: 'Weiß-gold', a: '#f1f1f4', b: '#ffc53d', c: '#8a8d99' }, toxic: { name: 'Toxic', a: '#4a5548', b: '#a6ff3d', c: '#1f261f' },
}, [[armour(false), 0.6], [armour(true), 0.7, true]], { box: [16, -9, 12] })

// ---------------------------------------------------------------- cherry blossom

/** One petal of a cherry blossom: narrow at the base, broad above, with the notch at its tip. */
function petal(x, y, [px, py], angle, len, width) {
  const s = Math.sin(angle * RAD), c = Math.cos(angle * RAD), dx = x - px, dy = y - py
  const u = (dx * c + dy * s) / len, v = (-dx * s + dy * c) / (width / 2)
  if (u < 0 || u > 1 - 0.16 * Math.max(0, 1 - Math.abs(v) * 2.6)) return null
  const half = u < 0.62 ? 0.3 + 0.7 * Math.sin(u / 0.62 * Math.PI / 2) : Math.sqrt(Math.max(0, 1 - ((u - 0.62) / 0.4) ** 2))
  return Math.abs(v) <= half ? { u, v: v / half, rim: (half - Math.abs(v)) * width / 2 } : null
}
// Rows of petals in place of feathers, hanging from the branch.
const PETALS = [row(9, t => (t < 0.5 ? lerp(6.6, 10, Math.min(1, t * 2.6)) : lerp(9.6, 5, t * 2 - 1)), () => 4), row(8, t => lerp(4.2, 6.2, Math.sin(t * Math.PI)), () => 3.7)]
// The ones that already came off, below the wing.
const LOOSE = [[13.8, -4.6, 200, 1.7], [9.2, -7.6, 250, 1.9], [4.4, -8.4, 310, 1.6], [16.4, 0.6, 200, 1.5]]
const petals = (x, y, P) => {
  for (let r = PETALS.length - 1; r >= 0; r--) {
    for (let i = PETALS[r].length - 1; i >= 0; i--) {
      const f = PETALS[r][i], h = petal(x, y, f.p, f.angle, f.len, f.width)
      if (!h) continue
      let c = L.mix(L.shade(P.b, 0.92), L.mix(P.b, P.a, 0.7), Math.min(1, h.u * 1.15)) // deeper at the base, pale at the tip
      if (h.rim < 0.24 || h.u > 0.96) c = L.mix(c, L.shade(P.b, 0.74), 0.75)
      else if (Math.abs(h.v) < 0.09 && h.u < 0.75 || Math.abs(Math.abs(h.v) - 0.45) < 0.06 && h.u > 0.2 && h.u < 0.6) c = L.mix(c, P.b, 0.35)
      return r ? c : L.shade(c, 0.88)
    }
  }
  for (const [px, py, angle, len] of LOOSE) {
    const h = petal(x, y, [px, py], angle, len, len * 0.95)
    if (h) return L.mix(P.b, P.a, h.u)
  }
  return null
}

const BRANCH = [[0, 0.2], [3.2, 3.4], [6.4, 5], [9.4, 6.9], [13.4, 7.4]]
const TWIGS = [[[3.2, 3.4], [3.4, 6.4]], [[6.4, 5], [7.6, 8.6]], [[9.4, 6.9], [11.8, 9.8]], [[4.8, 4.2], [6.6, 1]], [[9.4, 6.9], [11.6, 3.8]]]
// Where the flowers sit: place, size, turn.
const FLOWERS = [[3.5, 6.6, 1.6, 10], [6.5, 5.2, 2.2, 40], [7.9, 9.2, 1.7, 20], [12.2, 10, 1.6, 50], [13.9, 7.4, 2, 30], [6.9, 0.6, 1.7, 15], [11.9, 3.4, 1.9, 60]]
const BUDS = [[1.9, 2.9, 130], [9.6, 7.8, 100], [15.7, 8, 15], [4.4, 3.2, 290], [9.9, 5.6, 280]]
const flower = (P, dx, dy, size, turn) => {
  const r = Math.hypot(dx, dy) / size
  if (r > 1.05) return null
  if (r < 0.17) return P.d
  for (let k = 0; k < 5; k++) {
    const angle = turn + k * 72, h = petal(dx, dy, [0, 0], angle, size, size * 1.12)
    if (!h) continue
    // Stamens: a fine line out of the middle with a dot at its end.
    if (h.u < 0.5 && Math.abs(h.v) < 0.2) return h.u > 0.36 ? P.d : L.shade(P.b, 0.8)
    if (h.rim < 0.2 || h.u > 0.97) return L.shade(P.b, 0.82)
    return L.mix(L.mix(P.b, P.a, 0.4), L.shade(P.a, 1.08), Math.min(1, h.u * 1.9))
  }
  return null
}
const bough = (x, y, P) => {
  for (const [fx, fy, size, turn] of FLOWERS) {
    const c = flower(P, x - fx, y - fy, size, turn)
    if (c) return c
  }
  for (const [bx, by, angle] of BUDS) {
    const h = blade(x, y, [bx, by], angle, 1.7, 1.25)
    if (h) return h.u < 0.3 ? L.shade(P.c, 0.9) : L.mix(P.b, P.a, h.v > 0 ? 0.45 : 0)
  }
  let best = null
  const wood = (a, b, from, to) => {
    const n = near(x, y, a, b), thick = lerp(from, to, n.u)
    if (n.d < thick) best = Math.min(best ?? 1, n.d / thick)
  }
  for (let i = 0; i < BRANCH.length - 1; i++) wood(BRANCH[i], BRANCH[i + 1], 0.95 - i * 0.13, 0.82 - i * 0.13)
  for (const [a, b] of TWIGS) wood(a, b, 0.42, 0.28)
  if (best === null) return null
  const ring = Math.abs((x * 1.7 + y * 0.6) % 1.9 - 0.95) < 0.13 ? 0.78 : 1 // the bark's cross lines
  return L.shade(P.c, (1.3 - best * 0.5) * ring)
}
const cherry = wings('cherry_wings', 'Kirschblüte', {
  default: { name: 'Rosa', a: '#ffe3ef', b: '#ff8fbf', c: '#4a2c33', d: '#ffd75e' }, white: { name: 'Weiß', a: '#ffffff', b: '#f7c6da', c: '#4b3a38', d: '#f2b632' },
  deep: { name: 'Kräftig', a: '#ff9fcb', b: '#e8337f', c: '#33191f', d: '#ffe27a' }, night: { name: 'Nacht', a: '#d9c2ff', b: '#7a4fd6', c: '#1d1730', d: '#9fe8ff' },
}, [[petals, 0.2], [bough, 0.8]], { box: [19, -11, 13] })

module.exports = [angel, cherry, dragon, phoenix, butterfly, fairy, crystal, mecha]
// The rest of the cherry set (cherry.cjs) and the 3D wings (wings3d.cjs) are made with these.
Object.assign(module.exports, { angel, dragon, crystal, mecha, phoenix, cherry, flower, petal, skin, KNUCKLE, FINGERS, SHARDS, BLADES, row, plate, D })
