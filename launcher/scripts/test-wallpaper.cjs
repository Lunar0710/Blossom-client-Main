// Wallpaper theme: which file Wallpaper Engine shows, and the colours taken from a picture.
// node scripts/test-wallpaper.cjs (after npm run build:main)
const assert = require('assert'), path = require('path'), Module = require('module')
const load = Module._load
Module._load = function (name, ...rest) { return name === 'electron' ? { nativeImage: {} } : load.call(this, name, ...rest) }
const { engineChoice, mimeOf } = require('../dist/main/theme/Wallpaper.js')
const config = { '?installdirectory': 'x', Else: { general: { wallpaperconfig: { selectedwallpapers: { Monitor0: { file: 'C:/b/scene.pkg' } } } } },
  Me: { general: { wallpaperconfig: { selectedwallpapers: { Monitor1: { file: 'C:/c.mp4' }, Monitor0: {} } } } } }
assert.equal(engineChoice(config, 'Me'), 'C:/c.mp4')
assert.equal(engineChoice(config, 'Nobody'), 'C:/b/scene.pkg')
assert.equal(engineChoice({ a: 1, b: null }, 'a'), null)
assert.equal(mimeOf(Buffer.from('GIF89a......')), 'image/gif')
assert.equal(mimeOf(Buffer.from('<html>')), null)

const out = require('esbuild').buildSync({ entryPoints: [path.join(__dirname, '../src/renderer/theme/wallpaperColors.ts')], bundle: true, format: 'cjs', write: false })
const mod = { exports: {} }
new Function('module', 'exports', out.outputFiles[0].text)(mod, mod.exports)
const { themeFrom } = mod.exports
const picture = (...parts) => parts.flatMap(([n, r, g, b]) => Array.from({ length: n }, () => [r, g, b, 255]).flat())
const rgb = hex => [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16))
const lum = hex => { const [r, g, b] = rgb(hex).map(v => (v /= 255) <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4); return 0.2126 * r + 0.7152 * g + 0.0722 * b }
const contrast = (a, b) => { const [x, y] = [lum(a), lum(b)].sort((p, q) => q - p); return (x + 0.05) / (y + 0.05) }
// Mostly black with some blue: the blue counts.
let [r, g, b] = rgb(themeFrom(picture([900, 6, 6, 8], [100, 20, 60, 220])).accent)
assert(b > r && b > g, 'blue accent')
// Red lies on both ends of the hue circle and must not lose to green.
;[r, g, b] = rgb(themeFrom(picture([300, 220, 20, 40], [300, 220, 40, 20], [400, 20, 200, 60])).accent)
assert(r > g && r > b, 'red accent')
const grey = themeFrom(picture([500, 20, 20, 20], [500, 200, 200, 200]))
assert.equal(new Set(rgb(grey.accent)).size, 1)
assert.equal(themeFrom([]).accent, grey.accent)
for (let h = 0; h < 360; h += 10) {
  const c = v => { const k = (v + h / 30) % 12; return Math.round(255 * (0.5 - 0.5 * Math.max(-1, Math.min(k - 3, 9 - k, 1)))) }
  const t = themeFrom(picture([100, c(0), c(8), c(4)]))
  assert(contrast(t.text, t.card) > 10 && contrast(t.muted, t.card) > 4.5 && contrast(t.accent, t.bg) > 4.5, `readable at hue ${h}`)
}

// Scenes: the biggest ordinary picture inside, unless a packed one is larger; broken files give nothing.
{
  const fs = require('fs'), os = require('os'), { scenePicture } = require('../dist/main/theme/ScenePicture.js')
  const int = (...v) => { const b = Buffer.alloc(4 * v.length); v.forEach((x, i) => b.writeInt32LE(x, 4 * i)); return b }
  const text = s => Buffer.concat([int(s.length), Buffer.from(s)])
  const tex = (format, w, h, data) => Buffer.concat([Buffer.from('TEXV0005\0TEXI0001\0'), int(format, 2, w, h, w, h, 0), Buffer.from('TEXB0003\0'), int(1, 2, 4, w, h, 0, 0, data.length), data])
  const pkg = files => { let at = 0; const list = files.map(([n, d]) => { const e = Buffer.concat([text(n), int(at, d.length)]); at += d.length; return e }); return Buffer.concat([text('PKGV0019'), int(files.length), ...list, ...files.map(f => f[1])]) }
  const jpg = n => Buffer.concat([Buffer.from([0xff, 0xd8, 0xff, 0xe0]), Buffer.alloc(n, 7)])
  const file = path.join(os.tmpdir(), `blossom-scene-${process.pid}.pkg`)
  const of = bytes => { fs.writeFileSync(file, bytes); return scenePicture(file) }
  const scene = [['a.tex', tex(0, 1920, 1080, jpg(90000))], ['b.tex', tex(0, 1920, 1080, jpg(200000))], ['icon.tex', tex(0, 512, 512, jpg(300000))], ['scene.json', Buffer.from('{}')]]
  try {
    const found = of(pkg(scene))
    assert.equal(found.kind, 'jpg'); assert.equal(found.data.length, 200004); assert.equal(found.width, 1920)
    assert.equal(of(pkg([...scene, ['big.tex', tex(4, 3840, 2160, Buffer.alloc(500))]])), null)
    assert.equal(of(pkg([['flat.tex', tex(0, 1920, 1080, jpg(3000))]])), null)
    assert.equal(of(pkg(scene).subarray(0, 300)), null)
    assert.equal(of(Buffer.from('not a package at all')), null)
  } finally { fs.rmSync(file, { force: true }) }
}
console.log('PASS wallpaper')
