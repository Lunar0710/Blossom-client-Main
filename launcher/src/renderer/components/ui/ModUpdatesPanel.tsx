import React, { useEffect, useState } from 'react'
import { RefreshCw } from 'lucide-react'
import { notify } from '../../store/notificationStore'

interface ModUpdate {
  fileName: string
  versionId: string
  versionNumber: string
  beta: boolean
}

const api = (window as any).crystal

/**
 * Newer versions of the instance's mods on Modrinth, and one click to take
 * them. Each can be ticked on its own; betas start without a tick.
 */
export function ModUpdatesPanel({ instanceId, onUpdated }: { instanceId: string; onUpdated: () => void }) {
  const [updates, setUpdates] = useState<ModUpdate[] | null>(null)
  // What was clicked; everything else follows the rule "releases yes, betas no".
  const [ticks, setTicks] = useState<Record<string, boolean>>({})
  const [working, setWorking] = useState(false)

  const check = () => api?.checkModUpdates?.(instanceId).then((u: ModUpdate[]) => setUpdates(u || []))
  useEffect(() => { setUpdates(null); setTicks({}); check() }, [instanceId])

  if (!updates || updates.length === 0) return null
  const ticked = (u: ModUpdate) => ticks[u.fileName] ?? !u.beta
  const chosen = updates.filter(ticked)
  const all = chosen.length === updates.length
  const tickAll = (on: boolean) => setTicks(Object.fromEntries(updates.map(u => [u.fileName, on])))

  async function updateAll() {
    setWorking(true)
    const result = await api?.updateMods(instanceId, chosen)
    setWorking(false)
    if (result?.error) notify({ type: 'error', title: 'Mods aktualisieren', message: result.error })
    else notify({
      type: result?.failed?.length ? 'warning' : 'success',
      title: 'Mods aktualisieren',
      message: `${result?.updated ?? 0} aktualisiert${result?.failed?.length ? `, ${result.failed.length} fehlgeschlagen` : ''}.${result?.later ? ' Gilt ab dem nächsten Start.' : ''}`,
    })
    onUpdated()
    check()
  }

  const releases = updates.filter(u => !u.beta).length
  return (
    <section className="crystal-card mb-4 px-4 py-3">
      <div className="flex items-center gap-3">
        <RefreshCw size={18} strokeWidth={1.75} className="text-crystal-accent shrink-0" />
        <div className="flex-1 min-w-0">
          <p className="text-[13px] text-crystal-text">
            {updates.length === 1 ? '1 Mod-Update verfügbar' : `${updates.length} Mod-Updates verfügbar`}
            {releases < updates.length && <span className="text-crystal-muted">, davon {updates.length - releases} Beta</span>}
          </p>
        </div>
        {updates.length > 1 && chosen.length > 0 && (
          <button onClick={() => tickAll(!all)} disabled={working} className="crystal-btn-ghost text-[13px]">{all ? 'Keine auswählen' : 'Alle auswählen'}</button>
        )}
        <button
          onClick={chosen.length ? updateAll : () => tickAll(true)}
          disabled={working}
          className="crystal-btn-primary text-[13px] disabled:opacity-60"
        >
          {working ? 'Aktualisiere…' : !chosen.length ? 'Alle auswählen' : all ? 'Alle aktualisieren' : `${chosen.length} aktualisieren`}
        </button>
      </div>
      <ul className="mt-2 max-h-[200px] overflow-y-auto text-[13px]">
        {updates.map(u => (
          <li key={u.fileName}>
            <label className="flex items-center gap-2.5 px-2 py-1.5 rounded-md cursor-pointer hover:bg-white/[0.05]">
              <input type="checkbox" checked={ticked(u)} disabled={working} onChange={e => { const on = e.target.checked; setTicks(t => ({ ...t, [u.fileName]: on })) }} className="accent-[rgb(var(--c-accent))]" />
              <span translate="no" className="flex-1 truncate text-crystal-text">{u.fileName}</span>
              <span className="text-crystal-muted tabular">{u.versionNumber}{u.beta && <span className="text-crystal-warning"> Beta</span>}</span>
            </label>
          </li>
        ))}
      </ul>
    </section>
  )
}
