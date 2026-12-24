import React, { useEffect, useState } from 'react'
import { BlossomTile } from '../../theme/logoVariants'
import { WindowControls } from './TitleBar'

const api = (window as any).crystal

/**
 * A beta only opens for players with the Early Access role on Discord: this
 * stands in front of the launcher until that is checked. Normal versions pass
 * straight through (main/auth/EarlyAccess.ts).
 */
export function EarlyGate({ children }: { children: React.ReactNode }) {
  const [ok, setOk] = useState<boolean | null>(null)
  const [asked, setAsked] = useState(false)

  // null is the website's demo, where there is nothing to check.
  useEffect(() => { api.betaAccess().then((r: boolean | null) => setOk(r ?? true), () => setOk(false)) }, [])

  if (ok === null) return <div className="h-full bg-crystal-bg" />
  if (ok) return <>{children}</>

  // Can be pressed again: that opens a new sign-in and drops the old one.
  const login = async () => {
    setAsked(true)
    if (await api.betaLogin()) setOk(true)
  }

  return (
    <div className="relative h-full grid place-items-center bg-crystal-bg text-center">
      <div className="absolute inset-x-0 top-0 flex justify-end" style={{ WebkitAppRegion: 'drag' } as React.CSSProperties}><WindowControls /></div>
      <div className="max-w-[440px] px-6 flex flex-col items-center">
        <BlossomTile size={84} />
        <h1 className="mt-7 text-[34px] leading-tight font-bold text-crystal-text">Blossom Early Access</h1>
        <p className="mt-3 text-[15px] leading-relaxed text-crystal-muted">Diese Beta ist nur für Spieler mit der Early-Access-Rolle auf unserem Discord.</p>
        <button onClick={login} className="crystal-btn-primary mt-7 px-7 py-3 text-[16px]">{asked ? 'Noch mal anmelden' : 'Mit Discord anmelden'}</button>
        <p role="status" className="mt-4 min-h-[21px] text-[14px] text-crystal-muted">{asked && 'Mach im Browser weiter. Danach geht es hier von selbst los.'}</p>
      </div>
    </div>
  )
}
