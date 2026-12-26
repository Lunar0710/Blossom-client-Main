import React, { useEffect, useState } from 'react'
import { ChevronDown, Gauge, Server } from 'lucide-react'
import { Switch } from './Page'

const api = (window as any).crystal

/** The servers Blossom Rust speaks with, newest first (InstanceManager.SERVER_PROTOCOLS). */
const SERVERS: [protocol: number, name: string][] = [
  [779, '26.4.1'], [778, '26.4'], [777, '26.3'], [776, '26.2'], [775, '26.1'], [774, '1.21.11'], [773, '1.21.9 und 1.21.10'], [772, '1.21.7 und 1.21.8'],
  [771, '1.21.6'], [770, '1.21.5'], [769, '1.21.4'], [768, '1.21.2 und 1.21.3'], [767, '1.21 und 1.21.1'], [766, '1.20.5 und 1.20.6'], [765, '1.20.3 und 1.20.4'], [764, '1.20.2'],
]

/** Blossom Rust's own switches; both count from the next start (RustGame.ts). */
export function RustPanel({ instanceId }: { instanceId: string }) {
  const [now, setNow] = useState<{ maxFps?: boolean; serverProtocol?: number }>({})

  // Read fresh: the instance object handed in can be older than the last change.
  useEffect(() => {
    let alive = true
    api?.getInstances().then((list: { id: string; maxFps?: boolean; serverProtocol?: number }[] | undefined) => {
      if (alive) setNow(list?.find(i => i.id === instanceId) ?? {})
    })
    return () => { alive = false }
  }, [instanceId])

  async function change(patch: { maxFps?: boolean; serverProtocol?: number }) {
    setNow(n => ({ ...n, ...patch }))
    const updated = await api?.updateInstance(instanceId, patch)
    if (updated) setNow(updated)
  }

  return (
    <section className="crystal-card mb-4 divide-y divide-crystal-border">
      <div className="flex items-center gap-3 px-4 py-3">
        <Gauge size={18} strokeWidth={1.75} className="text-crystal-accent shrink-0" />
        <span className="flex-1 min-w-0">
          <span className="block text-[13px] text-crystal-text">Max FPS</span>
          <span className="block text-xs text-crystal-muted">Stellt alles runter, was FPS kostet: Sichtweite 6, keine Fernsicht, keine Wolken und Schatten. Beim Ausschalten kommen deine Einstellungen zurück. Gilt ab dem nächsten Start.</span>
        </span>
        <Switch checked={now.maxFps === true} onChange={on => change({ maxFps: on })} label="Max FPS" />
      </div>
      <div className="flex items-center gap-3 px-4 py-3">
        <Server size={18} strokeWidth={1.75} className="text-crystal-accent shrink-0" />
        <label htmlFor="rust-server" className="flex-1 min-w-0">
          <span className="block text-[13px] text-crystal-text">Server-Version</span>
          <span className="block text-xs text-crystal-muted">Geht auf Server von 1.20.2 bis 26.4.1 und erkennt die Version selbst. Wähl nur eine aus, wenn ein Server dich nicht reinlässt.</span>
        </label>
        <div className="relative shrink-0 w-[190px]">
          <select id="rust-server" value={now.serverProtocol ?? 0} onChange={e => change({ serverProtocol: Number(e.target.value) || undefined })}
            className="crystal-input w-full appearance-none pr-9 cursor-pointer text-[13px]">
            <option value={0}>Automatisch</option>
            {SERVERS.map(([protocol, name]) => <option key={protocol} value={protocol}>{name}</option>)}
          </select>
          <ChevronDown size={14} className="absolute right-3 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
        </div>
      </div>
    </section>
  )
}
