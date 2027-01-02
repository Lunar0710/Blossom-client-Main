'use strict'
/**
 * The pets: small companions beside your shoulder. Own shapes and own painted
 * faces, nothing is taken from the game's files or from other clients.
 *
 * Two texels per pixel and no smoothing: big clean pixels in a few flat steps,
 * light on top and deeper in colour below. Faces and markings are drawn by hand
 * as rows of letters. No two pets share a build, a pose or a movement.
 * Space: centre of the pet, y up, +z where it looks.
 */
const L = require('./lib.cjs')

const c = (from, size, mat, o) => ({ from, size, mat, ...o })
const flip = q => ({ ...q, from: [-q.from[0] - q.size[0], q.from[1], q.from[2]] })
const both = (from, size, mat) => { const q = c(from, size, mat); return [q, flip(q)] }
/** The same bone on both sides. */
const pair = b => [{ ...b, name: b.name + 'R' }, { ...b, name: b.name + 'L', pivot: [-b.pivot[0], b.pivot[1], b.pivot[2]], amp: b.amp && -b.amp,
  rotation: b.rotation && [b.rotation[0], -b.rotation[1], -b.rotation[2]], cubes: b.cubes.map(flip) }]
const pet = (id, name, palettes, mats, bones) => ({ id: `pet_${id}`, name, slot: 'pet', anchor: 'pet', density: 2, crisp: true, palettes, mats, bones })
/** a: main, b: second, w: light parts, n: nose, e: eyes. */
const pal = (name, a, b, w, o = {}) => ({ name, a, b, w, n: '#e8808f', e: '#1d1a26', ...o })

// ---------------------------------------------------------------- paint

const NIGHT = [52, 24, 78, 255]
/** A step lighter or a step deeper: shadows lean to violet instead of grey. */
const tone = (col, s) => (s >= 0 ? L.shade(col, 1 + s) : L.mix(L.shade(col, 1 + s * 0.55), NIGHT, -s * 0.5))
/** Light from above in four steps, with a few single pixels a touch off. */
function lit(t, role) {
  const v = t.h <= 1 ? 0.5 : (t.y + 0.5) / t.h
  let s = t.face === 'py' ? 0.16 : t.face === 'ny' ? -0.42 : v < 0.2 ? 0.1 : v < 0.55 ? 0 : v < 0.82 ? -0.1 : -0.22
  if (t.face === 'nz') s -= 0.06
  const n = L.noise(t.seed, t.x, t.y)
  if (t.w > 3 && t.h > 2) s += n > 0.86 ? 0.07 : n < 0.12 ? -0.07 : 0
  return tone(t.P[role], s)
}
const fur = role => t => lit(t, role)
/** The lowest n texels in another colour (socks), or the highest (caps). */
const sock = (a, b, n) => t => lit(t, t.face === 'ny' || (t.face !== 'py' && t.y >= t.h - n) ? b : a)
const cap = (a, b, n) => t => lit(t, t.face === 'py' || (t.face !== 'ny' && t.y < n) ? b : a)
/**
 * Drawn faces of a cube: { pz, px, py, nz } as rows of palette letters.
 * '.' is the base, W a white glint, E the eye, O the eye without shading; px reads from the front backwards, py from the back forwards.
 */
const art = (base, faces) => t => {
  const side = t.face === 'nx' ? 'px' : t.face, rows = faces[side]
  if (!rows) return base(t)
  const x = t.face === 'nx' ? t.w - 1 - t.x : t.x, ch = rows[Math.min(t.y, rows.length - 1)]?.[x] ?? '.'
  return ch === '.' ? base(t) : ch === 'W' ? [255, 255, 255, 255] : ch === 'E' ? t.P.e : ch === 'k' ? L.mix(lit(t, 'a'), t.P.n, 0.45) : lit(t, ch)
}
const flat = role => t => t.P[role]

// ---------------------------------------------------------------- the animals

// calico, sits upright with its head tilted, the tail straight up
const cat = pet('cat', 'Kätzchen', {
  default: pal('Glückskatze', '#f3a03c', '#4a3f4f', '#fff6ea', { r: '#35b5a6', g: '#ffd34d' }), black: pal('Schwarz', '#3c3748', '#2a2636', '#5a5368', { e: '#ffcf3f', r: '#ff4fab', g: '#ffd34d' }),
  grey: pal('Grau getigert', '#a4abbd', '#6d748c', '#f6f8ff', { r: '#ee4358', g: '#ffd34d' }), white: pal('Weiß', '#fffaf4', '#ffd9c2', '#ffffff', { e: '#2c6fc4', r: '#ff4fab', g: '#ffd34d' }),
  siam: pal('Siam', '#f7e3c4', '#6b4637', '#fff4e2', { e: '#2f7fd0', r: '#8f5fe0', g: '#ffd34d' }),
}, {
  fur: fur('a'), leg: sock('a', 'w', 3), haunch: art(fur('a'), { px: ['..bb..', '.bbb..', '......', 'wwww..'] }), collar: fur('r'), bell: flat('g'),
  coat: art(fur('a'), { pz: ['..wwww..', '..wwww..', '.wwwwww.', '.wwwwww.', '..wwww..'], px: ['...bb..', '..bbb..', '...b...', '.......', '....bb.', '....bbb'], nz: ['.bb.....', 'bbbb....', '.bb..bb.', '.....bbb'] }),
  head: art(fur('a'), { pz: ['bbb..ww...', 'bbbb.ww...', 'bbb..ww...', 'WE...ww.WE', 'EE..www.EE', '...wwwwww.', 'k.wwwwwwwk', '..wwwwww..'], px: ['...bbb..', '..bbbb..', '...bb...'], py: ['.bbb......', 'bbbbb...bb', 'bbbb.....b', '.bb..ww...'] }),
  snout: art(fur('w'), { pz: ['..nn..', '......', '..kk..'] }), earA: art(fur('b'), { pz: ['...', '.n.', '.n.'] }), earB: art(fur('a'), { pz: ['...', '.n.', '.n.'] }), tail: art(fur('a'), { pz: ['bb', 'bb', '..', '..', 'bb', '..'], px: ['bb', 'bb', '..', '..', 'bb', '..'], nz: ['bb', 'bb', '..', '..', 'bb', '..'] }), tip: fur('w'),
}, [
  { name: 'body', pivot: [0, -4.5, 0], cubes: [c([-2, -4.5, -2], [4, 4.5, 3.5], 'coat'), ...both([0.1, -4.5, 0.8], [1.5, 3, 1.5], 'leg'), ...both([1.2, -4.5, -1.7], [1.5, 2, 3], 'haunch'), c([-1.7, -0.4, -1.6], [3.4, 0.8, 3.4], 'collar'), c([-0.5, -1, 1.7], [1, 1, 0.6], 'bell')] },
  { name: 'head', parent: 'body', pivot: [0, 0, 0], rotation: [0, 0, 7], anim: 'swayz', amp: 5, speed: 0.5, cubes: [c([-2.5, 0.2, -1.8], [5, 4, 4], 'head'), c([-1.5, 0.2, 2.2], [3, 1.5, 0.6], 'snout')] },
  { name: 'earR', parent: 'head', pivot: [1.7, 4.2, 0], rotation: [0, 0, -9], cubes: [c([1, 4.1, -0.5], [1.5, 1.5, 1], 'earB')] },
  { name: 'earL', parent: 'head', pivot: [-1.7, 4.2, 0], rotation: [0, 0, 9], cubes: [c([-2.5, 4.1, -0.5], [1.5, 1.5, 1], 'earA')] },
  { name: 'tail', parent: 'body', pivot: [0, -4, -2], rotation: [-14, 0, 0], anim: 'swayz', amp: 9, speed: 0.8, cubes: [c([-0.5, -4.3, -3], [1, 3, 1], 'tail')] },
  { name: 'tip', parent: 'tail', pivot: [0, -1.4, -2.5], rotation: [30, 0, 0], anim: 'swayz', amp: 12, speed: 0.8, cubes: [c([-0.5, -1.5, -3], [1, 2, 1], 'tail'), c([-0.5, 0.5, -3], [1, 1, 1], 'tip')] },
])

