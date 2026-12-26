import fs from 'fs'
import os from 'os'
import path from 'path'
import { modDir } from '../paths'

/**
 * Moving over from another client in one go: which of its mods were on, where
 * the HUD elements sat and how big, a few keys, plus the Minecraft options
 * (FOV, sensitivity, key bindings), the server list and the resource packs.
 * Everything lands in one Blossom instance; its previous config is kept next to
 * it as crystal.json.before-import.
 *
 * Lunar: ~/.lunarclient/settings/game/<profile>/mods.json, each mod with
 *   "enabled", an anchor ("topLeft" ...) and x/y measured inward from it.
 * Dawn (Feather until 2026, still writes its "feather" folder): one JSON per
 *   profile, "enabled" as a string, "hudAnchor" and signed hudRelativeX/Y.
 * OneClient (checked against Polyfrost's public source, December 2026): a game
 *   folder per instance (.minecraft for all, shared/<group>, clusters/<name>), in it
 *   config/ and profiles/<name>/, oneconfig/profiles.json says which is in use.
 *   One file per element in huds/, "section" plus relativeX/Y; its mods are files of
 *   their own with "isEnabled" or "enabled".
 * NoRisk: NoRiskClient/profiles/<profile>.json, a list of modules whose place is
 *   an anchor plus the share of the screen (0 to 1).
 * Badlion: BLClient-Mod-Profiles-<version>/<profile>.json. The format isn't
 *   documented, so readBadlion only takes what it recognises: a mod's name with an on/off.
 */

export type ImportSource = 'lunar' | 'dawn' | 'oneclient' | 'norisk' | 'badlion'
export const IMPORT_SOURCES: ImportSource[] = ['lunar', 'dawn', 'oneclient', 'norisk', 'badlion']

export interface DetectedClient {
  source: ImportSource
  name: string
  profiles: string[]
  active: string
}

export interface ImportItem {
  from: string
  to: string
  enabled: boolean
  moved: boolean
}

export interface ImportPreview {
  source: ImportSource
  profile: string
  items: ImportItem[]
  /** Their mods Blossom has nothing like (a minimap, say). */
  unmatched: string[]
  keybinds: string[]
  extras: { options: boolean; servers: boolean; packs: number }
}

export interface ImportResult extends ImportPreview {
  optionsCopied: number
  serversCopied: boolean
  packsCopied: number
  notes: string[]
}

const HOME = os.homedir()
/** Where the launchers keep their folders. */
const DATA = process.platform === 'win32'
  ? process.env.APPDATA || path.join(HOME, 'AppData', 'Roaming')
  : process.platform === 'darwin'
    ? path.join(HOME, 'Library', 'Application Support')
    : process.env.XDG_DATA_HOME || path.join(HOME, '.local', 'share')
const MINECRAFT = process.platform === 'win32' ? path.join(DATA, '.minecraft')
  : process.platform === 'darwin' ? path.join(DATA, 'minecraft') : path.join(HOME, '.minecraft')
const LUNAR_GAME = path.join(HOME, '.lunarclient', 'settings', 'game')
/** Older versions kept their data in the local folder. */
const ONECLIENT = [
  path.join(DATA, 'Polyfrost', 'OneClient'),
  path.join(process.env.LOCALAPPDATA || path.join(HOME, 'AppData', 'Local'), 'Polyfrost', 'OneClient', 'data'),
]
const NORISK = path.join(DATA, 'norisk', 'NoRiskClientV3', 'data', 'profiles')

