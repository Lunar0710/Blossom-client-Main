import React, { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Download, ExternalLink, FolderOpen, Package, Search, Trash2, Upload } from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { InstanceTile } from './InstanceTile'
import { Switch } from './Page'
import { useRunningGames } from './RunningGamesPanel'

const api = (window as any).crystal
const BUTTON = 'crystal-btn-ghost border border-crystal-border text-crystal-text text-[13px] py-2'

interface Pack { id: string; kind: 'resource' | 'behavior' | 'skin'; name: string; description: string; version: string; icon: string | null }
const KINDS = { resource: 'Ressourcenpack', behavior: 'Add-on', skin: 'Skinpack' }
const SITES = [['curseforge', 'CurseForge'], ['mcpedl', 'MCPEDL']] as const

/** Search on the two big sites, install what was downloaded there, and the packs the game already has. */
function Packs({ running }: { running: boolean }) {
  const [packs, setPacks] = useState<Pack[] | null>(null)
  const [query, setQuery] = useState('')
  const [searching, setSearching] = useState(false)
  const [arrived, setArrived] = useState<{ id: number; name: string }[]>([])
  const [asked, setAsked] = useState<string | null>(null)
  const load = useCallback(() => { api?.bedrockPacks?.().then((p: Pack[]) => setPacks(p ?? [])) }, [])
  useEffect(() => {
    load()
    // Bedrock installs by itself: coming back to the launcher shows the new pack.
    window.addEventListener('focus', load)
    const off = api?.on?.('bedrock:arrived', (a: { id: number; name: string }) => setArrived(list => [...list, a]))
    return () => { window.removeEventListener('focus', load); off?.() }
  }, [load])
  const search = (site: string) => { setSearching(true); api?.bedrockSearch(site, query) }
  const install = async (a: { id: number; name: string }) => {
    if (await api?.bedrockInstall(a.id)) setArrived(list => list.filter(x => x.id !== a.id))
    else notify({ type: 'error', message: 'Die Datei ging nicht auf. Ist Bedrock installiert?' })
  }
  const remove = async (p: Pack) => {
    setAsked(null)
    const r = await api?.bedrockRemovePack(p.id)
    if (r?.ok) { notify({ type: 'success', message: `„${p.name}“ liegt im Papierkorb.` }); load() }
    else notify({ type: 'error', message: r?.message ?? 'Das Pack ließ sich nicht löschen.' })
  }
  const words = query.trim().toLowerCase()
  const shown = (packs ?? []).filter(p => !words || (p.name + ' ' + p.description).toLowerCase().includes(words))

  return (
    <section>
      <h3 className="text-[15px] font-semibold text-crystal-text">Add-ons, Shader und Packs</h3>
      <form className="flex flex-wrap gap-2 mt-2.5" onSubmit={e => { e.preventDefault(); search('curseforge') }}>
        <div className="relative flex-1 min-w-[200px]">
          <Search size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-crystal-muted" />
          <input value={query} onChange={e => setQuery(e.target.value)} className="crystal-input w-full !pl-9 text-[13px]" placeholder="Zum Beispiel Shader oder Möbel" aria-label="Packs suchen" />
        </div>
        {SITES.map(([id, name]) => (
          <button key={id} type={id === 'curseforge' ? 'submit' : 'button'} onClick={id === 'curseforge' ? undefined : () => search(id)} className={BUTTON}><ExternalLink size={14} /> {name}</button>
        ))}
      </form>
      <p className="mt-2 text-[13px] text-crystal-muted" role="status">
        {searching ? 'Lade im Browser ein Pack herunter. Sobald es fertig ist, kannst du es hier installieren.' : 'Die Suche geht im Browser auf. Fertige Downloads tauchen hier zum Installieren auf.'}
      </p>
      {arrived.map(a => (
        <div key={a.id} className="mt-2.5 flex items-center gap-3 rounded-xl bg-crystal-panel px-4 py-3">
          <Download size={16} className="shrink-0 text-crystal-accent" />
          <span className="flex-1 min-w-0 truncate text-[14px] text-crystal-text">{a.name}</span>
          <button onClick={() => install(a)} className="crystal-btn-primary text-[13px]">Installieren</button>
        </div>
      ))}

      <div className="flex flex-wrap items-center gap-2 mt-6">
        <h3 className="flex-1 text-[15px] font-semibold text-crystal-text">Installiert{packs ? ` (${shown.length})` : ''}</h3>
        <button onClick={() => api?.bedrockAddFile()} className={BUTTON}><Upload size={14} /> Datei hinzufügen</button>
        <button onClick={() => api?.bedrockOpenFolder()} className={BUTTON}><FolderOpen size={14} /> Ordner öffnen</button>
      </div>
      {packs && !shown.length && <p className="mt-2 text-[13px] text-crystal-muted">{packs.length ? 'Keins deiner Packs passt zur Suche.' : 'Noch keine Packs. Such oben eins aus.'}</p>}
      <ul className="mt-2 divide-y divide-crystal-border">
        {shown.map(p => (
          <li key={p.id} className="flex items-center gap-3 py-2.5">
            {p.icon ? <img src={p.icon} alt="" className="w-10 h-10 shrink-0 rounded-lg object-cover" />
              : <span className="w-10 h-10 shrink-0 rounded-lg bg-crystal-panel flex items-center justify-center text-crystal-muted"><Package size={18} /></span>}
            <span className="flex-1 min-w-0">
              <span className="block text-[14px] text-crystal-text truncate">{p.name}</span>
              <span className="block text-[13px] text-crystal-muted truncate">{[KINDS[p.kind], p.version, p.description].filter(Boolean).join(' · ')}</span>
            </span>
            {asked === p.id ? <>
              <button onClick={() => remove(p)} className="crystal-btn-primary text-[13px]">Löschen</button>
              <button onClick={() => setAsked(null)} className={BUTTON}>Behalten</button>
            </> : <button onClick={() => setAsked(p.id)} disabled={running} title={running ? 'Schließ Bedrock erst' : undefined} aria-label={`${p.name} löschen`} className={BUTTON + ' disabled:opacity-40'}><Trash2 size={14} /></button>}
          </li>
        ))}
      </ul>
    </section>
  )
}

