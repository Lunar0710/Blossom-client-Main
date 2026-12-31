// Blossom Lite against full Blossom: frame rate and start time, measured the same way.
//
// Both modes start the same flat test world with the same mods (Blossom, Fabric
// API and the performance pack, as players get it) and the fresh-install
// Blossom settings. The only difference is -Dnexora.lite=true. In the world,
// Blossom's SmokeTest (-Dcrystal.smoke.bench=steady) turns the camera slowly
// for a warm-up, then times every frame for CRYSTAL_BENCH_SECONDS and logs
// "BENCH_RESULT" with the average, the 1% low (slowest 1% of frames) and the
// startup marks. Runs alternate full, lite, full, lite ... so drift on the
// machine (heat, chunk caches) hits both modes alike.
//
// Usage: node scripts/smoke-lite-bench.cjs   (after `npm run build:main` and the client jar build)
// CRYSTAL_SMOKE_VERSION (1.21.11), CRYSTAL_SMOKE_ROOT (reuse downloads), CRYSTAL_BENCH_ROUNDS (2),
// CRYSTAL_BENCH_SECONDS (60), CRYSTAL_BENCH_NO_PACK=1 (without the performance pack),
// CRYSTAL_BENCH_CROWD (0: mobs, items and armour stands around the player), CRYSTAL_BENCH_MODES (full,lite; plainlite is
// Lite without LiteBoost and its picture settings), CRYSTAL_BENCH_PROFILE=<folder> (what the render thread is busy with),
// CRYSTAL_BENCH_RESULTS=<file> (writes the numbers as JSON), CRYSTAL_SMOKE_RAM (3072).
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

const VERSION = process.env.CRYSTAL_SMOKE_VERSION || '1.21.11'
const ROUNDS = Math.max(1, Number(process.env.CRYSTAL_BENCH_ROUNDS || 2))
const SECONDS = Math.max(10, Number(process.env.CRYSTAL_BENCH_SECONDS || 60))
const dataRoot = process.env.CRYSTAL_SMOKE_ROOT || fs.mkdtempSync(path.join(os.tmpdir(), 'crystal-bench-'))
const { setCrystalRoot } = require(path.join(launcherRoot, 'dist/main/paths.js'))
setCrystalRoot(dataRoot)
const platform = require(path.join(launcherRoot, 'dist/main/minecraft/platform.js'))
const Store = require(path.join(launcherRoot, 'node_modules/electron-store'))
const { MinecraftManager } = require(path.join(launcherRoot, 'dist/main/minecraft/MinecraftManager.js'))
const { requiredJavaMajor } = require(path.join(launcherRoot, 'dist/main/minecraft/versions.js'))
const { prepareOptions, threadDump, findServerJava, generateWorld } = require('./smoke-common.cjs')
const log = (...a) => console.log('[lite-bench]', ...a)

const MODES = (process.env.CRYSTAL_BENCH_MODES || 'full,lite').split(',')
/** Full Blossom; oldfull is the one without FastFrames. */
const FULL = { includes: m => ['full', 'oldfull', 'autofps'].includes(m) || m.startsWith('ab_') }
const PROFILE = process.env.CRYSTAL_BENCH_PROFILE
/** Lite with other Java options, to compare start times. */
const CDS = ['-XX:+AutoCreateSharedArchive', `-XX:SharedArchiveFile=${path.join(dataRoot, 'blossom.jsa')}`], NO_VERIFY = ['-XX:+UnlockDiagnosticVMOptions', '-XX:-BytecodeVerificationRemote']
const JAVA_MODES = { noverify: NO_VERIFY, cds: CDS, both: [...NO_VERIFY, '-XX:+AutoCreateSharedArchive', `-XX:SharedArchiveFile=${path.join(dataRoot, 'both.jsa')}`] }
const RESULT = /BENCH_RESULT lite=(\w+) avg=([\d.]+) low1=([\d.]+) median=([\d.]+) frames=(\d+) seconds=([\d.]+) clientReadyMs=(-?\d+) loadedMs=(-?\d+) worldMs=(-?\d+) heapMb=(\d+)/
const MENU = /\[Blossom\] Startup: menu after (\d+) ms/

