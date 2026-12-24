import React from 'react'
import { pictureOf } from '../../data/cosmeticPictures'

/** The pictures an instance can wear: our own models, the ones that look good without a head under them. */
export const PICTURES: { id: string; name: string }[] = [
  ['md-pet-fox', 'Fuchs'], ['md-pet-axolotl', 'Axolotl'], ['md-pet-cat', 'Katze'], ['md-pet-wolf', 'Wolf'], ['md-pet-panda', 'Panda'],
  ['md-pet-frog', 'Frosch'], ['md-pet-dragon', 'Drache'], ['md-pet-bee', 'Biene'], ['md-pet-bunny', 'Hase'], ['md-pet-chick', 'Küken'],
  ['md-pet-cow', 'Kuh'], ['md-pet-pig', 'Schwein'], ['md-pet-sheep', 'Schaf'], ['md-pet-turtle', 'Schildkröte'], ['ht-pumpkin', 'Kürbis'],
  ['ht-helmet', 'Astronautenhelm'], ['md-dragon-wings', 'Drachenflügel'], ['md-phoenix-wings', 'Phönixflügel'], ['md-prism-wings', 'Kristallflügel'], ['md-butterfly-wings', 'Schmetterling'],
].map(([id, name]) => ({ id, name }))

export const COLOURS: { name: string; css: string }[] = [
  ['Pink', '#ff6dbb', '#e0157f'], ['Rot', '#ff6a5e', '#c9182b'], ['Orange', '#ffa14a', '#e2560c'], ['Gelb', '#ffdc4d', '#e09a00'], ['Limette', '#b5ec3c', '#5fa80b'],
  ['Grün', '#4ce07a', '#0f9a43'], ['Türkis', '#45e0d0', '#0b8f95'], ['Blau', '#5cb4ff', '#1b5fe0'], ['Lila', '#b58cff', '#6a2be0'], ['Grau', '#5a5a64', '#2b2b31'],
].map(([name, a, b]) => ({ name, css: `linear-gradient(160deg, ${a}, ${b})` }))

/** What is saved in instance.icon: "pic:<picture>:<colour>", "letter:<colour>" or an own picture as a data URL. */
export type Look = { kind: 'pic'; pic: string; colour: number } | { kind: 'letter'; colour: number } | { kind: 'own'; url: string }

export const saveLook = (l: Look) => l.kind === 'pic' ? `pic:${l.pic}:${l.colour}` : l.kind === 'letter' ? `letter:${l.colour}` : l.url

export function lookOf({ id, icon }: { id: string; icon?: string }): Look {
  if (icon?.startsWith('data:image/')) return { kind: 'own', url: icon }
  const [kind, a, b] = (icon ?? '').split(':')
  if (kind === 'pic' && PICTURES.some(p => p.id === a) && COLOURS[+b]) return { kind, pic: a, colour: +b }
  if (kind === 'letter' && COLOURS[+a]) return { kind, colour: +a }
  // Never chosen: one that follows from the id, so it stays the same and neighbours differ.
  let h = 0
  for (const c of id) h = (h * 31 + c.charCodeAt(0)) >>> 0
  return { kind: 'pic', pic: PICTURES[h % PICTURES.length].id, colour: (h >>> 8) % (COLOURS.length - 1) }
}

/** A picture on its colour, a letter on its colour, or the player's own picture. */
export function LookTile({ look, name, className }: { look: Look; name: string; className: string }) {
  if (look.kind === 'own') return <img src={look.url} alt="" className={`shrink-0 object-cover ${className}`} />
  const url = look.kind === 'pic' ? pictureOf(look.pic, undefined) : undefined
  return (
    <span aria-hidden="true" style={{ background: COLOURS[look.colour].css }}
      className={`shrink-0 grid place-items-center overflow-hidden font-bold text-white shadow-[inset_0_1px_0_rgb(255_255_255/0.35)] ${className}`}>
      {/* The pictures are 4:3 with air around the model; larger than the tile, so the model fills it. */}
      {url ? <img src={url} alt="" className="w-[150%] max-w-none drop-shadow-[0_2px_2px_rgb(0_0_0/0.35)]" /> : name.charAt(0).toUpperCase()}
    </span>
  )
}

export function InstanceTile({ instance, big }: { instance: { id: string; name: string; icon?: string }; big?: boolean }) {
  return <LookTile look={lookOf(instance)} name={instance.name} className={big ? 'w-[78px] h-[78px] rounded-[18px] text-[38px]' : 'w-10 h-10 rounded-[11px] text-[19px]'} />
}

export const instanceKind = (i: { useCrystalClient: boolean; lite?: boolean }) => i.useCrystalClient ? (i.lite ? 'Blossom Lite' : 'Blossom') : 'Vanilla'

export const INSTANCE_ROW = 'w-full flex items-center gap-3 p-[9px] rounded-[11px] border text-left'
export const INSTANCE_ON = 'bg-crystal-accent/[0.13] border-crystal-accent/40'
export const INSTANCE_OFF = 'border-transparent hover:bg-white/[0.05]'
