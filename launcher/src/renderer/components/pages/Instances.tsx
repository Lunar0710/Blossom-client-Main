import { locale } from '@/i18n'
import React, { useState, useEffect, useMemo, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Plus, Play, Trash2, Copy, Search, Download, Boxes,
  Upload, FolderOpen, Check, X, ChevronDown, Share2, Package, Image as ImageIcon, Sun, Pencil, MonitorUp, MoreHorizontal, Clock, Gauge, Zap, type LucideIcon,
} from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { meetsRank, type RankId } from '../../data/ranks'
import { ContentBrowser, ProjectIcon, SearchField, Segments, SOURCES, VersionPicker, fmtDownloads, type ProjectHit, type ProjectVersion, type Source } from '../ui/ContentBrowser'
import { ModProfileBar } from '../ui/ModProfileBar'
import { WorldBackupsPanel } from '../ui/WorldBackupsPanel'
import { RustPanel } from '../ui/RustPanel'
import { VulkanPanel } from '../ui/VulkanPanel'
import { AfkPanel } from '../ui/AfkPanel'
import { JvmArgsPanel } from '../ui/JvmArgsPanel'
import { ModUpdatesPanel } from '../ui/ModUpdatesPanel'
import { EmptyState, Switch } from '../ui/Page'
import { BedrockDetail } from '../ui/BedrockDetail'
import { InstanceTile, instanceKind, INSTANCE_ROW, INSTANCE_ON, INSTANCE_OFF } from '../ui/InstanceTile'
import { ShareDialog, CodeField, type Shared } from '../ui/ShareDialog'
import { LiteSwitch, ModeSign } from '../ui/LiteSwitch'
import { VersionTiles, type VersionOption } from '../ui/VersionTiles'
import { InstanceLookDialog } from '../ui/InstanceLookDialog'
import { useRunningGames } from '../ui/RunningGamesPanel'

type ContentType = 'mod' | 'resourcepack' | 'shader'

interface Instance {
  id: string
  name: string
  version: string
  loader: string
  gameDir: string
  useCrystalClient: boolean
  lite?: boolean
  vulkan?: boolean
  imported?: boolean
  icon?: string
  createdAt: number
  jvmArgs?: string[]
}

interface ContentFile {
  fileName: string
  sizeBytes: number
  enabled: boolean
  installedAt: number
  pending?: boolean
}

const api = (window as any).crystal
/** Default for new instances: the newest version Blossom runs on. */
const DEFAULT_VERSION = '1.21.11'


const CONTENT_TABS: { id: ContentType; label: string; upload: string; icon: LucideIcon }[] = [
  { id: 'mod',          label: 'Mods',           upload: '.jar hinzufügen', icon: Package },
  { id: 'resourcepack', label: 'Resource Packs', upload: '.zip hinzufügen', icon: ImageIcon },
  { id: 'shader',       label: 'Shader',         upload: '.zip hinzufügen', icon: Sun },
]

function fmtSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toLocaleString(locale(), { maximumFractionDigits: 0 })} KB`
  return `${(bytes / 1024 / 1024).toLocaleString(locale(), { maximumFractionDigits: 1 })} MB`
}

/** Clean display name for a mod jar: drops ".disabled" and the ".jar"/".zip" suffix. */
function displayName(fileName: string) {
  return fileName.replace(/\.disabled$/, '').replace(/\.(jar|zip)$/i, '')
}

/* ------------------------------------------------------------------------- */

export function Instances() {
  const navigate = useNavigate()
  const runningGames = useRunningGames()
  const [instances, setInstances] = useState<Instance[] | null>(null)
  const [openId, setOpenId] = useState<string | null>(null)
  const [creating, setCreating] = useState(false)
  const [confirmDelete, setConfirmDelete] = useState<string | null>(null)
  const [sharing, setSharing] = useState<Instance | null>(null)
  const [switching, setSwitching] = useState<{ inst: Instance; mode: StartMode } | null>(null)
  // Blossom Lite is a Blossom+ perk (the team has it too).
  const [liteAllowed, setLiteAllowed] = useState(false)
  useEffect(() => { api?.getRank().then((r: RankId) => setLiteAllowed(meetsRank(r, 'crystal_plus'))) }, [])

  function refresh() {
    api?.getInstances().then((list: Instance[]) => setInstances(list || []))
  }

  useEffect(() => { refresh(); api?.getSetting('lastInstance').then((id: string | undefined) => setOpenId(o => o ?? id ?? null)) }, [])

  async function importInstance() {
    const imported = await api?.importInstance(DEFAULT_VERSION)
    if (imported) {
      refresh()
      setOpenId(imported.id)
      setCreating(false)
      notify({ type: 'success', message: `${imported.name} importiert` })
    }
  }

  async function setMode(inst: Instance, mode: StartMode) {
    // Only Lite changes files (mods, picture settings), so only going there or back takes a moment.
    if (mode === 'lite' || inst.lite) return setSwitching({ inst, mode })
    await api?.updateInstance(inst.id, { useCrystalClient: mode !== 'vanilla', lite: false })
    refresh()
  }

  async function duplicateInstance(inst: Instance) {
    notify({ type: 'info', title: 'Instanz wird kopiert', message: 'Das kann ein paar Minuten dauern. Sie steht in der Liste, sobald alles da ist.' })
    let r: { ok: boolean; name?: string; message?: string } | undefined
    try { r = await api?.duplicateInstance(inst.id) } catch { /* reported below */ }
    refresh()
    notify(r?.ok
      ? { type: 'success', title: 'Instanz kopiert', message: `„${r.name}“ ist fertig.` }
      : { type: 'error', title: 'Instanz kopieren', message: r?.message ?? 'Das Kopieren ging nicht. Ist die Festplatte voll?' })
  }

  // Packs the instance as a .mrpack to send to a friend.
  async function exportInstance(inst: Instance) {
    let r: { ok: boolean; message: string } | undefined
    try { r = await api?.exportModpack(inst.id) } catch { r = { ok: false, message: 'Der Export ist fehlgeschlagen.' } }
    if (r?.message) notify({ type: r.ok ? 'success' : 'error', title: 'Instanz teilen', message: r.message })
  }

  async function removeInstance(inst: Instance) {
    const result: { movedTo: string | null } | undefined = await api?.deleteInstance(inst.id)
    setConfirmDelete(null)
    refresh()
    notify({
      type: 'info',
      title: `${inst.name} entfernt`,
      message: inst.imported
        ? 'Der Ordner liegt unverändert an seinem ursprünglichen Ort.'
        : result?.movedTo
          ? 'Der Ordner mit deinen Welten liegt im Papierkorb unter Einstellungen > Speicherort.'
          : 'Die Instanz wurde aus der Liste entfernt.',
    })
  }

  const open = instances?.find(i => i.id === openId) ?? instances?.[0] ?? null

  /** Asked right under the head of the instance. */
  const removeQuestion = (inst: Instance) => confirmDelete === inst.id && (
    <div className="mt-3 px-[18px] py-3.5 rounded-[18px] bg-crystal-danger/[0.09]">
      <p className="text-[14px] text-crystal-text">{`${inst.name} entfernen?`}</p>
      <p className="text-[13px] text-crystal-muted mt-0.5 max-w-[70ch]">
        {inst.loader === 'bedrock'
          ? 'Blossom vergisst nur den Eintrag. Dein Bedrock und deine Welten bleiben, wie sie sind.'
          : inst.imported
          ? 'Blossom vergisst nur den Eintrag. Der Ordner bleibt, wo er ist.'
          : 'Der Ordner kommt in den Papierkorb. Deine Welten werden nicht gelöscht und lassen sich von dort zurückholen.'}
      </p>
      <div className="flex gap-2 mt-2.5">
        <button onClick={() => removeInstance(inst)} className="crystal-btn text-[13px] py-2 bg-crystal-danger text-black hover:brightness-110">Entfernen</button>
        <button onClick={() => setConfirmDelete(null)} className="crystal-btn-ghost text-[13px] py-2">Abbrechen</button>
      </div>
    </div>
  )

  return (
    <div className="h-full flex min-h-0">
      {sharing && <ShareDialog key={sharing.id} instance={sharing} onFile={() => exportInstance(sharing)} onClose={() => setSharing(null)} />}
      {switching && <LiteSwitch instance={switching.inst} mode={switching.mode} onDone={() => { setSwitching(null); refresh() }} />}
      <aside className="w-[262px] shrink-0 flex flex-col gap-[5px] pl-5 pr-3.5 pt-2 pb-5 min-h-0">
        <h1 className="flex justify-between px-1 pb-2 text-[15px] font-semibold text-crystal-text">
          Instanzen<span className="font-normal text-crystal-muted tabular">{instances?.length ?? ''}</span>
        </h1>
        <div className="flex-1 min-h-0 overflow-y-auto space-y-[5px]">
          {instances === null && [0, 1].map(i => <div key={i} className="h-[60px] rounded-[11px] bg-crystal-panel animate-pulse" />)}
          {instances?.map(inst => (
            <div key={inst.id} className="group relative">
            <button onClick={() => { setOpenId(inst.id); setCreating(false); setConfirmDelete(null) }}
              aria-pressed={!creating && inst.id === open?.id}
              className={`${INSTANCE_ROW} pr-12 ${!creating && inst.id === open?.id ? INSTANCE_ON : INSTANCE_OFF}`}>
              <InstanceTile instance={inst} />
              <span className="min-w-0">
                <span className="block truncate text-[14px] font-semibold text-crystal-text">{inst.name}</span>
                <span className="block text-[13px] text-crystal-muted">{inst.version} {instanceKind(inst)}</span>
              </span>
            </button>
            {/* Starts it right from the list. */}
            <button onClick={() => navigate(`/launch?instance=${encodeURIComponent(inst.id)}&autostart=1`)} disabled={runningGames.some(g => g.instanceId === inst.id && (inst.loader === 'bedrock' || g.usage?.windowOpen === false))}
              aria-label={`${inst.name} spielen`} title="Spielen"
              className="absolute right-2.5 top-1/2 -translate-y-1/2 w-8 h-8 grid place-items-center rounded-[10px] text-crystal-muted group-hover:text-crystal-accent hover:bg-crystal-accent hover:!text-on-accent disabled:opacity-30 disabled:pointer-events-none">
              <Play size={16} fill="currentColor" />
            </button>
            </div>
          ))}
        </div>
        <button onClick={() => setCreating(true)} aria-pressed={creating} className={`${LINE} border-crystal-accent/40 text-crystal-accent`}><Plus size={18} /> Neue Instanz</button>
        <button onClick={importInstance} className={`${LINE} border-crystal-border text-crystal-text`}><Download size={18} /> Importieren</button>
      </aside>

      <section className="flex-1 min-w-0 min-h-0 flex flex-col pl-1.5 pr-2">
        {creating ? (
          <div className="overflow-y-auto pr-2 pb-6">
            <CreateInstance
              onDone={created => { setCreating(false); refresh(); if (created) setOpenId(created.id) }}
              onCancel={() => setCreating(false)}
            />
          </div>
        ) : open?.loader === 'bedrock' ? (
          <BedrockDetail key={open.id} instance={open} onRemove={() => setConfirmDelete(open.id)}>{removeQuestion(open)}</BedrockDetail>
        ) : open ? (
          <InstanceDetail
            key={open.id}
            instance={open}
            liteAllowed={liteAllowed}
            onMode={v => setMode(open, v)}
            onLook={async patch => { await api?.updateInstance(open.id, patch); refresh() }}
            onDuplicate={() => duplicateInstance(open)}
            onShare={() => setSharing(open)}
            onRemove={() => setConfirmDelete(open.id)}
          >
            {removeQuestion(open)}
          </InstanceDetail>
        ) : instances && (
          <EmptyState
            icon={<Boxes size={22} strokeWidth={1.75} />}
            title="Noch keine Instanz"
            action={<button onClick={() => setCreating(true)} className="crystal-btn-primary text-[13px]"><Plus size={14} /> Neue Instanz</button>}
          >
            Leg eine leere Instanz an, installiere ein Modpack von Modrinth oder importiere einen vorhandenen Minecraft-Ordner.
          </EmptyState>
        )}
      </section>
    </div>
  )
}

const LINE = 'h-[42px] shrink-0 flex items-center justify-center gap-2 rounded-[11px] border text-[14px] font-medium hover:bg-crystal-panel'
/** Hours and minutes, the way one says them. */
function playtime(ms: number) {
  const min = Math.round(ms / 60000)
  return min < 60 ? `${min} min` : `${Math.round(min / 60).toLocaleString(locale())} h`
}

/** Settings of one kind in one card, a line each; gone when none of them has anything to say. */
function PanelGroup({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="panel-group mb-6">
      <h3 className="px-1.5 pb-2 text-[15px] font-semibold text-crystal-text">{title}</h3>
      <div className="crystal-card overflow-hidden">{children}</div>
    </section>
  )
}

/** What one does with an instance now and then; removing it stands apart. */
function InstanceMenu({ removeHint, onDuplicate, onShortcut, onRemove }: { removeHint: string; onDuplicate: () => void; onShortcut: () => void; onRemove: () => void }) {
  const [open, setOpen] = useState(false)
  const box = useRef<HTMLDivElement | null>(null)
  useEffect(() => {
    if (!open) return
    const away = (e: Event) => { if (e instanceof KeyboardEvent ? e.key === 'Escape' : !box.current?.contains(e.target as Node)) setOpen(false) }
    window.addEventListener('mousedown', away)
    window.addEventListener('keydown', away)
    return () => { window.removeEventListener('mousedown', away); window.removeEventListener('keydown', away) }
  }, [open])
  const entry = (Icon: LucideIcon, label: string, hint: string, go: () => void, danger = false) => (
    <button onClick={() => { setOpen(false); go() }} className={`w-full flex items-center gap-3 px-3 py-2 rounded-[10px] text-left ${danger ? 'text-crystal-danger hover:bg-crystal-danger/10' : 'text-crystal-text hover:bg-white/[0.06]'}`}>
      <Icon size={18} className={danger ? '' : 'text-crystal-accent'} />
      <span className="min-w-0">
        <span className="block text-[14px] font-medium">{label}</span>
        <span className="block text-[12px] text-crystal-muted">{hint}</span>
      </span>
    </button>
  )
  return (
    <div ref={box} className="relative shrink-0">
      <button onClick={() => setOpen(o => !o)} aria-expanded={open} className={ROUND} aria-label="Mehr" title="Kopieren, Verknüpfung, Entfernen"><MoreHorizontal size={18} /></button>
      {open && (
        <div className="absolute right-0 top-[calc(100%+8px)] z-50 w-[270px] p-1.5 rounded-[14px] bg-crystal-card border border-crystal-border">
          {entry(Copy, 'Kopieren', 'Mit Mods, Einstellungen, Packs und Welten', onDuplicate)}
          {entry(MonitorUp, 'Desktop-Verknüpfung', 'Startet direkt vom Desktop', onShortcut)}
          <div className="my-1.5 h-px bg-crystal-border" />
          {entry(Trash2, 'Entfernen', removeHint, onRemove, true)}
        </div>
      )}
    </div>
  )
}

const ROUND = 'w-10 h-10 shrink-0 grid place-items-center rounded-[11px] text-crystal-muted hover:text-crystal-text hover:bg-crystal-card'

/** Two-option segmented control: which way this instance launches. */
export type StartMode = 'nexora' | 'lite' | 'vanilla'

function startMode(inst: { useCrystalClient: boolean; lite?: boolean }): StartMode {
  if (!inst.useCrystalClient) return 'vanilla'
  return inst.lite ? 'lite' : 'nexora'
}

const START_MODES: { v: StartMode; label: string; title: string }[] = [
  { v: 'nexora', label: 'Blossom', title: 'Blossom komplett: alle Module, Cosmetics, Freunde, eigenes Menü' },
  { v: 'lite', label: 'Lite', title: 'Blossom Lite: dieselben Module und Cosmetics, aber Mods und Grafik stehen auf FPS' },
  { v: 'vanilla', label: 'Vanilla', title: 'Nur deine Mods, ohne Blossom' },
]

/** What Blossom Lite changes, for the instance page. */
function LiteInfo() {
  return (
    <div className="crystal-card flex items-center gap-3 px-4 py-3">
      <Zap size={18} strokeWidth={1.75} className="text-crystal-accent shrink-0" />
      <span className="flex-1 min-w-0">
        <span className="block text-[13px] text-crystal-text">Lite ist an</span>
        <span className="block text-xs text-crystal-muted">Performance-Mods sind drin, die Grafik steht ganz auf FPS: 6 Chunks Sicht, kaum Partikel, keine Schatten und Wolken. Module und Cosmetics bleiben. Zurück auf Blossom kommt deine alte Grafik wieder.</span>
      </span>
    </div>
  )
}

function ModeToggle({ value, liteAllowed, onChange }: { value: StartMode; liteAllowed: boolean; onChange: (mode: StartMode) => void }) {
  return (
    <div className="relative grid grid-cols-3 p-[3px] rounded-[12px] bg-crystal-card text-[13px] shrink-0" role="radiogroup" aria-label="Startmodus">
      {/* The chosen field slides over. */}
      <span aria-hidden="true" className="absolute inset-y-[3px] left-[3px] w-[calc((100%-6px)/3)] rounded-[9px] bg-crystal-accent transition-transform duration-300 ease-out"
        style={{ transform: `translateX(${START_MODES.findIndex(m => m.v === value) * 100}%)` }} />
      {START_MODES.map(opt => {
        const locked = opt.v === 'lite' && !liteAllowed
        return (
          <button
            key={opt.label}
            title={locked ? 'Blossom Lite gibt es mit Blossom+' : opt.title}
            role="radio"
            aria-checked={value === opt.v}
            aria-disabled={locked}
            onClick={() => !locked && value !== opt.v && onChange(opt.v)}
            className={`relative inline-flex items-center justify-center gap-1.5 px-3 max-[1180px]:px-1.5 h-[30px] rounded-[9px] font-medium transition-colors duration-200 ${
              value === opt.v ? 'text-on-accent'
                : locked ? 'text-crystal-muted/50 cursor-not-allowed'
                : 'text-crystal-muted hover:text-crystal-text'
            }`}
          >
            <span className="contents max-[1180px]:hidden"><ModeSign mode={opt.v} /></span>{opt.label}{locked && <sup className="ml-0.5 text-crystal-accent">+</sup>}
          </button>
        )
      })}
    </div>
  )
}

/* ------------------------------------------------------------------------- */

/** A large choice in the dialog, and the chosen one. */
const CHOICE = 'bg-crystal-card hover:bg-white/[0.07]', CHOSEN = 'bg-crystal-accent/[0.16] ring-2 ring-inset ring-crystal-accent'

function CreateInstance({ onDone, onCancel }: { onDone: (created: Instance | null) => void; onCancel: () => void }) {
  const [mode, setMode] = useState<'empty' | 'modpack' | 'code'>('empty')
  const [shared, setShared] = useState<{ code: string; share: Shared } | null>(null)
  const [got, setGot] = useState<{ done: number; total: number } | null>(null)
  const [name, setName] = useState('')
  const [useCrystal, setUseCrystal] = useState(true)
  const [versionOptions, setVersionOptions] = useState<VersionOption[]>([])
  const [gameVersion, setGameVersion] = useState(DEFAULT_VERSION)
  const currentOption = versionOptions.find(v => v.id === gameVersion)
  // Blossom needs its own build for the version; Fabric-less versions start plain vanilla.
  const crystalAvailable = currentOption ? currentOption.crystal : gameVersion === DEFAULT_VERSION
  /** Rust and Bedrock bring their own version: nothing to choose, no mods. */
  const [own, setOwn] = useState<'rust' | 'bedrock' | null>(null)
  const loader = own ? own : currentOption && !currentOption.fabric ? 'vanilla' : 'fabric'

  useEffect(() => {
    api?.getVersionOptions?.().then((list: VersionOption[]) => { if (list?.length) setVersionOptions(list) })
  }, [])
  useEffect(() => { if (!crystalAvailable) setUseCrystal(false) }, [crystalAvailable])
  const [query, setQuery] = useState('')
  const [packs, setPacks] = useState<ProjectHit[]>([])
  const [loading, setLoading] = useState(false)
  const [selected, setSelected] = useState<ProjectHit | null>(null)
  const [working, setWorking] = useState(false)
  const [withPerfPack, setWithPerfPack] = useState(true)
  const [packVersions, setPackVersions] = useState<ProjectVersion[] | undefined>()
  const [packVersionId, setPackVersionId] = useState<string | undefined>()
  const selectedIdRef = useRef<string | null>(null)

  useEffect(() => { if (mode === 'modpack' && packs.length === 0) searchPacks('') }, [mode])

  async function selectPack(hit: ProjectHit) {
    setSelected(hit)
    selectedIdRef.current = hit.project_id
    if (!name.trim()) setName(hit.title)
    setPackVersions(undefined)
    setPackVersionId(undefined)
    const list: ProjectVersion[] = (await api?.getModpackVersions(hit.project_id, gameVersion)) || []
    // Ignore a late answer for a pack the user has already clicked away from.
    if (selectedIdRef.current !== hit.project_id) return
    setPackVersions(list)
    setPackVersionId(list[0]?.id)
  }

  async function searchPacks(q: string) {
    setLoading(true)
    const hits = await api?.searchModpacks(q, gameVersion)
    setPacks(hits || [])
    setLoading(false)
  }

  async function createBase(): Promise<Instance | null> {
    const version = own === 'bedrock' ? (await api?.bedrockInfo())?.version ?? '' : own ? DEFAULT_VERSION : gameVersion
    const created = await api?.createInstance({ name: name.trim(), version, loader, gameDir: '', useCrystalClient: !own && useCrystal && crystalAvailable })
    if (!created) notify({ type: 'error', message: 'Instanz konnte nicht angelegt werden.' })
    return created ?? null
  }

  async function createFromCode(from: { code: string }) {
    const off = api?.on('share:progress', setGot)
    const r = await Promise.resolve(api?.installShare(from.code, name)).catch(() => null)
    off?.()
    setGot(null)
    if (!r?.ok) return notify({ type: 'error', title: 'Instanz vom Code', message: r?.message ?? 'Die Instanz ließ sich nicht anlegen.' })
    if (r.missing.length) notify({ type: 'warning', title: r.instance.name, message: `Diese Dateien kamen nicht an: ${r.missing.slice(0, 5).join(', ')}${r.missing.length > 5 ? ` und ${r.missing.length - 5} mehr` : ''}` })
    else notify({ type: 'success', message: `${r.instance.name} ist fertig` })
    onDone(r.instance)
  }

  async function create() {
    if (!name.trim()) return
    setWorking(true)
    if (mode === 'code') {
      if (shared) await createFromCode(shared)
      return setWorking(false)
    }
    const created = await createBase()
    if (created && mode === 'modpack' && selected) {
      const result = await api?.installModpack(created.id, selected.project_id, packVersionId)
      if (result?.success) packDone(result)
      else notify({ type: 'error', title: selected.title, message: result?.error || 'Modpack-Installation fehlgeschlagen' })
    } else if (created) {
      notify({ type: 'success', message: `${created.name} angelegt` })
    }
    if (created && withPerfPack && mode === 'empty' && loader === 'fabric') await installPack(created)
    setWorking(false)
    onDone(created)
  }

  async function installPack(created: Instance) {
    const result = await api?.installPerformancePack(created.id)
    if (!result) return
    if (result.failed.length) notify({ type: 'warning', title: 'Performance-Paket', message: `Nicht installiert: ${result.failed.map((f: { title: string }) => f.title).join(', ')}` })
    else if (result.installed.length) notify({ type: 'success', title: 'Performance-Paket', message: `${result.installed.length} Mods installiert` })
  }

  function packDone(result: { name: string; filesInstalled: number; missing?: string[] }) {
    const { missing = [] } = result
    if (missing.length) notify({ type: 'warning', title: result.name, message: `${result.filesInstalled} Dateien installiert. Nicht geladen: ${missing.slice(0, 5).join(', ')}${missing.length > 5 ? ` und ${missing.length - 5} mehr` : ''}` })
    else notify({ type: 'success', title: result.name, message: `${result.filesInstalled} Dateien installiert` })
  }

  /** The pack brings its own name and Minecraft version, so nothing has to be filled in first. */
  async function createFromFile() {
    setWorking(true)
    const result = await Promise.resolve(api?.pickAndInstallModpackFile({
      name: name.trim(), version: gameVersion, loader, gameDir: '', useCrystalClient: useCrystal,
    })).catch(() => ({ success: false }))
    setWorking(false)
    if (!result) return
    if (result.success) packDone(result)
    else notify({ type: 'error', title: '.mrpack-Datei', message: result.error || 'Import fehlgeschlagen' })
    if (result.instance) onDone(result.instance)
  }

  const canCreate = !!name.trim() && !working && (mode === 'empty' || (mode === 'code' ? !!shared : !!selected))

  return (
    <div className="crystal-card mb-6">
      <div className="flex items-center justify-between px-5 pt-4">
        <h2 className="text-[20px] font-bold text-crystal-text">Neue Instanz</h2>
        <button onClick={onCancel} disabled={working} aria-label="Abbrechen" className="w-9 h-9 grid place-items-center rounded-[10px] text-crystal-muted hover:text-crystal-text hover:bg-crystal-card disabled:opacity-50">
          <X size={18} />
        </button>
      </div>

      <div className="px-5 pt-3 pb-5 space-y-5">
        <div className="grid grid-cols-3 gap-2" role="radiogroup" aria-label="Edition">
          {([
            [null, 'Minecraft Java', '1.8.9 bis 26.4.1, mit Modulen, Mods und Cosmetics.'],
            ['rust', 'Blossom Rust', 'Minecraft ohne Java, neu geschrieben. Für Server von 1.20.2 bis 26.4.1. Test, noch ohne Mods. Lädt beim ersten Start etwa 1 GB.'],
            ['bedrock', 'Minecraft Bedrock', 'Dein Bedrock aus dem Microsoft Store, mit freien FPS und Server-Beitritt.'],
          ] as const).map(([id, title, hint]) => (
            <button key={title} role="radio" aria-checked={own === id} onClick={() => { setOwn(id); if (id) { setMode('empty'); setUseCrystal(false) } else setUseCrystal(crystalAvailable) }}
              className={`${id === 'rust' ? 'gold' : ''} flex flex-col text-left px-4 py-3.5 rounded-[14px] ${own === id ? CHOSEN : CHOICE}`}>
              <span className={`block text-[15px] font-semibold ${id === 'rust' ? 'text-crystal-accent' : 'text-crystal-text'}`}>{title}</span>
              <span className="block text-[13px] leading-snug text-crystal-muted mt-1">{hint}</span>
            </button>
          ))}
        </div>

        {!own && <Segments label="Art der Instanz" value={mode} onChange={id => { setMode(id); setOwn(null); setShared(null) }}
          items={[{ id: 'empty', label: 'Leer' }, { id: 'modpack', label: 'Modpack' }, { id: 'code', label: 'Code' }]} />}

        {mode === 'code' && <CodeField onFound={found => { setShared(found); if (found) setName(found.share.name) }} />}

        {(mode !== 'code' || shared) && <div className="space-y-1.5">
          <label htmlFor="instance-name" className="crystal-label">Name</label>
          <input
            id="instance-name"
            autoFocus={mode !== 'code'}
            value={name}
            onChange={e => setName(e.target.value)}
            onKeyDown={e => e.key === 'Enter' && canCreate && create()}
            className="crystal-input w-full h-11 text-[14px]"
          />
        </div>}

        {!own && mode !== 'code' && <div className="space-y-1.5">
          <span className="crystal-label">Minecraft-Version</span>
          <VersionTiles versions={versionOptions.length ? versionOptions : [{ id: DEFAULT_VERSION, fabric: true, crystal: true }]} value={gameVersion}
            onChange={id => { setGameVersion(id); setPacks([]); setSelected(null); if (!crystalAvailable && versionOptions.find(v => v.id === id)?.crystal) setUseCrystal(true) }} />
          {!crystalAvailable && (
            <p className="text-xs text-crystal-muted">
              Blossom gibt es für {gameVersion} noch nicht, die Module kommen Version für Version dazu.
              {loader === 'vanilla' ? ' Für diese Version gibt es auch kein Fabric, sie startet als reines Vanilla.' : ' Mods über Fabric gehen schon.'}
            </p>
          )}
        </div>}

        {!own && mode !== 'code' && <div className="space-y-1.5">
          <span className="crystal-label">Starten als</span>
          <div className="grid grid-cols-2 gap-2">
            {[
              { v: true, title: 'Blossom Client', hint: 'Mit HUD, Modulen und Cosmetics.' },
              { v: false, title: 'Vanilla mit Mods', hint: 'Nur die Mods, die du selbst installierst.' },
            ].map(opt => (
              <button
                key={opt.title}
                onClick={() => setUseCrystal(opt.v)}
                disabled={opt.v && !crystalAvailable}
                aria-pressed={useCrystal === opt.v}
                className={`text-left px-4 py-3 rounded-[14px] disabled:opacity-50 ${
                  useCrystal === opt.v ? CHOSEN : CHOICE
                }`}
              >
                <span className="block text-[15px] font-semibold text-crystal-text">{opt.title}</span>
                <span className="block text-[13px] text-crystal-muted mt-0.5">{opt.hint}</span>
              </button>
            ))}
          </div>
        </div>}

        {mode === 'empty' && loader === 'fabric' && (
          <label className="flex items-start gap-2.5 cursor-pointer">
            <input type="checkbox" checked={withPerfPack} onChange={e => setWithPerfPack(e.target.checked)} className="mt-0.5 accent-crystal-accent" />
            <span>
              <span className="block text-[14px] text-crystal-text">Performance-Paket mitinstallieren</span>
              <span className="block text-[13px] text-crystal-muted">Sodium, Lithium, FerriteCore, EntityCulling und ImmediatelyFast. Deutlich mehr FPS, gerade auf schwächeren PCs.</span>
            </span>
          </label>
        )}

        {mode === 'modpack' && (
          <div className="space-y-2">
            <div className="flex gap-2">
              <SearchField value={query} onChange={setQuery} onEnter={() => searchPacks(query)} placeholder="Modpacks auf Modrinth suchen" />
              <button
                onClick={createFromFile}
                disabled={working}
                title=".mrpack-Datei von der Festplatte importieren. Name und Version kommen aus der Datei."
                className="crystal-btn bg-crystal-card text-crystal-text hover:bg-white/[0.07] text-[13px] disabled:opacity-50"
              >
                <Upload size={15} /> .mrpack-Datei
              </button>
            </div>

            <div className="max-h-72 overflow-y-auto grid gap-1.5 pr-1">
              {loading && <p className="px-3 py-6 text-xs text-crystal-muted text-center">Suche…</p>}
              {!loading && packs.length === 0 && <p className="px-3 py-6 text-xs text-crystal-muted text-center">Keine Modpacks für {gameVersion} gefunden.</p>}
              {!loading && packs.map(hit => (
                <button
                  key={hit.project_id}
                  onClick={() => selectPack(hit)}
                  aria-pressed={selected?.project_id === hit.project_id}
                  className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-[12px] text-left ${
                    selected?.project_id === hit.project_id ? 'bg-crystal-accent/[0.16]' : 'bg-crystal-card hover:bg-white/[0.07]'
                  }`}
                >
                  <ProjectIcon url={hit.icon_url} title={hit.title} size={40} />
                  <span className="flex-1 min-w-0">
                    <span className="block text-[13px] text-crystal-text truncate">{hit.title}</span>
                    <span className="block text-xs text-crystal-muted tabular">{fmtDownloads(hit.downloads)} Downloads</span>
                  </span>
                  {selected?.project_id === hit.project_id && <Check size={14} className="text-crystal-accent shrink-0" />}
                </button>
              ))}
            </div>

            {selected && (
              <div className="rounded-[12px] bg-crystal-card pt-3">
                <p className="px-3.5 pb-2 text-[13px] text-crystal-muted">
                  Version von <span className="text-crystal-text">{selected.title}</span>
                </p>
                <VersionPicker versions={packVersions} value={packVersionId} onChange={setPackVersionId} />
              </div>
            )}
          </div>
        )}
      </div>

      <div className="flex justify-end gap-2 px-5 pb-5">
        <button onClick={onCancel} disabled={working} className="crystal-btn-ghost text-[14px] disabled:opacity-50">Abbrechen</button>
        <button onClick={create} disabled={!canCreate} className="crystal-btn-primary text-[14px] disabled:opacity-50">
          {working ? got ? `${got.done} von ${got.total} Dateien` : (withPerfPack && mode === 'empty' ? 'Lädt Mods…' : 'Wird angelegt…') : mode === 'modpack' ? 'Anlegen und installieren' : 'Anlegen'}
        </button>
      </div>
    </div>
  )
}

