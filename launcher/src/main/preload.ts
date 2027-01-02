import { contextBridge, ipcRenderer } from 'electron'

contextBridge.exposeInMainWorld('crystal', {
  // 'win32' | 'darwin' | 'linux' — the title bar draws macOS traffic-light spacing instead of caption buttons.
  platform: process.platform,

  // Window controls
  minimize:  () => ipcRenderer.invoke('window:minimize'),
  maximize:  () => ipcRenderer.invoke('window:maximize'),
  close:     () => ipcRenderer.invoke('window:close'),
  openLogsWindow: () => ipcRenderer.invoke('window:openLogs'),

  // Settings
  getSetting: (key: string) => ipcRenderer.invoke('settings:get', key),
  getWallpaper: (known?: string) => ipcRenderer.invoke('theme:wallpaper', known),
  setSetting: (key: string, value: unknown) => ipcRenderer.invoke('settings:set', key, value),

  // Auth
  loginMicrosoft: () => ipcRenderer.invoke('auth:loginMicrosoft'),
  loginOffline:   (username: string) => ipcRenderer.invoke('auth:loginOffline', username),
  autoLogin:      () => ipcRenderer.invoke('auth:autoLogin'),
  getProfile:     () => ipcRenderer.invoke('auth:getProfile'),
  logout:         () => ipcRenderer.invoke('auth:logout'),
  getRank:        () => ipcRenderer.invoke('auth:getRank'),
  betaAccess:     () => ipcRenderer.invoke('beta:access'),
  betaLogin:      () => ipcRenderer.invoke('beta:login'),
  listAccounts:   () => ipcRenderer.invoke('auth:listAccounts'),
  switchAccount:  (uuid: string) => ipcRenderer.invoke('auth:switchAccount', uuid),
  removeAccount:  (uuid: string) => ipcRenderer.invoke('auth:removeAccount', uuid),

  // News (GitHub releases)
  listNews:     () => ipcRenderer.invoke('news:list'),
  openExternal: (url: string) => ipcRenderer.invoke('shell:openExternal', url),

  // Data folder
  getDataRoot:   () => ipcRenderer.invoke('dataRoot:get'),
  pickDataRoot:  () => ipcRenderer.invoke('dataRoot:pick'),
  resetDataRoot: () => ipcRenderer.invoke('dataRoot:reset'),

  // Autofix
  analyzeFailure: (instanceId: string, log: string) => ipcRenderer.invoke('autofix:analyze', instanceId, log),
  applyFix:       (instanceId: string, fix: unknown) => ipcRenderer.invoke('autofix:apply', instanceId, fix),
  previewFix:     (instanceId: string, fix: unknown) => ipcRenderer.invoke('autofix:preview', instanceId, fix),
  trustMod:       (instanceId: string, modFile: string) => ipcRenderer.invoke('autofix:trustMod', instanceId, modFile),
  uploadCrashLog: (instanceId: string, id?: string, error?: string) => ipcRenderer.invoke('autofix:uploadLog', instanceId, id, error),
  keepCrashLog:   (instanceId: string, id: string, error?: string) => ipcRenderer.invoke('autofix:keepCrashLog', instanceId, id, error),

  // Rank management (server-side gated to the owner rank, see ipc.ts)
  listRankGrants:  () => ipcRenderer.invoke('ranks:list'),
  grantRank:       (username: string, rank: string, durationMs?: number) => ipcRenderer.invoke('ranks:grant', username, rank, durationMs),
  revokeRankGrant: (username: string) => ipcRenderer.invoke('ranks:revoke', username),
  setRankMark:     (username: string, mark: 'tester' | 'early', on: boolean) => ipcRenderer.invoke('ranks:setMark', username, mark, on),
  getGifts:        () => ipcRenderer.invoke('cosmetics:gifts'),
  listGifts:       () => ipcRenderer.invoke('cosmetics:allGifts'),
  setGifts:        (username: string, items: string[]) => ipcRenderer.invoke('cosmetics:setGifts', username, items),
  refreshRemoteRanks: () => ipcRenderer.invoke('ranks:refreshRemote'),
  getVersionInfo:  () => ipcRenderer.invoke('app:versions'),

  // Discord Rich Presence
  isDiscordEnabled:   () => ipcRenderer.invoke('discord:isEnabled'),
  isDiscordConnected: () => ipcRenderer.invoke('discord:isConnected'),
  isDiscordConfigured: () => ipcRenderer.invoke('discord:isConfigured'),
  setDiscordEnabled:  (enabled: boolean) => ipcRenderer.invoke('discord:setEnabled', enabled),

  // Minecraft
  getVersions:      () => ipcRenderer.invoke('minecraft:getVersions'),
  getVersionOptions: () => ipcRenderer.invoke('minecraft:versionOptions'),
  launchGame:       (opts: object) => ipcRenderer.invoke('minecraft:launch', opts),
  listRunningGames: () => ipcRenderer.invoke('games:list'),
  closeGame:        (key: string) => ipcRenderer.invoke('games:close', key),
  showGame:         (key: string) => ipcRenderer.invoke('games:show', key),
  analyzePerformance: (instanceId: string) => ipcRenderer.invoke('perfDoctor:analyze', instanceId),
  saveCardImage:    (rect: object, name: string) => ipcRenderer.invoke('card:saveImage', rect, name),
  listWorlds:       (instanceId: string) => ipcRenderer.invoke('worlds:list', instanceId),
  checkModUpdates:  (instanceId: string) => ipcRenderer.invoke('modrinth:checkModUpdates', instanceId),
  updateMods:       (instanceId: string, updates: object[]) => ipcRenderer.invoke('modrinth:updateMods', instanceId, updates),
  backupWorld:      (instanceId: string, world: string) => ipcRenderer.invoke('worlds:backup', instanceId, world),
  restoreWorld:     (instanceId: string, world: string, stamp: string) => ipcRenderer.invoke('worlds:restore', instanceId, world, stamp),
  applyPerformanceFix: (instanceId: string, fix: object) => ipcRenderer.invoke('perfDoctor:fix', instanceId, fix),
  selectGameDir:    () => ipcRenderer.invoke('minecraft:selectDir'),
  getInstances:     () => ipcRenderer.invoke('instances:list'),
  getStats:         () => ipcRenderer.invoke('stats:get'),
  getStatsSummary:  () => ipcRenderer.invoke('stats:summary'),
  statsSessionsSince: (since: number) => ipcRenderer.invoke('stats:sessionsSince', since),
  importDetect:     () => ipcRenderer.invoke('import:detect'),
  getPanorama:      (versionId: string) => ipcRenderer.invoke('version:panorama', versionId),
  getItemPictures:  (names: string[]) => ipcRenderer.invoke('items:pictures', names),
  importPreview:    (source: string, profile: string, instanceId?: string) => ipcRenderer.invoke('import:preview', source, profile, instanceId),
  importApply:      (source: string, profile: string, instanceId: string) => ipcRenderer.invoke('import:apply', source, profile, instanceId),
  copyProfileCard:  (dataUrl: string) => ipcRenderer.invoke('profileCard:copy', dataUrl),
  saveProfileCard:  (dataUrl: string) => ipcRenderer.invoke('profileCard:save', dataUrl),
  listServers:      () => ipcRenderer.invoke('servers:list'),
  addServer:        (name: string, address: string) => ipcRenderer.invoke('servers:add', name, address),
  removeServer:     (id: string) => ipcRenderer.invoke('servers:remove', id),
  pingServer:       (address: string) => ipcRenderer.invoke('servers:ping', address),
  listScreenshots:  () => ipcRenderer.invoke('screenshots:list'),
  screenshotThumb:  (instanceId: string, fileName: string) => ipcRenderer.invoke('screenshots:thumb', instanceId, fileName),
  screenshotFull:   (instanceId: string, fileName: string) => ipcRenderer.invoke('screenshots:full', instanceId, fileName),
  copyScreenshot:   (instanceId: string, fileName: string) => ipcRenderer.invoke('screenshots:copy', instanceId, fileName),
  showScreenshot:   (instanceId: string, fileName: string) => ipcRenderer.invoke('screenshots:show', instanceId, fileName),
  removeScreenshot: (instanceId: string, fileName: string) => ipcRenderer.invoke('screenshots:remove', instanceId, fileName),
  createInstance:   (data: object) => ipcRenderer.invoke('instances:create', data),
  updateInstance:   (id: string, patch: object) => ipcRenderer.invoke('instances:update', id, patch),
  switchMode: (id: string, mode: string) => ipcRenderer.invoke('instances:switchMode', id, mode),
  bedrockInfo: () => ipcRenderer.invoke('bedrock:info'),
  bedrockAddFile: () => ipcRenderer.invoke('bedrock:addFile'),
  bedrockOpenFolder: () => ipcRenderer.invoke('bedrock:openFolder'),
  bedrockPacks: () => ipcRenderer.invoke('bedrock:packs'),
  bedrockRemovePack: (id: string) => ipcRenderer.invoke('bedrock:removePack', id),
  bedrockSearch: (site: string, query: string) => ipcRenderer.invoke('bedrock:search', site, query),
  bedrockInstall: (id: number) => ipcRenderer.invoke('bedrock:install', id),
  createInstanceShortcut: (id: string) => ipcRenderer.invoke('instances:createShortcut', id),
  duplicateInstance: (id: string) => ipcRenderer.invoke('instances:duplicate', id),
  shareInstance: (id: string) => ipcRenderer.invoke('share:create', id),
  lookAtShare: (code: string) => ipcRenderer.invoke('share:look', code),
  installShare: (code: string, name: string) => ipcRenderer.invoke('share:install', code, name),
  exportModpack: (id: string) => ipcRenderer.invoke('modrinth:exportModpack', id),
  importInstance:   (version: string) => ipcRenderer.invoke('instances:import', version),
  deleteInstance:   (id: string) => ipcRenderer.invoke('instances:delete', id),


  // Friends (local list)
  listFriends:  () => ipcRenderer.invoke('friends:list'),
  addFriend:    (username: string) => ipcRenderer.invoke('friends:add', username),
  removeFriend: (id: string) => ipcRenderer.invoke('friends:remove', id),
  friendsPresence: () => ipcRenderer.invoke('friends:presence'),
  // Friends and chat (Blossom server)
  socialSnapshot: () => ipcRenderer.invoke('social:snapshot'),
  socialSend: (message: Record<string, unknown>) => ipcRenderer.invoke('social:send', message),
  socialReconnect: () => ipcRenderer.invoke('social:reconnect'),
  profileOwn:   () => ipcRenderer.invoke('profile:own'),
  profileOf:    (name: string) => ipcRenderer.invoke('profile:of', name),
  profileCard:  (card: unknown) => ipcRenderer.invoke('profile:card', card),
  profileSave:  (profile: unknown) => ipcRenderer.invoke('profile:save', profile),
  profileDiscord: (on: boolean) => ipcRenderer.invoke('profile:discord', on),
  profileClear: (uuid: string) => ipcRenderer.invoke('profile:clear', uuid),
  profileOpen:  (kind: string, name: string) => ipcRenderer.invoke('profile:open', kind, name),

  // External clients
  listExternalClients:   () => ipcRenderer.invoke('externalClients:list'),
  addExternalClient:     () => ipcRenderer.invoke('externalClients:add'),
  removeExternalClient:  (id: string) => ipcRenderer.invoke('externalClients:remove', id),
  renameExternalClient:  (id: string, name: string) => ipcRenderer.invoke('externalClients:rename', id, name),
  launchExternalClient:  (id: string) => ipcRenderer.invoke('externalClients:launch', id),

  // Branding (rank-gated app icon picker)

  // Skin preview + cosmetics loadout
  fetchSkin:   (username: string) => ipcRenderer.invoke('skin:fetch', username),
  listSkins:    () => ipcRenderer.invoke('skins:list'),
  addSkinFiles: () => ipcRenderer.invoke('skins:addFiles'),
  saveSkin:     (name: string, dataUrl: string, slim: boolean) => ipcRenderer.invoke('skins:save', name, dataUrl, slim),
  updateSkin:   (id: string, change: unknown) => ipcRenderer.invoke('skins:update', id, change),
  removeSkin:   (id: string) => ipcRenderer.invoke('skins:remove', id),
  wearSkin:     (id: string) => ipcRenderer.invoke('skins:wear', id),
  getLoadout:  () => ipcRenderer.invoke('cosmetics:getLoadout'),
  setLoadout:  (loadout: unknown) => ipcRenderer.invoke('cosmetics:setLoadout', loadout),
  syncEquippedCape: (dataUrl: string | null, capeId?: string | null) => ipcRenderer.invoke('cosmetics:syncCape', dataUrl, capeId),
  syncCapeAnimation: (dataUrl: string, frames: number, fps: number, capeId?: string | null) => ipcRenderer.invoke('cosmetics:syncCapeAnimation', dataUrl, frames, fps, capeId),
  syncCapeId: (capeId: string | null) => ipcRenderer.invoke('cosmetics:syncCapeId', capeId),
  capeCacheStatus: (count: number) => ipcRenderer.invoke('cosmetics:capeCacheStatus', count),
  cacheCape: (id: string, dataUrl: string) => ipcRenderer.invoke('cosmetics:cacheCape', id, dataUrl),
  capeCacheDone: (version: string) => ipcRenderer.invoke('cosmetics:capeCacheDone', version),
  syncLoadout: (items: unknown) => ipcRenderer.invoke('cosmetics:syncLoadout', items),
  syncCatalog: (catalog: unknown) => ipcRenderer.invoke('cosmetics:syncCatalog', catalog),
  syncEmoteWheel: (emotes: string[]) => ipcRenderer.invoke('cosmetics:syncEmoteWheel', emotes),
  adoptGameSelection: () => ipcRenderer.invoke('cosmetics:adoptGameSelection'),

  // Community capes
  communityCapes:   () => ipcRenderer.invoke('community:capes'),
  communityPicture: (id: string) => ipcRenderer.invoke('community:picture', id),
  communityDesk:    () => ipcRenderer.invoke('community:desk'),
  communityWaitingPicture: (id: string) => ipcRenderer.invoke('community:waitingPicture', id),
  communitySubmit:  (name: string, dataUrl: string) => ipcRenderer.invoke('community:submit', name, dataUrl),
  communityDecide:  (id: string, yes: boolean, reason?: string) => ipcRenderer.invoke('community:decide', id, yes, reason),
  communityWithdraw: (id: string) => ipcRenderer.invoke('community:withdraw', id),

  // Cosmetics / capes
  listCustomCapes: () => ipcRenderer.invoke('capes:listCustom'),
  uploadCape:      () => ipcRenderer.invoke('capes:upload'),
  removeCape:      (id: string) => ipcRenderer.invoke('capes:remove', id),
  renameCape:      (id: string, name: string) => ipcRenderer.invoke('capes:rename', id, name),
  replaceCapeImage: (id: string, dataUrl: string) => ipcRenderer.invoke('capes:replaceImage', id, dataUrl),
  getCapeDataUrl:  (id: string) => ipcRenderer.invoke('capes:getDataUrl', id),
  getSelectedCape: () => ipcRenderer.invoke('capes:getSelected'),
  setSelectedCape: (id: string) => ipcRenderer.invoke('capes:setSelected', id),

  // Launcher's own logs
  readLauncherLog:  (category: string) => ipcRenderer.invoke('launcherLog:read', category),
  clearLauncherLog: (category?: string) => ipcRenderer.invoke('launcherLog:clear', category),
  openLogFolder:    () => ipcRenderer.invoke('launcherLog:openFolder'),
  setDebugMode:     (enabled: boolean) => ipcRenderer.invoke('launcherLog:setDebug', enabled),
  isDebugMode:      () => ipcRenderer.invoke('launcherLog:isDebug'),
  openTrashFolder: () => ipcRenderer.invoke('trash:open'),
  openInstanceLogFolder: (instanceId: string, kind: string) => ipcRenderer.invoke('logs:openFolder', instanceId, kind),

  // Logs / crashes
  listLogs:       (instanceId: string) => ipcRenderer.invoke('logs:list', instanceId),
  readLog:        (instanceId: string, fileName: string) => ipcRenderer.invoke('logs:read', instanceId, fileName),
  listCrashes:    (instanceId: string) => ipcRenderer.invoke('crashes:list', instanceId),
  readCrash:      (instanceId: string, fileName: string) => ipcRenderer.invoke('crashes:read', instanceId, fileName),


  // Updates
  checkUpdate:        () => ipcRenderer.invoke('update:check'),
  downloadAndRestart: () => ipcRenderer.invoke('update:downloadAndRestart'),
  installUpdate:  () => ipcRenderer.invoke('update:install'),

  // Instance content (mods / resourcepacks / shaderpacks)
  listContent:        (instanceId: string, type: string) => ipcRenderer.invoke('content:list', instanceId, type),
  getModMeta:         (instanceId: string) => ipcRenderer.invoke('content:modMeta', instanceId),
  installContentFile: (instanceId: string, type: string) => ipcRenderer.invoke('content:installFromDisk', instanceId, type),
  removeContent:      (instanceId: string, type: string, fileName: string) => ipcRenderer.invoke('content:remove', instanceId, type, fileName),
  toggleContent:      (instanceId: string, type: string, fileName: string) => ipcRenderer.invoke('content:toggle', instanceId, type, fileName),
  listModProfiles:    (instanceId: string) => ipcRenderer.invoke('modProfiles:list', instanceId),
  saveModProfile:     (instanceId: string, name: string) => ipcRenderer.invoke('modProfiles:save', instanceId, name),
  applyModProfile:    (instanceId: string, name: string) => ipcRenderer.invoke('modProfiles:apply', instanceId, name),
  deleteModProfile:   (instanceId: string, name: string) => ipcRenderer.invoke('modProfiles:delete', instanceId, name),
  openContentFolder:  (instanceId: string, type: string) => ipcRenderer.invoke('content:openFolder', instanceId, type),

  // Modrinth
  searchCurse:  (instanceId: string, query: string, version: string, loader: string, type: string, offset?: number) =>
    ipcRenderer.invoke('curse:search', instanceId, query, version, loader, type, offset),
  getCurseVersions: (id: string, version: string, loader: string, type: string) => ipcRenderer.invoke('curse:versions', id, version, loader, type),
  installFromCurse: (instanceId: string, id: string, version: string, loader: string, type: string, fileId?: string) =>
    ipcRenderer.invoke('curse:install', instanceId, id, version, loader, type, fileId),
  openCurse: (instanceId: string, type: string, query: string, project?: string) => ipcRenderer.invoke('curse:web', instanceId, type, query, project),
  takeCurse: (id: number) => ipcRenderer.invoke('curse:take', id),
  searchModrinth:  (query: string, gameVersion: string, loader: string, type: string, offset?: number) =>
    ipcRenderer.invoke('modrinth:search', query, gameVersion, loader, type, offset),
  getModVersions: (projectId: string, gameVersion: string, loader: string, type: string) =>
    ipcRenderer.invoke('modrinth:getVersions', projectId, gameVersion, loader, type),
  installFromModrinth: (instanceId: string, projectId: string, gameVersion: string, loader: string, type: string, versionId?: string) =>
    ipcRenderer.invoke('modrinth:install', instanceId, projectId, gameVersion, loader, type, versionId),
  identifyModFile: (instanceId: string, type: string, fileName: string) =>
    ipcRenderer.invoke('modrinth:identifyFile', instanceId, type, fileName),
  performancePackStatus: (instanceId: string) => ipcRenderer.invoke('perfpack:status', instanceId),
  installPerformancePack: (instanceId: string) => ipcRenderer.invoke('perfpack:install', instanceId),
  getSystemMemory: () => ipcRenderer.invoke('system:memory'),
  identifyModFolder: (instanceId: string, type: string) =>
    ipcRenderer.invoke('modrinth:identifyFolder', instanceId, type),
  switchModVersion: (instanceId: string, type: string, fileName: string, versionId: string) =>
    ipcRenderer.invoke('modrinth:switchVersion', instanceId, type, fileName, versionId),

  // Modpack presets (Create Instance)
  searchModpacks:  (query: string, gameVersion?: string) => ipcRenderer.invoke('modrinth:searchModpacks', query, gameVersion),
  getModpackVersions: (projectId: string, gameVersion: string) => ipcRenderer.invoke('modrinth:getModpackVersions', projectId, gameVersion),
  installModpack:  (instanceId: string, projectId: string, versionId?: string) => ipcRenderer.invoke('modrinth:installModpack', instanceId, projectId, versionId),
  pickAndInstallModpackFile: (data: object) => ipcRenderer.invoke('modrinth:pickAndInstallModpackFile', data),

  // Events from main
  // Returns an unsubscribe function. The previous `off(channel, cb)` could
  // never work: `on` registers a wrapper, not `cb`, so removeListener(cb)
  // matched nothing and every subscription leaked for the life of the window.
  on: (channel: string, cb: (...args: unknown[]) => void) => {
    const valid = [
      'launch:progress', 'launch:error', 'launch:started', 'launch:exit', 'launch:notice',
      'update:available', 'update:progress', 'update:error',
      'games:update',
      'app:quickLaunch',
      'social:event', 'cosmetics:gifts',
      'mode:progress', 'share:progress', 'bedrock:arrived', 'curse:arrived',
    ]
    if (!valid.includes(channel)) return () => {}
    const listener = (_e: unknown, ...args: unknown[]) => cb(...args)
    ipcRenderer.on(channel, listener)
    return () => ipcRenderer.removeListener(channel, listener)
  },
})
