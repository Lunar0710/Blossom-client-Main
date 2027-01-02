import React, { useEffect, useRef, useState, type ComponentProps } from 'react'
import { Copy, Download, X } from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { SkinPreview3D } from './SkinPreview3D'
import { POSES, poseOf, type PoseId } from '../../data/poses'
import { CARD_FACTS, CARD_STYLES, cardStyleOf, localCard, renderProfileCard, type CardFact, type CardStyle, type ProfileCardData } from '../../data/profileCard'

const api = (window as any).crystal
const MAX_FACTS = 4

type Figure = Omit<ComponentProps<typeof SkinPreview3D>, 'skinDataUrl' | 'slim' | 'width' | 'height' | 'pose' | 'onPicture' | 'plain'>

/** The profile card: pick a design and a pose, then copy or save the picture. */
export function ProfileCardDialog({ data, figure, onClose }: {
  data: Omit<ProfileCardData, 'playtimeMs' | 'sessions' | 'figure' | 'friends' | 'streakDays' | 'longestMs' | 'line'> & { skinDataUrl: string | null; slim: boolean }
  figure: Figure
  onClose: () => void
}) {
  const [image, setImage] = useState<string | null>(null)
  const [pose, setPose] = useState<PoseId>(() => poseOf(localStorage.getItem('cardPose') ?? undefined).id)
  const [style, setStyle] = useState<CardStyle>(() => cardStyleOf(localStorage.getItem('cardStyle')))
  const [small, setSmall] = useState<Partial<Record<CardStyle, string>>>({})
  const [picture, setPicture] = useState<string | null>(null)
  const [show, setShow] = useState<CardFact[]>(() => localCard().show)
  const [line, setLine] = useState(() => localStorage.getItem('cardLine') ?? '')
  // Closing it puts the card on your profile too, if you have one.
  const before = useRef(JSON.stringify(localCard()))
  useEffect(() => () => {
    const card = localCard()
    if (JSON.stringify(card) !== before.current) Promise.resolve(api?.profileCard?.(card)).catch(() => {})
  }, [])
  const drawn = useRef<string | null>(null)
  const stats = useRef<Pick<ProfileCardData, 'playtimeMs' | 'sessions' | 'version' | 'friends' | 'streakDays' | 'longestMs'> | null>(null)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      if (data.skinDataUrl && !picture) return // the figure is on its way
      if (!stats.current) {
        const [s, social] = await Promise.all([api?.getStatsSummary?.(), api?.socialSnapshot?.()].map(p => Promise.resolve(p).catch(() => null)))
        stats.current = { playtimeMs: s?.playtimeMs ?? 0, sessions: s?.sessions ?? 0, version: s?.byVersion?.[0]?.name ?? null, streakDays: s?.streakDays ?? 0, longestMs: s?.longestSessionMs ?? 0, friends: social?.state === 'online' ? social.friends.length : null }
      }
      const card = { ...data, figure: picture, ...stats.current, version: data.version ?? stats.current.version, line }
      const url = await renderProfileCard(card, style, 1, show)
      if (!cancelled) setImage(url)
      // The little ones after it, for this figure only once.
      if (drawn.current === (picture ?? '')) return
      for (const { id } of CARD_STYLES) {
        const little = await renderProfileCard(card, id, 0.2)
        if (cancelled) return
        setSmall(s => ({ ...s, [id]: little }))
      }
      drawn.current = picture ?? ''
    })()
    return () => { cancelled = true }
  }, [picture, style, show, line])

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  function toggle(id: CardFact) {
    const on = show.includes(id)
    if (!on && id !== 'cape' && show.filter(f => f !== 'cape').length >= MAX_FACTS) return notify({ type: 'info', message: 'Mehr als vier Angaben passen nicht auf die Karte.' })
    const next = CARD_FACTS.map(f => f.id).filter(f => (f === id ? !on : show.includes(f)))
    setShow(next); localStorage.setItem('cardFacts', JSON.stringify(next))
  }

  async function copy() {
    if (!image) return
    const ok = await api?.copyProfileCard(image)
    notify(ok ? { type: 'success', message: 'Profil-Karte kopiert. Einfach in Discord einfügen.' } : { type: 'error', message: 'Kopieren hat nicht geklappt' })
  }

  async function save() {
    if (!image) return
    const ok = await api?.saveProfileCard(image)
    if (ok) notify({ type: 'success', message: 'Profil-Karte gespeichert' })
  }

  return (
    <div className="fixed inset-0 z-50 bg-black/75 flex items-center justify-center p-6 overflow-y-auto" onClick={onClose}>
      <div className="crystal-card w-full max-w-[820px] m-auto overflow-hidden" onClick={e => e.stopPropagation()}>
        <div className="flex items-center justify-between px-4 py-3 border-b border-crystal-border">
          <p className="text-[13px] font-semibold text-crystal-text">Profil-Karte</p>
          <button onClick={onClose} className="text-crystal-muted hover:text-crystal-text" aria-label="Schließen"><X size={16} /></button>
        </div>
        <div className="p-4">
          <div className="aspect-[1200/630] rounded-md bg-crystal-panel overflow-hidden flex items-center justify-center">
            {image
              ? <img src={image} alt="Profil-Karte" className="w-full h-full" />
              : <p className="text-[12px] text-crystal-muted">Wird erstellt...</p>}
          </div>
          <div className="grid grid-cols-5 gap-2 mt-3" role="radiogroup" aria-label="Design">
            {CARD_STYLES.map(s => (
              <button key={s.id} role="radio" aria-checked={style === s.id} onClick={() => { setStyle(s.id); localStorage.setItem('cardStyle', s.id) }}
                className={`min-w-0 text-[12px] ${style === s.id ? 'text-crystal-text font-medium' : 'text-crystal-muted hover:text-crystal-text'}`}>
                <span className={`block aspect-[1200/630] rounded-[7px] overflow-hidden bg-crystal-panel mb-1 ${style === s.id ? 'ring-2 ring-crystal-accent' : ''}`}>
                  {small[s.id] && <img src={small[s.id]} alt="" draggable={false} className="w-full h-full" />}
                </span>
                <span className="block truncate">{s.name}</span>
              </button>
            ))}
          </div>
          <div className="flex flex-wrap items-center gap-1.5 mt-3" role="group" aria-label="Auf der Karte">
            {CARD_FACTS.map(f => (
              <button key={f.id} aria-pressed={show.includes(f.id)} onClick={() => toggle(f.id)}
                className={`rounded-md px-3 py-1.5 text-[12.5px] ring-1 ring-inset transition-colors ${show.includes(f.id) ? 'ring-crystal-accent bg-crystal-accent/[0.18] text-crystal-text' : 'ring-white/10 text-crystal-muted hover:text-crystal-text'}`}>
                {f.label}
              </button>
            ))}
            <input value={line} onChange={e => { setLine(e.target.value); localStorage.setItem('cardLine', e.target.value) }} maxLength={60} placeholder="Dein Spruch auf der Karte" aria-label="Dein Spruch auf der Karte"
              className="crystal-input flex-1 min-w-[200px] text-[12.5px]" />
          </div>
          <div className="flex flex-wrap gap-1.5 mt-3" role="group" aria-label="Pose">
            {POSES.map(p => (
              <button key={p.id} aria-pressed={pose === p.id} onClick={() => { setPose(p.id); localStorage.setItem('cardPose', p.id) }}
                className={`rounded-md px-3 py-1.5 text-[12.5px] transition-colors ${pose === p.id ? 'bg-crystal-accent text-on-accent font-medium' : 'bg-crystal-panel text-crystal-muted hover:text-crystal-text'}`}>
                {p.label}
              </button>
            ))}
          </div>
          <div className="fixed -left-[3000px] top-0" aria-hidden="true">
            <SkinPreview3D {...figure} skinDataUrl={data.skinDataUrl} slim={data.slim} width={560} height={630} plain pose={pose} onPicture={setPicture} />
          </div>
          <div className="flex items-center justify-end gap-2 mt-4">
            <p className="mr-auto text-[12.5px] text-crystal-muted">Diese Karte steht auch in deinem Profil.</p>
            <button onClick={save} disabled={!image} className="crystal-btn-ghost text-[13px] inline-flex items-center gap-1.5">
              <Download size={14} /> Speichern
            </button>
            <button onClick={copy} disabled={!image} className="crystal-btn-primary text-[13px] inline-flex items-center gap-1.5">
              <Copy size={14} /> Bild kopieren
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}
