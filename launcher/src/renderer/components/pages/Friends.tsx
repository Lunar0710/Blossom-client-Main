import { locale } from '@/i18n'
import React, { useEffect, useMemo, useRef, useState } from 'react'
import { UserPlus, Users, X, Check, Send, UserMinus, UserRound, RefreshCw, Gamepad2, LogIn, MailPlus } from 'lucide-react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { notify } from '../../store/notificationStore'
import { type RankId } from '../../data/ranks'
import { AvatarFrame } from '../ui/AvatarFrame'
import { PlayerHead } from '../ui/PlayerHead'
import { MiniProfile, NamePlate, Note, ServerTag, StyledName, type DiscordCard } from '../ui/ProfileLooks'
import { JoinButton, STATUS_DOT, doing, type Status } from '../ui/FriendStatus'
import { BlossomLogo } from '../../theme/logoVariants'
import { Page, PageHeader, EmptyState } from '../ui/Page'

interface Person { uuid: string; name: string | null }
interface Friend extends Person { status: Status; server?: string | null; rank?: RankId; frame?: string; deco?: string; plate?: string; dcPlate?: string; nameStyle?: string; note?: string; emoji?: string; tag?: DiscordCard['tag'] }
interface ChatMessage { id: string; from: string; to: string; name: string; text: string; at: number }
interface Invite { from: Person; server: string; at: number }
type NetState = 'no-server' | 'offline-account' | 'no-account' | 'connecting' | 'online' | 'error'
interface Snapshot {
  state: NetState
  me: { uuid: string; name: string } | null
  friends: Friend[]
  incoming: Person[]
  outgoing: Person[]
  unread: Record<string, number>
}

const api = (window as any).crystal

const STATE_TEXT: Record<Exclude<NetState, 'online'>, string> = {
  'no-server': 'Der Blossom-Server ist gerade nicht erreichbar. Prüf deine Internetverbindung, es wird gleich erneut versucht.',
  'offline-account': 'Freunde und Chat brauchen ein Microsoft-Konto. Mit einem Offline-Konto geht das nicht.',
  'no-account': 'Melde dich an, dann siehst du hier deine Freunde.',
  connecting: 'Verbinde mit dem Blossom-Server…',
  error: 'Der Blossom-Server ist gerade nicht erreichbar. Blossom versucht es gleich wieder.',
}

function Avatar({ name, status, frame, deco, size = 36 }: { name: string | null; status?: Status; frame?: string; deco?: string; size?: number }) {
  return (
    <span className="relative shrink-0">
      <AvatarFrame frame={frame} discord={deco} className={`align-top ${status === 'offline' ? 'grayscale opacity-60' : ''}`}>
        <PlayerHead name={name} size={size} className="!rounded-[10px]" />
      </AvatarFrame>
      {status && <span className={`absolute -right-1 -bottom-1 h-3 w-3 rounded-full ring-[3px] ring-crystal-panel ${STATUS_DOT[status]}`} aria-hidden="true" />}
    </span>
  )
}

function time(at: number) {
  const d = new Date(at)
  const today = new Date().toDateString() === d.toDateString()
  return today ? d.toLocaleTimeString(locale(), { hour: '2-digit', minute: '2-digit' })
    : d.toLocaleDateString(locale(), { day: 'numeric', month: 'short' }) + ', ' + d.toLocaleTimeString(locale(), { hour: '2-digit', minute: '2-digit' })
}

