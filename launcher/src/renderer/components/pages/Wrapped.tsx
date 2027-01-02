import { locale } from '@/i18n'
import React, { useEffect, useMemo, useRef, useState } from 'react'
import { ImageDown, Sparkles } from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { Page, PageHeader, EmptyState } from '../ui/Page'
import { PlayerHead } from '../ui/PlayerHead'
import { BlossomLogo } from '../../theme/logoVariants'

const api = (window as any).crystal

interface Session { start: number; end: number; version: string; instanceName: string; servers: Record<string, number> }

const PERIODS = { week: { label: 'Woche', days: 7 }, month: { label: 'Monat', days: 30 } } as const
type Period = keyof typeof PERIODS

function hours(ms: number): string {
  const h = ms / 3600000
  return h >= 10 ? `${Math.round(h)} h` : h >= 1 ? `${h.toLocaleString(locale(), { minimumFractionDigits: 1, maximumFractionDigits: 1 })} h` : `${Math.round(ms / 60000)} min`
}

function top(map: Map<string, number>): [string, number] | null {
  let best: [string, number] | null = null
  for (const e of map) if (!best || e[1] > best[1]) best = e
  return best
}

/**
 * The week or month in Blossom at a glance: playtime, favourite server and
 * version. One card, saved as a picture to share.
 */
