import React, { useEffect, useRef, useState } from 'react'
import { NavLink, useLocation, useNavigate } from 'react-router-dom'
import {
  Play, Library, Shirt, Server, Settings, SquareTerminal, BarChart3, Sparkles, Images, LayoutGrid, UserRound, type LucideIcon,
} from 'lucide-react'
import { BlossomLogo } from '../../theme/logoVariants'

interface NavItem { path: string; icon: LucideIcon; label: string; also?: string }

const MAIN: NavItem[] = [
  { path: '/dashboard', icon: Play, label: 'Spielen', also: '/launch' },
  { path: '/instances', icon: Library, label: 'Instanzen und Mods' },
  { path: '/cosmetics', icon: Shirt, label: 'Cosmetics' },
  { path: '/servers', icon: Server, label: 'Server' },
  { path: '/screenshots', icon: Images, label: 'Screenshots' },
]
const MORE: NavItem[] = [
  { path: '/profile', icon: UserRound, label: 'Dein Profil' },
  { path: '/stats', icon: BarChart3, label: 'Statistik' },
  { path: '/wrapped', icon: Sparkles, label: 'Rückblick' },
]

const api = (window as any).crystal
const isMac = api?.platform === 'darwin'
const noDrag = { WebkitAppRegion: 'no-drag' } as React.CSSProperties

const BOX = 'group relative w-[46px] h-[46px] grid place-items-center rounded-[13px] border'
const ON = 'text-crystal-accent bg-crystal-accent/[0.13] border-crystal-accent/40'
const OFF = 'text-crystal-muted border-transparent hover:text-crystal-text'
const ROW = 'w-full flex items-center gap-3 h-10 px-3 rounded-lg text-[14px] text-left text-crystal-text hover:bg-white/[0.06]'

/** The name beside an icon, on hover and keyboard focus. */
const Name = ({ children }: { children: string }) => (
  <span className="pointer-events-none absolute left-[calc(100%+12px)] z-50 px-2.5 py-1.5 rounded-lg bg-crystal-card border border-crystal-border text-[13px] font-medium text-crystal-text whitespace-nowrap opacity-0 group-hover:opacity-100 group-focus-visible:opacity-100">
    {children}
  </span>
)

/** The strip on the left: the pages you use most as icons, the rest behind "Mehr". */
export function Sidebar() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const [more, setMore] = useState(false)
  const menu = useRef<HTMLDivElement | null>(null)

  useEffect(() => setMore(false), [pathname])
  useEffect(() => {
    if (!more) return
    const away = (e: Event) => { if (e instanceof KeyboardEvent ? e.key === 'Escape' : !menu.current?.contains(e.target as Node)) setMore(false) }
    window.addEventListener('mousedown', away)
    window.addEventListener('keydown', away)
    return () => { window.removeEventListener('mousedown', away); window.removeEventListener('keydown', away) }
  }, [more])

  const item = ({ path, icon: Icon, label, also }: NavItem) => {
    const active = pathname.startsWith(path) || (!!also && pathname.startsWith(also))
    return <NavLink key={path} to={path} aria-label={label} className={`${BOX} ${active ? ON : OFF}`}><Icon size={20} /><Name>{label}</Name></NavLink>
  }

  return (
    <nav className="row-span-2 relative z-40 flex flex-col items-center bg-crystal-rail border-r border-crystal-border select-none"
      style={{ WebkitAppRegion: 'drag' } as React.CSSProperties}>
      <button onClick={() => navigate('/dashboard')} style={noDrag} aria-label="Zur Startseite" className={isMac ? 'pt-10' : 'pt-[17px]'}>
        <BlossomLogo size={42} />
      </button>
      <div className="my-auto pb-10 grid gap-2" style={noDrag}>
        {MAIN.map(item)}
        <div ref={menu} className="relative">
          <button onClick={() => setMore(o => !o)} aria-expanded={more} aria-label="Mehr" className={`${BOX} ${more || MORE.some(m => pathname.startsWith(m.path)) ? ON : OFF}`}>
            <LayoutGrid size={20} />{!more && <Name>Mehr</Name>}
          </button>
          {more && (
            <div className="absolute left-[calc(100%+12px)] top-1/2 -translate-y-1/2 z-50 w-52 p-1.5 rounded-[14px] bg-crystal-panel border border-crystal-border">
              {MORE.map(({ path, icon: Icon, label }) => (
                <NavLink key={path} to={path} className={ROW}><Icon size={18} className="text-crystal-accent" />{label}</NavLink>
              ))}
            </div>
          )}
        </div>
        <button onClick={() => api?.openLogsWindow?.()} aria-label="Logs" className={`${BOX} ${OFF}`}><SquareTerminal size={20} /><Name>Logs</Name></button>
        {item({ path: '/settings', icon: Settings, label: 'Einstellungen' })}
      </div>
    </nav>
  )
}
