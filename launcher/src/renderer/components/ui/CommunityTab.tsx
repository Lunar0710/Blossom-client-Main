import React, { useEffect, useRef, useState } from 'react'
import { Check, Search, Trash2, Upload, Users, X } from 'lucide-react'
import { EmptyState } from './Page'
import { notify } from '../../store/notificationStore'
import { CommunityCape, communityFace, faceForUpload, loadCommunity, useCommunity } from '../../data/communityCapes'

const api = (window as any).crystal

interface OwnCape { id: string; name: string }

/** Capes from players: approved ones to wear, handing in an own one, and for the team what waits for a decision. */
export function CommunityTab({ worn, onWear, onHover, own, fronts, onUpload }: {
  worn: string | null
  onWear: (id: string) => void
  onHover: (id: string | null) => void
  own: OwnCape[]
  fronts: Record<string, string>
  /** Opens the file dialog; the new cape then appears in `own`. */
  onUpload: () => Promise<string | null>
}) {
  const { capes, waiting, mine, team, reasons, online } = useCommunity()
  const [search, setSearch] = useState('')
  const [handing, setHanding] = useState(false)
  const [reason, setReason] = useState('')
  const [busy, setBusy] = useState(false)
  const [sure, setSure] = useState<string | null>(null)

  useEffect(() => { loadCommunity() }, [])

  /** Every change on the server goes through here: says what went wrong, then shows how things are now. */
  async function run(change: () => Promise<{ ok: boolean; error?: string }>, done: string) {
    setBusy(true)
    const result = await change().catch(() => undefined)
    setBusy(false)
    if (result?.ok) notify({ type: 'success', message: done })
    else notify({ type: 'error', title: 'Hat nicht geklappt', message: result?.error || 'Unbekannter Fehler' })
    await loadCommunity()
    return !!result?.ok
  }

  const q = search.trim().toLowerCase()
  const shown = (capes ?? []).filter(c => c.name.toLowerCase().includes(q) || c.by.toLowerCase().includes(q))
  const open = mine.filter(c => c.state !== 'ok')

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center gap-2">
        <div className="relative flex-1 min-w-[180px] max-w-[340px]">
          <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
          <input value={search} onChange={e => setSearch(e.target.value)} placeholder="Name oder Spieler" aria-label="Community-Capes durchsuchen" className="crystal-input w-full pl-9 text-[13.5px]" />
        </div>
        <button onClick={() => setHanding(true)} disabled={!online} title={online ? undefined : 'Dafür brauchst du ein Microsoft-Konto und eine Verbindung zum Blossom-Server'}
          className="ml-auto crystal-btn-primary text-[13px] inline-flex items-center gap-1.5 disabled:opacity-50">
          <Upload size={14} /> Cape einreichen
        </button>
      </div>

      {handing && <HandIn own={own} fronts={fronts} onUpload={onUpload} busy={busy} onClose={() => setHanding(false)}
        onSend={async (name, cape) => {
          const sent = await run(async () => api.communitySubmit(name, await faceForUpload(await api.getCapeDataUrl(cape))), 'Eingereicht. Das Team sieht es sich an.')
          if (sent) setHanding(false)
        }} />}

      {team && waiting.length > 0 && (
        <section>
          <div className="flex flex-wrap items-center gap-2 mb-2">
            <h3 className="text-[14px] font-medium text-crystal-text mr-auto">Wartet auf Freigabe ({waiting.length})</h3>
            <label className="text-xs text-crystal-muted flex items-center gap-2">
              Grund beim Ablehnen
              <select value={reason || reasons[reasons.length - 1]} onChange={e => setReason(e.target.value)} className="crystal-input text-[12.5px] py-1">
                {reasons.map(r => <option key={r}>{r}</option>)}
              </select>
            </label>
          </div>
          <Grid>
            {waiting.map(c => (
              <Tile key={c.id} cape={c} waiting>
                <div className="grid grid-cols-2 gap-1.5 p-2 pt-0">
                  <button disabled={busy} onClick={() => run(() => api.communityDecide(c.id, true), `„${c.name}“ ist jetzt für alle da`)} className="crystal-btn-primary text-xs py-1.5 px-1 justify-center">Freigeben</button>
                  <button disabled={busy} onClick={() => run(() => api.communityDecide(c.id, false, reason || undefined), `„${c.name}“ abgelehnt`)} className="crystal-btn-ghost border border-crystal-border text-xs py-1.5 px-1 justify-center">Ablehnen</button>
                </div>
              </Tile>
            ))}
          </Grid>
        </section>
      )}

      {open.length > 0 && (
        <section className="crystal-card divide-y divide-crystal-border">
          {open.map(c => (
            <div key={c.id} className="flex items-center gap-3 px-4 py-2.5 text-[13px]">
              <span className="text-crystal-text truncate">{c.name}</span>
              <span className="flex-1 min-w-0 truncate text-xs text-crystal-muted">{c.state === 'no' ? `Abgelehnt: ${c.reason}` : 'Wartet auf das Team'}</span>
              {c.state === 'waiting' && <button disabled={busy} onClick={() => run(() => api.communityWithdraw(c.id), 'Zurückgezogen')} className="text-xs text-crystal-muted hover:text-crystal-danger">Zurückziehen</button>}
            </div>
          ))}
        </section>
      )}

      {!capes ? (
        <EmptyState icon={<Users size={20} strokeWidth={1.75} />} title="Community-Capes nicht geladen">
          Der Blossom-Server antwortet gerade nicht. <button onClick={loadCommunity} className="underline hover:text-crystal-text">Nochmal versuchen</button>
        </EmptyState>
      ) : !shown.length ? (
        <EmptyState icon={<Users size={20} strokeWidth={1.75} />} title={q ? 'Nichts gefunden' : 'Noch keine Community-Capes'}>
          {q ? `Kein Cape und kein Spieler heißt „${search}“.` : 'Reich das erste ein. Sobald das Team es freigibt, kann es jeder tragen.'}
        </EmptyState>
      ) : (
        <Grid>
          {shown.map(c => {
            const id = `builtin:${c.id}`, author = mine.some(m => m.id === c.id)
            return (
              <Tile key={c.id} cape={c} selected={worn === id} onClick={() => onWear(id)} onHover={on => onHover(on ? id : null)}>
                {(team || author) && (
                  <button disabled={busy} onBlur={() => setSure(null)} aria-label={`${c.name} aus der Community nehmen`} title="Aus der Community nehmen"
                    onClick={e => {
                      e.stopPropagation()
                      if (sure !== c.id) return setSure(c.id)
                      setSure(null)
                      run(() => (author ? api.communityWithdraw(c.id) : api.communityDecide(c.id, false, reason || undefined)), `„${c.name}“ ist nicht mehr da`)
                    }}
                    className={`absolute top-1.5 right-1.5 inline-flex items-center gap-1 rounded-md bg-black/60 px-1.5 py-1 text-[11px] text-white ${sure === c.id ? '' : 'opacity-0 group-hover:opacity-100 focus-visible:opacity-100'}`}>
                    <Trash2 size={12} />{sure === c.id && 'Wirklich weg?'}
                  </button>
                )}
              </Tile>
            )
          })}
        </Grid>
      )}
    </div>
  )
}

