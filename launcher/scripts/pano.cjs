// Panorama pictures of a cherry grove with a shader pack, taken by Blossom's
// PanoShot (-Dcrystal.pano). Runs on GitHub Actions (.github/workflows/blossom-pano.yml).
//
// PANO_ROOT data folder, PANO_MODE scout|faces, PANO_SEED, PANO_SPOTS "x,y,z;...",
// PANO_TIMES "23600,12500", PANO_DISTANCE chunks, PANO_W/PANO_H window,
// PANO_MODS jars and PANO_SHADER zip (';'-separated / path), PANO_OPTIONS "KEY=VALUE KEY=VALUE".
const path = require('path')
const fs = require('fs')
const os = require('os')
const { spawn } = require('child_process')
const Module = require('module')

const launcherRoot = path.resolve(__dirname, '..')
const originalLoad = Module._load
Module._load = function (request, ...rest) {
  if (request === 'electron') return {
    app: { isPackaged: false, getAppPath: () => launcherRoot, getVersion: () => 'smoke', getPath: () => os.tmpdir() },
    dialog: {}, BrowserWindow: { getFocusedWindow: () => null }, shell: {}, nativeImage: {},
  }
  return originalLoad.call(this, request, ...rest)
}
const env = process.env, VERSION = '1.21.11', dataRoot = env.PANO_ROOT
require(path.join(launcherRoot, 'dist/main/paths.js')).setCrystalRoot(dataRoot)
const platform = require(path.join(launcherRoot, 'dist/main/minecraft/platform.js'))
const Store = require(path.join(launcherRoot, 'node_modules/electron-store'))
const { MinecraftManager } = require(path.join(launcherRoot, 'dist/main/minecraft/MinecraftManager.js'))
const { requiredJavaMajor } = require(path.join(launcherRoot, 'dist/main/minecraft/versions.js'))
const { findServerJava, threadDump } = require('./smoke-common.cjs')
const log = (...a) => console.log('[pano]', ...a)

