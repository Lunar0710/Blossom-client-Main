import React, { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Check, ChevronDown, FolderDown, Image, LogIn, Play, Plus, Settings, Shirt, Smile, UserRound, Users } from 'lucide-react'
import { AvatarFrame, useOwnFrame } from './AvatarFrame'
import { PlayerHead } from './PlayerHead'
import { RankBadge } from './RankBadge'
import { notify } from '../../store/notificationStore'
import { nameColor, type RankId } from '../../data/ranks'

const api = (window as any).crystal
const noDrag = { WebkitAppRegion: 'no-drag' } as React.CSSProperties

interface Profile { username: string; uuid: string; type: 'microsoft' | 'offline' }

const PLACES = [
  { label: 'Spielen', icon: Play, to: '/launch' },
  { label: 'Cosmetics', icon: Shirt, to: '/cosmetics' },
  { label: 'Emotes', icon: Smile, to: '/cosmetics?tab=emote' },
  { label: 'Freunde', icon: Users, to: '/friends' },
  { label: 'Screenshots', icon: Image, to: '/screenshots' },
  { label: 'Umziehen', icon: FolderDown, to: '/settings?tab=import' },
]

/** The account button in the top bar: switch accounts and get to the most used places from anywhere. */
export function QuickMenu({ username, rank }: { username: string | null; rank: RankId | null }) {
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const frame = useOwnFrame(username)
  const [accounts, setAccounts] = useState<Profile[]>([])
  const [busy, setBusy] = useState(false)
  const button = useRef<HTMLButtonElement>(null)

  useEffect(() => {
    if (!open) return
    Promise.resolve(api?.listAccounts?.()).then(l => setAccounts(Array.isArray(l) ? l : [])).catch(() => {})
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') { setOpen(false); button.current?.focus() } }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open])

  async function use(account: Promise<Profile | null> | undefined, failed: string) {
    setBusy(true)
    const profile = await Promise.resolve(account).catch(() => null)
    setBusy(false)
    if (!profile) return notify({ type: 'error', title: 'Konto', message: failed })
    // Name, rank, friends and cosmetics all belong to the account: every page reads them anew.
    window.location.reload()
  }

  function go(to: string) {
    setOpen(false)
    navigate(to)
  }

  const row = 'w-full flex items-center gap-2.5 h-9 px-2.5 rounded-lg text-[13px] text-crystal-text hover:bg-white/[0.07] disabled:opacity-50'
  return (
    <div className="relative" style={noDrag}>
      <button ref={button} onClick={() => setOpen(o => !o)} aria-expanded={open} aria-haspopup="true" title="Konto und Schnellzugriff"
        className="flex items-center gap-[9px] h-10 pl-[7px] pr-3.5 rounded-full border-[1.5px] border-crystal-accent/45 bg-crystal-accent/[0.06] text-[14px] font-semibold text-crystal-text hover:bg-crystal-accent/[0.14]">
        <AvatarFrame frame={frame} className={frame ? 'mx-1' : ''}><PlayerHead name={username} size={26} className="!rounded-[7px]" /></AvatarFrame>
        <span style={{ color: nameColor(username ? rank : null) }}>{username ?? 'Anmelden'}</span>
        {username && <RankBadge rank={rank} size="sm" />}
        <ChevronDown size={16} className={`text-crystal-muted transition-transform ${open ? 'rotate-180' : ''}`} />
      </button>
      {open && <>
        {/* Over the whole window, the part it is dragged by included: a click anywhere closes. */}
        <div className="fixed inset-0 z-[60]" onMouseDown={() => setOpen(false)} />
        <div className="absolute right-0 top-[calc(100%+8px)] z-[61] w-[300px] p-2 rounded-2xl border border-crystal-border bg-crystal-card shadow-2xl">
          {accounts.map(a => {
            const active = a.username === username
            return (
              <button key={a.uuid} disabled={busy} className={row} aria-current={active}
                onClick={() => (active ? setOpen(false) : use(api?.switchAccount(a.uuid), `Zu ${a.username} ließ sich nicht wechseln.`))}>
                <PlayerHead name={a.username} size={22} className="!rounded-md" />
                <span className="flex-1 text-left truncate">{a.username}</span>
                {active && <Check size={15} className="text-crystal-accent" />}
              </button>
            )
          })}
          <button disabled={busy} className={row} onClick={() => use(api?.loginMicrosoft(), 'Die Microsoft-Anmeldung wurde nicht abgeschlossen.')}>
            <span className="w-[22px] grid place-items-center text-crystal-muted">{accounts.length ? <Plus size={16} /> : <LogIn size={16} />}</span>
            {busy ? 'Einen Moment…' : accounts.length ? 'Konto hinzufügen' : 'Mit Microsoft anmelden'}
          </button>
          {username && (
            <button className={row} onClick={() => go('/profile')}>
              <span className="w-[22px] grid place-items-center text-crystal-muted"><UserRound size={16} /></span>Dein Profil
            </button>
          )}
          <div className="grid grid-cols-3 gap-1.5 my-2 pt-2 border-t border-crystal-border">
            {PLACES.map(p => (
              <button key={p.label} onClick={() => go(p.to)}
                className="flex flex-col items-center gap-1.5 py-3 rounded-xl bg-white/[0.04] text-[12px] text-crystal-text hover:bg-crystal-accent/[0.16]">
                <p.icon size={18} className="text-crystal-accent" />{p.label}
              </button>
            ))}
          </div>
          <button className={row} onClick={() => go('/settings')}>
            <span className="w-[22px] grid place-items-center text-crystal-muted"><Settings size={16} /></span>Einstellungen
          </button>
        </div>
      </>}
    </div>
  )
}
