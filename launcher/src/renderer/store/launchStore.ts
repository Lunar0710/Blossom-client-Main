import { create } from 'zustand'
import { notify } from './notificationStore'

export interface StartProgress { step: string; percent: number }

/**
 * The starts that are under way, by instance, kept for the whole launcher:
 * pages come and go while a start goes on, and another game that runs, ends
 * or crashes meanwhile must not touch it.
 */
interface LaunchStore {
  starts: Record<string, StartProgress>
  setStart: (instanceId: string, progress: StartProgress | null) => void
}

export const useLaunchStore = create<LaunchStore>(set => ({
  starts: {},
  setStart: (instanceId, progress) => set(({ starts }) => {
    const next = { ...starts }
    if (progress) next[instanceId] = progress
    else delete next[instanceId]
    return { starts: next }
  }),
}))

const api = (window as any).crystal
const { setStart } = useLaunchStore.getState()
// Subscribed once for the app's lifetime, whichever page is open. An ended game ("launch:exit") says
// nothing about a start: every start ends with "started" or "error".
api?.on('launch:progress', (data: StartProgress, instanceId?: string) => { if (instanceId) setStart(instanceId, data) })
api?.on('launch:started', (_data: unknown, instanceId?: string) => { if (instanceId) setStart(instanceId, null) })
api?.on('launch:error', (_msg: string, instanceId?: string) => { if (instanceId) setStart(instanceId, null) })

/** Starts an instance; the progress shows right away on every page. */
export async function startGame(opts: { instanceId: string } & Record<string, unknown>): Promise<void> {
  if (!useLaunchStore.getState().starts[opts.instanceId]) setStart(opts.instanceId, { step: 'Vorbereiten', percent: 0 })
  try {
    await api?.launchGame(opts)
  } catch (err) {
    setStart(opts.instanceId, null)
    notify({ type: 'error', title: 'Start fehlgeschlagen', message: String(err) })
  }
}
