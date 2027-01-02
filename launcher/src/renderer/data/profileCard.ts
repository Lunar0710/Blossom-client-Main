import { locale, t } from '@/i18n'
import { RANKS, type RankId } from './ranks'

export interface ProfileCardData {
  username: string
  rank: RankId | null
  /** The posed figure as a PNG with a clear background (SkinPreview3D onPicture), 560 x 630. */
  figure: string | null
  capeUrl: string | null
  capeName: string | null
  /** Null where it isn't known or not meant to be seen. */
  playtimeMs: number | null
  sessions: number | null
  version?: string | null
  friends?: number | null
  streakDays?: number
  longestMs?: number
  /** A line of the player's own under the name. */
  line?: string
}

export type CardFact = 'playtime' | 'sessions' | 'version' | 'friends' | 'streak' | 'longest' | 'cape'
export const CARD_FACTS: { id: CardFact; label: string }[] = [
  { id: 'playtime', label: 'Spielzeit' }, { id: 'sessions', label: 'Spielrunden' }, { id: 'version', label: 'Lieblingsversion' }, { id: 'friends', label: 'Freunde' },
  { id: 'streak', label: 'Tage in Folge' }, { id: 'longest', label: 'Längste Runde' }, { id: 'cape', label: 'Cape' },
]
/** The card as it is kept: on this PC, and with your profile so that others see the same one. */
export interface SavedCard { style: string; pose: string | null; show: CardFact[]; line: string }
export const DEFAULT_CARD: SavedCard = { style: 'night', pose: 'casual', show: ['playtime', 'sessions', 'cape'], line: '' }
export function localCard(): SavedCard {
  let show = DEFAULT_CARD.show
  try { const list = JSON.parse(localStorage.getItem('cardFacts') ?? ''); if (Array.isArray(list)) show = CARD_FACTS.map(f => f.id).filter(id => list.includes(id)) } catch { /* never picked */ }
  return { style: localStorage.getItem('cardStyle') ?? DEFAULT_CARD.style, pose: localStorage.getItem('cardPose') ?? DEFAULT_CARD.pose, show, line: localStorage.getItem('cardLine') ?? '' }
}
/** What the card can say about this player; what isn't known is left out. */
function factsOf(d: ProfileCardData): { id: CardFact; label: string; value: string }[] {
  const n = (v: number) => v.toLocaleString(locale())
  const value: Record<CardFact, string | null> = {
    playtime: d.playtimeMs == null ? null : formatPlaytime(d.playtimeMs), sessions: d.sessions == null ? null : n(d.sessions), version: d.version || null, friends: d.friends == null ? null : n(d.friends),
    streak: d.streakDays ? n(d.streakDays) : null, longest: d.longestMs ? formatPlaytime(d.longestMs) : null, cape: null,
  }
  return CARD_FACTS.flatMap(f => (value[f.id] ? [{ ...f, value: value[f.id]! }] : []))
}

export const CARD_W = 1200
export const CARD_H = 630

function loadImage(src: string): Promise<HTMLImageElement | null> {
  return new Promise(resolve => {
    const img = new Image()
    img.onload = () => resolve(img)
    img.onerror = () => resolve(null)
    img.src = src
  })
}

export function formatPlaytime(ms: number): string {
  const minutes = Math.floor(ms / 60000)
  const hours = Math.floor(minutes / 60)
  if (hours === 0) return `${minutes} Min`
  return `${hours.toLocaleString(locale())} ${t('Std')} ${minutes % 60} ${t('Min')}`
}

function roundRect(ctx: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) {
  ctx.beginPath()
  ctx.moveTo(x + r, y)
  ctx.arcTo(x + w, y, x + w, y + h, r)
  ctx.arcTo(x + w, y + h, x, y + h, r)
  ctx.arcTo(x, y + h, x, y, r)
  ctx.arcTo(x, y, x + w, y, r)
  ctx.closePath()
}

export type CardStyle = 'night' | 'grove' | 'ticket' | 'holo' | 'comic' | 'blocks' | 'poster' | 'firework' | 'neon' | 'sea'
export const CARD_STYLES: { id: CardStyle; name: string }[] = [
  { id: 'night', name: 'Blütennacht' }, { id: 'grove', name: 'Kirschhain' }, { id: 'ticket', name: 'Ticket' }, { id: 'holo', name: 'Sammelkarte' },
  { id: 'comic', name: 'Comic' }, { id: 'blocks', name: 'Blockwelt' }, { id: 'poster', name: 'Steckbrief' },
  { id: 'firework', name: 'Feuerwerk' }, { id: 'neon', name: 'Neonstadt' }, { id: 'sea', name: 'Tiefsee' },
]
export const cardStyleOf = (id: string | null): CardStyle => CARD_STYLES.find(s => s.id === id)?.id ?? 'night'

