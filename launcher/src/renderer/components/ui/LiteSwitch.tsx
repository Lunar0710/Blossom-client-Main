import React, { useEffect, useRef, useState } from 'react'
import { notify } from '../../store/notificationStore'
import { InstanceTile } from './InstanceTile'

const api = (window as any).crystal
const R = 118, ROUND = 2 * Math.PI * R
const NAMES = { lite: 'Lite', nexora: 'Blossom', vanilla: 'Vanilla' }

/** The change to Lite or back, over the whole window: a ring that closes with the real progress. */
export function LiteSwitch({ instance, mode, onDone }: { instance: { id: string; name: string; icon?: string; loader?: string }; mode: 'nexora' | 'lite' | 'vanilla'; onDone: () => void }) {
  const [step, setStep] = useState('Einen Moment')
  const [shown, setShown] = useState(0)
  const [ready, setReady] = useState(false)
  const target = useRef(0)
  const started = useRef(false)

  useEffect(() => {
    // The number follows the progress smoothly instead of jumping from mod to mod.
    let frame = 0, now = 0, last = performance.now()
    const tick = (t: number) => {
      now += (target.current - now) * (1 - Math.exp(-(t - last) / 260))
      if (target.current - now < 0.4) now = target.current
      last = t
      setShown(now)
      frame = requestAnimationFrame(tick)
    }
    frame = requestAnimationFrame(tick)
    const off = api?.on('mode:progress', (p: { step: string; percent: number }) => { target.current = Math.max(target.current, p.percent); setStep(p.step) })
    if (!started.current) {
      started.current = true
      Promise.resolve(api?.switchMode(instance.id, mode)).catch(() => ({ ok: false, message: 'Der Wechsel ging nicht.' }))
        .then((r: { ok: boolean; message: string } | undefined) => {
          if (r?.message || !r?.ok) notify({ type: r?.ok ? 'warning' : 'error', title: `Wechsel zu ${NAMES[mode]}`, message: r?.message || 'Der Wechsel ging nicht.' })
          if (!r?.ok) return onDone()
          target.current = 100
          setReady(true)
        })
    }
    return () => { cancelAnimationFrame(frame); off?.() }
  }, [])

  const full = ready && shown >= 100
  useEffect(() => {
    if (!full) return
    const t = setTimeout(onDone, 1100)
    return () => clearTimeout(t)
  }, [full])

  return (
    <div className="lite-switch fixed inset-0 z-50 grid place-items-center bg-black/95" role="dialog" aria-modal="true" aria-label={`Wechsel zu ${NAMES[mode]}`} data-full={full || undefined}>
      <div className="flex flex-col items-center">
        <div className="relative w-[264px] h-[264px] grid place-items-center">
          <svg viewBox="-132 -132 264 264" className="absolute inset-0 -rotate-90" aria-hidden="true">
            <circle r={R} fill="none" strokeWidth="7" className="stroke-crystal-card" />
            <circle r={R} fill="none" strokeWidth="7" strokeLinecap="round" className="stroke-crystal-accent" strokeDasharray={ROUND} strokeDashoffset={ROUND * (1 - shown / 100)} />
          </svg>
          <div className="lite-core flex flex-col items-center gap-4">
            <InstanceTile instance={instance} big />
            <p className="text-[40px] leading-none font-semibold text-crystal-text tabular" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(shown)}>{Math.round(shown)} %</p>
          </div>
        </div>
        <h2 className="mt-7 text-[19px] font-semibold text-crystal-text">{full ? `${instance.name} läuft jetzt mit ${NAMES[mode]}` : `${instance.name} wechselt zu ${NAMES[mode]}`}</h2>
        <p className="mt-1.5 h-5 text-[14px] text-crystal-muted" aria-live="polite">{full ? 'Du kannst direkt starten' : step}</p>
      </div>
    </div>
  )
}
