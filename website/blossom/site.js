import { logo } from './logo.js'
const $ = id => document.getElementById(id), still = matchMedia('(prefers-reduced-motion: reduce)').matches
const make = (tag, props = {}, ...kids) => { const e = Object.assign(document.createElement(tag), props); e.append(...kids); return e }
const seen = {}
const watch = new IntersectionObserver(es => es.forEach(e => { seen[e.target.id] = e.isIntersecting }))
const visible = id => { if (!(id in seen)) { seen[id] = false; watch.observe($(id)) } return seen[id] }

// ---- the night with the cherry tree: painted here, one canvas pixel is four on the screen ----
const rnd = seed => () => { seed = (seed * 1664525 + 1013904223) >>> 0; return seed / 4294967296 }
const PINK = ['#5a1440', '#8f2263', '#c93887', '#ff5fb3', '#ff93cc', '#ffd0e8']
function night(canvas, { px = 4, tree = null, seed = 7 }) {
  const W = canvas.width = Math.ceil(canvas.clientWidth / px), H = canvas.height = Math.ceil(canvas.clientHeight / px)
  const c = canvas.getContext('2d'), r = rnd(seed), dot = (x, y, w, h, f) => { c.fillStyle = f; c.fillRect(Math.round(x), Math.round(y), w, h) }
  const sky = ['#120812', '#170a18', '#1e0d20', '#280f29', '#351331', '#481a3d', '#602449']
  sky.forEach((f, i) => { dot(0, H * .86 * i / 7, W, H, f); if (i) for (let x = i % 2; x < W; x += 2) dot(x, H * .86 * i / 7 - 1, 1, 1, f) })
  for (let i = 0; i < W * H / 900; i++) dot(r() * W, r() * H * .55, 1, 1, ['#6b4463', '#a8839c', '#ffe3f2'][r() * 3 | 0])
  // hills
  for (const [base, f, a, b] of [[.74, '#33122f', .021, 9], [.81, '#260d24', .034, 6]]) for (let x = 0; x < W; x++) dot(x, H * base + Math.sin(x * a + seed) * b + Math.sin(x * a * 2.7) * b * .4, 1, H, f)
  const floor = x => Math.round(H * .885 + Math.sin(x * .017 + 1) * 3)
  for (let x = 0; x < W; x++) { const y = floor(x); dot(x, y, 1, H, '#190916'); dot(x, y, 1, 2, r() > .3 ? '#4a1d3e' : '#6d2a58'); if (r() > .8) dot(x, y - 1, 1, 1, '#6d2a58') }
  if (!tree) return
  const X = W * tree.x, S = Math.min(H / 200, 1.35) * tree.size, ends = []
  const limb = (x, y, angle, len, thick, deep) => {
    for (let i = 0; i < len; i++) {
      angle = Math.max(-2.95, Math.min(-.19, angle + (r() - .5) * .16)); x += Math.cos(angle); y += Math.sin(angle)
      const t = Math.max(1, Math.round(thick * (1 - i / len * .35)))
      dot(x - t / 2, y, t, 1.5, '#2b1020'); dot(x - t / 2, y, Math.ceil(t * .6), 1, '#56253a'); dot(x - t / 2, y, Math.max(1, t * .2 | 0), 1, '#8a4456')
    }
    if (deep === 0) { ends.push([x, y]); return }
    const n = deep > 2 ? 3 : 2
    for (let i = 0; i < n; i++) limb(x, y, angle + (i - (n - 1) / 2) * (.72 + r() * .3) + (r() - .5) * .25, len * (.66 + r() * .16), thick * .62, deep - 1)
    if (deep < 3) ends.push([x, y])
  }
  for (let i = -9; i <= 9; i++) dot(X + i * S * 1.3, floor(X) - Math.max(0, 5 - Math.abs(i) * .7) * S, Math.ceil(S * 1.5), 12, Math.abs(i) < 4 ? '#56253a' : '#2b1020')
  limb(X, floor(X), -1.68, 40 * S, 15 * S, 4)
  // blossom: every tuft a disc, lit from the upper left, back ones darker
  const tufts = ends.flatMap(([x, y]) => [0, 1, 2].map(() => [x + (r() - .5) * 26 * S, y + (r() - .5) * 18 * S, (6 + r() * 8) * S])).filter(t => t[1] + t[2] < floor(X) - 48 * S).sort((a, b) => b[1] + b[2] - a[1] - a[2])
  tufts.forEach(([x, y, R], n) => {
    const back = n < tufts.length * .3 ? 1 : 0
    for (let j = -R; j <= R; j++) for (let i = -R; i <= R; i++) {
      const d = Math.hypot(i, j) / R + (r() - .5) * .28; if (d > 1) continue
      const light = 2.75 - (i * .5 + j * .85) / R * 1.7 - back + (r() - .5) * 1.1
      dot(x + i, y + j, 1, 1, PINK[Math.max(0, Math.min(5, light | 0))])
    }
  })
  for (let i = 0; i < 260 * S; i++) { const x = X + (r() + r() + r() - 1.5) * 130 * S; dot(x, floor(x) + r() * 9, r() > .6 ? 2 : 1, 1, PINK[2 + r() * 3 | 0]) }
}
const paint = () => {
  const small = innerWidth < 860
  night($('tree'), { tree: { x: small ? .5 : .745, size: 1 } })
  night($('ground'), { seed: 3 })
  night($('view'), { px: 3, seed: 12, tree: { x: .3, size: .62 } })
  logo($('word'), 'BLOSSOM', small ? 7 : 11)
}
paint()
let later; addEventListener('resize', () => { clearTimeout(later); later = setTimeout(paint, 200) })
addEventListener('scroll', () => $('top').classList.toggle('on', scrollY > 40), { passive: true })

