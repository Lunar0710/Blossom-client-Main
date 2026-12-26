// The launcher on the website: stands in for the Electron side. Everything here is made up and
// lives only as long as the page is open; nothing is stored or sent.
{
  // The page around it keeps its own back button.
  history.pushState = history.replaceState
  const DAY = 86400000, now = Date.now(), MIN = 60000
  const ears = {}, emit = (name, ...a) => (ears[name] ?? []).forEach(f => f(...a))
  const wait = ms => new Promise(r => setTimeout(r, ms))
  const say = data => parent !== window && parent.postMessage({ blossom: data }, location.origin)

  let hintTimer
  const hint = text => {
    let e = document.getElementById('demo-hint')
    if (!e) {
      e = Object.assign(document.createElement('div'), { id: 'demo-hint' })
      e.setAttribute('role', 'status')
      e.style.cssText = 'position:fixed;left:50%;top:84px;z-index:99;translate:-50% 0;padding:12px 18px;border-radius:12px;background:#fbf3f8;color:#1c0411;font-weight:600;font-size:15px;transition:opacity .2s;pointer-events:none;max-width:90%;text-align:center'
      document.body.append(e)
    }
    e.textContent = text; e.style.opacity = 1
    clearTimeout(hintTimer); hintTimer = setTimeout(() => { e.style.opacity = 0 }, 3200)
  }

  // ---- own skins, painted here: Blossom in the black hoodie with the flower, the friends in their own colours ----
  const LOOKS = { Blossom: ['#ff7cc0', '#ff4fab', true], Mia: ['#d9843b', '#3fb8a8'], Kai: ['#34343c', '#3f7fe0'], Noor: ['#6b4530', '#ffc93f'], Efe: ['#ead592', '#5fbf6a'], Lina: ['#9450d6', '#ff9f43'] }
  const skins = {}, skinOf = name => skins[name] ??= (([hair, tint, flower]) => {
    const cv = Object.assign(document.createElement('canvas'), { width: 64, height: 64 }), c = cv.getContext('2d')
    const lit = (hex, k) => { const n = parseInt(hex.slice(1), 16); return 'rgb(' + [n >> 16, n >> 8 & 255, n & 255].map(v => Math.max(0, Math.min(255, Math.round(k < 0 ? v * (1 + k) : v + (255 - v) * k)))) + ')' }
    const dot = (f, x, y, w = 1, h = 1) => { c.fillStyle = f; c.fillRect(x, y, w, h) }
    // one side of a part: lighter at the top, darker at the bottom and towards the edges
    const side = (f, x, y, w, h, from = .07, to = -.16) => { for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) dot(lit(f, from + (to - from) * j / h - (i === 0 || i === w - 1 ? .05 : 0) + ((i * 7 + j * 5) % 9 === 0 ? .025 : 0)), x + i, y + j) }
    // a whole box: top, bottom, right, front, left, back
    const box = (f, x, y, w, h, d) => { side(f, x + d, y, w, d, .12, .04); side(f, x + d + w, y, w, d, -.2, -.24); side(f, x, y + d, d, h); side(f, x + d, y + d, w, h); side(f, x + d + w, y + d, d, h); side(f, x + 2 * d + w, y + d, w, h) }
    const draw = (rows, x, y, key) => rows.forEach((r, j) => [...r].forEach((k, i) => key[k] && dot(key[k], x + i, y + j)))
    const face = '#f7d3bd', cloth = '#1d1b21', leg = '#26242b', dark = lit(hair, -.3), soft = lit(hair, .22)
    // head: hair all around, the face with a fringe swept to one side
    box(hair, 0, 0, 8, 8, 8); side(face, 8, 8, 8, 8, .04, -.05); side(face, 16, 0, 8, 8, -.1, -.14); dot(lit(face, -.06), 0 + 5, 12, 3, 3); dot(lit(face, -.06), 16, 12, 3, 3)
    draw(['hhshhhsh', 'hsshhshh', 'hsh.hhhd', 'hd....dd', 'd.......', 'd......d', '........', '........'], 8, 8, { h: hair, s: soft, d: dark })
    draw(['WE..EW', 'We..eW'], 9, 12, { W: '#fff', E: lit(tint, -.62), e: lit(tint, -.12) }); dot('#ffb9cf', 9, 14); dot('#ffb9cf', 14, 14); dot('#dd8a90', 11, 14, 2, 1)
    // second layer: longer strands at the sides and the back, and the flower in the hair
    for (const x of [32, 48]) draw(['hhshhshh', 'hshhhshh', 'hhhshhhh', 'dhhhhsh.', 'hhsh.hh.', 'hdh..hh.', 'h.h...h.', 'd.......'].map(r => x === 32 ? r : [...r].reverse().join('')), x, 8, { h: hair, s: soft, d: dark })
    draw(['hshhhhsh', 'hhhshhhh', 'hshhhshh', 'hhhshhhh', 'dhshhhsd', 'hhhhshhh', 'hdh.hhdh', 'd.h..h.d'], 56, 8, { h: hair, s: soft, d: dark }); draw(['hh.', 'h..', 'd..', 'h..', 'd..'], 40, 8, { h: hair, d: dark }); draw(['.hh', '..h', '..d', '..h', '..d'], 45, 8, { h: hair, d: dark })
    if (flower) draw(['.p.', 'pyp', '.p.'], 44, 8, { p: '#ffe3f1', y: '#ffc84a' })
    // hoodie: strings, the mark on the chest, a pocket, stripes at hem and cuffs
    box(cloth, 16, 16, 8, 12, 4); dot(face, 22, 16, 4, 4); draw(['cc.ff.cc', 'cs.ff.sc'], 20, 20, { c: lit(cloth, .1), s: tint, f: face }); dot('#fff', 21, 22); dot('#fff', 26, 22)
    draw(['..pp..', 'p.pp.p', 'ppwwpp', '.pwwp.', '.p..p.'], 21, 23, { p: tint, w: '#fff' })
    draw(['kkkkkk', 'k....k'], 21, 29, { k: lit(cloth, -.45) }); dot(lit(cloth, .12), 22, 30, 4, 1); for (const x of [16, 20, 28, 32]) dot(tint, x, 31, x === 20 || x === 32 ? 8 : 4, 1)
    draw(['...pp...', '.p.pp.p.', '.ppwwpp.', '..pwwp..', '..p..p..'], 32, 22, { p: tint, w: '#fff' })
    for (const [x, y] of [[40, 16], [32, 48]]) { box(cloth, x, y, 4, 12, 4); dot(tint, x, y + 9, 16, 1); dot('#fff', x, y + 11, 16, 1); dot(tint, x, y + 12, 16, 1); side(face, x, y + 14, 16, 2, 0, -.08); side(face, x + 8, y, 4, 4, -.08, -.1) }
    for (const [x, y] of [[0, 16], [16, 48]]) { box(leg, x, y, 4, 12, 4); dot(lit(leg, -.3), x + 4, y + 8, 4, 1); side('#f6f2f6', x, y + 12, 16, 3, 0, -.12); dot(tint, x, y + 13, 16, 1); dot('#fff', x, y + 15, 16, 1); dot(lit(tint, -.2), x + 8, y, 4, 4) }
    return cv.toDataURL()
  })(LOOKS[name] ?? ['#7a5236', '#ff4fab'])

  // ---- pictures for the instances: our own symbols, in the launcher they come from the player's Minecraft ----
  const SYMBOLS = {
    diamond_sword: '<path d="M46 6h12v12L30 46l-12-12z" fill="#eafcff"/><path d="M58 6v12L30 46l-6-6z" fill="#8fe3ee"/><path d="M12 30l22 22-5 5L7 35z" fill="#2f8f9c"/><path d="M16 42l6 6-10 12-8-8z" fill="#7a4a26"/>',
    diamond_pickaxe: '<path d="M36 22l6 6L14 58l-8-8z" fill="#8a5a30"/><path d="M14 10c16-6 32 0 38 6s10 20 4 34C54 38 48 30 41 23S26 12 14 10z" fill="#7fe0ea"/><path d="M14 10c16-6 32 0 38 6l-4 4C40 13 28 9 14 10z" fill="#eafcff"/>',
    golden_apple: '<path d="M32 20c8-6 24-3 24 14S42 60 32 56C22 60 8 51 8 34s16-20 24-14z" fill="#ffc83a"/><path d="M14 32c0-7 5-11 10-11" stroke="#fff3c0" stroke-width="5" stroke-linecap="round" fill="none"/><path d="M32 21c0-7 3-12 9-15" stroke="#7a4a26" stroke-width="5" stroke-linecap="round" fill="none"/>',
    ender_pearl: '<circle cx="32" cy="32" r="24" fill="#0f5e57"/><path d="M32 8a24 24 0 0 1 0 48c10-10 10-38 0-48z" fill="#0a3f3c"/><circle cx="25" cy="24" r="8" fill="#7ff0d8"/>',
    amethyst_shard: '<path d="M30 4l14 20-8 34H24L16 26z" fill="#a36bf2"/><path d="M30 4l2 26-8 28L16 26z" fill="#d9bcff"/><path d="M48 30l8 10-8 18h-9z" fill="#7a3fd0"/>',
    cake: '<path d="M6 30h52v22a4 4 0 0 1-4 4H10a4 4 0 0 1-4-4z" fill="#c9793e"/><path d="M6 26c0-6 4-8 8-8h36c4 0 8 2 8 8v10c-5 6-9 0-13 0s-8 6-13 0-9 4-13 0-9 2-13-2z" fill="#fff"/><circle cx="20" cy="24" r="4" fill="#ff3d6e"/><circle cx="34" cy="22" r="4" fill="#ff3d6e"/><circle cx="47" cy="25" r="4" fill="#ff3d6e"/>',
    nether_star: '<path d="M32 2l7 23 23 7-23 7-7 23-7-23-23-7 23-7z" fill="#fff"/><path d="M32 18l4 10 10 4-10 4-4 10-4-10-10-4 10-4z" fill="#ffe9a0"/>',
    slime_ball: '<path d="M32 8c16 0 24 12 24 26S46 58 32 58 8 48 8 34 16 8 32 8z" fill="#6fd06a"/><path d="M18 26c2-6 7-9 12-9" stroke="#d6ffd0" stroke-width="6" stroke-linecap="round" fill="none"/>',
  }
  const pictures = Object.fromEntries(Object.entries(SYMBOLS).map(([k, v]) => ['item/' + k, 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">' + v + '</svg>')]))

  // ---- instances and what is in them ----
  const inst = (id, name, version, days, o = {}) => ({ id, name, version, loader: 'fabric', gameDir: 'blossom/' + id, createdAt: now - days * DAY, useCrystalClient: true, lite: false, ...o })
  let instances = [inst('pvp', 'PvP', '1.21.11', 40, { icon: 'pic:diamond-sword:0' }), inst('smp', 'Survival mit Freunden', '1.21.11', 120, { icon: 'pic:cake:7' }), inst('bauen', 'Bauwelt', '26.2', 9, { icon: 'pic:diamond-pickaxe:8' }), inst('alt', 'Alt und schnell', '1.21.4', 200, { lite: true, icon: 'pic:slime-ball:9' })]
  const find = id => instances.find(i => i.id === id)
  const MODS = { sodium: ['Sodium', 'CaffeineMC'], lithium: ['Lithium', 'CaffeineMC'], iris: ['Iris', 'Iris-Team'], ferritecore: ['FerriteCore', 'malte0811'], entityculling: ['Entity Culling', 'tr7zw'], immediatelyfast: ['ImmediatelyFast', 'RK_01'], 'fabric-api': ['Fabric API', 'FabricMC'], modernfix: ['ModernFix', 'embeddedt'] }
  const file = (n, i, on = true) => ({ fileName: n, sizeBytes: 180000 + i * 217431 % 2600000, enabled: on, installedAt: now - (i + 2) * DAY })
  const content = {}
  const filesOf = (id, type) => content[id + type] ??= type === 'mod' ? Object.keys(MODS).map((m, i) => file(m + '.jar', i)) : type === 'shader' ? [file('Beispiel-Shader.zip', 3)] : [file('Rosa Schwerter.zip', 1), file('Kleines Feuer.zip', 2, false)]
  const HITS = [['Sodium', 'Zeichnet die Welt schneller, mehr FPS.'], ['Iris', 'Shader, die mit Sodium zusammen laufen.'], ['Mod Menu', 'Liste deiner Mods im Spiel.'], ['Lithium', 'Macht die Spiellogik schneller.'], ['Simple Voice Chat', 'Sprechen mit Spielern in der Nähe.'], ['AppleSkin', 'Zeigt, wie viel Essen auffüllt.'], ['Zoomify', 'Zoom mit vielen Einstellungen.'], ['Litematica', 'Baupläne in der Welt anzeigen.']]

  // ---- playtime ----
  const HOURS = [1.2, 0, 2.1, .6, 3.4, 4.1, 0, .8, 1.5, 2.2, 0, 1.1, 2.9, 3.8, .4, 1.9, 0, 0, 2.4, 1.3, 4.6, 3.1, .9, 1.7, 0, 2.6, 1.4, 2.2, 3.3, 1.6]
  const sessions = HOURS.flatMap((h, i) => h ? [{ start: now - (29 - i) * DAY - h * 3600000, end: now - (29 - i) * DAY, version: i % 5 === 2 ? '26.2' : '1.21.11', instanceId: i % 5 === 2 ? 'bauen' : i % 3 ? 'pvp' : 'smp', instanceName: i % 5 === 2 ? 'Bauwelt' : i % 3 ? 'PvP' : 'Survival mit Freunden', crystal: true, servers: i % 5 === 2 ? {} : { [i % 3 ? 'pvp.beispiel.de' : 'smp.beispiel.de']: h * 3600000 } }] : [])
  const sum = key => Object.entries(sessions.reduce((o, s) => { const k = s[key]; o[k] = (o[k] ?? 0) + s.end - s.start; return o }, {})).map(([name, ms]) => ({ name, ms })).sort((a, b) => b.ms - a.ms)
  const summary = {
    playtimeMs: sessions.reduce((a, s) => a + s.end - s.start, 0), sessions: sessions.length, longestSessionMs: 4.6 * 3600000, streakDays: 5, trackedSince: sessions[0].start,
    days: HOURS.map((h, i) => ({ date: new Date(now - (29 - i) * DAY).toLocaleDateString('sv-SE'), ms: h * 3600000 })),
    byVersion: sum('version'), byInstance: sum('instanceName'), byServer: [{ name: 'pvp.beispiel.de', ms: 26 * 3600000 }, { name: 'smp.beispiel.de', ms: 15 * 3600000 }],
    perf: sessions.slice(-12).map((s, i) => ({ start: s.start, instanceName: s.instanceName, version: s.version, perf: { avgFps: 238 + i * 7 % 40, lowFps: 141 + i * 5 % 30, ramAvgMb: 2300 + i * 40 % 300 } })),
  }

  // ---- friends ----
  const me = { uuid: '0', name: 'Blossom' }
  const social = { state: 'online', me, incoming: [{ uuid: '5', name: 'Lina' }], outgoing: [], unread: { 2: 1 }, friends: [{ uuid: '1', name: 'Mia', status: 'game' }, { uuid: '2', name: 'Kai', status: 'launcher' }, { uuid: '3', name: 'Noor', status: 'launcher' }, { uuid: '4', name: 'Efe', status: 'offline' }] }
  let msg = 0
  const line = (from, to, text, ago = 0) => ({ id: ++msg, from, to, text, at: Date.now() - ago * MIN })
  const chats = { 1: [line('1', '0', 'bin schon auf dem server', 12), line('0', '1', 'komme gleich', 11)], 2: [line('2', '0', 'eine Runde?', 4)] }
  const friends = () => emit('social:event', { t: 'friends', ...structuredClone({ friends: social.friends, incoming: social.incoming, outgoing: social.outgoing, unread: social.unread }) })
  const ANSWERS = ['klar, bin dabei', 'lad mich ein', 'warte kurz, wechsel noch das Cape', 'gg']
  const send = async m => {
    const who = m.with ?? m.to ?? m.uuid
    if (m.t === 'chat-history') { await wait(60); emit('social:event', { t: 'chat-history', with: who, messages: [...(chats[who] ?? [])] }) }
    else if (m.t === 'chat-read') { delete social.unread[who]; emit('social:event', { t: 'unread', unread: { ...social.unread } }) }
    else if (m.t === 'chat-send') {
      const say1 = l => { (chats[who] ??= []).push(l); emit('social:event', { t: 'chat', message: l }) }
      say1(line('0', who, m.text))
      if (social.friends.find(f => f.uuid === who)?.status !== 'offline') { await wait(1300); say1(line(who, '0', ANSWERS[msg % ANSWERS.length])) }
    } else if (m.t === 'friend-accept') { const p = social.incoming.find(x => x.uuid === who); social.incoming = social.incoming.filter(x => x !== p); if (p) social.friends.push({ ...p, status: 'launcher' }); friends(); emit('social:event', { t: 'friend-accepted', by: p }) }
    else if (m.t === 'friend-decline') { social.incoming = social.incoming.filter(x => x.uuid !== who); social.outgoing = social.outgoing.filter(x => x.uuid !== who); friends() }
    else if (m.t === 'friend-remove') { social.friends = social.friends.filter(x => x.uuid !== who); friends() }
    else if (m.t === 'friend-add') { social.outgoing.push({ uuid: 'x' + ++msg, name: m.name }); friends() }
    else if (m.t === 'invite') emit('social:event', { t: 'invite-sent', server: 'pvp.beispiel.de' })
  }

  // ---- starting ----
  let running = [], starting = false, shared = null
  const launch = async o => {
    if (starting) return
    starting = true
    for (const [step, percent, ms] of [['Dateien prüfen', 8, 350], ['Fabric', 24, 350], ['Mods', 46, 450], ['Blossom Client', 71, 450], ['Starten', 92, 400]]) { emit('launch:progress', { step, percent }); await wait(ms) }
    emit('launch:started'); starting = false
    const i = find(o.instanceId)
    running = [...running, { instanceId: i.id, instanceName: i.name, version: i.version, username: me.name, accountUuid: me.uuid, pid: 0, startedAt: Date.now(), maxRamMb: 4096, usage: { windowOpen: true, ramMb: 2350, cpuPercent: 21 } }]
    emit('games:update', running)
    hint('Hier würde jetzt Minecraft aufgehen. Zum Spielen brauchst du den richtigen Launcher.')
  }

  const settings = { theme: 'blossom', themeBlossomMoved: true, lastSeenVersion: DEMO_VERSION, lastInstance: 'pvp', maxRam: 4096 }
  let loadout = { cape: 'builtin:art-2', pet: 'md-pet-fox' }, servers = [['1', 'Freunde-Server', 'smp.beispiel.de'], ['2', 'PvP-Training', 'pvp.beispiel.de'], ['3', 'Bauprojekt', 'bau.beispiel.de']].map(([id, name, address]) => ({ id, name, address }))
  let gallery = ['Blossom', 'Mia', 'Kai'].map(name => ({ id: 'skin' + name, name, slim: false, dataUrl: skinOf(name) }))
  const PING = { 'smp.beispiel.de': ['Willkommen zurück', 7, 20, 18], 'pvp.beispiel.de': ['Crystal, Sword und Mace', 143, 500, 24], 'bau.beispiel.de': ['Wir bauen eine Stadt', 3, 50, 31] }
  const api = {
    platform: 'win32',
    on: (name, f) => { (ears[name] ??= []).push(f); return () => { ears[name] = ears[name].filter(x => x !== f) } },
    minimize: () => say('close'), close: () => say('close'), maximize: () => say('big'),
    openExternal: url => { if (/^https:/.test(url)) window.open(url, '_blank', 'noopener') },
    getSetting: k => settings[k], setSetting: (k, v) => { settings[k] = v },
    getItemPictures: () => pictures,
    getInstances: () => instances.map(i => ({ ...i })),
    createInstance: o => { const i = inst('neu' + ++msg, o.name, o.version, 0, { ...o, gameDir: '' }); content[i.id + 'mod'] = o.useCrystalClient ? undefined : []; instances = [i, ...instances]; return i },
    shareInstance: async id => { await wait(500); shared = find(id); return { ok: true, code: 'BLUM2345', days: 30, count: filesOf(id, 'mod').length + filesOf(id, 'resourcepack').length, leftOut: [] } },
    lookAtShare: async code => { await wait(400); const i = shared ?? instances[0]; return code === 'BLUM2345' ? { ok: true, share: { name: i.name, version: i.version, loader: 'fabric', blossom: true, icon: i.icon ?? null, files: [...filesOf(i.id, 'mod').map(f => ({ path: 'mods/' + f.fileName })), ...filesOf(i.id, 'resourcepack').map(f => ({ path: 'resourcepacks/' + f.fileName }))] } } : { ok: false, message: 'In der Vorschau geht nur der Code BLUM-2345.' } },
    installShare: async (code, name) => { for (let done = 1; done <= 10; done++) { emit('share:progress', { done, total: 10 }); await wait(150) } const i = inst('neu' + ++msg, name, '1.21.11', 0, { useCrystalClient: true, loader: 'fabric', gameDir: '' }); instances = [i, ...instances]; return { ok: true, instance: i, missing: [] } },
    switchMode: async (id, mode) => {
      const mods = ['Sodium', 'Lithium', 'FerriteCore', 'EntityCulling', 'ImmediatelyFast', 'ModernFix', 'ScalableLux']
      const steps = ['Spieldateien prüfen', ...(mode === 'lite' ? mods : []), mode === 'lite' ? 'Grafik auf FPS stellen' : 'Deine Grafik zurückholen']
      for (const [i, step] of steps.entries()) { emit('mode:progress', { step, percent: Math.round(100 * i / steps.length) }); await wait(420) }
      emit('mode:progress', { step: 'Fertig', percent: 100 })
      Object.assign(find(id), { useCrystalClient: mode !== 'vanilla', lite: mode === 'lite' })
      return { ok: true, message: '' }
    },
    updateInstance: (id, o) => { Object.assign(find(id), o); return find(id) },
    duplicateInstance: id => { const i = { ...find(id), id: 'kopie' + ++msg, name: find(id).name + ' (Kopie)', createdAt: Date.now() }; instances = [i, ...instances]; return i },
    deleteInstance: id => { instances = instances.filter(i => i.id !== id); return true },
    getVersionOptions: () => ['26.2', '26.1', '1.21.11', '1.21.10', '1.21.8', '1.21.5', '1.21.4', '1.20.1', '1.8.9'].map(id => ({ id, fabric: id !== '1.8.9', crystal: !['1.20.1', '1.8.9'].includes(id) })),
    getProfile: () => ({ username: me.name, uuid: me.uuid }), listAccounts: () => [{ username: me.name, uuid: me.uuid }],
    getRank: () => 'crystal_plus', getSystemMemory: () => ({ suggestedMb: 4096, totalMb: 16384 }),
    getVersionInfo: () => ({ current: DEMO_VERSION, version: DEMO_VERSION }), checkUpdate: () => ({ available: false }),
    getInstallTarget: id => ({ instanceId: id, instanceName: find(id).name, minecraftVersion: find(id).version, loader: 'fabric', fabricLoaderVersion: '0.17.3', fabricAvailable: true, modsDir: 'mods', modsDirWritable: true, installed: [] }),
    getDataRoot: () => ({ current: 'C:\\Blossom', default: 'C:\\Blossom' }),
    getLoadout: () => loadout, setLoadout: l => { loadout = l }, capeCacheStatus: () => ({ version: '1', current: '1' }),
    // the skin gallery: Blossom and two friends' skins to begin with
    listSkins: () => gallery.map(g => ({ ...g })),
    saveSkin: (name, dataUrl, slim) => { gallery.unshift({ id: 's' + ++msg, name, dataUrl, slim }); return { ok: true } },
    updateSkin: (id, o) => { Object.assign(gallery.find(g => g.id === id) ?? {}, o); return { ok: true } },
    removeSkin: id => { gallery = gallery.filter(g => g.id !== id); return { ok: true } },
    fetchSkin: name => ({ success: true, slim: false, dataUrl: skinOf(name) }),
    getStatsSummary: () => summary, statsSessionsSince: since => sessions.filter(s => s.start >= since),
    listServers: () => [...servers], addServer: (name, address) => { servers.push({ id: 's' + ++msg, name, address }); return servers.at(-1) }, removeServer: id => { servers = servers.filter(s => s.id !== id) },
    pingServer: async a => { await wait(200 + a.length * 20); const p = PING[a]; return p ? { online: true, motd: p[0], playersOnline: p[1], playersMax: p[2], pingMs: p[3], version: '1.21.11' } : { online: false } },
    listContent: (id, type) => filesOf(id, type).map(f => ({ ...f })),
    toggleContent: (id, type, n) => { const f = filesOf(id, type).find(x => x.fileName === n); f.enabled = !f.enabled },
    removeContent: (id, type, n) => { content[id + type] = filesOf(id, type).filter(x => x.fileName !== n) },
    getModMeta: () => Object.fromEntries(Object.entries(MODS).map(([k, [name, by]]) => [k + '.jar', { name, authors: [by] }])),
    listModProfiles: () => ({ active: null, profiles: [] }),
    searchModrinth: (q, _v, _l, type) => { const h = type === 'mod' ? HITS.filter(x => x.join(' ').toLowerCase().includes((q ?? '').toLowerCase())) : []; return { totalHits: h.length, hits: h.map(([title, description]) => ({ project_id: title, title, description, icon_url: '', downloads: 1e6 })) } },
    getModVersions: () => [{ id: 'neu', version_number: 'Neueste', name: 'Neueste', game_versions: ['1.21.11'] }],
    installFromModrinth: async (id, project, _v, _l, type) => { await wait(500); const n = project.toLowerCase().replace(/ /g, '-') + '.jar', l = filesOf(id, type); if (!l.some(f => f.fileName === n)) l.unshift(file(n, 0)); return { success: true, fileName: n } },
    listNews: () => ({ ok: true, items: [{ id: '3', title: 'Blossom 2.0', tag: 'v2.0.0', body: 'Neuer Name, neuer Look in Schwarz und Pink und ein neuer Launcher.', publishedAt: new Date(now - DAY).toISOString(), url: '' }, { id: '2', title: 'Nexora 1.7: Zusammen', tag: 'v1.7.1', body: 'Freunde einladen und gemeinsam auf einen Server starten.', publishedAt: '2026-09-28T10:00:00Z', url: '' }] }),
    socialSnapshot: () => structuredClone(social), socialSend: send,
    listRunningGames: () => running, closeGame: id => { running = running.filter(g => g.instanceId !== id); emit('games:update', running) },
    launchGame: launch,
  }
  const REAL = /^(addSkinFiles|wearSkin|pick|open|upload|install|login|switchAccount|removeAccount|export|import(?!Detect)|save|copy|create|download|publish|analyzePerf|tryWith|addExternal|backup|updateMods)/
  window.crystal = new Proxy(api, { get: (t, k) => typeof k !== 'string' || k === 'platform' || k === 'on' ? t[k]
    : async (...a) => { if (Object.hasOwn(t, k)) return t[k](...a); if (REAL.test(k)) hint('Das geht nur im richtigen Launcher.'); return /^(list|search)/.test(k) ? [] : null } })
  addEventListener('load', () => say('ready'))
}
