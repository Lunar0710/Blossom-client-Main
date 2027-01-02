import { t } from '@/i18n'
import React, { useState, useEffect, useMemo, useRef } from 'react'
import { useSearchParams } from 'react-router-dom'
import { Check, Pencil, Upload, Trash2, X, Lock, Search, Smile, GripVertical, Star, Dices, Undo2, Volume2 } from 'lucide-react'
import { Page, PageHeader, EmptyState } from '../ui/Page'
import { CommunityTab } from '../ui/CommunityTab'
import { OutfitsPanel } from '../ui/OutfitsPanel'
import { notify } from '../../store/notificationStore'
import { BUILTIN_CAPES, capeTextureUrl, customCapeFront, capePreviewUrl, isCapeTexture, pictureToCapeTexture, canUseCape, capeFrameUrls, capeAnimationStrip } from '../../data/capes'
import { ANIMATION_FRAMES, ANIMATION_FPS } from '../../data/animatedCapes'
import {
  SLOTS, CosmeticSlot, NonCapeSlot, COSMETICS_BY_SLOT, EMPTY_LOADOUT, CosmeticDef, CosmeticVariant, CosmeticVariants,
  EquippedCosmetics, findCosmetic, syncLoadoutToGame, variantOf, EMOTES, MAX_WHEEL_EMOTES, canUseCosmetic,
} from '../../data/cosmetics'
import { EMOTES_WITH_SOUND } from '../../data/emotes.generated'
import { communityFace, communityId, communityTexture, loadCommunity, useCommunity } from '../../data/communityCapes'
import { thumbnail, cachedThumbnail } from '../../data/cosmeticThumbs'
import { hasGift, loadGifts, useGifts } from '../../store/giftStore'
import { pictureOf } from '../../data/cosmeticPictures'
import { syncCatalogToGame, loadEmoteWheel, loadVariants, loadFavorites } from '../../data/gameCatalog'
import { SkinPreview3D } from '../ui/SkinPreview3D'
import { SkinGallery } from '../ui/SkinGallery'
import { ProfileCardDialog } from '../ui/ProfileCardDialog'
import { RankId, RANKS, meetsRank, lockLabel } from '../../data/ranks'

interface CustomCape {
  id: string
  name: string
  fileName: string
}

type Tab = CosmeticSlot | 'community' | 'emote' | 'skin' | 'fav'
type Filter = 'all' | 'owned' | 'locked' | 'new'

const FILTERS: { id: Filter; label: string }[] = [
  { id: 'all', label: 'Alle' },
  { id: 'owned', label: 'Verfügbar' },
  { id: 'locked', label: 'Gesperrt' },
  { id: 'new', label: 'Neu' },
]

const NON_CAPE_SLOTS = Object.keys(COSMETICS_BY_SLOT) as NonCapeSlot[]
const SLOT_LABEL = Object.fromEntries(SLOTS.map(s => [s.id, s.label])) as Record<CosmeticSlot, string>

const TABS: { id: Tab; label: string }[] = [{ id: 'fav', label: 'Favoriten' }, SLOTS[0], { id: 'community', label: 'Community' }, ...SLOTS.slice(1), { id: 'skin', label: 'Skins' }, { id: 'emote', label: 'Emotes' }]

const api = (window as any).crystal