// trots on thick legs, tongue out, one ear flopped over, tail wagging
const wolf = pet('wolf', 'Welpe', {
  default: pal('Grau', '#aeb4c4', '#7c8399', '#fbfbff', { r: '#ee4358', n: '#2a2632', t: '#ff8fa3' }), shiba: pal('Shiba', '#f2a14b', '#d67b2c', '#fff5e6', { r: '#2fa58c', n: '#2a2632', t: '#ff8fa3' }),
  husky: pal('Husky', '#566282', '#3a4360', '#fbfdff', { r: '#3f86f0', e: '#2f8fe0', n: '#23232e', t: '#ff8fa3' }), choco: pal('Schoko', '#8b5a3c', '#65402c', '#f3d6b3', { r: '#ff4fab', n: '#2a1c18', t: '#ff8fa3' }),
}, {
  body: art(sock('a', 'w', 2), { px: ['..bbbbbbbb.', '...bbbbbb..'], py: ['..bbbb..', '..bbbb..', '..bbbb..', '..bbbb..', '..bbbb..', '..bbbb..', '...bb...'] }), chest: fur('w'), leg: sock('a', 'w', 2), collar: fur('r'), tongue: fur('t'),
  head: art(fur('a'), { pz: ['....ww....', '.bb.ww.bb.', '....ww....', 'WE..ww..WE', 'EE..ww..EE', '...wwww...', 'wwwwwwwwww', 'wwwwwwwwww', 'wwwwwwwwww'], px: ['...bbb..', '....bb..', '........', '........', '........', '........', 'ww......', 'www.....', 'wwww....'], py: ['..bbbbbb..', '...bbbb...', '....bb....', '....ww....'] }),
  snout: art(fur('w'), { pz: ['.nnn.', '.nnn.', '..k..'], py: ['.....', '.....', '.nnn.'] }), ear: art(fur('b'), { pz: ['...', '.k.', '.k.', '.k.'] }), tail: art(fur('a'), { py: ['ww', 'ww'] }), tip: fur('w'),
}, [
  { name: 'body', pivot: [0, -1, 0], cubes: [c([-2, -2.8, -3.8], [4, 3.5, 5.5], 'body'), c([-1.2, -2.6, 1.7], [2.4, 2.5, 0.5], 'chest')] },
  { name: 'fr', pivot: [1.2, -2.4, 0.8], rotation: [-20, 0, 0], cubes: [c([0.4, -4.8, 0], [1.6, 2.5, 1.6], 'leg')] }, { name: 'fl', pivot: [-1.2, -2.4, 0.8], rotation: [16, 0, 0], cubes: [c([-2, -4.8, 0], [1.6, 2.5, 1.6], 'leg')] },
  { name: 'br', pivot: [1.2, -2.4, -2.8], rotation: [18, 0, 0], cubes: [c([0.4, -4.8, -3.6], [1.6, 2.5, 1.6], 'leg')] }, { name: 'bl', pivot: [-1.2, -2.4, -2.8], rotation: [-18, 0, 0], cubes: [c([-2, -4.8, -3.6], [1.6, 2.5, 1.6], 'leg')] },
  { name: 'head', parent: 'body', pivot: [0, 0.6, 1], rotation: [0, 0, -5], anim: 'swayz', amp: 8, speed: 0.7, cubes: [c([-2.5, 0, 0], [5, 4.5, 4], 'head'), c([-1.25, 0, 4], [2.5, 1.7, 1.4], 'snout'), c([-0.2, -1, 4.5], [1, 1.2, 0.5], 'tongue'), c([-2.1, -0.6, 0.2], [4.2, 0.8, 2.6], 'collar')] },
  { name: 'earR', parent: 'head', pivot: [1.8, 4.4, 1.6], rotation: [0, 0, -12], cubes: [c([1, 4.3, 1], [1.5, 2, 1], 'ear')] },
  { name: 'earL', parent: 'head', pivot: [-1.8, 4.4, 1.6], rotation: [0, 0, 20], cubes: [c([-2.5, 4.3, 1], [1.5, 1, 1], 'ear')] },
  { name: 'flop', parent: 'earL', pivot: [-2, 5.2, 1.5], rotation: [0, 0, 96], anim: 'swayz', amp: 8, speed: 1.6, cubes: [c([-2.5, 5.1, 1], [1, 1.6, 1], 'ear')] },
  { name: 'tail', parent: 'body', pivot: [0, 0.3, -3.6], rotation: [-34, 0, 0], anim: 'swayz', amp: 24, speed: 3.2, cubes: [c([-0.6, 0, -4.3], [1.2, 2.2, 1.2], 'tail'), c([-0.6, 2.2, -4.3], [1.2, 1.2, 1.2], 'tip')] },
])

// sits up on dark paws, the bushy tail standing beside it. (Asleep in a ring, the white tail tip under the snout looked like a second face.)
const fox = pet('fox', 'Füchschen', {
  default: pal('Rot', '#fb7e2e', '#d95a1c', '#fff4e6', { d: '#4a2b33', n: '#2a1a22' }), snow: pal('Schneefuchs', '#e9f0fb', '#bccbe6', '#ffffff', { d: '#7f8fb5', n: '#2a2a3a' }), sakura: pal('Sakura', '#ff86bf', '#e85a9f', '#fff1f8', { d: '#8f2560', n: '#5a1440' }),
}, {
  body: art(fur('a'), { pz: ['.wwwwww.', '.wwwwww.', '..wwww..', '..wwww..', '...ww...'], nz: ['..bbbb..', '..bbbb..', '...bb...'] }), leg: sock('a', 'd', 3), haunch: art(sock('a', 'd', 1), { px: ['..bb..', '.bb...'] }), tail: art(fur('a'), { nz: ['.bbb.', '.bbb.', '.bbb.'] }), tip: fur('w'),
  ear: art(cap('a', 'd', 1), { pz: ['ddd', '.w.', '.w.', '.w.'] }), snout: art(sock('a', 'w', 2), { pz: ['.nn.', '.nn.'], py: ['....', '....', '.nn.'] }),
  head: art(fur('a'), { pz: ['..........', '..........', '.WE....WE.', '.EE....EE.', 'w........w', 'wwww..wwww', 'wwwwwwwwww'], px: ['........', '........', '........', '........', 'w.......', 'www.....', 'wwww....'], py: ['..........', '...bbbb...', '....bb....'] }),
}, [
  { name: 'body', pivot: [0, -4.5, 0], cubes: [c([-2, -4.5, -2], [4, 4, 3.5], 'body'), ...both([0.2, -4.5, 1], [1.3, 3, 1.5], 'leg'), ...both([1.3, -4.5, -1.6], [1.5, 2, 3], 'haunch')] },
  { name: 'head', parent: 'body', pivot: [0, -0.6, 0], rotation: [0, 0, -5], anim: 'swayz', amp: 5, speed: 0.6, cubes: [c([-2.5, -0.6, -1.7], [5, 3.5, 4], 'head'), c([-1, -0.6, 2.3], [2, 1.5, 1.6], 'snout')] },
  { name: 'earR', parent: 'head', pivot: [1.6, 2.8, 0], rotation: [0, 0, -10], anim: 'swayz', amp: 4, speed: 1.3, cubes: [c([0.8, 2.7, -0.6], [1.5, 2, 1], 'ear')] },
  { name: 'earL', parent: 'head', pivot: [-1.6, 2.8, 0], rotation: [0, 0, 10], cubes: [c([-2.3, 2.7, -0.6], [1.5, 2, 1], 'ear')] },
  { name: 'tail', parent: 'body', pivot: [0.8, -3.8, -1.8], rotation: [0, 0, -34], anim: 'swayz', amp: 9, speed: 0.9, cubes: [c([-0.2, -4.4, -4], [2, 2, 2.2], 'tail'), c([-0.45, -2.6, -4.6], [2.5, 3.5, 2.5], 'tail'), c([-0.2, 0.9, -4.4], [2, 1.5, 2], 'tip')] },
])

// all head and ears, one ear bent, hops
const bunny = pet('bunny', 'Häschen', {
  default: pal('Weiß', '#fdfbff', '#d9dcef', '#ffffff', { n: '#ff93ab' }), brown: pal('Braun', '#c58a5a', '#97623d', '#fbe6cd', { n: '#ff93a0' }), grey: pal('Grau', '#a3a5ba', '#74778f', '#f2f3fb', { n: '#ff9db3' }), salt: pal('Schwarz', '#46415a', '#2f2b40', '#f5f1ff', { n: '#ff8fae' }),
}, {
  body: art(fur('a'), { pz: ['..wwww..', '.wwwwww.', '.wwwwww.', '..wwww..'], px: ['...bbb..', '..bbbb..'] }), foot: sock('a', 'w', 1), puff: fur('w'), ear: art(fur('a'), { pz: ['...', '.n.', '.n.', '.n.', '.n.', '.n.'] }), bend: art(fur('a'), { pz: ['...', '.n.', '.n.'] }),
  head: art(fur('a'), { pz: ['..........', '...bbbb...', '..........', '.W......W.', '.E......E.', '.E..nn..E.', 'kk.wwww.kk', '..wwwwww..'], px: ['..bb....', '.bbb....'], py: ['..........', '..bbbbbb..', '...bbbb...', '...bbbb...'] }),
}, [
  { name: 'body', pivot: [0, -4.4, 0], rotation: [-8, 0, 0], anim: 'bounce', amp: 0.9, speed: 1.4, cubes: [c([-2, -4, -2.6], [4, 3.5, 4], 'body'), ...both([0.9, -4.7, -1.8], [1.6, 1, 3.6], 'foot'), ...both([0.2, -2.6, 1.2], [1.2, 1.8, 1.2], 'foot'), c([-1, -3.6, -3.8], [2, 2, 1.5], 'puff')] },
  { name: 'head', parent: 'body', pivot: [0, -0.8, 0.4], rotation: [8, 0, -4], anim: 'sway', amp: 3, speed: 0.7, cubes: [c([-2.5, -0.8, -1.6], [5, 4, 4], 'head')] },
  { name: 'earR', parent: 'head', pivot: [1.2, 3.2, 0], rotation: [-8, 0, -10], anim: 'swayz', amp: 5, speed: 1.4, cubes: [c([0.5, 3, -0.3], [1.5, 4, 0.8], 'ear')] },
  { name: 'earL', parent: 'head', pivot: [-1.2, 3.2, 0], rotation: [-8, 0, 14], anim: 'swayz', amp: 5, speed: 1.4, cubes: [c([-2, 3, -0.3], [1.5, 2.2, 0.8], 'bend')] },
  { name: 'bend', parent: 'earL', pivot: [-1.9, 5.1, 0], rotation: [0, 0, 100], cubes: [c([-1.9, 5, -0.3], [1.4, 2, 0.8], 'bend')] },
])

