import React, { useEffect, useRef, useState, type ComponentProps } from 'react'
import { Copy, Download, X } from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { SkinPreview3D } from './SkinPreview3D'
import { POSES, poseOf, type PoseId } from '../../data/poses'
import { renderProfileCard, type ProfileCardData } from '../../data/profileCard'

const api = (window as any).crystal

type Figure = Omit<ComponentProps<typeof SkinPreview3D>, 'skinDataUrl' | 'slim' | 'width' | 'height' | 'pose' | 'onPicture' | 'plain'>

/** The profile card: pick a pose, then copy or save the picture. */
export function ProfileCardDialog({ data, figure, onClose }: {
  data: Omit<ProfileCardData, 'playtimeMs' | 'sessions' | 'figure'> & { skinDataUrl: string | null; slim: boolean }
  figure: Figure
  onClose: () => void
}) {
  const [image, setImage] = useState<string | null>(null)
  const [pose, setPose] = useState<PoseId>(() => poseOf(localStorage.getItem('cardPose') ?? undefined).id)
  const [picture, setPicture] = useState<string | null>(null)
  const stats = useRef<{ playtimeMs: number; sessions: number } | null>(null)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      if (data.skinDataUrl && !picture) return // the figure is on its way
      stats.current ??= (await api?.getStats()) || { playtimeMs: 0, sessions: 0 }
      const url = await renderProfileCard({ ...data, figure: picture, playtimeMs: stats.current!.playtimeMs, sessions: stats.current!.sessions })
      if (!cancelled) setImage(url)
    })()
    return () => { cancelled = true }
  }, [picture])

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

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
    <div className="fixed inset-0 z-50 bg-black/75 flex items-center justify-center p-6" onClick={onClose}>
      <div className="crystal-card w-full max-w-[820px] overflow-hidden" onClick={e => e.stopPropagation()}>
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
          <div className="flex flex-wrap gap-1.5 mt-3" role="group" aria-label="Pose">
            {POSES.map(p => (
              <button key={p.id} aria-pressed={pose === p.id} onClick={() => { setPose(p.id); localStorage.setItem('cardPose', p.id) }}
                className={`rounded-md px-3 py-1.5 text-[12.5px] transition-colors ${pose === p.id ? 'bg-crystal-accent text-black font-medium' : 'bg-crystal-panel text-crystal-muted hover:text-crystal-text'}`}>
                {p.label}
              </button>
            ))}
          </div>
          <div className="fixed -left-[3000px] top-0" aria-hidden="true">
            <SkinPreview3D {...figure} skinDataUrl={data.skinDataUrl} slim={data.slim} width={560} height={630} plain pose={pose} onPicture={setPicture} />
          </div>
          <div className="flex justify-end gap-2 mt-4">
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
