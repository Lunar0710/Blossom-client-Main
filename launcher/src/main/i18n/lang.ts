import english from './en.json'

/**
 * Blossom's language, for the main process and the window alike. The texts in the code are German;
 * in English each one is looked up in en.json ({} stands for whatever comes in between). The same
 * rules as the client's Lang.java.
 */
export type Language = 'en' | 'de'

interface Template { pattern: RegExp; english: string[]; strict: boolean; letters: number }

const words = new Map<string, string>()
const templates: Template[] = []
for (const [from, to] of Object.entries(english as Record<string, string>)) {
  if (!from.includes('{}')) { words.set(from, to); continue }
  const pieces = from.split('{}')
  const letters = pieces.join('').replace(/[^\p{L}]/gu, '').length
  const pattern = new RegExp('^' + pieces.map(p => p.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')).join('([^]+?)') + '$')
  templates.push({ pattern, english: to.split('{}'), strict: letters < 6, letters })
}
templates.sort((a, b) => b.letters - a.letters)

let language: Language = 'en'
const seen = new Map<string, string>()

export function setLanguage(value: unknown): void { language = value === 'de' ? 'de' : 'en' }
export function getLanguage(): Language { return language }
/** For dates and numbers. */
export function locale(): string { return language === 'de' ? 'de-DE' : 'en-GB' }

/** The text in the chosen language; what is not known (names, numbers) comes back as it is. */
export function t(text: string): string {
  if (language === 'de' || !text) return text
  let known = seen.get(text)
  if (known === undefined) {
    if (seen.size > 5000) seen.clear()
    seen.set(text, known = translate(text, 0))
  }
  return known
}

function translate(text: string, depth: number): string {
  const word = words.get(text)
  if (word !== undefined) return word
  const bare = text.trim()
  if (!bare || depth > 3) return text
  if (bare !== text) return text.replace(bare, () => translate(bare, depth + 1))
  for (const { pattern, english: pieces, strict } of templates) {
    const m = pattern.exec(text)
    if (!m) continue
    const inside = m.slice(1)
    if (strict && inside.some(s => s.length > 24 || s.split(' ').length > 3)) continue
    return pieces.reduce((out, piece, i) => out + translate(inside[i - 1], depth + 1) + piece)
  }
  // "Füchschen · Rot": each part on its own, as in the game.
  if (text.includes(' · ')) return text.split(' · ').map(part => translate(part, depth + 1)).join(' · ')
  return text
}
