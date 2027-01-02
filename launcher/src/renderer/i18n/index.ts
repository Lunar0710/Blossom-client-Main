import { setLanguage, t, locale, getLanguage, type Language } from '../../main/i18n/lang'

export { t, locale, getLanguage }

/** Set before anything is drawn (main.tsx); the choice itself is the setting 'language'. */
export function initLanguage(value: unknown): void {
  setLanguage(value)
  document.documentElement.lang = getLanguage()
  const ask = window.confirm.bind(window)
  window.confirm = message => ask(t(message ?? ''))
}

export async function chooseLanguage(value: Language): Promise<void> {
  await (window as any).crystal?.setSetting('language', value)
  // Everything is drawn anew in the other language.
  window.location.reload()
}
