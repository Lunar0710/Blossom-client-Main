import { t } from '@/i18n'
import React, { useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Search, Play, Library, Shirt, Server, Settings, Images, BarChart3, Sparkles, UserRound, Users, Newspaper, SquareTerminal, SlidersHorizontal, type LucideIcon } from 'lucide-react'
import { COSMETICS_BY_SLOT, SLOTS } from '../../data/cosmetics'
import { BUILTIN_CAPES } from '../../data/capes'

const api = (window as any).crystal

interface Hit { key: string; icon: LucideIcon; title: string; where: string; words?: string; go: () => void }

/** Settings by name: [name, tab, more words people type]. */
const SETTINGS: [string, string, string][] = [
  ['Arbeitsspeicher für Minecraft', 'game', 'ram gb speicher'],
  ['RAM automatisch anpassen', 'game', 'arbeitsspeicher'],
  ['Welten vor jedem Start sichern', 'game', 'backup sicherung'],
  ['Weniger Ruckler (ZGC)', 'game', 'lag stutter gc java'],
  ['Eigener Mauszeiger', 'game', 'cursor maus'],
  ['Launcher beim Spielstart minimieren', 'game', 'fenster'],
  ['Performance-Mods automatisch installieren', 'game', 'fps sodium lithium'],
  ['Speicherort für Spieldateien', 'game', 'ordner festplatte'],
  ['Sprache', 'look', 'language english englisch deutsch german'],
  ['Farben', 'look', 'theme design aussehen pink'],
  ['Umziehen', 'import', 'import importieren oneclient lunar dawn feather norisk badlion anderer client'],
  ['Discord-Status', 'links', 'rich presence verbindungen'],
  ['Rang', 'account', 'konto plus'],
  ['Über Blossom', 'about', 'version launcher client'],
]

/** Opens the quick search from a button. */
export const openQuickSearch = () => window.dispatchEvent(new Event('quicksearch'))