type Ctx = CanvasRenderingContext2D
const FONT = "'Geist Variable', 'Segoe UI', system-ui, sans-serif"
const PETAL = 'M0-6C-12-12-22-26-17-38C-13-49 13-49 17-38C22-26 12-12 0-6Z'

/** Where a design puts the words, and their colours. */
interface Words {
  left: number; top: number; width: number
  /** How far down the words may go. */
  bottom: number
  ink: string; muted: string
  /** Colours of the rank's pill; the rank's own without. */
  pill?: [string, string]; pillInk?: string
  /** The box behind the cape. */
  box: string
  font?: string
  /** Outlined name, for the comic. */
  outline?: string
}

const at = (ctx: Ctx, x: number, y: number, turn: number, sx: number, sy: number, draw: () => void) => { ctx.save(); ctx.translate(x, y); ctx.rotate(turn); ctx.scale(sx, sy); draw(); ctx.restore() }
/** The same scattered numbers every time, 0 to 1. */
const some = (n: number, seed = 1) => { const v = Math.sin(n * 127.1 + seed * 311.7) * 43758.5453; return v - Math.floor(v) }

function gradient(ctx: Ctx, x1: number, y1: number, x2: number, y2: number, stops: string[]) {
  const g = ctx.createLinearGradient(x1, y1, x2, y2)
  stops.forEach((c, i) => g.addColorStop(i / (stops.length - 1), c))
  return g
}

function glow(ctx: Ctx, x: number, y: number, r: number, c: string) {
  const g = ctx.createRadialGradient(x, y, 10, x, y, r)
  g.addColorStop(0, c); g.addColorStop(1, c.slice(0, 7) + '00')
  ctx.fillStyle = g
  ctx.fillRect(0, 0, CARD_W, CARD_H)
}

function flower(ctx: Ctx, x: number, y: number, size: number, turn: number, fill: string) {
  const petal = new Path2D(PETAL)
  ctx.fillStyle = fill
  for (let i = 0; i < 5; i++) at(ctx, x, y, turn + i * Math.PI * 0.4, size, size, () => ctx.fill(petal))
}

function petals(ctx: Ctx, fill: string, list: number[][]) {
  const petal = new Path2D(PETAL)
  ctx.fillStyle = fill
  for (const [x, y, s, r] of list) at(ctx, x, y, r, s, s * 0.8, () => ctx.fill(petal))
}

const DRIFT = [[80, 120, .5, 1], [520, 90, .42, 2.4], [560, 470, .6, .4], [60, 480, .36, 3.6], [700, 580, .34, 5], [1010, 60, .3, 1.7], [1150, 300, .4, 4.2]]

