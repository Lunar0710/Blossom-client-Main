'use strict'
/** The red and white checked headscarf: a black double cord high on the forehead, the cloth falling wide over shoulders and back, open at the front. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })

/** Woven check with soft folds running down. fringe: the threads at the lower edge. */
const cloth = ({ fold = 0.13, fringe = false } = {}) => t => {
  const flat = t.face === 'py' || t.face === 'ny'
  if (fringe && !flat && t.h > 6) {
    const e = t.h - 1 - t.y
    if (e < 3) return t.x % 2 ? null : L.shade(t.P.b, 0.96)
    if (e === 3) return L.shade(t.P.a, 0.9)
  }
  const on = v => (((v + t.seed) % 4) + 4) % 4 < 2, n = (on(t.x) ? 1 : 0) + (on(t.y) ? 1 : 0)
  const base = n === 2 ? t.P.a : n === 1 ? L.mix(t.P.a, t.P.b, 0.62) : t.P.b
  const v = flat ? 0 : Math.sin(t.x * 0.42 + t.seed * 1.3 + t.y * 0.03) * 0.7 + Math.sin(t.x * 0.95 + t.seed) * 0.3
  return L.shade(base, 0.97 + v * fold)
}
/** Twisted black cord. */
const cord = t => L.shade(t.P.c, (t.face === 'py' ? 1.16 : 1.04) + ((t.x + t.y) % 4 < 2 ? 0.07 : -0.14))

/** A row of hanging folds: every second one lies a little further out. */
const folds = (x0, x1, count, z, out, mat, top, low) => Array.from({ length: count }, (_, i) => {
  const w = (x1 - x0) / count
  return c([x0 + i * w - 0.06, low(i), z + (i % 2 ? out : 0)], [w + 0.12, top(i) - low(i), 0.4], mat)
})

/** How far the cloth has dropped over the shoulder, and its lower edge, from the face outwards. */
const SLOPE = [0, 0.5, 1.5, 2.6, 3.7], HEM = [0, 0.5, 1, 1.7, 2.5]

module.exports = [{
  id: 'headscarf', name: 'Allahu Akbar Kopftuch', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Rot & Weiß', a: '#c9213f', b: '#fdf4f4', c: '#17161a' }, black: { name: 'Schwarz & Weiß', a: '#25242b', b: '#f5f3f0', c: '#17161a' }, green: { name: 'Grün & Weiß', a: '#1f7a50', b: '#f3f8f2', c: '#17161a' },
    white: { name: 'Weiß', a: '#e6e3dd', b: '#fbfaf7', c: '#17161a' }, sand: { name: 'Sand & Braun', a: '#9a6638', b: '#f0dfc2', c: '#2a1c14' }, rose: { name: 'Rosa & Weiß', a: '#e8739a', b: '#fff3f7', c: '#3a1a28' },
  },
  mats: { top: cloth({ fold: 0.03 }), side: cloth(), end: cloth({ fringe: true }), cord },
  bones: [
    { name: 'head', pivot: [0, 0, 0], cubes: [
      // The crown, softly rounded above the cord.
      c([-4.8, 3.2, -4.8], [9.6, 2.5, 9.6], 'top'), c([-4.35, 5.7, -4.4], [8.7, 0.55, 8.7], 'top'), c([-3.4, 6.25, -3.6], [6.8, 0.4, 6.9], 'top'),
      // The cloth's edge over the forehead.
      c([-4.8, 2.5, 4.35], [9.6, 1.2, 0.45], 'side'),
      // Down the sides and the back of the head.
      c([-4.85, -4.4, -4.7], [0.75, 7.8, 9.2], 'side'), c([4.1, -4.4, -4.7], [0.75, 7.8, 9.2], 'side'), c([-4.7, -4.4, -4.85], [9.4, 7.8, 0.75], 'side'),
    ] },
    { name: 'cord', parent: 'head', pivot: [0, 4, 0], rotation: [-3, 0, 0], cubes: [3.55, 4.55].flatMap(y => {
      const r = y < 4 ? 5.3 : 5.2
      return [c([-r, y, r - 0.7], [r * 2, 0.92, 0.7], 'cord'), c([-r, y, -r], [r * 2, 0.92, 0.7], 'cord'), c([-r, y, -r + 0.7], [0.7, 0.92, r * 2 - 1.4], 'cord'), c([r - 0.7, y, -r + 0.7], [0.7, 0.92, r * 2 - 1.4], 'cord')]
    }) },
    // Both front edges: beside the face, then wide over the chest.
    ...[-1, 1].flatMap(s => [
      { name: `edge${s}`, parent: 'head', pivot: [s * 4.8, 3, 4.6], rotation: [0, 0, s * 5], cubes: [c([s * 4.35 - 0.6, -4.6, 4.05], [1.2, 7.8, 0.65], 'side')] },
      { name: `shoulder${s}`, parent: 'head', pivot: [s * 4.7, -0.6, 0], rotation: [0, 0, s * 42], cubes: [c([s * 4.7 - 0.25, -6.1, -4.9], [0.5, 5.8, 9.5], 'side')] },
      { name: `front${s}`, parent: 'head', pivot: [s * 4.4, -1, 4.4], rotation: [11, 0, s * 3], anim: 'sway', amp: 2, speed: 0.7 + s * 0.05, cubes: folds(s > 0 ? 3.7 : -8.2, s > 0 ? 8.2 : -3.7, 5, 4.2, 0.35, 'end', i => -0.4 - SLOPE[s > 0 ? i : 4 - i], i => -12.6 + HEM[s > 0 ? i : 4 - i]) },
    ]),
    { name: 'back', parent: 'head', pivot: [0, -3, -4.8], rotation: [-12, 0, 0], anim: 'sway', amp: 3, speed: 0.8, cubes: folds(-8.4, 8.4, 11, -5, -0.4, 'end', i => -0.4 - (Math.abs(i - 5) < 3 ? 0 : (Math.abs(i - 5) - 2) * 1.25), i => -15 + Math.abs(i - 5) * 0.55) },
  ],
}]
