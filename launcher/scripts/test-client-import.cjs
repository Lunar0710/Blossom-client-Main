// OneClient folders as Polyfrost's source writes them, imported into an empty instance.
// Run after tsc -p tsconfig.main.json: node scripts/test-client-import.cjs
const fs = require('fs'), os = require('os'), path = require('path'), assert = require('assert')
const root = fs.mkdtempSync(path.join(os.tmpdir(), 'client-import-'))
process.env.APPDATA = process.env.XDG_DATA_HOME = path.join(root, 'roaming')
process.env.LOCALAPPDATA = path.join(root, 'local')
os.homedir = () => root
const put = (file, data) => { fs.mkdirSync(path.dirname(file), { recursive: true }); fs.writeFileSync(file, typeof data === 'string' ? data : JSON.stringify(data)) }
const base = path.join(process.platform === 'darwin' ? path.join(root, 'Library', 'Application Support') : process.env.APPDATA, 'Polyfrost', 'OneClient')
const hud = (section, relativeX, relativeY, more) => ({ hidden: false, section: { class: 'Section', value: section }, relativeX, relativeY, posSchema: 1, ...more })

const main = path.join(base, '.minecraft')
put(path.join(main, 'options.txt'), 'fov:0.5\nguiScale:2\nrenderDistance:32\n')
put(path.join(main, 'oneconfig/profiles.json'), { activeProfile: 'PvP' })
put(path.join(main, 'config/polyblur.json'), { isEnabled: true })
const pvp = path.join(main, 'profiles/PvP')
put(path.join(pvp, 'huds/1115-fps.json'), hud('TopRight', 10, 20, { customScale: 1 }))
put(path.join(pvp, 'huds/2000-position.json'), hud('TopLeft', 1, 0.5, { posSchema: undefined })) // thirds of the screen
put(path.join(pvp, 'huds/3000-clock.json'), hud('TopLeft', 5, 5, { hidden: true }))
put(path.join(pvp, 'huds/3001-digital_clock.json'), hud('TopLeft', 7, 8))
put(path.join(pvp, 'huds/keystrokes.json'), hud('BottomLeft', 4, 4)) // only one of it: no number
put(path.join(pvp, 'huds/hotbar.json'), hud('BottomCenter', 0, 0))
put(path.join(pvp, 'huds/1300-shape.json'), hud('Center', 0, 0))
put(path.join(pvp, 'polysprint.json'), { isEnabled: false })
put(path.join(pvp, 'polyhitbox.json'), { enabled: true })
put(path.join(base, 'clusters/Skyblock/config/huds/1200-cps.json'), hud('Center', 0, 0))
put(path.join(base, 'clusters/Shares a folder/.shared_group'), 'x')
fs.utimesSync(path.join(main, 'options.txt'), new Date(), new Date())

const { detectClients, previewImport, applyImport } = require('../dist/main/import/ClientImport.js')
;(async () => {
  const one = detectClients().find(c => c.source === 'oneclient')
  assert.deepStrictEqual([...one.profiles].sort(), ['PvP (Standard)', 'Skyblock', 'Standard'])
  assert.strictEqual(one.active, 'PvP (Standard)')
  assert.deepStrictEqual(previewImport('oneclient', one.active).unmatched, ['shape'])

  const game = path.join(root, 'instance')
  fs.mkdirSync(game)
  await applyImport('oneclient', one.active, game, { width: 1920, height: 1080 }) // guiScale 2: 960 x 540
  const find = d => fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? find(path.join(d, e.name)) : e.name === 'crystal.json' ? [path.join(d, e.name)] : [])
  const { modules } = JSON.parse(fs.readFileSync(find(game)[0], 'utf8'))
  const at = m => [modules[m].enabled, modules[m].settings.X, modules[m].settings.Y]
  assert.deepStrictEqual(at('FPS'), [true, 960 - 56 - 10, 20])
  assert.deepStrictEqual(at('Coordinates'), [true, 320, 90])
  assert.deepStrictEqual(at('Clock'), [true, 7, 8])
  assert.deepStrictEqual(at('Keystrokes'), [true, 4, 540 - 66 - 4])
  assert.strictEqual(modules.ToggleSneakSprint.enabled, false)
  assert.strictEqual(modules.Hitbox.enabled, true)
  assert.strictEqual(modules.MotionBlur, undefined) // belongs to the other profile
  assert(!fs.readFileSync(path.join(game, 'options.txt'), 'utf8').includes('renderDistance'))
  fs.rmSync(root, { recursive: true, force: true })
  console.log('client import ok')
})().catch(e => { console.error(e); process.exit(1) })
