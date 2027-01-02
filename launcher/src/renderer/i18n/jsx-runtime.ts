import { Fragment as ReactFragment, jsx as reactJsx, jsxs as reactJsxs } from 'react/jsx-runtime'
import { inLanguage } from './jsx'

export const Fragment = ReactFragment
export const jsx: typeof reactJsx = (type, props, key) => reactJsx(type, inLanguage(type, props), key)
export const jsxs: typeof reactJsxs = (type, props, key) => reactJsxs(type, inLanguage(type, props), key)
