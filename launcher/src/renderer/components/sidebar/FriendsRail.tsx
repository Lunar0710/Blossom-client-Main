import React, { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Bell, Users } from 'lucide-react'
import { AvatarFrame } from '../ui/AvatarFrame'
import { PlayerHead } from '../ui/PlayerHead'
import { useFriends } from '../../hooks/useFriends'
import { useReleases } from '../../hooks/useReleases'

const STATUS = { game: 'spielt gerade', launcher: 'im Launcher', offline: 'offline' }
const SEEN = 'newsSeen'

/** The strip on the right: friends as heads, the news bell at the bottom. */
export function FriendsRail() {
  const navigate = useNavigate()
  const { friends, unread } = useFriends()
  const newest = useReleases().items[0]?.id
  const [seen, setSeen] = useState(() => localStorage.getItem(SEEN))

  return (
    <aside className="flex flex-col items-center gap-[11px] pt-3 pb-5 min-h-0">
      <button onClick={() => navigate('/friends')} aria-label="Freunde" title="Freunde"
        className="w-10 h-10 shrink-0 grid place-items-center rounded-[11px] bg-crystal-accent/15 text-crystal-accent hover:bg-crystal-accent/25">
        <Users size={20} />
      </button>
      <div className="flex-1 min-h-0 w-[72px] pt-2 -mt-2 overflow-y-auto flex flex-col items-center gap-[11px] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
        {friends.map(f => {
          const name = f.name ?? 'Unbekannt', messages = unread[f.uuid] ?? 0
          const label = `${name}, ${STATUS[f.status]}${messages ? `, ${messages} neue Nachrichten` : ''}`
          return (
            <button key={f.uuid} onClick={() => navigate('/friends')} aria-label={label} title={label} className="relative w-10 h-10 shrink-0 grid place-items-center">
              <AvatarFrame frame={f.frame} discord={f.deco} className={f.status === 'offline' ? 'opacity-40 grayscale' : ''}>
                <PlayerHead name={f.name} size={36} className="!rounded-[9px]" />
              </AvatarFrame>
              {f.status !== 'offline' && (
                <i className={`absolute right-0 bottom-0 w-3 h-3 rounded-full border-[2.5px] border-crystal-bg ${f.status === 'game' ? 'bg-crystal-accent' : 'bg-crystal-success'}`} />
              )}
              {messages > 0 && (
                <span className="absolute right-0 top-0 min-w-[16px] h-4 px-1 rounded-full bg-crystal-accent text-on-accent text-[10px] font-bold grid place-items-center tabular">{messages}</span>
              )}
            </button>
          )
        })}
      </div>
      <button onClick={() => { if (newest) { localStorage.setItem(SEEN, newest); setSeen(newest) } navigate('/news') }}
        aria-label={newest && newest !== seen ? 'Neuigkeiten, etwas Neues' : 'Neuigkeiten'} title="Neuigkeiten"
        className="relative w-10 h-10 shrink-0 grid place-items-center rounded-[11px] text-crystal-muted hover:text-crystal-text hover:bg-crystal-panel">
        <Bell size={20} />
        {newest && newest !== seen && <i className="absolute right-1.5 top-1.5 w-2.5 h-2.5 rounded-full bg-crystal-danger border-2 border-crystal-bg" />}
      </button>
    </aside>
  )
}