// petals drift with the wind; the mouse pushes them away
{
  const cv = $('petals'), c = cv.getContext('2d'), P = [], m = { x: -99, y: -99 }
  const fresh = (p, any) => Object.assign(p, { x: Math.random() * (cv.width + 60), y: any ? Math.random() * cv.height : -4, s: .25 + Math.random() * .35, w: Math.random() * 6, vx: 0, f: PINK[3 + Math.random() * 3 | 0], big: Math.random() > .5 })
  const fit = () => { cv.width = Math.ceil(cv.clientWidth / 4); cv.height = Math.ceil(cv.clientHeight / 4) }
  fit(); addEventListener('resize', fit); for (let i = 0; i < 46; i++) P.push(fresh({}, true))
  document.querySelector('.hero').addEventListener('pointermove', e => { m.x = e.clientX / 4; m.y = (e.clientY + scrollY) / 4 })
  const step = t => {
    if (visible('petals')) {
      c.clearRect(0, 0, cv.width, cv.height)
      for (const p of P) {
        const dx = p.x - m.x, dy = p.y - m.y, d = Math.hypot(dx, dy)
        if (d < 22) { p.vx += dx / d * .22; p.y += dy / d * .5 }
        p.vx *= .94; p.x += p.vx - .22 + Math.sin(t / 900 + p.w) * .16; p.y += p.s
        if (p.y > cv.height * .9 || p.x < -6) fresh(p)
        c.fillStyle = p.f; c.fillRect(p.x | 0, p.y | 0, p.big ? 2 : 1, Math.sin(t / 260 + p.w) > 0 && p.big ? 2 : 1)
      }
    }
    if (!still) requestAnimationFrame(step)
  }
  visible('petals'); setTimeout(() => requestAnimationFrame(step), 60)
}

