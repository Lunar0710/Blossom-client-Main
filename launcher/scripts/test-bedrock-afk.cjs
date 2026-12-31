// Bedrock AFK mode: sets its values, remembers the old ones and puts them back exactly.
// node scripts/test-bedrock-afk.cjs (after npm run build:main)
const assert = require('assert'), Module = require('module')
const load = Module._load
Module._load = function (name, ...rest) { return name === 'electron' ? { shell: {}, app: { getPath: () => '.' } } : load.call(this, name, ...rest) }
const { setOptions, AFK_OPTIONS } = require('../dist/main/minecraft/BedrockGame.js')
const old = 'audio_main:1\r\ngfx_max_framerate:0\r\nlast_name:a:b\r\ngfx_gamma:0.5\r\n'
const on = setOptions(old, AFK_OPTIONS)
assert.equal(on.text, 'audio_main:0\r\ngfx_max_framerate:30\r\nlast_name:a:b\r\ngfx_gamma:1\r\n')
assert.deepEqual(on.before, { audio_main: '1', gfx_max_framerate: '0', gfx_gamma: '0.5' })
assert.equal(setOptions(on.text, on.before).text, old)
console.log('PASS bedrock afk')
