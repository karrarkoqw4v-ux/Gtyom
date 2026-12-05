const { app, BrowserWindow, session, shell, Menu } = require('electron');
const http = require('http'), fs = require('fs'), path = require('path');
const MIME = { '.html':'text/html; charset=utf-8','.js':'text/javascript; charset=utf-8','.css':'text/css; charset=utf-8','.json':'application/json','.png':'image/png','.jpg':'image/jpeg','.svg':'image/svg+xml','.ico':'image/x-icon','.woff2':'font/woff2','.ttf':'font/ttf','.wasm':'application/wasm','.mp3':'audio/mpeg','.webmanifest':'application/json' };
const root = path.join(__dirname, 'www');
function serve() {
  return new Promise(res => {
    const s = http.createServer((q, r) => {
      let p = decodeURIComponent((q.url || '/').split('?')[0]); if (p.endsWith('/')) p += 'index.html';
      const f = path.normalize(path.join(root, p));
      if (!f.startsWith(root)) { r.writeHead(403); return r.end(); }
      fs.readFile(f, (e, d) => { if (e) { r.writeHead(404); return r.end(); } r.writeHead(200, { 'Content-Type': MIME[path.extname(f).toLowerCase()] || 'application/octet-stream' }); r.end(d); });
    });
    const PORT = 47831; s.on('error', () => s.listen(0, '127.0.0.1', () => res(s.address().port))); s.listen(PORT, '127.0.0.1', () => res(PORT));
  });
}
if (!app.requestSingleInstanceLock()) app.quit();
app.whenReady().then(async () => {
  Menu.setApplicationMenu(null);
  const port = await serve();
  await session.defaultSession.clearStorageData({ storages: ['serviceworkers', 'cachestorage'] });
  session.defaultSession.setPermissionRequestHandler((_w, _p, cb) => cb(true));
  const w = new BrowserWindow({ width: 1180, height: 820, minWidth: 420, minHeight: 600, title: 'تعليم الفارابي', backgroundColor: '#F5EFE4', autoHideMenuBar: true,
    webPreferences: { contextIsolation: true, spellcheck: false } });
  w.webContents.setWindowOpenHandler(({ url }) => { shell.openExternal(url); return { action: 'deny' }; });
  w.webContents.on('did-finish-load', () => w.webContents.insertCSS('#app{max-width:760px!important}#live,#call,#ringg,.sheet{max-width:760px!important}'));
  w.loadURL('http://127.0.0.1:' + port + '/index.html');
});
app.on('window-all-closed', () => app.quit());
