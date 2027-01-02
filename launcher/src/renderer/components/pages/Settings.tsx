import { chooseLanguage, getLanguage, locale } from '@/i18n'
import { useSearchParams } from 'react-router-dom'
import React, { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { Check, Lock, Search } from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { useThemeStore, applyCursor, CUSTOM_KEYS, CUSTOM_DEFAULT, CustomColors, applyCustomColors, loadCustomColors, refreshWallpaper } from '../../store/themeStore'
import { themes } from '../../theme/themes'
import { nameColor, RANKS, RankId, RANK_ORDER, lockLabel, canUseTheme, hasPerks } from '../../data/ranks'
import { BUILTIN_CAPES } from '../../data/capes'
import { COSMETICS_BY_SLOT } from '../../data/cosmetics'
import { RankBadge } from '../ui/RankBadge'
import { Page, PageHeader, Section, Field, Switch } from '../ui/Page'
import { displayVersion } from '../../data/displayVersion'
import { GiftsSection } from '../ui/GiftsSection'
import { ClientImportPanel } from '../ui/ClientImportPanel'

const api = (window as any).crystal

const CUSTOM_LABELS: Record<(typeof CUSTOM_KEYS)[number], string> = {
  bg: 'Hintergrund', panel: 'Flächen', card: 'Karten', border: 'Ränder',
  accent: 'Akzent', 'accent-2': 'Akzent 2', text: 'Text', muted: 'Nebentext',
}

/** The switch above the colours: take them from the desktop picture. Off goes back to the theme from before. */
function ThemeSync() {
  const theme = useThemeStore(s => s.theme), setTheme = useThemeStore(s => s.setTheme)
  const on = theme === 'wallpaper'
  const before = useRef('blossom')
  if (!on) before.current = theme
  return (
    <div className="mb-4">
      <button role="switch" aria-checked={on} onClick={() => setTheme(on ? before.current : 'wallpaper')}
        className={`flex w-full items-center gap-4 rounded-[14px] p-4 text-left nexora-ease ${on ? 'bg-crystal-accent/[0.16]' : 'bg-white/[0.04] hover:bg-white/[0.07]'}`}>
        <span className="min-w-0 flex-1">
          <span className="block text-[15px] font-semibold text-crystal-text">Theme Sync</span>
          <span className="block text-[13px] text-crystal-muted">Nimmt die Farben von deinem Hintergrundbild, auch aus Wallpaper Engine.</span>
        </span>
        <span className={`relative h-6 w-11 shrink-0 rounded-full nexora-ease ${on ? 'bg-crystal-accent' : 'bg-white/[0.14]'}`}>
          <span className={`absolute top-1 h-4 w-4 rounded-full bg-white nexora-ease ${on ? 'left-6' : 'left-1'}`} />
        </span>
      </button>
      {on && <WallpaperThemeInfo />}
    </div>
  )
}

/** Which desktop picture the colours come from. */
function WallpaperThemeInfo() {
  const wallpaper = useThemeStore(s => s.wallpaper)
  const reload = async () => {
    if (!await refreshWallpaper(true)) notify({ type: 'error', message: 'Kein Hintergrundbild gefunden, das sich lesen lässt.' })
  }
  return (
    <div className="mt-4 flex items-center gap-4 rounded-[12px] bg-white/[0.04] p-3">
      {wallpaper
        ? <img src={wallpaper.image} alt="" className="h-16 w-28 shrink-0 rounded-[8px] object-cover" />
        : <span className="h-16 w-28 shrink-0 rounded-[8px] bg-white/[0.05]" />}
      <div className="min-w-0 flex-1">
        <p className="truncate text-[14px] font-medium text-crystal-text">{wallpaper?.title ?? 'Kein Bild gefunden'}</p>
        <p className="text-[13px] text-crystal-muted">
          {wallpaper?.source === 'engine' ? 'Aus Wallpaper Engine. ' : ''}Wechselt das Bild, wechseln die Farben hier und im Spiel mit.
        </p>
      </div>
      <button onClick={reload} className="crystal-btn-ghost border border-crystal-border text-crystal-text text-xs shrink-0">Neu lesen</button>
    </div>
  )
}

/** Colour pickers for the custom theme; every change shows at once and is saved. */
function CustomThemeEditor() {
  const [colors, setColors] = useState<CustomColors | null>(null)
  useEffect(() => { loadCustomColors().then(setColors) }, [])
  if (!colors) return null
  const change = (next: CustomColors) => {
    setColors(next)
    applyCustomColors(next)
    api?.setSetting('customTheme', next)
  }
  return (
    <div className="mt-4 pt-4 border-t border-crystal-border">
      <div className="flex items-center justify-between mb-2.5">
        <p className="text-[13px] font-semibold text-crystal-text">Deine Farben</p>
        <button onClick={() => change({ ...CUSTOM_DEFAULT })} className="text-xs text-crystal-muted hover:text-crystal-text">Zurücksetzen</button>
      </div>
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
        {CUSTOM_KEYS.map(key => (
          <label key={key} className="flex items-center gap-2 rounded-md bg-crystal-panel px-2 py-1.5 cursor-pointer">
            <input
              type="color"
              value={colors[key]}
              onChange={e => change({ ...colors, [key]: e.target.value })}
              className="w-7 h-7 rounded border-0 bg-transparent p-0 cursor-pointer"
              aria-label={CUSTOM_LABELS[key]}
            />
            <span className="text-xs text-crystal-text">{CUSTOM_LABELS[key]}</span>
          </label>
        ))}
      </div>
    </div>
  )
}

const TABS = [
  { id: 'game', label: 'Spiel' },
  { id: 'look', label: 'Farben' },
  { id: 'import', label: 'Umziehen' },
  { id: 'links', label: 'Verbindungen' },
  { id: 'account', label: 'Konto' },
  { id: 'about', label: 'Über Blossom' },
] as const

export function Settings() {
  const [tab, setTab] = useState<(typeof TABS)[number]['id']>('game')
  // The quick search opens a certain tab with ?tab=.
  const [params] = useSearchParams()
  useEffect(() => { const wanted = TABS.find(t => t.id === params.get('tab')); if (wanted) setTab(wanted.id) }, [params])
  const [query, setQuery] = useState('')
  const [hits, setHits] = useState(1)
  const list = useRef<HTMLDivElement | null>(null)
  const search = query.trim().toLowerCase()
  const shows = (id: (typeof TABS)[number]['id']) => !!search || tab === id
  // The search reads what stands on the page, so it finds settings in either language.
  useLayoutEffect(() => {
    const has = (el: Element | null | undefined, words = '') => !search || `${el?.textContent} ${words}`.toLowerCase().includes(search)
    const show = (el: Element, on: boolean) => { (el as HTMLElement).style.display = on ? '' : 'none' }
    let found = 0
    list.current?.querySelectorAll('[data-settings]').forEach(section => {
      const rows = [...section.querySelectorAll('[data-setting]')]
      const whole = has(rows.length ? section.querySelector('h2') : section, section.getAttribute('data-settings') ?? '')
      const left = rows.filter(row => { const on = whole || has(row, row.getAttribute('data-setting') ?? ''); show(row, on); return on }).length
      const on = whole || left > 0
      show(section, on)
      if (on) found++
    })
    setHits(found)
  })
  const { theme, setTheme } = useThemeStore()
  const [rank, setRankState] = useState<RankId>('member')
  const [maxRam, setMaxRam] = useState(4096)
  const [discordEnabled, setDiscordEnabled] = useState(true)
  const [discordConnected, setDiscordConnected] = useState(false)
  const [discordConfigured, setDiscordConfigured] = useState(true)
  const [versions, setVersions] = useState<{ launcher?: string; client?: string | null }>({})
  const [crystalVersions, setCrystalVersions] = useState<string[] | null>(null)
  const [dataRoot, setDataRoot] = useState<{ current?: string; default?: string }>({})
  const [systemMb, setSystemMb] = useState<number | null>(null)
  const [minimizeOnLaunch, setMinimizeOnLaunch] = useState(false)
  const [ownCursor, setOwnCursor] = useState(true)
  const [autoRam, setAutoRam] = useState(true)
  const [lowStutterGc, setLowStutterGc] = useState(false)
  const [autoWorldBackup, setAutoWorldBackup] = useState(false)
  const [sharedSettings, setSharedSettings] = useState(true)
  const [autoPerformancePack, setAutoPerformancePack] = useState(true)

  useEffect(() => {
    api?.getSetting('minimizeOnLaunch').then((v: boolean | undefined) => setMinimizeOnLaunch(v === true))
    api?.getSetting('ownCursor').then((v: boolean | undefined) => setOwnCursor(v !== false))
    api?.getSetting('autoRam').then((v: boolean | undefined) => setAutoRam(v !== false))
    api?.getSetting('lowStutterGc').then((v: boolean | undefined) => setLowStutterGc(v === true))
    api?.getSetting('sharedSettings').then((v: boolean | undefined) => setSharedSettings(v !== false))
    api?.getSetting('autoWorldBackup').then((v: boolean | undefined) => setAutoWorldBackup(v === true))
    api?.getSetting('autoPerformancePack').then((v: boolean | undefined) => setAutoPerformancePack(v !== false))
    api?.getDataRoot().then((r: { current: string; default: string }) => r && setDataRoot(r))
    api?.getVersionInfo().then((v: { launcher: string; client: string | null }) => v && setVersions(v))
    api?.getVersionOptions?.().then((list: { id: string; crystal: boolean }[]) =>
      setCrystalVersions((list || []).filter(o => o.crystal).map(o => o.id)))
    api?.isDiscordEnabled().then((v: boolean) => setDiscordEnabled(!!v))
    api?.isDiscordConnected().then((v: boolean) => setDiscordConnected(!!v))
    api?.isDiscordConfigured().then((v: boolean) => setDiscordConfigured(!!v))
    api?.getRank().then(setRankState)
    Promise.all([api?.getSetting('maxRam'), api?.getSystemMemory()]).then(([saved, mem]: [number | undefined, { totalMb: number; suggestedMb: number } | undefined]) => {
      if (mem) setSystemMb(mem.totalMb)
      if (saved) setMaxRam(saved)
      else if (mem) setMaxRam(mem.suggestedMb)
    })
  }, [])

  async function pickDataRoot() {
    const result = await api?.pickDataRoot()
    if (!result) return
    if (!result.ok) {
      notify({ type: 'error', title: 'Ordner nicht nutzbar', message: result.error || 'Kein Schreibzugriff' })
      return
    }
    setDataRoot(prev => ({ ...prev, current: result.path }))
    notify({ type: 'success', message: 'Speicherort geändert' })
  }

  async function resetDataRoot() {
    const current = await api?.resetDataRoot()
    setDataRoot(prev => ({ ...prev, current }))
  }

  async function toggleDiscord(v: boolean) {
    const next = await api?.setDiscordEnabled(v)
    setDiscordEnabled(!!next)
    api?.isDiscordConnected().then((c: boolean) => setDiscordConnected(!!c))
  }

  return (
    <Page>
      <PageHeader title="Einstellungen" description="Änderungen werden sofort gespeichert." />

      <div className="grid grid-cols-[176px_minmax(0,1fr)] gap-8 items-start">
      <nav className="sticky top-3 grid gap-1" aria-label="Bereiche">
        <label className="mb-2 flex items-center gap-2 h-10 px-3 rounded-[12px] bg-crystal-card border border-crystal-border focus-within:border-crystal-accent/60">
          <Search size={16} className="shrink-0 text-crystal-muted" />
          <input value={query} onChange={e => setQuery(e.target.value)} onKeyDown={e => { if (e.key === 'Escape') setQuery('') }}
            placeholder="Suchen" aria-label="Einstellungen durchsuchen" className="w-full min-w-0 bg-transparent text-[14px] text-crystal-text outline-none placeholder:text-crystal-muted" />
        </label>
        {TABS.map(t => (
          <button key={t.id} onClick={() => { setTab(t.id); setQuery('') }} aria-current={!search && tab === t.id ? 'page' : undefined}
            className={`h-11 px-4 rounded-[12px] text-left text-[15px] nexora-ease ${!search && tab === t.id
              ? 'bg-crystal-accent/[0.16] text-crystal-text font-semibold' : 'text-crystal-muted hover:text-crystal-text'}`}>
            {t.label}
          </button>
        ))}
      </nav>
      <div ref={list} className="min-w-0">

      {shows('look') && <Section title="Sprache" words="language english deutsch" description="Gilt für den Launcher und fürs Spiel ab dem nächsten Start.">
        <Field label="Sprache">
          <div className="flex gap-1.5" role="group" aria-label="Sprache" translate="no">
            {([['en', 'English'], ['de', 'Deutsch']] as const).map(([id, name]) => (
              <button key={id} lang={id} aria-pressed={getLanguage() === id} onClick={() => getLanguage() !== id && chooseLanguage(id)}
                className={`h-9 rounded-[10px] px-4 text-[14px] nexora-ease ${getLanguage() === id ? 'bg-crystal-accent/[0.16] font-semibold text-crystal-text' : 'bg-white/[0.05] text-crystal-muted hover:text-crystal-text'}`}>
                {name}
              </button>
            ))}
          </div>
        </Field>
      </Section>}

      {shows('look') && <Section title="Farben" words="farbe theme design colour color wallpaper" description="Gelten für den Launcher und das Menü im Spiel.">
        <div className="p-4">
          <ThemeSync />
          <div className="grid grid-cols-3 gap-1.5">
            {themes.filter(t => t.id !== 'wallpaper').map(t => {
              const locked = !canUseTheme(rank, t.requiredRank)
              const active = theme === t.id
              return (
                <button
                  key={t.id}
                  onClick={() => {
                    if (locked) {
                      notify({ type: 'info', message: `${t.name} gibt es ab ${lockLabel(t.requiredRank!)}.` })
                      return
                    }
                    setTheme(t.id)
                  }}
                  aria-pressed={active}
                  className={`flex items-center gap-3 rounded-[12px] px-3 py-2.5 text-left nexora-ease ${
                    active ? 'bg-crystal-accent/[0.16]' : 'hover:bg-white/[0.05]'
                  } ${locked ? 'cursor-not-allowed' : ''}`}
                >
                  <span
                    className={`w-7 h-7 shrink-0 rounded-full ${locked ? 'opacity-40' : ''}`}
                    style={{ background: `linear-gradient(135deg, ${t.preview[0]} 50%, ${t.preview[1]} 50%)` }}
                  />
                  <span className={`flex-1 min-w-0 truncate text-[14px] ${locked ? 'text-crystal-muted' : 'text-crystal-text'}`}>{t.name}</span>
                  {active && <Check size={15} className="text-crystal-accent shrink-0" />}
                  {locked && <Lock size={13} className="text-crystal-muted shrink-0" />}
                </button>
              )
            })}
          </div>
          {theme === 'custom' && <CustomThemeEditor />}
        </div>
      </Section>}

      {shows('game') && <Section title="Spiel">
        <Field
          label="Arbeitsspeicher für Minecraft"
          words="ram memory speicher"
          hint={systemMb
            ? `Gilt für jede Instanz. Dein PC hat ${(systemMb / 1024).toLocaleString(locale(), { maximumFractionDigits: 0 })} GB. Mehr als die Hälfte davon bringt meist nichts.`
            : 'Gilt für jede Instanz. Mehr als die Hälfte deines System-RAMs bringt meist nichts.'}
          stacked
        >
          <div className="flex items-center gap-4">
            <input
              type="range"
              min={1024} max={systemMb ? Math.max(2048, Math.floor(systemMb * 0.85 / 512) * 512) : 16384} step={512}
              value={maxRam}
              onChange={e => setMaxRam(Number(e.target.value))}
              onPointerUp={e => api?.setSetting('maxRam', Number((e.target as HTMLInputElement).value))}
              onKeyUp={e => api?.setSetting('maxRam', Number((e.target as HTMLInputElement).value))}
              aria-label="Arbeitsspeicher in MB"
              className="flex-1 accent-crystal-accent cursor-pointer"
            />
            <span className={`w-16 text-right text-[13px] tabular ${systemMb && maxRam > systemMb * 0.6 ? 'text-crystal-warning' : 'text-crystal-text'}`}>
              {(maxRam / 1024).toLocaleString(locale(), { maximumFractionDigits: 1 })} GB
            </span>
          </div>
        </Field>

        <Field
          label="RAM automatisch anpassen"
          hint="Ist Windows beim Start knapp an freiem Speicher, startet Minecraft mit weniger RAM, statt abzustürzen. Aus: Es wird immer genau der eingestellte Wert genommen."
        >
          <Switch
            checked={autoRam}
            onChange={v => { setAutoRam(v); api?.setSetting('autoRam', v) }}
            label="RAM automatisch anpassen"
          />
        </Field>

        <Field
          label="Gleiche Einstellungen in allen Instanzen"
          hint="Was du in einer Instanz änderst, gilt beim nächsten Start auch in den anderen: Tasten, Sound, Maus, Module, HUD, Profile und Grafik. Grafik teilen sich normale und Lite-Instanzen getrennt, damit Lite schnell bleibt. Resource Packs, Shader und die Serverliste sind auch überall da. Mods und Welten bleiben, wo sie sind."
        >
          <Switch
            checked={sharedSettings}
            onChange={v => { setSharedSettings(v); api?.setSetting('sharedSettings', v) }}
            label="Gleiche Einstellungen in allen Instanzen"
          />
        </Field>

        <Field
          label="Welten vor jedem Start sichern"
          hint="Jede Einzelspieler-Welt, die du seit ihrem letzten Backup gespielt hast, wird vor dem Start kopiert. Fünf Stände pro Welt, Welten über 1 GB werden übersprungen. Wiederherstellen kannst du bei der Instanz."
        >
          <Switch
            checked={autoWorldBackup}
            onChange={v => { setAutoWorldBackup(v); api?.setSetting('autoWorldBackup', v) }}
            label="Welten vor jedem Start sichern"
          />
        </Field>

        <Field
          label="Weniger Ruckler (ZGC)"
          words="lag fps stutter"
          hint="Java räumt den Speicher dann nebenher auf statt in kurzen Pausen, dadurch fallen kleine Hänger weg. Braucht etwas mehr RAM. Ab Minecraft 1.20.5."
        >
          <Switch
            checked={lowStutterGc}
            onChange={v => { setLowStutterGc(v); api?.setSetting('lowStutterGc', v) }}
            label="Weniger Ruckler (ZGC)"
          />
        </Field>

        <Field
          label="Eigener Mauszeiger"
          words="cursor maus mouse"
          hint="Im Launcher hat die Maus einen Blossom-Zeiger, über Knöpfen mit Blüte. Aus: der normale Zeiger von Windows."
        >
          <Switch
            checked={ownCursor}
            onChange={v => { setOwnCursor(v); applyCursor(v); api?.setSetting('ownCursor', v) }}
            label="Eigener Mauszeiger"
          />
        </Field>

        <Field
          label="Launcher beim Spielstart minimieren"
          hint="Der Launcher braucht im Hintergrund kaum Leistung. Das hilft vor allem auf schwächeren PCs. Nach dem Spiel kommt er wieder nach vorne."
        >
          <Switch
            checked={minimizeOnLaunch}
            onChange={v => { setMinimizeOnLaunch(v); api?.setSetting('minimizeOnLaunch', v) }}
            label="Launcher beim Spielstart minimieren"
          />
        </Field>

        <Field
          label="Performance-Mods automatisch installieren"
          hint="Beim ersten Start einer Blossom-Instanz kommen Sodium, Lithium, FerriteCore, EntityCulling und ImmediatelyFast dazu. Das bringt vor allem bei hoher Sichtweite und unter Tage viel mehr FPS. Mods, die du danach entfernst, bleiben entfernt."
        >
          <Switch
            checked={autoPerformancePack}
            onChange={v => { setAutoPerformancePack(v); api?.setSetting('autoPerformancePack', v) }}
            label="Performance-Mods automatisch installieren"
          />
        </Field>

        <Field
          label="Speicherort für Spieldateien"
          words="ordner folder pfad path"
          hint="Neue Instanzen, Java und Downloads landen hier. Bestehende Instanzen bleiben, wo sie sind. Es wird nichts verschoben oder gelöscht."
          stacked
        >
          <div className="flex items-center gap-2">
            <code
              title={dataRoot.current}
              className="flex-1 min-w-0 truncate font-mono text-xs px-2.5 py-2 rounded-md bg-crystal-bg/60 border border-crystal-border text-crystal-text select-text"
            >
              {dataRoot.current || '…'}
            </code>
            <button onClick={pickDataRoot} className="crystal-btn-ghost border border-crystal-border text-crystal-text text-xs">
              Ändern
            </button>
            {dataRoot.current && dataRoot.current !== dataRoot.default && (
              <button onClick={resetDataRoot} className="crystal-btn-ghost text-xs">Zurücksetzen</button>
            )}
          </div>
          <div className="mt-2">
            <button onClick={() => api?.openTrashFolder()} className="text-xs text-crystal-muted hover:text-crystal-text">
              Papierkorb öffnen (entfernte Instanzen)
            </button>
          </div>
        </Field>
      </Section>}

      {tab === 'import' && !search && <ClientImportPanel />}
      {search && <Section title="Umziehen">
        <Field label="Von einem anderen Client umziehen" hint="Lunar, Feather, Dawn, OneClient, NoRisk oder Badlion">
          <button onClick={() => { setTab('import'); setQuery('') }} className="crystal-btn-ghost border border-crystal-border text-crystal-text text-xs">Öffnen</button>
        </Field>
      </Section>}

      {shows('links') && <><Section title="Verbindungen">
        <Field
          label="Discord-Status"
          hint={!discordConfigured
            ? 'Funktioniert derzeit nicht.'
            : discordConnected
              ? 'Zeigt Freunden auf Discord, dass du Blossom spielst, mit Version und Server. Private Server erscheinen nur als Multiplayer.'
              : 'Discord wurde nicht gefunden. Der Status erscheint, sobald Discord läuft.'}
        >
          {discordConfigured && <Switch checked={discordEnabled} onChange={toggleDiscord} label="Discord-Status" />}
        </Field>
      </Section>

      </>}

      {shows('account') && <><Section title="Konto">
        <Field label="Rang" hint="Ränge vergibt das Blossom-Team. Selbst setzen lässt sich keiner.">
          {rank === 'member'
            ? <span className="text-[13px] text-crystal-muted">Member</span>
            : <RankBadge rank={rank} size="md" />}
        </Field>
      </Section>

      <CrystalPlusSection unlocked={hasPerks(rank)} />

      {!search && rank === 'owner' && <RankManagementSection />}
      {!search && (rank === 'owner' || rank === 'co_owner') && <GiftsSection />}

      </>}

      {shows('about') && <Section title="Über Blossom">
        <Field label="Launcher"><span className="font-mono text-xs text-crystal-text">{versions.launcher ? displayVersion(versions.launcher) : '…'}</span></Field>
        <Field label="Client-Mod"><span className="font-mono text-xs text-crystal-text">{versions.client ? displayVersion(versions.client) : 'nicht gebündelt'}</span></Field>
        <Field label="Minecraft"><span className="font-mono text-xs text-crystal-text">1.8.9 bis 26.4.1</span></Field>
        <Field label="Blossom-Module auf">
          <span className="font-mono text-xs text-crystal-text">
            {crystalVersions === null ? '…' : crystalVersions.length ? crystalVersions.join(', ') : 'keiner Version'}
          </span>
        </Field>
      </Section>}
      {search && hits === 0 && <p className="py-10 text-center text-[15px] text-crystal-muted">Keine Einstellung gefunden.</p>}
      </div>
      </div>
    </Page>
  )
}

interface RankGrant {
  username: string
  rank: RankId
  grantedAt: number
  expiresAt?: number
  /** Tester, on top of the rank: may try test features. */
  tester?: boolean
  /** Early Access, on top of the rank: gets updates that only go to these players. */
  early?: boolean
}

const MARKS = [
  { id: 'tester', label: 'Tester', hint: 'Darf Test-Funktionen ausprobieren, zusätzlich zu seinem Rang' },
  { id: 'early', label: 'Early Access', hint: 'Bekommt Updates, die nur für Early Access hochgeladen werden, zusätzlich zu seinem Rang' },
] as const

const GRANT_DURATIONS: { label: string; ms: number | undefined }[] = [
  { label: 'Dauerhaft', ms: undefined },
  { label: '1 Tag', ms: 24 * 60 * 60 * 1000 },
  { label: '1 Woche', ms: 7 * 24 * 60 * 60 * 1000 },
  { label: '1 Monat', ms: 30 * 24 * 60 * 60 * 1000 },
]

/** What Blossom+ actually unlocks. Counts come from the real data, so the list can't drift from what ships. */
function CrystalPlusSection({ unlocked }: { unlocked: boolean }) {
  const plusThemes = themes.filter(t => t.requiredRank === 'crystal_plus').length
  const plusCapes = BUILTIN_CAPES.filter(c => c.requiredRank === 'crystal_plus').length
  const plusCosmetics = Object.values(COSMETICS_BY_SLOT).flat().filter(c => c.requiredRank === 'crystal_plus').length

  const perks: { title: string; detail: string }[] = [
    { title: `${plusThemes} Themes`, detail: 'Für Launcher und Client-Menü.' },
    { title: `${plusCapes} Capes`, detail: 'Handgezeichnet, im Spiel sichtbar.' },
    { title: `${plusCosmetics} Cosmetics`, detail: 'Hüte, Masken, Flügel und mehr, auch im Spiel.' },
    { title: 'Hauptmenü', detail: 'Blossom+-Abzeichen neben deinem Namen und ein Logo mit wechselnder Farbe.' },
  ]

  return (
    <Section
      title="Blossom+"
      description={unlocked
        ? 'Alles hier ist für dich freigeschaltet.'
        : 'Blossom+ ist rein kosmetisch: Capes, Cosmetics und Themes. Alle Module und Emotes sind für jeden frei.'}
    >
      <ul className="divide-y divide-crystal-border">
        {perks.map(p => (
          <li key={p.title} className="flex items-start gap-3 px-4 py-2.5">
            {unlocked
              ? <Check size={14} className="mt-0.5 shrink-0 text-crystal-accent" />
              : <Lock size={13} className="mt-0.5 shrink-0 text-crystal-muted" />}
            <span className="min-w-0">
              <span className="block text-[13px] text-crystal-text">{p.title}</span>
              <span className="block text-xs text-crystal-muted">{p.detail}</span>
            </span>
          </li>
        ))}
      </ul>
    </Section>
  )
}

/**
 * Owner-only. Every action here is re-checked in the main process (see
 * ipc.ts); hiding the panel from other ranks is a convenience, not the
 * security boundary.
 */
function RankManagementSection() {
  const [grants, setGrants] = useState<RankGrant[]>([])
  const [username, setUsername] = useState('')
  const [pickedRank, setPickedRank] = useState<RankId>('crystal_plus')
  const [pickedDuration, setPickedDuration] = useState<number | undefined>(undefined)
  const [saving, setSaving] = useState(false)

  function refresh() {
    api?.listRankGrants().then((list: RankGrant[]) => setGrants(list || []))
  }

  useEffect(refresh, [])

  /** Runs a change on the server and says so when it didn't get there: then nothing was changed anywhere. */
  async function change(call: Promise<{ ok: boolean; error?: string }> | undefined, done: string) {
    setSaving(true)
    const result = await Promise.resolve(call).catch(() => undefined)
    setSaving(false)
    if (!result?.ok) {
      notify({ type: 'error', title: 'Rang nicht gespeichert', message: result?.error || 'Unbekannter Fehler' })
      return false
    }
    notify({ type: 'success', message: done })
    refresh()
    return true
  }

  async function grant() {
    const name = username.trim()
    if (name && await change(api?.grantRank(name, pickedRank, pickedDuration), `${RANKS[pickedRank].label} an ${name} vergeben`)) setUsername('')
  }

  async function setMark(name: string, mark: typeof MARKS[number], on: boolean) {
    const ok = await change(api?.setRankMark(name, mark.id, on), on ? `${name} hat jetzt ${mark.label}` : `${name} hat ${mark.label} nicht mehr`)
    if (ok && name === username.trim()) setUsername('')
  }

  const revoke = (name: string) => change(api?.revokeRankGrant(name), `${name} hat keinen Rang mehr`)

  const grantableRanks = RANK_ORDER.filter(r => r !== 'owner')

  return (
    <Section
      title="Ränge verwalten"
      description="Ein Rang gilt sofort für alle. Wer den Launcher offen hat, bekommt ihn direkt, alle anderen beim nächsten Start."
    >
      <div className="p-4 grid grid-cols-[minmax(0,1fr)_auto_auto_auto_auto_auto] gap-2">
        <input
          value={username}
          onChange={e => setUsername(e.target.value)}
          onKeyDown={e => e.key === 'Enter' && grant()}
          placeholder="Spielername"
          aria-label="Spielername"
          className="crystal-input text-[13px]"
        />
        <select value={pickedRank} onChange={e => setPickedRank(e.target.value as RankId)} className="crystal-input text-[13px]" aria-label="Rang">
          {grantableRanks.map(r => <option key={r} value={r}>{RANKS[r].label}</option>)}
        </select>
        <select
          value={pickedDuration ?? ''}
          onChange={e => setPickedDuration(e.target.value ? Number(e.target.value) : undefined)}
          className="crystal-input text-[13px]"
          aria-label="Dauer"
        >
          {GRANT_DURATIONS.map(d => <option key={d.label} value={d.ms ?? ''}>{d.label}</option>)}
        </select>
        <button onClick={grant} disabled={saving || !username.trim()} className="crystal-btn-primary text-[13px] disabled:opacity-50">
          Vergeben
        </button>
        {MARKS.map(m => (
          <button
            key={m.id}
            onClick={() => setMark(username.trim(), m, true)}
            disabled={saving || !username.trim()}
            title={m.hint}
            className="crystal-btn-ghost text-[13px] disabled:opacity-50"
          >
            {m.label}
          </button>
        ))}
      </div>

      {grants.length === 0 ? (
        <p className="px-4 py-3 text-xs text-crystal-muted">Noch keine Ränge vergeben.</p>
      ) : (
        grants.map(g => (
          <div key={g.username} className="flex items-center gap-3 px-4 py-2.5">
            <RankBadge rank={g.rank} size="sm" />
            <span className="flex-1 min-w-0 text-[13px] text-crystal-text truncate" style={{ color: nameColor(g.rank) }}>{g.username}</span>
            {MARKS.map(m => (
              <button
                key={m.id}
                onClick={() => setMark(g.username, m, !g[m.id])}
                aria-pressed={!!g[m.id]}
                title={g[m.id] ? `${m.label} entziehen` : m.hint}
                className={`text-[11px] px-2 py-0.5 rounded-full border transition-colors ${g[m.id]
                  ? 'border-crystal-accent text-crystal-accent'
                  : 'border-crystal-border text-crystal-muted hover:text-crystal-text'}`}
              >
                {m.label}
              </button>
            ))}
            <span className="text-xs text-crystal-muted tabular">
              {g.expiresAt ? `bis ${new Date(g.expiresAt).toLocaleDateString(locale())}` : 'dauerhaft'}
            </span>
            <button onClick={() => revoke(g.username)} className="text-xs text-crystal-muted hover:text-crystal-danger">
              Entziehen
            </button>
          </div>
        ))
      )}
    </Section>
  )
}
