// One instance several times: every game keeps its own place in the list, its own log and its own playtime.
// node scripts/test-several-games.cjs (after npm run build:main)
const fs = require('fs'), os = require('os'), path = require('path'), assert = require('assert')
const { spawn } = require('child_process')
const { RunningGames, gameKey, gameMarkers } = require('../dist/main/minecraft/RunningGames.js')
const { StatsService } = require('../dist/main/stats/StatsService.js')
const { launchLog, copyOf } = require('../dist/main/paths.js')
const { LogManager, setInstanceDirResolver } = require('../dist/main/logs/LogManager.js')
const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'blossom-several-')), MIN = 60000
const alive = () => spawn(process.execPath, ['-e', 'setInterval(()=>{},1000)'], { stdio: 'ignore' })
const kids = [alive(), alive()]
const game = (copy, pid) => ({ key: gameKey('a', copy), instanceId: 'a', instanceName: 'A', version: '1.21.11', username: 'X', accountUuid: 'u', pid, startedAt: Date.now(), maxRamMb: 1 })
;(async () => {
  const r = new RunningGames(() => {})
  assert.equal(r.nextCopy('a'), 1)
  r.add(game(1, kids[0].pid)); assert.equal(r.nextCopy('a'), 2)
  r.add(game(2, kids[1].pid)); assert.equal(r.nextCopy('a'), 3); assert.equal(r.list().length, 2)
  r.remove('a'); assert.equal(r.isInstanceRunning('a'), true, 'the second one still runs'); assert.equal(r.nextCopy('a'), 1, 'the free place is used again')
  // Closing one leaves the other alone.
  r.add(game(1, kids[0].pid))
  const gone = new Promise(done => kids[1].once('exit', done))
  assert.equal(r.close('a#2'), true); await gone
  assert.equal(kids[0].exitCode, null, 'the first one was not touched'); assert.equal(kids[0].signalCode, null)
  r.remove('a#2'); r.remove('a'); assert.equal(r.isInstanceRunning('a'), false)
  assert.ok(!gameMarkers('a', 'u', 'X', 1).some(m => m.includes('copy'))); assert.ok(gameMarkers('a', 'u', 'X', 1, 2).includes('-Dnexora.copy=2'))
  assert.equal(path.basename(launchLog(dir)), 'blossom-launch.log'); assert.equal(path.basename(launchLog(dir, 2)), 'blossom-launch-2.log')
  // A crash names its copy's log, and the log page shows every copy's.
  assert.equal(copyOf(`x Log: ${launchLog(dir, 2)} y`), 2); assert.equal(copyOf(`x Log: ${launchLog(dir)}`), 1); assert.equal(copyOf(), 1)
  for (const f of ['blossom-launch.log', 'blossom-launch-2.log', 'blossom-rust-3.log', 'other.log']) fs.writeFileSync(path.join(dir, f), f)
  setInstanceDirResolver(() => dir)
  const logs = new LogManager()
  assert.deepEqual(logs.listLogs('a').map(l => l.name).sort(), ['blossom-launch-2.log', 'blossom-launch.log', 'blossom-rust-3.log'])
  assert.equal(logs.readLog('a', 'blossom-launch-2.log'), 'blossom-launch-2.log')
  const values = {}
  const s = new StatsService({ get: k => values[k], set: (k, v) => { values[k] = v } }), now = Date.now()
  const begin = (copy, start) => s.begin({ copy, instanceId: 'a', instanceName: 'A', start, version: '1', crystal: true, dir })
  begin(1, now - 30 * MIN); begin(2, now - 10 * MIN)
  s.finish('a#2', now); assert.equal(s.has('a'), true); assert.equal(Math.round(values['stats.playtimeMs'] / MIN), 10)
  s.finish('a', now); assert.equal(Math.round(values['stats.playtimeMs'] / MIN), 40); assert.equal(values['stats.sessions'], 2)
  assert.ok(values['stats.log'].every(x => x.instanceId === 'a' && !('copy' in x)))
  console.log('PASS: several games of one instance')
})().catch(e => { console.error(e); process.exitCode = 1 }).finally(() => { for (const k of kids) k.kill(); fs.rmSync(dir, { recursive: true, force: true }) })