// a barrel on four stumps with muddy feet
const pig = pet('pig', 'Schweinchen', {
  default: pal('Rosa', '#ffa9bb', '#f27d99', '#ffc9d4', { n: '#a83a5c', d: '#8a5a44' }), spotted: pal('Gefleckt', '#ffc9c2', '#6d4a55', '#ffe0da', { n: '#a04a5c', d: '#5a3f4a' }), cherry: pal('Kirsche', '#ff72b4', '#e8408f', '#ffa3d0', { n: '#8a1650', d: '#8a1650' }),
}, {
  body: art(fur('a'), { px: ['...........', '...bbb.....', '..bbbbb....', '..bbbb.....', '...bb...bb.', '.......bbb.', '........b..', '...........', 'd..d.....dd', 'dd.dd.d.ddd'], py: ['..........', '......bb..', '.....bbbb.', '......bb..', '..........', '..bb......', '..bb......'], nz: ['..........', '..........', '..bb......', '.bbbb.....'] }),
  leg: sock('a', 'd', 1), head: art(fur('a'), { pz: ['..........', '..........', '..........', 'WE......WE', 'EE......EE', 'kk......kk', '..........'] }), ear: art(fur('b'), { pz: ['....', '.nn.', '....'] }), tail: fur('b'), snout: art(fur('b'), { pz: ['wwwwww', '.n..n.', '.n..n.'] }),
}, [
  { name: 'body', pivot: [0, -1, 0], anim: 'swayz', amp: 2, speed: 1.4, cubes: [c([-2.5, -3.8, -3.8], [5, 5, 5.5], 'body'), ...both([0.8, -4.8, 0], [1.6, 1.4, 1.6], 'leg'), ...both([0.8, -4.8, -3.6], [1.6, 1.4, 1.6], 'leg')] },
  { name: 'head', parent: 'body', pivot: [0, -0.4, 1.6], rotation: [-6, 10, 0], anim: 'sway', amp: 5, speed: 0.6, cubes: [c([-2.5, -2, 1.2], [5, 4, 3], 'head'), c([-1.5, -1.7, 4.2], [3, 1.6, 1], 'snout')] },
  ...pair({ name: 'ear', parent: 'head', pivot: [1.9, 1.9, 3.6], rotation: [38, 0, -10], cubes: [c([0.9, 1.7, 3], [2, 1.5, 0.6], 'ear')] }),
  { name: 'tail', parent: 'body', pivot: [0, 0, -3.8], anim: 'swayz', amp: 22, speed: 2.4, cubes: [c([-0.5, -0.5, -4.8], [1, 0.5, 1], 'tail'), c([0, -0.2, -5.2], [0.5, 1.5, 0.5], 'tail'), c([-1, 0.9, -5.2], [1, 0.5, 0.5], 'tail')] },
])

// broad and calm, a daisy in its mouth, a bell that swings
const cow = pet('cow', 'Kälbchen', {
  default: pal('Braun', '#8f5636', '#fff0dc', '#fff0dc', { n: '#ffb3a8', c: '#f1e2c4', g: '#ffc93c', r: '#d23c3c', l: '#58a83c', f: '#ffffff' }), black: pal('Schwarz-weiß', '#fbfaff', '#332f42', '#ffffff', { n: '#ffb0b8', c: '#eadfc8', g: '#ffc93c', r: '#d23c3c', l: '#58a83c', f: '#ff7f9f' }),
  strawberry: pal('Erdbeere', '#fff0f5', '#ff6f9d', '#ffffff', { n: '#ffa6bd', c: '#ffe3c2', g: '#ffc93c', r: '#4fa85a', l: '#4fa85a', f: '#ffffff' }),
}, {
  body: art(fur('a'), { px: ['..bbbb.....', '..bbbbb....', '...bbbb..bb', '....bb..bbb', '.........bb', 'b..........', 'bb..bb.....', '....bbb....'], py: ['bbb.......', 'bbbb...bb.', '.bb...bbbb', '......bbb.', '..........', '..bb......', '.bbbbb....', '.bbbbb....', '...bb.....'], nz: ['..........', '..bbb.....', '..bbbb..bb', '...bb...bb'] }),
  leg: t => art(sock('a', 'b', 2), { pz: ['...', '...', '...', '...', 'EEE'], px: ['...', '...', '...', '...', 'EEE'], nz: ['...', '...', '...', '...', 'EEE'] })(t), horn: fur('c'), ear: art(fur('a'), { pz: ['....', '.nn.'] }), udder: fur('n'), tail: fur('a'), tuft: fur('b'), strap: fur('r'), bell: fur('g'), stem: fur('l'), petal: flat('f'), pollen: flat('g'),
  head: art(fur('a'), { pz: ['...bb...', '...bb...', '...bbb..', 'WE.bb.WE', 'EE.bb.EE', '...bb...', '........'], px: ['..bbb.', '...bb.'], py: ['........', '..bbbb..', '...bb...'] }), snout: art(fur('n'), { pz: ['.........', '.E.....E.', '.........'] }),
}, [
  { name: 'body', pivot: [0, 0, 0], cubes: [c([-2.5, -2.4, -4], [5, 4, 5.5], 'body'), ...both([0.8, -4.9, -0.2], [1.5, 2.6, 1.5], 'leg'), ...both([0.8, -4.9, -3.8], [1.5, 2.6, 1.5], 'leg'), c([-1, -2.9, -3.2], [2, 0.6, 1.8], 'udder')] },
  { name: 'head', parent: 'body', pivot: [0, 0.8, 1.2], rotation: [6, 0, 0], anim: 'sway', amp: 6, speed: 0.5, cubes: [c([-2, -0.8, 0.8], [4, 3.8, 3], 'head'), c([-2.25, -1.4, 3], [4.5, 1.6, 1.4], 'snout'), ...both([1.2, 2.9, 1.6], [1, 1.2, 1], 'horn'), c([-2.2, -1.5, 0.6], [4.4, 0.7, 1], 'strap')] },
  ...pair({ name: 'ear', parent: 'head', pivot: [2, 1.8, 1.8], rotation: [0, 0, -18], anim: 'swayz', amp: 8, speed: 1.1, cubes: [c([1.9, 1.2, 1.4], [2, 1, 0.8], 'ear')] }),
  { name: 'bell', parent: 'head', pivot: [0, -1.2, 1.2], anim: 'swayz', amp: 14, speed: 0.9, cubes: [c([-0.75, -2.8, 0.6], [1.5, 1.5, 1.2], 'bell')] },
  { name: 'daisy', parent: 'head', pivot: [1.4, -1, 4], rotation: [0, 0, 14], anim: 'bob', amp: 0.25, speed: 2, cubes: [c([1, -1, 4.2], [2.6, 0.5, 0.5], 'stem'), c([3.4, -1.5, 4.2], [0.5, 1.5, 0.5], 'petal'), c([3.9, -1, 4.2], [0.5, 0.5, 0.6], 'pollen'), c([3.9, -0.5, 4.2], [0.5, 0.5, 0.5], 'petal'), c([3.9, -1.5, 4.2], [0.5, 0.5, 0.5], 'petal'), c([4.4, -1, 4.2], [0.5, 0.5, 0.5], 'petal')] },
  { name: 'tail', parent: 'body', pivot: [0, 1.4, -4], rotation: [10, 0, 0], anim: 'swayz', amp: 16, speed: 1.2, cubes: [c([-0.25, -1.4, -4.6], [0.5, 3, 0.5], 'tail'), c([-0.5, -2.6, -4.8], [1, 1.4, 1], 'tuft')] },
])

