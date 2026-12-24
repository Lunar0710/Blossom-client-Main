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

  // ---- own skin, painted here ----
  const LOOKS = { Mia: [['#d9843b', '#e2924a', '#c97630'], '#3fb8a8'], Kai: [['#26262b', '#2e2e34', '#1f1f24'], '#3f7fe0'], Noor: [['#5a3a26', '#66432d', '#4f3220'], '#ffc93f'], Efe: [['#e8d28a', '#efdb9a', '#dcc479'], '#5fbf6a'], Lina: [['#8a3fd0', '#9a50dd', '#7a34bd'], '#ff9f43'] }
  const skins = {}, skinOf = name => skins[name] ??= (([hair, pink]) => {
    const cv = Object.assign(document.createElement('canvas'), { width: 64, height: 64 }), c = cv.getContext('2d')
    const r = (f, x, y, w, h) => { c.fillStyle = f; c.fillRect(x, y, w, h) }
    let s = 11; const rnd = () => (s = (s * 16807) % 2147483647) / 2147483647
    const cloth = (x, y, w, h, tones) => { for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) r(tones[rnd() * tones.length | 0], x + i, y + j, 1, 1) }
    const face = ['#f1c6a8', '#eec0a1'], hood = ['#26182a', '#2b1b2f', '#30203a'], leg = ['#1a1420', '#1e1725'], pale = '#ffb3da'
    cloth(0, 0, 32, 16, hair); cloth(8, 8, 8, 8, face); cloth(8, 8, 8, 2, hair); r(hair[0], 8, 10, 1, 3); r(hair[1], 15, 10, 1, 2); r(hair[2], 11, 10, 2, 1); cloth(16, 0, 8, 8, face)
    r('#fff', 9, 12, 1, 1); r('#fff', 14, 12, 1, 1); r('#a02a6c', 10, 12, 1, 1); r('#a02a6c', 13, 12, 1, 1); r('#d99c80', 11, 14, 2, 1); r('#ff9fc4', 9, 13, 1, 1); r('#ff9fc4', 14, 13, 1, 1)
    r(pink, 24, 12, 8, 1); r(pink, 0, 12, 8, 1)
    cloth(16, 16, 24, 16, hood); r(pink, 20, 26, 8, 1); r(pale, 23, 20, 2, 3); r(pink, 22, 21, 4, 1); r(pale, 23, 21, 2, 1); r('#1a1020', 20, 31, 8, 1); r(pink, 33, 22, 6, 1); r(pink, 35, 20, 2, 5)
    for (const [x, y] of [[40, 16], [32, 48]]) { cloth(x, y, 16, 16, hood); r(pink, x, y + 9, 16, 1); cloth(x, y + 13, 16, 3, face); cloth(x + 8, y, 4, 4, face) }
    for (const [x, y] of [[0, 16], [16, 48]]) { cloth(x, y, 16, 16, leg); r('#fbf3f8', x, y + 13, 16, 3); r(pink, x, y + 13, 16, 1); r('#fbf3f8', x + 8, y, 4, 4) }
    return cv.toDataURL()
  })(LOOKS[name] ?? [['#2b1526', '#341a2e', '#3d2036'], '#ff4fab'])

  // ---- instances and what is in them ----
  const inst = (id, name, version, days, o = {}) => ({ id, name, version, loader: 'fabric', gameDir: 'blossom/' + id, createdAt: now - days * DAY, useCrystalClient: true, lite: false, ...o })
  let instances = [inst('pvp', 'PvP', '1.21.11', 40), inst('smp', 'Survival mit Freunden', '1.21.11', 120), inst('bauen', 'Bauwelt', '26.2', 9), inst('alt', 'Crystal 1.21.4', '1.21.4', 200, { lite: true })]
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
  const me = { uuid: '0', name: 'Spieler' }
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
  let running = [], starting = false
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
  let loadout = { cape: 'builtin:art-2', wings: 'md-butterfly-wings', pet: 'md-pet-fox' }, servers = [['1', 'Freunde-Server', 'smp.beispiel.de'], ['2', 'PvP-Training', 'pvp.beispiel.de'], ['3', 'Bauprojekt', 'bau.beispiel.de']].map(([id, name, address]) => ({ id, name, address }))
  const PING = { 'smp.beispiel.de': ['Willkommen zurück', 7, 20, 18], 'pvp.beispiel.de': ['Crystal, Sword und Mace', 143, 500, 24], 'bau.beispiel.de': ['Wir bauen eine Stadt', 3, 50, 31] }
  const api = {
    platform: 'win32',
    on: (name, f) => { (ears[name] ??= []).push(f); return () => { ears[name] = ears[name].filter(x => x !== f) } },
    minimize: () => say('close'), close: () => say('close'), maximize: () => say('big'),
    openExternal: url => { if (/^https:/.test(url)) window.open(url, '_blank', 'noopener') },
    getSetting: k => settings[k], setSetting: (k, v) => { settings[k] = v },
    getInstances: () => instances.map(i => ({ ...i })),
    createInstance: o => { const i = inst('neu' + ++msg, o.name, o.version, 0, { ...o, gameDir: '' }); content[i.id + 'mod'] = o.useCrystalClient ? undefined : []; instances = [i, ...instances]; return i },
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
  const REAL = /^(pick|open|upload|install|login|switchAccount|removeAccount|export|import(?!Detect)|save|copy|create|download|publish|analyzePerf|tryWith|addExternal|backup|updateMods)/
  window.crystal = new Proxy(api, { get: (t, k) => typeof k !== 'string' || k === 'platform' || k === 'on' ? t[k]
    : async (...a) => { if (Object.hasOwn(t, k)) return t[k](...a); if (REAL.test(k)) hint('Das geht nur im richtigen Launcher.'); return /^(list|search)/.test(k) ? [] : null } })
  addEventListener('load', () => say('ready'))
}
