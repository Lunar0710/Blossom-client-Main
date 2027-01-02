import { locale } from '@/i18n'
import React, { useState, useEffect, useRef } from 'react'
import { PanoramaBackdrop } from '../ui/PanoramaBackdrop'
import { Play, Plus, ExternalLink, X, AlertTriangle, Boxes, MonitorSmartphone } from 'lucide-react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { notify } from '../../store/notificationStore'
import { useLaunchStore, startGame } from '../../store/launchStore'
import { LoginPanel } from '../ui/LoginPanel'
import { CrashDialog, type DetectedProblem } from '../ui/CrashDialog'
import { Page, PageHeader, EmptyState } from '../ui/Page'
import { RunningGamesPanel, useRunningGames } from '../ui/RunningGamesPanel'
import { GroupLaunch } from '../ui/GroupLaunch'
import { PerfDoctorPanel } from '../ui/PerfDoctorPanel'
import { PlayerHead } from '../ui/PlayerHead'
import { InstanceTile, instanceKind, INSTANCE_ON } from '../ui/InstanceTile'

interface ExternalClient {
  id: string
  name: string
  executablePath: string
}

interface Instance {
  id: string
  name: string
  version: string
  loader: string
  gameDir: string
  useCrystalClient: boolean
  lite?: boolean
  icon?: string
  accountUuid?: string
}

interface Profile {
  username: string
  uuid: string
  type: 'microsoft' | 'offline'
}

const api = (window as any).crystal
const DEFAULT_RAM = 4096

