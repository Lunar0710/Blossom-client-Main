import { t } from '@/i18n'
import React, { useEffect, useState } from 'react'
import { Check, Search } from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { BUILTIN_CAPES, capePreviewUrl } from '../../data/capes'
import { COSMETICS_BY_SLOT } from '../../data/cosmetics'
import { thumbnail, cachedThumbnail } from '../../data/cosmeticThumbs'
import { Section } from './Page'

const api = (window as any).crystal

interface Gift { id: string; name: string; picture: () => string | undefined | Promise<string | undefined> }

/** Everything that needs a rank, except the capes that show one. */
const GIFTS: Gift[] = [
  ...Object.values(COSMETICS_BY_SLOT).flat().filter(d => d.requiredRank)
    .map(d => ({ id: d.id, name: d.name, picture: () => cachedThumbnail(d, {}) ?? thumbnail(d, {}).then(u => u ?? undefined) })),
  ...BUILTIN_CAPES.filter(c => c.requiredRank && !c.exactRank)
    .map(c => ({ id: `cape:${c.id}`, name: `Cape: ${c.name}`, picture: () => capePreviewUrl(c) })),
]

/** Owner and co-owner: single cosmetics for one player. The Blossom server checks the account again. */
export function GiftsSection() {
  const [players, setPlayers] = useState<{ username: string; items: string[] }[]>([])
  const [name, setName] = useState('')
  const [picked, setPicked] = useState<string[]>([])
  const [search, setSearch] = useState('')
  const [saving, setSaving] = useState(false)

  const refresh = () => api?.listGifts?.().then((list: typeof players) => setPlayers(list || []))
  useEffect(() => { refresh() }, [])

  const has = players.find(p => p.username.toLowerCase() === name.trim().toLowerCase())
  /** Typing a name shows what that player has already. */
  function choose(next: string) {
    setName(next)
    const known = players.find(p => p.username.toLowerCase() === next.trim().toLowerCase())
    if (known || has) setPicked(known?.items ?? [])
  }

  async function save(player: string, items: string[]) {
    setSaving(true)
    const result = await api?.setGifts(player, items).catch(() => undefined)
    setSaving(false)
    if (!result?.ok) return notify({ type: 'error', title: 'Nicht gespeichert', message: result?.error || 'Unbekannter Fehler' })
    notify({ type: 'success', message: items.length ? `${player} hat jetzt ${items.length === 1 ? 'ein Cosmetic' : `${items.length} Cosmetics`} von dir` : `${player} hat keine vergebenen Cosmetics mehr` })
    setName('')
    setPicked([])
    refresh()
  }

  const query = search.trim().toLowerCase()
  const shown = GIFTS.filter(g => g.name.toLowerCase().includes(query) || t(g.name).toLowerCase().includes(query))

  return (
    <Section
      title="Cosmetics vergeben"
      description="Schaltet einem Spieler einzelne Cosmetics dauerhaft frei, auch ohne Blossom+. Wer den Launcher offen hat, bekommt sie sofort."
    >
      <div className="p-4 grid grid-cols-[minmax(0,1fr)_minmax(0,1fr)_auto] gap-2">
        <input value={name} onChange={e => choose(e.target.value)} placeholder="Spielername" aria-label="Spielername" className="crystal-input text-[13px]" />
        <div className="relative">
          <Search size={13} className="absolute left-3 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
          <input value={search} onChange={e => setSearch(e.target.value)} placeholder="Cosmetic suchen" aria-label="Cosmetic suchen" className="crystal-input text-[13px] w-full pl-8" />
        </div>
        <button onClick={() => save(name.trim(), picked)} disabled={saving || !name.trim() || (!picked.length && !has)} className="crystal-btn-primary text-[13px] disabled:opacity-50">
          {picked.length || !has ? `Vergeben${picked.length ? ` (${picked.length})` : ''}` : 'Alles wegnehmen'}
        </button>
      </div>
      <div className="px-4 py-3 grid grid-cols-[repeat(auto-fill,minmax(104px,1fr))] gap-2 max-h-[340px] overflow-y-auto">
        {shown.map(g => (
          <GiftTile key={g.id} gift={g} on={picked.includes(g.id)} toggle={() => setPicked(p => (p.includes(g.id) ? p.filter(i => i !== g.id) : [...p, g.id]))} />
        ))}
        {!shown.length && <p className="col-span-full text-xs text-crystal-muted">Kein Cosmetic heißt so.</p>}
      </div>
      {players.map(p => (
        <div key={p.username} className="flex items-center gap-3 px-4 py-2.5">
          <span className="text-[13px] text-crystal-text shrink-0">{p.username}</span>
          <span className="flex-1 min-w-0 truncate text-xs text-crystal-muted">{p.items.map(i => GIFTS.find(g => g.id === i)?.name ?? i).join(', ')}</span>
          <button onClick={() => { setName(p.username); setPicked(p.items) }} className="text-xs text-crystal-muted hover:text-crystal-text">Ändern</button>
          <button onClick={() => save(p.username, [])} disabled={saving} className="text-xs text-crystal-muted hover:text-crystal-danger">Entziehen</button>
        </div>
      ))}
    </Section>
  )
}

function GiftTile({ gift, on, toggle }: { gift: Gift; on: boolean; toggle: () => void }) {
  const [picture, setPicture] = useState<string>()
  useEffect(() => {
    let alive = true
    Promise.resolve(gift.picture()).then(url => { if (alive) setPicture(url) }).catch(() => {})
    return () => { alive = false }
  }, [gift.id])
  return (
    <button
      onClick={toggle}
      aria-pressed={on}
      title={gift.name}
      className={`relative rounded-lg border overflow-hidden text-left transition-colors ${on ? 'border-crystal-accent' : 'border-crystal-border hover:border-crystal-muted'}`}
    >
      <span className="block h-[72px] bg-crystal-panel">{picture && <img src={picture} alt="" loading="lazy" draggable={false} className="w-full h-full object-contain" />}</span>
      <span className="block px-2 py-1.5 text-[11px] text-crystal-text truncate">{gift.name}</span>
      {on && <Check size={14} className="absolute right-1.5 top-1.5 text-crystal-accent" />}
    </button>
  )
}