// a cloud with a small face
const curls = role => t => { const r = t.y >> 1, x = (t.x + (r % 2)) % 3, y = t.y % 2; return tone(lit(t, role), y === 1 && x === 2 ? -0.2 : y === 0 && x === 0 ? 0.12 : 0) }
const sheep = pet('sheep', 'Schäfchen', {
  default: pal('Weiß', '#fff8ee', '#5a4a58', '#ffffff', { n: '#ff9aa6' }), pink: pal('Rosa', '#ff9fc8', '#fbdcc8', '#ffd0e4', { n: '#e8628a' }), black: pal('Schwarz', '#4a4458', '#e6c4a8', '#6a6380', { n: '#d06a78' }), sky: pal('Hellblau', '#8fd0ff', '#fbe3d0', '#c9eaff', { n: '#e8788a' }),
}, {
  wool: curls('a'), leg: art(fur('b'), { pz: ['..', '..', '..', 'EE'], px: ['..', '..', '..', 'EE'], nz: ['..', '..', '..', 'EE'] }), ear: art(fur('b'), { pz: ['....', '.nn.'] }), tail: curls('w'),
  face: art(fur('b'), { pz: ['......', '......', 'WE..WE', 'EE..EE', '......', '..nn..', '......'] }),
}, [
  { name: 'body', pivot: [0, -1, 0], anim: 'bob', amp: 0.25, speed: 0.8, cubes: [c([-3, -3, -3.8], [6, 5, 5.5], 'wool'), c([-2.5, 2, -3.2], [5, 1, 4.3], 'wool'), c([-3.6, -2.4, -3.2], [7.2, 3.6, 4.3], 'wool'), c([-1, -0.6, -5], [2, 1.6, 1.4], 'tail'), ...both([1, -4.9, 0], [1, 2, 1], 'leg'), ...both([1, -4.9, -3], [1, 2, 1], 'leg')] },
  { name: 'head', parent: 'body', pivot: [0, 0.6, 1.4], rotation: [4, -8, 0], anim: 'bob', amp: 0.3, speed: 0.8, cubes: [c([-1.5, -1.8, 1], [3, 3.5, 2.8], 'face'), c([-2, 1.2, 0.8], [4, 1.8, 2.6], 'wool'), c([-1, 2.8, 1.2], [2, 0.8, 1.6], 'wool')] },
  ...pair({ name: 'ear', parent: 'head', pivot: [1.4, 0.9, 2], rotation: [0, 0, -26], anim: 'swayz', amp: 7, speed: 1.2, cubes: [c([1.3, 0.4, 1.6], [2, 1, 0.8], 'ear')] }),
])

// a round ball on two big feet, tuft on top, flapping
const chick = pet('chick', 'Küken', {
  default: pal('Gelb', '#ffd940', '#ff8a2a', '#fff0a0', { d: '#ffd940' }), hen: pal('Huhn', '#fffaf2', '#ffa52e', '#ffffff', { d: '#ee3d50' }), choco: pal('Schoko', '#9c6440', '#ffa52e', '#d9a877', { d: '#6d432c' }),
}, {
  body: art(fur('a'), { pz: ['.........', '.........', '.........', 'WE.....WE', 'EE.....EE', 'kk.....kk', '.wwwwwww.', '.wwwwwww.', '..wwwww..', '.........'] }), beak: art(fur('b'), { pz: ['...', 'nnn'] }), leg: fur('b'), tuft: fur('d'), wing: art(fur('a'), { px: ['......', '......', '.w.w.w', 'w.w.w.'] }), tail: fur('a'),
}, [
  { name: 'body', pivot: [0, -3, 0], rotation: [0, 0, 4], anim: 'bounce', amp: 0.4, speed: 2.2, cubes: [c([-2.25, -3, -2.2], [4.5, 5, 4.5], 'body'), c([-0.75, -0.8, 2.3], [1.5, 1, 1.2], 'beak'), c([-1, -1.6, -3], [2, 1.5, 1], 'tail')] },
  { name: 'tuft', parent: 'body', pivot: [0, 2, 0], rotation: [-14, 0, 0], anim: 'sway', amp: 8, speed: 2.2, cubes: [c([-0.5, 1.9, -0.6], [1, 1.5, 1], 'tuft'), c([-0.5, 1.9, 0.6], [1, 0.9, 1], 'tuft'), c([-0.5, 1.9, -1.6], [1, 0.8, 1], 'tuft')] },
  ...pair({ name: 'wing', parent: 'body', pivot: [2.2, 0.2, 0], rotation: [0, 0, 22], anim: 'swayz', amp: 22, speed: 5, cubes: [c([2.2, -1.8, -1.6], [0.8, 2.2, 3], 'wing')] }),
  ...both([0.4, -4.4, -0.4], [0.5, 1.5, 0.5], 'leg').map((q, i) => ({ name: 'foot' + i, pivot: [0, -3, 0], cubes: [q, i ? flip(c([0.2, -4.8, -0.6], [1.4, 0.5, 2], 'leg')) : c([0.2, -4.8, -0.6], [1.4, 0.5, 2], 'leg')] })),
])

// a fat striped dice that hovers
const bee = pet('bee', 'Bienchen', {
  default: pal('Gelb', '#ffc62e', '#4a2e3a', '#fff1c2', { v: '#e3f4ff' }), sakura: pal('Sakura', '#ff93c8', '#7a1f56', '#ffe3f2', { v: '#fff0fa' }), mint: pal('Minze', '#8fe8bd', '#1f5f56', '#e6fff2', { v: '#ecfffa' }),
}, {
  body: art(fur('a'), { pz: ['.........', '.........', 'EE.....EE', 'EW.....EW', 'EE.....EE', 'kk.EEE.kk', '.........', '.........'], px: Array(8).fill('....bb..bbb'), py: ['bbbbbbbbb', 'bbbbbbbbb', 'bbbbbbbbb', '.........', '.........', 'bbbbbbbbb', 'bbbbbbbbb'], ny: [], nz: Array(8).fill('bbbbbbbbb') }),
  dark: fur('b'), wing: art(flat('v'), { py: ['..w..w.', '..w..w.', '..w..w.'] }), knob: fur('a'),
}, [
  { name: 'body', pivot: [0, 0, 0], rotation: [6, 0, 0], anim: 'bob', amp: 0.9, speed: 1.6, cubes: [c([-2.25, -2, -3], [4.5, 4, 5.5], 'body'), c([-0.5, -0.6, -4], [1, 1, 1], 'dark'), ...both([0.6, -2.9, 0.6], [0.6, 1, 0.6], 'dark'), ...both([0.6, -2.9, -0.8], [0.6, 1, 0.6], 'dark'), ...both([0.6, -2.9, -2.2], [0.6, 1, 0.6], 'dark')] },
  ...pair({ name: 'feeler', parent: 'body', pivot: [1, 1.9, 2], rotation: [32, 0, -14], anim: 'sway', amp: 8, speed: 1.6, cubes: [c([0.8, 1.8, 1.8], [0.5, 1.7, 0.5], 'dark'), c([0.5, 3.3, 1.5], [1, 1, 1], 'knob')] }),
  ...pair({ name: 'wing', parent: 'body', pivot: [0.6, 2, -0.6], rotation: [0, 18, 20], anim: 'swayz', amp: 24, speed: 14, cubes: [c([0.4, 2, -2.4], [3.6, 0.4, 2.6], 'wing')] }),
])

// a wide smile, six frilly gills, swims with its tail
const axolotl = pet('axolotl', 'Axolotl', {
  default: pal('Rosa', '#ffb3d1', '#f0488f', '#ffe3ee', { n: '#f0488f' }), gold: pal('Gold', '#ffd35c', '#ff8a2a', '#fff2c2', { n: '#ff8a2a' }), cyan: pal('Türkis', '#a8efee', '#2596c4', '#ebffff', { n: '#ff93b8' }), wild: pal('Wild', '#8a6a5c', '#d99a5a', '#c9a68c', { n: '#d97a6a' }),
}, {
  body: art(sock('a', 'w', 1), { px: ['.b..b...', '....b.b.'] }), gill: art(fur('b'), { pz: ['....w', 'w.w.w'], nz: ['w....', 'w.w.w'] }), fin: art(fur('b'), { px: ['.a..a..a', 'a..a..a.'] }), leg: fur('a'), foot: fur('b'),
  head: art(fur('a'), { pz: ['............', '............', '.WE......WE.', '.EE......EE.', 'kk..E..E..kk', '.....EE.....', 'wwwwwwwwwwww'], px: ['.....b..', '..b.....'], py: ['.b.......b..', '....b.......', '............', '.........b..'] }),
}, [
  { name: 'body', pivot: [0, -1, 0], rotation: [-10, 0, 0], anim: 'bob', amp: 0.7, speed: 0.8, cubes: [c([-1.5, -2, -3.2], [3, 2.4, 4], 'body'), c([-0.2, 0.4, -3.2], [0.4, 1, 4], 'fin')] },
  { name: 'head', parent: 'body', pivot: [0, -0.8, 0.6], rotation: [8, 0, 0], anim: 'sway', amp: 4, speed: 0.8, cubes: [c([-3, -2.3, 0.6], [6, 3.5, 3.8], 'head')] },
  ...[[1, 42], [-0.4, 8], [-1.7, -24]].flatMap(([y, r], i) => pair({ name: `gill${i}`, parent: 'head', pivot: [2.9, y, 1.4], rotation: [0, 26, r], anim: 'swayz', amp: 10, speed: 0.9 + i * 0.1, cubes: [c([2.8, y - 0.5, 1.2], [2.4, 1, 0.5], 'gill')] })),
  ...pair({ name: 'arm', parent: 'body', pivot: [1.4, -1.6, 0], rotation: [0, 20, -28], anim: 'swayz', amp: 16, speed: 1.1, cubes: [c([1.3, -2.1, -0.5], [1.6, 0.9, 1], 'leg'), c([2.9, -2.1, -0.6], [0.6, 0.9, 1.2], 'foot')] }),
  ...pair({ name: 'leg', parent: 'body', pivot: [1.4, -1.6, -2.4], rotation: [0, 34, -28], anim: 'swayz', amp: 16, speed: 1.1, cubes: [c([1.3, -2.1, -2.9], [1.5, 0.9, 1], 'leg'), c([2.8, -2.1, -3], [0.6, 0.9, 1.2], 'foot')] }),
  { name: 'tail', parent: 'body', pivot: [0, -0.8, -3], rotation: [12, 0, 0], anim: 'swayz', amp: 12, speed: 1.6, cubes: [c([-0.8, -1.7, -5], [1.6, 1.8, 2], 'body'), c([-0.25, -2.4, -7.4], [0.5, 3.4, 4], 'fin')] },
])

