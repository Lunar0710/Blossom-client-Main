import { dialog } from 'electron'
import { t } from './lang'

/** Windows' own dialogs in the chosen language: every text a caller hands over is looked up here, once. */
export function translateDialogs(): void {
  for (const name of ['showOpenDialog', 'showSaveDialog', 'showMessageBox', 'showMessageBoxSync'] as const) {
    const original = (dialog as any)[name].bind(dialog)
    ;(dialog as any)[name] = (...args: any[]) => original(...args.map((a, i) => (i === args.length - 1 ? inLanguage(a) : a)))
  }
  const error = dialog.showErrorBox.bind(dialog)
  dialog.showErrorBox = (title, content) => error(t(title), t(content))
}

function inLanguage(options: any): any {
  if (!options || typeof options !== 'object') return options
  const out = { ...options }
  for (const key of ['title', 'message', 'detail', 'buttonLabel', 'checkboxLabel']) if (typeof out[key] === 'string') out[key] = t(out[key])
  if (Array.isArray(out.buttons)) out.buttons = out.buttons.map((b: string) => t(b))
  if (Array.isArray(out.filters)) out.filters = out.filters.map((f: any) => ({ ...f, name: t(f.name) }))
  return out
}
