import React, { useRef, useEffect, useState } from 'react'
import * as skinview3d from 'skinview3d'
import * as THREE from 'three'
import { RotateCw, Pause, Play } from 'lucide-react'
import { CosmeticDef, CosmeticVariants, resolveCosmetic, variantOf } from '../../data/cosmetics'
import { petMotion } from '../../data/petMotion'
import { shapeFor, ShapeBox, PET_PLACE, PET_ANY, type PetPlace } from '../../data/cosmeticShapes'
import { applyPose, hideSleeveInsides, poseOf, walkPose, type PoseId } from '../../data/poses'
import { applyEmote, resetEmote } from '../../data/emoteRig'
import { buildModel, animateModel, disposeObject, BuiltModel, auraSpriteUrl } from '../../data/cosmeticModels'
import { spriteTexture } from '../../data/cosmeticThumbs'

const COSMETIC_GROUP = 'crystal-cosmetics'

// Cosmetics hang off skinview3d's SkinObject (playerObject.skin), whose space
// is (skinview3d 3.4 model.js): head 0..8, body -12..0, legs down to -24,
// negative z is behind the player. Head pieces are authored around the head's
// centre and placed in a group raised to y=4; see HEAD_CENTER_Y below.
// Attaching to playerObject instead (as before) put everything one head too
// low, because the skin itself sits at y=8 inside the player object.
const HEAD_CENTER_Y = 4
const BODY_BACK_Z = -2

/** What the figure does now and then of its own accord; seconds each takes. */
const GESTURES = { wave: 2.4, nod: 1.3, glance: 2.8, stretch: 2.6, hop: 0.9 }
type Gesture = keyof typeof GESTURES

/**
 * The start page's figure, alive: it breathes and shifts its weight, looks at the mouse
 * wherever that is on the page, and every few seconds waves, nods, glances around or
 * stretches. A click makes it wave or hop. Returns the animation and its clean-up.
 */
function livelyFigure(canvas: HTMLCanvasElement, facing: number) {
  const aim = { x: 0, y: 0 }, look = { x: 0, y: 0 }
  let gesture: Gesture | null = 'wave', started = 0.6, next = 0, lastMove = -10, now = 0
  const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches

  const move = (e: PointerEvent) => {
    const box = canvas.getBoundingClientRect()
    aim.x = Math.max(-1, Math.min(1, (e.clientX - box.left - box.width / 2) / 520))
    aim.y = Math.max(-1, Math.min(1, (e.clientY - box.top - box.height * 0.38) / 360))
    lastMove = now
  }
  const poke = () => { if (!calm) { gesture = Math.random() < 0.5 ? 'hop' : 'wave'; started = now } }
  window.addEventListener('pointermove', move)
  // A click makes it move; on the start page nothing happens just because the mouse is there.
  canvas.addEventListener('pointerdown', poke)

  const animation = new skinview3d.FunctionAnimation((player, t, delta) => {
    now = t
    const { head, body, leftArm, rightArm } = player.skin
    // Nobody at the mouse for a while: back to looking straight ahead.
    const idle = t - lastMove > 6
    const ease = 1 - Math.exp(-Math.min(delta, 0.1) * 7)
    look.x += ((idle ? 0 : aim.x) - look.x) * ease
    look.y += ((idle ? 0 : aim.y) - look.y) * ease

    if (gesture && t > started + GESTURES[gesture]) { gesture = null; next = t + 5 + Math.random() * 6 }
    if (!gesture && !calm && t > next) {
      const all: Gesture[] = ['wave', 'nod', 'glance', 'glance', 'stretch']
      gesture = all[Math.floor(Math.random() * all.length)]
      started = t
    }
    // How far in the gesture is, and how strongly it shows: in and out softly.
    const p = gesture ? Math.max(0, t - started) / GESTURES[gesture] : 0
    const w = Math.min(1, Math.sin(Math.PI * Math.min(1, p)) * 1.8)
    const breath = calm ? 0 : Math.sin(t * 1.9), sway = calm ? 0 : Math.sin(t * 0.9)

    let turn = look.x * 0.62 - facing * 0.8, tilt = look.y * 0.3, roll = sway * 0.045 - look.x * 0.05
    let lift = breath * 0.22, right = 0, rightOut = 0, left = 0, leftOut = 0
    if (gesture === 'wave') { right = -2.75 * w; rightOut = (0.35 + Math.sin(t * 11) * 0.28) * w; roll += 0.09 * w }
    if (gesture === 'nod') tilt += Math.sin(p * Math.PI * 4) * 0.2 * w
    if (gesture === 'glance') { turn += Math.sin(p * Math.PI * 2) * 0.75; tilt -= 0.08 * w }
    if (gesture === 'stretch') { right = left = -2.95 * w; rightOut = leftOut = -0.12 * w; tilt -= 0.28 * w; lift += 0.5 * w }
    if (gesture === 'hop') { lift += Math.abs(Math.sin(p * Math.PI * 2)) * 1.6; rightOut = leftOut = 0.5 * w }

    player.position.y = lift
    player.rotation.y = look.x * 0.2 + sway * 0.06
    player.rotation.z = sway * 0.02
    head.rotation.set(tilt, turn, roll)
    // The chest swells a little with every breath.
    body.scale.set(1 + breath * 0.006, 1, 1 + breath * 0.02)
    rightArm.rotation.set(right + breath * 0.02, 0, -(0.06 + breath * 0.02 + rightOut))
    leftArm.rotation.set(left - breath * 0.02, 0, 0.06 + breath * 0.02 + leftOut)
    player.cape.rotation.x = 0.19 + breath * 0.02 + Math.abs(sway) * 0.03
  })
  return { animation, dispose: () => { window.removeEventListener('pointermove', move); canvas.removeEventListener('pointerdown', poke) } }
}

