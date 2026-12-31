import { PETAL } from '../../theme/logoVariants'
import React, { useEffect, useState } from 'react'

/** The pictures an instance can wear: Minecraft items, read from the game files on this PC (ItemPictures.ts). */
export const PICTURES: { id: string; name: string; item?: string; block?: [top: string, left: string, right: string] }[] = [
  ...([['grass_block', 'Grasblock', 'grass_block_top', 'grass_block_side', 'grass_block_side'], ['tnt', 'TNT', 'tnt_top', 'tnt_side', 'tnt_side'],
    ['crafting_table', 'Werkbank', 'crafting_table_top', 'crafting_table_side', 'crafting_table_front'], ['diamond_ore', 'Diamanterz', 'diamond_ore', 'diamond_ore', 'diamond_ore'],
    ['bookshelf', 'Bücherregal', 'oak_planks', 'bookshelf', 'bookshelf']] as const).map(([id, name, ...f]) => ({ id: id.replace(/_/g, '-'), name, block: f.map(x => 'block/' + x) as [string, string, string] })),
  ...([['diamond_sword', 'Diamantschwert'], ['netherite_sword', 'Netheritschwert'], ['mace', 'Streitkolben'], ['trident', 'Dreizack'], ['bow', 'Bogen'],
    ['diamond_pickaxe', 'Diamantspitzhacke'], ['netherite_axe', 'Netheritaxt'], ['fishing_rod', 'Angel'], ['netherite_helmet', 'Netherithelm'], ['diamond_chestplate', 'Diamantharnisch'],
    ['elytra', 'Elytren'], ['totem_of_undying', 'Totem der Unsterblichkeit'], ['end_crystal', 'Endkristall'], ['ender_pearl', 'Enderperle'], ['ender_eye', 'Enderauge'],
    ['golden_apple', 'Goldener Apfel'], ['experience_bottle', 'Erfahrungsfläschchen'], ['wind_charge', 'Windkugel'], ['nether_star', 'Netherstern'], ['heart_of_the_sea', 'Herz des Meeres'],
    ['diamond', 'Diamant'], ['emerald', 'Smaragd'], ['netherite_ingot', 'Netheritbarren'], ['amethyst_shard', 'Amethystscherbe'], ['firework_rocket', 'Feuerwerk'],
    ['slime_ball', 'Schleimball'], ['cake', 'Kuchen'], ['cookie', 'Keks'], ['music_disc_cat', 'Schallplatte']] as const).map(([id, name]) => ({ id: id.replace(/_/g, '-'), name, item: 'item/' + id })),
]

const load = (src: string) => new Promise<HTMLImageElement>((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = no; i.src = src })

/** A block the way it lies in the inventory: three faces, the sides in the shade. */
export async function cube(faces: string[]): Promise<string> {
  const S = 128, [top, left, right] = await Promise.all(faces.map(load))
  const canvas = document.createElement('canvas')
  canvas.width = canvas.height = S
  const ctx = canvas.getContext('2d')!
  ctx.imageSmoothingEnabled = false
  const w = S * 0.45, up = w / 2, x = S / 2, y = S / 2 - up * 0.1
  const face = (img: HTMLImageElement, m: [number, number, number, number, number, number], shade: number, tint?: string) => {
    const one = document.createElement('canvas')
    one.width = one.height = 16
    const c = one.getContext('2d')!
    c.drawImage(img, 0, 0, 16, 16, 0, 0, 16, 16)
    if (tint) { c.globalCompositeOperation = 'multiply'; c.fillStyle = tint; c.fillRect(0, 0, 16, 16) }
    c.globalCompositeOperation = 'source-atop'
    c.fillStyle = `rgba(0,0,0,${shade})`; c.fillRect(0, 0, 16, 16)
    ctx.setTransform(...m)
    ctx.drawImage(one, 0, 0, 16, 16)
  }
  const h = w * 1.1
  face(top, [w / 16, up / 16, -w / 16, up / 16, x, y - 2 * up + up * 0.1], 0, faces[0].includes('#grass') ? '#91bd59' : undefined)
  face(left, [w / 16, up / 16, 0, h / 16, x - w, y - up + up * 0.1], 0.2)
  face(right, [w / 16, -up / 16, 0, h / 16, x, y + up * 0.1], 0.4)
  return canvas.toDataURL()
}

