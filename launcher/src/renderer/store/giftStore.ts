import { create } from 'zustand'

/** Cosmetics this player was given one by one, whatever their rank: item ids, capes as "cape:<id>". */
export const useGifts = create<{ ids: string[] }>(() => ({ ids: [] }))

export const hasGift = (id: string) => useGifts.getState().ids.includes(id)

export async function loadGifts() {
  const ids = await (window as any).crystal?.getGifts?.().catch(() => null)
  if (Array.isArray(ids)) useGifts.setState({ ids })
}
