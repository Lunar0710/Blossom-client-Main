import { logo } from './logo.js'
const $ = id => document.getElementById(id), still = document.documentElement.classList.contains('still')
const make = (tag, props = {}, ...kids) => { const e = Object.assign(document.createElement(tag), props); e.append(...kids); return e }

// ---- the night: moon, hills and cherry branches, painted once into layers that then move in the wind ----
const rnd = seed => () => { seed = (seed * 1664525 + 1013904223) >>> 0; return seed / 4294967296 }
const LEAF = new Path2D('M0-4C-10-9-19-21-17-33C-15-45-5-46 1-42C9-47 18-41 18-29C17-16 9-9 0-4Z')
const sheet = (w, h, draw) => { const cv = make('canvas', { width: Math.max(1, Math.ceil(w)), height: Math.max(1, Math.ceil(h)) }); draw(cv.getContext('2d')); return cv }
const petalSprite = (a, b, d) => sheet(48, 60, c => { c.translate(24, 55); const g = c.createLinearGradient(-18, -40, 18, 0); g.addColorStop(0, a); g.addColorStop(.6, b); g.addColorStop(1, d); c.fillStyle = g; c.fill(LEAF) })
// three depths: far and dark, the middle, close to the moonlight
const TONES = [['#c0457f', '#8d2459', '#4d0c2f'], ['#ffb9dc', '#f573b4', '#a81c65'], ['#fff0f8', '#ffb1d8', '#d6408f']]
const flower = ([a, b, d], r) => sheet(96, 96, c => {
  c.translate(48, 48); c.scale(1, .72 + r() * .28); c.rotate(r() * 6.3)
  for (let i = 0; i < 5; i++) { c.save(); c.rotate(i * 1.2566 + (r() - .5) * .16); c.shadowColor = 'rgba(60,0,34,.5)'; c.shadowBlur = 4; const g = c.createLinearGradient(-14, -44, 10, 0); g.addColorStop(0, a); g.addColorStop(.55, b); g.addColorStop(1, d); c.fillStyle = g; c.fill(LEAF); c.restore() }
  c.strokeStyle = a; c.lineWidth = 1.2; for (let i = 0; i < 9; i++) { const q = i * .698, l = 11 + (i % 3) * 3; c.beginPath(); c.moveTo(0, 0); c.lineTo(Math.cos(q) * l, Math.sin(q) * l); c.stroke(); c.fillStyle = '#ffd98a'; c.fillRect(Math.cos(q) * l - 1.4, Math.sin(q) * l - 1.4, 2.8, 2.8) }
})
function night(canvas, { tree = false, seed = 7, grow = false }) {
  const D = Math.min(devicePixelRatio || 1, 1.5), W = canvas.clientWidth, H = canvas.clientHeight, small = W < 860, r = rnd(seed)
  canvas.width = W * D; canvas.height = H * D
  const layer = draw => sheet(W * D, H * D, c => { c.scale(D, D); draw?.(c) })
  const mx = small ? W * .6 : W * .72, my = small ? H * .4 : H * .42, mr = small ? W * .27 : Math.min(H * .25, W * .16)
  const sky = layer(c => {
    let g = c.createLinearGradient(0, 0, 0, H); g.addColorStop(0, '#070206'); g.addColorStop(.45, '#14040e'); g.addColorStop(.8, '#3d0b29'); g.addColorStop(1, '#5a1039'); c.fillStyle = g; c.fillRect(0, 0, W, H)
    for (let i = 0; i < W * H / 6500; i++) { c.globalAlpha = .15 + r() * .6; c.fillStyle = r() > .5 ? '#fff' : '#ffc6e2'; c.beginPath(); c.arc(r() * W, r() * H * .7, .4 + r() * .9, 0, 7); c.fill() } c.globalAlpha = 1
    if (tree) {
      g = c.createRadialGradient(mx, my, mr * .5, mx, my, mr * 3.6); g.addColorStop(0, 'rgba(255,96,176,.62)'); g.addColorStop(.35, 'rgba(226,40,132,.24)'); g.addColorStop(1, 'rgba(160,10,90,0)'); c.fillStyle = g; c.fillRect(0, 0, W, H)
      g = c.createRadialGradient(mx - mr * .3, my - mr * .35, mr * .1, mx, my, mr); g.addColorStop(0, '#fff6fb'); g.addColorStop(.55, '#ffd0e8'); g.addColorStop(1, '#ff8dc6'); c.fillStyle = g; c.beginPath(); c.arc(mx, my, mr, 0, 7); c.fill()
      c.save(); c.clip(); for (let i = 0; i < 13; i++) { const x = mx + (r() - .5) * mr * 1.9, y = my + (r() - .5) * mr * 1.9, s = mr * (.06 + r() * .22); g = c.createRadialGradient(x, y, 0, x, y, s); g.addColorStop(0, 'rgba(240,110,176,.34)'); g.addColorStop(1, 'rgba(240,110,176,0)'); c.fillStyle = g; c.fillRect(x - s, y - s, s * 2, s * 2) } c.restore()
    }
    ;[[.76, '#360a25', 46], [.83, '#22061a', 34], [.91, '#0d030a', 20]].forEach(([y, f, a], n) => {
      c.beginPath(); c.moveTo(0, H); for (let x = 0; x <= W + 8; x += 8) c.lineTo(x, H * y + Math.sin(x * .0031 * (n + 1) + seed + n * 2) * a + Math.sin(x * .0083 + n) * a * .3); c.lineTo(W, H)
      g = c.createLinearGradient(0, H * y - a, 0, H * y + 150); g.addColorStop(0, f); g.addColorStop(1, '#070206'); c.fillStyle = g; c.fill()
    })
    g = c.createLinearGradient(0, H * .86, 0, H); g.addColorStop(0, 'rgba(7,2,6,0)'); g.addColorStop(1, '#070206'); c.fillStyle = g; c.fillRect(0, H * .86, W, H * .15)
  })
  const x = canvas.getContext('2d'), flat = l => { x.setTransform(1, 0, 0, 1, 0, 0); x.drawImage(l, 0, 0) }
  canvas.stop?.(); if (!tree) return flat(sky)

  const layers = [layer(), layer(), layer()], ctx = layers.map(l => { const c = l.getContext('2d'); c.lineCap = 'round'; return c }), ops = []
  const S = Math.min(small ? W / 520 : W / 1440, H / 700), kinds = TONES.map(t => [0, 1, 2, 3, 4, 5].map(() => flower(t, r)))
  const blossom = (l, px, py, size, at) => { const k = kinds[l][r() * 6 | 0], a = r() * 6.3; ops.push([at, () => { const c = ctx[l]; c.save(); c.translate(px, py); c.rotate(a); c.drawImage(k, -size / 2, -size / 2, size, size); c.restore() }]) }
  const limb = (l, px, py, a, len, thick, deep, at) => {
    const n = Math.max(4, len / 7 | 0), bend = (r() - .5) * .05
    for (let i = 0; i < n; i++) {
      const ox = px, oy = py, t = thick * (1 - i / n * .42); a += bend + (r() - .5) * .13; px += Math.cos(a) * len / n; py += Math.sin(a) * len / n
      const nx = px, ny = py
      ops.push([at + i, () => { const c = ctx[l]; c.strokeStyle = l ? '#1f0915' : '#2c0c1f'; c.lineWidth = t; c.beginPath(); c.moveTo(ox, oy); c.lineTo(nx, ny); c.stroke(); if (t > 2) { c.strokeStyle = l ? 'rgba(255,140,196,.34)' : 'rgba(200,70,130,.25)'; c.lineWidth = t * .16; c.beginPath(); c.moveTo(ox - t * .3, oy - t * .3); c.lineTo(nx - t * .3, ny - t * .3); c.stroke() } }])
      if (deep < 2) for (let k = 0; k < (deep ? 1 : 3); k++) if (r() < .82) { const w = (deep ? 13 : 21) * S; blossom(l, px + (r() + r() - 1) * w, py + (r() + r() - 1) * w, (l === 2 ? 25 : 20) * S * (.75 + r() * .6), 70 + at + i + r() * 50) }
    }
    if (deep) for (let i = 0, m = 2 + (r() > .35 ? 1 : 0); i < m; i++) limb(l, px, py, a + (i - (m - 1) / 2) * (.62 + r() * .3), len * (.62 + r() * .22), thick * .58, deep - 1, at + n)
  }
  const X = small ? W * 1.04 : W * 1.02
  // far twigs, the tree itself, and one branch right in front
  limb(0, X, H * .30, 3.5, 150 * S, 9 * S, 3, 0); limb(0, X, H * .62, 3.05, 170 * S, 10 * S, 3, 0)
  limb(1, X, H * (small ? .8 : .98), -2.02, 250 * S, 40 * S, 4, 0); limb(1, X, H * .12, 2.75, 210 * S, 16 * S, 3, 10)
  limb(2, X, H * .06, 2.62, 190 * S, 9 * S, 2, 40); limb(2, X, H * .72, 3.45, 170 * S, 8 * S, 2, 40)
  ops.sort((a, b) => a[0] - b[0]); const last = ops[ops.length - 1][0]
  let n = 0, on = true, id = 0; const from = performance.now(), upto = at => { while (n < ops.length && ops[n][0] <= at) ops[n++][1]() }
  if (!grow) upto(Infinity)
  const frame = now => {
    const t = now / 1000; if (n < ops.length) upto((now - from) / 2600 * last)
    flat(sky)
    layers.forEach((l, i) => { // held at the right edge, so the tips move most
      const a = still ? 0 : (Math.sin(t * .7 + i * 1.3) * .5 + Math.sin(t * 1.63 + i) * .22) * (.0045 + i * .004)
      x.setTransform(1, 0, 0, 1, W * D, H * D * .55); x.rotate(a); x.drawImage(l, -W * D, -H * D * .55)
    })
    if (!still && on) id = requestAnimationFrame(frame)
  }
  const eye = new IntersectionObserver(([e]) => { cancelAnimationFrame(id); on = e.isIntersecting; if (on) id = requestAnimationFrame(frame) }); eye.observe(canvas)
  canvas.stop = () => { eye.disconnect(); on = false; cancelAnimationFrame(id) }
}
const paint = grow => {
  night($('tree'), { tree: true, grow: grow === true && !still, seed: 11 })
  night($('ground'), { seed: 3 })
  logo($('word'), 'BLOSSOM', innerWidth < 860 ? 7 : 11)
}
paint(true)
// only a new width needs a new picture; phones change the height whenever their address bar moves
let later, wide = innerWidth; addEventListener('resize', () => { clearTimeout(later); later = setTimeout(() => { if (innerWidth !== wide) { wide = innerWidth; paint() } }, 200) })

