import React, { useEffect, useState } from 'react'
import { ImagePlus, X } from 'lucide-react'
import { COLOURS, LookTile, lookOf, PICTURES, saveLook, useItemPictures, type Look } from './InstanceTile'
import { notify } from '../../store/notificationStore'

const SIZE = 160

/** The middle square of a picture file, small enough to be saved with the instance. */
async function square(file: File): Promise<string> {
  const img = await createImageBitmap(file)
  const side = Math.min(img.width, img.height)
  const canvas = document.createElement('canvas')
  canvas.width = canvas.height = SIZE
  const ctx = canvas.getContext('2d')!
  ctx.imageSmoothingQuality = 'high'
  ctx.drawImage(img, (img.width - side) / 2, (img.height - side) / 2, side, side, 0, 0, SIZE, SIZE)
  img.close()
  return canvas.toDataURL('image/webp', 0.9)
}

/** Name and picture of an instance. */
export function InstanceLookDialog({ instance, onSave, onClose }: {
  instance: { id: string; name: string; icon?: string }
  onSave: (patch: { name: string; icon: string }) => void
  onClose: () => void
}) {
  const [name, setName] = useState(instance.name)
  const [look, setLook] = useState<Look>(() => lookOf(instance))
  const colour = look.kind === 'own' ? 0 : look.colour
  const pictures = useItemPictures()

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  async function pickOwn(file: File | undefined) {
    if (!file) return
    try { setLook({ kind: 'own', url: await square(file) }) }
    catch { notify({ type: 'error', title: 'Eigenes Bild', message: 'Das Bild lässt sich nicht öffnen. Nimm ein PNG, JPG oder WebP.' }) }
  }

  const save = () => { if (name.trim()) onSave({ name: name.trim(), icon: saveLook(look) }) }
  const ring = (on: boolean) => on ? 'ring-2 ring-crystal-text ring-offset-2 ring-offset-crystal-panel' : 'hover:brightness-110'

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 p-4" onMouseDown={e => { if (e.target === e.currentTarget) onClose() }}
      role="dialog" aria-modal="true" aria-label="Name und Bild">
      <div className="w-full max-w-[470px] rounded-[18px] bg-crystal-panel border border-crystal-border p-5">
        <div className="flex items-center gap-4">
          <LookTile look={look} big name={name || '?'} className="w-[78px] h-[78px] rounded-[18px] text-[38px]" />
          <div className="flex-1 min-w-0">
            <label htmlFor="instance-rename" className="block text-[13px] text-crystal-muted mb-1.5">Name</label>
            <input id="instance-rename" autoFocus maxLength={60} value={name} onChange={e => setName(e.target.value)}
              onKeyDown={e => e.key === 'Enter' && save()} className="crystal-input w-full text-[15px]" />
          </div>
          <button onClick={onClose} aria-label="Schließen" className="self-start p-1 rounded text-crystal-muted hover:text-crystal-text"><X size={18} /></button>
        </div>

        <h3 className="mt-5 mb-2.5 text-[14px] font-semibold text-crystal-text">Bild</h3>
        <div className="grid grid-cols-7 gap-2.5 max-h-[292px] overflow-y-auto p-1 -m-1">
          {Object.keys(pictures).length === 0 && <p className="col-span-7 text-[13px] text-crystal-muted pb-1">Die Bilder aus Minecraft erscheinen hier nach dem ersten Spielstart.</p>}
          {PICTURES.filter(p => pictures[p.id]).map(p => (
            <button key={p.id} title={p.name} aria-label={p.name} aria-pressed={look.kind === 'pic' && look.pic === p.id}
              onClick={() => setLook({ kind: 'pic', pic: p.id, colour })} className={`rounded-[13px] ${ring(look.kind === 'pic' && look.pic === p.id)}`}>
              <LookTile look={{ kind: 'pic', pic: p.id, colour }} name="" className="w-full aspect-square rounded-[13px]" />
            </button>
          ))}
          <button title="Anfangsbuchstabe" aria-label="Anfangsbuchstabe" aria-pressed={look.kind === 'letter'}
            onClick={() => setLook({ kind: 'letter', colour })} className={`rounded-[13px] ${ring(look.kind === 'letter')}`}>
            <LookTile look={{ kind: 'letter', colour }} name={name || '?'} className="w-full aspect-square rounded-[13px] text-[24px]" />
          </button>
        </div>

        <h3 className="mt-5 mb-2.5 text-[14px] font-semibold text-crystal-text">Farbe</h3>
        <div className={`flex justify-between ${look.kind === 'own' ? 'opacity-40' : ''}`}>
          {COLOURS.map((c, i) => (
            <button key={c.name} title={c.name} aria-label={c.name} disabled={look.kind === 'own'} aria-pressed={look.kind !== 'own' && look.colour === i}
              onClick={() => { if (look.kind !== 'own') setLook({ ...look, colour: i }) }}
              style={{ background: c.css }} className={`w-8 h-8 rounded-full ${ring(look.kind !== 'own' && look.colour === i)}`} />
          ))}
        </div>

        <div className="mt-6 flex items-center gap-2">
          <label className="crystal-btn-ghost border border-crystal-border text-crystal-text text-[13px] py-2 cursor-pointer focus-within:ring-2 focus-within:ring-crystal-accent">
            <ImagePlus size={15} /> Eigenes Bild
            <input type="file" accept="image/png,image/jpeg,image/webp" className="sr-only" onChange={e => { pickOwn(e.target.files?.[0]); e.target.value = '' }} />
          </label>
          <span className="flex-1" />
          <button onClick={onClose} className="crystal-btn-ghost text-[13px] py-2">Abbrechen</button>
          <button onClick={save} disabled={!name.trim()} className="crystal-btn-primary text-[13px] py-2 disabled:opacity-50">Speichern</button>
        </div>
      </div>
    </div>
  )
}
