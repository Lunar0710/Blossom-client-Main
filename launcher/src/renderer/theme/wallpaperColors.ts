import type { CustomColors } from '../store/themeStore'

function toHsl(r: number, g: number, b: number): [number, number, number] {
  r /= 255; g /= 255; b /= 255
  const max = Math.max(r, g, b), min = Math.min(r, g, b), d = max - min, l = (max + min) / 2
  if (d === 0) return [0, 0, l]
  const h = max === r ? ((g - b) / d + 6) % 6 : max === g ? (b - r) / d + 2 : (r - g) / d + 4
  return [h * 60, d / (1 - Math.abs(2 * l - 1)), l]
}

export function hsl(h: number, s: number, l: number): string {
  const a = s * Math.min(l, 1 - l)
  const part = (n: number) => {
    const k = (n + h / 30) % 12
    return Math.round(255 * (l - a * Math.max(-1, Math.min(k - 3, 9 - k, 1)))).toString(16).padStart(2, '0')
  }
  return `#${part(0)}${part(8)}${part(4)}`
}

const BINS = 36

/**
 * A whole dark theme out of a picture's pixels (RGBA). The strongest hue becomes the accent, a
 * clearly different one the second; the surfaces are nearly black with a breath of the accent, so
 * text stays readable whatever the picture is. A grey picture gives a white accent.
 */
export function themeFrom(pixels: ArrayLike<number>): CustomColors {
  const weight = new Array(BINS).fill(0), sat = new Array(BINS).fill(0)
  let count = 0, colour = 0
  for (let i = 0; i + 3 < pixels.length; i += 4) {
    if (pixels[i + 3] < 128) continue
    count++
    const r = pixels[i], g = pixels[i + 1], b = pixels[i + 2]
    // Chroma: how much colour is really there. Saturation alone makes near-black look colourful.
    const chroma = (Math.max(r, g, b) - Math.min(r, g, b)) / 255
    if (chroma < 0.08) continue
    const [h, s] = toHsl(r, g, b), bin = Math.floor(h / 360 * BINS) % BINS, w = chroma * chroma
    weight[bin] += w
    sat[bin] += s * w
    colour += w
  }
  // Neighbouring hues belong together: red lies on both ends of the circle.
  const smooth = weight.map((w, i) => w + 0.6 * (weight[(i + 1) % BINS] + weight[(i + BINS - 1) % BINS]))
  const grey = !count || colour / count < 0.002
  const best = smooth.indexOf(Math.max(...smooth))
  const hue = grey ? 0 : (best + 0.5) * 360 / BINS
  const strength = grey ? 0 : Math.max(0.6, Math.min(0.95, sat[best] / (weight[best] || 1)))
  let second = -1
  for (let i = 0; i < BINS; i++) {
    const away = Math.min(Math.abs(i - best), BINS - Math.abs(i - best))
    if (away >= 4 && smooth[i] > smooth[best] * 0.2 && (second < 0 || smooth[i] > smooth[second])) second = i
  }
  // Blue and violet look darker than they are, yellow and green lighter.
  const light = grey ? 0.95 : hue > 215 && hue < 290 ? 0.7 : hue > 40 && hue < 190 ? 0.56 : 0.64
  const tint = grey ? 0 : 0.2
  return {
    bg: hsl(hue, tint, 0.045), panel: hsl(hue, tint * 0.9, 0.078), card: hsl(hue, tint * 0.8, 0.115), border: hsl(hue, tint * 0.8, 0.18),
    accent: hsl(hue, strength, light),
    'accent-2': grey ? '#bebec4' : second < 0 ? hsl(hue, strength * 0.9, Math.min(0.85, light + 0.14)) : hsl((second + 0.5) * 360 / BINS, Math.max(0.5, strength * 0.9), 0.68),
    text: hsl(hue, tint, 0.955), muted: hsl(hue, tint * 0.5, 0.64),
  }
}