/** The Blütenkreis aura's five petals, flat at the feet. */
function groundBlossom(color: string, tip: string): THREE.Group {
  const out = new THREE.Group()
  const petal = (len: number, wide: number, shade: string, y: number, turn: number) => {
    const s = new THREE.Shape()
    s.moveTo(0, 0)
    s.bezierCurveTo(wide * 0.55, len * 0.25, wide * 0.62, len * 0.85, wide * 0.16, len)
    s.lineTo(0, len * 0.88)
    s.lineTo(-wide * 0.16, len)
    s.bezierCurveTo(-wide * 0.62, len * 0.85, -wide * 0.55, len * 0.25, 0, 0)
    const mesh = new THREE.Mesh(new THREE.ShapeGeometry(s, 8), new THREE.MeshBasicMaterial({ color: shade, side: THREE.DoubleSide }))
    mesh.rotation.set(-Math.PI / 2, 0, turn)
    mesh.position.y = y
    out.add(mesh)
  }
  for (let i = 0; i < 5; i++) {
    petal(13, 12, color, -19.4, (i * Math.PI * 2) / 5)
    petal(8, 7, tip, -19.2, ((i + 0.5) * Math.PI * 2) / 5)
  }
  return out
}

export function SkinPreview3D({
  skinDataUrl,
  slim = false,
  capeUrl,
  hat,
  bandana,
  mask,
  wings,
  backpack,
  aura,
  pet,
  variants,
  width = 240,
  height = 320,
  plain = false,
  bust = false,
  pose,
  onPicture,
  emote,
}: {
  skinDataUrl: string | null
  slim?: boolean
  capeUrl?: string | null
  hat?: CosmeticDef | null
  bandana?: CosmeticDef | null
  mask?: CosmeticDef | null
  wings?: CosmeticDef | null
  backpack?: CosmeticDef | null
  aura?: CosmeticDef | null
  pet?: CosmeticDef | null
  /** Chosen colour variants, by item id. */
  variants?: CosmeticVariants
  width?: number
  height?: number
  /** Just the figure, without the buttons under it. */
  plain?: boolean
  /** Close up: head and chest, looking at the mouse (livelyFigure). */
  bust?: boolean
  /** Stands still in this pose; onPicture gets it as a PNG with a clear background. */
  pose?: PoseId
  onPicture?: (png: string) => void
  /** Shows this emote (its id) instead of walking, seen from the front. */
  emote?: string | null
}) {
  const emoteRef = useRef(emote)
  emoteRef.current = emote
  const poseRef = useRef(pose)
  poseRef.current = pose
  const canvasRef = useRef<HTMLCanvasElement>(null)
  const viewerRef = useRef<skinview3d.SkinViewer | null>(null)
  const capedRef = useRef(false)
  capedRef.current = !!capeUrl
  const wingRefs = useRef<{ left: THREE.Object3D; right: THREE.Object3D } | null>(null)
  const auraRef = useRef<THREE.Points | null>(null)
  const petRef = useRef<THREE.Object3D | null>(null)
  const frameRef = useRef<number>(0)
  const modelsRef = useRef<BuiltModel[]>([])
  const walkingRef = useRef(true)

  const [autoRotate, setAutoRotate] = useState(!plain)
  const [walking, setWalking] = useState(!bust)

  useEffect(() => {
    if (!canvasRef.current) return

    // Rendered at twice the screen's pixel density and scaled down: WebGL's
    // plain output has stair-stepped edges and thin cosmetic details (halo,
    // feathers) break up at this size; supersampling smooths both.
    const pixelRatio = Math.min(4, (window.devicePixelRatio || 1) * 2)
    const viewer = new skinview3d.SkinViewer({ canvas: canvasRef.current, width, height, pixelRatio })
    hideSleeveInsides(viewer)
    viewer.controls.enableZoom = !bust
    viewer.controls.enablePan = false
    viewer.zoom = bust ? 1.6 : pose ? 0.74 : 0.82
    let shown: string | null | undefined, since = 0
    const figure = bust ? livelyFigure(canvasRef.current, -0.3) : null
    viewer.animation = figure?.animation ?? (pose ? new skinview3d.FunctionAnimation(player => applyPose(player, poseRef.current)) : new skinview3d.FunctionAnimation((player, time) => {
      const id = emoteRef.current
      if (id !== shown) { shown = id; since = time; resetEmote(player) }
      if (id) applyEmote(player, id, time - since)
      else if (walkingRef.current) walkPose(player, time)
    }))
    if (bust) {
      viewer.camera.position.y += 10.5
      viewer.controls.target.y += 10.5
      viewer.controls.update()
    }
    viewerRef.current = viewer

    // Wings flap and aura particles drift on their own clock, independent of
    // skinview3d's walk cycle.
    const clock = new THREE.Clock()
    const tick = () => {
      frameRef.current = requestAnimationFrame(tick)
      const t = clock.getElapsedTime()

      // Wings flap faster and wider while walking, like in-game (CosmeticModelRenderer.flap).
      const move = walkingRef.current ? 0.6 : 0
      const flap = Math.sin(t * (2 + move * 2.2)) * (0.16 + move * 0.2)
      if (wingRefs.current) {
        // Swept back (-z is behind the player here).
        // Over a cape they sit on the cloth instead of in it, as in-game.
        const caped = capedRef.current, sweep = (caped ? 0.95 : 0.8) + flap
        wingRefs.current.right.position.z = wingRefs.current.left.position.z = BODY_BACK_Z - (caped ? 2.8 : 0.6)
        wingRefs.current.right.rotation.y = sweep
        wingRefs.current.left.rotation.y = -sweep
      }
      for (const built of modelsRef.current) animateModel(built, { time: t, move, flap })

      if (petRef.current) {
        const p = petRef.current, { place } = p.userData as { place: PetPlace | null }
        if (place) {
          // The feet stay the pivot, the same order as PetMotion.java.
          const q = petMotion(place.gait, place.trick, t, move), deg = THREE.MathUtils.degToRad, inner = p.children[0]
          p.position.set(-13 + q.x, -24 + q.y, -2 + q.z)
          p.rotation.set(deg(q.lean), deg(q.yaw), deg(q.roll), 'YZX')
          p.scale.set(place.size * (2 - q.sq), place.size * q.sq, place.size * (2 - q.sq))
          inner.rotation.set(deg(q.tumble), 0, deg(q.side), 'XYZ')
        } else p.rotation.y = Math.sin(t * 0.6) * 0.2
      }

      if (auraRef.current) {
        const points = auraRef.current
        const variant = points.userData.variant as string
        const positions = points.geometry.getAttribute('position') as THREE.BufferAttribute
        const phases = (points.userData.phases as number[]) || []

        points.rotation.y = t * (variant === 'ring' ? 1.4 : variant === 'storm' || variant === 'bolts' ? 0.9 : variant === 'leaves' ? 0.7 : 0.5)

        for (let i = 0; i < positions.count; i++) {
          const base = phases[i]
          let y: number

          switch (variant) {
            case 'rising':
            case 'bloom':
            case 'storm':
              // Stream upward and wrap around at the top.
              y = ((base + t * 7 + i) % 26) - 18
              break
            case 'snow':
            case 'petals':
              // Drift downward, gently, and loop.
              y = 8 - (((8 - base) + t * 3 + i) % 26)
              break
            case 'sphere':
              y = base
              break
            // Bubbles rise slowly and wobble.
            case 'bubbles':
              y = ((base + t * 3.2 + i) % 24) - 18 + Math.sin(t * 3 + i) * 0.5
              break
            // Bolts flicker in place at two heights.
            case 'bolts':
              y = base + (Math.sin(t * 9 + i * 3) > 0.6 ? 1.6 : 0)
              break
            // Notes float up and sway.
            case 'notes':
              y = ((base + t * 4 + i) % 22) - 14
              break
            // Leaves spiral down.
            case 'leaves':
              y = 8 - (((8 - base) + t * 2.4 + i) % 24)
              break
            default:
              y = base + Math.sin(t * 1.6 + i) * 1.4
          }

          positions.setY(i, y)
        }
        positions.needsUpdate = true

        if (variant === 'sphere') {
          const pulse = 1 + Math.sin(t * 1.5) * 0.07
          points.scale.setScalar(pulse)
        }
      }

    }
    // Behind another window, mostly the game, the figure stands still and costs nothing.
    const sleep = () => { cancelAnimationFrame(frameRef.current); viewer.renderPaused = true }
    const wake = () => { cancelAnimationFrame(frameRef.current); viewer.renderPaused = false; frameRef.current = requestAnimationFrame(tick) }
    window.addEventListener('blur', sleep)
    window.addEventListener('focus', wake)
    if (document.documentElement.hasAttribute('data-asleep')) sleep(); else wake()

    return () => {
      cancelAnimationFrame(frameRef.current)
      window.removeEventListener('blur', sleep)
      window.removeEventListener('focus', wake)
      figure?.dispose()
      viewer.dispose()
      viewerRef.current = null
      wingRefs.current = null
      auraRef.current = null
      modelsRef.current = []
    }
  }, [width, height])

  useEffect(() => {
    const viewer = viewerRef.current
    if (!viewer) return
    viewer.autoRotate = autoRotate
    viewer.autoRotateSpeed = 0.6
    if (plain) viewer.playerWrapper.rotation.y = bust ? -0.3 : -0.45
  }, [autoRotate])

  useEffect(() => {
    const viewer = viewerRef.current
    if (!viewer?.animation) return
    viewer.animation.paused = !walking && !bust && !pose && !emote
    walkingRef.current = walking
  }, [walking, emote])

  useEffect(() => {
    const viewer = viewerRef.current
    if (!viewer || !emote) return
    // Facing you, and standing still meanwhile.
    viewer.autoRotate = false
    viewer.playerWrapper.rotation.y = -0.35
    return () => { viewer.autoRotate = autoRotate }
  }, [emote, autoRotate])

  useEffect(() => {
    const viewer = viewerRef.current
    if (!viewer) return
    if (skinDataUrl) viewer.loadSkin(skinDataUrl, { model: slim ? 'slim' : 'default' }).catch(() => {})
    else viewer.resetSkin()
  }, [skinDataUrl, slim])

  useEffect(() => {
    const viewer = viewerRef.current
    if (!viewer) return
    if (capeUrl) viewer.loadCape(capeUrl).catch(() => {})
    else viewer.resetCape()
  }, [capeUrl])

  // The picture is taken twice: textures of models may still be loading the first time.
  useEffect(() => {
    if (!pose || !onPicture) return
    const shoot = () => {
      const viewer = viewerRef.current
      if (!viewer) return
      applyPose(viewer.playerObject, pose)
      viewer.playerWrapper.rotation.y = poseOf(pose).yaw
      viewer.render()
      onPicture(viewer.canvas.toDataURL('image/png'))
    }
    const timers = [120, 900].map(ms => setTimeout(shoot, ms))
    return () => timers.forEach(clearTimeout)
  }, [pose, skinDataUrl, slim, capeUrl, hat, bandana, mask, wings, backpack, aura, pet, variants])

  // Rebuild the cosmetic meshes whenever the loadout changes.
  useEffect(() => {
    const viewer = viewerRef.current
    if (!viewer) return

    const skin = viewer.playerObject.skin
    const player = skin as unknown as THREE.Object3D
    // Old cosmetics hang off the skin, its head and its body.
    for (const holder of [player, skin.head as unknown as THREE.Object3D, skin.body as unknown as THREE.Object3D]) {
      let previous = holder.getObjectByName(COSMETIC_GROUP)
      while (previous) {
        previous.removeFromParent()
        disposeObject(previous)
        previous = holder.getObjectByName(COSMETIC_GROUP)
      }
    }
    wingRefs.current = null
    auraRef.current = null
    petRef.current = null
    modelsRef.current = []

    const group = new THREE.Group()
    group.name = COSMETIC_GROUP
    // Hat, bandana and mask coordinates are relative to the head's centre.
    // They ride on the head itself, so they turn and nod with it.
    const head = new THREE.Group()
    head.name = COSMETIC_GROUP
    head.position.y = HEAD_CENTER_Y
    ;(skin.head as unknown as THREE.Object3D).add(head)

    // A model cosmetic, in its chosen variant, hung on a parent at its origin.
    const addModel = (parent: THREE.Object3D, def: CosmeticDef) => {
      const built = buildModel(def.model!, variantOf(def, variants)?.id)
      if (!built) return false
      parent.add(built.root)
      modelsRef.current.push(built)
      return true
    }

    // One shape source for preview and game (data/cosmeticShapes.ts).
    const addBoxes = (parent: THREE.Object3D, boxes: ShapeBox[], mirror = 1) => {
      for (const b of boxes) {
        const material = new THREE.MeshLambertMaterial({ color: new THREE.Color(b.color) })
        if (b.glow) { material.emissive = new THREE.Color(b.color); material.emissiveIntensity = 0.6 }
        const mesh = new THREE.Mesh(new THREE.BoxGeometry(b.w, b.h, b.d), material)
        mesh.position.set(b.x * mirror, b.y, b.z)
        if (b.rz) mesh.rotation.z = b.rz * mirror
        parent.add(mesh)
      }
    }

    for (const raw of [hat, bandana, mask]) {
      if (raw?.model && addModel(head, raw)) continue
      const def = resolveCosmetic(raw ?? null, variants)
      const shape = def ? shapeFor(def) : null
      if (shape) addBoxes(head, shape.boxes)
    }
    if (backpack?.model) addModel(group, backpack)
    else {
      const packShape = backpack ? shapeFor(resolveCosmetic(backpack, variants)!) : null
      if (packShape) addBoxes(group, packShape.boxes)
    }

    if (pet) {
      const holder = new THREE.Group(), inner = new THREE.Group()
      const place = PET_PLACE[pet.model ?? ''] ?? PET_ANY
      // Close up there is no ground to stand on: then it holds on to the shoulder.
      const ground = place.spot === 'ground' && !bust
      const size = place.spot === 'ground' && !ground ? place.size * 0.65 : place.size
      if (ground) { holder.position.set(-13, -24, -2); inner.position.y = place.feet }
      // With a hat on, the one from the head sits on the shoulder; a big one further out, clear of the head.
      else if (place.spot === 'head' && !hat) holder.position.set(0, 4.3 + place.feet * size, 0)
      else holder.position.set(size > 1 ? -8.5 : -6.4, 0.2 + place.feet * size, 0)
      holder.scale.setScalar(size)
      holder.userData = { place: ground ? place : null }
      if (!(pet.model && addModel(inner, pet))) {
        const petShape = shapeFor(resolveCosmetic(pet, variants)!)
        if (petShape) addBoxes(inner, petShape.boxes)
      }
      holder.add(inner)
      ;(place.spot === 'head' && !hat ? head : group).add(holder)
      petRef.current = holder
    }

    const wingShape = wings && !wings.model ? shapeFor(resolveCosmetic(wings, variants)!) : null
    if (wingShape || wings?.model) {
      const makeWing = (side: 1 | -1) => {
        // Hinge on the upper back; boxes extend along +x and are mirrored for the left wing.
        const pivot = new THREE.Group()
        pivot.position.set(side * 1.5, -2.5, BODY_BACK_Z - 0.6)
        if (wingShape) addBoxes(pivot, wingShape.boxes, side)
        else {
          // A model wing is one right wing; the left one is its mirror image.
          const holder = new THREE.Group()
          holder.scale.x = side
          addModel(holder, wings!)
          pivot.add(holder)
        }
        return pivot
      }
      const right = makeWing(1)
      const left = makeWing(-1)
      group.add(right, left)
      wingRefs.current = { left, right }
    }

    if (aura) {
      // Each variant lays its particles out differently — a tight ring reads
      // nothing like drifting snow, even in the same colour.
      const shapes: Record<string, { count: number; size: number; place: (i: number, n: number) => [number, number, number] }> = {
        ring: {
          count: 80, size: 1.1,
          place: (i, n) => {
            const a = (i / n) * Math.PI * 2
            const r = 8 + (i % 2) * 0.8
            return [Math.cos(a) * r, -6 + (i % 3) * 0.6, Math.sin(a) * r]
          },
        },
        rising: {
          count: 110, size: 1.0,
          place: () => {
            const a = Math.random() * Math.PI * 2
            const r = 2 + Math.random() * 4
            return [Math.cos(a) * r, -18 + Math.random() * 22, Math.sin(a) * r]
          },
        },
        snow: {
          count: 130, size: 0.8,
          place: () => [
            (Math.random() - 0.5) * 22,
            -18 + Math.random() * 26,
            (Math.random() - 0.5) * 22,
          ],
        },
        sphere: {
          count: 120, size: 1.0,
          place: () => {
            const theta = Math.random() * Math.PI * 2
            const phi = Math.acos(2 * Math.random() - 1)
            const r = 9
            return [
              Math.sin(phi) * Math.cos(theta) * r,
              -5 + Math.cos(phi) * r,
              Math.sin(phi) * Math.sin(theta) * r,
            ]
          },
        },
        petals: {
          count: 70, size: 1.5,
          place: () => {
            const a = Math.random() * Math.PI * 2
            const r = 4 + Math.random() * 6
            return [Math.cos(a) * r, -16 + Math.random() * 22, Math.sin(a) * r]
          },
        },
        // Petals winding up out of the blossom on the ground, wider the higher they get.
        bloom: {
          count: 46, size: 1.4,
          place: i => {
            const up = Math.random(), a = i * 2.4
            return [Math.cos(a) * (4 + up * 7), -18 + up * 25, Math.sin(a) * (4 + up * 7)]
          },
        },
        storm: {
          count: 160, size: 1.2,
          place: (i, n) => {
            // Double helix spiralling up the body.
            const t = i / n
            const a = t * Math.PI * 8 + (i % 2) * Math.PI
            const r = 5 + Math.sin(t * Math.PI) * 4
            return [Math.cos(a) * r, -18 + t * 26, Math.sin(a) * r]
          },
        },
        orbit: {
          count: 90, size: 0.9,
          place: () => {
            const a = Math.random() * Math.PI * 2
            const r = 6 + Math.random() * 4
            return [Math.cos(a) * r, -16 + Math.random() * 20, Math.sin(a) * r]
          },
        },
      }

      const shape = shapes[aura.variant ?? 'orbit'] ?? shapes.orbit
      const positions = new Float32Array(shape.count * 3)
      const phases: number[] = []

      for (let i = 0; i < shape.count; i++) {
        const [x, y, z] = shape.place(i, shape.count)
        positions[i * 3] = x
        positions[i * 3 + 1] = y
        positions[i * 3 + 2] = z
        phases.push(y)
      }

      const geometry = new THREE.BufferGeometry()
      geometry.setAttribute('position', new THREE.BufferAttribute(positions, 3))

      // Each aura's own pixel-art particle (a snowflake, a flame, a heart...), as in game.
      const sprite = auraSpriteUrl(aura.model)
      const points = new THREE.Points(
        geometry,
        sprite
          ? new THREE.PointsMaterial({ map: spriteTexture(sprite), size: shape.size * 2.4, alphaTest: 0.5, transparent: false })
          : new THREE.PointsMaterial({
            color: new THREE.Color(aura.color),
            size: shape.size,
            transparent: true,
            opacity: 0.85,
            blending: THREE.AdditiveBlending,
            depthWrite: false,
          })
      )
      points.userData.phases = phases
      points.userData.variant = aura.variant ?? 'orbit'
      if (aura.variant === 'bloom') points.add(groundBlossom(aura.color, aura.secondary ?? '#ffffff'))
      // Particle layouts were tuned for a 22-unit-tall figure; centre them on the real one.
      points.position.y = -4
      group.add(points)
      auraRef.current = points
    }

    player.add(group)
    // Spread wings reach past the shoulders; step back so they stay in frame.
    if (!bust) viewer.zoom = wings ? 0.68 : 0.82
  }, [hat, bandana, mask, wings, backpack, aura, pet, variants, bust])

  return (
    <div className="relative flex flex-col items-center gap-2">
      <div className="relative" style={{ width, height }}>
        {/* The start page's figure is a button: it keeps that button's pointer. */}
        <canvas ref={canvasRef} className={plain ? 'relative' : 'relative cursor-grab active:cursor-grabbing'} />
        {!skinDataUrl && (
          <div className="absolute inset-0 flex items-center justify-center text-crystal-muted text-xs pointer-events-none">
            Kein Skin geladen
          </div>
        )}
      </div>

      {!plain && <div className="flex items-center gap-1.5">
        <button
          onClick={() => setAutoRotate(v => !v)}
          title={autoRotate ? 'Auto-Drehung stoppen' : 'Auto-Drehung starten'}
          className={`p-1.5 rounded-lg border transition-colors ${
            autoRotate ? 'border-crystal-accent text-crystal-accent' : 'border-crystal-border text-crystal-muted hover:text-crystal-text'
          }`}
        >
          <RotateCw size={13} />
        </button>
        <button
          onClick={() => setWalking(v => !v)}
          title={walking ? 'Animation pausieren' : 'Animation abspielen'}
          className={`p-1.5 rounded-lg border transition-colors ${
            walking ? 'border-crystal-accent text-crystal-accent' : 'border-crystal-border text-crystal-muted hover:text-crystal-text'
          }`}
        >
          {walking ? <Pause size={13} /> : <Play size={13} />}
        </button>
        <span className="text-crystal-muted text-[10px] ml-1">Ziehen zum Drehen · Scrollen zum Zoomen</span>
      </div>}
    </div>
  )
}
