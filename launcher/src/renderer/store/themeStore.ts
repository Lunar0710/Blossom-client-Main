import { create } from 'zustand'
import { DEFAULT_THEME, themes } from '../theme/themes'
import { themeFrom } from '../theme/wallpaperColors'

export interface WallpaperInfo { key: string; source: 'engine' | 'windows'; title: string; image: string }

interface ThemeStore {
  theme: string
  setTheme: (id: string) => void
  /** The desktop picture the wallpaper theme took its colours from. */
  wallpaper: WallpaperInfo | null
}

function applyTheme(id: string) {
  document.documentElement.setAttribute('data-theme', id)
  if (id !== 'custom' && id !== 'wallpaper') clearLegacyCustomColors()
  drawCursor()
}

/** The colours of the custom theme, as hex, by CSS token (--c-<key>). */
export const CUSTOM_KEYS = ['bg', 'panel', 'card', 'border', 'accent', 'accent-2', 'text', 'muted'] as const
export type CustomColors = Record<(typeof CUSTOM_KEYS)[number], string>
export const CUSTOM_DEFAULT: CustomColors = {
  bg: '#0c0c0e', panel: '#151518', card: '#1e1e22', border: '#2a2a2f',
  accent: '#ff4fab', 'accent-2': '#ff93cc', text: '#f4f3f5', muted: '#a3a1a8',
}

function triplet(hex: string): string {
  const m = /^#?([0-9a-f]{6})$/i.exec(hex.trim())
  const n = m ? parseInt(m[1], 16) : 0
  return `${(n >> 16) & 255} ${(n >> 8) & 255} ${n & 255}`
}

/** Writes the custom colours onto the page; text on the accent turns dark on a light accent. */
export function applyCustomColors(colors: CustomColors) {
  const root = document.documentElement.style
  for (const key of CUSTOM_KEYS) root.setProperty(`--c-${key}`, triplet(colors[key] ?? CUSTOM_DEFAULT[key]))
  const [r, g, b] = triplet(colors.accent).split(' ').map(Number)
  const light = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255 > 0.6
  root.setProperty('--c-on-accent', light ? '12 12 13' : '255 255 255')
  drawCursor()
}

export async function loadCustomColors(): Promise<CustomColors> {
  const saved = (await api?.getSetting('customTheme')) as Partial<CustomColors> | undefined
  return { ...CUSTOM_DEFAULT, ...(saved || {}) }
}

/**
 * The Custom theme was removed in favour of the hand-designed ones. Anyone
 * still on it (or on a theme that no longer exists) is moved to the default
 * rather than left staring at an unstyled window, since a data-theme with no
 * matching CSS block leaves every colour token undefined.
 */
function resolveTheme(saved: string | undefined): string {
  if (!saved) return DEFAULT_THEME
  return themes.some(t => t.id === saved) ? saved : DEFAULT_THEME
}

/** Clears the inline overrides the old Custom theme wrote onto :root. */
function clearLegacyCustomColors() {
  const root = document.documentElement.style
  for (const prop of ['--c-bg', '--c-panel', '--c-card', '--c-border', '--c-accent', '--c-accent-2', '--c-text', '--c-muted', '--c-on-accent']) {
    root.removeProperty(prop)
  }
}

const api = (window as any).crystal

export const useThemeStore = create<ThemeStore>(set => ({
  theme: DEFAULT_THEME,
  wallpaper: null,
  setTheme(id) {
    applyTheme(id)
    if (id === 'custom') loadCustomColors().then(applyCustomColors)
    set({ theme: id })
    api?.setSetting('theme', id)
    if (id === 'wallpaper') startWallpaper()
  },
}))

/** The picture's colours, from a small copy of it: a few thousand pixels are plenty. */
async function colorsOf(image: string): Promise<CustomColors> {
  const img = new Image()
  img.src = image
  await img.decode()
  const canvas = document.createElement('canvas')
  canvas.width = canvas.height = 72
  const ctx = canvas.getContext('2d', { willReadFrequently: true })!
  ctx.drawImage(img, 0, 0, 72, 72)
  return themeFrom(ctx.getImageData(0, 0, 72, 72).data)
}

