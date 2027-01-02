import { useEffect, useState } from 'react'
import { BUILTIN_CAPES, capeTextureUrl } from '../data/capes'
import { communityId, communityTexture } from '../data/communityCapes'
import { findCosmetic, type EquippedCosmetics, type CosmeticVariants } from '../data/cosmetics'
import { loadVariants } from '../data/gameCatalog'

const api = (window as any).crystal

/** What you wear, ready for SkinPreview3D: cape, cosmetics and their colours. Empty while `on` is false. */
export function useOwnLook(on: boolean) {
  const [look, setLook] = useState<{ l: EquippedCosmetics; capeUrl: string | null; capeName: string | null; variants: CosmeticVariants } | null>(null)
  useEffect(() => {
    if (!on) { setLook(null); return }
    let alive = true
    ;(async () => {
      const [l, variants]: [EquippedCosmetics | null, CosmeticVariants] = await Promise.all([api?.getLoadout(), loadVariants()])
      if (!l) return
      const def = BUILTIN_CAPES.find(c => `builtin:${c.id}` === l.cape)
      const capeUrl: string | null = l.cape?.startsWith('custom:') ? (await api?.getCapeDataUrl(l.cape.slice(7))) ?? null
        : communityId(l.cape) ? await communityTexture(communityId(l.cape)!).catch(() => null)
          : def ? capeTextureUrl(def) : null
      const capeName: string | null = l.cape?.startsWith('custom:') ? ((await api?.listCustomCapes()) ?? []).find((c: { id: string }) => c.id === l.cape!.slice(7))?.name ?? null
        : def?.name ?? null
      if (alive) setLook({ l, capeUrl, capeName, variants })
    })()
    return () => { alive = false }
  }, [on])
  if (!look) return {}
  const { l, capeUrl, capeName, variants } = look
  return {
    capeUrl, capeName, variants,
    hat: findCosmetic('hat', l.hat), bandana: findCosmetic('bandana', l.bandana), mask: findCosmetic('mask', l.mask), wings: findCosmetic('wings', l.wings),
    backpack: findCosmetic('backpack', l.backpack), aura: findCosmetic('aura', l.aura), pet: findCosmetic('pet', l.pet),
  }
}
