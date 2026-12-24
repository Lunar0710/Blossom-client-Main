import { logo } from './logo.js'
const $ = id => document.getElementById(id), still = document.documentElement.classList.contains('still')
const make = (tag, props = {}, ...kids) => { const e = Object.assign(document.createElement(tag), props); e.append(...kids); return e }

// ---- the night with the cherry tree: painted here, one canvas pixel is four on the screen ----
const rnd = seed => () => { seed = (seed * 1664525 + 1013904223) >>> 0; return seed / 4294967296 }
const PINK = ['#5a1440', '#8f2263', '#c93887', '#ff5fb3', '#ff93cc', '#ffd0e8']
function night(canvas, { px = 4, tree = null, seed = 7, grow = false }) {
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
  const X = W * tree.x, S = Math.min(H / 200, 1.35) * tree.size, ends = [], ops = [], put = (at, x, y, w, h, f) => ops.push([at, x, y, w, h, f])
  const limb = (x, y, angle, len, thick, deep, at) => {
    for (let i = 0; i < len; i++) {
      angle = Math.max(-2.95, Math.min(-.19, angle + (r() - .5) * .16)); x += Math.cos(angle); y += Math.sin(angle)
      const t = Math.max(1, Math.round(thick * (1 - i / len * .35)))
      put(at + i, x - t / 2, y, t, 1.5, '#2b1020'); put(at + i, x - t / 2, y, Math.ceil(t * .6), 1, '#56253a'); put(at + i, x - t / 2, y, Math.max(1, t * .2 | 0), 1, '#8a4456')
    }
    if (deep === 0) { ends.push([x, y]); return }
    const n = deep > 2 ? 3 : 2
    for (let i = 0; i < n; i++) limb(x, y, angle + (i - (n - 1) / 2) * (.72 + r() * .3) + (r() - .5) * .25, len * (.66 + r() * .16), thick * .62, deep - 1, at + len)
    if (deep < 3) ends.push([x, y])
  }
  for (let i = -9; i <= 9; i++) dot(X + i * S * 1.3, floor(X) - Math.max(0, 5 - Math.abs(i) * .7) * S, Math.ceil(S * 1.5), 12, Math.abs(i) < 4 ? '#56253a' : '#2b1020')
  limb(X, floor(X), -1.68, 40 * S, 15 * S, 4, 0)
  const wood = ops.reduce((m, o) => Math.max(m, o[0]), 0)
  // blossom: every tuft a disc, lit from the upper left, back ones darker
  const tufts = ends.flatMap(([x, y]) => [0, 1, 2].map(() => [x + (r() - .5) * 26 * S, y + (r() - .5) * 18 * S, (6 + r() * 8) * S])).filter(t => t[1] + t[2] < floor(X) - 48 * S).sort((a, b) => b[1] + b[2] - a[1] - a[2])
  tufts.forEach(([x, y, R], n) => {
    const back = n < tufts.length * .3 ? 1 : 0
    for (let j = -R; j <= R; j++) for (let i = -R; i <= R; i++) {
      const d = Math.hypot(i, j) / R + (r() - .5) * .28; if (d > 1) continue
      const light = 2.75 - (i * .5 + j * .85) / R * 1.7 - back + (r() - .5) * 1.1
      put(wood * (.75 + n / tufts.length * 1.1), x + i, y + j, 1, 1, PINK[Math.max(0, Math.min(5, light | 0))])
    }
  })
  for (let i = 0; i < 260 * S; i++) { const x = X + (r() + r() + r() - 1.5) * 130 * S; put(wood * (1.5 + r() * .5), x, floor(x) + r() * 9, r() > .6 ? 2 : 1, 1, PINK[2 + r() * 3 | 0]) }
  // it grows: trunk, branches, then the blossom
  ops.sort((a, b) => a[0] - b[0])
  let n = 0; const run = canvas.run = {}, from = performance.now(), upto = at => { while (n < ops.length && ops[n][0] <= at) { const [, x, y, w, h, f] = ops[n++]; dot(x, y, w, h, f) } }
  if (!grow) return upto(Infinity)
  const step = now => { if (canvas.run !== run) return; upto((now - from) / 2300 * wood * 2); if (n < ops.length) requestAnimationFrame(step) }
  requestAnimationFrame(step)
}
const paint = grow => {
  const small = innerWidth < 860
  night($('tree'), { tree: { x: small ? .5 : .745, size: 1 }, grow: grow === true && !still })
  night($('ground'), { seed: 3 })
  logo($('word'), 'BLOSSOM', small ? 7 : 11)
}
paint(true)
// only a new width needs a new picture; phones change the height whenever their address bar moves
let later, wide = innerWidth; addEventListener('resize', () => { clearTimeout(later); later = setTimeout(() => { if (innerWidth !== wide) { wide = innerWidth; paint() } }, 200) })

