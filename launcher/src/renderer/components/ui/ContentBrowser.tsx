import React, { useEffect, useRef, useState } from 'react'
import { Check, ChevronDown, Download, ExternalLink, Search, X } from 'lucide-react'
import { notify } from '../../store/notificationStore'

const api = (window as any).crystal

export type Source = 'modrinth' | 'curseforge'
export interface ProjectHit {
  project_id: string
  title: string
  description: string
  icon_url: string | null
  downloads: number
  author?: string
  /** Only CurseForge: the project's page, and whether it is in this instance. */
  url?: string
  installed?: boolean
}
export interface ProjectVersion { id: string; version_number: string; game_versions: string[] }

export function fmtDownloads(n: number) {
  if (n >= 1_000_000) return `${(n / 1_000_000).toLocaleString('de-DE', { maximumFractionDigits: 1 })} Mio.`
  if (n >= 1_000) return `${(n / 1_000).toLocaleString('de-DE', { maximumFractionDigits: 0 })} Tsd.`
  return `${n}`
}

/** One row of choices; the chosen one is filled. */
export function Segments<T extends string>({ items, value, onChange, label }: {
  items: { id: T; label: string; count?: number; mark?: React.ReactNode }[]
  value: T
  onChange: (id: T) => void
  label: string
}) {
  return (
    <div role="group" aria-label={label} className="inline-flex gap-1 p-1 rounded-[13px] bg-crystal-card">
      {items.map(i => (
        <button key={i.id} type="button" onClick={() => onChange(i.id)} aria-pressed={value === i.id}
          className={`h-9 px-3.5 inline-flex items-center gap-2 rounded-[10px] text-[14px] font-medium whitespace-nowrap ${value === i.id ? 'bg-crystal-accent text-on-accent' : 'text-crystal-muted hover:text-crystal-text hover:bg-white/[0.05]'}`}>
          {i.mark}{i.label}{i.count !== undefined && <span className="tabular opacity-70">{i.count}</span>}
        </button>
      ))}
    </div>
  )
}

const NAMES: Record<Source, string> = { modrinth: 'Modrinth', curseforge: 'CurseForge' }
export function SourceMark({ source }: { source: Source }) {
  return <span aria-hidden className={`w-5 h-5 grid place-items-center rounded-[6px] text-[12px] font-bold text-black ${source === 'modrinth' ? 'bg-[#1bd96a]' : 'bg-[#f16436]'}`}>{NAMES[source][0]}</span>
}
export const SOURCES = (['modrinth', 'curseforge'] as const).map(id => ({ id, label: NAMES[id], mark: <SourceMark source={id} /> }))

export function SearchField({ value, onChange, onEnter, placeholder }: { value: string; onChange: (v: string) => void; onEnter?: () => void; placeholder: string }) {
  return (
    <div className="relative flex-1 min-w-[180px]">
      <Search size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-crystal-muted" />
      <input value={value} onChange={e => onChange(e.target.value)} onKeyDown={e => e.key === 'Enter' && onEnter?.()} placeholder={placeholder} aria-label={placeholder}
        className="crystal-input w-full h-11 !pl-10 !pr-10 text-[14px]" />
      {value && <button type="button" onClick={() => onChange('')} aria-label="Suche leeren" className="absolute right-2 top-1/2 -translate-y-1/2 w-7 h-7 grid place-items-center rounded-lg text-crystal-muted hover:text-crystal-text"><X size={15} /></button>}
    </div>
  )
}

export function ProjectIcon({ url, title, size = 56 }: { url: string | null; title: string; size?: number }) {
  const [broken, setBroken] = useState(false)
  const box = { width: size, height: size }
  return url && !broken
    ? <img src={url} alt="" loading="lazy" onError={() => setBroken(true)} style={box} className="rounded-[12px] object-cover shrink-0 bg-black/30" draggable={false} />
    : <span style={box} className="rounded-[12px] bg-crystal-accent/15 text-crystal-accent grid place-items-center text-[20px] font-bold shrink-0">{title.charAt(0).toUpperCase()}</span>
}

export function VersionPicker({ versions, value, onChange, action, hint }: {
  versions: ProjectVersion[] | undefined
  value: string | undefined
  onChange: (id: string) => void
  action?: React.ReactNode
  hint?: string
}) {
  if (!versions?.length) return <p className="px-3.5 pb-3.5 text-[13px] text-crystal-muted">{versions ? 'Keine passende Version für diese Minecraft-Version gefunden.' : 'Lade Versionen…'}</p>
  return (
    <div className="flex flex-wrap items-center gap-2 px-3.5 pb-3.5">
      <div className="relative min-w-0 max-w-full">
        <select value={value ?? ''} onChange={e => onChange(e.target.value)} aria-label="Version" className="crystal-input h-9 w-full appearance-none !py-0 !pr-9 text-[13px] cursor-pointer">
          {versions.map((v, i) => <option key={v.id} value={v.id}>{v.version_number}{i === 0 ? '  (neueste)' : ''}</option>)}
        </select>
        <ChevronDown size={14} className="absolute right-3 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
      </div>
      {action}
      {hint && <span className="text-[12px] text-crystal-muted">{hint}</span>}
    </div>
  )
}

