// In-world test: generates a flat test world with the official Minecraft server,
// then starts the game with Crystal straight into it. Crystal's SmokeTest hook
// (-Dcrystal.smoke.screenshot) gives the player armor, switches to the front
// camera, saves a screenshot and quits. The script then reports errors from the
// game log and where the screenshot is.
//
// Test settings: ColorSaturation on (saturation 1.7, hue 40), icon Armor HUD,
// and a hat, wings and aura from the cosmetics loadout.
//
// Usage: node scripts/smoke-world.cjs   (after `npm run build:main` and the client jar build)
// CRYSTAL_SMOKE_ROOT reuses a data folder with already downloaded assets.
const path = require('path')
const fs = require('fs')
const os = require('os')
const Module = require('module')

const launcherRoot = path.resolve(__dirname, '..')
const originalLoad = Module._load
Module._load = function (request, ...rest) {
  if (request === 'electron') {
    return {
      app: { isPackaged: false, getAppPath: () => launcherRoot, getVersion: () => 'smoke', getPath: () => os.tmpdir() },
      dialog: {}, BrowserWindow: { getFocusedWindow: () => null }, shell: {}, nativeImage: {},
    }
  }
  return originalLoad.call(this, request, ...rest)
}

// CRYSTAL_SMOKE_VERSION picks the Minecraft version (a Crystal jar for it must be built).
const VERSION = process.env.CRYSTAL_SMOKE_VERSION || '1.21.11'
const dataRoot = process.env.CRYSTAL_SMOKE_ROOT || fs.mkdtempSync(path.join(os.tmpdir(), 'crystal-smoke-'))
const { setCrystalRoot } = require(path.join(launcherRoot, 'dist/main/paths.js'))
setCrystalRoot(dataRoot)
const platform = require(path.join(launcherRoot, 'dist/main/minecraft/platform.js'))
const Store = require(path.join(launcherRoot, 'node_modules/electron-store'))
const { MinecraftManager } = require(path.join(launcherRoot, 'dist/main/minecraft/MinecraftManager.js'))

const { requiredJavaMajor } = require(path.join(launcherRoot, 'dist/main/minecraft/versions.js'))
const log = (...a) => console.log('[smoke-world]', ...a)
const { prepareOptions, threadDump, findServerJava, generateWorld } = require('./smoke-common.cjs')

