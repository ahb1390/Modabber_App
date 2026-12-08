require('dotenv').config();

const { app, BrowserWindow, ipcMain, shell } = require('electron');
const path = require('path');
const fs = require('fs');

const TARGET_URL = (process.env.APP_URL || 'https://yaranekhomeini.modabberonline.com').trim().replace(/\/+$/, '');
const TARGET_HOST = new URL(TARGET_URL).hostname.toLowerCase();
const OFFLINE_HTML = path.join(__dirname, 'offline', 'index.html');

let mainWindow = null;
let loadingOffline = false;

app.commandLine.appendSwitch('disable-http-cache');

function isWebUrl(value) {
  try {
    const url = new URL(value);
    return url.protocol === 'http:' || url.protocol === 'https:';
  } catch {
    return false;
  }
}

function isTrustedUrl(value) {
  try {
    const url = new URL(value);
    const host = url.hostname.toLowerCase();
    return url.protocol === 'https:' && (
      host === TARGET_HOST ||
      host === 'modabberonline.com' ||
      host.endsWith('.modabberonline.com')
    );
  } catch {
    return false;
  }
}

function getAppIcon() {
  const iconPath = process.platform === 'win32'
    ? path.join(__dirname, 'build', 'icon.ico')
    : path.join(__dirname, 'build', 'icon.png');

  return fs.existsSync(iconPath) ? iconPath : undefined;
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1200,
    height: 800,
    minWidth: 420,
    minHeight: 520,
    show: false,
    autoHideMenuBar: true,
    backgroundColor: '#0b1220',
    icon: getAppIcon(),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      spellcheck: false
    }
  });

  mainWindow.once('ready-to-show', () => {
    if (mainWindow && !mainWindow.isDestroyed()) mainWindow.show();
  });

  mainWindow.on('closed', () => {
    mainWindow = null;
  });

  mainWindow.webContents.on(
    'did-fail-load',
    (_event, errorCode, _description, failedUrl, isMainFrame) => {
      if (!isMainFrame || errorCode === -3) return;
      if (isWebUrl(failedUrl)) loadOffline(mainWindow);
    }
  );

  // Keep the site in the app, but never let web content navigate to local files or custom protocols.
  mainWindow.webContents.on('will-navigate', (event, url) => {
    if (!isWebUrl(url)) event.preventDefault();
  });

  // New windows opened by the portal stay in-app only for the Modabber domain.
  // Other web links are handed to the user's default browser.
  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    if (isTrustedUrl(url)) return { action: 'allow' };

    if (isWebUrl(url)) {
      shell.openExternal(url).catch(() => {});
    }

    return { action: 'deny' };
  });

  // Load the portal itself in Chromium. No preliminary HEAD request and no iframe.
  mainWindow.loadURL(TARGET_URL).catch(() => loadOffline(mainWindow));
}

function loadOffline(win) {
  if (!win || win.isDestroyed() || loadingOffline) return;

  const currentUrl = win.webContents.getURL() || '';
  if (currentUrl.startsWith('file://') && currentUrl.includes('/offline/index.html')) return;

  loadingOffline = true;
  win.loadFile(OFFLINE_HTML)
    .catch(() => {})
    .finally(() => {
      loadingOffline = false;
    });
}

function retryOnline(event) {
  const win = BrowserWindow.fromWebContents(event.sender);
  if (!win || win.isDestroyed() || event.sender.isDestroyed()) return;

  const senderUrl = event.sender.getURL() || '';
  const isOfflinePage = senderUrl.startsWith('file://') && senderUrl.includes('/offline/index.html');
  if (!isOfflinePage && !isTrustedUrl(senderUrl)) return;

  win.loadURL(TARGET_URL).then(() => {
    if (!win.isDestroyed() && !event.sender.isDestroyed()) {
      event.sender.send('retry-result', { online: true });
    }
  }).catch(() => {
    if (!win.isDestroyed() && !event.sender.isDestroyed()) {
      event.sender.send('retry-result', { online: false });
    }
    loadOffline(win);
  });
}

ipcMain.on('retry-online', retryOnline);

const gotTheLock = app.requestSingleInstanceLock();

if (!gotTheLock) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (!mainWindow) return;
    if (mainWindow.isMinimized()) mainWindow.restore();
    mainWindow.focus();
  });

  app.whenReady().then(() => {
    createWindow();

    app.on('activate', () => {
      if (BrowserWindow.getAllWindows().length === 0) createWindow();
    });
  });
}

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