/* ------------------------------------------------------------------------- */

function InstanceDetail({ instance, liteAllowed, onMode, onLook, onDuplicate, onShare, onRemove, children }: {
  instance: Instance
  onLook: (patch: { name: string; icon: string }) => void
  liteAllowed: boolean
  onMode: (mode: StartMode) => void
  onDuplicate: () => void
  onShare: () => void
  onRemove: () => void
  /** The question before removing, right under the head. */
  children?: React.ReactNode
}) {
  const navigate = useNavigate()
  const games = useRunningGames().filter(g => g.instanceId === instance.id), running = games.length > 0
  const loading = games.some(g => g.usage?.windowOpen === false)
  const [page, setPage] = useState<'overview' | ContentType>('overview')
  const tab: ContentType = page === 'overview' ? 'mod' : page
  const [counts, setCounts] = useState<Partial<Record<ContentType, { all: number; on: number }>>>({})
  const [view, setView] = useState<'installed' | Source>('installed')
  const [files, setFiles] = useState<ContentFile[] | null>(null)
  const [identified, setIdentified] = useState<Record<string, { projectId: string; versionId: string }>>({})
  /** Name, authors and icon from each mod's own jar (main/minecraft/ModMeta.ts). */
  const [meta, setMeta] = useState<Record<string, { name: string; authors: string[]; icon: string | null }>>({})
  const [filter, setFilter] = useState('')
  const [confirmRemove, setConfirmRemove] = useState<string | null>(null)
  const [lookOpen, setLookOpen] = useState(false)
  const [played, setPlayed] = useState<{ ms: number; last: number } | null>(null)
  useEffect(() => {
    const load = () => api?.statsSessionsSince?.(0).then((all: { instanceId: string; start: number; end: number }[]) => {
      const own = (all ?? []).filter(s => s.instanceId === instance.id)
      setPlayed({ ms: own.reduce((sum, s) => sum + s.end - s.start, 0), last: Math.max(0, ...own.map(s => s.end)) })
    })
    load()
    // The game that is running counts along.
    const timer = setInterval(load, 30000)
    return () => clearInterval(timer)
  }, [instance.id])

  const [versionsFor, setVersionsFor] = useState<string | null>(null)
  const [versions, setVersions] = useState<Record<string, ProjectVersion[]>>({})
  const [pickedVersion, setPickedVersion] = useState<Record<string, string>>({})
  const [switching, setSwitching] = useState<string | null>(null)

  const tabDef = CONTENT_TABS.find(t => t.id === tab)!
  const GAME_VERSION = instance.version
  const LOADER = instance.loader === 'vanilla' ? 'fabric' : instance.loader

  function refreshFiles() {
    for (const { id } of CONTENT_TABS) {
      api?.listContent(instance.id, id).then((list: ContentFile[]) =>
        setCounts(c => ({ ...c, [id]: { all: list?.length ?? 0, on: (list ?? []).filter(f => f.enabled).length } })))
    }
    api?.listContent(instance.id, tab).then((list: ContentFile[]) => setFiles(list || []))
    // One bulk request for the whole folder, used for both the version switcher
    // and the "already installed" state in search results.
    api?.identifyModFolder(instance.id, tab).then((map: typeof identified) => setIdentified(map || {}))
    if (tab === 'mod') api?.getModMeta(instance.id).then((m: typeof meta) => setMeta(m || {}))
  }

  useEffect(() => {
    setFiles(null)
    setFilter('')
    setVersionsFor(null)
    refreshFiles()
  }, [tab])

  const installedProjects = useMemo(() => new Set(Object.values(identified).map(i => i.projectId)), [identified])

  const visibleFiles = useMemo(() => {
    const q = filter.trim().toLowerCase()
    const list = files ?? []
    return q ? list.filter(f => f.fileName.toLowerCase().includes(q) || (meta[f.fileName]?.name ?? '').toLowerCase().includes(q)) : list
  }, [files, filter, meta])

  async function loadVersions(key: string, projectId: string, current?: string) {
    if (versionsFor === key) return setVersionsFor(null)
    setVersionsFor(key)
    if (!versions[projectId]) {
      const list = await api?.getModVersions(projectId, GAME_VERSION, LOADER, tab)
      setVersions(prev => ({ ...prev, [projectId]: list || [] }))
    }
    if (current) setPickedVersion(prev => ({ ...prev, [key]: prev[key] ?? current }))
  }

  async function switchVersion(fileName: string) {
    const versionId = pickedVersion[fileName]
    if (!versionId) return
    setSwitching(fileName)
    const result = await api?.switchModVersion(instance.id, tab, fileName, versionId)
    setSwitching(null)
    if (result?.success) {
      notify({ type: 'success', message: `Gewechselt auf ${displayName(result.fileName)}` })
      setVersionsFor(null)
      refreshFiles()
    } else {
      notify({ type: 'error', message: result?.error || 'Wechsel fehlgeschlagen' })
    }
  }

  async function uploadFile() {
    const added = await api?.installContentFile(instance.id, tab)
    if (added) {
      notify({ type: 'success', message: `${displayName(added.fileName)} hinzugefügt` })
      refreshFiles()
    }
  }

  async function toggleFile(fileName: string) {
    await api?.toggleContent(instance.id, tab, fileName)
    refreshFiles()
  }

  async function makeShortcut() {
    const r: { ok: boolean; message: string } | undefined = await api?.createInstanceShortcut(instance.id)
    if (r?.message) notify({ type: r.ok ? 'success' : 'error', title: 'Verknüpfung', message: r.message })
  }

  async function removeFile(fileName: string) {
    await api?.removeContent(instance.id, tab, fileName)
    setConfirmRemove(null)
    refreshFiles()
  }

  return (
    <>
      <header className={`relative z-20 shrink-0 flex items-center gap-2 px-[18px] py-4 rounded-[18px] bg-crystal-panel ${instance.loader === 'rust' ? 'gold gold-rim' : ''}`}>
        <button onClick={() => setLookOpen(true)} aria-label="Name und Bild ändern" title="Name und Bild ändern" className="group relative rounded-[18px]">
          <InstanceTile instance={instance} big />
          <span className="absolute inset-0 grid place-items-center rounded-[18px] bg-black/50 text-white opacity-0 group-hover:opacity-100 group-focus-visible:opacity-100"><Pencil size={22} /></span>
        </button>
        <div className="flex-1 min-w-0 ml-3">
          <div className="flex items-center gap-1.5">
            <h2 className="min-w-0 text-[26px] leading-tight font-bold text-crystal-text truncate">{instance.name}</h2>
            <button onClick={() => setLookOpen(true)} aria-label="Umbenennen" title="Name und Bild ändern" className="shrink-0 p-1.5 rounded-lg text-crystal-muted hover:text-crystal-text hover:bg-crystal-card"><Pencil size={15} /></button>
          </div>
          <div className="flex items-center gap-2 mt-2">
            <span className="max-[1340px]:hidden px-2.5 py-1 rounded-lg bg-crystal-card text-[13px] text-crystal-muted whitespace-nowrap">{instance.loader === 'rust' ? 'Server' : 'Version'} <b className="font-semibold text-crystal-text">{instance.loader === 'rust' ? '1.20.2 bis 26.4.1' : instance.version}</b></span>
            {instance.imported && <span className="max-[1340px]:hidden px-2.5 py-1 rounded-lg bg-crystal-card text-[13px] text-crystal-muted">importiert</span>}
            {instance.loader !== 'rust' && <ModeToggle value={startMode(instance)} liteAllowed={liteAllowed} onChange={onMode} />}
          </div>
        </div>
        <button onClick={() => api?.openContentFolder(instance.id, tab)} className={ROUND} aria-label="Ordner öffnen" title="Ordner öffnen"><FolderOpen size={18} /></button>
        <button onClick={onShare} className={ROUND} aria-label="Teilen" title="Mit einem Code an einen Freund geben"><Share2 size={18} /></button>
        <InstanceMenu removeHint={instance.imported ? 'Der Ordner bleibt, wo er ist' : 'Kommt in den Papierkorb'} onDuplicate={onDuplicate} onShortcut={makeShortcut} onRemove={onRemove} />
        <button onClick={() => navigate(`/launch?instance=${encodeURIComponent(instance.id)}&autostart=1`)} disabled={loading} title={running ? 'Läuft schon, startet noch eins daneben' : undefined}
          className="play-btn play-btn-small w-[134px] max-[1180px]:w-[112px] h-11 shrink-0 ml-1 text-[21px] font-bold">{loading ? 'Lädt …' : running ? 'Noch mal' : 'Spielen'}</button>
      </header>
      {lookOpen && <InstanceLookDialog instance={instance} onClose={() => setLookOpen(false)} onSave={patch => { onLook(patch); setLookOpen(false) }} />}
      {children}

      <div className="shrink-0 flex gap-1 py-3.5" role="tablist">
        {[{ id: 'overview' as const, label: 'Übersicht' }, ...CONTENT_TABS].map(t => (
          <button key={t.id} role="tab" aria-selected={page === t.id} onClick={() => { setPage(t.id); setView('installed') }}
            className={`px-4 py-2 rounded-[10px] text-[14px] font-medium ${page === t.id ? 'bg-crystal-card text-crystal-text' : 'text-crystal-muted hover:text-crystal-text'}`}>
            {t.label}{t.id !== 'overview' && <span className="ml-[7px] text-crystal-accent tabular">{counts[t.id]?.all ?? ''}</span>}
          </button>
        ))}
      </div>

      <div className="flex-1 min-h-0 overflow-y-auto pr-2 pb-8">
      {page === 'overview' ? <>
      {/* What is inside: each one opens its list, the plus goes looking for more. */}
      <div className="grid grid-cols-4 gap-2 mb-6">
        {CONTENT_TABS.map(({ id, label, icon: Icon }) => {
          const n = counts[id]
          return (
            <div key={id} className="group relative rounded-[14px] bg-crystal-card">
              <button onClick={() => { setPage(id); setView('installed') }} className="w-full min-w-0 px-4 py-3.5 rounded-[14px] text-left hover:bg-white/[0.03]">
                <span className="flex items-center gap-2.5 text-[26px] leading-none font-bold text-crystal-text tabular"><Icon size={18} className="text-crystal-accent" />{n?.all ?? '–'}</span>
                <span className="block mt-2.5 text-[14px] text-crystal-text truncate">{label}</span>
                <span className="block text-[12px] text-crystal-muted truncate">{!n?.all ? 'noch keine' : id === 'mod' ? `${n.on} davon an` : 'installiert'}</span>
              </button>
              <button onClick={() => { setPage(id); setView('modrinth') }} aria-label={`${label} hinzufügen`} title={`${label} suchen`}
                className="absolute right-2.5 top-2.5 w-8 h-8 grid place-items-center rounded-[9px] bg-crystal-accent/15 text-crystal-accent hover:bg-crystal-accent hover:text-on-accent"><Plus size={17} /></button>
            </div>
          )
        })}
        <div className="min-w-0 px-4 py-3.5 rounded-[14px] bg-crystal-card">
          <span className="flex items-center gap-2.5 text-[26px] leading-none font-bold text-crystal-text tabular whitespace-nowrap"><Clock size={18} className="shrink-0 text-crystal-accent" />{played ? playtime(played.ms) : '–'}</span>
          <span className="block mt-2.5 text-[14px] text-crystal-text">Spielzeit</span>
          <span className="block text-[12px] text-crystal-muted truncate">{played?.last ? `zuletzt ${new Date(played.last).toLocaleDateString(locale())}` : 'noch nicht gespielt'}</span>
        </div>
      </div>

      <PanelGroup title="FPS und Grafik">
        {instance.loader === 'rust' && <RustPanel instanceId={instance.id} />}
        {instance.useCrystalClient && instance.lite && <LiteInfo />}
        <PerformancePanel instanceId={instance.id} onInstalled={refreshFiles} />
        {instance.loader === 'fabric' && instance.useCrystalClient && <AfkPanel key={instance.id} instanceId={instance.id} />}
        {instance.loader === 'fabric' && <VulkanPanel instanceId={instance.id} version={instance.version} />}
      </PanelGroup>

      <PanelGroup title="Updates und Welten">
        <ModUpdatesPanel instanceId={instance.id} onUpdated={refreshFiles} />
        <WorldBackupsPanel instanceId={instance.id} />
      </PanelGroup>

      <PanelGroup title="Für Profis">
        <JvmArgsPanel instanceId={instance.id} jvmArgs={instance.jvmArgs} />
      </PanelGroup>

      </> : <>
      <div className="flex flex-wrap items-center justify-between gap-3 mb-3">
        <Segments label="Woher" value={view} onChange={setView} items={[{ id: 'installed', label: 'Installiert', count: files?.length }, ...SOURCES]} />
        <button onClick={uploadFile} className="crystal-btn bg-crystal-card text-crystal-text hover:bg-white/[0.07] text-[14px]"><Upload size={16} /> {tabDef.upload}</button>
      </div>

      {view === 'installed' ? (
        <div className="space-y-3">
          {tab === 'mod' && files && files.length > 0 && (
            <ModProfileBar instanceId={instance.id} onChanged={refreshFiles} />
          )}
          {files && files.length > 0 && (
            <SearchField value={filter} onChange={setFilter} placeholder={`${tabDef.label} filtern`} />
          )}

          {files === null && <div className="h-40 rounded-[10px] bg-crystal-card animate-pulse" />}

          {files?.length === 0 && (
            <EmptyState
              title={`Keine ${tabDef.label} installiert`}
              action={
                <div className="flex gap-2">
                  <button onClick={() => setView('modrinth')} className="crystal-btn-primary text-[13px]"><Search size={15} /> {`${tabDef.label} suchen`}</button>
                  <button onClick={uploadFile} className="crystal-btn-ghost border border-crystal-border text-crystal-text text-[13px]">{tabDef.upload}</button>
                </div>
              }
            />
          )}

          {files && files.length > 0 && visibleFiles.length === 0 && (
            <p className="text-center text-xs text-crystal-muted py-6">Nichts passt zu „{filter}“.</p>
          )}

          {visibleFiles.length > 0 && (
            /* A grid of cards like Feather's mod manager: icon, name and author, a
               small delete button at the top right and the switch under it. */
            <div className="grid grid-cols-1 xl:grid-cols-2 gap-2">
              {visibleFiles.map(file => {
                const known = identified[file.fileName]
                const info = meta[file.fileName]
                const title = info?.name ?? displayName(file.fileName)
                const open = versionsFor === file.fileName
                if (confirmRemove === file.fileName) {
                  return (
                    <div key={file.fileName} className="flex items-center gap-3 px-4 min-h-[80px] rounded-[14px] bg-crystal-accent/[0.12]">
                      <span className="flex-1 text-[13px] text-crystal-text truncate">{title} löschen?</span>
                      <button onClick={() => removeFile(file.fileName)} className="crystal-btn-primary !py-2 text-[13px]">Löschen</button>
                      <button onClick={() => setConfirmRemove(null)} className="crystal-btn-ghost text-xs py-1.5">Abbrechen</button>
                    </div>
                  )
                }
                return (
                  <div key={file.fileName} className={`min-w-0 rounded-[14px] bg-crystal-card ${open ? 'xl:col-span-2' : ''}`}>
                    <div className="flex gap-3.5 p-3">
                      <div className={`w-14 h-14 shrink-0 rounded-[12px] overflow-hidden bg-black/30 flex items-center justify-center ${file.enabled ? '' : 'opacity-40 grayscale'}`}>
                        {info?.icon
                          ? <img src={info.icon} alt="" className="w-full h-full object-contain" style={{ imageRendering: 'pixelated' }} draggable={false} />
                          : <span className="text-[20px] font-bold text-crystal-muted">{title.charAt(0).toUpperCase()}</span>}
                      </div>
                      <div className="flex-1 min-w-0 pt-0.5">
                        <p className={`text-[15px] font-semibold truncate ${file.enabled ? 'text-crystal-text' : 'text-crystal-muted'}`}>{title}</p>
                        <p className="mt-0.5 text-[13px] text-crystal-muted truncate">
                          {file.pending && <span className="text-crystal-accent">ab dem nächsten Start</span>}{file.pending && ' · '}{info?.authors.length ? info.authors.slice(0, 3).join(', ') : fmtSize(file.sizeBytes)}
                        </p>
                      </div>
                      <div className="flex flex-col items-end justify-between shrink-0">
                        <button
                          onClick={() => setConfirmRemove(file.fileName)}
                          aria-label={`${title} löschen`}
                          title="Löschen"
                          className="w-7 h-7 grid place-items-center rounded-[9px] text-crystal-muted hover:bg-crystal-danger/20 hover:text-crystal-danger"
                        >
                          <Trash2 size={15} />
                        </button>
                        {/* The version switch right beside the on/off switch. */}
                        <div className="flex items-center gap-2">
                          {known && (
                            <button
                              onClick={() => loadVersions(file.fileName, known.projectId, known.versionId)}
                              aria-expanded={open}
                              className="inline-flex items-center gap-1 h-7 px-2.5 rounded-[9px] bg-white/[0.06] text-[12px] text-crystal-muted hover:text-crystal-text"
                            >
                              Version <ChevronDown size={11} className={`transition-transform ${open ? 'rotate-180' : ''}`} />
                            </button>
                          )}
                          <Switch checked={file.enabled} onChange={() => toggleFile(file.fileName)} label={`${title} aktiv`} />
                        </div>
                      </div>
                    </div>
                    {open && known && (
                      <VersionPicker
                        versions={versions[known.projectId]}
                        value={pickedVersion[file.fileName]}
                        onChange={v => setPickedVersion(prev => ({ ...prev, [file.fileName]: v }))}
                        action={
                          <button
                            onClick={() => switchVersion(file.fileName)}
                            disabled={switching === file.fileName || pickedVersion[file.fileName] === known.versionId}
                            className="crystal-btn-primary text-xs py-1.5 disabled:opacity-50"
                          >
                            {switching === file.fileName ? 'Wechsle…' : 'Wechseln'}
                          </button>
                        }
                      />
                    )}
                  </div>
                )
              })}
            </div>
          )}
        </div>
      ) : (
        <ContentBrowser key={view + tab} instanceId={instance.id} version={GAME_VERSION} loader={LOADER} type={tab} label={tabDef.label}
          source={view} installed={installedProjects} onInstalled={refreshFiles} />
      )}
      </>}
      </div>
    </>
  )
}