const LUNAR: Record<string, string> = {
  FPS: 'FPS', CPS: 'CPS', TOGGLE_SNEAK: 'ToggleSneakSprint', ZOOM: 'Zoom', HYPIXEL_MOD: 'HypixelMods',
  HYPIXEL_BEDWARS: 'HypixelBedwars', QUICKPLAY: 'HypixelQuickplay', ARMORSTATUS: 'ArmorDisplay',
  KEYSTROKES: 'Keystrokes', COORDINATES: 'Coordinates', DAY_COUNTER: 'DayCounter', CROSSHAIR: 'Crosshair',
  POTION_EFFECTS: 'PotionEffects', DIRECTION_HUD: 'DirectionHUD', WAYPOINTS: 'Waypoints', HIT_COLOR: 'HitColor',
  SCOREBOARD: 'Scoreboard', TITLES: 'Titles', ITEM_COUNTER: 'ItemCounter', PING: 'Ping', MOTION_BLUR: 'MotionBlur',
  PACK_ORGANIZER: 'PackOrganizer', CHAT: 'Chat', NAMETAG: 'NameTags',
  SCROLLABLE_TOOLTIPS: 'ScrollableTooltips', PARTICLE_CHANGER: 'ParticleChanger', NICK_HIDER: 'NickHider',
  COOLDOWNS: 'Cooldowns', WORLDEDIT_CUI: 'WorldEditCUI', CLOCK: 'Clock', STOPWATCH: 'Stopwatch', PLAYTIME: 'Playtime',
  MEMORY: 'MemoryUsage', COMBO: 'ComboCounter', REACH_DISPLAY: 'ReachDisplay', TIME_CHANGER: 'TimeChanger',
  SERVER_ADDRESS: 'ServerAddress', SATURATION: 'Saturation', COLOR_SATURATION: 'ColorSaturation',
  ITEM_PHYSICS: 'ItemPhysics', TNT_COUNTDOWN: 'TNTCountdown', ITEM_TRACKER: 'ItemTracker', SHINY_POTS: 'ShinyPots',
  '3D_SKINS': '3D Skins', GLINT_COLORIZER: 'Overlays', MOMENTUM: 'MomentumMod', BLOCK_OUTLINE: 'BlockOutline',
  SCREENSHOT: 'ScreenshotUploader', FOV: 'FOVChanger', FOG: 'FogCustomizer', AUTO_TEXT_HOTKEY: 'AutoTextHotkey',
  MUMBLE_LINK: 'MumbleLink', TOTEM_COUNTER: 'TotemPops', '2D_ITEMS': '2D Items', BOSSBAR: 'BossBar',
  FREELOOK: 'Freelook', PVP_INFO: 'PvPInfo', SNAPLOOK: 'Snaplook', TEAM_VIEW: 'TeamView', PACK_DISPLAY: 'PackDisplay',
  MENU_BLUR: 'MenuBlur', HITBOX: 'Hitbox', LIGHTING: 'Lighting', WEATHER_CHANGER: 'WeatherChanger',
  CHUNK_BORDERS: 'ChunkBorders', SOUND_CHANGER: 'BetterSounds', WAILA: 'WAILA', HURT_CAM: 'NoHurtCam',
}

const DAWN: Record<string, string> = {
  bossBar: 'BossBar', blockOverlay: 'BlockOutline', reachDisplay: 'ReachDisplay', armorStatus: 'ArmorDisplay',
  customfog: 'FogCustomizer', weatherchanger: 'WeatherChanger', potionEffects: 'PotionEffects',
  comboDisplay: 'ComboCounter', zoom: 'Zoom', autoText: 'AutoTextHotkey',
  nickHider: 'NickHider', glint: 'Overlays', fps: 'FPS', packdisplay: 'PackDisplay', hitindicator: 'HitMarker',
  crosshair: 'Crosshair', nametags: 'NameTags', hypixel: 'HypixelMods', tooltips: 'ScrollableTooltips',
  perspective: 'Freelook', toggleSprint: 'ToggleSneakSprint', reconnect: 'AutoReconnect', fovChanger: 'FOVChanger',
  coordinates: 'Coordinates', screenshot: 'ScreenshotUploader', timeChanger: 'TimeChanger', keystrokes: 'Keystrokes',
  tps: 'TPSDisplay', scoreboard: 'Scoreboard', stopwatch1: 'Stopwatch', speedMeter: 'SpeedDisplay',
  titletweaker: 'Titles', serverAddress: 'ServerAddress', direction: 'DirectionHUD', particles: 'ParticleChanger',
  waypoints: 'Waypoints', totem: 'TotemPops', ping: 'Ping', packOrganizer: 'PackOrganizer', snaplook: 'Snaplook',
  hitbox: 'Hitbox', itemCounter: 'ItemCounter', playtime: 'Playtime', customChat: 'Chat',
  colorSaturation: 'ColorSaturation', itemPhysic: 'ItemPhysics', motionBlur: 'MotionBlur', saturation: 'Saturation',
  teamtracker: 'TeamView', time: 'Clock', cps: 'CPS', lightleveloverlay: 'LightLevel', tnttimer: 'TNTCountdown',
  systemresources: 'MemoryUsage',
}