// the bar: where you are, and the three dots
{
  const spy = new IntersectionObserver(es => es.forEach(e => document.querySelector(`.top nav a[href="#${e.target.id}"]`)?.classList.toggle('on', e.isIntersecting)), { rootMargin: '-45% 0px -50%' })
  for (const id of ['launcher', 'spiel', 'cosmetics', 'fragen']) spy.observe($(id))
  const more = $('more'); addEventListener('click', e => { if (more.open && (!more.contains(e.target) || e.target.closest('.menu a'))) more.open = false })
  $('motion').textContent = still ? 'Animationen einschalten' : 'Animationen ausschalten'
  $('motion').onclick = () => { try { localStorage.still = still ? '' : '1' } catch { /* private window */ } location.reload() }
  addEventListener('keydown', e => { if (e.key === 'Escape' && more.open) { more.open = false; more.firstElementChild.focus() } })
}

// petals drift with the wind through the whole page; the mouse and scrolling push them, a click lets some fly up
{
  const cv = $('petals'), c = cv.getContext('2d'), P = [], m = { x: -999, y: -999 }, D = Math.min(devicePixelRatio || 1, 2), MANY = innerWidth < 860 ? 18 : 34; let last = scrollY, W, H
  const looks = TONES.map(t => petalSprite(...t))
  const fresh = (p, any) => { const z = Math.random(); return Object.assign(p, { z, x: Math.random() * (W + 300), y: any ? Math.random() * H : -30, s: .45 + z * 1.1, w: Math.random() * 6, a: Math.random() * 6, spin: (Math.random() - .5) * .03, vx: 0, vy: 0, k: .16 + z * z * .34, f: looks[Math.min(2, z * 3 | 0)] }) }
  const fit = () => { W = innerWidth; H = innerHeight; cv.width = W * D; cv.height = H * D }
  fit(); addEventListener('resize', fit); for (let i = 0; i < MANY; i++) P.push(fresh({}, true))
  addEventListener('pointermove', e => { m.x = e.clientX; m.y = e.clientY }, { passive: true })
  if (!still) addEventListener('pointerdown', e => { for (let i = 0; i < 14; i++) { const a = Math.random() * 6.28, v = 3 + Math.random() * 7; P.push(Object.assign(fresh({}), { x: e.clientX, y: e.clientY, vx: Math.cos(a) * v, vy: Math.sin(a) * v - 4, once: true })) } })
  const step = t => {
    const deep = Math.min(1, scrollY / innerHeight), wind = Math.max(-34, Math.min(34, (scrollY - last) / 4)); last = scrollY
    c.setTransform(1, 0, 0, 1, 0, 0); c.clearRect(0, 0, cv.width, cv.height)
    for (let i = P.length; i--;) {
      const p = P[i], dx = p.x - m.x, dy = p.y - m.y, d = Math.hypot(dx, dy) || 1
      if (d < 90) { p.vx += dx / d * .7; p.vy += dy / d * .4 }
      p.vx *= .95; p.vy *= .94; p.x += p.vx - .5 - p.z * .7 + Math.sin(t / 900 + p.w) * .6; p.y += p.s + p.vy - wind * (.25 + p.z * .75); p.a += p.spin + p.vx * .004
      if (p.y > H + 34 || p.x < -34) { if (p.once) { P.splice(i, 1); continue } fresh(p) } else if (p.y < -40) p.y = H + 20
      if (!p.once && i > MANY - deep * MANY * .7) continue
      c.globalAlpha = p.once ? 1 : 1 - deep * .45
      const turn = Math.cos(t / 700 + p.w), k = p.k * D, q = Math.cos(p.a) * k, s = Math.sin(p.a) * k
      c.setTransform(q * (.25 + .75 * Math.abs(turn)), s * (.25 + .75 * Math.abs(turn)), -s, q, p.x * D, p.y * D); c.drawImage(p.f, -24, -30)
    }
    if (!still) requestAnimationFrame(step)
  }
  if (!still) requestAnimationFrame(step)
}