export function Wrapped() {
  const [period, setPeriod] = useState<Period>('week')
  const [sessions, setSessions] = useState<Session[] | null>(null)
  const card = useRef<HTMLDivElement>(null)
  const [profile, setProfile] = useState<string>('')

  useEffect(() => {
    api?.getProfile?.().then((p: { username: string } | null) => setProfile(p?.username ?? ''))
  }, [])
  useEffect(() => {
    setSessions(null)
    api?.statsSessionsSince?.(Date.now() - PERIODS[period].days * 86400000).then((s: Session[]) => setSessions(s || []))
  }, [period])

  const since = Date.now() - PERIODS[period].days * 86400000
  const data = useMemo(() => {
    const list = sessions ?? []
    const playMs = list.reduce((n, s) => n + Math.max(0, s.end - s.start), 0)
    const days = new Set(list.map(s => new Date(s.start).toDateString())).size
    const servers = new Map<string, number>(), versions = new Map<string, number>(), instances = new Map<string, number>()
    const count = PERIODS[period].days, today = new Date().setHours(0, 0, 0, 0)
    const bars = Array.from({ length: count }, (_, i) => { const day = new Date(today); day.setDate(day.getDate() - (count - 1 - i)); return { day, ms: 0 } })
    for (const s of list) {
      const bar = bars.find(b => b.day.toDateString() === new Date(s.start).toDateString())
      if (bar) bar.ms += Math.max(0, s.end - s.start)
      if (s.instanceName) instances.set(s.instanceName, (instances.get(s.instanceName) ?? 0) + (s.end - s.start))
      for (const [name, ms] of Object.entries(s.servers || {})) servers.set(name, (servers.get(name) ?? 0) + ms)
      versions.set(s.version, (versions.get(s.version) ?? 0) + (s.end - s.start))
    }
    return {
      playMs, sessions: list.length, days, server: top(servers), version: top(versions), instance: top(instances), bars,
      longest: Math.max(0, ...list.map(s => s.end - s.start)), best: bars.reduce((a, b) => b.ms > a.ms ? b : a, bars[0]),
    }
  }, [sessions, period])

  async function saveImage() {
    const el = card.current
    if (!el) return
    // The picture is taken from the window, so the whole card has to be in sight: made smaller for a moment if it isn't.
    el.scrollIntoView({ block: 'end' })
    const start = el.getBoundingClientRect(), room = window.innerHeight - 96
    if (start.height > room) { el.style.setProperty('zoom', String(room / start.height)); el.scrollIntoView({ block: 'end' }) }
    await new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done)))
    const box = el.getBoundingClientRect()
    const saving = api?.saveCardImage({ x: box.left, y: box.top, width: box.width, height: box.height }, `Blossom Rückblick ${PERIODS[period].label}`)
    setTimeout(() => el.style.removeProperty('zoom'), 600)
    const r = await saving
    if (r?.message) notify({ type: r.ok ? 'success' : 'error', title: 'Rückblick', message: r.message })
  }

  const empty = sessions !== null && data.sessions === 0
  const range = `${new Date(since).toLocaleDateString(locale(), { day: 'numeric', month: 'short' })} bis heute`

  return (
    <Page>
      <PageHeader
        title="Rückblick"
        description="Deine Woche oder dein Monat mit Blossom, auf einer Karte zum Teilen."
        actions={
          <div className="flex items-center gap-2">
            <div className="flex rounded-full p-0.5 bg-white/[0.04] ring-1 ring-inset ring-white/[0.08]">
              {(Object.keys(PERIODS) as Period[]).map(p => (
                <button key={p} onClick={() => setPeriod(p)}
                  className={`px-3.5 py-1.5 rounded-full text-[12.5px] nexora-ease ${period === p ? 'bg-white/[0.1] text-crystal-text' : 'text-crystal-muted hover:text-crystal-text'}`}>
                  {PERIODS[p].label}
                </button>
              ))}
            </div>
            {!empty && sessions && <button onClick={saveImage} className="crystal-btn-ghost text-[13px]"><ImageDown size={14} /> Als Bild speichern</button>}
          </div>
        }
      />

      {sessions === null && <div className="h-96 rounded-[18px] bg-crystal-card animate-pulse" />}
      {empty && (
        <EmptyState icon={<Sparkles size={22} strokeWidth={1.75} />} title="Noch nichts in diesem Zeitraum">
          Spiel ein paar Runden mit Blossom, dann steht hier dein Rückblick.
        </EmptyState>
      )}

      {sessions !== null && !empty && (
        <div ref={card} className="relative overflow-hidden rounded-[26px] bg-[#16060f] text-white">
          <span aria-hidden className="absolute inset-0" style={{ background: 'radial-gradient(70% 110% at 100% 0%, rgb(var(--c-accent) / 0.75), rgb(var(--c-accent) / 0.12) 55%, transparent 75%)' }} />
          <BlossomLogo size={420} className="absolute -right-24 -top-28 opacity-[0.14] rotate-12" />

          <div className="relative px-8 py-6">
            <div className="flex items-center gap-3">
              {profile && <PlayerHead name={profile} size={44} />}
              <div>
                <p className="text-[16px] font-bold">{profile ? `${profile}s ${PERIODS[period].label}` : `Deine ${PERIODS[period].label}`.replace('Deine Monat', 'Dein Monat')}</p>
                <p className="text-[13px] text-white/60">{range}</p>
              </div>
            </div>

            <p className="nexora-display text-[84px] leading-[0.95] mt-5 tabular">{hours(data.playMs)}</p>
            <p className="text-[17px] text-white/75 mt-2">
              gespielt in {data.sessions} {data.sessions === 1 ? 'Runde' : 'Runden'} an {data.days} {data.days === 1 ? 'Tag' : 'Tagen'}
            </p>

            <div className="mt-5 flex items-end gap-[5px] h-[104px]" role="img" aria-label={`Spielzeit pro Tag, am meisten am ${data.best.day.toLocaleDateString(locale(), { weekday: 'long' })}`}>
              {data.bars.map(b => {
                const top = b === data.best && b.ms > 0
                return (
                  <span key={b.day.getTime()} className="relative flex-1 h-full flex flex-col justify-end" title={`${b.day.toLocaleDateString(locale(), { weekday: 'short', day: 'numeric', month: 'short' })}: ${b.ms ? hours(b.ms) : 'nicht gespielt'}`}>
                    {top && <span className="text-center text-[12px] font-semibold whitespace-nowrap mb-1.5">{hours(b.ms)}</span>}
                    <span className={`w-full rounded-[7px] ${top ? 'bg-white' : b.ms ? 'bg-white/35' : 'bg-white/10'}`} style={{ height: b.ms ? `${Math.max(8, b.ms / data.best.ms * 78)}%` : 5 }} />
                  </span>
                )
              })}
            </div>
            <div className="mt-2 flex gap-[5px] text-[12px] text-white/55">
              {period === 'week' ? data.bars.map(b => <span key={b.day.getTime()} className="flex-1 text-center">{b.day.toLocaleDateString(locale(), { weekday: 'short' })}</span>)
                : <><span className="flex-1">{data.bars[0].day.toLocaleDateString(locale(), { day: 'numeric', month: 'short' })}</span><span>heute</span></>}
            </div>

            <dl className="mt-5 pt-5 border-t border-white/15 grid grid-cols-2 lg:grid-cols-4 gap-x-6 gap-y-5">
              <Stat label="Am liebsten auf" value={data.server?.[0]} sub={data.server && hours(data.server[1])} />
              <Stat label="Meistens mit" value={data.instance?.[0]} sub={data.instance && hours(data.instance[1])} />
              <Stat label="Version" value={data.version?.[0]} sub={data.version && hours(data.version[1])} />
              <Stat label="Längste Runde" value={hours(data.longest)} sub="am Stück" />
            </dl>
            <p className="text-[12px] text-white/45 mt-4">Blossom Client</p>
          </div>
        </div>
      )}
    </Page>
  )
}

function Stat({ label, value, sub }: { label: string; value?: string; sub?: string | null }) {
  return (
    <div className="min-w-0">
      <dt className="text-[13px] text-white/60">{label}</dt>
      <dd className="text-[18px] font-bold truncate" title={value}>{value ?? 'Einzelspieler'}</dd>
      {sub && <dd className="text-[13px] text-white/60">{sub}</dd>}
    </div>
  )
}