function writeTestSettings(gameDir) {
  const configDir = path.join(gameDir, '.blossom', 'config')
  fs.mkdirSync(configDir, { recursive: true })
  // CRYSTAL_SMOKE_CONFIG plays with someone's own module settings instead (a blossom.json).
  if (process.env.CRYSTAL_SMOKE_CONFIG) return fs.copyFileSync(process.env.CRYSTAL_SMOKE_CONFIG, path.join(configDir, 'blossom.json'))
  fs.writeFileSync(path.join(configDir, 'blossom.json'), JSON.stringify({
    modules: {
      ColorSaturation: { enabled: true, settings: { Saturation: 1.7, Hue: 40, Brightness: 1.0, Contrast: 1.1 } },
      ArmorDisplay: { enabled: true, settings: { Style: 'Icons', Background: true } },
      // Modules added in 1.1.8, switched on so a broken mixin or shader shows up here.
      MotionBlur: { enabled: true, settings: { Strength: 40 } },
      TextStyle: { enabled: true, settings: { 'Schriftart': 'Chewy' } },
      ShinyPots: { enabled: true },
      'Kisten-Suche': { enabled: true },
      'Item-Infos': { enabled: true },
      'Inventar-Platz': { enabled: true },
      'XP-Anzeige': { enabled: true },
      'Kilometerzähler': { enabled: true },
      Essen: { enabled: true },
      HitColor: { enabled: true },
      NameTags: { enabled: true },
      // 1.5: the frame graph, so its bars show in the HUD screenshot.
      FrameGraph: { enabled: true },
      SkyColor: { enabled: true, settings: { 'Farbe von': 'Mint' } },
      // 1.6: runs its distance checks on every entity and block entity drawn.
      RenderLimits: { enabled: true },
      PotCounter: { enabled: true },
      HitMarker: { enabled: true },
      TotemPops: { enabled: true },
      Overlays: { enabled: true, settings: { 'Glanz färben': true } },
      KillEffect: { enabled: true },
      InventoryHUD: { enabled: true, settings: { X: 300, Y: 4 } },
      // Shows the real song if Spotify plays on the test machine, nothing otherwise.
      Spotify: { enabled: true, settings: { X: 240, Y: 180 } },
      Lyrics: { enabled: true, settings: { X: 150, Y: 150 } },
      TargetHUD: { enabled: true, settings: { X: 250, Y: 40 } },
      PotionEffects: { enabled: true, settings: { X: 250, Y: 90 } },
      Cooldowns: { enabled: true },
      ReachDisplay: { enabled: true },
      PerformanceMode: { enabled: true },
      // 1.7 wave 1: new and reworked modules, in a column of their own so the screenshot reads.
      HeldItem: { enabled: true, settings: { Size: 0.6 } },
      MinecraftHUD: { enabled: true, settings: { 'Herzen X': -60, 'Herzen Y': 12, 'Hunger X': 60, 'Hunger Y': 12, 'Hunger Größe': 1.2 } },
      ShulkerPreview: { enabled: true },
      ChatHeads: { enabled: true },
      SmartDisconnect: { enabled: true },
      ArrowCounter: { enabled: true, settings: { X: 150, Y: 52, 'Nur mit Bogen in der Hand': false } },
      DayCounter: { enabled: true, settings: { X: 150, Y: 76, 'Zeit bis Nacht/Tag': true } },
      MemoryUsage: { enabled: true, settings: { X: 150, Y: 88 } },
      Saturation: { enabled: true },
      Stopwatch: { enabled: true, settings: { X: 150, Y: 100, Zehntelsekunden: true } },
      DirectionHUD: { enabled: true, settings: { X: 150, Y: 112 } },
      BiomeDisplay: { enabled: true, settings: { X: 150, Y: 124, 'Dimension zeigen': true } },
      OpponentArmor: { enabled: true, settings: { X: 150, Y: 136 } },
      DeathCoords: { enabled: true },
      NoHurtCam: { enabled: true, settings: { 'Stärke (%)': 30 } },
      ItemPhysics: { enabled: true },
      ParticleChanger: { enabled: true },
      BetterSounds: { enabled: true },
      ServerAddress: { enabled: true },
      '3D Skins': { enabled: true },
      WorldEditCUI: { enabled: true },
      // Crystal+ HUD styles, one per line at the default top-left positions,
      // so the screenshot shows each of them (the profile below unlocks them).
      FPS: { enabled: true, settings: { Background: true, 'BG Opacity': 70, 'BG Style': 'Gradient (Blossom+)' } },
      CPS: { enabled: true, settings: { Background: true, 'BG Opacity': 70, 'BG Style': 'Split (Blossom+)' } },
      Coordinates: { enabled: true, settings: { Background: true, 'BG Opacity': 70, 'BG Style': 'Rainbow (Blossom+)' } },
    },
  }, null, 2))

  // The owner rank (which includes Crystal+), so perk and owner-only modules run in the test too.
  const profileDir = path.join(dataRoot, 'config')
  fs.mkdirSync(profileDir, { recursive: true })
  fs.writeFileSync(path.join(profileDir, 'profile.json'), JSON.stringify({ perks: true, rank: 'owner' }))
  // CRYSTAL_SMOKE_THEME: the launcher theme the game should take its colours from (theme.json, as ThemeSync writes it).
  const THEMES = {
    blossom: { accent: '0xFFFF4F9A', accent2: '0xFFFF9CC8', bg: '0xFF000000', panel: '0xFF0D080B', card: '0xFF150D11', border: '0xFF321C27', text: '0xFFFAEEF4', muted: '0xFFA08693' },
    'nexora-red': { accent: '0xFFC3493A', accent2: '0xFFD6685A', bg: '0xFF000000', panel: '0xFF111113', card: '0xFF17171A', border: '0xFF26272A', text: '0xFFF0F0F0', muted: '0xFF8A8A8C' },
    void: { accent: '0xFFFFFFFF', accent2: '0xFFB4B4D2', bg: '0xFF030306', panel: '0xFF08080E', card: '0xFF0D0D16', border: '0xFF181826', text: '0xFFF0F0FA', muted: '0xFF78788C' },
    custom: { accent: '0xFF3A7BD5', accent2: '0xFF34D399', bg: '0xFF05080F', panel: '0xFF0B1220', card: '0xFF111A2C', border: '0xFF1E2A44', text: '0xFFE8EEFA', muted: '0xFF8090A8' },
  }
  const theme = process.env.CRYSTAL_SMOKE_THEME
  if (theme && THEMES[theme]) fs.writeFileSync(path.join(profileDir, 'theme.json'), JSON.stringify({ id: theme, colors: THEMES[theme] }))

  const cosmeticsDir = path.join(dataRoot, 'cosmetics')
  fs.mkdirSync(cosmeticsDir, { recursive: true })
  // The launcher's real cosmetic data and shapes, compiled on the fly, so the
  // test renders exactly what a player would have equipped.
  const esbuild = require(path.join(launcherRoot, 'node_modules/esbuild'))
  const out = esbuild.buildSync({
    stdin: {
      contents: "export { COSMETICS_BY_SLOT, gameItem, buildGameCatalog } from './cosmetics'",
      resolveDir: path.join(launcherRoot, 'src/renderer/data'),
      loader: 'ts',
    },
    bundle: true, format: 'cjs', platform: 'node', write: false,
  })
  const mod = { exports: {} }
  new Function('module', 'exports', 'require', out.outputFiles[0].text)(mod, mod.exports, require)
  const { COSMETICS_BY_SLOT, gameItem, buildGameCatalog } = mod.exports

  // 3D model cosmetics (hat, wings, backpack) next to block ones (mask, pet)
  // and an aura, the way the launcher writes them.
  const pick = { hat: 'md-ufo', wings: 'md-dragon-wings-3d', backpack: 'md-soul-scythe', aura: 'au-hearts', pet: 'md-pet-turtle' }
  const loadout = {}
  for (const [slot, id] of Object.entries(pick)) {
    const def = COSMETICS_BY_SLOT[slot].find(d => d.id === id)
    loadout[slot] = gameItem(def, {})
  }
  fs.writeFileSync(path.join(cosmeticsDir, 'loadout.json'), JSON.stringify(loadout, null, 2))

  // The catalog for the in-game Cosmetics menu, with two outfits; rank items show up locked.
  fs.writeFileSync(path.join(cosmeticsDir, 'catalog.json'), JSON.stringify({ favorites: ['ht-crown', 'md-rubber-duck', 'md-pet-owl'], ...buildGameCatalog({
    canUse: def => !def.requiredRank, capes: [], outfits: [{ name: 'PvP', loadout: pick }, { name: 'Bauen', loadout: {} }],
  }) }))

  // A striped cape, so CapeFlutter's Wavy Cloth shows up as bent stripes in
  // the back-view screenshot (a flat cape would keep them straight).
  fs.writeFileSync(path.join(cosmeticsDir, 'equipped_cape.png'), stripedCapePng())

  // Blossom Packs: a shared pack and a selection from it, as another instance would have left them.
  const packsDir = path.join(dataRoot, 'packs')
  const testPack = path.join(packsDir, 'library', 'Test Pack')
  const items = path.join(testPack, 'assets/minecraft/textures/item')
  fs.mkdirSync(items, { recursive: true })
  fs.writeFileSync(path.join(testPack, 'pack.mcmeta'), JSON.stringify({ pack: { pack_format: 46, description: 'Test' } }))
  for (const name of ['end_crystal', 'totem_of_undying', 'netherite_sword']) fs.writeFileSync(path.join(items, name + '.png'), stripedCapePng())
  const choices = { crystal: 'Test Pack', totem: 'Test Pack' }
  fs.writeFileSync(path.join(packsDir, 'settings.json'), JSON.stringify({ choices, sets: { PvP: choices, Bauen: {} }, fetched: true }))
}

