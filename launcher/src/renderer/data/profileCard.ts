import { locale, t } from '@/i18n'
import { RANKS, type RankId } from './ranks'

export interface ProfileCardData {
  username: string
  rank: RankId | null
  /** The posed figure as a PNG with a clear background (SkinPreview3D onPicture), 560 x 630. */
  figure: string | null
  capeUrl: string | null
  capeName: string | null
  playtimeMs: number
  sessions: number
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

/** Renders the shareable card and returns it as a PNG data URL. */
export async function renderProfileCard(data: ProfileCardData): Promise<string> {
  const canvas = document.createElement('canvas')
  canvas.width = CARD_W
  canvas.height = CARD_H
  const ctx = canvas.getContext('2d')!
  const rank = data.rank ? RANKS[data.rank] : null
  const [c1, c2] = rank && data.rank !== 'member' ? rank.colors : ['#ff4fab', '#ff93cc']

  await document.fonts.load("700 40px 'Geist Variable'").catch(() => {})

  // Night, the rank's colour as light behind the figure, and a big flower.
  ctx.fillStyle = '#070206'
  ctx.fillRect(0, 0, CARD_W, CARD_H)
  const light = (x: number, y: number, r: number, c: string) => { const g = ctx.createRadialGradient(x, y, 10, x, y, r); g.addColorStop(0, c); g.addColorStop(1, c.slice(0, 7) + '00'); ctx.fillStyle = g; ctx.fillRect(0, 0, CARD_W, CARD_H) }
  light(300, 330, 520, c1 + '66')
  light(1120, 60, 460, c2 + '2e')
  const petal = new Path2D('M0-6C-12-12-22-26-17-38C-13-49 13-49 17-38C22-26 12-12 0-6Z')
  const flower = (x: number, y: number, size: number, turn: number, fill: string) => {
    ctx.fillStyle = fill
    for (let i = 0; i < 5; i++) { ctx.save(); ctx.translate(x, y); ctx.rotate(turn + i * Math.PI * 0.4); ctx.scale(size, size); ctx.fill(petal); ctx.restore() }
  }
  flower(300, 330, 6.6, 0.2, c1 + '24')
  flower(1130, 560, 4.2, 0.5, c2 + '12')
  // Loose petals drifting to the right.
  for (const [x, y, s, r] of [[80, 120, .5, 1], [520, 90, .42, 2.4], [560, 470, .6, .4], [60, 480, .36, 3.6], [700, 580, .34, 5], [1010, 60, .3, 1.7], [1150, 300, .4, 4.2]]) { ctx.save(); ctx.translate(x, y); ctx.rotate(r); ctx.scale(s, s * 0.8); ctx.fillStyle = c2 + 'b0'; ctx.fill(petal); ctx.restore() }

  const figure = data.figure ? await loadImage(data.figure) : null
  ctx.fillStyle = '#00000066'
  ctx.beginPath(); ctx.ellipse(300, 588, 150, 16, 0, 0, Math.PI * 2); ctx.fill()
  ctx.imageSmoothingQuality = 'high'
  if (figure) ctx.drawImage(figure, 20, 0, 560, 630)

  // Name and rank
  const left = 600
  flower(left + 15, 141, 0.36, 0, '#ff4fab')
  ctx.fillStyle = '#b79fae'
  ctx.font = "600 23px 'Geist Variable', 'Segoe UI', system-ui, sans-serif"
  ctx.fillText('Blossom Client', left + 42, 149)
  ctx.fillStyle = '#ffffff'
  let size = 72
  ctx.font = `700 ${size}px 'Geist Variable', 'Segoe UI', system-ui, sans-serif`
  while (ctx.measureText(data.username).width > 540 && size > 36) {
    size -= 4
    ctx.font = `700 ${size}px 'Geist Variable', 'Segoe UI', system-ui, sans-serif`
  }
  ctx.fillText(data.username, left, 150 + size + 10)

  let y = 150 + size + 40
  if (rank && data.rank !== 'member') {
    ctx.font = "700 24px 'Geist Variable', 'Segoe UI', system-ui, sans-serif"
    const label = rank.label
    const w = ctx.measureText(label).width + 36
    const pill = ctx.createLinearGradient(left, 0, left + w, 0)
    pill.addColorStop(0, c1)
    pill.addColorStop(1, c2)
    ctx.fillStyle = pill
    roundRect(ctx, left, y, w, 44, 22)
    ctx.fill()
    ctx.fillStyle = '#160510'
    ctx.fillText(label, left + 18, y + 31)
    y += 44
  }

  // Stats
  y += 50
  const stat = (label: string, value: string, x: number) => {
    ctx.fillStyle = '#b79fae'
    ctx.font = "600 18px 'Geist Variable', 'Segoe UI', system-ui, sans-serif"
    ctx.fillText(t(label), x, y)
    ctx.fillStyle = '#fbf3f8'
    ctx.font = "700 34px 'Geist Variable', 'Segoe UI', system-ui, sans-serif"
    ctx.fillText(value, x, y + 42)
  }
  stat('Spielzeit', formatPlaytime(data.playtimeMs), left)
  stat('Runden', data.sessions.toLocaleString(locale()), left + 300)

  // Equipped cape
  if (data.capeUrl) {
    const cape = await loadImage(data.capeUrl)
    if (cape) {
      const cy = y + 90
      const k = cape.naturalWidth / 64
      ctx.imageSmoothingEnabled = k < 2 ? false : true
      ctx.fillStyle = '#ffffff10'
      roundRect(ctx, left - 10, cy - 10, 84, 124, 10)
      ctx.fill()
      ctx.drawImage(cape, 1 * k, 1 * k, 10 * k, 16 * k, left, cy, 64, 104)
      ctx.imageSmoothingEnabled = true
      ctx.fillStyle = '#b79fae'
      ctx.font = "600 18px 'Geist Variable', 'Segoe UI', system-ui, sans-serif"
      ctx.fillText('Cape', left + 96, cy + 36)
      ctx.fillStyle = '#fbf3f8'
      ctx.font = "700 30px 'Geist Variable', 'Segoe UI', system-ui, sans-serif"
      ctx.fillText(data.capeName || t('Eigenes Cape'), left + 96, cy + 74)
    }
  }

  return canvas.toDataURL('image/png')
}