/** OneClient: the end of the file name in huds/; '' = left out without a word. */
const ONECLIENT_HUDS: Record<string, string> = {
  fps: 'FPS', cps: 'CPS', ping: 'Ping', tps: 'TPSDisplay', armor: 'ArmorDisplay', potion_effects: 'PotionEffects',
  server_ip: 'ServerAddress', media: 'MediaPlayer', keystrokes: 'Keystrokes', coordinates: 'Coordinates',
  time: 'Clock', day: 'DayCounter', biome: 'BiomeDisplay', direction: 'DirectionHUD', combo: 'ComboCounter',
  reach: 'ReachDisplay', speed: 'SpeedDisplay', playtime: 'Playtime', memory: 'MemoryUsage', saturation: 'Saturation',
  inventory: 'InventoryHUD', resource_pack: 'PackDisplay', stopwatch: 'Stopwatch', player_count: 'PlayerCount',
  position: 'Coordinates', clock: 'Clock', digital_clock: 'Clock', play_time: 'Playtime', item_counter: 'ItemCounter',
  item_tracker: 'ItemTracker', lyrics: 'Lyrics', togglesprint: '',
}

/** OneClient: mods with a config file of their own in config/. */
const ONECLIENT_MODS: Record<string, string> = {
  freelook: 'Freelook', polyblur: 'MotionBlur', polycrosshair: 'Crosshair', polyhitbox: 'Hitbox',
  polysprint: 'ToggleSneakSprint', polytime: 'TimeChanger', polyweather: 'WeatherChanger', colorsaturation: 'ColorSaturation',
  fovchanger: 'FOVChanger', nametag: 'NameTags', autotext: 'AutoTextHotkey', 'custom-block-highlight': 'BlockOutline',
  damagetint: 'HitColor', countdown: 'TNTCountdown', screencapper: 'ScreenshotUploader',
}

const NORISK_MODS: Record<string, string> = {
  FullBright: 'Lighting', FreeLook: 'Freelook', NameTags: 'NameTags', 'Fov Changer': 'FOVChanger',
  'Color Saturation': 'ColorSaturation', MotionBlur: 'MotionBlur', 'Item Counter': 'ItemCounter', 'Shiny Pots': 'ShinyPots',
  ArmorStatus: 'ArmorDisplay', 'Musas Armor Hud': 'ArmorDisplay', 'Combo Counter': 'ComboCounter', CPS: 'CPS', Clock: 'Clock',
  Speedometer: 'SpeedDisplay', 'Reach Display': 'ReachDisplay', Uptime: 'Playtime', 'Day Counter': 'DayCounter',
  TPS: 'TPSDisplay', Coordinates: 'Coordinates', Zoom: 'Zoom', FPS: 'FPS', Ping: 'Ping', 'Custom Crosshair': 'Crosshair',
  ToggleSprint: 'ToggleSneakSprint', 'Potion Status': 'PotionEffects', 'Weather Changer': 'WeatherChanger',
  'Time Changer': 'TimeChanger', Scoreboard: 'Scoreboard', Titles: 'Titles', 'Action Bar': 'ActionBar', HitColor: 'HitColor',
  Hitbox: 'Hitbox', AutoText: 'AutoTextHotkey', 'Resource Pack Display': 'PackDisplay', Keystrokes: 'Keystrokes',
  Screenshot: 'ScreenshotUploader', 'Block Outlines': 'BlockOutline', Particles: 'ParticleChanger',
  SpotifyOverlay: 'MediaPlayer', 'Glint Colorizer': 'Overlays', 'Item Model': '', 'Streamer Mode': 'NickHider',
  'TNT Timer': 'TNTCountdown', 'Low Fire': 'Overlays', Server: 'ServerAddress', 'Auto Reconnect': 'AutoReconnect',
  Saturation: 'Saturation', '3D Skin': '3D Skins', NoHurtCam: 'NoHurtCam', Waypoints: 'Waypoints',
  'ResourcePack Organizer': 'PackOrganizer', 'Light Level': 'LightLevel',
}

/** Badlion's names on top of those that read the same in Lunar and Dawn. */
const BADLION: Record<string, string> = {
  togglesneak: 'ToggleSneakSprint', togglesprint: 'ToggleSneakSprint', armorstatus: 'ArmorDisplay', potionstatus: 'PotionEffects',
  combocounter: 'ComboCounter', itemcounter: 'ItemCounter', perspective: 'Freelook', lightlevel: 'LightLevel',
  blockinfo: 'WAILA', fullbright: 'Lighting', memoryusage: 'MemoryUsage', direction: 'DirectionHUD', time: 'Clock',
}
const plain = (name: string) => name.toLowerCase().replace(/[^a-z0-9]/g, '')
for (const table of [LUNAR, DAWN, NORISK_MODS]) {
  for (const [name, to] of Object.entries(table)) if (to) BADLION[plain(name)] ??= to
}

