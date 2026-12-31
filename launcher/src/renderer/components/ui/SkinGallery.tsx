import React, { useEffect, useState } from 'react'
import { BookmarkPlus, Shirt, Trash2, Upload } from 'lucide-react'
import { EmptyState } from './Page'
import { notify } from '../../store/notificationStore'
import { skinPicture } from '../../data/poses'
import cat from '../../assets/skins/cat.slim.png?inline'
import fox from '../../assets/skins/fox.slim.png?inline'
import bunny from '../../assets/skins/bunny.slim.png?inline'
import creator from '../../assets/skins/creator.png?inline'

const api = (window as any).crystal
interface Skin { id: string; name: string; slim: boolean; dataUrl: string }

/** Blossom's own skins, drawn by scripts/media-skins.py. */
const OURS: Skin[] = [
  { id: 'our-cat', name: 'Blossom-Katze', slim: true, dataUrl: cat },
  { id: 'our-fox', name: 'Nachtfuchs', slim: true, dataUrl: fox },
  { id: 'our-bunny', name: 'Schneehase', slim: true, dataUrl: bunny },
  { id: 'our-creator', name: 'Blossom-Creator', slim: false, dataUrl: creator },
]

/** The player's own collection of skins: a click shows one on the figure, "Anziehen" makes it the real one. */
export function SkinGallery({ shown, onShow }: {
  shown: { name: string; dataUrl: string | null; slim: boolean }
  onShow: (dataUrl: string, slim: boolean) => void
}) {
  const [skins, setSkins] = useState<Skin[] | null>(null)
  const [pictures, setPictures] = useState<Record<string, string>>({})
  const [busy, setBusy] = useState<string | null>(null)

  async function refresh() {
    const list: Skin[] = (await api?.listSkins?.()) ?? []
    setSkins(list)
    for (const s of [...OURS, ...list]) {
      const key = s.id + s.slim
      if (!pictures[key]) skinPicture(s.dataUrl, s.slim).then(url => setPictures(p => ({ ...p, [key]: url }))).catch(() => {})
    }
  }
  useEffect(() => { refresh() }, [])

  const done = (r: { ok: boolean; message?: string } | null, text: string) => {
    if (r?.ok) notify({ type: 'success', message: text })
    if (r?.message) notify({ type: 'error', message: r.message })
    refresh()
  }
  async function wear(s: Skin) {
    setBusy(s.id)
    // One of ours goes into the player's collection first: only skins in there can be worn.
    let id: string | undefined = s.id
    if (OURS.includes(s)) {
      const own = async () => ((await api?.listSkins?.()) ?? []).find((k: Skin) => k.dataUrl === s.dataUrl)?.id
      id = await own()
      if (!id) { await api?.saveSkin(s.name, s.dataUrl, s.slim); id = await own(); refresh() }
    }
    const r = id ? await api?.wearSkin(id) : null
    setBusy(null)
    if (r?.ok) onShow(s.dataUrl, s.slim)
    notify(r?.ok ? { type: 'success', title: 'Skin angezogen', message: 'Andere sehen ihn, sobald du einen Server neu betrittst.' } : { type: 'error', message: r?.message ?? 'Das hat nicht geklappt.' })
  }

  const buttons = (
    <div className="flex flex-wrap gap-2">
      <button onClick={async () => done(await api?.addSkinFiles(), 'Skin gespeichert')} className="crystal-btn-primary text-[13px] inline-flex items-center gap-1.5"><Upload size={14} /> Skin hinzufügen</button>
      <button onClick={async () => done(await api?.saveSkin(shown.name, shown.dataUrl, shown.slim), `Skin von ${shown.name} gespeichert`)} disabled={!shown.dataUrl || !shown.name}
        title="Speichert den Skin, der links auf der Figur zu sehen ist" className="crystal-btn-ghost border border-crystal-border text-crystal-text text-[13px] inline-flex items-center gap-1.5 disabled:opacity-50"><BookmarkPlus size={14} /> Angezeigten Skin speichern</button>
    </div>
  )
  const ours = (
    <section className="mb-6">
      <h3 className="text-[13px] font-semibold text-crystal-text mb-2">Skins von Blossom</h3>
      <div className="grid grid-cols-[repeat(auto-fill,minmax(150px,1fr))] gap-2.5">
        {OURS.map(s => (
          <div key={s.id} className={`group rounded-lg overflow-hidden border bg-crystal-card transition-colors ${shown.dataUrl === s.dataUrl ? 'border-crystal-accent ring-1 ring-crystal-accent' : 'border-crystal-border hover:border-crystal-muted/60'}`}>
            <button onClick={() => onShow(s.dataUrl, s.slim)} aria-label={`${s.name} auf der Figur ansehen`} className="block w-full aspect-[17/21] bg-crystal-panel">
              {pictures[s.id + s.slim] && <img src={pictures[s.id + s.slim]} alt="" className="w-full h-full object-contain transition-transform duration-200 group-hover:scale-105" />}
            </button>
            <div className="p-2 space-y-1.5">
              <div className="text-[12.5px] text-crystal-text truncate">{s.name}</div>
              <button onClick={() => wear(s)} disabled={busy !== null} className="w-full rounded-md bg-crystal-accent/15 text-crystal-accent hover:bg-crystal-accent/25 text-xs font-medium py-1.5 disabled:opacity-50">{busy === s.id ? 'Zieht an…' : 'Anziehen'}</button>
            </div>
          </div>
        ))}
      </div>
    </section>
  )
  if (!skins) return null
  if (!skins.length) return (
    <>{ours}<EmptyState icon={<Shirt size={20} strokeWidth={1.75} />} title="Deine Skin-Galerie ist noch leer" action={buttons}>
      Füge Skin-Dateien hinzu, oder zeig oben den Skin eines Spielers an und speichere ihn.
    </EmptyState></>
  )
  return (
    <>
      {ours}
      <div className="mb-3">{buttons}</div>
      <div className="grid grid-cols-[repeat(auto-fill,minmax(150px,1fr))] gap-2.5">
        {skins.map(s => {
          const on = shown.dataUrl === s.dataUrl
          return (
            <div key={s.id} className={`group relative rounded-lg overflow-hidden border bg-crystal-card transition-colors ${on ? 'border-crystal-accent ring-1 ring-crystal-accent' : 'border-crystal-border hover:border-crystal-muted/60'}`}>
              <button onClick={() => onShow(s.dataUrl, s.slim)} aria-label={`${s.name} auf der Figur ansehen`} className="block w-full aspect-[17/21] bg-crystal-panel">
                {pictures[s.id + s.slim] && <img src={pictures[s.id + s.slim]} alt="" className="w-full h-full object-contain transition-transform duration-200 group-hover:scale-105" />}
              </button>
              <button onClick={async () => { await api?.removeSkin(s.id); refresh() }} aria-label={`${s.name} löschen`} className="absolute top-1.5 right-1.5 p-1.5 rounded-md bg-black/60 text-crystal-muted opacity-0 group-hover:opacity-100 focus:opacity-100 hover:text-crystal-danger"><Trash2 size={13} /></button>
              <div className="p-2 space-y-1.5">
                <input defaultValue={s.name} aria-label="Name des Skins" onBlur={e => api?.updateSkin(s.id, { name: e.target.value })} onKeyDown={e => e.key === 'Enter' && e.currentTarget.blur()} className="w-full bg-transparent text-[12.5px] text-crystal-text outline-none focus:underline truncate" />
                <div className="flex items-center gap-1.5">
                  <button onClick={() => wear(s)} disabled={busy !== null} className="flex-1 rounded-md bg-crystal-accent/15 text-crystal-accent hover:bg-crystal-accent/25 text-xs font-medium py-1.5 disabled:opacity-50">{busy === s.id ? 'Zieht an…' : 'Anziehen'}</button>
                  <button onClick={async () => { await api?.updateSkin(s.id, { slim: !s.slim }); refresh() }} title="Breite der Arme" className="rounded-md border border-crystal-border text-crystal-muted hover:text-crystal-text text-xs px-2 py-1.5">{s.slim ? 'schmal' : 'breit'}</button>
                </div>
              </div>
            </div>
          )
        })}
      </div>
    </>
  )
}
