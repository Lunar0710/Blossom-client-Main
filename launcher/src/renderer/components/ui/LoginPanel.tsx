import React, { useState, useEffect } from 'react'
import { LogIn, Plus, X } from 'lucide-react'
import { PlayerHead } from './PlayerHead'
import { INSTANCE_ON } from './InstanceTile'
import { notify } from '../../store/notificationStore'
import { RankBadge } from './RankBadge'
import { nameColor, type RankId } from '../../data/ranks'

interface Profile {
  username: string
  uuid: string
  type: 'microsoft' | 'offline'
}

const api = (window as any).crystal

export function LoginPanel({ profile, onProfileChange }: { profile: Profile | null; onProfileChange: (p: Profile | null) => void }) {
  const [loading, setLoading] = useState(false)
  const [offlineName, setOfflineName] = useState('')
  const [showOffline, setShowOffline] = useState(false)
  const [rank, setRank] = useState<RankId>('member')
  const [accounts, setAccounts] = useState<Profile[]>([])
  const [switching, setSwitching] = useState<string | null>(null)

  function refreshAccounts() {
    api?.listAccounts().then((list: Profile[]) => setAccounts(list || []))
  }

  useEffect(() => {
    refreshAccounts()
    if (profile) api?.getRank().then(setRank)
  }, [profile])

  async function addMicrosoft() {
    setLoading(true)
    const result = await api?.loginMicrosoft()
    setLoading(false)
    if (result) {
      onProfileChange(result)
      refreshAccounts()
      notify({ type: 'success', message: `${result.username} hinzugefügt` })
    } else {
      notify({ type: 'error', title: 'Anmeldung abgebrochen', message: 'Die Microsoft-Anmeldung wurde nicht abgeschlossen.' })
    }
  }

  async function addOffline() {
    const name = offlineName.trim()
    if (!name) return
    const result = await api?.loginOffline(name)
    onProfileChange(result)
    setOfflineName('')
    setShowOffline(false)
    refreshAccounts()
  }

  async function switchTo(uuid: string) {
    if (uuid === profile?.uuid || switching) return
    setSwitching(uuid)
    const result = await api?.switchAccount(uuid)
    setSwitching(null)
    if (result) onProfileChange(result)
  }

  async function remove(uuid: string) {
    await api?.removeAccount(uuid)
    const next = await api?.getProfile()
    onProfileChange(next || null)
    refreshAccounts()
  }

  if (!profile) {
    return (
      <div className="crystal-card p-4 space-y-3">
        <div>
          <h3 className="text-crystal-text text-sm font-medium">Anmelden</h3>
          <p className="text-crystal-muted text-xs mt-0.5">Du kannst später weitere Konten hinzufügen und zwischen ihnen wechseln.</p>
        </div>

        <button
          onClick={addMicrosoft}
          disabled={loading}
          className="crystal-btn-primary w-full flex items-center justify-center gap-2 text-sm disabled:opacity-60"
        >
          <LogIn size={14} />
          {loading ? 'Warte auf Microsoft…' : 'Mit Microsoft anmelden'}
        </button>

        {!showOffline ? (
          <button onClick={() => setShowOffline(true)} className="w-full text-crystal-muted hover:text-crystal-text text-xs transition-colors">
            Offline spielen
          </button>
        ) : (
          <OfflineForm value={offlineName} onChange={setOfflineName} onSubmit={addOffline} />
        )}
      </div>
    )
  }

  // The active account is there at once, the others follow with the list.
  const shown = accounts.some(a => a.uuid === profile.uuid) ? accounts : [profile, ...accounts]
  return (
    <div className="space-y-3">
      <div className="grid gap-3 grid-cols-[repeat(auto-fill,minmax(250px,1fr))]">
        {shown.map(acc => {
          const active = acc.uuid === profile.uuid
          return (
            <div key={acc.uuid} className="group relative">
              <button onClick={() => switchTo(acc.uuid)} aria-pressed={active} disabled={!!switching}
                className={`w-full h-[76px] flex items-center gap-3.5 pl-3.5 pr-9 rounded-[16px] border text-left ${active ? INSTANCE_ON : 'bg-crystal-card border-transparent hover:bg-crystal-panel'}`}>
                <PlayerHead name={acc.username} size={48} className={`shrink-0 !rounded-[10px] ${active ? '' : 'opacity-70 group-hover:opacity-100'}`} />
                <span className="min-w-0">
                  <span className="block truncate text-[16px] font-semibold text-crystal-text" style={{ color: nameColor(active ? rank : null) }}>{acc.username}</span>
                  <span className="mt-0.5 flex items-center gap-1.5 text-[13px] text-crystal-muted">
                    {active ? <><RankBadge rank={rank} /> Aktiv</> : switching === acc.uuid ? 'Wechselt …' : acc.type === 'offline' ? 'Offline' : 'Microsoft'}
                  </span>
                </span>
              </button>
              <button onClick={() => remove(acc.uuid)} title="Konto entfernen" aria-label={`${acc.username} entfernen`}
                className="absolute right-2 top-2 p-1.5 rounded-lg text-crystal-muted opacity-0 group-hover:opacity-100 focus-visible:opacity-100 hover:text-crystal-danger">
                <X size={14} />
              </button>
            </div>
          )
        })}
        <div className="h-[76px] flex flex-col justify-center gap-1 px-4 rounded-[16px] border border-dashed border-crystal-border">
          <button onClick={addMicrosoft} disabled={loading} className="flex items-center gap-2 text-left text-[14px] font-semibold text-crystal-text hover:text-crystal-accent disabled:opacity-60">
            <Plus size={16} /> {loading ? 'Warte auf Microsoft …' : 'Konto hinzufügen'}
          </button>
          <button onClick={() => setShowOffline(o => !o)} aria-expanded={showOffline} className="pl-6 text-left text-[13px] text-crystal-muted hover:text-crystal-text">
            Ohne Microsoft (offline)
          </button>
        </div>
      </div>
      {showOffline && <OfflineForm value={offlineName} onChange={setOfflineName} onSubmit={addOffline} />}
    </div>
  )
}

function OfflineForm({ value, onChange, onSubmit }: { value: string; onChange: (v: string) => void; onSubmit: () => void }) {
  return (
    <div className="flex gap-2">
      <input
        autoFocus
        type="text"
        value={value}
        maxLength={16}
        onChange={e => onChange(e.target.value)}
        onKeyDown={e => e.key === 'Enter' && onSubmit()}
        className="crystal-input flex-1 text-sm"
        placeholder="Spielername"
      />
      <button onClick={onSubmit} disabled={!value.trim()} className="crystal-btn-primary text-sm px-3 disabled:opacity-50">
        Hinzufügen
      </button>
    </div>
  )
}
