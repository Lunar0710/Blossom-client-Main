// Renders the Windows installer artwork (NSIS wants 24-bit BMPs) from HTML so
// it matches the launcher's look. Run with: npx electron scripts/make-installer-art.cjs
// Writes build/installerSidebar.bmp (164x314), build/installerHeader.bmp (150x57),
// build/icon.png and the app icons in src/renderer/assets/icons.
const { app, BrowserWindow } = require('electron')
const fs = require('fs')
const path = require('path')

// The same shapes as src/renderer/theme/logoVariants.tsx.
const PINK = '#ff4fab'
const PETAL = 'M50 47C44 40 33 30 36 17C37 11 42 7 45.5 5L50 11.5L54.5 5C58 7 63 11 64 17C67 30 56 40 50 47Z'
const flower = attrs => `<g ${attrs}>${[0, 72, 144, 216, 288].map(a => `<path d="${PETAL}" transform="rotate(${a} 50 50)"/>`).join('')}</g>`
// The sign: dev/ideen/mark.svg, BlossomTile in logoVariants.tsx.
const TILE = `<rect x="-50" y="-50" width="100" height="100" rx="25" fill="#ff4fab"/><g transform="translate(0 2.5) scale(.76)" fill="#fff"><path transform="rotate(0) translate(0 -4) scale(.93 .95)" d="M0-6C-12-12-22-26-17-38C-13-49 13-49 17-38C22-26 12-12 0-6Z"/><path transform="rotate(72) translate(0 -4) scale(.93 .95)" d="M0-6C-12-12-22-26-17-38C-13-49 13-49 17-38C22-26 12-12 0-6Z"/><path transform="rotate(144) translate(0 -4) scale(.93 .95)" d="M0-6C-12-12-22-26-17-38C-13-49 13-49 17-38C22-26 12-12 0-6Z"/><path transform="rotate(216) translate(0 -4) scale(.93 .95)" d="M0-6C-12-12-22-26-17-38C-13-49 13-49 17-38C22-26 12-12 0-6Z"/><path transform="rotate(288) translate(0 -4) scale(.93 .95)" d="M0-6C-12-12-22-26-17-38C-13-49 13-49 17-38C22-26 12-12 0-6Z"/><circle r="6.5"/></g>`
const LOGO = `<svg width="W" height="W" viewBox="-50 -50 100 100">${TILE}</svg>`

const BASE = `* { margin: 0; padding: 0; box-sizing: border-box; }
  body { width: 100vw; height: 100vh; overflow: hidden; font-family: 'Segoe UI', sans-serif; color: #f4f3f5; background: #0c0c0e; }`

/** Loose petals: x, y, size, angle, opacity. */
const petals = list => list.map(([x, y, s, a, o]) =>
  `<svg style="position:absolute;left:${x}px;top:${y}px;opacity:${o}" width="${s}" height="${s}" viewBox="24 0 52 52"><path fill="${PINK}" transform="rotate(${a} 50 26)" d="${PETAL}"/></svg>`).join('')

const art = [
  {
    file: 'installerSidebar.bmp', width: 164, height: 314,
    html: `<style>${BASE}
      body { display: flex; flex-direction: column; align-items: center; padding-top: 58px; }
      h1 { margin-top: 14px; font-size: 20px; font-weight: 700; letter-spacing: -.01em; }
    </style>${LOGO.replaceAll('"W"', '"76"')}<h1>Blossom</h1>
    ${petals([[18, 188, 16, 40, .9], [118, 206, 12, 120, .7], [66, 226, 14, 200, .8], [30, 262, 20, 300, 1], [104, 268, 24, 75, 1], [74, 288, 13, 20, .9], [136, 246, 11, 250, .6], [6, 232, 10, 160, .6]])}`,
  },
  {
    file: 'installerHeader.bmp', width: 150, height: 57,
    html: `<style>${BASE}
      body { display: flex; align-items: center; justify-content: flex-end; gap: 7px; padding-right: 12px; }
      b { font-size: 14px; font-weight: 700; }
    </style><b>Blossom</b>${LOGO.replaceAll('"W"', '"30"')}`,
  },
]

