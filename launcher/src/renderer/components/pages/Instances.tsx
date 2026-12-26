import React, { useState, useEffect, useMemo, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Plus, Trash2, Copy, Search, Download, Boxes,
  Upload, FolderOpen, Check, X, ChevronDown, Share2, Package, Image as ImageIcon, Sun, Pencil, MonitorUp, type LucideIcon,
} from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { meetsRank, type RankId } from '../../data/ranks'
import { ClientInstallPanel } from '../ui/ClientInstallPanel'
import { ModProfileBar } from '../ui/ModProfileBar'
import { WorldBackupsPanel } from '../ui/WorldBackupsPanel'
import { RustPanel } from '../ui/RustPanel'
import { VulkanPanel } from '../ui/VulkanPanel'
import { JvmArgsPanel } from '../ui/JvmArgsPanel'
import { ModUpdatesPanel } from '../ui/ModUpdatesPanel'
import { EmptyState, Switch } from '../ui/Page'
import { BedrockDetail } from '../ui/BedrockDetail'
import { InstanceTile, instanceKind, INSTANCE_ROW, INSTANCE_ON, INSTANCE_OFF } from '../ui/InstanceTile'
import { ShareDialog, CodeField, type Shared } from '../ui/ShareDialog'
import { LiteSwitch } from '../ui/LiteSwitch'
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
}

interface ModrinthHit {
  project_id: string
  title: string
  description: string
  icon_url: string | null
  downloads: number
}

interface ModrinthVersion {
  id: string
  version_number: string
  game_versions: string[]
}

const api = (window as any).crystal
/** Default for new instances: the newest version Blossom runs on. */
const DEFAULT_VERSION = '1.21.11'

interface VersionOption { id: string; fabric: boolean; crystal: boolean }

const CONTENT_TABS: { id: ContentType; label: string; upload: string; icon: LucideIcon; hint: string }[] = [
  { id: 'mod',          label: 'Mods',           upload: '.jar hinzufügen', icon: Package, hint: 'Modrinth durchsuchen' },
  { id: 'resourcepack', label: 'Resource Packs', upload: '.zip hinzufügen', icon: ImageIcon, hint: 'Texturen und Oberflächen' },
  { id: 'shader',       label: 'Shader',         upload: '.zip hinzufügen', icon: Sun, hint: 'Licht und Schatten' },
]

function fmtSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toLocaleString('de-DE', { maximumFractionDigits: 0 })} KB`
  return `${(bytes / 1024 / 1024).toLocaleString('de-DE', { maximumFractionDigits: 1 })} MB`
}

function fmtDownloads(n: number) {
  if (n >= 1_000_000) return `${(n / 1_000_000).toLocaleString('de-DE', { maximumFractionDigits: 1 })} Mio.`
  if (n >= 1_000) return `${(n / 1_000).toLocaleString('de-DE', { maximumFractionDigits: 0 })} Tsd.`
  return `${n}`
}

/** Clean display name for a mod jar: drops ".disabled" and the ".jar"/".zip" suffix. */
function displayName(fileName: string) {
  return fileName.replace(/\.disabled$/, '').replace(/\.(jar|zip)$/i, '')
}

/* ------------------------------------------------------------------------- */

export function Instances() {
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
    const withWorlds = window.confirm(`„${inst.name}“ kopieren. Welten auch mitkopieren? (OK = mit Welten, Abbrechen = ohne)`)
    let copy = null
    try { copy = await api?.duplicateInstance(inst.id, withWorlds) } catch { /* reported below */ }
    refresh()
    notify(copy
      ? { type: 'success', title: 'Instanz kopiert', message: `„${copy.name}“ ist fertig.` }
      : { type: 'error', title: 'Instanz kopieren', message: 'Das Kopieren ging nicht. Läuft die Instanz gerade, oder ist die Festplatte voll?' })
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
      <p className="text-[14px] text-crystal-text">{inst.name} entfernen?</p>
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
            <button key={inst.id} onClick={() => { setOpenId(inst.id); setCreating(false); setConfirmDelete(null) }}
              aria-pressed={!creating && inst.id === open?.id}
              className={`${INSTANCE_ROW} ${!creating && inst.id === open?.id ? INSTANCE_ON : INSTANCE_OFF}`}>
              <InstanceTile instance={inst} />
              <span className="min-w-0">
                <span className="block truncate text-[14px] font-semibold text-crystal-text">{inst.name}</span>
                <span className="block text-[13px] text-crystal-muted">{inst.version} {instanceKind(inst)}</span>
              </span>
            </button>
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
  return min < 60 ? `${min} min` : `${Math.round(min / 60).toLocaleString('de-DE')} h`
}

function ActionTile({ icon: Icon, label, hint, onClick, danger }: { icon: LucideIcon; label: string; hint: string; onClick: () => void; danger?: boolean }) {
  return (
    <button onClick={onClick} className="flex items-center gap-3 px-2 py-[11px] rounded-[13px] text-left hover:bg-crystal-panel">
      <span className={`w-[46px] h-[46px] shrink-0 grid place-items-center rounded-xl ${danger ? 'bg-crystal-danger/15 text-crystal-danger' : 'bg-crystal-accent/15 text-crystal-accent'}`}><Icon size={22} /></span>
      <span className="min-w-0">
        <span className="block text-[14px] font-semibold text-crystal-text truncate">{label}</span>
        <span className="block text-[13px] text-crystal-muted truncate">{hint}</span>
      </span>
    </button>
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
    <p className="mb-5 px-1.5 text-[13px] text-crystal-muted max-w-[75ch]">
      <span className="text-crystal-text">Lite ist an.</span> Alle Module und Cosmetics bleiben. Dafür sind die Performance-Mods drin und die Grafik ist ganz auf FPS:
      6 Chunks Sicht, kein Glanz, stilles Wasser, kaum Partikel, keine Schatten und Wolken. In großen Gruppen siehst du nur die nächsten Mobs und Items. Zurück auf Blossom kommt deine alte Grafik wieder.
    </p>
  )
}

function ModeToggle({ value, liteAllowed, onChange }: { value: StartMode; liteAllowed: boolean; onChange: (mode: StartMode) => void }) {
  return (
    <div className="flex p-0.5 rounded-md bg-crystal-bg/60 border border-crystal-border text-[11px] shrink-0" role="radiogroup" aria-label="Startmodus">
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
            className={`px-2 py-1 rounded transition-colors ${
              value === opt.v ? 'bg-crystal-card text-crystal-text shadow-sm'
                : locked ? 'text-crystal-muted/50 cursor-not-allowed'
                : 'text-crystal-muted hover:text-crystal-text'
            }`}
          >
            {opt.label}{locked && <sup className="ml-0.5 text-crystal-accent">+</sup>}
          </button>
        )
      })}
    </div>
  )
}

/* ------------------------------------------------------------------------- */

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
  const [packs, setPacks] = useState<ModrinthHit[]>([])
  const [loading, setLoading] = useState(false)
  const [selected, setSelected] = useState<ModrinthHit | null>(null)
  const [working, setWorking] = useState(false)
  const [withPerfPack, setWithPerfPack] = useState(true)
  const [packVersions, setPackVersions] = useState<ModrinthVersion[] | undefined>()
  const [packVersionId, setPackVersionId] = useState<string | undefined>()
  const selectedIdRef = useRef<string | null>(null)

  useEffect(() => { if (mode === 'modpack' && packs.length === 0) searchPacks('') }, [mode])

  async function selectPack(hit: ModrinthHit) {
    setSelected(hit)
    selectedIdRef.current = hit.project_id
    if (!name.trim()) setName(hit.title)
    setPackVersions(undefined)
    setPackVersionId(undefined)
    const list: ModrinthVersion[] = (await api?.getModpackVersions(hit.project_id, gameVersion)) || []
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
      <div className="flex items-center justify-between px-4 pt-3.5">
        <h2 className="text-[13px] font-semibold text-crystal-text">Neue Instanz</h2>
        <button onClick={onCancel} disabled={working} aria-label="Abbrechen" className="p-1 rounded text-crystal-muted hover:text-crystal-text disabled:opacity-50">
          <X size={14} />
        </button>
      </div>

      <div className="px-4 pt-3 pb-4 space-y-4">
        <div className="grid grid-cols-3 gap-2" role="radiogroup" aria-label="Edition">
          {([
            [null, 'Minecraft Java', '1.8.9 bis 26.4.1, mit Modulen, Mods und Cosmetics.'],
            ['rust', 'Blossom Rust', 'Minecraft ohne Java, neu geschrieben. Für Server von 1.20.2 bis 26.4.1. Test, noch ohne Mods. Lädt beim ersten Start etwa 1 GB.'],
            ['bedrock', 'Minecraft Bedrock', 'Dein Bedrock aus dem Microsoft Store, mit freien FPS und Server-Beitritt.'],
          ] as const).map(([id, title, hint]) => (
            <button key={title} role="radio" aria-checked={own === id} onClick={() => { setOwn(id); if (id) { setMode('empty'); setUseCrystal(false) } else setUseCrystal(crystalAvailable) }}
              className={`${id === 'rust' ? 'gold' : ''} flex flex-col text-left px-3 py-3 rounded-lg border transition-colors ${own === id ? 'border-crystal-accent bg-crystal-accent/[0.1]' : 'border-crystal-border hover:border-crystal-muted/50'}`}>
              <span className={`block text-[15px] font-semibold ${id === 'rust' ? 'text-crystal-accent' : 'text-crystal-text'}`}>{title}</span>
              <span className="block text-xs text-crystal-muted mt-1">{hint}</span>
            </button>
          ))}
        </div>

        {!own && <div className="flex gap-1 p-0.5 rounded-md bg-crystal-bg/60 border border-crystal-border w-fit text-xs" role="tablist">
          {([['empty', 'Leer'], ['modpack', 'Modpack'], ['code', 'Code']] as const).map(([id, label]) => (
            <button
              key={id}
              role="tab"
              aria-selected={mode === id}
              onClick={() => { setMode(id); setOwn(null); setShared(null) }}
              className={`px-3 py-1.5 rounded transition-colors ${mode === id ? 'bg-crystal-card text-crystal-text shadow-sm' : 'text-crystal-muted hover:text-crystal-text'}`}
            >
              {label}
            </button>
          ))}
        </div>}

        {mode === 'code' && <CodeField onFound={found => { setShared(found); if (found) setName(found.share.name) }} />}

        {(mode !== 'code' || shared) && <div className="space-y-1.5">
          <label htmlFor="instance-name" className="crystal-label">Name</label>
          <input
            id="instance-name"
            autoFocus={mode !== 'code'}
            value={name}
            onChange={e => setName(e.target.value)}
            onKeyDown={e => e.key === 'Enter' && canCreate && create()}
            className="crystal-input w-full text-[13px]"
          />
        </div>}

        {!own && mode !== 'code' && <div className="space-y-1.5">
          <label htmlFor="instance-version" className="crystal-label">Minecraft-Version</label>
          <div className="relative">
            <select
              id="instance-version"
              value={gameVersion}
              onChange={e => { setGameVersion(e.target.value); setPacks([]); setSelected(null) }}
              className="crystal-input w-full appearance-none pr-9 cursor-pointer text-[13px]"
            >
              {(versionOptions.length ? versionOptions : [{ id: DEFAULT_VERSION, fabric: true, crystal: true }]).map(v => (
                <option key={v.id} value={v.id}>
                  {v.id}{v.crystal ? '  ·  Blossom' : v.fabric ? '  ·  Fabric' : '  ·  nur Vanilla'}
                </option>
              ))}
            </select>
            <ChevronDown size={14} className="absolute right-3 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
          </div>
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
                className={`text-left px-3 py-2.5 rounded-lg border transition-colors ${
                  useCrystal === opt.v ? 'border-crystal-accent bg-crystal-accent/[0.06]' : 'border-crystal-border hover:border-crystal-muted/50'
                }`}
              >
                <span className="block text-[13px] text-crystal-text">{opt.title}</span>
                <span className="block text-xs text-crystal-muted mt-0.5">{opt.hint}</span>
              </button>
            ))}
          </div>
        </div>}

        {mode === 'empty' && loader === 'fabric' && (
          <label className="flex items-start gap-2.5 cursor-pointer">
            <input type="checkbox" checked={withPerfPack} onChange={e => setWithPerfPack(e.target.checked)} className="mt-0.5 accent-crystal-accent" />
            <span>
              <span className="block text-[13px] text-crystal-text">Performance-Paket mitinstallieren</span>
              <span className="block text-xs text-crystal-muted">Sodium, Lithium, FerriteCore, EntityCulling und ImmediatelyFast. Deutlich mehr FPS, gerade auf schwächeren PCs.</span>
            </span>
          </label>
        )}

        {mode === 'modpack' && (
          <div className="space-y-2">
            <div className="flex gap-2">
              <div className="relative flex-1">
                <Search size={13} className="absolute left-2.5 top-1/2 -translate-y-1/2 text-crystal-muted" />
                <input
                  value={query}
                  onChange={e => setQuery(e.target.value)}
                  onKeyDown={e => e.key === 'Enter' && searchPacks(query)}
                  className="crystal-input w-full pl-8 text-[13px]"
                  placeholder="Modpacks auf Modrinth suchen"
                  aria-label="Modpacks suchen"
                />
              </div>
              <button
                onClick={createFromFile}
                disabled={working}
                title=".mrpack-Datei von der Festplatte importieren. Name und Version kommen aus der Datei."
                className="crystal-btn-ghost border border-crystal-border text-crystal-text text-xs disabled:opacity-50"
              >
                <Upload size={13} strokeWidth={1.75} /> .mrpack-Datei
              </button>
            </div>

            <div className="max-h-64 overflow-y-auto rounded-lg border border-crystal-border divide-y divide-crystal-border">
              {loading && <p className="px-3 py-6 text-xs text-crystal-muted text-center">Suche…</p>}
              {!loading && packs.length === 0 && <p className="px-3 py-6 text-xs text-crystal-muted text-center">Keine Modpacks für {gameVersion} gefunden.</p>}
              {!loading && packs.map(hit => (
                <button
                  key={hit.project_id}
                  onClick={() => selectPack(hit)}
                  aria-pressed={selected?.project_id === hit.project_id}
                  className={`w-full flex items-center gap-3 px-3 py-2 text-left transition-colors ${
                    selected?.project_id === hit.project_id ? 'bg-crystal-accent/[0.08]' : 'hover:bg-crystal-panel/60'
                  }`}
                >
                  <ProjectIcon url={hit.icon_url} title={hit.title} />
                  <span className="flex-1 min-w-0">
                    <span className="block text-[13px] text-crystal-text truncate">{hit.title}</span>
                    <span className="block text-xs text-crystal-muted tabular">{fmtDownloads(hit.downloads)} Downloads</span>
                  </span>
                  {selected?.project_id === hit.project_id && <Check size={14} className="text-crystal-accent shrink-0" />}
                </button>
              ))}
            </div>

            {selected && (
              <div className="rounded-lg border border-crystal-border pt-2.5">
                <p className="px-4 pb-2 text-xs text-crystal-muted">
                  Version von <span className="text-crystal-text">{selected.title}</span>
                </p>
                <VersionPicker versions={packVersions} value={packVersionId} onChange={setPackVersionId} />
              </div>
            )}
          </div>
        )}
      </div>

      <div className="flex justify-end gap-2 px-4 py-3 border-t border-crystal-border">
        <button onClick={onCancel} disabled={working} className="crystal-btn-ghost text-[13px] disabled:opacity-50">Abbrechen</button>
        <button onClick={create} disabled={!canCreate} className="crystal-btn-primary text-[13px] disabled:opacity-50">
          {working ? got ? `${got.done} von ${got.total} Dateien` : (withPerfPack && mode === 'empty' ? 'Lädt Mods…' : 'Wird angelegt…') : mode === 'modpack' ? 'Anlegen und installieren' : 'Anlegen'}
        </button>
      </div>
    </div>
  )
}

function ProjectIcon({ url, title }: { url: string | null; title: string }) {
  return url
    ? <img src={url} alt="" className="w-8 h-8 rounded-md object-cover shrink-0 bg-crystal-panel" />
    : (
      <span className="w-8 h-8 rounded-md bg-crystal-panel border border-crystal-border flex items-center justify-center text-xs font-semibold text-crystal-muted shrink-0">
        {title.charAt(0).toUpperCase()}
      </span>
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
  const running = useRunningGames().some(g => g.instanceId === instance.id)
  const [page, setPage] = useState<'overview' | ContentType>('overview')
  const tab: ContentType = page === 'overview' ? 'mod' : page
  const [counts, setCounts] = useState<Partial<Record<ContentType, { all: number; on: number }>>>({})
  const [view, setView] = useState<'installed' | 'browse'>('installed')
  const [files, setFiles] = useState<ContentFile[] | null>(null)
  const [identified, setIdentified] = useState<Record<string, { projectId: string; versionId: string }>>({})
  /** Name, authors and icon from each mod's own jar (main/minecraft/ModMeta.ts). */
  const [meta, setMeta] = useState<Record<string, { name: string; authors: string[]; icon: string | null }>>({})
  const [filter, setFilter] = useState('')
  const [confirmRemove, setConfirmRemove] = useState<string | null>(null)
  const [lookOpen, setLookOpen] = useState(false)
  const [played, setPlayed] = useState<{ ms: number; last: number } | null>(null)
  useEffect(() => {
    api?.statsSessionsSince?.(0).then((all: { instanceId: string; start: number; end: number }[]) => {
      const own = (all ?? []).filter(s => s.instanceId === instance.id)
      setPlayed({ ms: own.reduce((sum, s) => sum + s.end - s.start, 0), last: Math.max(0, ...own.map(s => s.end)) })
    })
  }, [instance.id])

  const [query, setQuery] = useState('')
  const [results, setResults] = useState<ModrinthHit[]>([])
  const [totalHits, setTotalHits] = useState(0)
  const [searching, setSearching] = useState(false)
  const [loadingMore, setLoadingMore] = useState(false)
  const [installingId, setInstallingId] = useState<string | null>(null)

  const [versionsFor, setVersionsFor] = useState<string | null>(null)
  const [versions, setVersions] = useState<Record<string, ModrinthVersion[]>>({})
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

  useEffect(() => { if (view === 'browse' && results.length === 0) search(query) }, [view, tab])

  const installedProjects = useMemo(() => new Set(Object.values(identified).map(i => i.projectId)), [identified])

  const visibleFiles = useMemo(() => {
    const q = filter.trim().toLowerCase()
    const list = files ?? []
    return q ? list.filter(f => f.fileName.toLowerCase().includes(q) || (meta[f.fileName]?.name ?? '').toLowerCase().includes(q)) : list
  }, [files, filter, meta])

  async function search(q: string) {
    setSearching(true)
    const res = await api?.searchModrinth(q, GAME_VERSION, LOADER, tab, 0)
    setResults(res?.hits || [])
    setTotalHits(res?.totalHits || 0)
    setSearching(false)
  }

  async function loadMore() {
    setLoadingMore(true)
    const res = await api?.searchModrinth(query, GAME_VERSION, LOADER, tab, results.length)
    setResults(prev => [...prev, ...(res?.hits || [])])
    setTotalHits(res?.totalHits || totalHits)
    setLoadingMore(false)
  }

  async function loadVersions(key: string, projectId: string, current?: string) {
    if (versionsFor === key) return setVersionsFor(null)
    setVersionsFor(key)
    if (!versions[projectId]) {
      const list = await api?.getModVersions(projectId, GAME_VERSION, LOADER, tab)
      setVersions(prev => ({ ...prev, [projectId]: list || [] }))
    }
    if (current) setPickedVersion(prev => ({ ...prev, [key]: prev[key] ?? current }))
  }

  async function install(hit: ModrinthHit) {
    setInstallingId(hit.project_id)
    const result = await api?.installFromModrinth(instance.id, hit.project_id, GAME_VERSION, LOADER, tab, pickedVersion[hit.project_id])
    setInstallingId(null)
    if (result?.success) {
      notify({ type: 'success', title: hit.title, message: 'Installiert' })
      setVersionsFor(null)
      refreshFiles()
    } else {
      notify({ type: 'error', title: hit.title, message: result?.error || 'Installation fehlgeschlagen' })
    }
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
      <header className={`shrink-0 flex items-center gap-2 px-[18px] py-4 rounded-[18px] bg-crystal-panel ${instance.loader === 'rust' ? 'gold gold-rim' : ''}`}>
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
            <span className="max-[1180px]:hidden px-2.5 py-1 rounded-lg bg-crystal-card text-[13px] text-crystal-muted whitespace-nowrap">{instance.loader === 'rust' ? 'Server' : 'Version'} <b className="font-semibold text-crystal-text">{instance.loader === 'rust' ? '1.20.2 bis 26.4.1' : instance.version}</b></span>
            {instance.imported && <span className="max-[1180px]:hidden px-2.5 py-1 rounded-lg bg-crystal-card text-[13px] text-crystal-muted">importiert</span>}
            {instance.loader !== 'rust' && <ModeToggle value={startMode(instance)} liteAllowed={liteAllowed} onChange={onMode} />}
          </div>
        </div>
        <button onClick={() => api?.openContentFolder(instance.id, tab)} className={ROUND} aria-label="Ordner öffnen" title="Ordner öffnen"><FolderOpen size={18} /></button>
        <button onClick={onShare} className={ROUND} aria-label="Teilen" title="Mit einem Code an einen Freund geben"><Share2 size={18} /></button>
        <button onClick={() => navigate(`/launch?instance=${encodeURIComponent(instance.id)}&autostart=1`)} disabled={running}
          className="play-btn play-btn-small w-[134px] h-11 shrink-0 ml-1 text-[21px] font-bold">{running ? 'Läuft' : 'Spielen'}</button>
      </header>
      {lookOpen && <InstanceLookDialog instance={instance} onClose={() => setLookOpen(false)} onSave={patch => { onLook(patch); setLookOpen(false) }} />}
      {children}

      <div className="shrink-0 flex gap-1 py-3.5" role="tablist">
        {[{ id: 'overview' as const, label: 'Übersicht' }, ...CONTENT_TABS].map(t => (
          <button key={t.id} role="tab" aria-selected={page === t.id} onClick={() => { setPage(t.id); setView('installed'); setResults([]) }}
            className={`px-4 py-2 rounded-[10px] text-[14px] font-medium ${page === t.id ? 'bg-crystal-card text-crystal-text' : 'text-crystal-muted hover:text-crystal-text'}`}>
            {t.label}{t.id !== 'overview' && <span className="ml-[7px] text-crystal-accent tabular">{counts[t.id]?.all ?? ''}</span>}
          </button>
        ))}
      </div>

      <div className="flex-1 min-h-0 overflow-y-auto pr-2 pb-8">
      {page === 'overview' ? <>
      <div className="grid grid-cols-4 gap-1.5 px-1.5 pt-1 mb-6">
        {([
          [counts.mod?.all, 'Mods', counts.mod?.all ? `${counts.mod.on} davon an` : 'noch keine'],
          [counts.resourcepack?.all, 'Resource Packs', counts.resourcepack?.all ? 'in dieser Instanz' : 'noch keine'],
          [counts.shader?.all, 'Shader', counts.shader?.all ? 'in dieser Instanz' : 'noch keine'],
          [played && playtime(played.ms), 'Spielzeit', played?.last ? `zuletzt ${new Date(played.last).toLocaleDateString('de-DE')}` : 'noch nicht gespielt'],
        ] as const).map(([value, label, below]) => (
          <div key={label} className="min-w-0">
            <p className="text-[27px] leading-none font-bold text-crystal-text tabular">{value ?? '–'}</p>
            <p className="mt-2 text-[14px] text-crystal-text truncate">{label}</p>
            <p className="text-[13px] text-crystal-muted truncate">{below}</p>
          </div>
        ))}
      </div>

      <h3 className="px-1.5 pb-2 text-[15px] font-semibold text-crystal-text">Inhalte hinzufügen</h3>
      <div className="grid grid-cols-3 gap-1.5 mb-5">
        {CONTENT_TABS.map(({ id, label, hint, icon: Icon }) => (
          <ActionTile key={id} icon={Icon} label={label} hint={hint} onClick={() => { setPage(id); setResults([]); setView('browse') }} />
        ))}
      </div>

      <h3 className="px-1.5 pb-2 text-[15px] font-semibold text-crystal-text">Instanz</h3>
      <div className="grid grid-cols-3 gap-1.5 mb-6">
        <ActionTile icon={FolderOpen} label="Ordner öffnen" hint="Alle Dateien der Instanz" onClick={() => api?.openContentFolder(instance.id, 'mod')} />
        <ActionTile icon={Share2} label="Teilen" hint="Mit einem Code an Freunde" onClick={onShare} />
        <ActionTile icon={Copy} label="Kopieren" hint="Zum Ausprobieren neuer Mods" onClick={onDuplicate} />
        <ActionTile icon={MonitorUp} label="Verknüpfung" hint="Startet direkt vom Desktop" onClick={makeShortcut} />
        <ActionTile icon={Trash2} label="Entfernen" hint={instance.imported ? 'Der Ordner bleibt' : 'Kommt in den Papierkorb'} onClick={onRemove} danger />
      </div>

      {instance.loader === 'rust' && <RustPanel instanceId={instance.id} />}

      <ClientInstallPanel instanceId={instance.id} />

      {instance.useCrystalClient && instance.lite && <LiteInfo />}

      <PerformancePanel instanceId={instance.id} onInstalled={refreshFiles} />

      <ModUpdatesPanel instanceId={instance.id} onUpdated={refreshFiles} />

      <WorldBackupsPanel instanceId={instance.id} />

      {instance.loader === 'fabric' && <VulkanPanel instanceId={instance.id} version={instance.version} />}

      <JvmArgsPanel instanceId={instance.id} jvmArgs={instance.jvmArgs} />

      </> : <>
      <div className="flex items-center justify-between gap-4 mb-3">
        <button onClick={uploadFile} className="crystal-btn-ghost border border-crystal-border text-crystal-text text-[13px] py-2"><Upload size={14} /> {tabDef.upload}</button>
        <div className="flex gap-1 p-0.5 rounded-md bg-crystal-bg/60 border border-crystal-border text-xs">
          {([['installed', `Installiert${files ? ` (${files.length})` : ''}`], ['browse', 'Modrinth']] as const).map(([id, label]) => (
            <button
              key={id}
              onClick={() => setView(id)}
              aria-pressed={view === id}
              className={`px-2.5 py-1 rounded tabular transition-colors ${view === id ? 'bg-crystal-card text-crystal-text shadow-sm' : 'text-crystal-muted hover:text-crystal-text'}`}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      {view === 'installed' ? (
        <div className="space-y-3">
          {tab === 'mod' && files && files.length > 0 && (
            <ModProfileBar instanceId={instance.id} onChanged={refreshFiles} />
          )}
          {files && files.length > 0 && (
            <div className="relative">
              <Search size={13} className="absolute left-2.5 top-1/2 -translate-y-1/2 text-crystal-muted" />
              <input
                value={filter}
                onChange={e => setFilter(e.target.value)}
                className="crystal-input w-full pl-8 text-[13px]"
                placeholder={`${tabDef.label} filtern`}
                aria-label={`${tabDef.label} filtern`}
              />
            </div>
          )}

          {files === null && <div className="h-40 rounded-[10px] bg-crystal-card animate-pulse" />}

          {files?.length === 0 && (
            <EmptyState
              title={`Keine ${tabDef.label} installiert`}
              action={
                <div className="flex gap-2">
                  <button onClick={() => setView('browse')} className="crystal-btn-primary text-[13px]"><Search size={13} /> Auf Modrinth suchen</button>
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
                    <div key={file.fileName} className="flex items-center gap-3 px-4 min-h-[84px] rounded-lg bg-crystal-accent/[0.08] ring-1 ring-inset ring-crystal-accent/30">
                      <span className="flex-1 text-[13px] text-crystal-text truncate">{title} löschen?</span>
                      <button onClick={() => removeFile(file.fileName)} className="crystal-btn text-xs py-1.5 bg-crystal-accent text-on-accent hover:brightness-110">Löschen</button>
                      <button onClick={() => setConfirmRemove(null)} className="crystal-btn-ghost text-xs py-1.5">Abbrechen</button>
                    </div>
                  )
                }
                return (
                  <div key={file.fileName} className={`rounded-lg bg-crystal-card ${open ? 'xl:col-span-2' : ''}`}>
                    <div className="flex gap-3 p-2.5">
                      <div className={`w-16 h-16 shrink-0 rounded-md overflow-hidden bg-black/40 flex items-center justify-center ${file.enabled ? '' : 'opacity-40 grayscale'}`}>
                        {info?.icon
                          ? <img src={info.icon} alt="" className="w-full h-full object-contain" style={{ imageRendering: 'pixelated' }} draggable={false} />
                          : <span className="text-[20px] font-bold text-crystal-muted">{title.charAt(0).toUpperCase()}</span>}
                      </div>
                      <div className="flex-1 min-w-0 pt-0.5">
                        <p className={`text-[14px] font-semibold truncate ${file.enabled ? 'text-crystal-text' : 'text-crystal-muted'}`}>{title}</p>
                        <p className="text-[11px] text-crystal-muted truncate">
                          {info?.authors.length ? info.authors.slice(0, 3).join(', ') : fmtSize(file.sizeBytes)}
                        </p>
                      </div>
                      <div className="flex flex-col items-end justify-between shrink-0">
                        <button
                          onClick={() => setConfirmRemove(file.fileName)}
                          aria-label={`${title} löschen`}
                          title="Löschen"
                          className="w-7 h-7 flex items-center justify-center rounded-md bg-[#3a1614] text-crystal-accent hover:bg-crystal-accent hover:text-on-accent transition-colors"
                        >
                          <Trash2 size={13} />
                        </button>
                        {/* The version switch right beside the on/off switch. */}
                        <div className="flex items-center gap-2">
                          {known && (
                            <button
                              onClick={() => loadVersions(file.fileName, known.projectId, known.versionId)}
                              aria-expanded={open}
                              className="inline-flex items-center gap-1 h-6 px-2 rounded-md bg-black/30 text-[11px] text-crystal-muted hover:text-crystal-text"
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
        <div className="space-y-3">
          <div className="relative">
            <Search size={13} className="absolute left-2.5 top-1/2 -translate-y-1/2 text-crystal-muted" />
            <input
              value={query}
              onChange={e => setQuery(e.target.value)}
              onKeyDown={e => e.key === 'Enter' && search(query)}
              className="crystal-input w-full pl-8 text-[13px]"
              placeholder={`${tabDef.label} auf Modrinth suchen`}
              aria-label={`${tabDef.label} auf Modrinth suchen`}
            />
          </div>

          {searching && <div className="h-40 rounded-[10px] bg-crystal-card animate-pulse" />}
          {!searching && results.length === 0 && (
            <p className="text-center text-xs text-crystal-muted py-8">Keine Treffer für {GAME_VERSION}.</p>
          )}

          {!searching && results.length > 0 && (
            <div className="crystal-card divide-y divide-crystal-border overflow-hidden">
              {results.map(hit => {
                const installed = installedProjects.has(hit.project_id)
                const open = versionsFor === hit.project_id
                return (
                  <div key={hit.project_id}>
                    <div className="flex items-center gap-3 px-4 py-3">
                      <ProjectIcon url={hit.icon_url} title={hit.title} />
                      <div className="flex-1 min-w-0">
                        <p className="text-[13px] text-crystal-text truncate">{hit.title}</p>
                        <p className="text-xs text-crystal-muted truncate">{hit.description}</p>
                      </div>
                      <span className="text-xs text-crystal-muted tabular shrink-0 hidden md:block">{fmtDownloads(hit.downloads)}</span>
                      {installed ? (
                        <span className="inline-flex items-center gap-1 text-xs text-crystal-muted px-2 py-1.5 shrink-0">
                          <Check size={13} className="text-crystal-success" /> Installiert
                        </span>
                      ) : (
                        <>
                          <button
                            onClick={() => loadVersions(hit.project_id, hit.project_id)}
                            aria-expanded={open}
                            className="inline-flex items-center gap-1 text-xs text-crystal-muted hover:text-crystal-text px-2 py-1 rounded-md hover:bg-crystal-border/50 shrink-0"
                          >
                            Version <ChevronDown size={12} className={`transition-transform ${open ? 'rotate-180' : ''}`} />
                          </button>
                          <button
                            onClick={() => install(hit)}
                            disabled={installingId === hit.project_id}
                            className="crystal-btn-primary text-xs py-1.5 shrink-0 disabled:opacity-50"
                          >
                            <Download size={12} /> {installingId === hit.project_id ? 'Lädt…' : 'Installieren'}
                          </button>
                        </>
                      )}
                    </div>
                    {open && !installed && (
                      <VersionPicker
                        versions={versions[hit.project_id]}
                        value={pickedVersion[hit.project_id] ?? versions[hit.project_id]?.[0]?.id}
                        onChange={v => setPickedVersion(prev => ({ ...prev, [hit.project_id]: v }))}
                        hint="Wird beim Installieren benutzt. Standard ist die neueste Version."
                      />
                    )}
                  </div>
                )
              })}
            </div>
          )}

          {!searching && results.length > 0 && results.length < totalHits && (
            <button onClick={loadMore} disabled={loadingMore} className="crystal-btn-ghost w-full border border-crystal-border text-crystal-text text-[13px] disabled:opacity-50">
              {loadingMore ? 'Lädt…' : `Weitere laden (${results.length.toLocaleString('de-DE')} von ${totalHits.toLocaleString('de-DE')})`}
            </button>
          )}
        </div>
      )}
      </>}
      </div>
    </>
  )
}

function VersionPicker({ versions, value, onChange, action, hint }: {
  versions: ModrinthVersion[] | undefined
  value: string | undefined
  onChange: (id: string) => void
  action?: React.ReactNode
  hint?: string
}) {
  return (
    <div className="flex items-center gap-2 px-4 pb-3 -mt-0.5">
      {!versions ? (
        <span className="text-xs text-crystal-muted">Lade Versionen…</span>
      ) : versions.length === 0 ? (
        <span className="text-xs text-crystal-muted">Keine passende Version für diese Minecraft-Version gefunden.</span>
      ) : (
        <>
          <div className="relative">
            <select
              value={value ?? ''}
              onChange={e => onChange(e.target.value)}
              className="crystal-input appearance-none pr-8 py-1.5 text-xs font-mono"
              aria-label="Version"
            >
              {versions.map((v, i) => (
                <option key={v.id} value={v.id}>{v.version_number}{i === 0 ? '  (neueste)' : ''}</option>
              ))}
            </select>
            <ChevronDown size={12} className="absolute right-2.5 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
          </div>
          {action}
          {hint && <span className="text-xs text-crystal-muted">{hint}</span>}
        </>
      )}
    </div>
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