// sits on its bottom and chews bamboo
const panda = pet('panda', 'Panda', {
  default: pal('Schwarz-weiß', '#fdfbff', '#38334a', '#ffffff', { n: '#38334a', g: '#8ccf45', l: '#4f9a35' }), brown: pal('Braun', '#fbeed9', '#8a5a40', '#fff8ec', { n: '#5a3a2c', g: '#8ccf45', l: '#4f9a35' }), rose: pal('Rosa', '#fff2f8', '#ff6fae', '#ffffff', { n: '#a83070', e: '#5a1440', g: '#8ccf45', l: '#4f9a35' }),
}, {
  body: cap('a', 'b', 3), dark: fur('b'), pad: art(fur('b'), { pz: ['.n.n', '....', '.nn.', '.nn.'].map(r => r.replace(/n/g, 'k')) }), cane: art(fur('g'), { pz: ['ll', '..', '..', 'll', '..', '..', 'll', '..', '..', 'll'], px: ['ll', '..', '..', 'll', '..', '..', 'll', '..', '..', 'll'] }), leaf: fur('l'), ear: fur('b'), puff: fur('b'),
  head: art(fur('a'), { pz: ['............', '............', '..bb....bb..', '.bWE....WEb.', '.bEE....EEb.', '.bb......bb.', '...wwwwww...', 'kk.wwwwww.kk', '............'] }), snout: art(fur('w'), { pz: ['.nn.', '....', '.nn.'] }),
}, [
  { name: 'body', pivot: [0, -4, 0], cubes: [c([-2.5, -4.7, -2.4], [5, 4.5, 4], 'body'), c([-0.7, -4, -3.2], [1.5, 1.5, 1], 'puff')] },
  ...pair({ name: 'foot', parent: 'body', pivot: [1.6, -4, 1.4], rotation: [0, 14, 0], cubes: [c([0.8, -4.7, 1], [2, 2, 2.4], 'pad')] }),
  { name: 'head', parent: 'body', pivot: [0, -0.4, 0], rotation: [0, 0, -5], anim: 'sway', amp: 5, speed: 1.8, cubes: [c([-3, -0.3, -1.9], [6, 4.5, 4], 'head'), c([-1, 0, 2.1], [2, 1.5, 0.7], 'snout'), ...both([1.7, 3.7, -0.6], [1.5, 1.4, 1], 'ear')] },
  { name: 'armR', parent: 'body', pivot: [2.3, -0.9, 0.4], rotation: [-6, -18, 0], cubes: [c([1.8, -2.4, 0.2], [1.5, 1.6, 3], 'dark')] },
  { name: 'armL', parent: 'body', pivot: [-2.3, -0.9, 0.4], rotation: [44, 0, -12], anim: 'sway', amp: 7, speed: 1.8, cubes: [c([-3.3, -2.4, 0], [1.5, 1.6, 2.6], 'dark')] },
  { name: 'bamboo', parent: 'armR', pivot: [2.4, -1.4, 2.8], rotation: [0, 0, 22], cubes: [c([2, -3.8, 2.4], [1, 5.5, 1], 'cane'), c([2.9, 0.6, 2.7], [1.6, 0.7, 0.5], 'leaf'), c([0.6, 1.4, 2.7], [1.5, 0.7, 0.5], 'leaf')] },
])

// flat and wide, big eyes on top, a throat that pumps
const frog = pet('frog', 'Fröschlein', {
  default: pal('Grün', '#7fd04a', '#3f9440', '#f1fbc4', { n: '#ff8f7a' }), orange: pal('Orange', '#ff9a3c', '#d8601c', '#fff0c4', { n: '#ff5f4a' }), white: pal('Hell', '#f3e6cc', '#c4a67c', '#ffffff', { n: '#ff9a9a' }), rose: pal('Rosa', '#ff8fc0', '#e0508f', '#ffe9f3', { n: '#e0407f' }),
}, {
  body: art(sock('a', 'w', 1), { py: ['...b.....b..', '..bbb...bb..', '...b........', '......bb....', '.b...bbbb...', '......bb..b.'], px: ['..bb....', '..bb..b.'] }), leg: art(fur('a'), { px: ['.b..b.', '.bb.b.'] }), toe: fur('b'), throat: fur('w'),
  head: art(sock('a', 'w', 2), { pz: ['............', '....b..b....', 'kk........kk', 'bbbbbbbbbbbb'], px: ['........', '........', 'k.......', 'bbbb....'], py: ['....bb......', '...bbbb.....', '....bb......'] }), bump: art(fur('a'), { pz: ['....', 'WEE.', 'EEE.', '....'], px: ['....', 'WE..', 'EE..', '....'] }),
}, [
  { name: 'body', pivot: [0, -4, 0], rotation: [-16, 0, 0], cubes: [c([-2.5, -4.3, -3.2], [5, 2.5, 4], 'body')] },
  { name: 'head', parent: 'body', pivot: [0, -3, 0.4], rotation: [10, 0, 0], cubes: [c([-3, -4, 0], [6, 2.7, 3.8], 'head'), ...both([1, -1.4, 1.2], [2, 1.9, 2], 'bump')] },
  { name: 'throat', parent: 'head', pivot: [0, -3.6, 2], anim: 'bob', amp: 0.35, speed: 2.6, cubes: [c([-2, -4.6, 0.8], [4, 1, 2.6], 'throat')] },
  ...pair({ name: 'hind', pivot: [2.2, -3.6, -2], rotation: [0, 20, 0], cubes: [c([1.9, -4.4, -3.4], [1.7, 2.4, 3], 'leg'), c([2.1, -5, -2.4], [2, 0.6, 3.2], 'toe')] }),
  ...pair({ name: 'front', pivot: [2, -3.4, 1.2], rotation: [0, 0, 8], cubes: [c([1.8, -4.6, 0.8], [1.2, 2.2, 1.2], 'leg'), c([1.4, -5, 0.8], [2, 0.6, 1.8], 'toe')] }),
])

// a tall shell with a sprout on it, paddling through the air
const turtle = pet('turtle', 'Schildkröte', {
  default: pal('Grün', '#9be07a', '#3f9a62', '#ffeeb0', { d: '#2a6f50', l: '#c4f05a', n: '#ff93a6' }), sea: pal('Meer', '#8fe6df', '#2f7fc4', '#fff6d6', { d: '#1f5596', l: '#ff9ac4', n: '#ff93a6' }), rose: pal('Rosa', '#ffc4dc', '#e8579a', '#fff4e0', { d: '#a82a68', l: '#8fd86a', n: '#f0608f' }),
}, {
  belly: fur('w'), skin: art(fur('a'), { py: ['.b..b..b', '...b..b.'] }), rim: fur('w'), leaf: fur('l'), stem: fur('d'),
  shell: art(fur('b'), { py: ['............', '.ddd.ddd.dd.', '.d.d.d.d.d..', '............', 'dd.ddd.ddd.d', '.d.d.d.d.d..', '............', '.ddd.ddd.dd.', '.d.d.d.d.d..'], px: ['..d....d....', '.ddd..ddd..d', '..d....d....', 'd...dd...dd.'], pz: ['..d....d....', '.ddd..ddd..d', '..d....d....', 'd...dd...dd.'], nz: ['..d....d....', '.ddd..ddd..d', '..d....d....', 'd...dd...dd.'] }),
  head: art(fur('a'), { pz: ['.......', '.......', 'WE...WE', 'EE...EE', 'kk...kk', '..EEE..', 'wwwwwww'], px: ['..b...', '.bb...'], py: ['..b.b..', '...b...'] }),
}, [
  { name: 'body', pivot: [0, -1, 0], rotation: [-9, 0, 0], anim: 'bob', amp: 0.6, speed: 0.6, cubes: [c([-2.5, -2.6, -3.4], [5, 1, 5.4], 'belly'), c([-3.2, -1.7, -3.9], [6.4, 1, 6.4], 'rim'), c([-2.8, -0.7, -3.5], [5.6, 2, 5.6], 'shell'), c([-2, 1.3, -2.7], [4, 1, 4], 'shell')] },
  { name: 'sprout', parent: 'body', pivot: [0, 2.3, -0.7], anim: 'swayz', amp: 10, speed: 0.9, cubes: [c([-0.25, 2.2, -1], [0.5, 1.4, 0.5], 'stem'), c([0, 3.4, -1.2], [1.8, 0.6, 1], 'leaf'), c([-1.7, 3.1, -1.2], [1.7, 0.6, 1], 'leaf')] },
  { name: 'head', parent: 'body', pivot: [0, -1, 2.4], rotation: [6, 0, 0], anim: 'sway', amp: 7, speed: 0.6, cubes: [c([-1.75, -1.9, 2.4], [3.5, 3.4, 3], 'head')] },
  ...pair({ name: 'flipper', parent: 'body', pivot: [2.6, -1.8, 1.4], rotation: [0, 18, -14], anim: 'swayz', amp: 26, speed: 1, cubes: [c([2.4, -2.2, 0.2], [3.8, 0.7, 1.9], 'skin')] }),
  ...pair({ name: 'foot', parent: 'body', pivot: [2, -1.8, -2.8], rotation: [0, 48, -10], anim: 'swayz', amp: 14, speed: 1, cubes: [c([1.8, -2.2, -3.6], [2.2, 0.7, 1.5], 'skin')] }),
])