/** Blossom modules with a place on screen (X, Y, Scale settings). */
const HUD = new Set(['ArmorDisplay', 'BiomeDisplay', 'Clock', 'ComboCounter', 'Cooldowns', 'Coordinates', 'CPS',
  'DayCounter', 'DirectionHUD', 'FPS', 'FrameGraph', 'HypixelBedwars', 'HypixelMods', 'InventoryHUD',
  'ItemCounter', 'ItemTracker', 'Keystrokes', 'LightLevel', 'Lyrics', 'MediaPlayer', 'MemoryUsage', 'MomentumMod',
  'OpponentArmor', 'PackDisplay', 'Ping', 'PlayerCount', 'Playtime', 'PotCounter', 'PotionEffects', 'PvPInfo',
  'ReachDisplay', 'ServerAddress', 'SpeedDisplay', 'Stopwatch', 'TargetHUD',
  'TPSDisplay', 'WAILA', 'Watermark'])

/**
 * Modules that are an action while switched on in Blossom (zoomed in, looking
 * around): turning them on here would leave the game zoomed in. Only their
 * key comes along.
 */
const ACTIONS = new Set(['Zoom', 'Freelook', 'Snaplook'])

/** Rough size of a Blossom element, to line it up with a right or bottom edge. */
const SIZE: Record<string, [number, number]> = {
  Keystrokes: [66, 66], ArmorDisplay: [60, 70], PotionEffects: [132, 42], TargetHUD: [150, 40], Cooldowns: [90, 22],
}

// ------------------------------------------------------------ detection

function readJson(file: string): any {
  try { return JSON.parse(fs.readFileSync(file, 'utf8')) } catch { return null }
}

interface Place {
  /** The file (OneClient: the config folder) the mods are read from. */
  file: string
  /** The game folder with options.txt, servers.dat and resourcepacks. */
  game: string
  /** The client says this is the one in use. */
  active?: boolean
}

function dir(at: string): string[] {
  try { return fs.readdirSync(at) } catch { return [] }
}

const jsons = (at: string) => dir(at).filter(f => f.endsWith('.json')).map(f => f.slice(0, -5))

/** Every profile of a client by the name shown for it. Names from the page are only looked up here, never used as a path. */
function places(source: ImportSource): Map<string, Place> {
  const found = new Map<string, Place>()
  if (source === 'lunar') {
    for (const p of dir(LUNAR_GAME)) {
      const file = path.join(LUNAR_GAME, p, 'mods.json')
      if (fs.existsSync(file)) found.set(p, { file, game: MINECRAFT })
    }
  } else if (source === 'dawn') {
    const groups = path.join(DATA, '.dawn', 'auto-sync', 'groups')
    for (const [name, game] of [...dir(groups).map(g => [g, path.join(groups, g)]), ['.minecraft', MINECRAFT]]) {
      const profiles = path.join(game, 'feather', 'configuration', 'profiles')
      for (const p of jsons(profiles)) found.set(`${p} (${name})`, { file: path.join(profiles, p + '.json'), game })
    }
  } else if (source === 'oneclient') {
    for (const base of ONECLIENT) {
      const games = [['Standard', path.join(base, '.minecraft')],
        ...['shared', 'clusters'].flatMap(kind => dir(path.join(base, kind)).map(g => [g, path.join(base, kind, g)]))]
      for (const [name, game] of games) {
        const inUse = readJson(path.join(game, 'oneconfig', 'profiles.json'))?.activeProfile || ''
        // An instance that plays in a shared folder has nothing of its own here.
        const add = (label: string, file: string, active: boolean) => {
          if (fs.existsSync(file)) found.set(found.has(label) ? `${label} (${path.basename(path.dirname(game))})` : label, { file, game, active })
        }
        add(name, path.join(game, 'config'), !inUse)
        for (const p of dir(path.join(game, 'profiles'))) add(`${p} (${name})`, path.join(game, 'profiles', p), p === inUse)
      }
    }
  } else if (source === 'norisk') {
    // Its own profiles sit in a folder deeper (noriskclient/<name>).
    for (const a of dir(NORISK)) for (const game of [path.join(NORISK, a), ...dir(path.join(NORISK, a)).map(b => path.join(NORISK, a, b))]) {
      const profiles = path.join(game, 'NoRiskClient', 'profiles')
      for (const p of jsons(profiles)) found.set(`${p} (${path.basename(game)})`, { file: path.join(profiles, p + '.json'), game })
    }
  } else {
    for (const d of dir(MINECRAFT).filter(d => /^BLClient.*Profiles/i.test(d))) {
      const version = d.replace(/^BLClient.*Profiles-?/i, '')
      for (const p of jsons(path.join(MINECRAFT, d))) found.set(version ? `${p} (${version})` : p, { file: path.join(MINECRAFT, d, p + '.json'), game: MINECRAFT })
    }
  }
  return found
}