// ---- the HUD to play with ----
{
  const cover = make('canvas', { width: 10, height: 10 }), g = cover.getContext('2d'), r = rnd(5)
  for (let y = 0; y < 10; y++) for (let x = 0; x < 10; x++) { g.fillStyle = Math.hypot(x - 6, y - 4) < 2.6 ? '#ffd0e8' : PINK[Math.min(4, (y / 3 | 0) + (r() > .7 ? 1 : 0))]; g.fillRect(x, y, 1, 1) }
  const W = [
    ['FPS', true, [2.5, 4], () => make('div', { innerHTML: '<b>FPS</b> <span id="fps">240</span>' })],
    ['Coordinates', true, [2.5, 11], () => make('div', { innerHTML: '<b>XYZ</b> 128 / 71 / -340' })],
    ['Keystrokes', true, [81, 62], () => make('div', { className: 'keys', innerHTML: ['W', 'A', 'S', 'D', 'LMB', 'RMB'].map(k => `<span data-k="${k}">${k}</span>`).join('') })],
    ['MediaPlayer', true, [64, 4], () => { const e = make('div', { className: 'media' }, cover); e.insertAdjacentHTML('beforeend', '<span>Kirschregen</span><small>Beispiel-Band</small><u><i id="song" style="width:30%"></i></u>'); return e }],
    ['LocatorBar', true, [27, 92], () => make('div', { className: 'loc', innerHTML: '<i style="left:24%;background:#ffd0e8"></i><i style="left:52%;background:#ff4fab"></i><i style="left:81%;background:#8fd6ff"></i><span>Mia 84 m</span>' })],
    ['ComboCounter', false, [2.5, 18], () => make('div', { innerHTML: '<b>Combo</b> 5' })],
    ['ClockDisplay', false, [2.5, 25], () => make('div', { id: 'uhr' })],
  ]
  const screen = $('screen')
  for (const [name, on, [x, y], build] of W) {
    const w = build(); w.classList.add('w'); w.hidden = !on; w.style.left = x + '%'; w.style.top = y + '%'; screen.append(w)
    const b = make('button', { type: 'button', onclick: () => { w.hidden = !w.hidden; b.setAttribute('aria-pressed', !w.hidden) } }, name, make('i')); b.setAttribute('aria-pressed', on); $('mods').append(make('li', {}, b))
    w.addEventListener('pointerdown', e => {
      const s = screen.getBoundingClientRect(), a = w.getBoundingClientRect(), ox = e.clientX - a.left, oy = e.clientY - a.top
      w.setPointerCapture(e.pointerId); e.preventDefault()
      const move = q => { const z = v => Math.max(0, v)
        w.style.left = Math.min(z(q.clientX - s.left - ox), s.width - a.width) / s.width * 100 + '%'; w.style.top = Math.min(z(q.clientY - s.top - oy), s.height - a.height) / s.height * 100 + '%' }
      w.addEventListener('pointermove', move); w.addEventListener('lostpointercapture', () => w.removeEventListener('pointermove', move), { once: true })
    })
  }
  // narrow screens: whatever sticks out on the right comes back in, once the fonts are there to measure
  document.fonts.ready.then(() => requestAnimationFrame(() => { const s = screen.getBoundingClientRect(); for (const w of screen.querySelectorAll('.w:not([hidden])')) {
    const a = w.getBoundingClientRect(); if (a.right > s.right - 8) w.style.left = (s.width - a.width - 8) / s.width * 100 + '%' } }))
  const press = (k, down) => screen.querySelector(`[data-k="${k}"]`)?.classList.toggle('d', down)
  for (const type of ['keydown', 'keyup']) addEventListener(type, e => /^[wasd]$/i.test(e.key) && press(e.key.toUpperCase(), type === 'keydown'))
  screen.addEventListener('pointerdown', e => press(e.button === 2 ? 'RMB' : 'LMB', true)); addEventListener('pointerup', () => { press('LMB', false); press('RMB', false) })
  screen.addEventListener('contextmenu', e => e.preventDefault())
  visible('screen'); let song = 30
  const tick = () => { $('uhr').textContent = new Date().toLocaleTimeString('de-DE', { hour: '2-digit', minute: '2-digit' }); if (!still && visible('screen')) { $('fps').textContent = 232 + Math.random() * 17 | 0; $('song').style.width = (song = (song + .5) % 100) + '%' } }
  tick(); setInterval(tick, 900)
}

// ---- the replay ----
{
  const cv = $('fight'), c = cv.getContext('2d'), LEN = 14, hits = [[1.6, 0], [2.3, 0], [3, 0], [4.4, 1], [5.1, 1], [6.8, 0], [7.4, 0], [8.1, 0], [9.6, 1], [10.9, 0], [11.6, 0], [12.4, 0]]
  const at = (who, t) => { const a = t * .62 + who * Math.PI, R = 92 + Math.sin(t * 1.7) * 34 - Math.min(t, 1.4) * 10
    return [280 + Math.cos(a) * R * 1.35 + Math.sin(t * 2.3 + who * 2) * 14, 172 + Math.sin(a) * R * .85 + Math.cos(t * 1.9 + who) * 12] }
  const life = (who, t) => Math.max(0, 20 - hits.filter(h => h[1] !== who && h[0] <= t).length * (who ? 2.5 : 2.5))
  let t = 0, on = !still, last = 0
  const draw = () => {
    c.fillStyle = '#1d0d1b'; c.fillRect(0, 0, 560, 380); c.fillStyle = '#271224'
    for (let y = 0; y < 14; y++) for (let x = y % 2; x < 20; x += 2) c.fillRect(x * 28, y * 28, 28, 28)
    for (const [who, f] of [[0, '#ff4fab'], [1, '#8fd6ff']]) {
      for (let s = Math.max(0, t - 4); s < t; s += .06) { const [x, y] = at(who, s); c.globalAlpha = .12 + (s - t + 4) / 4 * .6; c.fillStyle = f; c.fillRect(x - 2, y - 2, 4, 4) }
      c.globalAlpha = 1; const [x, y] = at(who, t), [ex, ey] = at(1 - who, t), a = Math.atan2(ey - y, ex - x), dead = life(who, t) <= 0
      c.fillStyle = dead ? '#5b4453' : f; c.fillRect(x - 10, y - 10, 20, 20); if (!dead) { c.fillStyle = '#fff'; c.fillRect(x + Math.cos(a) * 15 - 3, y + Math.sin(a) * 15 - 3, 6, 6) }
      const hx = who ? 330 : 20; c.font = '20px Pix'; c.fillStyle = '#fbf3f8'; c.textAlign = 'left'; c.fillText(who ? 'Gegner' : 'Du', hx, 338)
      c.fillStyle = '#46293f'; c.fillRect(hx, 348, 210, 12); c.fillStyle = f; c.fillRect(hx, 348, 210 * life(who, t) / 20, 12)
    }
    for (const [h, by] of hits) if (t >= h && t < h + .5) { const [x, y] = at(1 - by, h), k = (t - h) * 34; c.globalAlpha = 1 - (t - h) * 2; c.strokeStyle = '#fff'; c.lineWidth = 3; c.strokeRect(x - 13 - k, y - 13 - k, 26 + k * 2, 26 + k * 2); c.globalAlpha = 1 }
    $('clock').textContent = t.toFixed(1) + ' s'
  }
  const set = v => { on = v; $('run').classList.toggle('off', !v); $('run').setAttribute('aria-label', v ? 'Anhalten' : 'Abspielen') }
  $('run').onclick = () => set(!on); $('time').oninput = e => { set(false); t = e.target.value / 1000 * LEN; draw() }
  const loop = now => { if (on && visible('fight')) { t += Math.min(.05, (now - last) / 1000); if (t > LEN + 1) t = 0; $('time').value = Math.min(1, t / LEN) * 1000; draw() } last = now; requestAnimationFrame(loop) }
  visible('fight'); set(on); t = still ? 5 : 0; $('time').value = t / LEN * 1000; document.fonts.load('20px Pix').then(draw); requestAnimationFrame(loop)
}