/** The backdrop of a design. {@code c1} and {@code c2}: the rank's colours. Gives back where the words go. */
const BACKDROPS: Record<CardStyle, (ctx: Ctx, c1: string, c2: string, name: string) => Words> = {
  night(ctx, c1, c2) {
    ctx.fillStyle = '#070206'; ctx.fillRect(0, 0, CARD_W, CARD_H)
    glow(ctx, 300, 330, 520, c1 + '66'); glow(ctx, 1120, 60, 460, c2 + '2e')
    flower(ctx, 300, 330, 6.6, 0.2, c1 + '24'); flower(ctx, 1130, 560, 4.2, 0.5, c2 + '12')
    petals(ctx, c2 + 'b0', DRIFT)
    return { left: 600, top: 149, width: 540, bottom: 590, ink: '#ffffff', muted: '#b79fae', box: '#ffffff10' }
  },

  grove(ctx) {
    ctx.fillStyle = gradient(ctx, 0, 0, 0, CARD_H, ['#3a1b5e', '#b2437f', '#ff9ab8', '#ffd9c2']); ctx.fillRect(0, 0, CARD_W, CARD_H)
    ctx.fillStyle = '#fff1dc'; ctx.beginPath(); ctx.arc(300, 300, 190, 0, Math.PI * 2); ctx.fill()
    const hill = (y: number, wave: number, seed: number, c: string) => {
      ctx.fillStyle = c; ctx.beginPath(); ctx.moveTo(0, CARD_H)
      for (let x = 0; x <= CARD_W; x += 10) ctx.lineTo(x, y - wave * Math.sin(x / 170 + seed) - wave * 0.4 * Math.sin(x / 61 + seed * 2))
      ctx.lineTo(CARD_W, CARD_H); ctx.fill()
    }
    hill(470, 40, 0.4, '#a8427d'); hill(530, 30, 2.2, '#6b2560')
    const tree = (x: number, y: number, s: number) => at(ctx, x, y, 0, s, s, () => {
      ctx.fillStyle = '#2c1029'
      ctx.fill(new Path2D('M-16 0C-6-50-14-90-60-130L-50-138C-20-116-6-108 0-88 6-124 30-146 66-160L72-150C40-130 18-104 18 0Z'))
      for (const [cx, cy, r, c] of [[-62, -146, 50, '#e0679c'], [66, -172, 56, '#e0679c'], [0, -176, 66, '#f285b0'], [-34, -190, 46, '#ffaccb'], [40, -206, 44, '#ffaccb'], [-6, -214, 34, '#ffd0e2']] as [number, number, number, string][]) { ctx.fillStyle = c; ctx.beginPath(); ctx.arc(cx, cy, r, 0, Math.PI * 2); ctx.fill() }
    })
    tree(70, 560, 1.25); tree(1120, 590, 1.55)
    hill(600, 14, 4, '#33103a')
    petals(ctx, '#ffe3ee', Array.from({ length: 26 }, (_, i) => [some(i) * 1200, some(i, 2) * 560, 0.16 + some(i, 3) * 0.26, some(i, 4) * 6]))
    ctx.fillStyle = '#2a0c2ed9'; roundRect(ctx, 578, 62, 560, 500, 30); ctx.fill()
    return { left: 618, top: 126, width: 480, bottom: 540, ink: '#fff6fa', muted: '#f3b4cf', box: '#ffffff1c' }
  },

  ticket(ctx, _c1, _c2, name) {
    ctx.fillStyle = '#ff4fab'; ctx.fillRect(0, 0, CARD_W, CARD_H)
    for (let i = 0; i < 40; i++) flower(ctx, (i % 10) * 132 + (Math.floor(i / 10) % 2) * 66, Math.floor(i / 10) * 190 + 30, 0.7, i, '#ff6fbb')
    // Paper with a bite out of both edges, and a stub on the right to tear off.
    ctx.fillStyle = '#fff6ee'; roundRect(ctx, 40, 45, 1120, 540, 34); ctx.fill()
    ctx.fillStyle = '#ff4fab'
    for (const y of [45, 585]) { ctx.beginPath(); ctx.arc(1000, y, 26, 0, Math.PI * 2); ctx.fill() }
    ctx.strokeStyle = '#f0b6cf'; ctx.lineWidth = 5; ctx.setLineDash([4, 16]); ctx.lineCap = 'round'
    ctx.beginPath(); ctx.moveTo(1000, 86); ctx.lineTo(1000, 548); ctx.stroke(); ctx.setLineDash([])
    ctx.save(); roundRect(ctx, 40, 45, 510, 540, 34); ctx.clip()
    ctx.fillStyle = gradient(ctx, 40, 45, 550, 585, ['#ffd3e6', '#ff8fc3']); ctx.fillRect(40, 45, 510, 540)
    flower(ctx, 300, 330, 6, 0.2, '#ffffff55'); ctx.restore()
    // Bars out of the name, so every ticket has its own.
    ctx.fillStyle = '#2a0a1c'
    for (let y = 100, i = 0; y < 530; i++) { const h = 2 + (name.charCodeAt(i % Math.max(1, name.length)) * (i + 3)) % 9; ctx.fillRect(1040, y, 78, Math.min(h, 530 - y)); y += h + 3 + (i * 5) % 6 }
    return { left: 590, top: 124, width: 380, bottom: 560, ink: '#2a0a1c', muted: '#a65a80', box: '#2a0a1c14', pill: ['#ff4fab', '#ff7cc0'], pillInk: '#ffffff' }
  },

  holo(ctx, c1, c2) {
    ctx.fillStyle = gradient(ctx, 0, 0, CARD_W, CARD_H, ['#7df3ff', '#a48bff', '#ff8fd0', '#ffe08a', '#8dffc4', '#7db8ff']); ctx.fillRect(0, 0, CARD_W, CARD_H)
    // Foil: bands of light across the frame.
    for (let i = 0; i < 16; i++) { ctx.fillStyle = i % 3 ? '#ffffff30' : '#ffffff66'; ctx.beginPath(); const x = i * 95 - 220; ctx.moveTo(x, 0); ctx.lineTo(x + 34, 0); ctx.lineTo(x + 314, CARD_H); ctx.lineTo(x + 280, CARD_H); ctx.fill() }
    ctx.fillStyle = '#120a1e'; roundRect(ctx, 26, 26, 1148, 578, 26); ctx.fill()
    ctx.save(); roundRect(ctx, 48, 48, 510, 534, 18); ctx.clip()
    ctx.fillStyle = gradient(ctx, 48, 48, 558, 582, [c1, '#3b1b66', '#0e2a5c']); ctx.fillRect(48, 48, 510, 534)
    ctx.translate(300, 330)
    for (let i = 0; i < 24; i++) { ctx.rotate(Math.PI / 12); ctx.fillStyle = i % 2 ? '#ffffff12' : c2 + '26'; ctx.beginPath(); ctx.moveTo(0, 0); ctx.lineTo(-60, -620); ctx.lineTo(60, -620); ctx.fill() }
    ctx.restore()
    for (let i = 0; i < 26; i++) { const x = 60 + some(i) * 480, y = 60 + some(i, 2) * 500, s = 0.3 + some(i, 3); at(ctx, x, y, 0, s, s, () => { ctx.fillStyle = '#ffffffb8'; ctx.fill(new Path2D('M0-12L2.4-2.4 12 0 2.4 2.4 0 12-2.4 2.4-12 0-2.4-2.4Z')) }) }
    ctx.strokeStyle = gradient(ctx, 48, 48, 558, 582, ['#7df3ff', '#ff8fd0', '#ffe08a']); ctx.lineWidth = 5; roundRect(ctx, 48, 48, 510, 534, 18); ctx.stroke()
    return { left: 604, top: 130, width: 520, bottom: 575, ink: '#ffffff', muted: '#b3a4d6', box: '#ffffff16', pill: ['#7df3ff', '#ff9fd8'] }
  },

  comic(ctx) {
    ctx.fillStyle = '#ffd23f'; ctx.fillRect(0, 0, CARD_W, CARD_H)
    ctx.save(); ctx.translate(300, 330)
    for (let i = 0; i < 18; i++) { ctx.rotate(Math.PI / 9); ctx.fillStyle = '#ffb400'; ctx.beginPath(); ctx.moveTo(0, 0); ctx.lineTo(-90, -900); ctx.lineTo(90, -900); ctx.fill() }
    ctx.restore()
    // Printed dots that shrink away from the corner.
    ctx.fillStyle = '#ff3d8b'
    for (let y = 0; y < 34; y++) for (let x = 0; x < 34; x++) { const r = 10 - (x + (33 - y)) * 0.42; if (r > 0.6) { ctx.beginPath(); ctx.arc(x * 21 + (y % 2) * 10.5, y * 19 + 4, r, 0, Math.PI * 2); ctx.fill() } }
    ctx.lineJoin = 'round'; ctx.strokeStyle = '#140510'; ctx.lineWidth = 9
    // The panel leans; a jagged star behind the player.
    ctx.fillStyle = '#ffffff'; ctx.beginPath()
    for (let i = 0; i < 28; i++) { const a = i * Math.PI / 14, r = i % 2 ? 205 : 285 + some(i) * 30; ctx.lineTo(300 + Math.cos(a) * r, 320 + Math.sin(a) * r) }
    ctx.closePath(); ctx.fill(); ctx.stroke()
    ctx.fillStyle = '#ff4fab'; ctx.beginPath(); ctx.moveTo(612, 44); ctx.lineTo(1160, 44); ctx.lineTo(1160, 586); ctx.lineTo(562, 586); ctx.closePath(); ctx.fill(); ctx.stroke()
    return { left: 634, top: 120, width: 490, bottom: 570, ink: '#ffffff', muted: '#5a0c37', box: '#ffffff', pill: ['#ffd23f', '#ffd23f'], outline: '#140510' }
  },

  blocks(ctx) {
    const B = 42, W = Math.ceil(CARD_W / B), H = CARD_H / B
    const shade = (hex: string, k: number) => '#' + [1, 3, 5].map(i => Math.max(0, Math.min(255, Math.round(parseInt(hex.slice(i, i + 2), 16) * k))).toString(16).padStart(2, '0')).join('')
    const block = (x: number, y: number, kind: (px: number, py: number) => string, k = 1) => { for (let py = 0; py < 6; py++) for (let px = 0; px < 6; px++) { ctx.fillStyle = shade(kind(px, py), k * (0.88 + some(x * 61 + px * 7 + y * 37 + py, 5) * 0.2)); ctx.fillRect(x * B + px * 7, y * B + py * 7, 7, 7) } }
    for (let y = 0; y < H; y++) { ctx.fillStyle = shade('#8ec5ff', 0.72 + y * 0.024); ctx.fillRect(0, y * B, CARD_W, B) }
    ctx.fillStyle = '#fff6c9'; ctx.fillRect(1050, 42, 84, 84)
    ctx.fillStyle = '#ffffffc8'
    for (const [x, y, w, h] of [[84, 84, 210, 42], [126, 42, 126, 42], [462, 126, 126, 42], [700, 42, 252, 42]]) ctx.fillRect(x, y, w, h)
    const dirt = () => '#8a5e3c', grass = (_: number, py: number) => (py < 2 ? '#7cc356' : '#8a5e3c'), log = () => '#4a2b36', leaf = () => '#f2a5c8'
    const ground = (x: number) => 12 + (x > 22 ? -1 : 0) + (x > 26 ? -1 : 0)
    for (let x = 0; x < W; x++) for (let y = ground(x); y < H; y++) block(x, y, y === ground(x) ? grass : dirt)
    for (const [tx, ty] of [[1, 11], [26, 10]]) {
      for (let y = ty - 4; y <= ty; y++) block(tx, y, log)
      for (let y = -7; y <= -4; y++) for (let x = -2; x <= 2; x++) if (!(y === -7 && Math.abs(x) === 2)) block(tx + x, ty + y, leaf, y === -4 ? 0.86 : 1)
    }
    // A window like the game's own, bevelled.
    ctx.fillStyle = '#000000'; ctx.fillRect(581, 57, 510, 456)
    ctx.fillStyle = '#c6c6c6'; ctx.fillRect(588, 64, 496, 442)
    ctx.fillStyle = '#ffffff'; ctx.fillRect(588, 64, 496, 7); ctx.fillRect(588, 64, 7, 442)
    ctx.fillStyle = '#555555'; ctx.fillRect(588, 499, 496, 7); ctx.fillRect(1077, 64, 7, 442)
    return { left: 622, top: 118, width: 420, bottom: 506, ink: '#2b2b2b', muted: '#5e5e5e', box: '#8b8b8b', pill: ['#ff4fab', '#ff4fab'], pillInk: '#ffffff' }
  },

  poster(ctx) {
    ctx.fillStyle = '#3a2413'; ctx.fillRect(0, 0, CARD_W, CARD_H)
    for (let y = 0; y < 6; y++) { ctx.fillStyle = y % 2 ? '#4a2f1a' : '#442a17'; ctx.fillRect(0, y * 105, CARD_W, 102); ctx.fillStyle = '#2c1a0d55'; for (let i = 0; i < 7; i++) ctx.fillRect(some(i, y) * 1100, y * 105 + 12 + some(i, y + 9) * 80, 120 + some(i, y + 4) * 260, 3) }
    // Paper with torn edges, a little askew.
    ctx.save(); ctx.translate(600, 315); ctx.rotate(-0.012)
    ctx.shadowColor = '#000000aa'; ctx.shadowBlur = 26; ctx.shadowOffsetY = 10
    ctx.fillStyle = gradient(ctx, -560, -280, 560, 280, ['#f3dfb4', '#e6c98f', '#efd8a6'])
    ctx.beginPath()
    for (let i = 0; i <= 60; i++) ctx.lineTo(-560 + i * 18.7, -280 + some(i) * 9)
    for (let i = 0; i <= 30; i++) ctx.lineTo(562 - some(i, 2) * 9, -280 + i * 18.7)
    for (let i = 60; i >= 0; i--) ctx.lineTo(-560 + i * 18.7, 282 - some(i, 3) * 9)
    for (let i = 30; i >= 0; i--) ctx.lineTo(-562 + some(i, 4) * 9, -280 + i * 18.7)
    ctx.fill(); ctx.restore()
    ctx.fillStyle = '#caa566'; ctx.fillRect(84, 66, 440, 502)
    ctx.fillStyle = gradient(ctx, 0, 72, 0, 562, ['#b98c50', '#e4c68c']); ctx.fillRect(92, 74, 424, 486)
    for (const [x, y] of [[62, 56], [1138, 50], [62, 576], [1138, 572]]) { ctx.fillStyle = '#20130a'; ctx.beginPath(); ctx.arc(x, y, 9, 0, Math.PI * 2); ctx.fill(); ctx.fillStyle = '#9a8f86'; ctx.beginPath(); ctx.arc(x - 2, y - 2, 5, 0, Math.PI * 2); ctx.fill() }
    ctx.fillStyle = '#4a2410'; ctx.textAlign = 'center'; ctx.font = "900 74px Rockwell, 'Roboto Slab', Georgia, serif"
    ctx.fillText(t('GESUCHT'), 830, 134); ctx.textAlign = 'left'
    ctx.fillRect(570, 152, 520, 5); ctx.fillRect(570, 162, 520, 2)
    return { left: 574, top: 200, width: 510, bottom: 575, ink: '#3a1a0a', muted: '#8a5a30', box: '#4a241022', pill: ['#8c2b1c', '#8c2b1c'], pillInk: '#f7e6c0', font: "Rockwell, 'Roboto Slab', Georgia, serif" }
  },

  firework(ctx) {
    ctx.fillStyle = gradient(ctx, 0, 0, 0, CARD_H, ['#050619', '#141445', '#3a1b5c', '#7a2a63']); ctx.fillRect(0, 0, CARD_W, CARD_H)
    for (let i = 0; i < 90; i++) { ctx.fillStyle = '#ffffff' + (i % 3 ? '55' : 'aa'); ctx.fillRect(some(i) * 1200, some(i, 2) * 400, 2, 2) }
    const burst = (x: number, y: number, r: number, c: string, n: number, seed: number) => {
      glow(ctx, x, y, r * 1.5, c + '40')
      ctx.lineCap = 'round'
      for (let i = 0; i < n; i++) {
        const a = i / n * Math.PI * 2 + seed, len = r * (0.74 + some(i, seed + 3) * 0.26), dx = Math.cos(a), dy = Math.sin(a)
        // Sparks sink a little at the end of their way.
        for (let s = 0; s < 9; s++) { const f = 0.25 + s / 8 * 0.75; ctx.globalAlpha = 0.15 + f * 0.85; ctx.fillStyle = s > 6 ? '#ffffff' : c; ctx.beginPath(); ctx.arc(x + dx * len * f, y + dy * len * f + r * 0.16 * f * f, 1.2 + f * 2.6, 0, Math.PI * 2); ctx.fill() }
      }
      ctx.globalAlpha = 1
    }
    burst(300, 250, 280, '#ff5fb2', 34, 0.1); burst(300, 250, 150, '#ffd76a', 20, 0.3); burst(1060, 120, 130, '#6fd6ff', 24, 0.7); burst(660, 90, 90, '#b98bff', 20, 1.1); burst(1130, 420, 80, '#ffb35c', 18, 2)
    ctx.fillStyle = '#0a0716'
    for (let i = 0, x = 0; x < CARD_W; i++) { const wide = 44 + some(i, 5) * 60, high = 40 + some(i, 6) * 78; ctx.fillStyle = '#0a0716'; ctx.fillRect(x, CARD_H - high, wide, high); ctx.fillStyle = '#ffcf7a'; for (let k = 0; k < 7; k++) if (some(i * 9 + k, 7) > 0.45) ctx.fillRect(x + 8 + (k % 3) * 14, CARD_H - high + 12 + Math.floor(k / 3) * 20, 5, 8); x += wide + 3 }
    ctx.fillStyle = '#0a0a26c4'; roundRect(ctx, 578, 62, 560, 500, 30); ctx.fill()
    return { left: 618, top: 126, width: 480, bottom: 540, ink: '#ffffff', muted: '#c5b8ea', box: '#ffffff16', pill: ['#ff5fb2', '#ffd76a'] }
  },

  neon(ctx) {
    ctx.fillStyle = gradient(ctx, 0, 0, 0, 400, ['#0d0221', '#3b0a5e', '#c2217f', '#ff8a5c']); ctx.fillRect(0, 0, CARD_W, 400)
    // A sun cut into stripes, thicker towards the ground.
    ctx.save(); ctx.beginPath()
    for (let y = 80, i = 0; y < 400; i++) { const gap = Math.max(0, (i - 4) * 2.4); ctx.rect(0, y, 620, 26 - gap); y += 26 }
    ctx.clip(); ctx.fillStyle = gradient(ctx, 0, 90, 0, 400, ['#ffe66b', '#ff4fab']); ctx.beginPath(); ctx.arc(300, 270, 215, 0, Math.PI * 2); ctx.fill(); ctx.restore()
    ctx.fillStyle = '#12031f'; ctx.beginPath(); ctx.moveTo(0, 400)
    for (let i = 0; i <= 24; i++) ctx.lineTo(i * 50, 400 - (i % 2 ? 26 + some(i) * 66 : 8 + some(i) * 20) * (i > 3 && i < 9 ? 0.35 : 1))
    ctx.lineTo(CARD_W, 400); ctx.fill()
    ctx.fillStyle = gradient(ctx, 0, 400, 0, CARD_H, ['#2a0745', '#0d0221']); ctx.fillRect(0, 400, CARD_W, 230)
    ctx.strokeStyle = '#38e8ff'; ctx.shadowColor = '#38e8ff'; ctx.shadowBlur = 12; ctx.lineWidth = 2.5; ctx.beginPath()
    for (let i = 0; i < 9; i++) { const y = 400 + 230 * Math.pow(i / 8, 2); ctx.moveTo(0, y); ctx.lineTo(CARD_W, y) }
    for (let i = -22; i <= 22; i++) { ctx.moveTo(300 + i * 42, 400); ctx.lineTo(300 + i * 210, CARD_H) }
    ctx.stroke(); ctx.shadowBlur = 0
    ctx.fillStyle = '#0d0221e0'; roundRect(ctx, 578, 62, 560, 500, 14); ctx.fill()
    ctx.strokeStyle = '#ff4fd8'; ctx.shadowColor = '#ff4fd8'; ctx.shadowBlur = 24; ctx.lineWidth = 4; ctx.stroke()
    return { left: 618, top: 126, width: 480, bottom: 540, ink: '#ffffff', muted: '#7ff0ff', box: '#38e8ff22', pill: ['#ff4fd8', '#38e8ff'] }
  },

  sea(ctx) {
    ctx.fillStyle = gradient(ctx, 0, 0, 0, CARD_H, ['#5be3e6', '#1c8fc0', '#0d4c86', '#082a55']); ctx.fillRect(0, 0, CARD_W, CARD_H)
    for (let i = 0; i < 9; i++) { const x = i * 150 + some(i) * 60; ctx.fillStyle = gradient(ctx, 0, 0, 0, 520, ['#ffffff3a', '#ffffff00']); ctx.beginPath(); ctx.moveTo(x, 0); ctx.lineTo(x + 50, 0); ctx.lineTo(x - 90, 520); ctx.lineTo(x - 210, 520); ctx.fill() }
    const floor = (y: number, wave: number, seed: number, c: string) => { ctx.fillStyle = c; ctx.beginPath(); ctx.moveTo(0, CARD_H); for (let x = 0; x <= CARD_W; x += 10) ctx.lineTo(x, y - wave * Math.sin(x / 150 + seed)); ctx.lineTo(CARD_W, CARD_H); ctx.fill() }
    floor(540, 22, 1, '#0b3a69')
    const kelp = (x: number, high: number, c: string) => { ctx.strokeStyle = c; ctx.lineWidth = 13; ctx.lineCap = 'round'; ctx.beginPath(); for (let y = 0; y <= high; y += 6) ctx.lineTo(x + Math.sin(y / 34 + x) * 12, 610 - y); ctx.stroke(); ctx.fillStyle = c; for (let y = 30; y < high; y += 30) { const side = (y / 30) % 2 ? 1 : -1; ctx.beginPath(); ctx.ellipse(x + Math.sin(y / 34 + x) * 12 + side * 17, 606 - y, 17, 7, side * -0.6, 0, Math.PI * 2); ctx.fill() } }
    kelp(48, 330, '#1d8a6a'); kelp(92, 220, '#2bb083'); kelp(536, 190, '#1d8a6a'); kelp(1168, 280, '#2bb083')
    floor(590, 12, 3, '#e6cf96')
    const fish = (x: number, y: number, s: number, c: string) => at(ctx, x, y, 0, s, Math.abs(s), () => { ctx.fillStyle = c; ctx.fill(new Path2D('M-26 0C-10-20 18-18 32 0 18 18-10 20-26 0ZM-22 0L-46-15V15Z')); ctx.fillStyle = '#ffffffd0'; ctx.fill(new Path2D('M2-15C8-6 8 6 2 15H9C15 6 15-6 9-15Z')); ctx.fillStyle = '#0a2036'; ctx.beginPath(); ctx.arc(21, -4, 3, 0, Math.PI * 2); ctx.fill() })
    fish(120, 130, 1, '#ff8a3d'); fish(190, 82, 0.7, '#ff8a3d'); fish(488, 170, -0.95, '#ffd257'); fish(500, 420, -0.7, '#ff6fae'); fish(100, 400, 0.6, '#ffd257')
    ctx.lineWidth = 2.5; ctx.strokeStyle = '#ffffffa0'
    for (let i = 0; i < 26; i++) { const r = 3 + some(i, 3) * 11; ctx.beginPath(); ctx.arc(30 + some(i) * 530, 40 + some(i, 2) * 480, r, 0, Math.PI * 2); ctx.stroke() }
    ctx.fillStyle = '#062444d0'; roundRect(ctx, 578, 62, 560, 500, 36); ctx.fill()
    return { left: 618, top: 126, width: 480, bottom: 540, ink: '#ffffff', muted: '#8fdcec', box: '#ffffff1a', pill: ['#ffd257', '#ff8a3d'] }
  },
}