// on four legs like a cat, wings folded on the back; every few seconds it rears up and spits a flame
const dragon = pet('dragon', 'Mini-Drache', {
  default: pal('Ender', '#4a3f63', '#2c2540', '#c7a4ff', { d: '#a066ff', e: '#f06cff', n: '#1d1826', h: '#efe4ff', f: '#c04dff', g: '#ffd0ff' }), blossom: pal('Kirschdrache', '#ff8fc0', '#d8508f', '#fff0f7', { d: '#c8357c', e: '#5a1438', n: '#8a1f58', h: '#fff6d9', f: '#ff5aa8', g: '#fff0c8' }),
  fire: pal('Feuer', '#dc432c', '#8f1f1c', '#ffce78', { d: '#ff9a2e', e: '#ffe45c', n: '#5a1614', h: '#ffeec4', f: '#ff7a1c', g: '#fff27a' }), storm: pal('Sturm', '#4f72a6', '#2b4268', '#dcebfa', { d: '#7fdcff', e: '#eaffff', n: '#1b2b46', h: '#f2fbff', f: '#4fc4ff', g: '#f0ffff' }),
  jade: pal('Jade', '#3fb478', '#1f6f4c', '#ecfacc', { d: '#ffd05c', e: '#173322', n: '#124030', h: '#fff2c0', f: '#6bea5a', g: '#f8ffb0' }),
}, {
  hide: art(cap('a', 'b', 1), { px: ['..b...b..b', '.b.b.b.b..', '..b...b...', '..........', 'wwwwwwwwww', 'wwwwwwwwww'], pz: ['........', '..wwww..', '..wwww..', '..wwww..', '.wwwwww.', '.wwwwww.'], ny: Array(12).fill('wwwwwwwwww') }),
  neck: art(fur('a'), { pz: ['wwww', 'bwwb', 'wwww', 'bwwb', 'wwww'], px: ['.b...', '...b.'] }), spike: fur('d'), horn: cap('h', 'd', 1), leg: art(fur('a'), { pz: ['....', '....', '....', '....', 'hbhb'] }), thigh: art(fur('a'), { px: ['.bb...', 'b..b..', '......', '..b...', '......'] }),
  head: art(fur('a'), { pz: ['b..bb..b', '........', 'dd....dd', 'EW....WE', 'EE....EE', 'k......k'], px: ['..b.....', '....b.b.', 'dd......', 'WE...b..', 'EE......', 'k.......'], py: ['..b..b..', '........', '.b.bb.b.', '...bb...'] }),
  snout: art(fur('a'), { pz: ['n..n', '....'], py: ['....', '.bb.'] }), jaw: fur('w'), bone: fur('b'), lid: fur('b'), web: t => tone(t.P.d, t.x % 3 === 0 ? -0.35 : 0.14 - 0.3 * (t.y / Math.max(1, t.h))), tip: fur('d'), flame: flat('f'), core: flat('g'),
}, [
  { name: 'body', pivot: [0, -2, 0], cubes: [c([-2, -3.4, -2.8], [4, 3.4, 5.4], 'hide'), c([-0.25, 0, -2.4], [0.5, 1, 1], 'spike'), c([-0.25, 0, -0.8], [0.5, 1, 1], 'spike'), c([-0.25, 0, 0.8], [0.5, 1, 1], 'spike')] },
  ...pair({ name: 'front', parent: 'body', pivot: [1.4, -2.6, 1.8], anim: 'walk', amp: 34, cubes: [c([0.9, -5, 1], [1.4, 3, 1.5], 'leg'), c([0.8, -5, 1.9], [1.6, 0.8, 1.2], 'leg')] }),
  ...pair({ name: 'hind', parent: 'body', pivot: [1.6, -2.2, -1.8], anim: 'walk', amp: -34, cubes: [c([1.1, -3.6, -3.1], [1.5, 2.5, 2.7], 'thigh'), c([1.2, -5, -2.9], [1.2, 1.6, 1.4], 'leg'), c([1.1, -5, -2.2], [1.5, 0.8, 1.6], 'leg')] }),
  { name: 'neck', parent: 'body', pivot: [0, -1.2, 2], rotation: [24, 0, 0], anim: 'sway', amp: 5, speed: 0.7, cubes: [c([-1, -1.8, 1.2], [2, 4, 2], 'neck'), c([-0.25, 0, 0.6], [0.5, 1.2, 0.8], 'spike')] },
  { name: 'head', parent: 'neck', pivot: [0, 1.8, 2.2], rotation: [-24, 0, 0], anim: 'look', amp: 24, cubes: [c([-2, 1.4, 0.8], [4, 3.2, 4], 'head'), c([-1.25, 1.9, 4.8], [2.5, 1.1, 1.8], 'snout'), c([-0.25, 4.5, 1.4], [0.5, 1, 1.4], 'spike'), ...both([2, 2.2, 1], [1.2, 1.2, 0.4], 'web')] },
  { name: 'jaw', parent: 'head', pivot: [0, 1.9, 4.6], rotation: [8, 0, 0], anim: 'sway', amp: 7, speed: 0.6, cubes: [c([-1, 1.4, 4.6], [2, 0.5, 1.7], 'jaw')] },
  { name: 'lids', parent: 'head', pivot: [0, 3, 4.8], anim: 'blink', cubes: both([1, 1.95, 4.75], [1.05, 1.15, 0.15], 'lid') },
  ...pair({ name: 'horn', parent: 'head', pivot: [1.4, 4.4, 1.6], rotation: [-48, 0, -12], cubes: [c([1, 4.2, 1.2], [0.9, 2.6, 0.9], 'horn')] }),
  { name: 'flame', parent: 'head', pivot: [0, 2.1, 6.8], anim: 'breath', cubes: [c([-0.6, 1.6, 6.8], [1.2, 1.2, 1.6], 'core', { glow: true }), c([-1.1, 1.1, 8.2], [2.2, 2.2, 2], 'flame', { glow: true }), c([-0.6, 1.6, 10], [1.2, 1.2, 1.8], 'flame', { glow: true })] },
  ...pair({ name: 'wing', parent: 'body', pivot: [1.4, -0.4, 1], rotation: [0, -14, 48], anim: 'swayz', amp: 15, speed: 1.3, cubes: [c([1.4, -0.7, 0.4], [4.4, 0.7, 0.7], 'bone'), c([1.6, -0.5, -3], [4, 0.3, 3.5], 'web')] }),
  ...['R', 'L'].map(s => { const r = s === 'R', q = [c([5.6, -0.6, 0.4], [3, 0.5, 0.5], 'bone'), c([5.6, -0.5, -2.4], [2.6, 0.3, 2.9], 'web')]; return { name: 'tip' + s, parent: 'wing' + s, pivot: [r ? 5.7 : -5.7, -0.4, 0.6], rotation: [0, r ? 24 : -24, r ? -74 : 74], anim: 'swayz', amp: r ? 9 : -9, speed: 1.3, cubes: r ? q : q.map(flip) } }),
  { name: 'tail', parent: 'body', pivot: [0, -1.6, -2.6], rotation: [-14, 0, 0], anim: 'look', amp: 15, speed: 1.7, cubes: [c([-0.9, -2.6, -5.2], [1.8, 1.8, 2.8], 'neck'), c([-0.25, -0.9, -4.4], [0.5, 0.8, 1], 'spike')] },
  { name: 'whip', parent: 'tail', pivot: [0, -1.8, -5], rotation: [24, 0, 0], anim: 'look', amp: 22, speed: 1.7, cubes: [c([-0.5, -2.3, -8], [1, 1, 3.2], 'neck'), c([-1.3, -2, -10], [2.6, 0.5, 2.2], 'tip')] },
])

