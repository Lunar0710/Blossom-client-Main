import React, { useEffect, useState, type ComponentProps } from 'react'
import { SkinPreview3D } from './SkinPreview3D'
import { poseOf } from '../../data/poses'
import { cardStyleOf, renderProfileCard, type ProfileCardData, type SavedCard } from '../../data/profileCard'

/** A player's profile card as they designed it, filling the width. */
export function ProfileCardPicture({ look, data, figure, skinDataUrl, slim }: {
  look: SavedCard
  data: Omit<ProfileCardData, 'figure' | 'line'>
  figure: Partial<ComponentProps<typeof SkinPreview3D>>
  skinDataUrl: string | null
  slim: boolean
}) {
  const [picture, setPicture] = useState<string | null>(null)
  const [image, setImage] = useState<string | null>(null)
  const pose = poseOf(look.pose ?? undefined).id
  useEffect(() => setPicture(null), [skinDataUrl])
  useEffect(() => {
    let alive = true
    renderProfileCard({ ...data, figure: picture, line: look.line }, cardStyleOf(look.style), 1, look.show).then(url => { if (alive) setImage(url) })
    return () => { alive = false }
  }, [picture, JSON.stringify(data), JSON.stringify(look)])
  return (
    <div className="relative w-full aspect-[1200/630] max-h-[440px] overflow-hidden bg-crystal-panel">
      {image && <img src={image} alt={`Profil-Karte von ${data.username}`} draggable={false} className="block w-full h-full object-cover" />}
      {skinDataUrl && (
        <div className="fixed -left-[3000px] top-0" aria-hidden="true">
          <SkinPreview3D {...figure} skinDataUrl={skinDataUrl} slim={slim} width={560} height={630} plain pose={pose} onPicture={setPicture} />
        </div>
      )}
    </div>
  )
}