/** When each run's measuring ended, in seconds of the day: the profile leaves out the start of the game. */
const measured = {}
let PACK
const seconds = ([, h, m, s]) => h * 3600 + m * 60 + Number(s)

/** One game start in the given mode; resolves with its numbers or rejects. */
async function run(mode, worldDir, round) {
  // "full+tekst+obe": full Blossom with these Modrinth mods on top of the performance pack.
  const [base, ...added] = mode.split('+')
  const instanceId = `bench-${mode.replace(/\W+/g, '-')}`
  const gameDir = path.join(dataRoot, 'instances', instanceId)
  const saveDir = path.join(gameDir, 'saves', 'bench')
  fs.rmSync(saveDir, { recursive: true, force: true })
  fs.mkdirSync(path.dirname(saveDir), { recursive: true })
  fs.cpSync(worldDir, saveDir, { recursive: true })
  prepareOptions(gameDir)
  // What a player's options.txt looks like after the first Lite start.
  const optionsFile = path.join(gameDir, 'options.txt')
  const setOption = (k, v) => fs.writeFileSync(optionsFile, fs.readFileSync(optionsFile, 'utf8').replace(new RegExp(`^${k}:.*\\r?\\n?`, 'm'), '') + `${k}:${v}\n`)
  if (process.env.CRYSTAL_BENCH_FOREST && round === 0) setOption('renderDistance', 12)
  const options = require(path.join(launcherRoot, 'dist/main/minecraft/GameOptions.js')), optionStore = new Store({ cwd: dataRoot, name: 'smoke-options' })
  if (['lite', 'lite1', 'lite2', 'lite3', 'vulkan', ...Object.keys(JAVA_MODES)].includes(mode)) options.prepareOptions(optionStore, instanceId, gameDir, true)
  // Lite as it was up to Beta 9.
  if (mode === 'lite1' && round === 0) { setOption('renderDistance', 8); setOption('entityDistanceScaling', 0.75) }
  // Fresh-install Blossom settings every run, so neither mode carries anything over.
  fs.rmSync(path.join(gameDir, '.blossom', 'config', 'blossom.json'), { force: true })

  const manager = new MinecraftManager(new Store({ cwd: dataRoot, name: 'smoke-store' }))
  if (round === 0 && !process.env.CRYSTAL_BENCH_NO_PACK) {
    const { ModrinthService, PERFORMANCE_PACK } = require(path.join(launcherRoot, 'dist/main/minecraft/ModrinthService.js'))
    PACK ??= [...PERFORMANCE_PACK]
    // lite3: Optimized Block Entities in place of Better Block Entities.
    const members = PACK.filter(m => mode === 'lite3' ? m.slug !== 'better-block-entities' : true)
    if (mode === 'lite3') members.push({ slug: 'obe', title: 'Optimized Block Entities', purpose: '' })
    for (const slug of added) members.push({ slug, title: slug, purpose: '' })
    PERFORMANCE_PACK.splice(0, Infinity, ...members)
    const pack = await new ModrinthService().installPerformancePack(instanceId, VERSION)
    log(mode, 'performance pack', JSON.stringify(pack))
    if (pack.failed.length) throw new Error('performance pack install failed')
    for (const slug of added) if (JSON.stringify(pack.unavailable).includes(slug)) throw new Error(`${slug}: no build for ${VERSION}`)
  }
  // Lite on Vulkan, switched the way the launcher does it.
  if (mode === 'vulkan') {
    const { ModrinthService } = require(path.join(launcherRoot, 'dist/main/minecraft/ModrinthService.js'))
    const problem = await require(path.join(launcherRoot, 'dist/main/minecraft/Vulkan.js')).applyVulkan(optionStore, new ModrinthService(), instanceId, VERSION, gameDir, true)
    if (problem) throw new Error(problem)
  }
  const profile = { username: 'CrystalBench', uuid: '00196142-0019-3019-8001-00196142c1a6', accessToken: 'offline', type: 'offline' }
  const logPath = path.join(gameDir, 'blossom-launch.log')
  fs.rmSync(logPath, { force: true })
  let pid = null
  const startedAt = Date.now()
  const ok = await manager.launch({
    version: VERSION, instanceId, gameDir, username: profile.username, profile, maxRam: Number(process.env.CRYSTAL_SMOKE_RAM || 3072),
    loader: 'fabric', injectCrystal: true,
    extraJvmArgs: [
      '-Dcrystal.smoke.screenshot=bench.png', '-Dcrystal.smoke.bench=steady', `-Dcrystal.smoke.bench.seconds=${SECONDS}`,
      `-Dcrystal.smoke.bench.crowd=${Number(process.env.CRYSTAL_BENCH_CROWD || 0)}`,
      ...(process.env.CRYSTAL_BENCH_BUSY ? ['-Dcrystal.smoke.bench.busy=true'] : []),
      ...(!FULL.includes(base) ? ['-Dnexora.lite=true'] : []),
      ...(mode === 'autofps' ? ['-Dcrystal.smoke.bench.autofps=true'] : []),
      // ab_hud: full Blossom that does without this speed-up for every other two seconds.
      ...(base.startsWith('ab_') ? [`-Dcrystal.smoke.ab=${base.slice(3)}`] : []),
      ...(process.env.CRYSTAL_BENCH_SMALL ? ['-Dcrystal.smoke.nodraw=true'] : []),
      ...(base === 'oldfull' ? ['-Dcrystal.smoke.oldhud=true'] : []),
      ...(JAVA_MODES[mode] ?? []),
      ...(mode === 'lite1' ? ['-Dcrystal.smoke.oldlite=true'] : []),
      // Lite with light and dark, as it was up to Beta 10.
      ...(mode === 'lite2' ? ['-Dcrystal.smoke.oldlight=true'] : []),
      ...(mode === 'plainlite' ? ['-Dcrystal.smoke.noboost=true'] : []),
      ...(PROFILE ? ['-XX:FlightRecorderOptions=stackdepth=200', `-XX:StartFlightRecording=settings=profile,dumponexit=true,filename=${path.join(PROFILE, `${mode}-${round}.jfr`)}`] : []),
    ],
    // A tiny window: next to nothing to paint, so what is left is the work of the processor, as on a PC with a graphics card.
    extraGameArgs: ['--quickPlaySingleplayer', 'bench', ...(process.env.CRYSTAL_BENCH_SMALL ? ['--width', '320', '--height', '180'] : [])],
  }, (event, data) => {
    if (event === 'launch:started') pid = data.pid
    else if (event === 'launch:error') log('launch:error', String(data).slice(0, 2000))
  })
  if (!ok) throw new Error(`${mode}: launch failed`)

  let done = 0
  const text = await new Promise((resolve, reject) => {
    const limit = (8 * 60 + SECONDS) * 1000
    const timer = setInterval(() => {
      const t = fs.existsSync(logPath) ? fs.readFileSync(logPath, 'utf8') : ''
      if (/CRYSTAL_SMOKE_WORLD_DONE/.test(t) || /Crash report saved/.test(t)) { clearInterval(timer); const d = new Date(); done = seconds([0, d.getHours(), d.getMinutes(), d.getSeconds()]); resolve(t) }
      else if (Date.now() - startedAt > limit) {
        clearInterval(timer)
        const dump = threadDump(gameDir, pid)
        if (pid) { try { process.kill(pid) } catch {} }
        reject(new Error(`${mode}: timeout\n${t.slice(-3000)}\n--- thread dump ---\n${dump}`))
      }
    }, 2000)
  })
  await new Promise(r => setTimeout(r, PROFILE ? 15000 : 4000))
  if (pid) { try { process.kill(pid) } catch {} }
  // Java writes the class archive while it ends.
  if (JAVA_MODES[mode]) await new Promise(r => setTimeout(r, 20000))

  // After the start: the launcher adds Blossom and Fabric API while launching.
  const mods = fs.readdirSync(path.join(gameDir, 'mods')).sort()
  const m = text.match(RESULT)
  if (!m) {
    const dir = path.join(gameDir, 'crash-reports'), report = fs.existsSync(dir) ? fs.readdirSync(dir).sort().pop() : null
    throw new Error(`${mode}: no BENCH_RESULT in the log\n${text.slice(-3000)}\n${report ? fs.readFileSync(path.join(dir, report), 'utf8').slice(0, 9000) : ''}`)
  }
  const menu = text.match(MENU)
  measured[`${mode}-${round}`] = done
  for (const line of text.match(/.*(?:Backend|Vulkan|OpenGL|llvmpipe).*/g)?.slice(0, 8) ?? []) log(mode, line)
  log(mode, text.match(/BENCH_NODRAW \d+/)?.[0] ?? 'paints')
  const reuse = text.match(/BENCH_HUD .*/)
  if (reuse) log(mode, reuse[0])
  const straight = text.match(/BENCH_STRAIGHT .*/)
  if (straight) log(mode, straight[0])
  const modules = (text.match(/Bench steady: lite=\w+ modules on \((\d+)\)/) || [])[1]
  const result = {
    mode, round, lite: m[1] === 'true',
    avgFps: Number(m[2]), low1Fps: Number(m[3]), medianFps: Number(m[4]), frames: Number(m[5]), seconds: Number(m[6]),
    clientReadyMs: Number(m[7]), loadedMs: Number(m[8]), worldMs: Number(m[9]), heapMb: Number(m[10]),
    menuMs: menu ? Number(menu[1]) : null,
    wallToDoneMs: Date.now() - startedAt, modulesOn: modules ? Number(modules) : null, mods,
  }
  if (!FULL.includes(base) !== result.lite) throw new Error(`${mode}: the client reported lite=${result.lite}`)
  log(JSON.stringify(result))
  return result
}