interface PackEntry {
  slug: string
  title: string
  purpose: string
  installed: boolean
  /** False when the mod has no build for this instance's Minecraft version. */
  available?: boolean
}

/** Shows which performance mods this instance already has and installs the missing ones. */
function PerformancePanel({ instanceId, onInstalled }: { instanceId: string; onInstalled: () => void }) {
  const [entries, setEntries] = useState<PackEntry[] | null>(null)
  const [installing, setInstalling] = useState(false)
  const [open, setOpen] = useState(false)

  function load() {
    // Mods without a build for this Minecraft version are not part of the pack here.
    api?.performancePackStatus(instanceId).then((list: PackEntry[]) => setEntries((list || []).filter(e => e.available !== false || e.installed)))
  }

  useEffect(load, [instanceId])

  async function install() {
    setInstalling(true)
    const result = await api?.installPerformancePack(instanceId)
    setInstalling(false)
    if (result?.failed?.length) {
      notify({ type: 'warning', title: 'Performance-Paket', message: `Nicht installiert: ${result.failed.map((f: { title: string }) => f.title).join(', ')}` })
    } else if (result?.installed?.length) {
      notify({ type: 'success', title: 'Performance-Paket', message: `${result.installed.join(', ')} installiert` })
    }
    load()
    onInstalled()
  }

  if (!entries) return null
  const missing = entries.filter(e => !e.installed)

  return (
    <div className="crystal-card mb-5">
      <div className="flex items-center gap-3 px-4 py-3">
        <Gauge size={18} strokeWidth={1.75} className="text-crystal-accent shrink-0" />
        <div className="flex-1 min-w-0">
          <p className="text-[13px] text-crystal-text">Performance-Paket</p>
          <p className="text-xs text-crystal-muted">
            {missing.length === 0
              ? 'Alle Performance-Mods sind installiert.'
              : `${entries.length - missing.length} von ${entries.length} installiert. Die fehlenden bringen spürbar mehr FPS.`}
          </p>
        </div>
        <button onClick={() => setOpen(o => !o)} aria-expanded={open} className="inline-flex items-center gap-1 text-xs text-crystal-muted hover:text-crystal-text px-2 py-1 rounded-md hover:bg-crystal-border/50">
          Details <ChevronDown size={12} className={`transition-transform ${open ? 'rotate-180' : ''}`} />
        </button>
        {missing.length > 0 && (
          <button onClick={install} disabled={installing} className="crystal-btn-primary text-xs py-1.5 disabled:opacity-50">
            <Download size={12} /> {installing ? 'Installiere…' : 'Installieren'}
          </button>
        )}
      </div>
      {open && (
        <ul className="border-t border-crystal-border divide-y divide-crystal-border">
          {entries.map(e => (
            <li key={e.slug} className="flex items-center gap-3 px-4 py-2">
              <span className="w-28 text-[13px] text-crystal-text shrink-0">{e.title}</span>
              <span className="flex-1 min-w-0 text-xs text-crystal-muted">{e.purpose}</span>
              {e.installed
                ? <span className="inline-flex items-center gap-1 text-xs text-crystal-muted"><Check size={12} className="text-crystal-success" /> installiert</span>
                : <span className="text-xs text-crystal-muted/70">fehlt</span>}
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
