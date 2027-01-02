#!/usr/bin/env node
'use strict'
/**
 * Builds Blossom's 3D model cosmetics from defs.cjs:
 *
 *   client/src/main/resources/assets/crystal/cosmetics/models/<id>.json
 *   client/src/main/resources/assets/crystal/textures/cosmetics/models/<id>/<variant>.png
 *   client/src/main/resources/assets/crystal/textures/cosmetics/auras/<id>.png
 *   launcher/src/renderer/data/cosmeticModels.generated.ts
 *
 * Besides the designed models in defs.cjs, every block item (blockItems.ts)
 * becomes a textured model too (blocks.cjs), and every aura gets its sprite.
 *
 * The game and the launcher preview read the very same geometry, so the
 * Cosmetics page shows exactly what you get in game. Each colour variant is
 * its own small texture, painted once here: nothing is recoloured at runtime.
 *
 * Run from the launcher folder: npm run gen:cosmetics
 * (--check only verifies that the committed files are up to date;
 * --only <text> paints just the models whose id contains it (several with commas) and takes the rest from the last run.)
 */
const fs = require('fs')
const os = require('os')
const path = require('path')
const { Worker, isMainThread, parentPort } = require('worker_threads')
const L = require('./lib.cjs')
const DEFS = require('./defs.cjs')
const { blockModels } = require('./blocks.cjs')
const { identity, mul, translate, rotX, rotY, rotZ, apply } = require('./matrix.cjs')
const { bake, light } = require('./light.cjs')

/** Texels per skin pixel: twice the skin's resolution, crisp but still pixel art. */
const DENSITY = 2
/** Texture pixels per texel: patterns are designed in texels, then painted in four times the resolution (lib.hd). */
const HD = 4
const REPO = path.resolve(__dirname, '..', '..', '..')
const CLIENT_ASSETS = path.join(REPO, 'client', 'src', 'main', 'resources', 'assets', 'crystal')
const TS_OUT = path.join(REPO, 'launcher', 'src', 'renderer', 'data', 'cosmeticModels.generated.ts')
const FACES = ['pz', 'nz', 'px', 'nx', 'py', 'ny']
/** A flat cube is a drawn plate: only its front and back exist. */
const facesOf = cube => (cube.flat ? ['pz', 'nz'] : FACES)
const ANIMS = new Set(['sway', 'swayz', 'spin', 'bob', 'bounce', 'fold', 'flicker', 'walk', 'blink', 'breath', 'look'])
const MAX_FALLBACK_BOXES = 14

const round = (v, n = 4) => Math.round(v * 10 ** n) / 10 ** n

/** Texel size of each face of a cube. */
function faceSizes([w, h, d], density = DENSITY) {
  const t = v => Math.max(1, Math.round(v * density))
  return { pz: [t(w), t(h)], nz: [t(w), t(h)], px: [t(d), t(h)], nx: [t(d), t(h)], py: [t(w), t(d)], ny: [t(w), t(d)] }
}

/** Shelf-packs every face rectangle; returns the atlas size and each rect's corner. */
function pack(rects, gap = 0) {
  for (const width of [64, 128, 256, 512]) {
    const sorted = [...rects].sort((a, b) => b.h - a.h || b.w - a.w)
    let x = 0, y = 0, shelf = 0, ok = true
    for (const r of sorted) {
      if (r.w > width) { ok = false; break }
      if (x + r.w > width) { x = 0; y += shelf; shelf = 0 }
      r.u = x; r.v = y
      x += r.w + gap
      shelf = Math.max(shelf, r.h + gap)
    }
    const height = y + shelf
    if (!ok) continue
    let h = 16
    while (h < height) h *= 2
    if (h <= width * 2) return { width, height: h }
  }
  throw new Error('model too big for a 512 texture')
}

const RAD = Math.PI / 180

// ---------------------------------------------------------------- build

