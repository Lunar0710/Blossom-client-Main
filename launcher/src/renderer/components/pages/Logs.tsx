import { locale } from '@/i18n'
import React, { useState, useEffect } from 'react'
import { RefreshCw, FolderOpen, Copy, Trash2, ChevronDown, FileText, Search } from 'lucide-react'
import { Page, PageHeader, EmptyState } from '../ui/Page'
import { notify } from '../../store/notificationStore'
import { RunningGamesPanel, useRunningGames } from '../ui/RunningGamesPanel'

type Source = 'launcher' | 'client' | 'updater' | 'gameLogs' | 'crashes'

interface LogFile {
  name: string
  sizeBytes: number
  modifiedAt: number
}

interface Instance {
  id: string
  name: string
}

const api = (window as any).crystal
const EMPTY = '(noch keine Einträge)'

// Launcher-side categories read one file each; the game-side ones list files
// from the selected instance.
const SOURCES: { id: Source; label: string; perInstance: boolean }[] = [
  { id: 'launcher', label: 'Launcher',     perInstance: false },
  { id: 'client',   label: 'Spielstart',   perInstance: false },
  { id: 'updater',  label: 'Updates',      perInstance: false },
  { id: 'gameLogs', label: 'Spiel-Logs',   perInstance: true },
  { id: 'crashes',  label: 'Abstürze',     perInstance: true },
]

function fmtSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

