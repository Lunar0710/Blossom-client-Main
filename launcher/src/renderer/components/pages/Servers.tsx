import { locale } from '@/i18n'
import React, { useCallback, useEffect, useState } from 'react'
import { Server as ServerIcon, Plus, RefreshCw, Trash2, Play, WifiOff } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { Page, PageHeader, EmptyState } from '../ui/Page'
import { notify } from '../../store/notificationStore'

interface FavoriteServer {
  id: string
  name: string
  address: string
}

interface ServerStatus {
  online: boolean
  motd?: string
  playersOnline?: number
  playersMax?: number
  version?: string
  favicon?: string
  pingMs?: number
  error?: string
}

const api = (window as any).crystal

/** Green under 80 ms, amber under 180, red above, like the bars in the multiplayer menu. */
function pingTone(ms: number) {
  if (ms < 80) return 'text-crystal-success'
  if (ms < 180) return 'text-crystal-warning'
  return 'text-crystal-danger'
}

export function Servers() {
  const navigate = useNavigate()
  const [servers, setServers] = useState<FavoriteServer[]>([])
  const [status, setStatus] = useState<Record<string, ServerStatus | 'loading'>>({})
  const [name, setName] = useState('')
  const [address, setAddress] = useState('')

  const pingAll = useCallback((list: FavoriteServer[]) => {
    for (const s of list) {
      setStatus(prev => ({ ...prev, [s.id]: 'loading' }))
      api?.pingServer(s.address).then((result: ServerStatus) => setStatus(prev => ({ ...prev, [s.id]: result })))
    }
  }, [])

  const refresh = useCallback(async () => {
    const list: FavoriteServer[] = (await api?.listServers()) || []
    setServers(list)
    pingAll(list)
  }, [pingAll])

  useEffect(() => { refresh() }, [refresh])

  async function add(e: React.FormEvent) {
    e.preventDefault()
    const server: FavoriteServer | null = await api?.addServer(name, address)
    if (!server) {
      notify({ type: 'error', message: 'Die Adresse sieht nicht wie ein Server aus, zum Beispiel "play.beispiel.de" oder "1.2.3.4:25565".' })
      return
    }
    setName('')
    setAddress('')
    const list = [...servers, server]
    setServers(list)
    pingAll([server])
  }

  async function remove(id: string) {
    await api?.removeServer(id)
    setServers(prev => prev.filter(s => s.id !== id))
  }

  const infos = servers.map(s => status[s.id]).filter((s): s is ServerStatus => typeof s === 'object' && s.online)
  const players = infos.reduce((n, s) => n + (s.playersOnline ?? 0), 0)

  return (
    <Page>
      <PageHeader
        title="Server"
        description={servers.length === 0 ? 'Merk dir deine Lieblingsserver und tritt mit einem Klick bei.'
          : `${infos.length} von ${servers.length} online, ${players.toLocaleString(locale())} Spieler darauf.`}
        actions={
          <button onClick={refresh} className="crystal-btn-ghost text-[13px] inline-flex items-center gap-1.5">
            <RefreshCw size={14} /> Aktualisieren
          </button>
        }
      />

      {servers.length === 0 && (
        <EmptyState icon={<ServerIcon size={26} />} title="Noch keine Server">
          Füg unten einen Server hinzu, dann siehst du hier Ping und Spieler.
        </EmptyState>
      )}

      <div className="grid gap-3 grid-cols-[repeat(auto-fill,minmax(330px,1fr))]">
        {servers.map(server => (
          <ServerCard key={server.id} server={server} status={status[server.id]} onRemove={() => remove(server.id)}
            onJoin={() => navigate(`/launch?join=${encodeURIComponent(server.address)}`)} />
        ))}

        <form onSubmit={add} className="flex flex-col justify-between gap-3 min-h-[196px] rounded-[18px] p-4 border border-dashed border-crystal-border focus-within:border-crystal-accent/60 transition-colors">
          <p className="text-[15px] font-semibold text-crystal-text">Server hinzufügen</p>
          <div className="space-y-2">
            <input id="server-address" value={address} onChange={e => setAddress(e.target.value)} placeholder="play.beispiel.de" aria-label="Adresse"
              className="crystal-input w-full text-[13px]" required />
            <input id="server-name" value={name} onChange={e => setName(e.target.value)} placeholder="Name (optional)" aria-label="Name"
              className="crystal-input w-full text-[13px]" maxLength={40} />
          </div>
          <button type="submit" className="crystal-btn-primary w-full text-[13px]"><Plus size={14} /> Hinzufügen</button>
        </form>
      </div>
    </Page>
  )
}

