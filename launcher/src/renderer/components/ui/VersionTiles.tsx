import React, { useEffect, useState } from 'react'
import { cube } from './InstanceTile'

export interface VersionOption { id: string; fabric: boolean; crystal: boolean }

type Family = { name?: string; sky: [string, string]; faces?: [top: string, left: string, right: string] }
const all = (f: string): [string, string, string] => [f, f, f]

/** Each Minecraft update: its name, a sky, and a block that came with it, read from the player's own game files (ItemPictures.ts). */
const FAMILIES: Record<string, Family> = {
  '26.4': { sky: ['#8fd3ff', '#3a7bd5'], faces: all('packed_ice_bricks') },
  '26.3': { sky: ['#ffc27a', '#d9601f'], faces: all('orange_poplar_leaves') },
  '26.2': { sky: ['#ff9d8a', '#a8243a'], faces: all('cinnabar_bricks') },
  '26.1': { sky: ['#ffe27a', '#e59a17'], faces: all('hay_block_side') },
  '1.21': { name: 'Tricky Trials', sky: ['#ffb27a', '#8a3f2a'], faces: ['crafter_top', 'crafter_west', 'crafter_north'] },
  '1.20': { name: 'Trails & Tales', sky: ['#ffc4dd', '#e0669b'], faces: ['cherry_log_top', 'cherry_log', 'cherry_log'] },
  '1.19': { name: 'Wild Update', sky: ['#2b7f86', '#07232d'], faces: ['sculk_catalyst_top', 'sculk_catalyst_side', 'sculk_catalyst_side'] },
  '1.18': { name: 'Caves & Cliffs 2', sky: ['#9aa7b8', '#3d4757'], faces: ['deepslate_top', 'deepslate_diamond_ore', 'deepslate_diamond_ore'] },
  '1.17': { name: 'Caves & Cliffs', sky: ['#cfa6ff', '#6a3fb5'], faces: all('amethyst_block') },
  '1.16': { name: 'Nether Update', sky: ['#ff7a5c', '#6b1020'], faces: ['ancient_debris_top', 'ancient_debris_side', 'ancient_debris_side'] },
  '1.15': { name: 'Buzzy Bees', sky: ['#ffd766', '#e08a10'], faces: ['bee_nest_top', 'bee_nest_side', 'bee_nest_front_honey'] },
  '1.14': { name: 'Village & Pillage', sky: ['#b7e08a', '#4c8c3a'], faces: ['barrel_top', 'barrel_side', 'barrel_side'] },
  '1.13': { name: 'Update Aquatic', sky: ['#5fd4e6', '#1b62b8'], faces: all('tube_coral_block') },
  '1.12': { name: 'World of Color', sky: ['#ff9ad0', '#6c63e0'], faces: ['yellow_concrete', 'cyan_concrete', 'red_concrete'] },
  '1.11': { name: 'Exploration', sky: ['#a9c48a', '#4d6b3b'], faces: ['observer_top', 'observer_side', 'observer_front'] },
  '1.10': { name: 'Frostburn', sky: ['#ff9a4a', '#a5280f'], faces: all('magma') },
  '1.9': { name: 'Combat Update', sky: ['#d9b3f0', '#4a2a6b'], faces: all('purpur_block') },
  '1.8': { name: 'Bountiful', sky: ['#a6ec8f', '#3b9a3f'], faces: all('slime_block') },
  '1.7': { name: 'Welt-Update', sky: ['#9fd8ff', '#4d8f3c'], faces: ['podzol_top', 'podzol_side', 'podzol_side'] },
}
const OTHER: Family = { sky: ['#8b8b96', '#3a3a43'], faces: all('cobblestone') }

/** "1.21.11" → "1.21", "26.4.1" → "26.4" */
export const familyOf = (version: string) => version.split('.').slice(0, 2).join('.')

let ready: Record<string, string> = {}

