import { Euler, Matrix4, Vector3, type Object3D } from 'three'
import type * as skinview3d from 'skinview3d'
import { EMOTE_MOVES } from './emotes.generated'

/** The figure an emote moves, as in the game's Emote.Rig; lengths are skin pixels, y points down there. */
export class Rig {
  up = 0; side = 0; lean = 0; turn = 0; tilt = 0; spin = 0; shoulders = 0
  headX = 0; headY = 0; headZ = 0
  air = false
  ra = [0, 0, 0]; la = [0, 0, 0]; rl = [0, 0]; ll = [0, 0]
  right(x: number, y: number, out: number) { this.ra = [x, y, out] }
  left(x: number, y: number, out: number) { this.la = [x, y, -out] }
  rightLeg(x: number, out: number) { this.rl = [x, out] }
  leftLeg(x: number, out: number) { this.ll = [x, -out] }
  legs(right: number, left: number, out: number) { this.rightLeg(right, out); this.leftLeg(left, out) }
}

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

  // The cape goes where the back goes.
  body.updateMatrix()
  player.cape.position.copy(v.set(0, 6, -2).applyMatrix4(body.matrix)).y += 8
  player.cape.quaternion.premultiply(body.quaternion)
}

/** Everything back to standing straight. */
export function resetEmote(player: skinview3d.PlayerObject): void {
  player.resetJoints()
  player.position.y = 0
  player.rotation.set(0, 0, 0)
  for (const part of [player.skin.head, player.skin.body, player.skin.rightArm, player.skin.leftArm, player.skin.rightLeg, player.skin.leftLeg]) part.rotation.set(0, 0, 0, 'XYZ')
  player.skin.head.position.set(0, 0, 0)
  player.skin.body.position.set(0, -6, 0)
  player.cape.position.x = 0
  player.cape.rotation.set(0.19, Math.PI, 0)
}