// chubby, with a fish under its arm; waddles, flaps when it is happy, and goes down on its belly when you sprint
const penguin = pet('penguin', 'Pinguin', {
  default: pal('Polar', '#33405c', '#1f2940', '#ffffff', { n: '#ff9f2e', r: '#e23a54', y: '#ffd76a', s: '#8fb8d8' }), blossom: pal('Blüte', '#f585b6', '#d85590', '#fff7fb', { n: '#ffb84a', r: '#ffffff', y: '#ffe3ef', s: '#a8d8c8' }),
  ice: pal('Eis', '#4f98de', '#2f68b0', '#f4fbff', { n: '#ffc04a', r: '#36e0d0', y: '#c8ecff', s: '#ffb0a0' }), king: pal('Königspinguin', '#24242e', '#14141c', '#fff6dc', { n: '#ffb020', r: '#7a3ae0', y: '#ffb020', s: '#9ab4c8' }), baby: pal('Küken', '#b9bfce', '#8b93a8', '#ffffff', { n: '#4a4458', r: '#4fb5a0', y: '#ffffff', s: '#e8a070' }),
}, {
  coat: art(cap('a', 'b', 1), { pz: ['...wwwwww...', '..wwwwwwww..', '.wwwwwwwwww.', '.wwwwwwwwww.', '.wwwwwwwwww.', '.wwwwwwwwww.', '.wwwwwwwwww.', '..wwwwwwww..'], nz: ['............', '....b..b....', '..b......b..', '....b..b....'] }),
  hip: art(fur('a'), { pz: ['wwwwwwww', 'wwwwwwww'] }), fin: sock('a', 'b', 2), foot: art(fur('n'), { py: ['....', '....', '....', 'n.n.'] }), beak: fur('n'), open: fur('r'), scarf: t => lit(t, t.x % 4 < 2 ? 'r' : 'w'), tail: fur('b'), tuft: fur('b'), lid: fur('w'),
  head: art(cap('a', 'b', 1), { pz: ['............', '...aa..aa...', '..wwwaawww..', '.wWEwaawWEw.', '.wEEwwwwEEw.', '.wEEwwwwEEw.', '.kkwwwwwwkk.', 'y.wwwwwwww.y'], px: ['..........', '..........', '..........', '..........', '..........', 'yy........', 'yyy.......', 'yyy.......'] }),
  fish: art(fur('s'), { px: ['E.....', '.b.b..'] }), finny: fur('s'),
}, [
  { name: 'body', pivot: [0, -4.4, 0], cubes: [c([-3, -4.4, -2.3], [6, 4.2, 4.6], 'coat'), c([-2.2, -4.8, -1.8], [4.4, 0.5, 3.6], 'hip'), c([-0.9, -4.3, -3.4], [1.8, 1, 1.2], 'tail')] },
  { name: 'scarf', parent: 'body', pivot: [0, -0.4, 0], cubes: [c([-2.8, -0.5, -2.2], [5.6, 1, 4.6], 'scarf')] },
  { name: 'ends', parent: 'scarf', pivot: [1.4, -0.2, -2.2], rotation: [16, 0, 0], anim: 'sway', amp: 14, speed: 1.6, cubes: [c([0.8, -2.8, -2.8], [1.2, 2.8, 0.5], 'scarf'), c([2.1, -2.2, -2.8], [1, 2.2, 0.5], 'scarf')] },
  { name: 'head', parent: 'body', pivot: [0, 0.3, 0], anim: 'look', amp: 26, speed: 1.2, cubes: [c([-3, 0.4, -2.4], [6, 4, 4.8], 'head'), c([-0.8, 1.5, 2.3], [1.6, 0.6, 1.5], 'beak')] },
  { name: 'beak', parent: 'head', pivot: [0, 1.5, 2.3], rotation: [10, 0, 0], anim: 'sway', amp: 14, speed: 1.4, cubes: [c([-0.6, 1.05, 2.3], [1.2, 0.45, 1.1], 'open')] },
  { name: 'lids', parent: 'head', pivot: [0, 2, 2.4], anim: 'blink', speed: 0.8, cubes: both([1, 1.4, 2.35], [1.05, 1.55, 0.15], 'lid') },
  { name: 'tuft', parent: 'head', pivot: [0, 4.3, -0.4], rotation: [-18, 0, 0], anim: 'sway', amp: 12, speed: 1.5, cubes: [c([-0.25, 4.2, -0.6], [0.5, 1.5, 0.6], 'tuft'), c([-1, 4.2, -0.5], [0.5, 0.9, 0.5], 'tuft'), c([0.5, 4.2, -0.5], [0.5, 1.1, 0.5], 'tuft')] },
  // One fin waves, the other holds the fish.
  { name: 'wave', parent: 'body', pivot: [-3, -0.8, 0], rotation: [0, 0, -34], anim: 'swayz', amp: 38, speed: 3.2, cubes: [c([-3.7, -4.2, -1.1], [0.7, 3.6, 2.2], 'fin')] },
  { name: 'hold', parent: 'body', pivot: [3, -0.8, 0], rotation: [-42, 0, 16], anim: 'sway', amp: 6, speed: 0.8, cubes: [c([3, -4.2, -1.1], [0.7, 3.6, 2.2], 'fin')] },
  { name: 'fish', parent: 'body', pivot: [3.6, -2.4, 2.4], rotation: [0, 8, 6], anim: 'look', amp: 8, speed: 4, cubes: [c([3, -3.2, 0.6], [0.8, 1.5, 3.2], 'fish')] },
  { name: 'fishtail', parent: 'fish', pivot: [3.4, -2.4, 0.6], anim: 'look', amp: 30, speed: 8, cubes: [c([3.25, -3.4, -0.8], [0.35, 1.9, 1.4], 'finny')] },
  { name: 'footR', pivot: [1.5, -4.4, 0], rotation: [0, 12, 0], anim: 'walk', amp: 30, cubes: [c([0.5, -5, -0.6], [2, 0.6, 3.2], 'foot')] },
  { name: 'footL', pivot: [-1.5, -4.4, 0], rotation: [0, -12, 0], anim: 'walk', amp: -30, cubes: [c([-2.5, -5, -0.6], [2, 0.6, 3.2], 'foot')] },
])

// all eyes: a round head that turns a long way, feathers in two tones
const owl = pet('owl', 'Eule', {
  default: pal('Waldkauz', '#a8744a', '#6f4529', '#f7e6c8', { n: '#ffa12e', y: '#ffc928', e: '#221510' }), snow: pal('Schneeeule', '#f6f3f0', '#b9b4c4', '#ffffff', { n: '#5a5568', y: '#ffd23f', e: '#1d1a26' }),
  night: pal('Nacht', '#4a4c7a', '#2f3058', '#b9b4e8', { n: '#ffb74a', y: '#7fe9ff', e: '#141226' }), rose: pal('Rosa', '#ff9ccb', '#d9569a', '#fff0f7', { n: '#ffb03a', y: '#fff06a', e: '#3a1230' }),
}, {
  coat: art(fur('a'), { pz: ['..wwwwww..', '.wbwwbwww.', '.wwwwwwww.', '.wwbwwbww.', '.wwwwwwww.', '.wbwwbwww.', '..wwwwww..'], nz: ['..b....b..', '....b.....', '.b.....b..', '....b.....'] }), wing: art(fur('b'), { px: ['......', '..a...', '...a..', '.a..a.', '..a...', '...a..'] }), claw: flat('n'), beak: fur('n'), tuft: fur('b'), tail: fur('b'),
  head: art(fur('a'), { pz: ['bb........bb', '.bbb....bbb.', '.wyyyw.wyyyw', '.yWEyw.wyWEy', '.yEEyw.wyEEy', '.wyyyw.wyyyw', '..www...www.'], py: ['............', '..b......b..', '....b..b....', '............', '..b......b..'], nz: ['............', '..b...b...b.', '............', '....b...b...'] }),
}, [
  { name: 'body', pivot: [0, -4, 0], cubes: [c([-2.5, -4, -1.8], [5, 4.6, 3.6], 'coat'), ...both([0.5, -4.6, 0.3], [1.3, 0.7, 1.9], 'claw')] },
  { name: 'tail', parent: 'body', pivot: [0, -3, -1.7], rotation: [28, 0, 0], anim: 'sway', amp: 6, speed: 0.7, cubes: [c([-1.3, -5.6, -2.4], [2.6, 2.9, 0.7], 'tail')] },
  { name: 'head', parent: 'body', pivot: [0, 0.4, 0], anim: 'swayz', amp: 13, speed: 0.45, cubes: [c([-3, 0.5, -2], [6, 3.6, 4], 'head'), c([-0.5, 1, 1.9], [1, 1.3, 0.9], 'beak')] },
  ...pair({ name: 'tuft', parent: 'head', pivot: [2.4, 4, 0.6], rotation: [0, 0, -24], cubes: [c([1.8, 3.8, 0], [1.1, 1.7, 1.1], 'tuft')] }),
  ...pair({ name: 'wing', parent: 'body', pivot: [2.5, 0.2, 0], rotation: [0, 0, 7], anim: 'swayz', amp: 7, speed: 0.9, cubes: [c([2.4, -3.8, -1.5], [0.8, 4, 3], 'wing')] }),
])