export function Friends() {
  const [snap, setSnap] = useState<Snapshot | null>(null)
  const [adding, setAdding] = useState(false)
  const [newName, setNewName] = useState('')
  // A profile's "Nachricht" opens the conversation right away.
  const [open, setOpen] = useState<string | null>(useSearchParams()[0].get('chat'))
  const [mini, setMini] = useState(false)
  const [history, setHistory] = useState<Record<string, ChatMessage[]>>({})
  const [draft, setDraft] = useState('')
  const [invites, setInvites] = useState<Invite[]>([])
  const navigate = useNavigate()
  const listEnd = useRef<HTMLDivElement>(null)
  const openRef = useRef<string | null>(null)
  openRef.current = open

  useEffect(() => {
    api?.socialSnapshot?.().then((s: Snapshot) => s && setSnap(s))
    const off = api?.on?.('social:event', (m: any) => {
      switch (m.t) {
        case 'state':
          setSnap(m)
          break
        case 'friends':
          setSnap(s => s && { ...s, friends: m.friends, incoming: m.incoming, outgoing: m.outgoing, unread: m.unread })
          break
        case 'presence':
          setSnap(s => s && { ...s, friends: s.friends.map(f => (f.uuid === m.uuid ? { ...f, status: m.status, server: m.server ?? null } : f)) })
          break
        case 'friend-server':
          setSnap(s => s && { ...s, friends: s.friends.map(f => (f.uuid === m.uuid ? { ...f, server: m.server ?? null } : f)) })
          break
        case 'unread':
          setSnap(s => s && { ...s, unread: m.unread })
          break
        case 'chat-history':
          setHistory(h => ({ ...h, [m.with]: m.messages }))
          break
        case 'chat': {
          const msg: ChatMessage = m.message
          setSnap(s => {
            const other = s?.me && msg.from === s.me.uuid ? msg.to : msg.from
            setHistory(h => (h[other] ? { ...h, [other]: [...h[other], msg] } : h))
            // The open conversation is read as it arrives.
            if (other === openRef.current && msg.from === other) api?.socialSend({ t: 'chat-read', with: other })
            return s
          })
          break
        }
        case 'invite':
          setInvites(list => [{ from: m.from, server: m.server, at: m.at }, ...list.filter(x => x.from.uuid !== m.from.uuid)].slice(0, 5))
          break
        case 'invite-sent':
          notify({ type: 'success', message: `Einladung auf ${m.server} verschickt.` })
          break
        case 'friend-request':
          notify({ type: 'info', title: 'Freundschaftsanfrage', message: `${m.from?.name ?? 'Jemand'} möchte dein Freund sein.` })
          break
        case 'friend-accepted':
          notify({ type: 'success', message: `${m.by?.name ?? 'Jemand'} ist jetzt dein Freund.` })
          break
        case 'error':
          asked.current = null
          notify({ type: 'error', message: m.message })
          break
      }
    })
    return () => { if (typeof off === 'function') off() }
  }, [])

  // Opening a conversation loads its history and marks it read.
  useEffect(() => {
    setMini(false)
    if (!open) return
    api?.socialSend({ t: 'chat-history', with: open })
    api?.socialSend({ t: 'chat-read', with: open })
    setDraft('')
  }, [open])

  useEffect(() => { listEnd.current?.scrollIntoView({ block: 'end' }) }, [history, open])

  const friends = useMemo(() => {
    const order: Record<Status, number> = { game: 0, launcher: 1, offline: 2 }
    return [...(snap?.friends ?? [])].sort((a, b) => order[a.status] - order[b.status] || (a.name ?? '').localeCompare(b.name ?? ''))
  }, [snap])
  const online = snap?.state === 'online'
  const openFriend = friends.find(f => f.uuid === open) ?? null

  // The server answers with the new list: only when the name is in it was the request really sent.
  const asked = useRef<string | null>(null)
  useEffect(() => {
    const name = asked.current?.toLowerCase()
    if (!name || !snap) return
    const has = (list: { name: string | null }[]) => list.some(p => p.name?.toLowerCase() === name)
    if (!has(snap.outgoing) && !has(snap.friends)) return
    asked.current = null
    notify({ type: 'success', message: has(snap.friends) ? `${newName.trim() || name} ist dein Freund.` : `Anfrage an ${newName.trim() || name} gesendet.` })
    setNewName('')
    setAdding(false)
  }, [snap])

  async function addFriend() {
    const name = newName.trim()
    if (!name) return
    asked.current = name
    if (await api?.socialSend({ t: 'friend-add', name }) !== true) {
      asked.current = null
      notify({ type: 'error', message: 'Keine Verbindung zum Blossom-Server. Versuch es gleich nochmal.' })
    }
  }

  // The server takes only so many messages in ten seconds. What is too fast waits its turn here, nothing gets lost.
  const waiting = useRef<{ to: string; text: string }[]>([]), sentAt = useRef<number[]>([]), pump = useRef<ReturnType<typeof setTimeout> | null>(null)
  const [tooFast, setTooFast] = useState(false)
  function sendWaiting() {
    pump.current = null
    const now = Date.now()
    sentAt.current = sentAt.current.filter(at => now - at < 10500)
    while (waiting.current.length && sentAt.current.length < 9) {
      sentAt.current.push(now)
      api?.socialSend({ t: 'chat-send', ...waiting.current.shift()! })
    }
    setTooFast(waiting.current.length > 0)
    if (waiting.current.length) pump.current = setTimeout(sendWaiting, Math.max(50, sentAt.current[0] + 10500 - now))
  }

  function sendChat() {
    const text = draft.trim()
    if (!text || !open || waiting.current.length >= 20) return
    waiting.current.push({ to: open, text })
    if (!pump.current) sendWaiting()
    setDraft('')
  }

  const requests = (snap?.incoming.length ?? 0) + (snap?.outgoing.length ?? 0)

  return (
    <Page wide>
      <PageHeader
        title="Freunde"
        description="Sieh, wer online ist, nimm Anfragen an und schreib deinen Freunden, im Launcher und im Spiel."
        actions={online && (
          <button onClick={() => setAdding(a => !a)} className="crystal-btn-primary text-[13px]">
            <UserPlus size={14} /> Freund hinzufügen
          </button>
        )}
      />

      {!online && snap && (
        <div className="crystal-card flex items-center gap-3 px-4 py-3.5 mb-6">
          <Users size={16} className="text-crystal-muted shrink-0" />
          <p className="flex-1 text-[13px] text-crystal-muted">{STATE_TEXT[snap.state as Exclude<NetState, 'online'>]}</p>
          {snap.state === 'error' && (
            <button onClick={() => api?.socialReconnect()} className="crystal-btn-ghost text-[13px]"><RefreshCw size={13} /> Erneut</button>
          )}
        </div>
      )}

      {online && adding && (
        <div className="crystal-card mb-6 px-4 py-3.5">
          <label htmlFor="friend-name" className="crystal-label">Minecraft-Name</label>
          <div className="flex gap-2 mt-1.5">
            <input id="friend-name" autoFocus maxLength={16} value={newName}
              onChange={e => setNewName(e.target.value)} onKeyDown={e => e.key === 'Enter' && addFriend()}
              className="crystal-input flex-1 text-[13px]" placeholder="Name des Spielers" />
            <button onClick={addFriend} disabled={!newName.trim()} className="crystal-btn-primary text-[13px] disabled:opacity-50">Anfrage senden</button>
            <button onClick={() => setAdding(false)} aria-label="Abbrechen" className="crystal-btn-ghost px-2.5"><X size={14} /></button>
          </div>
          <p className="text-xs text-crystal-muted mt-1.5">Ihr seid Freunde, sobald die andere Seite annimmt.</p>
        </div>
      )}

      {online && (
        <div className="grid grid-cols-[minmax(0,300px)_minmax(0,1fr)] gap-6 items-start">
          <div className="space-y-6">
            {invites.length > 0 && (
              <section>
                <h2 className="nexora-display text-[19px] text-crystal-text mb-3">Einladungen</h2>
                <div className="crystal-card divide-y divide-white/[0.06] overflow-hidden">
                  {invites.map(inv => (
                    <div key={inv.from.uuid + inv.at} className="flex items-center gap-3 px-3.5 py-2.5">
                      <Avatar name={inv.from.name} size={28} />
                      <div className="flex-1 min-w-0">
                        <p className="text-[13px] text-crystal-text truncate">{inv.from.name}</p>
                        <p className="text-[11px] text-crystal-muted truncate">{`lädt dich auf ${inv.server} ein`}</p>
                      </div>
                      <button onClick={() => navigate(`/launch?join=${encodeURIComponent(inv.server)}&autostart=1`)}
                        className="crystal-btn-primary text-[12px] px-3 py-1.5"><LogIn size={12} /> Beitreten</button>
                      <button onClick={() => setInvites(list => list.filter(x => x !== inv))} aria-label="Einladung ausblenden"
                        className="p-1.5 rounded-full text-crystal-muted hover:text-crystal-text hover:bg-white/[0.06] nexora-ease"><X size={13} /></button>
                    </div>
                  ))}
                </div>
              </section>
            )}
            {requests > 0 && (
              <section>
                <h2 className="nexora-display text-[19px] text-crystal-text mb-3">Anfragen</h2>
                <div className="crystal-card divide-y divide-white/[0.06] overflow-hidden">
                  {snap!.incoming.map(p => (
                    <div key={p.uuid} className="flex items-center gap-3 px-3.5 py-2.5">
                      <Avatar name={p.name} size={28} />
                      <p className="flex-1 min-w-0 text-[13px] text-crystal-text truncate">{p.name ?? 'Unbekannt'}</p>
                      <button onClick={() => api?.socialSend({ t: 'friend-accept', uuid: p.uuid })} aria-label={`${p.name} annehmen`}
                        className="p-1.5 rounded-full bg-crystal-accent text-on-accent hover:brightness-110 nexora-ease"><Check size={13} /></button>
                      <button onClick={() => api?.socialSend({ t: 'friend-decline', uuid: p.uuid })} aria-label={`${p.name} ablehnen`}
                        className="p-1.5 rounded-full text-crystal-muted hover:text-crystal-text hover:bg-white/[0.06] nexora-ease"><X size={13} /></button>
                    </div>
                  ))}
                  {snap!.outgoing.map(p => (
                    <div key={p.uuid} className="flex items-center gap-3 px-3.5 py-2.5">
                      <Avatar name={p.name} size={28} />
                      <div className="flex-1 min-w-0">
                        <p className="text-[13px] text-crystal-text truncate">{p.name ?? 'Unbekannt'}</p>
                        <p className="text-[11px] text-crystal-muted">Wartet auf Antwort</p>
                      </div>
                      <button onClick={() => api?.socialSend({ t: 'friend-decline', uuid: p.uuid })} aria-label={`Anfrage an ${p.name} zurückziehen`}
                        className="p-1.5 rounded-full text-crystal-muted hover:text-crystal-text hover:bg-white/[0.06] nexora-ease"><X size={13} /></button>
                    </div>
                  ))}
                </div>
              </section>
            )}

            <section>
              <h2 className="nexora-display text-[19px] text-crystal-text mb-3">
                Freunde <span className="text-crystal-muted font-normal">{friends.filter(f => f.status !== 'offline').length} online</span>
              </h2>
              {friends.length === 0 ? (
                <EmptyState icon={<Users size={22} strokeWidth={1.75} />} title="Noch keine Freunde"
                  action={<button onClick={() => setAdding(true)} className="crystal-btn-primary text-[13px]"><UserPlus size={14} /> Freund hinzufügen</button>}>
                  Schick jemandem eine Anfrage mit seinem Minecraft-Namen.
                </EmptyState>
              ) : (
                <div className="crystal-card p-1.5 space-y-0.5">
                  {friends.map(f => {
                    const unread = snap!.unread[f.uuid] ?? 0
                    return (
                      <button key={f.uuid} onClick={() => setOpen(f.uuid)}
                        className={`relative overflow-hidden w-full flex items-center gap-3 px-3 py-2.5 rounded-[12px] text-left nexora-ease ${open === f.uuid && (f.plate || f.dcPlate) ? 'ring-2 ring-inset ring-crystal-accent' : ''} ${open === f.uuid ? 'bg-crystal-accent/15' : 'hover:bg-white/[0.04]'}`}>
                        <NamePlate plate={f.plate} discord={f.dcPlate} />{(f.plate || f.dcPlate) && <span aria-hidden="true" className="absolute inset-y-0 left-0 w-3/4 pointer-events-none bg-gradient-to-r from-black/75 via-black/50 to-transparent" />}
                        <Avatar name={f.name} status={f.status} frame={f.frame} deco={f.deco} />
                        <span className="relative flex-1 min-w-0">
                          <span className="flex items-center gap-1.5 text-[15px] font-medium">{f.name ? <StyledName name={f.name} rank={f.rank} style={f.nameStyle} className="truncate" /> : 'Unbekannt'}{f.tag && <ServerTag tag={f.tag} />}</span>
                          {(f.note || f.emoji) && f.status !== 'offline' ? <Note of={f} className={`max-w-full text-[13px] ${f.plate || f.dcPlate ? 'text-white/85' : 'text-crystal-muted'}`} />
                            : null}
                          {(!(f.note || f.emoji) || f.status === 'offline' || (f.status === 'game' && f.server)) && <span className={`block truncate text-[13px] ${f.plate || f.dcPlate ? 'text-white/90' : f.status === 'game' ? 'text-crystal-success' : 'text-crystal-muted'}`}>{doing(f)}</span>}
                        </span>
                        {unread > 0 && <span className="relative min-w-[20px] h-5 px-1.5 rounded-full bg-crystal-accent text-on-accent text-[11px] font-semibold flex items-center justify-center tabular">{unread}</span>}
                      </button>
                    )
                  })}
                </div>
              )}
            </section>
          </div>

          <section className="crystal-card relative flex flex-col h-[max(420px,calc(100vh-270px))] overflow-hidden">
            {!openFriend ? (
              <div className="flex-1 flex flex-col items-center justify-center text-center px-8">
                <BlossomLogo size={92} className="opacity-20 mb-5" />
                <p className="nexora-display text-[20px] text-crystal-text">Wähl einen Freund</p>
                <p className="text-[14px] text-crystal-muted mt-1.5 max-w-[40ch]">Nachrichten kommen auch an, wenn er gerade offline ist, und erscheinen im Spiel als Hinweis.</p>
              </div>
            ) : (
              <>
                <header className="flex items-center gap-3 px-4 py-3 border-b border-white/[0.06]">
                  <button onClick={() => setMini(m => !m)} aria-label={`Profil von ${openFriend.name}`} title="Kleines Profil" className="shrink-0"><Avatar name={openFriend.name} status={openFriend.status} frame={openFriend.frame} deco={openFriend.deco} /></button>
                  {mini && openFriend.name && <MiniProfile name={openFriend.name} onClose={() => setMini(false)} />}
                  <div className="flex-1 min-w-0">
                    <p className="text-[13.5px] font-medium truncate"><StyledName name={openFriend.name} rank={openFriend.rank} style={openFriend.nameStyle} /></p>
                    <p className={`text-[12px] flex items-center gap-1 ${openFriend.status === 'game' ? 'text-crystal-success' : 'text-crystal-muted'}`}>
                      {openFriend.status === 'game' && <Gamepad2 size={12} className="shrink-0" />}<span className="truncate">{doing(openFriend)}</span>
                    </p>
                  </div>
                  <JoinButton of={openFriend} />
                  <button onClick={() => navigate(`/profile/${openFriend.name}`)} className="crystal-btn-ghost text-[12px]"><UserRound size={13} /> Profil</button>
                  {openFriend.status !== 'offline' && (
                    <button onClick={() => api?.socialSend({ t: 'invite', to: openFriend.uuid })}
                      className="crystal-btn-ghost text-[12px]" title="Auf den Server einladen, auf dem du gerade spielst"><MailPlus size={13} /> Einladen</button>
                  )}
                  <button onClick={() => { api?.socialSend({ t: 'friend-remove', uuid: openFriend.uuid }); setOpen(null) }}
                    className="crystal-btn-ghost text-[12px]" title="Aus der Freundesliste entfernen"><UserMinus size={13} /> Entfernen</button>
                </header>
                <div className="flex-1 overflow-y-auto px-4 py-4 space-y-2">
                  {(history[openFriend.uuid] ?? []).length === 0 && (
                    <p className="text-center text-xs text-crystal-muted py-8">Noch keine Nachrichten. Sag Hallo.</p>
                  )}
                  {(history[openFriend.uuid] ?? []).map(msg => {
                    const mine = msg.from === snap!.me?.uuid
                    return (
                      <div key={msg.id} className={`flex ${mine ? 'justify-end' : 'justify-start'}`}>
                        <div className={`max-w-[75%] rounded-2xl px-3.5 py-2 text-[13px] leading-snug ${mine ? 'bg-crystal-accent text-on-accent rounded-br-md' : 'bg-white/[0.06] text-crystal-text rounded-bl-md'}`}>
                          <p translate="no" className="whitespace-pre-wrap break-words">{msg.text}</p>
                          <p className={`text-[10px] mt-0.5 ${mine ? 'text-on-accent opacity-60' : 'text-crystal-muted'}`}>{time(msg.at)}</p>
                        </div>
                      </div>
                    )
                  })}
                  <div ref={listEnd} />
                </div>
                {tooFast && <p role="status" className="px-4 pb-1.5 text-[12px] text-crystal-muted">Du schreibst zu schnell. Der Rest geht gleich raus.</p>}
                <div className="flex gap-2 p-3 border-t border-white/[0.06]">
                  <input value={draft} maxLength={500} onChange={e => setDraft(e.target.value)}
                    onKeyDown={e => e.key === 'Enter' && !e.shiftKey && sendChat()}
                    className="crystal-input flex-1 text-[13px]" placeholder={`Nachricht an ${openFriend.name}`} aria-label="Nachricht" />
                  <button onClick={sendChat} disabled={!draft.trim()} className="crystal-btn-primary px-3.5 disabled:opacity-50" aria-label="Senden"><Send size={14} /></button>
                </div>
              </>
            )}
          </section>
        </div>
      )}
    </Page>
  )
}