async function world(java) {
  const dir = path.join(dataRoot, 'server')
  fs.mkdirSync(dir, { recursive: true })
  const manifest = await (await fetch('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json')).json()
  const json = await (await fetch(manifest.versions.find(v => v.id === VERSION).url)).json()
  fs.writeFileSync(path.join(dir, 'server.jar'), Buffer.from(await (await fetch(json.downloads.server.url)).arrayBuffer()))
  fs.writeFileSync(path.join(dir, 'eula.txt'), 'eula=true\n')
  fs.writeFileSync(path.join(dir, 'server.properties'), `level-type=minecraft\\:normal\nlevel-seed=${env.PANO_SEED}\nonline-mode=false\nspawn-monsters=false\nserver-port=25599\nview-distance=4\n`)
  await new Promise((resolve, reject) => {
    const proc = spawn(java, ['-Xmx3G', '-jar', 'server.jar', 'nogui'], { cwd: dir })
    const timer = setTimeout(() => { proc.kill(); reject(new Error('server timeout')) }, 6 * 60 * 1000)
    proc.stdout.on('data', c => { if (/Done \(/.test(String(c))) proc.stdin.write('stop\n') })
    proc.on('exit', () => { clearTimeout(timer); resolve() })
  })
  return path.join(dir, 'world')
}

;(async () => {
  const java = findServerJava(platform, requiredJavaMajor(VERSION))
  if (!java) throw new Error('no Java')
  const gameDir = path.join(dataRoot, 'instances', 'pano')
  fs.mkdirSync(path.join(gameDir, 'saves'), { recursive: true })
  fs.cpSync(await world(java), path.join(gameDir, 'saves', 'pano'), { recursive: true })
  for (const d of ['mods', 'shaderpacks', 'config']) fs.mkdirSync(path.join(gameDir, d), { recursive: true })
  for (const jar of (env.PANO_MODS || '').split(';').filter(Boolean)) fs.copyFileSync(jar, path.join(gameDir, 'mods', path.basename(jar)))
  const shader = path.basename(env.PANO_SHADER)
  fs.copyFileSync(env.PANO_SHADER, path.join(gameDir, 'shaderpacks', shader))
  fs.writeFileSync(path.join(gameDir, 'shaderpacks', shader + '.txt'), (env.PANO_OPTIONS || '').split(/\s+/).filter(Boolean).join('\n') + '\n')
  fs.writeFileSync(path.join(gameDir, 'config', 'iris.properties'), `shaderPack=${shader}\nenableShaders=true\nallowUnknownShaders=true\ndisableUpdateMessage=true\n`)
  fs.writeFileSync(path.join(gameDir, 'options.txt'), [
    'pauseOnLostFocus:false', 'onboardAccessibility:false', 'skipMultiplayerWarning:true', 'joinedFirstServer:true',
    'soundCategory_master:0.0', `renderDistance:${env.PANO_DISTANCE || 14}`, 'simulationDistance:5', 'tutorialStep:none',
    'bobView:false', 'fovEffectScale:0.0', 'enableVsync:false', 'maxFps:260', 'mipmapLevels:4', 'biomeBlendRadius:5',
    'cutoutLeaves:true', 'improvedTransparency:false', 'entityShadows:true', 'gamma:0.5', 'darkMojangStudiosBackground:true',
  ].join('\n') + '\n')

  const manager = new MinecraftManager(new Store({ cwd: dataRoot, name: 'smoke-store' }))
  const profile = { username: 'BlossomTester', uuid: '00196142-0019-3019-8001-00196142c1a5', accessToken: 'offline', type: 'offline' }
  let pid = null
  const jvm = [`-Dcrystal.pano=${env.PANO_MODE}`]
  for (const [key, name] of [['PANO_SPOTS', 'spots'], ['PANO_TIMES', 'times'], ['PANO_SETTLE', 'settle'], ['PANO_FOV', 'fov'], ['PANO_COUNT', 'count'], ['PANO_WAIT', 'wait']])
    if (env[key]) jvm.push(`-Dcrystal.pano.${name}=${env[key]}`)
  const ok = await manager.launch({
    version: VERSION, instanceId: 'pano', gameDir, username: profile.username, profile, maxRam: 7168,
    loader: 'fabric', injectCrystal: true, extraJvmArgs: jvm,
    extraGameArgs: ['--quickPlaySingleplayer', 'pano', '--width', env.PANO_W, '--height', env.PANO_H],
  }, (event, data) => {
    if (event === 'launch:started') pid = data.pid
    else if (event === 'launch:error') log('launch:error', String(data).slice(0, 2000))
  })
  if (!ok) throw new Error('launch failed')
  const logPath = path.join(gameDir, 'crystal-launch.log'), started = Date.now()
  let shown = 0
  const end = await new Promise(resolve => {
    const timer = setInterval(() => {
      const lines = (fs.existsSync(logPath) ? fs.readFileSync(logPath, 'utf8') : '').split('\n')
      for (; shown < lines.length - 1; shown++) if (/\[Pano\]|Crash|ERROR/.test(lines[shown])) console.log(lines[shown].slice(0, 260))
      const all = lines.join('\n')
      const over = /CRYSTAL_SMOKE_WORLD_DONE/.test(all) ? 'done' : /Crash report saved|crash report/i.test(all) ? 'crash'
        : Date.now() - started > Number(env.PANO_MINUTES || 60) * 60000 ? 'timeout' : null
      if (over) { clearInterval(timer); resolve(over) }
    }, 3000)
  })
  if (end === 'timeout') console.log(threadDump(gameDir, pid))
  await new Promise(r => setTimeout(r, 12000))
  if (pid) { try { process.kill(pid) } catch {} }
  log(end)
  process.exit(end === 'done' ? 0 : 1)
})().catch(err => { console.log('FAIL:', err.message); process.exit(1) })
