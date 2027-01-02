import React, { useEffect, useRef, useState } from 'react'
import { Check } from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { PETAL } from '../../theme/logoVariants'

const api = (window as any).crystal
const NAMES = { lite: 'Lite', nexora: 'Blossom', vanilla: 'Vanilla' }

/** What the new mode brings, while one waits. */
const BRINGS = {
  lite: ['Performance-Mods', 'Grafik auf FPS', 'Module und Cosmetics bleiben'],
  nexora: ['Alle Module', 'Cosmetics und Freunde', 'Deine alte Grafik'],
  vanilla: ['Nur deine Mods', 'Minecrafts eigenes Menü'],
}

const BOLT = 'M7-46L-25 7H-4L-9 46 25-10H3Z', CUBE = ['M0-36L33-18 0 0-33-18Z', 'M-33-12L-3 5V40L-33 23Z', 'M33-12L3 5V40L33 23Z']

/** The sign of a mode; the launcher's buttons and the change use the same. */
export function ModeSign({ mode, size = 15 }: { mode: 'nexora' | 'lite' | 'vanilla'; size?: number }) {
  return (
    <svg width={size} height={size} viewBox="-50 -50 100 100" aria-hidden="true" fill="currentColor" className="shrink-0">
      {mode === 'lite' ? <path d={BOLT} /> : mode === 'vanilla' ? CUBE.map((d, i) => <path key={d} d={d} opacity={1 - i * 0.25} />)
        : [0, 72, 144, 216, 288].map(a => <path key={a} d={PETAL} transform={`rotate(${a}) scale(.95)`} />)}
    </svg>
  )
}

/**
 * The blossom itself is the progress. To Blossom a petal opens for every fifth of the way; to
 * Lite and Vanilla one blows off for every fifth, and the bolt or the cube is what remains.
 */
function Bloom({ mode, shown }: { mode: 'nexora' | 'lite' | 'vanilla'; shown: number }) {
  const ease = (x: number) => 1 - (1 - x) ** 3
  const opens = mode === 'nexora', core = opens ? 0 : ease(Math.max(0, Math.min(1, (shown - 30) / 60)))
  return (
    <svg viewBox="-110 -80 220 160" className="lite-bloom w-[440px] h-[320px] overflow-visible" aria-hidden="true">
      {[0, 72, 144, 216, 288].map((angle, i) => {
        const p = ease(Math.max(0, Math.min(1, (shown - i * 18) / 26)))
        // Blown to the right, each a little differently.
        const away = opens ? '' : `translate(${p * (90 + i * 17)} ${p * (-46 + i * 21)}) rotate(${p * (150 + i * 38)}) `
        return <path key={angle} d={PETAL} className="fill-crystal-accent" opacity={opens ? 0.14 + 0.86 * p : 1 - p}
          transform={`${away}rotate(${angle}) translate(0 -4) scale(${opens ? 0.55 + 0.45 * p : 1 - 0.35 * p})`} />
      })}
      {opens ? <circle r="6.5" className="fill-crystal-text" /> : (
        <g className="text-crystal-text" fill="currentColor" opacity={core} transform={`scale(${0.5 + core * 0.5})`}>
          {mode === 'lite' ? <path d={BOLT} /> : CUBE.map((d, i) => <path key={d} d={d} opacity={1 - i * 0.25} />)}
        </g>
      )}
    </svg>
  )
}

/** The change to Lite or back, over the whole window. */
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
        <div className="lite-core"><Bloom mode={mode} shown={shown} /></div>
        <h2 className="mt-2 text-[26px] font-bold text-crystal-text">{full ? `${instance.name} läuft jetzt mit ${NAMES[mode]}` : `${instance.name} wechselt zu ${NAMES[mode]}`}</h2>
        <p className="mt-1.5 h-6 text-[15px] text-crystal-muted" aria-live="polite">{full ? 'Du kannst direkt starten' : step}</p>
        <div className="mt-5 w-[380px] h-[6px] rounded-full bg-crystal-card overflow-hidden" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(shown)}>
          <div className="h-full rounded-full bg-crystal-accent origin-left" style={{ transform: `scaleX(${shown / 100})` }} />
        </div>
        <ul className="mt-6 flex gap-5 text-[13px] text-crystal-text">
          {BRINGS[mode].map((line, i, all) => {
            const on = shown >= ((i + 1) / all.length) * 96
            return <li key={line} className={`inline-flex items-center gap-1.5 transition-opacity duration-300 ${on ? '' : 'opacity-40'}`}><Check size={15} strokeWidth={2.5} className={on ? 'text-crystal-accent' : 'text-crystal-muted'} />{line}</li>
          })}
        </ul>
      </div>
    </div>
  )
}