let pictures: Promise<Record<string, string>> | null = null
let ready: Record<string, string> = {}

/** Every item picture by its id; empty until Minecraft was downloaded once. */
export function useItemPictures(): Record<string, string> {
  const [urls, setUrls] = useState(ready)
  useEffect(() => {
    let here = true
    pictures ??= (async () => {
      const raw: Record<string, string> = await (window as any).crystal?.getItemPictures(PICTURES.flatMap(p => p.block ?? [p.item!])) ?? {}
      const out: Record<string, string> = {}
      await Promise.all(PICTURES.map(async p => {
        if (p.item) { if (raw[p.item]) out[p.id] = raw[p.item] }
        else if (p.block!.every(f => raw[f])) out[p.id] = await cube(p.block!.map(f => raw[f] + (f === 'block/grass_block_top' ? '#grass' : '')))
      }))
      // Nothing there yet: the next page asks again.
      if (!Object.keys(out).length) pictures = null
      return ready = out
    })().catch(() => { pictures = null; return {} })
    pictures.then(u => { if (here) setUrls(u) })
    return () => { here = false }
  }, [])
  return urls
}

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
export function LookTile({ look, name, className, big, gold }: { look: Look; name: string; className: string; big?: boolean; gold?: boolean }) {
  const urls = useItemPictures()
  if (look.kind === 'own') return <img src={look.url} alt="" className={`shrink-0 object-cover ${className}`} />
  const url = look.kind === 'pic' ? urls[look.pic] : undefined
  return (
    <span aria-hidden="true" style={gold ? undefined : { background: COLOURS[look.colour].css }}
      className={`${gold ? 'gold-metal' : ''} shrink-0 grid place-items-center overflow-hidden font-bold text-white shadow-[inset_0_1px_0_rgb(255_255_255/0.35)] ${className}`}>
      {/* Whole steps of the 16 pixels an item has in the usual sizes, so every pixel is the same size. */}
      {url ? <img src={url} alt="" draggable={false} style={{ imageRendering: 'pixelated' }} className={big ? 'w-16 h-16' : 'w-8 h-8'} /> : name.charAt(0).toUpperCase()}
    </span>
  )
}

/** The bare flower, dark on the gold of Blossom Rust. */
function BlossomMark({ className }: { className: string }) {
  return (
    <svg viewBox="-42 -42 84 84" className={className} fill="#2a1a02" aria-hidden="true">
      {[0, 72, 144, 216, 288].map(r => <path key={r} d={PETAL} transform={`rotate(${r}) translate(0 -4) scale(.93 .95)`} />)}
      <circle r="6.5" />
    </svg>
  )
}

export function InstanceTile({ instance, big }: { instance: { id: string; name: string; icon?: string; loader?: string }; big?: boolean }) {
  // Blossom Rust is the golden edition; a picture the player chose stands on gold, too.
  if (instance.loader === 'rust' && !instance.icon) return (
    <span aria-hidden="true" className={`gold-metal shrink-0 grid place-items-center ${big ? 'w-[78px] h-[78px] rounded-[18px]' : 'w-10 h-10 rounded-[11px]'}`}>
      <BlossomMark className={big ? 'w-12 h-12' : 'w-6 h-6'} />
    </span>
  )
  return <LookTile look={lookOf(instance)} name={instance.name} big={big} gold={instance.loader === 'rust'} className={big ? 'w-[78px] h-[78px] rounded-[18px] text-[38px]' : 'w-10 h-10 rounded-[11px] text-[19px]'} />
}

export const instanceKind = (i: { useCrystalClient: boolean; lite?: boolean; loader?: string }) => i.loader === 'rust' ? 'Blossom Rust' : i.loader === 'bedrock' ? 'Bedrock' : i.useCrystalClient ? (i.lite ? 'Blossom Lite' : 'Blossom') : 'Vanilla'

export const INSTANCE_ROW = 'w-full flex items-center gap-3 p-[9px] rounded-[11px] border text-left'
export const INSTANCE_ON = 'bg-crystal-accent/[0.13] border-crystal-accent/40'
export const INSTANCE_OFF = 'border-transparent hover:bg-white/[0.05]'
