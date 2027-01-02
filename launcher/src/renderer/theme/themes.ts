import { RankId } from '../data/ranks'

export interface CrystalTheme {
  id: string
  name: string
  preview: [string, string]
  /** Omitted = free for everyone. */
  requiredRank?: RankId
}

export const themes: CrystalTheme[] = [
  // Free
  { id: 'blossom',          name: 'Black Pink',      preview: ['#ff4fab', '#0c0c0e'] },
  // Colours from the desktop picture, Windows' own or Wallpaper Engine's (themeStore).
  { id: 'wallpaper',        name: 'Theme Sync', preview: ['#8b5cf6', '#22d3ee'] },
  { id: 'lime',             name: 'Lime',            preview: ['#a3f02c', '#0b0d08'] },
  { id: 'nexora-red',       name: 'Rot',             preview: ['#c3493a', '#111113'] },
  // Every rank above Member: colours of your own (the editor sits under the grid in Settings).
  { id: 'custom',           name: 'Eigenes Theme',  preview: ['#ff4fab', '#3a7bd5'], requiredRank: 'crystal_plus' },
  { id: 'crystal-blue',     name: 'Mono',    preview: ['#ffffff', '#8a8a93'] },
  { id: 'crystal-crimson',  name: 'Crimson', preview: ['#f5455b', '#f57c3d'] },
  { id: 'crystal-bloom',    name: 'Bloom',   preview: ['#f56ba0', '#f5a3c7'] },
  { id: 'crystal-amethyst', name: 'Amethyst',preview: ['#a35bf5', '#7c3df5'] },
  { id: 'crystal-emerald',  name: 'Emerald', preview: ['#34d399', '#5bf5c9'] },
  { id: 'crystal-light',    name: 'Light',   preview: ['#5b8af5', '#7c6af5'] },

  // Blossom+
  { id: 'midnight',  name: 'Midnight',  preview: ['#1e3a8a', '#312e81'], requiredRank: 'crystal_plus' },
  { id: 'sunset',    name: 'Sunset',    preview: ['#f97316', '#e11d48'], requiredRank: 'crystal_plus' },
  { id: 'ocean',     name: 'Ocean',     preview: ['#0ea5e9', '#14b8a6'], requiredRank: 'crystal_plus' },
  { id: 'rose',      name: 'Rosé',      preview: ['#fb7185', '#f9a8d4'], requiredRank: 'crystal_plus' },
  { id: 'carbon',    name: 'Carbon',    preview: ['#52525b', '#18181b'], requiredRank: 'crystal_plus' },
  { id: 'matcha',    name: 'Matcha',    preview: ['#84cc16', '#4d7c0f'], requiredRank: 'crystal_plus' },

  { id: 'void', name: 'Void', preview: ['#ffffff', '#b4b4d2'], requiredRank: 'crystal_plus' },
  { id: 'aurora',    name: 'Aurora',    preview: ['#34d399', '#818cf8'], requiredRank: 'crystal_plus' },
  { id: 'sakura',    name: 'Sakura',    preview: ['#f472b6', '#7e22ce'], requiredRank: 'crystal_plus' },
  { id: 'terminal',  name: 'Terminal',  preview: ['#22c55e', '#052e16'], requiredRank: 'crystal_plus' },
  { id: 'sandstorm', name: 'Sandstorm', preview: ['#d97706', '#78350f'], requiredRank: 'crystal_plus' },
  { id: 'halloween', name: 'Halloween', preview: ['#f97316', '#581c87'], requiredRank: 'crystal_plus' },

  // Team only
  { id: 'prism',     name: 'Prism',     preview: ['#22d3ee', '#a855f7'], requiredRank: 'developer' },
  { id: 'obsidian',  name: 'Obsidian Gold', preview: ['#fbbf24', '#18181b'], requiredRank: 'developer' },
  { id: 'nebula',    name: 'Nebula',    preview: ['#c084fc', '#22d3ee'], requiredRank: 'developer' },
  { id: 'blueprint', name: 'Blueprint', preview: ['#38bdf8', '#0c2340'], requiredRank: 'developer' },
]

export const DEFAULT_THEME = 'blossom'