// ---- the launcher itself: launcher/dev/demo.mjs builds it into blossom/launcher ----
{
  const W = 1180, H = 740, win = $('window'), open = $('open'), small = matchMedia('(max-width: 860px)'), first = $('say').textContent
  const PAGES = [['dashboard', 'Spielen', first], ['instances', 'Instanzen', 'Jede Instanz hat ihre eigene Version, ihre eigenen Mods und Welten. Schalte Mods aus oder hol dir neue.'], ['cosmetics', 'Cosmetics', 'Zieh dich um und dreh deine Figur mit der Maus. Im Spiel sehen dich andere Blossom-Spieler genauso.'], ['servers', 'Server', 'Du siehst, wer online ist und wie schnell die Verbindung ist, bevor du startest.'], ['friends', 'Freunde', 'Schreib jemandem. Hier antwortet nur ein Beispiel, im echten Launcher deine Freunde.'], ['stats', 'Statistik', 'Wie lange du gespielt hast, wo und mit wie viel FPS.'], ['settings', 'Einstellungen', 'Probier die Themes aus, der ganze Launcher färbt sich mit.']]
  let frame, want = 'dashboard'
  const fit = () => { if (!frame) return
    const big = document.documentElement.classList.contains('big'), w = win.clientWidth, h = win.clientHeight, k = big ? (small.matches ? .6 : Math.min(1, w / 1040)) : w / W
    frame.style.width = Math.max(big && small.matches ? 1040 : 0, w / k) + 'px'; frame.style.height = h / k + 'px'; frame.style.transform = `scale(${k})` }
  const mark = id => { for (const b of $('pages').children) b.setAttribute('aria-pressed', b.dataset.page === id); $('say').textContent = PAGES.find(p => p[0] === id)?.[2] ?? first }
  const load = () => { if (frame) return
    frame = make('iframe', { src: 'blossom/launcher/index.html#/' + want, title: 'Blossom-Launcher zum Ausprobieren' }); win.append(frame); fit()
    frame.addEventListener('load', () => { frame.contentWindow.addEventListener('popstate', spot); setTimeout(() => win.classList.add('ready'), 700) }) }
  const spot = () => mark(frame.contentWindow.location.hash.replace(/^#\/?/, '').split('?')[0])
  const big = on => { document.documentElement.classList.toggle('big', on); fit(); win.scrollLeft = on ? (win.scrollWidth - win.clientWidth) / 2 : 0; if (!on) $('stage').scrollIntoView({ block: 'center', behavior: 'instant' }) }
  const go = id => { want = id; mark(id); load(); show(); if (frame.contentWindow?.location.hash) frame.contentWindow.location.replace(frame.src.split('#')[0] + '#/' + id); if (small.matches) big(true) }
  const show = () => { if (win.classList.contains('shut')) { win.classList.replace('shut', 'back'); setTimeout(() => win.classList.remove('back'), 520) } open.hidden = !small.matches }
  for (const [id, name] of PAGES) { const b = make('button', { type: 'button', textContent: name, onclick: () => go(id) }); b.dataset.page = id; $('pages').append(b) }
  $('leave').onclick = () => big(false)
  mark(want); open.hidden = !small.matches; open.onclick = () => small.matches ? go(want) : show()
  addEventListener('message', e => { if (e.origin !== location.origin || e.source !== frame?.contentWindow) return
    const isBig = document.documentElement.classList.contains('big')
    if (e.data?.blossom === 'big') big(!isBig)
    if (e.data?.blossom === 'close') { if (isBig) big(false); if (!small.matches) { win.classList.add('shut'); setTimeout(() => { open.hidden = false }, still ? 0 : 420) } } })
  addEventListener('keydown', e => { if (e.key === 'Escape') big(false) }); addEventListener('resize', fit)
  // big download, so it waits until you are close; on phones until you ask for it
  if (!small.matches) new IntersectionObserver((es, o) => { if (es.some(e => e.isIntersecting)) { o.disconnect(); load() } }, { rootMargin: '300px' }).observe($('stage'))
}

// ---- pictures out of the game ----
{
  const S = [['title', 'Hauptmenü', 'Das Hauptmenü mit Kirschzweigen vor dem Mond'], ['pause', 'Pause', 'Das Pausenmenü mit deiner Figur und ihren Cosmetics'], ['menu', 'Module', 'Das Modul-Menü mit allen Modulen als Kacheln'], ['cross', 'Fadenkreuz', 'Der Editor, in dem du dein Fadenkreuz selbst malst']], img = $('shot')
  const show = ([f, , alt], b) => { img.src = `blossom/ig-${f}.webp`; img.alt = alt; for (const o of $('shots').children) o.setAttribute('aria-pressed', o === b) }
  for (const s of S) { const b = make('button', { type: 'button', textContent: s[1], onclick: () => show(s, b) }); $('shots').append(b) }
  show(S[0], $('shots').firstChild)
}


// ---- cosmetics ----
{
  const T = {
    Capes: [['cape-1'], ['cape-2'], ['cape-3'], ['cape-8'], ['cape-13'], ['cape-17']],
    Hüte: [['md-wizard-hat', 'Sternenhut'], ['md-crystal-crown', 'Kristallkrone'], ['md-frog-beanie', 'Froschmütze'], ['md-toadstool-cap', 'Fliegenpilz'], ['ht-samurai', 'Kabuto'], ['ht-viking', 'Wikinger']],
    Flügel: [['md-seraph-wings', 'Seraph'], ['md-prism-wings', 'Prisma'], ['wg-phoenix2', 'Phönix'], ['wg-sakura', 'Sakura'], ['wg-fairy', 'Feenflügel'], ['wg-monarch', 'Monarch']],
    Rucksäcke: [['md-expedition-pack', 'Expedition'], ['md-cat-pack', 'Plüschkatze'], ['bp-guitar', 'Gitarre'], ['bp-katana', 'Katana'], ['bp-chest', 'Schatztruhe'], ['bp-boombox', 'Ghettoblaster']],
    Pets: [['cat', 'Kätzchen'], ['wolf', 'Welpe'], ['fox', 'Füchschen'], ['bunny', 'Häschen'], ['pig', 'Schweinchen'], ['cow', 'Kälbchen'], ['sheep', 'Schäfchen'], ['chick', 'Küken'], ['bee', 'Bienchen'], ['axolotl', 'Axolotl'], ['panda', 'Panda'], ['frog', 'Fröschlein'], ['turtle', 'Schildkröte'], ['dragon', 'Baby-Drache']].map(([f, n]) => ['pet-' + f, n]),
  }
  const show = name => {
    $('shelf').replaceChildren(...T[name].map(([f, n], i) => make('li', { className: name === 'Capes' ? 'cape' : '', style: `--i:${i};--r:${i % 2 ? 14 : -14}deg` }, make('img', { src: `blossom/${f}.webp`, alt: n ?? 'Gemaltes Cape', loading: 'lazy' }), make('span', { textContent: n ?? '' })))); $('shelf').scrollLeft = 0
    for (const b of $('tabs').children) b.setAttribute('aria-pressed', b.textContent === name)
  }
  for (const n in T) $('tabs').append(make('button', { type: 'button', textContent: n, onclick: () => show(n) }))
  show('Pets')
  // some of them walk home at the bottom of the page; click one
  ;['pig', 'fox', 'chick', 'axolotl', 'dragon'].forEach((f, n) => {
    const b = make('button', { type: 'button', ariaLabel: 'Hüpfen lassen', style: `--n:${n};--t:${34 + n * 3}s;--d:${-n * 7.5}s` }, make('img', { src: `blossom/pet-${f}.webp`, alt: '', loading: 'lazy' }))
    b.onclick = () => { b.classList.remove('yay'); void b.offsetWidth; b.classList.add('yay'); setTimeout(() => b.classList.remove('yay'), 800) }
    $('walk').append(b)
  })
}

// ---- downloads: the newest release's files, the right one for this computer first ----
{
  const ua = navigator.userAgent, mine = /Mac/.test(ua) ? 'mac-arm64' : /Linux|X11/.test(ua) && !/Android/.test(ua) ? 'linux' : 'win'
  document.querySelectorAll('.os').forEach(e => { e.textContent = { win: 'für Windows', linux: 'für Linux', 'mac-arm64': 'für Mac mit Apple-Chip' }[mine] })
  const kind = { win: /Setup.*\.exe$/, 'mac-arm64': /arm64\.dmg$/, 'mac-x64': /x64\.dmg$/, linux: /\.AppImage$/ }
  fetch('https://api.github.com/repos/Lunar0710/Blossom-client-Main/releases/latest').then(r => r.ok ? r.json() : null).then(r => {
    if (!r?.assets) return
    const file = k => r.assets.find(a => kind[k].test(a.name))
    document.querySelectorAll('[data-os]').forEach(a => { const f = file(a.dataset.os); if (f) a.href = f.browser_download_url })
    const f = file(mine); if (!f) return
    document.querySelectorAll('[data-dl]').forEach(a => { a.href = f.browser_download_url })
    $('version').textContent = `Version ${r.tag_name.replace(/^v/, '')}, ${Math.round(f.size / 1048576)} MB`
  }).catch(() => {}) // the links lead to the release page then
}
