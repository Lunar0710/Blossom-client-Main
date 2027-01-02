import { useEffect, useState } from 'react'

export interface Friend { uuid: string; name: string | null; status: 'game' | 'launcher' | 'offline'; server?: string | null; frame?: string; deco?: string | null }

const api = (window as any).crystal
const ORDER = { game: 0, launcher: 1, offline: 2 }

/** Your friends, whoever plays first, and how many unread messages each has sent. */
export function useFriends() {
  const [state, setState] = useState<{ friends: Friend[]; unread: Record<string, number> }>({ friends: [], unread: {} })
  useEffect(() => {
    const load = () => api?.socialSnapshot?.().then((s: { friends?: Friend[]; unread?: Record<string, number> } | null) =>
      setState({ friends: [...(s?.friends ?? [])].sort((a, b) => ORDER[a.status] - ORDER[b.status]), unread: s?.unread ?? {} })).catch(() => {})
    load()
    return api?.on?.('social:event', load)
  }, [])
  return state
}