/** Strg+K: jump to any page, instance, setting or cosmetic by typing part of its name. */
export function QuickSearch() {
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [query, setQuery] = useState('')
  const [at, setAt] = useState(0)
  const [instances, setInstances] = useState<{ id: string; name: string; version: string }[]>([])
  const list = useRef<HTMLUListElement | null>(null)

  useEffect(() => {
    const show = () => {
      setQuery(''); setAt(0); setOpen(true)
      Promise.resolve(api?.getInstances?.()).then(l => Array.isArray(l) && setInstances(l)).catch(() => {})
    }
    const onKey = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); show() }
    }
    window.addEventListener('keydown', onKey)
    window.addEventListener('quicksearch', show)
    return () => { window.removeEventListener('keydown', onKey); window.removeEventListener('quicksearch', show) }
  }, [])

  const all = useMemo<Hit[]>(() => {
    if (!open) return []
    const page = (title: string, path: string, icon: LucideIcon, words = ''): Hit => ({ key: path, icon, title, where: 'Seite', words, go: () => navigate(path) })
    const slot = Object.fromEntries(SLOTS.map(s => [s.id, s.label]))
    return [
      ...instances.map(i => ({ key: `i-${i.id}`, icon: Play, title: i.name, where: `Instanz, ${i.version}`, words: 'spielen starten', go: () => navigate(`/launch?instance=${encodeURIComponent(i.id)}`) })),
      page('Spielen', '/dashboard', Play, 'start'),
      page('Instanzen und Mods', '/instances', Library, 'modpacks shader texturen'),
      page('Cosmetics', '/cosmetics', Shirt, 'capes hüte pets skins emotes outfit'),
      page('Server', '/servers', Server),
      page('Screenshots', '/screenshots', Images, 'bilder'),
      page('Statistik', '/stats', BarChart3, 'spielzeit'),
      page('Rückblick', '/wrapped', Sparkles),
      page('Freunde', '/friends', Users, 'chat'),
      page('Dein Profil', '/profile', UserRound, 'discord links spielzeit bio'),
      page('Neuigkeiten', '/news', Newspaper, 'updates news'),
      page('Einstellungen', '/settings', Settings),
      { key: 'logs', icon: SquareTerminal, title: 'Logs', where: 'Fenster', words: 'fehler absturz', go: () => api?.openLogsWindow?.() },
      ...SETTINGS.map(([title, tab, words]) => ({ key: `s-${title}`, icon: SlidersHorizontal, title, where: 'Einstellung', words, go: () => navigate(`/settings?tab=${tab}`) })),
      ...Object.values(COSMETICS_BY_SLOT).flat().map(d => ({ key: d.id, icon: Shirt, title: d.name, where: slot[d.slot], go: () => navigate(`/cosmetics?q=${encodeURIComponent(d.name)}`) })),
      ...BUILTIN_CAPES.map(c => ({ key: `c-${c.id}`, icon: Shirt, title: c.name, where: 'Capes', go: () => navigate(`/cosmetics?q=${encodeURIComponent(c.name)}`) })),
    ]
  }, [open, instances, navigate])

  const hits = useMemo(() => {
    const words = query.trim().toLowerCase().split(/\s+/).filter(Boolean)
    if (!words.length) return all.slice(0, instances.length > 4 ? 8 : instances.length + 5)
    // Names that start with the text first, then names that contain it, then the extra words.
    const score = (h: Hit) => {
      const title = t(h.title).toLowerCase(), rest = `${title} ${h.title} ${h.where} ${h.words ?? ''} ${t(h.where)}`.toLowerCase()
      if (!words.every(w => rest.includes(w))) return 9
      return title.startsWith(words[0]) ? 0 : title.includes(words[0]) ? 1 : 2
    }
    return all.map(h => [score(h), h] as const).filter(([s]) => s < 9).sort((a, b) => a[0] - b[0]).slice(0, 9).map(([, h]) => h)
  }, [all, query, instances.length])

  useEffect(() => { list.current?.children[at]?.scrollIntoView({ block: 'nearest' }) }, [at])
  if (!open) return null

  const choose = (h: Hit | undefined) => { if (h) { setOpen(false); h.go() } }
  return (
    <div className="fixed inset-0 z-[70] grid justify-items-center content-start pt-[13vh] bg-black/60" onMouseDown={e => e.target === e.currentTarget && setOpen(false)}>
      <div role="dialog" aria-modal="true" aria-label="Schnellsuche" className="w-[min(560px,calc(100vw-48px))] rounded-[18px] bg-crystal-panel border border-crystal-border overflow-hidden">
        <div className="relative border-b border-crystal-border">
          <Search size={18} className="absolute left-5 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
          <input autoFocus value={query} onChange={e => { setQuery(e.target.value); setAt(0) }} placeholder="Instanz, Einstellung, Cosmetic…" aria-label="Schnellsuche"
            onKeyDown={e => {
              if (e.key === 'Escape') setOpen(false)
              else if (e.key === 'Enter') { e.preventDefault(); choose(hits[at]) }
              else if (e.key === 'ArrowDown' || e.key === 'ArrowUp') { e.preventDefault(); setAt(i => (i + (e.key === 'ArrowDown' ? 1 : hits.length - 1)) % Math.max(1, hits.length)) }
            }}
            className="w-full h-14 pl-[52px] pr-5 bg-transparent text-[16px] text-crystal-text placeholder:text-crystal-muted outline-none" />
        </div>
        <ul ref={list} className="p-2 max-h-[52vh] overflow-y-auto">
          {hits.map((h, i) => (
            <li key={h.key}>
              <button onClick={() => choose(h)} onMouseMove={() => at !== i && setAt(i)} tabIndex={-1}
                className={`w-full flex items-center gap-3.5 h-11 px-3 rounded-[11px] text-left ${i === at ? 'bg-crystal-accent/[0.16]' : ''}`}>
                <h.icon size={17} className={i === at ? 'text-crystal-accent' : 'text-crystal-muted'} />
                <span className="flex-1 min-w-0 truncate text-[15px] text-crystal-text">{h.title}</span>
                <span className="text-[13px] text-crystal-muted shrink-0">{h.where}</span>
              </button>
            </li>
          ))}
          {!hits.length && <li className="px-3 py-4 text-[14px] text-crystal-muted">Nichts mit „{query}“ gefunden.</li>}
        </ul>
      </div>
    </div>
  )
}
