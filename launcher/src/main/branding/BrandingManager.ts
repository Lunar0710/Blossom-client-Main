import { app, BrowserWindow, nativeImage } from 'electron'
import path from 'path'

/** The window icon. Only Windows reads .ico; macOS and Linux need the PNG next to it. */
export function applyIcon(win: BrowserWindow | null) {
  const dir = app.isPackaged ? path.join(process.resourcesPath, 'icons') : path.join(app.getAppPath(), 'src', 'renderer', 'assets', 'icons')
  const image = nativeImage.createFromPath(path.join(dir, process.platform === 'win32' ? 'crystal.ico' : 'crystal.png'))
  if (!image.isEmpty()) win?.setIcon(image)
}
