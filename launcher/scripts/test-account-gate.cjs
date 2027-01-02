// node scripts/test-account-gate.cjs (after npx tsc -p tsconfig.main.json): who gets a session from AccountGate and who doesn't
const assert = require('assert'), http = require('http'), path = require('path'), Module = require('module')
const load = Module._load
Module._load = (name, ...rest) => name === 'electron' ? { app: { getPath: () => require('os').tmpdir(), getVersion: () => '0' } } : name.endsWith('logs/Logger') ? { logger: { info() {}, warn() {} } } : load(name, ...rest)
const { AccountGate } = require(path.join(__dirname, '../dist/main/auth/AccountGate.js'))
const ask = (port, headers, body = 'a'.repeat(32), url = '/switch', method = 'POST') => new Promise((resolve, reject) => {
  const q = http.request({ host: '127.0.0.1', port, path: url, method, headers }, r => { let s = ''; r.on('data', d => s += d).on('end', () => resolve({ status: r.statusCode, body: s })) })
  q.on('error', reject).end(method === 'GET' ? undefined : body)
})
;(async () => {
  const gate = new AccountGate(), asked = []
  const pick = async uuid => { asked.push(uuid); return uuid.startsWith('b') ? { profile: null, error: 'abgelaufen' } : { profile: { username: 'Zwei', uuid, accessToken: 'geheim', type: 'microsoft' } } }
  const one = await gate.open(pick), two = await gate.open(pick)
  const port = +one.env.BLOSSOM_ACCOUNT_PORT, key = { 'x-blossom-key': one.env.BLOSSOM_ACCOUNT_KEY }
  assert.notStrictEqual(one.env.BLOSSOM_ACCOUNT_KEY, two.env.BLOSSOM_ACCOUNT_KEY)
  for (const bad of [ask(port, {}), ask(port, { 'x-blossom-key': 'x' }), ask(port, { ...key, origin: 'https://evil.example' }), ask(port, { ...key, host: 'evil.example' }), ask(port, key, 'a'.repeat(32), '/x'), ask(port, key, '', '/switch', 'GET')]) {
    const r = await bad; assert.strictEqual(r.status, 403); assert(!r.body.includes('geheim'))
  }
  assert.strictEqual((await ask(port, key, '../x')).status, 400)
  assert.strictEqual((await ask(port, key, 'a'.repeat(999))).status, 413)
  assert.deepStrictEqual(asked, [])
  assert.deepStrictEqual(JSON.parse((await ask(port, key)).body), { name: 'Zwei', uuid: 'a'.repeat(32), session: 'geheim' })
  const old = await ask(port, key, 'b'.repeat(32)); assert.strictEqual(old.status, 409); assert.strictEqual(JSON.parse(old.body).error, 'abgelaufen')
  one.close()
  assert.strictEqual((await ask(port, key)).status, 403, 'nach dem Ende des Spiels gilt der Schlüssel nicht mehr')
  two.close()
  await assert.rejects(ask(port, key))
  console.log('account gate ok')
})().catch(e => { console.error(e); process.exit(1) })