function build(def) {
  const boneNames = new Set(def.bones.map(b => b.name))
  const rects = []
  const cubes = []
  def.bones.forEach((bone, bi) => {
    if (bone.parent && !boneNames.has(bone.parent)) throw new Error(`${def.id}: bone ${bone.name} has unknown parent ${bone.parent}`)
    if (bone.anim && !ANIMS.has(bone.anim)) throw new Error(`${def.id}: unknown anim ${bone.anim}`)
    bone.cubes.forEach((cube, ci) => {
      if (!def.mats[cube.mat]) throw new Error(`${def.id}: unknown material ${cube.mat}`)
      const sizes = faceSizes(cube.size, def.density)
      const faces = {}
      for (const f of facesOf(cube)) {
        const r = { w: sizes[f][0], h: sizes[f][1], face: f }
        faces[f] = r
        rects.push(r)
      }
      cubes.push({ bone: bi, cube, faces, seed: (bi + 1) * 97 + ci * 13 + def.id.length })
    })
  })
  // Cut-out plates end in clear edges: a gap keeps the neighbour's pixels from showing there as a thin line.
  const atlas = pack(rects, def.density > 2 ? 1 : 0)

  /** crisp: the texels stay as painted, no smoothing. */
  const hd = def.crisp ? 1 : HD
  const lit = bake(def, cubes, facesOf)
  const textures = {}
  const fallback = {}
  for (const [variant, palette] of Object.entries(def.palettes)) {
    const P = {}
    for (const [role, value] of Object.entries(palette)) if (role !== 'name') P[role] = L.hex(value)
    const px = new Uint8Array(atlas.width * atlas.height * hd * hd * 4)
    const faceAverage = new Map()
    // A glowing cube's own colour, brighter than its average: what it throws on its neighbours.
    const glowColor = e => faceAverage.get(e).map(v => Math.min(255, v * 1.15))
    // The glowing ones first, for the others to be lit by them.
    for (const [index, entry] of [...cubes.entries()].sort((a, b) => !!b[1].cube.glow - !!a[1].cube.glow)) {
      const mat = def.mats[entry.cube.mat]
      const sum = [0, 0, 0]
      let n = 0
      for (const f of facesOf(entry.cube)) {
        const r = entry.faces[f]
        const texels = []
        for (let y = 0; y < r.h; y++) {
          for (let x = 0; x < r.w; x++) {
            const col = mat({ face: f, x, y, w: r.w, h: r.h, P, seed: entry.seed }) ?? null
            texels.push(col)
            if (col && (f === 'pz' || f === 'nz')) { sum[0] += col[0]; sum[1] += col[1]; sum[2] += col[2]; n++ }
          }
        }
        light(def.crisp ? texels : L.hd(texels, r.w, r.h, { face: f, glow: entry.cube.glow }), r.w * hd, lit[index][f], hd, glowColor, def.crisp ? 0.7 : 1).forEach((col, i) => {
          if (!col) return
          const x = i % (r.w * hd), y = (i - x) / (r.w * hd)
          px.set(col, ((r.v * hd + y) * atlas.width * hd + r.u * hd + x) * 4)
          if (!(def.density > 2) || entry.cube.flat) return
          // A cube's faces go on for a pixel into the gap, so no seam of another colour shows along its edges.
          for (const [dx, dy] of [[x === 0 ? -1 : 0, 0], [x === r.w * hd - 1 ? 1 : 0, 0], [0, y === 0 ? -1 : 0], [0, y === r.h * hd - 1 ? 1 : 0]]) {
            const X = r.u * hd + x + dx, Y = r.v * hd + y + dy
            if ((dx || dy) && X >= 0 && Y >= 0 && X < atlas.width * hd && Y < atlas.height * hd) px.set(col, (Y * atlas.width * hd + X) * 4)
          }
        })
      }
      faceAverage.set(entry, n ? sum.map(v => Math.round(v / n)) : [128, 128, 128])
    }
    textures[variant] = L.png(atlas.width * hd, atlas.height * hd, px)
    fallback[variant] = fallbackBoxes(def, cubes, faceAverage)
  }

  const model = {
    format: 'nexora-model/1',
    id: def.id,
    anchor: def.anchor,
    texture: [atlas.width, atlas.height],
    variants: Object.keys(def.palettes),
    bones: def.bones.map((bone, bi) => {
      const out = { name: bone.name }
      if (bone.parent) out.parent = bone.parent
      out.pivot = bone.pivot
      if (bone.rotation) out.rotation = bone.rotation
      if (bone.anim) out.anim = bone.anim
      if (bone.amp !== undefined) out.amp = bone.amp
      if (bone.speed !== undefined) out.speed = bone.speed
      out.cubes = cubes.filter(e => e.bone === bi).map(e => {
        const [x, y, z] = e.cube.from, [w, h, d] = e.cube.size
        const c = { from: [x, y, z].map(v => round(v)), to: [x + w, y + h, z + d].map(v => round(v)) }
        if (e.cube.glow) c.glow = true
        c.uv = {}
        for (const f of facesOf(e.cube)) { const r = e.faces[f]; c.uv[f] = [r.u, r.v, r.u + r.w, r.v + r.h] }
        return c
      })
      return out
    }),
  }
  return { model, textures, fallback }
}