function Grid({ children }: { children: React.ReactNode }) {
  return <div className="grid grid-cols-[repeat(auto-fill,minmax(136px,1fr))] gap-3">{children}</div>
}

function Tile({ cape, waiting, selected, onClick, onHover, children }: {
  cape: CommunityCape
  waiting?: boolean
  selected?: boolean
  onClick?: () => void
  onHover?: (on: boolean) => void
  children?: React.ReactNode
}) {
  const box = useRef<HTMLDivElement>(null)
  const [face, setFace] = useState<string | null>(null)
  // Pictures are fetched once their tile comes near the window.
  useEffect(() => {
    let alive = true
    const watch = new IntersectionObserver(([e]) => {
      if (!e.isIntersecting) return
      watch.disconnect()
      communityFace(cape.id, waiting).then(url => { if (alive) setFace(url) })
    }, { rootMargin: '300px' })
    if (box.current) watch.observe(box.current)
    return () => { alive = false; watch.disconnect() }
  }, [cape.id, waiting])
  return (
    <div ref={box} onMouseEnter={() => onHover?.(true)} onMouseLeave={() => onHover?.(false)}
      className={`group relative rounded-lg overflow-hidden border bg-crystal-card transition-colors ${selected ? 'border-crystal-accent ring-1 ring-crystal-accent' : 'border-crystal-border'} ${onClick && !selected ? 'hover:border-crystal-muted/60' : ''}`}>
      <button onClick={onClick} disabled={!onClick} aria-pressed={onClick ? !!selected : undefined} aria-label={`${cape.name} von ${cape.by}`} className="block w-full text-left">
        <span className="block aspect-[10/16] bg-crystal-panel">{face && <img src={face} alt="" draggable={false} className="w-full h-full object-cover" />}</span>
        <span className="flex items-center gap-1 px-2 pt-1.5 text-[11.5px] text-crystal-text"><span className="flex-1 min-w-0 truncate">{cape.name}</span>{selected && <Check size={12} className="text-crystal-accent shrink-0" />}</span>
        <span className="block px-2 pb-1.5 text-[11px] text-crystal-muted truncate">von {cape.by}</span>
      </button>
      {children}
    </div>
  )
}