/** Renders the shareable card and returns it as a PNG data URL; {@code scale} under 1 for the little pictures of the picker. */
export async function renderProfileCard(data: ProfileCardData, style: CardStyle = 'night', scale = 1, show: CardFact[] = ['playtime', 'sessions', 'cape']): Promise<string> {
  const canvas = document.createElement('canvas')
  canvas.width = Math.round(CARD_W * scale)
  canvas.height = Math.round(CARD_H * scale)
  const ctx = canvas.getContext('2d')!
  ctx.scale(scale, scale)
  const rank = data.rank ? RANKS[data.rank] : null
  const [c1, c2] = rank && data.rank !== 'member' ? rank.colors : ['#ff4fab', '#ff93cc']
  await document.fonts.load("700 40px 'Geist Variable'").catch(() => {})
  const [figure, cape] = await Promise.all([data.figure ? loadImage(data.figure) : null, data.capeUrl ? loadImage(data.capeUrl) : null])

  ctx.save()
  const w = BACKDROPS[style](ctx, c1, c2, data.username)
  ctx.restore()
  const font = w.font ?? FONT
  const text = (value: string, x: number, y: number, weight: number, size: number, fill: string, room = w.width) => {
    do ctx.font = `${weight} ${size}px ${font}`; while (ctx.measureText(value).width > room && size > 14 && (size -= 2))
    ctx.fillStyle = fill
    ctx.fillText(value, x, y)
    return size
  }

  ctx.fillStyle = '#00000059'
  ctx.beginPath(); ctx.ellipse(300, 588, 150, 14, 0, 0, Math.PI * 2)
  if (style === 'night') ctx.fill()
  ctx.imageSmoothingQuality = 'high'
  if (figure) {
    const inset = style === 'ticket' || style === 'holo' || style === 'poster'
    if (inset) ctx.drawImage(figure, 62, 62, 476, 535.5)
    else ctx.drawImage(figure, 20, 0, 560, 630)
  }

  const { left } = w
  flower(ctx, left + 15, w.top - 8, 0.36, 0, style === 'comic' ? '#ffffff' : '#ff4fab')
  text('Blossom Client', left + 42, w.top, 600, 23, w.muted)
  let size = 72
  do ctx.font = `800 ${size}px ${font}`; while (ctx.measureText(data.username).width > w.width && size > 30 && (size -= 3))
  if (w.outline) { ctx.lineJoin = 'round'; ctx.strokeStyle = w.outline; ctx.lineWidth = 14; ctx.strokeText(data.username, left, w.top + size + 10) }
  ctx.fillStyle = w.ink
  ctx.fillText(data.username, left, w.top + size + 10)

  let y = w.top + size + 36
  if (rank && data.rank !== 'member') {
    ctx.font = `700 24px ${font}`
    const long = ctx.measureText(rank.label).width + 36
    ctx.fillStyle = gradient(ctx, left, 0, left + long, 0, w.pill ?? [c1, c2])
    if (style === 'blocks') ctx.fillRect(left, y, long, 42)
    else { roundRect(ctx, left, y, long, 42, style === 'poster' ? 4 : 21); ctx.fill() }
    ctx.fillStyle = w.pillInk ?? '#160510'
    ctx.fillText(rank.label, left + 18, y + 30)
    y += 42
  }

  // Everything under the name, made smaller together if a design has less room than you picked.
  const facts = factsOf(data).filter(f => show.includes(f.id)), ROW = 54, block = facts.length ? facts.length * ROW + 34 : 0, line = data.line?.trim(), withCape = cape && show.includes('cape')
  const tall = (line ? 46 : 0) + block + (withCape ? 150 : 0), k = Math.min(1, (w.bottom - y) / Math.max(1, tall)), wide = w.width / k
  ctx.translate(left, y); ctx.scale(k, k)
  y = 0
  if (line) { text(line, 0, 42, 500, 26, w.ink, wide); y += 46 }
  // One line each: what it is on the left, the number on the right. Looks even with any number of them.
  if (facts.length) {
    const top = y + 24, long = Math.min(wide, 440)
    ctx.fillStyle = w.box
    if (style === 'blocks') ctx.fillRect(0, top, long, facts.length * ROW)
    else { roundRect(ctx, 0, top, long, facts.length * ROW, style === 'poster' ? 4 : 16); ctx.fill() }
    for (const [i, f] of facts.entries()) {
      const base = top + i * ROW + 36
      if (i) { ctx.globalAlpha = 0.25; ctx.fillStyle = w.muted; ctx.fillRect(18, top + i * ROW, long - 36, 1.5); ctx.globalAlpha = 1 }
      text(t(f.label), 18, base, 600, 20, w.muted, long * 0.5)
      ctx.textAlign = 'right'
      text(f.value, long - 18, base + 1, 700, 27, w.ink, long * 0.45)
      ctx.textAlign = 'left'
    }
    y += block
  }

  if (withCape) {
    const cy = y + 36, px = cape.naturalWidth / 64
    ctx.fillStyle = w.box
    if (style === 'blocks') ctx.fillRect(-7, cy - 7, 78, 118)
    else { roundRect(ctx, -10, cy - 10, 84, 124, 10); ctx.fill() }
    ctx.imageSmoothingEnabled = px >= 2
    ctx.drawImage(cape, px, px, 10 * px, 16 * px, 0, cy, 64, 104)
    ctx.imageSmoothingEnabled = true
    text('Cape', 96, cy + 36, 600, 18, w.muted, wide - 96)
    text(data.capeName || t('Eigenes Cape'), 96, cy + 72, 700, 30, w.ink, wide - 96)
  }
  return scale < 1 ? canvas.toDataURL('image/jpeg', 0.85) : canvas.toDataURL('image/png')
}