/** Where the render thread's time goes: per method, how often it was on top and how often anywhere on the stack. */
function profile(mode) {
  const text = require('child_process').execFileSync('jfr', ['print', '--events', 'jdk.ExecutionSample', '--stack-depth', '200', path.join(PROFILE, `${mode}-0.jfr`)], { encoding: 'utf8', maxBuffer: 2 ** 30 })
  const top = new Map(), any = new Map(), tree = new Map(), add = (m, k) => m.set(k, (m.get(k) || 0) + 1)
  let n = 0, all = 0
  for (const event of text.split('jdk.ExecutionSample')) {
    if (!/sampledThread = "Render thread"/.test(event)) continue
    const at = event.match(/startTime = (\d\d):(\d\d):(\d\d)/), end = measured[`${mode}-0`]
    if (at && end && (seconds(at) > end - 3 || seconds(at) < end - SECONDS)) continue
    const frames = [...event.matchAll(/^\s+([\w.$/<>]+)\(.*line:/gm)].map(m => m[1].replace(/^.*?((?:[\w$]+\.){1,2}[\w$<>]+)$/, '$1'))
    if (!frames.length) continue
    all++
    // Only the drawing of frames: ticks come 20 times a second however fast the PC is.
    if (!frames.some(f => /GameRenderer\.(render|extract)$|class_757\.method_3192$/.test(f)) || frames.some(f => /Minecraft\.tick$|class_310\.method_1574$/.test(f))) continue
    const path = []; for (const f of frames.reverse().slice(frames.findIndex(f => /GameRenderer\.|class_757\./.test(f)))) { path.push(f); if (path.length <= 40) add(tree, path.join(' > ')) }
    frames.reverse()
    n++; add(top, frames[0]); new Set(frames).forEach(f => add(any, f))
  }
  const list = m => [...m].sort((a, b) => b[1] - a[1]).slice(0, 220).map(([k, v]) => `${(v / n * 100).toFixed(1).padStart(5)} %  ${k}`).join('\n')
  fs.writeFileSync(path.join(PROFILE, `${mode}.txt`), `${n} samples in frames of ${all}\n\nTREE\n${[...tree].filter(([, v]) => v / n >= 0.012).sort(([a], [b]) => a < b ? -1 : 1).map(([k, v]) => { const p = k.split(' > '); return `${(v / n * 100).toFixed(1).padStart(5)} ${'.'.repeat(p.length)}${p.pop()}` }).join('\n')}\n\nTOP OF STACK\n${list(top)}\n\nANYWHERE\n${list(any)}\n`)
}

const mean = xs => xs.reduce((a, b) => a + b, 0) / xs.length
const fmt = (n, d = 1) => Number.isFinite(n) ? n.toFixed(d) : '-'

;(async () => {
  log(`platform=${process.platform} dataRoot=${dataRoot} version=${VERSION} rounds=${ROUNDS} seconds=${SECONDS}`)
  const java = findServerJava(platform, requiredJavaMajor(VERSION))
    || await new MinecraftManager(new Store({ cwd: dataRoot, name: 'smoke-store' })).ensureJava(VERSION, () => {})
  if (!java) throw new Error(`no Java ${requiredJavaMajor(VERSION)} found for the world generator`)
  const worldDir = await generateWorld(dataRoot, VERSION, java, log)

  const results = []
  for (let round = 0; round < ROUNDS; round++) {
    // Every other round backwards, so a machine getting slower hits all alike.
    for (const mode of round % 2 ? [...MODES].reverse() : MODES) results.push(await run(mode, worldDir, round))
  }

  const summary = {}
  for (const mode of MODES) {
    const rs = results.filter(r => r.mode === mode)
    summary[mode] = {
      avgFps: mean(rs.map(r => r.avgFps)), low1Fps: mean(rs.map(r => r.low1Fps)), medianFps: mean(rs.map(r => r.medianFps)),
      clientReadyMs: mean(rs.map(r => r.clientReadyMs)), loadedMs: mean(rs.map(r => r.loadedMs)), worldMs: mean(rs.map(r => r.worldMs)),
      heapMb: mean(rs.map(r => r.heapMb)),
    }
  }
  const pct = (a, b) => b ? `${a >= b ? '+' : ''}${fmt((a / b - 1) * 100)} %` : '-'
  const f = summary.full, l = summary.lite
  const table = MODES.join() !== 'full,lite' ? MODES.map(m => `${m.padEnd(10)} avg ${fmt(summary[m].avgFps)}  1% low ${fmt(summary[m].low1Fps)}  median ${fmt(summary[m].medianFps)}  heap ${fmt(summary[m].heapMb, 0)} MB   rounds ${results.filter(r => r.mode === m).map(r => fmt(r.avgFps)).join(' ')}`).join('\n') : [
    `Blossom Lite vs. full Blossom, Minecraft ${VERSION}, ${ROUNDS} round(s) of ${SECONDS} s each, ${process.platform}`,
    `                 full      lite      change`,
    `avg FPS       ${fmt(f.avgFps).padStart(7)}   ${fmt(l.avgFps).padStart(7)}   ${pct(l.avgFps, f.avgFps)}`,
    `1% low FPS    ${fmt(f.low1Fps).padStart(7)}   ${fmt(l.low1Fps).padStart(7)}   ${pct(l.low1Fps, f.low1Fps)}`,
    `median FPS    ${fmt(f.medianFps).padStart(7)}   ${fmt(l.medianFps).padStart(7)}   ${pct(l.medianFps, f.medianFps)}`,
    `client ready  ${fmt(f.clientReadyMs, 0).padStart(7)}   ${fmt(l.clientReadyMs, 0).padStart(7)}   ms after JVM start (end of Blossom init)`,
    `loaded        ${fmt(f.loadedMs, 0).padStart(7)}   ${fmt(l.loadedMs, 0).padStart(7)}   ms after JVM start (loading screen gone)`,
    `in world      ${fmt(f.worldMs, 0).padStart(7)}   ${fmt(l.worldMs, 0).padStart(7)}   ms after JVM start`,
    `heap used     ${fmt(f.heapMb, 0).padStart(7)}   ${fmt(l.heapMb, 0).padStart(7)}   MB at the end`,
  ].join('\n')
  console.log(table)
  if (PROFILE) for (const mode of MODES) profile(mode)
  if (process.env.CRYSTAL_BENCH_RESULTS) fs.writeFileSync(process.env.CRYSTAL_BENCH_RESULTS, JSON.stringify({ version: VERSION, rounds: ROUNDS, seconds: SECONDS, summary, results, table }, null, 2))
  console.log('PASS: lite bench finished')
  process.exit(0)
})().catch(err => { console.log('FAIL:', err.message); process.exit(1) })