function HandIn({ own, fronts, onUpload, busy, onClose, onSend }: {
  own: OwnCape[]
  fronts: Record<string, string>
  onUpload: () => Promise<string | null>
  busy: boolean
  onClose: () => void
  onSend: (name: string, cape: string) => void
}) {
  const [picked, setPicked] = useState<string | null>(null)
  const [name, setName] = useState('')
  const choose = (id: string) => { setPicked(id); setName(n => n || (own.find(c => c.id === id)?.name ?? '').slice(0, 24)) }
  return (
    <section className="crystal-card p-4" aria-label="Cape einreichen">
      <div className="flex items-center mb-3">
        <h3 className="text-[14px] font-medium text-crystal-text mr-auto">Cape einreichen</h3>
        <button onClick={onClose} aria-label="Schließen" className="p-1 text-crystal-muted hover:text-crystal-text"><X size={15} /></button>
      </div>
      <div className="flex flex-wrap gap-2 mb-3">
        {own.map(c => (
          <button key={c.id} onClick={() => choose(c.id)} aria-pressed={picked === c.id} title={c.name}
            className={`w-[60px] aspect-[10/16] rounded-md border overflow-hidden bg-crystal-panel ${picked === c.id ? 'border-crystal-accent ring-1 ring-crystal-accent' : 'border-crystal-border hover:border-crystal-muted'}`}>
            {fronts[c.id] && <img src={fronts[c.id]} alt={c.name} draggable={false} className="w-full h-full object-cover" />}
          </button>
        ))}
        <button onClick={async () => { const id = await onUpload(); if (id) setPicked(id) }}
          className="w-[60px] aspect-[10/16] rounded-md border border-dashed border-crystal-border hover:border-crystal-muted text-crystal-muted hover:text-crystal-text grid place-items-center text-[11px]">
          <span className="grid justify-items-center gap-1"><Upload size={15} />Bild</span>
        </button>
      </div>
      <form className="flex flex-wrap gap-2" onSubmit={e => { e.preventDefault(); if (picked && name.trim()) onSend(name.trim(), picked) }}>
        <input value={name} onChange={e => setName(e.target.value)} maxLength={24} placeholder="Name des Capes" aria-label="Name des Capes" className="crystal-input flex-1 min-w-[180px] text-[13px]" />
        <button type="submit" disabled={busy || !picked || !name.trim()} className="crystal-btn-primary text-[13px] disabled:opacity-50">{busy ? 'Wird gesendet…' : 'Einreichen'}</button>
      </form>
      <p className="text-xs text-crystal-muted mt-3 max-w-[70ch]">
        Reich nur Bilder ein, die du benutzen darfst, und nichts Nacktes oder Beleidigendes. Nach der Freigabe kann es jeder tragen, dein Minecraft-Name steht dabei. Du kannst es jederzeit wieder herausnehmen.
      </p>
    </section>
  )
}
