import React, { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { ChevronDown } from 'lucide-react'
import { PlayerHead } from '../ui/PlayerHead'
import { RankBadge } from '../ui/RankBadge'
import { LOGO_CHANGED, WindowControls } from '../ui/TitleBar'
import { useFriends } from '../../hooks/useFriends'
import type { RankId } from '../../data/ranks'

const api = (window as any).crystal
const noDrag = { WebkitAppRegion: 'no-drag' } as React.CSSProperties

/** Name, friends online and the account; the window is dragged by it. */
export function Header() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const [username, setUsername] = useState<string | null>(null)
  const [rank, setRank] = useState<RankId | null>(null)
  const [logo, setLogo] = useState<string | null>(null)
  const online = useFriends().friends.filter(f => f.status !== 'offline').length

  // Re-read on navigation: logging in or switching accounts happens on other pages.
  useEffect(() => {
    api?.getProfile().then((p: { username: string } | null) => setUsername(p?.username ?? null))
    api?.getRank().then((r: RankId | null) => setRank(r ?? null)).catch(() => setRank(null))
  }, [pathname])

  useEffect(() => {
    const load = () => api?.getLogo?.().then((l: string | null) => setLogo(l ?? null))
    load()
    window.addEventListener(LOGO_CHANGED, load)
    return () => window.removeEventListener(LOGO_CHANGED, load)
  }, [])

  return (
    <header className="col-span-2 flex items-center pl-6 select-none" style={{ WebkitAppRegion: 'drag' } as React.CSSProperties}>
      <div className="flex-1 min-w-0">
        {logo
          ? <img src={logo} alt="Logo" className="h-7 max-w-[180px] object-contain object-left" draggable={false} />
          : <p className="text-[18px] leading-tight font-extrabold tracking-[-0.01em] text-crystal-text">Blossom Client</p>}
        <p className="flex items-center gap-[7px] text-[13px] text-crystal-muted">
          <i className={`w-2 h-2 rounded-full ${online ? 'bg-crystal-success' : 'bg-crystal-border'}`} />
          {online === 0 ? 'Keine Freunde online' : online === 1 ? '1 Freund online' : `${online} Freunde online`}
        </p>
      </div>
      <button onClick={() => navigate('/launch')} style={noDrag} title="Konto wechseln"
        className="flex items-center gap-[9px] h-10 pl-[7px] pr-3.5 rounded-full border-[1.5px] border-crystal-accent/45 bg-crystal-accent/[0.06] text-[14px] font-semibold text-crystal-text hover:bg-crystal-accent/[0.14]">
        <PlayerHead name={username} size={26} className="!rounded-[7px]" />
        {username ?? 'Anmelden'}
        {username && <RankBadge rank={rank} size="sm" />}
        <ChevronDown size={16} className="text-crystal-muted" />
      </button>
      <div className="self-start ml-3.5"><WindowControls /></div>
    </header>
  )
}