/** Search on Modrinth or CurseForge and install into one instance. */
export function ContentBrowser({ instanceId, version, loader, type, label, source, installed, onInstalled }: {
  instanceId: string
  version: string
  loader: string
  type: 'mod' | 'resourcepack' | 'shader'
  /** "Mods", "Shader": what is looked for. */
  label: string
  source: Source
  /** Modrinth projects that are already in the instance. */
  installed: Set<string>
  onInstalled: () => void
}) {
  const curse = source === 'curseforge', site = NAMES[source]
  const [query, setQuery] = useState('')
  const [hits, setHits] = useState<ProjectHit[] | null>(null)
  const [total, setTotal] = useState(0)
  /** CurseForge's search did not answer: the website still works. */
  const [away, setAway] = useState(false)
  const [more, setMore] = useState(false)
  const [busy, setBusy] = useState<string | null>(null)
  const [open, setOpen] = useState<string | null>(null)
  const [versions, setVersions] = useState<Record<string, ProjectVersion[]>>({})
  const [picked, setPicked] = useState<Record<string, string>>({})
  const [done, setDone] = useState<Set<string>>(new Set())
  const [arrived, setArrived] = useState<{ id: number; name: string }[]>([])
  const asked = useRef(0)

  const load = (offset: number) => curse
    ? api?.searchCurse(instanceId, query, version, loader, type, offset)
    : api?.searchModrinth(query, version, loader, type, offset)

  useEffect(() => {
    const mine = ++asked.current
    setHits(null)
    // A moment after the last letter, so not every one of them asks.
    const timer = setTimeout(async () => {
      const r = await Promise.resolve(load(0)).catch(() => null)
      if (mine !== asked.current) return
      setAway(curse && !r)
      setHits(r?.hits ?? [])
      setTotal(r?.totalHits ?? 0)
    }, query ? 350 : 0)
    return () => clearTimeout(timer)
  }, [query, source, type, instanceId])

  useEffect(() => api?.on?.('curse:arrived', (a: { id: number; name: string; instanceId: string; type: string }) => {
    if (a.instanceId === instanceId && a.type === type) setArrived(list => [...list, a])
  }), [instanceId, type])

  async function loadMore() {
    const mine = asked.current
    setMore(true)
    const r = await Promise.resolve(load(hits?.length ?? 0)).catch(() => null)
    setMore(false)
    if (r && mine === asked.current) setHits(old => [...(old ?? []), ...r.hits.filter((h: ProjectHit) => !old?.some(o => o.project_id === h.project_id))])
  }

  async function showVersions(id: string) {
    if (open === id) return setOpen(null)
    setOpen(id)
    if (versions[id]) return
    const list = curse ? await api?.getCurseVersions(id, version, loader, type) : await api?.getModVersions(id, version, loader, type)
    setVersions(all => ({ ...all, [id]: list || [] }))
  }

  async function install(hit: ProjectHit) {
    const id = hit.project_id
    setBusy(id)
    const r = await Promise.resolve(curse
      ? api?.installFromCurse(instanceId, id, version, loader, type, picked[id])
      : api?.installFromModrinth(instanceId, id, version, loader, type, picked[id])).catch(() => null)
    setBusy(null)
    if (r?.success) {
      notify({ type: 'success', title: hit.title, message: 'Installiert' })
      setDone(d => new Set(d).add(id))
      setOpen(null)
      onInstalled()
    } else if (r?.website) {
      notify({ type: 'info', title: hit.title, message: 'Gibt es nur auf der Website. Lade es dort herunter, dann kannst du es hier installieren.' })
      api?.openCurse(instanceId, type, '', hit.url)
    } else notify({ type: 'error', title: hit.title, message: r?.error || 'Installation fehlgeschlagen' })
  }

  async function take(a: { id: number; name: string }) {
    if (!await api?.takeCurse(a.id)) return notify({ type: 'error', title: a.name, message: 'Die Datei ließ sich nicht kopieren. Läuft das Spiel noch?' })
    setArrived(list => list.filter(x => x.id !== a.id))
    notify({ type: 'success', title: a.name, message: 'Installiert' })
    onInstalled()
  }

  return (
    <div className="space-y-3">
      <SearchField value={query} onChange={setQuery} placeholder={`${label} auf ${site} suchen`} />

      {arrived.map(a => (
        <div key={a.id} className="flex items-center gap-3 rounded-[14px] bg-crystal-accent/[0.12] px-3.5 py-2.5">
          <Download size={18} className="shrink-0 text-crystal-accent" />
          <span className="flex-1 min-w-0 truncate text-[14px] text-crystal-text">{a.name}</span>
          <button onClick={() => take(a)} className="crystal-btn-primary !py-2 text-[13px]">Installieren</button>
        </div>
      ))}

      {!hits && <div className="grid grid-cols-1 xl:grid-cols-2 gap-2" aria-label="Sucht">{[0, 1, 2, 3, 4, 5].map(i => <div key={i} className="h-[92px] rounded-[14px] bg-crystal-card animate-pulse" />)}</div>}

      {hits && away && (
        <div className="flex flex-wrap items-center gap-4 rounded-[14px] bg-crystal-card px-4 py-4">
          <SourceMark source="curseforge" />
          <div className="flex-1 min-w-[220px]">
            <p className="text-[14px] font-semibold text-crystal-text">CurseForge geht im Browser auf</p>
            <p className="mt-0.5 text-[13px] text-crystal-muted">Lade dort etwas herunter. Sobald es fertig ist, kannst du es hier mit einem Klick installieren.</p>
          </div>
          <button onClick={() => api?.openCurse(instanceId, type, query)} className="crystal-btn-primary text-[13px]"><ExternalLink size={15} /> {query.trim() ? `„${query.trim().slice(0, 24)}“ suchen` : 'Öffnen'}</button>
        </div>
      )}

      {hits && !away && hits.length === 0 && <p className="text-center text-[14px] text-crystal-muted py-10">Keine Treffer für Minecraft {version}.</p>}

      {!!hits?.length && (
        <div className="grid grid-cols-1 xl:grid-cols-2 gap-2">
          {hits.map(hit => {
            const id = hit.project_id, have = done.has(id) || !!hit.installed || (!curse && installed.has(id))
            return (
              <div key={id} className="min-w-0 rounded-[14px] bg-crystal-card">
                <div className="flex items-center gap-3.5 p-3.5">
                  <ProjectIcon url={hit.icon_url} title={hit.title} />
                  <div className="flex-1 min-w-0">
                    <p className="text-[15px] font-semibold leading-tight text-crystal-text truncate">{hit.title}</p>
                    <p className="mt-1 text-[13px] leading-snug text-crystal-muted line-clamp-2">{hit.description}</p>
                    <p className="mt-1 text-[12px] text-crystal-muted truncate">{hit.author ? `${hit.author}, ` : ''}{fmtDownloads(hit.downloads)} Downloads</p>
                  </div>
                  {have ? <span className="shrink-0 inline-flex items-center gap-1.5 px-2 text-[13px] text-crystal-text"><Check size={16} className="text-crystal-success" /> Installiert</span> : (
                    <div className="shrink-0 flex rounded-[11px] overflow-hidden bg-crystal-accent/[0.16] text-crystal-accent">
                      <button onClick={() => install(hit)} disabled={busy === id} aria-label={`${hit.title} installieren`} className="h-10 pl-3.5 pr-3 inline-flex items-center gap-2 text-[13px] font-semibold hover:bg-crystal-accent hover:text-on-accent disabled:opacity-60">
                        <Download size={15} /> {busy === id ? 'Lädt…' : 'Installieren'}
                      </button>
                      <button onClick={() => showVersions(id)} aria-expanded={open === id} aria-label="Andere Version wählen" title="Andere Version wählen" className="h-10 px-2 border-l border-black/30 hover:bg-crystal-accent hover:text-on-accent">
                        <ChevronDown size={15} className={open === id ? 'rotate-180' : ''} />
                      </button>
                    </div>
                  )}
                </div>
                {open === id && !have && <VersionPicker versions={versions[id]} value={picked[id] ?? versions[id]?.[0]?.id} onChange={v => setPicked(all => ({ ...all, [id]: v }))} />}
              </div>
            )
          })}
        </div>
      )}

      {!!hits?.length && hits.length < total && (
        <button onClick={loadMore} disabled={more} className="crystal-btn w-full bg-crystal-card text-crystal-text hover:bg-white/[0.07] disabled:opacity-50">
          {more ? 'Lädt…' : `Mehr laden (${hits.length.toLocaleString('de-DE')} von ${total.toLocaleString('de-DE')})`}
        </button>
      )}
    </div>
  )
}
