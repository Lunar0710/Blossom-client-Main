import { BoxGeometry, Euler, Group, Matrix4, Mesh, MeshBasicMaterial, MeshStandardMaterial, Vector3, type Object3D } from 'three'
import type * as skinview3d from 'skinview3d'
import { EMOTE_MOVES } from './emotes.generated'

/** The figure an emote moves, as in the game's Emote.Rig; lengths are skin pixels, y points down there. */
export class Rig {
  up = 0; side = 0; lean = 0; turn = 0; tilt = 0; spin = 0; shoulders = 0
  headX = 0; headY = 0; headZ = 0
  air = false
  /** In game the legs walk on; here nobody walks. */
  freeLegs = false
  ra = [0, 0, 0]; la = [0, 0, 0]; rl = [0, 0]; ll = [0, 0]
  right(x: number, y: number, out: number) { this.ra = [x, y, out] }
  left(x: number, y: number, out: number) { this.la = [x, y, -out] }
  rightLeg(x: number, out: number) { this.rl = [x, out] }
  leftLeg(x: number, out: number) { this.ll = [x, -out] }
  legs(right: number, left: number, out: number) { this.rightLeg(right, out); this.leftLeg(left, out) }
}

type Part = 'right' | 'left' | 'head' | 'ground'
const BOX = new BoxGeometry(1, 1, 1)
/** What an emote holds, as in the game's Emote.Props. The boxes of one frame are used again for the next. */
export class Props {
  private readonly groups = { right: new Group(), left: new Group(), head: new Group(), ground: new Group() }
  private readonly used = { right: 0, left: 0, head: 0, ground: 0 }
  constructor(skin: skinview3d.SkinObject) {
    skin.rightArm.add(this.groups.right); skin.leftArm.add(this.groups.left); skin.head.add(this.groups.head); skin.add(this.groups.ground)
  }
  private add(part: Part, x: number, y: number, z: number, w: number, h: number, d: number, turn: number, color: number, glow: boolean) {
    const group = this.groups[part], i = this.used[part]++
    let box = group.children[i] as Mesh<BoxGeometry, MeshStandardMaterial | MeshBasicMaterial> | undefined
    if (!box) { box = new Mesh(BOX, new MeshStandardMaterial({ roughness: 1 })); group.add(box) }
    if (box.material instanceof MeshBasicMaterial !== glow) { box.material.dispose(); box.material = glow ? new MeshBasicMaterial() : new MeshStandardMaterial({ roughness: 1 }) }
    box.material.color.set(color & 0xffffff)
    box.visible = w > 0 && h > 0 && d > 0
    box.position.set(x, y, z); box.scale.set(w || 1, h || 1, d || 1); box.rotation.z = turn
  }
  right(x: number, y: number, z: number, w: number, h: number, d: number, turn: number, color: number, glow: boolean) { this.add('right', x - 1, y - 10, z, w, h, d, turn, color, glow) }
  left(x: number, y: number, z: number, w: number, h: number, d: number, turn: number, color: number, glow: boolean) { this.add('left', x + 1, y - 10, z, w, h, d, turn, color, glow) }
  head(x: number, y: number, z: number, w: number, h: number, d: number, turn: number, color: number, glow: boolean) { this.add('head', x, y, z, w, h, d, turn, color, glow) }
  ground(x: number, y: number, z: number, w: number, h: number, d: number, turn: number, color: number, glow: boolean) { this.add('ground', x, y - 24, z, w, h, d, turn, color, glow) }
  ball(x: number, y: number, z: number, s: number, turn: number, light: number, shade: number) {
    this.ground(x, y, z, s, s * 0.72, s * 0.72, turn, light, false)
    this.ground(x, y, z, s * 0.72, s, s * 0.72, turn, shade, false)
    this.ground(x, y, z, s * 0.74, s * 0.74, s, turn, light, false)
  }
  piece(x: number, y: number, turn: number, ahead: number, down: number, w: number, h: number, d: number, own: number, color: number) {
    const c = Math.cos(turn), s = Math.sin(turn)
    this.ground(x + ahead * c - down * s, y + ahead * s + down * c, 0, w, h, d, own, color, false)
  }
  start() { this.used.right = this.used.left = this.used.head = this.used.ground = 0 }
  /** What the last frame had and this one hasn't goes away. */
  finish() { for (const part of Object.keys(this.groups) as Part[]) this.groups[part].children.forEach((box, i) => { if (i >= this.used[part]) box.visible = false }) }
}
const held = new WeakMap<skinview3d.PlayerObject, Props>()

