import React, { useEffect, useState } from 'react'
import { Moon } from 'lucide-react'
import { Switch } from './Page'

const api = (window as any).crystal

/** An instance that only has to stay on its server, with as little of the PC as that takes. */
export function AfkPanel({ instanceId }: { instanceId: string }) {
  const [on, setOn] = useState(false)

  useEffect(() => {
    let alive = true
    api?.getInstances().then((list: { id: string; afk?: boolean }[] | undefined) => {
      if (alive) setOn(list?.find(i => i.id === instanceId)?.afk === true)
    })
    return () => { alive = false }
  }, [instanceId])

  async function change(next: boolean) {
    setOn(next)
    const updated = await api?.updateInstance(instanceId, { afk: next })
    setOn(updated?.afk === true)
  }

  return (
    <section className="crystal-card mb-4 flex items-center gap-3 px-4 py-3">
      <Moon size={18} strokeWidth={1.75} className="text-crystal-accent shrink-0" />
      <span className="flex-1 min-w-0">
        <span className="block text-[13px] text-crystal-text">AFK-Modus</span>
        <span className="block text-xs text-crystal-muted">
          Nur zum AFK-Stehen: keine Welt, kein HUD, kein Ton, 5 FPS, 2 Chunks, höchstens 1,5 GB RAM. Gilt ab dem nächsten Start.
        </span>
      </span>
      <Switch checked={on} onChange={change} label="AFK-Modus" />
    </section>
  )
}
