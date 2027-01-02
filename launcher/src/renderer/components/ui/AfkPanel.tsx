import React, { useEffect, useState } from 'react'
import { Moon } from 'lucide-react'

const api = (window as any).crystal

type Mode = 'off' | 'afk' | 'full'
const MODES: { id: Mode; name: string; says: string }[] = [
  { id: 'off', name: 'Aus', says: 'Normal spielen.' },
  { id: 'afk', name: 'AFK', says: 'Keine Welt, kein HUD, kein Ton, 5 FPS, 2 Chunks, höchstens 1,5 GB RAM. Gilt ab dem nächsten Start.' },
  { id: 'full', name: 'Voll-AFK', says: 'Wie AFK, aber ganz ohne Bild: Gezeichnet wird nur, wenn du ein Menü oder den Chat offen hast. Was weiter weg ist, steht still. Gilt ab dem nächsten Start.' },
]
const BEDROCK: typeof MODES = [
  MODES[0],
  { id: 'afk', name: 'AFK', says: 'Kein Ton, 30 FPS, kleinste Sichtweite, hell, ohne Schmuck-Grafik. Gilt ab dem nächsten Start, danach sind deine Einstellungen wieder da.' },
  { id: 'full', name: 'Voll-AFK', says: 'Wie AFK. Wechselst du 10 Sekunden lang in ein anderes Fenster, geht Bedrock nach unten, zeichnet nichts mehr und läuft im Sparmodus. Klick es an und es ist wieder da.' },
]
type Saved = { id: string; afk?: boolean; afkFull?: boolean } | null | undefined
const modeOf = (i: Saved): Mode => (!i?.afk ? 'off' : i.afkFull ? 'full' : 'afk')

/** The three modes side by side, and what the chosen one does. */
function ModePicker({ modes, mode, onChange }: { modes: typeof MODES; mode: Mode; onChange: (m: Mode) => void }) {
  return (
    <section className="crystal-card mb-4 flex items-center gap-3 px-4 py-3">
      <Moon size={18} strokeWidth={1.75} className="text-crystal-accent shrink-0" />
      <span className="flex-1 min-w-0">
        <span className="block text-[13px] text-crystal-text">AFK-Modus</span>
        <span className="block text-xs text-crystal-muted">{modes.find(m => m.id === mode)!.says}</span>
      </span>
      <div className="flex shrink-0 gap-1 p-1 rounded-[10px] bg-white/[0.05]" role="radiogroup" aria-label="AFK-Modus">
        {modes.map(m => (
          <button key={m.id} role="radio" aria-checked={mode === m.id} onClick={() => onChange(m.id)}
            className={`h-8 px-3 rounded-[7px] text-[13px] ${mode === m.id ? 'bg-crystal-accent text-on-accent font-medium' : 'text-crystal-muted hover:text-crystal-text'}`}>{m.name}</button>
        ))}
      </div>
    </section>
  )
}

/** Bedrock is there once, so its mode is a launcher setting and not one of the instance. */
export function BedrockAfkPanel() {
  const [mode, setMode] = useState<Mode>('off')
  useEffect(() => { api?.getSetting('bedrockAfk').then((v: unknown) => setMode(v === 'full' ? 'full' : v ? 'afk' : 'off')) }, [])
  return <ModePicker modes={BEDROCK} mode={mode} onChange={m => { setMode(m); api?.setSetting('bedrockAfk', m === 'full' ? 'full' : m === 'afk') }} />
}

/** An instance that only has to stay on its server, with as little of the PC as that takes. */
export function AfkPanel({ instanceId }: { instanceId: string }) {
  const [mode, setMode] = useState<Mode>('off')

  useEffect(() => {
    let alive = true
    api?.getInstances().then((list: NonNullable<Saved>[] | undefined) => {
      if (alive) setMode(modeOf(list?.find(i => i.id === instanceId)))
    })
    return () => { alive = false }
  }, [instanceId])

  async function change(next: Mode) {
    setMode(next)
    setMode(modeOf(await api?.updateInstance(instanceId, { afk: next !== 'off', afkFull: next === 'full' })))
  }

  return <ModePicker modes={MODES} mode={mode} onChange={change} />
}
