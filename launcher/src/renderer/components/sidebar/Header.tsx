import React, { useEffect, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { Search } from 'lucide-react'
import { QuickMenu } from '../ui/QuickMenu'
import { WindowControls } from '../ui/TitleBar'
import { RunningPill } from '../ui/RunningGamesPanel'
import { openQuickSearch } from '../ui/QuickSearch'
import { useFriends } from '../../hooks/useFriends'
import type { RankId } from '../../data/ranks'

const api = (window as any).crystal
const noDrag = { WebkitAppRegion: 'no-drag' } as React.CSSProperties

/** Name, friends online and the account; the window is dragged by it. */
export function Header() {
  const { pathname } = useLocation()
  const [username, setUsername] = useState<string | null>(null)
  const [rank, setRank] = useState<RankId | null>(null)
  const online = useFriends().friends.filter(f => f.status !== 'offline').length

  // Re-read on navigation: logging in or switching accounts happens on other pages.
  useEffect(() => {
    api?.getProfile().then((p: { username: string } | null) => setUsername(p?.username ?? null))
    api?.getRank().then((r: RankId | null) => setRank(r ?? null)).catch(() => setRank(null))
  }, [pathname])

  return (
    <header className="col-span-2 flex items-center pl-6 select-none" style={{ WebkitAppRegion: 'drag' } as React.CSSProperties}>
      <div className="flex-1 min-w-0">
        <p className="text-[18px] leading-tight font-extrabold tracking-[-0.01em] text-crystal-text">Blossom Client</p>
        <p className="flex items-center gap-[7px] text-[13px] text-crystal-muted">
          <i className={`w-2 h-2 rounded-full ${online ? 'bg-crystal-success' : 'bg-crystal-border'}`} />
          {online === 0 ? 'Keine Freunde online' : online === 1 ? '1 Freund online' : `${online} Freunde online`}
        </p>
      </div>
      <RunningPill style={noDrag} />
      <button onClick={openQuickSearch} style={noDrag} aria-label="Schnellsuche (Strg+K)"
        className="flex items-center gap-2.5 h-10 pl-3.5 pr-3 mr-3 rounded-full bg-crystal-card text-[14px] text-crystal-muted hover:text-crystal-text">
        <Search size={16} />Suchen
        <kbd className="ml-3 px-1.5 py-0.5 rounded-md bg-white/[0.07] font-sans text-[12px]">Strg K</kbd>
      </button>
      <QuickMenu username={username} rank={rank} />
      <div className="self-start ml-3.5"><WindowControls /></div>
    </header>
  )
}