// no feet at all: a floating sheet with a ragged hem and a wide grin
const ghost = pet('ghost', 'Gespenst', {
  default: pal('Weiß', '#f4f2ff', '#c9c4ec', '#ffffff', { n: '#ff9fc4', e: '#2a2440' }), rose: pal('Rosa', '#ffc0de', '#f58abf', '#fff0f8', { n: '#ff5fa8', e: '#571a3c' }),
  lime: pal('Limette', '#c4f58a', '#86cf4a', '#f3ffe0', { n: '#ff9f7a', e: '#24401a' }), shadow: pal('Schatten', '#4b4560', '#2f2a42', '#7a7298', { n: '#ff4fab', e: '#ff8fd0' }),
}, {
  sheet: art(fur('a'), { pz: ['............', '............', '..WE....WE..', '..EE....EE..', '..EE....EE..', 'kk........kk', '...E....E...', '....EEEE....', '.....nn.....', '............'], px: ['..........', '..........'] }),
  crown: fur('w'), hem: sock('a', 'b', 1), arm: sock('a', 'b', 1), wisp: fur('b'),
}, [
  { name: 'body', pivot: [0, 0, 0], rotation: [4, 0, 0], anim: 'bob', amp: 0.8, speed: 0.8, cubes: [c([-3, -2, -2.5], [6, 5, 5], 'sheet'), c([-2.4, 2.9, -2], [4.8, 0.9, 4], 'crown')] },
  ...[[-3, 1.7], [-1.45, 1], [0, 2], [1.5, 1.2]].map(([x, h], i) => ({ name: 'hem' + i, parent: 'body', pivot: [x + 0.7, -2, 1.8], anim: 'sway', amp: 10, speed: 0.8 + i * 0.2, cubes: [c([x, -2 - h, 1], [1.5, h + 0.2, 1.5], 'hem')] })),
  ...[[-3, 1.4], [-1.2, 2.2], [1, 1.5]].map(([x, h], i) => ({ name: 'back' + i, parent: 'body', pivot: [x + 1, -2, -1.8], anim: 'sway', amp: 12, speed: 0.7 + i * 0.25, cubes: [c([x, -2 - h, -2.5], [2, h + 0.2, 1.6], 'hem')] })),
  ...pair({ name: 'arm', parent: 'body', pivot: [3, 0.6, 0.8], rotation: [0, -24, 24], anim: 'swayz', amp: 14, speed: 0.9, cubes: [c([2.9, -0.3, 0], [2.2, 1.3, 1.5], 'arm')] }),
])

// calm above all: a long barrel of a body, half-closed eyes and a mandarin balanced on the head
const capybara = pet('capybara', 'Capybara', {
  default: pal('Braun & Mandarine', '#b07a48', '#7c5030', '#d6a877', { n: '#4a2f22', o: '#ff9a2e', l: '#5fbf4a' }), cream: pal('Creme & Pfirsich', '#ecd2a8', '#c09a6c', '#fff1d8', { n: '#7a5340', o: '#ff9f8a', l: '#6fc45a' }),
  dark: pal('Dunkel & Zitrone', '#6a4a3a', '#45302a', '#94705a', { n: '#241a1a', o: '#ffd83a', l: '#5fbf4a' }), rose: pal('Rosa & Kirsche', '#ffb0cb', '#e0709c', '#ffe6f0', { n: '#a8406c', o: '#e8264a', l: '#5fbf4a' }),
}, {
  body: art(sock('a', 'b', 1), { px: ['.............', '..b....b.....', '.....b....b..', '.b.......b...', '....b........', '.bbbb...bbb..', 'bbbbbbbbbbbbb'], py: ['...b....', '......b.', '.b......', '....b...', '......b.', '..b.....', '.....b..'] }),
  leg: sock('b', 'n', 1), ear: art(fur('b'), { pz: ['..', 'n.'] }), fruit: art(fur('o'), { py: ['....', '.ll.', '.ll.', '....'], pz: ['W...', '....', '....'] }), leaf: fur('l'), rump: fur('b'),
  head: art(fur('a'), { pz: ['........', 'bb....bb', 'WE....WE', '........', '........', '........'], px: ['.........', 'bbb......', 'WE.......', '.........', 'k........', '.........'] }),
  snout: art(fur('w'), { pz: ['bbbbbb', '.n..n.', '......', '..nn..'], px: ['b..', '...', '...', '...'] }),
}, [
  { name: 'body', pivot: [0, -3, 0], anim: 'bob', amp: 0.25, speed: 0.5, cubes: [c([-2, -3.9, -4], [4, 3.6, 6.5], 'body'), c([-1.7, -3.3, -4.5], [3.4, 2.6, 0.6], 'rump'), ...both([0.7, -5, 1], [1.2, 1.3, 1.2], 'leg'), ...both([0.7, -5, -3.6], [1.2, 1.3, 1.3], 'leg')] },
  { name: 'head', parent: 'body', pivot: [0, -1, 2], anim: 'sway', amp: 3, speed: 0.4, cubes: [c([-2, -1.8, 1.2], [4, 3, 4.5], 'head'), c([-1.5, -1.9, 5.2], [3, 2, 1.3], 'snout')] },
  ...pair({ name: 'ear', parent: 'head', pivot: [1.6, 1.2, 1.8], rotation: [0, 0, -10], anim: 'swayz', amp: 9, speed: 1.7, cubes: [c([1.1, 1, 1.5], [1, 1, 0.5], 'ear')] }),
  { name: 'fruit', parent: 'head', pivot: [0, 1.2, 3.2], anim: 'swayz', amp: 4, speed: 0.7, cubes: [c([-1, 1.2, 2.2], [2, 1.5, 2], 'fruit'), c([0, 2.7, 3], [1.2, 0.4, 0.8], 'leaf')] },
])

// far too many treats: a ball with a face, the belly rests on the floor and the paws rest on the belly
const fatcat = pet('fat_cat', 'Dicke Katze', {
  default: pal('Orange', '#f5a043', '#cf6f22', '#fff3e0', { r: '#35b5a6', g: '#ffd34d' }), grey: pal('Grau getigert', '#a4abbd', '#6d748c', '#f6f8ff', { r: '#ee4358', g: '#ffd34d' }),
  black: pal('Schwarz', '#3c3748', '#2a2636', '#5a5368', { e: '#ffcf3f', r: '#ff4fab', g: '#ffd34d' }), white: pal('Weiß', '#fffaf4', '#ffd9c2', '#ffffff', { e: '#2c6fc4', r: '#ff4fab', g: '#ffd34d' }),
}, {
  fur: fur('a'), paw: sock('a', 'w', 2), toes: art(fur('w'), { pz: ['....', '.n..', '....'] }), collar: fur('r'), bell: flat('g'),
  belly: art(fur('a'), { pz: ['....wwwwwwww....', '...wwwwwwwwww...', '..wwwwwwwwwwww..', '..wwwwwwwwwwww..', '..wwwwwwwwwwww..', '..wwwwwwnwwwww..', '..wwwwwwwwwwww..', '...wwwwwwwwww...', '....wwwwwwww....'],
    px: ['..bbb...bbb....', '..bbb...bbb....', '...bb....bb....', '...............', '..bbb...bbb....', '..bbb...bbb....', '...bb....bb....'], nz: ['...bbbbbbbbbb...', '................', '..bbbbbbbbbbbb..', '..bbbbbbbbbbbb..', '................', '...bbbbbbbbbb...'] }),
  roll: art(fur('a'), { px: ['...bb...bb...', '...bb...bb...', '....b....b...'] }),
  head: art(fur('a'), { pz: ['...bb.bb.bb.', '....b.bb.b..', '............', '.WE......EW.', '.EE......EE.', '....wwww....', '.k.wwwwww.k.', '...wwwwww...'], px: ['...bb...', '...bb...', '........', '..bbb...'], py: ['............', '..bb.bb.bb..', '..bb.bb.bb..', '...b.bb.b...'] }),
  cheek: art(fur('w'), { pz: ['....nn....', '.........', '..k....k..'] }), ear: art(fur('a'), { pz: ['....', '.nn.', '.nn.'] }), tail: art(fur('a'), { py: ['bb.bb.bb'], px: ['..bb..'], pz: ['bb..bb..', 'bb..bb..'] }), tip: fur('w'),
}, [
  { name: 'body', pivot: [0, -4.8, 0], anim: 'swayz', amp: 1.6, speed: 0.7, cubes: [
    c([-4, -4.8, -3.6], [8, 5, 7.6], 'belly'), c([-4.7, -4.4, -2.9], [9.4, 2.8, 6.2], 'roll'), c([-3.1, 0.2, -2.8], [6.2, 1, 5.8], 'fur'),
    ...both([1.3, -4.8, 3.6], [2, 1.6, 1.5], 'toes'), ...both([1.9, -1.6, 3.4], [1.3, 1.9, 1.2], 'paw'), c([-2.4, 1, -1.7], [4.8, 0.6, 4.4], 'collar'), c([-0.5, 0.5, 2.8], [1, 1, 0.7], 'bell')] },
  { name: 'head', parent: 'body', pivot: [0, 1.4, 0.4], rotation: [0, 0, 4], anim: 'swayz', amp: 4, speed: 0.5, cubes: [c([-3, 1.5, -1.6], [6, 4, 4.2], 'head'), c([-2.5, 1.4, 2.6], [5, 1.5, 0.6], 'cheek')] },
  ...pair({ name: 'ear', parent: 'head', pivot: [2, 5.4, 0.4], rotation: [0, 0, -10], anim: 'swayz', amp: 4, speed: 1.3, cubes: [c([1, 5.3, -0.1], [2, 1.5, 1], 'ear')] }),
  { name: 'tail', parent: 'body', pivot: [3.6, -4, -3], anim: 'sway', amp: 6, speed: 0.8, cubes: [c([3.4, -4.7, -4.4], [1.6, 1.6, 4.4], 'tail'), c([4, -4.7, -0.2], [1.6, 1.6, 2.6], 'tail'), c([3.7, -4.7, 2.3], [1.6, 1.6, 1.2], 'tip')] },
])

module.exports = [fatcat, capybara, penguin, owl, ghost, cat, wolf, fox, bunny, pig, cow, sheep, chick, bee, axolotl, panda, frog, turtle, dragon]