export function Logs() {
  const [source, setSource] = useState<Source>('launcher')
  const [instances, setInstances] = useState<Instance[]>([])
  const [instanceId, setInstanceId] = useState('')
  const [files, setFiles] = useState<LogFile[]>([])
  const [selected, setSelected] = useState<string | null>(null)
  const [content, setContent] = useState('')

  const current = SOURCES.find(s => s.id === source)!

  useEffect(() => {
    api?.getInstances().then((list: Instance[]) => {
      const all = list || []
      setInstances(all)
      setInstanceId(id => (all.some(i => i.id === id) ? id : all[0]?.id ?? ''))
    })
  }, [])

  useEffect(() => { load() }, [source, instanceId])

  // While a game runs (or loads), its log and resources update by themselves.
  const games = useRunningGames()
  const loadRef = React.useRef(load)
  loadRef.current = load
  useEffect(() => {
    if (!games.length) return
    const timer = setInterval(() => loadRef.current(), 3000)
    return () => clearInterval(timer)
  }, [games.length])

  async function load() {
    setSelected(null)

    if (!current.perInstance) {
      setFiles([])
      const text = await api?.readLauncherLog(source)
      setContent(text || EMPTY)
      return
    }

    if (!instanceId) {
      setFiles([])
      setContent('')
      return
    }

    const list: LogFile[] = source === 'crashes'
      ? await api?.listCrashes(instanceId)
      : await api?.listLogs(instanceId)

    setFiles(list || [])
    setContent('')
  }

  async function openFile(name: string) {
    setSelected(name)
    const text = source === 'crashes'
      ? await api?.readCrash(instanceId, name)
      : await api?.readLog(instanceId, name)
    setContent(text || '')
  }

  async function copyLog() {
    if (!content) return
    await navigator.clipboard.writeText(content)
    notify({ type: 'success', message: 'Log in die Zwischenablage kopiert' })
  }

  async function openFolder() {
    if (current.perInstance) {
      if (!instanceId) return
      await api?.openInstanceLogFolder(instanceId, source === 'crashes' ? 'crash-reports' : 'logs')
    } else {
      await api?.openLogFolder()
    }
  }

  async function clearLog() {
    if (current.perInstance) {
      notify({ type: 'info', message: 'Spiel-Logs und Crash-Reports schreibt Minecraft selbst. Löschen geht nur im Ordner.' })
      return
    }
    await api?.clearLauncherLog(source)
    load()
    notify({ type: 'info', message: `${current.label}-Log geleert` })
  }

  return (
    <Page wide>
      <PageHeader
        title="Logs"
        description="Protokolle des Launchers und deiner Instanzen. Hilfreich, wenn etwas nicht startet."
        actions={
          <>
            <IconButton label="Neu laden" onClick={load}><RefreshCw size={14} strokeWidth={1.75} /></IconButton>
            <IconButton label="Ordner öffnen" onClick={openFolder}><FolderOpen size={14} strokeWidth={1.75} /></IconButton>
            <IconButton label="In Zwischenablage kopieren" onClick={copyLog} disabled={!content}><Copy size={14} strokeWidth={1.75} /></IconButton>
            {!current.perInstance && (
              <IconButton label="Log leeren" onClick={clearLog} danger><Trash2 size={14} strokeWidth={1.75} /></IconButton>
            )}
          </>
        }
      />

      {games.length > 0 && <div className="mb-4"><RunningGamesPanel games={games} /></div>}

      <div className="flex flex-wrap items-end justify-between gap-3 border-b border-crystal-border mb-4">
        <div className="flex gap-5" role="tablist">
          {SOURCES.map(({ id, label }) => (
            <button
              key={id}
              role="tab"
              aria-selected={source === id}
              onClick={() => setSource(id)}
              className={`pb-2.5 -mb-px text-[13px] border-b-2 whitespace-nowrap transition-colors ${
                source === id ? 'border-crystal-accent text-crystal-text font-medium' : 'border-transparent text-crystal-muted hover:text-crystal-text'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        {current.perInstance && instances.length > 0 && (
          <div className="relative mb-2">
            <select
              value={instanceId}
              onChange={e => setInstanceId(e.target.value)}
              aria-label="Instanz"
              className="crystal-input appearance-none pr-8 py-1.5 text-xs"
            >
              {instances.map(i => <option key={i.id} value={i.id}>{i.name}</option>)}
            </select>
            <ChevronDown size={12} className="absolute right-2.5 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
          </div>
        )}
      </div>

      {current.perInstance ? (
        instances.length === 0 ? (
          <EmptyState title="Noch keine Instanz">Logs gibt es, sobald eine Instanz einmal gestartet wurde.</EmptyState>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-[260px_minmax(0,1fr)] gap-4 items-start">
            <div className="crystal-card overflow-hidden max-h-[520px] overflow-y-auto">
              {files.length === 0 ? (
                <p className="px-3 py-6 text-center text-xs text-crystal-muted">
                  {source === 'crashes' ? 'Keine Abstürze. Gut so.' : 'Keine Log-Dateien.'}
                </p>
              ) : (
                <ul className="divide-y divide-crystal-border">
                  {files.map(f => (
                    <li key={f.name}>
                      <button
                        onClick={() => openFile(f.name)}
                        aria-current={selected === f.name}
                        className={`relative w-full text-left px-3 py-2.5 transition-colors ${
                          selected === f.name ? 'bg-crystal-panel' : 'hover:bg-crystal-panel/60'
                        }`}
                      >
                        {selected === f.name && <span className="absolute left-0 top-2 bottom-2 w-[2px] rounded-full bg-crystal-accent" />}
                        <span className={`block text-xs truncate font-mono ${selected === f.name ? 'text-crystal-text' : 'text-crystal-muted'}`}>{f.name}</span>
                        <span className="block text-[11px] text-crystal-muted/80 mt-0.5 tabular">
                          {new Date(f.modifiedAt).toLocaleString(locale(), { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })}, {fmtSize(f.sizeBytes)}
                        </span>
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </div>

            <div className="space-y-3 min-w-0">
              <LogView content={content} placeholder="Wähle links eine Datei aus." />
            </div>
          </div>
        )
      ) : (
        <LogView content={content} placeholder="Sobald der Launcher etwas aufschreibt, steht es hier." />
      )}
    </Page>
  )
}

function IconButton({ label, onClick, disabled, danger, children }: {
  label: string
  onClick: () => void
  disabled?: boolean
  danger?: boolean
  children: React.ReactNode
}) {
  return (
    <button
      onClick={onClick}
      disabled={disabled}
      aria-label={label}
      title={label}
      className={`p-2 rounded-lg border border-crystal-border text-crystal-muted transition-colors disabled:opacity-40 ${
        danger ? 'hover:text-crystal-danger hover:border-crystal-danger/40' : 'hover:text-crystal-text hover:bg-crystal-border/40'
      }`}
    >
      {children}
    </button>
  )
}

type Level = 'error' | 'warn' | 'info'
/** Lines of a stack trace belong to the error above them. */
function levels(lines: string[]): Level[] {
  let last: Level = 'info'
  return lines.map(line => {
    if (/^\s+at |^\s*\.\.\. \d+ more/.test(line)) return last
    last = /\b(ERROR|FATAL|Exception|Caused by)\b/.test(line) || /^\S*(Exception|Error):/.test(line) ? 'error' : /\bWARN\b/.test(line) ? 'warn' : 'info'
    return last
  })
}
const TONE: Record<Level, string> = { error: 'text-crystal-danger bg-crystal-danger/[0.07]', warn: 'text-crystal-warning', info: 'text-crystal-muted' }
/** So a log of a hundred thousand lines doesn't freeze the page; the end is what matters. */
const MOST = 5000

/**
 * Log text is selectable (the app otherwise disables selection). Errors and
 * warnings are counted and can be shown alone, so the one line that matters is
 * found in a long log.
 */
function LogView({ content, placeholder }: { content: string; placeholder: string }) {
  const [only, setOnly] = useState<'all' | 'error' | 'warn'>('all')
  const [query, setQuery] = useState('')
  const lines = React.useMemo(() => content && content !== EMPTY ? content.replace(/\s+$/, '').split(/\r?\n/) : [], [content])
  const level = React.useMemo(() => levels(lines), [lines])
  if (!lines.length) return <EmptyState icon={<FileText />} title="Hier ist noch nichts">{placeholder}</EmptyState>

  // An error counts once, with its first line, not with every line of its trace.
  const count = (l: Level) => level.filter((x, i) => x === l && (level[i - 1] !== l || /^\s*[[<]/.test(lines[i]))).length
  const errors = count('error'), warnings = count('warn'), words = query.trim().toLowerCase()
  const all = lines.map((text, i) => ({ text, i })).filter(l => (only === 'all' || level[l.i] === only) && (!words || l.text.toLowerCase().includes(words)))
  const shown = all.slice(-MOST)
  return (
    <div>
      <div className="flex flex-wrap items-center gap-2 mb-3">
        {([['all', 'Alles', lines.length, ''], ['error', 'Fehler', errors, 'bg-crystal-danger'], ['warn', 'Warnungen', warnings, 'bg-crystal-warning']] as const).map(([id, label, n, dot]) => (
          <button key={id} onClick={() => setOnly(id)} aria-pressed={only === id} disabled={id !== 'all' && !n}
            className={`inline-flex items-center gap-2 rounded-full px-3.5 py-1.5 text-[13px] transition-colors disabled:opacity-45 ${only === id ? 'bg-crystal-text text-crystal-bg font-semibold' : 'bg-crystal-panel text-crystal-text hover:bg-crystal-card'}`}>
            {dot && <span aria-hidden className={`w-2 h-2 rounded-full ${dot}`} />}{label} <span className="tabular opacity-70">{n.toLocaleString(locale())}</span>
          </button>
        ))}
        <div className="relative flex-1 min-w-[180px]">
          <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-crystal-muted" />
          <input value={query} onChange={e => setQuery(e.target.value)} placeholder="Im Log suchen" aria-label="Im Log suchen" className="crystal-input w-full !pl-9 text-[13px]" />
        </div>
      </div>
      <div className="crystal-card overflow-hidden">
        {shown.length ? (
          <pre className="font-mono text-[12px] leading-[1.65] max-h-[calc(100vh-372px)] min-h-[220px] overflow-auto py-3 select-text">
            {all.length > shown.length && <div className="px-4 pb-2 text-crystal-muted">Nur die letzten {MOST.toLocaleString(locale())} Zeilen. Im Ordner liegt das ganze Log.</div>}
            {shown.map(({ text, i }) => (
              <div key={i} className={`flex ${TONE[level[i]]}`}>
                <span aria-hidden className="w-14 shrink-0 pr-3 text-right text-crystal-muted/50 select-none tabular">{i + 1}</span>
                <span translate="no" className="flex-1 min-w-0 pr-4 whitespace-pre-wrap break-all">{text || ' '}</span>
              </div>
            ))}
          </pre>
        ) : <p className="text-center text-[13px] text-crystal-muted py-12">Keine Zeile passt dazu.</p>}
      </div>
    </div>
  )
}