let wallpaperTimer: ReturnType<typeof setInterval> | null = null
let wallpaperBusy = false

/** Looks whether the desktop picture is another one, and takes its colours. False when there is none to read. */
export async function refreshWallpaper(force = false): Promise<boolean> {
  if (wallpaperBusy || useThemeStore.getState().theme !== 'wallpaper') return true
  wallpaperBusy = true
  try {
    const found: WallpaperInfo | 'same' | null = await api?.getWallpaper?.(force ? undefined : useThemeStore.getState().wallpaper?.key)
    if (found === 'same') return true
    if (!found) return false
    const colors = await colorsOf(found.image)
    // Another theme may have been picked meanwhile.
    if (useThemeStore.getState().theme !== 'wallpaper') return true
    applyCustomColors(colors)
    useThemeStore.setState({ wallpaper: found })
    api?.setSetting('wallpaperTheme', colors)
    return true
  } catch {
    return false
  } finally {
    wallpaperBusy = false
  }
}

/** Last time's colours at once, then the picture itself, then a look every 15 seconds while the theme is on. */
async function startWallpaper() {
  const saved = (await api?.getSetting('wallpaperTheme')) as Partial<CustomColors> | undefined
  if (useThemeStore.getState().theme !== 'wallpaper') return
  applyCustomColors({ ...CUSTOM_DEFAULT, ...(saved || {}) })
  refreshWallpaper(true)
  if (wallpaperTimer) return
  wallpaperTimer = setInterval(() => {
    if (useThemeStore.getState().theme === 'wallpaper') { refreshWallpaper(); return }
    clearInterval(wallpaperTimer!)
    wallpaperTimer = null
  }, 15_000)
}

export function applyCursor(own: boolean) {
  document.documentElement.setAttribute('data-cursor', own ? 'own' : 'system')
  drawCursor()
}

/**
 * Blossom's own mouse pointer (Settings, "Eigener Mauszeiger"), drawn in the
 * theme's colours: a dark arrow with a rim in the accent, and over anything
 * clickable the same arrow filled with it.
 */
function drawCursor() {
  const css = getComputedStyle(document.documentElement)
  const rgb = (key: string) => `rgb(${css.getPropertyValue(`--c-${key}`).trim().split(/\s+/).join(',')})`
  const arrow = (fill: string, line: string) => 'url("data:image/svg+xml,' + encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" stroke-linejoin="round">'
    + '<path d="M4.5 3.5 L5.6 21.2 L10.4 16.9 L13.6 23.6 L17 22 L13.9 15.5 L20.2 14.9 Z" fill="none" stroke="rgba(0,0,0,.55)" stroke-width="4"/>'
    + `<path d="M4.5 3.5 L5.6 21.2 L10.4 16.9 L13.6 23.6 L17 22 L13.9 15.5 L20.2 14.9 Z" fill="${fill}" stroke="${line}" stroke-width="1.7"/></svg>`) + '") 4 3'
  const root = document.documentElement.style
  root.setProperty('--cursor-arrow', arrow(rgb('panel'), rgb('accent')))
  root.setProperty('--cursor-hand', arrow(rgb('accent'), rgb('text')))
}

export async function initTheme() {
  applyCursor((await api?.getSetting('ownCursor')) !== false)
  const saved = (await api?.getSetting('theme')) as string | undefined
  let theme = resolveTheme(saved)
  // 1.9 is the Blossom rebrand: everyone on one of the old standard looks (red
  // or Mono) starts it in Black Pink once; picking another theme afterwards sticks.
  if (!(await api?.getSetting('themeBlossomMoved'))) {
    if (saved === 'nexora-red' || saved === 'crystal-blue') theme = DEFAULT_THEME
    api?.setSetting('themeBlossomMoved', true)
  }

  clearLegacyCustomColors()
  applyTheme(theme)
  if (theme === 'custom') applyCustomColors(await loadCustomColors())
  useThemeStore.setState({ theme })
  if (theme === 'wallpaper') await startWallpaper()

  // Persist the migration so the stored value stops naming a dead theme.
  if (theme !== saved) api?.setSetting('theme', theme)
}
