// Playtime: per instance, the running game counted along, and games that end without a launcher.
// node scripts/test-playtime.cjs (after npm run build:main)
const fs = require('fs'), os = require('os'), path = require('path'), assert = require('assert')
const { StatsService } = require('../dist/main/stats/StatsService.js')
const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'blossom-playtime-')), MIN = 60000
const values = {}
// electron-store reaches into objects by dots.
const store = {
  get: key => key.split('.').reduce((o, k) => o?.[k], values),
  set: (key, value) => { const keys = key.split('.'), last = keys.pop(); let o = values; for (const k of keys) o = o[k] ??= {}; o[last] = value },
}
const stats = () => new StatsService(store), now = Date.now()
const begin = (instanceId, start) => stats().begin({ instanceId, instanceName: instanceId.toUpperCase(), start, version: '1.21.11', crystal: true, dir })
const mins = id => Math.round(stats().sessionsSince(0).filter(s => s.instanceId === id).reduce((n, s) => n + s.end - s.start, 0) / MIN)
try {
  begin('a', now - 50 * MIN)
  assert.equal(mins('a'), 50, 'a running game counts')
  assert.equal(Math.round(stats().totals().playtimeMs / MIN), 50)
  assert.equal(stats().summary().sessions, 1)
  stats().finish('a')
  stats().finish('a') // a crash reports its end twice
  assert.equal(mins('a'), 50); assert.equal(stats().totals().sessions, 1, 'counted once')
  // The launcher was closed and the game ended 10 minutes ago.
  begin('b', now - 40 * MIN)
  fs.writeFileSync(path.join(dir, 'crystal-launch.log'), 'x'); fs.utimesSync(path.join(dir, 'crystal-launch.log'), new Date(now - 10 * MIN), new Date(now - 10 * MIN))
  begin('c', now - 5 * MIN)
  stats().recover(['c'])
  assert.equal(mins('b'), 30, 'ended with its log'); assert.equal(stats().has('c'), true, 'still running'); assert.equal(stats().has('b'), false)
  assert.equal(Math.round(stats().totals().playtimeMs / MIN), 85)
  console.log('PASS: playtime')
} finally { fs.rmSync(dir, { recursive: true, force: true }) }
