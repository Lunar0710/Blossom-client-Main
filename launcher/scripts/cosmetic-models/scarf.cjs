'use strict'
/** A headscarf: laid around the head, crossed under the chin, falling over shoulders and back. */
const L = require('./lib.cjs')
const { D } = require('./wings.cjs')

const c = (from, size, mat, extra = {}) => ({ from, size, mat, ...extra })

/** Thin cloth: soft folds that run at a slant and the weave between them. hem: a woven border at that edge. */
const cloth = (slant, hem = '') => t => {
  const side = t.face !== 'py' && t.face !== 'ny', x = t.face === 'nx' ? t.w - 1 - t.x : t.x
  const edge = hem === 'low' ? t.h - 1 - t.y : hem === 'top' ? t.y : 99
  if (side && edge < 5) {
    if (edge === 0 || edge === 4) return L.shade(t.P.b, 0.92)
    const u = t.x % 8 // small diamonds between two lines
    return Math.abs(u - 3.5) + Math.abs(edge - 2) < 2 ? L.shade(t.P.b, 1.18) : L.shade(t.P.a, 0.86)
  }
  const v = x * 0.32 + (side ? t.y * slant : t.y * 0.12) + Math.sin(t.y * 0.11 + t.seed) * 0.9, fold = Math.sin(v) * 0.5 + Math.sin(v * 2.3 + 1.7) * 0.22
  return L.shade(t.P.a, 0.98 + fold * 0.15 + ((t.x + t.y) % 2 ? 0.015 : -0.015))
}
module.exports = [{
  id: 'headscarf', name: 'Allahu Akbar Kopftuch', slot: 'hat', anchor: 'head', density: D,
  palettes: {
    default: { name: 'Schwarz & Gold', a: '#25242b', b: '#d9b25a' }, green: { name: 'Grün & Gold', a: '#1f6b4a', b: '#ecca72' },
    white: { name: 'Weiß & Silber', a: '#f3f1ec', b: '#b9bfcb' }, sand: { name: 'Sand & Braun', a: '#d8bd95', b: '#8a5a34' }, rose: { name: 'Rosa & Gold', a: '#e9a3b8', b: '#e8c37a' },
  },
  mats: { top: cloth(0.05), side: cloth(0.22), wrap: cloth(-0.3), brow: cloth(0.04, 'low'), fall: cloth(0.07), end: cloth(0.07, 'low'), pin: L.metal('b'), gem: L.bright(L.gem('b')) },
  bones: [
    { name: 'head', pivot: [0, 0, 0], cubes: [
      c([-4.75, 2.9, -4.75], [9.5, 1.9, 9.6], 'top'), c([-4.3, 4.8, -4.4], [8.6, 0.45, 8.6], 'top'), c([-3.4, 5.25, -3.7], [6.8, 0.35, 6.8], 'top'),
      c([-4.9, 2.2, 4.55], [9.8, 1.7, 0.45], 'brow'),
      c([-4.9, -4.3, -4.9], [9.8, 7.6, 2.2], 'side'), c([-4.95, -4.3, -2.8], [0.7, 7.3, 7.6], 'side'), c([4.25, -4.3, -2.8], [0.7, 7.3, 7.6], 'side'),
      // Frames the face and closes under the chin.
      c([-4.85, -3.6, 4.2], [1.3, 6, 0.7], 'side'), c([3.55, -3.6, 4.2], [1.3, 6, 0.7], 'side'), c([-4.4, -4.7, 3.4], [8.8, 1.5, 1.5], 'wrap'),
    ] },
    { name: 'neck', parent: 'head', pivot: [0, -4.4, 0], cubes: [
      c([-4.5, -5.7, -3.6], [9, 1.7, 7.6], 'wrap'), c([-4.9, -7, -3.2], [9.8, 1.5, 6.5], 'fall'), c([-4.95, -8.1, -3.25], [9.9, 1.25, 6.6], 'end'),
    ] },
    // One end laid across the front, pinned at the side.
    { name: 'front', parent: 'neck', pivot: [2.6, -5, 3.6], rotation: [0, 0, -9], anim: 'sway', amp: 2, speed: 0.7, cubes: [c([-1.6, -9.6, 3.55], [5, 4.9, 0.4], 'fall'), c([-1.7, -11, 3.5], [5.2, 1.5, 0.5], 'end')] },
    { name: 'pin', parent: 'neck', pivot: [3, -4.9, 4.2], cubes: [c([2.5, -5.5, 4.05], [1.1, 1.1, 0.35], 'pin'), c([2.8, -5.2, 4.3], [0.5, 0.5, 0.25], 'gem', { glow: true })] },
    { name: 'back', parent: 'head', pivot: [0, -4, -4.6], anim: 'sway', amp: 3, speed: 0.8, cubes: [c([-4.4, -8.8, -5.1], [8.8, 5.4, 0.8], 'fall')] },
    { name: 'tail', parent: 'back', pivot: [0, -8.7, -4.7], anim: 'sway', amp: 5, speed: 0.8, cubes: [c([-3.7, -12.6, -5], [7.4, 4, 0.6], 'end')] },
  ],
}]
