import * as dev from 'react/jsx-dev-runtime'
import { inLanguage } from './jsx'

export const Fragment = (dev as any).Fragment
export const jsxDEV = (type: any, props: any, ...rest: any[]) => (dev as any).jsxDEV(type, inLanguage(type, props), ...rest)
