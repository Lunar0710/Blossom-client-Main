import { locale } from '@/i18n'
import React, { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { AppWindow, ScrollText, X } from 'lucide-react'
import { InstanceTile, instanceKind } from './InstanceTile'

export interface RunningGame {
  /** Its own name in the list; an instance can run several times (id, id#2, id#3). */
  key: string
  instanceId: string
  instanceName: string
  version: string
  username: string
  accountUuid: string
  pid: number
  startedAt: number
  maxRamMb: number
  usage: { cpuPercent: number; ramMb: number; windowOpen?: boolean } | null
}

const api = (window as any).crystal

/** The last minutes of each game for the curves, kept across pages. */
const history = new Map<string, { cpu: number[]; ram: number[] }>()
const POINTS = 60

function remember(list: RunningGame[]) {
  for (const key of history.keys()) if (!list.some(g => g.key === key)) history.delete(key)
  for (const g of list) {
    if (!g.usage) continue
    const h = history.get(g.key) ?? { cpu: [], ram: [] }
    h.cpu = [...h.cpu, g.usage.cpuPercent].slice(-POINTS)
    h.ram = [...h.ram, g.usage.ramMb].slice(-POINTS)
    history.set(g.key, h)
  }
}
// One listener for all pages that show games, or every one of them would add the same point again.
api?.on('games:update', (list: RunningGame[]) => remember(list || []))

/** The games the launcher has running, kept up to date from the main process. */
export function useRunningGames(): RunningGame[] {
  const [games, setGames] = useState<RunningGame[]>([])
  useEffect(() => {
    api?.listRunningGames?.().then((list: RunningGame[]) => setGames(list || []))
    return api?.on('games:update', (list: RunningGame[]) => setGames(list || []))
  }, [])
  return games
}

function gb(mb: number): string {
  return (mb / 1024).toLocaleString(locale(), { minimumFractionDigits: 1, maximumFractionDigits: 1 }) + ' GB'
}

function duration(ms: number): string {
  const minutes = Math.floor(ms / 60000)
  if (minutes < 1) return 'gerade gestartet'
  const h = Math.floor(minutes / 60)
  return h > 0 ? `${h} h ${minutes % 60} min` : `${minutes} min`
}

/** One value, big, with its last minutes as a curve behind it. */
function Curve({ label, value, of, points, top, title }: { label: string; value: string; of?: string; points: number[]; top: number; title: string }) {
  const x = (i: number) => 100 - (points.length - 1 - i) * (100 / (POINTS - 1)), y = (v: number) => 31 - 27 * Math.min(1, v / Math.max(top, 1))
  const line = points.map((v, i) => `${i ? 'L' : 'M'}${x(i).toFixed(2)} ${y(v).toFixed(2)}`).join('')
  return (
    <div className="relative h-[86px] overflow-hidden rounded-[13px] bg-white/[0.04] px-3.5 py-2.5" title={title}>
      {points.length > 1 && (
        <svg viewBox="0 0 100 32" preserveAspectRatio="none" aria-hidden="true" className="absolute inset-x-0 bottom-0 h-[52px] w-full text-crystal-accent">
          <path d={`${line}L100 32L${x(0).toFixed(2)} 32Z`} fill="currentColor" opacity="0.16" />
          <path d={line} fill="none" stroke="currentColor" strokeWidth="1.75" vectorEffect="non-scaling-stroke" />
        </svg>
      )}
      <p className="relative text-[13px] text-crystal-muted">{label}</p>
      <p className="relative text-[21px] leading-7 font-bold text-crystal-text tabular">{value}{of && <span className="ml-1.5 text-[13px] font-normal text-crystal-muted">{of}</span>}</p>
    </div>
  )
}

/** The running time moves on once a minute. */
function useMinute() {
  const [, tick] = useState(0)
  useEffect(() => {
    const t = setInterval(() => tick(n => n + 1), 60000)
    return () => clearInterval(t)
  }, [])
}

const isLoading = (g: RunningGame) => g.usage?.windowOpen === false
const copyOf = (g: RunningGame) => g.key.includes('#') ? ` (${g.key.split('#')[1]})` : ''

type TileInstance = { id: string; name: string; icon?: string; loader: string; useCrystalClient: boolean; lite?: boolean }

/**
 * A card per running game: what it is, how long it has run, what it uses, and the way back into it.
 * Hidden while nothing runs.
 */
export function RunningGamesPanel({ games, narrow }: { games: RunningGame[]; narrow?: boolean }) {
  const navigate = useNavigate()
  useMinute()
  const [instances, setInstances] = useState<TileInstance[]>([])
  const some = games.length > 0
  useEffect(() => { if (some) api?.getInstances().then((list: TileInstance[] | null) => setInstances(list || [])) }, [some])

  if (!some) return null
  const totalCpu = games.reduce((sum, g) => sum + (g.usage?.cpuPercent ?? 0), 0)
  const totalRam = games.reduce((sum, g) => sum + (g.usage?.ramMb ?? 0), 0)

  return (
    <section aria-label="Laufende Spiele" className="space-y-3">
      {games.length > 1 && (
        <div className="flex items-baseline justify-between">
          <h2 className="nexora-display text-[19px] text-crystal-text">{`${games.length} Spiele laufen`}</h2>
          <span className="text-[13px] text-crystal-muted tabular">{`Zusammen ${Math.round(totalCpu)} % CPU, ${gb(totalRam)} RAM`}</span>
        </div>
      )}
      {games.map(game => {
        const instance = instances.find(i => i.id === game.instanceId), past = history.get(game.key)
        return (
          <div key={game.key} className={`rounded-[18px] border border-crystal-success/30 bg-crystal-card ${narrow ? 'p-4' : 'p-5'}`}>
            <div className={`flex gap-4 ${narrow ? 'flex-wrap' : ''} items-center`}>
              <InstanceTile instance={instance ?? { id: game.instanceId, name: game.instanceName }} big={!narrow} />
              <div className="min-w-0 flex-1">
                <p className="flex items-center gap-2 text-[13px] font-semibold text-crystal-success">
                  <span className="h-2 w-2 shrink-0 rounded-full bg-crystal-success motion-safe:animate-pulse" aria-hidden="true" />
                  {isLoading(game) ? 'Lädt noch' : 'Läuft gerade'}
                  <span className="font-normal text-crystal-muted tabular">{duration(Date.now() - game.startedAt)}</span>
                </p>
                <p className={`truncate font-bold text-crystal-text ${narrow ? 'text-[17px]' : 'text-[22px] leading-7'}`}>{game.instanceName}{copyOf(game)}</p>
                <p className="truncate text-[13px] text-crystal-muted">{[instance && instanceKind(instance), game.version, game.username].filter(Boolean).join(', ')}</p>
              </div>
              <div className={`flex shrink-0 gap-2 ${narrow ? 'w-full' : ''}`}>
                <button onClick={() => api?.showGame(game.key)} disabled={isLoading(game)} className="crystal-btn-primary flex-1 whitespace-nowrap text-[13px] disabled:opacity-50">
                  <AppWindow size={15} /> Zum Spiel
                </button>
                <button onClick={() => navigate('/logs')} title="Logs ansehen" aria-label="Logs ansehen" className="crystal-btn-ghost bg-white/[0.06] px-3">
                  <ScrollText size={16} />
                </button>
                <button onClick={() => api?.closeGame(game.key)} title="Schließt Minecraft wie das X am Fenster, die Welt wird vorher gespeichert." className="crystal-btn-ghost bg-white/[0.06] text-[13px] text-crystal-text hover:text-crystal-danger">
                  <X size={15} /> Schließen
                </button>
              </div>
            </div>
            <div className="mt-4 grid grid-cols-2 gap-3">
              <Curve label="CPU" value={game.usage ? `${Math.round(game.usage.cpuPercent)} %` : '…'} points={past?.cpu ?? []} top={Math.max(25, ...(past?.cpu ?? []))}
                title="Anteil an der ganzen CPU, wie im Task-Manager" />
              <Curve label="RAM" value={game.usage ? gb(game.usage.ramMb) : '…'} of={game.maxRamMb ? `von ${gb(game.maxRamMb)}` : undefined} points={past?.ram ?? []} top={Math.max(game.maxRamMb, ...(past?.ram ?? []))}
                title="Was der Prozess im Speicher hält, gegen den eingestellten Arbeitsspeicher. Java braucht etwas mehr als den eingestellten Wert, über 100 % ist also normal." />
            </div>
          </div>
        )
      })}
    </section>
  )
}

/** On every page, in the top bar: that something runs, and with a click everything about it. */
export function RunningPill({ style }: { style?: React.CSSProperties }) {
  const games = useRunningGames()
  const [open, setOpen] = useState(false)
  const box = useRef<HTMLDivElement | null>(null)
  useMinute()
  useEffect(() => {
    if (!open) return
    const away = (e: MouseEvent) => { if (!box.current?.contains(e.target as Node)) setOpen(false) }
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') setOpen(false) }
    window.addEventListener('mousedown', away)
    window.addEventListener('keydown', key)
    return () => { window.removeEventListener('mousedown', away); window.removeEventListener('keydown', key) }
  }, [open])
  if (!games.length) return null
  return (
    <div ref={box} style={style} className="relative mr-3">
      <button onClick={() => setOpen(o => !o)} aria-expanded={open}
        className="flex h-10 items-center gap-2.5 rounded-full border border-crystal-success/40 bg-crystal-success/[0.12] px-4 text-[14px] text-crystal-text hover:bg-crystal-success/20">
        <span className="h-2 w-2 shrink-0 rounded-full bg-crystal-success motion-safe:animate-pulse" aria-hidden="true" />
        <span className="max-w-[170px] truncate font-semibold">{games.length > 1 ? `${games.length} Spiele laufen` : games[0].instanceName}</span>
        {games.length === 1 && <span className="whitespace-nowrap text-crystal-muted tabular">{isLoading(games[0]) ? 'Lädt noch' : duration(Date.now() - games[0].startedAt)}</span>}
      </button>
      {open && (
        <div className="absolute right-0 top-12 z-50 max-h-[70vh] w-[400px] overflow-y-auto rounded-[20px] bg-crystal-panel p-2 shadow-2xl" onClick={e => { if ((e.target as HTMLElement).closest('button')) setOpen(false) }}>
          <RunningGamesPanel games={games} narrow />
        </div>
      )}
    </div>
  )
}