export function Launch() {
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  // Set by the Server page's "Beitreten": the game starts straight onto that server.
  const joinServer = searchParams.get('join')
  const [instances, setInstances] = useState<Instance[]>([])
  const [instanceId, setInstanceId] = useState<string>('')
  const [externalClients, setExternalClients] = useState<ExternalClient[]>([])
  const [externalId, setExternalId] = useState<string | null>(null)
  const [maxRam, setMaxRam] = useState(DEFAULT_RAM)
  const [profile, setProfile] = useState<Profile | null>(null)
  const [problems, setProblems] = useState<DetectedProblem[] | null>(null)
  const [lastError, setLastError] = useState<string | null>(null)
  const [crashOpen, setCrashOpen] = useState(false)
  const launchedInstanceRef = useRef<string | null>(null)
  const autostartDone = useRef(false)
  // Whether login and the account list have been looked at, so a shortcut can tell "no account" from "not loaded yet".
  const [accountsChecked, setAccountsChecked] = useState(false)
  const runningGames = useRunningGames()
  const [accounts, setAccounts] = useState<Profile[]>([])

  function refreshInstances() {
    Promise.all([api?.getInstances(), api?.getSetting('lastInstance')]).then(([list, last]: [Instance[], string | undefined]) => {
      const all = list || []
      setInstances(all)
      const requested = searchParams.get('instance')
      // A link asks for one; otherwise the one played last, so a start is one click.
      setInstanceId(current =>
        all.some(i => i.id === current) ? current
          : requested && all.some(i => i.id === requested) ? requested
          : last && all.some(i => i.id === last) ? last
          : all[0]?.id ?? '')
    })
  }

  // Playtime per instance (by name, as the statistics keep it), shown in the picker.
  const [playtime, setPlaytime] = useState<Record<string, number>>({})
  useEffect(() => {
    api?.getStatsSummary?.().then((s: { byInstance?: { name: string; ms: number }[] } | null) => {
      setPlaytime(Object.fromEntries((s?.byInstance ?? []).map(r => [r.name, r.ms])))
    })
  }, [])
  const hours = (ms: number) => ms >= 3_600_000 ? `${Math.round(ms / 3_600_000)} Std.` : `${Math.max(1, Math.round(ms / 60_000))} Min.`

  function refreshExternalClients() {
    api?.listExternalClients().then((list: ExternalClient[]) => setExternalClients(list || []))
  }

  useEffect(() => {
    refreshInstances()
    refreshExternalClients()

    // RAM lives in Settings now — the launch screen just reads it.
    Promise.all([api?.getSetting('maxRam'), api?.getSystemMemory()]).then(([saved, mem]: [number | undefined, { suggestedMb: number } | undefined]) => {
      setMaxRam(saved || mem?.suggestedMb || DEFAULT_RAM)
    })

    Promise.all([
      api?.listAccounts().then((list: Profile[]) => setAccounts(list || [])),
      api?.getProfile().then(async (p: Profile | null) => {
        if (p) { setProfile(p); return }
        const auto: Profile | null = await api?.autoLogin()
        if (auto) setProfile(auto)
      }),
    ]).finally(() => setAccountsChecked(true))

    // Subscribed once for the page's lifetime rather than per click: a second
    // Play press no longer stacks duplicate listeners, and a crash that happens
    // after the game was already running still reaches the autofix panel.
    const unsubs = [
      // The game still starts; this only says why it got less RAM than set, or that it seems to hang.
      api?.on('launch:notice', (n: string | { title: string; message: string }) => notify({ type: 'warning', ...(typeof n === 'string' ? { title: 'Wenig freier Speicher', message: n } : n) })),
      api?.on('launch:started', () => {
        notify({ type: 'success', title: 'Blossom', message: 'Minecraft wurde gestartet. Du kannst jetzt noch eins starten, auch dieselbe Instanz.' })
      }),
      api?.on('launch:error', async (msg: string, fromInstance?: string) => {
        setLastError(msg)
        // With several games running, a crash can come from one started earlier.
        if (fromInstance) launchedInstanceRef.current = fromInstance
        const target = launchedInstanceRef.current
        const found: DetectedProblem[] = target ? (await api?.analyzeFailure(target, msg)) || [] : []
        setProblems(found)
        setCrashOpen(true)
      }),
    ]
    return () => unsubs.forEach(u => u?.())
  }, [])

  const instance = instances.find(i => i.id === instanceId) ?? null
  // Lives outside the page: going somewhere else and back does not lose a start that is under way.
  const progress = useLaunchStore(s => instance ? s.starts[instance.id] : undefined)
  const launching = !!progress

  async function addExternalClient() {
    const added = await api?.addExternalClient()
    if (added) {
      refreshExternalClients()
      notify({ type: 'success', message: `${added.name} hinzugefügt` })
    }
  }

  async function removeExternalClient(id: string, e: React.MouseEvent) {
    e.stopPropagation()
    await api?.removeExternalClient(id)
    if (externalId === id) setExternalId(null)
    refreshExternalClients()
  }

  async function launchExternal(id: string) {
    const ok = await api?.launchExternalClient(id)
    if (ok) notify({ type: 'success', message: 'Client gestartet' })
    else notify({ type: 'error', message: 'Client konnte nicht gestartet werden. Liegt die Datei noch am selben Ort?' })
  }

  // One attempt only: the backend reverts the instance itself if it fails,
  // so there is deliberately no retry loop here.
  async function launch() {
    if (!profile && !ownAccount && instance?.loader !== 'bedrock') {
      notify({ type: 'error', title: 'Nicht angemeldet', message: 'Bitte zuerst anmelden.' })
      return
    }
    if (!instance) {
      notify({ type: 'error', title: 'Keine Instanz', message: 'Lege zuerst eine Instanz an.' })
      return
    }

    setProblems(null)
    setLastError(null)
    setCrashOpen(false)
    launchedInstanceRef.current = instance.id
    api?.setSetting('lastInstance', instance.id)

    await startGame({
      version: instance.version,
      loader: instance.loader,
      gameDir: instance.gameDir,
      maxRam,
      instanceId: instance.id,
      injectCrystal: instance.useCrystalClient,
      joinServer: joinServer || undefined,
    })
  }

  const busy = launching

  // Ctrl+Enter starts the selected instance from anywhere on the page.
  const launchRef = useRef<() => void>(() => {})
  launchRef.current = () => { if (!busy && instance && !instanceLoading && !(instanceRunning && instance.loader === 'bedrock')) launch() }
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => { if (e.ctrlKey && e.key === 'Enter') { e.preventDefault(); launchRef.current() } }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [])

  // A shortcut or link can ask for another instance while the page is open.
  useEffect(() => {
    const requested = searchParams.get('instance')
    if (requested && instances.some(i => i.id === requested)) setInstanceId(requested)
  }, [searchParams, instances])

  // Opened from a desktop shortcut: start the instance once everything is loaded.
  useEffect(() => {
    // Cleared once handled, which also re-arms it for the next shortcut click.
    if (searchParams.get('autostart') !== '1') { autostartDone.current = false; return }
    if (autostartDone.current || !accountsChecked) return
    if (!instance || instance.id !== searchParams.get('instance')) return
    autostartDone.current = true
    const next = new URLSearchParams(searchParams)
    next.delete('autostart')
    setSearchParams(next, { replace: true })
    if (instanceLoading || (instanceRunning && instance.loader === 'bedrock')) return
    // launch() itself says what is missing (no account) instead of waiting for a login.
    launch()
  })
  const instanceRunning = !!instance && runningGames.some(g => g.instanceId === instance.id)
  // The account this start plays on: the instance's own, or the active one.
  const ownAccount = instance?.accountUuid ? accounts.find(a => a.uuid === instance.accountUuid) : undefined
  const launchAccount = instance?.loader === 'bedrock' ? null : ownAccount ?? profile
  const accountBusy = launchAccount ? runningGames.find(g => g.accountUuid === launchAccount.uuid) : undefined

  async function setInstanceAccount(uuid: string) {
    if (!instance) return
    await api?.updateInstance(instance.id, { accountUuid: uuid })
    refreshInstances()
  }
  const instanceLoading = !!instance && runningGames.some(g => g.instanceId === instance.id && g.usage?.windowOpen === false)
  const playLabel = launching ? 'Startet…' : instanceLoading ? 'Lädt …' : instanceRunning ? (instance?.loader === 'bedrock' ? 'Läuft' : 'Noch mal') : 'Spielen'

  return (
    <Page>
      <PageHeader title="Starten" description="Wähle Konto und Instanz, dann kann es losgehen." />

      {runningGames.length > 0 && <div className="mb-6"><RunningGamesPanel games={runningGames} /></div>}

      {/* The start banner: what starts and the button to do it, on the version's own panorama. */}
      {instance && (
        <section className="relative mb-6 overflow-hidden rounded-[20px] bg-crystal-card">
          <PanoramaBackdrop version={instance.version} />
          <div className="relative flex items-end gap-6 px-8 pb-8 pt-24">
            <div className="min-w-0 flex-1">
              <p className="nexora-display text-[38px] leading-[1.1] text-crystal-text truncate">{instance.name}</p>
              <p className="mt-1.5 text-[15px] text-crystal-text/80">
                {instance.loader === 'bedrock' ? `Minecraft Bedrock ${instance.version}` : <>Minecraft {instance.version} mit {instance.useCrystalClient ? 'Blossom' : 'eigenen Mods'} und {(maxRam / 1024).toLocaleString(locale(), { maximumFractionDigits: 1 })} GB RAM</>}
              </p>
            </div>
            <button onClick={launch} disabled={busy || instanceLoading || (instanceRunning && instance.loader === 'bedrock')} title={instanceRunning ? 'Läuft schon, startet noch eins daneben' : undefined} className="play-btn w-[230px] h-[64px] shrink-0 text-[24px] font-bold disabled:opacity-60" aria-live="polite">
              {progress && <span className="absolute inset-y-0 left-0 bg-white/40 transition-[width] duration-300" style={{ width: `${Math.max(3, progress.percent)}%` }} />}
              <span className="relative block leading-7">{playLabel}</span>
              {progress && <span className="relative block px-4 text-[13px] leading-4 font-medium opacity-75 truncate">{progress.step}</span>}
            </button>
          </div>
        </section>
      )}

      {joinServer && (
        <div className="crystal-card mb-5 px-4 py-3 flex items-center gap-3">
          <Play size={15} className="text-crystal-accent shrink-0" />
          <p className="text-[13px] text-crystal-text flex-1 min-w-0 truncate">
            Nach dem Start direkt auf <span className="font-semibold">{joinServer}</span>
          </p>
          <button
            onClick={() => { const next = new URLSearchParams(searchParams); next.delete('join'); setSearchParams(next) }}
            className="text-crystal-muted hover:text-crystal-text"
            aria-label="Server-Beitritt abbrechen"
            title="Nicht direkt beitreten"
          >
            <X size={15} />
          </button>
        </div>
      )}

      <div className="space-y-9">
        <section>
          <h2 className="nexora-display text-[19px] text-crystal-text mb-3">Konto</h2>
          <LoginPanel profile={profile} onProfileChange={p => { setProfile(p); api?.listAccounts().then((list: Profile[]) => setAccounts(list || [])) }} />
          {accountBusy && !launching && !instanceRunning && (
            <p className="mt-2 px-0.5 text-xs text-crystal-warning">
              {launchAccount?.username} spielt schon in „{accountBusy.instanceName}“. Wähle für diese Instanz ein anderes Konto, unten bei der Instanz oder hier.
            </p>
          )}
        </section>

        <section>
          <div className="flex items-baseline justify-between mb-3">
            <h2 className="nexora-display text-[19px] text-crystal-text">Instanz</h2>
            <div className="flex items-center gap-5 text-[14px] text-crystal-muted">
              {instance && navigator.userAgent.includes('Windows') && (
                <button
                  onClick={async () => {
                    const r = await api?.createInstanceShortcut(instance.id)
                    notify({ type: r?.ok ? 'success' : 'error', title: 'Desktop-Verknüpfung', message: r?.message ?? 'Fehlgeschlagen.' })
                  }}
                  title={`Legt ein Symbol auf den Desktop, das ${instance.name} direkt startet`}
                  className="flex items-center gap-1.5 hover:text-crystal-text"
                >
                  <MonitorSmartphone size={15} strokeWidth={1.75} /> Auf den Desktop
                </button>
              )}
              <button onClick={() => navigate('/instances')} className="hover:text-crystal-text">Verwalten</button>
            </div>
          </div>

          {instances.length === 0 ? (
            <EmptyState
              icon={<Boxes size={22} strokeWidth={1.75} />}
              title="Noch keine Instanz"
              action={<button onClick={() => navigate('/instances')} className="crystal-btn-primary text-[13px]"><Plus size={14} /> Instanz anlegen</button>}
            >
              Lege zuerst eine Instanz an. Mods, Welten und Einstellungen liegen dann getrennt voneinander.
            </EmptyState>
          ) : (
            <div className="space-y-4">
              <div className="grid gap-3 grid-cols-[repeat(auto-fill,minmax(250px,1fr))]">
                {instances.map(i => {
                  const on = i.id === instanceId
                  const runs = runningGames.some(g => g.instanceId === i.id)
                  return (
                    <button key={i.id} onClick={() => { setInstanceId(i.id); setProblems(null) }} disabled={busy} aria-pressed={on}
                      className={`h-[76px] flex items-center gap-3.5 px-3.5 rounded-[16px] border text-left disabled:opacity-60 ${on ? INSTANCE_ON : 'bg-crystal-card border-transparent hover:bg-crystal-panel'}`}>
                      <InstanceTile instance={i} />
                      <span className="min-w-0">
                        <span className="block truncate text-[16px] font-semibold text-crystal-text">{i.name}</span>
                        <span className="mt-0.5 block truncate text-[13px] text-crystal-muted">
                          {runs ? <span className="text-crystal-success">Läuft gerade</span> : <>{instanceKind(i)} {i.version}{playtime[i.name] ? `, ${hours(playtime[i.name])}` : ''}</>}
                        </span>
                      </span>
                    </button>
                  )
                })}
              </div>

              {instance && instance.loader !== 'bedrock' && accounts.length > 0 && (
                <div className="flex flex-wrap items-center gap-2" role="group" aria-label={`Konto für ${instance.name}`}>
                  <span className="mr-1 text-[14px] text-crystal-muted">{instance.name} startet als</span>
                  {[null, ...accounts].map(a => {
                    const on = (ownAccount?.uuid ?? null) === (a?.uuid ?? null)
                    return (
                      <button key={a?.uuid ?? ''} onClick={() => setInstanceAccount(a?.uuid ?? '')} disabled={busy} aria-pressed={on}
                        title={a ? `Immer mit ${a.username}` : 'Immer mit dem Konto, das oben aktiv ist'}
                        className={`h-10 flex items-center gap-2 px-3 rounded-[12px] border text-[14px] text-crystal-text disabled:opacity-60 ${on ? INSTANCE_ON : 'bg-crystal-card border-transparent hover:bg-crystal-panel'}`}>
                        {a ? <><PlayerHead name={a.username} size={22} /> {a.username}</> : 'Aktives Konto'}
                      </button>
                    )
                  })}
                </div>
              )}
            </div>
          )}
        </section>

        {instance && <PerfDoctorPanel instanceId={instance.id} running={instanceRunning} onRamChanged={setMaxRam} />}

        <GroupLaunch instances={instances} accounts={accounts} profile={profile} running={runningGames} maxRam={maxRam} disabled={busy} />

        {problems !== null && lastError && launchedInstanceRef.current && (
          <section aria-live="polite">
            <button onClick={() => setCrashOpen(true)} className="w-full crystal-card flex items-center gap-3 px-4 py-3 text-left hover:border-crystal-danger/60">
              <AlertTriangle size={15} strokeWidth={1.75} className="text-crystal-danger shrink-0" />
              <span className="flex-1 min-w-0">
                <span className="block text-[13px] text-crystal-text">Start fehlgeschlagen</span>
                <span className="block text-xs text-crystal-muted">
                  {problems.length === 0 ? 'Fehlermeldung ansehen' : `${problems.length} Problem(e) gefunden, ansehen und beheben`}
                </span>
              </span>
            </button>
          </section>
        )}
        {crashOpen && launchedInstanceRef.current && (
          <CrashDialog
            instanceId={launchedInstanceRef.current}
            problems={problems ?? []}
            errorText={lastError}
            account={profile?.username ?? null}
            onClose={() => setCrashOpen(false)}
            onRelaunch={() => { setCrashOpen(false); launch() }}
            onRamChanged={setMaxRam}
          />
        )}

        <section>
          <h2 className="nexora-display text-[19px] text-crystal-text mb-1">Andere Clients</h2>
          <p className="text-[13px] text-crystal-muted mb-3">
            Startet eine .exe oder .jar direkt. Blossom verändert deren Dateien nicht, die Einstellungen oben gelten dafür nicht.
          </p>
          <div className="flex flex-wrap gap-2">
            {externalClients.map(c => (
              <div key={c.id} className="group flex items-center rounded-lg border border-crystal-border bg-crystal-card overflow-hidden">
                <button
                  onClick={() => launchExternal(c.id)}
                  title={c.executablePath}
                  className="flex items-center gap-1.5 pl-3 pr-2 py-1.5 text-[13px] text-crystal-text hover:bg-crystal-panel transition-colors"
                >
                  <ExternalLink size={12} className="text-crystal-muted" /> {c.name}
                </button>
                <button
                  onClick={e => removeExternalClient(c.id, e)}
                  aria-label={`${c.name} entfernen`}
                  className="px-2 py-1.5 text-crystal-muted hover:text-crystal-danger hover:bg-crystal-panel transition-colors"
                >
                  <X size={12} />
                </button>
              </div>
            ))}
            <button
              onClick={addExternalClient}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-[13px] text-crystal-muted border border-dashed border-crystal-border hover:text-crystal-text hover:border-crystal-muted transition-colors"
            >
              <Plus size={13} /> Client hinzufügen
            </button>
          </div>
        </section>
      </div>
    </Page>
  )
}
