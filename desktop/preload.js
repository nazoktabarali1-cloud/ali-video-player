const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('aliAPI', {
  minimize: () => ipcRenderer.send('win-minimize'),
  maximize: () => ipcRenderer.send('win-maximize'),
  close: () => ipcRenderer.send('win-close'),
  onWindowMaximized: (cb) => ipcRenderer.on('window-maximized', (_e, val) => cb(val)),
  openMediaDialog: () => ipcRenderer.invoke('open-media-dialog'),
  openFolderDialog: () => ipcRenderer.invoke('open-folder-dialog'),
  openSubtitleDialog: () => ipcRenderer.invoke('open-subtitle-dialog'),
  saveScreenshot: (dataUrl) => ipcRenderer.invoke('save-screenshot', dataUrl),
  getCrashReport: () => ipcRenderer.invoke('get-crash-report'),
  clearCrashReport: () => ipcRenderer.invoke('clear-crash-report')
});