/**
 * Plain coloured boxes for players whose game or Blossom server predates model
 * cosmetics: the same cubes, placed where the bones put them, in each cube's
 * average colour. Rotations other than around z are lost, but it reads.
 */
function fallbackBoxes(def, cubes, faceAverage) {
  const world = new Map()
  const zAngle = new Map()
  const matrixOf = name => {
    if (world.has(name)) return world.get(name)
    const bone = def.bones.find(b => b.name === name)
    const parent = bone.parent ? matrixOf(bone.parent) : identity()
    const [rx, ry, rz] = (bone.rotation ?? [0, 0, 0]).map(v => v * RAD)
    const [px, py, pz] = bone.pivot
    const m = mul(parent, mul(translate(px, py, pz), mul(rotZ(rz), mul(rotY(ry), mul(rotX(rx), translate(-px, -py, -pz))))))
    world.set(name, m)
    zAngle.set(name, (bone.parent ? zAngle.get(bone.parent) : 0) + rz)
    return m
  }
  const boxes = cubes.map(e => {
    const bone = def.bones[e.bone]
    const m = matrixOf(bone.name)
    const [x, y, z] = e.cube.from, [w, h, d] = e.cube.size
    const [cx, cy, cz] = apply(m, [x + w / 2, y + h / 2, z + d / 2])
    const box = { x: round(cx, 2), y: round(cy, 2), z: round(cz, 2), w: round(w, 2), h: round(h, 2), d: round(d, 2), color: L.toHex(faceAverage.get(e)) }
    const rz = zAngle.get(bone.name)
    if (Math.abs(rz) > 1e-3) box.rz = round(rz, 3)
    if (e.cube.glow) box.glow = true
    return box
  })
  return boxes.sort((a, b) => b.w * b.h * b.d - a.w * a.h * a.d).slice(0, MAX_FALLBACK_BOXES)
}

// ---------------------------------------------------------------- write

/** Paints every model on a few threads; each takes the next one as soon as it is done. */
function buildAll(todo) {
  const built = [], count = todo.length
  let next = 0
  return Promise.all(Array.from({ length: Math.min(4, count) }, () => new Promise((resolve, reject) => {
    const worker = new Worker(__filename)
    const more = () => { if (next < count) worker.postMessage(todo[next++]); else { worker.terminate(); resolve() } }
    worker.on('message', ({ i, result, error }) => {
      if (error) { worker.terminate(); reject(new Error(error)); return }
      for (const [variant, bytes] of Object.entries(result.textures)) result.textures[variant] = Buffer.from(bytes)
      built[i] = result
      more()
    })
    worker.on('error', reject)
    more()
  }))).then(() => built)
}