/** The page of a Bedrock instance: Microsoft's own game, so no mods and no Java settings. */
export function BedrockDetail({ instance, onRemove, children }: {
  instance: { id: string; name: string; icon?: string; version: string }
  onRemove: () => void
  children?: React.ReactNode
}) {
  const navigate = useNavigate()
  const running = useRunningGames().some(g => g.instanceId === instance.id)
  const [info, setInfo] = useState<{ version: string | null; servers: { name: string; address: string }[] } | null>(null)
  const [address, setAddress] = useState('')
  const [fps, setFps] = useState(true)
  const [afk, setAfk] = useState(false)
  useEffect(() => {
    api?.bedrockInfo?.().then(setInfo)
    api?.getSetting('bedrockFps').then((v: unknown) => setFps(v !== false))
    api?.getSetting('bedrockAfk').then((v: unknown) => setAfk(v === true))
  }, [])
  const play = (join?: string) => navigate(`/launch?instance=${encodeURIComponent(instance.id)}&autostart=1${join ? '&join=' + encodeURIComponent(join) : ''}`)
  const joinTyped = () => {
    const a = address.trim()
    if (/^[a-z0-9.-]+(:\d{1,5})?$/i.test(a)) play(a.includes(':') ? a : a + ':19132')
    else notify({ type: 'error', message: 'Das ist keine Serveradresse. Sie sieht zum Beispiel so aus: play.server.net' })
  }

  return (
    <>
      <header className="shrink-0 flex items-center gap-5 px-[18px] py-4 rounded-[18px] bg-crystal-panel">
        <InstanceTile instance={instance} big />
        <div className="flex-1 min-w-0">
          <h2 className="text-[26px] leading-tight font-bold text-crystal-text truncate">{instance.name}</h2>
          <p className="mt-1.5 text-[13px] text-crystal-muted">
            {!info ? 'Wird gesucht…' : info.version ? `Minecraft Bedrock ${info.version}` : 'Auf diesem PC nicht installiert. „Spielen“ öffnet den Microsoft Store.'}
          </p>
        </div>
        <button onClick={() => play()} disabled={running} className="play-btn play-btn-small w-[134px] h-11 shrink-0 text-[21px] font-bold">{running ? 'Läuft' : 'Spielen'}</button>
      </header>
      {children}

      <div className="flex-1 min-h-0 overflow-y-auto px-1.5 pt-5 pb-8 space-y-7">
        <section>
          <h3 className="text-[15px] font-semibold text-crystal-text">Direkt auf einen Server</h3>
          <div className="flex gap-2 mt-2.5">
            <input value={address} onChange={e => setAddress(e.target.value)} onKeyDown={e => e.key === 'Enter' && joinTyped()}
              className="crystal-input flex-1 text-[13px]" placeholder="play.server.net" aria-label="Serveradresse" />
            <button onClick={joinTyped} disabled={!address.trim()} className="crystal-btn-primary text-[13px] disabled:opacity-50">Beitreten</button>
          </div>
          {!!info?.servers.length && (
            <ul className="mt-3 divide-y divide-crystal-border">
              {info.servers.map(s => (
                <li key={s.address} className="flex items-center gap-3 py-2">
                  <span className="flex-1 min-w-0">
                    <span className="block text-[14px] text-crystal-text truncate">{s.name}</span>
                    <span className="block text-[13px] text-crystal-muted truncate">{s.address.replace(/:19132$/, '')}</span>
                  </span>
                  <button onClick={() => play(s.address)} className={BUTTON}>Beitreten</button>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="flex items-center gap-4">
          <div className="flex-1">
            <h3 className="text-[15px] font-semibold text-crystal-text">AFK-Modus</h3>
            <p className="mt-0.5 text-[13px] text-crystal-muted">Startet Bedrock ohne Ton, mit 30 FPS, kleinster Sichtweite, hell und ohne Schmuck-Grafik. Danach sind deine Einstellungen wieder da. Minimiert braucht es am wenigsten.</p>
          </div>
          <Switch checked={afk} label="AFK-Modus" onChange={v => { setAfk(v); api?.setSetting('bedrockAfk', v) }} />
        </section>

        <section className="flex items-center gap-4">
          <div className="flex-1">
            <h3 className="text-[15px] font-semibold text-crystal-text">FPS freischalten</h3>
            <p className="mt-0.5 text-[13px] text-crystal-muted">Schaltet vor jedem Start V-Sync und das FPS-Limit von Bedrock aus.</p>
          </div>
          <Switch checked={fps} label="FPS freischalten" onChange={v => { setFps(v); api?.setSetting('bedrockFps', v) }} />
        </section>

        <Packs running={running} />

        <button onClick={onRemove} className={BUTTON}><Trash2 size={14} /> Bedrock aus der Liste entfernen</button>
      </div>
    </>
  )
}
