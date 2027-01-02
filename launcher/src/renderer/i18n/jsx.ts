import { t } from '../../main/i18n/lang'

const ATTRIBUTES = ['title', 'placeholder', 'aria-label', 'aria-description', 'alt', 'label'] as const

/**
 * What every element of the window goes through (vite.config.ts, jsxImportSource): its texts are
 * put into the chosen language. translate="no" leaves an element alone, for what people wrote.
 */
export function inLanguage(type: unknown, props: any): any {
  // Links (forwardRef, an object) build their <a> without coming through here.
  if ((typeof type === 'function' || typeof type === 'undefined') || !props || props.translate === 'no') return props
  let out = props
  const set = (key: string, value: unknown) => {
    if (value === out[key]) return
    if (out === props) out = { ...props }
    out[key] = value
  }
  for (const key of ATTRIBUTES) if (typeof props[key] === 'string') set(key, t(props[key]))
  const { children } = props
  if (typeof children === 'string') set('children', t(children))
  else if (Array.isArray(children) && children.some(c => typeof c === 'string')) {
    const changed = children.map(c => (typeof c === 'string' ? t(c) : c))
    if (changed.some((c, i) => c !== children[i])) set('children', changed)
  }
  return out
}