/** Four bars like in the game's own server list: the more, the quicker the server answers. */
function PingBars({ ms }: { ms: number }) {
  const bars = ms < 60 ? 4 : ms < 120 ? 3 : ms < 200 ? 2 : 1
  return (
    <span className={`inline-flex items-end gap-[3px] h-3.5 ${pingTone(ms)}`} aria-hidden>
      {[5, 8, 11, 14].map((h, i) => <span key={h} className="w-[4px] rounded-[1.5px] bg-current" style={{ height: h, opacity: i < bars ? 1 : 0.2 }} />)}
    </span>
  )
}

function ServerCard({ server, status, onJoin, onRemove }: {
  server: FavoriteServer
  status: ServerStatus | 'loading' | undefined
  onJoin: () => void
  onRemove: () => void
}) {
  const loading = status === 'loading' || status === undefined
  const info = loading ? null : status as ServerStatus
  const online = !!info?.online, full = online && info?.playersMax ? Math.min(1, (info.playersOnline ?? 0) / info.playersMax) : 0
  return (
    <div className="group relative overflow-hidden min-h-[196px] flex flex-col rounded-[18px] bg-crystal-panel p-4">
      {/* The server's own picture, out of focus, gives every card its colour. */}
      {info?.favicon
        ? <img src={info.favicon} alt="" aria-hidden className="absolute -right-10 -top-14 w-64 h-64 blur-3xl opacity-40 saturate-150 pointer-events-none" />
        : online && <span aria-hidden className="absolute -right-16 -top-20 w-64 h-64 rounded-full blur-3xl bg-crystal-accent/20 pointer-events-none" />}

      <div className="relative flex items-start gap-3">
        <span className={`w-14 h-14 rounded-[14px] shrink-0 overflow-hidden grid place-items-center bg-black/35 ${online ? '' : 'opacity-50 grayscale'}`}>
          {info?.favicon ? <img src={info.favicon} alt="" className="w-full h-full [image-rendering:pixelated]" /> : <ServerIcon size={22} className="text-crystal-text/70" />}
        </span>
        <div className="min-w-0 flex-1 pt-1">
          <p className="text-[18px] leading-tight font-bold text-crystal-text truncate">{server.name}</p>
          <p className="mt-0.5 text-[13px] text-crystal-text/60 truncate select-text">{server.address}</p>
        </div>
        <button onClick={onRemove} title="Entfernen" aria-label={`${server.name} entfernen`}
          className="shrink-0 p-1.5 rounded-lg text-crystal-text/50 opacity-0 group-hover:opacity-100 focus-visible:opacity-100 hover:text-crystal-danger transition-opacity">
          <Trash2 size={14} />
        </button>
      </div>

      <p className="relative mt-3 text-[14px] text-crystal-text/75 line-clamp-2">
        {loading ? 'Wird abgefragt…' : online ? (info?.motd?.replace(/\s*\n\s*/g, ' ') || info?.version || 'Online') : info?.error || 'Gerade nicht erreichbar'}
      </p>

      <div className="relative mt-auto pt-4 flex items-end gap-4">
        <div className="flex-1 min-w-0">
          {online ? <>
            <p className="flex items-center justify-between text-[13px] tabular-nums text-crystal-text/70">
              <span><b className="text-[17px] text-crystal-text">{(info?.playersOnline ?? 0).toLocaleString(locale())}</b> von {(info?.playersMax ?? 0).toLocaleString(locale())}</span>
              <span className="inline-flex items-center gap-1.5" title="Ping"><PingBars ms={info?.pingMs ?? 999} /> {info?.pingMs} ms</span>
            </p>
            <span className="block mt-2 h-1.5 rounded-full bg-white/10 overflow-hidden"><span className="block h-full rounded-full bg-crystal-accent" style={{ width: `${Math.max(full * 100, info?.playersOnline ? 3 : 0)}%` }} /></span>
          </> : !loading && <p className="inline-flex items-center gap-1.5 text-[13px] text-crystal-danger"><WifiOff size={13} /> Offline</p>}
        </div>
        <button onClick={onJoin} className="crystal-btn-primary shrink-0 text-[13px]"><Play size={13} /> Beitreten</button>
      </div>
    </div>
  )
}
