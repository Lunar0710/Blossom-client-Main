import React from 'react'

const LOOKS = [
  'bg-crystal-accent text-on-accent',
  'bg-crystal-accent-2 text-on-accent',
  'bg-crystal-accent/40 text-crystal-text',
  'bg-crystal-accent/15 text-crystal-accent-2',
]

/** An instance's first letter on a tile, a different shade for each neighbour. */
export function InstanceTile({ name, n, big }: { name: string; n: number; big?: boolean }) {
  return (
    <span aria-hidden="true" className={`shrink-0 grid place-items-center font-pixel font-bold ${LOOKS[n % 4]} ${big ? 'w-[78px] h-[78px] rounded-[18px] text-[40px]' : 'w-10 h-10 rounded-[11px] text-[20px]'}`}>
      {name.charAt(0).toUpperCase()}
    </span>
  )
}

export const instanceKind = (i: { useCrystalClient: boolean; lite?: boolean }) => i.useCrystalClient ? (i.lite ? 'Blossom Lite' : 'Blossom') : 'Vanilla'

export const INSTANCE_ROW = 'w-full flex items-center gap-3 p-[9px] rounded-[11px] border text-left'
export const INSTANCE_ON = 'bg-crystal-accent/[0.13] border-crystal-accent/40'
export const INSTANCE_OFF = 'border-transparent hover:bg-white/[0.05]'
