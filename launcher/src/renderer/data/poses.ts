import * as skinview3d from 'skinview3d'
import { FrontSide } from 'three'

/**
 * How the figure stands on the profile card and in the skin gallery.
 * Angles in radians; arms and legs: x negative is forwards and up, z of the right
 * side negative is outwards, of the left side positive.
 */
type Angles = [number, number, number]
export type PoseId = 'casual' | 'wave' | 'fight' | 'cheer' | 'hero' | 'dab' | 'think' | 'crossed' | 'sit' | 'run'
interface Pose { id: PoseId; label: string; yaw: number; head: Angles; ra: Angles; la: Angles; rl: Angles; ll: Angles; body?: Angles; y?: number; cape?: number }

export const POSES: Pose[] = [
  { id: 'casual', label: 'Lässig', yaw: -0.5, head: [0.04, 0.3, 0.06], ra: [0.12, 0, -0.14], la: [-0.2, 0, 0.12], rl: [-0.12, 0, -0.08], ll: [0.16, 0, 0.08] },
  { id: 'wave', label: 'Winken', yaw: -0.3, head: [-0.05, 0.12, 0.14], ra: [-2.85, 0, -0.42], la: [0.1, 0, 0.14], rl: [0, 0, -0.06], ll: [-0.1, 0, 0.1] },
  { id: 'fight', label: 'Kampf', yaw: -0.65, head: [0.12, 0.45, 0], ra: [-2.2, 0.2, -0.2], la: [-1.15, -0.35, 0], rl: [0.6, 0, -0.12], ll: [-0.6, 0, 0.12], body: [0.12, 0, 0], y: -1, cape: 0.7 },
  { id: 'cheer', label: 'Jubeln', yaw: -0.35, head: [-0.32, 0.1, 0], ra: [-2.9, 0, -0.5], la: [-2.9, 0, 0.5], rl: [-0.65, 0, -0.1], ll: [0.45, 0, 0.1], y: 3, cape: 0.8 },
  { id: 'hero', label: 'Superheld', yaw: -0.55, head: [-0.45, 0.15, 0], ra: [-3.05, 0, -0.05], la: [0.35, 0, 0.3], rl: [0.3, 0, -0.03], ll: [-0.35, 0, 0.06], body: [0.42, 0, 0], y: 3, cape: 1.05 },
  { id: 'dab', label: 'Dab', yaw: -0.15, head: [0.55, 0.55, 0], ra: [-1.75, 0, 1.05], la: [-0.25, 0, 2.15], rl: [0, 0, -0.14], ll: [0, 0, 0.14] },
  { id: 'think', label: 'Nachdenken', yaw: -0.4, head: [0.16, 0.2, 0.1], ra: [-2.15, -0.5, 0.1], la: [-1.0, 0.55, 0], rl: [0, 0, -0.05], ll: [-0.18, 0, 0.08] },
  { id: 'crossed', label: 'Arme verschränkt', yaw: -0.4, head: [-0.08, 0.25, 0], ra: [-1.1, -0.75, 0], la: [-1.0, 0.75, 0], rl: [0, 0, -0.12], ll: [0, 0, 0.12] },
  { id: 'sit', label: 'Sitzen', yaw: -0.6, head: [0.02, 0.35, 0.05], ra: [-0.55, 0, -0.1], la: [-0.55, 0, 0.1], rl: [-1.45, 0.24, 0], ll: [-1.45, -0.24, 0], y: -7, cape: 0.3 },
  { id: 'run', label: 'Rennen', yaw: -0.8, head: [-0.1, 0.35, 0], ra: [-1.15, 0, -0.1], la: [0.95, 0, 0.1], rl: [0.85, 0, 0], ll: [-0.95, 0, 0], body: [0.22, 0, 0], y: 1, cape: 0.95 },
]
export const poseOf = (id: string | undefined) => POSES.find(p => p.id === id) ?? POSES[0]

export function applyPose(player: skinview3d.PlayerObject, id: string | undefined) {
  const p = poseOf(id), { head, rightArm, leftArm, rightLeg, leftLeg } = player.skin
  head.rotation.set(...p.head); rightArm.rotation.set(...p.ra); leftArm.rotation.set(...p.la); rightLeg.rotation.set(...p.rl); leftLeg.rotation.set(...p.ll)
  player.rotation.set(...(p.body ?? [0, 0, 0])); player.position.y = p.y ?? 0
  player.cape.rotation.x = p.cape ?? 0.19
}

/** The preview's walk. The arms stay clear of the cape, and the cape lifts with the pace. */
export const walk = () => new skinview3d.FunctionAnimation(walkPose)
export function walkPose(player: skinview3d.PlayerObject, time: number) {
  const t = time * 7, { head, rightArm, leftArm, rightLeg, leftLeg } = player.skin
  leftLeg.rotation.x = Math.sin(t) * 0.5; rightLeg.rotation.x = -Math.sin(t) * 0.5
  // Forwards further than backwards: behind the back hangs the cape.
  const swing = (s: number) => (s > 0 ? s * 0.22 : s * 0.55)
  leftArm.rotation.x = swing(-Math.sin(t)); rightArm.rotation.x = swing(Math.sin(t))
  leftArm.rotation.z = 0.17 + Math.cos(t) * 0.02; rightArm.rotation.z = -leftArm.rotation.z
  head.rotation.y = Math.sin(t / 4) * 0.2; head.rotation.x = Math.sin(t / 5) * 0.06
  player.cape.rotation.x = 0.42 + Math.sin(t * 2) * 0.03
}

/**
 * Leaves out the inside of sleeves and trouser legs (the skin's outer layer): with an arm raised you
 * look into it from below, and it shows as a dark line around the arm.
 */
export const hideSleeveInsides = (viewer: skinview3d.SkinViewer) => { viewer.playerObject.skin['layer2MaterialBiased'].side = FrontSide }

let studio: skinview3d.SkinViewer | null = null, queue: Promise<unknown> = Promise.resolve()
/** A picture of a skin in a pose, for tiles. One after another: they share one viewer. */
export function skinPicture(url: string, slim: boolean, pose: PoseId = 'casual'): Promise<string> {
  const job = queue.then(async () => {
    studio ??= new skinview3d.SkinViewer({ canvas: document.createElement('canvas'), width: 170, height: 210, pixelRatio: 3, renderPaused: true })
    studio.zoom = 0.86
    hideSleeveInsides(studio)
    await studio.loadSkin(url, { model: slim ? 'slim' : 'default' })
    applyPose(studio.playerObject, pose)
    studio.playerWrapper.rotation.y = poseOf(pose).yaw
    studio.render()
    return studio.canvas.toDataURL('image/png')
  })
  queue = job.catch(() => {})
  return job
}