export function Cosmetics() {
  const [tab, setTabState] = useState<Tab>(() => (localStorage.getItem('cosmeticsTab') as Tab | null) ?? 'cape')
  const setTab = (t: Tab) => { setTabState(t); setQuery(''); localStorage.setItem('cosmeticsTab', t) }
  const [loadout, setLoadout] = useState<EquippedCosmetics>(EMPTY_LOADOUT)
  const [loadoutLoaded, setLoadoutLoaded] = useState(false)
  const [variants, setVariants] = useState<CosmeticVariants>({})
  // The quick search (Strg+K) opens this page with ?q=<name>, the menu at the top right with ?tab=.
  const [params] = useSearchParams()
  const [query, setQuery] = useState(params.get('q') ?? '')
  useEffect(() => { const wanted = params.get('q'); if (wanted) setQuery(wanted); const tab = params.get('tab') as Tab | null; if (tab) setTab(tab) }, [params])
  const [favorites, setFavorites] = useState<string[]>([])
  /** What was worn before each change, for "Rückgängig". */
  const [past, setPast] = useState<{ loadout: EquippedCosmetics; variants: CosmeticVariants }[]>([])
  /** The item under the mouse: the figure tries it on, nothing is saved. */
  const [tryOn, setTryOn] = useState<{ slot: CosmeticSlot; id: string } | null>(null)
  // The bar only needs a background once tiles slide under it.
  const barTop = useRef<HTMLDivElement | null>(null)
  const [barStuck, setBarStuck] = useState(false)
  useEffect(() => {
    if (!barTop.current) return
    const watch = new IntersectionObserver(([e]) => setBarStuck(!e.isIntersecting), { root: document.getElementById('main') })
    watch.observe(barTop.current)
    return () => watch.disconnect()
  }, [])
  const tryTimer = useRef<ReturnType<typeof setTimeout>>()
  const [filter, setFilter] = useState<Filter>('all')
  const [wheel, setWheel] = useState<string[]>([])
  /** The emote the figure shows on the emote tab. */
  const [emote, setEmote] = useState<string | null>(null)

  /** The uploaded cape whose name is being written. */
  const [naming, setNaming] = useState<string | null>(null)
  const [customCapes, setCustomCapes] = useState<CustomCape[]>([])
  const [customThumbs, setCustomThumbs] = useState<Record<string, string>>({})
  const [customFronts, setCustomFronts] = useState<Record<string, string>>({})
  const [uploading, setUploading] = useState(false)
  /** Community capes on the figure, by id: their texture and front, once they are here. */
  const [communityLooks, setCommunityLooks] = useState<Record<string, { texture: string; front: string }>>({})
  const community = useCommunity(s => s.capes)
  const waitingCount = useCommunity(s => (s.team ? s.waiting.length : 0))
  useEffect(() => { loadCommunity() }, [])
  useEffect(() => (window as any).crystal?.on('social:event', (m: any) => {
    // Someone handed a cape in, the team decided, or the connection is only up now.
    if (m?.t === 'capes-waiting' || m?.t === 'cape-decided' || (m?.t === 'state' && m.state === 'online')) loadCommunity()
  }), [])

  const [skinUser, setSkinUser] = useState('')
  const [skinDataUrl, setSkinDataUrl] = useState<string | null>(null)
  const [skinSlim, setSkinSlim] = useState(false)
  const [loadingSkin, setLoadingSkin] = useState(false)
  const [rank, setRank] = useState<RankId>('member')
  const [rankLoaded, setRankLoaded] = useState(false)
  const gifts = useGifts(s => s.ids)
  const [showCard, setShowCard] = useState(false)

  useEffect(() => {
    ;(async () => {
      // Things put on in the in-game menu come over first, so the page shows them.
      await api?.adoptGameSelection?.().catch(() => false)
      await loadGifts()
      api?.getRank().then((r: RankId) => { setRank(r); setRankLoaded(true) })
      setVariants(await loadVariants())
      setWheel(await loadEmoteWheel())
      setFavorites(await loadFavorites())
      const l: EquippedCosmetics | null = await api?.getLoadout()
      if (l) setLoadout({ ...EMPTY_LOADOUT, ...l })
      setLoadoutLoaded(true)
    })()
    refreshCustom()

    // Start on the logged-in player's own skin so the preview isn't empty.
    api?.getProfile().then((p: { username: string } | null) => {
      if (p?.username) {
        setSkinUser(p.username)
        loadSkin(p.username)
      }
    })
  }, [])

  async function refreshCustom() {
    const list: CustomCape[] = (await api?.listCustomCapes()) || []
    setCustomCapes(list)
    for (const cape of list) {
      const url = await api?.getCapeDataUrl(cape.id)
      if (!url) continue
      setCustomThumbs(prev => ({ ...prev, [cape.id]: url }))
      const front = await customCapeFront(url).catch(() => null)
      if (front) setCustomFronts(prev => ({ ...prev, [cape.id]: front }))
    }
  }

  async function loadSkin(username: string) {
    if (!username.trim()) return
    setLoadingSkin(true)
    const result = await api?.fetchSkin(username.trim())
    setLoadingSkin(false)

    if (result?.success) {
      setSkinDataUrl(result.dataUrl)
      setSkinSlim(!!result.slim)
    } else {
      setSkinDataUrl(null)
      notify({ type: 'error', message: result?.error || 'Skin konnte nicht geladen werden' })
    }
  }

  async function equip(slotId: CosmeticSlot, id: string | null, required?: RankId) {
    if (id && required && !meetsRank(rank, required) && !hasGift(id)) {
      notify({ type: 'info', message: `Dieses Item ist ${lockLabel(required)} vorbehalten` })
      return
    }
    await wear({ ...loadout, [slotId]: loadout[slotId] === id ? null : id })
  }

  /** Every change of clothes goes through here, so each one can be undone. */
  async function wear(next: EquippedCosmetics, nextVariants?: CosmeticVariants) {
    setPast(p => [...p.slice(-19), { loadout, variants }])
    setLoadout(next)
    if (nextVariants) {
      setVariants(nextVariants)
      await api?.setSetting('cosmeticVariants', nextVariants)
    }
    await api?.setLoadout(next)
  }

  async function undo() {
    const last = past[past.length - 1]
    if (!last) return
    setPast(p => p.slice(0, -1))
    setLoadout(last.loadout)
    setVariants(last.variants)
    await api?.setSetting('cosmeticVariants', last.variants)
    await api?.setLoadout(last.loadout)
  }

  /** A random outfit from everything the rank may wear. Wings and backpack never together. */
  function randomOutfit() {
    const next: EquippedCosmetics = { ...EMPTY_LOADOUT }
    const nextVariants = { ...variants }
    const pick = <T,>(list: T[]): T | undefined => list[Math.floor(Math.random() * list.length)]
    const back: NonCapeSlot = Math.random() < 0.5 ? 'wings' : 'backpack'
    const chances: [NonCapeSlot, number][] = [['hat', 0.85], [back, 0.65], ['pet', 0.6], ['aura', 0.35], ['mask', 0.25], ['bandana', 0.2]]
    for (const [slot, chance] of chances) {
      const def = Math.random() < chance ? pick(COSMETICS_BY_SLOT[slot].filter(canUse)) : undefined
      if (!def) continue
      next[slot] = def.id
      const v = def.variants && pick(def.variants)
      if (v) nextVariants[def.id] = v.id
    }
    const cape = pick(BUILTIN_CAPES.filter(c => canUseCape(rank, c)))
    if (cape && Math.random() < 0.85) next.cape = `builtin:${cape.id}`
    wear(next, nextVariants)
  }

  async function toggleFavorite(id: string) {
    const next = favorites.includes(id) ? favorites.filter(f => f !== id) : [...favorites, id]
    setFavorites(next)
    await api?.setSetting('cosmeticFavorites', next)
    syncCatalogToGame(rank).catch(() => {})
  }

  /** A short pause before the figure changes, so sweeping over the grid doesn't flicker. */
  function hover(item: { slot: CosmeticSlot; id: string } | null) {
    clearTimeout(tryTimer.current)
    tryTimer.current = setTimeout(() => setTryOn(item), item ? 130 : 220)
  }
  useEffect(() => () => clearTimeout(tryTimer.current), [])

  async function chooseVariant(def: CosmeticDef, variantId: string) {
    const next = { ...variants, [def.id]: variantId }
    // Picking a colour of an item you don't wear puts it on.
    await wear(canUse(def) ? { ...loadout, [def.slot]: def.id } : loadout, next)
  }

  async function takeAllOff() {
    await wear({ ...EMPTY_LOADOUT })
  }

  /** An own picture as a cape; `wearIt` puts it on at once. Gives back its id. */
  async function uploadCape(wearIt = true): Promise<string | null> {
    setUploading(true)
    const cape = await api?.uploadCape()
    setUploading(false)
    if (cape) {
      // A normal picture (anything not already shaped like a 2:1 cape texture)
      // becomes a detailed HD cape, cropped around its centre.
      const original = await api?.getCapeDataUrl(cape.id)
      if (original) {
        const img = await new Promise<HTMLImageElement | null>(resolve => {
          const el = new Image()
          el.onload = () => resolve(el)
          el.onerror = () => resolve(null)
          el.src = original
        })
        if (img && !isCapeTexture(img.naturalWidth, img.naturalHeight)) {
          await api?.replaceCapeImage(cape.id, pictureToCapeTexture(img))
        }
      }
      notify({ type: 'success', title: cape.name, message: 'Cape hochgeladen' })
      // Awaited: equipping before the thumbnail is loaded leaves equippedCapeUrl
      // null, which the sync effect deliberately skips — the cape would then
      // only reach the game on a later re-render.
      await refreshCustom()
      if (wearIt) equip('cape', `custom:${cape.id}`)
      // A file's name is rarely a good one.
      setNaming(cape.id)
    }
    return cape?.id ?? null
  }

  async function renameCustom(id: string, name: string) {
    setNaming(null)
    if (name.trim() && await api?.renameCape(id, name)) refreshCustom()
  }

  async function removeCustom(id: string, e: React.MouseEvent) {
    e.stopPropagation()
    await api?.removeCape(id)
    if (loadout.cape === `custom:${id}`) equip('cape', null)
    refreshCustom()
  }

  // The picker tile and the 3D model share this exact texture, so what you see
  // in the grid is what lands on the character.
  const wornCommunity = communityId(loadout.cape), triedCommunity = tryOn?.slot === 'cape' ? communityId(tryOn.id) : null
  useEffect(() => {
    for (const id of [wornCommunity, triedCommunity]) {
      if (!id || communityLooks[id]) continue
      Promise.all([communityTexture(id), communityFace(id)]).then(([texture, front]) => { if (texture && front) setCommunityLooks(c => ({ ...c, [id]: { texture, front } })) }).catch(() => {})
    }
  }, [wornCommunity, triedCommunity])
  const equippedCapeUrl = (() => {
    if (!loadout.cape) return null
    if (wornCommunity) return communityLooks[wornCommunity]?.texture ?? null
    if (loadout.cape.startsWith('custom:')) return customThumbs[loadout.cape.slice(7)] ?? null
    const def = BUILTIN_CAPES.find(c => `builtin:${c.id}` === loadout.cape)
    return def ? capeTextureUrl(def) : null
  })()

  // Every built-in cape only ever exists as a canvas data URL inside this
  // renderer process — the in-game client can't reach that, so whenever the
  // equipped cape changes (including on load), push the actual PNG bytes out
  // to a file the Java mod reads. Skipped while a custom cape's thumbnail
  // hasn't loaded yet, so we don't briefly sync "no cape" over a real one.
  const equippedDef = loadout.cape?.startsWith('builtin:') ? BUILTIN_CAPES.find(c => `builtin:${c.id}` === loadout.cape) : undefined
  const animatedDef = equippedDef?.animate ? equippedDef : undefined

  useEffect(() => {
    if (!loadoutLoaded) return // before that nothing seems to be worn
    if ((wornCommunity || loadout.cape?.startsWith('custom:')) && !equippedCapeUrl) return
    // Animated capes go to the game as a strip of frames instead.
    if (animatedDef) {
      api?.syncCapeAnimation(capeAnimationStrip(animatedDef), ANIMATION_FRAMES, ANIMATION_FPS, animatedDef.id)
      return
    }
    // The id lets other Blossom players see built-in and community capes; own uploads stay private.
    api?.syncEquippedCape(equippedCapeUrl, equippedDef?.id ?? wornCommunity)
  }, [equippedCapeUrl, animatedDef?.id, loadoutLoaded])

  // The 3D preview plays animated capes at the same speed as the game.
  const [frame, setFrame] = useState(0)
  useEffect(() => {
    if (!animatedDef) return
    const timer = setInterval(() => setFrame(f => (f + 1) % ANIMATION_FRAMES), 1000 / ANIMATION_FPS)
    return () => clearInterval(timer)
  }, [animatedDef?.id])
  const wornCapeUrl = animatedDef ? capeFrameUrls(animatedDef)[frame] ?? equippedCapeUrl : equippedCapeUrl
  const triedCape = tryOn?.slot === 'cape' ? tryOn.id : null
  const triedCapeDef = triedCape?.startsWith('builtin:') ? BUILTIN_CAPES.find(c => `builtin:${c.id}` === triedCape) : undefined
  const previewCapeUrl = triedCape ? (triedCapeDef ? capeTextureUrl(triedCapeDef) : triedCommunity ? communityLooks[triedCommunity]?.texture ?? wornCapeUrl : customThumbs[triedCape.slice(7)] ?? wornCapeUrl) : wornCapeUrl
  const shown = tryOn ? { ...loadout, [tryOn.slot]: tryOn.id } : loadout

  // Hats, masks, wings… reach the game the same way: the resolved colours and
  // shapes go to a file the Java client reads. Rank-locked items are flagged so
  // the client hides them again if the rank runs out.
  const nonCapeKey = NON_CAPE_SLOTS.map(s => `${loadout[s]}:${loadout[s] ? variants[loadout[s]!] ?? '' : ''}`).join('|')
  useEffect(() => {
    // Not before the saved loadout has arrived: syncing the empty initial state
    // briefly took everything off in a running game each time the page opened.
    if (loadoutLoaded) syncLoadoutToGame(loadout, variants)
  }, [nonCapeKey, loadoutLoaded, gifts])

  // The in-game menu's catalog follows the rank (locks) and the outfits.
  useEffect(() => {
    if (rankLoaded) syncCatalogToGame(rank).catch(() => {})
  }, [rankLoaded, rank, gifts])

  // A timed rank can run out while a perk cape is still equipped; take it off
  // then, but only once the real rank has arrived, never on the initial default.
  useEffect(() => {
    if (wornCommunity) {
      // Taken out of the community meanwhile.
      if (community && !community.some(c => c.id === wornCommunity)) equip('cape', null)
      return
    }
    if (!rankLoaded || !loadout.cape?.startsWith('builtin:')) return
    const def = BUILTIN_CAPES.find(c => `builtin:${c.id}` === loadout.cape)
    // Or it is one of the pixel capes 2.0 no longer has.
    if (!def || !canUseCape(rank, def)) equip('cape', null)
  }, [rankLoaded, rank, loadout.cape, gifts, community])

  const canUse = (def: CosmeticDef) => canUseCosmetic(rank, def)
  const passes = (def: CosmeticDef) =>
    filter === 'all' || (filter === 'owned' && canUse(def)) || (filter === 'locked' && !canUse(def)) || (filter === 'new' && !!def.isNew)

  const q = query.trim().toLowerCase()
  // A search looks through every category at once.
  const searchResults = useMemo(() => {
    if (!q) return null
    const has = (name: string) => name.toLowerCase().includes(q) || t(name).toLowerCase().includes(q)
    const items = NON_CAPE_SLOTS.flatMap(s => COSMETICS_BY_SLOT[s]).filter(d => has(d.name) || has(SLOT_LABEL[d.slot]))
    const capes = BUILTIN_CAPES.filter(c => has(c.name))
    return { items, capes }
  }, [q])

  /** Things you can wear first, locked ones after them. */
  const usableFirst = <T,>(list: T[], ok: (x: T) => boolean) => [...list.filter(ok), ...list.filter(x => !ok(x))]
  const visibleCapes = usableFirst(BUILTIN_CAPES, c => canUseCape(rank, c)).filter(c => filter === 'all' || (filter === 'owned' ? canUseCape(rank, c) : filter === 'locked' ? !canUseCape(rank, c) : false))

  function equippedLabel(slotId: CosmeticSlot): string | null {
    const value = loadout[slotId]
    if (!value) return null
    if (slotId === 'cape') {
      if (wornCommunity) return community?.find(c => c.id === wornCommunity)?.name ?? 'Community-Cape'
      return value.startsWith('custom:')
        ? customCapes.find(c => `custom:${c.id}` === value)?.name ?? 'Eigenes Cape'
        : BUILTIN_CAPES.find(c => `builtin:${c.id}` === value)?.name ?? null
    }
    const def = findCosmetic(slotId as NonCapeSlot, value)
    if (!def) return null
    const v = variantOf(def, variants)
    return v && def.variants!.length > 1 ? `${def.name} · ${v.name}` : def.name
  }

  function wornPicture(slotId: CosmeticSlot): string | undefined {
    const value = loadout[slotId]
    if (!value) return undefined
    if (slotId !== 'cape') {
      const def = findCosmetic(slotId, value)
      return def ? pictureOf(def.id, variantOf(def, variants)?.id) : undefined
    }
    if (value.startsWith('custom:')) return customFronts[value.slice(7)]
    if (wornCommunity) return communityLooks[wornCommunity]?.front
    return equippedDef ? capePreviewUrl(equippedDef, 18) : undefined
  }

  const favoriteItems = NON_CAPE_SLOTS.flatMap(s => COSMETICS_BY_SLOT[s]).filter(d => favorites.includes(d.id))
  const favoriteCapes = BUILTIN_CAPES.filter(c => favorites.includes(`builtin:${c.id}`))

  // The item in this tab that's worn and has colours to choose from.
  const wornWithVariants = tab !== 'cape' && tab !== 'emote' && tab !== 'skin' && tab !== 'fav' && tab !== 'community' ? findCosmetic(tab, loadout[tab]) : null

  async function toggleWheel(id: string) {
    let next = wheel.includes(id) ? wheel.filter(e => e !== id) : [...wheel, id]
    if (next.length > MAX_WHEEL_EMOTES) {
      notify({ type: 'info', message: `Höchstens ${MAX_WHEEL_EMOTES} Emotes passen aufs Rad` })
      return
    }
    if (!next.length) next = wheel
    setWheel(next)
    await api?.setSetting('emoteWheel', next)
    await api?.syncEmoteWheel?.(next)
  }

  async function moveWheel(id: string, by: number) {
    const i = wheel.indexOf(id), j = i + by
    if (i < 0 || j < 0 || j >= wheel.length) return
    const next = [...wheel]
    ;[next[i], next[j]] = [next[j], next[i]]
    setWheel(next)
    await api?.setSetting('emoteWheel', next)
    await api?.syncEmoteWheel?.(next)
  }

  const itemTile = (item: CosmeticDef, showSlot = false) => {
    const locked = !canUse(item)
    return (
      <ItemTile
        key={item.id}
        def={item}
        variants={variants}
        selected={loadout[item.slot] === item.id}
        locked={locked ? lockLabel(item.requiredRank!) : undefined}
        slotLabel={showSlot ? SLOT_LABEL[item.slot] : undefined}
        onClick={() => equip(item.slot, item.id, item.requiredRank)}
        onVariant={v => chooseVariant(item, v)}
        favorite={favorites.includes(item.id)}
        onFavorite={() => toggleFavorite(item.id)}
        onHover={on => hover(on ? { slot: item.slot, id: item.id } : null)}
      />
    )
  }

  const capeTile = (cape: typeof BUILTIN_CAPES[number]) => {
    const id = `builtin:${cape.id}`
    const locked = !canUseCape(rank, cape)
    // A rank cape names its one rank; other locked capes say "Blossom+" or "Team".
    const lockText = cape.exactRank && cape.requiredRank ? RANKS[cape.requiredRank].label : cape.requiredRank ? lockLabel(cape.requiredRank) : ''
    return (
      <Tile
        key={cape.id}
        selected={loadout.cape === id}
        onClick={() => locked
          ? notify({ type: 'info', message: `Dieses Cape ist ${lockText} vorbehalten` })
          : equip('cape', id)}
        label={cape.name}
        background={`url(${capePreviewUrl(cape, 18)}) center/cover`}
        lockedLabel={locked ? lockText : undefined}
        pixelated={!cape.hd}
        tall
        favorite={favorites.includes(id)}
        onFavorite={() => toggleFavorite(id)}
        onHover={on => hover(on ? { slot: 'cape', id } : null)}
      />
    )
  }

  return (
    <Page wide>
      <PageHeader
        title="Cosmetics"
        actions={
          <>
            <button onClick={undo} disabled={!past.length} title="Letzte Änderung rückgängig machen" className="crystal-btn-ghost text-[13px] inline-flex items-center gap-1.5 disabled:opacity-40"><Undo2 size={14} /> Rückgängig</button>
            <button onClick={randomOutfit} title="Zieht dir ein zufälliges Outfit an" className="crystal-btn-ghost text-[13px] inline-flex items-center gap-1.5"><Dices size={14} /> Zufall</button>
            <button onClick={takeAllOff} className="crystal-btn-ghost text-[13px]">Alles ablegen</button>
            <button onClick={() => setShowCard(true)} className="crystal-btn-ghost text-[13px]">Profil-Karte</button>
          </>
        }
      />

      {showCard && (
        <ProfileCardDialog
          onClose={() => setShowCard(false)}
          data={{
            username: skinUser || 'Spieler',
            rank,
            skinDataUrl,
            slim: skinSlim,
            capeUrl: equippedCapeUrl,
            capeName: equippedLabel('cape'),
          }}
          figure={{
            capeUrl: previewCapeUrl,
            hat: findCosmetic('hat', loadout.hat),
            bandana: findCosmetic('bandana', loadout.bandana),
            mask: findCosmetic('mask', loadout.mask),
            wings: findCosmetic('wings', loadout.wings),
            backpack: findCosmetic('backpack', loadout.backpack),
            aura: findCosmetic('aura', loadout.aura),
            pet: findCosmetic('pet', loadout.pet),
            variants,
          }}
        />
      )}

      <div className="grid grid-cols-1 lg:grid-cols-[300px_minmax(0,1fr)] gap-6 items-start">
        <aside className="lg:sticky lg:top-4 space-y-3">
          <div className="crystal-card overflow-hidden">
            <div className="flex justify-center bg-crystal-panel/60 border-b border-crystal-border pt-2">
              <SkinPreview3D
                skinDataUrl={skinDataUrl}
                slim={skinSlim}
                capeUrl={previewCapeUrl}
                hat={findCosmetic('hat', shown.hat)}
                bandana={findCosmetic('bandana', shown.bandana)}
                mask={findCosmetic('mask', shown.mask)}
                wings={findCosmetic('wings', shown.wings)}
                backpack={findCosmetic('backpack', shown.backpack)}
                aura={findCosmetic('aura', shown.aura)}
                pet={findCosmetic('pet', shown.pet)}
                variants={variants}
                emote={tab === 'emote' ? emote : null}
                width={296}
                height={284}
              />
            </div>
            <div className="grid grid-cols-4 gap-1.5 p-2.5">
              {SLOTS.map(({ id, label }) => (
                <WornSlot key={id} label={label} name={equippedLabel(id)} picture={wornPicture(id)} active={tab === id && !q}
                  tall={id === 'cape'} onOpen={() => setTab(id)} onTakeOff={() => equip(id, null)} />
              ))}
            </div>
          </div>

          <OutfitsPanel
            loadout={loadout}
            variants={variants}
            rank={rank}
            onApply={(next, nextVariants) => {
              wear(next, nextVariants && { ...variants, ...nextVariants })
            }}
            onChange={() => syncCatalogToGame(rank).catch(() => {})}
          />
        </aside>

        <div className="min-w-0">
          {/* Stays in reach while the grid scrolls. */}
          <div ref={barTop} />
          <div className={`sticky top-0 z-20 -mx-2 px-2 pt-1 pb-3 mb-1 ${barStuck ? 'bg-crystal-bg' : ''}`}>
            <div className="flex flex-wrap gap-1.5" role="tablist">
              {TABS.map(t => {
                const on = tab === t.id && !q
                return (
                  <button key={t.id} role="tab" aria-selected={on} onClick={() => setTab(t.id)}
                    className={`inline-flex items-center gap-1.5 h-9 px-3.5 rounded-[11px] text-[13.5px] transition-colors ${
                      on ? 'bg-crystal-accent text-black font-semibold' : 'bg-crystal-card text-crystal-text hover:bg-crystal-accent/[0.16]'}`}>
                    {t.id === 'fav' && <Star size={13} fill={favorites.length ? 'currentColor' : 'none'} />}
                    {t.label}
                    {t.id === 'community' && waitingCount > 0 && <span className={`min-w-[18px] px-1 rounded-full text-center text-[11px] leading-[18px] ${on ? 'bg-black/60 text-white' : 'bg-crystal-accent text-black'}`} title="Warten auf Freigabe">{waitingCount}</span>}
                    {t.id in loadout && loadout[t.id as CosmeticSlot] && <i className={`w-1.5 h-1.5 rounded-full ${on ? 'bg-black/60' : 'bg-crystal-accent'}`} aria-label="angezogen" />}
                  </button>
                )
              })}
            </div>
            {tab !== 'skin' && tab !== 'community' && (
              <div className="flex flex-wrap items-center gap-2 mt-2.5">
                <div className="relative flex-1 min-w-[180px] max-w-[340px]">
                  <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
                  <input
                    value={query}
                    onChange={e => setQuery(e.target.value)}
                    onKeyDown={e => e.key === 'Escape' && setQuery('')}
                    placeholder={tab === 'emote' ? 'Emotes durchsuchen' : 'Alle Cosmetics durchsuchen'}
                    aria-label={tab === 'emote' ? 'Emotes durchsuchen' : 'Cosmetics durchsuchen'}
                    className="crystal-input w-full pl-9 pr-8 text-[13.5px]"
                  />
                  {query && <button onClick={() => setQuery('')} aria-label="Suche leeren" className="absolute right-2 top-1/2 -translate-y-1/2 p-1 text-crystal-muted hover:text-crystal-text"><X size={13} /></button>}
                </div>
                {tab !== 'fav' && tab !== 'emote' && (
                  <div className="flex items-center gap-1" role="group" aria-label="Filter">
                    {FILTERS.filter(f => f.id !== 'new' || tab !== 'cape' || q).map(f => (
                      <Chip key={f.id} active={filter === f.id} onClick={() => setFilter(f.id)}>{f.label}</Chip>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>

          {searchResults && tab !== 'emote' ? (
            searchResults.items.length + searchResults.capes.length === 0 ? (
              <EmptyState icon={<Search size={20} strokeWidth={1.75} />} title="Nichts gefunden">
                Kein Cosmetic heißt „{query}“.
              </EmptyState>
            ) : (
              <>
                {searchResults.items.filter(passes).length > 0 && (
                  <TileGrid>{searchResults.items.filter(passes).map(item => itemTile(item, true))}</TileGrid>
                )}
                {searchResults.capes.length > 0 && (
                  <>
                    <p className="text-xs text-crystal-muted mt-5 mb-2">Capes</p>
                    <TileGrid>{searchResults.capes.slice(0, 48).map(capeTile)}</TileGrid>
                  </>
                )}
              </>
            )
          ) : tab === 'fav' ? (
            favoriteItems.length + favoriteCapes.length === 0 ? (
              <EmptyState icon={<Star size={20} strokeWidth={1.75} />} title="Noch keine Favoriten">
                Zeig auf ein Cosmetic und klick auf den Stern. Dann findest du es hier und im Spiel sofort wieder.
              </EmptyState>
            ) : (
              <TileGrid>
                {favoriteItems.map(item => itemTile(item, true))}
                {favoriteCapes.map(capeTile)}
              </TileGrid>
            )
          ) : tab === 'community' ? (
            <CommunityTab worn={loadout.cape} own={customCapes} fronts={customFronts} onUpload={() => uploadCape(false)}
              onWear={id => equip('cape', id)} onHover={id => hover(id ? { slot: 'cape', id } : null)} />
          ) : tab === 'skin' ? (
            <>
            <div className="mb-4 max-w-[340px] space-y-1.5">
              <label htmlFor="skin-user" className="crystal-label">Skin eines Spielers anzeigen</label>
              <div className="flex gap-2">
                <input
                  id="skin-user"
                  value={skinUser}
                  onChange={e => setSkinUser(e.target.value)}
                  onKeyDown={e => e.key === 'Enter' && loadSkin(skinUser)}
                  maxLength={16}
                  className="crystal-input flex-1 min-w-0 text-[13px]"
                />
                <button onClick={() => loadSkin(skinUser)} disabled={loadingSkin} className="crystal-btn-ghost border border-crystal-border text-crystal-text text-xs disabled:opacity-50">
                  {loadingSkin ? 'Lädt…' : 'Anzeigen'}
                </button>
              </div>
            </div>
            <SkinGallery shown={{ name: skinUser, dataUrl: skinDataUrl, slim: skinSlim }} onShow={(url, slim) => { setSkinDataUrl(url); setSkinSlim(slim) }} />
            </>
          ) : tab === 'emote' ? (
            <EmotesTab query={q} wheel={wheel} onToggle={toggleWheel} onMove={moveWheel} shown={emote} onShow={setEmote} />
          ) : tab === 'cape' ? (
            <>
              <div className="flex flex-wrap items-center gap-1.5 mb-3">
                <button
                  onClick={() => uploadCape()}
                  disabled={uploading}
                  className="ml-auto crystal-btn-ghost border border-crystal-border text-crystal-text text-xs py-1.5 disabled:opacity-50"
                >
                  <Upload size={12} strokeWidth={1.75} /> {uploading ? 'Lädt…' : 'Cape hochladen'}
                </button>
              </div>

              <TileGrid>
                {customCapes.map(cape => {
                  const id = `custom:${cape.id}`
                  return (
                    <Tile
                      key={cape.id}
                      selected={loadout.cape === id}
                      onClick={() => equip('cape', id)}
                      label={cape.name}
                      background={customFronts[cape.id] ? `url(${customFronts[cape.id]}) center/cover` : undefined}
                      tall
                      onRemove={e => removeCustom(cape.id, e)}
                      naming={naming === cape.id}
                      onName={() => setNaming(cape.id)}
                      onNamed={name => renameCustom(cape.id, name)}
                    />
                  )
                })}
                {visibleCapes.map(capeTile)}
              </TileGrid>
            </>
          ) : (
            <>
              {wornWithVariants?.variants && wornWithVariants.variants.length > 1 && (
                <div className="crystal-card flex flex-wrap items-center gap-2 px-3 py-2 mb-3">
                  <span className="text-xs text-crystal-muted mr-1">Farbe für {wornWithVariants.name}</span>
                  {wornWithVariants.variants.map(v => {
                    const on = variantOf(wornWithVariants, variants)?.id === v.id
                    return (
                      <button
                        key={v.id}
                        onClick={() => chooseVariant(wornWithVariants, v.id)}
                        aria-pressed={on}
                        className={`inline-flex items-center gap-1.5 rounded-md px-2 py-1 text-xs transition-colors ${on ? 'bg-crystal-panel text-crystal-text ring-1 ring-crystal-accent' : 'text-crystal-muted hover:text-crystal-text'}`}
                      >
                        <VariantPicture def={wornWithVariants} variant={v} size="md" />
                        {v.name}
                      </button>
                    )
                  })}
                </div>
              )}
              {(() => {
                const items = usableFirst(COSMETICS_BY_SLOT[tab as NonCapeSlot].filter(passes), canUse)
                return items.length ? <TileGrid>{items.map(item => itemTile(item))}</TileGrid> : (
                  <EmptyState icon={<Search size={20} strokeWidth={1.75} />} title="Nichts in diesem Filter" />
                )
              })()}
            </>
          )}

          <p className="text-xs text-crystal-muted mt-5 max-w-[70ch]">
            Zeig mit der Maus auf etwas, um es anzuprobieren, ein Klick zieht es an. Im Spiel öffnest du dieselbe Auswahl mit J. Blossom liefert nur eigene Designs. Eigene Bilder kannst du als Cape hochladen, die siehst nur du. Damit andere sie sehen und tragen können, reich sie unter Community ein.
          </p>
        </div>
      </div>
    </Page>
  )
}

function EmotesTab({ query, wheel, onToggle, onMove, shown, onShow }: { query: string; shown: string | null; onShow: (id: string) => void; wheel: string[]; onToggle: (id: string) => void; onMove: (id: string, by: number) => void }) {
  const list = EMOTES.filter(e => [e.name, t(e.name), e.description, t(e.description)].some(s => s.toLowerCase().includes(query)))
    .sort((a, b) => Number(!!b.isNew) - Number(!!a.isNew))
  return (
    <div className="space-y-4">
      <p className="text-xs text-crystal-muted max-w-[70ch]">
        Zeig auf ein Emote, dann macht deine Figur es vor. Ein Klick legt es aufs Rad.
        Im Spiel hältst du die Emote-Taste (Standard B) gedrückt, zeigst mit der Maus auf ein Emote und lässt los.
        Andere Blossom-Spieler sehen deine Emotes. Wähle bis zu {MAX_WHEEL_EMOTES} für die erste Seite aus, mit dem Mausrad kommst du zu allen anderen.
      </p>
      <div className="grid grid-cols-1 md:grid-cols-[minmax(0,1fr)_240px] gap-4 items-start">
        <div className="grid grid-cols-[repeat(auto-fill,minmax(150px,1fr))] gap-2.5">
          {!list.length && <p className="text-[13px] text-crystal-muted">Kein Emote passt dazu.</p>}
          {list.map(e => {
            const on = wheel.includes(e.id)
            return (
              <button
                key={e.id}
                onClick={() => onToggle(e.id)}
                onMouseEnter={() => onShow(e.id)}
                onFocus={() => onShow(e.id)}
                aria-pressed={on}
                className={`relative text-left rounded-lg border px-3 py-2.5 transition-colors ${shown === e.id ? 'outline outline-1 outline-crystal-text/40 ' : ''}${on ? 'border-crystal-accent ring-1 ring-crystal-accent bg-crystal-card' : 'border-crystal-border hover:border-crystal-muted/60 bg-crystal-card/60'}`}
              >
                <span className="flex items-center gap-1.5 text-[13px] text-crystal-text">
                  <Smile size={13} className={on ? 'text-crystal-accent' : 'text-crystal-muted'} />
                  {e.name}
                  {EMOTES_WITH_SOUND.has(e.id) && <Volume2 size={12} className="text-crystal-muted shrink-0" aria-label={t('Mit Ton')} />}
                  {e.isNew && <span className="ml-auto text-[9.5px] uppercase tracking-wide text-crystal-accent">Neu</span>}
                </span>
                <span className="block text-[11px] text-crystal-muted mt-0.5">{e.description}</span>
              </button>
            )
          })}
        </div>
        <div className="crystal-card p-3">
          <p className="text-xs text-crystal-muted mb-2">Auf dem Rad, im Uhrzeigersinn ab oben</p>
          <ol className="space-y-1">
            {wheel.map((id, i) => (
              <li key={id} className="flex items-center gap-2 text-[13px] text-crystal-text">
                <GripVertical size={12} className="text-crystal-muted" />
                <span className="w-4 text-crystal-muted text-[11px]">{i + 1}</span>
                <span className="flex-1 truncate">{EMOTES.find(e => e.id === id)?.name ?? id}</span>
                <button onClick={() => onMove(id, -1)} disabled={i === 0} aria-label="Nach oben" className="px-1 text-crystal-muted hover:text-crystal-text disabled:opacity-30">↑</button>
                <button onClick={() => onMove(id, 1)} disabled={i === wheel.length - 1} aria-label="Nach unten" className="px-1 text-crystal-muted hover:text-crystal-text disabled:opacity-30">↓</button>
              </li>
            ))}
          </ol>
        </div>
      </div>
    </div>
  )
}

/** A small picture of an item in one of its colour variants (its colours only if there is none). */
function VariantPicture({ def, variant, size = 'sm' }: { def: CosmeticDef; variant: CosmeticVariant; size?: 'sm' | 'md' }) {
  const url = pictureOf(def.id, variant.id)
  const box = size === 'md' ? 'w-8 h-6' : 'w-7 h-[21px]'
  if (!url) return <Swatch color={variant.color} secondary={variant.secondary} />
  return <img src={url} alt="" className={`${box} object-contain shrink-0`} draggable={false} />
}

function Swatch({ color, secondary }: { color: string; secondary?: string }) {
  return (
    <span
      className="inline-block w-3.5 h-3.5 rounded-full ring-1 ring-black/30 shrink-0"
      style={{ background: `linear-gradient(135deg, ${color} 0 50%, ${secondary ?? color} 50% 100%)` }}
    />
  )
}

/** One slot under the figure: a picture of what's worn there. Opens its category; the cross takes it off. */
function WornSlot({ label, name, picture, active, tall, onOpen, onTakeOff }: {
  label: string
  name: string | null
  picture?: string
  active: boolean
  tall?: boolean
  onOpen: () => void
  onTakeOff: () => void
}) {
  return (
    <div className="group relative min-w-0">
      <button onClick={onOpen} title={name ?? `${label}: nichts angezogen`}
        className={`block w-full rounded-[10px] border px-1 pt-1 pb-1.5 transition-colors ${active ? 'border-crystal-accent' : 'border-crystal-border hover:border-crystal-muted/60'} ${name ? 'bg-crystal-panel' : ''}`}>
        <span className="grid place-items-center h-10">
          {picture ? <img src={picture} alt="" draggable={false} className={`max-h-10 max-w-full ${tall ? 'rounded-[3px]' : ''}`} />
            : name ? <Check size={15} className="text-crystal-accent" /> : <span className="text-[17px] leading-none text-crystal-muted/50">+</span>}
        </span>
        <span className={`block truncate text-[11px] ${name ? 'text-crystal-text' : 'text-crystal-muted'}`}>{label}</span>
      </button>
      {name && (
        <button onClick={onTakeOff} aria-label={`${name} ablegen`} title={`${name} ablegen`}
          className="absolute -top-1 -right-1 grid place-items-center w-5 h-5 rounded-full bg-crystal-card border border-crystal-border text-crystal-muted opacity-0 group-hover:opacity-100 focus-visible:opacity-100 hover:text-crystal-danger">
          <X size={11} />
        </button>
      )}
    </div>
  )
}

/** The star on a tile: always there on favourites, on the others while the mouse is over them. */
function FavoriteStar({ name, on, onToggle }: { name: string; on: boolean; onToggle: () => void }) {
  return (
    <button onClick={e => { e.stopPropagation(); onToggle() }} aria-pressed={on} title={on ? 'Aus den Favoriten nehmen' : 'Zu den Favoriten'} aria-label={`${name}: Favorit`}
      className={`absolute top-1 right-1 p-1.5 rounded-md bg-black/55 ${on ? 'text-crystal-accent' : 'text-white/80 opacity-0 group-hover:opacity-100 focus-visible:opacity-100 hover:text-crystal-accent'}`}>
      <Star size={14} fill={on ? 'currentColor' : 'none'} />
    </button>
  )
}

function Chip({ active, onClick, children }: { active: boolean; onClick: () => void; children: React.ReactNode }) {
  return (
    <button
      onClick={onClick}
      aria-pressed={active}
      className={`px-2.5 py-1 rounded-md text-xs transition-colors ${
        active ? 'bg-crystal-card text-crystal-text ring-1 ring-inset ring-crystal-border' : 'text-crystal-muted hover:text-crystal-text'
      }`}
    >
      {children}
    </button>
  )
}

function TileGrid({ children }: { children: React.ReactNode }) {
  return <div className="grid grid-cols-[repeat(auto-fill,minmax(136px,1fr))] gap-3">{children}</div>
}

/** An item with its 3D picture, colour dots and lock/new badges. */
function ItemTile({ def, variants, selected, locked, slotLabel, onClick, onVariant, favorite, onFavorite, onHover }: {
  def: CosmeticDef
  variants: CosmeticVariants
  selected: boolean
  locked?: string
  slotLabel?: string
  onClick: () => void
  onVariant: (id: string) => void
  favorite: boolean
  onFavorite: () => void
  onHover: (on: boolean) => void
}) {
  const [thumb, setThumb] = useState<string | undefined>(() => cachedThumbnail(def, variants))
  const current = variantOf(def, variants)
  useEffect(() => {
    let alive = true
    const hit = cachedThumbnail(def, variants)
    if (hit) setThumb(hit)
    else thumbnail(def, variants).then(url => { if (alive && url) setThumb(url) })
    return () => { alive = false }
  }, [def.id, current?.id])

  // A soft neutral spotlight with a hint of the item's colour: the picture is the
  // item, the tile never paints its colours as a flat logo.
  const backdrop = `linear-gradient(${def.color}14, ${def.color}14), radial-gradient(circle at 50% 42%, #383e4c, #16181e 72%)`
  return (
    <div
      role="button"
      tabIndex={0}
      aria-pressed={selected}
      onClick={onClick}
      onKeyDown={e => e.target === e.currentTarget && (e.key === 'Enter' || e.key === ' ') && onClick()}
      onMouseEnter={() => onHover?.(true)}
      onMouseLeave={() => onHover?.(false)}
      className={`group relative rounded-lg overflow-hidden border cursor-pointer transition-colors ${
        selected ? 'border-crystal-accent ring-1 ring-crystal-accent' : 'border-crystal-border hover:border-crystal-muted/60'
      }`}
    >
      <div
        className={`relative aspect-[4/3] bg-crystal-panel flex items-center justify-center ${locked ? 'opacity-45' : ''}`}
        style={{ background: backdrop }}
      >
        {thumb
          ? <img src={thumb} alt="" className="w-full h-full object-contain transition-transform group-hover:scale-105" draggable={false} />
          : <span className="w-5 h-5 rounded-full border-2 border-crystal-muted/30 border-t-crystal-muted animate-spin" aria-hidden />}
        {def.isNew && <span className="absolute top-1.5 left-1.5 text-[9.5px] uppercase tracking-wide px-1.5 py-0.5 rounded bg-crystal-accent/90 text-black font-medium">Neu</span>}
        <FavoriteStar name={def.name} on={favorite} onToggle={onFavorite} />
        {slotLabel && <span className="absolute bottom-1.5 right-1.5 text-[9.5px] px-1.5 py-0.5 rounded bg-black/50 text-crystal-text">{slotLabel}</span>}
      </div>
      {def.variants && def.variants.length > 1 && (
        <div className={`absolute left-1.5 bottom-9 flex gap-1 ${selected ? '' : 'opacity-0 group-hover:opacity-100 group-focus-within:opacity-100'}`} onClick={e => e.stopPropagation()}>
          {def.variants.map(v => (
            <button
              key={v.id}
              title={v.name}
              aria-label={`${def.name}: ${v.name}`}
              onClick={() => onVariant(v.id)}
              className={`rounded bg-black/55 ${current?.id === v.id ? 'ring-2 ring-crystal-accent' : 'ring-1 ring-white/10 opacity-85 hover:opacity-100'}`}
            >
              <VariantPicture def={def} variant={v} />
            </button>
          ))}
        </div>
      )}
      <div className="flex items-center gap-1 px-2 py-1.5 bg-crystal-card">
        <span className={`flex-1 min-w-0 text-[11.5px] truncate ${locked ? 'text-crystal-muted' : 'text-crystal-text'}`}>{def.name}</span>
        {locked && <span className="inline-flex items-center gap-0.5 text-[10px] text-crystal-muted shrink-0"><Lock size={9} />{locked}</span>}
        {selected && !locked && <Check size={12} className="text-crystal-accent shrink-0" />}
      </div>
    </div>
  )
}

function Tile({
  selected, onClick, label, background, onRemove, lockedLabel, pixelated, tall, favorite, onFavorite, onHover, naming, onName, onNamed,
}: {
  selected: boolean
  onClick: () => void
  label: string
  background?: string
  onRemove?: (e: React.MouseEvent) => void
  /** With these the name can be changed on the tile: {@code onNamed} gets the new one, or the old one after Escape. */
  naming?: boolean
  onName?: () => void
  onNamed?: (name: string) => void
  lockedLabel?: string
  pixelated?: boolean
  /** The whole cape instead of its middle. */
  tall?: boolean
  favorite?: boolean
  onFavorite?: () => void
  onHover?: (on: boolean) => void
}) {
  return (
    <div
      role="button"
      tabIndex={0}
      aria-pressed={selected}
      onClick={onClick}
      onKeyDown={e => e.target === e.currentTarget && (e.key === 'Enter' || e.key === ' ') && onClick()}
      onMouseEnter={() => onHover?.(true)}
      onMouseLeave={() => onHover?.(false)}
      className={`group relative rounded-lg overflow-hidden border cursor-pointer transition-colors ${
        selected ? 'border-crystal-accent ring-1 ring-crystal-accent' : 'border-crystal-border hover:border-crystal-muted/60'
      }`}
    >
      <div
        className={`${tall ? "aspect-[10/16]" : "aspect-[4/3]"} bg-crystal-panel ${lockedLabel ? 'opacity-40' : ''}`}
        style={{ background, imageRendering: pixelated ? 'pixelated' : undefined }}
      />
      {onFavorite && <FavoriteStar name={label} on={!!favorite} onToggle={onFavorite} />}
      <div className="flex items-center gap-1 px-2 py-1.5 bg-crystal-card">
        {naming && onNamed ? (
          <input autoFocus defaultValue={label} maxLength={32} aria-label="Name des Capes" onFocus={e => e.target.select()} onClick={e => e.stopPropagation()}
            onKeyDown={e => { if (e.key === 'Enter') e.currentTarget.blur(); if (e.key === 'Escape') { e.stopPropagation(); e.currentTarget.value = label; e.currentTarget.blur() } }}
            onBlur={e => onNamed(e.target.value)}
            className="flex-1 min-w-0 h-6 px-1.5 rounded bg-crystal-panel text-[12px] text-crystal-text outline-none ring-1 ring-crystal-accent" />
        ) : (
          <span translate={onName ? 'no' : undefined} title={label} onDoubleClick={onName} className={`flex-1 min-w-0 text-[11.5px] truncate ${lockedLabel ? 'text-crystal-muted' : 'text-crystal-text'}`}>{label}</span>
        )}
        {onName && !naming && (
          <button onClick={e => { e.stopPropagation(); onName() }} aria-label={`${label} umbenennen`} title="Umbenennen" className="p-0.5 rounded text-crystal-muted hover:text-crystal-text shrink-0">
            <Pencil size={12} />
          </button>
        )}
        {lockedLabel && <span className="inline-flex items-center gap-0.5 text-[10px] text-crystal-muted shrink-0"><Lock size={9} />{lockedLabel}</span>}
        {selected && !lockedLabel && <Check size={12} className="text-crystal-accent shrink-0" />}
        {onRemove && (
          <button onClick={onRemove} aria-label={`${label} löschen`} className="p-0.5 rounded text-crystal-muted opacity-0 group-hover:opacity-100 hover:text-crystal-danger shrink-0">
            <Trash2 size={11} />
          </button>
        )}
      </div>
    </div>
  )
}
