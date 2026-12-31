import React from 'react'
import ReactDOM from 'react-dom/client'
import { HashRouter } from 'react-router-dom'
import App from './App'
import { EarlyGate } from './components/ui/EarlyGate'
import '@fontsource-variable/geist'
import '@fontsource-variable/geist-mono'
import '@fontsource-variable/archivo/wdth.css'
import './styles/globals.css'
import { initTheme } from './store/themeStore'
import { loadCapeArt } from './data/memeCapes'
import { initLanguage } from '@/i18n'

initTheme()

// Asleep behind another window (globals.css, SkinPreview3D.tsx).
window.addEventListener('blur', () => document.documentElement.setAttribute('data-asleep', ''))
window.addEventListener('focus', () => document.documentElement.removeAttribute('data-asleep'))

const language = Promise.resolve((window as any).crystal?.getSetting?.('language')).catch(() => 'en').then(initLanguage)

Promise.allSettled([loadCapeArt(), language]).then(() => ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <HashRouter>
      <EarlyGate><App /></EarlyGate>
    </HashRouter>
  </React.StrictMode>
))