const m = new Matrix4(), v = new Vector3(), e = new Euler()
const smooth = (x: number) => { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x) }

/** Poses the preview's figure t seconds into an emote. One that ends starts over after a short rest. */
export function applyEmote(player: skinview3d.PlayerObject, id: string, t: number): void {
  const move = EMOTE_MOVES[id]
  resetEmote(player)
  if (!move) return
  if (!move.looping) t %= move.seconds + 0.6
  const k = move.looping ? smooth(t / 0.22) : Math.min(smooth(t / 0.22), smooth((move.seconds - t) / 0.22))
  const r = new Rig()
  move.pose(r, t)

  const yaw = r.turn + r.spin
  const reach = Math.max(Math.cos(r.rl[0]) * Math.cos(r.rl[1]), Math.cos(r.ll[0]) * Math.cos(r.ll[1]))
  const hipY = 12 - r.up + (r.air || r.up < -2 ? 0 : 12 * (1 - reach))
  // Minecraft's model space is this one turned half around x: y and z change their sign, and so do turns around them.
  const turn = (part: Object3D, x: number, y: number, z: number) => part.rotation.set(x * k, -y * k, -z * k, 'ZYX')
  const place = (part: Object3D, x: number, y: number, z: number) => part.position.lerp(v.set(x, -y, -z), k)
  /** Where (x, y) of the straight back ends up, measured from the hips. */
  const at = (part: Object3D, x: number, y: number) => {
    const p = v.set(x, y, 0).applyMatrix4(m.makeRotationFromEuler(e.set(r.lean, yaw, r.tilt, 'ZYX')))
    place(part, r.side + p.x, hipY + p.y, p.z)
  }
  const { head, body, rightArm, leftArm, rightLeg, leftLeg } = player.skin
  // The body hangs from its middle here, not from the neck.
  at(body, 0, -6)
  turn(body, r.lean, yaw, r.tilt)
  at(head, 0, -12)
  turn(head, r.lean * 0.4 + r.headX, yaw + r.headY, r.tilt * 0.4 + r.headZ)
  at(rightArm, -5, -10 - r.shoulders)
  turn(rightArm, r.lean + r.ra[0], yaw + r.ra[1], r.tilt + r.ra[2])
  at(leftArm, 5, -10 - r.shoulders)
  turn(leftArm, r.lean + r.la[0], yaw + r.la[1], r.tilt + r.la[2])
  const c = Math.cos(r.spin), s = Math.sin(r.spin)
  place(rightLeg, r.side - 1.9 * c, hipY, 1.9 * s)
  turn(rightLeg, r.rl[0], r.spin, r.rl[1])
  place(leftLeg, r.side + 1.9 * c, hipY, -1.9 * s)
  turn(leftLeg, r.ll[0], r.spin, r.ll[1])

  if (move.props && (!move.looping ? t < move.seconds : true)) {
    let props = held.get(player)
    if (!props) held.set(player, props = new Props(player.skin))
    props.start()
    move.props(props, t)
    props.finish()
  }

  // The cape goes where the back goes.
  body.updateMatrix()
  player.cape.position.copy(v.set(0, 6, -2).applyMatrix4(body.matrix)).y += 8
  player.cape.quaternion.premultiply(body.quaternion)
}

/** Everything back to standing straight. */
export function resetEmote(player: skinview3d.PlayerObject): void {
  player.resetJoints()
  const props = held.get(player)
  if (props) { props.start(); props.finish() }
  player.position.y = 0
  player.rotation.set(0, 0, 0)
  for (const part of [player.skin.head, player.skin.body, player.skin.rightArm, player.skin.leftArm, player.skin.rightLeg, player.skin.leftLeg]) part.rotation.set(0, 0, 0, 'XYZ')
  player.skin.head.position.set(0, 0, 0)
  player.skin.body.position.set(0, -6, 0)
  player.cape.position.x = 0
  player.cape.rotation.set(0.19, Math.PI, 0)
}
