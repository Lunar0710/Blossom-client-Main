import React, { useEffect, useRef, useState } from 'react'
import { Check, Copy, FileDown, Send, X } from 'lucide-react'
import { useFriends } from '../../hooks/useFriends'
import { InstanceTile, LookTile, lookOf } from './InstanceTile'
import { PlayerHead } from './PlayerHead'

const api = (window as any).crystal
export const niceCode = (code: string) => code.length > 4 ? `${code.slice(0, 4)}-${code.slice(4, 8)}` : code
const onlyCode = (text: string) => text.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 8)
const countOf = (n: number, one: string, many: string) => n ? `${n} ${n === 1 ? one : many}` : ''

/** Gives an instance to a friend: a code that lasts a month, sent in the chat with one click, or a file. */
export function ShareDialog({ instance, onFile, onClose }: { instance: { id: string; name: string; icon?: string; loader?: string }; onFile: () => void; onClose: () => void }) {
  const [made, setMade] = useState<{ ok: true; code: string; days: number; count: number; leftOut: string[] } | { ok: false; message: string } | null>(null)
  const [copied, setCopied] = useState(false)
  const [sent, setSent] = useState<string[]>([])
  const { friends } = useFriends()
  const asked = useRef(false)

  useEffect(() => {
    if (asked.current) return
    asked.current = true
    Promise.resolve(api?.shareInstance(instance.id)).catch(() => null).then(r => setMade(r ?? { ok: false, message: 'Das Teilen ging nicht.' }))
  }, [])
  useEffect(() => {
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose() }
    window.addEventListener('keydown', key)
    return () => window.removeEventListener('keydown', key)
  }, [])

  const code = made?.ok ? niceCode(made.code) : ''
  async function copy() {
    await navigator.clipboard.writeText(code)
    setCopied(true)
    setTimeout(() => setCopied(false), 1800)
  }
  function send(uuid: string) {
    api?.socialSend({ t: 'chat-send', to: uuid, text: `Meine Instanz „${instance.name}“: ${code} (Instanzen, Neue Instanz, Code)` })
    setSent(s => [...s, uuid])
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 p-4" onMouseDown={e => { if (e.target === e.currentTarget) onClose() }}
      role="dialog" aria-modal="true" aria-label={`${instance.name} teilen`}>
      <div className="w-full max-w-[440px] rounded-[18px] bg-crystal-panel border border-crystal-border p-5">
        <div className="flex items-center gap-3">
          <InstanceTile instance={instance} />
          <h2 className="flex-1 min-w-0 truncate text-[16px] font-semibold text-crystal-text">{instance.name} teilen</h2>
          <button onClick={onClose} aria-label="Schließen" className="p-1 rounded text-crystal-muted hover:text-crystal-text"><X size={18} /></button>
        </div>

        <button onClick={copy} disabled={!made?.ok} aria-label={`Code ${code} kopieren`}
          className="mt-4 w-full h-[76px] flex items-center justify-center gap-3 rounded-[14px] bg-crystal-accent/[0.12] hover:bg-crystal-accent/[0.18] transition-colors">
          {made === null ? <span className="text-[14px] text-crystal-muted" aria-live="polite">Code wird gemacht</span>
            : made.ok ? <>
              <span className="text-[31px] leading-none font-semibold tracking-[0.06em] text-crystal-text tabular">{code}</span>
              {copied ? <Check size={20} className="text-crystal-accent" /> : <Copy size={20} className="text-crystal-muted" />}
            </> : <span className="px-4 text-[14px] text-crystal-text">{made.message}</span>}
        </button>
        {made?.ok && (
          <p className="mt-2.5 text-[13px] text-crystal-muted">
            Dein Freund gibt ihn unter Neue Instanz ein und bekommt {made.count === 1 ? 'dieselbe Datei' : `dieselben ${made.count} Dateien`}. Er gilt {made.days} Tage.
            {made.leftOut.length > 0 && <> Nicht dabei, weil Modrinth sie nicht hat: <span className="text-crystal-text">{made.leftOut.slice(0, 4).join(', ')}{made.leftOut.length > 4 && ` und ${made.leftOut.length - 4} mehr`}</span>.</>}
          </p>
        )}

        {made?.ok && friends.length > 0 && (
          <ul className="mt-4 max-h-[190px] overflow-y-auto -mx-1.5" aria-label="Direkt an einen Freund schicken">
            {friends.map(f => (
              <li key={f.uuid} className="flex items-center gap-3 px-1.5 py-1.5">
                <PlayerHead name={f.name} size={30} />
                <span className="flex-1 min-w-0 truncate text-[14px] text-crystal-text">{f.name ?? 'Unbekannt'}</span>
                <button onClick={() => send(f.uuid)} disabled={sent.includes(f.uuid)} className="crystal-btn-ghost text-[13px] py-1.5">
                  {sent.includes(f.uuid) ? <><Check size={14} /> Geschickt</> : <><Send size={14} /> Schicken</>}
                </button>
              </li>
            ))}
          </ul>
        )}

        <button onClick={onFile} className="mt-3 crystal-btn-ghost text-[13px] -ml-2"><FileDown size={15} /> Als Datei speichern, mit deinen Einstellungen</button>
      </div>
    </div>
  )
}

