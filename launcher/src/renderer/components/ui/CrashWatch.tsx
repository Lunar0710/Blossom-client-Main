import React, { useEffect, useRef, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { CrashDialog, type DetectedProblem } from './CrashDialog'
import { startGame } from '../../store/launchStore'
import { notify } from '../../store/notificationStore'

const api = (window as any).crystal

/**
 * A crash or failed start is shown on whichever page is open. Only the launch
 * page brings its own window, because it keeps the result on the page.
 */
export function CrashWatch() {
  const { pathname } = useLocation()
  const page = useRef(pathname)
  page.current = pathname
  const [crash, setCrash] = useState<{ instanceId: string; error: string; problems: DetectedProblem[]; account: string | null } | null>(null)

  useEffect(() => {
    const off = api?.on('launch:error', async (msg: string, fromInstance?: string) => {
      if (page.current.startsWith('/launch')) return
      const instanceId: string = fromInstance || (await api?.getSetting('lastInstance')) || ''
      // The window comes even when looking for the cause fails.
      const [problems, profile] = await Promise.all([
        instanceId ? Promise.resolve(api?.analyzeFailure(instanceId, msg)).catch(() => []) : [],
        Promise.resolve(api?.getProfile()).catch(() => null),
      ])
      setCrash({ instanceId, error: String(msg), problems: problems || [], account: profile?.username ?? null })
    })
    // The start page shows these itself.
    const offNotice = api?.on('launch:notice', (n: string | { title: string; message: string }) => {
      if (!page.current.startsWith('/launch')) notify({ type: 'warning', ...(typeof n === 'string' ? { title: 'Wenig freier Speicher', message: n } : n) })
    })
    return () => { off?.(); offNotice?.() }
  }, [])

  async function relaunch(instanceId: string) {
    setCrash(null)
    const [list, saved, mem] = await Promise.all([api?.getInstances(), api?.getSetting('maxRam'), api?.getSystemMemory()])
    const instance = (list || []).find((i: { id: string }) => i.id === instanceId)
    if (!instance) return
    await startGame({
      version: instance.version,
      loader: instance.loader,
      gameDir: instance.gameDir,
      maxRam: saved || mem?.suggestedMb || 4096,
      instanceId: instance.id,
      injectCrystal: instance.useCrystalClient,
    })
  }

  if (!crash) return null
  return (
    <CrashDialog
      instanceId={crash.instanceId}
      problems={crash.problems}
      errorText={crash.error}
      account={crash.account}
      onClose={() => setCrash(null)}
      onRelaunch={() => relaunch(crash.instanceId)}
    />
  )
}