function useBlocks(families: string[]): Record<string, string> {
  const [urls, setUrls] = useState(ready)
  const key = families.join()
  useEffect(() => {
    let here = true
    const wanted = key.split(',').filter(f => f && !ready[f]).map(f => [f, (FAMILIES[f] ?? OTHER).faces!.map(x => 'block/' + x)] as const)
    if (!wanted.length) return
    void (async () => {
      const raw: Record<string, string> = await (window as any).crystal?.getItemPictures([...new Set(wanted.flatMap(([, f]) => f))]) ?? {}
      const made = await Promise.all(wanted.map(async ([f, faces]) => faces.every(x => raw[x]) ? [f, await cube(faces.map(x => raw[x]))] : null))
      ready = { ...ready, ...Object.fromEntries(made.filter(m => !!m) as [string, string][]) }
      if (here) setUrls(ready)
    })().catch(() => { /* no game files yet: the tiles stay without a block */ })
    return () => { here = false }
  }, [key])
  return urls
}

/** Minecraft's versions as pictures, one per update; the exact version stands below. */
export function VersionTiles({ versions, value, onChange }: { versions: VersionOption[]; value: string; onChange: (id: string) => void }) {
  const families = [...new Set(versions.map(v => familyOf(v.id)))]
  const blocks = useBlocks(families)
  const open = familyOf(value)
  const of = (family: string) => versions.filter(v => familyOf(v.id) === family)
  /** The newest one Blossom runs on, otherwise simply the newest. */
  const best = (family: string) => (of(family).find(v => v.crystal) ?? of(family)[0]).id
  return (
    <div className="space-y-3">
      <div role="radiogroup" aria-label="Minecraft-Version" className="grid gap-2 grid-cols-[repeat(auto-fill,minmax(124px,1fr))]">
        {families.map(family => {
          const { name, sky } = FAMILIES[family] ?? OTHER
          const on = family === open
          return (
            <button key={family} type="button" role="radio" aria-checked={on} onClick={() => !on && onChange(best(family))}
              style={{ background: `linear-gradient(165deg, ${sky[0]}, ${sky[1]})` }}
              className={`group relative h-[92px] rounded-[14px] overflow-hidden text-left outline-offset-2 ${on ? 'outline outline-[3px] outline-crystal-accent' : 'opacity-80 hover:opacity-100 focus-visible:opacity-100'}`}>
              {blocks[family] && <img src={blocks[family]} alt="" draggable={false} style={{ imageRendering: 'pixelated' }}
                className="absolute -right-2 -top-1.5 w-[76px] h-[76px] drop-shadow-[0_6px_8px_rgb(0_0_0/0.35)] transition-transform duration-200 group-hover:-translate-y-1 motion-reduce:transition-none" />}
              <span className="absolute inset-x-0 bottom-0 h-3/4 bg-gradient-to-t from-black/70 to-transparent" />
              <span className="absolute left-3 right-2 bottom-2">
                <span className="block text-[20px] leading-none font-bold text-white">{family}</span>
                <span className="block mt-1 text-[12px] leading-none text-white/90 truncate">{name ?? (of(family).some(v => v.crystal) ? 'Mit Blossom' : 'Minecraft')}</span>
              </span>
            </button>
          )
        })}
      </div>
      <div role="radiogroup" aria-label={`Genaue Version von ${open}`} className="flex flex-wrap items-center gap-1.5">
        {of(open).map(v => (
          <button key={v.id} type="button" role="radio" aria-checked={v.id === value} onClick={() => onChange(v.id)}
            className={`h-9 px-3 rounded-[10px] text-[13px] ${v.id === value ? 'bg-crystal-accent text-on-accent font-semibold' : 'bg-crystal-card text-crystal-text hover:bg-white/[0.07]'}`}>
            {v.id}<span className={v.id === value ? '' : 'text-crystal-muted'}>{v.crystal ? ' · Blossom' : v.fabric ? ' · Fabric' : ' · nur Vanilla'}</span>
          </button>
        ))}
      </div>
    </div>
  )
}