const NAMES: Record<ImportSource, string> = { lunar: 'Lunar', dawn: 'Dawn', oneclient: 'OneClient', norisk: 'NoRisk', badlion: 'Badlion' }

export function detectClients(): DetectedClient[] {
  const found: DetectedClient[] = []
  for (const source of IMPORT_SOURCES) {
    const at = places(source)
    const profiles = [...at.keys()]
    if (!profiles.length) continue
    // The one they had in use, else the one changed last.
    const changed = (p: string) => {
      const { file, game, active } = at.get(p)!
      // OneClient: the game folder played in last, and in it the profile in use.
      if (source === 'oneclient' && !active) return 0
      try { return fs.statSync(source === 'oneclient' ? path.join(game, 'options.txt') : file).mtimeMs } catch { return 0 }
    }
    const inUse = source === 'lunar' && readJson(path.join(LUNAR_GAME, 'profile_manager.json'))
    const lunar = Array.isArray(inUse) ? inUse.find((p: any) => p.active)?.name : undefined
    const active = at.has(lunar) ? lunar : profiles.reduce((a, b) => (changed(b) > changed(a) ? b : a))
    found.push({ source, name: NAMES[source], profiles, active })
  }
  return found
}

// ------------------------------------------------------------ reading

interface Parsed {
  name: string
  to: string
  enabled: boolean
  /** Anchor as [horizontal, vertical]: -1 left/top, 0 centre, 1 right/bottom, with the offsets inward. */
  anchor?: [number, number]
  dx?: number
  dy?: number
  /** The offsets are a share of the screen (0 to 1) instead of pixels. */
  share?: boolean
  scale?: number
}

interface Read {
  mods: Parsed[]
  unmatched: string[]
  /** Key by module: a name such as KEY_C, or a GLFW code (-1 for a mouse button). */
  keys: Record<string, string | number>
}

/** "topLeft", "BottomCenter", "MIDDLE_RIGHT", "Center": which side, wherever the words are split. */
function anchorOf(position: string): [number, number] {
  const p = position.toLowerCase()
  const v = p.startsWith('top') ? -1 : p.startsWith('bottom') ? 1 : 0
  const h = p.endsWith('left') ? -1 : p.endsWith('right') ? 1 : 0
  return [h, v]
}

function readLunar(file: string): Read {
  const json = readJson(file) || {}
  const mods: Parsed[] = []
  const unmatched: string[] = []
  const keys: Read['keys'] = {}
  for (const [id, raw] of Object.entries<any>(json)) {
    if (!raw || typeof raw !== 'object') continue
    const to = LUNAR[id]
    if (!to) { if (raw.enabled) unmatched.push(id); continue }
    const item: Parsed = { name: id, to, enabled: raw.enabled === true }
    if (typeof raw.x === 'number' && typeof raw.y === 'number' && raw.position) {
      item.anchor = anchorOf(String(raw.position))
      // Lunar measures inward from the anchor on every side.
      item.dx = raw.x
      item.dy = raw.y
    }
    const scale = Number(raw.options?.scale)
    if (scale > 0) item.scale = scale
    if (id === 'ZOOM' && raw.options?.zoomKeybind) keys.Zoom = String(raw.options.zoomKeybind)
    mods.push(item)
  }
  return { mods, unmatched, keys }
}

function readDawn(file: string): Read {
  const json = readJson(file) || {}
  const mods: Parsed[] = []
  const unmatched: string[] = []
  for (const [id, raw] of Object.entries<any>(json)) {
    if (!raw || typeof raw !== 'object') continue
    const on = String(raw.enabled) === 'true'
    const to = DAWN[id]
    if (!to) { if (on) unmatched.push(id); continue }
    const item: Parsed = { name: id, to, enabled: on }
    if (raw.hudAnchor && raw.hudRelativeX !== undefined) {
      item.anchor = anchorOf(String(raw.hudAnchor))
      // Its offsets are signed (negative is up and left), so inward
      // from a right or bottom edge is the negative of the value.
      const x = Number(raw.hudRelativeX) || 0, y = Number(raw.hudRelativeY) || 0
      item.dx = item.anchor[0] === 1 ? -x : x
      item.dy = item.anchor[1] === 1 ? -y : y
    }
    const scale = Number(raw.hudScale)
    if (scale > 0) item.scale = scale
    mods.push(item)
  }
  return { mods, unmatched, keys: {} }
}

