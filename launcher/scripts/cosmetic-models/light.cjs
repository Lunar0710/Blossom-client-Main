'use strict'
/**
 * The light between a model's cubes, painted into their textures: soft shadow where parts touch or
 * stand close, and a shine of glowing parts on what is around them. Worked out once per model, in the
 * pose it stands in; every colour variant uses the same.
 */
const { mul, translate, rotX, rotY, rotZ, apply } = require('./matrix.cjs')
const RAD = Math.PI / 180

/** Where each face's top left, top right and bottom left are on the cube (0 or 1 per axis), and which way it looks. As in cosmeticModels.ts. */
const FACES = {
  pz: { n: [0, 0, 1], a: [0, 1, 1], b: [1, 1, 1], c: [0, 0, 1] },
  nz: { n: [0, 0, -1], a: [1, 1, 0], b: [0, 1, 0], c: [1, 0, 0] },
  px: { n: [1, 0, 0], a: [1, 1, 1], b: [1, 1, 0], c: [1, 0, 1] },
  nx: { n: [-1, 0, 0], a: [0, 1, 0], b: [0, 1, 1], c: [0, 0, 0] },
  py: { n: [0, 1, 0], a: [0, 1, 0], b: [1, 1, 0], c: [0, 1, 1] },
  ny: { n: [0, -1, 0], a: [0, 0, 1], b: [1, 0, 1], c: [0, 0, 0] },
}

/** Directions spread evenly over the half ball around +z, denser towards the middle. */
const RAYS = Array.from({ length: 20 }, (_, i) => {
  const u = (i + 0.5) / 20, r = Math.sqrt(u), t = i * 2.399963
  return [r * Math.cos(t), r * Math.sin(t), Math.sqrt(1 - u)]
})
/** How far a part throws its shadow, and how far a glowing one shines, in skin pixels. */
const SHADOW = 2.6, SHINE = 4.5
/** Moving far from where they stand, so their shadow would be in the wrong place. */
const MOVING = new Set(['spin', 'fold', 'bounce'])

const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]]
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
const unit = a => { const l = Math.hypot(...a) || 1; return a.map(v => v / l) }
/** The way back of a turn and a shift. */
function inverse(m) {
  const r = [m[0], m[4], m[8], 0, m[1], m[5], m[9], 0, m[2], m[6], m[10], 0, 0, 0, 0, 1]
  const t = apply(r, [m[3], m[7], m[11]])
  r[3] = -t[0]; r[7] = -t[1]; r[11] = -t[2]
  return r
}
const turn = (m, v) => [m[0] * v[0] + m[1] * v[1] + m[2] * v[2], m[4] * v[0] + m[5] * v[1] + m[6] * v[2], m[8] * v[0] + m[9] * v[1] + m[10] * v[2]]

/** Where a ray enters a box, or -1; from inside it is 0. */
function enter(o, d, lo, hi, far) {
  let near = 0
  for (let i = 0; i < 3; i++) {
    if (Math.abs(d[i]) < 1e-7) { if (o[i] < lo[i] || o[i] > hi[i]) return -1; continue }
    let a = (lo[i] - o[i]) / d[i], b = (hi[i] - o[i]) / d[i]
    if (a > b) [a, b] = [b, a]
    if (a > near) near = a
    if (b < far) far = b
    if (near > far) return -1
  }
  return near
}

/**
 * For each cube and face a grid with one value per texel corner: { w, h, dark: Float32Array, shine: [cube, Float32Array][] }.
 * cubes: gen.cjs' entries ({ bone, cube, faces }).
 */