export interface Shared { name: string; version: string; loader: string; blossom: boolean; icon: string | null; files: { path: string }[] }

/** The field for a friend's code; looks the instance up as soon as the code is complete. */
export function CodeField({ onFound }: { onFound: (found: { code: string; share: Shared } | null) => void }) {
  const [code, setCode] = useState('')
  const [share, setShare] = useState<Shared | null>(null)
  const [message, setMessage] = useState('')
  const latest = useRef('')

  async function change(text: string) {
    // A whole chat message pasted in: the code is in there somewhere.
    const next = onlyCode(text.match(/\b[2-9A-Z]{4}-[2-9A-Z]{4}\b/i)?.[0] ?? text)
    if (next === latest.current) return setCode(next)
    latest.current = next
    setCode(next); setShare(null); setMessage(''); onFound(null)
    if (next.length < 8) return
    setMessage('Wird gesucht')
    const r = await Promise.resolve(api?.lookAtShare(next)).catch(() => null)
    if (latest.current !== next) return
    if (!r?.ok) return setMessage(r?.message ?? 'Der Code ließ sich nicht öffnen.')
    setMessage(''); setShare(r.share); onFound({ code: next, share: r.share })
  }

  const count = (folder: string) => share?.files.filter(f => f.path.startsWith(folder)).length ?? 0
  const inside = share ? [countOf(count('mods/'), 'Mod', 'Mods'), countOf(count('resourcepacks/'), 'Resource Pack', 'Resource Packs'), countOf(count('shaderpacks/'), 'Shader', 'Shader')].filter(Boolean).join(', ') : ''
  return (
    <div className="space-y-3">
      <div className="space-y-1.5">
        <label htmlFor="share-code" className="crystal-label">Code von deinem Freund</label>
        <input id="share-code" autoFocus autoComplete="off" spellCheck={false} value={niceCode(code)} onChange={e => change(e.target.value)} placeholder="ABCD-2345"
          className="crystal-input w-full text-[22px] font-semibold tracking-[0.06em] tabular" />
      </div>
      <div aria-live="polite">
        {message && <p className="text-[13px] text-crystal-muted">{message}</p>}
        {share && (
          <div className="flex items-center gap-3 p-3 rounded-[14px] bg-crystal-accent/[0.1]">
            <LookTile look={lookOf({ id: share.name, icon: share.icon ?? undefined })} name={share.name} gold={share.loader === 'rust'} className="w-11 h-11 rounded-[12px] text-[20px]" />
            <span className="min-w-0">
              <span className="block truncate text-[15px] font-semibold text-crystal-text">{share.name}</span>
              <span className="block text-[13px] text-crystal-muted">{share.version} {share.loader === 'rust' ? 'Blossom Rust' : share.blossom ? 'Blossom' : 'Vanilla'}{inside && `, ${inside}`}</span>
            </span>
          </div>
        )}
      </div>
    </div>
  )
}