function readOneClient(config: string): Read {
  const mods: Parsed[] = []
  const unmatched: string[] = []
  for (const name of jsons(path.join(config, 'huds'))) {
    // "1115-fps.json": the element's number, then its kind. Those there is only one of have no
    // number, like the vanilla ones (hotbar, hearts), which stay where Minecraft has them.
    const id = name.replace(/^\d+-/, '')
    if (id === name && !ONECLIENT_HUDS[id]) continue
    const raw = readJson(path.join(config, 'huds', name + '.json'))
    if (!raw) continue
    const to = ONECLIENT_HUDS[id]
    if (!to) { if (!raw.hidden && to === undefined) unmatched.push(id); continue }
    // Two of theirs can be one of ours: the one that shows counts.
    const twin = mods.findIndex(m => m.to === to)
    if (twin >= 0) { if (raw.hidden || mods[twin].enabled) continue; mods.splice(twin, 1) }
    const item: Parsed = { name: id, to, enabled: raw.hidden !== true }
    if (raw.section?.value && typeof raw.relativeX === 'number' && typeof raw.relativeY === 'number') {
      item.anchor = anchorOf(String(raw.section.value))
      // Without a posSchema the offsets are in thirds of the screen, since then in pixels.
      item.share = !(Number(raw.posSchema) >= 1)
      item.dx = item.share ? raw.relativeX / 3 : raw.relativeX
      item.dy = item.share ? raw.relativeY / 3 : raw.relativeY
    }
    if (Number(raw.customScale) > 0) item.scale = Number(raw.customScale)
    mods.push(item)
  }
  for (const [id, to] of Object.entries(ONECLIENT_MODS)) {
    const raw = readJson(path.join(config, id + '.json'))
    const on = raw?.isEnabled ?? raw?.enabled
    if (typeof on === 'boolean') mods.push({ name: id, to, enabled: on })
  }
  return { mods, unmatched, keys: {} }
}

function readNoRisk(file: string): Read {
  const list = readJson(file)?.modules
  const mods: Parsed[] = []
  const unmatched: string[] = []
  const keys: Read['keys'] = {}
  for (const module of Array.isArray(list) ? list : []) {
    const values = Object.fromEntries((Array.isArray(module?.values) ? module.values : []).map((v: any) => [v?.name, v?.value]))
    if (typeof values.isEnabled !== 'boolean') continue
    const to = NORISK_MODS[module.name]
    if (!to) { if (values.isEnabled && to === undefined) unmatched.push(String(module.name)); continue }
    // Two of theirs can be one of ours: the one that is on counts.
    const twin = mods.findIndex(m => m.to === to)
    if (twin >= 0) { if (!values.isEnabled || mods[twin].enabled) continue; mods.splice(twin, 1) }
    const item: Parsed = { name: module.name, to, enabled: values.isEnabled }
    const at = values.anchorPosition
    const x = Number(at?.relativX), y = Number(at?.relativY)
    // 0/0 is where every element starts out: nobody put it there.
    if (at?.anchor && (x || y)) {
      item.anchor = anchorOf(String(at.anchor).replace('_', ''))
      item.share = true
      item.dx = item.anchor[0] < 0 ? x : item.anchor[0] > 0 ? 1 - x : x - 0.5
      item.dy = item.anchor[1] < 0 ? y : item.anchor[1] > 0 ? 1 - y : y - 0.5
    }
    if (Number(values.hudScale) > 0) item.scale = Number(values.hudScale)
    const key = to === 'Zoom' ? values.zoomKey : to === 'Freelook' ? values.key : null
    if (key?.type === 'MOUSE') keys[to] = -1
    else if (key?.code > 0) keys[to] = key.code
    mods.push(item)
  }
  return { mods, unmatched, keys }
}

function readBadlion(file: string): Read {
  const mods: Parsed[] = []
  const add = (name: unknown, on: unknown) => {
    const to = typeof name === 'string' ? BADLION[plain(name)] : undefined
    if (to && typeof on === 'boolean' && !mods.some(m => m.to === to)) mods.push({ name: String(name), to, enabled: on })
  }
  const walk = (node: any, key: string | null, depth: number) => {
    if (!node || typeof node !== 'object' || depth > 5) return
    const on = node.enabled ?? node.isEnabled ?? node.toggled
    add(node.name ?? key, on)
    if (node.name) add(key, on)
    for (const [k, v] of Object.entries(node)) walk(v, Array.isArray(node) ? null : k, depth + 1)
  }
  walk(readJson(file), null, 0)
  return { mods, unmatched: [], keys: {} }
}

