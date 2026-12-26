import React, { useEffect, useState } from 'react'
import { Zap } from 'lucide-react'
import { Switch } from './Page'

const api = (window as any).crystal

/** Vulkan in place of OpenGL for this instance; the change happens at the next start (Vulkan.ts). */
export function VulkanPanel({ instanceId, version }: { instanceId: string; version: string }) {
  const [on, setOn] = useState(false)
  const [major, minor] = version.split('.').map(Number)
  const own = major > 26 || (major === 26 && minor >= 2)

  /** Versions Polydium has a build for (Vulkan.ts asks Modrinth itself, this is only the text). */
  const ported = version === '1.21.1' || version === '1.21.11' || version.startsWith('26.1')

  // Read fresh: the instance object handed in can be older than the last change.
  useEffect(() => {
    let alive = true
    api?.getInstances().then((list: { id: string; vulkan?: boolean }[] | undefined) => {
      if (alive) setOn(list?.find(i => i.id === instanceId)?.vulkan === true)
    })
    return () => { alive = false }
  }, [instanceId])

  async function change(next: boolean) {
    setOn(next)
    const updated = await api?.updateInstance(instanceId, { vulkan: next })
    setOn(updated?.vulkan === true)
  }

  return (
    <section className="crystal-card mb-4 flex items-center gap-3 px-4 py-3">
      <Zap size={18} strokeWidth={1.75} className="text-crystal-accent shrink-0" />
      <span className="flex-1 min-w-0">
        <span className="block text-[13px] text-crystal-text">Vulkan (Test)</span>
        <span className="block text-xs text-crystal-muted">
          {own
            ? 'Minecraft zeichnet mit Vulkan statt OpenGL. Iris-Shader gehen damit nicht. Gilt ab dem nächsten Start.'
            : ported
              ? 'Minecraft zeichnet mit Vulkan statt OpenGL, Sodium läuft weiter (mit Polydium von Polyfrost). Gilt ab dem nächsten Start, im Spiel geht es auch in den Grafikeinstellungen.'
              : 'VulkanMod ersetzt Sodium und Iris, Shader gehen damit nicht. Ausschalten holt deine Mods zurück. Gilt ab dem nächsten Start.'}
        </span>
      </span>
      <Switch checked={on} onChange={change} label="Vulkan" />
    </section>
  )
}
