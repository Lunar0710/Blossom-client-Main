// node scripts/make-setup.cjs <nsis installer> <unpacked app folder> <product> <appId> <version> <out.exe> [server]
// Blossom's own window (setup/), which loads the NSIS installer from the server while installing.
const fs = require('fs'), path = require('path'), os = require('os'), { execFileSync } = require('child_process')
const [payload, app, product, appId, version, out, server = 'https://blossom-helper.blossomclient.workers.dev'] = process.argv.slice(2)
const root = path.join(__dirname, '..'), setup = path.join(root, 'setup')
const net = path.join(process.env.WINDIR, 'Microsoft.NET/Framework64/v4.0.30319')
const size = d => fs.readdirSync(d, { withFileTypes: true }).reduce((n, e) => n + (e.isDirectory() ? size(path.join(d, e.name)) : fs.statSync(path.join(d, e.name)).size), 0)
// The name electron-builder keeps the install under in the registry.
const { UUID } = require('builder-util-runtime')
const guid = UUID.v5(appId, UUID.parse('50e065bc-3134-11e6-9bab-38c9862bdaf3'))
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'make-setup-'))
const info = path.join(tmp, 'info.txt'), meta = path.join(tmp, 'meta.cs')
fs.writeFileSync(info, [product, version, size(app), guid, server, require('crypto').createHash('sha256').update(fs.readFileSync(payload)).digest('hex'), fs.statSync(payload).size].join('\n'))
fs.writeFileSync(meta, `using System.Reflection;
[assembly: AssemblyTitle("${product} Setup")] [assembly: AssemblyProduct("${product}")]
[assembly: AssemblyVersion("${version.split('-')[0]}.0")] [assembly: AssemblyInformationalVersion("${version}")]`)
const fonts = path.join(root, '../client/src/main/resources/assets/crystal/font')
const icons = path.join(root, 'src/renderer/assets/icons')
try {
  execFileSync(path.join(net, 'csc.exe'), ['/nologo', '/target:winexe', '/platform:x64', '/optimize', '/codepage:65001', `/out:${path.resolve(out)}`,
    `/win32icon:${path.join(icons, 'crystal.ico')}`, `/win32manifest:${path.join(setup, 'app.manifest')}`,
    ...['WPF/PresentationFramework', 'WPF/PresentationCore', 'WPF/WindowsBase', 'System.Xaml', 'System.Windows.Forms'].map(r => `/r:${path.join(net, r)}.dll`),
    ...Object.entries({ xaml: path.join(setup, 'Setup.xaml'), info, icon: path.join(icons, 'crystal.png'),
      'geist-medium.ttf': path.join(fonts, 'geist-medium.ttf'), 'geist-semibold.ttf': path.join(fonts, 'geist-semibold.ttf') }).map(([n, f]) => `/resource:${f},${n}`),
    path.join(setup, 'Setup.cs'), meta], { stdio: 'inherit' })
} finally { fs.rmSync(tmp, { recursive: true, force: true }) }
console.log(out, fs.statSync(out).size)
