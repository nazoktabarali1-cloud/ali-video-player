const { app, BrowserWindow, ipcMain, dialog } = require('electron');
const path = require('path');
const fs = require('fs');

let mainWindow = null;

function getCrashFilePath() {
  return path.join(app.getPath('userData'), 'last_crash_report.txt');
}

function recordCrash(err, source = 'main') {
  try {
    const content = [
      `Time: ${new Date().toISOString()}`,
      `Source: ${source}`,
      `Error: ${err && err.stack ? err.stack : String(err)}`
    ].join('\n');
    fs.writeFileSync(getCrashFilePath(), content.slice(0, 3000), 'utf-8');
  } catch {
    // ignore file write failure during crash
  }
}

process.on('uncaughtException', (err) => recordCrash(err, 'uncaughtException'));
process.on('unhandledRejection', (reason) => recordCrash(reason, 'unhandledRejection'));

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1280,
    height: 780,
    minWidth: 920,
    minHeight: 600,
    frame: false,
    title: 'Ali Player',
    backgroundColor: '#0b0e17',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      webSecurity: false
    }
  });

  mainWindow.loadFile(path.join(__dirname, 'index.html'));

  mainWindow.on('maximize', () => {
    mainWindow?.webContents.send('window-maximized', true);
  });

  mainWindow.on('unmaximize', () => {
    mainWindow?.webContents.send('window-maximized', false);
  });
}

app.whenReady().then(() => {
  createWindow();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});

// Window Controls
ipcMain.on('win-minimize', () => mainWindow?.minimize());
ipcMain.on('win-maximize', () => {
  if (!mainWindow) return;
  if (mainWindow.isMaximized()) mainWindow.unmaximize();
  else mainWindow.maximize();
});
ipcMain.on('win-close', () => mainWindow?.close());

// Crash Recovery IPC
ipcMain.handle('get-crash-report', async () => {
  try {
    const file = getCrashFilePath();
    if (!fs.existsSync(file)) return null;
    const text = fs.readFileSync(file, 'utf-8');
    return text.trim() || null;
  } catch {
    return null;
  }
});

ipcMain.handle('clear-crash-report', async () => {
  try {
    const file = getCrashFilePath();
    if (fs.existsSync(file)) fs.unlinkSync(file);
  } catch {
    // ignore
  }
  return true;
});

// Open Media Files
ipcMain.handle('open-media-dialog', async () => {
  const result = await dialog.showOpenDialog(mainWindow, {
    title: 'Open Media Files',
    properties: ['openFile', 'multiSelections'],
    filters: [
      {
        name: 'Media Files',
        extensions: ['mp4', 'mkv', 'webm', 'mov', 'avi', 'wmv', 'flv', 'm4v', 'mp3', 'aac', 'flac', 'wav', 'm4a', 'ogg']
      }
    ]
  });
  if (result.canceled) return [];
  return result.filePaths.map((p) => {
    const stats = fs.statSync(p);
    return {
      path: p,
      name: path.basename(p),
      folder: path.basename(path.dirname(p)),
      size: stats.size,
      mtime: Math.floor(stats.mtimeMs),
      isAudio: /\.(mp3|aac|flac|wav|m4a|ogg)$/i.test(p)
    };
  });
});

// Open Folder & Scan Media
ipcMain.handle('open-folder-dialog', async () => {
  const result = await dialog.showOpenDialog(mainWindow, {
    title: 'Select Media Folder',
    properties: ['openDirectory']
  });
  if (result.canceled || !result.filePaths.length) return [];

  const root = result.filePaths[0];
  const extRegex = /\.(mp4|mkv|webm|mov|avi|wmv|flv|m4v|mp3|aac|flac|wav|m4a|ogg)$/i;
  const collected = [];

  function scan(dir, depth = 0) {
    if (depth > 3) return;
    let entries = [];
    try {
      entries = fs.readdirSync(dir, { withFileTypes: true });
    } catch {
      return;
    }
    for (const entry of entries) {
      const fullPath = path.join(dir, entry.name);
      if (entry.isDirectory()) {
        scan(fullPath, depth + 1);
      } else if (extRegex.test(entry.name)) {
        try {
          const stats = fs.statSync(fullPath);
          collected.push({
            path: fullPath,
            name: entry.name,
            folder: path.basename(dir),
            size: stats.size,
            mtime: Math.floor(stats.mtimeMs),
            isAudio: /\.(mp3|aac|flac|wav|m4a|ogg)$/i.test(entry.name)
          });
        } catch {
          // skip unreadable file
        }
      }
    }
  }

  scan(root);
  return collected;
});

// Open External Subtitle (SRT / VTT / ASS / SSA)
ipcMain.handle('open-subtitle-dialog', async () => {
  const result = await dialog.showOpenDialog(mainWindow, {
    title: 'Select Subtitle File',
    properties: ['openFile'],
    filters: [{ name: 'Subtitles', extensions: ['srt', 'vtt', 'ass', 'ssa'] }]
  });
  if (result.canceled || !result.filePaths.length) return null;
  const filePath = result.filePaths[0];
  const content = fs.readFileSync(filePath, 'utf-8');
  return {
    path: filePath,
    name: path.basename(filePath),
    ext: path.extname(filePath).replace('.', '').toLowerCase(),
    content
  };
});

// Save Screenshot PNG
ipcMain.handle('save-screenshot', async (_event, dataUrl) => {
  const picturesDir = app.getPath('pictures');
  const outDir = path.join(picturesDir, 'Ali Player');
  fs.mkdirSync(outDir, { recursive: true });
  const fileName = `AliPlayer_${Date.now()}.png`;
  const outPath = path.join(outDir, fileName);
  const base64Data = dataUrl.replace(/^data:image\/png;base64,/, '');
  fs.writeFileSync(outPath, Buffer.from(base64Data, 'base64'));
  return outPath;
});