function bake(def, cubes, facesOf) {
  const world = new Map(), group = new Map()
  const place = name => {
    if (world.has(name)) return world.get(name)
    const bone = def.bones.find(b => b.name === name), parent = bone.parent ? place(bone.parent) : translate(0, 0, 0)
    const [rx, ry, rz] = (bone.rotation ?? [0, 0, 0]).map(v => v * RAD), [px, py, pz] = bone.pivot
    const m = mul(parent, mul(translate(px, py, pz), mul(rotZ(rz), mul(rotY(ry), mul(rotX(rx), translate(-px, -py, -pz))))))
    world.set(name, m)
    group.set(name, MOVING.has(bone.anim) ? name : bone.parent ? group.get(bone.parent) : '')
    return m
  }
  const boxes = cubes.map(e => {
    const bone = def.bones[e.bone], m = place(bone.name), lo = e.cube.from, hi = lo.map((v, i) => v + e.cube.size[i])
    const middle = apply(m, lo.map((v, i) => (v + hi[i]) / 2))
    return { e, m, back: inverse(m), lo, hi, middle, radius: Math.hypot(...e.cube.size) / 2, group: group.get(bone.name) }
  })
  return boxes.map(box => {
    const out = {}
    if (box.e.cube.glow) return out
    const near = boxes.filter(o => o !== box && !o.e.cube.flat && def.bones[o.e.bone].anim !== 'blink' && o.group === box.group
      && Math.hypot(...sub(o.middle, box.middle)) < o.radius + box.radius + (o.e.cube.glow ? SHINE : SHADOW))
    if (!near.length) return out
    for (const f of facesOf(box.e.cube)) {
      const { n, a, b, c } = FACES[f], at = k => k.map((v, i) => (v ? box.hi[i] : box.lo[i]))
      const A = at(a), U = sub(at(b), A), V = sub(at(c), A), normal = unit(turn(box.m, n))
      const side = unit(turn(box.m, U)), up = cross(normal, side)
      const rect = box.e.faces[f], w = rect.w + 1, h = rect.h + 1
      const dark = new Float32Array(w * h), shine = new Map()
      for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
        // A little inside the edge, so a corner does not see round it.
        const u = Math.min(0.98, Math.max(0.02, x / rect.w)), v = Math.min(0.98, Math.max(0.02, y / rect.h))
        const p = apply(box.m, A.map((s, i) => s + U[i] * u + V[i] * v + n[i] * 0.02))
        for (const ray of RAYS) {
          const d = [0, 1, 2].map(i => side[i] * ray[0] + up[i] * ray[1] + normal[i] * ray[2])
          let first = SHINE, hit = null
          for (const o of near) {
            const t = enter(apply(o.back, p), turn(o.back, d), o.lo, o.hi, first)
            if (t >= 0 && t < first) { first = t; hit = o }
          }
          if (!hit) continue
          if (hit.e.cube.glow) {
            if (!shine.has(hit.e)) shine.set(hit.e, new Float32Array(w * h))
            shine.get(hit.e)[y * w + x] += (1 - first / SHINE) / RAYS.length
          } else if (first < SHADOW) dark[y * w + x] += (1 - first / SHADOW) / RAYS.length
        }
      }
      out[f] = { w, h, dark, shine: [...shine] }
    }
    return out
  })
}

/** The grid's value between its corners, x and y in texels. */
function between(grid, w, h, x, y) {
  const i = Math.min(w - 2, Math.floor(x)), j = Math.min(h - 2, Math.floor(y)), fx = x - i, fy = y - j, o = j * w + i
  return (grid[o] * (1 - fx) + grid[o + 1] * fx) * (1 - fy) + (grid[o + w] * (1 - fx) + grid[o + w + 1] * fx) * fy
}

/** Puts the light on a painted face of W by H pixels; colorOf gives a glowing cube's colour. */
function light(pixels, W, face, hd, colorOf, strength = 1) {
  if (!face) return pixels
  // In steps, so even areas stay even and the picture small.
  const step = v => Math.round(v * 20) / 20
  return pixels.map((c, i) => {
    if (!c) return c
    const x = (i % W + 0.5) / hd, y = (Math.floor(i / W) + 0.5) / hd
    const k = 1 - step(Math.min(0.62, between(face.dark, face.w, face.h, x, y) * 1.05) * strength)
    // Shadows are a little cooler and fuller than plain darkening.
    const out = [c[0] * k * (0.94 + 0.06 * k), c[1] * k * (0.95 + 0.05 * k), c[2] * k]
    for (const [cube, grid] of face.shine) {
      const s = step(Math.min(0.75, between(grid, face.w, face.h, x, y) * 1.9)), g = colorOf(cube)
      for (let j = 0; j < 3; j++) out[j] += (g[j] - out[j] * 0.35) * s
    }
    return [...out.map(v => Math.max(0, Math.min(255, Math.round(v / 4) * 4))), c[3] ?? 255]
  })
}

module.exports = { bake, light }