// the bar: where you are, and the three dots
{
  const spy = new IntersectionObserver(es => es.forEach(e => document.querySelector(`.top nav a[href="#${e.target.id}"]`)?.classList.toggle('on', e.isIntersecting)), { rootMargin: '-45% 0px -50%' })
  for (const id of ['launcher', 'cosmetics', 'fragen']) spy.observe($(id))
  const more = $('more'); addEventListener('click', e => { if (more.open && (!more.contains(e.target) || e.target.closest('.menu a'))) more.open = false })
  $('motion').textContent = still ? 'Animationen einschalten' : 'Animationen ausschalten'
  $('motion').onclick = () => { try { localStorage.still = still ? '' : '1' } catch { /* private window */ } location.reload() }
  addEventListener('keydown', e => { if (e.key === 'Escape' && more.open) { more.open = false; more.firstElementChild.focus() } })
}

// petals drift with the wind through the whole page; the mouse and scrolling push them, a click lets some fly up
{
  const cv = $('petals'), c = cv.getContext('2d'), P = [], m = { x: -99, y: -99 }; let last = scrollY
  const fresh = (p, any) => Object.assign(p, { x: Math.random() * (cv.width + 60), y: any ? Math.random() * cv.height : -4, s: .25 + Math.random() * .35, w: Math.random() * 6, vx: 0, vy: 0, f: PINK[3 + Math.random() * 3 | 0], big: Math.random() > .5 })
  const fit = () => { cv.width = Math.ceil(innerWidth / 4); cv.height = Math.ceil(innerHeight / 4) }
  fit(); addEventListener('resize', fit); for (let i = 0; i < 46; i++) P.push(fresh({}, true))
  addEventListener('pointermove', e => { m.x = e.clientX / 4; m.y = e.clientY / 4 }, { passive: true })
  if (!still) addEventListener('pointerdown', e => { for (let i = 0; i < 16; i++) { const a = Math.random() * 6.28, v = .6 + Math.random() * 1.6; P.push(Object.assign(fresh({}), { x: e.clientX / 4, y: e.clientY / 4, vx: Math.cos(a) * v, vy: Math.sin(a) * v - 1, once: true })) } })
  const step = t => {
    const deep = Math.min(1, scrollY / innerHeight), wind = Math.max(-9, Math.min(9, (scrollY - last) / 14)); last = scrollY
    c.clearRect(0, 0, cv.width, cv.height)
    for (let i = P.length; i--;) {
      const p = P[i], dx = p.x - m.x, dy = p.y - m.y, d = Math.hypot(dx, dy) || 1
      if (d < 22) { p.vx += dx / d * .22; p.vy += dy / d * .12 }
      p.vx *= .94; p.vy *= .92; p.x += p.vx - .22 + Math.sin(t / 900 + p.w) * .16; p.y += p.s + p.vy - wind * (.4 + p.s)
      if (p.y > cv.height + 4 || p.x < -6) { if (p.once) { P.splice(i, 1); continue } fresh(p) } else if (p.y < -8) p.y = cv.height
      if (!p.once && i > 46 - deep * 32) continue
      c.globalAlpha = p.once ? 1 : 1 - deep * .5
      c.fillStyle = p.f; c.fillRect(p.x | 0, p.y | 0, p.big ? 2 : 1, Math.sin(t / 260 + p.w) > 0 && p.big ? 2 : 1)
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
