import React, { useState, useEffect, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import { Plus, ChevronDown } from 'lucide-react'
import { SkinPreview3D } from '../ui/SkinPreview3D'
import { useRunningGames } from '../ui/RunningGamesPanel'
import { useLaunchStore } from '../../store/launchStore'
import { CrashDialog, type DetectedProblem } from '../ui/CrashDialog'
import { communityId, communityTexture } from '../../data/communityCapes'
import { BUILTIN_CAPES, capeTextureUrl } from '../../data/capes'
import { EMPTY_LOADOUT, findCosmetic, type EquippedCosmetics, type CosmeticVariants } from '../../data/cosmetics'
import { loadVariants } from '../../data/gameCatalog'
import { InstanceTile, instanceKind, INSTANCE_ROW, INSTANCE_ON, INSTANCE_OFF } from '../ui/InstanceTile'

interface Instance {
  id: string
  name: string
  version: string
  loader: string
  useCrystalClient: boolean
  lite?: boolean
  gameDir: string
  icon?: string
  createdAt: number
}

const api = (window as any).crystal

/** The start page: your player as the game shows them, and the start button. */
export function Dashboard() {
  const navigate = useNavigate()
  const [instances, setInstances] = useState<Instance[] | null>(null)
  const [instanceId, setInstanceId] = useState('')
  const [pickerOpen, setPickerOpen] = useState(false)
  const [username, setUsername] = useState<string | null>(null)
  const [skin, setSkin] = useState<{ url: string | null; slim: boolean }>({ url: null, slim: false })
  // The side panel shows you as the game does: cape and cosmetics included.
  const [loadout, setLoadout] = useState<EquippedCosmetics>(EMPTY_LOADOUT)
  const [variants, setVariants] = useState<CosmeticVariants>({})
  const [capeUrl, setCapeUrl] = useState<string | null>(null)
  const pickerRef = useRef<HTMLDivElement | null>(null)
  // Shared with every page (store/launchStore): leaving and coming back keeps the bar.
  const progress = useLaunchStore(s => s.progress)
  const setProgress = useLaunchStore(s => s.setProgress)
  const [crash, setCrash] = useState<{ instanceId: string; error: string; problems: DetectedProblem[] } | null>(null)

  useEffect(() => {
    const unsubs = [
      api?.on('launch:error', async (msg: string, fromInstance?: string) => {
        setProgress(null)
        // The crash help right here (which mod, what to do), not only a toast.
        const target = fromInstance || instanceIdRef.current
        const problems: DetectedProblem[] = target ? (await api?.analyzeFailure(target, msg)) || [] : []
        setCrash({ instanceId: target, error: String(msg), problems })
      }),
    ]
    return () => unsubs.forEach(u => u?.())
  }, [])
  const running = useRunningGames()

  useEffect(() => {
    Promise.all([api?.getInstances(), api?.getSetting('lastInstance')]).then(([list, last]: [Instance[], string | undefined]) => {
      const all = list || []
      setInstances(all)
      setInstanceId(last && all.some(i => i.id === last) ? last : all[0]?.id ?? '')
    })
    api?.getProfile().then((p: { username: string } | null) => {
      const name = p?.username ?? null
      setUsername(name)
      if (name) api?.fetchSkin(name).then((r: { success: boolean; dataUrl?: string; slim?: boolean } | null) => {
        if (r?.success) setSkin({ url: r.dataUrl ?? null, slim: !!r.slim })
      })
    })
    ;(async () => {
      // Things put on in the in-game menu come over first, as on the cosmetics page.
      await api?.adoptGameSelection?.().catch(() => false)
      setVariants(await loadVariants())
      const l: EquippedCosmetics | null = await api?.getLoadout()
      if (!l) return
      setLoadout({ ...EMPTY_LOADOUT, ...l })
      if (l.cape?.startsWith('custom:')) {
        setCapeUrl((await api?.getCapeDataUrl(l.cape.slice(7))) ?? null)
      } else if (communityId(l.cape)) {
        setCapeUrl(await communityTexture(communityId(l.cape)!).catch(() => null))
      } else {
        const def = BUILTIN_CAPES.find(c => `builtin:${c.id}` === l.cape)
        setCapeUrl(def ? capeTextureUrl(def) : null)
      }
    })()
  }, [])

  useEffect(() => {
    if (!pickerOpen) return
    const close = (e: MouseEvent) => { if (!pickerRef.current?.contains(e.target as Node)) setPickerOpen(false) }
    window.addEventListener('mousedown', close)
    return () => window.removeEventListener('mousedown', close)
  }, [pickerOpen])

  const instance = instances?.find(i => i.id === instanceId) ?? null
  const instanceIdRef = useRef('')
  instanceIdRef.current = instanceId
  const runningGame = instance ? running.find(g => g.instanceId === instance.id) : undefined
  const isRunning = !!runningGame
  // Started, but Minecraft's window isn't there yet: it is still loading.
  const isLoading = runningGame?.usage?.windowOpen === false
  // Minutes without a window: say why that usually happens instead of leaving it at "lädt".
  const loadingMinutes = isLoading && runningGame ? Math.floor((Date.now() - runningGame.startedAt) / 60000) : 0
  // Once the game process is there, the start is done: from here the bar shows loading, then running.
  useEffect(() => { if (isRunning) setProgress(null) }, [isRunning])

  const choose = (id: string) => {
    setInstanceId(id)
    setPickerOpen(false)
    api?.setSetting('lastInstance', id)
  }
  // Started right here; the bar shows the steps. Without an account the start page asks for one.
  const launch = async () => {
    if (!instance) { navigate('/instances'); return }
    const account = await api?.getProfile()
    if (!account && instance.loader !== 'bedrock') { navigate(`/launch?instance=${encodeURIComponent(instance.id)}`); return }
    const [saved, mem] = await Promise.all([api?.getSetting('maxRam'), api?.getSystemMemory()])
    setProgress({ step: 'Vorbereiten', percent: 0 })
    api?.setSetting('lastInstance', instance.id)
    await api?.launchGame({
      version: instance.version,
      loader: instance.loader,
      gameDir: instance.gameDir,
      maxRam: saved || mem?.suggestedMb || 4096,
      instanceId: instance.id,
      injectCrystal: instance.useCrystalClient,
    })
  }

  // At 100 % the start itself is done and the game is loading: no number, it would read as stuck.
  const loading = isRunning ? isLoading : !!progress && progress.percent >= 100
  const label = loading ? 'Lädt …' : isRunning ? 'Läuft' : progress ? `${Math.round(progress.percent)} %` : !instance ? 'Loslegen' : 'Spielen'
  const under = progress && !loading && !isRunning ? progress.step.replace(/\.+$/, '') : instance?.name ?? 'Instanz anlegen'

  return (
    <div className="relative h-full min-h-[560px] overflow-hidden">
      {crash && (
        <CrashDialog
          instanceId={crash.instanceId}
          problems={crash.problems}
          errorText={crash.error}
          account={username}
          onClose={() => setCrash(null)}
          onRelaunch={() => { setCrash(null); launch() }}
        />
      )}
      {PETALS.map(([left, top, delay, size], i) => (
        <i key={i} aria-hidden="true" className="petal absolute bg-crystal-accent-2" style={{ left: `${left}%`, top: `${top}%`, width: size, height: size, animationDelay: `-${delay}s` }} />
      ))}

      {/* You, big, with everything you wear; the lower half fades out behind the button. */}
      <section className="absolute inset-x-0 top-0 bottom-[128px] grid place-items-center">
        <div className="relative w-[460px] h-full max-h-[620px]">
          <div className="figure-light absolute left-1/2 top-1/2 w-[660px] h-[470px] -translate-x-1/2 -translate-y-1/2" aria-hidden="true"
            style={{ background: 'radial-gradient(closest-side, rgb(var(--c-accent) / 0.5), rgb(var(--c-accent) / 0.18) 55%, transparent)' }} />
          <p className="absolute inset-x-0 top-4 z-10 text-center font-pixel font-bold text-[30px] leading-none text-crystal-text">{username}</p>
          {skin.url && (
            // A click goes to the Cosmetics. Under the pointer nothing changes, neither you nor the light nor the pointer.
            <button onClick={() => navigate('/cosmetics')} aria-label="Cosmetics öffnen" className="figure pointer-events-none absolute left-1/2 -translate-x-1/2 top-[52px] w-[600px] h-[min(480px,calc(100%-52px))] overflow-hidden"
              style={{ WebkitMaskImage: 'linear-gradient(#000 66%, transparent 99%)' }}>
              <SkinPreview3D
                plain
                bust
                skinDataUrl={skin.url}
                slim={skin.slim}
                capeUrl={capeUrl}
                hat={findCosmetic('hat', loadout.hat)}
                bandana={findCosmetic('bandana', loadout.bandana)}
                mask={findCosmetic('mask', loadout.mask)}
                wings={findCosmetic('wings', loadout.wings)}
                backpack={findCosmetic('backpack', loadout.backpack)}
                aura={findCosmetic('aura', loadout.aura)}
                pet={findCosmetic('pet', loadout.pet)}
                variants={variants}
                width={600}
                height={480}
              />
              {/* Only the figure itself reacts to the mouse, not the light around it. */}
              <span className="pointer-events-auto absolute left-1/2 top-[70px] bottom-0 w-[250px] -translate-x-1/2" />
            </button>
          )}
          <button onClick={() => navigate('/launch')} className="group absolute z-10 left-[calc(100%+34px)] top-[132px] w-[150px] text-center font-pixel text-[17px] leading-tight text-crystal-muted hover:text-crystal-text">
            {username ? 'Konto hinzufügen' : 'Anmelden'}
            <span aria-hidden="true" className="block text-[92px] leading-[1.1] opacity-70 group-hover:opacity-100">?</span>
          </button>
        </div>
      </section>

      <div className={`absolute left-1/2 bottom-9 w-[320px] -translate-x-1/2 ${instance?.loader === 'rust' ? 'gold' : ''}`} ref={pickerRef}>
        {loadingMinutes >= 3 && (
          <p className="absolute bottom-[calc(100%+12px)] -inset-x-24 px-4 py-3 rounded-[14px] bg-crystal-panel border border-crystal-border text-[13px] leading-snug text-crystal-text">
            Minecraft lädt seit {loadingMinutes} Minuten. Das liegt meist an sehr vielen Mods, an Minecraft-Dateien auf einer alten Festplatte
            oder an einer Mod, die hängt. Unter <button onClick={() => api?.openLogsWindow?.()} className="underline">Logs</button> siehst du, woran es gerade lädt.
          </p>
        )}
        <button onClick={() => launch()} disabled={isRunning || !!progress} className="play-btn w-full h-[78px]">
          {/* While starting, the button fills up. */}
          {progress && !isRunning && <span className="absolute inset-y-0 left-0 bg-white/40 transition-[width] duration-300" style={{ width: `${Math.max(3, progress.percent)}%` }} />}
          <span className="relative block text-[32px] leading-[34px] font-bold">{label}</span>
          <span className="relative block px-4 text-[16px] leading-[18px] opacity-75 truncate">{under}</span>
        </button>
        {!!instances?.length && (
          <button onClick={() => setPickerOpen(o => !o)} aria-expanded={pickerOpen} aria-label="Instanz wählen" title="Instanz wählen"
            className="absolute left-[calc(100%+12px)] top-[17px] w-11 h-11 grid place-items-center rounded-xl text-crystal-muted hover:text-crystal-text hover:bg-crystal-panel">
            <ChevronDown size={22} className={pickerOpen ? 'rotate-180' : ''} />
          </button>
        )}
        {pickerOpen && (
          <div className="absolute inset-x-0 bottom-[calc(100%+10px)] z-40 max-h-80 overflow-y-auto p-1.5 rounded-[14px] bg-crystal-panel border border-crystal-border">
            {instances?.map(i => (
              <button key={i.id} onClick={() => choose(i.id)} aria-pressed={i.id === instanceId} className={`${INSTANCE_ROW} ${i.id === instanceId ? INSTANCE_ON : INSTANCE_OFF}`}>
                <InstanceTile instance={i} />
                <span className="min-w-0">
                  <span className="block truncate text-[14px] font-semibold text-crystal-text">{i.name}</span>
                  <span className="block text-[13px] text-crystal-muted">{i.version} {instanceKind(i)}</span>
                </span>
              </button>
            ))}
            <button onClick={() => navigate('/instances')} className={`${INSTANCE_ROW} ${INSTANCE_OFF} text-[14px] text-crystal-muted`}>
              <span className="w-10 grid place-items-center"><Plus size={18} /></span>Neue Instanz
            </button>
          </div>
        )}
      </div>
    </div>
  )
}

/** Left %, top %, seconds into the fall, size. */
const PETALS = Array.from({ length: 14 }, (_, i) => [(i * 37) % 100, (i * 53) % 80, (i * 7) % 9, i % 3 ? 7 : 11])