// ---- cosmetics ----
{
  const T = {
    Capes: [['cape-1'], ['cape-2'], ['cape-3'], ['cape-8'], ['cape-13'], ['cape-17']],
    Hüte: [['md-wizard-hat', 'Sternenhut'], ['md-crystal-crown', 'Kristallkrone'], ['md-frog-beanie', 'Froschmütze'], ['md-toadstool-cap', 'Fliegenpilz'], ['ht-samurai', 'Kabuto'], ['ht-viking', 'Wikinger']],
    Flügel: [['md-seraph-wings', 'Seraph'], ['md-prism-wings', 'Prisma'], ['wg-phoenix2', 'Phönix'], ['wg-sakura', 'Sakura'], ['wg-fairy', 'Feenflügel'], ['wg-monarch', 'Monarch']],
    Rucksäcke: [['md-expedition-pack', 'Expedition'], ['md-cat-pack', 'Plüschkatze'], ['bp-guitar', 'Gitarre'], ['bp-katana', 'Katana'], ['bp-chest', 'Schatztruhe'], ['bp-boombox', 'Ghettoblaster']],
    Pets: [['pt-axolotl', 'Axolotl'], ['pt-fox', 'Fuchs'], ['pt-penguin', 'Pinguin'], ['pt-bee', 'Biene'], ['pt-dragon', 'Drache'], ['pt-robot', 'Roboter']],
  }
  const show = name => {
    $('shelf').replaceChildren(...T[name].map(([f, n]) => make('li', { className: name === 'Capes' ? 'cape' : '' }, make('img', { src: `blossom/${f}.webp`, alt: n ?? 'Gemaltes Cape', loading: 'lazy' }), make('span', { textContent: n ?? '' })))); $('shelf').scrollLeft = 0
    for (const b of $('tabs').children) b.setAttribute('aria-pressed', b.textContent === name)
  }
  for (const n in T) $('tabs').append(make('button', { type: 'button', textContent: n, onclick: () => show(n) }))
  show('Hüte')
}

// ---- downloads: the newest release's files, the right one for this computer first ----
{
  const ua = navigator.userAgent, mine = /Mac/.test(ua) ? 'mac-arm64' : /Linux|X11/.test(ua) && !/Android/.test(ua) ? 'linux' : 'win'
  document.querySelectorAll('.os').forEach(e => { e.textContent = { win: 'für Windows', linux: 'für Linux', 'mac-arm64': 'für Mac mit Apple-Chip' }[mine] })
  const kind = { win: /Setup.*\.exe$/, 'mac-arm64': /arm64\.dmg$/, 'mac-x64': /x64\.dmg$/, linux: /\.AppImage$/ }
  fetch('https://api.github.com/repos/Lunar0710/Crystal/releases/latest').then(r => r.ok ? r.json() : null).then(r => {
    if (!r?.assets) return
    const file = k => r.assets.find(a => kind[k].test(a.name))
    document.querySelectorAll('[data-os]').forEach(a => { const f = file(a.dataset.os); if (f) a.href = f.browser_download_url })
    const f = file(mine); if (!f) return
    document.querySelectorAll('[data-dl]').forEach(a => { a.href = f.browser_download_url })
    $('version').textContent = `Version ${r.tag_name.replace(/^v/, '')}, ${Math.round(f.size / 1048576)} MB`
  }).catch(() => {}) // the links lead to the release page then
}
