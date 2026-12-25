import React, { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { FolderOpen, Trash2, Upload } from 'lucide-react'
import { notify } from '../../store/notificationStore'
import { InstanceTile } from './InstanceTile'
import { Switch } from './Page'
import { useRunningGames } from './RunningGamesPanel'

const api = (window as any).crystal
const BUTTON = 'crystal-btn-ghost border border-crystal-border text-crystal-text text-[13px] py-2'

/** The page of a Bedrock instance: Microsoft's own game, so no mods and no Java settings. */
export function BedrockDetail({ instance, onRemove, children }: {
  instance: { id: string; name: string; icon?: string; version: string }
  onRemove: () => void
  children?: React.ReactNode
}) {
  const navigate = useNavigate()
  const running = useRunningGames().some(g => g.instanceId === instance.id)
  const [info, setInfo] = useState<{ version: string | null; servers: { name: string; address: string }[] } | null>(null)
  const [address, setAddress] = useState('')
  const [fps, setFps] = useState(true)
  useEffect(() => {
    api?.bedrockInfo?.().then(setInfo)
    api?.getSetting('bedrockFps').then((v: unknown) => setFps(v !== false))
  }, [])
  const play = (join?: string) => navigate(`/launch?instance=${encodeURIComponent(instance.id)}&autostart=1${join ? '&join=' + encodeURIComponent(join) : ''}`)
  const joinTyped = () => {
    const a = address.trim()
    if (/^[a-z0-9.-]+(:\d{1,5})?$/i.test(a)) play(a.includes(':') ? a : a + ':19132')
    else notify({ type: 'error', message: 'Das ist keine Serveradresse. Sie sieht zum Beispiel so aus: play.server.net' })
  }

  return (
    <>
      <header className="shrink-0 flex items-center gap-5 px-[18px] py-4 rounded-[18px] bg-crystal-panel">
        <InstanceTile instance={instance} big />
        <div className="flex-1 min-w-0">
          <h2 className="text-[26px] leading-tight font-bold text-crystal-text truncate">{instance.name}</h2>
          <p className="mt-1.5 text-[13px] text-crystal-muted">
            {!info ? 'Wird gesucht…' : info.version ? `Minecraft Bedrock ${info.version}` : 'Auf diesem PC nicht installiert. „Spielen“ öffnet den Microsoft Store.'}
          </p>
        </div>
        <button onClick={() => play()} disabled={running} className="play-btn play-btn-small w-[134px] h-11 shrink-0 text-[21px] font-bold">{running ? 'Läuft' : 'Spielen'}</button>
      </header>
      {children}

      <div className="flex-1 min-h-0 overflow-y-auto px-1.5 pt-5 pb-8 space-y-7">
        <section>
          <h3 className="text-[15px] font-semibold text-crystal-text">Direkt auf einen Server</h3>
          <div className="flex gap-2 mt-2.5">
            <input value={address} onChange={e => setAddress(e.target.value)} onKeyDown={e => e.key === 'Enter' && joinTyped()}
              className="crystal-input flex-1 text-[13px]" placeholder="play.server.net" aria-label="Serveradresse" />
            <button onClick={joinTyped} disabled={!address.trim()} className="crystal-btn-primary text-[13px] disabled:opacity-50">Beitreten</button>
          </div>
          {!!info?.servers.length && (
            <ul className="mt-3 divide-y divide-crystal-border">
              {info.servers.map(s => (
                <li key={s.address} className="flex items-center gap-3 py-2">
                  <span className="flex-1 min-w-0">
                    <span className="block text-[14px] text-crystal-text truncate">{s.name}</span>
                    <span className="block text-[13px] text-crystal-muted truncate">{s.address.replace(/:19132$/, '')}</span>
                  </span>
                  <button onClick={() => play(s.address)} className={BUTTON}>Beitreten</button>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="flex items-center gap-4">
          <div className="flex-1">
            <h3 className="text-[15px] font-semibold text-crystal-text">FPS freischalten</h3>
            <p className="mt-0.5 text-[13px] text-crystal-muted">Schaltet vor jedem Start V-Sync und das FPS-Limit von Bedrock aus.</p>
          </div>
          <Switch checked={fps} label="FPS freischalten" onChange={v => { setFps(v); api?.setSetting('bedrockFps', v) }} />
        </section>

        <section>
          <h3 className="text-[15px] font-semibold text-crystal-text">Packs und Welten</h3>
          <p className="mt-0.5 text-[13px] text-crystal-muted">Nimmt .mcpack, .mcaddon und .mcworld. Bedrock geht auf und installiert die Datei.</p>
          <div className="flex flex-wrap gap-2 mt-2.5">
            <button onClick={() => api?.bedrockAddFile()} className={BUTTON}><Upload size={14} /> Datei hinzufügen</button>
            <button onClick={() => api?.bedrockOpenFolder()} className={BUTTON}><FolderOpen size={14} /> Ordner öffnen</button>
            <button onClick={onRemove} className={BUTTON}><Trash2 size={14} /> Aus der Liste entfernen</button>
          </div>
        </section>
      </div>
    </>
  )
}