const READERS: Record<ImportSource, (file: string) => Read> =
  { lunar: readLunar, dawn: readDawn, oneclient: readOneClient, norisk: readNoRisk, badlion: readBadlion }

function read(source: ImportSource, profile: string): Read & { game: string } {
  const place = places(source).get(profile)
  if (!place) return { mods: [], unmatched: [], keys: {}, game: MINECRAFT }
  return { ...READERS[source](place.file), game: place.game }
}

// ------------------------------------------------------------ preview

function packsIn(dir: string): string[] {
  try { return fs.readdirSync(dir).filter(f => !f.startsWith('.')) } catch { return [] }
}

export function previewImport(source: ImportSource, profile: string, gameDir?: string): ImportPreview {
  const { mods, unmatched, keys, game } = read(source, profile)
  const have = gameDir ? new Set(packsIn(path.join(gameDir, 'resourcepacks'))) : new Set<string>()
  return {
    source,
    profile,
    items: mods.map(m => ({ from: m.name, to: m.to, enabled: m.enabled && !ACTIONS.has(m.to), moved: m.anchor !== undefined && HUD.has(m.to) })),
    unmatched,
    keybinds: Object.entries(keys).map(([mod, key]) => `${mod}: ${typeof key === 'string' ? key.replace(/^KEY_/, '') : key < 0 ? 'Maustaste' : keyName(key)}`),
    extras: {
      options: fs.existsSync(path.join(game, 'options.txt')),
      servers: fs.existsSync(path.join(game, 'servers.dat')),
      packs: packsIn(path.join(game, 'resourcepacks')).filter(p => !have.has(p)).length,
    },
  }
}

// ------------------------------------------------------------ applying

/** The GUI size Minecraft will use on this screen with this gui scale (0 = auto), as Minecraft works it out. */
export function guiSize(screen: { width: number; height: number }, guiScaleOption: number): { width: number; height: number } {
  let scale = 1
  const max = guiScaleOption > 0 ? guiScaleOption : 1000
  while (scale < max && screen.width / (scale + 1) >= 320 && screen.height / (scale + 1) >= 240) scale++
  return { width: Math.floor(screen.width / scale), height: Math.floor(screen.height / scale) }
}

function optionValue(file: string, key: string): string | null {
  try {
    const line = fs.readFileSync(file, 'utf8').split(/\r?\n/).find(l => l.startsWith(key + ':'))
    return line ? line.slice(key.length + 1) : null
  } catch { return null }
}

/** The name to show for a GLFW code. */
function keyName(code: number): string {
  if (code > 32 && code < 97) return String.fromCharCode(code)
  if (code >= 290 && code <= 314) return 'F' + (code - 289)
  return ({ 32: 'Leertaste', 258: 'Tab', 340: 'Shift links', 341: 'Strg links', 342: 'Alt links', 344: 'Shift rechts' } as Record<number, string>)[code] ?? 'Taste ' + code
}

/** GLFW key code for a Lunar key name such as KEY_C or KEY_F5; null for mouse buttons and unknown names. */
function glfwKey(name: string): number | null {
  const k = name.replace(/^KEY_/, '').toUpperCase()
  if (/^[A-Z]$/.test(k)) return k.charCodeAt(0)
  if (/^[0-9]$/.test(k)) return k.charCodeAt(0)
  const f = /^F([0-9]{1,2})$/.exec(k)
  if (f) return 289 + Number(f[1])
  const named: Record<string, number> = {
    SPACE: 32, TAB: 258, GRAVE: 96, MINUS: 45, EQUALS: 61, LBRACKET: 91, RBRACKET: 93, SEMICOLON: 59,
    APOSTROPHE: 39, BACKSLASH: 92, COMMA: 44, PERIOD: 46, SLASH: 47, LSHIFT: 340, RSHIFT: 344,
    LCONTROL: 341, RCONTROL: 345, LMENU: 342, RMENU: 346, CAPITAL: 280,
  }
  return named[k] ?? null
}

/** Minecraft options worth taking along: how the game feels and the keys, not the video settings of another PC. */
const OPTION_KEYS = /^(fov|fovEffectScale|mouseSensitivity|rawMouseInput|invertYMouse|gamma|guiScale|chatScale|chatOpacity|chatWidth|chatHeightFocused|chatHeightUnfocused|chatLineSpacing|textBackgroundOpacity|autoJump|toggleCrouch|toggleSprint|bobView|damageTiltStrength|screenEffectScale|showSubtitles|soundCategory_[a-z_]+|key_.+):/

