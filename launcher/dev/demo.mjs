// The launcher as a page for the website: node dev/demo.mjs → website/blossom/launcher/
// The real renderer with made-up data (demo-api.js) in place of the Electron side.
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'
import { build } from 'vite'

const here = path.dirname(fileURLToPath(import.meta.url)), root = path.join(here, '..')
process.chdir(root)
const version = JSON.parse(fs.readFileSync('package.json', 'utf8')).version
const api = fs.readFileSync(path.join(here, 'demo-api.js'), 'utf8').replaceAll('DEMO_VERSION', JSON.stringify(version))
await build({
  configFile: path.join(root, 'vite.config.ts'),
  plugins: [{ name: 'demo-api', transformIndexHtml: () => [
    { tag: 'meta', attrs: { name: 'robots', content: 'noindex' }, injectTo: 'head' },
    { tag: 'script', injectTo: 'head-prepend', children: api }] }],
  build: { outDir: path.join(root, '../website/blossom/launcher'), emptyOutDir: true },
})