/** 64x32 cape texture with horizontal stripes on the visible face, encoded as PNG without dependencies. */
function stripedCapePng() {
  const zlib = require('zlib')
  const w = 64, h = 32
  const raw = Buffer.alloc((w * 4 + 1) * h)
  for (let y = 0; y < h; y++) {
    raw[y * (w * 4 + 1)] = 0 // filter: none
    for (let x = 0; x < w; x++) {
      const stripe = Math.floor(y / 2) % 2 === 0
      const [r, g, b] = stripe ? [91, 138, 245] : [255, 213, 77]
      const o = y * (w * 4 + 1) + 1 + x * 4
      raw[o] = r; raw[o + 1] = g; raw[o + 2] = b; raw[o + 3] = 255
    }
  }
  const crcTable = Array.from({ length: 256 }, (_, n) => {
    let c = n
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
    return c >>> 0
  })
  const crc = buf => { let c = 0xffffffff; for (const byte of buf) c = crcTable[(c ^ byte) & 0xff] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0 }
  const chunk = (type, data) => {
    const len = Buffer.alloc(4); len.writeUInt32BE(data.length)
    const body = Buffer.concat([Buffer.from(type), data])
    const sum = Buffer.alloc(4); sum.writeUInt32BE(crc(body))
    return Buffer.concat([len, body, sum])
  }
  const ihdr = Buffer.alloc(13)
  ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4)
  ihdr[8] = 8; ihdr[9] = 6; ihdr[10] = 0; ihdr[11] = 0; ihdr[12] = 0
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0)),
  ])
}