function mergeOptions(fromFile: string, toFile: string): number {
  let from: string[]
  try { from = fs.readFileSync(fromFile, 'utf8').split(/\r?\n/) } catch { return 0 }
  const take = new Map<string, string>()
  for (const line of from) {
    if (OPTION_KEYS.test(line)) take.set(line.slice(0, line.indexOf(':')), line)
  }
  if (!take.size) return 0
  let lines: string[] = []
  try { lines = fs.readFileSync(toFile, 'utf8').split(/\r?\n/) } catch {}
  const out = lines.filter(l => l.trim()).map(l => {
    const key = l.slice(0, l.indexOf(':'))
    const line = take.get(key)
    if (line !== undefined) { take.delete(key); return line }
    return l
  })
  out.push(...take.values())
  fs.writeFileSync(toFile, out.join('\n') + '\n')
  return from.filter(l => OPTION_KEYS.test(l)).length
}

export async function applyImport(
  source: ImportSource,
  profile: string,
  gameDir: string,
  screen: { width: number; height: number },
): Promise<ImportResult> {
  const preview = previewImport(source, profile, gameDir)
  const { mods, keys, game } = read(source, profile)
  const notes: string[] = []

  // Minecraft options first: the gui scale decides where the HUD elements go.
  const options = path.join(gameDir, 'options.txt')
  const optionsCopied = mergeOptions(path.join(game, 'options.txt'), options)
  const gui = guiSize(screen, Number(optionValue(options, 'guiScale') ?? 0) || 0)

  const configDir = path.join(modDir(gameDir), 'config')
  const configFile = path.join(configDir, 'crystal.json')
  fs.mkdirSync(configDir, { recursive: true })
  const config = readJson(configFile) || {}
  if (fs.existsSync(configFile)) fs.copyFileSync(configFile, configFile + '.before-import')
  config.modules = config.modules || {}

  for (const mod of mods) {
    const entry = config.modules[mod.to] || {}
    if (!ACTIONS.has(mod.to)) entry.enabled = mod.enabled
    if (HUD.has(mod.to) && mod.anchor) {
      const [w, h] = SIZE[mod.to] || [56, 12]
      const scale = Math.max(0.5, Math.min(2, mod.scale ?? 1))
      const sw = w * scale, sh = h * scale
      const [ah, av] = mod.anchor
      const dx = mod.dx! * (mod.share ? gui.width : 1), dy = mod.dy! * (mod.share ? gui.height : 1)
      const x = ah < 0 ? dx : ah > 0 ? gui.width - sw - dx : gui.width / 2 - sw / 2 + dx
      const y = av < 0 ? dy : av > 0 ? gui.height - sh - dy : gui.height / 2 - sh / 2 + dy
      entry.settings = {
        ...(entry.settings || {}),
        X: Math.round(Math.max(0, Math.min(gui.width - 4, x))),
        Y: Math.round(Math.max(0, Math.min(gui.height - 4, y))),
        Scale: Math.round(scale * 10) / 10,
      }
    }
    config.modules[mod.to] = entry
  }
  for (const [mod, key] of Object.entries(keys)) {
    const code = typeof key === 'string' ? glfwKey(key) : key < 0 ? null : key
    if (code === null) { notes.push(`Die Taste für ${mod} ist eine Maustaste; Blossom-Module gehen nur auf Tastatur-Tasten.`); continue }
    config.modules[mod] = { ...(config.modules[mod] || {}), keybind: code }
  }
  fs.writeFileSync(configFile, JSON.stringify(config, null, 2))

  // The server list only when this instance has none yet: an existing one is never replaced.
  let serversCopied = false
  const servers = path.join(gameDir, 'servers.dat')
  if (fs.existsSync(path.join(game, 'servers.dat'))) {
    if (!fs.existsSync(servers)) { fs.copyFileSync(path.join(game, 'servers.dat'), servers); serversCopied = true }
    else notes.push('Die Serverliste dieser Instanz bleibt, wie sie ist.')
  }

  // Resource packs that aren't here yet.
  let packsCopied = 0
  const packDir = path.join(gameDir, 'resourcepacks')
  fs.mkdirSync(packDir, { recursive: true })
  const have = new Set(packsIn(packDir))
  for (const pack of packsIn(path.join(game, 'resourcepacks'))) {
    if (have.has(pack)) continue
    try {
      await fs.promises.cp(path.join(game, 'resourcepacks', pack), path.join(packDir, pack), { recursive: true })
      packsCopied++
    } catch { notes.push(`Resource Pack „${pack}“ ließ sich nicht kopieren.`) }
  }

  return { ...preview, optionsCopied, serversCopied, packsCopied, notes }
}
