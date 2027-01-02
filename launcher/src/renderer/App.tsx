import React, { useEffect } from 'react'
import { EquippedCosmetics, syncLoadoutToGame } from './data/cosmetics'
import { fillCapeCache } from './data/capeCache'
import { loadGifts } from './store/giftStore'
import { syncCatalogToGame, loadEmoteWheel, loadVariants } from './data/gameCatalog'
import { Routes, Route, Navigate, useNavigate, useLocation } from 'react-router-dom'
import { TitleBar } from './components/ui/TitleBar'
import { Sidebar } from './components/sidebar/Sidebar'
import { Header } from './components/sidebar/Header'
import { FriendsRail } from './components/sidebar/FriendsRail'
import { Dashboard } from './components/pages/Dashboard'
import { Launch } from './components/pages/Launch'
import { Instances } from './components/pages/Instances'
import { Cosmetics } from './components/pages/Cosmetics'
import { Logs } from './components/pages/Logs'
import { Screenshots } from './components/pages/Screenshots'
import { Stats } from './components/pages/Stats'
import { Profile } from './components/pages/Profile'
import { Wrapped } from './components/pages/Wrapped'
import { Servers } from './components/pages/Servers'
import { Friends } from './components/pages/Friends'
import { News } from './components/pages/News'
import { Settings } from './components/pages/Settings'
import { NotificationContainer } from './components/ui/Notifications'
import { BlossomLogo } from './theme/logoVariants'
import { UpdateBanner } from './components/ui/UpdateBanner'
import { QuickSearch } from './components/ui/QuickSearch'
import { CrashWatch } from './components/ui/CrashWatch'
import { WhatsNew } from './components/ui/WhatsNew'

export default function App() {
  const navigate = useNavigate()
  const location = useLocation()
  // The logs window (the sidebar's Logs button) is this same page with ?popout=1: just the logs.
  const popout = new URLSearchParams(location.search).get('popout') === '1'
  // A desktop shortcut: open the start page on that instance and start it.
  useEffect(() => (window as any).crystal?.on('app:quickLaunch', (id: string, join?: string) => {
    navigate(`/launch?instance=${encodeURIComponent(id)}&autostart=1${join ? '&join=' + encodeURIComponent(join) : ''}`)
  }), [navigate])

  // Someone gave this player cosmetics, or took them away: the running game's menu follows.
  useEffect(() => (window as any).crystal?.on('cosmetics:gifts', async () => {
    const api = (window as any).crystal
    await loadGifts()
    const l: EquippedCosmetics | null = await api?.getLoadout()
    if (l) syncLoadoutToGame(l, await loadVariants())
    const rank = await api?.getRank?.()
    if (rank) await syncCatalogToGame(rank)
  }), [])

  // Equipped cosmetics reach the game even if the Cosmetics page is never opened.
  useEffect(() => {
    const api = (window as any).crystal
    ;(async () => {
      // Whatever was put on in the in-game menu since last time becomes the launcher's loadout.
      await api?.adoptGameSelection?.().catch(() => false)
      await loadGifts()
      const l: EquippedCosmetics | null = await api?.getLoadout()
      if (l) {
        syncLoadoutToGame(l, await loadVariants())
        // Which built-in cape you wear, for other Blossom players (uploaded ones stay private).
        api?.syncCapeId(l.cape?.startsWith('builtin:') ? l.cape.slice('builtin:'.length) : null)
      }
      api?.syncEmoteWheel?.(await loadEmoteWheel())
      const rank = await api?.getRank?.()
      if (rank) await syncCatalogToGame(rank)
    })().catch(() => {})
    // Pictures of every built-in cape for showing other players' capes; once
    // per launcher version, a little after start so it doesn't slow it down.
    const timer = setTimeout(() => { fillCapeCache().catch(() => {}) }, 8000)
    return () => clearTimeout(timer)
  }, [])

  if (popout) {
    return (
      <div className="relative flex flex-col h-full bg-crystal-bg">
        <TitleBar />
        <main className="flex-1 overflow-y-auto overflow-x-hidden"><Logs /></main>
        <NotificationContainer />
      </div>
    )
  }

  return (
    <div className="relative grid h-full bg-crystal-bg grid-cols-[76px_minmax(0,1fr)_76px] grid-rows-[76px_minmax(0,1fr)]">
      <Sidebar />
      <Header />
      {/* The start page has its own light around the player. */}
      {!location.pathname.startsWith('/dashboard') && (
        <div aria-hidden="true" className="page-glow absolute inset-y-0 right-0 left-[76px] pointer-events-none overflow-hidden">
          <BlossomLogo size={620} className="absolute -right-44 -top-44 rotate-[14deg] opacity-[0.06]" />
        </div>
      )}
      <main className="col-start-2 row-start-2 relative min-h-0 overflow-y-auto overflow-x-hidden" id="main">
        <Routes>
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="/dashboard" element={<Dashboard />} />
          <Route path="/launch" element={<Launch />} />
          <Route path="/instances" element={<Instances />} />
          <Route path="/servers" element={<Servers />} />
          <Route path="/cosmetics" element={<Cosmetics />} />
          <Route path="/logs" element={<Logs />} />
          <Route path="/screenshots" element={<Screenshots />} />
          <Route path="/stats" element={<Stats />} />
          <Route path="/profile" element={<Profile />} />
          <Route path="/profile/:who" element={<Profile />} />
          <Route path="/wrapped" element={<Wrapped />} />
          <Route path="/friends" element={<Friends />} />
          <Route path="/news" element={<News />} />
          <Route path="/settings" element={<Settings />} />
        </Routes>
      </main>
      <FriendsRail />
      <NotificationContainer />
      <UpdateBanner />
      <WhatsNew />
      <CrashWatch />
      <QuickSearch />
    </div>
  )
}