async function main() {
  const check = process.argv.includes('--check')
  os.setPriority(os.constants.priority.PRIORITY_LOW) // two minutes of work: whatever else runs goes first
  const outputs = new Map()
  const tsModels = {}, tsTextures = {}, tsItems = [], tsSprites = {}
  const blocks = blockModels()

  const all = [...DEFS, ...blocks.defs], only = process.argv.includes('--only') ? process.argv[process.argv.indexOf('--only') + 1] : ''
  const built = await buildAll([...all.keys()].filter(i => only.split(",").some(o => all[i].id.includes(o))))
  const before = only ? new Map(JSON.parse(/^export const MODEL_ITEM_DATA.*? = (.*)$/m.exec(fs.readFileSync(TS_OUT, 'utf8'))[1]).map(m => [m.model, m.fallback])) : null
  /** What the last run wrote for a model. */
  const last = def => ({
    model: JSON.parse(fs.readFileSync(path.join(CLIENT_ASSETS, 'cosmetics', 'models', `${def.id}.json`), 'utf8')),
    textures: Object.fromEntries(Object.keys(def.palettes).map(v => [v, fs.readFileSync(path.join(CLIENT_ASSETS, 'textures', 'cosmetics', 'models', def.id, `${v}.png`))])),
    fallback: before.get(def.id),
  })
  for (const [i, def] of all.entries()) {
    const { model, textures, fallback } = built[i] ?? last(def)
    outputs.set(path.join(CLIENT_ASSETS, 'cosmetics', 'models', `${def.id}.json`), JSON.stringify(model) + '\n')
    tsModels[def.id] = model
    tsTextures[def.id] = {}
    for (const [variant, bytes] of Object.entries(textures)) {
      outputs.set(path.join(CLIENT_ASSETS, 'textures', 'cosmetics', 'models', def.id, `${variant}.png`), bytes)
      tsTextures[def.id][variant] = `data:image/png;base64,${bytes.toString('base64')}`
    }
    if (!DEFS.includes(def)) continue
    tsItems.push({
      model: def.id,
      name: def.name,
      slot: def.slot,
      anchor: def.anchor,
      variants: Object.entries(def.palettes).map(([id, p]) => ({ id, name: p.name, color: p.a, secondary: p.b })),
      fallback,
    })
  }

  for (const [id, bytes] of Object.entries(blocks.sprites)) {
    outputs.set(path.join(CLIENT_ASSETS, 'textures', 'cosmetics', 'auras', `${id}.png`), bytes)
    tsSprites[id] = `data:image/png;base64,${bytes.toString('base64')}`
  }

  const ts = `// Generated by launcher/scripts/cosmetic-models/gen.cjs from defs.cjs. Do not edit by hand:
// change defs.cjs and run \`npm run gen:cosmetics\`.
/* eslint-disable */
import type { NexoraModel, ModelItemData } from './cosmeticModels'

export const MODEL_GEOMETRY: Record<string, NexoraModel> = ${JSON.stringify(tsModels)}

export const MODEL_TEXTURES: Record<string, Record<string, string>> = ${JSON.stringify(tsTextures, null, 1)}

export const MODEL_ITEM_DATA: ModelItemData[] = ${JSON.stringify(tsItems)}

/** Block items (blockItems.ts) and the textured model made of each; auras: their sprite. */
export const BLOCK_MODELS: Record<string, string> = ${JSON.stringify(blocks.byItem, null, 1)}

/** Aura particle sprites, 16×16. */
export const AURA_SPRITES: Record<string, string> = ${JSON.stringify(tsSprites, null, 1)}
`
  outputs.set(TS_OUT, ts)

  let stale = 0
  for (const [file, content] of outputs) {
    const buf = Buffer.isBuffer(content) ? content : Buffer.from(content, 'utf8')
    const same = fs.existsSync(file) && fs.readFileSync(file).equals(buf)
    if (same) continue
    stale++
    if (check) { console.log(`stale: ${path.relative(REPO, file)}`); continue }
    fs.mkdirSync(path.dirname(file), { recursive: true })
    fs.writeFileSync(file, buf)
  }
  const pngs = [...outputs.keys()].filter(f => f.endsWith('.png')).length
  console.log(`${DEFS.length} models + ${blocks.defs.length} block models, ${Object.keys(blocks.sprites).length} aura sprites, ${pngs} textures, ${check ? `${stale} stale` : `${stale} written`}`)
  if (check && stale) process.exit(1)
}

if (isMainThread) main().catch(err => { console.error(err); process.exit(1) })
else {
  const all = [...DEFS, ...blockModels().defs]
  parentPort.on('message', i => {
    try { parentPort.postMessage({ i, result: build(all[i]) }) } catch (err) { parentPort.postMessage({ i, error: String(err.stack || err) }) }
  })
}
