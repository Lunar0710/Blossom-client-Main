import { create } from 'zustand'
import { customCapeFront, pictureToCapeTexture } from './capes'

const api = (window as any).crystal

export interface CommunityCape { id: string; name: string; by: string; at: number; state?: 'waiting' | 'ok' | 'no'; reason?: string }

/** `capes` is null until the server has answered. */
export const useCommunity = create<{
  capes: CommunityCape[] | null
  waiting: CommunityCape[]
  mine: CommunityCape[]
  team: boolean
  reasons: string[]
  /** This account is connected to the Blossom server, so it can hand capes in. */
  online: boolean
}>(() => ({ capes: null, waiting: [], mine: [], team: false, reasons: [], online: false }))

export async function loadCommunity() {
  const [capes, desk] = await Promise.all([api?.communityCapes?.().catch(() => null), api?.communityDesk?.().catch(() => null)])
  useCommunity.setState({
    ...(Array.isArray(capes) ? { capes } : {}),
    ...(desk?.ok ? { waiting: desk.waiting ?? [], mine: desk.mine ?? [], team: !!desk.team, reasons: desk.reasons ?? [], online: true } : { online: false }),
  })
}

/** In the outfit a community cape stands like a built-in one, so game and launcher can pass it back and forth. */
export const communityId = (worn: string | null | undefined) => (worn && /^builtin:cc-[0-9a-f]{20}$/.test(worn) ? worn.slice('builtin:'.length) : null)

const faces = new Map<string, Promise<string | null>>()
/** The front of an approved cape; `waiting` asks for one only the team and its author may see. */
export function communityFace(id: string, waiting = false): Promise<string | null> {
  const key = `${id}${waiting}`
  let face = faces.get(key)
  if (!face) {
    face = Promise.resolve((waiting ? api?.communityWaitingPicture?.(id) : api?.communityPicture?.(id)) ?? null).catch(() => null)
    faces.set(key, face)
    face.then(url => { if (!url) faces.delete(key) })
  }
  return face
}

const read = async (url: string) => { const img = new Image(); img.src = url; await img.decode(); return img }

/** The same cape as a texture for figure and game. */
export async function communityTexture(id: string): Promise<string | null> {
  const face = await communityFace(id)
  return face ? pictureToCapeTexture(await read(face)) : null
}

/** An own cape's front in the one size the server takes. */
export async function faceForUpload(capeUrl: string): Promise<string> {
  const img = await read(await customCapeFront(capeUrl))
  const out = document.createElement('canvas')
  out.width = 160; out.height = 256
  const ctx = out.getContext('2d')!
  // Pixel capes come enlarged already, pictures get smaller: both want smoothing only when shrinking.
  ctx.imageSmoothingEnabled = img.naturalWidth > 160
  ctx.imageSmoothingQuality = 'high'
  ctx.drawImage(img, 0, 0, 160, 256)
  return out.toDataURL('image/png')
}
