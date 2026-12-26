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

initTheme()

loadCapeArt().finally(() => ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <HashRouter>
      <EarlyGate><App /></EarlyGate>
    </HashRouter>
  </React.StrictMode>
))
