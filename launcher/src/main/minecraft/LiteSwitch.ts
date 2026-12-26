import type Store from 'electron-store'
import { crystalPath } from '../paths'
import { logger } from '../logs/Logger'
import type { InstanceManager } from './InstanceManager'
import type { MinecraftManager } from './MinecraftManager'
import { type ModrinthService, PACK_BATCH, packBatch, performancePackFits } from './ModrinthService'
import { prepareOptions } from './GameOptions'

export type StartMode = 'nexora' | 'lite' | 'vanilla'

/** Marks an instance that got the performance mods for this mode (see minecraft:launch). */
export const perfPackKey = (instanceId: string, lite: boolean) => `${lite ? 'perfPackLite2' : 'perfPackAuto2'}.${instanceId}`

/**
 * Turns an instance into Blossom Lite or back while the launcher shows how far it is: the game's
 * files, the performance mods, the picture settings. The next start then finds everything ready.
 * The instance changes its mode only at the end, so a switch that breaks off leaves it as it was.
 */
export async function switchMode(
  { store, instances, minecraft, modrinth }: { store: Store; instances: InstanceManager; minecraft: MinecraftManager; modrinth: ModrinthService },
  id: string, mode: StartMode, onProgress: (step: string, percent: number) => void,
): Promise<{ missing: string[] }> {
  const instance = instances.get(id)
  if (!instance) throw new Error('Die Instanz gibt es nicht mehr.')
  const lite = mode === 'lite'
  const gameDir = instance.gameDir || crystalPath('instances', id)
  const missing: string[] = []

  onProgress('Spieldateien prüfen', 2)
  await minecraft.prepareGame(instance.version, gameDir, (step, part) => onProgress(step, 2 + Math.round(part * (lite ? 33 : 80))))

  if (lite && performancePackFits(instance.version) && store.get('autoPerformancePack') !== false) {
    const result = await modrinth.installPerformancePack(id, instance.version, (title, part) => onProgress(title, 35 + Math.round(part * 58)))
    missing.push(...result.failed.map(f => f.title))
    if (missing.length === 0) store.set(perfPackKey(id, true), true)
  }

  onProgress(lite ? 'Grafik auf FPS stellen' : 'Deine Grafik zurückholen', 95)
  prepareOptions(store, id, gameDir, lite)
  instances.update(id, { useCrystalClient: mode !== 'vanilla', lite })
  logger.info('client', `${instance.name} umgestellt auf ${mode}`)
  onProgress('Fertig', 100)
  return { missing }
}

const refreshing = new Map<string, Promise<void>>()

/**
 * Brings an instance that is already on Lite to what this Blossom version knows about frames: performance
 * mods that joined the pack since, the newest builds of the ones it has, and the picture settings. Once per
 * launcher version and instance; again at the next chance when Modrinth didn't answer.
 */
export function refreshLite({ store, instances, modrinth }: { store: Store; instances: InstanceManager; modrinth: ModrinthService }, id: string, launcherVersion: string): Promise<void> {
  const running = refreshing.get(id)
  if (running) return running
  const instance = instances.get(id)
  if (!instance?.lite || !instance.useCrystalClient || store.get(`liteFresh.${id}`) === launcherVersion) return Promise.resolve()
  const work = (async () => {
    let complete = true
    if (performancePackFits(instance.version) && store.get('autoPerformancePack') !== false) {
      const first = !store.get(perfPackKey(id, true)), batch = packBatch(store.get(`perfPackLater.${id}`))
      if (first || batch < PACK_BATCH) {
        const result = await modrinth.installPerformancePack(id, instance.version, undefined, first ? undefined : batch)
        if (result.failed.length === 0) { store.set(perfPackKey(id, true), true); store.set(`perfPackLater.${id}`, PACK_BATCH) }
        else complete = false
      }
      const changed = await modrinth.updatePerformancePack(id, instance.version)
      if (changed === null) complete = false
      else logger.info('client', `Lite-Instanz ${instance.name} aufgefrischt, ${changed} Mods neuer`)
    }
    prepareOptions(store, id, instance.gameDir || crystalPath('instances', id), true)
    if (complete) store.set(`liteFresh.${id}`, launcherVersion)
  })().catch(err => { logger.warn('client', 'Lite-Instanz nicht aufgefrischt', String(err)) })
    .finally(() => { refreshing.delete(id) })
  refreshing.set(id, work)
  return work
}