;(async () => {
  log(`platform=${process.platform} dataRoot=${dataRoot} version=${VERSION}`)
  // Without a new enough Java installed, use the one the launcher downloads for this version.
  const java = findServerJava(platform, requiredJavaMajor(VERSION))
    || await new MinecraftManager(new Store({ cwd: dataRoot, name: 'smoke-store' })).ensureJava(VERSION, () => {})
  if (!java) throw new Error(`no Java ${requiredJavaMajor(VERSION)} found for the world generator`)

  const worldDir = await generateWorld(dataRoot, VERSION, java, log)
  const gameDir = path.join(dataRoot, 'instances', 'smoke-world')
  const saveDir = path.join(gameDir, 'saves', 'smoke')
  fs.rmSync(saveDir, { recursive: true, force: true })
  fs.mkdirSync(path.dirname(saveDir), { recursive: true })
  fs.cpSync(worldDir, saveDir, { recursive: true })
  writeTestSettings(gameDir)
  prepareOptions(gameDir)

  const shotName = 'crystal-smoke.png'
  fs.rmSync(path.join(gameDir, 'screenshots', shotName), { force: true })

  const manager = new MinecraftManager(new Store({ cwd: dataRoot, name: 'smoke-store' }))
  const profile = { username: 'BlossomTester', uuid: '00196142-0019-3019-8001-00196142c1a5', accessToken: 'offline', type: 'offline' }
  let pid = null
  // Players get the performance pack on their first Crystal launch, so the test
  // plays with it too (proves Crystal still renders correctly next to Sodium).
  if (process.env.CRYSTAL_SMOKE_PERFPACK) {
    const { ModrinthService } = require(path.join(launcherRoot, 'dist/main/minecraft/ModrinthService.js'))
    const pack = await new ModrinthService().installPerformancePack('smoke-world', VERSION)
    log('performance pack', JSON.stringify(pack))
    if (pack.failed.length) throw new Error('performance pack install failed')
  }
  // CRYSTAL_SMOKE_VULKAN=1 puts the instance on Vulkan the way the launcher does.
  if (process.env.CRYSTAL_SMOKE_VULKAN) {
    const { ModrinthService } = require(path.join(launcherRoot, 'dist/main/minecraft/ModrinthService.js'))
    const { applyVulkan } = require(path.join(launcherRoot, 'dist/main/minecraft/Vulkan.js'))
    const problem = await applyVulkan(new Store({ cwd: dataRoot, name: 'smoke-store' }), new ModrinthService(), 'smoke-world', VERSION, gameDir, true)
    if (problem) throw new Error(`no Vulkan: ${problem}`)
    // Polydium 1.5.3 on goes back to OpenGL without a real graphics card, and the test machine has none.
    // 1.5.2 still draws with Mesa's Vulkan for the processor, so it takes the place of whatever came.
    const mods = path.join(gameDir, 'mods'), latest = fs.readdirSync(mods).find(f => /^polydium-.*\+1\.21\.11\.jar$/.test(f))
    if (latest) {
      const jar = Buffer.from(await (await fetch('https://cdn.modrinth.com/data/hbSfT032/versions/Nq8emzjv/polydium-1.5.2%2B1.21.11.jar')).arrayBuffer())
      if (require('crypto').createHash('sha1').update(jar).digest('hex') !== '135fe8dd0972e830ad8d3d123d6bdece1a2148ef') throw new Error('Polydium 1.5.2 arrived damaged')
      fs.rmSync(path.join(mods, latest))
      fs.writeFileSync(path.join(mods, 'polydium-1.5.2+1.21.11.jar'), jar)
      log(`Vulkan test with Polydium 1.5.2 in place of ${latest}`)
    }
  }
  // Extra mods for this run only (';'-separated jars); the ones from an earlier run are removed first.
  const modsDir = path.join(gameDir, 'mods')
  const extraList = path.join(gameDir, '.smoke-extra-mods')
  if (fs.existsSync(extraList)) {
    for (const name of fs.readFileSync(extraList, 'utf8').split('\n').filter(Boolean)) fs.rmSync(path.join(modsDir, name), { force: true })
    fs.rmSync(extraList)
  }
  const extras = (process.env.CRYSTAL_SMOKE_EXTRA_MODS || '').split(';').filter(Boolean)
  if (extras.length) {
    fs.mkdirSync(modsDir, { recursive: true })
    for (const jar of extras) fs.copyFileSync(jar, path.join(modsDir, path.basename(jar)))
    fs.writeFileSync(extraList, extras.map(j => path.basename(j)).join('\n'))
    log('extra mods', extras.map(j => path.basename(j)).join(', '))
  }
  // Another Crystal player via a local Crystal server (smoke-peer.cjs).
  const peers = await require('./smoke-peer.cjs').startPeerTest(dataRoot, log)
  // A second, made-up account for the switch in the running game.
  const { AccountGate } = require(path.join(launcherRoot, 'dist/main/auth/AccountGate.js'))
  const gate = await new AccountGate().open(async uuid => ({ profile: { username: 'BlossomZwei', uuid, accessToken: 'smoke-session', type: 'microsoft' } }))
  log('launching')
  const launch = () => manager.launch({
    version: VERSION, instanceId: 'smoke-world', gameDir, username: profile.username, profile, maxRam: Number(process.env.CRYSTAL_SMOKE_RAM || 3072),
    // CRYSTAL_SMOKE_ZGC=1 plays with the launcher's "fewer stutters" collector.
    lowStutterGc: process.env.CRYSTAL_SMOKE_ZGC === '1',
    loader: 'fabric', injectCrystal: true, env: gate.env,
    // CRYSTAL_SMOKE_JVM adds flags for special runs, e.g. -Dcrystal.smoke.bench=1.
    extraJvmArgs: [`-Dcrystal.smoke.screenshot=${shotName}`, `-Dblossom.graphics=${process.env.CRYSTAL_SMOKE_VULKAN ? 'vulkan' : 'opengl'}`, ...peers.jvmArgs, ...(process.env.CRYSTAL_SMOKE_JVM || '').split(' ').filter(Boolean)],
    extraGameArgs: ['--quickPlaySingleplayer', 'smoke', '--width', '1920', '--height', '1080'],
  }, (event, data) => {
    if (event === 'launch:started') pid = data.pid
    else if (event === 'launch:error') log('launch:error', String(data).slice(0, 2000))
  })
  // BLOSSOM_FAST_START: one start until the mods are loaded, then copies are made, and the test plays from those.
  if (process.env.BLOSSOM_FAST_START) {
    const { renewCopies, fastMods } = require(path.join(launcherRoot, 'dist/main/minecraft/FastStart.js'))
    const { startFiles } = require(path.join(launcherRoot, 'dist/main/minecraft/ReadAhead.js'))
    const first = path.join(gameDir, 'blossom-launch.log')
    if (!await launch()) throw new Error('first launch failed')
    for (let i = 0; i < 180 && !/Setting user|Reloading ResourceManager/.test(fs.existsSync(first) ? fs.readFileSync(first, 'utf8') : ''); i++) await new Promise(r => setTimeout(r, 1000))
    process.kill(pid, 'SIGKILL')
    await new Promise(r => setTimeout(r, 3000))
    await renewCopies(dataRoot, gameDir, startFiles(dataRoot, gameDir))
    if (!fastMods(gameDir) || !fs.lstatSync(path.join(gameDir, '.fabric')).isSymbolicLink()) throw new Error('no copies were made')
    fs.rmSync(first, { force: true })
  }
  const ok = await launch()
  if (ok && process.env.BLOSSOM_FAST_START) {
    const line = fs.readFileSync(`/proc/${pid}/cmdline`, 'utf8'), from = process.env.BLOSSOM_FAST_START
    if (!line.includes(`-Dfabric.modsFolder=${from}`) || !line.includes(path.join(from, 'shared'))) throw new Error('the game did not start from the copies')
    log('started from the copies')
  }
  if (!ok) throw new Error('launch failed')

  const logPath = path.join(gameDir, 'blossom-launch.log')
  const started = Date.now()
  await new Promise((resolve, reject) => {
    const timer = setInterval(() => {
      const text = fs.existsSync(logPath) ? fs.readFileSync(logPath, 'utf8') : ''
      if (/CRYSTAL_SMOKE_WORLD_DONE/.test(text) || /Crash report saved/.test(text)) { clearInterval(timer); resolve() }
      else if (Date.now() - started > 18 * 60 * 1000) {
        clearInterval(timer)
        const dump = threadDump(gameDir, pid)
        if (pid) { try { process.kill(pid) } catch {} }
        reject(new Error(`timeout waiting for world test\n${text.slice(-3000)}\n--- thread dump ---\n${dump}`))
      }
    }, 2000)
  })
  await new Promise(r => setTimeout(r, 4000))
  if (pid) { try { process.kill(pid) } catch {} }
  peers.close()
  gate.close()

  const text = fs.readFileSync(logPath, 'utf8')
  const problems = text.split('\n').filter(line =>
    /(ERROR|Exception|Failed to load|Couldn't compile|Could not compile|shader)/i.test(line) &&
    !/(401|Realms|user properties|SignedJWT|YggdrasilUserApiService|minecraftservices|Unable to fetch)/.test(line))
  const shot = path.join(gameDir, 'screenshots', shotName)
  const done = /CRYSTAL_SMOKE_WORLD_DONE/.test(text)
  const culling = /Culling test PASS/.test(text)
  const peer = /Peer test PASS/.test(text)
  const shulker = /Shulker test PASS/.test(text)
  const packs = /Packs test PASS/.test(text)
  const community = /Community test PASS/.test(text)
  const modules = /Module test PASS/.test(text)
  // From 26.1 on the switch restarts the game instead.
  const account = Number(VERSION.split('.')[0]) >= 26 || /Account switch test PASS/.test(text)
  const leaked = /smoke-session/.test(text)
  const graphics = /Smoke graphics: (\w+)/.exec(text)?.[1]
  // The button in the video settings: the game asked for the other API and closed by itself.
  const wish = require(path.join(launcherRoot, 'dist/main/minecraft/Vulkan.js')).takeGraphicsSwitch(gameDir)
  const switched = wish?.vulkan === !process.env.CRYSTAL_SMOKE_VULKAN
  // Every check in the game that says FAILED counts, also the ones not named above.
  const failed = text.split('\n').filter(line => /\[Blossom\] .*\bFAILED\b/.test(line))
  for (const line of failed) console.log('FAILED in the game:', line.trim())
  const passed = !failed.length && switched && graphics === (process.env.CRYSTAL_SMOKE_VULKAN ? 'Vulkan' : 'OpenGL') && done && culling && peer && packs && community && modules && account && !leaked && fs.existsSync(shot)
  console.log(`${passed ? 'PASS' : 'FAIL'}: world test finished=${done} culling=${culling} peer=${peer} account=${account} leaked=${leaked} shulker=${shulker} packs=${packs} community=${community} modules=${modules} graphics=${graphics} switched=${switched} screenshot=${fs.existsSync(shot) ? shot : 'missing'}`)
  console.log(problems.length ? `log problems:\n${problems.slice(0, 25).join('\n')}` : 'log problems: none')
  process.exit(passed ? 0 : 1)
})().catch(err => { console.log('FAIL:', err.message); process.exit(1) })
