import React from 'react'
import { useNavigate } from 'react-router-dom'
import { LogIn } from 'lucide-react'

export type Status = 'offline' | 'launcher' | 'game'
export const STATUS_LABEL: Record<Status, string> = { game: 'Spielt gerade', launcher: 'Im Launcher', offline: 'Offline' }
export const STATUS_DOT: Record<Status, string> = { game: 'bg-crystal-success', launcher: 'bg-crystal-accent', offline: 'bg-crystal-muted/40' }

/** What a friend is doing, with the server if they share it. */
export const doing = (f: { status: Status; server?: string | null }) => (f.status === 'game' && f.server ? `Spielt auf ${f.server}` : STATUS_LABEL[f.status])

/** Starts the game and joins the server a friend is on; nothing if there is none to join. */
export function JoinButton({ of, className = 'crystal-btn-primary text-[12px]' }: { of: { status: Status; server?: string | null }; className?: string }) {
  const navigate = useNavigate()
  if (of.status !== 'game' || !of.server) return null
  return <button onClick={() => navigate(`/launch?join=${encodeURIComponent(of.server!)}&autostart=1`)} className={className} title="Startet das Spiel und verbindet dich direkt"><LogIn size={13} /> Beitreten</button>
}