// The app icons: the sign itself, and three in pink on a black tile. Written as PNG (macOS, Linux) and ICO (Windows).
const ICONS = {
  'crystal': null,
  'crystal-monogram': `<path fill="${PINK}" fill-rule="evenodd" d="M22 14H56C71 14 79 22 79 33C79 41 75 46 68 48.5C77 51 82 57 82 66C82 79 73 86 57 86H22ZM38 27V43H54C60 43 63 40 63 35C63 30 60 27 54 27ZM38 55V73H56C62 73 66 70 66 64C66 58 62 55 56 55Z"/>`,
  'shard-mark': `<path fill="${PINK}" d="${PETAL}" transform="translate(50 50) rotate(35) scale(2) translate(-50 -26)"/>`,
  'twin-shard-duel': flower(`fill="none" stroke="${PINK}" stroke-width="4.5" stroke-linejoin="round"`),
}
const iconHtml = shape => `<style>${BASE} html, body { background: transparent; }</style>
  ${!shape ? `<svg width="512" height="512" viewBox="-53 -53 106 106">${TILE}</svg>` : `<svg width="512" height="512" viewBox="0 0 512 512"><rect x="16" y="16" width="480" height="480" rx="112" fill="#0c0c0e"/>
  <rect x="18" y="18" width="476" height="476" rx="110" fill="none" stroke="${PINK}" stroke-opacity=".35" stroke-width="4"/>
  <svg x="76" y="76" width="360" height="360" viewBox="0 0 100 100">${shape}</svg></svg>`}`

/** An .ico holding PNG images, which Windows reads since Vista. */
function toIco(image) {
  const sizes = [16, 24, 32, 48, 64, 128, 256]
  const pngs = sizes.map(s => image.resize({ width: s, height: s, quality: 'best' }).toPNG())
  const head = Buffer.alloc(6 + 16 * sizes.length)
  head.writeUInt16LE(1, 2)
  head.writeUInt16LE(sizes.length, 4)
  let offset = head.length
  sizes.forEach((s, i) => {
    const at = 6 + 16 * i
    head[at] = head[at + 1] = s % 256
    head.writeUInt16LE(1, at + 4)
    head.writeUInt16LE(32, at + 6)
    head.writeUInt32LE(pngs[i].length, at + 8)
    head.writeUInt32LE(offset, at + 12)
    offset += pngs[i].length
  })
  return Buffer.concat([head, ...pngs])
}

/** BGRA pixels (top-down) to a 24-bit bottom-up BMP. */
function toBmp(bgra, width, height) {
  const rowSize = Math.ceil((width * 3) / 4) * 4
  const size = 54 + rowSize * height
  const buf = Buffer.alloc(size)
  buf.write('BM', 0)
  buf.writeUInt32LE(size, 2)
  buf.writeUInt32LE(54, 10)
  buf.writeUInt32LE(40, 14)
  buf.writeInt32LE(width, 18)
  buf.writeInt32LE(height, 22)
  buf.writeUInt16LE(1, 26)
  buf.writeUInt16LE(24, 28)
  buf.writeUInt32LE(rowSize * height, 34)
  for (let y = 0; y < height; y++) {
    const row = 54 + (height - 1 - y) * rowSize
    for (let x = 0; x < width; x++) {
      const src = (y * width + x) * 4
      buf[row + x * 3] = bgra[src]
      buf[row + x * 3 + 1] = bgra[src + 1]
      buf[row + x * 3 + 2] = bgra[src + 2]
    }
  }
  return buf
}

// Closing one render window must not end the app before the next image.
app.on('window-all-closed', () => {})

app.whenReady().then(async () => {
  const outDir = path.join(__dirname, '..', 'build')
  for (const item of art) {
    const win = new BrowserWindow({
      width: item.width, height: item.height, show: false, useContentSize: true, frame: false,
      webPreferences: { offscreen: true, zoomFactor: 1 },
    })
    const tmp = path.join(require('os').tmpdir(), 'crystal-art-' + item.file + '.html')
    fs.writeFileSync(tmp, '<!doctype html><meta charset="utf-8">' + item.html)
    await win.loadFile(tmp)
    await new Promise(r => setTimeout(r, 400))
    const image = (await win.webContents.capturePage()).resize({ width: item.width, height: item.height, quality: 'best' })
    const { width, height } = image.getSize()
    fs.writeFileSync(path.join(outDir, item.file), toBmp(image.toBitmap(), width, height))
    console.log('wrote', item.file, width, height)
    win.destroy()
  }
  const iconDir = path.join(__dirname, '..', 'src', 'renderer', 'assets', 'icons')
  for (const [name, shape] of Object.entries(ICONS)) {
    const win = new BrowserWindow({
      width: 512, height: 512, show: false, useContentSize: true, frame: false, transparent: true,
      webPreferences: { offscreen: true, zoomFactor: 1 },
    })
    const tmp = path.join(require('os').tmpdir(), 'crystal-art-' + name + '.html')
    fs.writeFileSync(tmp, '<!doctype html><meta charset="utf-8">' + iconHtml(shape))
    await win.loadFile(tmp)
    await new Promise(r => setTimeout(r, 400))
    const image = (await win.webContents.capturePage()).resize({ width: 512, height: 512, quality: 'best' })
    fs.writeFileSync(path.join(iconDir, name + '.png'), image.toPNG())
    fs.writeFileSync(path.join(iconDir, name + '.ico'), toIco(image))
    if (name === 'crystal') fs.writeFileSync(path.join(outDir, 'icon.png'), image.toPNG())
    console.log('wrote', name)
    win.destroy()
  }
  app.quit()
})
